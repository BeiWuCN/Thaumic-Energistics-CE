package com.beiwu.thaumicenergistics_ce.integration.thaumaturge.focus;

import com.leclowndu93150.thaumaturge.TTIds;
import com.leclowndu93150.thaumaturge.api.spell.behavior.AbstractEffectBehavior;
import com.leclowndu93150.thaumaturge.api.spell.behavior.SpellBehaviorType;
import com.leclowndu93150.thaumaturge.api.spell.cast.CastContext;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellTarget;
import com.mojang.serialization.MapCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class FocusEffectAEWrench extends AbstractEffectBehavior {

    public static final Identifier KEY = TTIds.rl("aewrench");

    public static final MapCodec<FocusEffectAEWrench> CODEC = MapCodec.unit(new FocusEffectAEWrench());

    private static final double REACH = 24.0;

    @Override
    public SpellBehaviorType<?> type() {
        return FocusElements.AEWRENCH_BEHAVIOR.get();
    }

    @Override
    protected boolean widens() {
        return false;
    }

    @Override
    protected void apply(CastContext ctx, SpellTarget target, float power, int index) {
        if (!(ctx.caster() instanceof Player player)) {
            return;
        }

        BlockHitResult hit = target.block().orElse(null);
        if (hit == null) {
            hit = rayTrace(player, ctx.level());
        }
        if (hit == null) {
            return;
        }


        if (!AEWrench.use(player, ctx.level(), InteractionHand.MAIN_HAND, hit)) {
            return;
        }

        AEWrenchActions.effect(ctx.level(), player, hit);
    }

    private static @Nullable BlockHitResult rayTrace(Player player, ServerLevel level) {
        Vec3 eye = player.getEyePosition(1.0F);
        Vec3 end = eye.add(player.getLookAngle().scale(REACH));
        BlockHitResult result =
                level.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        return result.getType() == HitResult.Type.BLOCK ? result : null;
    }
}
