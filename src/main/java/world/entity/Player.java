package world.entity;

import client.InputHandler;
import java.awt.event.KeyEvent;
import java.util.Objects;
import world.Inventory;
import world.Lootable;
import world.World;

/** Người chơi có túi đồ, giáp, Mana và cơ chế hồi sinh. */
public final class Player extends LivingEntity {
    /** Giới hạn máu và Mana. */
    public static final int MAX_HP = 100, MAX_MANA = 100;
    /** Số ô trong hàng Hotbar. */
    public static final int HOTBAR_SIZE = Inventory.HOTBAR_SIZE;
    /** Giới hạn số lượng chung cho vật phẩm xếp chồng. */
    public static final int MAX_STACK = 999;
    /** Hitbox nhỏ hơn sprite và vừa qua hầm cao hai ô. */
    private static final int WIDTH = 24, HEIGHT = 44;
    /** Vận tốc đi và lực nhảy ban đầu tính theo pixel mỗi tick. */
    private static final float SPEED = 4f, JUMP_SPEED = 10.5f;
    private static final float BOOTS_SPEED = 5.6f, BALLOON_JUMP_SPEED = 12.6f, DOUBLE_JUMP_SPEED = 9.5f;
    private static final int REGEN_INTERVAL = 90;
    private static final float HOOK_SPEED = 16f, HOOK_PULL_SPEED = 11f, HOOK_STEP = 4f;
    private static final float HOOK_MAX_RANGE = 11f * World.TILE_SIZE, HOOK_STOP_DISTANCE = 12f;
    public static final int HOOK_NONE = 0, HOOK_FLYING = 1, HOOK_LATCHED = 2;

    /** Số tick hiển thị mỗi hình vung tay và tổng chu kỳ 4 hình. */
    private static final int SWING_FRAME_TICKS = 3, SWING_TICKS = 4 * SWING_FRAME_TICKS;

    private final Inventory inventory = new Inventory();
    private int selectedSlot, walkTicks, swingTicks, useCooldown;
    private int mana = MAX_MANA, manaRegenDelay, manaRegenTick;
    private float aimX, aimY;
    private boolean hasAim, jumpHeldPrev;
    private int airJumpsLeft, regenTicks;
    private int hookState, hookAngleIdx, hookTileX, hookTileY;
    private float hookX, hookY, hookStepX, hookStepY, hookDistance;

    /** Đặt chân trên mặt cỏ cột trung tâm và cấp sẵn Cuốc, Búa, Kiếm, Rìu ở 4 ô đầu. */
    public Player(World world) {
        super(WIDTH, HEIGHT, spawnX(), spawnY(world), MAX_HP);
        onGround = true;
        setHotbarSlot(0, Lootable.ITEM_PICKAXE, 1);
        setHotbarSlot(1, Lootable.ITEM_HAMMER, 1);
        setHotbarSlot(2, Lootable.ITEM_SWORD, 1);
        setHotbarSlot(3, Lootable.ITEM_AXE, 1);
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
        boolean jumpNow = input.down(KeyEvent.VK_SPACE) || input.down(KeyEvent.VK_W) || input.down(KeyEvent.VK_UP);
        boolean jumpEdge = jumpNow && !jumpHeldPrev;
        jumpHeldPrev = jumpNow;
        boolean hasCloud = inventory.hasAccessory(Lootable.ITEM_CLOUD_IN_BOTTLE);
        boolean hasBlizzard = inventory.hasAccessory(Lootable.ITEM_BLIZZARD_IN_BOTTLE);
        int airJumpCapacity = (hasCloud ? 1 : 0) + (hasBlizzard ? 1 : 0);
        if (onGround || isHookLatched()) airJumpsLeft = airJumpCapacity;
        else airJumpsLeft = Math.min(airJumpsLeft, airJumpCapacity);
        float jumpSpeed = inventory.hasAccessory(Lootable.ITEM_SHINY_RED_BALLOON) ? BALLOON_JUMP_SPEED : JUMP_SPEED;
        selectSlot(input.selectedSlot());

        if (input.consumeHookPress()) shootHook(world);
        if (inKnockback() || isDead()) releaseHook();
        if (hookState == HOOK_FLYING) advanceHook(world);
        if (isHookLatched() && !world.isSolid(hookTileX, hookTileY)) releaseHook();
        if (isHookLatched()) airJumpsLeft = airJumpCapacity;
        boolean jumpOffHook = isHookLatched() && jumpEdge;
        if (jumpOffHook) releaseHook();
        if (isHookLatched()) {
            pullTowardHook(world);
        } else {
            if (!inKnockback()) {
                boolean left = input.down(KeyEvent.VK_A) || input.down(KeyEvent.VK_LEFT);
                boolean right = input.down(KeyEvent.VK_D) || input.down(KeyEvent.VK_RIGHT);
                boolean hasBoots = inventory.hasAccessory(Lootable.ITEM_HERMES_BOOTS)
                    || inventory.hasAccessory(Lootable.ITEM_FLURRY_BOOTS);
                float speed = hasBoots ? BOOTS_SPEED : SPEED;
                vx = ((right ? 1 : 0) - (left ? 1 : 0)) * speed;
                if (vx != 0) facingRight = vx > 0;
            }
            if (jumpOffHook || (onGround && jumpNow)) {
                vy = -jumpSpeed;
            } else if (!inKnockback() && !onGround && jumpEdge && airJumpsLeft > 0) {
                vy = hasBlizzard ? -10.5f : -DOUBLE_JUMP_SPEED;
                airJumpsLeft--;
                world.notifyDoubleJump(this);
            }
            moveAndCollide(world, input.down(KeyEvent.VK_S) || input.down(KeyEvent.VK_DOWN));
            if (onGround) airJumpsLeft = airJumpCapacity;
        }
        if (!inventory.hasAccessory(Lootable.ITEM_BAND_OF_REGEN) || isDead() || hp == MAX_HP) {
            regenTicks = 0;
        } else if (++regenTicks >= REGEN_INTERVAL) {
            regenTicks = 0;
            if (heal(1)) world.notifyPlayerHealed(this, 1);
        }
        if (manaRegenDelay > 0) {
            manaRegenDelay--;
        } else if (mana < MAX_MANA && ++manaRegenTick >= (vx == 0 ? 4 : 8)) {
            mana++;
            manaRegenTick = 0;
        }
        walkTicks = onGround && vx != 0 ? (walkTicks + 1) % 56 : 0;
        if (swingTicks > 0) {
            swingTicks--;
        }
    }

    public boolean hasGrapplingHook() {
        return countItem(Lootable.ITEM_GRAPPLING_HOOK) > 0
            || inventory.cursorItemId() == Lootable.ITEM_GRAPPLING_HOOK;
    }

    public boolean shootHook(World world) {
        if (isDead() || inKnockback() || !hasGrapplingHook()) return false;
        float dx = aimX() - centerX(), dy = aimY() - centerY();
        float distance = (float) Math.hypot(dx, dy);
        if (!(distance > 0f) || !Float.isFinite(distance)) return false;
        hookX = centerX();
        hookY = centerY();
        hookStepX = dx / distance * HOOK_STEP;
        hookStepY = dy / distance * HOOK_STEP;
        hookDistance = 0f;
        hookAngleIdx = (int) Math.round(Math.atan2(dy, dx) * (8 / Math.PI)) & 15;
        hookState = HOOK_FLYING;
        world.notifyHookShot(this);
        return true;
    }

    public void releaseHook() { hookState = HOOK_NONE; }
    public boolean isHookActive() { return hookState != HOOK_NONE; }
    public boolean isHookLatched() { return hookState == HOOK_LATCHED; }
    public float hookX() { return hookX; }
    public float hookY() { return hookY; }
    public int hookAngleIndex() { return hookAngleIdx; }

    private void advanceHook(World world) {
        for (float step = 0; step < HOOK_SPEED; step += HOOK_STEP) {
            hookX += hookStepX;
            hookY += hookStepY;
            hookDistance += HOOK_STEP;
            int tx = (int) Math.floor(hookX / World.TILE_SIZE);
            int ty = (int) Math.floor(hookY / World.TILE_SIZE);
            if (hookDistance > HOOK_MAX_RANGE || !world.contains(tx, ty)) {
                releaseHook();
                return;
            }
            if (world.isSolid(tx, ty)) {
                hookState = HOOK_LATCHED;
                hookTileX = tx;
                hookTileY = ty;
                world.notifyHookLatch(hookX, hookY);
                return;
            }
        }
    }

    private void pullTowardHook(World world) {
        float dx = hookX - centerX(), dy = hookY - centerY();
        float distance = (float) Math.hypot(dx, dy);
        if (distance <= HOOK_STOP_DISTANCE) {
            vx = vy = 0f;
            return;
        }
        vx = dx / distance * HOOK_PULL_SPEED;
        vy = dy / distance * HOOK_PULL_SPEED;
        moveAndCollide(world, false, true);
        vx = vy = 0f;
    }

    private void resetMobility() {
        releaseHook();
        airJumpsLeft = regenTicks = 0;
        jumpHeldPrev = false;
    }

    @Override
    protected void onDamaged(int amount) {
        releaseHook();
    }

    /** Hồi sinh đầy máu và Mana tại điểm xuất phát, miễn thương 60 tick và trả đồ đang cầm. */
    public void respawn(World world) {
        restoreFullState(spawnX(), spawnY(world));
        resetMobility();
        onGround = true;
        hurtTicks = 60;
        useCooldown = 0;
        swingTicks = 0;
        mana = MAX_MANA;
        manaRegenDelay = 0;
        manaRegenTick = 0;
        inventory.returnCursor(world, this);
    }

    /** Đặt lại nhân vật mới hoàn toàn với 4 công cụ khởi đầu tại điểm xuất phát. */
    public void resetNewPlayer(World world) {
        inventory.clearCursor();
        inventory.bag().clear();
        for (int i = 0; i < Inventory.ARMOR_SIZE; i++) {
            inventory.setArmorSlot(i, Lootable.ITEM_NONE);
        }
        for (int i = 0; i < Inventory.ACCESSORY_SIZE; i++) {
            inventory.setAccessorySlot(i, Lootable.ITEM_NONE);
        }
        respawn(world);
        walkTicks = 0;
        hasAim = false;
        facingRight = true;
        setHotbarSlot(0, Lootable.ITEM_PICKAXE, 1);
        setHotbarSlot(1, Lootable.ITEM_HAMMER, 1);
        setHotbarSlot(2, Lootable.ITEM_SWORD, 1);
        setHotbarSlot(3, Lootable.ITEM_AXE, 1);
        selectedSlot = 0;
    }

    /** Khôi phục vị trí, máu, Mana và ô hotbar đã lưu (kẹp an toàn trong biên). */
    public void restoreSavedState(float savedX, float savedY, int savedHp, int savedMana, int savedSlot) {
        float clampedX = Math.max(0f, Math.min(World.PIXEL_WIDTH - WIDTH, savedX));
        float clampedY = Math.max(0f, Math.min(World.PIXEL_HEIGHT - HEIGHT, savedY));
        restoreFullState(clampedX, clampedY);
        resetMobility();
        hp = Math.max(1, Math.min(MAX_HP, savedHp));
        mana = Math.max(0, Math.min(MAX_MANA, savedMana));
        manaRegenDelay = 0;
        manaRegenTick = 0;
        useCooldown = 0;
        swingTicks = 0;
        selectedSlot = Math.max(0, Math.min(HOTBAR_SIZE - 1, savedSlot));
    }

    /** Trả túi đồ, khe giáp và trạng thái con trỏ của người chơi. */
    public Inventory inventory() { return inventory; }

    /** Trả tổng điểm phòng thủ từ giáp đang mặc. */
    public int defense() { return inventory.defense(); }

    /** Giảm sát thương theo phòng thủ, giữ tối thiểu một điểm. */
    @Override
    protected int mitigateDamage(int amount) { return Math.max(1, amount - defense()); }

    /** Trả số Mana còn lại. */
    public int mana() { return mana; }

    /** Trả sức chứa tối đa của thanh Mana. */
    public int maxMana() { return MAX_MANA; }

    /** Trừ Mana và trì hoãn hồi phục sau khi dùng thành công. */
    public boolean consumeMana(int cost) {
        if (cost < 0 || mana < cost) {
            return false;
        }
        mana -= cost;
        manaRegenDelay = 90;
        manaRegenTick = 0;
        return true;
    }

    /** Lưu tọa độ ngắm theo pixel trong thế giới. */
    public void setAim(float x, float y) {
        aimX = x;
        aimY = y;
        hasAim = true;
    }

    /** Trả hoành độ ngắm, mặc định ngay trước mặt người chơi. */
    public float aimX() { return hasAim ? aimX : centerX() + (facingRight ? 1f : -1f); }

    /** Trả tung độ ngắm, mặc định ngang tâm người chơi. */
    public float aimY() { return hasAim ? aimY : centerY(); }

    /** Kiểm tra túi còn chỗ cộng dồn hoặc ô trống cho vật phẩm hay không. */
    public boolean canAcceptItem(byte itemId, int maxStack) {
        return inventory.bag().canAccept(itemId, maxStack);
    }

    /** Nhặt vật phẩm vào túi (ưu tiên cộng dồn ô sẵn có) và trả về số lượng còn dư. */
    public int pickupItem(byte itemId, int count, int maxStack) {
        return inventory.bag().deposit(itemId, count, maxStack);
    }

    /** Trừ 1 đơn vị ở ô đang chọn và xóa mã vật phẩm khi số lượng về 0. */
    public boolean consumeSelectedOne() {
        int count = bagCount(selectedSlot);
        if (count == 0) {
            return false;
        }
        setBagSlot(selectedSlot, selectedItemId(), count - 1);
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

    /** Đếm tổng số lượng của một mã vật phẩm trong túi. */
    public int countItem(byte itemId) {
        return inventory.bag().countItem(itemId);
    }

    /** Trừ đúng amount đơn vị của itemId trong túi (gọi sau khi đã kiểm tra đủ). */
    public void consumeItem(byte itemId, int amount) {
        inventory.bag().consumeItem(itemId, amount);
    }

    /** Gán trực tiếp mã vật phẩm và số lượng cho một ô hotbar. */
    public void setHotbarSlot(int slot, byte itemId, int count) {
        if (slot >= 0 && slot < HOTBAR_SIZE) {
            setBagSlot(slot, itemId, count);
        }
    }

    /** Trả mã vật phẩm tại một ô túi bất kỳ (0..35). */
    public byte bagItemId(int slot) { return inventory.bag().itemId(slot); }

    /** Trả số lượng vật phẩm tại một ô túi bất kỳ (0..35). */
    public int bagCount(int slot) { return inventory.bag().count(slot); }

    /** Gán mã vật phẩm và số lượng cho một ô trong túi. */
    public void setBagSlot(int slot, byte id, int count) { inventory.bag().setSlot(slot, id, count); }

    /** Trả chỉ số ô hotbar đang chọn (0..8). */
    public int selectedSlot() { return selectedSlot; }

    /** Trả mã vật phẩm tại ô đang chọn. */
    public byte selectedItemId() { return bagItemId(selectedSlot); }

    /** Trả mã vật phẩm tại một ô hotbar bất kỳ. */
    public byte hotbarItemId(int slot) { return bagItemId(Objects.checkIndex(slot, HOTBAR_SIZE)); }

    /** Trả số lượng vật phẩm tại một ô hotbar bất kỳ. */
    public int hotbarCount(int slot) { return bagCount(Objects.checkIndex(slot, HOTBAR_SIZE)); }

    /** Trả số khung cơ bản cho trạng thái đứng, nhảy hoặc đi. */
    public int frame() {
        return !onGround ? 5 : vx != 0 ? 6 + walkTicks / 4 : 0;
    }

    /** Trả số khung vung tay hoặc -1 khi dùng hoạt ảnh cơ bản. */
    public int swingFrame() {
        return swingTicks > 0 ? (SWING_TICKS - swingTicks) / SWING_FRAME_TICKS : -1;
    }
}
