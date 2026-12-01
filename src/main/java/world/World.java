package world;

import world.block.AirBlock;
import world.block.Block;
import world.block.DirtBlock;
import world.block.GrassBlock;
import world.block.StoneBlock;
import world.entity.Entity;

/** Bản đồ cố định, lưu tuần tự theo hàng để truy xuất ô trực tiếp. */
public final class World {
    /** Số cột, số hàng và kích thước ô tính bằng pixel. */
    public static final int WIDTH = 400, HEIGHT = 150, TILE_SIZE = 32;
    /** Kích thước biên thế giới tính bằng pixel. */
    public static final int PIXEL_WIDTH = WIDTH * TILE_SIZE, PIXEL_HEIGHT = HEIGHT * TILE_SIZE;

    private final byte[] tiles = new byte[WIDTH * HEIGHT];

    /** Sinh cỏ, đất và đá từ trên xuống dưới trong từng cột. */
    public World() {
        for (int x = 0; x < WIDTH; x++) {
            int surface = surfaceY(x);
            int depth = 4 + (int) (2 + 1.9 * Math.sin(x * 0.081 + 1.2));
            tiles[surface * WIDTH + x] = GrassBlock.ID;
            for (int y = surface + 1; y < HEIGHT; y++) {
                tiles[y * WIDTH + x] = y <= surface + depth ? DirtBlock.ID : StoneBlock.ID;
            }
        }
    }

    /** Tính mặt đất ban đầu từ các sóng dài và ngắn chồng lên nhau. */
    public int surfaceY(int x) {
        return (int) Math.round(58.5 + 8 * Math.sin(x * 0.033)
            + 3.5 * Math.sin(x * 0.082 + 2) + 2 * Math.sin(x * 0.157));
    }

    /** Kiểm tra tọa độ hợp lệ cho truy cập và tương tác. */
    public boolean contains(int x, int y) {
        return x >= 0 && x < WIDTH && y >= 0 && y < HEIGHT;
    }

    /** Coi phần ngoài bản đồ là đá để giữ biên rắn. */
    public byte getBlockId(int x, int y) {
        return contains(x, y) ? tiles[y * WIDTH + x] : StoneBlock.ID;
    }

    /** Tra tính rắn qua mẫu đối tượng dùng chung. */
    public boolean isSolid(int x, int y) {
        return Block.getById(getBlockId(x, y)).isSolid();
    }

    /** Bỏ khối có thể phá và báo một lần thay đổi thật sự. */
    public boolean mine(int x, int y) {
        if (!contains(x, y) || !Block.getById(getBlockId(x, y)).isBreakable()) {
            return false;
        }
        tiles[y * WIDTH + x] = AirBlock.ID;
        return true;
    }

    /** Đặt khối rắn có mặt tựa, với điều kiện ô không chồng lên thực thể. */
    public boolean place(int x, int y, byte id, Entity entity) {
        if (!contains(x, y) || id < GrassBlock.ID || id > StoneBlock.ID
            || !Block.getById(id).isSolid() || isSolid(x, y) || !hasSupport(x, y)
            || entity.overlapsTile(x, y)) {
            return false;
        }
        tiles[y * WIDTH + x] = id;
        return true;
    }

    /** Kiểm tra khối tựa thật sự tồn tại, kể cả khi đặt sát biên thế giới. */
    private boolean hasSupport(int x, int y) {
        return (y > 0 && isSolid(x, y - 1)) || (x < WIDTH - 1 && isSolid(x + 1, y))
            || (y < HEIGHT - 1 && isSolid(x, y + 1)) || (x > 0 && isSolid(x - 1, y));
    }

    /** Trả chiều rộng pixel cho camera. */
    public int pixelWidth() { return PIXEL_WIDTH; }

    /** Trả chiều cao pixel cho camera. */
    public int pixelHeight() { return PIXEL_HEIGHT; }
}
