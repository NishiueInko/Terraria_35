package world.entity;

import world.World;
import world.time.TimePhase;

/** Quái bay trong hang không rơi vật phẩm. */
public final class CaveBatMob extends Mob {
    /** Khởi tạo Cave Bat với chiến lược bay đuổi. */
    public CaveBatMob() {
        super(28, 22, 45, 3.2f, 0f, 16f * World.TILE_SIZE, 14, FlyingChaseBehavior.INSTANCE);
    }

    /** Bay và bật nhẹ khi chạm địa hình. */
    @Override
    protected void move(World world) { moveFlying(world, false); }

    /** Mã loài Cave Bat dùng cho bảng sinh quái và sprite. */
    @Override
    public byte mobTypeId() { return TimePhase.MOB_CAVE_BAT; }

    /** Không có loại vật phẩm rơi. */
    @Override
    public byte lootItemId() { return ITEM_NONE; }

    /** Không rơi vật phẩm. */
    @Override
    public int lootCount() { return 0; }
}
