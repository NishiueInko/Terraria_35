package world.item.Hammer;

import world.Lootable;
import world.World;
import world.block.ToolType;
import world.item.ToolItem;

/** Búa phá tường nền lộ sáng (sức mạnh 10, nhịp vung 10 tick). */
public final class HammerItem extends ToolItem {
    /** Khởi tạo búa khởi đầu. */
    public HammerItem() {
        super(Lootable.ITEM_HAMMER, 10, 10, ToolType.HAMMER);
    }

    /** Đập tường nền tại ô thoáng theo sức mạnh của búa. */
    @Override
    protected boolean applyTool(World world, int tx, int ty) {
        return world.mineWall(tx, ty, power());
    }
}
