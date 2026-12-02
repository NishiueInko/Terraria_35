package world;

import java.util.Arrays;

/** Kho lưu trữ 9 ô cho một rương trong Object Pool Zero-GC của World. */
public final class ChestStorage {
    /** Số ô chứa đồ cố định của mỗi rương. */
    public static final int SLOT_COUNT = 9;

    private final byte[] itemIds = new byte[SLOT_COUNT];
    private final int[] counts = new int[SLOT_COUNT];
    private int tileX = -1, tileY = -1;
    private boolean active;

    /** Kích hoạt rương tại tọa độ ô lưới (tx, ty) với kho trống. */
    public void activate(int tx, int ty) {
        Arrays.fill(itemIds, Lootable.ITEM_NONE);
        Arrays.fill(counts, 0);
        tileX = tx;
        tileY = ty;
        active = true;
    }

    /** Thu hồi rương về pool sau khi bị phá. */
    public void deactivate() {
        Arrays.fill(itemIds, Lootable.ITEM_NONE);
        Arrays.fill(counts, 0);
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

    /** Trả mã vật phẩm tại ô slot (0..8). */
    public byte itemId(int slot) { return itemIds[slot]; }

    /** Trả số lượng vật phẩm tại ô slot (0..8). */
    public int count(int slot) { return counts[slot]; }

    /** Gán trực tiếp vật phẩm và số lượng cho một ô rương; số lượng <= 0 sẽ xóa ô. */
    public void setSlot(int slot, byte id, int count) {
        if (slot < 0 || slot >= SLOT_COUNT) {
            return;
        }
        if (id == Lootable.ITEM_NONE || count <= 0) {
            itemIds[slot] = Lootable.ITEM_NONE;
            counts[slot] = 0;
        } else {
            itemIds[slot] = id;
            counts[slot] = count;
        }
    }

    /** Xóa sạch một ô rương. */
    public void clearSlot(int slot) { setSlot(slot, Lootable.ITEM_NONE, 0); }

    /** Cất vật phẩm vào rương (ưu tiên gộp stack sẵn có rồi ô trống) và trả về phần dư. */
    public int deposit(byte itemId, int count, int maxStack) {
        if (itemId == Lootable.ITEM_NONE || count <= 0 || maxStack <= 0) {
            return Math.max(0, count);
        }
        int remaining = count;
        for (int i = 0; i < SLOT_COUNT && remaining > 0; i++) {
            if (itemIds[i] == itemId && counts[i] < maxStack) {
                int add = Math.min(remaining, maxStack - counts[i]);
                counts[i] += add;
                remaining -= add;
            }
        }
        for (int i = 0; i < SLOT_COUNT && remaining > 0; i++) {
            if (itemIds[i] == Lootable.ITEM_NONE) {
                int add = Math.min(remaining, maxStack);
                itemIds[i] = itemId;
                counts[i] = add;
                remaining -= add;
            }
        }
        return remaining;
    }
}
