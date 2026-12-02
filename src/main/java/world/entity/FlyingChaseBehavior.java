package world.entity;

import world.World;

/** Đuổi theo người chơi trong tầm phát hiện và bay lượn chậm ngoài tầm. */
public final class FlyingChaseBehavior implements MobBehavior {
    /** Chiến lược dùng chung cho các mob bay. */
    public static final FlyingChaseBehavior INSTANCE = new FlyingChaseBehavior();
    /** Thời lượng một vòng lượn khi chưa phát hiện người chơi. */
    private static final int PATROL_TICKS = 180;

    private FlyingChaseBehavior() {}

    /** Nội suy vận tốc tới hướng đuổi hoặc hướng lượn hiện tại. */
    @Override
    public void tickAI(Mob mob, World world, Player player) {
        float dx = player.centerX() - mob.centerX();
        float dy = player.centerY() - mob.centerY();
        float distanceSquared = dx * dx + dy * dy;
        float range = mob.detectRange(), speed = mob.moveSpeed();
        float desiredVx, desiredVy;
        if (distanceSquared <= range * range) {
            float scale = speed / Math.max(speed, (float) Math.sqrt(distanceSquared));
            desiredVx = dx * scale;
            desiredVy = dy * scale;
        } else {
            int phase = (mob.aiTimer() + 1) % PATROL_TICKS;
            mob.setAiTimer(phase);
            double angle = phase * (2 * Math.PI / PATROL_TICKS);
            desiredVx = (float) Math.cos(angle) * speed * 0.45f;
            desiredVy = (float) Math.sin(angle) * speed * 0.2f;
        }
        mob.applyFlyIntent(mob.vx + (desiredVx - mob.vx) * 0.15f, mob.vy + (desiredVy - mob.vy) * 0.15f);
    }
}
