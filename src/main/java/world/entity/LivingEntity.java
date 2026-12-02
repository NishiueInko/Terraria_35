package world.entity;

/** Thực thể sống có thanh máu, miễn thương tạm thời và quán tính đẩy lùi. */
public abstract class LivingEntity extends Entity implements Damageable {
    /** Số tick miễn thương và số tick khóa điều khiển ngang khi bị đẩy lùi. */
    public static final int HURT_IMMUNITY_TICKS = 20, KNOCKBACK_LOCK_TICKS = 8;

    protected final int maxHp;
    protected int hp, hurtTicks, knockbackTicks;
    protected boolean facingRight = true;

    /** Khởi tạo hitbox, vị trí và đầy máu ban đầu. */
    protected LivingEntity(int width, int height, float x, float y, int maxHp) {
        super(width, height, x, y);
        this.maxHp = maxHp;
        this.hp = maxHp;
    }

    /** Trừ máu, kích hoạt miễn thương, áp vận tốc đẩy lùi và báo lớp con. */
    @Override
    public final boolean takeDamage(int amount, float knockbackX, float knockbackY) {
        if (amount <= 0 || hurtTicks > 0 || isDead()) {
            return false;
        }
        int effective = mitigateDamage(amount);
        hp = Math.max(0, hp - effective);
        hurtTicks = HURT_IMMUNITY_TICKS;
        knockbackTicks = KNOCKBACK_LOCK_TICKS;
        vx = knockbackX;
        vy = knockbackY;
        onDamaged(effective);
        return true;
    }

    /** Hồi máu nếu đang sống và chưa đầy máu; trả true khi có hồi phục thực sự. */
    public final boolean heal(int amount) {
        if (amount <= 0 || isDead() || hp >= maxHp) {
            return false;
        }
        hp = Math.min(maxHp, hp + amount);
        return true;
    }

    /** Kiểm tra máu đã về 0 hay chưa. */
    @Override
    public final boolean isDead() { return hp <= 0; }

    /** Trả máu hiện tại. */
    public final int hp() { return hp; }

    /** Trả máu tối đa. */
    public final int maxHp() { return maxHp; }

    /** Trả số tick miễn thương còn lại. */
    public final int hurtTicks() { return hurtTicks; }

    /** Trả hướng mặt hiện tại. */
    public final boolean facingRight() { return facingRight; }

    /** Đổi hướng mặt (dùng khi quay theo con trỏ chuột lúc vung vũ khí). */
    public final void setFacingRight(boolean facingRight) { this.facingRight = facingRight; }

    /** Cho biết thực thể đang trong khoảng bị đẩy lùi hay không. */
    protected final boolean inKnockback() { return knockbackTicks > 0; }

    /** Giảm bộ đếm miễn thương và đẩy lùi mỗi tick. */
    protected final void tickCombatTimers() {
        if (hurtTicks > 0) {
            hurtTicks--;
        }
        if (knockbackTicks > 0) {
            knockbackTicks--;
        }
    }

    /** Khôi phục đầy máu, xóa bộ đếm chiến đấu và đặt lại vị trí. */
    protected final void restoreFullState(float newX, float newY) {
        resetBody(newX, newY);
        hp = maxHp;
        hurtTicks = 0;
        knockbackTicks = 0;
    }

    /** Điểm mở rộng để lớp con phản ứng ngay khi bị trúng đòn (ví dụ kích hoạt aggro). */
    protected void onDamaged(int amount) {}

    /** Cho lớp con điều chỉnh sát thương sau khi đã kiểm tra miễn thương. */
    protected int mitigateDamage(int amount) { return amount; }
}
