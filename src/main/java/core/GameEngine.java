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
import world.World;
import world.entity.Player;

/** Canvas chủ động vẽ với ba bộ đệm và cập nhật vật lý theo thời gian cố định. */
public final class GameEngine extends Canvas {
    /** Mã tuần tự hóa do Canvas kế thừa hợp đồng Serializable. */
    private static final long serialVersionUID = 1L;
    /** Kích thước vùng vẽ và tốc độ mục tiêu. */
    private static final int WIDTH = 1280, HEIGHT = 720, RATE = 60;
    /** Ngân sách thời gian và ngưỡng ngủ theo đơn vị nano giây. */
    private static final long SECOND = 1_000_000_000L, STEP = SECOND / RATE, COARSE_WAIT = 2_000_000L;
    /** Giới hạn số bước chạy bù khi JVM hoặc cửa sổ tạm dừng. */
    private static final int MAX_CATCH_UP = 5;
    /** Tầm đào và đặt tính từ tâm hitbox đến tâm ô. */
    private static final float REACH = 5.5f * World.TILE_SIZE;
    /** Tiêu đề tĩnh trước lần lấy mẫu thống kê đầu tiên. */
    static final String TITLE = "Strata Sandbox";

    // Trạng thái phiên chạy chỉ tồn tại trong bộ nhớ, không đi theo Canvas khi tuần tự hóa.
    private final transient World world = new World();
    private final transient Player player = new Player(world);
    private final transient Camera camera = new Camera(WIDTH, HEIGHT);
    private final transient InputHandler input = new InputHandler();
    private final transient WorldRenderer renderer = new WorldRenderer(new AssetManager(), WIDTH, HEIGHT);
    private int targetX = -1, targetY = -1;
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

    /** Cập nhật người chơi, camera rồi xử lý ô được con trỏ chọn. */
    private void update() {
        int mouseX;
        int mouseY;
        boolean mine;
        boolean place;
        // Khóa qua toàn bộ lần đọc để EDT không xen một sự kiện giữa hai tọa độ.
        synchronized (input) {
            player.update(world, input);
            mouseX = input.mouseX();
            mouseY = input.mouseY();
            mine = input.mine();
            place = input.place();
        }
        camera.follow(player, world);
        targetX = -1;
        targetY = -1;
        if (mouseX < 0 || mouseX >= WIDTH || mouseY < 0 || mouseY >= HEIGHT) {
            return;
        }
        int size = World.TILE_SIZE;
        int tx = (int) Math.floor((mouseX + camera.x()) / size);
        int ty = (int) Math.floor((mouseY + camera.y()) / size);
        float dx = (tx + 0.5f) * size - player.centerX();
        float dy = (ty + 0.5f) * size - player.centerY();
        if (!world.contains(tx, ty) || dx * dx + dy * dy > REACH * REACH) {
            return;
        }
        targetX = tx;
        targetY = ty;
        if (mine ? world.mine(tx, ty) : place && world.place(tx, ty, player.selectedBlock(), player)) {
            player.swing();
        }
    }

    /** Thử vẽ một khung, nhường lượt cho vật lý nếu bộ đệm không còn hợp lệ. */
    private boolean render(BufferStrategy buffers) {
        Graphics2D g = (Graphics2D) buffers.getDrawGraphics();
        try {
            renderer.render(g, world, player, camera, targetX, targetY);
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
