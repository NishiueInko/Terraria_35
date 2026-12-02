package world.crafting;

import world.World;
import world.block.AirBlock;
import world.entity.Player;

/** Công thức chế tạo trực tiếp bằng tay ở bất kỳ vị trí nào. */
public final class HandRecipe extends Recipe {
    HandRecipe(byte resultId, int resultCount, byte ing1, int amt1) {
        super(resultId, resultCount, new byte[]{ing1}, new int[]{amt1});
    }

    HandRecipe(byte resultId, int resultCount, byte ing1, int amt1, byte ing2, int amt2) {
        super(resultId, resultCount, new byte[]{ing1, ing2}, new int[]{amt1, amt2});
    }

    @Override public byte requiredStationId() { return AirBlock.ID; }
    @Override protected boolean hasRequiredStation(World world, Player player) { return true; }
}