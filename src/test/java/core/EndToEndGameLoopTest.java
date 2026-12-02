package core;

import client.AssetManager;
import client.Camera;
import client.InputHandler;
import client.WorldRenderer;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import world.Lootable;
import world.World;
import world.block.ChestBlock;
import world.entity.Player;
import world.time.WorldTime;

/** Kiểm thử vòng lặp đầu-cuối giữa InputHandler, Player, World, Camera và WorldRenderer. */
public final class EndToEndGameLoopTest {
    /** Chạy mô phỏng cập nhật và vẽ đầy đủ ở pha Ngày, mở Crafting, mở Rương và pha Đêm. */
    public static void main(String[] args) {
        World world = new World();
        Player player = new Player(world);
        Camera camera = new Camera(1280, 720);
        camera.reset(player, world);
        InputHandler input = new InputHandler();
        AssetManager assets = new AssetManager();
        WorldRenderer renderer = new WorldRenderer(assets, 1280, 720);
        BufferedImage surface = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_ARGB);
        java.awt.Component dummy = new java.awt.Component() {};

        input.keyPressed(new KeyEvent(dummy, KeyEvent.KEY_PRESSED, 0, 0, KeyEvent.VK_3, '3'));
        assert input.selectedSlot() == 2;
        input.mousePressed(new MouseEvent(dummy, MouseEvent.MOUSE_PRESSED, 0, 0, 100, 100, 1, false, MouseEvent.BUTTON3));
        assert input.consumeRightClick() && !input.consumeRightClick();
        input.keyPressed(new KeyEvent(dummy, KeyEvent.KEY_PRESSED, 0, 0, KeyEvent.VK_ESCAPE, KeyEvent.CHAR_UNDEFINED));
        assert input.consumeEscape() && !input.consumeEscape();

        int chestX = World.WIDTH / 2 + 2;
        assert world.placeBlock(chestX, world.surfaceY(chestX) - 1, ChestBlock.ID, player);

        Graphics2D g = surface.createGraphics();
        try {
            for (int tick = 0; tick < 320; tick++) {
                player.update(world, input);
                world.updateWorld(player);
                camera.follow(player, world);
            }
            assert player.selectedSlot() == 2 && player.selectedItemId() == Lootable.ITEM_SWORD;
            player.setHotbarSlot(4, Lootable.ITEM_SHADOW_LEGGINGS, 1);
            renderer.render(g, world, player, camera, World.WIDTH / 2, world.surfaceY(World.WIDTH / 2), true, false, -1, 100, 100);
            renderer.render(g, world, player, camera, -1, -1, false, true, -1, 40, 130);
            renderer.render(g, world, player, camera, -1, -1, false, false, 0, 40, 130);

            world.time().setTicks(WorldTime.NIGHT_START + 100);
            for (int tick = 0; tick < 320; tick++) {
                world.updateWorld(player);
            }
            // Đặt ba quái mới trong vùng nhìn để kiểm tra đường vẽ sprite thật.
            world.mobAt(32).spawnAt(player.x() - 120f, player.y() - 80f);
            world.mobAt(38).spawnAt(player.x() + 80f, player.y() - 60f);
            world.mobAt(43).spawnAt(player.x() + 140f, player.y());
            renderer.render(g, world, player, camera, -1, -1, false, false, -1, -1, -1);
        } finally {
            g.dispose();
        }
        System.out.println("EndToEndGameLoopTest PASS");
    }
}
