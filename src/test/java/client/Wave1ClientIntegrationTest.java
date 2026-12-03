package client;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import world.Inventory;
import world.Lootable;
import world.World;
import world.block.StoneBlock;
import world.block.ToolType;
import world.entity.Player;

public final class Wave1ClientIntegrationTest {
    public static void main(String[] args) {
        // 1. AssetManager loads all 1..59 items (Calamity primary + Terraria fallback for 53/54), hook chain/head, 4 crack stages
        AssetManager assets = new AssetManager();
        for (byte id = 1; id <= Lootable.ITEM_GRAPPLING_HOOK; id++) {
            assert assets.itemIcon(id) != null : "Thiếu icon vật phẩm mã " + id;
        }
        assert assets.hookChain() != null;
        for (int a = 0; a < 16; a++) assert assets.hookSprite(a) != null;
        for (int s = 0; s < 4; s++) assert assets.tileCrack(s) != null;

        // 2. VisualEffects Zero-GC pool cap, lifecycle & clear
        VisualEffects fx = new VisualEffects();
        for (int i = 0; i < 100; i++) {
            fx.spawnBurst(100f, 100f, 0, 2);
            fx.spawnDamageNumber(100f, 100f, 15, 0);
        }
        assert fx.activeParticleCount() == VisualEffects.PARTICLE_POOL;
        assert fx.activeNumberCount() == VisualEffects.NUMBER_POOL;
        for (int t = 0; t < 60; t++) fx.update();
        assert fx.activeParticleCount() == 0 && fx.activeNumberCount() == 0;
        fx.spawnBurst(50f, 50f, 1, 5);
        fx.clear();
        assert fx.activeParticleCount() == 0;

        // 3. Camera shake offsets camera while staying clamped within world bounds
        World world = new World();
        Player player = new Player(world);
        Camera cam = new Camera(1280, 720);
        cam.reset(player, world);
        cam.shake(5f, 10);
        cam.follow(player, world);
        assert cam.x() >= 0 && cam.x() <= world.pixelWidth() - 1280;
        assert cam.y() >= 0 && cam.y() <= world.pixelHeight() - 720;

        // 4. Review Focus #5: Accessory slots at x=484..528, y=248..392 have ZERO overlap with Chest, Craft, or Minimap
        assert WorldRenderer.accessorySlotAt(490, 255) == 0;
        assert WorldRenderer.accessorySlotAt(490, 305) == 1;
        assert WorldRenderer.accessorySlotAt(490, 355) == 2;
        assert WorldRenderer.chestSlotAt(490, 255) == -1 : "Phụ kiện không được đè Rương";
        assert !WorldRenderer.isInCraftPanel(490, 255, true) : "Phụ kiện không được đè Crafting";
        assert WorldRenderer.isInInventoryArea(490, 305, true, 0);
        assert !WorldRenderer.isInCraftPanel(1082, 100, true) : "Crafting không được đè Minimap";

        // 5. Render smoke test with cracks + hook + visual effects + inventory open
        int tx = World.WIDTH / 2 + 2, ty = world.surfaceY(tx) - 1;
        world.mineBlock(tx, ty, 100);
        assert world.placeBlock(tx, ty, StoneBlock.ID, player);
        assert world.hitBlock(tx, ty, 10, ToolType.PICKAXE) && world.miningCrackStage() == 0;
        player.pickupItem(Lootable.ITEM_GRAPPLING_HOOK, 1, 1);
        player.inventory().setAccessorySlot(0, Lootable.ITEM_HERMES_BOOTS);
        player.setAim((tx + 0.5f) * World.TILE_SIZE, (ty + 0.5f) * World.TILE_SIZE);
        assert player.shootHook(world);
        player.update(world, new InputHandler());
        assert player.isHookActive() && player.hookX() != player.centerX();
        fx.spawnBlockParticles(tx, ty, StoneBlock.ID, 6);
        fx.spawnDamageNumber(player.centerX(), player.y(), 24, 1);

        BufferedImage frame = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = frame.createGraphics();
        try {
            new WorldRenderer(assets, 1280, 720).render(
                g, world, player, cam, tx, ty, true, true, true, 0, 0, 490, 255, new Minimap(), false, fx);
        } finally {
            g.dispose();
        }
    }
}
