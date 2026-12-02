package world.item;

import client.AssetManager;
import java.awt.image.BufferedImage;
import world.Lootable;
import world.block.*;
import world.item.Consumable.FoodItem;
import world.item.Consumable.PotionItem;
import world.item.Hammer.HammerItem;
import world.item.NormalItem.GelItem;
import world.item.Pickaxe.PickaxeItem;
import world.item.Sword.IronSwordItem;
import world.item.Sword.SwordItem;
import world.wall.DirtWall;
import world.wall.StoneWall;

/** Đại diện Flyweight gốc cho vật phẩm, công cụ, vũ khí và vật liệu đặt lưới. */
public abstract class Item implements Usable {
    /** Bảng tra tĩnh khớp chính xác chỉ số Lootable.ITEM_NONE..ITEM_FOOD. */
    private static final Item[] REGISTRY = {
        null,
        new PickaxeItem(),
        new HammerItem(),
        new SwordItem(),
        new BlockItem(Lootable.ITEM_GRASS, GrassBlock.ID),
        new BlockItem(Lootable.ITEM_DIRT, DirtBlock.ID),
        new BlockItem(Lootable.ITEM_STONE, StoneBlock.ID),
        new WallItem(Lootable.ITEM_DIRT_WALL, DirtWall.ID),
        new WallItem(Lootable.ITEM_STONE_WALL, StoneWall.ID),
        new FoodItem(),
        new GelItem(),
        new BlockItem(Lootable.ITEM_WORKBENCH, WorkbenchBlock.ID),
        new BlockItem(Lootable.ITEM_STONE_BRICK, StoneBrickBlock.ID),
        new PotionItem(),
        new IronSwordItem()
    };

    private final byte id;
    private final int maxStack, useTicks;

    /** Ghi nhận mã vật phẩm, trần xếp chồng và nhịp hồi chiêu tính theo tick. */
    protected Item(byte id, int maxStack, int useTicks) {
        this.id = id;
        this.maxStack = maxStack;
        this.useTicks = useTicks;
    }

    /** Tra đối tượng vật phẩm dùng chung theo mã byte O(1). */
    public static Item getById(byte id) {
        return id >= 0 && id < REGISTRY.length ? REGISTRY[id] : null;
    }

    /** Trả mã byte duy nhất của vật phẩm. */
    public final byte id() { return id; }

    /** Trả số lượng tối đa có thể xếp chồng trong một ô hotbar. */
    public final int maxStack() { return maxStack; }

    /** Trả số tick hồi chiêu mỗi lần sử dụng. */
    public final int useTicks() { return useTicks; }

    /** Cho biết vật phẩm có nhắm vào ô lưới để hiển thị khung chọn vàng hay không. */
    public boolean targetsTile() { return false; }

    /** Trả biểu tượng 24x24 tạo sẵn của vật phẩm. */
    public final BufferedImage icon(AssetManager assets) { return assets.itemIcon(id); }
}
