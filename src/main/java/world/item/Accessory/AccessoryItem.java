package world.item.Accessory;

import world.World;
import world.entity.Player;
import world.item.Item;

public final class AccessoryItem extends Item {
    public AccessoryItem(byte id) {
        super(id, 1, 10);
    }

    @Override
    public boolean autoRepeats() { return false; }

    @Override
    public boolean use(World world, Player player, int tx, int ty, boolean inReach) {
        return player.selectedItemId() == id() && player.inventory().shiftClickBag(player.selectedSlot());
    }
}
