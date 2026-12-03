package world.entity;

import world.time.TimePhase;

public final class IceSlimeMob extends Mob {
    static final MobBehavior HOP_AND_CHASE = (mob, world, player) -> {
        HostileBehavior.INSTANCE.tickAI(mob, world, player);
        if (mob.onGround && mob.vx != 0 && !mob.inKnockback()) {
            mob.vy = -mob.jumpSpeed();
        }
    };

    public IceSlimeMob() {
        super(26, 19, 40, 1.8f, 7.5f, 448f, 10, HOP_AND_CHASE);
    }

    @Override public byte mobTypeId() { return TimePhase.MOB_ICE_SLIME; }
    @Override public byte lootItemId() { return ITEM_ICE; }
    @Override public int lootCount() { return 2; }
}
