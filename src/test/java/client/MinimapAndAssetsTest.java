package client;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import world.World;
import world.block.AirBlock;
import world.entity.Player;

/** Kiểm thử nạp sprite UI mới trong AssetManager và cập nhật Fog of War của Minimap. */
public final class MinimapAndAssetsTest {
    public static void main(String[] args) {
        AssetManager assets = new AssetManager();
        assert assets.logo() != null && assets.logo().getWidth() > 0;
        assert assets.heartIcon() != null && assets.heartIcon().getWidth() == AssetManager.ICON_SIZE;
        assert assets.minimapFrame() != null && assets.minimapFrame().getWidth() > 0;

        World world = new World();
        Player player = new Player(world);
        Minimap minimap = new Minimap();
        minimap.rebuild(world);

        int px = (int) (player.centerX() / World.TILE_SIZE);
        int py = world.surfaceY(px);
        // Trước khi mở sương mù, pixel phải mang màu Fog.
        assert minimap.pixelAt(px, py) == Minimap.FOG_COLOR;
        assert minimap.pixelAt(0, 0) == Minimap.FOG_COLOR;

        minimap.sync(world, player);
        int grassColor = minimap.pixelAt(px, py);
        assert grassColor != Minimap.FOG_COLOR;
        assert minimap.pixelAt(0, 0) == Minimap.FOG_COLOR;

        // Đào ô cỏ dưới chân người chơi -> màu pixel trên minimap phải thay đổi theo.
        assert world.mineBlock(px, py, 10);
        assert world.getBlockId(px, py) == AirBlock.ID;
        minimap.sync(world, player);
        assert minimap.pixelAt(px, py) != grassColor;

        BufferedImage canvas = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = canvas.createGraphics();
        try {
            minimap.drawCorner(g, world, player, assets.minimapFrame(), 1280);
            minimap.drawFull(g, world, player, 1280, 720);
        } finally {
            g.dispose();
        }
    }
}
