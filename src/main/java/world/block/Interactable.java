package world.block;

import world.World;
import world.entity.Player;

/** Hợp đồng đa hình cho khối hỗ trợ tương tác chuột phải (Cửa, Rương). */
public interface Interactable {
    /** Thực thi tương tác chuột phải tại ô (tx, ty); trả true nếu trạng thái thay đổi. */
    boolean interact(World world, Player player, int tx, int ty);
}
