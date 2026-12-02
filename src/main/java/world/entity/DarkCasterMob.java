package world.entity;

import world.time.TimePhase;

/** Quái hang đi bộ, bắn phép xuyên khối và rơi một Amethyst. */
public final class DarkCasterMob extends Mob {
    /** Khởi tạo Dark Caster với bán kính phát hiện 420 pixel. */
    public DarkCasterMob() {
        super(24, 44, 70, 1.6f, 10f, 420f, 12, RangedCasterBehavior.INSTANCE);
    }

    /** Mã loài Dark Caster dùng cho bảng sinh quái và sprite. */
    @Override
    public byte mobTypeId() { return TimePhase.MOB_DARK_CASTER; }

    /** Rơi Amethyst khi bị hạ. */
    @Override
    public byte lootItemId() { return ITEM_AMETHYST; }

    /** Rơi một Amethyst. */
    @Override
    public int lootCount() { return 1; }
}
