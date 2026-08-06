package com.chiklow.chikphone.client.app;

import com.chiklow.chikphone.client.PhoneConfig;
import com.chiklow.chikphone.client.PhoneTheme;
import com.chiklow.chikphone.client.screen.PhoneScreen;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Wallpaper, clock format and UI sounds, persisted to config/chikphone.json. */
@Environment(EnvType.CLIENT)
public class SettingsApp extends PhoneApp {
    private ButtonWidget wallpaperButton;
    private ButtonWidget clockButton;
    private ButtonWidget soundButton;

    public SettingsApp() {
        super("settings", 0xFF55596B);
    }

    @Override
    public void init(PhoneScreen phone) {
        super.init(phone);

        int width = contentWidth();
        int y = contentY() + 4;

        wallpaperButton = phone.addWidget(ButtonWidget.builder(wallpaperLabel(), b -> {
            PhoneConfig config = PhoneConfig.get();
            config.wallpaper = Math.floorMod(config.wallpaper + 1, PhoneTheme.WALLPAPERS.length);
            PhoneConfig.save();
            wallpaperButton.setMessage(wallpaperLabel());
            phone.click();
        }).dimensions(contentX(), y, width, 18).build());

        clockButton = phone.addWidget(ButtonWidget.builder(clockLabel(), b -> {
            PhoneConfig.get().clock24h = !PhoneConfig.get().clock24h;
            PhoneConfig.save();
            clockButton.setMessage(clockLabel());
            phone.click();
        }).dimensions(contentX(), y + 22, width, 18).build());

        soundButton = phone.addWidget(ButtonWidget.builder(soundLabel(), b -> {
            PhoneConfig.get().uiSounds = !PhoneConfig.get().uiSounds;
            PhoneConfig.save();
            soundButton.setMessage(soundLabel());
            phone.click();
        }).dimensions(contentX(), y + 44, width, 18).build());
    }

    private Text wallpaperLabel() {
        return Text.translatable("chikphone.settings.wallpaper", PhoneConfig.get().wallpaper + 1);
    }

    private Text clockLabel() {
        return Text.translatable("chikphone.settings.clock",
                Text.translatable(PhoneConfig.get().clock24h ? "chikphone.settings.clock24" : "chikphone.settings.clock12"));
    }

    private Text soundLabel() {
        return Text.translatable("chikphone.settings.sounds",
                Text.translatable(PhoneConfig.get().uiSounds ? "chikphone.on" : "chikphone.off"));
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        int y = contentY() + 74;

        int[] colors = PhoneTheme.wallpaper();
        ctx.fillGradient(contentX(), y, contentX() + contentWidth(), y + 24, colors[0], colors[1]);
        PhoneTheme.outline(ctx, contentX(), y, contentWidth(), 24, 0x40FFFFFF);
        y += 32;

        ctx.drawTextWithShadow(client.textRenderer, Text.translatable("chikphone.settings.about"),
                contentX(), y, PhoneTheme.TEXT_DIM);
        y += 11;
        ctx.drawTextWithShadow(client.textRenderer, Text.translatable("chikphone.settings.charge"),
                contentX(), y, PhoneTheme.TEXT_DIM);
        y += 11;
        ctx.drawTextWithShadow(client.textRenderer, Text.translatable("chikphone.settings.key"),
                contentX(), y, PhoneTheme.TEXT_DIM);
    }
}
