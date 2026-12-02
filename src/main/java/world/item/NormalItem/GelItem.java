package world.item.NormalItem;

import world.Lootable;
import world.World;
import world.entity.Player;
import world.item.Item;

public class GelItem extends Item {
    public GelItem(){
        super(Lootable.ITEM_GEL, Player.MAX_STACK, 0);
    }

    @Override
    public boolean use(World world, Player player, int tx, int ty, boolean inReach){ return false; }
}
