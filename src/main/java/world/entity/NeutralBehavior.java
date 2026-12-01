package world.entity;

import world.World;

/** Hành vi trung lập: đi tuần vô hại, chỉ ủy quyền đuổi đánh khi bị khiêu khích. */
public final class NeutralBehavior implements MobBehavior {
    /** Thực thể chiến lược dùng chung duy nhất (Zero-GC). */
    public static final NeutralBehavior INSTANCE = new NeutralBehavior();

    private NeutralBehavior() {}

    /** Ủy quyền sang HostileBehavior khi đang bị khiêu khích, ngược lại đi tuần. */
    @Override
    public void tickAI(Mob mob, World world, Player player) {
        if (mob.isProvoked()) {
            HostileBehavior.INSTANCE.tickAI(mob, world, player);
        } else {
            mob.nextAiStep();
        }
    }
}
