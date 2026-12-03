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
            ITEM_GOLD_PICKAXE = 26, ITEM_COPPER_SWORD = 27, ITEM_GOLD_SWORD = 28,
            ITEM_AMETHYST = 29, ITEM_RUBY = 30, ITEM_LENS = 31, ITEM_DEMONITE_ORE = 32,
            ITEM_WOODEN_ARROW = 33, ITEM_BOSS_EYE = 34, ITEM_WOODEN_BOW = 35, ITEM_COPPER_BOW = 36,
            ITEM_IRON_BOW = 37, ITEM_GOLD_BOW = 38, ITEM_DEMON_BOW = 39,
            ITEM_AMETHYST_STAFF = 40, ITEM_RUBY_STAFF = 41, ITEM_LIGHTS_BANE = 42,
            ITEM_COPPER_HELMET = 43, ITEM_COPPER_CHESTPLATE = 44, ITEM_COPPER_LEGGINGS = 45,
            ITEM_IRON_HELMET = 46, ITEM_IRON_CHESTPLATE = 47, ITEM_IRON_LEGGINGS = 48,
            ITEM_GOLD_HELMET = 49, ITEM_GOLD_CHESTPLATE = 50, ITEM_GOLD_LEGGINGS = 51,
            ITEM_SHADOW_HELMET = 52, ITEM_SHADOW_CHESTPLATE = 53, ITEM_SHADOW_LEGGINGS = 54,
            ITEM_HERMES_BOOTS = 55, ITEM_CLOUD_IN_BOTTLE = 56, ITEM_SHINY_RED_BALLOON = 57,
            ITEM_BAND_OF_REGEN = 58, ITEM_GRAPPLING_HOOK = 59;


    /** Trả mã vật phẩm rơi ra (ITEM_NONE nếu không rơi gì). */
    byte lootItemId();

    /** Trả số lượng vật phẩm rơi ra mỗi lần. */
    int lootCount();
}
