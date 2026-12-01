package world.time;

/** Pha thời gian trừu tượng định nghĩa nhãn hiển thị và quy luật sinh sinh vật. */
public abstract class TimePhase {
    /** Mã loại sinh vật dùng chung cho bảng sinh quái theo pha thời gian. */
    public static final byte MOB_BUNNY = 0, MOB_SLIME = 1, MOB_ZOMBIE = 2, MOB_WOLF = 3;

    /** Chỉ các lớp pha cụ thể trong package khởi tạo. */
    protected TimePhase() {}

    /** Trả nhãn pha hiển thị trên HUD. */
    public abstract String label();

    /** Cho biết pha hiện tại có phải ban đêm hay không. */
    public abstract boolean isNight();

    /** Chọn mã sinh vật cần sinh dựa trên số ngẫu nhiên trong đoạn 0..99. */
    public abstract byte selectSpawnMobId(int roll);
}