package world.wall;

import client.AssetManager;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/** Ô không có tường nền, để lộ bầu trời và núi phía sau. */
public final class AirWall extends Wall {
    /** Mã tường rỗng lưu trong mảng tường nền. */
    public static final byte ID = 0;

    /** Chỉ bảng tra trong package khởi tạo. */
    AirWall() {}

    /** Tường rỗng không vẽ gì. */
    @Override
    public boolean isVisible() { return false; }

    /** Không thể phá tường rỗng. */
    @Override
    public boolean isBreakable() { return false; }

    /** Không yêu cầu sức mạnh công cụ. */
    @Override
    public int requiredPower() { return 0; }

    /** Không rơi vật phẩm. */
    @Override
    public byte lootItemId() { return ITEM_NONE; }

    /** Số lượng rơi bằng 0. */
    @Override
    public int lootCount() { return 0; }

    /** Không vẽ gì cho tường rỗng. */
    @Override
    public void render(Graphics2D g, AssetManager assets, int x, int y) {}

    /** Không có biểu tượng cho tường rỗng. */
    @Override
    public BufferedImage icon(AssetManager assets) { return null; }
}
