package com.toxiccities;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Hold it (main hand or off hand) and it clicks faster the worse the air is,
 * and shows the gas level and your filter charge above the hotbar.
 * Right-click for a full readout in chat.
 */
public class GasDetectorItem extends Item {
    public GasDetectorItem(Properties properties) {
        super(properties);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || !(entity instanceof ServerPlayer player)) {
            return;
        }
        boolean held = selected || player.getOffhandItem() == stack;
        if (!held) {
            return;
        }

        int t = player.tickCount;
        if (t % 5 != 0) {
            return;
        }

        int gas = GasZones.levelAt(player.serverLevel(), BlockPos.containing(player.getEyePosition()));

        if (t % 10 == 0) {
            player.displayClientMessage(summary(player, gas), true);
        }

        boolean click = switch (gas) {
            case GasZones.THIN -> t % 20 == 0;
            case GasZones.DENSE -> t % 10 == 0;
            case GasZones.TOXIC -> true;
            default -> false;
        };
        if (click) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.COMPARATOR_CLICK, SoundSource.PLAYERS, 0.4f, 1.3f + 0.2f * gas);
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            BlockPos eye = BlockPos.containing(sp.getEyePosition());
            GasZones.Reading reading = GasZones.read(sp.serverLevel(), eye);

            sp.sendSystemMessage(Component.translatable("message.toxiccities.readout.title").withStyle(ChatFormatting.GOLD));
            sp.sendSystemMessage(summary(sp, reading.level()));
            sp.sendSystemMessage(Component.translatable("message.toxiccities.readout.zone",
                    Component.translatable("zone.toxiccities." + reading.zone().name().toLowerCase(java.util.Locale.ROOT)))
                    .withStyle(ChatFormatting.GRAY));
            if (reading.buildingId() != null) {
                sp.sendSystemMessage(Component.translatable("message.toxiccities.readout.building",
                        reading.buildingId()).withStyle(ChatFormatting.DARK_GRAY));
            }
            if (!LostCitiesBridge.isConnected()) {
                sp.sendSystemMessage(Component.translatable("message.toxiccities.readout.nolc")
                        .withStyle(ChatFormatting.RED));
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    private static Component summary(ServerPlayer player, int gas) {
        Component levelText = Component.translatable("level.toxiccities." + gas).withStyle(colour(gas));
        int left = FieldframeBridge.remaining(player);
        if (left < 0) {
            return Component.translatable("message.toxiccities.detector", levelText);
        }
        if (left == 0) {
            return Component.translatable("message.toxiccities.detector_nofilter", levelText);
        }
        return Component.translatable("message.toxiccities.detector_filter", levelText, left,
                FieldframeBridge.MAX_FILTER_UNITS);
    }

    private static ChatFormatting colour(int gas) {
        return switch (gas) {
            case GasZones.THIN -> ChatFormatting.YELLOW;
            case GasZones.DENSE -> ChatFormatting.GOLD;
            case GasZones.TOXIC -> ChatFormatting.RED;
            default -> ChatFormatting.GREEN;
        };
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.toxiccities.gas_detector.desc").withStyle(ChatFormatting.GRAY));
    }
}
