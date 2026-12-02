package world.crafting;

import world.World;
import world.entity.Player;

/** Hợp đồng kiểm tra điều kiện và thực thi chế tạo một công thức. */
public interface Craftable {
    /** Kiểm tra người chơi có đủ nguyên liệu và điều kiện trạm để chế tạo hay không. */
    boolean canCraft(World world, Player player);

    /** Trừ nguyên liệu và trao thành phẩm cho người chơi. */
    boolean craft(World world, Player player);
}