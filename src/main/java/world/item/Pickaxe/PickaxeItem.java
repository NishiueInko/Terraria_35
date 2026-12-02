package world.item.Pickaxe;

import world.Lootable;
import world.World;
import world.block.ToolType;
import world.item.ToolItem;

/** Cuốc khai thác khối địa hình và quặng theo bậc sức mạnh (Khởi đầu/Đồng/Sắt/Vàng). */
public final class PickaxeItem extends ToolItem {
    /** Khởi tạo cuốc khởi đầu (sức mạnh 10, nhịp vung 10 tick). */
    public PickaxeItem() {
        this(Lootable.ITEM_PICKAXE, 10, 10);
    }

    /** Khởi tạo cuốc cấu hình theo mã vật phẩm, nhịp vung và sức mạnh đào. */
    public PickaxeItem(byte id, int useTicks, int power) {
        super(id, useTicks, power, ToolType.PICKAXE);
    }

    /** Đào khối tại ô mục tiêu theo sức mạnh và loại công cụ PICKAXE. */
    @Override
    protected boolean applyTool(World world, int tx, int ty) {
        return world.mineBlock(tx, ty, power(), toolType());
    }
}
