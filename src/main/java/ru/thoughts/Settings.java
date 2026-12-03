package ru.thoughts;

import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Меню настроек на Cloth Config. */
public final class Settings {
    private Settings() {
    }

    private static Component text(String value) {
        return Component.literal(value);
    }

    public static Screen create(Screen parent) {
        Config config = ThoughtsClient.config;
        Config def = new Config();

        ConfigBuilder builder = ConfigBuilder.create()
                .setParentScreen(parent)
                .setTitle(text("Мысли игрока"))
                .setSavingRunnable(() -> {
                    config.save();
                    ThoughtsClient.hud.voice.reload();
                });
        ConfigEntryBuilder entry = builder.entryBuilder();

        ConfigCategory look = builder.getOrCreateCategory(text("Субтитры"));
        look.addEntry(entry.startBooleanToggle(text("Свои цвета"), config.customColors)
                .setDefaultValue(def.customColors)
                .setTooltip(text("Выключено: синяя или зелёная плашка по настроению"))
                .setSaveConsumer(v -> config.customColors = v).build());
        look.addEntry(entry.startColorField(text("Цвет рамки"), Config.rgb(config.borderColor, 0x286485))
                .setDefaultValue(0x286485)
                .setSaveConsumer(v -> config.borderColor = hex(v)).build());
        look.addEntry(entry.startColorField(text("Цвет фона"), Config.rgb(config.backgroundColor, 0x082C4C))
                .setDefaultValue(0x082C4C)
                .setSaveConsumer(v -> config.backgroundColor = hex(v)).build());
        look.addEntry(entry.startColorField(text("Цвет текста"), Config.rgb(config.textColor, 0xFFFFFF))
                .setDefaultValue(0xFFFFFF)
                .setSaveConsumer(v -> config.textColor = hex(v)).build());
        look.addEntry(entry.startIntSlider(text("Высота над низом экрана"), config.bottomOffset, 0, 200)
                .setDefaultValue(def.bottomOffset)
                .setSaveConsumer(v -> config.bottomOffset = v).build());
        look.addEntry(entry.startFloatField(text("Скорость печати (букв за тик)"), config.charsPerTick)
                .setMin(0.1f).setMax(10f)
                .setDefaultValue(def.charsPerTick)
                .setSaveConsumer(v -> config.charsPerTick = v).build());
        look.addEntry(entry.startIntSlider(text("Сколько держится текст (тики)"), config.holdTicks, 20, 400)
                .setDefaultValue(def.holdTicks)
                .setSaveConsumer(v -> config.holdTicks = v).build());

        ConfigCategory sound = builder.getOrCreateCategory(text("Звук"));
        sound.addEntry(entry.startTextDescription(text(
                "Перетащи .wav файл прямо в это окно, чтобы поставить свой звук."))
                .build());
        sound.addEntry(entry.startTextDescription(text(ThoughtsClient.hud.voice.status)).build());
        sound.addEntry(entry.startIntSlider(text("Громкость"), config.volume, 0, 100)
                .setDefaultValue(def.volume)
                .setSaveConsumer(v -> config.volume = v).build());

        sound.addEntry(entry.startIntSlider(text("Скорость и тон (%)"), config.soundSpeed, 50, 200)
                .setDefaultValue(def.soundSpeed)
                .setTooltip(text("Больше 100: быстрее и выше. Меньше 100: медленнее и ниже"))
                .setSaveConsumer(v -> config.soundSpeed = v).build());

        ConfigCategory often = builder.getOrCreateCategory(text("Случайные мысли"));
        often.addEntry(entry.startIntField(text("Минимальная пауза (сек)"), config.idleMinSeconds)
                .setMin(10).setMax(3600)
                .setDefaultValue(def.idleMinSeconds)
                .setSaveConsumer(v -> config.idleMinSeconds = v).build());
        often.addEntry(entry.startIntField(text("Максимальная пауза (сек)"), config.idleMaxSeconds)
                .setMin(10).setMax(3600)
                .setDefaultValue(def.idleMaxSeconds)
                .setSaveConsumer(v -> config.idleMaxSeconds = v).build());

        often.addEntry(entry.startBooleanToggle(text("Мысли о мелочах"), config.minorThoughts)
                .setDefaultValue(def.minorThoughts)
                .setSaveConsumer(v -> config.minorThoughts = v).build());
        often.addEntry(entry.startIntSlider(text("Пауза между мелкими мыслями (сек)"), config.minorGapSeconds, 5, 120)
                .setDefaultValue(def.minorGapSeconds)
                .setSaveConsumer(v -> config.minorGapSeconds = v).build());

        Screen screen = builder.build();
        VoiceDrop.settingsScreen = screen;
        return screen;
    }

    private static String hex(int color) {
        return String.format("#%06X", color & 0xFFFFFF);
    }
}
