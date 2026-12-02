package world.block;

import client.AssetManager;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

public class StoneBrickBlock extends Block{
    public static final byte ID = 5;

    StoneBrickBlock() {};

    @Override
    public boolean isSolid() { return true; }

    @Override
    public boolean isBreakable() { return true; }

    @Override
    public int requiredPower() { return 8; }

    @Override
    public byte lootItemId() { return ITEM_STONE_BRICK; }

    @Override
    public int lootCount() { return 1; }

    @Override
    public void render(Graphics2D g, AssetManager assets, int mask, int x, int y){
        drawTile(g, assets, ID, mask,  x, y);
    }

    @Override
    public BufferedImage icon(AssetManager assets) { return assets.tile(ID, 0); }
}
