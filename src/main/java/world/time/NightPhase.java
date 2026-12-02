package world.time;

/** Pha ban đêm: sinh Zombie, Demon Eye, Wolf và Slime. */
public final class NightPhase extends TimePhase {
    /** Thực thể dùng chung duy nhất (Zero-GC). */
    public static final NightPhase INSTANCE = new NightPhase();

    private NightPhase() {}

    /** Nhãn hiển thị ban đêm trên HUD. */
    @Override
    public String label() { return "Đêm"; }

    /** Đánh dấu đang ở pha ban đêm. */
    @Override
    public boolean isNight() { return true; }

    /** Tỉ lệ sinh mob vào ban đêm. */
    @Override
    public byte selectSpawnMobId(int roll) {
        if (roll < 35) return MOB_ZOMBIE;
        if (roll < 70) return MOB_DEMON_EYE;
        if (roll < 90) return MOB_WOLF;
        return MOB_SLIME;
    }
}
