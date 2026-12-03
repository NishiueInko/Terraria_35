package world.entity;

import world.World;
import world.time.TimePhase;

/** Boss bay xuyên khối với hai pha chiến đấu, được tái sử dụng khi triệu hồi. */
public final class EyeOfCthulhuBoss extends BossMob {
    /** Máu tối đa sau mỗi lần triệu hồi. */
    public static final int MAX_HP = 1000;

    // Tick trong nhịp hiện tại và vận tốc húc đã khóa hướng.
    int stateTicks;
    float dashVx, dashVy;
    private int dashesLeft;

    /** Khởi tạo Boss tại trạng thái chưa được triệu hồi. */
    public EyeOfCthulhuBoss() {
        super(76, 76, MAX_HP, 3.6f, 0f, 2000f, 20, EyeOfCthulhuBehavior.INSTANCE);
    }

    /** Khôi phục máu và bắt đầu lại nhịp lượn ở pha một. */
    @Override
    public void spawnAt(float px, float py) {
        super.spawnAt(px, py);
        setState(0);
    }

    /** Bắt đầu nhịp lượn mới khi máu lần đầu chạm ngưỡng pha hai. */
    @Override
    protected void onDamaged(int amount) {
        if (isPhase2() && hp + amount > MAX_HP / 2) {
            setState(0);
        }
    }

    /** Trả số cú húc còn lại, bằng không khi đang lượn. */
    int state() { return dashesLeft; }

    /** Bắt đầu một nhịp lượn hoặc một cú húc mới. */
    void setState(int dashesLeft) {
        this.dashesLeft = dashesLeft;
        stateTicks = 0;
    }

    /** Bay xuyên địa hình và thu hồi ngay khi rút lui đến mép trên. */
    @Override
    protected void move(World world) {
        moveFlying(world, true);
        if (isRetreating() && y <= 4f) {
            deactivate();
        }
    }

    @Override
    public void summonAt(World world, Player player) {
        spawnAt(player.centerX() - width * 0.5f, Math.max(32f, player.y() - 12f * World.TILE_SIZE));
    }

    @Override public boolean requiresNight() { return true; }
    @Override public String bossName() { return "Eye of Cthulhu"; }
    @Override public byte bossTypeId() { return World.BOSS_EYE; }

    @Override
    public void dropBonusLoot(World world, float x, float y) {
        world.spawnDrop(x, y, ITEM_POTION, 3);
        world.spawnDrop(x, y, ITEM_WOODEN_ARROW, 10);
    }

    /** Chọn khung 0–2 ở pha một hoặc 3–5 ở pha hai. */
    public int bossFrame() { return (isPhase2() ? 3 : 0) + stateTicks / 8 % 3; }

    /** Trả sát thương tiếp xúc theo pha. */
    @Override
    public int effectiveContactDamage() { return isPhase2() ? 28 : super.effectiveContactDamage(); }

    /** Mã Boss dùng cho bảng sprite. */
    @Override
    public byte mobTypeId() { return TimePhase.MOB_EYE_OF_CTHULHU; }

    /** Quặng Demonite là phần thưởng chính khi hạ Boss. */
    @Override
    public byte lootItemId() { return ITEM_DEMONITE_ORE; }

    /** Số quặng Demonite rơi cùng các vật phẩm phụ. */
    @Override
    public int lootCount() { return 30; }
}
