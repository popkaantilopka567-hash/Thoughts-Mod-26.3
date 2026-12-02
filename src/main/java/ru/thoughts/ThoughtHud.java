package ru.thoughts;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** Плашка с головой игрока и текстом. */
public class ThoughtHud {
    private static final int W = 200, H = 40, TEXT_X = 39, TEXT_W = 154;
    private static final int APPEAR = 8, FADE = 10;

    private final Config config;
    final Voice voice;
    private List<String> lines = List.of();
    private boolean good;
    private int age, length, total;

    public ThoughtHud(Config config) {
        this.config = config;
        this.voice = new Voice(config);
    }

    public boolean isBusy() {
        return !lines.isEmpty();
    }

    public void show(String text, boolean goodMood) {
        lines = wrap(Minecraft.getInstance().font, text);
        voice.stop();
        good = goodMood;
        age = 0;
        length = lines.stream().mapToInt(String::length).sum();
        total = APPEAR + (int) Math.ceil(length / config.charsPerTick) + config.holdTicks + FADE;
    }

    public void clear() {
        lines = List.of();
        voice.stop();
    }

    /** Включает звук ровно на то время, пока печатается текст. */
    public void sync(boolean paused) {
        float typed = (age - APPEAR) * config.charsPerTick;
        if (!paused && isBusy() && age >= APPEAR && typed < length) voice.start();
        else voice.stop();
    }

    public void tick() {
        if (isBusy() && ++age >= total) clear();
    }

    private static List<String> wrap(Font font, String text) {
        List<String> result = new ArrayList<>();
        String line = "";
        for (String word : text.split(" ")) {
            String next = line.isEmpty() ? word : line + " " + word;
            if (font.width(next) > TEXT_W && !line.isEmpty()) {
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

        g.pose().pushMatrix();
        g.pose().translate(x, y + slide);

        drawBox(g, config, good, a);

        // голова: лицо и второй слой скина
        Identifier skin = client.player.getSkin().body().texturePath();
        g.fill(7, 7, 33, 33, alpha(0x000000, a));
        g.blit(RenderPipelines.GUI_TEXTURED, skin, 8, 8, 8f, 8f, 24, 24, 8, 8, 64, 64, alpha(0xFFFFFF, a));
        g.blit(RenderPipelines.GUI_TEXTURED, skin, 8, 8, 40f, 8f, 24, 24, 8, 8, 64, 64, alpha(0xFFFFFF, a));

        // буквы по очереди падают на место и проявляются, за ними мигает курсор
        float typed = Math.max(0, (time - APPEAR) * config.charsPerTick);
        int color = Config.rgb(config.textColor, 0xFFFFFF);
        int index = 0;
        int textY = (H - lines.size() * 10) / 2 + 1;
        int cursorX = TEXT_X, cursorY = textY;
        for (String line : lines) {
            for (int i = 0; i < line.length() && index < typed; i++, index++) {
                float p = Math.min(1f, (typed - index) / (3f * config.charsPerTick));
                int cx = TEXT_X + client.font.width(line.substring(0, i));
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
        if (typed < length && (int) (time / 4) % 2 == 0) {
            g.fill(cursorX, cursorY, cursorX + 1, cursorY + 8, alpha(color, a));
        }

        g.pose().popMatrix();
    }
}
