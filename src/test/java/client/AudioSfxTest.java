package client;

/** Kiểm thử tổng hợp PCM cho các hiệu ứng SFX và tính an toàn khi không có thiết bị âm thanh. */
public final class AudioSfxTest {
    public static void main(String[] args) {
        assert AudioManager.Sfx.values().length == 14;
        for (AudioManager.Sfx sfx : AudioManager.Sfx.values()) {
            byte[] pcm = AudioManager.synthesizeSfx(sfx);
            assert pcm != null && pcm.length > 0 && (pcm.length & 1) == 0;
        }
        AudioManager audio = new AudioManager();
        assert audio.musicVolume() == 1f && audio.sfxVolume() == 1f;
        audio.setMusicVolume(-0.5f);
        assert audio.musicVolume() == 0f;
        audio.setMusicVolume(1.5f);
        assert audio.musicVolume() == 1f;
        audio.setMusicVolume(0.4f);
        assert Math.abs(audio.musicVolume() - 0.4f) < 1e-6f;
        audio.setSfxVolume(0f);
        assert audio.sfxVolume() == 0f;
        audio.setSfxVolume(0.75f);
        assert Math.abs(audio.sfxVolume() - 0.75f) < 1e-6f;
        audio.playSfx(null);
        for (AudioManager.Sfx sfx : AudioManager.Sfx.values()) {
            audio.playSfx(sfx);
        }
        audio.stop();
        audio.playSfx(AudioManager.Sfx.DIG);
        System.out.println("AudioSfxTest PASS");
    }
}
