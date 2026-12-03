package client;

import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.BooleanControl;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;
import javax.sound.sampled.UnsupportedAudioFileException;

/** Phát nhạc nền WAV theo ngữ cảnh và 14 hiệu ứng SFX tổng hợp PCM. */
public final class AudioManager {
    /** Các hiệu ứng âm thanh cốt lõi trong gameplay và menu. */
    public enum Sfx { DIG, PLACE, SWING, HIT, PICKUP, CRAFT, UI_CLICK,
        MOB_HIT, MOB_KILL, PLAYER_HURT, BOSS_ROAR, BOSS_DEFEAT, DOUBLE_JUMP, HOOK_SHOOT }

    public enum MusicTrack {
        MENU, DAY, NIGHT, SNOW, DESERT, BOSS;

        private final Path path = Path.of("audio", "music", name().toLowerCase(Locale.ROOT) + ".wav");
    }

    private static final int SAMPLE_RATE = 22_050;
    private static final AudioFormat PCM_FORMAT = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);
    private static final int STREAM_BUFFER_SIZE = 8192;
    private static final int NOTE_SAMPLES = SAMPLE_RATE * 3 / 5;
    private static final int[] NOTES = {57, 64, 67, 62, 55, 62, 65, 60};
    private static final int[] BASS = {45, 45, 48, 48, 43, 43, 41, 41};
    private static final int VOICES = 2;

    private final Thread thread = new Thread(this::play, "terraria-35-audio");
    private final int[] nextVoice = new int[Sfx.values().length];
    private volatile MusicTrack desiredTrack = MusicTrack.MENU;
    private volatile Clip[][] sfxPool;
    private volatile float musicVolume = 1f, sfxVolume = 1f;
    private volatile boolean stopped;

    /** Cấu hình để luồng âm thanh không giữ JVM hoạt động sau khi đóng game. */
    public AudioManager() {
        thread.setDaemon(true);
    }

    /** Trả âm lượng nhạc nền hiện tại (0..1). */
    public float musicVolume() { return musicVolume; }

    /** Trả âm lượng SFX hiện tại (0..1). */
    public float sfxVolume() { return sfxVolume; }

    /** Đặt âm lượng nhạc nền (0..1) cho khối PCM tiếp theo. */
    public void setMusicVolume(float volume) {
        musicVolume = clampVolume(volume);
    }

    public void setMusicTrack(MusicTrack track) {
        if (track != null) desiredTrack = track;
    }

    public MusicTrack musicTrack() { return desiredTrack; }

    static Path trackPath(MusicTrack track) { return track.path; }

    /** Đặt âm lượng hiệu ứng SFX (0..1) và cập nhật cho toàn bộ pool Clip SFX. */
    public void setSfxVolume(float volume) {
        float clamped = clampVolume(volume);
        sfxVolume = clamped;
        Clip[][] pool = sfxPool;
        if (pool == null) {
            return;
        }
        for (Clip[] voices : pool) {
            for (Clip clip : voices) {
                applyGain(clip, clamped);
            }
        }
    }

    /** Khởi chạy phát nhạc nền và mở sẵn pool Clip SFX ngoài game loop. */
    public void start() {
        thread.start();
    }

    /** Yêu cầu luồng dừng và giải phóng toàn bộ thiết bị audio. */
    public void stop() {
        stopped = true;
        thread.interrupt();
    }

    /** Phát một hiệu ứng SFX không chặn game loop; tự bỏ qua nếu tắt tiếng hoặc không có thiết bị. */
    public void playSfx(Sfx sfx) {
        Clip[][] pool = sfxPool;
        if (sfx == null || stopped || pool == null || sfxVolume <= 0f) {
            return;
        }
        int id = sfx.ordinal();
        int v = nextVoice[id];
        nextVoice[id] = (v + 1) % VOICES;
        Clip clip = pool[id][v];
        if (clip != null && clip.isOpen()) {
            clip.stop();
            clip.setFramePosition(0);
            clip.start();
        }
    }

    /** Mở các thiết bị và phát nhạc trên luồng riêng, dùng chung một vùng đệm PCM. */
    private void play() {
        if (stopped) return;
        Clip[][] pool = openSfxPool(PCM_FORMAT, sfxVolume);
        sfxPool = pool;
        try {
            byte[] buffer = new byte[STREAM_BUFFER_SIZE];
            byte[] fallbackPcm = compose();
            while (!stopped) playTrack(desiredTrack, buffer, fallbackPcm);
        } catch (LineUnavailableException | IllegalArgumentException | SecurityException | IOException unavailable) {
            if (!stopped) System.err.println("Nhạc nền không khả dụng trên thiết bị này.");
            // Một thiết bị có thể phát Clip SFX dù không mở được SourceDataLine.
            try {
                if (!stopped) Thread.sleep(Long.MAX_VALUE);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
        } finally {
            sfxPool = null;
            closeSfxPool(pool);
        }
    }

    private void playTrack(MusicTrack track, byte[] buffer, byte[] fallbackPcm)
            throws LineUnavailableException, IOException {
        Path path = trackPath(track);
        float gain = musicVolume;
        try (SourceDataLine line = AudioSystem.getSourceDataLine(PCM_FORMAT)) {
            line.open(PCM_FORMAT, STREAM_BUFFER_SIZE);
            line.start();
            while (!stopped && desiredTrack == track) {
                try (AudioInputStream stream = openTrack(path, fallbackPcm)) {
                    long framesLeft = stream.getFrameLength();
                    int size;
                    while (!stopped && desiredTrack == track && (size = stream.read(buffer)) > 0) {
                        if (stopped || desiredTrack != track) break;
                        float targetGain = musicVolume;
                        scalePcm(buffer, size, gain, targetGain);
                        gain = targetGain;
                        framesLeft -= size / PCM_FORMAT.getFrameSize();
                        line.write(buffer, 0, size);
                    }
                    if (!stopped && desiredTrack == track && framesLeft > 0) path = null;
                } catch (IOException interruptedRead) {
                    if (path == null) throw interruptedRead;
                    path = null;
                }
            }
            line.flush();
        }
    }

    static AudioInputStream openTrack(Path path, byte[] fallbackPcm) {
        try {
            if (path != null && Files.isRegularFile(path)) {
                InputStream input = new BufferedInputStream(Files.newInputStream(path));
                try {
                    AudioInputStream stream = AudioSystem.getAudioInputStream(input);
                    if (PCM_FORMAT.matches(stream.getFormat()) && stream.getFrameLength() > 0) {
                        input = null; // AudioInputStream sẽ đóng luồng sau khi phát.
                        return stream;
                    }
                } finally {
                    if (input != null) input.close();
                }
            }
        } catch (IOException | UnsupportedAudioFileException | IllegalArgumentException | SecurityException invalid) {
            // Dùng nhạc tổng hợp nếu không đọc được WAV PCM.
        }
        return new AudioInputStream(new ByteArrayInputStream(fallbackPcm), PCM_FORMAT, fallbackPcm.length / 2);
    }

    private static void scalePcm(byte[] buffer, int size, float from, float to) {
        if (from == 1f && to == 1f) return;
        int fadeSamples = Math.min(64, size / 2);
        float gain = from;
        float step = (to - from) / fadeSamples;
        for (int offset = 0; offset < size; offset += 2) {
            gain = offset < fadeSamples * 2 ? gain + step : to;
            int sample = (buffer[offset + 1] << 8) | (buffer[offset] & 0xff);
            sample = (int) (sample * gain);
            buffer[offset] = (byte) sample;
            buffer[offset + 1] = (byte) (sample >> 8);
        }
    }

    private static Clip[][] openSfxPool(AudioFormat format, float initialVolume) {
        Sfx[] all = Sfx.values();
        Clip[][] pool = new Clip[all.length][VOICES];
        for (int i = 0; i < all.length; i++) {
            byte[] pcm = synthesizeSfx(all[i]);
            for (int v = 0; v < VOICES; v++) {
                try {
                    Clip clip = AudioSystem.getClip();
                    clip.open(format, pcm, 0, pcm.length);
                    applyGain(clip, initialVolume);
                    pool[i][v] = clip;
                } catch (LineUnavailableException | IllegalArgumentException | SecurityException unavailable) {
                    return pool;
                }
            }
        }
        return pool;
    }

    private static float clampVolume(float volume) {
        return Float.isNaN(volume) ? 0f : Math.max(0f, Math.min(1f, volume));
    }

    private static void applyGain(Clip clip, float volume) {
        if (clip == null || !clip.isOpen()) {
            return;
        }
        boolean mute = volume <= 0f;
        if (clip.isControlSupported(BooleanControl.Type.MUTE)) {
            ((BooleanControl) clip.getControl(BooleanControl.Type.MUTE)).setValue(mute);
        }
        if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
            float db = mute ? gain.getMinimum() : 20f * (float) Math.log10(volume);
            gain.setValue(Math.max(gain.getMinimum(), Math.min(Math.min(0f, gain.getMaximum()), db)));
        }
    }

    private static void closeSfxPool(Clip[][] pool) {
        if (pool == null) {
            return;
        }
        for (Clip[] voices : pool) {
            for (Clip clip : voices) {
                if (clip != null) {
                    clip.close();
                }
            }
        }
    }

    /** Tổng hợp dạng sóng PCM 16-bit mono ngắn cho từng hiệu ứng SFX. */
    static byte[] synthesizeSfx(Sfx sfx) {
        int ms = switch (sfx) {
            case UI_CLICK -> 35;
            case PLACE, PICKUP -> 60;
            case DIG, SWING, MOB_HIT -> 75;
            case HIT -> 95;
            case CRAFT, PLAYER_HURT -> 110;
            case MOB_KILL -> 130;
            case BOSS_ROAR -> 340;
            case BOSS_DEFEAT -> 420;
            case DOUBLE_JUMP -> 90;
            case HOOK_SHOOT -> 80;
        };
        int samples = SAMPLE_RATE * ms / 1000;
        byte[] pcm = new byte[samples * 2];
        int noise = 0x1234567;
        double phase = 0.0;
        for (int i = 0; i < samples; i++) {
            double t = i / (double) samples;
            double env = (1.0 - t) * (1.0 - t);
            noise ^= noise << 13;
            noise ^= noise >>> 17;
            noise ^= noise << 5;
            double n = (noise & 0xffff) / 32768.0 - 1.0;
            double freq = switch (sfx) {
                case DIG -> 240.0 - 110.0 * t;
                case PLACE -> 310.0 + 90.0 * t;
                case SWING -> 520.0 - 340.0 * t;
                case HIT -> 180.0 - 100.0 * t;
                case PICKUP -> t < 0.5 ? 660.0 : 880.0;
                case CRAFT -> t < 0.35 ? 523.0 : (t < 0.7 ? 659.0 : 784.0);
                case UI_CLICK -> 740.0;
                case MOB_HIT -> 280.0 - 140.0 * t;
                case MOB_KILL -> 420.0 - 300.0 * t;
                case PLAYER_HURT -> 190.0 - 95.0 * t;
                case BOSS_ROAR -> 140.0 - 85.0 * t;
                case BOSS_DEFEAT -> t < 1.0 / 3 ? 523.25 : t < 2.0 / 3 ? 659.25 : 783.99;
                case DOUBLE_JUMP -> 300.0 + 380.0 * t;
                case HOOK_SHOOT -> 780.0 - 340.0 * t;
            };
            phase += 2.0 * Math.PI * freq / SAMPLE_RATE;
            double wave = switch (sfx) {
                case DIG -> 0.55 * Math.sin(phase) + 0.45 * n;
                case SWING -> 0.45 * Math.sin(phase) + 0.35 * n;
                case HIT -> 0.6 * Math.sin(phase) + 0.4 * n;
                case MOB_HIT -> 0.65 * Math.sin(phase) + 0.35 * n;
                case PLAYER_HURT -> 0.8 * Math.sin(phase) + 0.2 * Math.sin(2.0 * phase);
                case BOSS_ROAR -> 0.65 * Math.sin(phase) + 0.25 * n * Math.sin(phase * 0.5);
                case BOSS_DEFEAT -> 0.6 * Math.sin(phase) + 0.2 * Math.sin(phase * 1.25) + 0.2 * Math.sin(phase * 1.5);
                case DOUBLE_JUMP -> 0.8 * Math.sin(phase) + 0.2 * n;
                case HOOK_SHOOT -> 0.7 * Math.sin(phase) + 0.3 * Math.sin(phase * 2.7);
                default -> Math.sin(phase);
            };
            int sample = Math.max(-32767, Math.min(32767, (int) (32767 * 0.24 * env * wave)));
            pcm[i * 2] = (byte) sample;
            pcm[i * 2 + 1] = (byte) (sample >> 8);
        }
        return pcm;
    }

    /** Tổng hợp hợp âm dịu cho nhạc nền. */
    private byte[] compose() {
        byte[] pcm = new byte[NOTE_SAMPLES * NOTES.length * 2];
        for (int note = 0; note < NOTES.length; note++) {
            double high = angularStep(NOTES[note]);
            double low = angularStep(BASS[note]);
            for (int i = 0; i < NOTE_SAMPLES; i++) {
                double progress = i / (double) NOTE_SAMPLES;
                double envelope = Math.sin(Math.PI * progress);
                double tone = 0.11 * Math.sin(high * i) + 0.04 * Math.sin(high * i * 2)
                    + 0.08 * Math.sin(low * i);
                int sample = (int) (32767 * envelope * tone);
                int offset = (note * NOTE_SAMPLES + i) * 2;
                pcm[offset] = (byte) sample;
                pcm[offset + 1] = (byte) (sample >> 8);
            }
        }
        return pcm;
    }

    private double angularStep(int midi) {
        return 2 * Math.PI * 440 * Math.pow(2, (midi - 69) / 12.0) / SAMPLE_RATE;
    }
}
