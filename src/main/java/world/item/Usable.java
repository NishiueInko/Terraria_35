package world.item;

import world.World;
import world.entity.Player;

/** Hợp đồng đa hình cho mọi vật phẩm có thể sử dụng trên tay người chơi. */
public interface Usable {
    /** Thực thi hành vi vật phẩm; trả true nếu hành động thành công và kích hoạt hồi chiêu. */
    boolean use(World world, Player player, int tx, int ty, boolean inReach);
}
