package ru.thoughts;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** Плашка с головой игрока и текстом. */
public class ThoughtHud {
    private static final int W = 200, H = 40, CLASSIC_TEXT_X = 39, MODEL_TEXT_X = 58;
    private static final int APPEAR = 8, FADE = 10;

    private final Config config;
    final Voice voice;
    private List<String> lines = List.of();
    private boolean good, modern;
    private int textX = CLASSIC_TEXT_X;
    private int age, length, total;
    private int typeStart = APPEAR;
    private boolean intro;
    private final Deque<String> replies = new ArrayDeque<>();

    public ThoughtHud(Config config) {
        this.config = config;
        this.voice = new Voice(config);
    }

    public boolean isBusy() {
        return !lines.isEmpty();
    }

    /** Знак | делит мысль на реплики, которые идут одна за другой. */
    public void show(String text, boolean goodMood) {
        replies.clear();
        for (String part : text.split("\\|")) {
            if (!part.isBlank()) replies.add(part.trim());
        }
        if (!replies.isEmpty()) start(replies.poll(), goodMood, config.introSound);
    }

    private void start(String text, boolean goodMood, boolean withIntro) {
        // стиль запоминается на всю мысль, чтобы перенос строк совпадал с плашкой
        modern = config.transparentStyle;
        textX = modern ? MODEL_TEXT_X : CLASSIC_TEXT_X;
        lines = wrap(Minecraft.getInstance().font, text, W - textX - 7);
        voice.stop();
        voice.stopIntro();
        // с «хмм»: плашка появляется, звучит «хмм», и только потом печатается мысль
        intro = withIntro;
        typeStart = APPEAR + (intro ? voice.introTicks() + 3 : 0);
        good = goodMood;
        age = 0;
        length = lines.stream().mapToInt(String::length).sum();
        total = typeStart + (int) Math.ceil(length / config.charsPerTick) + (replies.isEmpty() ? config.holdTicks : config.holdTicks / 2) + FADE;
    }

    public void clear() {
        replies.clear();
        lines = List.of();
        voice.stop();
        voice.stopIntro();
    }

    /** Включает звук ровно на то время, пока печатается текст. */
    public void sync(boolean paused) {
        float typed = (age - typeStart) * config.charsPerTick;
        if (paused) voice.stopIntro();
        if (!paused && isBusy() && age >= typeStart && typed < length) voice.start();
        else voice.stop();
    }

    public void tick() {
        if (!isBusy()) return;
        age++;
        if (intro && age == APPEAR) voice.playIntro();
        if (age >= total) {
            if (replies.isEmpty()) clear();
            else start(replies.poll(), good, false);
        }
    }

    private static List<String> wrap(Font font, String text, int maxWidth) {
        List<String> result = new ArrayList<>();
        String line = "";
        for (String word : text.split(" ")) {
            String next = line.isEmpty() ? word : line + " " + word;
            if (font.width(next) > maxWidth && !line.isEmpty()) {
                result.add(line);
                line = word;
            } else {
                line = next;
            }
        }
        result.add(line);
        // в плашку помещается не больше трёх строк
        return result.size() > 3 ? result.subList(0, 3) : result;
    }

    private static int alpha(int rgb, float a) {
        return ((int) (a * 255) << 24) | rgb;
    }

    /** Рамка плашки; используется и в игре, и в предпросмотре настроек. */
    static void drawBox(GuiGraphicsExtractor g, Config config, boolean good, float a) {
        int border = good ? 0x298560 : 0x286485;
        int back = good ? 0x094C3B : 0x082C4C;
        if (config.customColors) {
            border = Config.rgb(config.borderColor, border);
            back = Config.rgb(config.backgroundColor, back);
        }
        g.fill(0, 0, W, H, alpha(0x000000, a));
        g.fill(1, 1, W - 1, H - 1, alpha(border, a));
        g.fill(3, 3, W - 3, H - 3, alpha(back, a));
    }

    public void extract(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft client = Minecraft.getInstance();
        if (!isBusy() || client.player == null) return;

        float time = age + delta.getGameTimeDeltaPartialTick(false);
        float in = Math.min(1f, time / APPEAR);
        float out = Math.max(0f, Math.min(1f, (total - time) / FADE));
        float a = Math.min(in, out);
        if (a < 0.05f) return;

        // выезжает снизу с лёгким отскоком
        float t = in - 1f;
        float ease = 1f + 2.7f * t * t * t + 1.7f * t * t;
        float slide = (1f - ease) * 18f + (1f - out) * 6f;

        int x = (g.guiWidth() - W) / 2;
        int y = g.guiHeight() - config.bottomOffset - H;

        // 3D модель рисуется в экранных координатах, поэтому до сдвига матрицы
        int top = Math.round(y + slide);
        if (modern) {
            g.fill(x, top, x + W, top + H, alpha(0x000000, a * 0.52f));
            // у модели нет прозрачности: она появляется, когда плашка уже заметна
            if (a >= 0.4f) {
                int x0 = x + 4, x1 = x + 52;
                // "мышь" правее центра, чтобы игрок смотрел в сторону текста
                InventoryScreen.extractEntityInInventoryFollowsMouse(g, x0, top, x1, top + H,
                        30, 0.375f, (x0 + x1) / 2f + 22f, top + H / 2f, client.player);
            }
        }

        g.pose().pushMatrix();
        g.pose().translate(x, y + slide);

        if (modern) {
            g.pose().pushMatrix();
            g.pose().translate(0, -15);
            g.pose().scale(1.5f, 1.5f);
            g.text(client.font, client.player.getName().getString(), 0, 0, alpha(0xFFAA00, a), true);
            g.pose().popMatrix();
        } else {
            drawBox(g, config, good, a);

            // голова: лицо и второй слой скина
            Identifier skin = client.player.getSkin().body().texturePath();
            g.fill(7, 7, 33, 33, alpha(0x000000, a));
            g.blit(RenderPipelines.GUI_TEXTURED, skin, 8, 8, 8f, 8f, 24, 24, 8, 8, 64, 64, alpha(0xFFFFFF, a));
            g.blit(RenderPipelines.GUI_TEXTURED, skin, 8, 8, 40f, 8f, 24, 24, 8, 8, 64, 64, alpha(0xFFFFFF, a));
        }

        // буквы по очереди падают на место и проявляются, за ними мигает курсор
        float typed = Math.max(0, (time - typeStart) * config.charsPerTick);
        int color = Config.rgb(config.textColor, 0xFFFFFF);
        int index = 0;
        int textY = (H - lines.size() * 10) / 2 + 1;
        int cursorX = textX, cursorY = textY;
        for (String line : lines) {
            for (int i = 0; i < line.length() && index < typed; i++, index++) {
                float p = Math.min(1f, (typed - index) / (3f * config.charsPerTick));
                int cx = textX + client.font.width(line.substring(0, i));
                String letter = line.substring(i, i + 1);
                if (a * p >= 0.05f) {
                    g.pose().pushMatrix();
                    g.pose().translate(0, -(1f - p) * 4f);
                    g.text(client.font, letter, cx, textY, alpha(color, a * p), true);
                    g.pose().popMatrix();
                }
                cursorX = cx + client.font.width(letter) + 1;
                cursorY = textY;
            }
            textY += 10;
        }
        if (time >= typeStart && typed < length && (int) (time / 4) % 2 == 0) {
            g.fill(cursorX, cursorY, cursorX + 1, cursorY + 8, alpha(color, a));
        }

        g.pose().popMatrix();
    }
}
