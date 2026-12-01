package client;

import world.World;
import world.entity.Player;

/** Camera nội suy về tâm người chơi và dừng ở biên bản đồ. */
public final class Camera {
    /** Hệ số di chuyển tới đích trong mỗi tick. */
    private static final float FOLLOW = 0.15f;

    private final int width, height;
    private float x, y;

    /** Ghi nhận kích thước vùng vẽ tính bằng pixel. */
    public Camera(int width, int height) {
        this.width = width;
        this.height = height;
    }

    /** Đặt camera thẳng vào vị trí khai cuộc để tránh trượt từ góc bản đồ. */
    public void reset(Player player, World world) {
        x = player.centerX() - width * 0.5f;
        y = player.centerY() - height * 0.5f;
        clamp(world);
    }

    /** Tiến một phần quãng đường tới tâm mới. */
    public void follow(Player player, World world) {
        x += (player.centerX() - width * 0.5f - x) * FOLLOW;
        y += (player.centerY() - height * 0.5f - y) * FOLLOW;
        clamp(world);
    }

    /** Kẹp góc nhìn hoàn toàn trong biên thế giới. */
    private void clamp(World world) {
        x = Math.max(0, Math.min(x, world.pixelWidth() - width));
        y = Math.max(0, Math.min(y, world.pixelHeight() - height));
    }

    /** Trả hoành độ góc nhìn dùng để vẽ và quy đổi chuột. */
    public float x() { return x; }

    /** Trả tung độ góc nhìn dùng để vẽ và quy đổi chuột. */
    public float y() { return y; }
}
