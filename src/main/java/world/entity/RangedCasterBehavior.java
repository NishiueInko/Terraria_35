package world.entity;

import world.World;

/** Giữ khoảng cách với người chơi và bắn phép xuyên khối. */
public final class RangedCasterBehavior implements MobBehavior {
    /** Chiến lược dùng chung cho Dark Caster. */
    public static final RangedCasterBehavior INSTANCE = new RangedCasterBehavior();
    /** Khoảng cách ngang tối thiểu trước khi lùi, tính bằng pixel. */
    private static final float MIN_DISTANCE = 140f;
    /** Số tick tối thiểu giữa hai phát phép. */
    private static final int SHOT_INTERVAL = 120;
    /** Tốc độ đạn phép, tính bằng pixel mỗi tick. */
    private static final float BOLT_SPEED = 4.8f;

    private RangedCasterBehavior() {}

    /** Lùi khi áp sát và ngắm về tâm người chơi khi tới nhịp bắn. */
    @Override
    public void tickAI(Mob mob, World world, Player player) {
        int cooldown = mob.decAiTimer();
        float dx = player.centerX() - mob.centerX();
        float dy = player.centerY() - mob.centerY();
        float distanceSquared = dx * dx + dy * dy;
        float range = mob.detectRange();
        if (distanceSquared > range * range) {
            mob.applyHorizontalIntent(0f);
            return;
        }
        float direction = dx >= 0f ? 1f : -1f;
        float retreat = Math.min(mob.moveSpeed(), Math.max(0f, MIN_DISTANCE - Math.abs(dx)));
        mob.applyHorizontalIntent(-direction * retreat);
        if (retreat > 0f) {
            mob.tryStepJump(world);
        }
        mob.setFacingRight(direction > 0f);
        if (cooldown == 0) {
            float distance = (float) Math.sqrt(distanceSquared);
            float vx = distance > 0f ? dx / distance * BOLT_SPEED : direction * BOLT_SPEED;
            float vy = distance > 0f ? dy / distance * BOLT_SPEED : 0f;
            world.projectiles().spawn(Projectile.TYPE_DARK_CASTER_BOLT, false, true,
                mob.centerX(), mob.centerY(), vx, vy, 0f, 12, 12, 22, 3.5f, 150, 1);
            mob.setAiTimer(SHOT_INTERVAL);
        }
    }
}
