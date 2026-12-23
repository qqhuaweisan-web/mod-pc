package com.qqhuaweisan.modpc.client;

import com.cinemamod.mcef.MCEFBrowser;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.AABB;
import com.qqhuaweisan.modpc.PCFurnitureBlockEntity;

/** Draws the live Chromium framebuffer on the Odyssey monitor's front panel. */
public final class PCMonitorRenderer implements BlockEntityRenderer<PCFurnitureBlockEntity> {
    public PCMonitorRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public AABB getRenderBoundingBox(PCFurnitureBlockEntity entity) {
        return new AABB(entity.getBlockPos()).inflate(1.0);
    }

    @Override
    public void render(PCFurnitureBlockEntity entity, float partialTick,
                       com.mojang.blaze3d.vertex.PoseStack poseStack,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        if (!PCBrowserManager.belongsTo(entity.getBlockPos())) return;
        MCEFBrowser browser = PCBrowserManager.current();
        if (browser == null || browser.getRenderer().getTextureID() == 0) return;

        poseStack.pushPose();
        poseStack.translate(0.5, 0.70, 0.438);
        poseStack.scale(0.82f, 0.48f, 1.0f);
        RenderSystem.disableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, browser.getRenderer().getTextureID());
        BufferBuilder builder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        builder.addVertex(poseStack.last().pose(), -0.5f, -0.5f, 0).setUv(0, 1).setColor(255, 255, 255, 255);
        builder.addVertex(poseStack.last().pose(), 0.5f, -0.5f, 0).setUv(1, 1).setColor(255, 255, 255, 255);
        builder.addVertex(poseStack.last().pose(), 0.5f, 0.5f, 0).setUv(1, 0).setColor(255, 255, 255, 255);
        builder.addVertex(poseStack.last().pose(), -0.5f, 0.5f, 0).setUv(0, 0).setColor(255, 255, 255, 255);
        BufferUploader.drawWithShader(builder.buildOrThrow());
        RenderSystem.setShaderTexture(0, 0);
        RenderSystem.enableCull();
        poseStack.popPose();
    }
}
