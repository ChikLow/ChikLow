package com.chiklow.chikphone.client.app;

import com.chiklow.chikphone.client.ChikPhoneClient;
import com.chiklow.chikphone.client.PhoneTheme;
import com.chiklow.chikphone.client.screen.PhoneScreen;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

/** Takes a screenshot with the UI out of the way, and opens the screenshots folder. */
@Environment(EnvType.CLIENT)
public class CameraApp extends PhoneApp {
    public CameraApp() {
        super("camera", 0xFF7A3F8F);
    }

    @Override
    public void init(PhoneScreen phone) {
        super.init(phone);

        int width = contentWidth();
        int y = contentY() + contentHeight() - 38;

        phone.addWidget(ButtonWidget.builder(Text.translatable("chikphone.camera.shoot"), b -> {
            phone.click();
            ChikPhoneClient.drainBattery(2);
            ChikPhoneClient.takePhoto();
        }).dimensions(contentX(), y, width, 16).build());

        phone.addWidget(ButtonWidget.builder(Text.translatable("chikphone.camera.folder"), b ->
                        Util.getOperatingSystem().open(client.runDirectory.toPath().resolve("screenshots").toUri()))
                .dimensions(contentX(), y + 20, width, 16).build());
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        int x = contentX();
        int y = contentY();
        int width = contentWidth();
        int height = Math.max(40, contentHeight() - 46);

        // Viewfinder.
        ctx.fill(x, y, x + width, y + height, 0x60000000);
        PhoneTheme.outline(ctx, x, y, width, height, 0x40FFFFFF);

        int corner = 8;
        int accent = PhoneTheme.ACCENT;
        ctx.fill(x, y, x + corner, y + 2, accent);
        ctx.fill(x, y, x + 2, y + corner, accent);
        ctx.fill(x + width - corner, y, x + width, y + 2, accent);
        ctx.fill(x + width - 2, y, x + width, y + corner, accent);
        ctx.fill(x, y + height - 2, x + corner, y + height, accent);
        ctx.fill(x, y + height - corner, x + 2, y + height, accent);
        ctx.fill(x + width - corner, y + height - 2, x + width, y + height, accent);
        ctx.fill(x + width - 2, y + height - corner, x + width, y + height, accent);

        // Crosshair.
        int cx = x + width / 2;
        int cy = y + height / 2;
        ctx.fill(cx - 5, cy, cx + 5, cy + 1, 0x60FFFFFF);
        ctx.fill(cx, cy - 5, cx + 1, cy + 5, 0x60FFFFFF);

        ctx.drawCenteredTextWithShadow(client.textRenderer, Text.translatable("chikphone.camera.hint"),
                cx, y + height - 14, PhoneTheme.TEXT_DIM);
    }
}
