package world;

import client.InputHandler;
import java.awt.Canvas;
import java.awt.event.KeyEvent;
import world.block.AirBlock;
import world.block.ChestBlock;
import world.block.DoorClosedBlock;
import world.block.DoorOpenBlock;
import world.block.PlatformBlock;
import world.block.StoneBlock;
import world.entity.Mob;
import world.entity.Player;

/** Kiểm thử PlatformBlock (1 chiều), DoorBlock (2 ô) và ChestBlock + ChestStorage[16]. */
public final class InteractiveBlockTest {
    public static void main(String[] args) {
        testPlatformOneWay();
        testDoorTwoTileAndBlocking();
        testChestPoolAndTransfers();
        System.out.println("InteractiveBlockTest PASS");
    }

    /** Review Focus #5: nhảy xuyên lên, rơi đứng trên sàn, giữ S rơi xuyên xuống. */
    private static void testPlatformOneWay() {
        World world = new World();
        Player player = new Player(world);
        InputHandler input = new InputHandler();
        Canvas dummy = new Canvas();
        int px = World.WIDTH / 2;
        int surface = world.surfaceY(px);
        int platY = surface - 2;

        // Dựng cột đá cạnh để làm điểm tựa đặt PlatformBlock ngay trên đầu người chơi.
        for (int y = world.surfaceY(px + 2) - 1; y >= platY; y--) {
            assert world.placeBlock(px + 2, y, StoneBlock.ID, player);
        }
        assert world.placeBlock(px + 1, platY, PlatformBlock.ID, player);
        assert world.placeBlock(px, platY, PlatformBlock.ID, player);

        // 1. Nhảy từ dưới mặt đất lên: phải xuyên qua PlatformBlock (đỉnh đầu vượt lên trên mép sàn).
        KeyEvent jumpPress = new KeyEvent(dummy, KeyEvent.KEY_PRESSED, 0, 0, KeyEvent.VK_SPACE, ' ');
        KeyEvent jumpRelease = new KeyEvent(dummy, KeyEvent.KEY_RELEASED, 0, 0, KeyEvent.VK_SPACE, ' ');
        input.keyPressed(jumpPress);
        float minY = player.y();
        for (int i = 0; i < 18; i++) {
            player.update(world, input);
            minY = Math.min(minY, player.y());
            if (i == 2) {
                input.keyReleased(jumpRelease);
            }
        }
        assert minY < platY * World.TILE_SIZE - 10 : "Nhảy phải xuyên qua sàn từ dưới lên";

        // 2. Tiếp tục rơi tự do (không giữ S): phải đáp đúng trên mặt trên của PlatformBlock.
        for (int i = 0; i < 30; i++) {
            player.update(world, input);
        }
        assert player.onGround() : "Phải đứng vững trên sàn";
        assert Math.abs(player.bottom() - platY * World.TILE_SIZE) < 0.01f
            : "Đáy chân phải khớp mép trên sàn: " + player.bottom() + " vs " + (platY * World.TILE_SIZE);

        // 3. Giữ S: phải rơi xuyên qua sàn xuống mặt đất.
        KeyEvent sPress = new KeyEvent(dummy, KeyEvent.KEY_PRESSED, 0, 0, KeyEvent.VK_S, 's');
        input.keyPressed(sPress);
        for (int i = 0; i < 25; i++) {
            player.update(world, input);
        }
        assert player.bottom() > platY * World.TILE_SIZE + 8f : "Giữ S phải rơi xuyên qua sàn";
    }

    /** Review Focus #2 & #1: Cửa 2 ô, chặn đóng khi Mob đứng trong khung, phá nền tự gãy. */
    private static void testDoorTwoTileAndBlocking() {
        World world = new World();
        Player player = new Player(world);
        int dx = World.WIDTH / 2 + 4;
        int surface = world.surfaceY(dx);

        assert world.placeBlock(dx, surface - 1, DoorClosedBlock.ID, player) : "Phải đặt được cửa trên mặt cỏ";
        assert world.getBlockId(dx, surface - 1) == DoorClosedBlock.ID;
        assert world.getBlockId(dx, surface - 2) == DoorClosedBlock.ID;
        assert world.isSolid(dx, surface - 1) && world.isSolid(dx, surface - 2);

        // Chuột phải mở cửa -> cả 2 ô thành DoorOpenBlock.
        assert world.interactBlock(dx, surface - 1, player);
        assert world.getBlockId(dx, surface - 1) == DoorOpenBlock.ID;
        assert world.getBlockId(dx, surface - 2) == DoorOpenBlock.ID;
        assert !world.isSolid(dx, surface - 1);

        // Đặt 1 Mob đứng chồng lên khung cửa -> không cho đóng.
        Mob mob = world.mobAt(0);
        mob.spawnAt(dx * World.TILE_SIZE + 2, (surface - 1) * World.TILE_SIZE);
        assert !world.interactBlock(dx, surface - 2, player) : "Không được đóng cửa khi Mob đứng trong khung";
        assert world.getBlockId(dx, surface - 1) == DoorOpenBlock.ID;

        // Đưa Mob ra ngoài -> đóng lại thành công.
        mob.deactivate();
        assert world.interactBlock(dx, surface - 2, player);
        assert world.getBlockId(dx, surface - 1) == DoorClosedBlock.ID;
        assert world.getBlockId(dx, surface - 2) == DoorClosedBlock.ID;

        // Phá nền bên dưới -> cả 2 ô cửa tự gãy và rơi 1 ITEM_DOOR.
        int doorsBefore = countDrops(world, Lootable.ITEM_DOOR);
        assert world.mineBlock(dx, surface, 10);
        assert world.getBlockId(dx, surface - 1) == AirBlock.ID;
        assert world.getBlockId(dx, surface - 2) == AirBlock.ID;
        assert countDrops(world, Lootable.ITEM_DOOR) == doorsBefore + 1;
    }

    /** Review Focus #1 & #4: Rương pool 16, tràn giữ phần dư, phá nền rơi hết đồ + giải phóng slot. */
    private static void testChestPoolAndTransfers() {
        World world = new World();
        Player player = new Player(world);
        int cx = World.WIDTH / 2 - 4;
        int surface = world.surfaceY(cx);

        assert world.placeBlock(cx, surface - 1, ChestBlock.ID, player);
        int idx = world.findChestIndex(cx, surface - 1);
        assert idx >= 0;
        assert world.interactBlock(cx, surface - 1, player);
        assert world.activeChestIndex() == idx;

        // Lấp đầy 9 ô rương bằng 9 stack ITEM_DIRT đầy, trừ ô 8 còn thiếu 2 đơn vị -> kiểm tra phần dư.
        ChestStorage chest = world.chestAt(idx);
        for (int s = 0; s < ChestStorage.SLOT_COUNT - 1; s++) {
            chest.setSlot(s, Lootable.ITEM_DIRT, Player.MAX_STACK);
        }
        chest.setSlot(8, Lootable.ITEM_DIRT, Player.MAX_STACK - 2);
        player.setHotbarSlot(5, Lootable.ITEM_DIRT, 10);
        assert world.transferPlayerToChest(player, 5, idx);
        assert chest.count(8) == Player.MAX_STACK : "Ô rương phải nhận đủ tới MAX_STACK";
        assert player.hotbarCount(5) == 8 : "Phần dư 8 đơn vị phải giữ nguyên ở Hotbar";

        // Chuyển ngược từ rương về Hotbar.
        player.setHotbarSlot(6, Lootable.ITEM_NONE, 0);
        assert world.transferChestToPlayer(player, idx, 0);
        assert chest.itemId(0) == Lootable.ITEM_NONE;

        // Phá khối nền dưới rương -> rương biến mất, đồ rơi ra đất, slot pool được giải phóng.
        int chestDropsBefore = countDrops(world, Lootable.ITEM_CHEST);
        int dirtDropsBefore = countDrops(world, Lootable.ITEM_DIRT);
        assert world.mineBlock(cx, surface, 10);
        assert world.getBlockId(cx, surface - 1) == AirBlock.ID;
        assert world.findChestIndex(cx, surface - 1) == -1;
        assert world.activeChestIndex() == -1;
        assert countDrops(world, Lootable.ITEM_CHEST) == chestDropsBefore + 1;
        assert countDrops(world, Lootable.ITEM_DIRT) > dirtDropsBefore;

        // Đặt đủ 16 rương thành công; rương thứ 17 phải trả false.
        World poolWorld = new World();
        Player poolPlayer = new Player(poolWorld);
        int placed = 0;
        int x = 20;
        while (placed < World.CHEST_POOL_SIZE && x < World.WIDTH - 20) {
            int s = poolWorld.surfaceY(x);
            if (poolWorld.getBlockId(x, s - 1) == AirBlock.ID && poolWorld.isSolid(x, s)) {
                assert poolWorld.placeBlock(x, s - 1, ChestBlock.ID, poolPlayer);
                placed++;
            }
            x += 2;
        }
        assert placed == World.CHEST_POOL_SIZE;
        while (x < World.WIDTH - 10) {
            int s = poolWorld.surfaceY(x);
            if (poolWorld.getBlockId(x, s - 1) == AirBlock.ID && poolWorld.isSolid(x, s)) {
                assert !poolWorld.placeBlock(x, s - 1, ChestBlock.ID, poolPlayer) : "Rương thứ 17 phải bị từ chối";
                break;
            }
            x += 2;
        }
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
