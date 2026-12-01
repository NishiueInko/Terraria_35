package world.time;

/** Pha ban ngày: sinh Thỏ (Passive) là chủ yếu cùng Slime (Neutral). */
public final class DayPhase extends TimePhase {
    /** Thực thể dùng chung duy nhất (Zero-GC). */
    public static final DayPhase INSTANCE = new DayPhase();

    private DayPhase() {}

    /** Nhãn hiển thị ban ngày trên HUD. */
    @Override
    public String label() { return "Ngày"; }

    /** Ban ngày không phải ban đêm. */
    @Override
    public boolean isNight() { return false; }

    /** Tỉ lệ sinh 55% Thỏ và 45% Slime vào ban ngày. */
    @Override
    public byte selectSpawnMobId(int roll) { return roll < 55 ? MOB_BUNNY : MOB_SLIME; }
}
