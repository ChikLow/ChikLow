package com.chiklow.chikphone.client.app;

import com.chiklow.chikphone.client.PhoneTheme;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/** In-game clock with day counter and a countdown to the next sunrise or sunset. */
@Environment(EnvType.CLIENT)
public class ClockApp extends PhoneApp {
    private static final DateTimeFormatter REAL_TIME = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final long SUNSET_TICK = 12000L;
    private static final long SUNRISE_TICK = 23000L;

    public ClockApp() {
        super("clock", 0xFF3D3F52);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        if (client.world == null) {
            return;
        }

        long time = client.world.getTimeOfDay();
        long ticks = Math.floorMod(time, 24000L);
        int centerX = contentX() + contentWidth() / 2;
        int y = contentY() + 6;

        ctx.getMatrices().push();
        ctx.getMatrices().translate(centerX, y, 0.0F);
        ctx.getMatrices().scale(2.2F, 2.2F, 1.0F);
        ctx.drawCenteredTextWithShadow(client.textRenderer, PhoneTheme.formatWorldTime(time), 0, 0, PhoneTheme.TEXT);
        ctx.getMatrices().pop();
        y += 26;

        ctx.drawCenteredTextWithShadow(client.textRenderer,
                Text.translatable("chikphone.clock.day", time / 24000L), centerX, y, PhoneTheme.TEXT_DIM);
        y += 14;

        boolean day = ticks < SUNSET_TICK;
        long untilTicks = day ? SUNSET_TICK - ticks : Math.floorMod(SUNRISE_TICK - ticks, 24000L);
        ctx.drawCenteredTextWithShadow(client.textRenderer,
                Text.translatable(day ? "chikphone.clock.until_night" : "chikphone.clock.until_day",
                        formatDuration(untilTicks)),
                centerX, y, day ? PhoneTheme.WARN : PhoneTheme.ACCENT);
        y += 16;

        drawDayBar(ctx, contentX(), y, contentWidth(), ticks);
        y += 16;

        ctx.drawCenteredTextWithShadow(client.textRenderer,
                Text.translatable("chikphone.clock.real", LocalTime.now().format(REAL_TIME)),
                centerX, y, PhoneTheme.TEXT_DIM);
    }

    /** Ticks to a mm:ss of real time (20 ticks per second). */
    private static String formatDuration(long ticks) {
        long seconds = ticks / 20;
        return String.format("%d:%02d", seconds / 60, seconds % 60);
    }

    private void drawDayBar(DrawContext ctx, int x, int y, int width, long ticks) {
        int dayWidth = Math.round(width * (SUNSET_TICK / 24000.0F));
        ctx.fill(x, y, x + dayWidth, y + 6, 0xFF3E7BC8);
        ctx.fill(x + dayWidth, y, x + width, y + 6, 0xFF1B2036);

        int markerX = x + Math.round(width * (ticks / 24000.0F));
        ctx.fill(markerX - 1, y - 2, markerX + 1, y + 8, PhoneTheme.TEXT);
    }
}
