package world.entity;

import world.World;
import world.time.TimePhase;

/** Slime (Neutral): 35 HP, vô hại cho tới khi bị đánh mới phản công và gây 8 sát thương. */
public final class SlimeMob extends Mob {
    /** Khởi tạo Slime với chiến lược NeutralBehavior. */
    public SlimeMob() {
        super(24, 18, 35, 1.8f, 8.5f, 14f * World.TILE_SIZE, 8, NeutralBehavior.INSTANCE);
    }

    /** Bổ sung nhịp bật nhảy đặc trưng của Slime khi đang di chuyển trên mặt đất. */
    @Override
    public void update(World world, Player player) {
        if (isActive() && onGround && vx != 0 && aiTimer() % 35 == 0) {
            vy = -jumpSpeed() * 0.8f;
        }
        super.update(world, player);
    }

    /** Chỉ gây sát thương chạm khi đã bị người chơi khiêu khích. */
    @Override
    public int effectiveContactDamage() {
        return isProvoked() ? super.effectiveContactDamage() : 0;
    }

    /** Mã loài Slime dùng cho bảng sinh quái và AssetManager. */
    @Override
    public byte mobTypeId() { return TimePhase.MOB_SLIME; }

    /** Rơi thức ăn khi bị hạ. */
    @Override
    public byte lootItemId() { return ITEM_FOOD; }

    /** Rơi 1 miếng thức ăn. */
    @Override
    public int lootCount() { return 1; }
}
