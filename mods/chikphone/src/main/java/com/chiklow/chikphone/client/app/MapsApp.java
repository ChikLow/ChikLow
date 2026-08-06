package com.chiklow.chikphone.client.app;

import com.chiklow.chikphone.client.PhoneTheme;
import com.chiklow.chikphone.client.screen.PhoneScreen;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.LightType;

/** GPS: coordinates, biome, dimension, a strip compass and a pinned waypoint. */
@Environment(EnvType.CLIENT)
public class MapsApp extends PhoneApp {
    private BlockPos pin;

    public MapsApp() {
        super("maps", 0xFFB4552A);
    }

    @Override
    public void init(PhoneScreen phone) {
        super.init(phone);

        int y = contentY() + contentHeight() - 18;
        int width = contentWidth();
        int half = (width - 4) / 2;

        phone.addWidget(ButtonWidget.builder(Text.translatable("chikphone.maps.pin"), b -> {
            if (client.player != null) {
                pin = client.player.getBlockPos();
                phone.click();
            }
        }).dimensions(contentX(), y, half, 16).build());

        phone.addWidget(ButtonWidget.builder(Text.translatable("chikphone.maps.clear"), b -> {
            pin = null;
            phone.click();
        }).dimensions(contentX() + half + 4, y, width - half - 4, 16).build());
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        if (client.player == null || client.world == null) {
            return;
        }

        BlockPos pos = client.player.getBlockPos();
        int x = contentX();
        int y = contentY();

        drawCompassStrip(ctx, x, y, contentWidth());
        y += 18;

        y = row(ctx, x, y, "chikphone.maps.x", String.valueOf(pos.getX()));
        y = row(ctx, x, y, "chikphone.maps.y", String.valueOf(pos.getY()));
        y = row(ctx, x, y, "chikphone.maps.z", String.valueOf(pos.getZ()));
        y = row(ctx, x, y, "chikphone.maps.chunk", (pos.getX() >> 4) + ", " + (pos.getZ() >> 4));
        y = row(ctx, x, y, "chikphone.maps.dimension", client.world.getRegistryKey().getValue().getPath());
        y = row(ctx, x, y, "chikphone.maps.biome", client.world.getBiome(pos).getKey()
                .map(key -> key.getValue().getPath()).orElse("?"));
        y = row(ctx, x, y, "chikphone.maps.light",
                String.valueOf(client.world.getLightLevel(LightType.BLOCK, pos)));

        if (pin != null) {
            double distance = Math.sqrt(pos.getSquaredDistance(pin));
            y = row(ctx, x, y, "chikphone.maps.pinned",
                    pin.getX() + " " + pin.getY() + " " + pin.getZ());
            row(ctx, x, y, "chikphone.maps.distance", String.format("%.1f m", distance));
        }
    }

    private int row(DrawContext ctx, int x, int y, String key, String value) {
        ctx.drawTextWithShadow(client.textRenderer, Text.translatable(key), x, y, PhoneTheme.TEXT_DIM);
        ctx.drawTextWithShadow(client.textRenderer, value,
                x + contentWidth() - client.textRenderer.getWidth(value), y, PhoneTheme.TEXT);
        return y + 11;
    }

    /** A horizontal compass tape that slides with the player's yaw. */
    private void drawCompassStrip(DrawContext ctx, int x, int y, int width) {
        PhoneTheme.roundedRect(ctx, x, y, width, 14, 3, PhoneTheme.PANEL_DARK);

        float yaw = MathHelper.wrapDegrees(client.player.getYaw());
        String[] marks = {"S", "W", "N", "E"};
        float[] angles = {0.0F, 90.0F, 180.0F, -90.0F};
        float pixelsPerDegree = width / 180.0F;

        for (int i = 0; i < marks.length; i++) {
            float offset = MathHelper.wrapDegrees(angles[i] - yaw);
            int markX = Math.round(x + width / 2.0F + offset * pixelsPerDegree);
            if (markX < x + 2 || markX > x + width - 2) {
                continue;
            }
            boolean north = marks[i].equals("N");
            ctx.drawCenteredTextWithShadow(client.textRenderer, marks[i], markX, y + 3,
                    north ? PhoneTheme.BAD : PhoneTheme.TEXT);
        }

        ctx.fill(x + width / 2, y + 1, x + width / 2 + 1, y + 13, PhoneTheme.ACCENT);
    }
}
