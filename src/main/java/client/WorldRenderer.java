package client;

import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import world.ChestStorage;
import world.Inventory;
import world.LightMap;
import world.Lootable;
import world.World;
import world.block.AirBlock;
import world.block.Block;
import world.crafting.Recipe;
import world.entity.BossMob;
import world.entity.DeerclopsBoss;
import world.entity.DesertScourgeBoss;
import world.entity.DroppedItem;
import world.entity.EyeOfCthulhuBoss;
import world.entity.Mob;
import world.entity.Player;
import world.entity.Projectile;
import world.entity.ProjectilePool;
import world.item.Item;
import world.wall.Wall;

/** Vẽ thế giới, nhân vật, đạn và các lớp HUD, túi đồ, rương, chế tạo. */
public final class WorldRenderer {
    /** Núi chạy chậm hơn địa hình khi camera đổi vị trí. */
    private static final float PARALLAX = 0.2f;
    /** Bảng màu và phông chữ cố định ngoài vòng lặp (Zero-GC). */
    private static final Color HUD = new Color(0x182838);
    private static final Color BORDER = new Color(0x5f8185);
    private static final Color SELECTED = new Color(0xf8dc93);
    private static final Color TEXT = new Color(0xe5efe5);
    private static final Color HP_BG = new Color(0x2a1820);
    private static final Color HP_FILL = new Color(0xd64550);
    private static final Color MP_FILL = new Color(0x347cdb);
    private static final Color BOSS_PHASE_ONE = new Color(0x972938);
    private static final Color BOSS_PHASE_TWO = new Color(0xe45836);
    private static final Color CRAFT_ROW = new Color(0x203548);
    private static final Color CRAFT_HOVER = new Color(0x2d4b63);
    private static final Color CRAFT_DIM = new Color(0x13202c);
    private static final Color OVERLAY_BG = new Color(8, 12, 22, 175);
    private static final Color TEXT_DIM = new Color(0x74858d);
    private static final Font HUD_FONT = new Font(Font.MONOSPACED, Font.BOLD, 12);
    private static final Font COUNT_FONT = new Font(Font.MONOSPACED, Font.BOLD, 11);
    private static final Font MENU_FONT = new Font(Font.MONOSPACED, Font.BOLD, 18);
    private static final Font TITLE_FONT = new Font(Font.MONOSPACED, Font.BOLD, 28);
    /** Nhãn cố định cho các ô, các thanh chỉ số và bảng chế tạo (Zero-GC). */
    private static final String[] LABELS = {"1", "2", "3", "4", "5", "6", "7", "8", "9"};
    private static final String[] ACCESSORY_LABELS = {"PK1", "PK2", "PK3"};
    private static final String[] ARMOR_LABELS = {"Đầu", "Thân", "Chân"};
    private static final String[] MENU_LABELS = {"Tiếp tục", "Thế giới mới", "Thoát"};
    private static final String[] PAUSE_LABELS = {"Tiếp tục", "Lưu game", "Về Menu"};
    private static final String[] VOLUME_LABELS = {"Nhạc", "SFX"};
    private static final String PAUSE_TITLE = "TẠM DỪNG";
    private static final String SAVED_NOTICE = "Đã lưu!";
    private static final String FULLSCREEN_OFF = "Toàn màn hình: Tắt";
    private static final String FULLSCREEN_ON = "Toàn màn hình: Bật";
    private static final String HP_LABEL = "HP";
    private static final String UI_HINT = "[E] Túi  [C] Chế tạo  [M] Bản đồ  [F] Móc neo  [F11] Toàn màn hình";
    /** Tọa độ nút Main Menu, Pause Menu và hai thanh âm lượng căn giữa cửa sổ 1280×720. */
    private static final int BTN_X = 510, BTN_W = 260, BTN_H = 48, BTN_STEP = 64;
    private static final int MENU_Y = 340, PAUSE_Y = 280;
    private static final int SLIDER_Y = PAUSE_Y + PAUSE_LABELS.length * BTN_STEP + 18, SLIDER_STEP = 40;
    private static final int PAUSE_FS_Y = SLIDER_Y + VOLUME_LABELS.length * SLIDER_STEP + 38;
    private static final int TRACK_X = BTN_X + 54, TRACK_W = 160, TRACK_H = 12;
    private static final String CRAFT_TITLE = "Chế tạo [C]";
    private static final String CHEST_TITLE = "Rương [ESC]";
    private static final String CRAFT_ARROW = "<-";
    /** Tọa độ chung cho ô Hotbar, túi đồ, giáp và rương. */
    private static final int BAG_X = 14, HOTBAR_Y = 14, BAG_Y = 92, ARMOR_X = 474;
    private static final int SLOT_SIZE = 44, SLOT_STEP = 50, BAG_W = 444, BAG_H = 144;
    private static final int ACCESSORY_X = 484, ACCESSORY_Y = 248;
    private static final int CHEST_Y = 248, CHEST_HEADER_H = 28, CHEST_W = 464, CHEST_H = 78;
    /** Bảng chế tạo dịch sang phải khi mở túi, mỗi lượt hiển thị 10 hàng. */
    private static final int CRAFT_X = 14, CRAFT_BAG_X = 540, CRAFT_Y = 92, CRAFT_COLS = 2, CRAFT_COL_W = 256;
    private static final int CRAFT_W = 520, CRAFT_HEADER_H = 26, CRAFT_ROW_H = 34, CRAFT_ROWS = 10;
    private static final int CRAFT_H = CRAFT_HEADER_H + CRAFT_ROW_H * CRAFT_ROWS;
    private static final int CRAFT_BUTTON_W = 26, CRAFT_BUTTONS_X = CRAFT_W - 2 * CRAFT_BUTTON_W - 4;
    /** Thanh máu Boss nằm sát đáy màn hình, bên dưới mọi bảng tương tác. */
    private static final int BOSS_X = 400, BOSS_Y = 664, BOSS_W = 480, BOSS_H = 24;

    private final AssetManager assets;
    private final int width, height;

    /** Nhận ảnh đã tạo trước và kích thước vùng vẽ cố định. */
    public WorldRenderer(AssetManager assets, int width, int height) {
        this.assets = assets;
        this.width = width;
        this.height = height;
    }

    /** Vẽ toàn bộ khung hình gameplay không có Minimap (giữ tương thích cho bài test cũ). */
    public void render(Graphics2D g, World world, Player player, Camera camera,
            int targetX, int targetY, boolean showTarget, boolean inventoryOpen, boolean craftOpen,
            int craftScroll, int activeChestIndex, int mouseX, int mouseY) {
        render(g, world, player, camera, targetX, targetY, showTarget, inventoryOpen, craftOpen,
            craftScroll, activeChestIndex, mouseX, mouseY, null, false);
    }

    /** Vẽ toàn bộ khung hình theo thứ tự lớp từ nền, địa hình, ánh sáng ô tới HUD, Minimap, Crafting và Rương (Zero-GC). */
    public void render(Graphics2D g, World world, Player player, Camera camera,
            int targetX, int targetY, boolean showTarget, boolean inventoryOpen, boolean craftOpen,
            int craftScroll, int activeChestIndex, int mouseX, int mouseY, Minimap minimap, boolean mapOpen) {
        render(g, world, player, camera, targetX, targetY, showTarget, inventoryOpen, craftOpen,
            craftScroll, activeChestIndex, mouseX, mouseY, minimap, mapOpen, null);
    }

    public void render(Graphics2D g, World world, Player player, Camera camera,
            int targetX, int targetY, boolean showTarget, boolean inventoryOpen, boolean craftOpen,
            int craftScroll, int activeChestIndex, int mouseX, int mouseY, Minimap minimap, boolean mapOpen,
            VisualEffects effects) {
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        int camX = (int) camera.x();
        int camY = (int) camera.y();
        drawBackground(g, world, camX);
        drawTiles(g, world, camX, camY);
        int crackStage = world.miningCrackStage();
        if (crackStage >= 0) {
            g.drawImage(assets.tileCrack(crackStage), world.miningTileX() * World.TILE_SIZE - camX,
                world.miningTileY() * World.TILE_SIZE - camY, null);
        }
        drawDrops(g, world, camX, camY);
        drawMobs(g, world, camX, camY);
        BossMob boss = world.activeBoss();
        if (boss != null) {
            drawActiveBoss(g, boss, camX, camY);
        }
        drawProjectiles(g, world.projectiles(), camX, camY);
        if (player.isHookActive()) drawHook(g, player, camX, camY);
        drawPlayer(g, player, camX, camY);
        if (showTarget && world.contains(targetX, targetY)) {
            g.drawImage(assets.target(), targetX * World.TILE_SIZE - camX, targetY * World.TILE_SIZE - camY, null);
        }
        if (effects != null) effects.renderParticles(g, camX, camY);
        drawLighting(g, world, camX, camY);
        if (effects != null) effects.renderDamageNumbers(g, assets, camX, camY);
        drawHud(g, world, player);
        if (minimap != null) {
            minimap.drawCorner(g, world, player, assets.minimapFrame(), width);
        }
        if (inventoryOpen) {
            drawInventoryAndArmor(g, player.inventory(), mouseX, mouseY);
        }
        if (activeChestIndex >= 0 && activeChestIndex < World.CHEST_POOL_SIZE
            && world.chestAt(activeChestIndex).isActive()) {
            drawChestPanel(g, world.chestAt(activeChestIndex), mouseX, mouseY);
        }
        if (craftOpen) {
            drawCraftingPanel(g, world, player, inventoryOpen, craftScroll, mouseX, mouseY);
        }
        if (boss != null) {
            drawBossHealthBar(g, boss);
        }
        if (mapOpen && minimap != null) {
            minimap.drawFull(g, world, player, width, height);
        }
        if (mouseX >= 0 && mouseY >= 0 && player.inventory().hasCursorItem()) {
            drawCursorItem(g, player.inventory(), mouseX, mouseY);
        }
    }

    /** Vẽ màn hình Main Menu với nền trời/núi, Logo.png và 4 nút điều khiển (Zero-GC). */
    public void renderMenu(Graphics2D g, World world, boolean hasSave, int mouseX, int mouseY) {
        renderMenu(g, world, hasSave, mouseX, mouseY, false);
    }

    /** Vẽ màn hình Main Menu với nền trời/núi, Logo.png, 3 nút chính và nút toàn màn hình (Zero-GC). */
    public void renderMenu(Graphics2D g, World world, boolean hasSave, int mouseX, int mouseY, boolean fullscreen) {
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        drawBackground(g, world, 0);
        g.setColor(OVERLAY_BG);
        g.fillRect(0, 0, width, height);
        BufferedImage logo = assets.logo();
        int lw = Math.min(540, logo.getWidth());
        int lh = Math.max(1, logo.getHeight() * lw / logo.getWidth());
        g.drawImage(logo, (width - lw) / 2, 110, lw, lh, null);
        int hovered = menuButtonAt(mouseX, mouseY);
        for (int i = 0; i < MENU_LABELS.length; i++) {
            boolean enabled = i != 0 || hasSave;
            drawMenuButton(g, BTN_X, MENU_Y + i * BTN_STEP, MENU_LABELS[i], enabled, enabled && i == hovered);
        }
        drawMenuButton(g, BTN_X, MENU_Y + MENU_LABELS.length * BTN_STEP,
            fullscreen ? FULLSCREEN_ON : FULLSCREEN_OFF, true, hovered == MENU_LABELS.length);
    }

    /** Vẽ lớp phủ Pause Menu đè lên khung hình đang tạm dừng (giữ tương thích cho bài test cũ). */
    public void renderPause(Graphics2D g, int mouseX, int mouseY, int saveNoticeTicks) {
        renderPause(g, mouseX, mouseY, saveNoticeTicks, 1f, 1f, false);
    }

    /** Vẽ lớp phủ Pause Menu cùng thanh chỉnh âm lượng Music và SFX (Zero-GC). */
    public void renderPause(Graphics2D g, int mouseX, int mouseY, int saveNoticeTicks,
            float musicVolume, float sfxVolume) {
        renderPause(g, mouseX, mouseY, saveNoticeTicks, musicVolume, sfxVolume, false);
    }

    /** Vẽ lớp phủ Pause Menu cùng thanh chỉnh âm lượng và nút bật/tắt toàn màn hình (Zero-GC). */
    public void renderPause(Graphics2D g, int mouseX, int mouseY, int saveNoticeTicks,
            float musicVolume, float sfxVolume, boolean fullscreen) {
        g.setColor(OVERLAY_BG);
        g.fillRect(0, 0, width, height);
        g.setFont(TITLE_FONT);
        g.setColor(SELECTED);
        g.drawString(PAUSE_TITLE, BTN_X + 60, PAUSE_Y - 34);
        int hovered = pauseButtonAt(mouseX, mouseY);
        for (int i = 0; i < PAUSE_LABELS.length; i++) {
            drawMenuButton(g, BTN_X, PAUSE_Y + i * BTN_STEP, PAUSE_LABELS[i], true, i == hovered);
        }
        int hoveredSlider = pauseSliderAt(mouseX, mouseY);
        drawVolumeSlider(g, 0, musicVolume, hoveredSlider == 0);
        drawVolumeSlider(g, 1, sfxVolume, hoveredSlider == 1);
        if (saveNoticeTicks > 0) {
            g.setFont(MENU_FONT);
            g.setColor(SELECTED);
            g.drawString(SAVED_NOTICE, BTN_X + 92, SLIDER_Y + VOLUME_LABELS.length * SLIDER_STEP + 18);
        }
        drawMenuButton(g, BTN_X, PAUSE_FS_Y, fullscreen ? FULLSCREEN_ON : FULLSCREEN_OFF,
            true, isPauseFullscreenButton(mouseX, mouseY));
    }

    /** Trả chỉ số thanh âm lượng Pause Menu (0=Nhạc, 1=SFX) hoặc -1. */
    public static int pauseSliderAt(int mx, int my) {
        if (mx < TRACK_X - 8 || mx > TRACK_X + TRACK_W + 8) {
            return -1;
        }
        for (int i = 0; i < VOLUME_LABELS.length; i++) {
            int y = SLIDER_Y + i * SLIDER_STEP;
            if (my >= y - 10 && my <= y + TRACK_H + 10) {
                return i;
            }
        }
        return -1;
    }

    /** Đổi hoành độ chuột trên thanh trượt sang giá trị âm lượng 0..1. */
    public static float pauseSliderValue(int mx) {
        return Math.max(0f, Math.min(1f, (mx - TRACK_X) / (float) TRACK_W));
    }

    private void drawVolumeSlider(Graphics2D g, int index, float volume, boolean hovered) {
        int y = SLIDER_Y + index * SLIDER_STEP;
        float clamped = Math.max(0f, Math.min(1f, volume));
        int fillW = Math.round(clamped * TRACK_W);
        int pct = Math.round(clamped * 100);
        g.setFont(HUD_FONT);
        g.setColor(hovered ? SELECTED : TEXT);
        g.drawString(VOLUME_LABELS[index], BTN_X, y + 10);
        g.setColor(CRAFT_DIM);
        g.fillRect(TRACK_X, y, TRACK_W, TRACK_H);
        g.setColor(index == 0 ? MP_FILL : SELECTED);
        g.fillRect(TRACK_X, y, fillW, TRACK_H);
        g.setColor(hovered ? SELECTED : BORDER);
        g.drawRect(TRACK_X, y, TRACK_W - 1, TRACK_H - 1);
        g.setColor(hovered ? SELECTED : TEXT);
        g.fillRect(TRACK_X + fillW - 4, y - 3, 8, TRACK_H + 6);
        g.setColor(TEXT);
        g.drawString(assets.numberText(pct), TRACK_X + TRACK_W + 10, y + 10);
        g.drawString("%", TRACK_X + TRACK_W + 34, y + 10);
    }

    /** Trả chỉ số nút Main Menu (0=Tiếp tục, 1=Thế giới mới, 2=Thoát, 3=Toàn màn hình) hoặc -1. */
    public static int menuButtonAt(int mx, int my) {
        return buttonAt(mx, my, MENU_Y, MENU_LABELS.length + 1);
    }

    /** Trả chỉ số nút Pause Menu (0=Tiếp tục, 1=Lưu game, 2=Về Menu) hoặc -1. */
    public static int pauseButtonAt(int mx, int my) {
        return buttonAt(mx, my, PAUSE_Y, PAUSE_LABELS.length);
    }

    /** Kiểm tra con trỏ có nằm trên nút bật/tắt toàn màn hình trong Pause Menu. */
    public static boolean isPauseFullscreenButton(int mx, int my) {
        return contains(mx, my, BTN_X, PAUSE_FS_Y, BTN_W, BTN_H);
    }

    private static int buttonAt(int mx, int my, int startY, int count) {
        if (mx < BTN_X || mx >= BTN_X + BTN_W || my < startY) {
            return -1;
        }
        int offset = my - startY;
        int index = offset / BTN_STEP;
        return index >= 0 && index < count && offset % BTN_STEP < BTN_H ? index : -1;
    }

    private static void drawMenuButton(Graphics2D g, int x, int y, String label, boolean enabled, boolean hovered) {
        g.setColor(!enabled ? CRAFT_DIM : (hovered ? CRAFT_HOVER : HUD));
        g.fillRect(x, y, BTN_W, BTN_H);
        g.setColor(hovered ? SELECTED : BORDER);
        g.drawRect(x, y, BTN_W - 1, BTN_H - 1);
        g.setFont(MENU_FONT);
        g.setColor(enabled ? (hovered ? SELECTED : TEXT) : TEXT_DIM);
        int textX = x + Math.max(16, (BTN_W - label.length() * 11) / 2);
        g.drawString(label, textX, y + 30);
    }

    /** Kiểm tra chuột có nằm trong bảng chế tạo ở vị trí hiện tại. */
    public static boolean isInCraftPanel(int mx, int my, boolean inventoryOpen) {
        return contains(mx, my, inventoryOpen ? CRAFT_BAG_X : CRAFT_X, CRAFT_Y, CRAFT_W, CRAFT_H);
    }

    /** Trả chỉ số công thức dưới con trỏ, có tính hàng cuộn và các khe giữa ô. */
    public static int craftRecipeAt(int mx, int my, boolean inventoryOpen, int craftScroll) {
        int x = mx - (inventoryOpen ? CRAFT_BAG_X : CRAFT_X) - 4;
        int y = my - CRAFT_Y - CRAFT_HEADER_H;
        if (!contains(x, y, 0, 0, CRAFT_COLS * CRAFT_COL_W, CRAFT_ROWS * CRAFT_ROW_H)
            || x % CRAFT_COL_W >= CRAFT_COL_W - 4 || y % CRAFT_ROW_H >= CRAFT_ROW_H - 2) {
            return -1;
        }
        int index = (craftScroll + y / CRAFT_ROW_H) * CRAFT_COLS + x / CRAFT_COL_W;
        return index >= 0 && index < Recipe.count() ? index : -1;
    }

    /** Trả hướng cuộn của nút tiêu đề dưới con trỏ (-1 lên, +1 xuống, 0 ở ngoài). */
    public static int craftScrollButtonAt(int mx, int my, boolean inventoryOpen) {
        int x = (inventoryOpen ? CRAFT_BAG_X : CRAFT_X) + CRAFT_BUTTONS_X;
        if (!contains(mx, my, x, CRAFT_Y + 3, 2 * CRAFT_BUTTON_W, 20)
            || (mx - x) % CRAFT_BUTTON_W >= CRAFT_BUTTON_W - 2) {
            return 0;
        }
        return mx < x + CRAFT_BUTTON_W ? -1 : 1;
    }

    /** Trả hàng cuộn cuối vẫn lấp đầy bảng bằng các hàng công thức. */
    public static int maxCraftScroll() {
        return Math.max(0, (Recipe.count() + CRAFT_COLS - 1) / CRAFT_COLS - CRAFT_ROWS);
    }

    /** Kiểm tra chuột có nằm trong khung thanh máu Boss. */
    public static boolean isInBossHealthBar(int mx, int my) {
        return contains(mx, my, BOSS_X, BOSS_Y, BOSS_W, BOSS_H);
    }

    /** Kiểm tra vùng túi đồ, Hotbar (khi đang mở túi/rương), giáp và rương đang mở. */
    public static boolean isInInventoryArea(int mx, int my, boolean inventoryOpen, int activeChestIndex) {
        if (!inventoryOpen && activeChestIndex < 0) {
            return false;
        }
        return contains(mx, my, BAG_X, HOTBAR_Y, BAG_W, SLOT_SIZE)
            || (inventoryOpen && (contains(mx, my, BAG_X, BAG_Y, BAG_W, BAG_H)
                || contains(mx, my, ARMOR_X, BAG_Y, SLOT_SIZE, BAG_H)
                || contains(mx, my, ACCESSORY_X, ACCESSORY_Y, SLOT_SIZE, BAG_H)))
            || (activeChestIndex >= 0 && contains(mx, my, BAG_X, CHEST_Y, CHEST_W, CHEST_H));
    }

    /** Trả chỉ số ô túi 0..35, tính cả Hotbar, hoặc -1 ở ngoài ô. */
    public static int bagSlotAt(int mx, int my) {
        if (my < BAG_Y) {
            return hotbarSlotAt(mx, my);
        }
        int slot = gridSlotAt(mx - BAG_X, my - BAG_Y, Inventory.HOTBAR_SIZE, 3);
        return slot < 0 ? -1 : Inventory.HOTBAR_SIZE + slot;
    }

    /** Trả chỉ số ô giáp 0..2 hoặc -1 ở ngoài ô. */
    public static int armorSlotAt(int mx, int my) {
        return gridSlotAt(mx - ARMOR_X, my - BAG_Y, 1, Inventory.ARMOR_SIZE);
    }

    public static int accessorySlotAt(int mx, int my) {
        return gridSlotAt(mx - ACCESSORY_X, my - ACCESSORY_Y, 1, Inventory.ACCESSORY_SIZE);
    }

    /** Trả chỉ số ô rương 0..8 hoặc -1 ở ngoài ô. */
    public static int chestSlotAt(int mx, int my) {
        return gridSlotAt(mx - BAG_X - 10, my - CHEST_Y - CHEST_HEADER_H, ChestStorage.SLOT_COUNT, 1);
    }

    /** Trả chỉ số ô Hotbar 0..8 hoặc -1 ở ngoài ô. */
    public static int hotbarSlotAt(int mx, int my) {
        return gridSlotAt(mx - BAG_X, my - HOTBAR_Y, Inventory.HOTBAR_SIZE, 1);
    }

    /** Tìm ô trong lưới mà không tính các khe trống giữa ô. */
    private static int gridSlotAt(int x, int y, int columns, int rows) {
        if (!contains(x, y, 0, 0, columns * SLOT_STEP, rows * SLOT_STEP)
            || x % SLOT_STEP >= SLOT_SIZE || y % SLOT_STEP >= SLOT_SIZE) {
            return -1;
        }
        return y / SLOT_STEP * columns + x / SLOT_STEP;
    }

    /** Kiểm tra điểm trong khung, không tính cạnh phải và cạnh dưới. */
    private static boolean contains(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    /** Pha bầu trời ngày sang đêm theo skyNightStep rồi lặp ngang dải núi parallax. */
    private void drawBackground(Graphics2D g, World world, int camX) {
        g.drawImage(assets.daySky(), 0, 0, width, height, null);
        int skyStep = world.time().skyNightStep();
        if (skyStep > 0) {
            Composite original = g.getComposite();
            g.setComposite(assets.fadeComposite(skyStep));
            g.drawImage(assets.sky(), 0, 0, width, height, null);
            g.setComposite(original);
        }
        BufferedImage mountains = assets.mountains();
        int period = mountains.getWidth();
        int start = -Math.floorMod((int) (camX * PARALLAX), period);
        for (int x = start; x < width; x += period) {
            g.drawImage(mountains, x, height - mountains.getHeight(), null);
        }
    }

    /** Duyệt ô giao vùng nhìn: vẽ tường nền cho ô không che kín và vẽ đa hình mọi khối khác AirBlock. */
    private void drawTiles(Graphics2D g, World world, int camX, int camY) {
        int size = World.TILE_SIZE;
        int endX = Math.min(World.WIDTH - 1, (camX + width - 1) / size);
        int endY = Math.min(World.HEIGHT - 1, (camY + height - 1) / size);
        for (int y = camY / size; y <= endY; y++) {
            for (int x = camX / size; x <= endX; x++) {
                int sx = x * size - camX;
                int sy = y * size - camY;
                byte blockId = world.getBlockId(x, y);
                Block block = Block.getById(blockId);
                if (!block.isFullOpaque()) {
                    Wall wall = Wall.getById(world.getWallId(x, y));
                    if (wall.isVisible()) {
                        wall.render(g, assets, sx, sy);
                    }
                }
                if (blockId != AirBlock.ID) {
                    block.render(g, assets, block.renderVariant(world, x, y), sx, sy);
                }
            }
        }
    }

    /** Phủ bóng tối theo mức sáng LightMap (0..15) trên từng ô giao camera (Zero-GC). */
    private void drawLighting(Graphics2D g, World world, int camX, int camY) {
        int size = World.TILE_SIZE;
        int endX = Math.min(World.WIDTH - 1, (camX + width - 1) / size);
        int endY = Math.min(World.HEIGHT - 1, (camY + height - 1) / size);
        for (int y = camY / size; y <= endY; y++) {
            int sy = y * size - camY;
            for (int x = camX / size; x <= endX; x++) {
                int level = world.lightLevel(x, y);
                if (level < LightMap.MAX_LIGHT) {
                    g.drawImage(assets.lightTile(level), x * size - camX, sy, null);
                }
            }
        }
    }

    /** Vẽ các cụm vật phẩm đang rơi trên bản đồ. */
    private void drawDrops(Graphics2D g, World world, int camX, int camY) {
        int count = world.dropCapacity();
        for (int i = 0; i < count; i++) {
            DroppedItem drop = world.dropAt(i);
            if (!drop.isActive()) {
                continue;
            }
            Item item = Item.getById(drop.itemId());
            if (item != null) {
                g.drawImage(item.icon(assets), Math.round(drop.x()) - camX, Math.round(drop.y()) - camY,
                    DroppedItem.SIZE, DroppedItem.SIZE, null);
            }
        }
    }

    /** Vẽ sinh vật đang sống với lật hướng, nhấp nháy trúng đòn và thanh máu khi bị thương. */
    private void drawMobs(Graphics2D g, World world, int camX, int camY) {
        int count = world.mobCapacity();
        for (int i = 0; i < count; i++) {
            Mob mob = world.mobAt(i);
            if (!mob.isActive()) {
                continue;
            }
            BufferedImage sprite = assets.mobSprite(mob.mobTypeId(), mob.animFrame());
            int sw = sprite.getWidth();
            int sh = sprite.getHeight();
            int drawX = Math.round(mob.centerX()) - camX - sw / 2;
            int drawY = Math.round(mob.bottom()) - camY - sh;
            if (mob.hurtTicks() == 0 || (mob.hurtTicks() & 3) < 2) {
                if (mob.facingRight()) {
                    g.drawImage(sprite, drawX, drawY, null);
                } else {
                    g.drawImage(sprite, drawX + sw, drawY, -sw, sh, null);
                }
            }
            if (mob.hp() < mob.maxHp()) {
                int barW = 26;
                int barX = Math.round(mob.centerX()) - camX - barW / 2;
                int barY = drawY - 7;
                g.setColor(HP_BG);
                g.fillRect(barX, barY, barW, 4);
                g.setColor(HP_FILL);
                g.fillRect(barX, barY, barW * mob.hp() / mob.maxHp(), 4);
            }
        }
    }

    private void drawActiveBoss(Graphics2D g, BossMob boss, int camX, int camY) {
        if ((boss.hurtTicks() & 3) >= 2) return;
        if (boss instanceof EyeOfCthulhuBoss eye) {
            BufferedImage sprite = assets.bossSprite(eye.bossFrame());
            g.drawImage(sprite, Math.round(eye.centerX()) - camX - sprite.getWidth() / 2,
                Math.round(eye.centerY()) - camY - sprite.getHeight() / 2, null);
        } else if (boss instanceof DeerclopsBoss deer) {
            BufferedImage sprite = assets.deerclopsSprite(deer.bossFrame());
            int w = sprite.getWidth(), h = sprite.getHeight();
            int x = Math.round(deer.centerX()) - camX - w / 2;
            int y = Math.round(deer.bottom()) - camY - h;
            if (deer.facingRight()) g.drawImage(sprite, x, y, null);
            else g.drawImage(sprite, x + w, y, -w, h, null);
        } else if (boss instanceof DesertScourgeBoss scourge) {
            int last = scourge.segmentCount() - 1;
            for (int i = last; i >= 0; i--) {
                int angle = scourge.segmentAngle(i);
                BufferedImage sprite;
                if (i == last) sprite = assets.scourgeTail(angle);
                else if (i == 0) sprite = assets.scourgeHead(angle);
                else sprite = assets.scourgeBody(scourge.segmentVariant(i), angle);
                g.drawImage(sprite, Math.round(scourge.segmentX(i)) - camX - sprite.getWidth() / 2,
                    Math.round(scourge.segmentY(i)) - camY - sprite.getHeight() / 2, null);
            }
        }
    }

    /** Vẽ đạn quanh tâm hitbox, tra sẵn góc mũi tên theo vận tốc. */
    private void drawProjectiles(Graphics2D g, ProjectilePool pool, int camX, int camY) {
        for (int i = 0; i < pool.capacity(); i++) {
            Projectile projectile = pool.at(i);
            if (!projectile.isActive()) {
                continue;
            }
            BufferedImage sprite;
            if (projectile.type() == Projectile.TYPE_WOODEN_ARROW) {
                int angle = (int) Math.round(Math.atan2(projectile.vy(), projectile.vx()) * 16 / (2 * Math.PI)) & 15;
                sprite = assets.arrowSprite(angle);
            } else {
                sprite = assets.projectileSprite(projectile.type());
            }
            g.drawImage(sprite, Math.round(projectile.x() + projectile.width() / 2f) - camX - sprite.getWidth() / 2,
                Math.round(projectile.y() + projectile.height() / 2f) - camY - sprite.getHeight() / 2, null);
        }
    }

    /** Vẽ sprite người chơi căn theo đáy hitbox và nhấp nháy nhẹ khi miễn thương. */
    private void drawHook(Graphics2D g, Player player, int camX, int camY) {
        float x = player.centerX(), y = player.centerY();
        float dx = player.hookX() - x, dy = player.hookY() - y;
        float distance = (float) Math.hypot(dx, dy);
        BufferedImage chain = assets.hookChain();
        for (float step = 14f; step < distance; step += 14f) {
            float progress = step / distance;
            g.drawImage(chain, (int) (x + dx * progress) - camX - chain.getWidth() / 2,
                (int) (y + dy * progress) - camY - chain.getHeight() / 2, null);
        }
        BufferedImage hook = assets.hookSprite(player.hookAngleIndex());
        g.drawImage(hook, (int) player.hookX() - camX - hook.getWidth() / 2,
            (int) player.hookY() - camY - hook.getHeight() / 2, null);
    }

    private void drawPlayer(Graphics2D g, Player player, int camX, int camY) {
        if (player.hurtTicks() > 0 && (player.hurtTicks() & 3) >= 2) {
            return;
        }
        int drawX = Math.round(player.centerX()) - camX - AssetManager.PLAYER_WIDTH / 2;
        int drawY = Math.round(player.bottom()) - camY - AssetManager.PLAYER_HEIGHT;
        BufferedImage image = assets.player(player.frame(), player.swingFrame());
        if (player.facingRight()) {
            g.drawImage(image, drawX, drawY, null);
        } else {
            g.drawImage(image, drawX + AssetManager.PLAYER_WIDTH, drawY,
                -AssetManager.PLAYER_WIDTH, AssetManager.PLAYER_HEIGHT, null);
        }
    }

    /** Vẽ Hotbar, máu, Mana, phòng thủ và pha thời gian. */
    private void drawHud(Graphics2D g, World world, Player player) {
        int selected = player.selectedSlot();
        for (int i = 0; i < Player.HOTBAR_SIZE; i++) {
            int x = BAG_X + i * SLOT_STEP;
            drawSlot(g, x, HOTBAR_Y, player.hotbarItemId(i), player.hotbarCount(i), i == selected);
            if (i == selected) {
                g.setColor(SELECTED);
                g.drawRect(x + 1, HOTBAR_Y + 1, SLOT_SIZE - 3, SLOT_SIZE - 3);
            }
            g.setFont(HUD_FONT);
            g.setColor(TEXT);
            g.drawString(LABELS[i], x + 4, 25);
        }
        drawBar(g, 14, 66, 160, 16, player.hp(), player.maxHp(), HP_FILL);
        drawBar(g, 184, 66, 140, 16, player.mana(), player.maxMana(), MP_FILL);
        g.drawImage(assets.heartIcon(), 16, 66, 16, 16, null);
        g.drawImage(assets.manaIcon(), 186, 66, 16, 16, null);
        g.setFont(HUD_FONT);
        g.setColor(TEXT);
        g.drawString(HP_LABEL, 36, 78);
        g.drawString(assets.numberText(player.hp()), 58, 78);
        g.drawString(assets.numberText(player.mana()), 206, 78);
        g.drawString("DEF", 334, 78);
        g.drawString(assets.numberText(player.defense()), 362, 78);
        g.drawString(world.time().phase().label(), 394, 78);
        g.drawString(World.biomeLabel(world.biomeAtPlayer(player)), 442, 78);
        g.drawString(UI_HINT, 520, 78);
    }

    /** Vẽ nền, phần đầy và viền của một thanh chỉ số. */
    private void drawBar(Graphics2D g, int x, int y, int w, int h, int value, int max, Color fill) {
        g.setColor(HP_BG);
        g.fillRect(x, y, w, h);
        g.setColor(fill);
        g.fillRect(x, y, w * value / max, h);
        g.setColor(BORDER);
        g.drawRect(x, y, w - 1, h - 1);
    }

    /** Vẽ tên và số máu chính xác trên thanh Boss. */
    private void drawBossHealthBar(Graphics2D g, BossMob boss) {
        drawBar(g, BOSS_X, BOSS_Y, BOSS_W, BOSS_H, boss.hp(), boss.maxHp(),
            boss.isPhase2() ? BOSS_PHASE_TWO : BOSS_PHASE_ONE);
        g.setFont(HUD_FONT);
        g.setColor(TEXT);
        g.drawString(boss.bossName(), 516, 680);
        g.drawString(assets.numberText(boss.hp()), 643, 680);
        g.drawString("/", 677, 680);
        g.drawString(assets.numberText(boss.maxHp()), 690, 680);
    }

    /** Vẽ túi phụ, giáp và phụ kiện. */
    private void drawInventoryAndArmor(Graphics2D g, Inventory inventory, int mouseX, int mouseY) {
        int hovered = bagSlotAt(mouseX, mouseY);
        for (int i = Inventory.HOTBAR_SIZE; i < Inventory.BAG_SIZE; i++) {
            int x = BAG_X + i % Inventory.HOTBAR_SIZE * SLOT_STEP;
            int y = BAG_Y + (i / Inventory.HOTBAR_SIZE - 1) * SLOT_STEP;
            drawSlot(g, x, y, inventory.bag().itemId(i), inventory.bag().count(i), i == hovered);
        }
        int armorHovered = armorSlotAt(mouseX, mouseY);
        for (int i = 0; i < Inventory.ARMOR_SIZE; i++) {
            int y = BAG_Y + i * SLOT_STEP;
            byte id = inventory.armorItemId(i);
            drawSlot(g, ARMOR_X, y, id, 1, i == armorHovered);
            if (id == Lootable.ITEM_NONE) {
                g.setFont(HUD_FONT);
                g.setColor(TEXT);
                g.drawString(ARMOR_LABELS[i], ARMOR_X + 8, y + 26);
            }
        }
        int accessoryHovered = accessorySlotAt(mouseX, mouseY);
        for (int i = 0; i < Inventory.ACCESSORY_SIZE; i++) {
            int y = ACCESSORY_Y + i * SLOT_STEP;
            byte id = inventory.accessoryItemId(i);
            drawSlot(g, ACCESSORY_X, y, id, 1, i == accessoryHovered);
            if (id == Lootable.ITEM_NONE) {
                g.setFont(HUD_FONT);
                g.setColor(TEXT);
                g.drawString(ACCESSORY_LABELS[i], ACCESSORY_X + 8, y + 26);
            }
        }
    }

    /** Vẽ cửa sổ công thức 2 cột và hai nút cuộn trên tiêu đề. */
    private void drawCraftingPanel(Graphics2D g, World world, Player player, boolean inventoryOpen,
            int scroll, int mouseX, int mouseY) {
        int x = inventoryOpen ? CRAFT_BAG_X : CRAFT_X;
        g.setColor(HUD);
        g.fillRect(x, CRAFT_Y, CRAFT_W, CRAFT_H);
        g.setColor(BORDER);
        g.drawRect(x, CRAFT_Y, CRAFT_W - 1, CRAFT_H - 1);
        g.drawImage(assets.craftIcon(), x + 6, CRAFT_Y + 3, 20, 20, null);
        g.setFont(HUD_FONT);
        g.setColor(TEXT);
        g.drawString(CRAFT_TITLE, x + 32, CRAFT_Y + 19);

        int buttonHover = craftScrollButtonAt(mouseX, mouseY, inventoryOpen);
        for (int i = 0; i < 2; i++) {
            int buttonX = x + CRAFT_BUTTONS_X + i * CRAFT_BUTTON_W;
            boolean enabled = i == 0 ? scroll > 0 : scroll < maxCraftScroll();
            g.setColor(!enabled ? CRAFT_DIM : buttonHover == 2 * i - 1 ? CRAFT_HOVER : CRAFT_ROW);
            g.fillRect(buttonX, CRAFT_Y + 3, CRAFT_BUTTON_W - 2, 20);
            g.setColor(enabled ? TEXT : BORDER);
            g.drawString(i == 0 ? "▲" : "▼", buttonX + 8, CRAFT_Y + 17);
        }

        int hovered = craftRecipeAt(mouseX, mouseY, inventoryOpen, scroll);
        int first = scroll * CRAFT_COLS;
        int limit = Math.min(Recipe.count(), first + CRAFT_ROWS * CRAFT_COLS);
        Composite original = g.getComposite();
        for (int i = first; i < limit; i++) {
            Recipe recipe = Recipe.get(i);
            boolean craftable = recipe.canCraft(world, player);
            int col = (i - first) % CRAFT_COLS;
            int row = (i - first) / CRAFT_COLS;
            int cellX = x + 4 + col * CRAFT_COL_W;
            int rowY = CRAFT_Y + CRAFT_HEADER_H + row * CRAFT_ROW_H;
            g.setColor(!craftable ? CRAFT_DIM : i == hovered ? CRAFT_HOVER : CRAFT_ROW);
            g.fillRect(cellX, rowY, CRAFT_COL_W - 4, CRAFT_ROW_H - 2);
            g.setColor(craftable && i == hovered ? SELECTED : BORDER);
            g.drawRect(cellX, rowY, CRAFT_COL_W - 5, CRAFT_ROW_H - 3);
            if (!craftable) {
                g.setComposite(assets.fadeComposite(6));
            }
            Item result = Item.getById(recipe.resultId());
            if (result != null) {
                g.drawImage(result.icon(assets), cellX + 6, rowY + 4, AssetManager.ICON_SIZE, AssetManager.ICON_SIZE, null);
            }
            g.setFont(COUNT_FONT);
            g.setColor(TEXT);
            if (recipe.resultCount() > 1) {
                g.drawString(assets.numberText(recipe.resultCount()), cellX + 22, rowY + 29);
            }
            g.drawString(CRAFT_ARROW, cellX + 42, rowY + 21);

            int ingCount = recipe.ingredientCount();
            for (int k = 0; k < ingCount; k++) {
                int ix = cellX + 64 + k * 64;
                Item ing = Item.getById(recipe.ingredientId(k));
                if (ing != null) {
                    g.drawImage(ing.icon(assets), ix, rowY + 6, 20, 20, null);
                }
                g.drawString(assets.numberText(recipe.ingredientAmount(k)), ix + 24, rowY + 21);
            }
            byte stationId = recipe.requiredStationId();
            if (stationId != AirBlock.ID) {
                Block station = Block.getById(stationId);
                g.drawImage(station.icon(assets), cellX + CRAFT_COL_W - 30, rowY + 6, 20, 20, null);
            }
            if (!craftable) {
                g.setComposite(original);
            }
        }
    }

    /** Vẽ bảng rương 9 ô ngang bên dưới túi đồ. */
    private void drawChestPanel(Graphics2D g, ChestStorage chest, int mouseX, int mouseY) {
        g.setColor(HUD);
        g.fillRect(BAG_X, CHEST_Y, CHEST_W, CHEST_H);
        g.setColor(BORDER);
        g.drawRect(BAG_X, CHEST_Y, CHEST_W - 1, CHEST_H - 1);
        g.setFont(HUD_FONT);
        g.setColor(TEXT);
        g.drawString(CHEST_TITLE, BAG_X + 10, CHEST_Y + 17);

        int hovered = chestSlotAt(mouseX, mouseY);
        int slotY = CHEST_Y + CHEST_HEADER_H;
        for (int i = 0; i < ChestStorage.SLOT_COUNT; i++) {
            drawSlot(g, BAG_X + 10 + i * SLOT_STEP, slotY, chest.itemId(i), chest.count(i), i == hovered);
        }
    }

    /** Vẽ nền, viền và stack của một ô vật phẩm. */
    private void drawSlot(Graphics2D g, int x, int y, byte id, int count, boolean highlighted) {
        g.setColor(highlighted ? CRAFT_HOVER : CRAFT_ROW);
        g.fillRect(x, y, SLOT_SIZE, SLOT_SIZE);
        g.setColor(highlighted ? SELECTED : BORDER);
        g.drawRect(x, y, SLOT_SIZE - 1, SLOT_SIZE - 1);
        drawStack(g, x + 10, y + 10, id, count > 1 ? count : 0);
    }

    /** Vẽ vật phẩm đang cầm trên cùng, căn giữa con trỏ. */
    private void drawCursorItem(Graphics2D g, Inventory inventory, int mouseX, int mouseY) {
        drawStack(g, mouseX - 12, mouseY - 12, inventory.cursorItemId(), inventory.cursorCount());
    }

    /** Vẽ biểu tượng và số lượng từ dữ liệu dùng chung đã tạo trước. */
    private void drawStack(Graphics2D g, int x, int y, byte id, int count) {
        Item item = Item.getById(id);
        if (item != null) {
            g.drawImage(item.icon(assets), x, y, null);
        }
        if (count > 0) {
            g.setFont(COUNT_FONT);
            g.setColor(TEXT);
            g.drawString(assets.numberText(count), x + 10, y + 30);
        }
    }
}
