package world.item.Sword;

import world.Lootable;
import world.World;
import world.entity.Player;
import world.item.WeaponItem;

/** Kiếm cận chiến quét hộp sát thương 44x48 trước mặt người chơi, cấu hình theo bậc. */
public final class SwordItem extends WeaponItem {
    /** Khởi tạo kiếm khởi đầu (15 sát thương, nhịp 14 tick, đẩy lùi 5.5). */
    public SwordItem() {
        this(Lootable.ITEM_SWORD, 14, 15, 5.5f);
    }

    /** Khởi tạo kiếm cấu hình theo mã vật phẩm, nhịp vung, sát thương và lực đẩy lùi. */
    public SwordItem(byte id, int useTicks, int damage, float knockback) {
        super(id, useTicks, damage, knockback);
    }

    /** Quét vùng chém theo hướng nhìn hiện tại và đẩy lùi sinh vật trúng đòn. */
    @Override
    protected boolean attack(World world, Player player) {
        boolean right = player.facingRight();
        float boxX = right ? player.centerX() - 4f : player.centerX() - 40f;
        float boxY = player.centerY() - 24f;
        world.attackMobs(boxX, boxY, 44f, 48f, damage(), right ? knockback() : -knockback(), -3.5f);
        return true;
    }
}
