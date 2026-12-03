package world.item.Consumable;

import world.World;
import world.entity.Player;
import world.item.Item;

/** Lớp cha cho vật phẩm tiêu hao trực tiếp lên người chơi, tự trừ 1 đơn vị khi có tác dụng. */
public abstract class ConsumableItem extends Item {
    /** Khởi tạo vật phẩm tiêu hao có trần xếp chồng 999. */
    protected ConsumableItem(byte id, int useTicks) {
        super(id, Player.MAX_STACK, useTicks);
    }

    /** Áp dụng hiệu ứng tiêu hao; chỉ trừ 1 đơn vị nếu hiệu ứng thực sự xảy ra. */
    @Override
    public final boolean use(World world, Player player, int tx, int ty, boolean inReach) {
        int hpBefore = player.hp();
        if (!consumeEffect(player)) {
            return false;
        }
        player.consumeSelectedOne();
        if (player.hp() > hpBefore) world.notifyPlayerHealed(player, player.hp() - hpBefore);
        return true;
    }

    /** Thực thi hiệu ứng lên người chơi, trả false nếu không cần dùng (ví dụ đã đầy máu). */
    protected abstract boolean consumeEffect(Player player);
}
