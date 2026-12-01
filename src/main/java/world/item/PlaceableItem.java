package world.item;

import world.World;
import world.entity.Player;

/** Lớp cha cho vật phẩm đặt lên lưới (khối hoặc tường nền), tự trừ 1 đơn vị khi đặt thành công. */
public abstract class PlaceableItem extends Item {
    private final byte targetId;

    /** Khởi tạo vật phẩm đặt lưới có trần xếp chồng 999. */
    protected PlaceableItem(byte id, int useTicks, byte targetId) {
        super(id, Player.MAX_STACK, useTicks);
        this.targetId = targetId;
    }

    /** Vật phẩm đặt lưới hiển thị khung chọn ô trong tầm với. */
    @Override
    public final boolean targetsTile() { return true; }

    /** Đặt xuống lưới khi trong tầm; chỉ tiêu hao 1 đơn vị nếu đặt thành công. */
    @Override
    public final boolean use(World world, Player player, int tx, int ty, boolean inReach) {
        if (!inReach || !placeAt(world, player, tx, ty)) {
            return false;
        }
        player.consumeSelectedOne();
        return true;
    }

    /** Trả mã khối hoặc mã tường nền sẽ được đặt lên bản đồ. */
    protected final byte targetId() { return targetId; }

    /** Thực thi thao tác đặt cụ thể lên lưới thế giới. */
    protected abstract boolean placeAt(World world, Player player, int tx, int ty);
}
