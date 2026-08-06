package com.chiklow.chikphone.client;

import com.chiklow.chikphone.ChikPhone;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/** Tiny client-side settings file, edited from the Settings app. */
@Environment(EnvType.CLIENT)
public class PhoneConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("chikphone.json");

    private static PhoneConfig instance = new PhoneConfig();

    /** Index into {@link PhoneTheme#WALLPAPERS}. */
    public int wallpaper = 0;
    public boolean clock24h = true;
    public boolean uiSounds = true;

    public static PhoneConfig get() {
        return instance;
    }

    public static void load() {
        if (!Files.exists(PATH)) {
            return;
        }
        try (Reader reader = Files.newBufferedReader(PATH)) {
            PhoneConfig loaded = GSON.fromJson(reader, PhoneConfig.class);
            if (loaded != null) {
                instance = loaded;
                instance.wallpaper = Math.floorMod(instance.wallpaper, PhoneTheme.WALLPAPERS.length);
            }
        } catch (IOException | RuntimeException e) {
            ChikPhone.LOGGER.warn("Could not read {}, using defaults", PATH, e);
        }
    }

    public static void save() {
        try {
            Files.createDirectories(PATH.getParent());
            try (Writer writer = Files.newBufferedWriter(PATH)) {
                GSON.toJson(instance, writer);
            }
        } catch (IOException e) {
            ChikPhone.LOGGER.warn("Could not write {}", PATH, e);
        }
    }
}
