package world.entity;

import world.World;

final class DeerclopsBehavior implements MobBehavior {
    static final DeerclopsBehavior INSTANCE = new DeerclopsBehavior();

    private DeerclopsBehavior() {}

    @Override
    public void tickAI(Mob mob, World world, Player player) {
        DeerclopsBoss boss = (DeerclopsBoss) mob;
        float dx = player.centerX() - boss.centerX(), direction = dx < 0 ? -1f : 1f;
        if (boss.isRetreating()) {
            boss.applyHorizontalIntent(-5.5f);
            boss.tryStepJump(world);
            if (++boss.retreatTicks >= 90 || boss.x() <= 0f) boss.deactivate();
            return;
        }
        int tick = ++boss.attackTicks;
        if (boss.attack == DeerclopsBoss.WALK) {
            boss.applyHorizontalIntent(Math.abs(dx) > 52f ? direction * boss.moveSpeed() : 0f);
            boss.tryStepJump(world);
            if (tick >= (boss.isPhase2() ? 65 : 90)) {
                boss.setFacingRight(direction > 0);
                boss.attack = DeerclopsBoss.SLAM;
                boss.attackTicks = 0;
            }
            return;
        }
        boss.applyHorizontalIntent(0f);
        float facing = boss.facingRight() ? 1f : -1f;
        if (boss.attack == DeerclopsBoss.SLAM) {
            if (tick == 24) {
                float feet = boss.y() + boss.height();
                for (int i = 0; i < 3; i++) {
                    world.projectiles().spawn(Projectile.TYPE_ICE_SPIKE, false, false, boss.centerX(),
                        feet - 18f - i * 20f, facing * (7.5f + i), 0f, 0f, 16, 16, 17, 4f, 55, 1);
                }
            }
            if (tick >= 36) {
                boss.attack = DeerclopsBoss.ROAR;
                boss.attackTicks = 0;
                boss.setFacingRight(direction > 0);
            }
        } else {
            if (tick == 23) {
                int shards = boss.isPhase2() ? 5 : 3;
                for (int i = 0; i < shards; i++) {
                    world.projectiles().spawn(Projectile.TYPE_DEERCLOPS_ICE, false, false, boss.centerX(),
                        boss.y() + 24f, facing * (3f + i * 1.7f), -8.5f + i * 1.3f,
                        0.28f, 16, 16, 21, 4f, 100, 1);
                }
            }
            if (tick >= 40) {
                boss.attack = DeerclopsBoss.WALK;
                boss.attackTicks = 0;
            }
        }
    }
}
