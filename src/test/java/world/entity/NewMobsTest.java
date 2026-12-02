package world.entity;

import world.Lootable;
import world.World;
import world.block.StoneBlock;
import world.time.NightPhase;
import world.time.TimePhase;
import world.time.WorldTime;

/** Kiểm thử sinh quái, chuyển động bay và đạn phép xuyên khối. */
public final class NewMobsTest {
    /** Chạy các kiểm thử với assertions bật. */
    public static void main(String[] args) {
        poolAndNightDistribution();
        flightChasesAndBounces();
        casterShootsThroughWall();
        surfaceAndCaveSpawnsFit();
        System.out.println("NewMobsTest PASS");
    }

    /** Kiểm tra toàn bộ chỉ số, thông số quái mới và tỉ lệ sinh ban đêm. */
    private static void poolAndNightDistribution() {
        World world = new World();
        assert world.mobCapacity() == 48 && World.MAX_ACTIVE_MOBS == 14;
        byte[] mobTypes = {TimePhase.MOB_BUNNY, TimePhase.MOB_SLIME, TimePhase.MOB_ZOMBIE,
            TimePhase.MOB_WOLF, TimePhase.MOB_DEMON_EYE, TimePhase.MOB_CAVE_BAT, TimePhase.MOB_DARK_CASTER};
        int[] slotEnds = {8, 16, 24, 32, 38, 43, 48};
        int slot = 0;
        for (int group = 0; group < mobTypes.length; group++) {
            for (; slot < slotEnds[group]; slot++) {
                assert world.mobAt(slot).mobTypeId() == mobTypes[group] : slot;
            }
        }
        Mob eye = world.mobAt(32), bat = world.mobAt(38), caster = world.mobAt(43);
        assert eye.width() == 32 && eye.height() == 22 && eye.hp() == 60 && eye.moveSpeed() == 2.8f;
        assert eye.effectiveContactDamage() == 16 && eye.lootItemId() == Lootable.ITEM_LENS && eye.lootCount() == 1;
        assert bat.width() == 28 && bat.height() == 22 && bat.hp() == 45 && bat.moveSpeed() == 3.2f;
        assert bat.effectiveContactDamage() == 14 && bat.lootItemId() == Lootable.ITEM_NONE && bat.lootCount() == 0;
        assert caster.width() == 24 && caster.height() == 44 && caster.hp() == 70 && caster.detectRange() == 420f;
        assert caster.effectiveContactDamage() == 12 && caster.lootItemId() == Lootable.ITEM_AMETHYST
            && caster.lootCount() == 1;

        for (int roll = 0; roll < 100; roll++) {
            byte expected = roll < 35 ? TimePhase.MOB_ZOMBIE : roll < 70 ? TimePhase.MOB_DEMON_EYE
                : roll < 90 ? TimePhase.MOB_WOLF : TimePhase.MOB_SLIME;
            assert NightPhase.INSTANCE.selectSpawnMobId(roll) == expected : roll;
        }
    }

    /** Kiểm tra đuổi theo tâm người chơi và va chạm khi mép hitbox vướng khối. */
    private static void flightChasesAndBounces() {
        World world = new World();
        Player player = new Player(world);
        Mob eye = world.mobAt(32);
        eye.spawnAt(player.centerX() + 140f, player.y() - 90f);
        float startX = eye.x(), startY = eye.y();
        for (int tick = 0; tick < 20; tick++) {
            eye.update(world, player);
        }
        assert eye.x() < startX && eye.y() > startY && eye.y() < startY + 35f;
        assert !eye.onGround() && !eye.facingRight();

        int col = World.WIDTH / 2 + 4, row = world.surfaceY(col) - 1;
        assert world.placeBlock(col, row, StoneBlock.ID, player);
        int left = col * World.TILE_SIZE, top = row * World.TILE_SIZE;
        eye.spawnAt(left - eye.width() - 2, top - eye.height() + 4);
        assert eye.takeDamage(1, 4f, 0f);
        eye.update(world, player);
        assert eye.x() == left - eye.width() && eye.vx == -2f && eye.vy == 0f;

        eye.spawnAt(left - eye.width() + 4, top - eye.height() - 2);
        assert eye.takeDamage(1, 0f, 4f);
        eye.update(world, player);
        assert eye.bottom() == top && eye.vy == -2f && !eye.onGround();
    }

    /** Theo dõi đạn xuyên khối rắn, trừ đúng máu và giữ nhịp bắn 120 tick. */
    private static void casterShootsThroughWall() {
        World world = new World();
        Player player = new Player(world);
        int col = World.WIDTH / 2 + 4, row = world.surfaceY(col) - 1;
        assert world.placeBlock(col, row, StoneBlock.ID, player);
        player.x = (col - 3) * World.TILE_SIZE;
        player.y = (row + 0.5f) * World.TILE_SIZE - player.height() * 0.5f;
        Mob caster = world.mobAt(43);
        caster.spawnAt((col + 3) * World.TILE_SIZE, player.y());

        Projectile bolt = world.projectiles().at(0);
        int initialHp = player.hp();
        caster.update(world, player);
        assert bolt.isActive() && bolt.type() == Projectile.TYPE_DARK_CASTER_BOLT && !bolt.fromPlayer();
        assert bolt.lifeTicks() == 150 && Math.abs(Math.hypot(bolt.vx(), bolt.vy()) - 4.8) < 0.001;

        boolean crossedSolid = false;
        for (int tick = 1; tick < 120; tick++) {
            world.projectiles().updateAll(world, player);
            crossedSolid |= bolt.isActive() && (int) ((bolt.x() + 6f) / World.TILE_SIZE) == col;
            caster.y = player.y();
            caster.vy = 0;
            caster.update(world, player);
        }
        assert crossedSolid && !bolt.isActive() && player.hp() == initialHp - 22;
        caster.update(world, player);
        assert bolt.isActive() && bolt.lifeTicks() == 150;

        caster.spawnAt(player.centerX() + 60f, player.y() - 2 * World.TILE_SIZE);
        float startX = caster.x();
        caster.update(world, player);
        assert caster.x() > startX : "Dark Caster phải lùi ra xa người chơi";
    }

    /** Kiểm tra quái sinh từ vòng cập nhật thế giới vừa với các ô trống. */
    private static void surfaceAndCaveSpawnsFit() {
        World world = new World();
        Player player = new Player(world);
        world.time().setTicks(WorldTime.NIGHT_START);
        boolean eyeSpawned = false;
        for (int tick = 0; tick < 1500 && !eyeSpawned; tick++) {
            world.updateWorld(player);
            Mob eye = world.mobAt(32);
            if (eye.isActive()) {
                int col = (int) (eye.centerX() / World.TILE_SIZE);
                int heightAboveSurface = world.surfaceY(col) - (int) (eye.y() / World.TILE_SIZE);
                assert heightAboveSurface >= 8 && heightAboveSurface <= 13;
                eyeSpawned = true;
            }
        }
        assert eyeSpawned;

        world = new World();
        player = new Player(world);
        int playerCol = (int) (player.centerX() / World.TILE_SIZE), playerRow = world.surfaceY(playerCol) + 18;
        player.y = (playerRow + 0.5f) * World.TILE_SIZE - player.height() * 0.5f;
        boolean batSpawned = false, casterSpawned = false;
        for (int tick = 0; tick < 12000 && !(batSpawned && casterSpawned); tick++) {
            world.updateWorld(player);
            for (int slot = 0; slot < world.mobCapacity(); slot++) {
                Mob mob = world.mobAt(slot);
                if (!mob.isActive()) {
                    continue;
                }
                assert slot >= 38 : "Chỉ sinh quái hang động khi người chơi ở dưới hang";
                int col = (int) (mob.centerX() / World.TILE_SIZE), row = (int) (mob.centerY() / World.TILE_SIZE);
                assert Math.abs(col - playerCol) >= 16 && Math.hypot(col - playerCol, row - playerRow) <= 30;
                assert row > world.surfaceY(col) && !world.isSolid(col, row);
                if (slot < 43) {
                    assert (int) (mob.y() / World.TILE_SIZE) == (int) ((mob.bottom() - 1) / World.TILE_SIZE);
                    batSpawned = true;
                } else {
                    assert !world.isSolid(col, row - 1) && world.isSolid(col, row + 1);
                    assert mob.bottom() == (row + 1) * World.TILE_SIZE;
                    casterSpawned = true;
                }
                mob.deactivate();
            }
        }
        assert batSpawned && casterSpawned;
    }
}
