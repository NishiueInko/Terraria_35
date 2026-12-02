package client;

import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import world.ChestStorage;
import world.LightMap;
import world.Lootable;
import world.World;
import world.block.AirBlock;
import world.block.Block;
import world.crafting.Recipe;
import world.entity.DroppedItem;
import world.entity.Mob;
import world.entity.Player;
import world.item.Item;
import world.wall.Wall;

/** Vẽ bầu trời ngày/đêm, núi, tường nền, địa hình, vật phẩm rơi, Mob, người chơi, HUD 9 ô và bảng chế tạo. */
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
    private static final Color CRAFT_ROW = new Color(0x203548);
    private static final Color CRAFT_HOVER = new Color(0x2d4b63);
    private static final Color CRAFT_DIM = new Color(0x13202c);
    private static final Font HUD_FONT = new Font(Font.MONOSPACED, Font.BOLD, 12);
    private static final Font COUNT_FONT = new Font(Font.MONOSPACED, Font.BOLD, 11);
    /** Nhãn cố định cho 9 ô hotbar, thanh máu và bảng chế tạo (Zero-GC). */
    private static final String[] LABELS = {"1", "2", "3", "4", "5", "6", "7", "8", "9"};
    private static final String HP_LABEL = "HP";
    private static final String CRAFT_HINT = "[C] Chế tạo";
    private static final String CRAFT_TITLE = "Chế tạo [C]";
    private static final String CHEST_TITLE = "Rương [ESC]";
    private static final String CRAFT_ARROW = "<-";
    /** Kích thước cố định của bảng chế tạo 2 cột và bảng rương 9 ô bên dưới thanh máu. */
    private static final int CRAFT_X = 14, CRAFT_Y = 92, CRAFT_COLS = 2, CRAFT_COL_W = 268;
    private static final int CRAFT_W = CRAFT_COLS * CRAFT_COL_W + 8, CRAFT_HEADER_H = 28, CRAFT_ROW_H = 34;
    private static final int CHEST_X = 14, CHEST_Y = 92, CHEST_HEADER_H = 24, CHEST_W = 464, CHEST_H = 78;

    private final AssetManager assets;
    private final int width, height;

    /** Nhận ảnh đã tạo trước và kích thước vùng vẽ cố định. */
    public WorldRenderer(AssetManager assets, int width, int height) {
        this.assets = assets;
        this.width = width;
        this.height = height;
    }

    /** Vẽ toàn bộ khung hình theo thứ tự lớp từ nền, địa hình, ánh sáng ô tới HUD, Crafting và Rương (Zero-GC). */
    public void render(Graphics2D g, World world, Player player, Camera camera,
            int targetX, int targetY, boolean showTarget, boolean craftOpen, int activeChestIndex,
            int mouseX, int mouseY) {
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        int camX = (int) camera.x();
        int camY = (int) camera.y();
        drawBackground(g, world, camX);
        drawTiles(g, world, camX, camY);
        drawDrops(g, world, camX, camY);
        drawMobs(g, world, camX, camY);
        drawPlayer(g, player, camX, camY);
        if (showTarget && world.contains(targetX, targetY)) {
            g.drawImage(assets.target(), targetX * World.TILE_SIZE - camX, targetY * World.TILE_SIZE - camY, null);
        }
        drawLighting(g, world, camX, camY);
        drawHud(g, world, player);
        if (craftOpen) {
            drawCraftingPanel(g, world, player, mouseX, mouseY);
        } else if (activeChestIndex >= 0 && activeChestIndex < World.CHEST_POOL_SIZE
            && world.chestAt(activeChestIndex).isActive()) {
            drawChestPanel(g, world.chestAt(activeChestIndex), mouseX, mouseY);
        }
    }

    /** Kiểm tra tọa độ chuột có nằm trong vùng bảng chế tạo 2 cột hay không. */
    public static boolean isInCraftPanel(int mouseX, int mouseY) {
        int rows = (Recipe.count() + CRAFT_COLS - 1) / CRAFT_COLS;
        int panelH = CRAFT_HEADER_H + rows * CRAFT_ROW_H + 6;
        return mouseX >= CRAFT_X && mouseX < CRAFT_X + CRAFT_W
            && mouseY >= CRAFT_Y && mouseY < CRAFT_Y + panelH;
    }

    /** Trả chỉ số công thức dưới con trỏ chuột trên bảng chế tạo 2 cột, hoặc -1 nếu không trúng. */
    public static int craftRecipeAt(int mouseX, int mouseY) {
        int listLeft = CRAFT_X + 4;
        int listTop = CRAFT_Y + CRAFT_HEADER_H;
        if (mouseX < listLeft || mouseX >= listLeft + CRAFT_COLS * CRAFT_COL_W || mouseY < listTop) {
            return -1;
        }
        int col = (mouseX - listLeft) / CRAFT_COL_W;
        int row = (mouseY - listTop) / CRAFT_ROW_H;
        int index = row * CRAFT_COLS + col;
        return index >= 0 && index < Recipe.count() ? index : -1;
    }

    /** Kiểm tra tọa độ chuột có nằm trong vùng bảng Rương 9 ô hay không. */
    public static boolean isInChestPanel(int mouseX, int mouseY) {
        return mouseX >= CHEST_X && mouseX < CHEST_X + CHEST_W
            && mouseY >= CHEST_Y && mouseY < CHEST_Y + CHEST_H;
    }

    /** Trả chỉ số ô rương (0..8) dưới con trỏ chuột hoặc -1 nếu không trỏ vào ô nào. */
    public static int chestSlotAt(int mouseX, int mouseY) {
        int slotY = CHEST_Y + CHEST_HEADER_H + 4;
        if (mouseY < slotY || mouseY >= slotY + 44) {
            return -1;
        }
        int relX = mouseX - (CHEST_X + 10);
        if (relX < 0 || relX % 50 >= 44) {
            return -1;
        }
        int slot = relX / 50;
        return slot >= 0 && slot < ChestStorage.SLOT_COUNT ? slot : -1;
    }

    /** Trả chỉ số ô hotbar (0..8) dưới con trỏ chuột hoặc -1 nếu không trỏ vào ô nào. */
    public static int hotbarSlotAt(int mouseX, int mouseY) {
        if (mouseY < 14 || mouseY >= 58) {
            return -1;
        }
        int relX = mouseX - 14;
        if (relX < 0 || relX % 50 >= 44) {
            return -1;
        }
        int slot = relX / 50;
        return slot >= 0 && slot < Player.HOTBAR_SIZE ? slot : -1;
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
                    g.setColor(assets.lightShade(level));
                    g.fillRect(x * size - camX, sy, size, size);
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

    /** Vẽ sprite người chơi căn theo đáy hitbox và nhấp nháy nhẹ khi miễn thương. */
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

    /** Vẽ 9 ô hotbar có icon, số lượng, thanh máu và nhãn pha Ngày/Đêm (Zero-GC). */
    private void drawHud(Graphics2D g, World world, Player player) {
        int selected = player.selectedSlot();
        for (int i = 0; i < Player.HOTBAR_SIZE; i++) {
            int x = 14 + i * 50;
            g.setColor(HUD);
            g.fillRect(x, 14, 44, 44);
            g.setColor(i == selected ? SELECTED : BORDER);
            g.drawRect(x, 14, 43, 43);
            if (i == selected) {
                g.drawRect(x + 1, 15, 41, 41);
            }
            byte itemId = player.hotbarItemId(i);
            if (itemId != Lootable.ITEM_NONE) {
                Item item = Item.getById(itemId);
                if (item != null) {
                    g.drawImage(item.icon(assets), x + 10, 24, AssetManager.ICON_SIZE, AssetManager.ICON_SIZE, null);
                }
            }
            g.setFont(HUD_FONT);
            g.setColor(TEXT);
            g.drawString(LABELS[i], x + 4, 25);
            int count = player.hotbarCount(i);
            if (count > 1) {
                g.setFont(COUNT_FONT);
                g.drawString(assets.numberText(count), x + 20, 54);
            }
        }
        // Thanh máu và nhãn pha thời gian ngay dưới dải hotbar
        int barW = 160;
        g.setColor(HP_BG);
        g.fillRect(14, 66, barW, 16);
        g.setColor(HP_FILL);
        g.fillRect(14, 66, barW * player.hp() / player.maxHp(), 16);
        g.setColor(BORDER);
        g.drawRect(14, 66, barW - 1, 15);
        g.setFont(HUD_FONT);
        g.setColor(TEXT);
        g.drawString(HP_LABEL, 20, 78);
        g.drawString(assets.numberText(player.hp()), 44, 78);
        g.drawString(world.time().phase().label(), 186, 78);
        g.drawString(CRAFT_HINT, 240, 78);
    }

    /** Vẽ bảng công thức chế tạo 2 cột bên dưới thanh máu (Zero-GC). */
    private void drawCraftingPanel(Graphics2D g, World world, Player player, int mouseX, int mouseY) {
        int total = Recipe.count();
        int rows = (total + CRAFT_COLS - 1) / CRAFT_COLS;
        int panelH = CRAFT_HEADER_H + rows * CRAFT_ROW_H + 6;
        g.setColor(HUD);
        g.fillRect(CRAFT_X, CRAFT_Y, CRAFT_W, panelH);
        g.setColor(BORDER);
        g.drawRect(CRAFT_X, CRAFT_Y, CRAFT_W - 1, panelH - 1);
        g.drawImage(assets.craftIcon(), CRAFT_X + 6, CRAFT_Y + 4, 20, 20, null);
        g.setFont(HUD_FONT);
        g.setColor(TEXT);
        g.drawString(CRAFT_TITLE, CRAFT_X + 32, CRAFT_Y + 19);

        int hovered = craftRecipeAt(mouseX, mouseY);
        Composite original = g.getComposite();
        for (int i = 0; i < total; i++) {
            Recipe recipe = Recipe.get(i);
            boolean craftable = recipe.canCraft(world, player);
            int col = i % CRAFT_COLS;
            int row = i / CRAFT_COLS;
            int cellX = CRAFT_X + 4 + col * CRAFT_COL_W;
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

    /** Vẽ bảng Rương 9 ô ngang bên dưới thanh máu để chuyển đồ 1 click (Zero-GC). */
    private void drawChestPanel(Graphics2D g, ChestStorage chest, int mouseX, int mouseY) {
        g.setColor(HUD);
        g.fillRect(CHEST_X, CHEST_Y, CHEST_W, CHEST_H);
        g.setColor(BORDER);
        g.drawRect(CHEST_X, CHEST_Y, CHEST_W - 1, CHEST_H - 1);
        g.setFont(HUD_FONT);
        g.setColor(TEXT);
        g.drawString(CHEST_TITLE, CHEST_X + 10, CHEST_Y + 17);

        int hovered = chestSlotAt(mouseX, mouseY);
        int slotY = CHEST_Y + CHEST_HEADER_H + 4;
        for (int i = 0; i < ChestStorage.SLOT_COUNT; i++) {
            int sx = CHEST_X + 10 + i * 50;
            g.setColor(i == hovered ? CRAFT_HOVER : CRAFT_ROW);
            g.fillRect(sx, slotY, 44, 44);
            g.setColor(i == hovered ? SELECTED : BORDER);
            g.drawRect(sx, slotY, 43, 43);
            byte itemId = chest.itemId(i);
            if (itemId != Lootable.ITEM_NONE) {
                Item item = Item.getById(itemId);
                if (item != null) {
                    g.drawImage(item.icon(assets), sx + 10, slotY + 10, AssetManager.ICON_SIZE, AssetManager.ICON_SIZE, null);
                }
                int count = chest.count(i);
                if (count > 1) {
                    g.setFont(COUNT_FONT);
                    g.setColor(TEXT);
                    g.drawString(assets.numberText(count), sx + 20, slotY + 40);
                }
            }
        }
    }
}
