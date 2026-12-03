package client;

import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;

public final class Wave2AudioTrackTest {
    public static void main(String[] args) throws Exception {
        AudioManager audio = new AudioManager();
        assert audio.musicTrack() == AudioManager.MusicTrack.MENU;
        audio.setMusicTrack(AudioManager.MusicTrack.SNOW);
        assert audio.musicTrack() == AudioManager.MusicTrack.SNOW;
        audio.setMusicTrack(AudioManager.MusicTrack.BOSS);
        audio.setMusicTrack(null);
        assert audio.musicTrack() == AudioManager.MusicTrack.BOSS;

        String[] names = {"menu", "day", "night", "snow", "desert", "boss"};
        assert AudioManager.MusicTrack.values().length == names.length;
        for (AudioManager.MusicTrack track : AudioManager.MusicTrack.values()) {
            Path path = AudioManager.trackPath(track);
            assert path.equals(Path.of("audio", "music", names[track.ordinal()] + ".wav"));
            if (args.length > 0 || Files.exists(path)) {
                assert Files.isRegularFile(path) && Files.size(path) > 4096 : path;
                AudioFileFormat file = AudioSystem.getAudioFileFormat(path.toFile());
                AudioFormat format = file.getFormat();
                assert file.getType().equals(AudioFileFormat.Type.WAVE) : path;
                assert format.getSampleRate() == 22050f && format.getChannels() == 1
                    && format.getSampleSizeInBits() == 16 && !format.isBigEndian() : format;
            }
        }

        byte[] pcm = {1, 2, 3, 4};
        byte[] fallback = {5, 6, 7, 8};
        Path wave = Files.createTempFile("terraria35-music-", ".wav");
        try {
            assertTrack(wave, fallback, fallback);
            writeWave(wave, pcm, 2);
            assertTrack(wave, fallback, fallback);
            writeWave(wave, pcm, 1);
            assertTrack(wave, fallback, pcm);
            Files.delete(wave);
            assertTrack(wave, fallback, fallback);
        } finally {
            Files.deleteIfExists(wave);
        }
    }

    private static void writeWave(Path path, byte[] pcm, int channels) throws Exception {
        AudioFormat format = new AudioFormat(22050, 16, channels, true, false);
        try (AudioInputStream stream = new AudioInputStream(new ByteArrayInputStream(pcm),
                format, pcm.length / format.getFrameSize())) {
            AudioSystem.write(stream, AudioFileFormat.Type.WAVE, path.toFile());
        }
    }

    private static void assertTrack(Path path, byte[] fallback, byte[] expected) throws Exception {
        try (AudioInputStream stream = AudioManager.openTrack(path, fallback)) {
            assert Arrays.equals(stream.readAllBytes(), expected) : path;
        }
    }
}
