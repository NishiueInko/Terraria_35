package world.block;

import client.AssetManager;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import world.World;

/** Thân cây không cản di chuyển, chặt bằng rìu và vẽ tán lá ở ô ngọn. */
public final class TreeTrunkBlock extends Block {
    /** Mã định danh khối thân cây trong bảng đăng ký. */
    public static final byte ID = 10;

    TreeTrunkBlock() {}

    @Override
    public boolean isSolid() { return false; }

    @Override
    public boolean isBreakable() { return true; }

    @Override
    public int requiredPower() { return 10; }

    @Override
    public ToolType requiredTool() { return ToolType.AXE; }

    @Override
    public byte lootItemId() { return ITEM_WOOD; }

    @Override
    public int lootCount() { return 1; }

    /** Trả 1 nếu đây là ô ngọn (ô ngay trên không còn là thân cây), ngược lại trả 0. */
    @Override
    public int renderVariant(World world, int x, int y) {
        return world.getBlockId(x, y - 1) != ID ? 1 : 0;
    }

    @Override
    public void render(Graphics2D g, AssetManager assets, int mask, int x, int y) {
        drawTile(g, assets, ID, 0, x, y);
        if (mask == 1) {
            BufferedImage top = assets.treeTop();
            g.drawImage(top, x + (World.TILE_SIZE - top.getWidth()) / 2, y - top.getHeight() + 8, null);
        }
    }

    @Override
    public BufferedImage icon(AssetManager assets) { return assets.itemIcon(ITEM_WOOD); }
}
