package world.crafting;

import world.Lootable;
import world.World;
import world.block.WorkbenchBlock;
import world.entity.Player;
import world.item.Item;

/** Lớp trừu tượng Flyweight đóng gói công thức chế tạo và bảng đăng ký tĩnh REGISTRY. */
public abstract class Recipe implements Craftable {
    /** Danh sách toàn bộ công thức trong game — thêm công thức mới chỉ cần thêm 1 dòng tại đây. */
    private static final Recipe[] REGISTRY = {
            new HandRecipe(Lootable.ITEM_DIRT_WALL, 4, Lootable.ITEM_DIRT, 1),
            new HandRecipe(Lootable.ITEM_STONE_WALL, 4, Lootable.ITEM_STONE, 1),
            new HandRecipe(Lootable.ITEM_WORKBENCH, 1, Lootable.ITEM_DIRT, 4, Lootable.ITEM_STONE, 4),
            new StationRecipe(WorkbenchBlock.ID, Lootable.ITEM_STONE_BRICK, 2, Lootable.ITEM_STONE, 2),
            new StationRecipe(WorkbenchBlock.ID, Lootable.ITEM_POTION, 1, Lootable.ITEM_GEL, 2, Lootable.ITEM_FOOD, 1),
            new StationRecipe(WorkbenchBlock.ID, Lootable.ITEM_IRON_SWORD, 1, Lootable.ITEM_STONE, 10, Lootable.ITEM_GEL, 3)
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