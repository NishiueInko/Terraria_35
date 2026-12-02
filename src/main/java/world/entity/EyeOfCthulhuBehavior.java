package world.entity;

import world.World;

/** Lượn trên người chơi rồi lao liên tiếp theo nhịp của mỗi pha. */
public final class EyeOfCthulhuBehavior implements MobBehavior {
    /** Chiến lược dùng chung, trạng thái nằm trên Boss của từng thế giới. */
    public static final EyeOfCthulhuBehavior INSTANCE = new EyeOfCthulhuBehavior();

    /** Chỉ khởi tạo một chiến lược cho mọi thế giới. */
    private EyeOfCthulhuBehavior() {}

    /** Chọn vận tốc lượn, khóa hướng húc hoặc bay thẳng lên khi rút lui. */
    @Override
    public void tickAI(Mob mob, World world, Player player) {
        EyeOfCthulhuBoss boss = (EyeOfCthulhuBoss) mob;
        if (boss.isRetreating()) {
            boss.vx = 0f;
            boss.vy = -9f;
            return;
        }

        boolean phase2 = boss.isPhase2();
        int dashesLeft = boss.state();
        float dx = player.centerX() - boss.centerX();
        float dy = player.centerY() - boss.centerY();
        if (dashesLeft == 0) {
            int hoverTicks = phase2 ? 75 : 140;
            dx += 80f * (float) Math.sin(boss.stateTicks * (2 * Math.PI / hoverTicks));
            dy -= 170f;
            float speed = phase2 ? 5.2f : boss.moveSpeed();
            float scale = speed / Math.max(speed, (float) Math.sqrt(dx * dx + dy * dy));
            boss.vx = dx * scale;
            boss.vy = dy * scale;
            if (++boss.stateTicks == hoverTicks) {
                boss.setState(phase2 ? 4 : 3);
            }
        } else {
            int dashTicks = phase2 ? 38 : 45;
            if (boss.stateTicks == 0) {
                if (dx == 0f && dy == 0f) {
                    dx = boss.facingRight() ? 1f : -1f;
                }
                float scale = (phase2 ? 11.5f : 8.5f) / (float) Math.sqrt(dx * dx + dy * dy);
                boss.dashVx = dx * scale;
                boss.dashVy = dy * scale;
            }
            float speedFactor = 1f - 0.02f * Math.max(0, boss.stateTicks - (dashTicks - 10));
            boss.vx = boss.dashVx * speedFactor;
            boss.vy = boss.dashVy * speedFactor;
            if (++boss.stateTicks == dashTicks) {
                boss.setState(dashesLeft - 1);
            }
        }
        if (boss.vx != 0f) {
            boss.setFacingRight(boss.vx > 0f);
        }
    }
}
