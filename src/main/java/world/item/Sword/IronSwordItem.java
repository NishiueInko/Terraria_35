package world.item.Sword;

import world.Lootable;
import world.World;
import world.entity.Player;
import world.item.WeaponItem;

public class IronSwordItem extends WeaponItem {
    public IronSwordItem() {
        super(Lootable.ITEM_IRON_SWORD, 12, 28, 6.5f);
    }

    @Override
    protected void attack(World world, Player player) {
        boolean right = player.facingRight();
        float boxX = right ? player.centerX() - 4f : player.centerX() - 40f;
        float boxY = player.centerY() - 24f;
        world.attackMobs(boxX, boxY, 44f, 48f, damage(), right ? knockback() : -knockback(), -3.5f);
    }
}
