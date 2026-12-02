package world;

import world.entity.Mob;
import world.entity.Player;
import world.entity.Projectile;
import world.entity.ProjectilePool;
import world.item.Item;

/** Kiểm thử tài nguyên vũ khí, va chạm, xuyên mục tiêu và tái sử dụng pool đạn. */
public final class ProjectileAndWeaponTest {
    public static void main(String[] args) {
        bowUsesOneArrow();
        rubyStaffPiercesTwoMobs();
        rubyBoltSkipsSameMobAfterImmunity();
        immuneMobDoesNotConsumePierce();
        worldAppliesProjectileCollisions();
        fullPoolReusesShortestLife();
        System.out.println("ProjectileAndWeaponTest PASS");
    }

    /** Cung chỉ bắn khi có mũi tên và gây sát thương theo bậc. */
    private static void bowUsesOneArrow() {
        World world = new World();
        Player player = new Player(world);
        player.setAim(player.centerX() + 200f, player.centerY());
        Item bow = Item.getById(Lootable.ITEM_WOODEN_BOW);
        assert !bow.use(world, player, 0, 0, false);
        assert !world.projectiles().at(0).isActive();

        player.pickupItem(Lootable.ITEM_WOODEN_ARROW, 2, Player.MAX_STACK);
        Mob slime = world.mobAt(8);
        slime.spawnAt(player.centerX() + 70f, player.centerY() - slime.height() / 2f);
        assert bow.use(world, player, 0, 0, false);
        assert player.countItem(Lootable.ITEM_WOODEN_ARROW) == 1;
        assert world.projectiles().at(0).type() == Projectile.TYPE_WOODEN_ARROW;
        for (int t = 0; t < 20; t++) {
            world.projectiles().updateAll(world, player);
        }
        assert slime.hp() == slime.maxHp() - 10 : "Cung Gỗ phải gây 10 sát thương";
    }

    /** Trượng Ruby đánh hai mục tiêu liên tiếp và từ chối bắn nếu thiếu Mana. */
    private static void rubyStaffPiercesTwoMobs() {
        World world = new World();
        Player player = new Player(world);
        player.setAim(player.centerX() + 200f, player.centerY());
        Item staff = Item.getById(Lootable.ITEM_RUBY_STAFF);
        Mob first = world.mobAt(16), second = world.mobAt(17);
        first.spawnAt(player.centerX() + 60f, player.y());
        second.spawnAt(player.centerX() + 120f, player.y());

        assert staff.use(world, player, 0, 0, false);
        assert player.mana() == Player.MAX_MANA - 7;
        Projectile shot = world.projectiles().at(0);
        assert shot.type() == Projectile.TYPE_RUBY_BOLT;
        for (int t = 0; t < 25; t++) {
            world.projectiles().updateAll(world, player);
        }
        assert first.hp() == first.maxHp() - 28 && second.hp() == second.maxHp() - 28
            : "Trượng Ruby phải trúng đúng một lần trên mỗi quái";
        assert !shot.isActive();
        assert player.consumeMana(player.mana() - 3);
        assert !staff.use(world, player, 0, 0, false);
        assert player.mana() == 3 && !shot.isActive();
    }

    /** Đạn Ruby đang chồng lên cùng một quái vẫn chỉ đánh một lần sau khi hết miễn thương. */
    private static void rubyBoltSkipsSameMobAfterImmunity() {
        World world = new World();
        Player player = new Player(world);
        Mob zombie = world.mobAt(16);
        // Biên phải giữ Zombie tại chỗ trong lượt đi tuần đầu tiên.
        zombie.spawnAt(World.PIXEL_WIDTH - zombie.width(),
            world.surfaceY(World.WIDTH - 1) * World.TILE_SIZE - zombie.height());
        ProjectilePool pool = world.projectiles();
        pool.spawn(Projectile.TYPE_RUBY_BOLT, true, false, zombie.centerX(), zombie.centerY(),
            0f, 0f, 0f, 12, 12, 28, 0f, 105, 2);
        Projectile shot = pool.at(0);
        pool.updateAll(world, player);
        assert zombie.hp() == zombie.maxHp() - 28;
        for (int t = 0; t <= Mob.HURT_IMMUNITY_TICKS; t++) {
            zombie.update(world, player);
            assert zombie.overlapsBox(shot.x(), shot.y(), shot.width(), shot.height());
            pool.updateAll(world, player);
        }
        assert zombie.hp() == zombie.maxHp() - 28 : "Đạn Ruby không được đánh lại cùng một quái";
        assert zombie.hurtTicks() == 0 && shot.isActive();
    }

    /** Va vào quái đang miễn thương vẫn giữ lượt xuyên để hạ quái kế tiếp. */
    private static void immuneMobDoesNotConsumePierce() {
        World world = new World();
        Player player = new Player(world);
        Mob first = world.mobAt(8), second = world.mobAt(9);
        first.spawnAt(115f, 91f);
        second.spawnAt(155f, 91f);
        assert first.takeDamage(1, 0, 0);
        ProjectilePool pool = world.projectiles();
        pool.spawn(Projectile.TYPE_AMETHYST_BOLT, true, false, 100f, 100f, 10f, 0f, 0f,
            10, 10, 35, 2f, 90, 1);
        for (int t = 0; t < 10; t++) {
            pool.updateAll(world, player);
        }
        assert first.hp() == first.maxHp() - 1;
        assert second.isDead() && !second.isActive();
        assert !pool.at(0).isActive();
        assert world.dropAt(0).isActive() && world.dropAt(0).itemId() == Lootable.ITEM_GEL;
    }

    /** Thế giới hủy đạn thường khi chạm đất và cho đạn xuyên khối đánh người chơi. */
    private static void worldAppliesProjectileCollisions() {
        World world = new World();
        Player player = new Player(world);
        ProjectilePool pool = world.projectiles();
        pool.spawn(Projectile.TYPE_AMETHYST_BOLT, true, false,
            player.centerX(), player.bottom() - 16f, 0f, 12f, 0f, 10, 10, 18, 3.5f, 90, 1);
        world.updateWorld(player);
        assert pool.at(0).isActive();
        world.updateWorld(player);
        assert !pool.at(0).isActive() : "Đạn thường phải dừng khi tâm chạm khối rắn";

        pool.spawn(Projectile.TYPE_DARK_CASTER_BOLT, false, true,
            player.centerX(), player.bottom() + World.TILE_SIZE, 0f, -12f, 0f, 12, 12, 14, 3f, 150, 1);
        for (int t = 0; t < 4; t++) {
            world.updateWorld(player);
        }
        assert player.hp() == Player.MAX_HP - 14;
        assert !pool.at(0).isActive();
    }

    /** Pool đầy thu hồi đạn ít thời gian nhất và ưu tiên ô đầu khi bằng nhau. */
    private static void fullPoolReusesShortestLife() {
        World world = new World();
        ProjectilePool pool = world.projectiles();
        assert pool.capacity() == ProjectilePool.CAPACITY;
        Projectile reused = pool.at(3), tied = pool.at(4);
        for (int i = 0; i < pool.capacity(); i++) {
            int life = i == 3 || i == 4 ? 30 : 50;
            pool.spawn(Projectile.TYPE_AMETHYST_BOLT, true, true, 100f, 100f, 1f, 0f, 0f,
                10, 10, 10, 2f, life, 1);
        }
        pool.spawn(Projectile.TYPE_RUBY_BOLT, true, true, 100f, 100f, 1f, 0f, 0f,
            12, 12, 10, 2f, 60, 2);
        assert pool.at(3) == reused && reused.type() == Projectile.TYPE_RUBY_BOLT;
        assert pool.at(4) == tied && tied.type() == Projectile.TYPE_AMETHYST_BOLT;
        for (int i = 0; i < 20; i++) {
            pool.spawn(Projectile.TYPE_AMETHYST_BOLT, true, true, 100f, 100f, 1f, 0f, 0f,
                10, 10, 10, 2f, 30 + i, 1);
        }
        for (int i = 0; i < pool.capacity(); i++) {
            assert pool.at(i).isActive();
        }
    }
}
