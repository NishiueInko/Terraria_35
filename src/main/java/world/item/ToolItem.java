package world.item;

import world.World;
import world.entity.Player;

/** Lớp cha cho công cụ khai thác (Cuốc, Búa) có sức mạnh và yêu cầu ô nằm trong tầm với. */
public abstract class ToolItem extends Item {
    private final int power;

    /** Khởi tạo công cụ không xếp chồng (maxStack = 1). */
    protected ToolItem(byte id, int useTicks, int power) {
        super(id, 1, useTicks);
        this.power = power;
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

    /** Hành vi khai thác cụ thể của từng loại công cụ (đào khối hoặc đập tường). */
    protected abstract boolean applyTool(World world, int tx, int ty);
}
