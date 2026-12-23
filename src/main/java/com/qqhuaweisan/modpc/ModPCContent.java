package com.qqhuaweisan.modpc;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

public final class ModPCContent {
    private ModPCContent() {}

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ModPC.MOD_ID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ModPC.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ModPC.MOD_ID);

    // Three selectable chassis. All share the same assembly and cable logic.
    public static final DeferredHolder<Block, Block> PC_CASE = BLOCKS.register("pc_case", PCCaseBlock::new);
    public static final DeferredHolder<Block, Block> PC_CASE_COMPACT =
            BLOCKS.register("pc_case_compact", PCCaseBlock::new);
    public static final DeferredHolder<Block, Block> PC_CASE_SHOWCASE =
            BLOCKS.register("pc_case_showcase", PCCaseBlock::new);

    public static final DeferredHolder<Block, Block> ODYSSEY_MONITOR = BLOCKS.register("odyssey_monitor", () -> new PCFurnitureBlock(PCFurnitureBlock.Kind.MONITOR));
    public static final DeferredHolder<Block, Block> GAMING_CHAIR = BLOCKS.register("gaming_chair", () -> new PCFurnitureBlock(PCFurnitureBlock.Kind.CHAIR));
    public static final DeferredHolder<Block, Block> DESK_KEYBOARD = BLOCKS.register("desk_keyboard", () -> new PCFurnitureBlock(PCFurnitureBlock.Kind.KEYBOARD));
    public static final DeferredHolder<Block, Block> DESK_MOUSE = BLOCKS.register("desk_mouse", () -> new PCFurnitureBlock(PCFurnitureBlock.Kind.MOUSE));

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ModPC.MOD_ID);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PCCaseBlockEntity>> PC_CASE_ENTITY =
            BLOCK_ENTITIES.register("pc_case", () -> BlockEntityType.Builder.of(
                    PCCaseBlockEntity::new, PC_CASE.get(), PC_CASE_COMPACT.get(), PC_CASE_SHOWCASE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PCFurnitureBlockEntity>> PC_FURNITURE_ENTITY =
            BLOCK_ENTITIES.register("pc_furniture", () -> BlockEntityType.Builder.of(
                    PCFurnitureBlockEntity::new, ODYSSEY_MONITOR.get()).build(null));

    public static final DeferredHolder<Item, BlockItem> PC_CASE_ITEM = caseItem("pc_case", PC_CASE);
    public static final DeferredHolder<Item, BlockItem> PC_CASE_COMPACT_ITEM = caseItem("pc_case_compact", PC_CASE_COMPACT);
    public static final DeferredHolder<Item, BlockItem> PC_CASE_SHOWCASE_ITEM = caseItem("pc_case_showcase", PC_CASE_SHOWCASE);
    public static final DeferredHolder<Item, BlockItem> ODYSSEY_MONITOR_ITEM = furnitureItem("odyssey_monitor", ODYSSEY_MONITOR);
    public static final DeferredHolder<Item, BlockItem> GAMING_CHAIR_ITEM = furnitureItem("gaming_chair", GAMING_CHAIR);
    public static final DeferredHolder<Item, BlockItem> DESK_KEYBOARD_ITEM = furnitureItem("desk_keyboard", DESK_KEYBOARD);
    public static final DeferredHolder<Item, BlockItem> DESK_MOUSE_ITEM = furnitureItem("desk_mouse", DESK_MOUSE);

    private static DeferredHolder<Item, BlockItem> caseItem(String name, DeferredHolder<Block, Block> block) {
        return ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
    }

    private static DeferredHolder<Item, BlockItem> furnitureItem(String name, DeferredHolder<Block, Block> block) {
        return ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
    }

    public static final DeferredHolder<Item, Item> MOTHERBOARD = part("motherboard");
    public static final DeferredHolder<Item, Item> MOTHERBOARD_INTEL_LGA1851 = part("motherboard_intel_lga1851");
    public static final DeferredHolder<Item, Item> MOTHERBOARD_AMD_AM5 = part("motherboard_amd_am5");
    public static final DeferredHolder<Item, Item> MOTHERBOARD_AMD_AM4 = part("motherboard_amd_am4");
    public static final DeferredHolder<Item, Item> CPU = part("cpu");
    public static final DeferredHolder<Item, Item> CPU_INTEL_LGA1851 = part("cpu_intel_lga1851");
    public static final DeferredHolder<Item, Item> CPU_AMD_AM5 = part("cpu_amd_am5");
    public static final DeferredHolder<Item, Item> CPU_AMD_AM4 = part("cpu_amd_am4");
    public static final DeferredHolder<Item, Item> GPU = part("gpu");
    public static final DeferredHolder<Item, Item> GPU_RTX_4060 = part("gpu_rtx_4060");
    public static final DeferredHolder<Item, Item> GPU_RTX_4070_SUPER = part("gpu_rtx_4070_super");
    public static final DeferredHolder<Item, Item> GPU_RTX_4080_SUPER = part("gpu_rtx_4080_super");
    public static final DeferredHolder<Item, Item> GPU_RTX_5090 = part("gpu_rtx_5090");
    public static final DeferredHolder<Item, Item> GPU_RX_7800_XT = part("gpu_rx_7800_xt");
    public static final DeferredHolder<Item, Item> GPU_RX_7900_XTX = part("gpu_rx_7900_xtx");
    public static final DeferredHolder<Item, Item> GPU_RADEON_HIGH_END = part("gpu_radeon_high_end");
    public static final DeferredHolder<Item, Item> RAM = part("ram");
    public static final DeferredHolder<Item, Item> RAM_DDR4 = part("ram_ddr4");
    public static final DeferredHolder<Item, Item> RAM_DDR5 = part("ram_ddr5");
    public static final DeferredHolder<Item, Item> SSD = part("ssd");
    public static final DeferredHolder<Item, Item> SSD_NVME_M2 = part("ssd_nvme_m2");
    public static final DeferredHolder<Item, Item> HDD_3_5 = part("hdd_3_5");
    public static final DeferredHolder<Item, Item> POWER_SUPPLY = part("power_supply");
    public static final DeferredHolder<Item, Item> POWER_SUPPLY_550W = part("power_supply_550w");
    public static final DeferredHolder<Item, Item> POWER_SUPPLY_650W = part("power_supply_650w");
    public static final DeferredHolder<Item, Item> POWER_SUPPLY_750W = part("power_supply_750w");
    public static final DeferredHolder<Item, Item> POWER_SUPPLY_850W = part("power_supply_850w");
    public static final DeferredHolder<Item, Item> POWER_SUPPLY_1000W = part("power_supply_1000w");
    public static final DeferredHolder<Item, Item> POWER_SUPPLY_1600W = part("power_supply_1600w");
    public static final DeferredHolder<Item, Item> CPU_COOLER = part("cpu_cooler");
    public static final DeferredHolder<Item, Item> CPU_AIO_240 = part("cpu_aio_240");
    public static final DeferredHolder<Item, Item> CPU_AIO_360 = part("cpu_aio_360");
    public static final DeferredHolder<Item, Item> FAN = part("fan");
    public static final DeferredHolder<Item, Item> FAN_120 = part("fan_120");
    public static final DeferredHolder<Item, Item> FAN_140 = part("fan_140");
    public static final DeferredHolder<Item, Item> RADIATOR = part("radiator");
    public static final DeferredHolder<Item, Item> WATER_PUMP = part("water_pump");
    public static final DeferredHolder<Item, Item> CPU_WATER_BLOCK = part("cpu_water_block");
    public static final DeferredHolder<Item, Item> GPU_WATER_BLOCK = part("gpu_water_block");
    public static final DeferredHolder<Item, Item> COOLANT_RESERVOIR = part("coolant_reservoir");
    public static final DeferredHolder<Item, Item> COOLANT_TUBE = part("coolant_tube");
    public static final DeferredHolder<Item, Item> COOLANT_FITTING = part("coolant_fitting");
    public static final DeferredHolder<Item, Item> THERMAL_PASTE = part("thermal_paste");

    public static final DeferredHolder<Item, Item> CABLE_ATX_24_PIN = part("cable_atx_24_pin");
    public static final DeferredHolder<Item, Item> CABLE_EPS_8_PIN = part("cable_eps_8_pin");
    public static final DeferredHolder<Item, Item> CABLE_PCIE_8_PIN = part("cable_pcie_8_pin");
    public static final DeferredHolder<Item, Item> CABLE_12V_2X6 = part("cable_12v_2x6");
    public static final DeferredHolder<Item, Item> CABLE_SATA_POWER = part("cable_sata_power");
    public static final DeferredHolder<Item, Item> CABLE_SATA_DATA = part("cable_sata_data");
    public static final DeferredHolder<Item, Item> CABLE_FAN_PWM = part("cable_fan_pwm");
    public static final DeferredHolder<Item, Item> CABLE_ARGB = part("cable_argb");
    public static final DeferredHolder<Item, Item> CABLE_FRONT_PANEL = part("cable_front_panel");
    public static final DeferredHolder<Item, Item> CABLE_USB_3 = part("cable_usb_3");
    public static final DeferredHolder<Item, Item> CABLE_HD_AUDIO = part("cable_hd_audio");

    public static final DeferredHolder<Item, Item> MONITOR = part("monitor");
    public static final DeferredHolder<Item, Item> KEYBOARD = part("keyboard");
    public static final DeferredHolder<Item, Item> MOUSE = part("mouse");

    private static DeferredHolder<Item, Item> part(String name) {
        return ITEMS.registerSimpleItem(name);
    }

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> PC_TAB =
            CREATIVE_TABS.register("pc_parts", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.modpc"))
                    .icon(() -> new ItemStack(PC_CASE_SHOWCASE_ITEM.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(PC_CASE_ITEM.get());
                        output.accept(PC_CASE_COMPACT_ITEM.get());
                        output.accept(PC_CASE_SHOWCASE_ITEM.get());
                        output.accept(ODYSSEY_MONITOR_ITEM.get());
                        output.accept(GAMING_CHAIR_ITEM.get());
                        output.accept(DESK_KEYBOARD_ITEM.get());
                        output.accept(DESK_MOUSE_ITEM.get());
                        output.accept(MOTHERBOARD.get());
                        output.accept(MOTHERBOARD_INTEL_LGA1851.get());
                        output.accept(MOTHERBOARD_AMD_AM5.get());
                        output.accept(MOTHERBOARD_AMD_AM4.get());
                        output.accept(CPU.get());
                        output.accept(CPU_INTEL_LGA1851.get());
                        output.accept(CPU_AMD_AM5.get());
                        output.accept(CPU_AMD_AM4.get());
                        output.accept(GPU.get());
                        output.accept(GPU_RTX_4060.get());
                        output.accept(GPU_RTX_4070_SUPER.get());
                        output.accept(GPU_RTX_4080_SUPER.get());
                        output.accept(GPU_RTX_5090.get());
                        output.accept(GPU_RX_7800_XT.get());
                        output.accept(GPU_RX_7900_XTX.get());
                        output.accept(GPU_RADEON_HIGH_END.get());
                        output.accept(RAM.get());
                        output.accept(RAM_DDR4.get());
                        output.accept(RAM_DDR5.get());
                        output.accept(SSD.get());
                        output.accept(SSD_NVME_M2.get());
                        output.accept(HDD_3_5.get());
                        output.accept(POWER_SUPPLY.get());
                        output.accept(POWER_SUPPLY_550W.get());
                        output.accept(POWER_SUPPLY_650W.get());
                        output.accept(POWER_SUPPLY_750W.get());
                        output.accept(POWER_SUPPLY_850W.get());
                        output.accept(POWER_SUPPLY_1000W.get());
                        output.accept(POWER_SUPPLY_1600W.get());
                        output.accept(CPU_COOLER.get());
                        output.accept(CPU_AIO_240.get());
                        output.accept(CPU_AIO_360.get());
                        output.accept(FAN.get());
                        output.accept(FAN_120.get());
                        output.accept(FAN_140.get());
                        output.accept(RADIATOR.get());
                        output.accept(WATER_PUMP.get());
                        output.accept(CPU_WATER_BLOCK.get());
                        output.accept(GPU_WATER_BLOCK.get());
                        output.accept(COOLANT_RESERVOIR.get());
                        output.accept(COOLANT_TUBE.get());
                        output.accept(COOLANT_FITTING.get());
                        output.accept(THERMAL_PASTE.get());
                        output.accept(CABLE_ATX_24_PIN.get());
                        output.accept(CABLE_EPS_8_PIN.get());
                        output.accept(CABLE_PCIE_8_PIN.get());
                        output.accept(CABLE_12V_2X6.get());
                        output.accept(CABLE_SATA_POWER.get());
                        output.accept(CABLE_SATA_DATA.get());
                        output.accept(CABLE_FAN_PWM.get());
                        output.accept(CABLE_ARGB.get());
                        output.accept(CABLE_FRONT_PANEL.get());
                        output.accept(CABLE_USB_3.get());
                        output.accept(CABLE_HD_AUDIO.get());
                        output.accept(MONITOR.get());
                        output.accept(KEYBOARD.get());
                        output.accept(MOUSE.get());
                    }).build());
}
