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

    private static Map<String, List<String>> defaults() {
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
        return map;
    }
}
