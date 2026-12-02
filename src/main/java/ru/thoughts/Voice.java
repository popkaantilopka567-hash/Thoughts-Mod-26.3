package ru.thoughts;

import java.io.BufferedInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import net.fabricmc.loader.api.FabricLoader;

/** Звук печати: свой config/thoughts/voice.wav или встроенный. */
public class Voice {
    private final Config config;
    private Clip clip;
    private boolean playing;
    String status = "";

    public Voice(Config config) {
        this.config = config;
        reload();
    }

    static Path folder() {
        return FabricLoader.getInstance().getConfigDir().resolve("thoughts");
    }

    public void reload() {
        stop();
        if (clip != null) clip.close();
        clip = null;
        Path custom = folder().resolve("voice.wav");
        try {
            Files.createDirectories(folder());
            if (Files.exists(custom)) {
                try (InputStream in = Files.newInputStream(custom)) {
                    clip = open(in);
                    status = "Звук: свой voice.wav";
                    return;
                } catch (Exception e) {
                    System.err.println("[thoughts] voice.wav не читается: " + e);
                    status = "voice.wav не читается, играет встроенный";
                }
            } else {
                status = "Звук: встроенный";
            }
            try (InputStream in = Voice.class.getResourceAsStream("/assets/thoughts/voice.wav")) {
                clip = open(in);
            }
        } catch (Exception e) {
            System.err.println("[thoughts] Звук недоступен: " + e);
            status = "Звук недоступен";
        }
    }

    /** Громкость применяется прямо к сэмплам, поэтому работает на любой системе. */
    private Clip open(InputStream in) throws Exception {
        try (AudioInputStream source = AudioSystem.getAudioInputStream(new BufferedInputStream(in))) {
            AudioFormat f = source.getFormat();
            AudioFormat pcm = new AudioFormat(f.getSampleRate(), 16, f.getChannels(), true, false);
            byte[] data = AudioSystem.getAudioInputStream(pcm, source).readAllBytes();
            float volume = Math.max(0, Math.min(100, config.volume)) / 100f;
            for (int i = 0; i + 1 < data.length; i += 2) {
                short sample = (short) ((data[i] & 0xFF) | (data[i + 1] << 8));
                int scaled = (int) (sample * volume);
                data[i] = (byte) scaled;
                data[i + 1] = (byte) (scaled >> 8);
            }
            Clip result = AudioSystem.getClip();
            result.open(pcm, data, 0, data.length - data.length % pcm.getFrameSize());
            return result;
        }
    }

    public void start() {
        if (clip == null || playing || config.volume <= 0) return;
        playing = true;
        clip.setFramePosition(0);
        clip.loop(Clip.LOOP_CONTINUOUSLY);
    }

    public void stop() {
        if (clip != null && playing) {
            clip.stop();
            clip.flush();
        }
        playing = false;
    }
}
