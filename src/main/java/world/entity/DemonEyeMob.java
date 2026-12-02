package world.entity;

import world.World;
import world.time.TimePhase;

/** Quái bay ban đêm rơi một Lens khi bị hạ. */
public final class DemonEyeMob extends Mob {
    /** Khởi tạo Demon Eye với chiến lược bay đuổi. */
    public DemonEyeMob() {
        super(32, 22, 60, 2.8f, 0f, 16f * World.TILE_SIZE, 16, FlyingChaseBehavior.INSTANCE);
    }

    /** Bay và bật nhẹ khi chạm địa hình. */
    @Override
    protected void move(World world) { moveFlying(world, false); }

    /** Mã loài Demon Eye dùng cho bảng sinh quái và sprite. */
    @Override
    public byte mobTypeId() { return TimePhase.MOB_DEMON_EYE; }

    /** Rơi Lens khi bị hạ. */
    @Override
    public byte lootItemId() { return ITEM_LENS; }

    /** Rơi một Lens. */
    @Override
    public int lootCount() { return 1; }
}
