package world.crafting;

import world.World;
import world.entity.Player;

/** Công thức yêu cầu người chơi đứng gần một khối trạm chế tạo cụ thể (bán kính 4 ô). */
public final class StationRecipe extends Recipe {
    private static final int STATION_RADIUS = 4;
    private final byte stationBlockId;

    StationRecipe(byte stationBlockId, byte resultId, int resultCount, byte ing1, int amt1) {
        super(resultId, resultCount, new byte[]{ing1}, new int[]{amt1});
        this.stationBlockId = stationBlockId;
    }

    StationRecipe(byte stationBlockId, byte resultId, int resultCount, byte ing1, int amt1, byte ing2, int amt2) {
        super(resultId, resultCount, new byte[]{ing1, ing2}, new int[]{amt1, amt2});
        this.stationBlockId = stationBlockId;
    }

    @Override public byte requiredStationId() { return stationBlockId; }

    @Override
    protected boolean hasRequiredStation(World world, Player player) {
        return world.hasNearbyBlock(player, stationBlockId, STATION_RADIUS);
    }
}