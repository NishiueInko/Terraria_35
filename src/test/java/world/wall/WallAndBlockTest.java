package world.wall;

import client.AssetManager;
import world.Lootable;
import world.block.Block;
import world.block.GrassBlock;
import world.block.StoneBlock;
import world.time.TimePhase;

/** Kiểm thử Wall, thông số Lootable trên Block và tài nguyên tiền tính toán của AssetManager. */
public final class WallAndBlockTest {
    /** Chạy các khẳng định cho Task 2. */
    public static void main(String[] args) {
        assert !Wall.getById(AirWall.ID).isVisible() && !Wall.getById(AirWall.ID).isBreakable();
        assert Wall.getById(DirtWall.ID).isBreakable() && Wall.getById(DirtWall.ID).lootItemId() == Lootable.ITEM_DIRT_WALL;
        assert Wall.getById(StoneWall.ID).requiredPower() == 8 && Wall.getById(StoneWall.ID).lootItemId() == Lootable.ITEM_STONE_WALL;
        assert Block.getById(GrassBlock.ID).lootItemId() == Lootable.ITEM_GRASS;
        assert Block.getById(StoneBlock.ID).requiredPower() == 8;

        AssetManager assets = new AssetManager();
        assert assets.daySky() != null && assets.wall(DirtWall.ID) != null && assets.wall(StoneWall.ID) != null;
        for (byte id = 1; id < Block.count(); id++) {
            assert assets.tile(id, 0) != null : "Thiếu tile cho block ID " + id;
        }
        for (byte id = 1; id <= Lootable.ITEM_GOLD_SWORD; id++) {
            assert assets.itemIcon(id) != null : "Thiếu icon cho item ID " + id;
        }
        assert assets.treeTop() != null;
        assert assets.lightShade(0) != null && assets.lightShade(15) != null;
        assert assets.mobSprite(TimePhase.MOB_BUNNY, 0) != null;
        assert assets.mobSprite(TimePhase.MOB_SLIME, 1) != null;
        assert assets.mobSprite(TimePhase.MOB_ZOMBIE, 0) != null;
        assert "999".equals(assets.numberText(999)) && assets.fadeComposite(8) != null && assets.shadeColor(6) != null;
    }
}
