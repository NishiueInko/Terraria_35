package world.item;

import world.World;
import world.entity.Player;

/** Lớp cha cho vũ khí cận chiến có sát thương và lực đẩy lùi, không bị giới hạn tầm ô. */
public abstract class WeaponItem extends Item {
    private final int damage;
    private final float knockback;

    /** Khởi tạo vũ khí không xếp chồng (maxStack = 1). */
    protected WeaponItem(byte id, int useTicks, int damage, float knockback) {
        super(id, 1, useTicks);
        this.damage = damage;
        this.knockback = knockback;
    }

    /** Luôn cho phép vung vũ khí bất kể con trỏ có nằm trong tầm 5,5 ô hay không. */
    @Override
    public final boolean use(World world, Player player, int tx, int ty, boolean inReach) {
        attack(world, player);
        return true;
    }

    /** Trả sát thương cơ bản của vũ khí. */
    protected final int damage() { return damage; }

    /** Trả lực đẩy lùi ngang của vũ khí. */
    protected final float knockback() { return knockback; }

    /** Thực thi vùng quét sát thương cụ thể của từng vũ khí. */
    protected abstract void attack(World world, Player player);
}
