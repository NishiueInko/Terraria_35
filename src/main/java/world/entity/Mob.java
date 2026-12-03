package world.entity;

import world.Lootable;
import world.World;

/** Lớp sinh vật trừu tượng dùng lại trong Object Pool, tách AI qua MobBehavior. */
public abstract class Mob extends LivingEntity implements Lootable {
    /** Thời lượng mặc định giữ trạng thái bị khiêu khích khi nhận sát thương. */
    private static final int DEFAULT_AGGRO_TICKS = 360;

    private final MobBehavior behavior;
    private final float moveSpeed, jumpSpeed, detectRange;
    private final int contactDamage;
    private boolean active;
    private int aggroTicks, aiTimer, aiDir, animTicks, offscreenTicks;

    /** Khởi tạo khung sinh vật ở trạng thái ngủ trong pool. */
    protected Mob(int width, int height, int maxHp, float moveSpeed, float jumpSpeed,
            float detectRange, int contactDamage, MobBehavior behavior) {
        super(width, height, 0, 0, maxHp);
        this.moveSpeed = moveSpeed;
        this.jumpSpeed = jumpSpeed;
        this.detectRange = detectRange;
        this.contactDamage = contactDamage;
        this.behavior = behavior;
    }

    /** Kích hoạt sinh vật tại tọa độ mới với đầy máu và bộ đếm AI sạch. */
    public void spawnAt(float px, float py) {
        restoreFullState(px, py);
        aggroTicks = 0;
        aiTimer = 0;
        aiDir = 0;
        animTicks = 0;
        offscreenTicks = 0;
        active = true;
    }

    /** Thu hồi sinh vật về trạng thái ngủ trong pool. */
    public final void deactivate() {
        active = false;
        aggroTicks = 0;
        offscreenTicks = 0;
    }

    /** Đếm số tick ngoài vùng hoạt động quanh người chơi; trả true khi quá ngưỡng thu hồi. */
    public final boolean tickOffscreen(boolean offscreen, int limit) {
        offscreenTicks = offscreen ? offscreenTicks + 1 : 0;
        return offscreenTicks >= limit;
    }

    /** Kích hoạt trạng thái bị khiêu khích khi sinh vật trúng đòn. */
    @Override
    protected void onDamaged(int amount) {
        provoke(DEFAULT_AGGRO_TICKS);
    }

    /** Cập nhật bộ đếm chiến đấu, chạy chiến lược AI, vật lý và hoạt ảnh. */
    public void update(World world, Player player) {
        if (!active) {
            return;
        }
        tickCombatTimers();
        if (aggroTicks > 0) {
            aggroTicks--;
        }
        behavior.tickAI(this, world, player);
        move(world);
        animTicks = (vx != 0 || !onGround) ? (animTicks + 1) % 24 : 0;
    }

    /** Di chuyển trên mặt đất mặc định cho các mob đi bộ. */
    protected void move(World world) {
        moveAndCollide(world);
    }

    /** Bay không trọng lực, tùy chọn xuyên khối và luôn giữ trong biên bản đồ. */
    protected final void moveFlying(World world, boolean noclip) {
        if (noclip) {
            x = Math.max(0, Math.min(World.PIXEL_WIDTH - width, x + vx));
            y = Math.max(0, Math.min(World.PIXEL_HEIGHT - height, y + vy));
            onGround = false;
        } else {
            moveAndCollide(world, true, true);
        }
    }

    /** Chuyển nhịp đi tuần tuần tự (đứng, trái, phải) không cấp phát bộ nhớ. */
    public final void nextAiStep() {
        if (--aiTimer <= 0) {
            aiDir = aiDir == 0 ? 1 : aiDir == 1 ? -1 : 0;
            aiTimer = aiDir == 0 ? 45 : 70;
        }
        applyHorizontalIntent(aiDir * moveSpeed * 0.6f);
    }

    /** Áp vận tốc ngang nếu không đang bị khóa đẩy lùi và cập nhật hướng mặt. */
    public final void applyHorizontalIntent(float desiredVx) {
        if (!inKnockback()) {
            vx = desiredVx;
            if (desiredVx != 0) {
                facingRight = desiredVx > 0;
            }
        }
    }

    /** Áp vận tốc bay theo hai trục nếu không đang bị đẩy lùi. */
    public final void applyFlyIntent(float desiredVx, float desiredVy) {
        applyHorizontalIntent(desiredVx);
        if (!inKnockback()) {
            vy = desiredVy;
        }
    }

    /** Nhảy vượt bậc khi chạm đất và có khối đặc chắn ngay trước chân. */
    public final void tryStepJump(World world) {
        if (!onGround || vx == 0) {
            return;
        }
        int frontCol = (int) Math.floor((vx > 0 ? x + width + 2f : x - 2f) / World.TILE_SIZE);
        int footRow = (int) Math.floor((y + height - 2f) / World.TILE_SIZE);
        if (world.isSolid(frontCol, footRow)) {
            vy = -jumpSpeed;
        }
    }

    /** Bật bộ đếm bị khiêu khích ít nhất bằng số tick yêu cầu. */
    public final void provoke(int ticks) {
        if (ticks > aggroTicks) {
            aggroTicks = ticks;
        }
    }

    /** Cho biết sinh vật đang hoạt động trên bản đồ hay đang rảnh trong pool. */
    public final boolean isActive() { return active; }

    /** Cho biết sinh vật đang bị khiêu khích/hoảng sợ hay không. */
    public final boolean isProvoked() { return aggroTicks > 0; }

    /** Trả tốc độ di chuyển cơ bản. */
    public final float moveSpeed() { return moveSpeed; }

    /** Trả vận tốc nhảy cơ bản. */
    public final float jumpSpeed() { return jumpSpeed; }

    /** Trả bán kính phát hiện người chơi tính bằng pixel. */
    public final float detectRange() { return detectRange; }

    /** Trả bộ đếm nhịp AI hiện tại. */
    public final int aiTimer() { return aiTimer; }

    /** Đặt lại bộ đếm nhịp của chiến lược AI. */
    public final void setAiTimer(int ticks) { aiTimer = ticks; }

    /** Giảm bộ đếm nhịp nếu còn dương và trả số tick còn lại. */
    public final int decAiTimer() {
        if (aiTimer > 0) {
            aiTimer--;
        }
        return aiTimer;
    }

    /** Trả sát thương chạm hiệu lực (lớp trung lập ghi đè về 0 khi chưa bị khiêu khích). */
    public int effectiveContactDamage() { return contactDamage; }

    /** Trả khung hoạt ảnh 0 hoặc 1 để vẽ sprite. */
    public final int animFrame() { return (animTicks / 12) & 1; }

    /** Trả mã loại sinh vật khớp với bảng TimePhase và AssetManager. */
    public abstract byte mobTypeId();
}
