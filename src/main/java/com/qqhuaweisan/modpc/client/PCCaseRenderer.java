package com.qqhuaweisan.modpc.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.qqhuaweisan.modpc.PCCaseBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Map;

/**
 * Shows the installed parts on the visible glass/front plane of the chassis.
 * This is intentionally a first rendering pass; later passes can replace the
 * flat catalogue icons with dedicated baked component geometry and cable splines.
 */
public final class PCCaseRenderer implements BlockEntityRenderer<PCCaseBlockEntity> {
    public PCCaseRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(PCCaseBlockEntity pc, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        Map<String, String> parts = pc.getInstalledParts();
        if (parts.isEmpty()) return;

        poseStack.pushPose();
        // Render a clean, readable internal layout just behind the front window.
        poseStack.translate(0.5, 0.08, -0.012);
        renderPart(parts.get("motherboard"), 0.0, 0.36, 0.0, 0.72F, 0.0F,
                poseStack, buffers, packedLight);

        renderPart(parts.get("cpu"), 0.02, 0.51, -0.002, 0.20F, 0.0F,
                poseStack, buffers, packedLight);
        renderPart(parts.get("cpu_cooler"), 0.02, 0.51, -0.006, 0.29F, 0.0F,
                poseStack, buffers, packedLight);
        renderPart(parts.get("cpu_water_block"), 0.02, 0.51, -0.006, 0.25F, 0.0F,
                poseStack, buffers, packedLight);

        renderPart(parts.get("gpu"), 0.0, 0.15, -0.006, 0.50F, 90.0F,
                poseStack, buffers, packedLight);
        renderPart(parts.get("power_supply"), -0.22, -0.31, -0.006, 0.35F, 0.0F,
                poseStack, buffers, packedLight);
        renderPart(parts.get("nvme"), 0.10, 0.40, -0.009, 0.17F, 0.0F,
                poseStack, buffers, packedLight);
        renderPart(parts.get("ssd"), 0.22, -0.24, -0.006, 0.23F, 0.0F,
                poseStack, buffers, packedLight);
        renderPart(parts.get("hdd"), -0.22, -0.22, -0.006, 0.25F, 0.0F,
                poseStack, buffers, packedLight);

        for (int i = 1; i <= 4; i++) {
            String ram = parts.get("ram_" + i);
            if (ram == null && i == 1) ram = parts.get("ram");
            if (ram != null) {
                renderPart(ram, -0.22 + (i - 1) * 0.09, 0.40, -0.010, 0.12F, 0.0F,
                        poseStack, buffers, packedLight);
            }
        }

        float spin = pc.isPoweredOn() ? (System.currentTimeMillis() % 1800L) * 0.2F : 0.0F;
        renderFan(parts.get("fan_front"), -0.28, 0.05, spin, poseStack, buffers, packedLight);
        renderFan(parts.get("fan_rear"), 0.29, 0.05, spin, poseStack, buffers, packedLight);
        renderFan(parts.get("fan_top"), 0.0, 0.61, spin, poseStack, buffers, packedLight);
        poseStack.popPose();
    }

    private void renderFan(String id, double x, double y, float spin, PoseStack poseStack,
                           MultiBufferSource buffers, int light) {
        if (id == null) return;
        poseStack.pushPose();
        poseStack.translate(x, y, -0.018);
        poseStack.mulPose(Axis.ZP.rotationDegrees(spin));
        renderStack(id, 0.18F, poseStack, buffers, light);
        poseStack.popPose();
    }

    private void renderPart(String id, double x, double y, double z, float scale, float rotation,
                            PoseStack poseStack, MultiBufferSource buffers, int light) {
        if (id == null) return;
        poseStack.pushPose();
        poseStack.translate(x, y, z);
        poseStack.mulPose(Axis.ZP.rotationDegrees(rotation));
        renderStack(id, scale, poseStack, buffers, light);
        poseStack.popPose();
    }

    private void renderStack(String id, float scale, PoseStack poseStack,
                             MultiBufferSource buffers, int light) {
        Item item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("modpc", id));
        if (item == Items.AIR) return;
        poseStack.scale(scale, scale, scale);
        Minecraft.getInstance().getItemRenderer().renderStatic(
                new ItemStack(item), ItemDisplayContext.FIXED, light,
                OverlayTexture.NO_OVERLAY, poseStack, buffers,
                Minecraft.getInstance().level, 0);
    }
}
