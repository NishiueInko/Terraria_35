package client;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineUnavailableException;

/** Phát bản nhạc tổng hợp nguyên bản trên một luồng daemon. */
public final class AudioManager {
    /** Tần số lấy mẫu mono đủ cho phổ âm trầm của nhạc nền. */
    private static final int SAMPLE_RATE = 22_050;
    /** Mỗi nốt dài hơn một nhịp mẫu để có đuôi ngân nhẹ. */
    private static final int NOTE_SAMPLES = SAMPLE_RATE * 3 / 5;
    /** Cao độ MIDI của giai điệu tám nốt và âm trầm đi kèm. */
    private static final int[] NOTES = {57, 64, 67, 62, 55, 62, 65, 60};
    private static final int[] BASS = {45, 45, 48, 48, 43, 43, 41, 41};

    private final Thread thread = new Thread(this::play, "terraria-35-audio");

    /** Cấu hình để nhạc không giữ JVM hoạt động sau khi đóng game. */
    public AudioManager() {
        thread.setDaemon(true);
    }

    /** Khởi chạy phát nhạc và tải thiết bị ngoài game loop. */
    public void start() {
        thread.start();
    }

    /** Yêu cầu luồng dừng và giải phóng thiết bị audio. */
    public void stop() {
        thread.interrupt();
    }

    /** Nạp PCM một lần, bật lặp và đóng mixer khi luồng bị ngắt. */
    private void play() {
        AudioFormat format = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);
        try (Clip clip = AudioSystem.getClip()) {
            byte[] pcm = compose();
            clip.open(format, pcm, 0, pcm.length);
            clip.loop(Clip.LOOP_CONTINUOUSLY);
            Thread.sleep(Long.MAX_VALUE);
        } catch (InterruptedException stopped) {
            Thread.currentThread().interrupt();
        } catch (LineUnavailableException | IllegalArgumentException | SecurityException unavailable) {
            System.err.println("Âm thanh không khả dụng trên thiết bị này.");
        }
    }

    /** Tổng hợp hợp âm dịu với bao biên trở về gần không ở cuối mỗi nốt. */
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

    /** Đổi nốt MIDI sang lượng dịch pha trên mỗi mẫu. */
    private double angularStep(int midi) {
        return 2 * Math.PI * 440 * Math.pow(2, (midi - 69) / 12.0) / SAMPLE_RATE;
    }
}
