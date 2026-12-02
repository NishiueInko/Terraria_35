package world;

import java.util.Arrays;

/** Kho đồ có số ô cố định, dùng chung cho túi và rương. */
public final class ItemContainer {
    private final byte[] itemIds;
    private final int[] counts;

    /** Cấp phát kho trống với số ô đã cho. */
    public ItemContainer(int size) {
        itemIds = new byte[size];
        counts = new int[size];
    }

    /** Trả tổng số ô của kho. */
    public int size() { return itemIds.length; }

    /** Trả mã vật phẩm tại ô hoặc {@code ITEM_NONE} nếu ô trống. */
    public byte itemId(int slot) { return itemIds[slot]; }

    /** Trả số lượng vật phẩm tại ô. */
    public int count(int slot) { return counts[slot]; }

    /** Gán vật phẩm cho một ô. Số lượng không dương sẽ xóa ô. */
    public void setSlot(int slot, byte id, int count) {
        if (slot < 0 || slot >= size()) {
            return;
        }
        boolean empty = id == Lootable.ITEM_NONE || count <= 0;
        itemIds[slot] = empty ? Lootable.ITEM_NONE : id;
        counts[slot] = empty ? 0 : count;
    }

    /** Xóa vật phẩm trong một ô. */
    public void clearSlot(int slot) { setSlot(slot, Lootable.ITEM_NONE, 0); }

    /** Dọn trống toàn bộ kho. */
    public void clear() {
        Arrays.fill(itemIds, Lootable.ITEM_NONE);
        Arrays.fill(counts, 0);
    }

    /** Kiểm tra còn ô trống hoặc stack cùng loại chưa đầy. */
    public boolean canAccept(byte id, int maxStack) {
        if (id == Lootable.ITEM_NONE || maxStack <= 0) {
            return false;
        }
        for (int i = 0; i < size(); i++) {
            if (itemIds[i] == Lootable.ITEM_NONE || (itemIds[i] == id && counts[i] < maxStack)) {
                return true;
            }
        }
        return false;
    }

    /** Gộp ô có sẵn trước khi lấp ô trống rồi trả số lượng chưa cất được. */
    public int deposit(byte id, int count, int maxStack) {
        if (id == Lootable.ITEM_NONE || count <= 0 || maxStack <= 0) {
            return Math.max(0, count);
        }
        int remaining = count;
        for (int i = 0; i < size() && remaining > 0; i++) {
            if (itemIds[i] == id && counts[i] < maxStack) {
                int add = Math.min(remaining, maxStack - counts[i]);
                counts[i] += add;
                remaining -= add;
            }
        }
        for (int i = 0; i < size() && remaining > 0; i++) {
            if (itemIds[i] == Lootable.ITEM_NONE) {
                int add = Math.min(remaining, maxStack);
                setSlot(i, id, add);
                remaining -= add;
            }
        }
        return remaining;
    }

    /** Đếm tổng số vật phẩm cùng mã trong kho. */
    public int countItem(byte id) {
        int total = 0;
        for (int i = 0; i < size(); i++) {
            if (itemIds[i] == id) {
                total += counts[i];
            }
        }
        return total;
    }

    /** Trừ từ các ô đầu tiên sau khi bên gọi đã kiểm tra đủ số lượng. */
    public void consumeItem(byte id, int amount) {
        for (int i = 0; i < size() && amount > 0; i++) {
            if (itemIds[i] == id) {
                int take = Math.min(amount, counts[i]);
                setSlot(i, id, counts[i] - take);
                amount -= take;
            }
        }
    }
}
