package world.entity;

import world.World;
import world.time.TimePhase;

public final class WolfMob extends Mob {
    public WolfMob() {
        super(30, 22, 50, 2f, 10f, 16f * World.TILE_SIZE, 10, HostileBehavior.INSTANCE);
    }

    /** Mã loại Wolf dùng cho bảng sinh quái và AssetManager **/
    @Override
    public byte mobTypeId() { return TimePhase.MOB_WOLF; }

    /** Rơi thức ăn khi bị hạ **/
    @Override
    public byte lootItemId() { return ITEM_FOOD; }

    @Override
    public int lootCount() { return 3; }
}
