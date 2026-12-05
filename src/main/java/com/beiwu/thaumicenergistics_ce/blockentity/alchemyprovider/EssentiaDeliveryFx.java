package com.beiwu.thaumicenergistics_ce.blockentity.alchemyprovider;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.content.effect.EffectDispatch;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 交付时的源质流，形状照抄源质注入装置：{@code EffectDispatch.spawnEssentiaStream}
 * 在服务端调一次，客户端就有那条带色的流。这里只补两个几何点，不引任何渲染代码。
 */
final class EssentiaDeliveryFx {

    /** 与源质注入装置同款：0 是源质流的类型标记。 */
    private static final int STREAM_TYPE_TAG = 0;

    /**
     * 无线链路最远 32 格，整段画出来就是一条穿墙的直线，也不像近距离的短流；
     * 超过这个距离只画靠近输入端的一段，方向仍指进输入端。
     */
    private static final double MAX_SEGMENT = 4.0;

    private EssentiaDeliveryFx() {
    }

    /** 供给端交给紧挨着的那一格：从本方块中心射向 {@code side} 那一格的中心。 */
    static void spawn(BlockEntity from, @Nullable Direction side, Holder<IAspect> aspect) {
        if (from == null || side == null || aspect == null) {
            return;
        }
        if (!(from.getLevel() instanceof ServerLevel server)) {
            return;
        }
        Vec3 start = Vec3.atCenterOf(from.getBlockPos());
        Vec3 end = Vec3.atCenterOf(from.getBlockPos().relative(side));
        EffectDispatch.spawnEssentiaStream(server, start, end, aspect.value().color(), STREAM_TYPE_TAG);
    }

    /** 供给端交给输入端：两端分属不同区块也照画，过长时只留靠近输入端的一段。 */
    static void spawnSupplyToInput(BlockEntity supply, BlockEntity input, Holder<IAspect> aspect) {
        if (supply == null || input == null || aspect == null) {
            return;
        }
        if (!(input.getLevel() instanceof ServerLevel server) || supply.getLevel() != server) {
            return;
        }
        Vec3 start = Vec3.atCenterOf(supply.getBlockPos());
        Vec3 end = Vec3.atCenterOf(input.getBlockPos());
        Vec3 span = start.subtract(end);
        double length = span.length();
        if (length < 1.0E-4) {
            return;
        }
        if (length > MAX_SEGMENT) {
            start = end.add(span.scale(MAX_SEGMENT / length));
        }
        EffectDispatch.spawnEssentiaStream(server, start, end, aspect.value().color(), STREAM_TYPE_TAG);
    }
}
