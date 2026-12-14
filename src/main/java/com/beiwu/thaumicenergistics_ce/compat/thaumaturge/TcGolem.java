package com.beiwu.thaumicenergistics_ce.compat.thaumaturge;

import com.leclowndu93150.thaumaturge.api.golems.GolemDispatch;
import com.leclowndu93150.thaumaturge.content.golem.EntityThaumaturgeGolem;
import com.beiwu.thaumicenergistics_ce.registry.TECEItems;
import com.beiwu.thaumicenergistics_ce.mixin.InfusionMatrixJobAccessor;
import com.leclowndu93150.thaumaturge.registry.TTItems;
import com.leclowndu93150.thaumaturge.content.infusion.BlockEntityInfusionMatrix;
import com.leclowndu93150.thaumaturge.content.infusion.InfusionRecipeMatcher;
import net.minecraft.core.BlockPos;
import com.leclowndu93150.thaumaturge.content.infusion.BlockEntityPedestal;
import com.beiwu.thaumicenergistics_ce.integration.thaumaturge.golem.GolemBackpackHandler;
import com.beiwu.thaumicenergistics_ce.integration.thaumaturge.golem.GolemWirelessLink;
import com.beiwu.thaumicenergistics_ce.network.GolemBackpackPayload;
import net.neoforged.neoforge.network.PacketDistributor;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public final class TcGolem {
    private TcGolem() {}

    public static boolean hasActiveJob(EntityThaumaturgeGolem golem) {
        return golem.getTask() != null;
    }

    public static boolean hasPendingDelivery(EntityThaumaturgeGolem golem, ItemStack stack) {
        // The provider can post the delivery leg after pickup and before the golem claims it.
        for (var order : GolemDispatch.supplyQueue(golem.level())) {
            var task = order.servingTask();
            if (!order.isSpent() && task != null && task.data() > 0 && !task.isEnded() && !task.isSuspended()
                    && (task.assignedGolem() == null || task.assignedGolem().equals(golem.getUUID()))
                    && golem.isWithinRestriction(task.origin().pos())
                    && ItemStack.isSameItemSameComponents(stack, order.wanted())) {
                return true;
            }
        }
        return false;
    }

    public static Class<EntityThaumaturgeGolem> type() {
        return EntityThaumaturgeGolem.class;
    }

    public static boolean isTool(ItemStack stack) {
        return TcWand.holdsFocus(stack, TECEItems.FOCUS_AEWRENCH.get());
    }

    public static boolean isGoggles(ItemStack stack) {
        return stack.is(TTItems.GOGGLES_REVEALING.get());
    }

    public static boolean goggles(EntityThaumaturgeGolem golem) {
        return golem.getItemBySlot(EquipmentSlot.HEAD).is(TTItems.GOGGLES_REVEALING.get());
    }

    public static boolean inRange(EntityThaumaturgeGolem golem, BlockPos pos) {
        return golem.isWithinRestriction(pos);
    }

    public static InteractionHand wandHand(EntityThaumaturgeGolem golem) {
        if (isTool(golem.getMainHandItem())) return InteractionHand.MAIN_HAND;
        if (isTool(golem.getOffhandItem())) return InteractionHand.OFF_HAND;
        return null;
    }

    public static boolean hasCatalyst(ServerLevel level, BlockEntityInfusionMatrix matrix) {
        return !matrix.isCrafting() && !TcInfusion.centerIngredient(level, matrix.getBlockPos()).isEmpty();
    }

    private static ServerPlayer owner(ServerLevel level, EntityThaumaturgeGolem g) {
        return g.ownerIdentity().map(level::getPlayerByUUID)
                .filter(ServerPlayer.class::isInstance).map(ServerPlayer.class::cast)
                .filter(p -> p.isAlive() && !p.isSpectator()).orElse(null);
    }

    public static void signal(EntityThaumaturgeGolem g, BlockPos pos) {
        g.getLookControl().setLookAt(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
    }

    public static void ponder(EntityThaumaturgeGolem g) {
        PacketDistributor.sendToPlayersTrackingEntity(g, new GolemBackpackPayload(g.getId(),
                GolemBackpackPayload.STATUS_PONDER, 0));
    }

    public static boolean approach(ServerLevel level, EntityThaumaturgeGolem g, BlockPos pos) {
        var navigation = g.getNavigation();
        var feet = g.blockPosition();
        if (Math.abs(feet.getX() - pos.getX()) <= 2 && Math.abs(feet.getY() - pos.getY()) <= 2
                && Math.abs(feet.getZ() - pos.getZ()) <= 2) return true;
        if (!navigation.isDone()) return false;
        // One bounded multi-target search, never a separate path per block.
        var targets = new java.util.HashSet<BlockPos>();
        for (var p : BlockPos.betweenClosed(pos.offset(-2, -2, -2), pos.offset(2, 2, 2))) {
            if (level.hasChunkAt(p) && level.getBlockState(p).getCollisionShape(level, p).isEmpty()
                    && level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP)) {
                targets.add(p.immutable());
            }
        }
        if (!targets.isEmpty()) {
            var path = navigation.createPath(targets, 0);
            if (path != null && path.canReach()) {
                var target = path.getTarget();
                if (target.distSqr(g.blockPosition()) <= 2) {
                    g.getMoveControl().setWantedPosition(target.getX() + 0.5, target.getY(), target.getZ() + 0.5, 1.0);
                } else {
                    navigation.moveTo(path, 1.0);
                }
            }
        }
        return false;
    }

    public static boolean click(ServerLevel level, BlockEntityInfusionMatrix matrix, EntityThaumaturgeGolem g) {
        var hand = wandHand(g);
        if (hand == null || hasActiveJob(g) || g.isNoAi()) return false;
        var player = owner(level, g);
        if (player == null || !player.mayBuild() || !level.mayInteract(player, matrix.getBlockPos())) return false;
        var input = ((InfusionMatrixJobAccessor) (Object) matrix).tece$stagedInput(level);
        var match = InfusionRecipeMatcher.find(level, player, input);
        if (match == null ? goggles(g) : match.locked()) return false;
        if (!approach(level, g, matrix.getBlockPos())) return true;
        signal(g, matrix.getBlockPos());
        g.swingArm();
        matrix.onCasterRightClick(level, g.getItemInHand(hand), player, matrix.getBlockPos(), Direction.UP, hand);
        if (matrix.isCrafting()) STARTERS.put(matrix, g.getUUID());
        return true;
    }


    private static final java.util.WeakHashMap<BlockEntityInfusionMatrix, java.util.UUID> STARTERS =
            new java.util.WeakHashMap<>();

    public static void clearStarter(BlockEntityInfusionMatrix matrix) {
        STARTERS.remove(matrix);
    }

    public static void completed(com.leclowndu93150.thaumaturge.api.infusion.InfusionCraftedEvent event) {
        var level = event.getLevel();
        var pos = event.getMatrixPos();
        if (!(level.getBlockEntity(pos) instanceof BlockEntityInfusionMatrix matrix)) return;
        var id = STARTERS.remove(matrix);
        if (id == null) return;
        // Thaumaturge posts the event before the pedestal receives the final, possibly modified result.
        var server = level.getServer();
        server.tell(new net.minecraft.server.TickTask(server.getTickCount(), () -> {
            if (!level.hasChunkAt(pos) || level.getBlockEntity(pos) != matrix || matrix.isCrafting()
                    || !(level.getEntity(id) instanceof EntityThaumaturgeGolem g) || !g.isAlive()
                    || !inRange(g, pos) || wandHand(g) == null
                    || !(level.getBlockEntity(pos.below(2)) instanceof BlockEntityPedestal pedestal)) return;
            var stack = pedestal.getItem();
            if (stack.isEmpty() || !ItemStack.matches(stack, event.getResult())) return;
            var link = GolemBackpackHandler.getLink(g);
            if (link == null) return;
            var network = GolemWirelessLink.open(g, link);
            if (network == null) return;
            var rest = stack.copy();
            if (network.insert(rest, rest.getCount()) == 0) return;
            var display = stack.copyWithCount(1);
            pedestal.setItem(rest);
            g.swingArm();
            PacketDistributor.sendToPlayersTrackingEntity(g, new GolemBackpackPayload(g.getId(),
                    GolemBackpackPayload.STATUS_TRANSFER, GolemBackpackHandler.getSkin(g).ordinal(), display));
        }));
    }

}
