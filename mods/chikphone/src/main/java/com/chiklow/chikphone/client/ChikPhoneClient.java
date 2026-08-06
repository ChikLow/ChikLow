package com.chiklow.chikphone.client;

import com.chiklow.chikphone.ChikPhone;
import com.chiklow.chikphone.client.screen.PhoneScreen;
import com.chiklow.chikphone.network.BatteryDrainPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.lwjgl.glfw.GLFW;

@Environment(EnvType.CLIENT)
public class ChikPhoneClient implements ClientModInitializer {
    private static KeyBinding openKey;
    /** Ticks left before the camera app takes its shot; -1 when idle. */
    private static int photoCountdown = -1;

    @Override
    public void onInitializeClient() {
        PhoneConfig.load();

        openKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.chikphone.open",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_K,
                "key.categories.chikphone"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openKey.wasPressed()) {
                openPhone();
            }
            tickCamera(client);
        });
    }

    /**
     * Closes the phone and grabs a screenshot a couple of ticks later, so the frame that gets
     * saved no longer has the phone UI in it.
     */
    public static void takePhoto() {
        MinecraftClient client = MinecraftClient.getInstance();
        client.setScreen(null);
        photoCountdown = 2;
    }

    private static void tickCamera(MinecraftClient client) {
        if (photoCountdown < 0) {
            return;
        }
        if (photoCountdown-- > 0) {
            return;
        }
        ScreenshotRecorder.saveScreenshot(client.runDirectory, client.getFramebuffer(),
                message -> client.execute(() -> client.inGameHud.getChatHud().addMessage(message)));
    }

    /** Opens the phone UI if the player is carrying a phone with charge left. */
    public static void openPhone() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.currentScreen instanceof PhoneScreen) {
            return;
        }

        ItemStack phone = ChikPhone.findPhone(client.player);
        if (phone.isEmpty()) {
            return;
        }
        if (ChikPhone.batteryPercent(phone) <= 0) {
            client.player.sendMessage(Text.translatable("chikphone.message.battery_dead")
                    .formatted(Formatting.RED), true);
            return;
        }

        drainBattery(1);
        client.execute(() -> client.setScreen(new PhoneScreen()));
    }

    /** Asks the server to spend charge. Silently ignored when not connected yet. */
    public static void drainBattery(int amount) {
        if (ClientPlayNetworking.canSend(BatteryDrainPayload.ID)) {
            ClientPlayNetworking.send(new BatteryDrainPayload(amount));
        }
    }
}
