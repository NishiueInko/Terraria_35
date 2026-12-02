package world.item.Sword;

import world.Lootable;
import world.World;
import world.entity.Player;
import world.item.WeaponItem;

/** Kiếm ngắn quét hộp sát thương 44x48 trước mặt người chơi (15 sát thương, nhịp 14 tick). */
public final class SwordItem extends WeaponItem {
    /** Khởi tạo kiếm khởi đầu. */
    public SwordItem() {
        super(Lootable.ITEM_SWORD, 14, 15, 5.5f);
    }

    /** Quét vùng chém theo hướng nhìn hiện tại và đẩy lùi sinh vật trúng đòn. */
    @Override
    protected void attack(World world, Player player) {
        boolean right = player.facingRight();
        float boxX = right ? player.centerX() - 4f : player.centerX() - 40f;
        float boxY = player.centerY() - 24f;
        world.attackMobs(boxX, boxY, 44f, 48f, damage(), right ? knockback() : -knockback(), -3.5f);
    }
}
