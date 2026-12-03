package core;

import client.AssetManager;
import client.AudioManager;
import client.AudioManager.MusicTrack;
import client.Camera;
import client.InputHandler;
import client.Minimap;
import client.VisualEffects;
import client.WorldRenderer;
import java.awt.Canvas;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.EventQueue;
import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.image.BufferStrategy;
import java.lang.reflect.InvocationTargetException;
import java.util.concurrent.locks.LockSupport;
import javax.swing.JFrame;
import javax.swing.Timer;
import world.ChestStorage;
import world.Inventory;
import world.ItemContainer;
import world.SaveManager;
import world.World;
import world.entity.Player;
import world.item.Accessory.GrapplingHookItem;
import world.item.Item;
import world.item.PlaceableItem;
import world.item.ToolItem;
import world.item.WeaponItem;
import world.crafting.Recipe;
import world.wall.Wall;

/** Canvas chủ động vẽ với ba bộ đệm và cập nhật vật lý, thế giới, vật phẩm ở 60 UPS. */
public final class GameEngine extends Canvas {
    /** Mã tuần tự hóa do Canvas kế thừa hợp đồng Serializable. */
    /** Kích thước vùng vẽ và tốc độ mục tiêu. */
    private static final int WIDTH = 1280, HEIGHT = 720, RATE = 60;
    /** Ngân sách thời gian và ngưỡng ngủ theo đơn vị nano giây. */
    private static final long SECOND = 1_000_000_000L, STEP = SECOND / RATE, COARSE_WAIT = 2_000_000L;
    /** Giới hạn số bước chạy bù khi JVM hoặc cửa sổ tạm dừng. */
    private static final int MAX_CATCH_UP = 5;
    /** Tầm tương tác khối và tường tính từ tâm hitbox đến tâm ô. */
    private static final float REACH = 5.5f * World.TILE_SIZE;
    /** Tiêu đề tĩnh trước lần lấy mẫu thống kê đầu tiên. */
    static final String TITLE = "Terraria 35";
    /** Mã khe giáp và rương nối tiếp các ô túi để nhận diện nguồn kéo. */
    private static final int ARMOR_START = Inventory.BAG_SIZE, CHEST_START = ARMOR_START + Inventory.ARMOR_SIZE;

    private static final int ACCESSORY_START = CHEST_START + ChestStorage.SLOT_COUNT;

    /** Trạng thái vòng đời của cửa sổ game: Menu chính, Đang chơi hoặc Tạm dừng. */
    private enum GameState { MENU, PLAYING, PAUSED }

    // Trạng thái phiên chạy chỉ tồn tại trong bộ nhớ, không đi theo Canvas khi tuần tự hóa.
    private final transient World world = new World();
    private final transient Player player = new Player(world);
    private final transient Camera camera = new Camera(WIDTH, HEIGHT);
    private final transient InputHandler input = new InputHandler();
    private final transient WorldRenderer renderer = new WorldRenderer(new AssetManager(), WIDTH, HEIGHT);
    private final transient Minimap minimap = new Minimap();
    private final transient VisualEffects effects = new VisualEffects();
    private final transient AudioManager audio;
    private final int maxCraftScroll = WorldRenderer.maxCraftScroll();
    private GameState state;
    private int targetX = -1, targetY = -1;
    private boolean showTarget, inventoryOpen, craftOpen, mapOpen, leftStartedInUi, hasSave;
    private int craftScroll, activeChestIndex = -1, dragSlot = -1, activeSlider = -1, saveNoticeTicks;
    private float musicVolume = 1f, sfxVolume = 1f;
    private int lastMouseX = -1, lastMouseY = -1;
    private boolean fullscreen, appliedFullscreen;
    private transient Rectangle windowedBounds;
    private volatile boolean running = true;
    private volatile long frameStats = -1;

    /** Khởi tạo trực tiếp ở trạng thái PLAYING (dùng cho kiểm thử không mở cửa sổ). */
    public GameEngine() {
        this(null, GameState.PLAYING);
    }

    /** Khởi tạo với AudioManager và bắt đầu tại màn hình Main Menu. */
    public GameEngine(AudioManager audio) {
        this(audio, GameState.MENU);
    }

    private GameEngine(AudioManager audio, GameState initialState) {
        this.audio = audio;
        registerEffects();
        this.state = initialState;
        this.hasSave = SaveManager.hasSave();
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setIgnoreRepaint(true);
        setFocusable(true);
        addKeyListener(input);
        addMouseListener(input);
        addMouseMotionListener(input);
        addMouseWheelListener(input);
        addFocusListener(input);
        camera.reset(player, world);
        minimap.rebuild(world);
        // Khởi tạo bảng Flyweight trước khi vòng lặp tra vật phẩm và tường.
        Item.getById(player.selectedItemId());
        Wall.getById(world.getWallId(0, 0));
    }

    private void registerEffects() {
        world.setEventListener(new World.EventListener() {
            @Override
            public void onBlockHit(int tx, int ty, byte blockId, boolean broken) {
                effects.spawnBlockParticles(tx, ty, blockId, broken ? 7 : 3);
            }

            @Override
            public void onEntityDamaged(float x, float y, int amount, boolean isPlayer, boolean isBoss) {
                effects.spawnBurst(x, y + 12f, isBoss ? VisualEffects.MAGIC : VisualEffects.BLOOD, 5);
                effects.spawnDamageNumber(x, y, amount, isPlayer ? 2 : isBoss ? 1 : 0);
                if (isPlayer) camera.shake(4.5f, 10);
                else if (isBoss) camera.shake(2.5f, 8);
                playSfx(isPlayer ? AudioManager.Sfx.PLAYER_HURT : AudioManager.Sfx.MOB_HIT);
            }

            @Override
            public void onEntityHealed(float x, float y, int amount) {
                effects.spawnDamageNumber(x, y, amount, 3);
            }

            @Override
            public void onMobKilled(float x, float y, byte mobTypeId) {
                effects.spawnBurst(x, y, VisualEffects.BLOOD, 12);
                playSfx(AudioManager.Sfx.MOB_KILL);
            }

            @Override
            public void onBossRoar(float x, float y) {
                camera.shake(6f, 18);
                playSfx(AudioManager.Sfx.BOSS_ROAR);
            }

            @Override
            public void onBossDefeated(float x, float y) {
                effects.spawnBurst(x, y, VisualEffects.MAGIC, 20);
                camera.shake(7f, 24);
                playSfx(AudioManager.Sfx.BOSS_DEFEAT);
            }

            @Override
            public void onDoubleJump(float x, float y) {
                effects.spawnBurst(x, y, VisualEffects.CLOUD, 6);
                playSfx(AudioManager.Sfx.DOUBLE_JUMP);
            }

            @Override
            public void onHookShot(float x, float y) {
                effects.spawnBurst(x, y, VisualEffects.SPARK, 4);
                playSfx(AudioManager.Sfx.HOOK_SHOOT);
            }

            @Override
            public void onHookLatch(float x, float y) {
                effects.spawnBurst(x, y, VisualEffects.SPARK, 4);
                playSfx(AudioManager.Sfx.PLACE);
            }
        });
    }

    /** Yêu cầu dừng sau bước cập nhật hoặc vẽ đang thực hiện. */
    public void stop() {
        running = false;
    }

    /** Cho biết game có đang ở chế độ toàn màn hình hay không. */
    public boolean isFullscreen() {
        return fullscreen;
    }

    /** Đảo trạng thái toàn màn hình; khung hình sẽ áp dụng ở vòng lặp chính. */
    public void toggleFullscreen() {
        fullscreen = !fullscreen;
    }

    /** Cập nhật theo trạng thái MENU, PAUSED hoặc PLAYING. */
    private void update() {
        synchronized (input) {
            if (input.consumeFullscreenToggle()) {
                toggleFullscreen();
            }
        }
        if (state == GameState.MENU) {
            updateMenu();
            return;
        }
        if (state == GameState.PAUSED) {
            updatePause();
            return;
        }
        boolean wasInventoryOpen = inventoryOpen;
        boolean useItem;
        boolean leftClicked, leftReleased, rightClicked, escapePressed, shift;
        int pressX, pressY, releaseX, releaseY, rightX, rightY, wheel;
        int prevBagTotal = totalBagCount();
        // Đọc các cờ và tọa độ tương ứng cùng lúc với trạng thái phím.
        synchronized (input) {
            escapePressed = input.consumeEscape();
            if (escapePressed) {
                boolean hadPanel = input.isInventoryOpen() || input.isCraftOpen()
                    || input.isMapOpen() || activeChestIndex >= 0 || player.inventory().hasCursorItem();
                if (!hadPanel) {
                    state = GameState.PAUSED;
                    saveNoticeTicks = 0;
                    input.clear();
                    playSfx(AudioManager.Sfx.UI_CLICK);
                    return;
                }
                input.setInventoryOpen(false);
                input.setCraftOpen(false);
                input.setMapOpen(false);
                playSfx(AudioManager.Sfx.UI_CLICK);
            }
            lastMouseX = toLogicalX(input.mouseX());
            lastMouseY = toLogicalY(input.mouseY());
            if (isInView(lastMouseX, lastMouseY)) {
                player.setAim(lastMouseX + camera.x(), lastMouseY + camera.y());
            }
            player.update(world, input);
            useItem = input.useItem();
            leftClicked = input.consumeLeftClick();
            leftReleased = input.consumeLeftRelease();
            rightClicked = input.consumeRightClick();
            inventoryOpen = input.isInventoryOpen();
            craftOpen = input.isCraftOpen();
            mapOpen = input.isMapOpen();
            pressX = toLogicalX(input.leftPressX());
            pressY = toLogicalY(input.leftPressY());
            releaseX = toLogicalX(input.leftReleaseX());
            releaseY = toLogicalY(input.leftReleaseY());
            rightX = toLogicalX(input.rightPressX());
            rightY = toLogicalY(input.rightPressY());
            shift = input.shiftAtLeftPress();
            wheel = input.consumeWheelDelta();
        }
        world.updateWorld(player);
        minimap.sync(world, player);
        camera.follow(player, world);
        effects.update();
        if (totalBagCount() > prevBagTotal) {
            playSfx(AudioManager.Sfx.PICKUP);
        }

        int currentChest = world.activeChestIndex();
        if (currentChest >= 0 && (!inventoryOpen || !isChestInReach(currentChest))) {
            world.closeChest();
            currentChest = -1;
        }
        if (escapePressed || (wasInventoryOpen && !inventoryOpen)
            || (activeChestIndex >= 0 && activeChestIndex != currentChest)) {
            returnCursor();
        }
        activeChestIndex = currentChest;

        boolean mouseInView = isInView(lastMouseX, lastMouseY);
        if (mouseInView) {
            player.setAim(lastMouseX + camera.x(), lastMouseY + camera.y());
        }
        Inventory inventory = player.inventory();
        if (wheel != 0) {
            if (craftOpen && WorldRenderer.isInCraftPanel(lastMouseX, lastMouseY, inventoryOpen)) {
                scrollCrafting(wheel);
            } else {
                selectHotbarSlot(Math.floorMod(player.selectedSlot() + wheel, Player.HOTBAR_SIZE));
            }
        }
        if (leftClicked) {
            dragSlot = -1;
            boolean pressedInUi = isInUi(pressX, pressY);
            leftStartedInUi = pressedInUi || inventory.hasCursorItem();
            if (craftOpen && WorldRenderer.isInCraftPanel(pressX, pressY, inventoryOpen)) {
                int direction = WorldRenderer.craftScrollButtonAt(pressX, pressY, inventoryOpen);
                if (direction != 0) {
                    scrollCrafting(direction);
                    playSfx(AudioManager.Sfx.UI_CLICK);
                } else {
                    int recipe = WorldRenderer.craftRecipeAt(pressX, pressY, inventoryOpen, craftScroll);
                    if (recipe >= 0 && Recipe.get(recipe).craft(world, player)) {
                        playSfx(AudioManager.Sfx.CRAFT);
                    }
                }
            } else {
                int slot = uiSlotAt(pressX, pressY);
                if (slot >= 0) {
                    if (shift) {
                        shiftClickSlot(inventory, slot);
                    } else {
                        boolean wasEmpty = !inventory.hasCursorItem();
                        if (leftClickSlot(inventory, slot) && wasEmpty && inventory.hasCursorItem()) {
                            dragSlot = slot;
                        } else if (wasEmpty && slot < Player.HOTBAR_SIZE) {
                            selectHotbarSlot(slot);
                        }
                    }
                } else if (!inventoryOpen && activeChestIndex < 0 && !inventory.hasCursorItem()
                    && WorldRenderer.hotbarSlotAt(pressX, pressY) >= 0) {
                    leftStartedInUi = true;
                    selectHotbarSlot(WorldRenderer.hotbarSlotAt(pressX, pressY));
                } else if (!pressedInUi && isInView(pressX, pressY)) {
                    inventory.dropCursor(world, player);
                }
            }
        }
        if (leftReleased && dragSlot >= 0 && inventory.hasCursorItem()) {
            int slot = uiSlotAt(releaseX, releaseY);
            if (slot >= 0 && slot != dragSlot) {
                leftClickSlot(inventory, slot);
            } else if (slot == dragSlot) {
                quickSelectSlot(inventory, dragSlot);
            }
        }
        if (rightClicked) {
            if (isInUi(rightX, rightY)) {
                rightClickSlot(inventory, uiSlotAt(rightX, rightY));
            } else if (isInView(rightX, rightY)) {
                interactWithBlock(rightX, rightY);
            }
        }

        boolean blockUse = mapOpen || !mouseInView || isInUi(lastMouseX, lastMouseY) || inventory.hasCursorItem();
        targetX = mouseInView ? tileAt(lastMouseX, camera.x()) : -1;
        targetY = mouseInView ? tileAt(lastMouseY, camera.y()) : -1;
        boolean inReach = isInReach(targetX, targetY);
        Item held = Item.getById(player.selectedItemId());
        showTarget = !blockUse && !leftStartedInUi && inReach && held != null && held.targetsTile();
        if (!blockUse && !leftStartedInUi && useItem && held != null && player.canUseItem()
            && (held.autoRepeats() || leftClicked)) {
            if (!held.targetsTile()) {
                player.setFacingRight(player.aimX() >= player.centerX());
            }
            if (held.use(world, player, targetX, targetY, inReach)) {
                player.triggerUse(held.useTicks());
                playUseSfx(held);
            }
            // Cuốc có thể phá rương đang mở ngay trong lần dùng vật phẩm này.
            if (world.activeChestIndex() != activeChestIndex) {
                activeChestIndex = world.activeChestIndex();
                returnCursor();
            }
        }
        if (leftReleased || !useItem) {
            leftStartedInUi = false;
            dragSlot = -1;
        }
        updateMusicTrack();
    }

    /** Xử lý click 4 nút Main Menu: Tiếp tục, Thế giới mới, Thoát, Toàn màn hình. */
    private void updateMenu() {
        if (audio != null) audio.setMusicTrack(MusicTrack.MENU);
        boolean clicked;
        int px, py;
        synchronized (input) {
            lastMouseX = toLogicalX(input.mouseX());
            lastMouseY = toLogicalY(input.mouseY());
            clicked = input.consumeLeftClick();
            input.consumeLeftRelease();
            input.consumeRightClick();
            input.consumeEscape();
            input.consumeWheelDelta();
            input.useItem();
            px = toLogicalX(input.leftPressX());
            py = toLogicalY(input.leftPressY());
        }
        if (!clicked) {
            return;
        }
        int btn = WorldRenderer.menuButtonAt(px, py);
        if (btn == 0 && hasSave && SaveManager.load(world, player)) {
            playSfx(AudioManager.Sfx.UI_CLICK);
            enterPlaying();
        } else if (btn == 1) {
            playSfx(AudioManager.Sfx.UI_CLICK);
            world.regenerate();
            player.resetNewPlayer(world);
            enterPlaying();
        } else if (btn == 2) {
            playSfx(AudioManager.Sfx.UI_CLICK);
            stop();
        } else if (btn == 3) {
            playSfx(AudioManager.Sfx.UI_CLICK);
            toggleFullscreen();
        }
    }

    /** Xử lý Pause Menu: ESC, 3 nút điều khiển, 2 thanh chỉnh âm lượng và nút toàn màn hình. */
    private void updatePause() {
        if (saveNoticeTicks > 0) {
            saveNoticeTicks--;
        }
        boolean clicked, released, leftDown, esc;
        int px, py;
        synchronized (input) {
            lastMouseX = toLogicalX(input.mouseX());
            lastMouseY = toLogicalY(input.mouseY());
            clicked = input.consumeLeftClick();
            released = input.consumeLeftRelease();
            input.consumeRightClick();
            esc = input.consumeEscape();
            input.consumeWheelDelta();
            leftDown = input.useItem();
            px = toLogicalX(input.leftPressX());
            py = toLogicalY(input.leftPressY());
        }
        if (esc) {
            activeSlider = -1;
            playSfx(AudioManager.Sfx.UI_CLICK);
            state = GameState.PLAYING;
            return;
        }
        if (clicked) {
            int slider = WorldRenderer.pauseSliderAt(px, py);
            if (slider >= 0) {
                activeSlider = slider;
                applySliderVolume(slider, WorldRenderer.pauseSliderValue(px));
            } else if (WorldRenderer.isPauseFullscreenButton(px, py)) {
                activeSlider = -1;
                playSfx(AudioManager.Sfx.UI_CLICK);
                toggleFullscreen();
            } else {
                int btn = WorldRenderer.pauseButtonAt(px, py);
                if (btn == 0) {
                    activeSlider = -1;
                    playSfx(AudioManager.Sfx.UI_CLICK);
                    state = GameState.PLAYING;
                } else if (btn == 1) {
                    playSfx(AudioManager.Sfx.UI_CLICK);
                    if (SaveManager.save(world, player)) {
                        hasSave = true;
                        saveNoticeTicks = 120;
                    }
                } else if (btn == 2) {
                    activeSlider = -1;
                    playSfx(AudioManager.Sfx.UI_CLICK);
                    if (SaveManager.save(world, player)) {
                        hasSave = true;
                    }
                    closeAllUi();
                    effects.clear();
                    state = GameState.MENU;
                }
            }
        }
        if (activeSlider >= 0) {
            if (leftDown && lastMouseX >= 0) {
                applySliderVolume(activeSlider, WorldRenderer.pauseSliderValue(lastMouseX));
            }
            if (released || !leftDown) {
                if (activeSlider == 1) {
                    playSfx(AudioManager.Sfx.UI_CLICK);
                }
                activeSlider = -1;
            }
        }
    }

    private void applySliderVolume(int slider, float value) {
        if (slider == 0) {
            musicVolume = value;
            if (audio != null) {
                audio.setMusicVolume(value);
            }
        } else if (slider == 1) {
            sfxVolume = value;
            if (audio != null) {
                audio.setSfxVolume(value);
            }
        }
    }

    private void enterPlaying() {
        closeAllUi();
        effects.clear();
        input.setSelectedSlot(player.selectedSlot());
        minimap.rebuild(world);
        minimap.sync(world, player);
        camera.reset(player, world);
        state = GameState.PLAYING;
        updateMusicTrack();
    }

    private void updateMusicTrack() {
        if (audio == null) return;
        if (world.isBossActive()) {
            audio.setMusicTrack(MusicTrack.BOSS);
            return;
        }
        audio.setMusicTrack(switch (world.biomeAtPlayer(player)) {
            case World.BIOME_SNOW -> MusicTrack.SNOW;
            case World.BIOME_DESERT -> MusicTrack.DESERT;
            default -> world.time().phase().isNight() ? MusicTrack.NIGHT : MusicTrack.DAY;
        });
    }

    private void closeAllUi() {
        returnCursor();
        world.closeChest();
        activeChestIndex = -1;
        inventoryOpen = false;
        craftOpen = false;
        mapOpen = false;
        synchronized (input) {
            input.setInventoryOpen(false);
            input.setCraftOpen(false);
            input.setMapOpen(false);
            input.clear();
        }
    }

    private void playSfx(AudioManager.Sfx sfx) {
        if (audio != null) {
            audio.playSfx(sfx);
        }
    }

    private void playUseSfx(Item held) {
        if (held instanceof ToolItem) {
            playSfx(AudioManager.Sfx.DIG);
        } else if (held instanceof PlaceableItem) {
            playSfx(AudioManager.Sfx.PLACE);
        } else if (held instanceof WeaponItem) {
            playSfx(AudioManager.Sfx.SWING);
        } else if (!(held instanceof GrapplingHookItem)) {
            playSfx(AudioManager.Sfx.UI_CLICK);
        }
    }

    private int totalBagCount() {
        int total = 0;
        for (int i = 0; i < Inventory.BAG_SIZE; i++) {
            total += player.bagCount(i);
        }
        return total;
    }

    /** Trả stack đang cầm và hủy nguồn kéo khi đóng hoặc đổi bảng rương. */
    private void returnCursor() {
        player.inventory().returnCursor(world, player);
        dragSlot = -1;
    }

    /** Cuộn theo hàng và giữ đủ công thức ở cuối bảng. */
    private void scrollCrafting(int rows) {
        craftScroll = (int) Math.max(0, Math.min(maxCraftScroll, (long) craftScroll + rows));
    }

    /** Đồng bộ ô Hotbar đang chọn giữa InputHandler và Player. */
    private void selectHotbarSlot(int slot) {
        input.setSelectedSlot(slot);
        player.selectSlot(slot);
    }

    /** Click nhanh trên Hotbar sẽ chọn ô đó; trên túi phụ/rương sẽ hoán đổi vào ô đang cầm. */
    private void quickSelectSlot(Inventory inventory, int slot) {
        if (slot < Player.HOTBAR_SIZE) {
            leftClickSlot(inventory, slot);
            selectHotbarSlot(slot);
        } else if (slot < ARMOR_START || (slot >= CHEST_START && slot < ACCESSORY_START)) {
            leftClickSlot(inventory, player.selectedSlot());
            if (inventory.hasCursorItem()) {
                leftClickSlot(inventory, slot);
            }
        }
    }

    /** Tính chỉ số ô đang hiển thị, kể cả Hotbar khi cần cất đồ còn trên con trỏ. */
    private int uiSlotAt(int x, int y) {
        if (inventoryOpen) {
            int bag = WorldRenderer.bagSlotAt(x, y);
            if (bag >= 0) {
                return bag;
            }
            int armor = WorldRenderer.armorSlotAt(x, y);
            if (armor >= 0) {
                return ARMOR_START + armor;
            }
            int accessory = WorldRenderer.accessorySlotAt(x, y);
            if (accessory >= 0) return ACCESSORY_START + accessory;
        }
        if (activeChestIndex >= 0) {
            int chest = WorldRenderer.chestSlotAt(x, y);
            if (chest >= 0) {
                return CHEST_START + chest;
            }
        }
        return player.inventory().hasCursorItem() ? WorldRenderer.hotbarSlotAt(x, y) : -1;
    }

    /** Đổi stack với túi/rương hoặc kiểm tra món giáp có khớp khe. */
    private boolean leftClickSlot(Inventory inventory, int slot) {
        if (slot < ARMOR_START) {
            return inventory.leftClickContainer(inventory.bag(), slot);
        }
        if (slot < CHEST_START) {
            return inventory.leftClickArmor(slot - ARMOR_START);
        }
        if (slot >= ACCESSORY_START) return inventory.leftClickAccessory(slot - ACCESSORY_START);
        return inventory.leftClickContainer(world.chestAt(activeChestIndex).container(), slot - CHEST_START);
    }

    /** Mặc hoặc tháo giáp trước khi xét chuyển nhanh giữa túi và rương. */
    private void shiftClickSlot(Inventory inventory, int slot) {
        if (slot < ARMOR_START) {
            if (!inventory.shiftClickBag(slot) && activeChestIndex >= 0) {
                world.transferPlayerToChest(player, slot, activeChestIndex);
            }
        } else if (slot < CHEST_START) {
            inventory.shiftClickArmor(slot - ARMOR_START);
        } else if (slot >= ACCESSORY_START) {
            inventory.shiftClickAccessory(slot - ACCESSORY_START);
        } else {
            world.transferChestToPlayer(player, activeChestIndex, slot - CHEST_START);
        }
    }

    /** Tách đúng một vật phẩm từ túi hoặc rương. */
    private void rightClickSlot(Inventory inventory, int slot) {
        if (slot < 0 || slot >= ACCESSORY_START || (slot >= ARMOR_START && slot < CHEST_START)) {
            return;
        }
        ItemContainer container = slot < ARMOR_START ? inventory.bag() : world.chestAt(activeChestIndex).container();
        inventory.rightClickContainer(container, slot < ARMOR_START ? slot : slot - CHEST_START);
    }

    /** Tương tác khối theo tọa độ lúc nhấn và tự mở túi khi mở rương. */
    private void interactWithBlock(int x, int y) {
        int tx = tileAt(x, camera.x());
        int ty = tileAt(y, camera.y());
        if (isInReach(tx, ty) && world.interactBlock(tx, ty, player)) {
            playSfx(AudioManager.Sfx.UI_CLICK);
            int nextChest = world.activeChestIndex();
            if (activeChestIndex >= 0 && activeChestIndex != nextChest) {
                returnCursor();
            }
            activeChestIndex = nextChest;
            if (nextChest >= 0) {
                input.setInventoryOpen(true);
                inventoryOpen = true;
            }
        }
    }

    /** Kiểm tra rương còn tồn tại trong tầm tương tác. */
    private boolean isChestInReach(int index) {
        ChestStorage chest = world.chestAt(index);
        return chest.isActive() && isInReach(chest.tileX(), chest.tileY());
    }

    /** Kiểm tra ô hợp lệ còn nằm trong bán kính tương tác. */
    private boolean isInReach(int tx, int ty) {
        float dx = (tx + 0.5f) * World.TILE_SIZE - player.centerX();
        float dy = (ty + 0.5f) * World.TILE_SIZE - player.centerY();
        return world.contains(tx, ty) && dx * dx + dy * dy <= REACH * REACH;
    }

    /** Đổi tọa độ chuột và vị trí camera sang chỉ số ô thế giới. */
    private static int tileAt(int coordinate, float cameraOffset) {
        return (int) Math.floor((coordinate + cameraOffset) / World.TILE_SIZE);
    }

    /** Đổi hoành độ chuột trên Canvas sang hệ tọa độ logic 1280×720. */
    private int toLogicalX(int rawX) {
        if (rawX < 0) return -1;
        int cw = getWidth(), ch = getHeight();
        if (cw <= 0 || ch <= 0 || (cw == WIDTH && ch == HEIGHT)) return rawX;
        double scale = Math.min(cw / (double) WIDTH, ch / (double) HEIGHT);
        double offsetX = (cw - WIDTH * scale) * 0.5;
        return (int) Math.floor((rawX - offsetX) / scale);
    }

    /** Đổi tung độ chuột trên Canvas sang hệ tọa độ logic 1280×720. */
    private int toLogicalY(int rawY) {
        if (rawY < 0) return -1;
        int cw = getWidth(), ch = getHeight();
        if (cw <= 0 || ch <= 0 || (cw == WIDTH && ch == HEIGHT)) return rawY;
        double scale = Math.min(cw / (double) WIDTH, ch / (double) HEIGHT);
        double offsetY = (ch - HEIGHT * scale) * 0.5;
        return (int) Math.floor((rawY - offsetY) / scale);
    }

    /** Kiểm tra con trỏ còn nằm trong Canvas. */
    private static boolean isInView(int x, int y) {
        return x >= 0 && x < WIDTH && y >= 0 && y < HEIGHT;
    }

    /** Chặn tương tác thế giới chỉ khi đang mở bảng UI hoặc đang cầm đồ trên con trỏ trong vùng UI. */
    private boolean isInUi(int x, int y) {
        return WorldRenderer.isInInventoryArea(x, y, inventoryOpen, activeChestIndex)
            || (player.inventory().hasCursorItem() && WorldRenderer.hotbarSlotAt(x, y) >= 0)
            || (craftOpen && WorldRenderer.isInCraftPanel(x, y, inventoryOpen));
    }

    /** Thử vẽ một khung theo trạng thái hiện tại, nhường lượt nếu bộ đệm mất nội dung. */
    private boolean render(BufferStrategy buffers) {
        Graphics2D g = (Graphics2D) buffers.getDrawGraphics();
        try {
            int cw = getWidth(), ch = getHeight();
            if (cw > 0 && ch > 0 && (cw != WIDTH || ch != HEIGHT)) {
                g.setColor(Color.BLACK);
                g.fillRect(0, 0, cw, ch);
                double scale = Math.min(cw / (double) WIDTH, ch / (double) HEIGHT);
                double offsetX = (cw - WIDTH * scale) * 0.5;
                double offsetY = (ch - HEIGHT * scale) * 0.5;
                g.translate(offsetX, offsetY);
                g.scale(scale, scale);
                g.setClip(0, 0, WIDTH, HEIGHT);
            }
            if (state == GameState.MENU) {
                renderer.renderMenu(g, world, hasSave, lastMouseX, lastMouseY, fullscreen);
            } else {
                renderer.render(g, world, player, camera, targetX, targetY, showTarget, inventoryOpen,
                    craftOpen, craftScroll, activeChestIndex, lastMouseX, lastMouseY, minimap,
                    state == GameState.PLAYING && mapOpen, effects);
                if (state == GameState.PAUSED) {
                    renderer.renderPause(g, lastMouseX, lastMouseY, saveNoticeTicks, musicVolume, sfxVolume, fullscreen);
                }
            }
        } finally {
            g.dispose();
        }
        if (!running || buffers.contentsRestored() || buffers.contentsLost()) {
            return false;
        }
        buffers.show();
        Toolkit.getDefaultToolkit().sync();
        return !buffers.contentsLost();
    }

    /** Chuyển đổi JFrame giữa chế độ cửa sổ và toàn màn hình không viền trên EDT. */
    private boolean applyFullscreen(JFrame frame, boolean enable) {
        if (frame == null) {
            return true;
        }
        try {
            EventQueue.invokeAndWait(() -> {
                if (enable) {
                    windowedBounds = frame.getBounds();
                    GraphicsConfiguration gc = frame.getGraphicsConfiguration();
                    Rectangle screenBounds = gc != null
                        ? gc.getBounds()
                        : new Rectangle(Toolkit.getDefaultToolkit().getScreenSize());
                    frame.dispose();
                    frame.setUndecorated(true);
                    frame.setExtendedState(JFrame.NORMAL);
                    frame.setBounds(screenBounds);
                    frame.setVisible(true);
                } else {
                    frame.dispose();
                    frame.setUndecorated(false);
                    frame.setExtendedState(JFrame.NORMAL);
                    setPreferredSize(new Dimension(WIDTH, HEIGHT));
                    frame.pack();
                    if (windowedBounds != null) {
                        frame.setLocation(windowedBounds.x, windowedBounds.y);
                    } else {
                        frame.setLocationRelativeTo(null);
                    }
                    frame.setVisible(true);
                }
                createBufferStrategy(3);
                requestFocusInWindow();
            });
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        } catch (InvocationTargetException e) {
            return false;
        }
    }

    /** Chạy ngoài EDT sau khi JFrame đã tạo bộ đệm và hiển thị. */
    public void run(JFrame frame) {
        BufferStrategy buffers = getBufferStrategy();
        long previous = System.nanoTime();
        long reportStart = previous;
        long nextRender = previous;
        long accumulator = 0;
        int frames = 0;
        int updates = 0;
        // EDT tạo chuỗi tiêu đề; vòng lặp chỉ công bố hai số đếm trong một giá trị nguyên.
        Timer titleTimer = new Timer(1000, event -> {
            long stats = frameStats;
            if (stats >= 0) {
                frame.setTitle(TITLE + " | " + (stats >>> 32) + " FPS | " + (int) stats + " UPS");
            }
        });
        titleTimer.start();
        try {
            while (running) {
                long now = System.nanoTime();
                accumulator = Math.min(accumulator + now - previous, STEP * MAX_CATCH_UP);
                previous = now;
                while (accumulator >= STEP && running) {
                    update();
                    accumulator -= STEP;
                    updates++;
                }
                if (appliedFullscreen != fullscreen && running) {
                    buffers.dispose();
                    if (applyFullscreen(frame, fullscreen)) {
                        appliedFullscreen = fullscreen;
                    } else {
                        fullscreen = appliedFullscreen;
                    }
                    buffers = getBufferStrategy();
                    if (buffers == null) {
                        createBufferStrategy(3);
                        buffers = getBufferStrategy();
                    }
                    input.clear();
                    previous = System.nanoTime();
                    accumulator = 0;
                    nextRender = previous;
                }
                if (now >= nextRender && running) {
                    if (render(buffers)) {
                        frames++;
                    }
                    // Bỏ qua lịch cũ nếu trễ cả một khung để tránh vẽ dồn khi vừa hồi phục.
                    nextRender = now - nextRender >= STEP ? now + STEP : nextRender + STEP;
                }
                if (now - reportStart >= SECOND) {
                    double seconds = (now - reportStart) / (double) SECOND;
                    frameStats = (Math.round(frames / seconds) << 32) | Math.round(updates / seconds);
                    frames = 0;
                    updates = 0;
                    reportStart = now;
                }
                long wait = Math.min(nextRender, now + STEP - accumulator) - System.nanoTime();
                if (wait > COARSE_WAIT) {
                    Thread.sleep(1);
                } else if (wait > 0) {
                    LockSupport.parkNanos(wait);
                }
            }
        } catch (InterruptedException stopped) {
            Thread.currentThread().interrupt();
        } finally {
            stop();
            titleTimer.stop();
            buffers.dispose();
        }

    }
}
