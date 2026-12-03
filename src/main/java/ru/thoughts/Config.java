package ru.thoughts;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;

/** Настройки и фразы: config/thoughts.json */
public class Config {
    int bottomOffset = 64;
    int holdTicks = 80;
    float charsPerTick = 1.2f;
    int idleMinSeconds = 90;
    int idleMaxSeconds = 180;
    int volume = 60;
    boolean arguments = true;
    boolean character = true;
    /** Открытая ступень характера для каждого мира и сервера. */
    Map<String, Integer> progress = new LinkedHashMap<>();
    boolean introSound = false;
    boolean transparentStyle = false;
    int soundSpeed = 100;
    boolean minorThoughts = true;
    int minorGapSeconds = 15;
    boolean customColors = false;
    String borderColor = "#286485";
    String backgroundColor = "#082C4C";
    String textColor = "#FFFFFF";
    Map<String, List<String>> phrases = defaults();

    static int rgb(String hex, int fallback) {
        if (hex == null || !hex.matches("#?[0-9a-fA-F]{6}")) return fallback;
        return Integer.parseInt(hex.replace("#", ""), 16);
    }

    void save() {
        try {
            Path path = FabricLoader.getInstance().getConfigDir().resolve("thoughts.json");
            Files.writeString(path, new GsonBuilder().setPrettyPrinting().create().toJson(this), StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("[thoughts] Не удалось сохранить конфиг: " + e);
        }
    }

    static Config load() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve("thoughts.json");
        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        Config config = new Config();
        try {
            if (Files.exists(path)) {
                Config read = gson.fromJson(Files.readString(path, StandardCharsets.UTF_8), Config.class);
                if (read != null && read.phrases != null) config = read;
                if (config.progress == null) config.progress = new LinkedHashMap<>();
                defaults().forEach(config.phrases::putIfAbsent);
                config.save();
                config.phrases.replaceAll((k, v) -> v == null ? List.of() : v.stream().distinct().toList());
                if (!(config.charsPerTick > 0)) config.charsPerTick = 1.2f;
            } else {
                Files.writeString(path, gson.toJson(config), StandardCharsets.UTF_8);
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("[thoughts] Не удалось прочитать конфиг: " + e);
        }
        return config;
    }

    static Map<String, List<String>> defaults() {
        Map<String, List<String>> map = new LinkedHashMap<>();
        map.put("join", List.of("Так, и снова этот мир. Что будем делать?", "Интересно, что меня ждёт сегодня."));
        map.put("idle", List.of("Здесь будто целый мир, полный фантазий.", "Может, построить что-нибудь красивое?", "Тихо... даже слишком.", "Интересно, что там за горизонтом?"));
        map.put("hurt", List.of("Ай! Это было больно.", "Надо быть осторожнее."));
        map.put("low_health", List.of("Мне совсем плохо. Надо уходить!", "Ещё один удар, и всё..."));
        map.put("hungry", List.of("В животе урчит. Пора перекусить.", "Я бы сейчас съел целый стейк."));
        map.put("air", List.of("Воздух кончается! Наверх!"));
        map.put("monster", List.of("Кто-то рядом. Я это чувствую.", "Лучше достать меч."));
        map.put("night", List.of("Темнеет. Пора искать кровать.", "Ночью тут неуютно."));
        map.put("rain", List.of("Дождь. Люблю этот звук.", "Опять промокну."));
        map.put("diamond", List.of("Алмазы! Вот это удача!"));
        map.put("nether", List.of("Как же тут жарко...", "Только бы не упасть в лаву."));
        map.put("end", List.of("Вот он, край света."));
        map.put("sneak", List.of("Тихо-тихо...", "Меня никто не видит. Наверное.", "Крадусь, как кот."));
        map.put("sprint", List.of("Бегу!", "Ветер в лицо!", "Только бы не выдохнуться."));
        map.put("jump", List.of("Хоп!", "Прыг-скок.", "Почти лечу."));
        map.put("swim", List.of("Водичка что надо.", "Плыву потихоньку.", "Надеюсь, тут нет утопленников."));
        map.put("fire", List.of("Горю! Горю!", "Воды, срочно воды!"));
        map.put("fall", List.of("Ой-ой, высоко!", "Только бы мягко приземлиться..."));
        map.put("ride", List.of("Поехали!", "Удобнее, чем пешком."));
        map.put("sleep", List.of("Спокойной ночи...", "Наконец-то можно отдохнуть."));
        map.put("fishing", List.of("Ловись, рыбка...", "Главное тут терпение."));
        map.put("morning", List.of("Доброе утро, мир.", "Солнце встало, пора за дела."));
        map.put("thunder", List.of("Ого, как гремит!", "В такую грозу лучше под крышей."));
        map.put("healed", List.of("Вот теперь я как новенький.", "Полегчало."));
        map.put("level_up", List.of("Чувствую, стал опытнее.", "Ещё уровень. Неплохо!"));
        map.put("deep", List.of("Глубоко я забрался.", "Темно и гулко... где-то тут руда."));
        map.put("high", List.of("Какой вид отсюда!", "Лучше не смотреть вниз."));
        map.put("still", List.of("Стою и думаю о своём.", "Минутка покоя.", "О чём я вообще хотел подумать?"));
        map.put("sword", List.of("С мечом как-то спокойнее.", "Ну, кто на меня?"));
        map.put("pickaxe", List.of("Пора копать.", "Камень сам себя не добудет."));
        map.put("axe", List.of("Деревья, берегитесь.", "Дров много не бывает."));
        map.put("torch", List.of("Да будет свет.", "Факелы лишними не бывают."));
        map.put("bow", List.of("Главное прицелиться.", "Хватит ли мне стрел?"));
        map.put("food", List.of("Выглядит вкусно.", "Может, перекусить?"));
        map.put("empty_hand", List.of("Руки свободны.", "Чем бы заняться?"));
        map.put("see_cow", List.of("Привет, бурёнка.", "Му-у-у."));
        map.put("see_pig", List.of("Какая милая свинка.", "Хрю."));
        map.put("see_sheep", List.of("Пушистая овечка.", "Из неё вышла бы хорошая кровать... то есть из шерсти."));
        map.put("see_chicken", List.of("Ко-ко-ко.", "Курица смотрит на меня с подозрением."));
        map.put("see_wolf", List.of("Хороший волчок. Хороший...", "Вот бы приручить."));
        map.put("see_cat", List.of("Кис-кис.", "Котик! Надо погладить."));
        map.put("see_villager", List.of("Интересно, что он продаёт.", "Хм-м, как они это говорят."));
        map.put("look_flower", List.of("Красивый цветок.", "Пахнет приятно."));
        map.put("look_ore", List.of("О, руда!", "Это мне пригодится."));
        map.put("look_water", List.of("Вода такая спокойная.", "Так и тянет искупаться."));
        map.put("look_lava", List.of("Лава. Держимся подальше.", "Горячо даже смотреть."));
        map.put("look_chest", List.of("Что же там внутри?", "Сундуки я люблю."));
        map.put("look_craft", List.of("Что бы такое смастерить?"));
        map.put("look_furnace", List.of("Печка греет душу.", "Не забыть бы про то, что плавится."));
        map.put("look_bed", List.of("Так и манит прилечь."));
        map.put("look_log", List.of("Хорошее дерево."));
        map.put("argue", List.of("Прыгну с этой горы. | Не прыгнешь. | У меня есть план. | Твой прошлый план кончился лавой.", "Пора навести порядок в сундуках. | Завтра. | Ты вчера так говорил. | И был абсолютно прав.", "Может, копать прямо вниз? | НЕТ. | Чуть-чуть? | Я кому сказал!", "Я отличный строитель. | Ты живёшь в земляной коробке. | Это стиль. | Это грязь.", "Кто съел весь хлеб? | Ты. | Не помню такого. | Зато желудок помнит.", "Я ничего не боюсь. | Сзади крипер. | ГДЕ?! | Шучу. Но было смешно.", "Мне нужен ещё один сундук. | У тебя их сорок. | Значит, сорок первый. | Логично... стоп, нет.", "Лягу спать пораньше. | Только схожу в шахту. | Это на пять минут? | Конечно. Как всегда, до утра."));
        map.put("trait_0", List.of("Я пока мало что умею... но стараюсь.", "А вдруг тут кто-то есть?", "Главное не паниковать. Паникую."));
        map.put("trait_1", List.of("С железом я уже не тот, что раньше.", "Кажется, у меня начинает получаться.", "Раньше я боялся темноты. Теперь только немного."));
        map.put("trait_2", List.of("Алмазы мне к лицу.", "Видели бы меня те, кто смеялся. Хотя никто не смеялся.", "Я, пожалуй, лучший шахтёр на свете."));
        map.put("trait_3", List.of("После Незера меня ничем не удивить.", "Крипер? Ну, встань в очередь.", "Я видел гаста вблизи. Ну, почти."));
        map.put("trait_4", List.of("Я видел край света. А дома всё равно лучше.", "Может, дело было не в драконе, а в пути.", "Когда-то я боялся одного зомби. Милые времена."));
        map.put("stage_1", List.of("Железо! Кажется, я начинаю становиться увереннее."));
        map.put("stage_2", List.of("Алмазы... Всё, теперь я буду немного зазнаваться."));
        map.put("stage_3", List.of("Я выжил в Незере. Что-то во мне изменилось."));
        map.put("stage_4", List.of("Энд... Теперь я смотрю на всё иначе."));
        return map;
    }
}
