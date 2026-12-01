package client;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import world.Lootable;
import world.World;
import world.block.DirtBlock;
import world.block.GrassBlock;
import world.block.StoneBlock;
import world.time.TimePhase;
import world.time.WorldTime;
import world.wall.DirtWall;
import world.wall.StoneWall;

/** Tạo pixel art và bảng màu/chữ cache sẵn một lần để game loop Zero-GC. */
public final class AssetManager {
    /** Kích thước khung hình của thợ khảo sát và biểu tượng vật phẩm. */
    public static final int PLAYER_WIDTH = 40, PLAYER_HEIGHT = 56, ICON_SIZE = 24;
    /** Bốn bit lưu các cạnh tiếp giáp theo chiều kim đồng hồ. */
    private static final int[] MASKS = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15};
    /** Độ đục tối đa của lớp phủ bóng tối ban đêm. */
    private static final int MAX_SHADE_ALPHA = 150;

    private final BufferedImage[][] tiles = new BufferedImage[4][MASKS.length];
    private final BufferedImage[] walls = new BufferedImage[3];
    private final BufferedImage[] itemIcons = new BufferedImage[10];
    private final BufferedImage[][] mobSprites = new BufferedImage[3][2];
    private final BufferedImage[] player = new BufferedImage[20];
    private final BufferedImage[] swing = new BufferedImage[4];
    private final BufferedImage sky, daySky, mountains, target;
    private final AlphaComposite[] fadeComposites = new AlphaComposite[WorldTime.MAX_SKY_STEP + 1];
    private final Color[] shadeColors = new Color[WorldTime.MAX_SHADE_STEP + 1];
    private final String[] numberTexts = new String[1000];

    /** Tạo toàn bộ tài nguyên đồ họa, bảng pha màu và chuỗi số một lần khi khởi động. */
    public AssetManager() {
        bakeTiles(GrassBlock.ID, 0x386b56, 0x9ce49b, 0x24493e);
        bakeTiles(DirtBlock.ID, 0x8c5747, 0xc58a67, 0x5a3941);
        bakeTiles(StoneBlock.ID, 0x4a5471, 0x929ab2, 0x333a53);
        walls[DirtWall.ID] = bakeWall(0x4d3027, 0x684336, 0x311d18);
        walls[StoneWall.ID] = bakeWall(0x2a3042, 0x414961, 0x1b202d);
        bakeItemIcons();
        bakeMobSprites();
        for (int i = 0; i < player.length; i++) {
            player[i] = bakePlayer(i, -1);
        }
        for (int i = 0; i < swing.length; i++) {
            swing[i] = bakePlayer(0, i);
        }
        sky = bakeSky();
        daySky = bakeDaySky();
        mountains = bakeMountains();
        target = bakeTarget();
        for (int i = 0; i <= WorldTime.MAX_SKY_STEP; i++) {
            fadeComposites[i] = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, i / (float) WorldTime.MAX_SKY_STEP);
        }
        for (int i = 0; i <= WorldTime.MAX_SHADE_STEP; i++) {
            shadeColors[i] = new Color(8, 12, 26, i * MAX_SHADE_ALPHA / WorldTime.MAX_SHADE_STEP);
        }
        for (int i = 0; i < numberTexts.length; i++) {
            numberTexts[i] = Integer.toString(i);
        }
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
                    fillPixel(image, x, y, scale, 0xff000000 | rgb);
                }
            }
            tiles[id][mask] = image;
        }
    }

    /** Tạo họa tiết tường nền 32x32 sẫm màu có vân gạch/đất phân biệt với khối đặc. */
    private BufferedImage bakeWall(int base, int light, int dark) {
        int scale = World.TILE_SIZE / 16;
        BufferedImage image = new BufferedImage(World.TILE_SIZE, World.TILE_SIZE, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int grain = Math.floorMod(x * 29 ^ y * 47 ^ (x + y * 7), 23);
                boolean seam = (y % 4 == 0) || ((x + (y / 4) * 4) % 8 == 0);
                int rgb = seam || grain > 19 ? dark : grain < 2 ? light : base;
                fillPixel(image, x, y, scale, 0xff000000 | rgb);
            }
        }
        return image;
    }

    /** Phóng một điểm ảnh logic lên kích thước scale x scale. */
    private static void fillPixel(BufferedImage image, int x, int y, int scale, int argb) {
        for (int dy = 0; dy < scale; dy++) {
            for (int dx = 0; dx < scale; dx++) {
                image.setRGB(x * scale + dx, y * scale + dy, argb);
            }
        }
    }

    /** Tạo sẵn 9 biểu tượng 24x24 cho công cụ, vũ khí, khối, tường và thức ăn. */
    private void bakeItemIcons() {
        itemIcons[Lootable.ITEM_PICKAXE] = bakePickaxeIcon();
        itemIcons[Lootable.ITEM_HAMMER] = bakeHammerIcon();
        itemIcons[Lootable.ITEM_SWORD] = bakeSwordIcon();
        itemIcons[Lootable.ITEM_GRASS] = bakeScaledIcon(tiles[GrassBlock.ID][0], 0, ICON_SIZE, false);
        itemIcons[Lootable.ITEM_DIRT] = bakeScaledIcon(tiles[DirtBlock.ID][0], 0, ICON_SIZE, false);
        itemIcons[Lootable.ITEM_STONE] = bakeScaledIcon(tiles[StoneBlock.ID][0], 0, ICON_SIZE, false);
        itemIcons[Lootable.ITEM_DIRT_WALL] = bakeScaledIcon(walls[DirtWall.ID], 3, 18, true);
        itemIcons[Lootable.ITEM_STONE_WALL] = bakeScaledIcon(walls[StoneWall.ID], 3, 18, true);
        itemIcons[Lootable.ITEM_FOOD] = bakeFoodIcon();
    }

    /** Thu nhỏ ảnh khối hoặc tấm tường có viền sẫm vào khung 24x24. */
    private BufferedImage bakeScaledIcon(BufferedImage src, int offset, int size, boolean border) {
        BufferedImage icon = new BufferedImage(ICON_SIZE, ICON_SIZE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = icon.createGraphics();
        try {
            if (border) {
                rect(g, offset - 1, offset - 1, size + 2, size + 2, 0x161c28);
            }
            g.drawImage(src, offset, offset, size, size, null);
        } finally {
            g.dispose();
        }
        return icon;
    }

    /** Vẽ biểu tượng Cuốc 24x24 (cán gỗ chéo, lưỡi thép cong). */
    private BufferedImage bakePickaxeIcon() {
        BufferedImage icon = new BufferedImage(ICON_SIZE, ICON_SIZE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = icon.createGraphics();
        try {
            for (int i = 0; i < 12; i++) {
                rect(g, 4 + i, 18 - i, 3, 3, 0x8b5a3c);
            }
            rect(g, 9, 3, 10, 3, 0x8fa4b8);
            rect(g, 14, 5, 6, 4, 0xc9dbe6);
            rect(g, 18, 8, 3, 6, 0x8fa4b8);
        } finally {
            g.dispose();
        }
        return icon;
    }

    /** Vẽ biểu tượng Búa 24x24 (cán gỗ, đầu búa vuông chắc). */
    private BufferedImage bakeHammerIcon() {
        BufferedImage icon = new BufferedImage(ICON_SIZE, ICON_SIZE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = icon.createGraphics();
        try {
            for (int i = 0; i < 11; i++) {
                rect(g, 4 + i, 18 - i, 3, 3, 0x8b5a3c);
            }
            rect(g, 10, 4, 11, 7, 0x7e8a9c);
            rect(g, 11, 5, 9, 3, 0xc3d0dc);
        } finally {
            g.dispose();
        }
        return icon;
    }

    /** Vẽ biểu tượng Kiếm ngắn 24x24 (chuôi vàng, lưỡi bạc chéo). */
    private BufferedImage bakeSwordIcon() {
        BufferedImage icon = new BufferedImage(ICON_SIZE, ICON_SIZE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = icon.createGraphics();
        try {
            rect(g, 3, 18, 4, 3, 0x7a4e32);
            rect(g, 6, 14, 5, 5, 0xd9a84e);
            for (int i = 0; i < 11; i++) {
                rect(g, 9 + i, 14 - i, 3, 3, 0xd8e8f2);
                rect(g, 10 + i, 15 - i, 2, 2, 0x8ca6b8);
            }
        } finally {
            g.dispose();
        }
        return icon;
    }

    /** Vẽ biểu tượng Thức ăn 24x24 (miếng thịt nướng hồi máu). */
    private BufferedImage bakeFoodIcon() {
        BufferedImage icon = new BufferedImage(ICON_SIZE, ICON_SIZE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = icon.createGraphics();
        try {
            rect(g, 4, 8, 12, 10, 0x9c3f36);
            rect(g, 6, 6, 10, 12, 0xc95a46);
            rect(g, 7, 8, 5, 4, 0xf0a67c);
            rect(g, 16, 10, 5, 4, 0xe8e2d0);
        } finally {
            g.dispose();
        }
        return icon;
    }

    /** Tạo sẵn 2 khung hoạt ảnh cho Bunny (24x24), Slime (28x22) và Zombie (32x48). */
    private void bakeMobSprites() {
        for (int f = 0; f < 2; f++) {
            mobSprites[TimePhase.MOB_BUNNY][f] = bakeBunny(f);
            mobSprites[TimePhase.MOB_SLIME][f] = bakeSlime(f);
            mobSprites[TimePhase.MOB_ZOMBIE][f] = bakeZombie(f);
        }
    }

    /** Vẽ sprite Thỏ 24x24 (2 khung nhảy bước). */
    private BufferedImage bakeBunny(int frame) {
        BufferedImage img = new BufferedImage(24, 24, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        try {
            int hop = frame == 1 ? -2 : 0;
            rect(g, 13, 2 + hop, 3, 7, 0xdad5cc);
            rect(g, 17, 3 + hop, 3, 6, 0xeee9e0);
            rect(g, 5, 10 + hop, 13, 9, 0xeee9e0);
            rect(g, 13, 8 + hop, 8, 7, 0xf7f3eb);
            rect(g, 18, 10 + hop, 2, 2, 0x26222c);
            rect(g, 3, 13 + hop, 3, 4, 0xffffff);
            rect(g, 6 + frame * 2, 19, 4, 4, 0xc9c2b8);
            rect(g, 14 - frame * 2, 19, 4, 4, 0xc9c2b8);
        } finally {
            g.dispose();
        }
        return img;
    }

    /** Vẽ sprite Slime 28x22 bán trong suốt (2 khung nhún). */
    private BufferedImage bakeSlime(int frame) {
        BufferedImage img = new BufferedImage(28, 22, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        try {
            int squish = frame == 1 ? 2 : 0;
            g.setColor(new Color(74, 188, 214, 195));
            g.fillRect(3 - squish / 2, 7 + squish, 22 + squish, 14 - squish);
            g.fillRect(6, 4 + squish, 16, 6);
            g.setColor(new Color(172, 240, 250, 210));
            g.fillRect(7, 6 + squish, 6, 4);
            g.setColor(new Color(22, 46, 60, 230));
            g.fillRect(15, 11 + squish, 3, 3);
            g.fillRect(21, 11 + squish, 3, 3);
        } finally {
            g.dispose();
        }
        return img;
    }

    /** Vẽ sprite Zombie 32x48 (2 khung bước chân). */
    private BufferedImage bakeZombie(int frame) {
        BufferedImage img = new BufferedImage(32, 48, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        try {
            int step = frame == 1 ? 3 : -2;
            rect(g, 9 - step, 33, 6, 15, 0x2d3a4b);
            rect(g, 17 + step, 33, 6, 15, 0x3b4c63);
            rect(g, 8, 17, 16, 17, 0x5c4a46);
            rect(g, 10, 4, 13, 13, 0x628c5c);
            rect(g, 18, 8, 3, 3, 0xd4423a);
            rect(g, 18, 19, 13, 5, 0x628c5c);
        } finally {
            g.dispose();
        }
        return img;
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

    /** Tạo bầu trời đêm tím xanh, trăng và các chấm sáng cố định. */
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

    /** Tạo bầu trời ban ngày xanh sáng kèm mặt trời và dải mây nhẹ. */
    private BufferedImage bakeDaySky() {
        BufferedImage image = new BufferedImage(320, 180, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try {
            for (int y = 0; y < 180; y++) {
                int r = Math.min(255, 76 + y / 2);
                int gr = Math.min(255, 148 + y / 3);
                int b = Math.min(255, 212 + y / 6);
                rect(g, 0, y, 320, 1, (r << 16) | (gr << 8) | b);
            }
            g.setColor(new Color(0xfff1a8));
            g.fillOval(62, 22, 26, 26);
            rect(g, 130, 38, 42, 8, 0xe8f4fb);
            rect(g, 140, 32, 24, 7, 0xf4fbff);
            rect(g, 224, 52, 48, 8, 0xe8f4fb);
            rect(g, 236, 46, 26, 7, 0xf4fbff);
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

    /** Lấy họa tiết tường nền theo mã tường (1..2). */
    public BufferedImage wall(byte id) { return walls[id]; }

    /** Lấy biểu tượng 24x24 của vật phẩm theo mã (1..9). */
    public BufferedImage itemIcon(byte itemId) { return itemIcons[itemId]; }

    /** Lấy sprite sinh vật theo mã loài (0..2) và khung hoạt ảnh (0..1). */
    public BufferedImage mobSprite(byte mobId, int frame) { return mobSprites[mobId][frame & 1]; }

    /** Lấy sprite ghép sẵn của người chơi theo trạng thái hoạt ảnh. */
    public BufferedImage player(int frame, int strike) { return strike >= 0 ? swing[strike] : player[frame]; }

    /** Lấy ảnh bầu trời ban đêm. */
    public BufferedImage sky() { return sky; }

    /** Lấy ảnh bầu trời ban ngày. */
    public BufferedImage daySky() { return daySky; }

    /** Lấy dải núi lặp ngang. */
    public BufferedImage mountains() { return mountains; }

    /** Lấy khung chọn ô. */
    public BufferedImage target() { return target; }

    /** Lấy bộ pha độ đục tạo sẵn cho bước chuyển ngày/đêm (0..16). */
    public AlphaComposite fadeComposite(int step) {
        return fadeComposites[Math.max(0, Math.min(WorldTime.MAX_SKY_STEP, step))];
    }

    /** Lấy màu phủ tối ban đêm tạo sẵn theo bậc (0..12). */
    public Color shadeColor(int step) {
        return shadeColors[Math.max(0, Math.min(WorldTime.MAX_SHADE_STEP, step))];
    }

    /** Trả chuỗi số đã cache sẵn (0..999) để vẽ HUD không sinh rác chuỗi. */
    public String numberText(int value) {
        return numberTexts[Math.max(0, Math.min(numberTexts.length - 1, value))];
    }
}
