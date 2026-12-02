package world.entity;

import client.InputHandler;
import java.awt.event.KeyEvent;
import world.Lootable;
import world.World;

/** Người chơi kế thừa LivingEntity, sở hữu Hotbar 9 ô đếm số lượng và cơ chế hồi sinh. */
public final class Player extends LivingEntity {
    /** Máu tối đa, số ô hotbar và trần xếp chồng mỗi ô. */
    public static final int MAX_HP = 100, HOTBAR_SIZE = 9, MAX_STACK = 999;
    /** Hitbox nhỏ hơn sprite và vừa qua hầm cao hai ô. */
    private static final int WIDTH = 24, HEIGHT = 44;
    /** Vận tốc đi và lực nhảy ban đầu tính theo pixel mỗi tick. */
    private static final float SPEED = 4f, JUMP_SPEED = 10.5f;
    /** Số tick hiển thị mỗi hình vung tay và tổng chu kỳ 4 hình. */
    private static final int SWING_FRAME_TICKS = 3, SWING_TICKS = 4 * SWING_FRAME_TICKS;

    private final byte[] hotbarIds = new byte[HOTBAR_SIZE];
    private final int[] hotbarCounts = new int[HOTBAR_SIZE];
    private int selectedSlot, walkTicks, swingTicks, useCooldown;

    /** Đặt chân trên mặt cỏ cột trung tâm và cấp sẵn Cuốc, Búa, Kiếm, Rìu ở 4 ô đầu. */
    public Player(World world) {
        super(WIDTH, HEIGHT, spawnX(), spawnY(world), MAX_HP);
        onGround = true;
        hotbarIds[0] = Lootable.ITEM_PICKAXE;
        hotbarCounts[0] = 1;
        hotbarIds[1] = Lootable.ITEM_HAMMER;
        hotbarCounts[1] = 1;
        hotbarIds[2] = Lootable.ITEM_SWORD;
        hotbarCounts[2] = 1;
        hotbarIds[3] = Lootable.ITEM_AXE;
        hotbarCounts[3] = 1;
    }

    /** Tính hoành độ xuất phát tại tâm cột giữa bản đồ. */
    private static float spawnX() {
        return (World.WIDTH / 2 + 0.5f) * World.TILE_SIZE - WIDTH / 2f;
    }

    /** Tính tung độ xuất phát ngay trên mặt cỏ cột giữa bản đồ. */
    private static float spawnY(World world) {
        return world.surfaceY(World.WIDTH / 2) * World.TILE_SIZE - HEIGHT;
    }

    /** Đọc điều khiển, tôn trọng đẩy lùi và cập nhật vật lý, hoạt ảnh. */
    public void update(World world, InputHandler input) {
        tickCombatTimers();
        if (useCooldown > 0) {
            useCooldown--;
        }
        if (!inKnockback()) {
            boolean left = input.down(KeyEvent.VK_A) || input.down(KeyEvent.VK_LEFT);
            boolean right = input.down(KeyEvent.VK_D) || input.down(KeyEvent.VK_RIGHT);
            vx = ((right ? 1 : 0) - (left ? 1 : 0)) * SPEED;
            if (vx != 0) {
                facingRight = vx > 0;
            }
        }
        if (onGround && (input.down(KeyEvent.VK_SPACE) || input.down(KeyEvent.VK_W)
            || input.down(KeyEvent.VK_UP))) {
            vy = -JUMP_SPEED;
        }
        selectSlot(input.selectedSlot());
        boolean dropThrough = input.down(KeyEvent.VK_S) || input.down(KeyEvent.VK_DOWN);
        moveAndCollide(world, dropThrough);
        walkTicks = onGround && vx != 0 ? (walkTicks + 1) % 56 : 0;
        if (swingTicks > 0) {
            swingTicks--;
        }
    }

    /** Hồi sinh đầy máu tại điểm xuất phát, miễn thương 60 tick và giữ nguyên hotbar. */
    public void respawn(World world) {
        restoreFullState(spawnX(), spawnY(world));
        onGround = true;
        hurtTicks = 60;
        useCooldown = 0;
        swingTicks = 0;
    }

    /** Kiểm tra hotbar còn chỗ cộng dồn hoặc ô trống cho vật phẩm hay không. */
    public boolean canAcceptItem(byte itemId, int maxStack) {
        if (itemId == Lootable.ITEM_NONE || maxStack <= 0) {
            return false;
        }
        for (int i = 0; i < HOTBAR_SIZE; i++) {
            if (hotbarIds[i] == Lootable.ITEM_NONE || (hotbarIds[i] == itemId && hotbarCounts[i] < maxStack)) {
                return true;
            }
        }
        return false;
    }

    /** Nhặt vật phẩm vào hotbar (ưu tiên cộng dồn ô sẵn có) và trả về số lượng còn dư. */
    public int pickupItem(byte itemId, int count, int maxStack) {
        if (itemId == Lootable.ITEM_NONE || count <= 0 || maxStack <= 0) {
            return Math.max(0, count);
        }
        int remaining = count;
        for (int i = 0; i < HOTBAR_SIZE && remaining > 0; i++) {
            if (hotbarIds[i] == itemId && hotbarCounts[i] < maxStack) {
                int add = Math.min(remaining, maxStack - hotbarCounts[i]);
                hotbarCounts[i] += add;
                remaining -= add;
            }
        }
        for (int i = 0; i < HOTBAR_SIZE && remaining > 0; i++) {
            if (hotbarIds[i] == Lootable.ITEM_NONE) {
                int add = Math.min(remaining, maxStack);
                hotbarIds[i] = itemId;
                hotbarCounts[i] = add;
                remaining -= add;
            }
        }
        return remaining;
    }

    /** Trừ 1 đơn vị ở ô đang chọn và xóa mã vật phẩm khi số lượng về 0. */
    public boolean consumeSelectedOne() {
        if (hotbarIds[selectedSlot] == Lootable.ITEM_NONE || hotbarCounts[selectedSlot] <= 0) {
            return false;
        }
        if (--hotbarCounts[selectedSlot] == 0) {
            hotbarIds[selectedSlot] = Lootable.ITEM_NONE;
        }
        return true;
    }

    /** Kiểm tra thời gian hồi chiêu dùng vật phẩm đã kết thúc hay chưa. */
    public boolean canUseItem() { return useCooldown == 0; }

    /** Kích hoạt thời gian hồi chiêu và chu kỳ hoạt ảnh vung tay. */
    public void triggerUse(int cooldownTicks) {
        useCooldown = Math.max(1, cooldownTicks);
        swingTicks = SWING_TICKS;
    }

    /** Chọn chỉ số ô hotbar hợp lệ trong đoạn 0..8. */
    public void selectSlot(int slot) {
        if (slot >= 0 && slot < HOTBAR_SIZE) {
            selectedSlot = slot;
        }
    }

    /** Đếm tổng số lượng của một mã vật phẩm trên toàn bộ 9 ô hotbar. */
    public int countItem(byte itemId) {
        int total = 0;
        for (int i = 0; i < HOTBAR_SIZE; i++) {
            if (hotbarIds[i] == itemId) {
                total += hotbarCounts[i];
            }
        }
        return total;
    }

    /** Trừ đúng amount đơn vị của itemId trên hotbar (gọi sau khi đã kiểm tra đủ). */
    public void consumeItem(byte itemId, int amount) {
        int remaining = amount;
        for (int i = 0; i < HOTBAR_SIZE && remaining > 0; i++) {
            if (hotbarIds[i] == itemId) {
                int take = Math.min(remaining, hotbarCounts[i]);
                hotbarCounts[i] -= take;
                remaining -= take;
                if (hotbarCounts[i] == 0) {
                    hotbarIds[i] = Lootable.ITEM_NONE;
                }
            }
        }
    }

    /** Gán trực tiếp mã vật phẩm và số lượng cho một ô hotbar (phục vụ chuyển đồ với rương). */
    public void setHotbarSlot(int slot, byte itemId, int count) {
        if (slot < 0 || slot >= HOTBAR_SIZE) {
            return;
        }
        if (itemId == Lootable.ITEM_NONE || count <= 0) {
            hotbarIds[slot] = Lootable.ITEM_NONE;
            hotbarCounts[slot] = 0;
        } else {
            hotbarIds[slot] = itemId;
            hotbarCounts[slot] = count;
        }
    }

    /** Trả chỉ số ô hotbar đang chọn (0..8). */
    public int selectedSlot() { return selectedSlot; }

    /** Trả mã vật phẩm tại ô đang chọn. */
    public byte selectedItemId() { return hotbarIds[selectedSlot]; }

    /** Trả mã vật phẩm tại một ô hotbar bất kỳ. */
    public byte hotbarItemId(int slot) { return hotbarIds[slot]; }

    /** Trả số lượng vật phẩm tại một ô hotbar bất kỳ. */
    public int hotbarCount(int slot) { return hotbarCounts[slot]; }

    /** Trả số khung cơ bản cho trạng thái đứng, nhảy hoặc đi. */
    public int frame() {
        return !onGround ? 5 : vx != 0 ? 6 + walkTicks / 4 : 0;
    }

    /** Trả số khung vung tay hoặc -1 khi dùng hoạt ảnh cơ bản. */
    public int swingFrame() {
        return swingTicks > 0 ? (SWING_TICKS - swingTicks) / SWING_FRAME_TICKS : -1;
    }
}
