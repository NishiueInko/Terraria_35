package world.time;

/** Pha ban đêm: sinh Zombie (Hostile) là chủ yếu cùng Slime (Neutral). */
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
        if(roll < 45) return MOB_ZOMBIE;
        else if(roll < 85) return MOB_WOLF;
        else return MOB_SLIME;
    }
}