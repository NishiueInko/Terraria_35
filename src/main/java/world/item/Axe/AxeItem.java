package world.item.Axe;

import world.Lootable;
import world.World;
import world.block.ToolType;
import world.item.ToolItem;

/** Rìu chặt thân cây gỗ (sức mạnh 10, nhịp vung 11 tick). */
public final class AxeItem extends ToolItem {
    /** Khởi tạo rìu khởi đầu. */
    public AxeItem() {
        this(Lootable.ITEM_AXE, 11, 10);
    }

    /** Khởi tạo rìu cấu hình theo mã vật phẩm, nhịp vung và sức mạnh. */
    public AxeItem(byte id, int useTicks, int power) {
        super(id, useTicks, power, ToolType.AXE);
    }

    /** Chặt thân cây tại ô mục tiêu bằng loại công cụ AXE. */
    @Override
    protected boolean applyTool(World world, int tx, int ty) {
        return world.mineBlock(tx, ty, power(), toolType());
    }
}
