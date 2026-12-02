package world.item;

import world.Lootable;
import world.World;
import world.block.AirBlock;
import world.block.OreBlock;
import world.block.TreeTrunkBlock;
import world.block.WorkbenchBlock;
import world.crafting.Recipe;
import world.entity.Mob;
import world.entity.Player;

/** Kiểm thử 4 ô trang bị khởi đầu, Rìu chặt cây, chuỗi Cuốc/Kiếm bậc Đồng→Sắt→Vàng và 15 công thức Crafting. */
public final class TierAndCraftingTest {
    public static void main(String[] args) {
        World world = new World();
        Player player = new Player(world);

        // 1. Khởi đầu Player có đủ 4 công cụ/vũ khí; ô 4 trống.
        assert player.hotbarItemId(0) == Lootable.ITEM_PICKAXE;
        assert player.hotbarItemId(1) == Lootable.ITEM_HAMMER;
        assert player.hotbarItemId(2) == Lootable.ITEM_SWORD;
        assert player.hotbarItemId(3) == Lootable.ITEM_AXE;
        assert player.hotbarItemId(4) == Lootable.ITEM_NONE;

        // 2. Review Focus #3: AxeItem chặt được cây, PickaxeItem bị từ chối.
        int treeX = -1, treeY = -1;
        for (int x = 0; x < World.WIDTH && treeX < 0; x++) {
            int s = world.surfaceY(x);
            if (world.getBlockId(x, s - 1) == TreeTrunkBlock.ID) {
                treeX = x;
                treeY = s - 1;
            }
        }
        assert treeX >= 0;
        assert !Item.getById(Lootable.ITEM_PICKAXE).use(world, player, treeX, treeY, true);
        assert Item.getById(Lootable.ITEM_AXE).use(world, player, treeX, treeY, true);
        assert world.getBlockId(treeX, treeY) == AirBlock.ID;

        // 3. Chuỗi requiredPower: Starter (10) -> Copper (20) -> Iron (30) -> Gold (40).
        int copperX = -1, copperY = -1, ironX = -1, ironY = -1, goldX = -1, goldY = -1;
        for (int x = 0; x < World.WIDTH; x++) {
            for (int y = 0; y < World.HEIGHT; y++) {
                byte id = world.getBlockId(x, y);
                if (id == OreBlock.COPPER_ID && copperX < 0) { copperX = x; copperY = y; }
                else if (id == OreBlock.IRON_ID && ironX < 0) { ironX = x; ironY = y; }
                else if (id == OreBlock.GOLD_ID && goldX < 0) { goldX = x; goldY = y; }
            }
        }
        assert Item.getById(Lootable.ITEM_PICKAXE).use(world, player, copperX, copperY, true);
        assert !Item.getById(Lootable.ITEM_PICKAXE).use(world, player, ironX, ironY, true);
        assert Item.getById(Lootable.ITEM_COPPER_PICKAXE).use(world, player, ironX, ironY, true);
        assert !Item.getById(Lootable.ITEM_COPPER_PICKAXE).use(world, player, goldX, goldY, true);
        assert Item.getById(Lootable.ITEM_IRON_PICKAXE).use(world, player, goldX, goldY, true);
        Item goldPick = Item.getById(Lootable.ITEM_GOLD_PICKAXE);
        assert goldPick.useTicks() == 7;

        // 4. Sát thương bậc kiếm: Starter 15, Copper 20, Iron 28, Gold 38.
        int[] expectedDmg = {15, 20, 28, 38};
        byte[] swords = {Lootable.ITEM_SWORD, Lootable.ITEM_COPPER_SWORD, Lootable.ITEM_IRON_SWORD, Lootable.ITEM_GOLD_SWORD};
        player.setFacingRight(true);
        for (int i = 0; i < swords.length; i++) {
            Mob zombie = world.mobAt(16);
            zombie.spawnAt(player.centerX() + 18, player.y());
            int before = zombie.hp();
            assert Item.getById(swords[i]).use(world, player, 0, 0, false);
            assert before - zombie.hp() == expectedDmg[i] : "Sai sát thương kiếm bậc " + i;
            zombie.deactivate();
        }

        // 5. Crafting: đúng 15 công thức, chế tay & chế tại Workbench.
        assert Recipe.count() == 15 : "Phải có đúng 15 công thức, thực tế=" + Recipe.count();
        Player crafter = new Player(world);
        crafter.pickupItem(Lootable.ITEM_WOOD, 25, Player.MAX_STACK);
        crafter.pickupItem(Lootable.ITEM_GEL, 5, Player.MAX_STACK);

        // Chế tay: Workbench (idx 2), Torch (idx 3), Platform (idx 4).
        assert Recipe.get(2).craft(world, crafter) && crafter.countItem(Lootable.ITEM_WORKBENCH) == 1;
        assert Recipe.get(3).craft(world, crafter) && crafter.countItem(Lootable.ITEM_TORCH) == 3;
        assert Recipe.get(4).craft(world, crafter) && crafter.countItem(Lootable.ITEM_PLATFORM) == 2;

        // Chưa đặt Workbench -> không chế được Door (idx 7).
        assert !Recipe.get(7).canCraft(world, crafter);
        int wx = World.WIDTH / 2 + 2;
        assert world.placeBlock(wx, world.surfaceY(wx) - 1, WorkbenchBlock.ID, crafter);
        assert Recipe.get(7).craft(world, crafter) : "Phải chế được Door cạnh Workbench";

        // Dọn ô tạm rồi thử chế Chest, Copper Pickaxe và Gold Sword tại Workbench.
        Player smith = new Player(world);
        smith.pickupItem(Lootable.ITEM_WOOD, 20, Player.MAX_STACK);
        smith.pickupItem(Lootable.ITEM_COPPER_ORE, 6, Player.MAX_STACK);
        smith.pickupItem(Lootable.ITEM_IRON_ORE, 2, Player.MAX_STACK);
        smith.pickupItem(Lootable.ITEM_GOLD_ORE, 6, Player.MAX_STACK);
        assert Recipe.get(8).craft(world, smith) : "Phải chế được Chest cạnh Workbench";
        assert Recipe.get(9).craft(world, smith) : "Phải chế được Copper Pickaxe";
        assert Recipe.get(14).craft(world, smith) : "Phải chế được Gold Sword";
        System.out.println("TierAndCraftingTest PASS");
    }
}
