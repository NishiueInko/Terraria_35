package world;

import world.entity.Player;
import world.item.Accessory.AccessoryItem;
import world.item.Armor.ArmorItem;
import world.item.Item;

/** Túi đồ, các khe trang bị và stack đang được cầm trên con trỏ. */
public final class Inventory {
    /** Số ô hàng Hotbar và tổng số ô túi, tính cả Hotbar. */
    public static final int HOTBAR_SIZE = 9, BAG_SIZE = 36;
    /** Số khe giáp dành cho đầu, thân và chân. */
    public static final int ARMOR_SIZE = 3, ACCESSORY_SIZE = 3;

    private final ItemContainer bag = new ItemContainer(BAG_SIZE);
    private final byte[] armorIds = new byte[ARMOR_SIZE];
    private final byte[] accessoryIds = new byte[ACCESSORY_SIZE];
    private byte cursorId;
    private int cursorCount;

    /** Trả kho chứa chung của Hotbar và túi phụ. */
    public ItemContainer bag() { return bag; }

    /** Trả mã giáp tại khe hoặc {@code ITEM_NONE} nếu khe trống. */
    public byte armorItemId(int slot) { return armorIds[slot]; }

    /** Trả mã vật phẩm đang cầm hoặc {@code ITEM_NONE} nếu con trỏ trống. */
    public byte cursorItemId() { return cursorId; }

    /** Trả số lượng của stack đang cầm. */
    public int cursorCount() { return cursorCount; }

    /** Kiểm tra con trỏ đang cầm vật phẩm. */
    public boolean hasCursorItem() { return cursorCount > 0; }

    /** Xóa sạch vật phẩm đang cầm trên con trỏ. */
    public void clearCursor() {
        cursorId = Lootable.ITEM_NONE;
        cursorCount = 0;
    }

    /** Chỉ gán giáp khớp khe hoặc xóa khe. */
    public void setArmorSlot(int slot, byte id) {
        if (slot >= 0 && slot < ARMOR_SIZE && (id == Lootable.ITEM_NONE || matchesArmorSlot(slot, id))) {
            armorIds[slot] = id;
        }
    }

    public byte accessoryItemId(int slot) { return accessoryIds[slot]; }

    public boolean hasAccessory(byte id) {
        return id != Lootable.ITEM_NONE && hasAccessoryInOtherSlot(id, -1);
    }

    private boolean hasAccessoryInOtherSlot(byte id, int slot) {
        for (int i = 0; i < ACCESSORY_SIZE; i++) {
            if (i != slot && accessoryIds[i] == id) return true;
        }
        return false;
    }

    public void setAccessorySlot(int slot, byte id) {
        if (slot >= 0 && slot < ACCESSORY_SIZE && (id == Lootable.ITEM_NONE
            || (Item.getById(id) instanceof AccessoryItem && !hasAccessoryInOtherSlot(id, slot)))) {
            accessoryIds[slot] = id;
        }
    }

    public boolean leftClickAccessory(int slot) {
        if (slot < 0 || slot >= ACCESSORY_SIZE) return false;
        byte current = accessoryIds[slot];
        if (hasCursorItem()) {
            if (cursorCount != 1 || !(Item.getById(cursorId) instanceof AccessoryItem)
                || hasAccessoryInOtherSlot(cursorId, slot)) return false;
        } else if (current == Lootable.ITEM_NONE) {
            return false;
        }
        accessoryIds[slot] = cursorId;
        setCursor(current, current == Lootable.ITEM_NONE ? 0 : 1);
        return true;
    }

    public boolean shiftClickAccessory(int slot) {
        if (slot < 0 || slot >= ACCESSORY_SIZE) return false;
        byte id = accessoryIds[slot];
        if (id == Lootable.ITEM_NONE || bag.deposit(id, 1, 1) != 0) return false;
        accessoryIds[slot] = Lootable.ITEM_NONE;
        return true;
    }

    /** Cộng điểm phòng thủ của các món giáp đang mặc. */
    public int defense() {
        int defense = 0;
        for (byte id : armorIds) {
            if (Item.getById(id) instanceof ArmorItem armor) {
                defense += armor.defense();
            }
        }
        return defense;
    }

    /** Nhấc, thả, gộp hoặc đổi stack giữa con trỏ và một ô túi hoặc rương. */
    public boolean leftClickContainer(ItemContainer container, int slot) {
        if (slot < 0 || slot >= container.size()) {
            return false;
        }
        byte id = container.itemId(slot);
        int count = container.count(slot);
        if (id == cursorId) {
            int add = Math.min(cursorCount, maxStack(id) - count);
            if (add <= 0) {
                return false;
            }
            container.setSlot(slot, id, count + add);
            setCursor(id, cursorCount - add);
        } else {
            container.setSlot(slot, cursorId, cursorCount);
            setCursor(id, count);
        }
        return true;
    }

    /** Nhấc một đơn vị khi con trỏ còn chỗ chứa cùng loại. */
    public boolean rightClickContainer(ItemContainer container, int slot) {
        if (slot < 0 || slot >= container.size()) {
            return false;
        }
        byte id = container.itemId(slot);
        if (id == Lootable.ITEM_NONE || (hasCursorItem() && cursorId != id) || cursorCount >= maxStack(id)) {
            return false;
        }
        container.setSlot(slot, id, container.count(slot) - 1);
        setCursor(id, cursorCount + 1);
        return true;
    }

    /** Nhấc giáp hoặc đổi với món giáp đúng loại đang cầm. */
    public boolean leftClickArmor(int slot) {
        if (slot < 0 || slot >= ARMOR_SIZE) {
            return false;
        }
        byte current = armorIds[slot];
        if (hasCursorItem() ? cursorCount != 1 || !matchesArmorSlot(slot, cursorId) : current == Lootable.ITEM_NONE) {
            return false;
        }
        armorIds[slot] = cursorId;
        setCursor(current, current == Lootable.ITEM_NONE ? 0 : 1);
        return true;
    }

    /** Mặc nhanh giáp hoặc phụ kiện, đưa món đang mặc về ô nguồn. */
    public boolean shiftClickBag(int slot) {
        if (slot < 0 || slot >= BAG_SIZE || bag.count(slot) != 1) {
            return false;
        }
        byte id = bag.itemId(slot);
        Item item = Item.getById(id);
        if (item instanceof ArmorItem armor) {
            int armorSlot = armor.slot().index();
            bag.setSlot(slot, armorIds[armorSlot], 1);
            armorIds[armorSlot] = id;
            return true;
        }
        if (!(item instanceof AccessoryItem) || hasAccessory(id)) return false;
        int target = 0;
        for (int i = 0; i < ACCESSORY_SIZE; i++) {
            if (accessoryIds[i] == Lootable.ITEM_NONE) {
                target = i;
                break;
            }
        }
        bag.setSlot(slot, accessoryIds[target], 1);
        accessoryIds[target] = id;
        return true;
    }

    /** Tháo nhanh giáp nếu túi còn chỗ. */
    public boolean shiftClickArmor(int slot) {
        if (slot < 0 || slot >= ARMOR_SIZE) {
            return false;
        }
        byte id = armorIds[slot];
        if (id == Lootable.ITEM_NONE || bag.deposit(id, 1, 1) != 0) {
            return false;
        }
        armorIds[slot] = Lootable.ITEM_NONE;
        return true;
    }

    /** Ném toàn bộ stack đang cầm ra trước mặt và xóa sạch con trỏ. */
    public void dropCursor(World world, Player player) {
        if (hasCursorItem()) {
            float x = player.centerX() + (player.facingRight() ? 20f : -20f);
            world.spawnDrop(x, player.centerY(), cursorId, cursorCount);
            setCursor(Lootable.ITEM_NONE, 0);
        }
    }

    /** Cất đồ đang cầm vào túi trước khi thả phần dư xuống đất. */
    public void returnCursor(World world, Player player) {
        if (hasCursorItem()) {
            setCursor(cursorId, player.pickupItem(cursorId, cursorCount, maxStack(cursorId)));
            dropCursor(world, player);
        }
    }

    private void setCursor(byte id, int count) {
        cursorId = count == 0 ? Lootable.ITEM_NONE : id;
        cursorCount = count;
    }

    private static boolean matchesArmorSlot(int slot, byte id) {
        return Item.getById(id) instanceof ArmorItem armor && armor.slot().index() == slot;
    }

    private static int maxStack(byte id) {
        Item item = Item.getById(id);
        return item != null ? item.maxStack() : Player.MAX_STACK;
    }
}
