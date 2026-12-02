package world.item.Staff;

import world.World;
import world.entity.Player;
import world.entity.Projectile;
import world.item.WeaponItem;

/** Trượng phép dùng Mana để bắn đạn theo loại đá quý. */
public final class StaffItem extends WeaponItem {
    private final float speed;
    private final int manaCost, pierce;
    private final byte projectileType;

    /** Khởi tạo trượng với thông số đạn và lượng Mana tiêu hao. */
    public StaffItem(byte id, int useTicks, int damage, float knockback, float speed,
            int manaCost, byte projectileType, int pierce) {
        super(id, useTicks, damage, knockback);
        this.speed = speed;
        this.manaCost = manaCost;
        this.projectileType = projectileType;
        this.pierce = pierce;
    }

    /** Bắn đạn phép không chịu trọng lực khi đủ Mana. */
    @Override
    protected boolean attack(World world, Player player) {
        if (!player.consumeMana(manaCost)) {
            return false;
        }
        boolean ruby = projectileType == Projectile.TYPE_RUBY_BOLT;
        fireProjectile(world, player, projectileType, speed, 0f, ruby ? 12 : 10, ruby ? 105 : 90, pierce);
        return true;
    }
}
