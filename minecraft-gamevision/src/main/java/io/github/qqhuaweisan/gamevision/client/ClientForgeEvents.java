package io.github.qqhuaweisan.gamevision.client;

import io.github.qqhuaweisan.gamevision.GameVision;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = GameVision.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientForgeEvents {
    private static final String TRAINING_DUMMY_NAME = "GV Training Dummy";

    private ClientForgeEvents() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) return;

        while (ClientModEvents.OPEN_MENU.consumeClick()) {
            minecraft.setScreen(new GameVisionScreen());
        }
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES
                || !GameVisionConfig.dummyEspEnabled) return;

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) return;

        var camera = event.getCamera().getPosition();
        var poseStack = event.getPoseStack();
        var buffers = minecraft.renderBuffers().bufferSource();
        var lines = buffers.getBuffer(RenderType.lines());

        poseStack.pushPose();
        poseStack.translate(-camera.x, -camera.y, -camera.z);

        for (var entity : minecraft.level.entitiesForRendering()) {
            if (!(entity instanceof ArmorStand stand) || !stand.hasCustomName()) continue;
            if (!TRAINING_DUMMY_NAME.equals(stand.getCustomName().getString())) continue;
            if (minecraft.player.distanceTo(stand) > GameVisionConfig.maxDummyDistance) continue;

            AABB box = stand.getBoundingBox();
            LevelRenderer.renderLineBox(poseStack, lines, box, 0.20F, 0.82F, 1.0F, 0.95F);
        }

        poseStack.popPose();
        buffers.endBatch(RenderType.lines());
    }
}
