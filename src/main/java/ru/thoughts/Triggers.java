package ru.thoughts;

import java.util.ArrayList;
import java.util.Collections;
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
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Решает, о чём и когда думает персонаж. */
public class Triggers {
    private final Config config;
    private final ThoughtHud hud;
    private final Random random = new Random();
    private final Map<String, Long> cooldowns = new HashMap<>();
    private final Map<String, String> last = new HashMap<>();

    private ClientLevel level;
    private long ticks, nextIdle, nextMinor;
    private int xp, stillSeconds;
    private double lastX, lastZ;
    private boolean wasHurt, thunder;
    private String held = "";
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
            nextMinor = ticks + 20L * 10;
            xp = player.experienceLevel;
            thunder = level.isThundering();
            wasHurt = false;
            held = player.getMainHandItem().getItem().getDescriptionId();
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

        if (player.isOnFire()) think("fire", false);
        if (player.getDeltaMovement().y < -0.9 && !player.isFallFlying() && !player.getAbilities().flying) {
            think("fall", false);
        }

        if (ticks % 20 != 0) return;

        if (config.character) grow(client, player);
        if (config.minorThoughts) minor(client, player);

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
            if (!level.isDarkOutside() && night && !level.isRaining()) think("morning", true);
            night = nowNight;
            boolean nowRain = level.isRaining();
            if (nowRain && !rain) think("rain", false);
            rain = nowRain;
        }

        if (ticks >= nextIdle && !hud.isBusy()) {
            // обычная мысль, спор с собой или фраза из открытого характера
            List<String> kinds = new ArrayList<>();
            kinds.add("idle");
            if (config.arguments) kinds.add("argue");
            if (config.character) kinds.add("trait_" + random.nextInt(stage(client) + 1));
            Collections.shuffle(kinds, random);
            for (String kind : kinds) {
                if (think(kind, true)) break;
            }
            nextIdle = ticks + idleDelay();
        }
    }

    /** Мысли о мелочах: проверяются раз в секунду, не чаще заданной паузы. */
    private void minor(Minecraft client, LocalPlayer player) {
        double dx = player.getX() - lastX, dz = player.getZ() - lastZ;
        stillSeconds = dx * dx + dz * dz < 0.01 ? stillSeconds + 1 : 0;
        lastX = player.getX();
        lastZ = player.getZ();

        // изменения запоминаются всегда, даже если сейчас идёт пауза
        String item = player.getMainHandItem().getItem().getDescriptionId();
        boolean newItem = !item.equals(held);
        held = item;
        boolean levelUp = player.experienceLevel > xp;
        xp = player.experienceLevel;
        if (player.getHealth() <= 10) wasHurt = true;
        boolean healed = wasHurt && player.getHealth() >= player.getMaxHealth();
        if (healed) wasHurt = false;
        boolean newThunder = level.isThundering() && !thunder;
        thunder = level.isThundering();

        if (ticks < nextMinor || hud.isBusy()) return;

        List<String> options = new ArrayList<>();
        if (levelUp) options.add("level_up");
        if (healed) options.add("healed");
        if (newThunder) options.add("thunder");
        if (player.isSleeping()) options.add("sleep");
        if (player.isPassenger()) options.add("ride");
        if (player.fishing != null) options.add("fishing");
        if (player.isInWater()) options.add("swim");
        if (player.isShiftKeyDown()) options.add("sneak");
        if (player.isSprinting()) options.add("sprint");
        if (!player.onGround() && player.getDeltaMovement().y > 0.1 && !player.isInWater()) options.add("jump");
        if (stillSeconds >= 20) options.add("still");
        if (level.dimension() == Level.OVERWORLD && player.getY() < 0) options.add("deep");
        if (level.dimension() == Level.OVERWORLD && player.getY() > 120) options.add("high");

        if (newItem) {
            if (item.endsWith("_sword")) options.add("sword");
            else if (item.endsWith("_pickaxe")) options.add("pickaxe");
            else if (item.endsWith("_axe")) options.add("axe");
            else if (item.endsWith(".torch")) options.add("torch");
            else if (item.endsWith(".bow")) options.add("bow");
            else if (item.endsWith(".bread") || item.endsWith(".apple") || item.contains("cooked_")) options.add("food");
            else if (player.getMainHandItem().isEmpty()) options.add("empty_hand");
        }

        for (var entity : level.getEntities(player, player.getBoundingBox().inflate(6), e -> player.hasLineOfSight(e))) {
            String id = entity.getType().getDescriptionId();
            for (String animal : new String[] {"cow", "pig", "sheep", "chicken", "wolf", "cat", "villager"}) {
                if (id.equals("entity.minecraft." + animal)) options.add("see_" + animal);
            }
        }

        if (client.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            String block = level.getBlockState(hit.getBlockPos()).getBlock().getDescriptionId();
            if (block.endsWith("_ore")) options.add("look_ore");
            else if (block.endsWith("poppy") || block.endsWith("dandelion") || block.endsWith("_tulip")) options.add("look_flower");
            else if (block.endsWith(".chest")) options.add("look_chest");
            else if (block.endsWith("crafting_table")) options.add("look_craft");
            else if (block.endsWith(".furnace")) options.add("look_furnace");
            else if (block.endsWith("_bed")) options.add("look_bed");
            else if (block.endsWith("_log")) options.add("look_log");
        }
        // прицел не видит жидкости, поэтому проверяем блок под ногами и перед игроком
        for (var pos : new BlockPos[] {player.blockPosition().below(), player.blockPosition().relative(player.getDirection(), 2).below()}) {
            String block = level.getBlockState(pos).getBlock().getDescriptionId();
            if (block.equals("block.minecraft.lava")) options.add("look_lava");
            else if (block.equals("block.minecraft.water") && !player.isInWater()) options.add("look_water");
        }

        Collections.shuffle(options, random);
        for (String key : options) {
            if (think(key, true)) {
                nextMinor = ticks + 20L * Math.max(5, config.minorGapSeconds);
                return;
            }
        }
    }

    private static String worldKey(Minecraft client) {
        if (client.getSingleplayerServer() != null) {
            return "world:" + client.getSingleplayerServer().getWorldData().getLevelName();
        }
        return client.getCurrentServer() != null ? "server:" + client.getCurrentServer().ip : "other";
    }

    private int stage(Minecraft client) {
        Integer saved = config.progress.get(worldKey(client));
        return saved == null ? 0 : Math.max(0, Math.min(4, saved));
    }

    /** Ступени: железо, алмазы, Незер, Энд. Назад характер не откатывается. */
    private void grow(Minecraft client, LocalPlayer player) {
        int reached = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            var item = player.getInventory().getItem(i);
            if (item.is(Items.IRON_INGOT)) reached = Math.max(reached, 1);
            if (item.is(Items.DIAMOND)) reached = Math.max(reached, 2);
        }
        if (level.dimension() == Level.NETHER) reached = 3;
        if (level.dimension() == Level.END) reached = 4;

        if (reached <= stage(client) || hud.isBusy()) return;
        config.progress.put(worldKey(client), reached);
        config.save();
        think("stage_" + reached, true);
    }

    /** Для команды /thoughts argue. */
    void argue() {
        cooldowns.remove("argue");
        hud.clear();
        think("argue", true);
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

    private boolean think(String key, boolean good) {
        List<String> list = config.phrases.get(key);
        if (list == null || list.isEmpty()) return false;
        if (ticks < cooldowns.getOrDefault(key, 0L)) return false;
        boolean urgent = key.equals("low_health") || key.equals("air") || key.equals("fire");
        if (hud.isBusy() && !urgent) return false;

        String text = list.get(random.nextInt(list.size()));
        if (list.size() > 1) {
            while (text.equals(last.get(key))) text = list.get(random.nextInt(list.size()));
        }
        last.put(key, text);
        cooldowns.put(key, ticks + 20L * (urgent ? 30 : 90));
        hud.show(text, good);
        return true;
    }
}
