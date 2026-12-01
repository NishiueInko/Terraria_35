package world.item;

import world.World;
import world.entity.Player;

/** Vật phẩm đặt tường nền (Tường Đất, Tường Đá) với nhịp đặt 5 tick. */
public final class WallItem extends PlaceableItem {
    /** Gắn mã vật phẩm với mã tường nền tương ứng trên bản đồ. */
    WallItem(byte itemId, byte wallId) {
        super(itemId, 5, wallId);
    }

    /** Đặt tường nền tại ô thoáng mục tiêu. */
    @Override
    protected boolean placeAt(World world, Player player, int tx, int ty) {
        return world.placeWall(tx, ty, targetId());
    }
}
