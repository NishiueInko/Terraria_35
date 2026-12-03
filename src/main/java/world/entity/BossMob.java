package world.entity;

import world.World;

/** Mob tái sử dụng có thanh máu và điều kiện triệu hồi riêng. */
public abstract class BossMob extends Mob {
    private boolean retreating;

    protected BossMob(int width, int height, int maxHp, float moveSpeed, float jumpSpeed,
            float detectRange, int contactDamage, MobBehavior behavior) {
        super(width, height, maxHp, moveSpeed, jumpSpeed, detectRange, contactDamage, behavior);
    }

    @Override
    public void spawnAt(float x, float y) {
        super.spawnAt(x, y);
        retreating = false;
    }

    public abstract void summonAt(World world, Player player);
    public abstract String bossName();
    public abstract byte bossTypeId();
    public abstract void dropBonusLoot(World world, float x, float y);

    public boolean isPhase2() { return hp <= maxHp / 2; }
    public final boolean isRetreating() { return retreating; }
    public final void startRetreat() { retreating = true; }
    public boolean requiresNight() { return false; }
    public byte requiredBiome() { return -1; }

    public boolean shouldRetreat(World world, Player player) {
        return player.isDead() || (requiresNight() && !world.time().phase().isNight());
    }

    public boolean overlapsAttackBox(float x, float y, float w, float h) {
        return overlapsBox(x, y, w, h);
    }

    public boolean overlapsPlayer(Player player) {
        return overlapsAttackBox(player.x(), player.y(), player.width(), player.height());
    }

    public int contactDamage(Player player) { return effectiveContactDamage(); }
}
