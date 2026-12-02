package world;

/** Hợp đồng khai báo mã vật phẩm và số lượng rơi ra khi bị phá hoặc tiêu diệt. */
public interface Lootable {
    /** Bảng mã vật phẩm dùng chung giữa khối, tường, sinh vật và hotbar. */
    byte ITEM_NONE = 0, ITEM_PICKAXE = 1, ITEM_HAMMER = 2, ITEM_SWORD = 3,
            ITEM_GRASS = 4, ITEM_DIRT = 5, ITEM_STONE = 6,
            ITEM_DIRT_WALL = 7, ITEM_STONE_WALL = 8, ITEM_FOOD = 9, ITEM_GEL = 10,
            ITEM_WORKBENCH = 11, ITEM_STONE_BRICK = 12, ITEM_POTION = 13, ITEM_IRON_SWORD = 14;


    /** Trả mã vật phẩm rơi ra (ITEM_NONE nếu không rơi gì). */
    byte lootItemId();

    /** Trả số lượng vật phẩm rơi ra mỗi lần. */
    int lootCount();
}
