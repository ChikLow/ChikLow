package com.chiklow.chikphone.client.app;

import com.chiklow.chikphone.ChikPhone;
import com.chiklow.chikphone.client.PhoneTheme;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Text;

/** A health-app style dashboard for the player themselves. */
@Environment(EnvType.CLIENT)
public class VitalsApp extends PhoneApp {
    public VitalsApp() {
        super("vitals", 0xFFB03A55);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ClientPlayerEntity player = client.player;
        if (player == null) {
            return;
        }

        int y = contentY();
        y = bar(ctx, y, "chikphone.vitals.health", player.getHealth(), player.getMaxHealth(),
                0xFFD64545, (int) Math.ceil(player.getHealth()) + " / " + (int) player.getMaxHealth());
        y = bar(ctx, y, "chikphone.vitals.food", player.getHungerManager().getFoodLevel(), 20,
                0xFFC08A3E, player.getHungerManager().getFoodLevel() + " / 20");
        y = bar(ctx, y, "chikphone.vitals.saturation", player.getHungerManager().getSaturationLevel(), 20,
                0xFFD9B45B, String.format("%.1f", player.getHungerManager().getSaturationLevel()));
        y = bar(ctx, y, "chikphone.vitals.air", player.getAir(), player.getMaxAir(),
                0xFF4E9FD6, Math.max(0, player.getAir() / 20) + "s");
        y = bar(ctx, y, "chikphone.vitals.xp", player.experienceProgress, 1.0F,
                0xFF6FBF3A, Text.translatable("chikphone.vitals.level", player.experienceLevel).getString());

        y += 4;
        y = line(ctx, y, "chikphone.vitals.armor", String.valueOf(player.getArmor()));
        if (client.interactionManager != null) {
            y = line(ctx, y, "chikphone.vitals.mode",
                    client.interactionManager.getCurrentGameMode().getName());
        }
        y = line(ctx, y, "chikphone.vitals.ping", ping() + "ms");
        line(ctx, y, "chikphone.vitals.battery", ChikPhone.batteryPercent(phoneStack()) + "%");
    }

    private net.minecraft.item.ItemStack phoneStack() {
        return phone.phoneStack();
    }

    private int ping() {
        if (client.getNetworkHandler() == null || client.player == null) {
            return 0;
        }
        PlayerListEntry entry = client.getNetworkHandler().getPlayerListEntry(client.player.getUuid());
        return entry == null ? 0 : entry.getLatency();
    }

    private int bar(DrawContext ctx, int y, String key, float value, float max, int color, String label) {
        ctx.drawTextWithShadow(client.textRenderer, Text.translatable(key), contentX(), y, PhoneTheme.TEXT_DIM);
        ctx.drawTextWithShadow(client.textRenderer, label,
                contentX() + contentWidth() - client.textRenderer.getWidth(label), y, PhoneTheme.TEXT);

        int barY = y + 10;
        int width = contentWidth();
        ctx.fill(contentX(), barY, contentX() + width, barY + 4, PhoneTheme.PANEL_DARK);
        int filled = max <= 0 ? 0 : Math.round(width * Math.clamp(value / max, 0.0F, 1.0F));
        ctx.fill(contentX(), barY, contentX() + filled, barY + 4, color);
        return y + 18;
    }

    private int line(DrawContext ctx, int y, String key, String value) {
        ctx.drawTextWithShadow(client.textRenderer, Text.translatable(key), contentX(), y, PhoneTheme.TEXT_DIM);
        ctx.drawTextWithShadow(client.textRenderer, value,
                contentX() + contentWidth() - client.textRenderer.getWidth(value), y, PhoneTheme.TEXT);
        return y + 11;
    }
}
