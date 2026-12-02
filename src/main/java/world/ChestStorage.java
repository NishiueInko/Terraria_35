package world;

/** Kho lưu trữ 9 ô cho một rương trong Object Pool Zero-GC của World. */
public final class ChestStorage {
    /** Số ô chứa đồ cố định của mỗi rương. */
    public static final int SLOT_COUNT = 9;

    private final ItemContainer container = new ItemContainer(SLOT_COUNT);
    private int tileX = -1, tileY = -1;
    private boolean active;

    /** Kích hoạt rương tại tọa độ ô lưới (tx, ty) với kho trống. */
    public void activate(int tx, int ty) {
        container.clear();
        tileX = tx;
        tileY = ty;
        active = true;
    }

    /** Thu hồi rương về pool sau khi bị phá. */
    public void deactivate() {
        container.clear();
        tileX = -1;
        tileY = -1;
        active = false;
    }

    /** Cho biết slot rương này đang được sử dụng hay không. */
    public boolean isActive() { return active; }

    /** Trả hoành độ ô lưới của rương. */
    public int tileX() { return tileX; }

    /** Trả tung độ ô lưới của rương. */
    public int tileY() { return tileY; }

    /** Kiểm tra rương này có đang đặt đúng tại ô (tx, ty) hay không. */
    public boolean matches(int tx, int ty) { return active && tileX == tx && tileY == ty; }

    /** Trả kho chứa để thao tác kéo thả trực tiếp trên ô rương. */
    public ItemContainer container() { return container; }

    /** Trả mã vật phẩm tại ô slot (0..8). */
    public byte itemId(int slot) { return container.itemId(slot); }

    /** Trả số lượng vật phẩm tại ô slot (0..8). */
    public int count(int slot) { return container.count(slot); }

    /** Gán trực tiếp vật phẩm và số lượng cho một ô rương; số lượng <= 0 sẽ xóa ô. */
    public void setSlot(int slot, byte id, int count) {
        container.setSlot(slot, id, count);
    }

    /** Xóa sạch một ô rương. */
    public void clearSlot(int slot) { container.clearSlot(slot); }

    /** Cất vật phẩm vào rương (ưu tiên gộp stack sẵn có rồi ô trống) và trả về phần dư. */
    public int deposit(byte itemId, int count, int maxStack) {
        return container.deposit(itemId, count, maxStack);
    }
}
