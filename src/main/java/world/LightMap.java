package world;

import java.util.Arrays;
import world.block.Block;
import world.time.WorldTime;
import world.wall.AirWall;

/** Lưới ánh sáng theo ô (0..15) dùng BFS hàng đợi mảng tĩnh Zero-GC. */
public final class LightMap {
    /** Mức sáng tối đa trên lưới. */
    public static final int MAX_LIGHT = 15;
    private static final int[] DX = {1, -1, 0, 0};
    private static final int[] DY = {0, 0, 1, -1};

    private final byte[] levels = new byte[World.WIDTH * World.HEIGHT];
    // Dung lượng 2x lưới tránh đè vòng khi một ô nhận nguồn sáng mạnh hơn sau ánh sáng trời.
    private final int[] queue = new int[World.WIDTH * World.HEIGHT * 2];
    private boolean dirty = true;
    private int lastSkyLight = -1;
    private int lastDynX = -1, lastDynY = -1, lastDynEmit;

    /** Đánh dấu lưới ánh sáng cần tính lại ở lần cập nhật kế tiếp. */
    public void markDirty() { dirty = true; }

    /** Cho biết lưới ánh sáng có đang chờ tính lại hay không. */
    public boolean isDirty() { return dirty; }

    /** Trả mức sáng (0..15) tại ô (x, y); ngoài biên trả 0. */
    public int levelAt(int x, int y) {
        return x >= 0 && x < World.WIDTH && y >= 0 && y < World.HEIGHT
            ? levels[y * World.WIDTH + x] : 0;
    }

    /** Tính lại lưới ánh sáng chỉ khi địa hình thay đổi hoặc mức sáng trời đổi bậc. */
    public void updateIfNeeded(World world) {
        updateIfNeeded(world, -1, -1, 0);
    }

    /** Tính lại lưới ánh sáng có kèm nguồn sáng động (như đuốc cầm tay). */
    public void updateIfNeeded(World world, int dynX, int dynY, int dynEmit) {
        int skyLight = MAX_LIGHT - (world.time().worldShadeStep() * 10 / WorldTime.MAX_SHADE_STEP);
        int emit = dynEmit > 0 && world.contains(dynX, dynY) ? Math.min(MAX_LIGHT, dynEmit) : 0;
        int lx = emit > 0 ? dynX : -1;
        int ly = emit > 0 ? dynY : -1;
        if (!dirty && skyLight == lastSkyLight && lx == lastDynX && ly == lastDynY && emit == lastDynEmit) {
            return;
        }
        recompute(world, skyLight, lx, ly, emit);
        lastSkyLight = skyLight;
        lastDynX = lx;
        lastDynY = ly;
        lastDynEmit = emit;
        dirty = false;
    }

    /** Lan truyền ánh sáng trời và nguồn phát sáng (như Đuốc) bằng BFS 4 hướng Zero-GC. */
    private void recompute(World world, int skyLight, int dynX, int dynY, int dynEmit) {
        int w = World.WIDTH, h = World.HEIGHT, cap = queue.length;
        Arrays.fill(levels, (byte) 0);
        int head = 0, tail = 0;

        // 1. Gieo ánh sáng trời từ đỉnh bản đồ xuống đến khi chạm khối kín hoặc tường nền.
        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) {
                if (Block.getById(world.getBlockId(x, y)).isFullOpaque() || world.getWallId(x, y) != AirWall.ID) {
                    break;
                }
                int idx = y * w + x;
                levels[idx] = (byte) skyLight;
                queue[tail] = idx;
                if (++tail == cap) { tail = 0; }
            }
        }

        // 2. Gieo các khối tự phát sáng (TorchBlock = 15) và nguồn sáng động cầm tay.
        for (int y = 0; y < h; y++) {
            int row = y * w;
            for (int x = 0; x < w; x++) {
                int emit = Block.getById(world.getBlockId(x, y)).lightEmission();
                if (emit > levels[row + x]) {
                    levels[row + x] = (byte) emit;
                    queue[tail] = row + x;
                    if (++tail == cap) { tail = 0; }
                }
            }
        }
        if (dynEmit > 0) {
            int idx = dynY * w + dynX;
            if (dynEmit > levels[idx]) {
                levels[idx] = (byte) dynEmit;
                queue[tail] = idx;
                if (++tail == cap) { tail = 0; }
            }
        }

        // 3. BFS 4 hướng: ô thoáng suy giảm 1, khối che kín suy giảm 3.
        while (head != tail) {
            int idx = queue[head];
            if (++head == cap) { head = 0; }
            int cur = levels[idx];
            if (cur <= 1) {
                continue;
            }
            int cx = idx % w;
            int cy = idx / w;
            for (int d = 0; d < 4; d++) {
                int nx = cx + DX[d], ny = cy + DY[d];
                if (nx < 0 || nx >= w || ny < 0 || ny >= h) {
                    continue;
                }
                int decay = Block.getById(world.getBlockId(nx, ny)).isFullOpaque() ? 3 : 1;
                int next = cur - decay;
                int nIdx = ny * w + nx;
                if (next > levels[nIdx]) {
                    levels[nIdx] = (byte) next;
                    queue[tail] = nIdx;
                    if (++tail == cap) { tail = 0; }
                }
            }
        }
    }
}
