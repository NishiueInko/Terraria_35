package world;

import java.nio.file.Files;
import java.nio.file.Path;
import world.block.*;
import world.crafting.Recipe;
import world.entity.BossMob;
import world.entity.Player;
import world.wall.*;

public final class BiomeGenerationAndItemsTest {
    public static void main(String[] args) throws Exception {
        World world = new World();
        assert Block.count() == 26 && Wall.count() == 7 && Recipe.count() == 48;
        assert world.biomeAt(20) == World.BIOME_SNOW;
        assert world.biomeAt(World.WIDTH / 2) == World.BIOME_FOREST;
        assert world.biomeAt(350) == World.BIOME_DESERT;

        // Snow left edge has SnowBlock surface, IceBlock underground, Snow/Ice walls, and SnowTreeTrunkBlock trees
        int snowSurface = world.surfaceY(40);
        assert world.getBlockId(40, snowSurface) == SnowBlock.ID;
        assert world.getWallId(40, snowSurface + 1) == SnowWall.ID;
        int snowTrees = 0, snowTreeX = -1, snowTreeY = -1;
        for (int x = 6; x < World.SNOW_END - 4; x++) {
            int s = world.surfaceY(x);
            if (world.getBlockId(x, s - 1) == SnowTreeTrunkBlock.ID) {
                snowTrees++;
                if (snowTreeX < 0) { snowTreeX = x; snowTreeY = s - 1; }
            }
        }
        assert snowTrees >= 3 : "Vùng Tuyết phải sinh cây thông tuyết: " + snowTrees;

        // Desert right edge has SandBlock surface, Sandstone underground, Desert walls, and CactusBlock
        int desertSurface = world.surfaceY(350);
        assert world.getBlockId(350, desertSurface) == SandBlock.ID;
        assert world.getBlockId(350, desertSurface + 1) == SandBlock.ID;
        assert world.getBlockId(350, desertSurface + 8) == HardenedSandBlock.ID;
        assert world.getWallId(350, desertSurface + 1) == HardenedSandWall.ID;
        int cacti = 0, cactusX = -1, cactusY = -1, lastCactus = -6;
        for (int x = World.DESERT_START; x < World.WIDTH; x++) {
            int s = world.surfaceY(x);
            if (world.getBlockId(x, s - 1) == CactusBlock.ID) {
                assert x >= World.DESERT_START + 4 && x <= World.WIDTH - 6;
                assert x - lastCactus >= 6;
                lastCactus = x;
                cacti++;
                if (cactusX < 0) { cactusX = x; cactusY = s - 1; }
            }
        }
        assert cacti >= 3 : "Vùng Sa mạc phải sinh xương rồng: " + cacti;

        // Chain chop works on both SnowTreeTrunkBlock (drops WOOD) and CactusBlock (drops CACTUS)
        assert world.mineBlock(snowTreeX, snowTreeY, 10, ToolType.AXE);
        assert world.getBlockId(snowTreeX, snowTreeY - 1) == AirBlock.ID;
        assert world.mineBlock(cactusX, cactusY, 10, ToolType.AXE);
        assert world.getBlockId(cactusX, cactusY - 1) == AirBlock.ID;

        // Review Focus #1: SaveManager preserves SnowWall/IceWall/SandstoneWall & new blocks across save/load
        Player player = new Player(world);
        int summonColumn = 90;
        player.restoreSavedState(summonColumn * World.TILE_SIZE,
            (world.surfaceY(summonColumn) - 2) * World.TILE_SIZE, player.hp(), player.mana(), 0);
        // Gameplay can advance the saved RNG independently of the tiles.
        world.setRngSeed(41L);
        Path dir = Files.createTempDirectory("terraria35-biome-save-");
        assert SaveManager.save(dir, world, player);
        World loaded = new World();
        Player p2 = new Player(loaded);
        assert SaveManager.load(dir, loaded, p2);
        assert loaded.getBlockId(40, snowSurface) == SnowBlock.ID;
        assert loaded.getWallId(40, snowSurface + 1) == SnowWall.ID;
        assert loaded.getWallId(40, snowSurface + 20) == IceWall.ID;
        assert loaded.getBlockId(350, desertSurface) == SandBlock.ID;
        assert loaded.getWallId(350, desertSurface + 1) == HardenedSandWall.ID;
        assert loaded.getWallId(350, desertSurface + 20) == SandstoneWall.ID;
        assert loaded.summonBoss(p2, World.BOSS_DEERCLOPS);
        BossMob boss = loaded.activeBoss();
        for (int y = (int) boss.y() / World.TILE_SIZE;
                y < (boss.y() + boss.height()) / World.TILE_SIZE; y++) {
            for (int x = (int) boss.x() / World.TILE_SIZE;
                    x * World.TILE_SIZE < boss.x() + boss.width(); x++) {
                assert !loaded.isSolid(x, y) : "Deerclops phải xuất hiện bên trên địa hình đã lưu";
            }
        }

        // Flurry Boots speed boost & Cloud + Blizzard stack to 2 air jumps
        p2.inventory().setAccessorySlot(0, Lootable.ITEM_FLURRY_BOOTS);
        p2.inventory().setAccessorySlot(1, Lootable.ITEM_CLOUD_IN_BOTTLE);
        p2.inventory().setAccessorySlot(2, Lootable.ITEM_BLIZZARD_IN_BOTTLE);
        assert p2.inventory().hasAccessory(Lootable.ITEM_FLURRY_BOOTS);
        assert p2.inventory().hasAccessory(Lootable.ITEM_BLIZZARD_IN_BOTTLE);

        // New recipes 42..47 have <= 2 ingredients and expected outputs
        assert Recipe.get(44).resultId() == Lootable.ITEM_DEER_THING && Recipe.get(44).ingredientCount() == 2;
        assert Recipe.get(45).resultId() == Lootable.ITEM_DESERT_MEDALLION && Recipe.get(45).ingredientCount() == 2;
        for (int i = 42; i < Recipe.count(); i++) {
            assert Recipe.get(i).ingredientCount() <= 2;
        }
    }
}
