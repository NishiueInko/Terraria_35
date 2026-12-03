package core;

import client.AssetManager;
import client.Camera;
import client.InputHandler;
import client.WorldRenderer;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.image.BufferedImage;
import java.lang.reflect.Method;
import world.LightMap;
import world.Lootable;
import world.World;
import world.block.ChestBlock;
import world.entity.Entity;
import world.entity.Projectile;
import world.entity.EyeOfCthulhuBoss;
import world.entity.Player;
import world.time.WorldTime;

/** Kiểm thử vòng lặp đầu-cuối giữa InputHandler, Player, World, Camera và WorldRenderer. */
public final class EndToEndGameLoopTest {
    /** Chạy mô phỏng cập nhật và vẽ đầy đủ ở pha Ngày, mở Crafting, mở Rương và pha Đêm. */
    public static void main(String[] args) throws ReflectiveOperationException {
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
        key(input, dummy, KeyEvent.VK_E);
        assert input.isInventoryOpen();
        key(input, dummy, KeyEvent.VK_E);
        assert !input.isInventoryOpen();
        input.mouseWheelMoved(new MouseWheelEvent(dummy, MouseEvent.MOUSE_WHEEL, 0, 0, 40, 130,
            0, false, MouseWheelEvent.WHEEL_UNIT_SCROLL, 1, 2));
        assert input.consumeWheelDelta() == 2 && input.consumeWheelDelta() == 0;
        mouse(input, dummy, MouseEvent.MOUSE_RELEASED, 18, 98);
        assert input.consumeLeftRelease() && !input.consumeLeftRelease();
        mouse(input, dummy, MouseEvent.MOUSE_RELEASED, 74, 98);
        mouse(input, dummy, MouseEvent.MOUSE_PRESSED, 24, 98);
        assert !input.consumeLeftRelease();
        mouse(input, dummy, MouseEvent.MOUSE_RELEASED, 24, 98);
        assert input.consumeLeftRelease();

        assert WorldRenderer.bagSlotAt(14, 14) == 0;
        assert WorldRenderer.bagSlotAt(414, 192) == 35;
        assert WorldRenderer.bagSlotAt(58, 192) == -1;
        assert WorldRenderer.armorSlotAt(474, 142) == 1;
        assert WorldRenderer.bagSlotAt(474, 142) == -1;
        assert WorldRenderer.chestSlotAt(424, 276) == 8;
        assert WorldRenderer.isInInventoryArea(24, 276, true, 0);
        assert !WorldRenderer.isInInventoryArea(24, 276, true, -1);
        assert !WorldRenderer.isInInventoryArea(24, 24, false, -1);
        assert WorldRenderer.craftRecipeAt(546, 121, true, 4) == 8;
        assert WorldRenderer.craftRecipeAt(800, 121, true, 4) == 9;
        assert WorldRenderer.craftRecipeAt(18, 121, false, 4) == 8;
        assert !WorldRenderer.isInCraftPanel(478, 141, true);
        assert WorldRenderer.craftRecipeAt(546, 455, true, 4) == 26;
        assert WorldRenderer.craftRecipeAt(546, 458, true, 4) == -1;
        assert WorldRenderer.craftScrollButtonAt(1008, 101, true) == -1;
        assert WorldRenderer.craftScrollButtonAt(1036, 101, true) == 1;
        assert WorldRenderer.craftScrollButtonAt(1029, 101, true) == 0;

        for (byte id = Lootable.ITEM_AMETHYST; id <= Lootable.ITEM_SHADOW_LEGGINGS; id++) {
            assert assets.itemIcon(id) != null : id;
        }
        int bossMaxHp = EyeOfCthulhuBoss.MAX_HP;
        assert assets.numberText(bossMaxHp).equals(Integer.toString(bossMaxHp));
        assert assets.bossSprite(5).getWidth() == 88 && assets.bossSprite(5).getHeight() == 132;
        assert assets.arrowSprite(0) != assets.arrowSprite(4);
        assert assets.projectileSprite(Projectile.TYPE_DARK_CASTER_BOLT) != null && assets.manaIcon() != null;
        for (int level = 0; level <= LightMap.MAX_LIGHT; level++) {
            assert assets.lightTile(level).getRGB(0, 0) == assets.lightShade(level).getRGB();
        }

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
            world.time().setTicks(WorldTime.NIGHT_START + 100);
            for (int tick = 0; tick < 320; tick++) {
                world.updateWorld(player);
            }
            // Đặt ba quái mới trong vùng nhìn để kiểm tra đường vẽ sprite thật.
            world.mobAt(32).spawnAt(player.x() - 120f, player.y() - 80f);
            world.mobAt(38).spawnAt(player.x() + 80f, player.y() - 60f);
            world.mobAt(43).spawnAt(player.x() + 140f, player.y());
            assert world.summonBoss(player);
            world.boss().spawnAt(player.x() - 180f, player.y() - 120f);
            world.projectiles().spawn(Projectile.TYPE_WOODEN_ARROW, true, false, player.centerX(), player.centerY(),
                11f, 0f, 0.18f, 10, 10, 10, 3f, 180, 1);
            world.projectiles().spawn(Projectile.TYPE_AMETHYST_BOLT, true, false, player.centerX() + 40f, player.centerY(),
                10.5f, 0f, 0f, 10, 10, 18, 3.5f, 90, 1);
            renderer.render(g, world, player, camera, World.WIDTH / 2, world.surfaceY(World.WIDTH / 2),
                true, false, false, 0, -1, 100, 100);
            int phaseOneFill = surface.getRGB(415, 668);
            assert player.inventory().leftClickContainer(player.inventory().bag(), 4);
            renderer.render(g, world, player, camera, -1, -1, false, true, true, 4, -1, 560, 154);
            assert world.boss().takeDamage(bossMaxHp - 400, 0f, 0f) && world.boss().hp() == 400;
            renderer.render(g, world, player, camera, -1, -1, false, true, false, 0, 0, 40, 280);
            assert phaseOneFill != surface.getRGB(415, 668) : "Màu thanh máu Boss phải đổi ở pha 2";
        } finally {
            g.dispose();
        }
        verifyEngineInteractions(dummy);
        System.out.println("EndToEndGameLoopTest PASS");
    }

    /** Tái hiện kéo/thả trong một tick và kiểm tra thao tác UI qua vòng cập nhật thật. */
    private static void verifyEngineInteractions(java.awt.Component dummy) throws ReflectiveOperationException {
        GameEngine engine = new GameEngine();
        InputHandler input = (InputHandler) engine.getKeyListeners()[0];
        Player player = (Player) field(engine, "player");
        World world = (World) field(engine, "world");
        Camera camera = (Camera) field(engine, "camera");
        Method update = GameEngine.class.getDeclaredMethod("update");
        update.setAccessible(true);

        key(input, dummy, KeyEvent.VK_E);
        player.setBagSlot(9, Lootable.ITEM_WOOD, 7);
        mouse(input, dummy, MouseEvent.MOUSE_PRESSED, 24, 98);
        mouse(input, dummy, MouseEvent.MOUSE_RELEASED, 74, 98);
        update.invoke(engine);
        assert player.bagCount(9) == 0 && player.bagCount(10) == 7;

        player.setBagSlot(9, Lootable.ITEM_GOLD_HELMET, 1);
        player.inventory().setArmorSlot(0, Lootable.ITEM_COPPER_HELMET);
        key(input, dummy, KeyEvent.VK_3);
        input.mousePressed(new MouseEvent(dummy, MouseEvent.MOUSE_PRESSED, 0, MouseEvent.SHIFT_DOWN_MASK,
            24, 98, 1, false, MouseEvent.BUTTON1));
        input.mouseMoved(new MouseEvent(dummy, MouseEvent.MOUSE_MOVED, 0, 0, 960, 500, 0, false));
        for (int i = 0; i < 45; i++) {
            update.invoke(engine);
        }
        assert player.defense() == 4 && player.bagItemId(9) == Lootable.ITEM_COPPER_HELMET;
        assert player.canUseItem();
        mouse(input, dummy, MouseEvent.MOUSE_RELEASED, 960, 500);
        update.invoke(engine);

        int chestX = World.WIDTH / 2 + 2;
        int chestY = world.surfaceY(chestX) - 1;
        assert world.placeBlock(chestX, chestY, ChestBlock.ID, player);
        input.setInventoryOpen(false);
        input.setCraftOpen(true);
        int sx = (int) ((chestX + 0.5f) * World.TILE_SIZE - camera.x());
        int sy = (int) ((chestY + 0.5f) * World.TILE_SIZE - camera.y());
        rightClick(input, dummy, sx, sy);
        update.invoke(engine);
        assert world.activeChestIndex() == 0 && input.isInventoryOpen() && input.isCraftOpen();

        input.mouseWheelMoved(new MouseWheelEvent(dummy, MouseEvent.MOUSE_WHEEL, 0, 0, 546, 121,
            0, false, MouseWheelEvent.WHEEL_UNIT_SCROLL, 1, 4));
        click(input, dummy, 1008, 101, 0);
        update.invoke(engine);
        assert (int) field(engine, "craftScroll") == 3;
        click(input, dummy, 74, 98, MouseEvent.SHIFT_DOWN_MASK);
        update.invoke(engine);
        assert player.bagCount(10) == 0 && world.chestAt(0).count(0) == 7;
        rightClick(input, dummy, 24, 276);
        update.invoke(engine);
        assert player.inventory().cursorCount() == 1 && world.chestAt(0).count(0) == 6;
        click(input, dummy, 24, 276, 0);
        update.invoke(engine);
        assert !player.inventory().hasCursorItem() && world.chestAt(0).count(0) == 7;
        click(input, dummy, 24, 276, MouseEvent.SHIFT_DOWN_MASK);
        update.invoke(engine);
        assert player.countItem(Lootable.ITEM_WOOD) == 7 && world.chestAt(0).count(0) == 0;
        player.consumeItem(Lootable.ITEM_WOOD, 7);
        player.setBagSlot(10, Lootable.ITEM_WOOD, 7);
        mouse(input, dummy, MouseEvent.MOUSE_PRESSED, 74, 98);
        update.invoke(engine);
        assert player.inventory().cursorCount() == 7;
        key(input, dummy, KeyEvent.VK_ESCAPE);
        update.invoke(engine);
        assert !input.isInventoryOpen() && !input.isCraftOpen() && world.activeChestIndex() == -1;
        assert !player.inventory().hasCursorItem() && player.countItem(Lootable.ITEM_WOOD) == 7;
        mouse(input, dummy, MouseEvent.MOUSE_RELEASED, 74, 98);
        update.invoke(engine);

        // Lăn chuột đổi ô Hotbar (vòng qua 0..8) và click Hotbar khi đóng túi sẽ chọn ô đó.
        input.mouseWheelMoved(new MouseWheelEvent(dummy, MouseEvent.MOUSE_WHEEL, 0, 0, 960, 500,
            0, false, MouseWheelEvent.WHEEL_UNIT_SCROLL, 1, 1));
        update.invoke(engine);
        assert player.selectedSlot() == 3;
        input.mouseWheelMoved(new MouseWheelEvent(dummy, MouseEvent.MOUSE_WHEEL, 0, 0, 960, 500,
            0, false, MouseWheelEvent.WHEEL_UNIT_SCROLL, 1, -4));
        update.invoke(engine);
        assert player.selectedSlot() == 8;
        click(input, dummy, 124, 24, 0);
        update.invoke(engine);
        assert player.selectedSlot() == 2 && player.canUseItem();

        player.setHotbarSlot(2, Lootable.ITEM_COPPER_HELMET, 1);
        mouse(input, dummy, MouseEvent.MOUSE_PRESSED, 960, 500);
        for (int i = 0; i < 45; i++) {
            update.invoke(engine);
        }
        assert player.defense() == 1 && player.hotbarItemId(2) == Lootable.ITEM_GOLD_HELMET;
        mouse(input, dummy, MouseEvent.MOUSE_RELEASED, 960, 500);
        update.invoke(engine);

        player.setHotbarSlot(2, Lootable.ITEM_SWORD, 1);
        key(input, dummy, KeyEvent.VK_E);
        // Click nhanh đồ ở túi phụ sẽ hoán đổi vào ô Hotbar đang cầm.
        player.setBagSlot(10, Lootable.ITEM_LENS, 3);
        click(input, dummy, 74, 98, 0);
        update.invoke(engine);
        assert !player.inventory().hasCursorItem() && player.selectedItemId() == Lootable.ITEM_LENS
            && player.bagItemId(10) == Lootable.ITEM_SWORD;
        click(input, dummy, 74, 98, 0);
        update.invoke(engine);
        assert player.selectedItemId() == Lootable.ITEM_SWORD && player.bagItemId(10) == Lootable.ITEM_LENS;
        // Giữ kéo rồi click ngoài UI để ném đồ trên con trỏ.
        mouse(input, dummy, MouseEvent.MOUSE_PRESSED, 74, 98);
        update.invoke(engine);
        assert player.inventory().cursorCount() == 3;
        world.time().setTicks(WorldTime.NIGHT_START + 100);
        assert world.summonBoss(player);
        mouse(input, dummy, MouseEvent.MOUSE_PRESSED, 960, 500);
        update.invoke(engine);
        assert player.aimX() == 960 + camera.x() && player.aimY() == 500 + camera.y();
        update.invoke(engine);
        assert !player.inventory().hasCursorItem() && player.canUseItem();
        assert world.dropAt(0).isActive() && world.dropAt(0).itemId() == Lootable.ITEM_LENS
            && world.dropAt(0).count() == 3;
        mouse(input, dummy, MouseEvent.MOUSE_RELEASED, 960, 500);
        update.invoke(engine);
        // Đóng túi: thanh máu Boss không được chặn ngắm bắn hoặc vung vũ khí.
        key(input, dummy, KeyEvent.VK_E);
        update.invoke(engine);
        click(input, dummy, 440, 680, 0);
        update.invoke(engine);
        assert !player.canUseItem() : "Thanh máu Boss không được chặn dùng vũ khí khi đóng UI";
        for (int i = 0; i < 20; i++) {
            update.invoke(engine);
        }
        key(input, dummy, KeyEvent.VK_E);
        update.invoke(engine);

        rightClick(input, dummy, sx, sy);
        update.invoke(engine);
        assert world.activeChestIndex() == 0;
        // Các ô phụ kiện vẫn nhận click khi rương, chế tạo và Minimap cùng hiển thị.
        input.setCraftOpen(true);
        player.setBagSlot(9, Lootable.ITEM_HERMES_BOOTS, 1);
        click(input, dummy, 24, 98, MouseEvent.SHIFT_DOWN_MASK);
        update.invoke(engine);
        assert player.inventory().accessoryItemId(0) == Lootable.ITEM_HERMES_BOOTS;
        rightClick(input, dummy, 490, 255);
        update.invoke(engine);
        assert !player.inventory().hasCursorItem() && player.inventory().hasAccessory(Lootable.ITEM_HERMES_BOOTS);
        click(input, dummy, 490, 255, 0);
        update.invoke(engine);
        assert player.inventory().cursorItemId() == Lootable.ITEM_HERMES_BOOTS;
        assert player.selectedItemId() == Lootable.ITEM_SWORD;
        click(input, dummy, 490, 305, 0);
        update.invoke(engine);
        assert player.inventory().accessoryItemId(1) == Lootable.ITEM_HERMES_BOOTS;
        click(input, dummy, 490, 305, MouseEvent.SHIFT_DOWN_MASK);
        update.invoke(engine);
        assert player.countItem(Lootable.ITEM_HERMES_BOOTS) == 1 && world.activeChestIndex() == 0;
        player.consumeItem(Lootable.ITEM_HERMES_BOOTS, 1);
        input.setCraftOpen(false);

        // Click nhanh đồ ở rương sẽ hoán đổi vào ô Hotbar đang cầm.
        world.chestAt(0).setSlot(0, Lootable.ITEM_RUBY, 2);
        click(input, dummy, 24, 276, 0);
        update.invoke(engine);
        assert !player.inventory().hasCursorItem() && player.selectedItemId() == Lootable.ITEM_RUBY
            && world.chestAt(0).itemId(0) == Lootable.ITEM_SWORD;
        click(input, dummy, 24, 276, 0);
        update.invoke(engine);
        assert player.selectedItemId() == Lootable.ITEM_SWORD && world.chestAt(0).itemId(0) == Lootable.ITEM_RUBY;
        world.chestAt(0).clearSlot(0);
        player.setBagSlot(10, Lootable.ITEM_RUBY, 2);
        mouse(input, dummy, MouseEvent.MOUSE_PRESSED, 74, 98);
        update.invoke(engine);
        rightClick(input, dummy, sx, sy);
        update.invoke(engine);
        assert world.activeChestIndex() == -1 && !player.inventory().hasCursorItem();
        assert input.isInventoryOpen() && player.countItem(Lootable.ITEM_RUBY) == 2;
        mouse(input, dummy, MouseEvent.MOUSE_RELEASED, 74, 98);
        update.invoke(engine);

        rightClick(input, dummy, sx, sy);
        update.invoke(engine);
        assert world.activeChestIndex() == 0;
        player.consumeItem(Lootable.ITEM_RUBY, 2);
        player.setBagSlot(10, Lootable.ITEM_RUBY, 2);
        mouse(input, dummy, MouseEvent.MOUSE_PRESSED, 74, 98);
        update.invoke(engine);
        var playerX = Entity.class.getDeclaredField("x");
        playerX.setAccessible(true);
        playerX.setFloat(player, player.x() - 8 * World.TILE_SIZE);
        update.invoke(engine);
        assert world.activeChestIndex() == -1 && !player.inventory().hasCursorItem();
        assert input.isInventoryOpen() && player.countItem(Lootable.ITEM_RUBY) == 2;
        mouse(input, dummy, MouseEvent.MOUSE_RELEASED, 74, 98);
        update.invoke(engine);

        player.respawn(world);
        camera.reset(player, world);
        rightClick(input, dummy, sx, sy);
        update.invoke(engine);
        assert world.activeChestIndex() == 0;
        player.consumeItem(Lootable.ITEM_RUBY, 2);
        player.setBagSlot(10, Lootable.ITEM_RUBY, 2);
        mouse(input, dummy, MouseEvent.MOUSE_PRESSED, 74, 98);
        update.invoke(engine);
        assert world.mineBlock(chestX, chestY, 100);
        update.invoke(engine);
        assert world.activeChestIndex() == -1 && !player.inventory().hasCursorItem();
        assert player.countItem(Lootable.ITEM_RUBY) == 2;
        mouse(input, dummy, MouseEvent.MOUSE_RELEASED, 74, 98);
        update.invoke(engine);

        for (int slot = 0; slot < player.inventory().bag().size(); slot++) {
            player.setBagSlot(slot, Lootable.ITEM_WOOD, Player.MAX_STACK);
        }
        for (int slot = 0; slot < world.dropCapacity(); slot++) {
            world.dropAt(slot).spawn(32f, 32f, Lootable.ITEM_STONE, Player.MAX_STACK);
        }
        player.setBagSlot(10, Lootable.ITEM_RUBY, 2);
        mouse(input, dummy, MouseEvent.MOUSE_PRESSED, 74, 98);
        update.invoke(engine);
        player.setBagSlot(10, Lootable.ITEM_WOOD, Player.MAX_STACK);
        key(input, dummy, KeyEvent.VK_E);
        update.invoke(engine);
        assert !input.isInventoryOpen() && !player.inventory().hasCursorItem();
        assert world.dropAt(0).itemId() == Lootable.ITEM_RUBY && world.dropAt(0).count() == 2;
        mouse(input, dummy, MouseEvent.MOUSE_RELEASED, 74, 98);
        update.invoke(engine);

        // Kiểm thử bật/tắt bản đồ lớn bằng phím M, nút Menu/Pause và ESC sang trạng thái PAUSED.
        key(input, dummy, KeyEvent.VK_M);
        assert input.isMapOpen();
        key(input, dummy, KeyEvent.VK_M);
        assert !input.isMapOpen();
        assert WorldRenderer.menuButtonAt(640, 360) == 0;
        assert WorldRenderer.menuButtonAt(640, 424) == 1;
        assert WorldRenderer.menuButtonAt(640, 488) == 2;
        assert WorldRenderer.menuButtonAt(10, 10) == -1;
        assert WorldRenderer.pauseButtonAt(640, 300) == 0;
        assert WorldRenderer.pauseButtonAt(640, 364) == 1;
        assert WorldRenderer.pauseButtonAt(640, 428) == 2;
        assert WorldRenderer.pauseButtonAt(10, 10) == -1;

        BufferedImage menuSurface = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_ARGB);
        WorldRenderer engineRenderer = (WorldRenderer) field(engine, "renderer");
        Graphics2D mg = menuSurface.createGraphics();
        try {
            engineRenderer.renderMenu(mg, world, true, 640, 360);
            engineRenderer.renderPause(mg, 640, 300, 60);
        } finally {
            mg.dispose();
        }
        // Khi không mở bảng UI nào, ESC chuyển sang PAUSED, kéo thanh Music/SFX rồi ESC quay lại PLAYING.
        assert WorldRenderer.pauseSliderAt(644, 494) == 0;
        assert WorldRenderer.pauseSliderAt(644, 534) == 1;
        assert WorldRenderer.pauseSliderAt(10, 10) == -1;
        assert Math.abs(WorldRenderer.pauseSliderValue(644) - 0.5f) < 0.01f;
        key(input, dummy, KeyEvent.VK_ESCAPE);
        update.invoke(engine);
        assert field(engine, "state").toString().equals("PAUSED");
        mouse(input, dummy, MouseEvent.MOUSE_PRESSED, 644, 494);
        update.invoke(engine);
        input.mouseMoved(new MouseEvent(dummy, MouseEvent.MOUSE_MOVED, 0, 0, 604, 494, 0, false));
        update.invoke(engine);
        mouse(input, dummy, MouseEvent.MOUSE_RELEASED, 604, 494);
        update.invoke(engine);
        assert Math.abs((float) field(engine, "musicVolume") - 0.25f) < 0.01f;
        click(input, dummy, 644, 534, 0);
        update.invoke(engine);
        assert Math.abs((float) field(engine, "sfxVolume") - 0.5f) < 0.01f;
        key(input, dummy, KeyEvent.VK_ESCAPE);
        update.invoke(engine);
        assert field(engine, "state").toString().equals("PLAYING");
    }

    /** Đọc trạng thái của phiên chạy mà không mở cửa sổ. */
    private static Object field(GameEngine engine, String name) throws ReflectiveOperationException {
        var field = GameEngine.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(engine);
    }

    /** Gửi một lần nhấn và nhả phím. */
    private static void key(InputHandler input, java.awt.Component dummy, int code) {
        input.keyPressed(new KeyEvent(dummy, KeyEvent.KEY_PRESSED, 0, 0, code, KeyEvent.CHAR_UNDEFINED));
        input.keyReleased(new KeyEvent(dummy, KeyEvent.KEY_RELEASED, 0, 0, code, KeyEvent.CHAR_UNDEFINED));
    }

    /** Gửi sự kiện chuột trái với tọa độ độc lập. */
    private static void mouse(InputHandler input, java.awt.Component dummy, int eventId, int x, int y) {
        MouseEvent event = new MouseEvent(dummy, eventId, 0, 0, x, y, 1, false, MouseEvent.BUTTON1);
        if (eventId == MouseEvent.MOUSE_PRESSED) {
            input.mousePressed(event);
        } else {
            input.mouseReleased(event);
        }
    }

    /** Nhấn và nhả chuột trong cùng một tick, có hoặc không có Shift. */
    private static void click(InputHandler input, java.awt.Component dummy, int x, int y, int modifiers) {
        input.mousePressed(new MouseEvent(dummy, MouseEvent.MOUSE_PRESSED, 0, modifiers, x, y, 1, false, MouseEvent.BUTTON1));
        mouse(input, dummy, MouseEvent.MOUSE_RELEASED, x, y);
    }

    /** Gửi cú nhấn chuột phải tại tọa độ chỉ định. */
    private static void rightClick(InputHandler input, java.awt.Component dummy, int x, int y) {
        input.mousePressed(new MouseEvent(dummy, MouseEvent.MOUSE_PRESSED, 0, 0, x, y, 1, false, MouseEvent.BUTTON3));
    }
}
