package world;

import java.nio.file.Files;
import java.nio.file.Path;
import world.block.ChestBlock;
import world.block.StoneBrickBlock;
import world.entity.Player;

/** Kiểm thử Fog of War trong World và Save/Load nhị phân nén GZIP của SaveManager. */
public final class SaveAndFogTest {
    public static void main(String[] args) throws Exception {
        Path tempDir = Files.createTempDirectory("terraria35-save-test");
        try {
            World world = new World();
            Player player = new Player(world);

            assert !SaveManager.hasSave(tempDir);
            assert !SaveManager.load(tempDir, world, player);

            int px = (int) (player.centerX() / World.TILE_SIZE);
            int py = (int) (player.centerY() / World.TILE_SIZE);
            assert !world.isExplored(px, py);
            assert world.revealAround(player);
            assert world.isExplored(px, py);
            assert !world.isExplored(0, 0);
            assert !world.revealAround(player);

            int v0 = world.tileVersion();
            int modX = px + 3;
            int modY = world.surfaceY(modX) - 1;
            assert world.placeBlock(modX, modY, StoneBrickBlock.ID, player);
            assert world.tileVersion() > v0;

            int chestX = px + 5;
            int chestY = world.surfaceY(chestX) - 1;
            assert world.placeBlock(chestX, chestY, ChestBlock.ID, player);
            int chestIdx = world.findChestIndex(chestX, chestY);
            assert chestIdx >= 0;
            world.chestAt(chestIdx).setSlot(0, Lootable.ITEM_GOLD_ORE, 42);

            world.time().setTicks(5123);
            player.takeDamage(30, 0f, 0f);
            player.consumeMana(25);
            player.selectSlot(2);
            player.setBagSlot(5, Lootable.ITEM_WOOD, 99);
            player.inventory().setArmorSlot(0, Lootable.ITEM_IRON_HELMET);
            // Cầm 1 stack trên con trỏ chuột trước khi lưu — phải tự hoàn trả vào túi, không mất đồ.
            player.setBagSlot(6, Lootable.ITEM_TORCH, 15);
            assert player.inventory().leftClickContainer(player.inventory().bag(), 6);
            assert player.inventory().hasCursorItem();

            assert SaveManager.save(tempDir, world, player);
            assert SaveManager.hasSave(tempDir);
            assert !player.inventory().hasCursorItem();
            assert player.countItem(Lootable.ITEM_TORCH) == 15;

            World loadedWorld = new World();
            Player loadedPlayer = new Player(loadedWorld);
            loadedWorld.spawnDrop(player.centerX(), player.centerY(), Lootable.ITEM_GEL, 5);
            loadedWorld.mobAt(0).spawnAt(player.centerX(), player.centerY());
            loadedWorld.boss().spawnAt(player.centerX(), player.centerY() - 100f);
            loadedWorld.projectiles().spawn((byte) 0, true, false, player.centerX(), player.centerY(),
                2f, 0f, 0f, 8, 8, 5, 1f, 30, 1);

            assert SaveManager.load(tempDir, loadedWorld, loadedPlayer);
            assert loadedWorld.getBlockId(modX, modY) == StoneBrickBlock.ID;
            assert loadedWorld.getBlockId(chestX, chestY) == ChestBlock.ID;
            int loadedChest = loadedWorld.findChestIndex(chestX, chestY);
            assert loadedChest >= 0;
            assert loadedWorld.chestAt(loadedChest).itemId(0) == Lootable.ITEM_GOLD_ORE;
            assert loadedWorld.chestAt(loadedChest).count(0) == 42;
            assert loadedWorld.time().ticks() == 5123;
            assert loadedWorld.isExplored(px, py);
            assert !loadedWorld.isExplored(0, 0);
            assert !loadedWorld.isBossActive();
            assert !loadedWorld.mobAt(0).isActive();
            assert !loadedWorld.dropAt(0).isActive();
            assert !loadedWorld.projectiles().at(0).isActive();

            assert Math.abs(loadedPlayer.x() - player.x()) < 0.01f;
            assert Math.abs(loadedPlayer.y() - player.y()) < 0.01f;
            assert loadedPlayer.hp() == player.hp();
            assert loadedPlayer.mana() == player.mana();
            assert loadedPlayer.selectedSlot() == 2;
            assert loadedPlayer.bagItemId(5) == Lootable.ITEM_WOOD && loadedPlayer.bagCount(5) == 99;
            assert loadedPlayer.countItem(Lootable.ITEM_TORCH) == 15;
            assert loadedPlayer.inventory().armorItemId(0) == Lootable.ITEM_IRON_HELMET;

            // File hỏng phải trả false êm ái và không làm mất dữ liệu đang nạp.
            Files.write(tempDir.resolve("world.dat"), new byte[] {1, 2, 3, 4});
            assert !SaveManager.load(tempDir, loadedWorld, loadedPlayer);
            assert loadedWorld.time().ticks() == 5123;

            // Lưu và tải lại thế giới vừa tạo mới (regenerate) phải giữ nguyên hạt giống và mặt đất surfaceY.
            World regenWorld = new World();
            regenWorld.regenerate();
            Player regenPlayer = new Player(regenWorld);
            int expectedSpawnSurface = regenWorld.surfaceY(World.WIDTH / 2);
            assert SaveManager.save(tempDir, regenWorld, regenPlayer);
            World restoredRegen = new World();
            Player restoredRegenPlayer = new Player(restoredRegen);
            assert SaveManager.load(tempDir, restoredRegen, restoredRegenPlayer);
            assert restoredRegen.rngSeed() == regenWorld.rngSeed();
            assert restoredRegen.surfaceY(World.WIDTH / 2) == expectedSpawnSurface;
        } finally {
            try (var stream = Files.walk(tempDir)) {
                stream.sorted((a, b) -> b.compareTo(a)).forEach(p -> {
                    try { Files.deleteIfExists(p); } catch (Exception ignored) {}
                });
            }
        }
    }
}
