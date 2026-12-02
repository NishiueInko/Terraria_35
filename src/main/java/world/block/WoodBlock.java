package world.block;

import client.AssetManager;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/** Khối gỗ xây dựng rắn, đào bằng cuốc và rơi gỗ. */
public final class WoodBlock extends Block {
    /** Mã định danh khối gỗ trong bảng đăng ký. */
    public static final byte ID = 9;

    WoodBlock() {}

    @Override
    public boolean isSolid() { return true; }

    @Override
    public boolean isBreakable() { return true; }

    @Override
    public int requiredPower() { return 5; }

    @Override
    public byte lootItemId() { return ITEM_WOOD; }

    @Override
    public int lootCount() { return 1; }

    @Override
    public void render(Graphics2D g, AssetManager assets, int mask, int x, int y) {
        drawTile(g, assets, ID, mask, x, y);
    }

    @Override
    public BufferedImage icon(AssetManager assets) { return assets.itemIcon(ITEM_WOOD); }
}
