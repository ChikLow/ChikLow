package com.chiklow.chikphone.client.app;

import com.chiklow.chikphone.client.PhoneTheme;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Text;

import java.util.Comparator;
import java.util.List;

/** Everyone currently online, with their ping. Clicking a row starts a message to them. */
@Environment(EnvType.CLIENT)
public class ContactsApp extends PhoneApp {
    private static final int ROW_H = 14;

    private int scroll;

    public ContactsApp() {
        super("contacts", 0xFF2E7D5B);
    }

    private List<PlayerListEntry> contacts() {
        if (client.getNetworkHandler() == null) {
            return List.of();
        }
        return client.getNetworkHandler().getPlayerList().stream()
                .sorted(Comparator.comparing(entry -> entry.getProfile().getName().toLowerCase()))
                .toList();
    }

    private int visibleRows() {
        return Math.max(1, contentHeight() / ROW_H);
    }

    @Override
    public void init(com.chiklow.chikphone.client.screen.PhoneScreen phone) {
        super.init(phone);
        scroll = 0;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        List<PlayerListEntry> contacts = contacts();
        if (contacts.isEmpty()) {
            phone.drawEmpty(ctx, "chikphone.contacts.empty");
            return;
        }

        int rows = Math.min(visibleRows(), contacts.size() - scroll);
        for (int i = 0; i < rows; i++) {
            PlayerListEntry entry = contacts.get(scroll + i);
            int y = contentY() + i * ROW_H;
            boolean hovered = mouseX >= contentX() && mouseX <= contentX() + contentWidth()
                    && mouseY >= y && mouseY < y + ROW_H;

            PhoneTheme.roundedRect(ctx, contentX(), y, contentWidth(), ROW_H - 2, 3,
                    hovered ? 0x40FFFFFF : PhoneTheme.PANEL_DARK);

            int latency = entry.getLatency();
            int dot = latency < 100 ? PhoneTheme.OK : latency < 300 ? PhoneTheme.WARN : PhoneTheme.BAD;
            ctx.fill(contentX() + 4, y + 5, contentX() + 7, y + 8, dot);

            String name = entry.getProfile().getName();
            String trimmed = client.textRenderer.trimToWidth(name, contentWidth() - 34);
            ctx.drawTextWithShadow(client.textRenderer, trimmed, contentX() + 11, y + 3, PhoneTheme.TEXT);

            String ping = latency + "ms";
            ctx.drawTextWithShadow(client.textRenderer, ping,
                    contentX() + contentWidth() - 4 - client.textRenderer.getWidth(ping), y + 3, PhoneTheme.TEXT_DIM);
        }

        if (contacts.size() > visibleRows()) {
            ctx.drawCenteredTextWithShadow(client.textRenderer,
                    Text.translatable("chikphone.contacts.scroll"),
                    contentX() + contentWidth() / 2, contentY() + contentHeight() - 8, PhoneTheme.TEXT_DIM);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        List<PlayerListEntry> contacts = contacts();
        int rows = Math.min(visibleRows(), Math.max(0, contacts.size() - scroll));
        for (int i = 0; i < rows; i++) {
            int y = contentY() + i * ROW_H;
            if (mouseX >= contentX() && mouseX <= contentX() + contentWidth()
                    && mouseY >= y && mouseY < y + ROW_H) {
                PhoneApps.MESSAGES.setRecipient(contacts.get(scroll + i).getProfile().getName());
                phone.openApp(PhoneApps.MESSAGES);
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        int max = Math.max(0, contacts().size() - visibleRows());
        scroll = Math.clamp(scroll - (int) Math.signum(vertical), 0, max);
        return true;
    }
}
