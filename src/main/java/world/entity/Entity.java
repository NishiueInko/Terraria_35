package world.entity;

import world.World;

/** Thực thể có hitbox chữ nhật, vận tốc và va chạm với lưới địa hình. */
public abstract class Entity {
    /** Biên tốc độ rơi thấp hơn một ô mỗi tick để tránh xuyên qua ô. */
    private static final float MAX_FALL_SPEED = 14f;
    /** Gia tốc rơi tính bằng pixel trên tick bình phương. */
    private static final float GRAVITY = 0.55f;
    /** Dung sai để mép phải và đáy vừa chạm không bị tính là chồng lấp. */
    private static final float EDGE = 0.002f;

    protected final int width, height;
    protected float x, y, vx, vy;
    protected boolean onGround;

    /** Ghi nhận kích thước cố định và tọa độ góc trên trái. */
    protected Entity(int width, int height, float x, float y) {
        this.width = width;
        this.height = height;
        this.x = x;
        this.y = y;
    }

    /** Đặt lại tọa độ và vận tốc để tái sử dụng thực thể trong Object Pool. */
    protected final void resetBody(float newX, float newY) {
        x = Math.max(0, Math.min(World.PIXEL_WIDTH - width, newX));
        y = Math.max(0, Math.min(World.PIXEL_HEIGHT - height, newY));
        vx = 0;
        vy = 0;
        onGround = false;
    }

    /** Cập nhật trọng lực và giải va chạm độc lập theo từng trục (mặc định không rơi xuyên sàn). */
    protected final void moveAndCollide(World world) {
        moveAndCollide(world, false);
    }

    /** Cập nhật trọng lực, va chạm rắn và va chạm một chiều với PlatformBlock. */
    protected final void moveAndCollide(World world, boolean dropThrough) {
        moveAndCollide(world, dropThrough, false);
    }

    /** Dùng chung va chạm theo trục, bật lại vận tốc khi đang bay. */
    protected final void moveAndCollide(World world, boolean dropThrough, boolean flying) {
        x += vx;
        if (vx != 0) {
            int lead = vx > 0 ? tile(x + width - EDGE) : tile(x);
            for (int row = tile(y); row <= tile(y + height - EDGE); row++) {
                if (world.isSolid(lead, row)) {
                    x = vx > 0 ? lead * World.TILE_SIZE - width : (lead + 1) * World.TILE_SIZE;
                    vx = flying ? -vx * 0.5f : 0;
                    break;
                }
            }
        }

        float prevBottom = y + height;
        if (!flying) {
            vy = Math.min(vy + GRAVITY, MAX_FALL_SPEED);
        }
        y += vy;
        onGround = false;
        boolean downward = vy >= 0;
        int lead = downward ? tile(y + height - EDGE) : tile(y);
        for (int col = tile(x); col <= tile(x + width - EDGE); col++) {
            boolean hit = world.isSolid(col, lead)
                || (downward && !dropThrough && world.isPlatform(col, lead)
                    && prevBottom <= lead * World.TILE_SIZE + 1f);
            if (hit) {
                onGround = !flying && downward;
                y = downward ? lead * World.TILE_SIZE - height : (lead + 1) * World.TILE_SIZE;
                vy = flying ? -vy * 0.5f : 0;
                break;
            }
        }
        if (y < 0) {
            y = 0;
            vy = 0;
        } else if (!flying && y >= World.PIXEL_HEIGHT - height) {
            y = World.PIXEL_HEIGHT - height;
            vy = 0;
            onGround = true;
        }
        x = Math.max(0, Math.min(World.PIXEL_WIDTH - width, x));
    }

    /** Đổi tọa độ pixel sang chỉ số lưới, kể cả khi vượt biên trên. */
    private static int tile(float pixel) {
        return (int) Math.floor(pixel / World.TILE_SIZE);
    }

    /** Kiểm tra phần giao có diện tích dương với một ô lưới. */
    public final boolean overlapsTile(int tx, int ty) {
        return overlapsBox(tx * World.TILE_SIZE, ty * World.TILE_SIZE, World.TILE_SIZE, World.TILE_SIZE);
    }

    /** Kiểm tra phần giao có diện tích dương với một thực thể khác. */
    public final boolean overlapsEntity(Entity other) {
        return overlapsBox(other.x, other.y, other.width, other.height);
    }

    /** Kiểm tra phần giao có diện tích dương với hộp chữ nhật tùy ý. */
    public final boolean overlapsBox(float bx, float by, float bw, float bh) {
        return x < bx + bw && x + width > bx && y < by + bh && y + height > by;
    }

    /** Trả hoành độ góc trên trái hitbox. */
    public final float x() { return x; }

    /** Trả tung độ mép trên hitbox. */
    public final float y() { return y; }

    /** Trả chiều rộng hitbox. */
    public final int width() { return width; }

    /** Trả chiều cao hitbox. */
    public final int height() { return height; }

    /** Trả hoành độ tâm hitbox. */
    public final float centerX() { return x + width * 0.5f; }

    /** Trả tung độ tâm hitbox. */
    public final float centerY() { return y + height * 0.5f; }

    /** Trả tọa độ mép dưới hitbox để căn chân sprite. */
    public final float bottom() { return y + height; }

    /** Trả trạng thái chạm đất của tick gần nhất. */
    public final boolean onGround() { return onGround; }
}
