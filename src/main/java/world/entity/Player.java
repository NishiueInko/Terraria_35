package world.entity;

import client.InputHandler;
import java.awt.event.KeyEvent;
import world.World;
import world.block.GrassBlock;

/** Đọc điều khiển, cập nhật vật lý và chọn khung hình cho người chơi. */
public final class Player extends Entity {
    /** Hitbox nhỏ hơn sprite và vừa qua hầm cao hai ô. */
    private static final int WIDTH = 24, HEIGHT = 44;
    /** Vận tốc đi và lực nhảy ban đầu tính theo pixel mỗi tick. */
    private static final float SPEED = 4f, JUMP_SPEED = 10.5f;
    /** Số tick hiển thị mỗi hình vung tay. */
    private static final int SWING_FRAME_TICKS = 3;
    /** Bốn hình vung tay tạo thành một chu kỳ. */
    private static final int SWING_TICKS = 4 * SWING_FRAME_TICKS;

    private byte selectedBlock = GrassBlock.ID;
    private boolean facingRight = true;
    private int walkTicks, swingTicks;

    /** Đặt chân ở giữa ô cỏ tại cột trung tâm. */
    public Player(World world) {
        super(WIDTH, HEIGHT, (World.WIDTH / 2 + 0.5f) * World.TILE_SIZE - WIDTH / 2f,
            world.surfaceY(World.WIDTH / 2) * World.TILE_SIZE - HEIGHT);
        onGround = true;
    }

    /** Lấy điều khiển của tick hiện tại rồi chạy vật lý. */
    public void update(World world, InputHandler input) {
        boolean left = input.down(KeyEvent.VK_A) || input.down(KeyEvent.VK_LEFT);
        boolean right = input.down(KeyEvent.VK_D) || input.down(KeyEvent.VK_RIGHT);
        vx = ((right ? 1 : 0) - (left ? 1 : 0)) * SPEED;
        if (vx != 0) {
            facingRight = vx > 0;
        }
        if (onGround && (input.down(KeyEvent.VK_SPACE) || input.down(KeyEvent.VK_W)
            || input.down(KeyEvent.VK_UP))) {
            vy = -JUMP_SPEED;
        }
        selectedBlock = input.selectedBlock();
        moveAndCollide(world);
        walkTicks = onGround && vx != 0 ? (walkTicks + 1) % 56 : 0;
        if (swingTicks > 0) {
            swingTicks--;
        }
    }

    /** Bắt đầu vung tay nếu chu kỳ hiện tại đã kết thúc. */
    public void swing() {
        if (swingTicks == 0) {
            swingTicks = SWING_TICKS;
        }
    }

    /** Trả số khung cơ bản cho trạng thái đứng, nhảy hoặc đi. */
    public int frame() {
        return !onGround ? 5 : vx != 0 ? 6 + walkTicks / 4 : 0;
    }

    /** Trả số khung vung tay hoặc -1 khi dùng hoạt ảnh cơ bản. */
    public int swingFrame() {
        return swingTicks > 0 ? (SWING_TICKS - swingTicks) / SWING_FRAME_TICKS : -1;
    }

    /** Trả hướng nhìn để bộ vẽ có thể lật sprite. */
    public boolean facingRight() { return facingRight; }

    /** Trả mã khối được chọn trên HUD. */
    public byte selectedBlock() { return selectedBlock; }
}
