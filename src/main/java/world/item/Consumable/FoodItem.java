package world.item.Consumable;

import world.Lootable;
import world.entity.Player;

/** Thức ăn rơi từ sinh vật, hồi 20 máu khi người chơi đang thiếu máu (nhịp 18 tick). */
public final class FoodItem extends ConsumableItem {
    /** Lượng máu hồi phục cho mỗi miếng thức ăn. */
    private static final int HEAL_AMOUNT = 20;

    /** Khởi tạo vật phẩm thức ăn. */
    public FoodItem() {
        super(Lootable.ITEM_FOOD, 18);
    }

    /** Hồi máu cho người chơi nếu máu hiện tại nhỏ hơn máu tối đa. */
    @Override
    protected boolean consumeEffect(Player player) {
        return player.heal(HEAL_AMOUNT);
    }
}
