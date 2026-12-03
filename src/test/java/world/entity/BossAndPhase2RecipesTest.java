package world.entity;

import static world.Lootable.*;
import world.World;
import world.block.AirBlock;
import world.block.WorkbenchBlock;
import world.crafting.Recipe;
import world.item.Item;
import world.time.WorldTime;

/** Kiểm thử Boss, vật phẩm triệu hồi và bảng công thức Giai đoạn 2. */
public final class BossAndPhase2RecipesTest {
    /** Chạy các kiểm thử với tùy chọn JVM -ea. */
    public static void main(String[] args) {
        summonUsesSelectedEyeOnly();
        bossLurchesAndResetsAtHalfHp();
        retreatsWithoutContactOrLootAtDawn();
        retreatsWhenPlayerDies();
        swordsAndProjectilesDropLootOnce();
        phase2RecipesMatchSpec();
        System.out.println("BossAndPhase2RecipesTest PASS");
    }

    /** Chỉ tiêu hao Mắt ở ô đang chọn khi triệu hồi thành công. */
    private static void summonUsesSelectedEyeOnly() {
        World world = new World();
        Player player = new Player(world);
        Item summon = Item.getById(ITEM_BOSS_EYE);
        assert summon != null && summon.maxStack() == 20;
        player.setBagSlot(4, ITEM_BOSS_EYE, 2);
        player.setBagSlot(6, ITEM_BOSS_EYE, 1);
        player.selectSlot(6);
        assert !summon.use(world, player, 0, 0, false);
        assert !world.isBossActive() && player.bagCount(6) == 1;

        world.time().setTicks(WorldTime.NIGHT_START);
        player.selectSlot(0);
        assert !summon.use(world, player, 0, 0, false) && player.bagItemId(0) == ITEM_PICKAXE;
        player.selectSlot(5);
        assert !summon.use(world, player, 0, 0, false);
        player.selectSlot(6);
        assert summon.use(world, player, 0, 0, false);
        assert world.isBossActive() && player.bagCount(4) == 2 && player.bagItemId(6) == ITEM_NONE;
        player.selectSlot(4);
        assert !summon.use(world, player, 0, 0, false) && player.bagCount(4) == 2;
        assert world.boss().centerX() == player.centerX();
        assert world.boss().y() == Math.max(32f, player.y() - 12f * World.TILE_SIZE);
        assert world.boss().width() == 76 && world.boss().height() == 76;
        for (int i = 0; i < world.mobCapacity(); i++) {
            assert world.mobAt(i) != world.boss();
        }
    }

    /** Kiểm tra thời lượng, vận tốc và đặt lại nhịp ngay khi HP chạm nửa máu. */
    private static void bossLurchesAndResetsAtHalfHp() {
        World world = new World();
        Player player = new Player(world);
        EyeOfCthulhuBoss boss = world.boss();
        boss.spawnAt(player.x(), player.y() - 240f);
        assert boss.hp() == EyeOfCthulhuBoss.MAX_HP && boss.effectiveContactDamage() == 20;
        assert !boss.isPhase2() && boss.bossFrame() >= 0 && boss.bossFrame() <= 2;
        assertLurch(world, player, 140, 3, 45, 3.6f, 8.5f);
        for (int i = 0; i < 140; i++) {
            boss.update(world, player);
        }
        assert Math.hypot(boss.vx, boss.vy) > 8f;
        int halfHp = EyeOfCthulhuBoss.MAX_HP / 2;
        assert boss.takeDamage(EyeOfCthulhuBoss.MAX_HP - halfHp - 1, 0f, 0f);
        assert boss.hp() == halfHp + 1 && !boss.isPhase2();
        clearImmunity(boss);
        assert boss.takeDamage(1, 0f, 0f);
        assert boss.hp() == halfHp && boss.isPhase2() && boss.effectiveContactDamage() == 28;
        assert boss.bossFrame() >= 3 && boss.bossFrame() <= 5;
        assertLurch(world, player, 75, 4, 38, 5.2f, 11.5f);

        boss.startRetreat();
        boss.deactivate();
        boss.spawnAt(player.x(), player.y() - 240f);
        assert !boss.isRetreating() && !boss.isPhase2() && boss.bossFrame() == 0;
        assertLurch(world, player, 140, 3, 45, 3.6f, 8.5f);
    }

    /** Quan sát hết nhịp lượn và từng cú húc, kể cả giảm tốc cuối nhịp. */
    private static void assertLurch(World world, Player player, int hoverTicks, int dashes,
            int dashTicks, float hoverSpeed, float dashSpeed) {
        EyeOfCthulhuBoss boss = world.boss();
        for (int i = 0; i < hoverTicks; i++) {
            boss.update(world, player);
            assert Math.hypot(boss.vx, boss.vy) <= hoverSpeed + 0.001;
        }
        for (int dash = 0; dash < dashes; dash++) {
            float dx = player.centerX() - boss.centerX(), dy = player.centerY() - boss.centerY();
            boss.update(world, player);
            float vx = boss.vx, vy = boss.vy;
            assert Math.abs(Math.hypot(vx, vy) - dashSpeed) < 0.001;
            assert (vx * dx + vy * dy) / (dashSpeed * Math.hypot(dx, dy)) > 0.9999;
            float playerX = player.x(), playerY = player.y();
            player.resetBody(playerX + 350f, playerY);
            for (int i = 1; i < dashTicks; i++) {
                boss.update(world, player);
                assert Math.abs(vx * boss.vy - vy * boss.vx) < 0.001 : "Húc phải giữ nguyên hướng";
                assert Math.hypot(boss.vx, boss.vy) > hoverSpeed : "Húc phải đủ số tick";
            }
            assert Math.hypot(boss.vx, boss.vy) < dashSpeed;
            player.resetBody(playerX, playerY);
        }
        boss.update(world, player);
        assert Math.hypot(boss.vx, boss.vy) <= hoverSpeed + 0.001;
    }

    /** Bình minh cho Boss rút lui ngay cả khi có đạn kết liễu trong cùng tick. */
    private static void retreatsWithoutContactOrLootAtDawn() {
        World world = new World();
        Player player = new Player(world);
        player.resetBody(player.x(), 500f);
        EyeOfCthulhuBoss boss = world.boss();
        world.time().setTicks(WorldTime.CYCLE_TICKS - 1);
        assert world.summonBoss(player);
        boss.spawnAt(player.x(), player.y());
        weaken(boss);
        fire(world, true, boss.centerX(), boss.centerY());
        float y = boss.y();
        world.updateWorld(player);
        assert boss.isRetreating() && boss.y() == y - 9f && player.hp() == player.maxHp();
        player.setFacingRight(true);
        Item.getById(ITEM_GOLD_SWORD).use(world, player, 0, 0, false);
        assert boss.hp() == 20;
        int retreatTicks = (int) Math.ceil((boss.y() - 4f) / 9f);
        for (int t = 0; t < retreatTicks; t++) {
            assert world.isBossActive();
            world.updateWorld(player);
        }
        assert !world.isBossActive() && countDrop(world, ITEM_DEMONITE_ORE) == 0;
    }

    /** Giữ trạng thái rút lui khi người chơi chết do va chạm hoặc đạn trong tick. */
    private static void retreatsWhenPlayerDies() {
        for (int cause = 0; cause < 4; cause++) {
            World world = new World();
            Player player = new Player(world);
            player.resetBody(player.x(), 500f);
            world.time().setTicks(WorldTime.NIGHT_START);
            assert world.summonBoss(player);
            EyeOfCthulhuBoss boss = world.boss();
            if (cause == 0) {
                player.takeDamage(player.hp(), 0f, 0f);
            } else {
                player.takeDamage(player.hp() - 1, 0f, 0f);
                clearImmunity(player);
                if (cause == 1) {
                    world.mobAt(32).spawnAt(player.x(), player.y());
                } else if (cause == 2) {
                    fire(world, false, player.centerX(), player.centerY());
                    weaken(boss);
                    fire(world, true, boss.centerX(), boss.centerY());
                } else {
                    boss.spawnAt(player.x(), player.y());
                }
            }
            world.updateWorld(player);
            assert player.hp() == player.maxHp() && boss.isRetreating() : cause;
            for (int t = 0; t < 180 && world.isBossActive(); t++) {
                world.updateWorld(player);
            }
            assert !world.isBossActive() && countDrop(world, ITEM_DEMONITE_ORE) == 0 : cause;
        }
    }

    /** Kiếm và đạn người chơi đều rơi đúng một lượt phần thưởng. */
    private static void swordsAndProjectilesDropLootOnce() {
        for (int weapon = 0; weapon < 2; weapon++) {
            World world = new World();
            Player player = new Player(world);
            world.time().setTicks(WorldTime.NIGHT_START);
            assert world.summonBoss(player);
            EyeOfCthulhuBoss boss = world.boss();
            boss.spawnAt(player.centerX() + 18f, player.y());
            weaken(boss);
            for (int hit = 0; hit < 2; hit++) {
                if (weapon == 0) {
                    player.setFacingRight(true);
                    assert Item.getById(ITEM_GOLD_SWORD).use(world, player, 0, 0, false);
                } else {
                    fire(world, true, boss.centerX(), boss.centerY());
                    world.projectiles().updateAll(world, player);
                }
                world.onBossDefeated();
                assert !world.isBossActive();
                assert countDrop(world, ITEM_DEMONITE_ORE) == 30;
                assert countDrop(world, ITEM_POTION) == 3;
                assert countDrop(world, ITEM_WOODEN_ARROW) == 10;
            }
        }
    }

    /** Kiểm tra thứ tự, trạm và nguyên liệu của toàn bộ 22 công thức mới. */
    private static void phase2RecipesMatchSpec() {
        assert Recipe.count() == 48;
        assertRecipe(15, ITEM_WOODEN_ARROW, ITEM_WOOD, 1, ITEM_STONE, 1);
        assertRecipe(16, ITEM_WOODEN_BOW, ITEM_WOOD, 8, ITEM_NONE, 0);
        assertRecipe(17, ITEM_COPPER_BOW, ITEM_COPPER_ORE, 6, ITEM_WOOD, 2);
        assertRecipe(18, ITEM_IRON_BOW, ITEM_IRON_ORE, 6, ITEM_WOOD, 2);
        assertRecipe(19, ITEM_GOLD_BOW, ITEM_GOLD_ORE, 6, ITEM_WOOD, 2);
        assertRecipe(20, ITEM_AMETHYST_STAFF, ITEM_COPPER_ORE, 6, ITEM_AMETHYST, 4);
        assertRecipe(21, ITEM_RUBY_STAFF, ITEM_GOLD_ORE, 6, ITEM_RUBY, 4);
        assertRecipe(22, ITEM_COPPER_HELMET, ITEM_COPPER_ORE, 5, ITEM_NONE, 0);
        assertRecipe(23, ITEM_COPPER_CHESTPLATE, ITEM_COPPER_ORE, 8, ITEM_NONE, 0);
        assertRecipe(24, ITEM_COPPER_LEGGINGS, ITEM_COPPER_ORE, 6, ITEM_NONE, 0);
        assertRecipe(25, ITEM_IRON_HELMET, ITEM_IRON_ORE, 5, ITEM_NONE, 0);
        assertRecipe(26, ITEM_IRON_CHESTPLATE, ITEM_IRON_ORE, 8, ITEM_NONE, 0);
        assertRecipe(27, ITEM_IRON_LEGGINGS, ITEM_IRON_ORE, 6, ITEM_NONE, 0);
        assertRecipe(28, ITEM_GOLD_HELMET, ITEM_GOLD_ORE, 5, ITEM_NONE, 0);
        assertRecipe(29, ITEM_GOLD_CHESTPLATE, ITEM_GOLD_ORE, 8, ITEM_NONE, 0);
        assertRecipe(30, ITEM_GOLD_LEGGINGS, ITEM_GOLD_ORE, 6, ITEM_NONE, 0);
        assertRecipe(31, ITEM_BOSS_EYE, ITEM_LENS, 6, ITEM_NONE, 0);
        assertRecipe(32, ITEM_DEMON_BOW, ITEM_DEMONITE_ORE, 8, ITEM_NONE, 0);
        assertRecipe(33, ITEM_LIGHTS_BANE, ITEM_DEMONITE_ORE, 10, ITEM_NONE, 0);
        assertRecipe(34, ITEM_SHADOW_HELMET, ITEM_DEMONITE_ORE, 8, ITEM_NONE, 0);
        assertRecipe(35, ITEM_SHADOW_CHESTPLATE, ITEM_DEMONITE_ORE, 12, ITEM_NONE, 0);
        assertRecipe(36, ITEM_SHADOW_LEGGINGS, ITEM_DEMONITE_ORE, 10, ITEM_NONE, 0);

        World world = new World();
        Player player = new Player(world);
        player.pickupItem(ITEM_DEMONITE_ORE, 18, Player.MAX_STACK);
        assert !Recipe.get(32).craft(world, player);
        int wx = World.WIDTH / 2 + 2;
        assert world.placeBlock(wx, world.surfaceY(wx) - 1, WorkbenchBlock.ID, player);
        assert Recipe.get(32).craft(world, player) && player.countItem(ITEM_DEMON_BOW) == 1;
        assert Recipe.get(33).craft(world, player) && player.countItem(ITEM_LIGHTS_BANE) == 1;
        assert player.countItem(ITEM_DEMONITE_ORE) == 0;
    }

    /** So sánh một công thức với đúng mục tương ứng trong bảng thiết kế. */
    private static void assertRecipe(int index, byte result, byte first, int amount, byte second, int secondAmount) {
        Recipe recipe = Recipe.get(index);
        assert recipe.resultId() == result && recipe.resultCount() == (index == 15 ? 15 : 1) : index;
        assert recipe.requiredStationId() == (index == 15 ? AirBlock.ID : WorkbenchBlock.ID) : index;
        assert recipe.ingredientCount() == (second == ITEM_NONE ? 1 : 2) : index;
        assert recipe.ingredientId(0) == first && recipe.ingredientAmount(0) == amount : index;
        if (second != ITEM_NONE) {
            assert recipe.ingredientId(1) == second && recipe.ingredientAmount(1) == secondAmount : index;
        }
    }

    /** Đặt đạn thử nghiệm ngay tại điểm va chạm, độc lập địa hình. */
    private static void fire(World world, boolean friendly, float x, float y) {
        byte type = friendly ? Projectile.TYPE_AMETHYST_BOLT : Projectile.TYPE_DARK_CASTER_BOLT;
        world.projectiles().spawn(type, friendly, true, x, y, 0f, 0f, 0f, 10, 10, 30, 0f, 90, 1);
    }

    /** Để Boss còn 20 HP và có thể nhận ngay đòn tiếp theo. */
    private static void weaken(EyeOfCthulhuBoss boss) {
        assert boss.takeDamage(EyeOfCthulhuBoss.MAX_HP - 20, 0f, 0f);
        clearImmunity(boss);
    }

    /** Đếm đủ tick miễn thương mà không di chuyển thực thể. */
    private static void clearImmunity(LivingEntity entity) {
        for (int i = 0; i < LivingEntity.HURT_IMMUNITY_TICKS; i++) {
            entity.tickCombatTimers();
        }
    }

    /** Cộng số lượng vật phẩm đang có trong pool đồ rơi. */
    private static int countDrop(World world, byte itemId) {
        int total = 0;
        for (int i = 0; i < world.dropCapacity(); i++) {
            if (world.dropAt(i).isActive() && world.dropAt(i).itemId() == itemId) {
                total += world.dropAt(i).count();
            }
        }
        return total;
    }
}
