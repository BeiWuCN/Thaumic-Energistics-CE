package com.beiwu.thaumicenergistics_ce.client.render.bubble;

import com.beiwu.thaumicenergistics_ce.client.render.bubble.BubbleCells.ItemCell;
import com.leclowndu93150.thaumaturge.api.client.AspectRendering;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.leclowndu93150.thaumaturge.client.render.aspect.AspectTagRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import com.beiwu.thaumicenergistics_ce.blockentity.occultmonitor.BlockEntityOccultMonitor;
import com.beiwu.thaumicenergistics_ce.client.render.bubble.BubbleCells.Cell;
import com.beiwu.thaumicenergistics_ce.client.render.bubble.BubbleCells.ChipCell;
import com.beiwu.thaumicenergistics_ce.client.render.bubble.BubbleCells.TextCell;

public class OccultMonitorBubbleRenderer
        implements BlockEntityRenderer<BlockEntityOccultMonitor, OccultMonitorBubbleRenderState> {

    private static final double HEIGHT = 1.07;

    private static final float SCALE = 0.0125F;
    private static final float MAX_PANEL_HEIGHT = 1.55F;
    // Positive local Z brings the textured quad toward the camera, clear of the translucent panel.
    private static final float CHIP_Z = 0.5F;

    private static final float PADDING_X = 7.0F;
    private static final float PADDING_Y = 6.0F;

    private static final int CULL_RANGE = 10;

    private static final int SEE_THROUGH_TEXT = 553648127;

    private final BubbleCells cells = new BubbleCells();

    public OccultMonitorBubbleRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public OccultMonitorBubbleRenderState createRenderState() {
        return new OccultMonitorBubbleRenderState();
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public AABB getRenderBoundingBox(BlockEntityOccultMonitor monitor) {
        // The billboard extends above and beside the monitor as the camera turns.
        return new AABB(monitor.getBlockPos()).inflate(2.5);
    }

    @Override
    public int getViewDistance() {
        return CULL_RANGE;
    }

    @Override
    public boolean shouldRender(BlockEntityOccultMonitor monitor, Vec3 cameraPos) {
        return Vec3.atCenterOf(monitor.getBlockPos()).distanceToSqr(cameraPos) <= CULL_RANGE * CULL_RANGE;
    }

    @Override
    public void extractRenderState(
            BlockEntityOccultMonitor monitor,
            OccultMonitorBubbleRenderState state,
            float partialTick,
            Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(monitor, state, partialTick, cameraPosition, breakProgress);
        state.rows = null;

        if (!monitor.bubbleReady()) {
            return;
        }
        Font font = Minecraft.getInstance().font;
        List<List<Cell>> rows = cells.rowsFor(font, monitor);
        if (rows.isEmpty()) {
            return;
        }

        float width = 0;
        float height = 0;
        for (List<Cell> row : rows) {
            width = Math.max(width, BubbleCells.rowWidth(font, row));
            height += BubbleCells.rowHeight(row);
        }
        state.rows = rows;
        state.panelWidth = width + PADDING_X * 2;
        state.panelHeight = height + PADDING_Y * 2;
    }

    @Override
    public void submit(
            OccultMonitorBubbleRenderState state,
            PoseStack pose,
            SubmitNodeCollector collector,
            CameraRenderState camera) {
        List<List<Cell>> rows = state.rows;
        if (rows == null) {
            return;
        }
        Font font = Minecraft.getInstance().font;

        pose.pushPose();
        pose.translate(0.5, HEIGHT, 0.5);
        pose.mulPose(camera.orientation);
        float scale = Math.min(SCALE, MAX_PANEL_HEIGHT / state.panelHeight);
        pose.scale(scale, -scale, scale);

        float left = -state.panelWidth / 2.0F;
        float top = -state.panelHeight;
        RoundedPanel.submit(collector, pose, left, top, left + state.panelWidth, top + state.panelHeight);

        float contentTop = top + PADDING_Y;
        float y = contentTop;
        for (List<Cell> row : rows) {
            float rowWidth = BubbleCells.rowWidth(font, row);
            float x = -rowWidth / 2.0F;
            float textY = y + (BubbleCells.rowHeight(row) - font.lineHeight) / 2.0F;
            for (Cell cell : row) {
                drawCell(pose, collector, font, cell, x, y, textY, true);
                x += BubbleCells.stride(font, cell);
            }
            y += BubbleCells.rowHeight(row);
        }
        y = contentTop;
        for (List<Cell> row : rows) {
            float rowWidth = BubbleCells.rowWidth(font, row);
            float x = -rowWidth / 2.0F;
            float textY = y + (BubbleCells.rowHeight(row) - font.lineHeight) / 2.0F;
            for (Cell cell : row) {
                if (cell instanceof TextCell text) {
                    drawText(pose, collector, text.text(), x, textY, false);
                }
                x += BubbleCells.stride(font, cell);
            }
            y += BubbleCells.rowHeight(row);
        }
        pose.popPose();
    }

    private static void drawCell(
            PoseStack pose,
            SubmitNodeCollector collector,
            Font font,
            Cell cell,
            float x,
            float rowTop,
            float textY,
            boolean solid) {
        switch (cell) {
            case TextCell text -> drawText(pose, collector, text.text(), x, textY, solid);
            case ItemCell item -> {
                pose.pushPose();
                float size = item.size();
                // Keep GUI models in front of the panel and minimize perspective distortion.
                pose.translate(x + size / 2.0F, rowTop + size / 2.0F, CHIP_Z + 1.0F);
                pose.scale(size, -size, size);
                pose.last().pose().scale(1.0F, 1.0F, 1.0F / 16.0F);
                item.icon().submit(pose, collector, 0x00F000F0,
                        net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, 0);
                pose.popPose();
            }
            case ChipCell chip -> {
                float size = BubbleCells.CHIP;
                pose.pushPose();
                pose.translate(x + size / 2.0F, rowTop + size / 2.0F, CHIP_Z);
                pose.scale(size, -size, 1.0F);
                var aspect = chip.aspect();
                if (aspect == null) {
                    collector.submitCustomGeometry(
                            pose,
                            AspectRendering.missingRenderType(AspectRendering.BlendMode.ALPHA),
                            (entry, buffer) -> AspectRendering.renderMissingQuad(
                                    entry, buffer, 1.0F, LightCoordsUtil.FULL_BRIGHT));
                    pose.popPose();
                    return;
                }
                // The monitor identifies recipe essentia even before the player discovers it.
                var renderType = RenderTypes.text(aspect.value().texture());
                int color = AspectTagRenderer.colorOf(aspect.value(), 1.0F, false);
                collector.submitCustomGeometry(pose, renderType,
                        (entry, buffer) -> drawIcon(entry, buffer, color));
                pose.popPose();
            }
        }
    }

    private static void drawIcon(PoseStack.Pose pose, VertexConsumer vertices, int color) {
        iconCorner(pose, vertices, -0.5F, -0.5F, 0.0F, 1.0F, color);
        iconCorner(pose, vertices, 0.5F, -0.5F, 1.0F, 1.0F, color);
        iconCorner(pose, vertices, 0.5F, 0.5F, 1.0F, 0.0F, color);
        iconCorner(pose, vertices, -0.5F, 0.5F, 0.0F, 0.0F, color);
    }

    private static void iconCorner(PoseStack.Pose pose, VertexConsumer vertices,
            float x, float y, float u, float v, int color) {
        vertices.addVertex(pose.pose(), x, y, 0).setColor(color).setUv(u, v)
                .setLight(LightCoordsUtil.FULL_BRIGHT);
    }

    private static void drawText(
            PoseStack pose,
            SubmitNodeCollector collector,
            Component text,
            float x,
            float y,
            boolean solid) {
        collector.submitText(
                pose,
                x,
                y,
                text.getVisualOrderText(),
                true,
                solid ? Font.DisplayMode.NORMAL : Font.DisplayMode.SEE_THROUGH,
                LightCoordsUtil.FULL_BRIGHT,
                solid ? 0xFFFFFFFF : SEE_THROUGH_TEXT,
                0,
                0);
    }
}
