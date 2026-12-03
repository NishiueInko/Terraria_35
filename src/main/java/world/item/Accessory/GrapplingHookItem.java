package world.item.Accessory;

import world.Lootable;
import world.World;
import world.entity.Player;
import world.item.Item;

public final class GrapplingHookItem extends Item {
    public GrapplingHookItem() {
        super(Lootable.ITEM_GRAPPLING_HOOK, 1, 12);
    }

    @Override
    public boolean autoRepeats() { return false; }

    @Override
    public boolean use(World world, Player player, int tx, int ty, boolean inReach) {
        return player.shootHook(world);
    }
}
