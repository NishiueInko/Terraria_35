package world.block;

import client.AssetManager;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/** Đuốc phát sáng mức 15, không cản di chuyển và tự rụng khi mất điểm tựa. */
public final class TorchBlock extends Block {
    /** Mã định danh khối đuốc trong bảng đăng ký. */
    public static final byte ID = 11;

    TorchBlock() {}

    @Override
    public boolean isSolid() { return false; }

    @Override
    public boolean isBreakable() { return true; }

    @Override
    public int requiredPower() { return 1; }

    @Override
    public int lightEmission() { return 15; }

    @Override
    public byte lootItemId() { return ITEM_TORCH; }

    @Override
    public int lootCount() { return 1; }

    @Override
    public void render(Graphics2D g, AssetManager assets, int mask, int x, int y) {
        drawTile(g, assets, ID, 0, x, y);
    }

    @Override
    public BufferedImage icon(AssetManager assets) { return assets.itemIcon(ITEM_TORCH); }
}
