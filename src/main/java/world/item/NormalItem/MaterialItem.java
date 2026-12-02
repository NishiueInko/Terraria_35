package world.item.NormalItem;

import world.World;
import world.entity.Player;
import world.item.Item;

/** Vật liệu chế tạo hoặc đạn dược có thể xếp chồng trong túi. */
public final class MaterialItem extends Item {
    /** Đăng ký vật liệu với giới hạn xếp chồng chung. */
    public MaterialItem(byte id) {
        super(id, Player.MAX_STACK, 1);
    }

    /** Vật liệu không có tác dụng khi dùng trực tiếp. */
    @Override
    public boolean use(World world, Player player, int tx, int ty, boolean inReach) {
        return false;
    }
}
