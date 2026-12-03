package ru.thoughts;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Меню настроек на Cloth Config. */
public final class Settings {
    private static final Map<String, String> TITLES = new LinkedHashMap<>();

    static {
        TITLES.put("join", "Вход в мир");
        TITLES.put("idle", "Случайные мысли");
        TITLES.put("hurt", "Получен урон");
        TITLES.put("low_health", "Мало здоровья");
        TITLES.put("hungry", "Голод");
        TITLES.put("air", "Кончается воздух");
        TITLES.put("monster", "Монстр рядом");
        TITLES.put("night", "Наступила ночь");
        TITLES.put("rain", "Дождь");
        TITLES.put("diamond", "Найден алмаз");
        TITLES.put("nether", "Незер");
        TITLES.put("end", "Энд");
        TITLES.put("sneak", "Крадётся");
        TITLES.put("sprint", "Бежит");
        TITLES.put("jump", "Прыжок");
        TITLES.put("swim", "Плывёт");
        TITLES.put("fire", "Горит");
        TITLES.put("fall", "Падает");
        TITLES.put("ride", "Едет верхом");
        TITLES.put("sleep", "Спит");
        TITLES.put("fishing", "Рыбачит");
        TITLES.put("morning", "Утро");
        TITLES.put("thunder", "Гроза");
        TITLES.put("healed", "Вылечился");
        TITLES.put("level_up", "Новый уровень");
        TITLES.put("deep", "Глубоко под землёй");
        TITLES.put("high", "Высоко");
        TITLES.put("still", "Долго стоит");
        TITLES.put("sword", "В руке меч");
        TITLES.put("pickaxe", "В руке кирка");
        TITLES.put("axe", "В руке топор");
        TITLES.put("torch", "В руке факел");
        TITLES.put("bow", "В руке лук");
        TITLES.put("food", "В руке еда");
        TITLES.put("empty_hand", "Пустая рука");
        TITLES.put("see_cow", "Видит корову");
        TITLES.put("see_pig", "Видит свинью");
        TITLES.put("see_sheep", "Видит овцу");
        TITLES.put("see_chicken", "Видит курицу");
        TITLES.put("see_wolf", "Видит волка");
        TITLES.put("see_cat", "Видит кошку");
        TITLES.put("see_villager", "Видит жителя");
        TITLES.put("look_flower", "Смотрит на цветок");
        TITLES.put("look_ore", "Смотрит на руду");
        TITLES.put("look_water", "Замечает воду");
        TITLES.put("look_lava", "Замечает лаву");
        TITLES.put("look_chest", "Смотрит на сундук");
        TITLES.put("look_craft", "Смотрит на верстак");
        TITLES.put("look_furnace", "Смотрит на печь");
        TITLES.put("look_bed", "Смотрит на кровать");
        TITLES.put("look_log", "Смотрит на дерево");
        TITLES.put("argue", "Споры с самим собой");
        TITLES.put("trait_0", "Характер: новичок");
        TITLES.put("trait_1", "Характер: уверенный");
        TITLES.put("trait_2", "Характер: хвастун");
        TITLES.put("trait_3", "Характер: закалённый");
        TITLES.put("trait_4", "Характер: мудрец");
        TITLES.put("stage_1", "Открытие: уверенный");
        TITLES.put("stage_2", "Открытие: хвастун");
        TITLES.put("stage_3", "Открытие: закалённый");
        TITLES.put("stage_4", "Открытие: мудрец");
    }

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
        look.addEntry(entry.startBooleanToggle(text("Стиль субтитров"), config.transparentStyle)
                .setDefaultValue(def.transparentStyle)
                .setYesNoTextSupplier(v -> text(v ? "Прозрачный с 3D игроком" : "Классический"))
                .setTooltip(text("Свои цвета рамки и фона действуют только в классическом стиле"))
                .setSaveConsumer(v -> config.transparentStyle = v).build());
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

        sound.addEntry(entry.startBooleanToggle(text("Звук «хмм» перед мыслью"), config.introSound)
                .setDefaultValue(def.introSound)
                .setTooltip(text("Сначала появляются субтитры и звучит «хмм», потом печатается мысль"))
                .setSaveConsumer(v -> config.introSound = v).build());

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

        often.addEntry(entry.startBooleanToggle(text("Споры с самим собой"), config.arguments)
                .setDefaultValue(def.arguments)
                .setSaveConsumer(v -> config.arguments = v).build());
        often.addEntry(entry.startBooleanToggle(text("Характер растёт по ходу игры"), config.character)
                .setDefaultValue(def.character)
                .setSaveConsumer(v -> config.character = v).build());

        // редактор фраз: по списку на каждое событие
        ConfigCategory words = builder.getOrCreateCategory(text("Фразы"));
        words.addEntry(entry.startTextDescription(text(
                "Открой событие и нажми «+», чтобы добавить фразу. Пустой список отключает мысли об этом. Знак | делит фразу на реплики."))
                .build());
        Map<String, List<String>> standard = Config.defaults();
        TITLES.forEach((key, title) -> words.addEntry(entry
                .startStrList(text(title), new ArrayList<>(config.phrases.getOrDefault(key, List.of())))
                .setDefaultValue(() -> new ArrayList<>(standard.get(key)))
                .setInsertInFront(false)
                .setSaveConsumer(list -> config.phrases.put(key, list.stream()
                        .map(String::trim)
                        .filter(phrase -> !phrase.isEmpty())
                        .distinct()
                        .toList()))
                .build()));

        Screen screen = builder.build();
        VoiceDrop.settingsScreen = screen;
        return screen;
    }

    private static String hex(int color) {
        return String.format("#%06X", color & 0xFFFFFF);
    }
}
