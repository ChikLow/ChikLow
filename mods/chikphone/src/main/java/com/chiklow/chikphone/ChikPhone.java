package com.chiklow.chikphone;

import com.chiklow.chikphone.item.PhoneItem;
import com.chiklow.chikphone.network.BatteryDrainPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ChikPhone implements ModInitializer {
    public static final String MOD_ID = "chikphone";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    /** How many "uses" a fully charged phone holds. */
    public static final int BATTERY_CAPACITY = 240;

    public static final Item PHONE = new PhoneItem(new Item.Settings()
            .maxCount(1)
            .maxDamage(BATTERY_CAPACITY));

    public static Identifier id(String path) {
        return Identifier.of(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        Registry.register(Registries.ITEM, id("phone"), PHONE);

        ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(entries -> entries.add(PHONE));
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.REDSTONE).register(entries -> entries.add(PHONE));

        PayloadTypeRegistry.playC2S().register(BatteryDrainPayload.ID, BatteryDrainPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(BatteryDrainPayload.ID, (payload, context) ->
                context.server().execute(() -> drainBattery(context.player(), payload.amount())));

        LOGGER.info("ChikPhone is ready to ring.");
    }

    /**
     * Server-authoritative battery drain. The client only ever asks for it, the amount is
     * clamped here so a rogue client cannot use the packet to do anything interesting.
     */
    private static void drainBattery(ServerPlayerEntity player, int amount) {
        int clamped = Math.clamp(amount, 1, 5);
        ItemStack stack = findPhone(player);
        if (stack.isEmpty()) {
            return;
        }
        // The phone never breaks - it just runs out of charge.
        stack.setDamage(Math.min(stack.getMaxDamage() - 1, stack.getDamage() + clamped));
    }

    /** Main hand, then off hand, then anywhere in the inventory. */
    public static ItemStack findPhone(net.minecraft.entity.player.PlayerEntity player) {
        for (Hand hand : Hand.values()) {
            ItemStack held = player.getStackInHand(hand);
            if (held.isOf(PHONE)) {
                return held;
            }
        }
        for (int slot = 0; slot < player.getInventory().size(); slot++) {
            ItemStack stack = player.getInventory().getStack(slot);
            if (stack.isOf(PHONE)) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    /** Remaining charge of a phone stack, 0..100. */
    public static int batteryPercent(ItemStack stack) {
        if (stack.isEmpty() || stack.getMaxDamage() <= 0) {
            return 0;
        }
        int left = stack.getMaxDamage() - 1 - stack.getDamage();
        return Math.clamp(Math.round(left * 100.0F / (stack.getMaxDamage() - 1)), 0, 100);
    }
}
