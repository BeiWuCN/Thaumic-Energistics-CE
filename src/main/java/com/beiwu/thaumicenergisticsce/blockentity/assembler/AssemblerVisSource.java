package com.beiwu.thaumicenergisticsce.blockentity.assembler;

import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import org.jspecify.annotations.Nullable;
import net.minecraft.server.level.ServerLevel;
import com.beiwu.thaumicenergisticsce.compat.thaumaturge.TcAura;
import com.beiwu.thaumicenergisticsce.recipe.arcane.ThEArcanePattern;
import com.beiwu.thaumicenergisticsce.part.PartVisInterface;
import com.beiwu.thaumicenergisticsce.part.VisReservation;

/**
 * 组装机的 vis 来源：周围灵气、Thaumaturge 中继链、本 mod 的 vis 接口，加上存它们给的东西的池子。
 */
final class AssemblerVisSource {
    private static final int EXPANDED_LIMIT = AssemblerVisPool.IDLE_TARGET * AssemblerVisPool.AREA;

    int craftLimit() {
        return owner.upgrades.hasVisConnection() ? EXPANDED_LIMIT : AssemblerVisPool.IDLE_TARGET;
    }

    private static final int CENTIVIS_PER_VIS = 100;
    static final int RELAY_POLL_INTERVAL = 20;
    private static final String TAG_AURA_RESERVE = "CraftAuraReserve";

    private final BlockEntityArcaneAssembler owner;
    private final AssemblerVisPool pool = new AssemblerVisPool(BlockEntityArcaneAssembler.PRIMALS.size());
    private final AssemblerRelay relay = new AssemblerRelay();
    private final AssemblerInterfaceFinder interfaces = new AssemblerInterfaceFinder(RELAY_POLL_INTERVAL);
    private final int[] aspectCentivis = new int[BlockEntityArcaneAssembler.PRIMALS.size()];
    private long nextPoll;
    // Ordinary chunk Vis is staged for a pending recipe, not mixed into the
    // six elemental bars. Persist fractional Vis so repeated saves lose nothing.
    private float auraReserve;
    private int relayMask;

    private static int nodeMask(ServerLevel level, @Nullable BlockPos node) {
        if (node == null) return 0;
        int mask = 0;
        for (int i = 0; i < BlockEntityArcaneAssembler.PRIMALS.size(); i++) {
            if (TcAura.nodeHolds(level, node, BlockEntityArcaneAssembler.PRIMALS.get(i))) mask |= 1 << i;
        }
        return mask;
    }

    private boolean relayOnly(int index) {
        return (relayMask & (1 << index)) != 0;
    }

    private int missingFromAura(int[] required) {
        int missing = 0;
        for (int i = 0; i < required.length; i++) {
            if (!relayOnly(i)) missing += Math.max(0, required[i] - pool.aspectVis(i));
        }
        return missing;
    }

    AssemblerVisSource(BlockEntityArcaneAssembler owner) { this.owner = owner; }
    boolean refreshCapacity() { return pool.setExpanded(owner.upgrades.hasVisConnection()); }
    int aspectCapacity() { return pool.aspectCapacity(); }
    int bufferedVis() { return pool.bufferedVis(); }
    int aspectVis(int index) { return pool.aspectVis(index); }
    int visTarget(boolean crafting, int craftPrice) { return pool.visTarget(crafting, craftPrice); }
    float auraAround() { return AssemblerAura.around(owner); }
    int auraCapacity() { return AssemblerAura.capacity(owner); }
    boolean relayNetworkInReach() { return relay.networkInReach(owner); }

    String aspectVisTrace() { return pool.toString(); }

    void readNbt(CompoundTag input) {
        pool.readNbt(input);
        auraReserve = Math.clamp(input.getFloat(TAG_AURA_RESERVE), 0, EXPANDED_LIMIT * 2);
        int[] carry = input.getIntArray("RelayCentivis");
        for (int i = 0; i < aspectCentivis.length; i++) {
            aspectCentivis[i] = i < carry.length ? Math.clamp(carry[i], 0, 99) : 0;
        }
    }

    void writeNbt(CompoundTag output) {
        pool.writeNbt(output);
        output.putFloat(TAG_AURA_RESERVE, auraReserve);
        output.putIntArray("RelayCentivis", aspectCentivis);
    }

    void readSync(CompoundTag input) { pool.readSync(input); }

    // CraftRequired is stored as crystal counts, including in pre-upgrade saves.
    private int[] requirements() {
        int[] counts = owner.craft.craftRequired();
        if (counts.length != BlockEntityArcaneAssembler.PRIMALS.size()) {
            counts = requiredOf(owner.craft.currentPattern());
        }
        if (!fits(counts)) return null;
        int[] cost = counts.clone();
        for (int i = 0; i < cost.length; i++) cost[i] *= ThEArcanePattern.CRYSTAL_SUBSTITUTE_VIS;
        return cost;
    }

    boolean fits(int[] counts) {
        if (counts == null) return false;
        for (int count : counts) {
            if (count < 0 || count > aspectCapacity() / ThEArcanePattern.CRYSTAL_SUBSTITUTE_VIS) return false;
        }
        return true;
    }

    boolean currentFits() {
        return owner.craft.craftPrice() <= craftLimit() && requirements() != null;
    }


    /** 从样板读六要素需求；读不出（无样板、非六要素晶体）时为 {@code null}。 */
    static int[] requiredOf(@Nullable ThEArcanePattern pattern) {
        if (pattern == null) return null;
        int[] required = new int[BlockEntityArcaneAssembler.PRIMALS.size()];
        for (AspectInstance crystal : pattern.primalCrystals().entries()) {
            var key = crystal.aspect().unwrapKey().orElse(null);
            int i = BlockEntityArcaneAssembler.PRIMALS.indexOf(key);
            if (i < 0) return null;
            required[i] = crystal.amount();
        }
        return required;
    }

    private AssemblerVisPayment.Plan payment() {
        if (owner.craft.craftPrice() > craftLimit()) return null;
        int[] required = requirements();
        if (required == null) return null;
        for (int i = 0; i < required.length; i++) {
            if (relayOnly(i) && required[i] > pool.aspectVis(i)) return null;
        }
        return AssemblerVisPayment.plan(pool.elements(),
                (int) Math.floor(auraReserve), owner.craft.craftPrice(), required);
    }

    net.minecraft.network.chat.Component paymentIssue() {
        int price = owner.craft.craftPrice();
        if (price > craftLimit()) return AssemblerStatus.tooExpensive(price, craftLimit());
        int[] required = requirements();
        if (required == null) return owner.craftJob().cannotPay(price, owner.craft.craftRequired());

        // Matching primals must be paid first. Only the surplus can cover plain Vis.
        int missing = 0;
        int spare = 0;
        for (int i = 0; i < required.length; i++) {
            int gap = required[i] - pool.aspectVis(i);
            if (gap > 0 && relayOnly(i)) {
                return AssemblerStatus.waitReason(AssemblerStatus.WAIT_RELAY, "Waiting for %s %s from relay",
                        gap, AssemblerStatus.primalName(i));
            }
            missing += Math.max(0, gap);
            spare += Math.max(0, -gap);
        }
        int shortage = missing + Math.max(0, price - spare) - (int) Math.floor(auraReserve);
        return AssemblerStatus.waitReason(AssemblerStatus.WAIT_NO_VIS, "Needs %s more Vis", shortage);
    }

    boolean canPayCraft() { return payment() != null; }

    boolean payCraft() {
        var plan = payment();
        if (plan == null) return false;
        auraReserve -= plan.auraVis();
        pool.applyPayment(plan);
        owner.setChanged();
        owner.displaySync.markDisplayForUpdate();
        return true;
    }

    /** 用周围灵气补满 vis 缓冲，挂在网格 tick 上，不放在合成循环里：灵气只有服务端线程能碰。 */
    void replenishVis() {
        if (!(owner.getLevel() instanceof ServerLevel server)) return;
        long now = server.getGameTime();
        if (now < nextPoll) return;
        nextPoll = now + RELAY_POLL_INTERVAL;

        var sources = interfaces.nearby(server, owner.getBlockPos());
        boolean relayAvailable = relayNetworkInReach();
        // A depleted node still owns its aspect types until the link disappears.
        relayMask = nodeMask(server, TcAura.nodeBehind(server, owner.getBlockPos()));
        for (PartVisInterface source : sources) {
            if (source.isActive()) relayMask |= nodeMask(server, source.permitPosition());
        }
        for (int i = 0; i < aspectCentivis.length; i++) {
            int room = (pool.aspectCapacity() - pool.aspectVis(i)) * 100 - aspectCentivis[i];
            if (room <= 0) continue;
            var primal = BlockEntityArcaneAssembler.PRIMALS.get(i);
            int got = 0;
            for (PartVisInterface source : sources) {
                got += reserveFrom(source, primal, room - got);
                if (got >= room) {
                    break;
                }
            }
            if (relayAvailable && got < room) {
                got += TcAura.drainCentivis(server, owner.getBlockPos(), primal, room - got, false);
            }
            if (got > 0) relayMask |= 1 << i;
            int carried = aspectCentivis[i] + got;
            pool.bankVis(carried / CENTIVIS_PER_VIS, i);
            aspectCentivis[i] = carried % CENTIVIS_PER_VIS;
        }
        // Do not convert the same point of aura into several primals.
        int limit = craftLimit();
        if (owner.craft.isCrafting()) {
            int[] required = requirements();
            if (required != null && owner.craft.craftPrice() <= limit) {
                int missing = missingFromAura(required);
                int[] stored = pool.elements();
                int spare = 0;
                boolean relayShort = false;
                for (int i = 0; i < required.length; i++) {
                    spare += Math.max(0, stored[i] - required[i]);
                    if (relayOnly(i) && stored[i] < required[i]) relayShort = true;
                }
                // 先用接口/中继存进缓冲的富余 Vis 抵配方本身的 Vis 消耗，不够的才从区块拉。
                // 还在等中继补要素时不预取配方本身的 Vis，免得之后中继补进来的富余用不上。
                int target = missing + (relayShort ? 0 : Math.max(0, owner.craft.craftPrice() - spare));
                if (auraReserve < target) auraReserve += AssemblerAura.drain(owner, target - auraReserve);
            }
        } else {
            int room = 0;
            for (int i = 0; i < aspectCentivis.length; i++) {
                if (!relayOnly(i)) room += pool.aspectCapacity() - pool.aspectVis(i);
            }
            if (auraReserve < room) auraReserve += AssemblerAura.drain(owner, room - auraReserve);
            int converted = Math.min(room, (int) Math.floor(auraReserve));
            if (converted > 0) {
                pool.bankVisEvenly(converted, relayMask);
                auraReserve -= converted;
            }
        }

        owner.setChanged();
        owner.displaySync.markDisplayForUpdate();
    }

    private static int reserveFrom(PartVisInterface source, ResourceKey<IAspect> aspect, int centivis) {
        VisReservation reservation = source.reserve(aspect, centivis);
        if (reservation == null) return 0;
        try { return reservation.commit(); }
        finally { reservation.close(); }
    }

    /** 旁边的 vis 接口有没有东西可卖：光摆着不算，要用一次一 centivis 的预留去问。
     * 缓存方式同 {@link #relayNetworkInReach}。 */
    boolean interfaceInReach() {
        if (!(owner.getLevel() instanceof ServerLevel server)) return false;
        var sources = interfaces.nearby(server, owner.getBlockPos());
        for (PartVisInterface source : sources) {
            for (var primal : BlockEntityArcaneAssembler.PRIMALS) {
                if (source.availableCentivis(primal) > 0) return true;
            }
        }
        return false;
    }
}
