package com.chiklow.chikphone.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;

/** Colours and small drawing helpers shared by the phone UI. */
@Environment(EnvType.CLIENT)
public final class PhoneTheme {
    private PhoneTheme() {
    }

    public static final int BODY = 0xFF14161C;
    public static final int BODY_EDGE = 0xFF2C3040;
    public static final int GLASS = 0xFF0B0D12;
    public static final int PANEL = 0x40FFFFFF;
    public static final int PANEL_DARK = 0x66000000;
    public static final int TEXT = 0xFFFFFFFF;
    public static final int TEXT_DIM = 0xFFB9C0D0;
    public static final int ACCENT = 0xFF4EA1FF;
    public static final int OK = 0xFF4ADE6A;
    public static final int WARN = 0xFFE0B23A;
    public static final int BAD = 0xFFE04A3A;

    /** Wallpaper gradients: {top, bottom}. */
    public static final int[][] WALLPAPERS = {
            {0xFF1B2A4A, 0xFF0B0D12}, // midnight
            {0xFF3A1B4A, 0xFF12081A}, // violet
            {0xFF0F3D2E, 0xFF07130F}, // forest
            {0xFF4A2A12, 0xFF1A0D06}, // amber
            {0xFF102A38, 0xFF061219}, // deep sea
    };

    public static int[] wallpaper() {
        int[][] all = WALLPAPERS;
        return all[Math.floorMod(PhoneConfig.get().wallpaper, all.length)];
    }

    /** Rectangle with the corner pixels shaved off, which reads as "rounded" at GUI scale. */
    public static void roundedRect(DrawContext ctx, int x, int y, int width, int height, int radius, int color) {
        if (width <= 0 || height <= 0) {
            return;
        }
        int r = Math.min(radius, Math.min(width, height) / 2);
        ctx.fill(x + r, y, x + width - r, y + height, color);
        ctx.fill(x, y + r, x + r, y + height - r, color);
        ctx.fill(x + width - r, y + r, x + width, y + height - r, color);
        for (int i = 0; i < r; i++) {
            int inset = r - (int) Math.round(Math.sqrt(r * r - (r - i - 1) * (r - i - 1)));
            ctx.fill(x + inset, y + i, x + width - inset, y + i + 1, color);
            ctx.fill(x + inset, y + height - i - 1, x + width - inset, y + height - i, color);
        }
    }

    public static void outline(DrawContext ctx, int x, int y, int width, int height, int color) {
        ctx.fill(x, y, x + width, y + 1, color);
        ctx.fill(x, y + height - 1, x + width, y + height, color);
        ctx.fill(x, y + 1, x + 1, y + height - 1, color);
        ctx.fill(x + width - 1, y + 1, x + width, y + height - 1, color);
    }

    /** Small battery pictogram, filled according to {@code percent} (0..100). */
    public static void batteryIcon(DrawContext ctx, int x, int y, int percent) {
        int width = 14;
        int height = 7;
        outline(ctx, x, y, width, height, TEXT_DIM);
        ctx.fill(x + width, y + 2, x + width + 1, y + height - 2, TEXT_DIM);

        int fill = Math.round((width - 4) * Math.clamp(percent, 0, 100) / 100.0F);
        if (fill > 0) {
            ctx.fill(x + 2, y + 2, x + 2 + fill, y + height - 2, batteryColor(percent));
        }
    }

    public static int batteryColor(int percent) {
        return percent <= 15 ? BAD : percent <= 40 ? WARN : OK;
    }

    /** Three-bar signal indicator; strength is 0..3. */
    public static void signalIcon(DrawContext ctx, int x, int y, int strength) {
        for (int i = 0; i < 3; i++) {
            int barHeight = 2 + i * 2;
            int color = i < strength ? TEXT : 0x40FFFFFF;
            ctx.fill(x + i * 4, y + 7 - barHeight, x + i * 4 + 3, y + 7, color);
        }
    }

    /** Formats an in-game time of day (0..23999) using the player's clock preference. */
    public static String formatWorldTime(long timeOfDay) {
        long ticks = Math.floorMod(timeOfDay, 24000L);
        int hour = (int) ((ticks / 1000 + 6) % 24);
        int minute = (int) ((ticks % 1000) * 60 / 1000);

        if (PhoneConfig.get().clock24h) {
            return String.format("%02d:%02d", hour, minute);
        }
        int display = hour % 12 == 0 ? 12 : hour % 12;
        return String.format("%d:%02d %s", display, minute, hour < 12 ? "AM" : "PM");
    }
}
