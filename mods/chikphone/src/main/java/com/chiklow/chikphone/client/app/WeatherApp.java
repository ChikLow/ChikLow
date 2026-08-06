package com.chiklow.chikphone.client.app;

import com.chiklow.chikphone.client.PhoneTheme;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.LightType;

/** Current conditions where the player is standing. */
@Environment(EnvType.CLIENT)
public class WeatherApp extends PhoneApp {
    public WeatherApp() {
        super("weather", 0xFF2C8FB8);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        if (client.world == null || client.player == null) {
            return;
        }

        BlockPos pos = client.player.getBlockPos();
        boolean thundering = client.world.isThundering();
        boolean raining = client.world.isRaining();
        boolean precipitation = client.world.getBiome(pos).value().hasPrecipitation();
        boolean underSky = client.world.isSkyVisible(pos);

        String conditionKey = thundering ? "chikphone.weather.storm"
                : raining ? (precipitation ? "chikphone.weather.rain" : "chikphone.weather.dry_rain")
                : "chikphone.weather.clear";

        int centerX = contentX() + contentWidth() / 2;
        int y = contentY() + 4;

        drawGlyph(ctx, centerX, y, thundering, raining);
        y += 34;

        ctx.getMatrices().push();
        ctx.getMatrices().translate(centerX, y, 0.0F);
        ctx.getMatrices().scale(1.4F, 1.4F, 1.0F);
        ctx.drawCenteredTextWithShadow(client.textRenderer, Text.translatable(conditionKey), 0, 0, PhoneTheme.TEXT);
        ctx.getMatrices().pop();
        y += 22;

        y = row(ctx, y, "chikphone.weather.biome",
                client.world.getBiome(pos).getKey().map(key -> key.getValue().getPath()).orElse("?"));
        y = row(ctx, y, "chikphone.weather.snow",
                Text.translatable(precipitation ? "chikphone.yes" : "chikphone.no").getString());
        y = row(ctx, y, "chikphone.weather.sky",
                Text.translatable(underSky ? "chikphone.yes" : "chikphone.no").getString());
        y = row(ctx, y, "chikphone.weather.sky_light",
                String.valueOf(client.world.getLightLevel(LightType.SKY, pos)));

        int intensity = Math.round(client.world.getRainGradient(1.0F) * 100.0F);
        row(ctx, y, "chikphone.weather.intensity", intensity + "%");
    }

    private int row(DrawContext ctx, int y, String key, String value) {
        ctx.drawTextWithShadow(client.textRenderer, Text.translatable(key), contentX(), y, PhoneTheme.TEXT_DIM);
        ctx.drawTextWithShadow(client.textRenderer, value,
                contentX() + contentWidth() - client.textRenderer.getWidth(value), y, PhoneTheme.TEXT);
        return y + 11;
    }

    /** Sun, cloud or storm cloud, drawn from rectangles. */
    private void drawGlyph(DrawContext ctx, int centerX, int y, boolean thundering, boolean raining) {
        if (!raining && !thundering) {
            PhoneTheme.roundedRect(ctx, centerX - 11, y + 4, 22, 22, 10, 0xFFF2C14E);
            return;
        }

        int cloud = thundering ? 0xFF5A6072 : 0xFF97A0B5;
        PhoneTheme.roundedRect(ctx, centerX - 16, y + 8, 32, 12, 5, cloud);
        PhoneTheme.roundedRect(ctx, centerX - 8, y + 2, 18, 12, 6, cloud);

        if (thundering) {
            ctx.fill(centerX - 2, y + 20, centerX + 2, y + 26, 0xFFF2E04E);
            ctx.fill(centerX - 4, y + 26, centerX, y + 32, 0xFFF2E04E);
        } else {
            for (int i = -1; i <= 1; i++) {
                ctx.fill(centerX + i * 8 - 1, y + 21, centerX + i * 8 + 1, y + 28, 0xFF7FB6E8);
            }
        }
    }
}
