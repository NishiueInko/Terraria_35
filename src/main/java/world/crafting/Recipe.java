package world.crafting;

import world.Lootable;
import world.World;
import world.block.WorkbenchBlock;
import world.entity.Player;
import world.item.Item;

/** Lớp trừu tượng Flyweight đóng gói công thức chế tạo và bảng đăng ký tĩnh REGISTRY. */
public abstract class Recipe implements Craftable {
    /** Bảng công thức theo thứ tự thiết kế. */
    private static final Recipe[] REGISTRY = {
            new HandRecipe(Lootable.ITEM_DIRT_WALL, 4, Lootable.ITEM_DIRT, 1),
            new HandRecipe(Lootable.ITEM_STONE_WALL, 4, Lootable.ITEM_STONE, 1),
            new HandRecipe(Lootable.ITEM_WORKBENCH, 1, Lootable.ITEM_WOOD, 4),
            new HandRecipe(Lootable.ITEM_TORCH, 3, Lootable.ITEM_WOOD, 1, Lootable.ITEM_GEL, 1),
            new HandRecipe(Lootable.ITEM_PLATFORM, 2, Lootable.ITEM_WOOD, 1),
            new StationRecipe(WorkbenchBlock.ID, Lootable.ITEM_STONE_BRICK, 2, Lootable.ITEM_STONE, 2),
            new StationRecipe(WorkbenchBlock.ID, Lootable.ITEM_POTION, 1, Lootable.ITEM_GEL, 2, Lootable.ITEM_FOOD, 1),
            new StationRecipe(WorkbenchBlock.ID, Lootable.ITEM_DOOR, 1, Lootable.ITEM_WOOD, 4),
            new StationRecipe(WorkbenchBlock.ID, Lootable.ITEM_CHEST, 1, Lootable.ITEM_WOOD, 6, Lootable.ITEM_IRON_ORE, 2),
            new StationRecipe(WorkbenchBlock.ID, Lootable.ITEM_COPPER_PICKAXE, 1, Lootable.ITEM_COPPER_ORE, 6, Lootable.ITEM_WOOD, 3),
            new StationRecipe(WorkbenchBlock.ID, Lootable.ITEM_COPPER_SWORD, 1, Lootable.ITEM_COPPER_ORE, 6, Lootable.ITEM_WOOD, 2),
            new StationRecipe(WorkbenchBlock.ID, Lootable.ITEM_IRON_PICKAXE, 1, Lootable.ITEM_IRON_ORE, 6, Lootable.ITEM_WOOD, 3),
            new StationRecipe(WorkbenchBlock.ID, Lootable.ITEM_IRON_SWORD, 1, Lootable.ITEM_IRON_ORE, 6, Lootable.ITEM_WOOD, 2),
            new StationRecipe(WorkbenchBlock.ID, Lootable.ITEM_GOLD_PICKAXE, 1, Lootable.ITEM_GOLD_ORE, 6, Lootable.ITEM_WOOD, 3),
            new StationRecipe(WorkbenchBlock.ID, Lootable.ITEM_GOLD_SWORD, 1, Lootable.ITEM_GOLD_ORE, 6, Lootable.ITEM_WOOD, 2),
            new HandRecipe(Lootable.ITEM_WOODEN_ARROW, 15, Lootable.ITEM_WOOD, 1, Lootable.ITEM_STONE, 1),
            new StationRecipe(WorkbenchBlock.ID, Lootable.ITEM_WOODEN_BOW, 1, Lootable.ITEM_WOOD, 8),
            new StationRecipe(WorkbenchBlock.ID, Lootable.ITEM_COPPER_BOW, 1, Lootable.ITEM_COPPER_ORE, 6, Lootable.ITEM_WOOD, 2),
            new StationRecipe(WorkbenchBlock.ID, Lootable.ITEM_IRON_BOW, 1, Lootable.ITEM_IRON_ORE, 6, Lootable.ITEM_WOOD, 2),
            new StationRecipe(WorkbenchBlock.ID, Lootable.ITEM_GOLD_BOW, 1, Lootable.ITEM_GOLD_ORE, 6, Lootable.ITEM_WOOD, 2),
            new StationRecipe(WorkbenchBlock.ID, Lootable.ITEM_AMETHYST_STAFF, 1, Lootable.ITEM_COPPER_ORE, 6, Lootable.ITEM_AMETHYST, 4),
            new StationRecipe(WorkbenchBlock.ID, Lootable.ITEM_RUBY_STAFF, 1, Lootable.ITEM_GOLD_ORE, 6, Lootable.ITEM_RUBY, 4),
            new StationRecipe(WorkbenchBlock.ID, Lootable.ITEM_COPPER_HELMET, 1, Lootable.ITEM_COPPER_ORE, 5),
            new StationRecipe(WorkbenchBlock.ID, Lootable.ITEM_COPPER_CHESTPLATE, 1, Lootable.ITEM_COPPER_ORE, 8),
            new StationRecipe(WorkbenchBlock.ID, Lootable.ITEM_COPPER_LEGGINGS, 1, Lootable.ITEM_COPPER_ORE, 6),
            new StationRecipe(WorkbenchBlock.ID, Lootable.ITEM_IRON_HELMET, 1, Lootable.ITEM_IRON_ORE, 5),
            new StationRecipe(WorkbenchBlock.ID, Lootable.ITEM_IRON_CHESTPLATE, 1, Lootable.ITEM_IRON_ORE, 8),
            new StationRecipe(WorkbenchBlock.ID, Lootable.ITEM_IRON_LEGGINGS, 1, Lootable.ITEM_IRON_ORE, 6),
            new StationRecipe(WorkbenchBlock.ID, Lootable.ITEM_GOLD_HELMET, 1, Lootable.ITEM_GOLD_ORE, 5),
            new StationRecipe(WorkbenchBlock.ID, Lootable.ITEM_GOLD_CHESTPLATE, 1, Lootable.ITEM_GOLD_ORE, 8),
            new StationRecipe(WorkbenchBlock.ID, Lootable.ITEM_GOLD_LEGGINGS, 1, Lootable.ITEM_GOLD_ORE, 6),
            new StationRecipe(WorkbenchBlock.ID, Lootable.ITEM_BOSS_EYE, 1, Lootable.ITEM_LENS, 6),
            new StationRecipe(WorkbenchBlock.ID, Lootable.ITEM_DEMON_BOW, 1, Lootable.ITEM_DEMONITE_ORE, 8),
            new StationRecipe(WorkbenchBlock.ID, Lootable.ITEM_LIGHTS_BANE, 1, Lootable.ITEM_DEMONITE_ORE, 10),
            new StationRecipe(WorkbenchBlock.ID, Lootable.ITEM_SHADOW_HELMET, 1, Lootable.ITEM_DEMONITE_ORE, 8),
            new StationRecipe(WorkbenchBlock.ID, Lootable.ITEM_SHADOW_CHESTPLATE, 1, Lootable.ITEM_DEMONITE_ORE, 12),
            new StationRecipe(WorkbenchBlock.ID, Lootable.ITEM_SHADOW_LEGGINGS, 1, Lootable.ITEM_DEMONITE_ORE, 10),
            new StationRecipe(WorkbenchBlock.ID, Lootable.ITEM_GRAPPLING_HOOK, 1, Lootable.ITEM_IRON_ORE, 6, Lootable.ITEM_WOOD, 4),
            new StationRecipe(WorkbenchBlock.ID, Lootable.ITEM_HERMES_BOOTS, 1, Lootable.ITEM_IRON_ORE, 4, Lootable.ITEM_GEL, 6),
            new StationRecipe(WorkbenchBlock.ID, Lootable.ITEM_CLOUD_IN_BOTTLE, 1, Lootable.ITEM_GEL, 6, Lootable.ITEM_AMETHYST, 2),
            new StationRecipe(WorkbenchBlock.ID, Lootable.ITEM_SHINY_RED_BALLOON, 1, Lootable.ITEM_GEL, 8, Lootable.ITEM_RUBY, 2),
            new StationRecipe(WorkbenchBlock.ID, Lootable.ITEM_BAND_OF_REGEN, 1, Lootable.ITEM_GOLD_ORE, 4, Lootable.ITEM_POTION, 2),
            new HandRecipe(Lootable.ITEM_SNOW_WALL, 4, Lootable.ITEM_SNOW, 1),
            new HandRecipe(Lootable.ITEM_SANDSTONE_WALL, 4, Lootable.ITEM_SANDSTONE, 1),
            new StationRecipe(WorkbenchBlock.ID, Lootable.ITEM_DEER_THING, 1, Lootable.ITEM_ICE, 15, Lootable.ITEM_LENS, 2),
            new StationRecipe(WorkbenchBlock.ID, Lootable.ITEM_DESERT_MEDALLION, 1, Lootable.ITEM_SAND, 20, Lootable.ITEM_RUBY, 3),
            new StationRecipe(WorkbenchBlock.ID, Lootable.ITEM_FLURRY_BOOTS, 1, Lootable.ITEM_ICE, 12, Lootable.ITEM_IRON_ORE, 4),
            new StationRecipe(WorkbenchBlock.ID, Lootable.ITEM_BLIZZARD_IN_BOTTLE, 1, Lootable.ITEM_ICE, 12, Lootable.ITEM_AMETHYST, 3)
    };

    private final byte resultId;
    private final int resultCount;
    private final byte[] ingredientIds;
    private final int[] ingredientAmounts;

    protected Recipe(byte resultId, int resultCount, byte[] ingredientIds, int[] ingredientAmounts) {
        this.resultId = resultId;
        this.resultCount = resultCount;
        this.ingredientIds = ingredientIds;
        this.ingredientAmounts = ingredientAmounts;
    }

    public static int count() { return REGISTRY.length; }
    public static Recipe get(int index) { return REGISTRY[index]; }

    public final byte resultId() { return resultId; }
    public final int resultCount() { return resultCount; }
    public final int ingredientCount() { return ingredientIds.length; }
    public final byte ingredientId(int index) { return ingredientIds[index]; }
    public final int ingredientAmount(int index) { return ingredientAmounts[index]; }

    /** Mã khối trạm bắt buộc (AirBlock.ID nếu chế bằng tay). */
    public abstract byte requiredStationId();

    /** Điều kiện trạm chế tạo do lớp con quyết định đa hình. */
    protected abstract boolean hasRequiredStation(World world, Player player);

    @Override
    public final boolean canCraft(World world, Player player) {
        if (!hasRequiredStation(world, player)) {
            return false;
        }
        for (int i = 0; i < ingredientIds.length; i++) {
            if (player.countItem(ingredientIds[i]) < ingredientAmounts[i]) {
                return false;
            }
        }
        return true;
    }

    @Override
    public final boolean craft(World world, Player player) {
        if (!canCraft(world, player)) {
            return false;
        }
        for (int i = 0; i < ingredientIds.length; i++) {
            player.consumeItem(ingredientIds[i], ingredientAmounts[i]);
        }
        Item result = Item.getById(resultId);
        int maxStack = result != null ? result.maxStack() : Player.MAX_STACK;
        int leftover = player.pickupItem(resultId, resultCount, maxStack);
        if (leftover > 0) {
            world.spawnDrop(player.centerX(), player.centerY(), resultId, leftover);
        }
        return true;
    }
}
