package world.block;

import client.AssetManager;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import world.World;

public final class CactusBlock extends Block {
    public static final byte ID = 25;

    @Override public boolean isSolid() { return false; }
    @Override public boolean isBreakable() { return true; }
    @Override public int requiredPower() { return 10; }
    @Override public ToolType requiredTool() { return ToolType.AXE; }
    @Override public byte lootItemId() { return ITEM_CACTUS; }
    @Override public int lootCount() { return 1; }

    @Override
    public int renderVariant(World world, int x, int y) {
        return world.getBlockId(x, y - 1) != ID ? 1 : 0;
    }

    @Override
    public void render(Graphics2D g, AssetManager assets, int variant, int x, int y) {
        drawTile(g, assets, ID, variant, x, y);
    }

    @Override public BufferedImage icon(AssetManager assets) { return assets.itemIcon(ITEM_CACTUS); }
}
