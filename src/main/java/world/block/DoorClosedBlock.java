package world.block;

import client.AssetManager;
import java.awt.Graphics2D;

/** Trạng thái cửa đóng: cản va chạm nhưng không che kín tường nền. */
public final class DoorClosedBlock extends DoorBlock {
    /** Mã định danh khối cửa đóng trong bảng đăng ký. */
    public static final byte ID = 13;

    DoorClosedBlock() {}

    @Override
    public boolean isSolid() { return true; }

    @Override
    public void render(Graphics2D g, AssetManager assets, int mask, int x, int y) {
        drawTile(g, assets, ID, mask, x, y);
    }
}
