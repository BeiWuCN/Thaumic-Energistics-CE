package com.beiwu.thaumicenergistics_ce.mixin;

import com.beiwu.thaumicenergistics_ce.client.render.GolemGear;
import com.beiwu.thaumicenergistics_ce.client.GolemBackpackClientData;
import com.beiwu.thaumicenergistics_ce.compat.thaumaturge.TcGolem;
import com.leclowndu93150.thaumaturge.api.client.golems.GolemAccessoryAnchor;
import com.leclowndu93150.thaumaturge.api.golems.parts.GolemPartModel;
import com.leclowndu93150.thaumaturge.client.golem.*;
import com.leclowndu93150.thaumaturge.content.golem.EntityThaumaturgeGolem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = GolemRenderer.class, remap = false)
public abstract class GolemEquipmentMixin {
    @Unique private static final ModelPart tece$lenses = tece$makeLenses();

    @Unique private static float tece$ease(float tick, float begin, float end) {
        float u = Math.clamp((tick - begin) / (end - begin), 0F, 1F);
        return u * u * (3 - 2 * u);
    }

    @Unique private static void tece$ponder(ModelPart body, float t) {
        ModelPart head = body.getChild("head");
        ModelPart hand = body.getChild("right_arm");
        float glance = tece$ease(t, 5, 12) - tece$ease(t, 19, 25);
        float lift = tece$ease(t, 8, 15) - tece$ease(t, 24, 34);
        float wind = tece$ease(t, 18, 24) - tece$ease(t, 24, 29);
        float turn = tece$ease(t, 24, 31);
        float settle = tece$ease(t, 49, 57);
        float bounce = tece$ease(t, 29, 32) - tece$ease(t, 32, 36);
        float tail = tece$ease(t, 55, 58) - tece$ease(t, 58, 65);
        // The hand follows the glance. The body counters the fast turn, then catches up.
        head.yRot += 0.50F * glance - 0.32F * wind + 5.24F * turn + 1.0431853F * settle
                + 0.29F * bounce + 0.15F * tail;
        head.xRot += 0.55F * glance - 0.39F * (tece$ease(t, 33, 37) - settle);
        head.zRot += 0.17F * glance - 0.23F * wind + 0.16F * bounce - 0.09F * tail;
        body.yRot += 0.20F * wind - 0.24F * (tece$ease(t, 26, 33) - tece$ease(t, 34, 43));
        hand.xRot -= 0.43F * lift - 0.13F * bounce;
        hand.yRot -= 0.33F * lift;
    }

    @Unique private static ModelPart tece$makeLenses() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4, -4, -4, 8, 8, 8), net.minecraft.client.model.geom.PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 32).bakeRoot().getChild("head");
    }

    @Inject(method = "extractRenderState(Lcom/leclowndu93150/thaumaturge/content/golem/EntityThaumaturgeGolem;Lcom/leclowndu93150/thaumaturge/client/golem/GolemRenderState;F)V", at = @At("TAIL"))
    private void tece$extract(EntityThaumaturgeGolem g, GolemRenderState state, float partial, CallbackInfo ci) {
        var gear = (GolemGear) (Object) state;
        ItemStack cargo = GolemBackpackClientData.cargo(g);
        var hand = TcGolem.wandHand(g);
        boolean wand = hand != null && cargo.isEmpty();
        boolean goggles = TcGolem.goggles(g);
        gear.tece$set(goggles, wand, !cargo.isEmpty(),
                wand ? GolemBackpackClientData.ponderTime(g, partial) : -1);
        if (!wand && cargo.isEmpty()) return;
        ItemStack stack = wand ? g.getItemInHand(hand) : cargo;
        if (wand) {
            state.rightHandItemState.clear();
            state.leftHandItemState.clear();
        }
        state.holdingItem = !wand;
        state.heldItemIsBlock = stack.getItem() instanceof net.minecraft.world.item.BlockItem;
        net.minecraft.client.Minecraft.getInstance().getItemModelResolver().updateForLiving(
                state.heldItem, stack, wand ? ItemDisplayContext.THIRD_PERSON_RIGHT_HAND : ItemDisplayContext.FIXED, g);
    }

    @Inject(method = "submitParts", at = @At("HEAD"))
    private static void tece$pose(CopperGolemRig rig, GolemAccessoryRenderTable table, GolemRenderState state,
            PoseStack pose, net.minecraft.client.renderer.SubmitNodeCollector buffers, boolean xray, int color, CallbackInfo ci) {
        if (xray) return;
        var gear = (GolemGear) (Object) state;
        if (gear.tece$wand()) {
            var arm = rig.root().getChild("body").getChild("right_arm");
            arm.xRot = arm.xRot * 0.42F - 0.98F;
            if (gear.tece$ponder() >= 0) tece$ponder(rig.root().getChild("body"), gear.tece$ponder());
        } else if (gear.tece$transfer()) {
            var body = rig.root().getChild("body");
            var right = body.getChild("right_arm");
            var left = body.getChild("left_arm");
            right.xRot = left.xRot = -1.03F;
            right.yRot = -0.36F;
            left.yRot = 0.36F;
        }
    }

    @Inject(method = "submitParts", at = @At("TAIL"))
    private static void tece$render(CopperGolemRig rig, GolemAccessoryRenderTable table, GolemRenderState state,
            PoseStack pose, net.minecraft.client.renderer.SubmitNodeCollector buffers, boolean xray, int color, CallbackInfo ci) {
        if (xray) return;
        var gear = (GolemGear) (Object) state;
        if (gear.tece$goggles()) {
            pose.pushPose();
            rig.translateToAnchor(pose, GolemAccessoryAnchor.HEAD);
            pose.translate(0, 0.08F, 0);
            pose.scale(-1.32F, -1.04F, 1.32F);
            buffers.submitModelPart(tece$lenses, pose, net.minecraft.client.renderer.rendertype.RenderTypes.entityCutout(
                    net.minecraft.resources.Identifier.parse("thaumaturge:textures/entity/equipment/humanoid/goggles_revealing.png")),
                    state.lightCoords, OverlayTexture.NO_OVERLAY, null);
            pose.popPose();
        }
        if (gear.tece$wand()) {
            pose.pushPose();
            rig.translateToLimb(pose, GolemPartModel.AttachPoint.ARMS, GolemPartModel.LimbSide.RIGHT);
            // Thaumaturge has already moved to the palm and flipped the limb axes.
            pose.scale(-1, -1, 1);
            pose.mulPose(Axis.XP.rotationDegrees(-90));
            pose.mulPose(Axis.YP.rotationDegrees(180));
            pose.translate(0, 0, -0.75F / 16);
            state.heldItem.submit(pose, buffers, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
            pose.popPose();
        }
    }
}

