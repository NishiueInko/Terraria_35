package world.wall;

import client.AssetManager;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/** Tường nền bằng đá sinh tự nhiên ở tầng địa chất sâu. */
public final class StoneWall extends Wall {
    /** Mã tường đá lưu trong mảng tường nền. */
    public static final byte ID = 2;

    /** Chỉ bảng tra trong package khởi tạo. */
    StoneWall() {}

    /** Hiển thị ở các ô không bị khối đặc che khuất. */
    @Override
    public boolean isVisible() { return true; }

    /** Có thể đập bằng búa đủ sức mạnh. */
    @Override
    public boolean isBreakable() { return true; }

    /** Yêu cầu sức mạnh búa tối thiểu là 8. */
    @Override
    public int requiredPower() { return 8; }

    /** Rơi vật phẩm tường đá khi bị phá. */
    @Override
    public byte lootItemId() { return ITEM_STONE_WALL; }

    /** Rơi 1 tấm tường đá mỗi ô. */
    @Override
    public int lootCount() { return 1; }

    /** Vẽ ảnh tường đá đã tạo sẵn. */
    @Override
    public void render(Graphics2D g, AssetManager assets, int x, int y) {
        drawWall(g, assets, ID, x, y);
    }

    /** Trả ảnh tường đá từ kho tài nguyên. */
    @Override
    public BufferedImage icon(AssetManager assets) { return assets.wall(ID); }
}
