package world.item;

import world.World;
import world.block.ToolType;
import world.entity.Player;

/** Lớp cha cho công cụ khai thác (Cuốc, Búa, Rìu) có sức mạnh, loại công cụ và yêu cầu trong tầm với. */
public abstract class ToolItem extends Item {
    private final int power;
    private final ToolType toolType;

    /** Khởi tạo công cụ không xếp chồng (maxStack = 1) gắn với loại công cụ tương ứng. */
    protected ToolItem(byte id, int useTicks, int power, ToolType toolType) {
        super(id, 1, useTicks);
        this.power = power;
        this.toolType = toolType;
    }

    /** Công cụ luôn hiển thị khung chọn ô trong tầm với. */
    @Override
    public final boolean targetsTile() { return true; }

    /** Chỉ thực thi công cụ khi ô mục tiêu nằm trong tầm tương tác. */
    @Override
    public final boolean use(World world, Player player, int tx, int ty, boolean inReach) {
        return inReach && applyTool(world, tx, ty);
    }

    /** Trả sức mạnh khai thác của công cụ. */
    protected final int power() { return power; }

    /** Trả loại công cụ để đối chiếu đa hình với khối. */
    protected final ToolType toolType() { return toolType; }

    /** Hành vi khai thác cụ thể của từng loại công cụ (đào khối, chặt cây hoặc đập tường). */
    protected abstract boolean applyTool(World world, int tx, int ty);
}
