package world.entity;

import world.World;
import world.time.TimePhase;

/** Zombie (Hostile): 50 HP, chủ động đuổi đánh ban đêm (12 sát thương), rơi 2 thức ăn. */
public final class ZombieMob extends Mob {
    /** Khởi tạo Zombie với chiến lược HostileBehavior trong tầm 16 ô. */
    public ZombieMob() {
        super(24, 44, 50, 1.6f, 9.0f, 16f * World.TILE_SIZE, 12, HostileBehavior.INSTANCE);
    }

    /** Mã loài Zombie dùng cho bảng sinh quái và AssetManager. */
    @Override
    public byte mobTypeId() { return TimePhase.MOB_ZOMBIE; }

    /** Rơi thức ăn khi bị hạ. */
    @Override
    public byte lootItemId() { return ITEM_FOOD; }

    /** Rơi 2 miếng thức ăn. */
    @Override
    public int lootCount() { return 2; }
}
