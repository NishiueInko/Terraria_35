package world.entity;

import world.World;

/** Hành vi hung hãn: đuổi theo người chơi trong tầm phát hiện và nhảy vượt bậc 1 ô. */
public final class HostileBehavior implements MobBehavior {
    /** Thực thể chiến lược dùng chung duy nhất (Zero-GC). */
    public static final HostileBehavior INSTANCE = new HostileBehavior();

    private HostileBehavior() {}

    /** Đuổi về phía người chơi khi vào tầm phát hiện, ngược lại đi tuần chậm. */
    @Override
    public void tickAI(Mob mob, World world, Player player) {
        float dx = player.centerX() - mob.centerX();
        float dy = player.centerY() - mob.centerY();
        float range = mob.detectRange();
        if (dx * dx + dy * dy <= range * range) {
            float dir = dx >= 0f ? 1f : -1f;
            mob.applyHorizontalIntent(dir * mob.moveSpeed());
            mob.tryStepJump(world);
        } else {
            mob.nextAiStep();
        }
    }
}
