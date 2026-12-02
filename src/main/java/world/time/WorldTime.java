package world.time;

/** Bộ đếm chu kỳ ngày/đêm 7.200 tick và tính bậc chuyển giao bầu trời, bóng tối. */
public final class WorldTime {
    /** Tổng độ dài chu kỳ, mốc bắt đầu ban đêm và thời gian chuyển giao bình minh/hoàng hôn. */
    public static final int CYCLE_TICKS = 7200, NIGHT_START = 4320, TRANSITION_TICKS = 600;
    /** Bậc tối đa cho pha bầu trời đêm và lớp phủ bóng tối cảnh vật. */
    public static final int MAX_SKY_STEP = 16, MAX_SHADE_STEP = 12;
    /** Khởi tạo cả hai pha khi tạo đồng hồ, trước tick hoặc lần đổi pha đầu tiên. */
    private static final TimePhase DAY = DayPhase.INSTANCE, NIGHT = NightPhase.INSTANCE;

    private int ticks;

    /** Khởi tạo thời gian tại đầu ban ngày. */
    public WorldTime() {}

    /** Tăng thời gian thêm một tick và quay vòng khi hết chu kỳ. */
    public void tick() {
        if (++ticks >= CYCLE_TICKS) {
            ticks = 0;
        }
    }

    /** Trả số tick hiện tại trong chu kỳ. */
    public int ticks() { return ticks; }

    /** Đặt lại thời gian an toàn trong đoạn 0..CYCLE_TICKS-1. */
    public void setTicks(int ticks) { this.ticks = Math.floorMod(ticks, CYCLE_TICKS); }

    /** Trả pha thời gian đa hình tương ứng với tick hiện tại. */
    public TimePhase phase() { return ticks < NIGHT_START ? DAY : NIGHT; }

    /** Tính bậc pha bầu trời đêm từ 0 (ngày) đến 16 (đêm). */
    public int skyNightStep() { return nightStep(MAX_SKY_STEP); }

    /** Tính bậc phủ bóng tối lên thế giới từ 0 (sáng) đến 12 (tối). */
    public int worldShadeStep() { return nightStep(MAX_SHADE_STEP); }

    /** Nội suy tuyến tính nguyên qua 4 đoạn: ngày, hoàng hôn, đêm, bình minh. */
    private int nightStep(int maxStep) {
        int duskStart = NIGHT_START - TRANSITION_TICKS;
        int dawnStart = CYCLE_TICKS - TRANSITION_TICKS;
        if (ticks < duskStart) {
            return 0;
        }
        if (ticks < NIGHT_START) {
            return (ticks - duskStart) * maxStep / TRANSITION_TICKS;
        }
        if (ticks < dawnStart) {
            return maxStep;
        }
        return (CYCLE_TICKS - ticks) * maxStep / TRANSITION_TICKS;
    }
}
