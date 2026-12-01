package world.item;

import world.Lootable;
import world.World;
import world.entity.Player;

public class GelItem extends Item{
    GelItem(){
        super(Lootable.ITEM_GEL, Player.MAX_STACK, 0);
    }

    @Override
    public boolean use(World world, Player player, int tx, int ty, boolean inReach){ return false; }
}
