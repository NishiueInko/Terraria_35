package world;

import client.InputHandler;
import java.awt.Canvas;
import java.awt.event.KeyEvent;
import world.entity.Player;
import world.item.Armor.ArmorSlot;
import world.item.Item;

/** Kiểm thử túi đồ, giáp, con trỏ và Mana. */
public final class InventoryAndArmorTest {
    public static void main(String[] args) {
        World world = new World();
        Player player = new Player(world);
        checkBagAndChest(world, player);
        checkArmor(world, player);
        checkManaAndAim(world, player);
        checkCursorReturn(world, player);
        System.out.println("InventoryAndArmorTest PASS");
    }

    private static void checkBagAndChest(World world, Player player) {
        Inventory inv = player.inventory();
        ItemContainer bag = inv.bag();
        for (int i = 0; i < 12; i++) {
            assert player.pickupItem(Lootable.ITEM_DIRT, Player.MAX_STACK, Player.MAX_STACK) == 0;
        }
        assert bag.itemId(9) == Lootable.ITEM_DIRT && bag.count(9) == Player.MAX_STACK;
        assert player.countItem(Lootable.ITEM_DIRT) == 12 * Player.MAX_STACK;
        player.consumeItem(Lootable.ITEM_DIRT, 6 * Player.MAX_STACK);
        assert bag.itemId(9) == Lootable.ITEM_NONE;
        inv.rightClickContainer(bag, 10);
        assert inv.cursorCount() == 1 && bag.count(10) == Player.MAX_STACK - 1;
        inv.rightClickContainer(bag, 10);
        assert inv.cursorCount() == 2 && bag.count(10) == Player.MAX_STACK - 2;
        inv.leftClickContainer(bag, 11);
        assert inv.cursorCount() == 2 && bag.count(11) == Player.MAX_STACK;
        inv.leftClickContainer(bag, 10);
        assert !inv.hasCursorItem() && bag.count(10) == Player.MAX_STACK;

        ChestStorage chest = world.chestAt(0);
        chest.activate(1, 1);
        chest.setSlot(0, Lootable.ITEM_WOOD, 5);
        inv.leftClickContainer(bag, 10);
        inv.leftClickContainer(chest.container(), 0);
        assert chest.itemId(0) == Lootable.ITEM_DIRT && chest.count(0) == Player.MAX_STACK;
        assert inv.cursorItemId() == Lootable.ITEM_WOOD && inv.cursorCount() == 5;
        inv.leftClickContainer(bag, 10);
        assert !inv.hasCursorItem() && bag.itemId(10) == Lootable.ITEM_WOOD;
        assert world.transferPlayerToChest(player, 10, 0);
        assert bag.itemId(10) == Lootable.ITEM_NONE && chest.itemId(1) == Lootable.ITEM_WOOD;
        assert world.transferChestToPlayer(player, 0, 1);
        assert player.countItem(Lootable.ITEM_WOOD) == 5 && chest.itemId(1) == Lootable.ITEM_NONE;
    }

    private static void checkArmor(World world, Player player) {
        Inventory inv = player.inventory();
        int head = ArmorSlot.HELMET.index();
        int chest = ArmorSlot.CHESTPLATE.index();
        int legs = ArmorSlot.LEGGINGS.index();
        inv.bag().setSlot(20, Lootable.ITEM_STONE, 5);
        inv.leftClickContainer(inv.bag(), 20);
        assert !inv.leftClickArmor(head);
        assert inv.cursorCount() == 5 && inv.armorItemId(head) == Lootable.ITEM_NONE;
        inv.leftClickContainer(inv.bag(), 20);

        inv.bag().setSlot(21, Lootable.ITEM_GOLD_HELMET, 1);
        inv.leftClickContainer(inv.bag(), 21);
        assert !inv.leftClickArmor(legs) && inv.cursorItemId() == Lootable.ITEM_GOLD_HELMET;
        assert inv.leftClickArmor(head) && !inv.hasCursorItem();
        inv.setArmorSlot(head, Lootable.ITEM_GOLD_LEGGINGS);
        assert inv.armorItemId(head) == Lootable.ITEM_GOLD_HELMET;
        player.setHotbarSlot(0, Lootable.ITEM_SHADOW_HELMET, 1);
        assert Item.getById(Lootable.ITEM_SHADOW_HELMET).use(world, player, 0, 0, false);
        assert inv.armorItemId(head) == Lootable.ITEM_SHADOW_HELMET;
        assert player.hotbarItemId(0) == Lootable.ITEM_GOLD_HELMET;
        assert inv.shiftClickArmor(head) && inv.armorItemId(head) == Lootable.ITEM_NONE;
        assert player.countItem(Lootable.ITEM_SHADOW_HELMET) == 1;

        inv.setArmorSlot(head, Lootable.ITEM_SHADOW_HELMET);
        inv.setArmorSlot(chest, Lootable.ITEM_SHADOW_CHESTPLATE);
        inv.setArmorSlot(legs, Lootable.ITEM_SHADOW_LEGGINGS);
        assert player.defense() == 19;
        int hpBefore = player.hp();
        assert player.takeDamage(10, 0f, 0f);
        assert player.hp() == hpBefore - 1 : "Phòng thủ vẫn phải nhận tối thiểu 1 sát thương";
    }

    private static void checkManaAndAim(World world, Player player) {
        InputHandler input = new InputHandler();
        assert player.aimX() > player.centerX() && player.aimY() == player.centerY();
        player.setFacingRight(false);
        assert player.aimX() < player.centerX();
        player.setAim(10f, 20f);
        assert player.aimX() == 10f && player.aimY() == 20f;
        assert player.mana() == Player.MAX_MANA && player.maxMana() == Player.MAX_MANA;
        assert player.consumeMana(30) && player.mana() == 70;
        assert !player.consumeMana(80) && player.mana() == 70;
        assert !player.consumeMana(-1) && player.mana() == 70;
        for (int i = 0; i < 93; i++) {
            player.update(world, input);
        }
        assert player.mana() == 70;
        player.update(world, input);
        assert player.mana() == 71;

        assert player.consumeMana(1);
        input.keyPressed(new KeyEvent(new Canvas(), KeyEvent.KEY_PRESSED, 0, 0, KeyEvent.VK_D, 'd'));
        for (int i = 0; i < 97; i++) {
            player.update(world, input);
        }
        assert player.mana() == 70;
        player.update(world, input);
        assert player.mana() == 71;
        player.respawn(world);
        assert player.mana() == Player.MAX_MANA;
    }

    private static void checkCursorReturn(World world, Player player) {
        Inventory inv = player.inventory();
        inv.bag().clear();
        world.spawnDrop(player.centerX(), player.centerY(), Lootable.ITEM_COPPER_HELMET, 2);
        for (int i = 0; i < 24; i++) {
            world.updateWorld(player);
        }
        assert inv.bag().count(0) == 1 && inv.bag().count(1) == 1;
        assert inv.bag().itemId(0) == Lootable.ITEM_COPPER_HELMET && inv.bag().itemId(1) == Lootable.ITEM_COPPER_HELMET;

        inv.bag().setSlot(20, Lootable.ITEM_WOOD, 5);
        inv.rightClickContainer(inv.bag(), 20);
        player.respawn(world);
        assert !inv.hasCursorItem() && inv.bag().count(20) == 5;

        inv.rightClickContainer(inv.bag(), 20);
        for (int i = 0; i < Inventory.BAG_SIZE; i++) {
            inv.bag().setSlot(i, Lootable.ITEM_STONE, Player.MAX_STACK);
        }
        inv.returnCursor(world, player);
        assert !inv.hasCursorItem() && world.dropAt(0).itemId() == Lootable.ITEM_WOOD;
        for (int i = 1; i < world.dropCapacity(); i++) {
            world.dropAt(i).spawn(player.centerX(), player.centerY(), Lootable.ITEM_STONE, Player.MAX_STACK);
        }
        inv.bag().setSlot(20, Lootable.ITEM_GEL, 5);
        inv.rightClickContainer(inv.bag(), 20);
        inv.bag().setSlot(20, Lootable.ITEM_STONE, Player.MAX_STACK);
        inv.returnCursor(world, player);
        assert inv.cursorItemId() == Lootable.ITEM_GEL && inv.cursorCount() == 1;
        assert world.dropAt(0).itemId() == Lootable.ITEM_WOOD : "Không ghi đè đồ rơi khi trả con trỏ";
        world.dropAt(0).deactivate();
        inv.dropCursor(world, player);
        assert !inv.hasCursorItem() && world.dropAt(0).itemId() == Lootable.ITEM_GEL;
    }
}
