package client;

import world.World;
import world.entity.Player;

/** Camera nội suy về tâm người chơi và dừng ở biên bản đồ. */
public final class Camera {
    /** Hệ số di chuyển tới đích trong mỗi tick. */
    private static final float FOLLOW = 0.15f;

    private final int width, height;
    private float x, y, maxX, maxY;
    private float shakeIntensity, shakeX, shakeY;
    private int shakeTicks, shakeDuration, shakeRng = 0x13579bdf;

    /** Ghi nhận kích thước vùng vẽ tính bằng pixel. */
    public Camera(int width, int height) {
        this.width = width;
        this.height = height;
    }

    /** Đặt camera thẳng vào vị trí khai cuộc để tránh trượt từ góc bản đồ. */
    public void reset(Player player, World world) {
        shakeTicks = 0;
        shakeX = shakeY = 0f;
        x = player.centerX() - width * 0.5f;
        y = player.centerY() - height * 0.5f;
        clamp(world);
    }

    /** Tiến một phần quãng đường tới tâm mới. */
    public void follow(Player player, World world) {
        x += (player.centerX() - width * 0.5f - x) * FOLLOW;
        y += (player.centerY() - height * 0.5f - y) * FOLLOW;
        clamp(world);
        if (shakeTicks > 0) {
            float strength = shakeIntensity * shakeTicks-- / shakeDuration;
            shakeX = strength * nextShakeOffset();
            shakeY = strength * nextShakeOffset();
        } else {
            shakeX = shakeY = 0f;
        }
    }

    public void shake(float intensity, int ticks) {
        if (!(intensity > 0f) || ticks <= 0) return;
        if (shakeTicks == 0 || intensity >= shakeIntensity * shakeTicks / shakeDuration) {
            shakeIntensity = intensity;
            shakeTicks = shakeDuration = ticks;
        }
    }

    private float nextShakeOffset() {
        shakeRng ^= shakeRng << 13;
        shakeRng ^= shakeRng >>> 17;
        shakeRng ^= shakeRng << 5;
        return (shakeRng & 0xffff) / 32768f - 1f;
    }

    /** Kẹp góc nhìn hoàn toàn trong biên thế giới. */
    private void clamp(World world) {
        maxX = Math.max(0, world.pixelWidth() - width);
        maxY = Math.max(0, world.pixelHeight() - height);
        x = Math.max(0, Math.min(x, maxX));
        y = Math.max(0, Math.min(y, maxY));
    }

    /** Trả hoành độ góc nhìn dùng để vẽ và quy đổi chuột. */
    public float x() { return Math.max(0f, Math.min(x + shakeX, maxX)); }

    /** Trả tung độ góc nhìn dùng để vẽ và quy đổi chuột. */
    public float y() { return Math.max(0f, Math.min(y + shakeY, maxY)); }
}
