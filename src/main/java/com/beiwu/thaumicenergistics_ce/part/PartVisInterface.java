package com.beiwu.thaumicenergistics_ce.part;
import com.leclowndu93150.thaumaturge.content.aura.node.NodeVisRelaySource;
import com.leclowndu93150.thaumaturge.content.aura.node.BlockEntityNode;
import com.leclowndu93150.thaumaturge.api.transaction.SnapshotJournal;
import com.leclowndu93150.thaumaturge.api.transaction.TransactionContext;

import appeng.api.config.Actionable;
import appeng.api.config.PowerMultiplier;
import appeng.api.networking.IGrid;
import appeng.api.networking.IGridNode;
import appeng.api.networking.energy.IEnergyService;
import appeng.api.parts.IPartCollisionHelper;
import appeng.api.parts.IPartItem;
import appeng.api.parts.IPartModel;
import appeng.parts.p2p.P2PModels;
import appeng.parts.p2p.P2PTunnelPart;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aura.IVisRelaySource;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import com.beiwu.thaumicenergistics_ce.ThEIds;
import com.beiwu.thaumicenergistics_ce.compat.thaumaturge.TcAura;
import com.beiwu.thaumicenergistics_ce.util.ThELog;

/**
 * Vis 接口：让 Thaumaturge 的机器从 ME 网络的灵气里取 vis。
 * 它是线缆所在方块的 {@link IVisRelaySource}，一次供给取
 * 「可达节点可售的要素」和「能量服务负担得起的 centivis」里小的那个。
 * 它不向 vis 链要 vis，那个环被禁掉了；vis 是用 AE 造出来的。
 */
public class PartVisInterface extends P2PTunnelPart<PartVisInterface> implements IVisRelaySource {

    public static final ResourceLocation MODEL_VIS_INTERFACE = ThEIds.id("parts/p2p/p2p_tunnel_vis");

    private static final P2PModels MODELS = new P2PModels(MODEL_VIS_INTERFACE);

    /** AE2 的模型注册表不会自己发现这些状态模型，缺一个就渲染崩溃；
     * 部件可能画到的每个位置都要列出来。 */
    public static final List<ResourceLocation> MODEL_LOCATIONS = List.of(
            MODEL_VIS_INTERFACE,
            P2PModels.MODEL_STATUS_OFF,
            P2PModels.MODEL_STATUS_ON,
            P2PModels.MODEL_STATUS_HAS_CHANNEL);

    /** 100 是费率，不是固定费用：法杖充能和一次合成用掉的量不一样。 */
    private static final double AE_PER_VIS = 100.0;

    private static final int CENTIVIS_PER_VIS = 100;

    /** 1e9 高于任何网络的缓冲，模拟抽取才会回答整个缓冲，不回答请求量；
     * 又远低于 {@code Integer.MAX_VALUE} centivis。 */
    private static final double AE_SIMULATE_CEILING = 1.0e9;

    /** 两个带缓存的查找各要扫 17x17x17，都跑不到每 tick；20 tick 是一秒。 */
    private static final int UPSTREAM_POLL_INTERVAL = 20;

    /** 记不记每次 vis 交付。除 {@code THAUMICENERGISTICS_VIS_TRACE=true} 外都关着。 */
    private static final boolean TRACE = "true".equalsIgnoreCase(System.getenv("THAUMICENERGISTICS_VIS_TRACE"));

    private @Nullable PartVisInterface upstreamEnd;

    private long nextUpstreamLookup;

    private boolean upstreamKnown;

    private @Nullable BlockPos permitPos;

    private long nextPermitLookup;

    private boolean permitKnown;

    public PartVisInterface(IPartItem<?> partItem) {
        super(partItem);
        getMainNode().setIdlePowerUsage(1.0);
    }

    @Override
    public IPartModel getStaticModels() {
        return MODELS.getModel(isPowered(), isActive());
    }

    @Override
    public void getBoxes(IPartCollisionHelper bch) {
        bch.addBox(6, 6, 15, 10, 10, 16);
        bch.addBox(4, 4, 14, 12, 12, 15);
        bch.addBox(5, 5, 13, 11, 11, 14);
    }

    @Override
    public int getLightLevel() {
        return isActive() ? 8 : 0;
    }

    public @Nullable IGrid getGrid() {
        IGridNode node = getMainNode().getNode();
        return node == null ? null : node.getGrid();
    }

    private @Nullable Level visLevel() {
        return getLevel();
    }

    private BlockPos visPos() {
        return getBlockEntity().getBlockPos();
    }

    // ----- IVisRelaySource：Thaumaturge 与奥术组装机所看到的东西 -----

    @Override
    public boolean isActive() {
        return getMainNode().isActive();
    }

    /** 可达链在这里断掉时返回 {@code false}，中继就交给旁边的节点；
     * 接到本源的继电器没有要素列表。 */
    @Override
    public boolean canSupply() {
        return isActive() && permit() != null;
    }

    @Override
    public int availableCentivis(ResourceKey<IAspect> primal) {
        if (primal == null) {
            return 0;
        }
        BlockPos node = permit();
        if (node == null || !(visLevel() instanceof ServerLevel server)) {
            return 0;
        }
        // 问的是节点的要素列表，不是存量：抽空的节点还能问。
        if (!TcAura.nodeHolds(server, node, primal)) {
            return 0;
        }
        IEnergyService energy = energy();
        if (energy == null) {
            return 0;
        }
        // 一次模拟抽取就能答出网络负担得起多少，单位 centivis。
        double affordable = energy.extractAEPower(
                AE_SIMULATE_CEILING, Actionable.SIMULATE, PowerMultiplier.CONFIG);
        return centivisFor(affordable);
    }

    /** vis 不从别处取来：那笔 AE 支付就是全部交换，付不够就退回价钱。 */
    @Override
    public int drainCentivis(ResourceKey<IAspect> primal, int amount, TransactionContext transaction) {
        if (amount <= 0) {
            return 0;
        }
        int offered = Math.min(amount, availableCentivis(primal));
        if (offered <= 0) {
            return 0;
        }
        IEnergyService energy = energy();
        if (energy == null) {
            return 0;
        }
        double cost = aeCost(offered);
        double paid = energy.extractAEPower(cost, Actionable.MODULATE, PowerMultiplier.CONFIG);
        if (paid + 1.0e-6 < cost) {
            energy.injectPower(PowerMultiplier.CONFIG.multiply(paid), Actionable.MODULATE);
            return 0;
        }
        new com.leclowndu93150.thaumaturge.api.transaction.SnapshotJournal<Double>() {
            private double charged;

            void record() {
                updateSnapshots(transaction);
                charged = PowerMultiplier.CONFIG.multiply(paid);
            }

            @Override
            protected Double createSnapshot() {
                return charged;
            }

            @Override
            protected void revertToSnapshot(Double snapshot) {
                energy.injectPower(charged - snapshot, Actionable.MODULATE);
                charged = snapshot;
            }
        }.record();

        return offered;
    }

    public int drainCentivis(ResourceKey<IAspect> primal, int amount, boolean simulate) {
        try (var tx = com.leclowndu93150.thaumaturge.api.transaction.Transaction.openRoot()) {
            int taken = drainCentivis(primal, amount, tx);
            if (!simulate) tx.commit();
            return taken;
        }
    }
    public @Nullable VisReservation reserve(ResourceKey<IAspect> aspect, int centivis) {
        if (aspect == null || centivis <= 0) {
            return null;
        }
        int offered = Math.min(centivis, availableCentivis(aspect));
        return offered <= 0 ? null : new PendingVis(offered, aspect);
    }

    private static double aeCost(int centivis) {
        return AE_PER_VIS * centivis / CENTIVIS_PER_VIS;
    }

    private static int centivisFor(double ae) {
        return (int) Math.floor(ae * CENTIVIS_PER_VIS / AE_PER_VIS);
    }

    public @Nullable IVisRelaySource wandVisSource() {
        if (!isOutput() || !isActive() || !(visLevel() instanceof ServerLevel server)) {
            return null;
        }
        BlockPos source = permit();
        if (source == null || !server.hasChunkAt(source)
                || !(server.getBlockEntity(source) instanceof BlockEntityNode node)
                || !node.isEnergized()) {
            return null;
        }
        return new NodeVisRelaySource(node);
    }

    private @Nullable BlockPos permit() {
        if (!(visLevel() instanceof ServerLevel server)) {
            return null;
        }
        PartVisInterface end = upstream(server);
        return end == null || !end.isActive() || !server.hasChunkAt(end.visPos()) ? null : end.sourceNode(server);
    }

    private @Nullable BlockPos sourceNode(ServerLevel server) {
        BlockPos direct = TcAura.energizedNodeInFront(server, visPos(), getSide());
        return direct == null ? TcAura.nodeBehind(server, visPos()) : direct;
    }

    private @Nullable PartVisInterface upstream(ServerLevel server) {
        long now = server.getGameTime();
        if (upstreamKnown && now < nextUpstreamLookup) {
            return upstreamEnd;
        }
        upstreamKnown = true;
        nextUpstreamLookup = now + UPSTREAM_POLL_INTERVAL;
        upstreamEnd = canReachRelay(server) ? this : partnerWithRelay(server);
        return upstreamEnd;
    }

    private boolean canReachRelay(ServerLevel server) {
        // 解析不到东西的中继通向虚无；这里扫的是中继方块，不是部件。
        return server.hasChunkAt(visPos()) && sourceNode(server) != null;
    }

    private @Nullable PartVisInterface partnerWithRelay(ServerLevel server) {
        PartVisInterface input = getInput();
        if (input != null && input != this && input.canReachRelay(server)) {
            return input;
        }
        for (PartVisInterface output : getOutputStream().toList()) {
            if (output != this && output.canReachRelay(server)) {
                return output;
            }
        }
        return null;
    }

    private @Nullable IEnergyService energy() {
        IGrid grid = getGrid();
        return grid == null ? null : grid.getService(IEnergyService.class);
    }

    public @Nullable BlockPos upstreamPosition() {
        if (!(visLevel() instanceof ServerLevel server)) {
            return null;
        }
        PartVisInterface source = upstream(server);
        return source == null ? null : source.visPos();
    }

    public @Nullable BlockPos permitPosition() {
        return permit();
    }

    private final class PendingVis implements VisReservation {

        private final int centivis;
        private final ResourceKey<IAspect> aspect;

        /** vis 真交付之后置 true，第二次提交才不会重复扣费。 */
        private boolean committed;

        private PendingVis(int centivis, ResourceKey<IAspect> aspect) {
            this.centivis = centivis;
            this.aspect = aspect;
        }

        @Override
        public int amount() {
            return centivis;
        }

        /** 交付了 vis 而支付随后失败，就是凭空造 vis。 */
        @Override
        public int commit() {
            if (committed) {
                return 0;
            }
            int taken = drainCentivis(aspect, centivis, false);
            if (taken > 0) {
                committed = true;
            }
            return taken;
        }

        @Override
        public void close() {
            // 没有预先扣下东西，见 [VisReservation] 上的说明。
        }
    }
}
