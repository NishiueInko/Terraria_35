package world.wall;

import client.AssetManager;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

public final class SandstoneWall extends Wall {
    public static final byte ID = 6;

    @Override public boolean isVisible() { return true; }
    @Override public boolean isBreakable() { return true; }
    @Override public int requiredPower() { return 8; }
    @Override public byte lootItemId() { return ITEM_SANDSTONE_WALL; }
    @Override public int lootCount() { return 1; }

    @Override
    public void render(Graphics2D g, AssetManager assets, int x, int y) {
        drawWall(g, assets, ID, x, y);
    }

    @Override public BufferedImage icon(AssetManager assets) { return assets.wall(ID); }
}
