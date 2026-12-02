package world.item;

import world.World;
import world.entity.Player;

/** Lớp cha cho vũ khí có sát thương và lực đẩy lùi, dùng được ngoài tầm tương tác ô. */
public abstract class WeaponItem extends Item {
    private final int damage;
    private final float knockback;

    /** Khởi tạo vũ khí không xếp chồng (maxStack = 1). */
    protected WeaponItem(byte id, int useTicks, int damage, float knockback) {
        super(id, 1, useTicks);
        this.damage = damage;
        this.knockback = knockback;
    }

    /** Trả kết quả tấn công để chỉ bật hồi chiêu khi dùng vũ khí thành công. */
    @Override
    public final boolean use(World world, Player player, int tx, int ty, boolean inReach) {
        return attack(world, player);
    }

    /** Trả sát thương cơ bản của vũ khí. */
    protected final int damage() { return damage; }

    /** Trả lực đẩy lùi ngang của vũ khí. */
    protected final float knockback() { return knockback; }

    /** Bắn từ tâm người chơi, dùng hướng mặt nếu con trỏ trùng tâm. */
    protected final void fireProjectile(World world, Player player, byte type, float speed,
            float gravity, int size, int lifeTicks, int pierce) {
        float cx = player.centerX(), cy = player.centerY();
        float dx = player.aimX() - cx, dy = player.aimY() - cy;
        float length = (float) Math.sqrt(dx * dx + dy * dy);
        if (length < 0.001f) {
            dx = player.facingRight() ? 1f : -1f;
            dy = 0f;
            length = 1f;
        }
        world.projectiles().spawn(type, true, false, cx, cy, dx / length * speed, dy / length * speed,
            gravity, size, size, damage, knockback, lifeTicks, pierce);
    }

    /** Tấn công và trả true nếu vũ khí đã được sử dụng. */
    protected abstract boolean attack(World world, Player player);
}
