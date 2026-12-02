package world.block;

import client.AssetManager;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/** Sàn xuyên một chiều: đứng được từ trên xuống, nhảy xuyên từ dưới lên và rơi xuyên khi giữ S/↓. */
public final class PlatformBlock extends Block {
    /** Mã định danh khối sàn trong bảng đăng ký. */
    public static final byte ID = 12;

    PlatformBlock() {}

    @Override
    public boolean isSolid() { return false; }

    @Override
    public boolean isPlatform() { return true; }

    @Override
    public boolean isBreakable() { return true; }

    @Override
    public int requiredPower() { return 5; }

    @Override
    public byte lootItemId() { return ITEM_PLATFORM; }

    @Override
    public int lootCount() { return 1; }

    @Override
    public void render(Graphics2D g, AssetManager assets, int mask, int x, int y) {
        drawTile(g, assets, ID, 0, x, y);
    }

    @Override
    public BufferedImage icon(AssetManager assets) { return assets.itemIcon(ITEM_PLATFORM); }
}
