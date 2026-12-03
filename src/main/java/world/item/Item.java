package world.item;

import client.AssetManager;
import java.awt.image.BufferedImage;
import world.Lootable;
import world.World;
import world.block.*;
import world.entity.Projectile;
import world.item.Accessory.AccessoryItem;
import world.item.Accessory.GrapplingHookItem;
import world.item.Armor.ArmorItem;
import world.item.Armor.ArmorSlot;
import world.item.Axe.AxeItem;
import world.item.Bow.BowItem;
import world.item.Consumable.BossSummonItem;
import world.item.Consumable.FoodItem;
import world.item.Consumable.PotionItem;
import world.item.Hammer.HammerItem;
import world.item.NormalItem.GelItem;
import world.item.NormalItem.MaterialItem;
import world.item.Pickaxe.PickaxeItem;
import world.item.Staff.StaffItem;
import world.item.Sword.SwordItem;
import world.wall.DirtWall;
import world.wall.HardenedSandWall;
import world.wall.IceWall;
import world.wall.SandstoneWall;
import world.wall.SnowWall;
import world.wall.StoneWall;

/** Đại diện Flyweight gốc cho vật phẩm, công cụ, vũ khí và vật liệu đặt lưới. */
public abstract class Item implements Usable {
    /** Bảng tra tĩnh theo chỉ số vật phẩm. */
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
        new SwordItem(Lootable.ITEM_IRON_SWORD, 12, 28, 6.5f),
        new AxeItem(),
        new BlockItem(Lootable.ITEM_WOOD, WoodBlock.ID),
        new BlockItem(Lootable.ITEM_COPPER_ORE, OreBlock.COPPER_ID),
        new BlockItem(Lootable.ITEM_IRON_ORE, OreBlock.IRON_ID),
        new BlockItem(Lootable.ITEM_GOLD_ORE, OreBlock.GOLD_ID),
        new BlockItem(Lootable.ITEM_TORCH, TorchBlock.ID),
        new BlockItem(Lootable.ITEM_PLATFORM, PlatformBlock.ID),
        new BlockItem(Lootable.ITEM_DOOR, DoorClosedBlock.ID),
        new BlockItem(Lootable.ITEM_CHEST, ChestBlock.ID),
        new PickaxeItem(Lootable.ITEM_COPPER_PICKAXE, 9, 20),
        new PickaxeItem(Lootable.ITEM_IRON_PICKAXE, 8, 30),
        new PickaxeItem(Lootable.ITEM_GOLD_PICKAXE, 7, 40),
        new SwordItem(Lootable.ITEM_COPPER_SWORD, 13, 20, 6.0f),
        new SwordItem(Lootable.ITEM_GOLD_SWORD, 11, 38, 7.0f),
        new MaterialItem(Lootable.ITEM_AMETHYST),
        new MaterialItem(Lootable.ITEM_RUBY),
        new MaterialItem(Lootable.ITEM_LENS),
        new BlockItem(Lootable.ITEM_DEMONITE_ORE, OreBlock.DEMONITE_ID),
        new MaterialItem(Lootable.ITEM_WOODEN_ARROW),
        new BossSummonItem(),
        new BowItem(Lootable.ITEM_WOODEN_BOW, 22, 10, 3f, 11f),
        new BowItem(Lootable.ITEM_COPPER_BOW, 20, 14, 3.5f, 12f),
        new BowItem(Lootable.ITEM_IRON_BOW, 18, 19, 4f, 13f),
        new BowItem(Lootable.ITEM_GOLD_BOW, 16, 25, 4.5f, 14f),
        new BowItem(Lootable.ITEM_DEMON_BOW, 14, 34, 5f, 15.5f),
        new StaffItem(Lootable.ITEM_AMETHYST_STAFF, 18, 18, 3.5f, 10.5f, 5, Projectile.TYPE_AMETHYST_BOLT, 1),
        new StaffItem(Lootable.ITEM_RUBY_STAFF, 15, 28, 4.5f, 12.5f, 7, Projectile.TYPE_RUBY_BOLT, 2),
        new SwordItem(Lootable.ITEM_LIGHTS_BANE, 10, 48, 7.5f),
        new ArmorItem(Lootable.ITEM_COPPER_HELMET, ArmorSlot.HELMET, 1),
        new ArmorItem(Lootable.ITEM_COPPER_CHESTPLATE, ArmorSlot.CHESTPLATE, 2),
        new ArmorItem(Lootable.ITEM_COPPER_LEGGINGS, ArmorSlot.LEGGINGS, 1),
        new ArmorItem(Lootable.ITEM_IRON_HELMET, ArmorSlot.HELMET, 2),
        new ArmorItem(Lootable.ITEM_IRON_CHESTPLATE, ArmorSlot.CHESTPLATE, 3),
        new ArmorItem(Lootable.ITEM_IRON_LEGGINGS, ArmorSlot.LEGGINGS, 2),
        new ArmorItem(Lootable.ITEM_GOLD_HELMET, ArmorSlot.HELMET, 4),
        new ArmorItem(Lootable.ITEM_GOLD_CHESTPLATE, ArmorSlot.CHESTPLATE, 5),
        new ArmorItem(Lootable.ITEM_GOLD_LEGGINGS, ArmorSlot.LEGGINGS, 4),
        new ArmorItem(Lootable.ITEM_SHADOW_HELMET, ArmorSlot.HELMET, 6),
        new ArmorItem(Lootable.ITEM_SHADOW_CHESTPLATE, ArmorSlot.CHESTPLATE, 7),
        new ArmorItem(Lootable.ITEM_SHADOW_LEGGINGS, ArmorSlot.LEGGINGS, 6),
        new AccessoryItem(Lootable.ITEM_HERMES_BOOTS),
        new AccessoryItem(Lootable.ITEM_CLOUD_IN_BOTTLE),
        new AccessoryItem(Lootable.ITEM_SHINY_RED_BALLOON),
        new AccessoryItem(Lootable.ITEM_BAND_OF_REGEN),
        new GrapplingHookItem(),
        new BlockItem(Lootable.ITEM_SNOW, SnowBlock.ID),
        new BlockItem(Lootable.ITEM_ICE, IceBlock.ID),
        new BlockItem(Lootable.ITEM_SAND, SandBlock.ID),
        new BlockItem(Lootable.ITEM_HARDENED_SAND, HardenedSandBlock.ID),
        new BlockItem(Lootable.ITEM_SANDSTONE, SandstoneBlock.ID),
        new BlockItem(Lootable.ITEM_CACTUS, CactusBlock.ID),
        new WallItem(Lootable.ITEM_SNOW_WALL, SnowWall.ID),
        new WallItem(Lootable.ITEM_ICE_WALL, IceWall.ID),
        new WallItem(Lootable.ITEM_HARDENED_SAND_WALL, HardenedSandWall.ID),
        new WallItem(Lootable.ITEM_SANDSTONE_WALL, SandstoneWall.ID),
        new BossSummonItem(Lootable.ITEM_DEER_THING, World.BOSS_DEERCLOPS),
        new BossSummonItem(Lootable.ITEM_DESERT_MEDALLION, World.BOSS_DESERT_SCOURGE),
        new AccessoryItem(Lootable.ITEM_FLURRY_BOOTS),
        new AccessoryItem(Lootable.ITEM_BLIZZARD_IN_BOTTLE),
        new MaterialItem(Lootable.ITEM_FORBIDDEN_FRAGMENT)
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

    /** Trả số lượng tối đa có thể xếp chồng trong một ô. */
    public final int maxStack() { return maxStack; }

    /** Trả số tick hồi chiêu mỗi lần sử dụng. */
    public final int useTicks() { return useTicks; }

    /** Cho biết vật phẩm có nhắm vào ô lưới để hiển thị khung chọn vàng hay không. */
    public boolean targetsTile() { return false; }

    /** Cho biết vật phẩm có tự lặp hành động khi giữ chuột trái hay chỉ kích hoạt mỗi cú nhấn. */
    public boolean autoRepeats() { return true; }

    /** Trả biểu tượng 24x24 tạo sẵn của vật phẩm. */
    public final BufferedImage icon(AssetManager assets) { return assets.itemIcon(id); }
}
