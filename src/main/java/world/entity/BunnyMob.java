package world.entity;

import world.time.TimePhase;

/** Thỏ (Passive): 20 HP, vô hại, chạy trốn khi bị đánh và rơi 1 thức ăn. */
public final class BunnyMob extends Mob {
    /** Khởi tạo Thỏ với chiến lược PassiveBehavior. */
    public BunnyMob() {
        super(20, 20, 20, 1.4f, 8.0f, 0f, 0, PassiveBehavior.INSTANCE);
    }

    /** Giữ trạng thái hoảng sợ 180 tick khi bị đánh. */
    @Override
    protected void onDamaged(int amount) {
        provoke(180);
    }

    /** Mã loài Thỏ dùng cho bảng sinh quái và AssetManager. */
    @Override
    public byte mobTypeId() { return TimePhase.MOB_BUNNY; }

    /** Rơi thức ăn khi bị hạ. */
    @Override
    public byte lootItemId() { return ITEM_FOOD; }

    /** Rơi 1 miếng thức ăn. */
    @Override
    public int lootCount() { return 1; }
}
