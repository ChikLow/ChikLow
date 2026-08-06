package com.chiklow.chikphone.client.app;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

import java.util.List;

/** The installed apps, in home-screen order (3 x 3 grid). */
@Environment(EnvType.CLIENT)
public final class PhoneApps {
    public static final ContactsApp CONTACTS = new ContactsApp();
    public static final MessagesApp MESSAGES = new MessagesApp();
    public static final MapsApp MAPS = new MapsApp();
    public static final ClockApp CLOCK = new ClockApp();
    public static final WeatherApp WEATHER = new WeatherApp();
    public static final CameraApp CAMERA = new CameraApp();
    public static final CalculatorApp CALCULATOR = new CalculatorApp();
    public static final VitalsApp VITALS = new VitalsApp();
    public static final SettingsApp SETTINGS = new SettingsApp();

    private static final List<PhoneApp> ALL = List.of(
            CONTACTS, MESSAGES, MAPS,
            CLOCK, WEATHER, CAMERA,
            CALCULATOR, VITALS, SETTINGS);

    private PhoneApps() {
    }

    public static List<PhoneApp> all() {
        return ALL;
    }
}
