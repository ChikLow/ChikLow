package com.chiklow.chikphone.item;

import com.chiklow.chikphone.ChikPhone;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.Items;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.List;

public class PhoneItem extends Item {
    public PhoneItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);

        if (ChikPhone.batteryPercent(stack) <= 0) {
            if (world.isClient) {
                user.sendMessage(Text.translatable("chikphone.message.battery_dead").formatted(Formatting.RED), true);
            }
            return TypedActionResult.fail(stack);
        }

        if (world.isClient && FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
            // Loaded lazily, so the class never resolves on a dedicated server.
            com.chiklow.chikphone.client.ChikPhoneClient.openPhone();
        }
        return TypedActionResult.success(stack, world.isClient());
    }

    /** Right-clicking a block of redstone tops the phone back up. */
    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        World world = context.getWorld();
        BlockPos pos = context.getBlockPos();
        ItemStack stack = context.getStack();

        if (!world.getBlockState(pos).isOf(Blocks.REDSTONE_BLOCK) || !stack.isDamaged()) {
            return ActionResult.PASS; // falls through to use(), which opens the UI
        }

        if (!world.isClient) {
            stack.setDamage(0);
        }
        world.playSound(context.getPlayer(), pos, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,
                SoundCategory.PLAYERS, 0.7F, 1.4F);
        return ActionResult.success(world.isClient);
    }

    /** Redstone dust works as a battery pack in an anvil. */
    @Override
    public boolean canRepair(ItemStack stack, ItemStack ingredient) {
        return ingredient.isOf(Items.REDSTONE);
    }

    @Override
    public int getItemBarColor(ItemStack stack) {
        float charge = ChikPhone.batteryPercent(stack) / 100.0F;
        if (charge <= 0.15F) {
            return 0xE04A3A; // red
        }
        return charge <= 0.4F ? 0xE0B23A : 0x4ADE6A; // amber / green
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        int percent = ChikPhone.batteryPercent(stack);
        Formatting color = percent <= 15 ? Formatting.RED : percent <= 40 ? Formatting.YELLOW : Formatting.GREEN;
        tooltip.add(Text.translatable("chikphone.tooltip.battery", percent).formatted(color));
        tooltip.add(Text.translatable("chikphone.tooltip.charge_hint").formatted(Formatting.DARK_GRAY));
    }
}
