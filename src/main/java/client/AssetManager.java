package client;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import world.LightMap;
import world.Lootable;
import world.World;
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
import world.entity.DeerclopsBoss;
import world.entity.Projectile;
import world.time.TimePhase;
import world.time.WorldTime;
import world.wall.DirtWall;
import world.wall.HardenedSandWall;
import world.wall.IceWall;
import world.wall.SandstoneWall;
import world.wall.SnowWall;
import world.wall.StoneWall;
import world.wall.Wall;

/** Nạp và cắt sẵn toàn bộ texture từ CalamityTexturePack cùng bảng màu/chữ cache Zero-GC. */
public final class AssetManager {
    /** Kích thước khung hình của nhân vật và biểu tượng vật phẩm. */
    public static final int PLAYER_WIDTH = 40, PLAYER_HEIGHT = 56, ICON_SIZE = 24;
    /** Đường dẫn mặc định tới thư mục ảnh của bộ tài nguyên CalamityTexturePack. */
    private static final Path PRIMARY_DIR = Path.of("CalamityTexturePack", "Content", "Images");
    private static final Path FALLBACK_DIR = Path.of("Terraria");
    /** Kích thước 1 ô và bước lưới chuẩn trên sprite sheet khối của Terraria (16px + 2px lề). */
    private static final int TILE_CELL = 16, TILE_STEP = 18;
    /** Bảng tọa độ (cột, hàng) trên sprite sheet Terraria ứng với 16 bitmask 4 hướng (T=1, R=2, B=4, L=8). */
    private static final int[][] TILE_COORDS = {
        {9, 3}, {6, 3}, {9, 0}, {0, 4},
        {6, 0}, {5, 0}, {0, 3}, {0, 1},
        {12, 0}, {1, 4}, {6, 4}, {1, 2},
        {1, 3}, {4, 1}, {1, 0}, {1, 1}
    };
    /** Độ đục tối đa của lớp phủ bóng tối ban đêm. */
    private static final int MAX_SHADE_ALPHA = 150;

    private final BufferedImage[][] tiles = new BufferedImage[Block.count()][TILE_COORDS.length];
    private final BufferedImage[] walls = new BufferedImage[Wall.count()];
    private final BufferedImage[] itemIcons = new BufferedImage[Lootable.ITEM_FORBIDDEN_FRAGMENT + 1];
    private final BufferedImage[][] mobSprites = new BufferedImage[TimePhase.MOB_SAND_SLIME + 1][2];
    private final BufferedImage[] bossSprites = new BufferedImage[6];
    private final BufferedImage[] deerclopsSprites = new BufferedImage[12];
    private final BufferedImage[] scourgeHead = new BufferedImage[16], scourgeTail = new BufferedImage[16];
    private final BufferedImage[][] scourgeBody = new BufferedImage[4][16];
    private final BufferedImage[] arrowSprites = new BufferedImage[16], hookSprites = new BufferedImage[16];
    private final BufferedImage[] tileCracks = new BufferedImage[4];
    private final BufferedImage hookChain;
    private final BufferedImage[] projSprites = new BufferedImage[Projectile.TYPE_SAND_BLAST + 1];
    private final BufferedImage[] player = new BufferedImage[20];
    private final BufferedImage[] swing = new BufferedImage[4];
    private final BufferedImage sky, daySky, mountains, target, craftIcon, treeTop, snowTreeTop, manaIcon;
    private final BufferedImage logo, heartIcon, minimapFrame;
    private final AlphaComposite[] fadeComposites = new AlphaComposite[WorldTime.MAX_SKY_STEP + 1];
    private final Color[] shadeColors = new Color[WorldTime.MAX_SHADE_STEP + 1];
    private final Color[] lightShades = new Color[LightMap.MAX_LIGHT + 1];
    private final BufferedImage[] lightTiles = new BufferedImage[LightMap.MAX_LIGHT + 1];
    private final String[] numberTexts = new String[DeerclopsBoss.MAX_HP + 1];

    /** Nạp toàn bộ texture từ đĩa, cắt/ghép sẵn và tạo bảng pha màu/chuỗi số một lần khi khởi động. */
    public AssetManager() {
        loadTiles(GrassBlock.ID, "Tiles_2.png");
        loadTiles(DirtBlock.ID, "Tiles_0.png");
        loadTiles(StoneBlock.ID, "Tiles_1.png");
        loadSingleTile(WorkbenchBlock.ID, "Item_36.png");
        loadTiles(StoneBrickBlock.ID, "Tiles_38.png");
        loadTiles(OreBlock.COPPER_ID, "Tiles_7.png");
        loadTiles(OreBlock.IRON_ID, "Tiles_6.png");
        loadTiles(OreBlock.GOLD_ID, "Tiles_8.png");
        loadTiles(OreBlock.AMETHYST_ID, "Tiles_67.png");
        loadTiles(OreBlock.RUBY_ID, "Tiles_64.png");
        loadTiles(OreBlock.DEMONITE_ID, "Tiles_22.png");
        loadTiles(WoodBlock.ID, "Tiles_30.png");
        fillTileAll(TreeTrunkBlock.ID, scaleImage(loadImage("Tiles_5.png").getSubimage(0, 0, 20, 20), World.TILE_SIZE, World.TILE_SIZE, false));
        treeTop = scaleImage(loadImage("Tree_Tops_0.png").getSubimage(0, 0, 80, 80), 96, 96, false);
        fillTileAll(TorchBlock.ID, scaleImage(loadImage("Tiles_4.png").getSubimage(0, 0, 20, 20), World.TILE_SIZE, World.TILE_SIZE, false));
        fillTileAll(PlatformBlock.ID, scaleImage(loadImage("Tiles_19.png").getSubimage(0, 0, 16, 16), World.TILE_SIZE, World.TILE_SIZE, false));
        loadDoorTiles(DoorClosedBlock.ID, "Tiles_10.png");
        loadDoorTiles(DoorOpenBlock.ID, "Tiles_11.png");
        loadSingleTile(ChestBlock.ID, "Item_48.png");
        loadBiomeTiles();
        snowTreeTop = scaleImage(loadImage("snowbiometree/Tree_Tops_4.png"), 96, 96, false);
        walls[DirtWall.ID] = loadWall("Wall_2.png");
        walls[StoneWall.ID] = loadWall("Wall_1.png");
        walls[SnowWall.ID] = loadWall("Wall_40.png");
        walls[IceWall.ID] = loadWall("Wall_71.png");
        walls[HardenedSandWall.ID] = loadWall("Wall_216.png");
        walls[SandstoneWall.ID] = loadWall("Wall_187.png");
        loadItemIcons();
        loadMobSprites();
        BufferedImage boss = loadImage("NPC_4.png");
        for (int frame = 0; frame < bossSprites.length; frame++) {
            bossSprites[frame] = cropFrame(boss, bossSprites.length, frame, 88, 132, false);
        }
        loadBiomeBossSprites();
        loadProjectileSprites();
        hookChain = scaleImage(loadImage("Chain.png"), 16, 16, false);
        loadRotations(loadImage("Projectile_13.png"), hookSprites);
        BufferedImage cracks = loadImage("TileCracks.png");
        for (int stage = 0; stage < tileCracks.length; stage++) {
            tileCracks[stage] = scaleImage(cracks.getSubimage(0, stage * 18, 16, 16),
                World.TILE_SIZE, World.TILE_SIZE, false);
        }
        loadPlayerSprites();
        craftIcon = fitIcon(loadImage("UI/Craft_Toggle_0.png"));
        manaIcon = fitIcon(loadImage("Mana.png"));
        logo = loadImage("Logo.png");
        heartIcon = fitIcon(loadImage("Heart.png"));
        minimapFrame = loadImage("UI/Minimap/Retro/MinimapFrame.png");
        BufferedImage skyGrad = loadImage("Background_0.png");
        BufferedImage sun = loadImage("Sun.png");
        daySky = buildDaySky(skyGrad, sun);
        sky = buildNightSky(skyGrad, sun);
        mountains = scaleImage(loadImage("Background_8.png"), 1024, 344, false);
        target = tintImage(scaleImage(loadImage("SmartDig.png"), World.TILE_SIZE, World.TILE_SIZE, false),
            0.97f, 0.86f, 0.58f, 1.0f);
        for (int i = 0; i <= WorldTime.MAX_SKY_STEP; i++) {
            fadeComposites[i] = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, i / (float) WorldTime.MAX_SKY_STEP);
        }
        for (int i = 0; i <= WorldTime.MAX_SHADE_STEP; i++) {
            shadeColors[i] = new Color(8, 12, 26, i * MAX_SHADE_ALPHA / WorldTime.MAX_SHADE_STEP);
        }
        for (int i = 0; i <= LightMap.MAX_LIGHT; i++) {
            lightShades[i] = new Color(6, 9, 18, (LightMap.MAX_LIGHT - i) * 238 / LightMap.MAX_LIGHT);
            BufferedImage tile = new BufferedImage(World.TILE_SIZE, World.TILE_SIZE, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = tile.createGraphics();
            try {
                g.setComposite(AlphaComposite.Src);
                g.setColor(lightShades[i]);
                g.fillRect(0, 0, World.TILE_SIZE, World.TILE_SIZE);
            } finally {
                g.dispose();
            }
            lightTiles[i] = tile;
        }
        for (int i = 0; i < numberTexts.length; i++) {
            numberTexts[i] = Integer.toString(i);
        }
    }

    /** Đọc PNG từ CalamityTexturePack, dùng Terraria khi file không có ở đó. */
    private BufferedImage loadImage(String relativePath) {
        Path fullPath = PRIMARY_DIR.resolve(relativePath);
        if (!Files.isRegularFile(fullPath)) fullPath = FALLBACK_DIR.resolve(relativePath);
        if (!Files.isRegularFile(fullPath)) {
            throw new IllegalStateException("Khong tim thay file texture: " + fullPath.toAbsolutePath());
        }
        try {
            BufferedImage image = ImageIO.read(fullPath.toFile());
            if (image == null) {
                throw new IllegalStateException("Khong the giai ma anh PNG: " + fullPath.toAbsolutePath());
            }
            return image;
        } catch (IOException e) {
            throw new IllegalStateException("Loi doc file texture: " + fullPath.toAbsolutePath(), e);
        }
    }

    /** Cắt 16 biến thể bitmask 16x16 từ sprite sheet khối Terraria và phóng lên 32x32. */
    private void loadTiles(byte id, String fileName) {
        BufferedImage sheet = loadImage(fileName);
        for (int mask = 0; mask < TILE_COORDS.length; mask++) {
            int sx = TILE_COORDS[mask][0] * TILE_STEP;
            int sy = TILE_COORDS[mask][1] * TILE_STEP;
            BufferedImage cell = sheet.getSubimage(sx, sy, TILE_CELL, TILE_CELL);
            tiles[id][mask] = scaleImage(cell, World.TILE_SIZE, World.TILE_SIZE, false);
        }
    }

    private void loadBiomeTiles() {
        loadTiles(SnowBlock.ID, "Tiles_147.png");
        loadTiles(IceBlock.ID, "Tiles_161.png");
        loadTiles(SandBlock.ID, "Tiles_53.png");
        loadTiles(HardenedSandBlock.ID, "Tiles_397.png");
        loadTiles(SandstoneBlock.ID, "Tiles_396.png");
        fillTileAll(SnowTreeTrunkBlock.ID, scaleImage(loadImage("snowbiometree/Tiles_5_snow.png"),
            World.TILE_SIZE, World.TILE_SIZE, false));
        BufferedImage cactus = loadImage("Tiles_80.png");
        fillTileAll(CactusBlock.ID, scaleImage(cactus.getSubimage(0, TILE_STEP, TILE_CELL, TILE_CELL),
            World.TILE_SIZE, World.TILE_SIZE, false));
        tiles[CactusBlock.ID][1] = scaleImage(cactus.getSubimage(0, 0, TILE_CELL, TILE_CELL),
            World.TILE_SIZE, World.TILE_SIZE, false);
    }

    /** Nạp ảnh đơn cho khối chức năng (như Bàn chế tạo), căn sát đáy ô 32x32 và dùng chung cho 16 mask. */
    private void loadSingleTile(byte id, String fileName) {
        BufferedImage src = loadImage(fileName);
        BufferedImage tile = new BufferedImage(World.TILE_SIZE, World.TILE_SIZE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = tile.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            int dstW = World.TILE_SIZE;
            int dstH = Math.max(1, Math.min(World.TILE_SIZE, src.getHeight() * dstW / src.getWidth()));
            g.drawImage(src, 0, World.TILE_SIZE - dstH, dstW, dstH, null);
        } finally {
            g.dispose();
        }
        fillTileAll(id, tile);
    }

    /** Gán chung một ảnh 32x32 cho toàn bộ 16 chỉ số mask của khối không dùng bitmask. */
    private void fillTileAll(byte id, BufferedImage tile) {
        for (int mask = 0; mask < TILE_COORDS.length; mask++) {
            tiles[id][mask] = tile;
        }
    }

    /** Cắt nửa trên (variant 0) và nửa dưới (variant 1) của sprite cửa 2 ô từ sheet cửa Terraria. */
    private void loadDoorTiles(byte id, String fileName) {
        BufferedImage sheet = loadImage(fileName);
        BufferedImage top = scaleImage(sheet.getSubimage(0, 0, 16, 26), World.TILE_SIZE, World.TILE_SIZE, false);
        BufferedImage bottom = scaleImage(sheet.getSubimage(0, 26, 16, 26), World.TILE_SIZE, World.TILE_SIZE, false);
        fillTileAll(id, top);
        tiles[id][1] = bottom;
    }

    /** Cắt lõi 16x16 không viền đen ở ô (1, 1) của sprite sheet tường Terraria và phóng lên 32x32. */
    private BufferedImage loadWall(String fileName) {
        BufferedImage sheet = loadImage(fileName);
        BufferedImage core = sheet.getSubimage(36 + 8, 36 + 8, 16, 16);
        return scaleImage(core, World.TILE_SIZE, World.TILE_SIZE, false);
    }

    /** Nạp sẵn các biểu tượng vật phẩm 24x24 cho HUD, túi đồ và bảng chế tạo. */
    private void loadItemIcons() {
        itemIcons[Lootable.ITEM_PICKAXE] = fitIcon(loadImage("Item_3509.png"));
        itemIcons[Lootable.ITEM_HAMMER] = fitIcon(loadImage("Item_3505.png"));
        itemIcons[Lootable.ITEM_SWORD] = fitIcon(loadImage("Item_3507.png"));
        itemIcons[Lootable.ITEM_GRASS] = fitIcon(tiles[GrassBlock.ID][0]);
        itemIcons[Lootable.ITEM_DIRT] = fitIcon(loadImage("Item_2.png"));
        itemIcons[Lootable.ITEM_STONE] = fitIcon(loadImage("Item_3.png"));
        itemIcons[Lootable.ITEM_DIRT_WALL] = fitIcon(loadImage("Item_30.png"));
        itemIcons[Lootable.ITEM_STONE_WALL] = fitIcon(loadImage("Item_26.png"));
        // Item_4009.png (Apple) là sprite sheet 3 khung dọc (24x84), lấy khung đầu 24x28.
        BufferedImage foodSheet = loadImage("Item_4009.png");
        itemIcons[Lootable.ITEM_FOOD] = fitIcon(foodSheet.getSubimage(0, 0, foodSheet.getWidth(), foodSheet.getHeight() / 3));
        // Item_23.png là Gel xám trung tính trong Terraria, phủ màu xanh ngọc đồng bộ với Blue Slime.
        itemIcons[Lootable.ITEM_GEL] = fitIcon(tintImage(loadImage("Item_23.png"), 0.30f, 0.78f, 0.96f, 0.90f));
        itemIcons[Lootable.ITEM_WORKBENCH] = fitIcon(loadImage("Item_36.png"));
        itemIcons[Lootable.ITEM_STONE_BRICK] = fitIcon(loadImage("Item_130.png"));
        itemIcons[Lootable.ITEM_POTION] = fitIcon(loadImage("Item_28.png"));
        itemIcons[Lootable.ITEM_IRON_SWORD] = fitIcon(loadImage("Item_4.png"));
        itemIcons[Lootable.ITEM_AXE] = fitIcon(loadImage("Item_3506.png"));
        itemIcons[Lootable.ITEM_WOOD] = fitIcon(loadImage("Item_9.png"));
        itemIcons[Lootable.ITEM_COPPER_ORE] = fitIcon(loadImage("Item_12.png"));
        itemIcons[Lootable.ITEM_IRON_ORE] = fitIcon(loadImage("Item_11.png"));
        itemIcons[Lootable.ITEM_GOLD_ORE] = fitIcon(loadImage("Item_13.png"));
        itemIcons[Lootable.ITEM_TORCH] = fitIcon(loadImage("Item_8.png"));
        itemIcons[Lootable.ITEM_PLATFORM] = fitIcon(loadImage("Item_94.png"));
        itemIcons[Lootable.ITEM_DOOR] = fitIcon(loadImage("Item_25.png"));
        itemIcons[Lootable.ITEM_CHEST] = fitIcon(loadImage("Item_48.png"));
        itemIcons[Lootable.ITEM_COPPER_PICKAXE] = fitIcon(tintImage(loadImage("Item_3509.png"), 1.0f, 0.72f, 0.52f, 1.0f));
        itemIcons[Lootable.ITEM_IRON_PICKAXE] = fitIcon(loadImage("Item_1.png"));
        itemIcons[Lootable.ITEM_GOLD_PICKAXE] = fitIcon(loadImage("Item_3521.png"));
        itemIcons[Lootable.ITEM_COPPER_SWORD] = fitIcon(loadImage("Item_3508.png"));
        itemIcons[Lootable.ITEM_GOLD_SWORD] = fitIcon(loadImage("Item_3520.png"));
        itemIcons[Lootable.ITEM_AMETHYST] = fitIcon(loadImage("Item_181.png"));
        itemIcons[Lootable.ITEM_RUBY] = fitIcon(loadImage("Item_178.png"));
        itemIcons[Lootable.ITEM_LENS] = fitIcon(loadImage("Item_38.png"));
        itemIcons[Lootable.ITEM_DEMONITE_ORE] = fitIcon(loadImage("Item_56.png"));
        itemIcons[Lootable.ITEM_WOODEN_ARROW] = fitIcon(loadImage("Item_40.png"));
        itemIcons[Lootable.ITEM_BOSS_EYE] = fitIcon(loadImage("Item_43.png"));
        itemIcons[Lootable.ITEM_WOODEN_BOW] = fitIcon(loadImage("Item_39.png"));
        itemIcons[Lootable.ITEM_COPPER_BOW] = fitIcon(loadImage("Item_3504.png"));
        itemIcons[Lootable.ITEM_IRON_BOW] = fitIcon(loadImage("Item_99.png"));
        itemIcons[Lootable.ITEM_GOLD_BOW] = fitIcon(loadImage("Item_3516.png"));
        itemIcons[Lootable.ITEM_DEMON_BOW] = fitIcon(loadImage("Item_44.png"));
        itemIcons[Lootable.ITEM_AMETHYST_STAFF] = fitIcon(loadImage("Item_739.png"));
        itemIcons[Lootable.ITEM_RUBY_STAFF] = fitIcon(loadImage("Item_743.png"));
        itemIcons[Lootable.ITEM_LIGHTS_BANE] = fitIcon(loadImage("Item_46.png"));
        itemIcons[Lootable.ITEM_COPPER_HELMET] = fitIcon(loadImage("Item_89.png"));
        itemIcons[Lootable.ITEM_COPPER_CHESTPLATE] = fitIcon(loadImage("Item_80.png"));
        itemIcons[Lootable.ITEM_COPPER_LEGGINGS] = fitIcon(loadImage("Item_76.png"));
        itemIcons[Lootable.ITEM_IRON_HELMET] = fitIcon(loadImage("Item_90.png"));
        itemIcons[Lootable.ITEM_IRON_CHESTPLATE] = fitIcon(loadImage("Item_81.png"));
        itemIcons[Lootable.ITEM_IRON_LEGGINGS] = fitIcon(loadImage("Item_77.png"));
        itemIcons[Lootable.ITEM_GOLD_HELMET] = fitIcon(loadImage("Item_91.png"));
        itemIcons[Lootable.ITEM_GOLD_CHESTPLATE] = fitIcon(loadImage("Item_82.png"));
        itemIcons[Lootable.ITEM_GOLD_LEGGINGS] = fitIcon(loadImage("Item_78.png"));
        itemIcons[Lootable.ITEM_SHADOW_HELMET] = fitIcon(loadImage("Item_102.png"));
        itemIcons[Lootable.ITEM_SHADOW_CHESTPLATE] = fitIcon(loadImage("Item_101.png"));
        itemIcons[Lootable.ITEM_SHADOW_LEGGINGS] = fitIcon(loadImage("Item_100.png"));
        itemIcons[Lootable.ITEM_HERMES_BOOTS] = fitIcon(loadImage("Item_54.png"));
        itemIcons[Lootable.ITEM_CLOUD_IN_BOTTLE] = fitIcon(loadImage("Item_53.png"));
        itemIcons[Lootable.ITEM_SHINY_RED_BALLOON] = fitIcon(loadImage("Item_159.png"));
        itemIcons[Lootable.ITEM_BAND_OF_REGEN] = fitIcon(loadImage("Item_49.png"));
        itemIcons[Lootable.ITEM_GRAPPLING_HOOK] = fitIcon(loadImage("Item_84.png"));
        itemIcons[Lootable.ITEM_SNOW] = fitIcon(loadImage("Item_593.png"));
        itemIcons[Lootable.ITEM_ICE] = fitIcon(loadImage("Item_664.png"));
        itemIcons[Lootable.ITEM_SAND] = fitIcon(loadImage("Item_169.png"));
        itemIcons[Lootable.ITEM_HARDENED_SAND] = fitIcon(loadImage("Item_3272.png"));
        itemIcons[Lootable.ITEM_SANDSTONE] = fitIcon(loadImage("Item_3271.png"));
        itemIcons[Lootable.ITEM_CACTUS] = fitIcon(loadImage("Item_276.png"));
        itemIcons[Lootable.ITEM_SNOW_WALL] = fitIcon(loadImage("Item_745.png"));
        itemIcons[Lootable.ITEM_ICE_WALL] = fitIcon(walls[IceWall.ID]);
        itemIcons[Lootable.ITEM_HARDENED_SAND_WALL] = fitIcon(walls[HardenedSandWall.ID]);
        itemIcons[Lootable.ITEM_SANDSTONE_WALL] = fitIcon(loadImage("Item_3347.png"));
        itemIcons[Lootable.ITEM_DEER_THING] = fitIcon(loadImage("more/Deer_Thing.png"));
        itemIcons[Lootable.ITEM_DESERT_MEDALLION] = fitIcon(loadImage("Desert_Scourge/Desert_Medallion.png"));
        itemIcons[Lootable.ITEM_FLURRY_BOOTS] = fitIcon(loadImage("Item_1579.png"));
        itemIcons[Lootable.ITEM_BLIZZARD_IN_BOTTLE] = fitIcon(loadImage("Item_987.png"));
        itemIcons[Lootable.ITEM_FORBIDDEN_FRAGMENT] = fitIcon(loadImage("Item_3783.png"));
    }

    /** Xoay sẵn mũi tên theo 16 hướng và nạp các sprite đạn phép. */
    private void loadProjectileSprites() {
        loadRotations(loadImage("Projectile_1.png"), arrowSprites);
        projSprites[Projectile.TYPE_WOODEN_ARROW] = arrowSprites[0];
        projSprites[Projectile.TYPE_AMETHYST_BOLT] = loadImage("Projectile_121.png");
        projSprites[Projectile.TYPE_RUBY_BOLT] = loadImage("Projectile_125.png");
        projSprites[Projectile.TYPE_DARK_CASTER_BOLT] = tintImage(loadImage("Projectile_122.png"),
            0.56f, 0.33f, 0.83f, 1.0f);
        projSprites[Projectile.TYPE_ICE_SPIKE] = loadImage("Projectile_118.png");
        projSprites[Projectile.TYPE_DEERCLOPS_ICE] = loadImage("Projectile_119.png");
        projSprites[Projectile.TYPE_SAND_BLAST] = loadImage("Projectile_174.png");
    }

    private static void loadRotations(BufferedImage sprite, BufferedImage[] frames) {
        int size = ((int) Math.ceil(Math.hypot(sprite.getWidth(), sprite.getHeight())) + 1) & ~1;
        for (int i = 0; i < frames.length; i++) {
            BufferedImage rotated = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = rotated.createGraphics();
            try {
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
                // Ảnh gốc hướng lên, còn góc 0 theo vận tốc hướng sang phải.
                g.translate(size / 2.0, size / 2.0);
                g.rotate(Math.PI / 2 + i * 2 * Math.PI / frames.length);
                g.translate(-sprite.getWidth() / 2.0, -sprite.getHeight() / 2.0);
                g.drawImage(sprite, 0, 0, null);
            } finally {
                g.dispose();
            }
            frames[i] = rotated;
        }
    }

    /** Nạp và cắt hai khung hoạt ảnh cho mỗi loài mob thường. */
    private void loadMobSprites() {
        BufferedImage bunny = loadImage("NPC_46.png");
        mobSprites[TimePhase.MOB_BUNNY][0] = cropFrame(bunny, 7, 0, 32, 27, true);
        mobSprites[TimePhase.MOB_BUNNY][1] = cropFrame(bunny, 7, 3, 32, 27, true);

        // NPC_1.png là Slime xám trung tính trong Terraria, phủ màu xanh ngọc bán trong suốt chuẩn Blue Slime.
        BufferedImage slime = loadImage("NPC_1.png");
        mobSprites[TimePhase.MOB_SLIME][0] = tintImage(cropFrame(slime, 2, 0, 32, 26, false), 0.30f, 0.78f, 0.96f, 0.85f);
        mobSprites[TimePhase.MOB_SLIME][1] = tintImage(cropFrame(slime, 2, 1, 32, 26, false), 0.30f, 0.78f, 0.96f, 0.85f);

        BufferedImage zombie = loadImage("NPC_3.png");
        mobSprites[TimePhase.MOB_ZOMBIE][0] = cropFrame(zombie, 3, 0, 38, 48, true);
        mobSprites[TimePhase.MOB_ZOMBIE][1] = cropFrame(zombie, 3, 2, 38, 48, true);

        // Dùng sprite thú bốn chân NPC_47.png (khung chạy 4 và 5) cho WolfMob.
        BufferedImage wolf = loadImage("NPC_47.png");
        mobSprites[TimePhase.MOB_WOLF][0] = cropFrame(wolf, 7, 4, 38, 32, true);
        mobSprites[TimePhase.MOB_WOLF][1] = cropFrame(wolf, 7, 5, 38, 32, true);

        BufferedImage eye = loadImage("NPC_2.png");
        mobSprites[TimePhase.MOB_DEMON_EYE][0] = cropFrame(eye, 2, 0, 38, 24, true);
        mobSprites[TimePhase.MOB_DEMON_EYE][1] = cropFrame(eye, 2, 1, 38, 24, true);

        BufferedImage bat = loadImage("NPC_49.png");
        mobSprites[TimePhase.MOB_CAVE_BAT][0] = cropFrame(bat, 5, 0, 34, 26, true);
        mobSprites[TimePhase.MOB_CAVE_BAT][1] = cropFrame(bat, 5, 2, 34, 26, true);

        BufferedImage caster = loadImage("NPC_32.png");
        mobSprites[TimePhase.MOB_DARK_CASTER][0] = cropFrame(caster, 6, 0, 36, 48, true);
        mobSprites[TimePhase.MOB_DARK_CASTER][1] = cropFrame(caster, 6, 1, 36, 48, true);
        loadSlimeSprites(TimePhase.MOB_ICE_SLIME, "NPC_147.png", 2);
        loadSlimeSprites(TimePhase.MOB_SPIKED_ICE_SLIME, "NPC_184.png", 2);
        loadSlimeSprites(TimePhase.MOB_SAND_SLIME, "NPC_537.png", 3);
    }

    private void loadSlimeSprites(byte id, String name, int frameCount) {
        BufferedImage sheet = loadImage(name);
        for (int frame = 0; frame < mobSprites[id].length; frame++) {
            mobSprites[id][frame] = cropFrame(sheet, frameCount, frame, sheet.getWidth(), sheet.getHeight() / frameCount, false);
        }
    }

    private void loadBiomeBossSprites() {
        BufferedImage deer = loadImage("more/PC _ Computer - Terraria - Bosses - Deerclops.png");
        // Hàng cuối chứa mảnh vỡ và phần ghi công.
        int[] columns = {0, 0, 0, 1, 1, 1, 3, 3, 3, 4, 4, 4};
        int[] rows = {0, 1, 2, 0, 1, 2, 0, 1, 2, 0, 3, 4};
        for (int frame = 0; frame < deerclopsSprites.length; frame++) {
            BufferedImage cell = trimTransparent(deer.getSubimage(columns[frame] * 218, rows[frame] * 242, 218, 242));
            deerclopsSprites[frame] = scaleImage(cell, cell.getWidth() * 110 / 218, cell.getHeight() * 126 / 242, false);
        }

        BufferedImage head = loadImage("Desert_Scourge/Desert_Scourge_Head.png");
        loadRotations(scaleImage(head, 56, 66, false), scourgeHead);
        BufferedImage body = loadImage("Desert_Scourge/Desert_Scourge_Body.png");
        // Mép phân cách nằm giữa hai cột và hai hàng có kích thước khác nhau.
        int[] x = {0, 156, body.getWidth()};
        int[] y = {0, 110, body.getHeight()};
        for (int i = 0; i < scourgeBody.length; i++) {
            int col = i % 2, row = i / 2;
            BufferedImage segment = trimTransparent(body.getSubimage(x[col], y[row], x[col + 1] - x[col], y[row + 1] - y[row]));
            loadRotations(scaleImage(segment, 52, 48, false), scourgeBody[i]);
        }
        BufferedImage tail = loadImage("Desert_Scourge/Desert_Scourge_Tail.png");
        loadRotations(scaleImage(tail, 46, 50, false), scourgeTail);
    }

    private static BufferedImage trimTransparent(BufferedImage cell) {
        int left = cell.getWidth(), top = cell.getHeight(), right = -1, bottom = -1;
        for (int y = 0; y < cell.getHeight(); y++) {
            for (int x = 0; x < cell.getWidth(); x++) {
                if ((cell.getRGB(x, y) >>> 24) == 0) continue;
                left = Math.min(left, x);
                top = Math.min(top, y);
                right = Math.max(right, x);
                bottom = Math.max(bottom, y);
            }
        }
        return cell.getSubimage(left, top, right - left + 1, bottom - top + 1);
    }

    /** Ghép sẵn 20 khung di chuyển và 4 khung vung tay từ bộ sprite nhân vật và giáp Terraria. */
    private void loadPlayerSprites() {
        BufferedImage headSkin = loadImage("Player_0_0.png");
        BufferedImage eyeWhite = loadImage("Player_0_1.png");
        BufferedImage eyePupil = loadImage("Player_0_2.png");
        BufferedImage helmet = loadImage("Armor_Head_1.png");
        BufferedImage bodySheet = loadImage("Armor/Armor_1.png");
        BufferedImage legs = loadImage("Armor_Legs_1.png");
        for (int i = 0; i < player.length; i++) {
            player[i] = composePlayerFrame(headSkin, eyeWhite, eyePupil, helmet, bodySheet, legs, i, -1);
        }
        for (int i = 0; i < swing.length; i++) {
            swing[i] = composePlayerFrame(headSkin, eyeWhite, eyePupil, helmet, bodySheet, legs, 0, i);
        }
    }

    /** Ghép các lớp tay sau, chân, thân, đầu/mũ và tay trước thành một khung 40x56 duy nhất. */
    private BufferedImage composePlayerFrame(BufferedImage headSkin, BufferedImage eyeWhite, BufferedImage eyePupil,
            BufferedImage helmet, BufferedImage bodySheet, BufferedImage legs, int frame, int strike) {
        BufferedImage out = new BufferedImage(PLAYER_WIDTH, PLAYER_HEIGHT, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        try {
            // Nhún nhẹ 2px theo bước đi giống chuẩn hoạt ảnh 20 khung của Terraria.
            int bob = (frame == 7 || frame == 8 || frame == 9 || frame == 14 || frame == 15 || frame == 16) ? -2 : 0;
            int backArmCol = strike >= 0 ? 3 + strike : 2;
            int frontArmCol = strike >= 0 ? 3 + strike : frame == 5 ? 3 : 2;
            // 1. Tay sau (hàng 1 của Armor_1.png).
            drawSheetCell(g, bodySheet, backArmCol * PLAYER_WIDTH, PLAYER_HEIGHT, 0, bob);
            // 2. Chân giáp theo khung hiện tại.
            drawSheetCell(g, legs, 0, frame * PLAYER_HEIGHT, 0, 0);
            // 3. Thân giáp (cột 0, hàng 0 của Armor_1.png).
            drawSheetCell(g, bodySheet, 0, 0, 0, bob);
            // 4. Đầu nhân vật, mắt và mũ giáp theo khung hiện tại.
            drawSheetCell(g, headSkin, 0, frame * PLAYER_HEIGHT, 0, 0);
            drawSheetCell(g, eyeWhite, 0, frame * PLAYER_HEIGHT, 0, 0);
            drawSheetCell(g, eyePupil, 0, frame * PLAYER_HEIGHT, 0, 0);
            drawSheetCell(g, helmet, 0, frame * PLAYER_HEIGHT, 0, 0);
            // 5. Tay trước (hàng 0 của Armor_1.png).
            drawSheetCell(g, bodySheet, frontArmCol * PLAYER_WIDTH, 0, 0, bob);
        } finally {
            g.dispose();
        }
        return out;
    }

    /** Vẽ an toàn một ô 40x56 từ sprite sheet (tự kẹp chiều cao nếu khung cuối thiếu 2px). */
    private static void drawSheetCell(Graphics2D g, BufferedImage sheet, int sx, int sy, int dx, int dy) {
        int h = Math.min(PLAYER_HEIGHT, sheet.getHeight() - sy);
        if (h > 0 && sx + PLAYER_WIDTH <= sheet.getWidth()) {
            g.drawImage(sheet, dx, dy, dx + PLAYER_WIDTH, dy + h, sx, sy, sx + PLAYER_WIDTH, sy + h, null);
        }
    }

    /** Tạo nền bầu trời ban ngày 320x180 từ dải màu Background_0.png và mặt trời Sun.png. */
    private BufferedImage buildDaySky(BufferedImage skyGrad, BufferedImage sun) {
        BufferedImage img = new BufferedImage(320, 180, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(skyGrad, 0, 0, 320, 180, null);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.drawImage(sun, 58, 18, 30, 30, null);
        } finally {
            g.dispose();
        }
        return img;
    }

    /** Tạo nền bầu trời ban đêm 320x180 bằng cách phủ sắc đêm lên Background_0.png và mặt trăng từ Sun.png. */
    private BufferedImage buildNightSky(BufferedImage skyGrad, BufferedImage sun) {
        BufferedImage base = tintImage(scaleImage(skyGrad, 320, 180, false), 0.14f, 0.17f, 0.28f, 1.0f);
        BufferedImage moon = tintImage(scaleImage(sun, 24, 24, false), 0.78f, 0.88f, 0.95f, 1.0f);
        BufferedImage img = new BufferedImage(320, 180, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        try {
            g.drawImage(base, 0, 0, null);
            g.drawImage(moon, 240, 22, null);
        } finally {
            g.dispose();
        }
        return img;
    }

    /** Cắt 1 khung theo chiều dọc của sprite sheet NPC, tùy chọn lật ngang và phóng về kích thước đích. */
    private static BufferedImage cropFrame(BufferedImage sheet, int totalFrames, int frameIndex,
            int dstW, int dstH, boolean flipX) {
        int frameH = sheet.getHeight() / totalFrames;
        BufferedImage frame = sheet.getSubimage(0, frameIndex * frameH, sheet.getWidth(), frameH);
        return scaleImage(frame, dstW, dstH, flipX);
    }

    /** Thu gọn ảnh vật phẩm giữ đúng tỉ lệ vào giữa khung vuông 24x24 theo nearest-neighbor. */
    private static BufferedImage fitIcon(BufferedImage src) {
        BufferedImage icon = new BufferedImage(ICON_SIZE, ICON_SIZE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = icon.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            int maxDim = Math.max(src.getWidth(), src.getHeight());
            int w = Math.max(1, src.getWidth() * ICON_SIZE / maxDim);
            int h = Math.max(1, src.getHeight() * ICON_SIZE / maxDim);
            g.drawImage(src, (ICON_SIZE - w) / 2, (ICON_SIZE - h) / 2, w, h, null);
        } finally {
            g.dispose();
        }
        return icon;
    }

    /** Phóng/thu ảnh theo nearest-neighbor và tùy chọn lật ngang sang phải. */
    private static BufferedImage scaleImage(BufferedImage src, int dstW, int dstH, boolean flipX) {
        BufferedImage dst = new BufferedImage(dstW, dstH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = dst.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            if (flipX) {
                g.drawImage(src, dstW, 0, -dstW, dstH, null);
            } else {
                g.drawImage(src, 0, 0, dstW, dstH, null);
            }
        } finally {
            g.dispose();
        }
        return dst;
    }

    /** Nhân sắc màu (tint) lên từng điểm ảnh một lần lúc khởi động để tạo biến thể màu Zero-GC. */
    private static BufferedImage tintImage(BufferedImage src, float rf, float gf, float bf, float af) {
        int w = src.getWidth();
        int h = src.getHeight();
        BufferedImage dst = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int argb = src.getRGB(x, y);
                int a = Math.min(255, Math.round(((argb >>> 24) & 0xff) * af));
                if (a == 0) {
                    continue;
                }
                int r = Math.min(255, Math.round(((argb >>> 16) & 0xff) * rf));
                int g = Math.min(255, Math.round(((argb >>> 8) & 0xff) * gf));
                int b = Math.min(255, Math.round((argb & 0xff) * bf));
                dst.setRGB(x, y, (a << 24) | (r << 16) | (g << 8) | b);
            }
        }
        return dst;
    }

    /** Lấy biến thể địa hình theo loại và mask. */
    public BufferedImage tile(byte id, int mask) { return tiles[id][mask]; }

    /** Lấy họa tiết tường nền theo mã tường. */
    public BufferedImage wall(byte id) { return walls[id]; }

    /** Trả biểu tượng 24x24 theo mã vật phẩm, hoặc null nếu chưa nạp ảnh. */
    public BufferedImage itemIcon(byte itemId) { return itemIcons[itemId]; }

    /** Lấy biểu tượng tiêu đề bảng chế tạo 24x24. */
    public BufferedImage craftIcon() { return craftIcon; }

    /** Lấy ảnh tán lá cây 96x96 cho ô ngọn TreeTrunkBlock. */
    public BufferedImage treeTop() { return treeTop; }
    public BufferedImage snowTreeTop() { return snowTreeTop; }

    /** Lấy màu phủ tối theo mức sáng 0..15 đã tạo sẵn (Zero-GC). */
    public Color lightShade(int level) {
        return lightShades[Math.max(0, Math.min(LightMap.MAX_LIGHT, level))];
    }

    /** Lấy ô phủ tối đã vẽ sẵn với mức sáng kẹp trong 0..15 (Zero-GC). */
    public BufferedImage lightTile(int level) {
        return lightTiles[Math.max(0, Math.min(LightMap.MAX_LIGHT, level))];
    }

    /** Lấy sprite mob thường theo mã loài và khung hoạt ảnh (0..1). */
    public BufferedImage mobSprite(byte mobId, int frame) { return mobSprites[mobId][frame & 1]; }

    /** Lấy khung Boss đã cắt sẵn (0..5). */
    public BufferedImage bossSprite(int frame) { return bossSprites[frame]; }
    public BufferedImage deerclopsSprite(int frame) { return deerclopsSprites[frame]; }
    public BufferedImage scourgeHead(int angle) { return scourgeHead[angle]; }
    public BufferedImage scourgeBody(int variant, int angle) { return scourgeBody[variant][angle]; }
    public BufferedImage scourgeTail(int angle) { return scourgeTail[angle]; }

    /** Lấy mũi tên đã xoay theo góc rời rạc (0..15). */
    public BufferedImage arrowSprite(int angleIndex) { return arrowSprites[angleIndex]; }

    public BufferedImage hookChain() { return hookChain; }
    public BufferedImage hookSprite(int angleIndex) { return hookSprites[angleIndex]; }
    public BufferedImage tileCrack(int stage) { return tileCracks[stage]; }

    /** Lấy ảnh sẵn dùng theo loại đạn. */
    public BufferedImage projectileSprite(byte type) { return projSprites[type]; }

    /** Lấy biểu tượng Mana cho HUD. */
    public BufferedImage manaIcon() { return manaIcon; }

    /** Lấy ảnh logo tiêu đề cho Main Menu. */
    public BufferedImage logo() { return logo; }

    /** Lấy biểu tượng trái tim HP cho HUD. */
    public BufferedImage heartIcon() { return heartIcon; }

    /** Lấy khung viền Minimap từ CalamityTexturePack. */
    public BufferedImage minimapFrame() { return minimapFrame; }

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

    /** Trả chuỗi số đã cache sẵn (0..1200) để vẽ HUD không sinh rác chuỗi. */
    public String numberText(int value) {
        return numberTexts[Math.max(0, Math.min(numberTexts.length - 1, value))];
    }
}
