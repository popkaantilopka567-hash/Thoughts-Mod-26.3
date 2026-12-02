package ru.thoughts;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** Решает, о чём и когда думает персонаж. */
public class Triggers {
    private final Config config;
    private final ThoughtHud hud;
    private final Random random = new Random();
    private final Map<String, Long> cooldowns = new HashMap<>();
    private final Map<String, String> last = new HashMap<>();

    private ClientLevel level;
    private long ticks, nextIdle;
    private float health;
    private boolean night, rain, diamonds;

    public Triggers(Config config, ThoughtHud hud) {
        this.config = config;
        this.hud = hud;
    }

    public void tick(Minecraft client) {
        LocalPlayer player = client.player;
        if (player == null || client.level == null) {
            level = null;
            hud.clear();
            return;
        }
        if (client.isPaused()) return;
        ticks++;

        if (level != client.level) {
            boolean joined = level == null;
            level = client.level;
            health = player.getHealth();
            night = level.isDarkOutside();
            rain = level.isRaining();
            diamonds = hasDiamond(player);
            nextIdle = ticks + idleDelay();
            if (level.dimension() == Level.NETHER) think("nether", false);
            else if (level.dimension() == Level.END) think("end", false);
            else if (joined) think("join", true);
            return;
        }
        if (!player.isAlive()) {
            hud.clear();
            return;
        }

        if (player.getHealth() < health - 0.5f) think(player.getHealth() <= 6 ? "low_health" : "hurt", false);
        health = player.getHealth();

        if (ticks % 20 != 0) return;

        if (player.isUnderWater() && player.getAirSupply() < 100) think("air", false);
        if (player.getFoodData().getFoodLevel() <= 6) think("hungry", false);
        if (!level.getEntities(player, player.getBoundingBox().inflate(8), e -> e instanceof Enemy).isEmpty()) {
            think("monster", false);
        }

        boolean nowDiamonds = hasDiamond(player);
        if (nowDiamonds && !diamonds) think("diamond", true);
        diamonds = nowDiamonds;

        if (level.dimension() == Level.OVERWORLD) {
            boolean nowNight = level.isDarkOutside() && !level.isRaining();
            if (nowNight && !night) think("night", false);
            night = nowNight;
            boolean nowRain = level.isRaining();
            if (nowRain && !rain) think("rain", false);
            rain = nowRain;
        }

        if (ticks >= nextIdle && !hud.isBusy()) {
            think("idle", true);
            nextIdle = ticks + idleDelay();
        }
    }

    private long idleDelay() {
        int min = Math.max(10, config.idleMinSeconds);
        int max = Math.max(min, config.idleMaxSeconds);
        return 20L * (min + random.nextInt(max - min + 1));
    }

    private static boolean hasDiamond(LocalPlayer player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(Items.DIAMOND)) return true;
        }
        return false;
    }

    private void think(String key, boolean good) {
        List<String> list = config.phrases.get(key);
        if (list == null || list.isEmpty()) return;
        if (ticks < cooldowns.getOrDefault(key, 0L)) return;
        boolean urgent = key.equals("low_health") || key.equals("air");
        if (hud.isBusy() && !urgent) return;

        String text = list.get(random.nextInt(list.size()));
        if (list.size() > 1) {
            while (text.equals(last.get(key))) text = list.get(random.nextInt(list.size()));
        }
        last.put(key, text);
        cooldowns.put(key, ticks + 20L * 60);
        hud.show(text, good);
    }
}
