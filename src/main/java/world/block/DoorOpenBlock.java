package world.block;

import client.AssetManager;
import java.awt.Graphics2D;

/** Trạng thái cửa mở: cho phép đi xuyên qua cả hai ô cửa. */
public final class DoorOpenBlock extends DoorBlock {
    /** Mã định danh khối cửa mở trong bảng đăng ký. */
    public static final byte ID = 14;

    DoorOpenBlock() {}

    @Override
    public boolean isSolid() { return false; }

    @Override
    public void render(Graphics2D g, AssetManager assets, int mask, int x, int y) {
        drawTile(g, assets, ID, mask, x, y);
    }
}
