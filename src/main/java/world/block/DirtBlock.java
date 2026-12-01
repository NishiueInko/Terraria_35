package world.block;

import client.AssetManager;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/** Đất trong lưới địa hình. */
public final class DirtBlock extends Block {
    /** Mã ô lưu trong mảng bản đồ. */
    public static final byte ID = 2;

    /** Chỉ bảng tra trong package tạo đối tượng đại diện. */
    DirtBlock() {}

    /** Chặn di chuyển qua ô. */
    @Override
    public boolean isSolid() { return true; }

    /** Có thể đào để giải phóng ô. */
    @Override
    public boolean isBreakable() { return true; }

    /** Yêu cầu sức đào tối thiểu là 5. */
    @Override
    public int requiredPower() { return 5; }

    /** Rơi vật phẩm khối đất khi bị đào. */
    @Override
    public byte lootItemId() { return ITEM_DIRT; }

    /** Rơi 1 khối mỗi ô. */
    @Override
    public int lootCount() { return 1; }

    /** Vẽ biến thể của vật liệu theo mặt tiếp giáp. */
    @Override
    public void render(Graphics2D g, AssetManager assets, int mask, int x, int y) {
        drawTile(g, assets, ID, mask, x, y);
    }

    /** Lấy ảnh vật liệu cho HUD. */
    @Override
    public BufferedImage icon(AssetManager assets) { return assets.tile(ID, 0); }
}
