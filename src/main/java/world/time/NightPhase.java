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

    /** Tỉ lệ sinh 65% Zombie và 35% Slime vào ban đêm. */
    @Override
    public byte selectSpawnMobId(int roll) { return roll < 65 ? MOB_ZOMBIE : MOB_SLIME; }
}
