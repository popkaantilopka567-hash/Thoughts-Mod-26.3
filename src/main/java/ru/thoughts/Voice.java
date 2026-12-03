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
    private Clip intro;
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
        if (intro != null) intro.close();
        intro = null;
        try (InputStream in = Voice.class.getResourceAsStream("/assets/thoughts/intro.wav")) {
            intro = open(in, false);
        } catch (Exception e) {
            System.err.println("[thoughts] Звук перед мыслью недоступен: " + e);
        }
        Path custom = folder().resolve("voice.wav");
        try {
            Files.createDirectories(folder());
            if (Files.exists(custom)) {
                try (InputStream in = Files.newInputStream(custom)) {
                    clip = open(in, true);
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
                clip = open(in, true);
            }
        } catch (Exception e) {
            System.err.println("[thoughts] Звук недоступен: " + e);
            status = "Звук недоступен";
        }
    }

    /** Громкость применяется прямо к сэмплам, поэтому работает на любой системе. */
    private Clip open(InputStream in, boolean useSpeed) throws Exception {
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
            if (useSpeed) data = changeSpeed(data, pcm.getChannels());
            Clip result = AudioSystem.getClip();
            result.open(pcm, data, 0, data.length - data.length % pcm.getFrameSize());
            return result;
        }
    }

    /** Пересэмплирование: скорость и тон меняются вместе. */
    private byte[] changeSpeed(byte[] data, int channels) {
        float speed = Math.max(50, Math.min(200, config.soundSpeed)) / 100f;
        int frame = channels * 2;
        int frames = data.length / frame;
        if (speed == 1f || frames < 2) return data;
        int count = (int) (frames / speed);
        byte[] result = new byte[count * frame];
        for (int i = 0; i < count; i++) {
            float position = i * speed;
            int first = Math.min((int) position, frames - 1);
            int second = Math.min(first + 1, frames - 1);
            float mix = position - (int) position;
            for (int c = 0; c < channels; c++) {
                int a = first * frame + c * 2;
                int b = second * frame + c * 2;
                short left = (short) ((data[a] & 0xFF) | (data[a + 1] << 8));
                short right = (short) ((data[b] & 0xFF) | (data[b + 1] << 8));
                int value = (int) (left + (right - left) * mix);
                result[i * frame + c * 2] = (byte) value;
                result[i * frame + c * 2 + 1] = (byte) (value >> 8);
            }
        }
        return result;
    }

    public void start() {
        if (clip == null || playing || config.volume <= 0) return;
        playing = true;
        clip.setFramePosition(0);
        clip.loop(Clip.LOOP_CONTINUOUSLY);
    }

    /** Длительность «хмм» в игровых тиках, 0 если звук не загрузился. */
    int introTicks() {
        return intro == null ? 0 : (int) Math.ceil(intro.getMicrosecondLength() / 50_000.0);
    }

    void playIntro() {
        if (intro == null || config.volume <= 0) return;
        intro.stop();
        intro.setFramePosition(0);
        intro.start();
    }

    void stopIntro() {
        if (intro != null) intro.stop();
    }

    public void stop() {
        if (clip != null && playing) {
            clip.stop();
            clip.flush();
        }
        playing = false;
    }
}
