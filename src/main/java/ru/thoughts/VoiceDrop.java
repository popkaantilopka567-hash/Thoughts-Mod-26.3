package ru.thoughts;

import java.io.BufferedInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Drag and drop своего звука в меню настроек. */
public final class VoiceDrop {
    static Screen settingsScreen;

    private VoiceDrop() {
    }

    public static void accept(Screen screen, List<Path> files) {
        if (screen != settingsScreen || files.isEmpty()) return;
        Path file = files.get(0);
        if (!file.getFileName().toString().toLowerCase().endsWith(".wav")) {
            toast("Нужен файл .wav");
            return;
        }
        try {
            if (Files.size(file) > 5_000_000) {
                toast("Файл больше 5 МБ");
                return;
            }
            // сначала проверяем, что это действительно звук, и только потом заменяем старый
            try (InputStream in = new BufferedInputStream(Files.newInputStream(file));
                 AudioInputStream audio = AudioSystem.getAudioInputStream(in)) {
                audio.getFormat();
            }
            Files.createDirectories(Voice.folder());
            Path target = Voice.folder().resolve("voice.wav");
            if (!Files.exists(target) || !Files.isSameFile(file, target)) {
                Files.copy(file, target, StandardCopyOption.REPLACE_EXISTING);
            }
            ThoughtsClient.hud.voice.reload();
            toast(ThoughtsClient.hud.voice.status);
        } catch (Exception e) {
            System.err.println("[thoughts] Не удалось принять файл: " + e);
            toast("Не удалось прочитать файл");
        }
    }

    private static void toast(String message) {
        Minecraft.getInstance().gui.toastManager().addToast(new SystemToast(
                SystemToast.SystemToastId.NARRATOR_TOGGLE,
                Component.literal("Мысли игрока"), Component.literal(message)));
    }
}
