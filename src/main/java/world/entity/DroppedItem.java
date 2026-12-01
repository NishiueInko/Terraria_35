package world.entity;

import world.Lootable;
import world.World;

/** Vật phẩm rơi dưới đất chịu trọng lực, tự hút về người chơi và tái sử dụng qua Object Pool. */
public final class DroppedItem extends Entity {
    /** Kích thước hitbox, trễ nhặt, bán kính hút, bán kính gộp cụm và tuổi thọ tối đa. */
    public static final int SIZE = 14, PICKUP_DELAY = 12, MAGNET_RADIUS = 56, MERGE_RADIUS = 28, MAX_AGE = 18_000;
    /** Vận tốc nảy lên khi rơi và tốc độ bay khi bị nam châm hút. */
    private static final float POP_VY = -4.5f, MAGNET_SPEED = 5.5f;

    private boolean active;
    private byte itemId;
    private int count, pickupDelay, ageTicks;

    /** Khởi tạo ở trạng thái ngủ trong Object Pool. */
    public DroppedItem() {
        super(SIZE, SIZE, 0, 0);
    }

    /** Kích hoạt cụm vật phẩm tại tọa độ tâm (px, py) với vận tốc nảy nhẹ. */
    public void spawn(float px, float py, byte itemId, int count) {
        resetBody(px - SIZE * 0.5f, py - SIZE * 0.5f);
        vx = (Math.floorMod((int) px * 17 + itemId * 31 + count, 7) - 3) * 0.45f;
        vy = POP_VY;
        this.itemId = itemId;
        this.count = count;
        pickupDelay = PICKUP_DELAY;
        ageTicks = 0;
        active = true;
    }

    /** Cộng thêm số lượng vào cụm hiện tại không vượt quá maxStack, trả về phần dư. */
    public int addCount(int extra, int maxStack) {
        int space = Math.max(0, maxStack - count);
        int add = Math.min(extra, space);
        count += add;
        return extra - add;
    }

    /** Tắt cụm vật phẩm để trả slot về pool. */
    public void deactivate() {
        active = false;
        itemId = Lootable.ITEM_NONE;
        count = 0;
    }

    /** Cập nhật rơi, ma sát đất, lực hút nam châm và nhặt vào hotbar người chơi. */
    public void update(World world, Player player, int maxStack) {
        if (!active) {
            return;
        }
        if (++ageTicks >= MAX_AGE) {
            deactivate();
            return;
        }
        if (pickupDelay > 0) {
            pickupDelay--;
        }
        if (onGround) {
            vx *= 0.85f;
        }
        if (pickupDelay == 0 && player.canAcceptItem(itemId, maxStack)) {
            float dx = player.centerX() - centerX();
            float dy = player.centerY() - centerY();
            float distSq = dx * dx + dy * dy;
            if (distSq <= MAGNET_RADIUS * MAGNET_RADIUS && distSq > 1f) {
                float dist = (float) Math.sqrt(distSq);
                vx = dx / dist * MAGNET_SPEED;
                vy = dy / dist * MAGNET_SPEED;
            }
        }
        moveAndCollide(world);
        if (pickupDelay == 0 && overlapsEntity(player)) {
            count = player.pickupItem(itemId, count, maxStack);
            if (count <= 0) {
                deactivate();
            }
        }
    }

    /** Cho biết cụm vật phẩm đang tồn tại trên bản đồ hay đang rảnh trong pool. */
    public boolean isActive() { return active; }

    /** Trả mã vật phẩm của cụm rơi. */
    public byte itemId() { return itemId; }

    /** Trả số lượng vật phẩm trong cụm rơi. */
    public int count() { return count; }

    /** Trả số tick đã tồn tại để pool ưu tiên thu hồi cụm cũ nhất khi đầy. */
    public int ageTicks() { return ageTicks; }
}
