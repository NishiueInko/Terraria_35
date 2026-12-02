package world.item.Bow;

import world.Lootable;
import world.World;
import world.entity.Player;
import world.entity.Projectile;
import world.item.WeaponItem;

/** Cung theo bậc vật liệu, mỗi phát dùng một mũi tên gỗ. */
public final class BowItem extends WeaponItem {
    private final float speed;

    /** Khởi tạo cung với nhịp bắn, sát thương, lực đẩy và tốc độ tên. */
    public BowItem(byte id, int useTicks, int damage, float knockback, float speed) {
        super(id, useTicks, damage, knockback);
        this.speed = speed;
    }

    /** Lấy một mũi tên từ túi rồi bắn theo hướng ngắm. */
    @Override
    protected boolean attack(World world, Player player) {
        if (player.countItem(Lootable.ITEM_WOODEN_ARROW) == 0) {
            return false;
        }
        player.consumeItem(Lootable.ITEM_WOODEN_ARROW, 1);
        fireProjectile(world, player, Projectile.TYPE_WOODEN_ARROW, speed, 0.18f, 10, 180, 1);
        return true;
    }
}
