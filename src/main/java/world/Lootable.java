package world;

/** Hợp đồng khai báo mã vật phẩm và số lượng rơi ra khi bị phá hoặc tiêu diệt. */
public interface Lootable {
    /** Bảng mã vật phẩm dùng chung giữa khối, tường, sinh vật và hotbar. */
    byte ITEM_NONE = 0, ITEM_PICKAXE = 1, ITEM_HAMMER = 2, ITEM_SWORD = 3,
            ITEM_GRASS = 4, ITEM_DIRT = 5, ITEM_STONE = 6,
            ITEM_DIRT_WALL = 7, ITEM_STONE_WALL = 8, ITEM_FOOD = 9, ITEM_GEL = 10,
            ITEM_WORKBENCH = 11, ITEM_STONE_BRICK = 12, ITEM_POTION = 13, ITEM_IRON_SWORD = 14,
            ITEM_AXE = 15, ITEM_WOOD = 16, ITEM_COPPER_ORE = 17, ITEM_IRON_ORE = 18,
            ITEM_GOLD_ORE = 19, ITEM_TORCH = 20, ITEM_PLATFORM = 21, ITEM_DOOR = 22,
            ITEM_CHEST = 23, ITEM_COPPER_PICKAXE = 24, ITEM_IRON_PICKAXE = 25,
            ITEM_GOLD_PICKAXE = 26, ITEM_COPPER_SWORD = 27, ITEM_GOLD_SWORD = 28;


    /** Trả mã vật phẩm rơi ra (ITEM_NONE nếu không rơi gì). */
    byte lootItemId();

    /** Trả số lượng vật phẩm rơi ra mỗi lần. */
    int lootCount();
}
