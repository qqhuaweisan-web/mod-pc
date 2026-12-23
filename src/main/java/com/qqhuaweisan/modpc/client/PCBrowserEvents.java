package com.qqhuaweisan.modpc.client;

import com.qqhuaweisan.modpc.ModPC;
import com.qqhuaweisan.modpc.ModPCContent;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Client-only interaction hook for opening the monitor browser UI. */
@EventBusSubscriber(modid = ModPC.MOD_ID, value = Dist.CLIENT)
public final class PCBrowserEvents {
    private PCBrowserEvents() {}

    @SubscribeEvent
    public static void onMonitorRightClick(PlayerInteractEvent.RightClickBlock event) {
        if (!event.getLevel().isClientSide || event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!event.getLevel().getBlockState(event.getPos()).is(ModPCContent.ODYSSEY_MONITOR.get())) return;

        Minecraft.getInstance().setScreen(new PCBrowserScreen(event.getPos()));
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }
}
