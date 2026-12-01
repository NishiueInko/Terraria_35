package world.time;

/** Kiểm thử chu kỳ ngày/đêm, chuyển giao độ tối và chọn sinh vật theo pha. */
public final class WorldTimeTest {
    /** Chạy các khẳng định cho WorldTime và hai pha TimePhase. */
    public static void main(String[] args) {
        WorldTime time = new WorldTime();
        assert !time.phase().isNight() && "Ngày".equals(time.phase().label());
        assert time.skyNightStep() == 0 && time.worldShadeStep() == 0;
        assert time.phase().selectSpawnMobId(10) == TimePhase.MOB_BUNNY;
        assert time.phase().selectSpawnMobId(80) == TimePhase.MOB_SLIME;

        time.setTicks(WorldTime.NIGHT_START - WorldTime.TRANSITION_TICKS / 2);
        assert time.skyNightStep() > 0 && time.skyNightStep() < WorldTime.MAX_SKY_STEP;

        time.setTicks(WorldTime.NIGHT_START);
        assert time.phase().isNight() && "Đêm".equals(time.phase().label());
        assert time.skyNightStep() == WorldTime.MAX_SKY_STEP;
        assert time.worldShadeStep() == WorldTime.MAX_SHADE_STEP;
        assert time.phase().selectSpawnMobId(20) == TimePhase.MOB_ZOMBIE;

        time.setTicks(WorldTime.CYCLE_TICKS - 1);
        time.tick();
        assert time.ticks() == 0 && !time.phase().isNight();
    }
}
