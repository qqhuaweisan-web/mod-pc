package com.qqhuaweisan.modpc;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

public final class ModPCContent {
    private ModPCContent() {}

    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(ModPC.MOD_ID);
    public static final DeferredRegister.Blocks BLOCKS =
            DeferredRegister.createBlocks(ModPC.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ModPC.MOD_ID);

    public static final DeferredHolder<Block, Block> PC_CASE = BLOCKS.register(
            "pc_case",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY)
                    .strength(3.0F)
                    .requiresCorrectToolForDrops())
    );

    public static final DeferredHolder<Item, BlockItem> PC_CASE_ITEM = ITEMS.register(
            "pc_case",
            () -> new BlockItem(PC_CASE.get(), new Item.Properties())
    );

    public static final DeferredHolder<Item, Item> MOTHERBOARD = part("motherboard");
    public static final DeferredHolder<Item, Item> CPU = part("cpu");
    public static final DeferredHolder<Item, Item> GPU = part("gpu");
    public static final DeferredHolder<Item, Item> RAM = part("ram");
    public static final DeferredHolder<Item, Item> SSD = part("ssd");
    public static final DeferredHolder<Item, Item> POWER_SUPPLY = part("power_supply");
    public static final DeferredHolder<Item, Item> CPU_COOLER = part("cpu_cooler");
    public static final DeferredHolder<Item, Item> FAN = part("fan");

    // PC peripherals: these are separate inventory items, not decorative labels.
    public static final DeferredHolder<Item, Item> MONITOR = part("monitor");
    public static final DeferredHolder<Item, Item> KEYBOARD = part("keyboard");
    public static final DeferredHolder<Item, Item> MOUSE = part("mouse");

    private static DeferredHolder<Item, Item> part(String name) {
        return ITEMS.registerSimpleItem(name);
    }

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> PC_TAB =
            CREATIVE_TABS.register("pc_parts", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.modpc"))
                    .icon(() -> new ItemStack(PC_CASE_ITEM.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(PC_CASE_ITEM.get());
                        output.accept(MOTHERBOARD.get());
                        output.accept(CPU.get());
                        output.accept(GPU.get());
                        output.accept(RAM.get());
                        output.accept(SSD.get());
                        output.accept(POWER_SUPPLY.get());
                        output.accept(CPU_COOLER.get());
                        output.accept(FAN.get());
                        output.accept(MONITOR.get());
                        output.accept(KEYBOARD.get());
                        output.accept(MOUSE.get());
                    })
                    .build());
}
