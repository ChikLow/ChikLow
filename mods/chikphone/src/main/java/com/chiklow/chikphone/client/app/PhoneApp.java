package com.chiklow.chikphone.client.app;

import com.chiklow.chikphone.client.screen.PhoneScreen;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

/** One application on the phone's home screen. */
@Environment(EnvType.CLIENT)
public abstract class PhoneApp {
    protected final MinecraftClient client = MinecraftClient.getInstance();
    protected PhoneScreen phone;

    private final String id;
    private final int color;

    protected PhoneApp(String id, int color) {
        this.id = id;
        this.color = color;
    }

    public final String id() {
        return id;
    }

    public final int color() {
        return color;
    }

    public Text title() {
        return Text.translatable("chikphone.app." + id);
    }

    /** Called every time the app is opened; widgets have already been cleared. */
    public void init(PhoneScreen phone) {
        this.phone = phone;
    }

    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return false;
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return false;
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        return false;
    }

    /** Home-screen icon glyph; defaults to the first letter of the app name. */
    public void drawIcon(DrawContext ctx, int x, int y, int size) {
        String glyph = title().getString().substring(0, 1).toUpperCase();
        ctx.drawCenteredTextWithShadow(client.textRenderer, glyph,
                x + size / 2, y + (size - client.textRenderer.fontHeight) / 2 + 1, 0xFFFFFFFF);
    }

    protected int contentX() {
        return phone.contentX();
    }

    protected int contentY() {
        return phone.contentY();
    }

    protected int contentWidth() {
        return phone.contentWidth();
    }

    protected int contentHeight() {
        return phone.contentHeight();
    }
}
