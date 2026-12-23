package com.qqhuaweisan.modpc.client;

import com.qqhuaweisan.modpc.ModPC;
import com.qqhuaweisan.modpc.ModPCContent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = ModPC.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ModPCClientEvents {
    private ModPCClientEvents() {}

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModPCContent.PC_CASE_ENTITY.get(), PCCaseRenderer::new);
        event.registerBlockEntityRenderer(ModPCContent.PC_FURNITURE_ENTITY.get(), PCMonitorRenderer::new);
    }
}
