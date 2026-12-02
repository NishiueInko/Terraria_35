package core;

import client.AssetManager;
import client.Camera;
import client.InputHandler;
import client.WorldRenderer;
import java.awt.Canvas;
import java.awt.Dimension;
import java.awt.EventQueue;
import java.awt.Graphics2D;
import java.awt.Toolkit;
import java.awt.image.BufferStrategy;
import java.util.concurrent.locks.LockSupport;
import javax.swing.JFrame;
import world.ChestStorage;
import world.World;
import world.entity.Player;
import world.item.Item;
import world.crafting.Recipe;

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

    // Trạng thái phiên chạy chỉ tồn tại trong bộ nhớ, không đi theo Canvas khi tuần tự hóa.
    private final transient World world = new World();
    private final transient Player player = new Player(world);
    private final transient Camera camera = new Camera(WIDTH, HEIGHT);
    private final transient InputHandler input = new InputHandler();
    private final transient WorldRenderer renderer = new WorldRenderer(new AssetManager(), WIDTH, HEIGHT);
    private int targetX = -1, targetY = -1;
    private boolean showTarget;
    private boolean craftOpen;
    private int lastMouseX = -1, lastMouseY = -1;
    private volatile boolean running = true;

    /** Gắn bộ điều khiển và xác định kích thước vùng vẽ. */
    public GameEngine() {
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setIgnoreRepaint(true);
        setFocusable(true);
        addKeyListener(input);
        addMouseListener(input);
        addMouseMotionListener(input);
        addFocusListener(input);
        camera.reset(player, world);
    }

    /** Yêu cầu dừng sau bước cập nhật hoặc vẽ đang thực hiện. */
    public void stop() {
        running = false;
    }

    /** Cập nhật người chơi, thế giới, camera, bảng Crafting/Rương và điều phối đa hình Item/Interactable. */
    private void update() {
        int mouseX;
        int mouseY;
        boolean useItem;
        boolean leftClicked;
        boolean rightClicked;
        boolean escapePressed;
        // Khóa qua toàn bộ lần đọc để EDT không xen một sự kiện giữa hai tọa độ.
        synchronized (input) {
            player.update(world, input);
            mouseX = input.mouseX();
            mouseY = input.mouseY();
            useItem = input.useItem();
            craftOpen = input.isCraftOpen();
            leftClicked = input.consumeLeftClick();
            rightClicked = input.consumeRightClick();
            escapePressed = input.consumeEscape();
        }
        lastMouseX = mouseX;
        lastMouseY = mouseY;
        world.updateWorld(player);
        camera.follow(player, world);

        if (escapePressed) {
            input.setCraftOpen(false);
            craftOpen = false;
            world.closeChest();
        }
        if (craftOpen) {
            world.closeChest();
        }
        int activeChest = world.activeChestIndex();
        if (activeChest >= 0) {
            ChestStorage chest = world.chestAt(activeChest);
            float cdx = (chest.tileX() + 0.5f) * World.TILE_SIZE - player.centerX();
            float cdy = (chest.tileY() + 0.5f) * World.TILE_SIZE - player.centerY();
            if (!chest.isActive() || cdx * cdx + cdy * cdy > REACH * REACH) {
                world.closeChest();
                activeChest = -1;
            }
        }

        targetX = -1;
        targetY = -1;
        if (craftOpen && WorldRenderer.isInCraftPanel(mouseX, mouseY)) {
            if (leftClicked) {
                int idx = WorldRenderer.craftRecipeAt(mouseX, mouseY);
                if (idx >= 0) {
                    Recipe.get(idx).craft(world, player);
                }
            }
            showTarget = false;
            return;
        }
        if (activeChest >= 0) {
            if (WorldRenderer.isInChestPanel(mouseX, mouseY)) {
                if (leftClicked) {
                    int slot = WorldRenderer.chestSlotAt(mouseX, mouseY);
                    if (slot >= 0) {
                        world.transferChestToPlayer(player, activeChest, slot);
                    }
                }
                showTarget = false;
                return;
            }
            int hotbarSlot = WorldRenderer.hotbarSlotAt(mouseX, mouseY);
            if (hotbarSlot >= 0) {
                if (leftClicked) {
                    world.transferPlayerToChest(player, hotbarSlot, activeChest);
                }
                showTarget = false;
                return;
            }
        }

        int tx = -1;
        int ty = -1;
        boolean inReach = false;
        boolean mouseInView = mouseX >= 0 && mouseX < WIDTH && mouseY >= 0 && mouseY < HEIGHT;
        if (mouseInView) {
            int size = World.TILE_SIZE;
            tx = (int) Math.floor((mouseX + camera.x()) / size);
            ty = (int) Math.floor((mouseY + camera.y()) / size);
            float dx = (tx + 0.5f) * size - player.centerX();
            float dy = (ty + 0.5f) * size - player.centerY();
            inReach = world.contains(tx, ty) && dx * dx + dy * dy <= REACH * REACH;
        }
        if (rightClicked && inReach && world.interactBlock(tx, ty, player)) {
            if (world.activeChestIndex() >= 0) {
                input.setCraftOpen(false);
                craftOpen = false;
            }
        }
        Item held = Item.getById(player.selectedItemId());
        showTarget = inReach && held != null && held.targetsTile();
        if (showTarget) {
            targetX = tx;
            targetY = ty;
        }
        if (useItem && held != null && player.canUseItem()) {
            if (mouseInView && !held.targetsTile()) {
                player.setFacingRight(mouseX + camera.x() >= player.centerX());
            }
            if (held.use(world, player, tx, ty, inReach)) {
                player.triggerUse(held.useTicks());
            }
        }
    }

    /** Thử vẽ một khung, nhường lượt cho vật lý nếu bộ đệm không còn hợp lệ. */
    private boolean render(BufferStrategy buffers) {
        Graphics2D g = (Graphics2D) buffers.getDrawGraphics();
        try {
            renderer.render(g, world, player, camera, targetX, targetY, showTarget, craftOpen,
                world.activeChestIndex(), lastMouseX, lastMouseY);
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
                    String title = TITLE + " | " + Math.round(frames / seconds) + " FPS | "
                        + Math.round(updates / seconds) + " UPS";
                    EventQueue.invokeLater(() -> frame.setTitle(title));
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
            buffers.dispose();
        }

    }
}
