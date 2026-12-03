package world.entity;

import world.time.TimePhase;

public final class SandSlimeMob extends Mob {
    public SandSlimeMob() {
        super(26, 19, 48, 1.8f, 7.5f, 448f, 12, IceSlimeMob.HOP_AND_CHASE);
    }

    @Override public byte mobTypeId() { return TimePhase.MOB_SAND_SLIME; }
    @Override public byte lootItemId() { return ITEM_SAND; }
    @Override public int lootCount() { return 2; }
}
