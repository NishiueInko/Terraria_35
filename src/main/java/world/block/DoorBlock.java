package world.block;

import client.AssetManager;
import java.awt.image.BufferedImage;
import world.World;
import world.entity.Player;

/** Lớp cha trừu tượng cho cửa gỗ 2 ô dọc hỗ trợ đóng/mở bằng chuột phải. */
public abstract class DoorBlock extends Block implements Interactable {
    @Override
    public final boolean isFullOpaque() { return false; }

    @Override
    public final boolean isBreakable() { return true; }

    @Override
    public final int requiredPower() { return 5; }

    @Override
    public final byte lootItemId() { return ITEM_DOOR; }

    @Override
    public final int lootCount() { return 1; }

    /** Trả 1 nếu là nửa dưới cửa (ô phía trên cùng loại), ngược lại trả 0 (nửa trên). */
    @Override
    public final int renderVariant(World world, int x, int y) {
        return world.getBlockId(x, y - 1) == world.getBlockId(x, y) ? 1 : 0;
    }

    /** Đóng hoặc mở đồng bộ cả 2 ô cửa khi người chơi nhấn chuột phải. */
    @Override
    public final boolean interact(World world, Player player, int tx, int ty) {
        return world.toggleDoor(tx, ty, player);
    }

    @Override
    public final BufferedImage icon(AssetManager assets) { return assets.itemIcon(ITEM_DOOR); }
}
