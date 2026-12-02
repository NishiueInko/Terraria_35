package world.block;

import client.AssetManager;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

public class WorkbenchBlock extends Block {
    public static final byte ID = 4;

    WorkbenchBlock(){};

    @Override
    public boolean isSolid() { return true; }

    @Override
    public boolean isFullOpaque() { return false; }

    @Override
    public boolean isBreakable() { return true; }

    @Override
    public int requiredPower() { return 5; }

    @Override
    public byte lootItemId() { return ITEM_WORKBENCH; }

    @Override
    public int lootCount() { return 1; }

    @Override
    public void render(Graphics2D g, AssetManager assets, int mask, int x, int y){
        drawTile(g, assets, ID, mask, x, y);
    }
    @Override
    public BufferedImage icon(AssetManager assets) { return assets.itemIcon(ITEM_WORKBENCH); }
}
