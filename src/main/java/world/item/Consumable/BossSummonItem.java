package world.item.Consumable;

import world.Lootable;
import world.World;
import world.entity.Player;
import world.item.Item;

/** Mắt khả nghi dùng để triệu hồi Eye of Cthulhu vào ban đêm. */
public final class BossSummonItem extends Item {
    /** Khởi tạo vật phẩm triệu hồi với giới hạn 20 Mắt mỗi ô. */
    public BossSummonItem() {
        super(Lootable.ITEM_BOSS_EYE, 20, 1);
    }

    /** Trừ một Mắt ở ô đang chọn sau khi triệu hồi thành công. */
    @Override
    public boolean use(World world, Player player, int tx, int ty, boolean inReach) {
        return player.selectedItemId() == id() && world.summonBoss(player) && player.consumeSelectedOne();
    }
}
