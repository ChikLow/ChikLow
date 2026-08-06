package com.chiklow.chikphone.client.screen;

import com.chiklow.chikphone.ChikPhone;
import com.chiklow.chikphone.client.PhoneConfig;
import com.chiklow.chikphone.client.PhoneTheme;
import com.chiklow.chikphone.client.app.PhoneApp;
import com.chiklow.chikphone.client.app.PhoneApps;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Drawable;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.Selectable;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;

/** The phone itself: chrome, status bar, home screen and the currently open app. */
@Environment(EnvType.CLIENT)
public class PhoneScreen extends Screen {
    private static final int STATUS_BAR_H = 12;
    private static final int HEADER_H = 14;
    private static final int HOME_BAR_H = 11;
    private static final int PADDING = 6;

    private int bodyX;
    private int bodyY;
    private int bodyW;
    private int bodyH;
    private int glassX;
    private int glassY;
    private int glassW;
    private int glassH;
    private int contentX;
    private int contentY;
    private int contentW;
    private int contentH;

    private PhoneApp app;

    public PhoneScreen() {
        super(Text.translatable("chikphone.title"));
    }

    @Override
    protected void init() {
        bodyH = Math.clamp(this.height - 20, 180, 340);
        bodyW = Math.min(bodyH * 200 / 340, this.width - 20);
        bodyH = Math.min(bodyH, bodyW * 340 / 200);
        bodyX = (this.width - bodyW) / 2;
        bodyY = (this.height - bodyH) / 2;

        int bezel = Math.max(4, bodyW / 22);
        glassX = bodyX + bezel;
        glassY = bodyY + bezel + 4;
        glassW = bodyW - bezel * 2;
        glassH = bodyH - bezel * 2 - 8;

        layoutContent();

        if (app != null) {
            app.init(this);
        }
    }

    private void layoutContent() {
        contentX = glassX + PADDING;
        contentW = glassW - PADDING * 2;
        contentY = glassY + STATUS_BAR_H + (app != null ? HEADER_H : 2);
        contentH = glassY + glassH - HOME_BAR_H - contentY;
    }

    public void openApp(PhoneApp next) {
        this.clearChildren();
        this.app = next;
        layoutContent();
        if (next != null) {
            next.init(this);
        }
        click();
    }

    public void goHome() {
        openApp(null);
    }

    /** Lets apps register their own widgets. */
    public <T extends Element & Drawable & Selectable> T addWidget(T widget) {
        return this.addDrawableChild(widget);
    }

    public void focus(Element element) {
        this.setInitialFocus(element);
    }

    public void click() {
        if (PhoneConfig.get().uiSounds && this.client != null) {
            this.client.getSoundManager().play(
                    PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK.value(), 1.6F, 0.35F));
        }
    }

    public ItemStack phoneStack() {
        return this.client == null || this.client.player == null
                ? ItemStack.EMPTY
                : ChikPhone.findPhone(this.client.player);
    }

    public int contentX() {
        return contentX;
    }

    public int contentY() {
        return contentY;
    }

    public int contentWidth() {
        return contentW;
    }

    public int contentHeight() {
        return contentH;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        this.renderBackground(ctx, mouseX, mouseY, delta);

        drawChrome(ctx);

        ctx.enableScissor(glassX, glassY, glassX + glassW, glassY + glassH);
        drawWallpaper(ctx);
        drawStatusBar(ctx);
        if (app == null) {
            drawHome(ctx, mouseX, mouseY);
        } else {
            drawAppHeader(ctx, mouseX, mouseY);
            app.render(ctx, mouseX, mouseY, delta);
        }
        drawHomeBar(ctx);
        ctx.disableScissor();

        super.render(ctx, mouseX, mouseY, delta);
    }

    private void drawChrome(DrawContext ctx) {
        PhoneTheme.roundedRect(ctx, bodyX - 1, bodyY - 1, bodyW + 2, bodyH + 2, 10, PhoneTheme.BODY_EDGE);
        PhoneTheme.roundedRect(ctx, bodyX, bodyY, bodyW, bodyH, 9, PhoneTheme.BODY);

        // Earpiece slit above the display.
        int slitW = bodyW / 4;
        ctx.fill(bodyX + (bodyW - slitW) / 2, bodyY + 4, bodyX + (bodyW + slitW) / 2, bodyY + 6, 0xFF34394B);
        // Camera dot.
        ctx.fill(bodyX + (bodyW + slitW) / 2 + 4, bodyY + 4, bodyX + (bodyW + slitW) / 2 + 6, bodyY + 6, 0xFF4EA1FF);
        // Side buttons.
        ctx.fill(bodyX - 2, bodyY + 40, bodyX, bodyY + 58, PhoneTheme.BODY_EDGE);
        ctx.fill(bodyX + bodyW, bodyY + 34, bodyX + bodyW + 2, bodyY + 60, PhoneTheme.BODY_EDGE);
    }

    private void drawWallpaper(DrawContext ctx) {
        int[] colors = PhoneTheme.wallpaper();
        ctx.fill(glassX, glassY, glassX + glassW, glassY + glassH, PhoneTheme.GLASS);
        ctx.fillGradient(glassX, glassY, glassX + glassW, glassY + glassH, colors[0], colors[1]);
    }

    private void drawStatusBar(DrawContext ctx) {
        int y = glassY + 2;
        int percent = ChikPhone.batteryPercent(phoneStack());

        String time = this.client != null && this.client.world != null
                ? PhoneTheme.formatWorldTime(this.client.world.getTimeOfDay())
                : "--:--";
        ctx.drawTextWithShadow(this.textRenderer, time, glassX + PADDING, y, PhoneTheme.TEXT);

        int right = glassX + glassW - PADDING;
        PhoneTheme.batteryIcon(ctx, right - 15, y, percent);
        String label = percent + "%";
        int labelW = this.textRenderer.getWidth(label);
        ctx.drawTextWithShadow(this.textRenderer, label, right - 19 - labelW, y, PhoneTheme.batteryColor(percent));
        PhoneTheme.signalIcon(ctx, right - 24 - labelW - 12, y, signalStrength());
    }

    private int signalStrength() {
        if (this.client == null || this.client.getNetworkHandler() == null || this.client.player == null) {
            return 3;
        }
        PlayerListEntry entry = this.client.getNetworkHandler().getPlayerListEntry(this.client.player.getUuid());
        if (entry == null) {
            return 3;
        }
        int latency = entry.getLatency();
        return latency < 100 ? 3 : latency < 300 ? 2 : 1;
    }

    private void drawAppHeader(DrawContext ctx, int mouseX, int mouseY) {
        int y = glassY + STATUS_BAR_H;
        boolean hovered = isOverBack(mouseX, mouseY);
        ctx.drawTextWithShadow(this.textRenderer, "<", glassX + PADDING, y + 2,
                hovered ? PhoneTheme.ACCENT : PhoneTheme.TEXT_DIM);
        ctx.drawTextWithShadow(this.textRenderer, app.title(), glassX + PADDING + 10, y + 2, PhoneTheme.TEXT);
        ctx.fill(glassX + PADDING, y + 12, glassX + glassW - PADDING, y + 13, 0x30FFFFFF);
    }

    private boolean isOverBack(int mouseX, int mouseY) {
        int y = glassY + STATUS_BAR_H;
        return mouseX >= glassX + PADDING - 3 && mouseX <= glassX + PADDING + 12
                && mouseY >= y && mouseY <= y + 12;
    }

    private void drawHome(DrawContext ctx, int mouseX, int mouseY) {
        // Clock widget.
        if (this.client != null && this.client.world != null) {
            String time = PhoneTheme.formatWorldTime(this.client.world.getTimeOfDay());
            ctx.getMatrices().push();
            ctx.getMatrices().translate(glassX + glassW / 2.0F, contentY + 4.0F, 0.0F);
            ctx.getMatrices().scale(1.8F, 1.8F, 1.0F);
            ctx.drawCenteredTextWithShadow(this.textRenderer, time, 0, 0, PhoneTheme.TEXT);
            ctx.getMatrices().pop();

            long day = this.client.world.getTimeOfDay() / 24000L;
            ctx.drawCenteredTextWithShadow(this.textRenderer,
                    Text.translatable("chikphone.home.day", day),
                    glassX + glassW / 2, contentY + 22, PhoneTheme.TEXT_DIM);
        }

        List<PhoneApp> apps = PhoneApps.all();
        int gridTop = contentY + 36;
        int cellW = contentW / 3;
        int iconSize = Math.min(cellW - 10, 30);
        int cellH = iconSize + 12;

        for (int i = 0; i < apps.size(); i++) {
            PhoneApp entry = apps.get(i);
            int col = i % 3;
            int row = i / 3;
            int x = contentX + col * cellW + (cellW - iconSize) / 2;
            int y = gridTop + row * (cellH + 4);
            if (y + cellH > glassY + glassH - HOME_BAR_H) {
                break;
            }

            boolean hovered = mouseX >= x && mouseX < x + iconSize && mouseY >= y && mouseY < y + iconSize;
            if (hovered) {
                PhoneTheme.roundedRect(ctx, x - 2, y - 2, iconSize + 4, iconSize + 4, 6, 0x33FFFFFF);
            }
            PhoneTheme.roundedRect(ctx, x, y, iconSize, iconSize, 6, entry.color());
            entry.drawIcon(ctx, x, y, iconSize);

            ctx.drawCenteredTextWithShadow(this.textRenderer, entry.title(),
                    contentX + col * cellW + cellW / 2, y + iconSize + 3,
                    hovered ? PhoneTheme.TEXT : PhoneTheme.TEXT_DIM);
        }
    }

    private void drawHomeBar(DrawContext ctx) {
        int barW = glassW / 3;
        int x = glassX + (glassW - barW) / 2;
        int y = glassY + glassH - 6;
        ctx.fill(x, y, x + barW, y + 2, 0x80FFFFFF);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (button != 0) {
            return false;
        }

        // Home indicator.
        if (mouseY >= glassY + glassH - 10 && mouseY <= glassY + glassH
                && mouseX >= glassX && mouseX <= glassX + glassW) {
            if (app != null) {
                goHome();
            }
            return true;
        }

        if (app != null) {
            if (isOverBack((int) mouseX, (int) mouseY)) {
                goHome();
                return true;
            }
            return app.mouseClicked(mouseX, mouseY, button);
        }

        return clickHomeIcon(mouseX, mouseY);
    }

    private boolean clickHomeIcon(double mouseX, double mouseY) {
        List<PhoneApp> apps = PhoneApps.all();
        int gridTop = contentY + 36;
        int cellW = contentW / 3;
        int iconSize = Math.min(cellW - 10, 30);
        int cellH = iconSize + 12;

        for (int i = 0; i < apps.size(); i++) {
            int col = i % 3;
            int row = i / 3;
            int x = contentX + col * cellW + (cellW - iconSize) / 2;
            int y = gridTop + row * (cellH + 4);
            if (mouseX >= x && mouseX < x + iconSize && mouseY >= y && mouseY < y + iconSize) {
                openApp(apps.get(i));
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (app != null && app.mouseScrolled(mouseX, mouseY, horizontal, vertical)) {
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontal, vertical);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (app != null && app.keyPressed(keyCode, scanCode, modifiers)) {
            return true;
        }
        // Escape backs out of an app first, and only then closes the phone.
        if (keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE && app != null && this.getFocused() == null) {
            goHome();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    /** Convenience for apps: a muted "nothing here yet" line. */
    public void drawEmpty(DrawContext ctx, String translationKey) {
        ctx.drawCenteredTextWithShadow(this.textRenderer,
                Text.translatable(translationKey).formatted(Formatting.GRAY),
                contentX + contentW / 2, contentY + contentH / 2 - 4, PhoneTheme.TEXT_DIM);
    }
}
