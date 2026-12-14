package com.beiwu.thaumicenergistics_ce.blockentity.occultmonitor;

import com.beiwu.thaumicenergistics_ce.compat.thaumaturge.TcGolem;
import com.beiwu.thaumicenergistics_ce.compat.thaumaturge.TcInfusion;
import com.leclowndu93150.thaumaturge.content.golem.EntityThaumaturgeGolem;
import com.leclowndu93150.thaumaturge.content.infusion.BlockEntityInfusionMatrix;
import java.util.Comparator;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.Mth;

/** Server-side only. Each wand bearer owns one timer, even when monitors overlap. */
public final class GolemInfusion {
    private static final WeakHashMap<EntityThaumaturgeGolem, GolemInfusion> MINDS = new WeakHashMap<>();
    private static final int THINK_TICKS = 70;
    private BlockPos watching;
    private long nextPonder;
    private long decideAt;
    private long approachUntil;

    private GolemInfusion() {}

    public static void tick(ServerLevel level, EntityThaumaturgeGolem g) {
        if (g.isNoAi() || !g.isAlive() || g.getTarget() != null || g.getTarget() != null || TcGolem.hasActiveJob(g)) {
            MINDS.remove(g);
            return;
        }
        var mind = MINDS.get(g);
        if ((g.tickCount + g.getId()) % 20 == 0) {
            if (TcGolem.wandHand(g) == null) {
                MINDS.remove(g);
                return;
            }
            if (mind == null) {
                mind = new GolemInfusion();
                MINDS.put(g, mind);
            }
            mind.consider(level, g);
        }
        if (mind != null && mind.watching != null) mind.watch(g);
    }

    // Post-tick: start from the previous pose so a competing look goal cannot
    // pull the head away for a single frame. Navigation still steers the feet.
    private void watch(EntityThaumaturgeGolem g) {
        double dx = watching.getX() + 0.5 - g.getX();
        double dz = watching.getZ() + 0.5 - g.getZ();
        double distance = Math.sqrt(dx * dx + dz * dz);
        float yaw = distance < 0.1 ? g.yHeadRotO : (float) Math.toDegrees(Math.atan2(-dx, dz));
        float pitch = (float) Math.toDegrees(Math.atan2(g.getEyeY() - watching.getY() - 0.5, distance));

        g.setXRot(Mth.approachDegrees(g.xRotO, Mth.clamp(pitch, -80F, 80F), 8F));
        boolean moving = g.getDeltaMovement().horizontalDistanceSqr() >= 0.0001;
        if (!moving && g.getNavigation().isDone()) {
            g.setYRot(Mth.approachDegrees(g.yRotO, yaw, 6F));
            g.setYBodyRot(Mth.approachDegrees(g.yBodyRotO, yaw, 6F));
        }
        // Leave room for the client body controller to clamp the neck during
        // movement. Follow the body back so the final head turn gets synced.
        float facing = g.getYRot();
        float aim = facing + Mth.clamp(Mth.wrapDegrees(yaw - facing), -55F, 55F);
        g.setYHeadRot(Mth.approachDegrees(g.yHeadRotO, aim, 10F));
    }

    private void consider(ServerLevel level, EntityThaumaturgeGolem g) {
        var origin = g.blockPosition();
        var matrices = OccultMonitorCraftPulse.nearby(level, origin, TcInfusion.matrixType());
        if (matrices.isEmpty()) {
            idle(level, g, null);
            return;
        }
        var monitors = OccultMonitorCraftPulse.nearby(level, origin, BlockEntityOccultMonitor.class);
        matrices.sort(Comparator.comparingDouble(m -> origin.distSqr(m.getBlockPos())));
        boolean curious = !TcGolem.goggles(g) && monitors.isEmpty();
        BlockPos interesting = null;
        for (var matrix : matrices) {
            var pos = matrix.getBlockPos();
            if (!TcGolem.inRange(g, pos)) continue;
            if (matrix.isCrafting()) {
                if (interesting == null) interesting = pos;
                continue;
            }
            boolean catalyst = TcGolem.hasCatalyst(level, matrix);
            if (interesting == null) interesting = pos;
            if (curious) {
                if (catalyst) {
                    interesting = pos;
                    break;
                }
                continue;
            }
            if (!catalyst) continue;
            for (var monitor : monitors) {
                var at = monitor.getBlockPos();
                if (!TcGolem.inRange(g, at) || !OccultMonitorCraftPulse.inRange(at, pos)
                        || !monitor.allowsInfusion(level, pos)) continue;
                if (TcGolem.click(level, matrix, g)) {
                    watching = pos;
                    decideAt = approachUntil = 0;
                    return;
                }
            }
        }
        if (!curious || interesting == null) {
            idle(level, g, interesting);
            return;
        }
        long now = level.getGameTime();
        if (!interesting.equals(watching) || decideAt == 0) {
            watching = interesting;
            decideAt = now + THINK_TICKS;
            approachUntil = 0;
        }
        if (now >= decideAt) {
            decideAt = now + 100 + g.getRandom().nextInt(81);
            if (g.getRandom().nextInt(4) == 0) approachUntil = now + 100;
        }
        if (now >= approachUntil) ponderIfDue(g, now);
        if (now < approachUntil && level.getBlockEntity(watching) instanceof BlockEntityInfusionMatrix matrix) {
            if (matrix.isCrafting() || !TcGolem.hasCatalyst(level, matrix) || !TcGolem.approach(level, g, watching)) return;
            approachUntil = 0;
            TcGolem.click(level, matrix, g);
        }
    }

    // Waiting for permission is still idle time. Never inherit a random click
    // from a previous cycle without goggles or a monitor.
    private void idle(ServerLevel level, EntityThaumaturgeGolem g, BlockPos target) {
        watching = target;
        decideAt = 0;
        approachUntil = 0;
        ponderIfDue(g, level.getGameTime());
    }

    private void ponderIfDue(EntityThaumaturgeGolem g, long now) {
        if (now < nextPonder || !g.getNavigation().isDone()) return;
        nextPonder = now + 100 + g.getRandom().nextInt(81);
        TcGolem.ponder(g);
    }
}
