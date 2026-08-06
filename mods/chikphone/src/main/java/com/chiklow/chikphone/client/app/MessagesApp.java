package com.chiklow.chikphone.client.app;

import com.chiklow.chikphone.client.ChikPhoneClient;
import com.chiklow.chikphone.client.PhoneTheme;
import com.chiklow.chikphone.client.screen.PhoneScreen;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/**
 * Sends private messages (via {@code /msg}) or a public chat line. Recent outgoing messages are
 * kept client-side so the app has something to show.
 */
@Environment(EnvType.CLIENT)
public class MessagesApp extends PhoneApp {
    private static final int HISTORY_LIMIT = 12;

    private final List<String> history = new ArrayList<>();

    private TextFieldWidget recipientField;
    private TextFieldWidget messageField;
    private String recipient = "";
    private String draft = "";

    public MessagesApp() {
        super("messages", 0xFF2F6FD0);
    }

    public void setRecipient(String name) {
        this.recipient = name;
    }

    @Override
    public void init(PhoneScreen phone) {
        super.init(phone);

        int x = contentX();
        int width = contentWidth();

        recipientField = phone.addWidget(new TextFieldWidget(client.textRenderer, x, contentY(), width, 14,
                Text.translatable("chikphone.messages.to")));
        recipientField.setMaxLength(32);
        recipientField.setPlaceholder(Text.translatable("chikphone.messages.to"));
        recipientField.setText(recipient);
        recipientField.setChangedListener(value -> recipient = value);

        messageField = phone.addWidget(new TextFieldWidget(client.textRenderer, x, contentY() + 18, width, 14,
                Text.translatable("chikphone.messages.text")));
        messageField.setMaxLength(200);
        messageField.setPlaceholder(Text.translatable("chikphone.messages.text"));
        messageField.setText(draft);
        messageField.setChangedListener(value -> draft = value);

        int buttonW = (width - 4) / 2;
        phone.addWidget(ButtonWidget.builder(Text.translatable("chikphone.messages.send"), b -> send(false))
                .dimensions(x, contentY() + 36, buttonW, 16).build());
        phone.addWidget(ButtonWidget.builder(Text.translatable("chikphone.messages.shout"), b -> send(true))
                .dimensions(x + buttonW + 4, contentY() + 36, width - buttonW - 4, 16).build());

        phone.focus(messageField);
    }

    private void send(boolean public_) {
        if (client.player == null || client.player.networkHandler == null) {
            return;
        }
        String text = draft.trim();
        if (text.isEmpty()) {
            return;
        }
        String target = recipient.trim();
        if (!public_ && target.isEmpty()) {
            log(Text.translatable("chikphone.messages.no_recipient").getString());
            return;
        }

        if (public_) {
            client.player.networkHandler.sendChatMessage(text);
            log("[#] " + text);
        } else {
            // sendChatCommand takes the command without the leading slash.
            client.player.networkHandler.sendChatCommand("msg " + target + " " + text);
            log("-> " + target + ": " + text);
        }

        ChikPhoneClient.drainBattery(1);
        draft = "";
        messageField.setText("");
        phone.click();
    }

    private void log(String line) {
        history.add(0, line);
        while (history.size() > HISTORY_LIMIT) {
            history.remove(history.size() - 1);
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        int top = contentY() + 58;
        ctx.drawTextWithShadow(client.textRenderer, Text.translatable("chikphone.messages.sent"),
                contentX(), top, PhoneTheme.TEXT_DIM);
        top += 11;

        if (history.isEmpty()) {
            ctx.drawTextWithShadow(client.textRenderer, Text.translatable("chikphone.messages.empty"),
                    contentX(), top, PhoneTheme.TEXT_DIM);
            return;
        }

        int rows = Math.max(0, (contentY() + contentHeight() - top) / 10);
        for (int i = 0; i < Math.min(rows, history.size()); i++) {
            String line = client.textRenderer.trimToWidth(history.get(i), contentWidth());
            ctx.drawTextWithShadow(client.textRenderer, line, contentX(), top + i * 10,
                    i == 0 ? PhoneTheme.TEXT : PhoneTheme.TEXT_DIM);
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        boolean enter = keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER
                || keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_KP_ENTER;
        if (enter && messageField != null && messageField.isFocused()) {
            send(false);
            return true;
        }
        return false;
    }
}
