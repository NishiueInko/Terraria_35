package world.block;

import client.AssetManager;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/** Cỏ trong lưới địa hình. */
public final class GrassBlock extends Block {
    /** Mã ô lưu trong mảng bản đồ. */
    public static final byte ID = 1;

    /** Chỉ bảng tra trong package tạo đối tượng đại diện. */
    GrassBlock() {}

    /** Chặn di chuyển qua ô. */
    @Override
    public boolean isSolid() {
        return true;
    }

    /** Có thể đào để giải phóng ô. */
    @Override
    public boolean isBreakable() {
        return true;
    }

    /** Vẽ biến thể của vật liệu theo mặt tiếp giáp. */
    @Override
    public void render(Graphics2D g, AssetManager assets, int mask, int x, int y) {
        drawTile(g, assets, ID, mask, x, y);
    }

    /** Lấy ảnh vật liệu cho HUD. */
    @Override
    public BufferedImage icon(AssetManager assets) {
        return assets.tile(ID, 0);
    }
}
