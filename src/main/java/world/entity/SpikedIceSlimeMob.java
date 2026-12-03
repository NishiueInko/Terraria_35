package world.entity;

import world.World;
import world.time.TimePhase;

public final class SpikedIceSlimeMob extends Mob {
    private int shotCooldown;

    public SpikedIceSlimeMob() {
        super(26, 19, 60, 1.8f, 7.5f, 448f, 14, IceSlimeMob.HOP_AND_CHASE);
    }

    @Override
    public void spawnAt(float x, float y) {
        super.spawnAt(x, y);
        shotCooldown = 45;
    }

    @Override
    public void update(World world, Player player) {
        super.update(world, player);
        if (!isActive() || player.isDead()) return;
        if (shotCooldown > 0 && --shotCooldown > 0) return;
        float dx = player.centerX() - centerX(), dy = player.centerY() - centerY();
        float distance = (float) Math.hypot(dx, dy);
        if (distance < 1f || distance > 12f * World.TILE_SIZE) return;
        world.projectiles().spawn(Projectile.TYPE_ICE_SPIKE, false, false,
            centerX(), centerY(), 7f * dx / distance, 7f * dy / distance, 0f,
            12, 12, 12, 3f, 65, 1);
        shotCooldown = 110;
    }

    @Override public byte mobTypeId() { return TimePhase.MOB_SPIKED_ICE_SLIME; }
    @Override public byte lootItemId() { return ITEM_ICE; }
    @Override public int lootCount() { return 3; }
}
