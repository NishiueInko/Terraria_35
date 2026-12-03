package world.entity;

import world.Lootable;
import world.World;
import world.item.Item;
import world.time.TimePhase;
import world.time.WorldTime;

public final class Wave2MobsAndBossesTest {
    public static void main(String[] args) {
        World world = new World();
        Player player = new Player(world);

        // 1. Biome mobs exist in pool with expected mobTypeIds
        int iceCount = 0, spikedCount = 0, sandCount = 0;
        for (int i = 0; i < world.mobCapacity(); i++) {
            byte t = world.mobAt(i).mobTypeId();
            if (t == TimePhase.MOB_ICE_SLIME) iceCount++;
            else if (t == TimePhase.MOB_SPIKED_ICE_SLIME) spikedCount++;
            else if (t == TimePhase.MOB_SAND_SLIME) sandCount++;
        }
        assert iceCount == 4 && spikedCount == 4 && sandCount == 4;

        // 2. Deer Thing fails in Forest (even at night), succeeds in Snow during daytime
        world.time().setTicks(100); // daytime
        player.setBagSlot(4, Lootable.ITEM_DEER_THING, 2);
        player.selectSlot(4);
        assert !Item.getById(Lootable.ITEM_DEER_THING).use(world, player, 0, 0, false);
        assert player.bagCount(4) == 2 && !world.isBossActive();

        // Move player to Snow biome (col 40)
        player.resetBody(40f * World.TILE_SIZE, (world.surfaceY(40) - 2) * World.TILE_SIZE);
        assert Item.getById(Lootable.ITEM_DEER_THING).use(world, player, 0, 0, false);
        assert world.isBossActive() && world.activeBoss() == world.deerclopsBoss();
        assert player.bagCount(4) == 1 && "Deerclops".equals(world.activeBoss().bossName());

        // Review Focus #3: mutual exclusion — cannot summon Desert Scourge or Eye while Deerclops active
        player.setBagSlot(5, Lootable.ITEM_DESERT_MEDALLION, 1);
        player.selectSlot(5);
        assert !Item.getById(Lootable.ITEM_DESERT_MEDALLION).use(world, player, 0, 0, false);
        assert player.bagCount(5) == 1;

        // Deerclops phase 2 & defeat drops Flurry Boots + Blizzard in a Bottle
        int[] bossEvents = new int[2]; // roars, defeats
        world.setEventListener(new World.EventListener() {
            @Override public void onBossRoar(float x, float y) { bossEvents[0]++; }
            @Override public void onBossDefeated(float x, float y) { bossEvents[1]++; }
        });
        assert world.damageBoss(800, 0f, 0f, true) && world.deerclopsBoss().isPhase2() && bossEvents[0] == 1;
        for (int t = 0; t < 25; t++) world.updateWorld(player);
        assert world.damageBoss(800, 0f, 0f, true) && !world.isBossActive() && bossEvents[1] == 1;
        boolean foundBoots = false, foundBlizzard = false;
        for (int i = 0; i < world.dropCapacity(); i++) {
            DroppedItem d = world.dropAt(i);
            if (d.isActive()) {
                if (d.itemId() == Lootable.ITEM_FLURRY_BOOTS) foundBoots = true;
                if (d.itemId() == Lootable.ITEM_BLIZZARD_IN_BOTTLE) foundBlizzard = true;
            }
        }
        assert foundBoots && foundBlizzard : "Deerclops phải rơi Flurry Boots & Blizzard in a Bottle";

        // 3. Desert Medallion fails in Snow, succeeds in Desert daytime; Desert Scourge has 12 segments
        assert !Item.getById(Lootable.ITEM_DESERT_MEDALLION).use(world, player, 0, 0, false);
        player.resetBody(350f * World.TILE_SIZE, (world.surfaceY(350) - 2) * World.TILE_SIZE);
        assert Item.getById(Lootable.ITEM_DESERT_MEDALLION).use(world, player, 0, 0, false);
        DesertScourgeBoss worm = world.desertScourgeBoss();
        assert world.activeBoss() == worm && worm.segmentCount() == 12;
        for (int t = 0; t < 25; t++) world.updateWorld(player);

        // Review Focus #3: attacking tail segment damages Desert Scourge
        float tailX = worm.segmentX(11), tailY = worm.segmentY(11);
        int hpBefore = worm.hp();
        assert world.attackMobs(tailX - 12f, tailY - 12f, 24f, 24f, 50, 0f, 0f) >= 1;
        assert worm.hp() == hpBefore - 50 : "Đánh trúng đốt đuôi phải gây sát thương cho Desert Scourge";

        for (int t = 0; t < 25; t++) world.updateWorld(player);
        tailX = worm.segmentX(11);
        tailY = worm.segmentY(11);
        float spacing = (float) Math.hypot(tailX - worm.segmentX(10), tailY - worm.segmentY(10));
        assert Math.abs(spacing - 32f) < 0.01f;
        hpBefore = worm.hp();
        world.projectiles().spawn(Projectile.TYPE_WOODEN_ARROW, true, true, tailX, tailY,
            0f, 0f, 0f, 8, 8, 35, 0f, 3, 1);
        world.projectiles().updateAll(world, player);
        assert worm.hp() == hpBefore - 35 : "Đạn trúng đuôi phải gây sát thương";

        // Defeating Desert Scourge drops Forbidden Fragment
        for (int t = 0; t < 25; t++) world.updateWorld(player);
        assert world.damageBoss(DesertScourgeBoss.MAX_HP, 0f, 0f, true) && !world.isBossActive();
        boolean foundFragment = false;
        for (int i = 0; i < world.dropCapacity(); i++) {
            DroppedItem d = world.dropAt(i);
            if (d.isActive() && d.itemId() == Lootable.ITEM_FORBIDDEN_FRAGMENT) foundFragment = true;
        }
        assert foundFragment : "Desert Scourge phải rơi Forbidden Fragment";
    }
}
