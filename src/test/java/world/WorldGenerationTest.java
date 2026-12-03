package world;

import world.block.AirBlock;
import world.block.Block;
import world.block.OreBlock;
import world.block.StoneBrickBlock;
import world.block.ToolType;
import world.block.TreeTrunkBlock;
import world.wall.AirWall;
import world.wall.DirtWall;
import world.wall.StoneWall;

/** Kiểm thử sinh hang động ngầm, quặng phân tầng, cây gỗ và cơ chế chặt cây dây chuyền. */
public final class WorldGenerationTest {
    public static void main(String[] args) {
        World world = new World();
        int spawnX = World.WIDTH / 2;

        // 1. Có hang động ngầm (AirBlock sâu có tường nền) và vùng dưới spawn vẫn đặc.
        int caveCount = 0;
        for (int x = 6; x < World.WIDTH - 6; x++) {
            int s = world.surfaceY(x);
            for (int y = s + 9; y < World.HEIGHT - 5; y++) {
                if (world.getBlockId(x, y) == AirBlock.ID && world.getWallId(x, y) != AirWall.ID) {
                    caveCount++;
                }
            }
        }
        assert caveCount > 100 : "Phải sinh hang động ngầm: " + caveCount;
        for (int x = spawnX - 5; x <= spawnX + 5; x++) {
            int s = world.surfaceY(x);
            for (int y = s + 1; y <= s + 6; y++) {
                assert world.getBlockId(x, y) != AirBlock.ID : "Vùng dưới spawn bị khoét tại (" + x + "," + y + ")";
            }
        }

        // 2. Đếm quặng và đá quý đúng độ sâu tối thiểu theo từng cột.
        int copper = 0, iron = 0, gold = 0, amethyst = 0, ruby = 0;
        int ironX = -1, ironY = -1, goldX = -1, goldY = -1;
        for (int x = 0; x < World.WIDTH; x++) {
            int s = world.surfaceY(x);
            for (int y = 0; y < World.HEIGHT; y++) {
                byte id = world.getBlockId(x, y);
                if (id == OreBlock.COPPER_ID) {
                    assert y >= s + 6 : "Quặng Đồng quá nông";
                    copper++;
                } else if (id == OreBlock.IRON_ID) {
                    assert y >= s + 24 : "Quặng Sắt quá nông";
                    iron++;
                    if (ironX < 0) { ironX = x; ironY = y; }
                } else if (id == OreBlock.GOLD_ID) {
                    assert y >= s + 50 : "Quặng Vàng quá nông";
                    gold++;
                    if (goldX < 0) { goldX = x; goldY = y; }
                } else if (id == OreBlock.AMETHYST_ID) {
                    assert y >= s + 14 : "Thạch anh tím quá nông";
                    amethyst++;
                } else if (id == OreBlock.RUBY_ID) {
                    assert y >= s + 40 : "Hồng ngọc quá nông";
                    assert world.getWallId(x, y) == StoneWall.ID : "Hồng ngọc chỉ sinh trên đá";
                    ruby++;
                }
                assert id != OreBlock.DEMONITE_ID : "Demonite không được sinh tự nhiên";
            }
        }
        assert copper > 0 && iron > 0 && gold > 0 : "Thiếu quặng: " + copper + "/" + iron + "/" + gold;
        assert amethyst > 0 && ruby > 0 : "Thiếu đá quý: " + amethyst + "/" + ruby;

        // 3. Kiểm tra requiredPower từng tầng quặng.
        assert Block.getById(OreBlock.COPPER_ID).requiredPower() == 10;
        assert Block.getById(OreBlock.IRON_ID).requiredPower() == 20;
        assert Block.getById(OreBlock.GOLD_ID).requiredPower() == 30;
        assert Block.getById(OreBlock.AMETHYST_ID).requiredPower() == 10;
        assert Block.getById(OreBlock.RUBY_ID).requiredPower() == 20;
        assert Block.getById(OreBlock.DEMONITE_ID).requiredPower() == 30;
        assert !world.mineBlock(ironX, ironY, 10, ToolType.PICKAXE) : "Cuốc 10 không đào được Sắt";
        assert world.mineBlock(ironX, ironY, 20, ToolType.PICKAXE) : "Cuốc 20 phải đào được Sắt";
        assert !world.mineBlock(goldX, goldY, 20, ToolType.PICKAXE) : "Cuốc 20 không đào được Vàng";
        assert world.mineBlock(goldX, goldY, 30, ToolType.PICKAXE) : "Cuốc 30 phải đào được Vàng";

        // 4. Có ít nhất 5 cây gỗ và không cây nào đè cột spawn.
        int treeCount = 0, tallTreeX = -1, tallTreeBaseY = -1, tallTreeHeight = 0;
        for (int x = 0; x < World.WIDTH; x++) {
            int s = world.surfaceY(x);
            if (world.getBlockId(x, s - 1) == TreeTrunkBlock.ID) {
                assert x != spawnX : "Cây không được đè cột spawn";
                treeCount++;
                int h = 0;
                while (s - 1 - h >= 0 && world.getBlockId(x, s - 1 - h) == TreeTrunkBlock.ID) {
                    h++;
                }
                if (h >= 4 && tallTreeX < 0) {
                    tallTreeX = x;
                    tallTreeBaseY = s - 1;
                    tallTreeHeight = h;
                }
            }
        }
        assert treeCount >= 5 : "Phải có ít nhất 5 cây: " + treeCount;
        assert tallTreeX >= 0 : "Phải có cây cao >= 4 ô";

        // 5. Review Focus #3: Cuốc bị từ chối; Rìu chặt giữa thân đốn dây chuyền lên ngọn.
        World treeWorld = new World();
        int midY = tallTreeBaseY - 1;
        int expectedCut = tallTreeHeight - 1;
        assert !treeWorld.mineBlock(tallTreeX, midY, 10, ToolType.PICKAXE) : "Cuốc không được chặt cây";
        assert treeWorld.mineBlock(tallTreeX, midY, 10, ToolType.AXE) : "Rìu phải chặt được cây";
        for (int dy = 0; dy < expectedCut; dy++) {
            assert treeWorld.getBlockId(tallTreeX, midY - dy) == AirBlock.ID : "Phần thân trên phải rụng";
        }
        assert treeWorld.getBlockId(tallTreeX, tallTreeBaseY) == TreeTrunkBlock.ID : "Ô gốc dưới phải còn nguyên";
        int woodDropped = 0;
        for (int i = 0; i < treeWorld.dropCapacity(); i++) {
            if (treeWorld.dropAt(i).isActive() && treeWorld.dropAt(i).itemId() == Lootable.ITEM_WOOD) {
                woodDropped += treeWorld.dropAt(i).count();
            }
        }
        assert woodDropped == expectedCut : "Số gỗ rơi ra sai: " + woodDropped + " != " + expectedCut;

        // 6. Tạo thế giới mới (regenerate) phải xóa sạch công trình/tường cũ trên mặt đất và sinh địa hình mới.
        World regenWorld = new World();
        int buildX = spawnX + 2;
        int skyY = 10;
        regenWorld.rawTiles()[skyY * World.WIDTH + buildX] = StoneBrickBlock.ID;
        regenWorld.rawWalls()[skyY * World.WIDTH + buildX] = DirtWall.ID;
        int[] oldSurface = new int[World.WIDTH];
        for (int x = 0; x < World.WIDTH; x++) {
            oldSurface[x] = regenWorld.surfaceY(x);
        }
        byte[] oldTiles = regenWorld.rawTiles().clone();
        long oldSeed = regenWorld.rngSeed();

        regenWorld.regenerate();
        assert regenWorld.rngSeed() != oldSeed : "Thế giới mới phải có hạt giống khác";
        assert regenWorld.getBlockId(buildX, skyY) == AirBlock.ID : "Khối xây trên trời của thế giới cũ chưa bị xóa";
        assert regenWorld.getWallId(buildX, skyY) == AirWall.ID : "Tường đặt trên trời của thế giới cũ chưa bị xóa";
        int diffSurface = 0, diffTiles = 0;
        for (int x = 0; x < World.WIDTH; x++) {
            int s = regenWorld.surfaceY(x);
            assert s >= 45 && s <= 72 : "Mặt đất thế giới mới ra ngoài khoảng 45..72: " + s;
            if (s != oldSurface[x]) {
                diffSurface++;
            }
        }
        byte[] newTiles = regenWorld.rawTiles();
        for (int i = 0; i < oldTiles.length; i++) {
            if (oldTiles[i] != newTiles[i]) {
                diffTiles++;
            }
        }
        assert diffSurface > 50 : "Địa hình bề mặt thế giới mới phải khác thế giới cũ: " + diffSurface;
        assert diffTiles > 1000 : "Lưới khối thế giới mới phải khác thế giới cũ: " + diffTiles;
        System.out.println("WorldGenerationTest PASS");
    }
}
