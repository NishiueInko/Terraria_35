package world.item.Pickaxe;

import world.Lootable;
import world.World;
import world.item.ToolItem;

/** Cuốc khai thác khối địa hình rắn (sức mạnh 10, nhịp vung 10 tick). */
public final class PickaxeItem extends ToolItem {
    /** Khởi tạo cuốc khởi đầu. */
    public PickaxeItem() {
        super(Lootable.ITEM_PICKAXE, 10, 10);
    }

    /** Đào khối tại ô mục tiêu theo sức mạnh của cuốc. */
    @Override
    protected boolean applyTool(World world, int tx, int ty) {
        return world.mineBlock(tx, ty, power());
    }
}
