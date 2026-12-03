package world;

import world.block.AirBlock;
import world.block.DirtBlock;
import world.block.OreBlock;
import world.block.StoneBlock;
import world.block.ToolType;
import world.entity.Mob;
import world.entity.Player;
import world.item.Item;

public final class MiningCracksAndEventsTest {
    public static void main(String[] args) {
        World world = new World();
        Player player = new Player(world);
        int[] counts = new int[7]; // hit, broken, dmg, heal, kill, roar, defeat
        world.setEventListener(new World.EventListener() {
            @Override public void onBlockHit(int tx, int ty, byte blockId, boolean broken) {
                counts[0]++; if (broken) counts[1]++;
            }
            @Override public void onEntityDamaged(float x, float y, int amount, boolean isPlayer, boolean isBoss) {
                if (amount > 0) counts[2]++;
            }
            @Override public void onEntityHealed(float x, float y, int amount) { if (amount > 0) counts[3]++; }
            @Override public void onMobKilled(float x, float y, byte mobTypeId) { counts[4]++; }
            @Override public void onBossRoar(float x, float y) { counts[5]++; }
            @Override public void onBossDefeated(float x, float y) { counts[6]++; }
        });

        int cx = World.WIDTH / 2, sy = world.surfaceY(cx);
        int cell = (sy + 1) * World.WIDTH + cx;
        world.rawTiles()[cell] = DirtBlock.ID;
        // Soft Dirt breaks in 1 hit with power 10
        assert world.hitBlock(cx, sy + 1, 10, ToolType.PICKAXE);
        assert world.getBlockId(cx, sy + 1) == AirBlock.ID && world.miningCrackStage() == -1;
        assert counts[1] == 1;

        // Stone (durability 40) takes 4 hits with starter Pickaxe (power 10) and progresses stages 0 -> 1 -> 2 -> break
        world.rawTiles()[cell] = StoneBlock.ID;
        assert world.hitBlock(cx, sy + 1, 10, ToolType.PICKAXE) && world.miningCrackStage() == 0;
        assert world.hitBlock(cx, sy + 1, 10, ToolType.PICKAXE) && world.miningCrackStage() == 1;
        assert world.hitBlock(cx, sy + 1, 10, ToolType.PICKAXE) && world.miningCrackStage() == 2;
        assert world.getBlockId(cx, sy + 1) == StoneBlock.ID;
        assert world.hitBlock(cx, sy + 1, 10, ToolType.PICKAXE);
        assert world.getBlockId(cx, sy + 1) == AirBlock.ID && world.miningCrackStage() == -1;

        // Review Focus #4: switching tiles, waiting 120 ticks, or calling mineBlock clears cracks
        world.rawTiles()[cell] = StoneBlock.ID;
        world.hitBlock(cx, sy + 1, 10, ToolType.PICKAXE);
        assert world.miningTileX() == cx && world.miningCrackStage() >= 0;
        world.rawTiles()[cell + 1] = StoneBlock.ID;
        assert world.hitBlock(cx + 1, sy + 1, 10, ToolType.PICKAXE);
        assert world.miningTileX() == cx + 1 && world.miningCrackStage() == 0;
        assert world.hitBlock(cx, sy + 1, 10, ToolType.PICKAXE);
        assert world.miningCrackStage() == 0;
        for (int t = 0; t < 119; t++) world.updateWorld(player);
        assert world.miningCrackStage() == 0;
        world.updateWorld(player);
        assert world.miningCrackStage() == -1 : "Vết nứt phải tự xóa sau 120 tick";

        world.hitBlock(cx, sy + 1, 10, ToolType.PICKAXE);
        assert world.mineBlock(cx, sy + 1, 10, ToolType.PICKAXE);
        assert world.miningCrackStage() == -1 : "mineBlock trực tiếp phải xóa vết nứt ô đó";

        world.rawTiles()[cell] = StoneBlock.ID;
        assert world.hitBlock(cx, sy + 1, 35, ToolType.PICKAXE) && world.miningCrackStage() == 3;
        assert world.mineBlock(cx, sy + 1, 10, ToolType.PICKAXE);

        // Iron Ore (durability 80) takes 4 hits with Copper Pickaxe (power 20)
        world.rawTiles()[cell] = OreBlock.IRON_ID;
        assert !world.hitBlock(cx, sy + 1, 10, ToolType.PICKAXE);
        for (int h = 0; h < 3; h++) assert world.hitBlock(cx, sy + 1, 20, ToolType.PICKAXE);
        assert world.getBlockId(cx, sy + 1) == OreBlock.IRON_ID && world.miningCrackStage() == 2;
        assert world.hitBlock(cx, sy + 1, 20, ToolType.PICKAXE) && world.getBlockId(cx, sy + 1) == AirBlock.ID;

        // Combat & Boss & Heal events fire cleanly
        Mob bunny = world.mobAt(0);
        bunny.spawnAt(player.centerX() + 40, player.y());
        assert world.damageMob(bunny, 50, 0f, 0f) && counts[2] >= 1 && counts[4] == 1;
        assert world.damagePlayer(player, 15, 0f, 0f) && counts[2] >= 2;
        player.setBagSlot(4, Lootable.ITEM_FOOD, 1);
        player.selectSlot(4);
        assert Item.getById(Lootable.ITEM_FOOD).use(world, player, 0, 0, false) && counts[3] == 1;

        world.time().setTicks(4500);
        assert world.summonBoss(player) && counts[5] == 1;
        assert world.damageBoss(600, 0f, 0f, true) && counts[5] == 2; // phase 2 roar
        for (int t = 0; t < 20; t++) world.updateWorld(player);
        assert world.damageBoss(600, 0f, 0f, true) && counts[6] == 1; // boss defeated
    }
}
