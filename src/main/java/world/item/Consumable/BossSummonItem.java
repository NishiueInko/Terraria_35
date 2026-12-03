package world.item.Consumable;

import world.Lootable;
import world.World;
import world.entity.Player;
import world.item.Item;

/** Vật phẩm triệu hồi một loại boss. */
public final class BossSummonItem extends Item {
    private final byte bossType;

    public BossSummonItem() {
        this(Lootable.ITEM_BOSS_EYE, World.BOSS_EYE);
    }

    public BossSummonItem(byte itemId, byte bossType) {
        super(itemId, 20, 1);
        this.bossType = bossType;
    }

    @Override
    public boolean use(World world, Player player, int tx, int ty, boolean inReach) {
        return player.selectedItemId() == id() && world.summonBoss(player, bossType) && player.consumeSelectedOne();
    }
}
