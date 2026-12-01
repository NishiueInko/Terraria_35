package world;

import world.block.AirBlock;
import world.block.DirtBlock;
import world.block.StoneBlock;
import world.entity.Mob;
import world.entity.Player;
import world.wall.AirWall;
import world.wall.DirtWall;

/** Kiểm thử tích hợp lưới tường nền, đặt/phá khối-tường, va chạm Mob và tràn pool DroppedItem. */
public final class WorldIntegrationTest {
    /** Chạy các khẳng định cho Task 4. */
    public static void main(String[] args) {
        World world = new World();
        Player player = new Player(world);
        int cx = World.WIDTH / 2;
        int surface = world.surfaceY(cx);

        // Sinh tường nền tự nhiên dưới mặt cỏ, mặt cỏ thoáng nền trời
        assert world.getWallId(cx, surface) == AirWall.ID;
        assert world.getWallId(cx, surface + 1) == DirtWall.ID;

        // Review Focus #1: Cấm đập và cấm đặt Wall tại ô đang có Block đặc che khuất
        assert !world.mineWall(cx, surface + 1, 10);
        assert !world.placeWall(cx, surface, DirtWall.ID);
        assert world.mineBlock(cx, surface + 1, 10);
        assert world.getBlockId(cx, surface + 1) == AirBlock.ID;
        assert world.mineWall(cx, surface + 1, 10);
        assert world.getWallId(cx, surface + 1) == AirWall.ID;

        // Review Focus #2: Đặt Block tựa lên Wall nền thành công, nhưng cấm đặt đè lên Mob đang active
        int testCol = cx + 2;
        int testSurface = world.surfaceY(testCol);
        int airY = testSurface - 2;
        assert world.placeWall(testCol, testSurface - 1, DirtWall.ID);
        assert world.placeWall(testCol, airY, DirtWall.ID);
        assert world.placeBlock(testCol, airY, DirtBlock.ID, player);
        world.mineBlock(testCol, airY, 10);

        Mob mob = world.mobAt(0);
        mob.spawnAt(testCol * World.TILE_SIZE + 2, airY * World.TILE_SIZE + 2);
        assert !world.placeBlock(testCol, airY, StoneBlock.ID, player);
        mob.deactivate();
        assert world.placeBlock(testCol, airY, StoneBlock.ID, player);

        // Review Focus #5: Rơi vượt 128 cụm khác vị trí không lỗi và tự tái sử dụng slot cũ nhất
        for (int i = 0; i < World.DROP_POOL_SIZE + 10; i++) {
            for (int j = 0; j < World.DROP_POOL_SIZE; j++) {
                if (world.dropAt(j).isActive()) {
                    world.dropAt(j).update(world, player, Player.MAX_STACK);
                }
            }
            world.spawnDrop((10 + (i % 120) * 3) * World.TILE_SIZE, 10 * World.TILE_SIZE, Lootable.ITEM_STONE, 1);
        }
        int activeDrops = 0;
        for (int i = 0; i < world.dropCapacity(); i++) {
            if (world.dropAt(i).isActive()) activeDrops++;
        }
        assert activeDrops == World.DROP_POOL_SIZE;
    }
}
