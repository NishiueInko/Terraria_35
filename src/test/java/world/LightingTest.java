package world;

import world.block.AirBlock;
import world.block.StoneBlock;
import world.block.TorchBlock;
import world.entity.Player;
import world.time.WorldTime;
import world.wall.AirWall;

/** Kiểm thử hệ thống ánh sáng BFS Zero-GC, Đuốc và quy tắc điểm tựa. */
public final class LightingTest {
    public static void main(String[] args) {
        World world = new World();
        Player player = new Player(world);
        world.lightMap().updateIfNeeded(world);
        int cx = World.WIDTH / 2;
        int surface = world.surfaceY(cx);

        // 1. Trời ban ngày sáng 15 ngay trên mặt cỏ.
        assert world.lightLevel(cx, surface - 1) == LightMap.MAX_LIGHT : "Ban ngày phải sáng 15";
        assert !world.lightMap().isDirty() : "Sau updateIfNeeded dirty phải là false";

        // 2. Tìm một ô hang sâu tối mức 0 có ô thoáng bên phải và ô đá rắn bên trái.
        int caveX = -1, caveY = -1;
        for (int x = 10; x < World.WIDTH - 10 && caveX < 0; x++) {
            int s = world.surfaceY(x);
            for (int y = s + 20; y < World.HEIGHT - 8; y++) {
                if (world.getBlockId(x, y) == AirBlock.ID
                    && world.getBlockId(x + 1, y) == AirBlock.ID
                    && world.getBlockId(x - 1, y) == StoneBlock.ID
                    && world.lightLevel(x, y) == 0) {
                    caveX = x;
                    caveY = y;
                    break;
                }
            }
        }
        assert caveX >= 0 : "Phải tìm thấy hang sâu tối mức 0 cạnh đá";

        // 3. Ban đêm trời ngoài mặt đất giảm xuống mức 5.
        world.time().setTicks(WorldTime.NIGHT_START + 1000);
        world.lightMap().updateIfNeeded(world);
        assert world.lightLevel(cx, surface - 1) == 5 : "Ban đêm trời phải sáng 5, thực tế=" + world.lightLevel(cx, surface - 1);

        // 4. Đặt TorchBlock trong hang sâu → tâm 15, ô thoáng kề 14, đá rắn kề 12.
        assert world.placeBlock(caveX, caveY, TorchBlock.ID, player) : "Phải đặt được đuốc trong hang có tường nền";
        assert world.lightMap().isDirty() : "Đặt đuốc phải bật dirty";
        world.lightMap().updateIfNeeded(world);
        assert world.lightLevel(caveX, caveY) == 15 : "Ô đuốc phải sáng 15";
        assert world.lightLevel(caveX + 1, caveY) == 14 : "Ô thoáng kề đuốc phải sáng 14";
        assert world.lightLevel(caveX - 1, caveY) == 12 : "Ô đá rắn kề đuốc phải sáng 12";

        // 5. Gọi updateIfNeeded lần 2 không dirty.
        world.lightMap().updateIfNeeded(world);
        assert !world.lightMap().isDirty();

        // 6. Cấm mineWall tại ô đang có TorchBlock.
        assert !world.mineWall(caveX, caveY, 10) : "Không được đập tường tại ô đang cắm đuốc";

        // 7. Review Focus #1: Đặt đuốc tựa lên StoneBlock không có tường nền; đào đá → đuốc tự gãy & rơi ITEM_TORCH.
        int testX = cx + 3;
        int testSurface = world.surfaceY(testX);
        int testY = testSurface - 3;
        // Dựng cột đá tạm lên testY để đặt một khối đá không tường nền tại (testX, testY).
        assert world.placeBlock(testX, testSurface - 1, StoneBlock.ID, player);
        assert world.placeBlock(testX, testSurface - 2, StoneBlock.ID, player);
        assert world.placeBlock(testX, testY, StoneBlock.ID, player);
        assert world.getWallId(testX + 1, testY) == AirWall.ID;
        assert world.placeBlock(testX + 1, testY, TorchBlock.ID, player) : "Đuốc phải tựa được vào khối đá cạnh";
        int torchBefore = countDrops(world, Lootable.ITEM_TORCH);
        assert world.mineBlock(testX, testY, 10) : "Đào khối đá điểm tựa";
        assert world.getBlockId(testX + 1, testY) == AirBlock.ID : "Đuốc mất điểm tựa phải tự gãy";
        assert countDrops(world, Lootable.ITEM_TORCH) == torchBefore + 1 : "Đuốc gãy phải rơi 1 ITEM_TORCH";

        // Kiểm tra ánh sáng hang trở về 0 khi phá đuốc trong hang.
        assert world.mineBlock(caveX, caveY, 10);
        world.lightMap().updateIfNeeded(world);
        assert world.lightLevel(caveX, caveY) == 0 : "Ánh sáng hang phải trở về 0 sau khi gỡ đuốc";

        // 8. Có đuốc trong túi (kể cả không cầm trên tay) -> phát sáng quanh người chơi; bỏ hết đuốc -> tối lại.
        player.setBagSlot(10, Lootable.ITEM_TORCH, 5);
        player.selectSlot(1);
        try {
            var fx = world.entity.Entity.class.getDeclaredField("x");
            var fy = world.entity.Entity.class.getDeclaredField("y");
            fx.setAccessible(true);
            fy.setAccessible(true);
            fx.setFloat(player, caveX * World.TILE_SIZE);
            fy.setFloat(player, caveY * World.TILE_SIZE);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
        world.updateWorld(player);
        int px = (int) (player.centerX() / World.TILE_SIZE);
        int py = (int) (player.centerY() / World.TILE_SIZE);
        assert world.lightLevel(px, py) == LightMap.MAX_LIGHT : "Có đuốc trong túi phải sáng 15 tại vị trí người chơi";
        assert world.lightLevel(caveX + 1, caveY) >= 13 : "Ô thoáng cạnh người chơi có đuốc phải được chiếu sáng";
        player.setBagSlot(10, Lootable.ITEM_NONE, 0);
        world.updateWorld(player);
        assert world.lightLevel(caveX, caveY) == 0 : "Không còn đuốc trong người phải tắt sáng";
        System.out.println("LightingTest PASS");
    }

    private static int countDrops(World world, byte itemId) {
        int total = 0;
        for (int i = 0; i < world.dropCapacity(); i++) {
            if (world.dropAt(i).isActive() && world.dropAt(i).itemId() == itemId) {
                total += world.dropAt(i).count();
            }
        }
        return total;
    }
}
