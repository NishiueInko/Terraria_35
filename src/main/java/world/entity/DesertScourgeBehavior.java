package world.entity;

import world.World;

final class DesertScourgeBehavior implements MobBehavior {
    static final DesertScourgeBehavior INSTANCE = new DesertScourgeBehavior();

    private DesertScourgeBehavior() {}

    @Override
    public void tickAI(Mob mob, World world, Player player) {
        DesertScourgeBoss boss = (DesertScourgeBoss) mob;
        if (boss.isRetreating()) return;
        float dx = player.centerX() - boss.centerX();
        float dy = player.centerY() - boss.centerY();
        int col = (int) (boss.centerX() / World.TILE_SIZE), row = (int) (boss.centerY() / World.TILE_SIZE);
        boolean buried = world.isSolid(col, row) || row >= world.surfaceY(col) + 3;
        int cooldown = boss.decAiTimer();
        if (buried) {
            float targetX = dx + Math.copySign(58f, dx);
            float targetY = Math.min(dy - 90f, -80f);
            float speed = boss.isPhase2() ? 7.8f : boss.moveSpeed();
            float scale = speed / (float) Math.hypot(targetX, targetY);
            boss.applyFlyIntent(boss.vx * 0.82f + targetX * scale * 0.18f,
                boss.vy * 0.82f + targetY * scale * 0.18f);
        } else {
            boss.applyFlyIntent(boss.vx, Math.min(boss.vy + 0.18f, 9f));
            if (cooldown == 0) {
                double aim = Math.atan2(dy, dx);
                int shots = boss.isPhase2() ? 4 : 3;
                for (int i = 0; i < shots; i++) {
                    double angle = aim + (i - (shots - 1) / 2.0) * 0.19;
                    world.projectiles().spawn(Projectile.TYPE_SAND_BLAST, false, false, boss.centerX(),
                        boss.centerY(), 8f * (float) Math.cos(angle), 8f * (float) Math.sin(angle),
                        0f, 13, 13, 15, 3f, 70, 1);
                }
                boss.setAiTimer(boss.isPhase2() ? 75 : 110);
            }
        }
    }
}
