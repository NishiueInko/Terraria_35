package world.item.Armor;

/** Chỉ số cố định của mỗi khe giáp. */
public enum ArmorSlot {
    /** Khe mũ giáp. */
    HELMET(0),
    /** Khe áo giáp. */
    CHESTPLATE(1),
    /** Khe giáp chân. */
    LEGGINGS(2);

    private final int index;

    ArmorSlot(int index) { this.index = index; }

    /** Trả chỉ số khe trong túi đồ. */
    public int index() { return index; }
}
