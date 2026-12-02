package world.item.Armor;

import world.World;
import world.entity.Player;
import world.item.Item;

/** Mẫu giáp dùng chung với khe mặc và điểm phòng thủ cố định. */
public final class ArmorItem extends Item {
    private final ArmorSlot slot;
    private final int defense;

    /** Khởi tạo giáp xếp một món mỗi ô, với hồi chiêu 10 tick. */
    public ArmorItem(byte id, ArmorSlot slot, int defense) {
        super(id, 1, 10);
        this.slot = slot;
        this.defense = defense;
    }

    /** Trả khe phù hợp với món giáp này. */
    public ArmorSlot slot() { return slot; }

    /** Trả số điểm phòng thủ cộng khi mặc. */
    public int defense() { return defense; }

    /** Giáp chỉ mặc nhanh trên mỗi cú nhấn đơn, tránh đổi qua lại liên tục khi giữ chuột. */
    @Override
    public boolean autoRepeats() { return false; }

    /** Mặc nhanh món giáp đang được chọn trên Hotbar. */
    @Override
    public boolean use(World world, Player player, int tx, int ty, boolean inReach) {
        return player.selectedItemId() == id() && player.inventory().shiftClickBag(player.selectedSlot());
    }
}
