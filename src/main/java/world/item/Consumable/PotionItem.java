package world.item.Consumable;

import world.Lootable;
import world.entity.Player;

public final class PotionItem extends ConsumableItem {
    private static final int HEAL_AMOUNT = 50;

    public PotionItem(){
        super(Lootable.ITEM_POTION, 24);
    }

    @Override
    protected boolean consumeEffect(Player player){
        return player.heal(HEAL_AMOUNT);
    }
}
