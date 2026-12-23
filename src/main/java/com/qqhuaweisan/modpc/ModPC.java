package com.qqhuaweisan.modpc;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(ModPC.MOD_ID)
public final class ModPC {
    public static final String MOD_ID = "modpc";

    public ModPC(IEventBus modEventBus) {
        ModPCContent.ITEMS.register(modEventBus);
        ModPCContent.BLOCKS.register(modEventBus);
        ModPCContent.BLOCK_ENTITIES.register(modEventBus);
        ModPCContent.CREATIVE_TABS.register(modEventBus);
    }
}
