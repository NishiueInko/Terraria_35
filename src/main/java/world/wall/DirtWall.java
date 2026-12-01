package world.wall;

import client.AssetManager;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/** Tường nền bằng đất sinh tự nhiên ngay dưới mặt cỏ. */
public final class DirtWall extends Wall {
    /** Mã tường đất lưu trong mảng tường nền. */
    public static final byte ID = 1;

    /** Chỉ bảng tra trong package khởi tạo. */
    DirtWall() {}

    /** Hiển thị ở các ô không bị khối đặc che khuất. */
    @Override
    public boolean isVisible() { return true; }

    /** Có thể đập bằng búa. */
    @Override
    public boolean isBreakable() { return true; }

    /** Yêu cầu sức mạnh búa tối thiểu là 5. */
    @Override
    public int requiredPower() { return 5; }

    /** Rơi vật phẩm tường đất khi bị phá. */
    @Override
    public byte lootItemId() { return ITEM_DIRT_WALL; }

    /** Rơi 1 tấm tường đất mỗi ô. */
    @Override
    public int lootCount() { return 1; }

    /** Vẽ ảnh tường đất đã tạo sẵn. */
    @Override
    public void render(Graphics2D g, AssetManager assets, int x, int y) {
        drawWall(g, assets, ID, x, y);
    }

    /** Trả ảnh tường đất từ kho tài nguyên. */
    @Override
    public BufferedImage icon(AssetManager assets) { return assets.wall(ID); }
}
