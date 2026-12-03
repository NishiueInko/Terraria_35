package world.entity;

import world.Inventory;
import world.Lootable;
import world.World;

/** Kiểm thử LivingEntity, Hotbar 9 ô, DroppedItem và hành vi 3 loại Mob. */
public final class EntityAndMobTest {
    /** Chạy các khẳng định cho Task 3. */
    public static void main(String[] args) {
        World world = new World();
        Player player = new Player(world);
        assert player.hp() == Player.MAX_HP;
        assert player.hotbarItemId(0) == Lootable.ITEM_PICKAXE
            && player.hotbarItemId(2) == Lootable.ITEM_SWORD
            && player.hotbarItemId(3) == Lootable.ITEM_AXE;

        // Kín 36 ô túi phải giữ lại phần dư trên DroppedItem.
        assert player.pickupItem(Lootable.ITEM_DIRT, 1005, Player.MAX_STACK) == 0;
        assert player.hotbarCount(4) == 999 && player.hotbarCount(5) == 6;
        for (int slot = 6; slot < Inventory.BAG_SIZE; slot++) {
            player.setBagSlot(slot, Lootable.ITEM_WOOD, 1);
        }
        DroppedItem drop = new DroppedItem();
        drop.spawn(player.centerX(), player.centerY(), Lootable.ITEM_STONE, 5);
        for (int i = 0; i < DroppedItem.PICKUP_DELAY + 3; i++) {
            drop.update(world, player, Player.MAX_STACK);
        }
        assert drop.isActive() && drop.count() == 5;

        // Miễn thương tạm thời & hồi sinh giữ nguyên hotbar
        assert player.takeDamage(30, 4f, -3f) && player.hp() == 70;
        assert !player.takeDamage(30, 4f, -3f);
        player.respawn(world);
        assert player.hp() == Player.MAX_HP && player.hotbarCount(4) == 999;

        // Review Focus #4: SlimeMob (Neutral) không gây sát thương trước khi bị đánh, đuổi đánh sau khi bị đánh
        SlimeMob slime = new SlimeMob();
        slime.spawnAt(player.centerX() - 40, player.y());
        assert !slime.isProvoked() && slime.effectiveContactDamage() == 0;
        assert slime.takeDamage(10, -3f, -2f);
        assert slime.isProvoked() && slime.effectiveContactDamage() > 0;

        // BunnyMob (Passive) chạy ngược hướng Player khi bị đánh
        BunnyMob bunny = new BunnyMob();
        bunny.spawnAt(player.centerX() + 32, player.y());
        bunny.takeDamage(5, 0f, 0f);
        float beforeX = bunny.x();
        bunny.update(world, player);
        assert bunny.x() >= beforeX;

        // Despawn: quá xa theo trục Y -> thu hồi ngay; ngoài màn hình đủ 600 tick -> thu hồi
        Mob farMob = world.mobAt(0);
        farMob.spawnAt(player.x(), player.y() + 46f * World.TILE_SIZE);
        world.updateWorld(player);
        assert !farMob.isActive() : "Quái quá xa theo trục Y phải despawn ngay";

        Mob offscreenMob = world.mobAt(1);
        offscreenMob.spawnAt(player.x() + 30f * World.TILE_SIZE, player.y());
        for (int t = 0; t < 599; t++) {
            offscreenMob.x = player.x() + 30f * World.TILE_SIZE;
            offscreenMob.y = player.y();
            world.updateWorld(player);
        }
        assert offscreenMob.isActive() : "Quái ngoài màn hình chưa đủ 600 tick vẫn phải tồn tại";
        offscreenMob.x = player.x() + 30f * World.TILE_SIZE;
        offscreenMob.y = player.y();
        world.updateWorld(player);
        assert !offscreenMob.isActive() : "Quái ngoài màn hình đủ 600 tick phải despawn";
    }
}
