package client;

/** Kiểm thử tổng hợp PCM cho các hiệu ứng SFX và tính an toàn khi không có thiết bị âm thanh. */
public final class AudioSfxTest {
    public static void main(String[] args) {
        assert AudioManager.Sfx.values().length == 7;
        for (AudioManager.Sfx sfx : AudioManager.Sfx.values()) {
            byte[] pcm = AudioManager.synthesizeSfx(sfx);
            assert pcm != null && pcm.length > 0 && (pcm.length & 1) == 0;
        }
        AudioManager audio = new AudioManager();
        audio.playSfx(null);
        for (AudioManager.Sfx sfx : AudioManager.Sfx.values()) {
            audio.playSfx(sfx);
        }
        audio.stop();
        audio.playSfx(AudioManager.Sfx.DIG);
    }
}
