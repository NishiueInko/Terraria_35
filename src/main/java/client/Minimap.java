package client;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import world.World;
import world.block.AirBlock;
import world.block.Block;
import world.block.CactusBlock;
import world.block.ChestBlock;
import world.block.DirtBlock;
import world.block.DoorClosedBlock;
import world.block.DoorOpenBlock;
import world.block.GrassBlock;
import world.block.HardenedSandBlock;
import world.block.IceBlock;
import world.block.OreBlock;
import world.block.PlatformBlock;
import world.block.SandBlock;
import world.block.SandstoneBlock;
import world.block.SnowBlock;
import world.block.SnowTreeTrunkBlock;
import world.block.StoneBlock;
import world.block.StoneBrickBlock;
import world.block.TorchBlock;
import world.block.TreeTrunkBlock;
import world.block.WoodBlock;
import world.block.WorkbenchBlock;
import world.entity.BossMob;
import world.entity.Player;
import world.wall.DirtWall;
import world.wall.HardenedSandWall;
import world.wall.IceWall;
import world.wall.SandstoneWall;
import world.wall.SnowWall;
import world.wall.StoneWall;
import world.wall.Wall;

/** Bản đồ thu nhỏ có Fog of War cập nhật tăng dần Zero-GC qua bộ đệm pixel trực tiếp. */
public final class Minimap {
    /** Màu ARGB của vùng chưa khám phá (Fog of War) và nền trời đã khám phá. */
    public static final int FOG_COLOR = 0xff0a0e16;
    private static final int SKY_COLOR = 0xff4c78a8;
    private static final int CORNER_W = 180, CORNER_H = 110, VIEW_TILES_W = 90, VIEW_TILES_H = 55;
    private static final int CORNER_MARGIN = 14, FULL_SCALE = 2;
    private static final Color BACKDROP = new Color(6, 10, 18, 210);
    private static final Color BORDER = new Color(0x5f8185);
    private static final Color PLAYER_DOT = new Color(0xfefefe);
    private static final Color BOSS_DOT = new Color(0xff4242);
    private static final Color LABEL_BG = new Color(18, 30, 44, 210);
    private static final Color TEXT = new Color(0xe5efe5);
    private static final Font FONT = new Font(Font.MONOSPACED, Font.BOLD, 12);
    private static final String CORNER_HINT = "[M]";
    private static final String FULL_TITLE = "Bản đồ thế giới  [M / ESC]";

    private static final int[] BLOCK_COLORS = new int[Block.count()];
    private static final int[] WALL_COLORS = new int[Wall.count()];
    static {
        BLOCK_COLORS[AirBlock.ID] = 0;
        BLOCK_COLORS[GrassBlock.ID] = 0xff3da34d;
        BLOCK_COLORS[DirtBlock.ID] = 0xff8b5a3c;
        BLOCK_COLORS[StoneBlock.ID] = 0xff777c85;
        BLOCK_COLORS[WorkbenchBlock.ID] = 0xffb8834a;
        BLOCK_COLORS[StoneBrickBlock.ID] = 0xff9aa1ab;
        BLOCK_COLORS[OreBlock.COPPER_ID] = 0xffd17b42;
        BLOCK_COLORS[OreBlock.IRON_ID] = 0xffc7b5a3;
        BLOCK_COLORS[OreBlock.GOLD_ID] = 0xffe8c547;
        BLOCK_COLORS[WoodBlock.ID] = 0xff9e6b3b;
        BLOCK_COLORS[TreeTrunkBlock.ID] = 0xff6e4726;
        BLOCK_COLORS[TorchBlock.ID] = 0xffffd859;
        BLOCK_COLORS[PlatformBlock.ID] = 0xffb5804d;
        BLOCK_COLORS[DoorClosedBlock.ID] = 0xffa6723e;
        BLOCK_COLORS[DoorOpenBlock.ID] = 0xffa6723e;
        BLOCK_COLORS[ChestBlock.ID] = 0xffd9a738;
        BLOCK_COLORS[OreBlock.AMETHYST_ID] = 0xffa855f7;
        BLOCK_COLORS[OreBlock.RUBY_ID] = 0xffe11d48;
        BLOCK_COLORS[OreBlock.DEMONITE_ID] = 0xff5b3fa6;
        BLOCK_COLORS[SnowBlock.ID] = 0xffe6f3f9;
        BLOCK_COLORS[IceBlock.ID] = 0xff88cddd;
        BLOCK_COLORS[SnowTreeTrunkBlock.ID] = 0xff577b71;
        BLOCK_COLORS[SandBlock.ID] = 0xffe7cd82;
        BLOCK_COLORS[HardenedSandBlock.ID] = 0xffc39a53;
        BLOCK_COLORS[SandstoneBlock.ID] = 0xffac793c;
        BLOCK_COLORS[CactusBlock.ID] = 0xff568b44;
        WALL_COLORS[DirtWall.ID] = 0xff4a3022;
        WALL_COLORS[StoneWall.ID] = 0xff3b3f47;
        WALL_COLORS[SnowWall.ID] = 0xff869cac;
        WALL_COLORS[IceWall.ID] = 0xff426b85;
        WALL_COLORS[HardenedSandWall.ID] = 0xff765630;
        WALL_COLORS[SandstoneWall.ID] = 0xff5e412d;
    }

    private final BufferedImage image = new BufferedImage(World.WIDTH, World.HEIGHT, BufferedImage.TYPE_INT_ARGB);
    private final int[] pixels = ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
    private int lastTileVersion = -1;

    /** Đồng bộ lại toàn bộ 400×150 pixel sau khi tạo thế giới mới hoặc tải bản lưu. */
    public void rebuild(World world) {
        for (int y = 0; y < World.HEIGHT; y++) {
            int row = y * World.WIDTH;
            for (int x = 0; x < World.WIDTH; x++) {
                pixels[row + x] = colorAt(world, x, y);
            }
        }
        lastTileVersion = world.tileVersion();
    }

    /** Mở sương mù quanh người chơi và chỉ cập nhật các pixel cần thiết (Zero-GC). */
    public void sync(World world, Player player) {
        boolean revealed = world.revealAround(player);
        int version = world.tileVersion();
        if (version != lastTileVersion) {
            rebuild(world);
        } else if (revealed) {
            int cx = (int) (player.centerX() / World.TILE_SIZE);
            int cy = (int) (player.centerY() / World.TILE_SIZE);
            int r = World.FOG_REVEAL_RADIUS;
            int minX = Math.max(0, cx - r), maxX = Math.min(World.WIDTH - 1, cx + r);
            int minY = Math.max(0, cy - r), maxY = Math.min(World.HEIGHT - 1, cy + r);
            for (int y = minY; y <= maxY; y++) {
                int row = y * World.WIDTH;
                for (int x = minX; x <= maxX; x++) {
                    pixels[row + x] = colorAt(world, x, y);
                }
            }
        }
    }

    /** Đọc màu ARGB hiện tại của một ô trên bộ đệm Minimap (dùng cho kiểm thử). */
    int pixelAt(int x, int y) {
        return pixels[y * World.WIDTH + x];
    }

    /** Vẽ Minimap góc trên phải căn theo người chơi, bọc khung CalamityTexturePack. */
    public void drawCorner(Graphics2D g, World world, Player player, BufferedImage frame, int screenW) {
        int px = (int) (player.centerX() / World.TILE_SIZE);
        int py = (int) (player.centerY() / World.TILE_SIZE);
        int srcX = Math.max(0, Math.min(World.WIDTH - VIEW_TILES_W, px - VIEW_TILES_W / 2));
        int srcY = Math.max(0, Math.min(World.HEIGHT - VIEW_TILES_H, py - VIEW_TILES_H / 2));
        int dstX = screenW - CORNER_W - CORNER_MARGIN;
        int dstY = CORNER_MARGIN;

        g.drawImage(image, dstX, dstY, dstX + CORNER_W, dstY + CORNER_H,
            srcX, srcY, srcX + VIEW_TILES_W, srcY + VIEW_TILES_H, null);

        drawMarker(g, dstX + (px - srcX) * 2, dstY + (py - srcY) * 2, PLAYER_DOT, 5);
        BossMob boss = world.activeBoss();
        if (boss != null) {
            int bx = (int) (boss.centerX() / World.TILE_SIZE);
            int by = (int) (boss.centerY() / World.TILE_SIZE);
            if (bx >= srcX && bx < srcX + VIEW_TILES_W && by >= srcY && by < srcY + VIEW_TILES_H) {
                drawMarker(g, dstX + (bx - srcX) * 2, dstY + (by - srcY) * 2, BOSS_DOT, 7);
            }
        }
        if (frame != null) {
            g.drawImage(frame, dstX - 4, dstY - 4, CORNER_W + 8, CORNER_H + 8, null);
        } else {
            g.setColor(BORDER);
            g.drawRect(dstX, dstY, CORNER_W, CORNER_H);
        }
        g.setColor(LABEL_BG);
        g.fillRect(dstX + CORNER_W - 30, dstY + CORNER_H - 18, 28, 16);
        g.setFont(FONT);
        g.setColor(TEXT);
        g.drawString(CORNER_HINT, dstX + CORNER_W - 26, dstY + CORNER_H - 6);
    }

    /** Vẽ bản đồ toàn thế giới phóng 2× ở giữa màn hình khi người chơi nhấn phím M. */
    public void drawFull(Graphics2D g, World world, Player player, int screenW, int screenH) {
        int mapW = World.WIDTH * FULL_SCALE;
        int mapH = World.HEIGHT * FULL_SCALE;
        int x = (screenW - mapW) / 2;
        int y = (screenH - mapH) / 2;
        g.setColor(BACKDROP);
        g.fillRect(0, 0, screenW, screenH);
        g.drawImage(image, x, y, mapW, mapH, null);
        g.setColor(BORDER);
        g.drawRect(x - 1, y - 1, mapW + 1, mapH + 1);

        int px = (int) (player.centerX() / World.TILE_SIZE);
        int py = (int) (player.centerY() / World.TILE_SIZE);
        drawMarker(g, x + px * FULL_SCALE, y + py * FULL_SCALE, PLAYER_DOT, 6);
        BossMob boss = world.activeBoss();
        if (boss != null) {
            int bx = (int) (boss.centerX() / World.TILE_SIZE);
            int by = (int) (boss.centerY() / World.TILE_SIZE);
            drawMarker(g, x + bx * FULL_SCALE, y + by * FULL_SCALE, BOSS_DOT, 8);
        }
        g.setFont(FONT);
        g.setColor(TEXT);
        g.drawString(FULL_TITLE, x, y - 10);
    }

    private static void drawMarker(Graphics2D g, int cx, int cy, Color color, int size) {
        int half = size / 2;
        g.setColor(Color.BLACK);
        g.fillRect(cx - half - 1, cy - half - 1, size + 2, size + 2);
        g.setColor(color);
        g.fillRect(cx - half, cy - half, size, size);
    }

    private static int colorAt(World world, int x, int y) {
        if (!world.isExplored(x, y)) {
            return FOG_COLOR;
        }
        byte blockId = world.getBlockId(x, y);
        if (blockId != AirBlock.ID && blockId >= 0 && blockId < BLOCK_COLORS.length) {
            return BLOCK_COLORS[blockId];
        }
        byte wallId = world.getWallId(x, y);
        if (wallId > 0 && wallId < WALL_COLORS.length) {
            return WALL_COLORS[wallId];
        }
        return SKY_COLOR;
    }
}
