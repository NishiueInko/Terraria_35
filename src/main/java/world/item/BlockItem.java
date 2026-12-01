package world.item;

import world.World;
import world.entity.Player;

/** Vật phẩm đặt khối địa hình rắn (Cỏ, Đất, Đá) với nhịp đặt 6 tick. */
public final class BlockItem extends PlaceableItem {
    /** Gắn mã vật phẩm với mã khối tương ứng trên bản đồ. */
    BlockItem(byte itemId, byte blockId) {
        super(itemId, 6, blockId);
    }

    /** Đặt khối rắn tại ô mục tiêu. */
    @Override
    protected boolean placeAt(World world, Player player, int tx, int ty) {
        return world.placeBlock(tx, ty, targetId(), player);
    }
}
