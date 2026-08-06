package com.chiklow.chikphone.client.app;

import com.chiklow.chikphone.client.PhoneTheme;
import com.chiklow.chikphone.client.screen.PhoneScreen;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** A plain four-function calculator. */
@Environment(EnvType.CLIENT)
public class CalculatorApp extends PhoneApp {
    private static final String[][] KEYS = {
            {"7", "8", "9", "/"},
            {"4", "5", "6", "*"},
            {"1", "2", "3", "-"},
            {"0", ".", "=", "+"},
    };

    private String entry = "0";
    private double accumulator;
    private String pendingOperator = "";
    private boolean freshEntry = true;

    public CalculatorApp() {
        super("calculator", 0xFF4A4F63);
    }

    @Override
    public void init(PhoneScreen phone) {
        super.init(phone);

        int width = contentWidth();
        int gap = 2;
        int buttonW = (width - gap * 3) / 4;
        int buttonH = 16;
        int top = contentY() + 26;

        for (int row = 0; row < KEYS.length; row++) {
            for (int col = 0; col < KEYS[row].length; col++) {
                String key = KEYS[row][col];
                phone.addWidget(ButtonWidget.builder(Text.literal(key), b -> press(key))
                        .dimensions(contentX() + col * (buttonW + gap), top + row * (buttonH + gap), buttonW, buttonH)
                        .build());
            }
        }

        int bottom = top + KEYS.length * (buttonH + gap);
        int half = (width - gap) / 2;
        phone.addWidget(ButtonWidget.builder(Text.literal("C"), b -> press("C"))
                .dimensions(contentX(), bottom, half, buttonH).build());
        phone.addWidget(ButtonWidget.builder(Text.literal("<-"), b -> press("<-"))
                .dimensions(contentX() + half + gap, bottom, width - half - gap, buttonH).build());
    }

    private void press(String key) {
        phone.click();
        switch (key) {
            case "C" -> {
                entry = "0";
                accumulator = 0;
                pendingOperator = "";
                freshEntry = true;
            }
            case "<-" -> {
                if (freshEntry) {
                    return;
                }
                entry = entry.length() <= 1 ? "0" : entry.substring(0, entry.length() - 1);
                freshEntry = entry.equals("0");
            }
            case "+", "-", "*", "/" -> {
                applyPending();
                pendingOperator = key;
                freshEntry = true;
            }
            case "=" -> {
                applyPending();
                pendingOperator = "";
                freshEntry = true;
            }
            case "." -> {
                if (freshEntry) {
                    entry = "0.";
                    freshEntry = false;
                } else if (!entry.contains(".")) {
                    entry += ".";
                }
            }
            default -> {
                if (freshEntry || entry.equals("0")) {
                    entry = key;
                    freshEntry = false;
                } else if (entry.length() < 12) {
                    entry += key;
                }
            }
        }
    }

    private void applyPending() {
        double value = parse(entry);
        if (pendingOperator.isEmpty()) {
            accumulator = value;
        } else {
            accumulator = switch (pendingOperator) {
                case "+" -> accumulator + value;
                case "-" -> accumulator - value;
                case "*" -> accumulator * value;
                case "/" -> value == 0 ? Double.NaN : accumulator / value;
                default -> value;
            };
        }
        entry = format(accumulator);
    }

    private static double parse(String text) {
        try {
            return Double.parseDouble(text);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static String format(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            return "error";
        }
        if (value == Math.rint(value) && Math.abs(value) < 1e12) {
            return String.valueOf((long) value);
        }
        return String.valueOf(Math.round(value * 1e6) / 1e6);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        PhoneTheme.roundedRect(ctx, contentX(), contentY(), contentWidth(), 22, 4, PhoneTheme.PANEL_DARK);

        String display = client.textRenderer.trimToWidth(entry, contentWidth() - 8);
        ctx.drawTextWithShadow(client.textRenderer, display,
                contentX() + contentWidth() - 4 - client.textRenderer.getWidth(display),
                contentY() + 12, PhoneTheme.TEXT);

        if (!pendingOperator.isEmpty()) {
            ctx.drawTextWithShadow(client.textRenderer, format(accumulator) + " " + pendingOperator,
                    contentX() + 4, contentY() + 2, PhoneTheme.TEXT_DIM);
        }
    }
}
