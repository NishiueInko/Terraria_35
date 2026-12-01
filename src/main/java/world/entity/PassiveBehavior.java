package world.entity;

import world.World;

/** Hành vi thụ động: đi tuần bình thường, chạy trốn ngược hướng người chơi khi bị đánh. */
public final class PassiveBehavior implements MobBehavior {
    /** Thực thể chiến lược dùng chung duy nhất (Zero-GC). */
    public static final PassiveBehavior INSTANCE = new PassiveBehavior();

    private PassiveBehavior() {}

    /** Chạy nhanh ngược hướng người chơi khi đang hoảng sợ, ngược lại đi tuần tự nhiên. */
    @Override
    public void tickAI(Mob mob, World world, Player player) {
        if (mob.isProvoked()) {
            float dir = mob.centerX() >= player.centerX() ? 1f : -1f;
            mob.applyHorizontalIntent(dir * mob.moveSpeed() * 2f);
            mob.tryStepJump(world);
        } else {
            mob.nextAiStep();
        }
    }
}
