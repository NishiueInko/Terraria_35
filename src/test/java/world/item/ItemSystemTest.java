package world.item;

import world.Lootable;
import world.World;
import world.entity.Mob;
import world.entity.Player;

/** Kiểm thử hành vi đa hình của Cuốc, Búa, Kiếm, Vật phẩm đặt lưới và Thức ăn. */
public final class ItemSystemTest {
    /** Chạy các khẳng định cho Task 5. */
    public static void main(String[] args) {
        World world = new World();
        Player player = new Player(world);
        int cx = World.WIDTH / 2;
        int surface = world.surfaceY(cx);

        // Cuốc yêu cầu inReach == true
        Item pickaxe = Item.getById(Lootable.ITEM_PICKAXE);
        assert pickaxe.targetsTile();
        assert !pickaxe.use(world, player, cx, surface, false);
        assert pickaxe.use(world, player, cx, surface + 1, true);

        // Búa từ chối đập tường khuất sau khối đặc (Review Focus #1), đập được tường lộ sáng
        Item hammer = Item.getById(Lootable.ITEM_HAMMER);
        assert !hammer.use(world, player, cx + 1, surface + 1, true);
        assert hammer.use(world, player, cx, surface + 1, true);

        // Kiếm vung chém trúng Mob trước mặt ngay cả khi inReach == false
        Item sword = Item.getById(Lootable.ITEM_SWORD);
        assert !sword.targetsTile();
        Mob slime = world.mobAt(8);
        slime.spawnAt(player.centerX() + 18, player.y());
        player.setFacingRight(true);
        int hpBefore = slime.hp();
        assert sword.use(world, player, 0, 0, false);
        assert slime.hp() == hpBefore - 15;

        // Đặt Block/Wall trừ đúng 1 đơn vị và xóa slot khi về 0; FoodItem hồi máu khi thiếu máu
        player.pickupItem(Lootable.ITEM_DIRT_WALL, 1, Player.MAX_STACK);
        player.selectSlot(4);
        assert Item.getById(player.selectedItemId()).use(world, player, cx, surface + 1, true);
        assert player.hotbarItemId(4) == Lootable.ITEM_NONE && player.hotbarCount(4) == 0;

        player.pickupItem(Lootable.ITEM_FOOD, 1, Player.MAX_STACK);
        player.selectSlot(4);
        assert !Item.getById(Lootable.ITEM_FOOD).use(world, player, 0, 0, false);
        player.takeDamage(25, 0f, 0f);
        assert Item.getById(Lootable.ITEM_FOOD).use(world, player, 0, 0, false);
        assert player.hp() == 95 && player.hotbarCount(4) == 0;
    }
}
