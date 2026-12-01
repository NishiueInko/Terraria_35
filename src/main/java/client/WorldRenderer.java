package client;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import world.World;
import world.block.Block;
import world.entity.Player;

/** Vẽ các lớp nền, địa hình, nhân vật rồi tới giao diện. */
public final class WorldRenderer {
    /** Núi chạy chậm hơn địa hình khi camera đổi vị trí. */
    private static final float PARALLAX = 0.2f;
    /** Bảng màu và phông chữ cố định cho thanh chọn nhanh. */
    private static final Color HUD = new Color(0x182838);
    private static final Color BORDER = new Color(0x5f8185);
    private static final Color SELECTED = new Color(0xf8dc93);
    private static final Color TEXT = new Color(0xe5efe5);
    private static final Font HUD_FONT = new Font(Font.MONOSPACED, Font.BOLD, 12);
    /** Nhãn tương ứng ba phím số. */
    private static final String[] LABELS = {"1", "2", "3"};

    private final AssetManager assets;
    private final int width, height;

    /** Nhận ảnh đã tạo trước và kích thước vùng vẽ cố định. */
    public WorldRenderer(AssetManager assets, int width, int height) {
        this.assets = assets;
        this.width = width;
        this.height = height;
    }

    /** Vẽ khung cảnh hiện tại và tô khung ô trong tầm với. */
    public void render(Graphics2D g, World world, Player player, Camera camera, int targetX, int targetY) {
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        int camX = (int) camera.x();
        int camY = (int) camera.y();
        drawBackground(g, camX);
        drawTiles(g, world, camX, camY);
        int drawX = Math.round(player.centerX()) - camX - AssetManager.PLAYER_WIDTH / 2;
        int drawY = Math.round(player.bottom()) - camY - AssetManager.PLAYER_HEIGHT;
        BufferedImage image = assets.player(player.frame(), player.swingFrame());
        if (player.facingRight()) {
            g.drawImage(image, drawX, drawY, null);
        } else {
            g.drawImage(image, drawX + AssetManager.PLAYER_WIDTH, drawY,
                -AssetManager.PLAYER_WIDTH, AssetManager.PLAYER_HEIGHT, null);
        }
        if (world.contains(targetX, targetY)) {
            g.drawImage(assets.target(), targetX * World.TILE_SIZE - camX, targetY * World.TILE_SIZE - camY, null);
        }
        drawHud(g, player.selectedBlock());
    }

    /** Phủ bầu trời và lặp ngang dải núi từ một mốc parallax. */
    private void drawBackground(Graphics2D g, int camX) {
        g.drawImage(assets.sky(), 0, 0, width, height, null);
        BufferedImage mountains = assets.mountains();
        int period = mountains.getWidth();
        int start = -Math.floorMod((int) (camX * PARALLAX), period);
        for (int x = start; x < width; x += period) {
            g.drawImage(mountains, x, height - mountains.getHeight(), null);
        }
    }

    /** Chỉ duyệt các ô giao với vùng vẽ tính theo cùng tọa độ camera nguyên. */
    private void drawTiles(Graphics2D g, World world, int camX, int camY) {
        int size = World.TILE_SIZE;
        int endX = Math.min(World.WIDTH - 1, (camX + width - 1) / size);
        int endY = Math.min(World.HEIGHT - 1, (camY + height - 1) / size);
        for (int y = camY / size; y <= endY; y++) {
            for (int x = camX / size; x <= endX; x++) {
                Block block = Block.getById(world.getBlockId(x, y));
                if (block.isSolid()) {
                    block.render(g, assets, Block.mask(world, x, y), x * size - camX, y * size - camY);
                }
            }
        }
    }

    /** Vẽ ba ô chọn nhanh và viền sáng quanh vật liệu đang chọn. */
    private void drawHud(Graphics2D g, byte selected) {
        g.setFont(HUD_FONT);
        for (byte id = 1; id <= LABELS.length; id++) {
            int x = 14 + (id - 1) * 52;
            g.setColor(HUD);
            g.fillRect(x, 14, 46, 46);
            g.setColor(id == selected ? SELECTED : BORDER);
            g.drawRect(x, 14, 45, 45);
            if (id == selected) {
                g.drawRect(x + 1, 15, 43, 43);
            }
            g.drawImage(Block.getById(id).icon(assets), x + 13, 25, 23, 23, null);
            g.setColor(TEXT);
            g.drawString(LABELS[id - 1], x + 5, 26);
        }
    }
}
