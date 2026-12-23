package com.qqhuaweisan.modpc;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public final class PCCaseBlock extends BaseEntityBlock {
    public static final MapCodec<PCCaseBlock> CODEC = MapCodec.unit(PCCaseBlock::new);
    public static final BooleanProperty POWERED = BooleanProperty.create("powered");

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    public PCCaseBlock() {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY)
                .strength(3.0F).requiresCorrectToolForDrops());
        registerDefaultState(stateDefinition.any().setValue(POWERED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        builder.add(POWERED);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PCCaseBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
            BlockPos pos, Player player, net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof PCCaseBlockEntity pc)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        String cable = cableId(stack);
        String part = partSlot(stack);
        if (cable == null && part == null) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        double x = hit.getLocation().x - pos.getX();
        double y = hit.getLocation().y - pos.getY();
        double z = hit.getLocation().z - pos.getZ();
        if ("fan".equals(part)) {
            part = fanSlot(hit.getDirection(), x, y);
        }
        if ("ram".equals(part)) {
            part = ramSlot(hit.getDirection(), x, z);
        }

        if (!level.isClientSide) {
            if (pc.isPoweredOn()) {
                player.displayClientMessage(Component.literal("Сначала выключи компьютер."), true);
                return ItemInteractionResult.SUCCESS;
            }

            if (cable != null) {
                String port = cablePort(cable, hit.getDirection(), x, y, z);
                if (port == null) {
                    player.displayClientMessage(Component.literal(
                            "Наведись на подходящий разъём на корпусе и подключи кабель туда."), true);
                    return ItemInteractionResult.SUCCESS;
                }
                if (pc.disconnect(cable, port)) {
                    player.displayClientMessage(Component.literal(
                            "Кабель отсоединён от разъёма " + port + ". Предмет остался у тебя."), true);
                    return ItemInteractionResult.SUCCESS;
                }
                String error = pc.cableConnectError(cable, port);
                if (error != null) {
                    player.displayClientMessage(Component.literal(error), true);
                    return ItemInteractionResult.SUCCESS;
                }
                if (pc.connect(cable, port)) {
                    if (!player.getAbilities().instabuild) stack.shrink(1);
                    player.displayClientMessage(Component.literal(
                            "Кабель подключён к разъёму " + port + "."), true);
                }
            } else {
                String port = partPort(part, hit.getDirection(), x, y, z);
                if (port == null) {
                    player.displayClientMessage(Component.literal(
                            "Комплектующие устанавливаются в отмеченные монтажные зоны на верхней стороне корпуса."), true);
                    return ItemInteractionResult.SUCCESS;
                }
                String itemId = partId(stack);
                if (pc.removePart(part, itemId)) {
                    if (!player.getAbilities().instabuild) {
                        player.getInventory().placeItemBackInInventory(new ItemStack(stack.getItem()));
                    }
                    player.displayClientMessage(Component.literal(
                            "Компонент снят с места " + port + ". Предмет возвращён в инвентарь."), true);
                    return ItemInteractionResult.SUCCESS;
                }
                String error = pc.partInstallError(part, itemId);
                if (error != null) {
                    player.displayClientMessage(Component.literal(error), true);
                    return ItemInteractionResult.SUCCESS;
                }
                if (pc.installPart(part, itemId)) {
                    if (!player.getAbilities().instabuild) stack.shrink(1);
                    player.displayClientMessage(Component.literal(
                            "Установлено: " + part + " (место " + port + ")."), true);
                }
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
            Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof PCCaseBlockEntity pc)) return InteractionResult.PASS;

        if (!level.isClientSide) {
            if (player.isShiftKeyDown()) {
                player.displayClientMessage(Component.literal(
                        "Места деталей — верх корпуса: плата в центре; CPU справа-сверху; RAM слева; GPU ближе к переду; SATA SSD справа; NVMe M.2 в M.2 зоне; HDD слева; PSU слева-спереди; три вентилятора в передней, задней и верхней зонах. "
                        + "Кабели: задняя сторона — ATX слева, EPS сверху-слева, GPU по центру, два набора SATA справа; передняя сторона — Audio слева, USB по центру, F_PANEL справа; верх — три PWM и два ARGB разъёма. "
                        + "Совместимость: LGA1851 только с Intel; AM5 с AMD AM5 и DDR5; AM4 с AMD AM4 и DDR4. RTX 5090 требует БП от 1000 Вт. "
                        + pc.getAssemblySummary()), false);
                return InteractionResult.SUCCESS;
            }
            if (pc.isPoweredOn()) {
                pc.togglePower();
                player.displayClientMessage(Component.literal("ПК выключен."), false);
            } else {
                String missing = pc.missingRequirement();
                if (missing != null) {
                    player.displayClientMessage(Component.literal(
                            "ПК не запускается. Не хватает: " + missing + ". " + pc.getAssemblySummary()), false);
                } else {
                    pc.togglePower();
                    player.displayClientMessage(Component.literal(
                            "ПК успешно включён! " + pc.getAssemblySummary()), false);
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * Component bays are separate hit zones on the top face of the case.
     * Coordinates are normalized to the 0..1 block-space range.
     */
    @Nullable
    private static String partPort(String part, Direction face, double x, double y, double z) {
        if (part == null) return null;
        if (("ssd".equals(part) || "hdd".equals(part)) && face == Direction.EAST) {
            if ("ssd".equals(part) && in(y, .20, .48) && in(z, .25, .70)) return "sata_drive_bay";
            if ("hdd".equals(part) && in(y, .52, .82) && in(z, .25, .70)) return "hdd_drive_bay";
            return null;
        }
        if (part.startsWith("ram_")) {
            if (face != Direction.UP || !in(x, .04, .24)) return null;
            return switch (part) {
                case "ram_1" -> in(z, .25, .36) ? "dimm_1" : null;
                case "ram_2" -> in(z, .38, .49) ? "dimm_2" : null;
                case "ram_3" -> in(z, .51, .62) ? "dimm_3" : null;
                case "ram_4" -> in(z, .64, .75) ? "dimm_4" : null;
                default -> null;
            };
        }
        if (part.startsWith("fan_")) {
            if (face != Direction.NORTH) return null;
            return switch (part) {
                case "fan_front" -> in(x, .05, .28) && in(y, .55, .90) ? "front_fan_mount" : null;
                case "fan_rear" -> in(x, .35, .58) && in(y, .55, .90) ? "rear_fan_mount" : null;
                case "fan_top" -> in(x, .65, .88) && in(y, .55, .90) ? "top_fan_mount" : null;
                default -> null;
            };
        }
        if (face != Direction.UP) return null;
        return switch (part) {
            case "motherboard" -> in(x, .25, .75) && in(z, .25, .75) ? "motherboard_tray" : null;
            case "cpu" -> in(x, .72, .96) && in(z, .72, .96) ? "cpu_socket" : null;
            case "gpu" -> in(x, .30, .70) && in(z, .04, .20) ? "pcie_slot" : null;
            case "nvme" -> in(x, .76, .96) && in(z, .30, .65) ? "m2_socket" : null;
            case "power_supply" -> in(x, .04, .24) && in(z, .04, .24) ? "psu_bay" : null;
            case "cpu_cooler" -> in(x, .72, .96) && in(z, .04, .24) ? "cpu_cooler_mount" : null;
            case "radiator" -> in(x, .25, .42) && in(z, .76, .96) ? "radiator_mount" : null;
            case "water_pump" -> in(x, .43, .60) && in(z, .76, .96) ? "pump_mount" : null;
            case "coolant_reservoir" -> in(x, .61, .78) && in(z, .76, .96) ? "reservoir_mount" : null;
            case "coolant_tube" -> in(x, .79, .90) && in(z, .76, .96) ? "tube_mount" : null;
            case "coolant_fitting" -> in(x, .91, .99) && in(z, .76, .96) ? "fitting_mount" : null;
            case "thermal_paste" -> in(x, .72, .96) && in(z, .66, .70) ? "thermal_paste_slot" : null;
            case "cpu_water_block" -> in(x, .72, .96) && in(z, .72, .96) ? "cpu_socket" : null;
            case "gpu_water_block" -> in(x, .30, .70) && in(z, .04, .20) ? "pcie_slot" : null;
            default -> null;
        };
    }

    /**
     * Cable ports are deliberately split by connector family and case face:
     * rear face = power/storage, front face = front-panel headers, top = fans/RGB.
     */
    @Nullable
    private static String cablePort(String cable, Direction face, double x, double y, double z) {
        if (face == Direction.SOUTH) {
            if (cable.equals("cable_atx_24_pin") && in(x, .05, .28) && in(y, .35, .70)) return "atx_24_pin";
            if (cable.equals("cable_eps_8_pin") && in(x, .30, .48) && in(y, .70, .96)) return "eps_8_pin";
            if ((cable.equals("cable_12v_2x6") || cable.equals("cable_pcie_8_pin"))
                    && in(x, .50, .70) && in(y, .35, .70)) return "gpu_power";
            if (cable.equals("cable_sata_power")) {
                if (in(x, .72, .84) && in(y, .20, .50)) return "sata_power_1";
                if (in(x, .72, .84) && in(y, .55, .82)) return "sata_power_2";
            }
            if (cable.equals("cable_sata_data")) {
                if (in(x, .85, .97) && in(y, .20, .50)) return "sata_data_1";
                if (in(x, .85, .97) && in(y, .55, .82)) return "sata_data_2";
            }
        }
        if (face == Direction.NORTH) {
            if (cable.equals("cable_front_panel") && in(x, .05, .28) && in(y, .15, .42)) return "front_panel";
            if (cable.equals("cable_usb_3") && in(x, .35, .60) && in(y, .15, .42)) return "usb_3";
            if (cable.equals("cable_hd_audio") && in(x, .65, .90) && in(y, .15, .42)) return "hd_audio";
        }
        if (face == Direction.UP) {
            if (cable.equals("cable_fan_pwm")) {
                if (in(x, .05, .13) && in(z, .05, .25)) return "fan_pwm_1";
                if (in(x, .14, .22) && in(z, .05, .25)) return "fan_pwm_2";
                if (in(x, .23, .31) && in(z, .05, .25)) return "fan_pwm_3";
                if (in(x, .32, .40) && in(z, .05, .25)) return "fan_pwm_4";
                if (in(x, .41, .49) && in(z, .05, .25)) return "fan_pwm_5";
            }
            if (cable.equals("cable_argb")) {
                if (in(x, .55, .70) && in(z, .05, .25)) return "argb_1";
                if (in(x, .75, .90) && in(z, .05, .25)) return "argb_2";
            }
        }
        return null;
    }

    @Nullable
    private static String ramSlot(Direction face, double x, double z) {
        if (face != Direction.UP || !in(x, .04, .24)) return null;
        if (in(z, .25, .36)) return "ram_1";
        if (in(z, .38, .49)) return "ram_2";
        if (in(z, .51, .62)) return "ram_3";
        if (in(z, .64, .75)) return "ram_4";
        return null;
    }

    @Nullable
    private static String fanSlot(Direction face, double x, double y) {
        if (face != Direction.NORTH || !in(y, .55, .90)) return null;
        if (in(x, .05, .28)) return "fan_front";
        if (in(x, .35, .58)) return "fan_rear";
        if (in(x, .65, .88)) return "fan_top";
        return null;
    }

    private static boolean in(double value, double min, double max) {
        return value >= min && value <= max;
    }

    private static String partId(ItemStack stack) {
        if (stack.is(ModPCContent.MOTHERBOARD_INTEL_LGA1851.get())) return "motherboard_intel_lga1851";
        if (stack.is(ModPCContent.MOTHERBOARD_AMD_AM5.get())) return "motherboard_amd_am5";
        if (stack.is(ModPCContent.MOTHERBOARD_AMD_AM4.get())) return "motherboard_amd_am4";
        if (stack.is(ModPCContent.CPU_INTEL_LGA1851.get())) return "cpu_intel_lga1851";
        if (stack.is(ModPCContent.CPU_AMD_AM5.get())) return "cpu_amd_am5";
        if (stack.is(ModPCContent.CPU_AMD_AM4.get())) return "cpu_amd_am4";
        if (stack.is(ModPCContent.RAM_DDR4.get())) return "ram_ddr4";
        if (stack.is(ModPCContent.RAM_DDR5.get())) return "ram_ddr5";
        if (stack.is(ModPCContent.SSD_NVME_M2.get())) return "ssd_nvme_m2";
        if (stack.is(ModPCContent.HDD_3_5.get())) return "hdd_3_5";
        if (stack.is(ModPCContent.GPU_RTX_4060.get())) return "gpu_rtx_4060";
        if (stack.is(ModPCContent.GPU_RTX_4070_SUPER.get())) return "gpu_rtx_4070_super";
        if (stack.is(ModPCContent.GPU_RTX_4080_SUPER.get())) return "gpu_rtx_4080_super";
        if (stack.is(ModPCContent.GPU_RTX_5090.get())) return "gpu_rtx_5090";
        if (stack.is(ModPCContent.GPU_RX_7800_XT.get())) return "gpu_rx_7800_xt";
        if (stack.is(ModPCContent.GPU_RX_7900_XTX.get())) return "gpu_rx_7900_xtx";
        if (stack.is(ModPCContent.GPU_RADEON_HIGH_END.get())) return "gpu_radeon_high_end";
        if (stack.is(ModPCContent.POWER_SUPPLY_550W.get())) return "power_supply_550w";
        if (stack.is(ModPCContent.POWER_SUPPLY_650W.get())) return "power_supply_650w";
        if (stack.is(ModPCContent.POWER_SUPPLY_750W.get())) return "power_supply_750w";
        if (stack.is(ModPCContent.POWER_SUPPLY_850W.get())) return "power_supply_850w";
        if (stack.is(ModPCContent.POWER_SUPPLY_1000W.get())) return "power_supply_1000w";
        if (stack.is(ModPCContent.POWER_SUPPLY_1600W.get())) return "power_supply_1600w";
        if (stack.is(ModPCContent.CPU_AIO_240.get())) return "cpu_aio_240";
        if (stack.is(ModPCContent.CPU_AIO_360.get())) return "cpu_aio_360";
        if (stack.is(ModPCContent.FAN_120.get())) return "fan_120";
        if (stack.is(ModPCContent.FAN_140.get())) return "fan_140";
        String slot = partSlot(stack);
        return slot == null ? "unknown" : slot;
    }

    @Nullable
    private static String partSlot(ItemStack stack) {
        if (stack.is(ModPCContent.MOTHERBOARD.get())
                || stack.is(ModPCContent.MOTHERBOARD_INTEL_LGA1851.get())
                || stack.is(ModPCContent.MOTHERBOARD_AMD_AM5.get())
                || stack.is(ModPCContent.MOTHERBOARD_AMD_AM4.get())) return "motherboard";
        if (stack.is(ModPCContent.CPU.get())
                || stack.is(ModPCContent.CPU_INTEL_LGA1851.get())
                || stack.is(ModPCContent.CPU_AMD_AM5.get())
                || stack.is(ModPCContent.CPU_AMD_AM4.get())) return "cpu";
        if (stack.is(ModPCContent.GPU.get())
                || stack.is(ModPCContent.GPU_RTX_4060.get())
                || stack.is(ModPCContent.GPU_RTX_4070_SUPER.get())
                || stack.is(ModPCContent.GPU_RTX_4080_SUPER.get())
                || stack.is(ModPCContent.GPU_RTX_5090.get())
                || stack.is(ModPCContent.GPU_RX_7800_XT.get())
                || stack.is(ModPCContent.GPU_RX_7900_XTX.get())
                || stack.is(ModPCContent.GPU_RADEON_HIGH_END.get())) return "gpu";
        if (stack.is(ModPCContent.RAM.get())
                || stack.is(ModPCContent.RAM_DDR4.get())
                || stack.is(ModPCContent.RAM_DDR5.get())) return "ram";
        if (stack.is(ModPCContent.SSD.get())) return "ssd";
        if (stack.is(ModPCContent.SSD_NVME_M2.get())) return "nvme";
        if (stack.is(ModPCContent.HDD_3_5.get())) return "hdd";
        if (stack.is(ModPCContent.POWER_SUPPLY.get())
                || stack.is(ModPCContent.POWER_SUPPLY_550W.get())
                || stack.is(ModPCContent.POWER_SUPPLY_650W.get())
                || stack.is(ModPCContent.POWER_SUPPLY_750W.get())
                || stack.is(ModPCContent.POWER_SUPPLY_850W.get())
                || stack.is(ModPCContent.POWER_SUPPLY_1000W.get())
                || stack.is(ModPCContent.POWER_SUPPLY_1600W.get())) return "power_supply";
        if (stack.is(ModPCContent.CPU_COOLER.get())
                || stack.is(ModPCContent.CPU_AIO_240.get())
                || stack.is(ModPCContent.CPU_AIO_360.get())) return "cpu_cooler";
        if (stack.is(ModPCContent.FAN.get())
                || stack.is(ModPCContent.FAN_120.get())
                || stack.is(ModPCContent.FAN_140.get())) return "fan";
        if (stack.is(ModPCContent.RADIATOR.get())) return "radiator";
        if (stack.is(ModPCContent.WATER_PUMP.get())) return "water_pump";
        if (stack.is(ModPCContent.CPU_WATER_BLOCK.get())) return "cpu_water_block";
        if (stack.is(ModPCContent.GPU_WATER_BLOCK.get())) return "gpu_water_block";
        if (stack.is(ModPCContent.COOLANT_RESERVOIR.get())) return "coolant_reservoir";
        if (stack.is(ModPCContent.COOLANT_TUBE.get())) return "coolant_tube";
        if (stack.is(ModPCContent.COOLANT_FITTING.get())) return "coolant_fitting";
        if (stack.is(ModPCContent.THERMAL_PASTE.get())) return "thermal_paste";
        return null;
    }

    @Nullable
    private static String cableId(ItemStack stack) {
        if (stack.is(ModPCContent.CABLE_ATX_24_PIN.get())) return "cable_atx_24_pin";
        if (stack.is(ModPCContent.CABLE_EPS_8_PIN.get())) return "cable_eps_8_pin";
        if (stack.is(ModPCContent.CABLE_12V_2X6.get())) return "cable_12v_2x6";
        if (stack.is(ModPCContent.CABLE_SATA_POWER.get())) return "cable_sata_power";
        if (stack.is(ModPCContent.CABLE_SATA_DATA.get())) return "cable_sata_data";
        if (stack.is(ModPCContent.CABLE_FAN_PWM.get())) return "cable_fan_pwm";
        if (stack.is(ModPCContent.CABLE_PCIE_8_PIN.get())) return "cable_pcie_8_pin";
        if (stack.is(ModPCContent.CABLE_ARGB.get())) return "cable_argb";
        if (stack.is(ModPCContent.CABLE_FRONT_PANEL.get())) return "cable_front_panel";
        if (stack.is(ModPCContent.CABLE_USB_3.get())) return "cable_usb_3";
        if (stack.is(ModPCContent.CABLE_HD_AUDIO.get())) return "cable_hd_audio";
        return null;
    }
}
