/**
 * ChikPhone for Minecraft Bedrock.
 *
 * A phone item that opens a menu of small apps built on the native form UI,
 * so it works the same on phone, tablet and console.
 */

import { world, system } from "@minecraft/server";
import {
    ActionFormData,
    ModalFormData,
    MessageFormData,
    FormCancelationReason,
} from "@minecraft/server-ui";

const PHONE_ITEM = "chikphone:phone";

/* ------------------------------------------------------------------ text */

const STRINGS = {
    uk: {
        home: "ЧікФон",
        homeBody: (time, day, pos) => `§7${time}  ·  День ${day}\n§7${pos}§r\n`,
        back: "Назад",
        close: "Закрити",
        ok: "Гаразд",
        cancel: "Скасувати",

        appContacts: "Контакти",
        appMessages: "Повідомлення",
        appMaps: "Карти",
        appClock: "Годинник",
        appWeather: "Погода",
        appFlashlight: "Ліхтарик",
        appCalculator: "Калькулятор",
        appVitals: "Стан",
        appSettings: "Налаштування",

        contactsTitle: "Контакти",
        contactsEmpty: "У світі більше нікого немає.",
        contactsYou: " §7(це ти)",

        messagesTitle: "Нове повідомлення",
        messagesTo: "Кому",
        messagesText: "Текст",
        messagesPlaceholder: "Привіт!",
        messagesEmpty: "Спершу напиши текст.",
        messagesSent: (name) => `§aНадіслано §f${name}§a.`,
        messagesGone: "Гравець вийшов зі світу.",
        messagesFrom: (name) => `§b[${name}]§r`,

        mapsTitle: "Карти",
        mapsBody: (x, y, z, dim, facing) =>
            `§7Координати§r\n${x}, ${y}, ${z}\n\n§7Вимір§r\n${dim}\n\n§7Напрямок§r\n${facing}`,
        mapsPinSet: "Зберегти мітку тут",
        mapsPinClear: "Прибрати мітку",
        mapsPin: (x, y, z, dist) => `\n\n§7Мітка§r\n${x}, ${y}, ${z} §7(${dist} м)`,
        mapsPinSaved: "§aМітку збережено.",
        mapsPinCleared: "§7Мітку прибрано.",

        clockTitle: "Годинник",
        clockBody: (time, day, until) => `§l${time}§r\n\n§7День ${day}§r\n\n${until}`,
        clockUntilNight: (t) => `§eНіч через ${t}`,
        clockUntilDay: (t) => `§bСхід через ${t}`,

        weatherTitle: "Погода",
        weatherBody: "Керування погодою у твоєму вимірі.",
        weatherClear: "Ясно",
        weatherRain: "Дощ",
        weatherThunder: "Гроза",
        weatherDone: "§aПогоду змінено.",
        weatherFailed: "§cНе вдалося: потрібні права оператора.",

        flashOn: "Увімкнути ліхтарик",
        flashOff: "Вимкнути ліхтарик",
        flashTitle: "Ліхтарик",
        flashBody: (state) => `Ліхтарик: ${state}`,
        on: "§aувімкнено",
        off: "§7вимкнено",

        calcTitle: "Калькулятор",
        calcA: "Перше число",
        calcB: "Друге число",
        calcOp: "Дія",
        calcBad: "§cЦе не число.",
        calcDivZero: "§cНа нуль ділити не можна.",
        calcResult: (expr, value) => `${expr}\n\n§l§a${value}`,

        vitalsTitle: "Стан",
        vitalsBody: (hp, max, lvl, pos, dim, effects) =>
            `§7Здоров'я§r\n${hp} / ${max}\n\n§7Рівень§r\n${lvl}\n\n§7Позиція§r\n${pos}\n\n§7Вимір§r\n${dim}\n\n§7Ефекти§r\n${effects}`,
        vitalsNoEffects: "немає",

        settingsTitle: "Налаштування",
        settingsLang: "Мова",
        settingsSound: "Звуки",
        settingsAbout: "§7ЧікФон 1.0 — ChikLow§r",
        settingsSaved: "§aЗбережено.",

        hint: "§7ЧікФон: тримай телефон і натисни §fВикористати§7, або напиши §f!phone§7 у чаті.",
    },
    en: {
        home: "ChikPhone",
        homeBody: (time, day, pos) => `§7${time}  ·  Day ${day}\n§7${pos}§r\n`,
        back: "Back",
        close: "Close",
        ok: "OK",
        cancel: "Cancel",

        appContacts: "Contacts",
        appMessages: "Messages",
        appMaps: "Maps",
        appClock: "Clock",
        appWeather: "Weather",
        appFlashlight: "Flashlight",
        appCalculator: "Calculator",
        appVitals: "Vitals",
        appSettings: "Settings",

        contactsTitle: "Contacts",
        contactsEmpty: "Nobody else is in this world.",
        contactsYou: " §7(you)",

        messagesTitle: "New message",
        messagesTo: "To",
        messagesText: "Message",
        messagesPlaceholder: "Hello!",
        messagesEmpty: "Type something first.",
        messagesSent: (name) => `§aSent to §f${name}§a.`,
        messagesGone: "That player left the world.",
        messagesFrom: (name) => `§b[${name}]§r`,

        mapsTitle: "Maps",
        mapsBody: (x, y, z, dim, facing) =>
            `§7Coordinates§r\n${x}, ${y}, ${z}\n\n§7Dimension§r\n${dim}\n\n§7Facing§r\n${facing}`,
        mapsPinSet: "Pin this spot",
        mapsPinClear: "Clear pin",
        mapsPin: (x, y, z, dist) => `\n\n§7Pin§r\n${x}, ${y}, ${z} §7(${dist} m)`,
        mapsPinSaved: "§aPin saved.",
        mapsPinCleared: "§7Pin cleared.",

        clockTitle: "Clock",
        clockBody: (time, day, until) => `§l${time}§r\n\n§7Day ${day}§r\n\n${until}`,
        clockUntilNight: (t) => `§eNight in ${t}`,
        clockUntilDay: (t) => `§bSunrise in ${t}`,

        weatherTitle: "Weather",
        weatherBody: "Control the weather in your dimension.",
        weatherClear: "Clear",
        weatherRain: "Rain",
        weatherThunder: "Thunderstorm",
        weatherDone: "§aWeather changed.",
        weatherFailed: "§cFailed: operator permission required.",

        flashOn: "Turn flashlight on",
        flashOff: "Turn flashlight off",
        flashTitle: "Flashlight",
        flashBody: (state) => `Flashlight: ${state}`,
        on: "§aon",
        off: "§7off",

        calcTitle: "Calculator",
        calcA: "First number",
        calcB: "Second number",
        calcOp: "Operation",
        calcBad: "§cThat is not a number.",
        calcDivZero: "§cCannot divide by zero.",
        calcResult: (expr, value) => `${expr}\n\n§l§a${value}`,

        vitalsTitle: "Vitals",
        vitalsBody: (hp, max, lvl, pos, dim, effects) =>
            `§7Health§r\n${hp} / ${max}\n\n§7Level§r\n${lvl}\n\n§7Position§r\n${pos}\n\n§7Dimension§r\n${dim}\n\n§7Effects§r\n${effects}`,
        vitalsNoEffects: "none",

        settingsTitle: "Settings",
        settingsLang: "Language",
        settingsSound: "Sounds",
        settingsAbout: "§7ChikPhone 1.0 — ChikLow§r",
        settingsSaved: "§aSaved.",

        hint: "§7ChikPhone: hold the phone and press §fUse§7, or type §f!phone§7 in chat.",
    },
};

const FACINGS = {
    uk: ["Південь", "Захід", "Північ", "Схід"],
    en: ["South", "West", "North", "East"],
};

/* --------------------------------------------------------------- storage */

// Dynamic properties are the persistent store; the Map is a fallback in case
// a world has them unavailable, so the phone still works for the session.
const memory = new Map();

function read(player, key, fallback) {
    try {
        const value = player.getDynamicProperty(key);
        if (value !== undefined) {
            return value;
        }
    } catch {
        /* fall through to memory */
    }
    const local = memory.get(player.id + ":" + key);
    return local === undefined ? fallback : local;
}

function write(player, key, value) {
    memory.set(player.id + ":" + key, value);
    try {
        player.setDynamicProperty(key, value);
    } catch {
        /* memory-only for this session */
    }
}

function lang(player) {
    return read(player, "chikphone:lang", "uk") === "en" ? "en" : "uk";
}

function t(player) {
    return STRINGS[lang(player)];
}

function soundsOn(player) {
    return read(player, "chikphone:sounds", true) !== false;
}

function click(player) {
    if (soundsOn(player)) {
        try {
            player.playSound("random.click", { volume: 0.4, pitch: 1.6 });
        } catch {
            /* sound is cosmetic */
        }
    }
}

/* ----------------------------------------------------------------- utils */

const sleep = (ticks) => new Promise((resolve) => system.runTimeout(resolve, ticks));

/**
 * Forms refuse to open while the player has a screen up (chat, inventory,
 * the pause menu). Retry for a few seconds instead of silently doing nothing.
 */
async function show(player, form) {
    for (let attempt = 0; attempt < 40; attempt++) {
        const response = await form.show(player);
        if (response.canceled && response.cancelationReason === FormCancelationReason.UserBusy) {
            await sleep(10);
            continue;
        }
        return response;
    }
    return undefined;
}

function round(value) {
    return Math.round(value);
}

function formatTime(ticks) {
    const day = ((ticks % 24000) + 24000) % 24000;
    const hour = Math.floor(day / 1000 + 6) % 24;
    const minute = Math.floor(((day % 1000) * 60) / 1000);
    return `${String(hour).padStart(2, "0")}:${String(minute).padStart(2, "0")}`;
}

function formatDuration(ticks) {
    const seconds = Math.max(0, Math.floor(ticks / 20));
    return `${Math.floor(seconds / 60)}:${String(seconds % 60).padStart(2, "0")}`;
}

function timeOfDay() {
    try {
        return world.getTimeOfDay();
    } catch {
        return 0;
    }
}

function dayNumber() {
    try {
        return world.getDay();
    } catch {
        return 0;
    }
}

function facing(player) {
    const yaw = player.getRotation().y;
    const index = ((Math.round(yaw / 90) % 4) + 4) % 4;
    return FACINGS[lang(player)][index];
}

function dimensionName(player) {
    return player.dimension.id.replace("minecraft:", "");
}

function positionText(player) {
    const p = player.location;
    return `${round(p.x)}, ${round(p.y)}, ${round(p.z)}`;
}

/* ------------------------------------------------------------------ home */

const APPS = [
    { key: "appContacts", open: contactsApp },
    { key: "appMessages", open: (player) => messagesApp(player) },
    { key: "appMaps", open: mapsApp },
    { key: "appClock", open: clockApp },
    { key: "appWeather", open: weatherApp },
    { key: "appFlashlight", open: flashlightApp },
    { key: "appCalculator", open: calculatorApp },
    { key: "appVitals", open: vitalsApp },
    { key: "appSettings", open: settingsApp },
];

export async function openHome(player) {
    const s = t(player);
    const form = new ActionFormData()
        .title(s.home)
        .body(s.homeBody(formatTime(timeOfDay()), dayNumber(), positionText(player)));

    for (const app of APPS) {
        form.button(s[app.key]);
    }
    form.button(s.close);

    const response = await show(player, form);
    if (!response || response.canceled || response.selection === undefined) {
        return;
    }
    if (response.selection >= APPS.length) {
        return;
    }

    click(player);
    await APPS[response.selection].open(player);
}

/* ------------------------------------------------------------------ apps */

async function contactsApp(player) {
    const s = t(player);
    const players = world.getAllPlayers();

    const form = new ActionFormData().title(s.contactsTitle);
    if (players.length <= 1) {
        form.body(s.contactsEmpty);
    }
    for (const other of players) {
        form.button(other.name + (other.id === player.id ? s.contactsYou : ""));
    }
    form.button(s.back);

    const response = await show(player, form);
    if (!response || response.canceled || response.selection === undefined) {
        return;
    }
    click(player);

    if (response.selection >= players.length) {
        await openHome(player);
        return;
    }
    await messagesApp(player, players[response.selection].name);
}

async function messagesApp(player, preselected) {
    const s = t(player);
    const names = world.getAllPlayers().map((p) => p.name);
    if (names.length === 0) {
        await openHome(player);
        return;
    }

    const index = Math.max(0, names.indexOf(preselected ?? player.name));
    const form = new ModalFormData()
        .title(s.messagesTitle)
        .dropdown(s.messagesTo, names, index)
        .textField(s.messagesText, s.messagesPlaceholder, "");

    const response = await show(player, form);
    if (!response || response.canceled || !response.formValues) {
        await openHome(player);
        return;
    }

    const [targetIndex, text] = response.formValues;
    const message = String(text ?? "").trim();
    if (message.length === 0) {
        player.sendMessage(s.messagesEmpty);
        await openHome(player);
        return;
    }

    const targetName = names[targetIndex];
    const target = world.getAllPlayers().find((p) => p.name === targetName);
    if (!target) {
        player.sendMessage(s.messagesGone);
        await openHome(player);
        return;
    }

    target.sendMessage(`${s.messagesFrom(player.name)} ${message}`);
    if (target.id !== player.id) {
        player.sendMessage(s.messagesSent(targetName));
    }
    try {
        target.playSound("random.orb", { volume: 0.6, pitch: 1.8 });
    } catch {
        /* cosmetic */
    }
    await openHome(player);
}

async function mapsApp(player) {
    const s = t(player);
    const p = player.location;

    let body = s.mapsBody(round(p.x), round(p.y), round(p.z), dimensionName(player), facing(player));

    const pin = readPin(player);
    if (pin) {
        const distance = Math.hypot(p.x - pin.x, p.y - pin.y, p.z - pin.z);
        body += s.mapsPin(pin.x, pin.y, pin.z, round(distance));
    }

    const form = new ActionFormData()
        .title(s.mapsTitle)
        .body(body)
        .button(s.mapsPinSet)
        .button(s.mapsPinClear)
        .button(s.back);

    const response = await show(player, form);
    if (!response || response.canceled) {
        return;
    }
    click(player);

    if (response.selection === 0) {
        write(player, "chikphone:pin", `${round(p.x)},${round(p.y)},${round(p.z)}`);
        player.sendMessage(s.mapsPinSaved);
        await mapsApp(player);
    } else if (response.selection === 1) {
        write(player, "chikphone:pin", "");
        player.sendMessage(s.mapsPinCleared);
        await mapsApp(player);
    } else {
        await openHome(player);
    }
}

function readPin(player) {
    const raw = read(player, "chikphone:pin", "");
    if (typeof raw !== "string" || raw.length === 0) {
        return undefined;
    }
    const parts = raw.split(",").map(Number);
    if (parts.length !== 3 || parts.some((n) => !Number.isFinite(n))) {
        return undefined;
    }
    return { x: parts[0], y: parts[1], z: parts[2] };
}

async function clockApp(player) {
    const s = t(player);
    const ticks = ((timeOfDay() % 24000) + 24000) % 24000;
    const isDay = ticks < 12000;
    const until = isDay
        ? s.clockUntilNight(formatDuration(12000 - ticks))
        : s.clockUntilDay(formatDuration(((23000 - ticks) % 24000 + 24000) % 24000));

    const form = new ActionFormData()
        .title(s.clockTitle)
        .body(s.clockBody(formatTime(ticks), dayNumber(), until))
        .button(s.back);

    await show(player, form);
    click(player);
    await openHome(player);
}

async function weatherApp(player) {
    const s = t(player);
    const form = new ActionFormData()
        .title(s.weatherTitle)
        .body(s.weatherBody)
        .button(s.weatherClear)
        .button(s.weatherRain)
        .button(s.weatherThunder)
        .button(s.back);

    const response = await show(player, form);
    if (!response || response.canceled || response.selection === undefined) {
        return;
    }
    click(player);

    const commands = ["weather clear", "weather rain", "weather thunder"];
    if (response.selection < commands.length) {
        try {
            player.runCommand(commands[response.selection]);
            player.sendMessage(s.weatherDone);
        } catch {
            player.sendMessage(s.weatherFailed);
        }
    }
    await openHome(player);
}

async function flashlightApp(player) {
    const s = t(player);
    let active = false;
    try {
        active = player.getEffect("night_vision") !== undefined;
    } catch {
        active = read(player, "chikphone:flash", false) === true;
    }

    const form = new ActionFormData()
        .title(s.flashTitle)
        .body(s.flashBody(active ? s.on : s.off))
        .button(active ? s.flashOff : s.flashOn)
        .button(s.back);

    const response = await show(player, form);
    if (!response || response.canceled) {
        return;
    }
    click(player);
    if (response.selection !== 0) {
        await openHome(player);
        return;
    }

    try {
        if (active) {
            player.removeEffect("night_vision");
            write(player, "chikphone:flash", false);
        } else {
            // Long duration, refreshed whenever the player toggles it again.
            player.addEffect("night_vision", 20 * 60 * 10, { amplifier: 0, showParticles: false });
            write(player, "chikphone:flash", true);
        }
    } catch {
        /* effect API unavailable */
    }
    await flashlightApp(player);
}

const OPERATORS = ["+", "-", "*", "/"];

async function calculatorApp(player) {
    const s = t(player);
    const form = new ModalFormData()
        .title(s.calcTitle)
        .textField(s.calcA, "0", "")
        .dropdown(s.calcOp, OPERATORS, 0)
        .textField(s.calcB, "0", "");

    const response = await show(player, form);
    if (!response || response.canceled || !response.formValues) {
        await openHome(player);
        return;
    }

    const [rawA, opIndex, rawB] = response.formValues;
    const a = Number(String(rawA).replace(",", "."));
    const b = Number(String(rawB).replace(",", "."));
    if (!Number.isFinite(a) || !Number.isFinite(b)) {
        player.sendMessage(s.calcBad);
        await calculatorApp(player);
        return;
    }

    const op = OPERATORS[opIndex];
    if (op === "/" && b === 0) {
        player.sendMessage(s.calcDivZero);
        await calculatorApp(player);
        return;
    }

    const value = op === "+" ? a + b : op === "-" ? a - b : op === "*" ? a * b : a / b;
    const rounded = Math.round(value * 1e6) / 1e6;

    const result = new MessageFormData()
        .title(s.calcTitle)
        .body(s.calcResult(`${a} ${op} ${b} =`, rounded))
        .button1(s.calcTitle)
        .button2(s.back);

    const again = await show(player, result);
    click(player);
    if (again && !again.canceled && again.selection === 0) {
        await calculatorApp(player);
    } else {
        await openHome(player);
    }
}

async function vitalsApp(player) {
    const s = t(player);

    let hp = 20;
    let max = 20;
    try {
        const health = player.getComponent("minecraft:health");
        hp = Math.ceil(health?.currentValue ?? 20);
        max = Math.round(health?.effectiveMax ?? 20);
    } catch {
        /* defaults */
    }

    let effects = s.vitalsNoEffects;
    try {
        const list = player.getEffects().map((e) => String(e.typeId ?? e.displayName).replace("minecraft:", ""));
        if (list.length > 0) {
            effects = list.join(", ");
        }
    } catch {
        /* defaults */
    }

    const form = new ActionFormData()
        .title(s.vitalsTitle)
        .body(s.vitalsBody(hp, max, player.level ?? 0, positionText(player), dimensionName(player), effects))
        .button(s.back);

    await show(player, form);
    click(player);
    await openHome(player);
}

async function settingsApp(player) {
    const s = t(player);
    const languages = ["Українська", "English"];

    const form = new ModalFormData()
        .title(s.settingsTitle)
        .dropdown(s.settingsLang, languages, lang(player) === "en" ? 1 : 0)
        .toggle(s.settingsSound, soundsOn(player));

    const response = await show(player, form);
    if (!response || response.canceled || !response.formValues) {
        await openHome(player);
        return;
    }

    const [langIndex, sounds] = response.formValues;
    write(player, "chikphone:lang", langIndex === 1 ? "en" : "uk");
    write(player, "chikphone:sounds", sounds === true);

    player.sendMessage(t(player).settingsSaved);
    player.sendMessage(t(player).settingsAbout);
    await openHome(player);
}

/* ---------------------------------------------------------------- events */

world.afterEvents.itemUse.subscribe((event) => {
    if (event.itemStack?.typeId !== PHONE_ITEM) {
        return;
    }
    const player = event.source;
    if (!player || player.typeId !== "minecraft:player") {
        return;
    }
    // Forms cannot be shown from inside the event callback itself.
    system.run(() => {
        openHome(player).catch(() => {});
    });
});

try {
    world.beforeEvents.chatSend.subscribe((event) => {
        const message = event.message.trim().toLowerCase();
        if (message !== "!phone" && message !== "!телефон") {
            return;
        }
        event.cancel = true;
        const player = event.sender;
        system.run(() => {
            openHome(player).catch(() => {});
        });
    });
} catch {
    /* chat hook unavailable on this version; the item still works */
}

try {
    world.afterEvents.playerSpawn.subscribe((event) => {
        if (!event.initialSpawn) {
            return;
        }
        system.runTimeout(() => {
            try {
                event.player.sendMessage(t(event.player).hint);
            } catch {
                /* player left */
            }
        }, 60);
    });
} catch {
    /* spawn hook unavailable */
}
