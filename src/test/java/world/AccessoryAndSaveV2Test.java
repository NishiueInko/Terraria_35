package world;

import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import world.block.WorkbenchBlock;
import world.crafting.Recipe;
import world.entity.Player;
import world.item.Accessory.AccessoryItem;
import world.item.Item;

public final class AccessoryAndSaveV2Test {
    public static void main(String[] args) throws Exception {
        World world = new World();
        Player player = new Player(world);
        Inventory inv = player.inventory();

        // 5 new items registered with maxStack == 1
        assert Item.getById(Lootable.ITEM_HERMES_BOOTS) instanceof AccessoryItem;
        assert Item.getById(Lootable.ITEM_CLOUD_IN_BOTTLE) instanceof AccessoryItem;
        assert Item.getById(Lootable.ITEM_SHINY_RED_BALLOON) instanceof AccessoryItem;
        assert Item.getById(Lootable.ITEM_BAND_OF_REGEN) instanceof AccessoryItem;
        assert Item.getById(Lootable.ITEM_GRAPPLING_HOOK).maxStack() == 1;
        assert Recipe.count() == 42;

        // Shift-click equips accessories into first free slot and blocks duplicates
        player.setBagSlot(4, Lootable.ITEM_HERMES_BOOTS, 1);
        player.setBagSlot(5, Lootable.ITEM_HERMES_BOOTS, 1);
        player.setBagSlot(6, Lootable.ITEM_CLOUD_IN_BOTTLE, 1);
        assert inv.shiftClickBag(4);
        assert inv.accessoryItemId(0) == Lootable.ITEM_HERMES_BOOTS && inv.hasAccessory(Lootable.ITEM_HERMES_BOOTS);
        assert !inv.shiftClickBag(5) : "Không cho đeo trùng phụ kiện cùng mã";
        assert inv.shiftClickBag(6) && inv.accessoryItemId(1) == Lootable.ITEM_CLOUD_IN_BOTTLE;

        // Hotbar use() equips AccessoryItem; shiftClickAccessory unequips back to bag
        player.setBagSlot(7, Lootable.ITEM_BAND_OF_REGEN, 1);
        player.selectSlot(7);
        assert Item.getById(Lootable.ITEM_BAND_OF_REGEN).use(world, player, 0, 0, false);
        assert inv.accessoryItemId(2) == Lootable.ITEM_BAND_OF_REGEN;
        assert inv.shiftClickAccessory(1) && inv.accessoryItemId(1) == Lootable.ITEM_NONE;

        // Craft Grappling Hook at Workbench (recipe 37..41 appended at tail)
        int cx = World.WIDTH / 2, sy = world.surfaceY(cx);
        world.rawTiles()[(sy - 1) * World.WIDTH + cx + 1] = WorkbenchBlock.ID;
        player.pickupItem(Lootable.ITEM_IRON_ORE, 6, Player.MAX_STACK);
        player.pickupItem(Lootable.ITEM_WOOD, 4, Player.MAX_STACK);
        assert Recipe.get(37).resultId() == Lootable.ITEM_GRAPPLING_HOOK;
        assert Recipe.get(37).craft(world, player) && player.countItem(Lootable.ITEM_GRAPPLING_HOOK) == 1;

        // SaveManager v2 round-trip preserves accessories
        Path dir = Files.createTempDirectory("terraria35-v2-");
        assert SaveManager.save(dir, world, player);
        World w2 = new World();
        Player p2 = new Player(w2);
        assert SaveManager.load(dir, w2, p2);
        assert p2.inventory().accessoryItemId(0) == Lootable.ITEM_HERMES_BOOTS;
        assert p2.inventory().accessoryItemId(1) == Lootable.ITEM_NONE;
        assert p2.inventory().accessoryItemId(2) == Lootable.ITEM_BAND_OF_REGEN;

        // Review Focus #1: legacy VERSION=1 player.dat loads cleanly with empty accessories
        Path v1Dir = Files.createTempDirectory("terraria35-v1-");
        SaveManager.save(v1Dir, world, player);
        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(
                new GZIPOutputStream(Files.newOutputStream(v1Dir.resolve("player.dat")))))) {
            out.writeInt(0x54333553);
            out.writeInt(1);
            out.writeFloat(player.x());
            out.writeFloat(player.y());
            out.writeInt(80);
            out.writeInt(90);
            out.writeInt(2);
            out.writeInt(Inventory.BAG_SIZE);
            for (int i = 0; i < Inventory.BAG_SIZE; i++) {
                out.writeByte(i == 0 ? Lootable.ITEM_PICKAXE : Lootable.ITEM_NONE);
                out.writeInt(i == 0 ? 1 : 0);
            }
            out.writeInt(Inventory.ARMOR_SIZE);
            for (int i = 0; i < Inventory.ARMOR_SIZE; i++) {
                out.writeByte(i == 0 ? Lootable.ITEM_COPPER_HELMET : Lootable.ITEM_NONE);
            }
        }
        Player pV1 = new Player(w2);
        pV1.inventory().setAccessorySlot(0, Lootable.ITEM_HERMES_BOOTS);
        assert SaveManager.load(v1Dir, w2, pV1);
        assert pV1.hp() == 80 && pV1.inventory().accessoryItemId(0) == Lootable.ITEM_NONE;

        assert pV1.bagItemId(0) == Lootable.ITEM_PICKAXE && pV1.bagCount(0) == 1;
        assert pV1.inventory().armorItemId(0) == Lootable.ITEM_COPPER_HELMET;

        Path playerFile = dir.resolve("player.dat");
        byte[] payload;
        try (GZIPInputStream in = new GZIPInputStream(Files.newInputStream(playerFile))) {
            payload = in.readAllBytes();
        }
        payload[payload.length - 2] = Lootable.ITEM_SWORD;
        payload[payload.length - 1] = Lootable.ITEM_HERMES_BOOTS;
        try (GZIPOutputStream out = new GZIPOutputStream(Files.newOutputStream(playerFile))) {
            out.write(payload);
        }
        assert SaveManager.load(dir, w2, p2);
        assert p2.inventory().accessoryItemId(0) == Lootable.ITEM_HERMES_BOOTS;
        assert p2.inventory().accessoryItemId(1) == Lootable.ITEM_NONE;
        assert p2.inventory().accessoryItemId(2) == Lootable.ITEM_NONE;

        // Invalid accessory ID sanitized on setAccessorySlot / load
        pV1.inventory().setAccessorySlot(0, Lootable.ITEM_SWORD);
        assert pV1.inventory().accessoryItemId(0) == Lootable.ITEM_NONE;

        // resetNewPlayer clears accessories
        p2.resetNewPlayer(w2);
        assert p2.inventory().accessoryItemId(0) == Lootable.ITEM_NONE
            && p2.inventory().accessoryItemId(2) == Lootable.ITEM_NONE;
    }
}
