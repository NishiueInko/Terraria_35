package core;

import client.AssetManager;
import client.Camera;
import client.InputHandler;
import client.WorldRenderer;
import java.awt.Canvas;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Toolkit;
import java.awt.image.BufferStrategy;
import java.util.concurrent.locks.LockSupport;
import javax.swing.JFrame;
import javax.swing.Timer;
import world.ChestStorage;
import world.Inventory;
import world.ItemContainer;
import world.World;
import world.entity.Player;
import world.item.Item;
import world.crafting.Recipe;
import world.wall.Wall;

/** Canvas chủ động vẽ với ba bộ đệm và cập nhật vật lý, thế giới, vật phẩm ở 60 UPS. */
public final class GameEngine extends Canvas {
    /** Mã tuần tự hóa do Canvas kế thừa hợp đồng Serializable. */
    private static final long serialVersionUID = 1L;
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

    // Trạng thái phiên chạy chỉ tồn tại trong bộ nhớ, không đi theo Canvas khi tuần tự hóa.
    private final transient World world = new World();
    private final transient Player player = new Player(world);
    private final transient Camera camera = new Camera(WIDTH, HEIGHT);
    private final transient InputHandler input = new InputHandler();
    private final transient WorldRenderer renderer = new WorldRenderer(new AssetManager(), WIDTH, HEIGHT);
    private final int maxCraftScroll = WorldRenderer.maxCraftScroll();
    private int targetX = -1, targetY = -1;
    private boolean showTarget, inventoryOpen, craftOpen, leftStartedInUi;
    private int craftScroll, activeChestIndex = -1, dragSlot = -1;
    private int lastMouseX = -1, lastMouseY = -1;
    private volatile boolean running = true;
    private volatile long frameStats = -1;

    /** Gắn bộ điều khiển và xác định kích thước vùng vẽ. */
    public GameEngine() {
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setIgnoreRepaint(true);
        setFocusable(true);
        addKeyListener(input);
        addMouseListener(input);
        addMouseMotionListener(input);
        addMouseWheelListener(input);
        addFocusListener(input);
        camera.reset(player, world);
        // Khởi tạo bảng Flyweight trước khi vòng lặp tra vật phẩm và tường.
        Item.getById(player.selectedItemId());
        Wall.getById(world.getWallId(0, 0));
    }

    /** Yêu cầu dừng sau bước cập nhật hoặc vẽ đang thực hiện. */
    public void stop() {
        running = false;
    }

    /** Cập nhật thế giới và điều phối các thao tác UI trước khi dùng vật phẩm. */
    private void update() {
        boolean wasInventoryOpen = inventoryOpen;
        boolean useItem;
        boolean leftClicked, leftReleased, rightClicked, escapePressed, shift;
        int pressX, pressY, releaseX, releaseY, rightX, rightY, wheel;
        // Đọc các cờ và tọa độ tương ứng cùng lúc với trạng thái phím.
        synchronized (input) {
            player.update(world, input);
            lastMouseX = input.mouseX();
            lastMouseY = input.mouseY();
            useItem = input.useItem();
            leftClicked = input.consumeLeftClick();
            leftReleased = input.consumeLeftRelease();
            rightClicked = input.consumeRightClick();
            escapePressed = input.consumeEscape();
            if (escapePressed) {
                input.setInventoryOpen(false);
                input.setCraftOpen(false);
            }
            inventoryOpen = input.isInventoryOpen();
            craftOpen = input.isCraftOpen();
            pressX = input.leftPressX();
            pressY = input.leftPressY();
            releaseX = input.leftReleaseX();
            releaseY = input.leftReleaseY();
            rightX = input.rightPressX();
            rightY = input.rightPressY();
            shift = input.shiftAtLeftPress();
            wheel = input.consumeWheelDelta();
        }
        world.updateWorld(player);
        camera.follow(player, world);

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
        if (craftOpen && wheel != 0) {
            scrollCrafting(wheel);
        }
        if (leftClicked) {
            dragSlot = -1;
            boolean pressedInUi = isInUi(pressX, pressY);
            leftStartedInUi = pressedInUi || inventory.hasCursorItem();
            if (craftOpen && WorldRenderer.isInCraftPanel(pressX, pressY, inventoryOpen)) {
                int direction = WorldRenderer.craftScrollButtonAt(pressX, pressY, inventoryOpen);
                if (direction != 0) {
                    scrollCrafting(direction);
                } else {
                    int recipe = WorldRenderer.craftRecipeAt(pressX, pressY, inventoryOpen, craftScroll);
                    if (recipe >= 0) {
                        Recipe.get(recipe).craft(world, player);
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
                        }
                    }
                } else if (!pressedInUi && isInView(pressX, pressY)) {
                    inventory.dropCursor(world, player);
                }
            }
        }
        if (leftReleased && dragSlot >= 0 && inventory.hasCursorItem()) {
            int slot = uiSlotAt(releaseX, releaseY);
            if (slot >= 0 && slot != dragSlot) {
                leftClickSlot(inventory, slot);
            }
        }
        if (rightClicked) {
            if (isInUi(rightX, rightY)) {
                rightClickSlot(inventory, uiSlotAt(rightX, rightY));
            } else if (isInView(rightX, rightY)) {
                interactWithBlock(rightX, rightY);
            }
        }

        boolean blockUse = !mouseInView || isInUi(lastMouseX, lastMouseY) || inventory.hasCursorItem();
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
        } else {
            world.transferChestToPlayer(player, activeChestIndex, slot - CHEST_START);
        }
    }

    /** Tách đúng một vật phẩm từ túi hoặc rương. */
    private void rightClickSlot(Inventory inventory, int slot) {
        if (slot < 0 || (slot >= ARMOR_START && slot < CHEST_START)) {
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

    /** Thử vẽ một khung, nhường lượt cho vật lý nếu bộ đệm không còn hợp lệ. */
    private boolean render(BufferStrategy buffers) {
        Graphics2D g = (Graphics2D) buffers.getDrawGraphics();
        try {
            renderer.render(g, world, player, camera, targetX, targetY, showTarget, inventoryOpen,
                craftOpen, craftScroll, activeChestIndex, lastMouseX, lastMouseY);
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
