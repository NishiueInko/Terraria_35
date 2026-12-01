package client;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import world.World;
import world.block.DirtBlock;
import world.block.GrassBlock;
import world.block.StoneBlock;

/** Tạo pixel art nguyên bản một lần để game loop chỉ cần vẽ ảnh có sẵn. */
public final class AssetManager {
    /** Kích thước khung hình của thợ khảo sát. */
    public static final int PLAYER_WIDTH = 40, PLAYER_HEIGHT = 56;
    /** Bốn bit lưu các cạnh tiếp giáp theo chiều kim đồng hồ. */
    private static final int[] MASKS = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15};

    private final BufferedImage[][] tiles = new BufferedImage[4][MASKS.length];
    private final BufferedImage[] player = new BufferedImage[20];
    private final BufferedImage[] swing = new BufferedImage[4];
    private final BufferedImage sky, mountains, target;

    /** Tạo địa hình, hoạt ảnh, nền và khung chọn bằng bảng màu riêng. */
    public AssetManager() {
        bakeTiles(GrassBlock.ID, 0x386b56, 0x9ce49b, 0x24493e);
        bakeTiles(DirtBlock.ID, 0x8c5747, 0xc58a67, 0x5a3941);
        bakeTiles(StoneBlock.ID, 0x4a5471, 0x929ab2, 0x333a53);
        for (int i = 0; i < player.length; i++) {
            player[i] = bakePlayer(i, -1);
        }
        for (int i = 0; i < swing.length; i++) {
            swing[i] = bakePlayer(0, i);
        }
        sky = bakeSky();
        mountains = bakeMountains();
        target = bakeTarget();
    }

    /** Tạo các biến thể 32 pixel từ họa tiết 16 pixel và các mặt hở. */
    private void bakeTiles(byte id, int base, int light, int dark) {
        int scale = World.TILE_SIZE / 16;
        for (int mask : MASKS) {
            BufferedImage image = new BufferedImage(World.TILE_SIZE, World.TILE_SIZE, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) {
                    int grain = Math.floorMod(x * 37 ^ y * 53 ^ (x * y * 11), 29);
                    boolean top = (mask & 1) == 0 && y < 2 + (x % 7 == 3 ? 1 : 0);
                    boolean shade = ((mask & 2) == 0 && x == 15) || ((mask & 4) == 0 && y == 15);
                    boolean left = (mask & 8) == 0 && x == 0;
                    int rgb = top || left || grain < 2 ? light : shade || grain > 24 ? dark : base;
                    for (int dy = 0; dy < scale; dy++) {
                        for (int dx = 0; dx < scale; dx++) {
                            image.setRGB(x * scale + dx, y * scale + dy, 0xff000000 | rgb);
                        }
                    }
                }
            }
            tiles[id][mask] = image;
        }
    }

    /** Ghép giày, bộ đồ khảo sát, kính và tay thành một ảnh duy nhất. */
    private BufferedImage bakePlayer(int frame, int strike) {
        BufferedImage image = new BufferedImage(PLAYER_WIDTH, PLAYER_HEIGHT, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        try {
            int step = frame >= 6 ? (int) Math.round(5 * Math.sin((frame - 6) * Math.PI / 7)) : 0;
            int bob = frame >= 6 && Math.abs(step) >= 4 ? -2 : 0;
            int knee = frame == 5 ? 6 : Math.max(0, step);
            rect(g, 8 - step, 39 - knee, 10, 17, 0x29263c);
            rect(g, 22 + step, 39 - Math.max(0, -step), 10, 17, 0x393348);
            rect(g, 11, 34 + bob, 20, 11, 0xab5d50);
            rect(g, 8, 21 + bob, 24, 16, 0x43324d);
            rect(g, 11, 22 + bob, 19, 12, 0xea9672);
            rect(g, 13, 24 + bob, 3, 10, 0xffc08a);
            rect(g, 6, 23 + bob, 6, 12, 0x4e8581);
            rect(g, 11, 5 + bob, 20, 17, 0x43324d);
            rect(g, 14, 3 + bob, 14, 5, 0xe4ba85);
            rect(g, 15, 7 + bob, 15, 13, 0xe4ba85);
            rect(g, 19, 10 + bob, 13, 8, 0x315666);
            rect(g, 22, 11 + bob, 7, 2, 0xb2e7c9);
            rect(g, 29, 15 + bob, 3, 2, 0x71b8a9);
            int handX = 25 + (strike >= 0 ? strike * 2 : step / 2);
            int handY = 28 + bob + (strike >= 0 ? Math.abs(strike - 1) * 5 - 8 : -Math.abs(step));
            rect(g, handX - 2, Math.min(24 + bob, handY), 7, Math.abs(handY - 24 - bob) + 7, 0xab5d50);
            rect(g, handX, handY + 4, 6, 5, 0xffc08a);
            if (strike >= 0) {
                rect(g, handX + 4, handY - 4, 3, 13, 0x805b58);
                rect(g, handX + 2, handY - 6, 7, 3, 0xa0d0c6);
            }
        } finally {
            g.dispose();
        }
        return image;
    }

    /** Vẽ một mảng màu trong khâu tạo tài nguyên. */
    private void rect(Graphics2D g, int x, int y, int width, int height, int rgb) {
        g.setColor(new Color(rgb));
        g.fillRect(x, y, width, height);
    }

    /** Tạo bầu trời tím xanh, trăng và các chấm sáng cố định. */
    private BufferedImage bakeSky() {
        BufferedImage image = new BufferedImage(320, 180, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try {
            for (int y = 0; y < 180; y++) {
                int rgb = ((22 + y / 7) << 16) | ((30 + y / 4) << 8) | (52 + y / 4);
                rect(g, 0, y, 320, 1, rgb);
            }
            for (int i = 0; i < 45; i++) {
                rect(g, (i * 73 + 11) % 320, (i * i * 13 + 9) % 116, 1, 1, 0x9cb5b2);
            }
            g.setColor(new Color(0xc3ddd0));
            g.fillOval(241, 24, 23, 23);
            g.setColor(new Color(0x1a2940));
            g.fillOval(249, 20, 20, 21);
        } finally {
            g.dispose();
        }
        return image;
    }

    /** Tạo dãy núi tuần hoàn để hai mép nối liền khi cuộn ngang. */
    private BufferedImage bakeMountains() {
        BufferedImage image = new BufferedImage(1024, 344, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        try {
            for (int x = 0; x < 1024; x += 4) {
                double a = x * Math.PI / 512;
                int far = 52 + (int) (32 * Math.sin(a * 3) + 20 * Math.cos(a * 7));
                int near = 156 + (int) (49 * Math.cos(a * 4) + 29 * Math.sin(a * 9));
                rect(g, x, far, 4, 344 - far, 0x3e5f70);
                rect(g, x, near, 4, 344 - near, 0x2c4755);
            }
        } finally {
            g.dispose();
        }
        return image;
    }

    /** Vẽ bốn góc khung sáng cho ô đang trỏ. */
    private BufferedImage bakeTarget() {
        BufferedImage image = new BufferedImage(World.TILE_SIZE, World.TILE_SIZE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        try {
            for (int y : new int[] {0, 30}) {
                for (int x : new int[] {0, 30}) {
                    rect(g, x == 0 ? 0 : 23, y, 9, 2, 0xf8dc93);
                    rect(g, x, y == 0 ? 0 : 23, 2, 9, 0xf8dc93);
                }
            }
        } finally {
            g.dispose();
        }
        return image;
    }

    /** Lấy biến thể địa hình theo loại và mask. */
    public BufferedImage tile(byte id, int mask) { return tiles[id][mask]; }

    /** Lấy sprite ghép sẵn theo trạng thái hoạt ảnh. */
    public BufferedImage player(int frame, int strike) { return strike >= 0 ? swing[strike] : player[frame]; }

    /** Lấy ảnh bầu trời. */
    public BufferedImage sky() { return sky; }

    /** Lấy dải núi lặp ngang. */
    public BufferedImage mountains() { return mountains; }

    /** Lấy khung chọn ô. */
    public BufferedImage target() { return target; }
}
