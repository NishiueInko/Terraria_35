package world.entity;

import client.InputHandler;
import java.awt.Canvas;
import java.awt.event.KeyEvent;
import world.Lootable;
import world.World;
import world.block.StoneBlock;
import world.block.ToolType;
import world.block.TreeTrunkBlock;

public final class MobilityAndHookTest {
    private static void press(InputHandler in, int key) {
        in.keyPressed(new KeyEvent(new Canvas(), KeyEvent.KEY_PRESSED, 0, 0, key, KeyEvent.CHAR_UNDEFINED));
    }
    private static void release(InputHandler in, int key) {
        in.keyReleased(new KeyEvent(new Canvas(), KeyEvent.KEY_RELEASED, 0, 0, key, KeyEvent.CHAR_UNDEFINED));
    }

    public static void main(String[] args) {
        World world = new World();
        int cx = World.WIDTH / 2, sy = world.surfaceY(cx);
        // Clear flat runway above spawn
        for (int x = cx - 8; x <= cx + 12; x++) {
            for (int y = sy - 10; y < sy; y++) {
                if (world.getBlockId(x, y) == TreeTrunkBlock.ID) {
                    world.mineBlock(x, y, 100, ToolType.AXE);
                } else {
                    world.mineBlock(x, y, 100);
                }
            }
        }

        // 1. Hermes Boots increases horizontal speed from 4.0 to 5.6 px/tick
        Player player = new Player(world);
        InputHandler input = new InputHandler();
        press(input, KeyEvent.VK_D);
        float x0 = player.x();
        player.update(world, input);
        float normalDx = player.x() - x0;
        player.inventory().setAccessorySlot(0, Lootable.ITEM_HERMES_BOOTS);
        float x1 = player.x();
        player.update(world, input);
        float boostDx = player.x() - x1;
        assert Math.abs(normalDx - 4.0f) < 0.01f && Math.abs(boostDx - 5.6f) < 0.01f;
        player.inventory().setAccessorySlot(0, Lootable.ITEM_FLURRY_BOOTS);
        float flurryStartX = player.x();
        player.update(world, input);
        assert Math.abs(player.x() - flurryStartX - 5.6f) < 0.01f;
        release(input, KeyEvent.VK_D);

        // 2. Shiny Red Balloon increases jump vy from -10.5 to -12.6
        player.inventory().setAccessorySlot(1, Lootable.ITEM_SHINY_RED_BALLOON);
        press(input, KeyEvent.VK_SPACE);
        player.update(world, input);
        assert player.vy < -11.5f;

        // 3. Review Focus #3: holding Space into mid-air must NOT consume Cloud double jump
        player.inventory().setAccessorySlot(2, Lootable.ITEM_CLOUD_IN_BOTTLE);
        for (int t = 0; t < 100 && !player.onGround(); t++) player.update(world, input);
        assert player.onGround();
        release(input, KeyEvent.VK_SPACE);
        player.update(world, input);
        press(input, KeyEvent.VK_SPACE);
        player.update(world, input); // ground jump
        float vyAfterGround = player.vy;
        player.update(world, input); // still holding Space: gravity slows vy, NO double jump
        assert player.vy > vyAfterGround : "Giữ phím nhảy không được kích hoạt nhảy đôi";
        // Fresh rising edge in mid-air triggers double jump (-9.5 + gravity)
        release(input, KeyEvent.VK_SPACE);
        player.update(world, input);
        press(input, KeyEvent.VK_SPACE);
        player.update(world, input);
        assert player.vy < -8.0f : "Nhấn mới trên không phải kích hoạt nhảy đôi";
        // Second mid-air press does nothing until landing
        release(input, KeyEvent.VK_SPACE);
        player.update(world, input);
        float vyBeforeSecond = player.vy;
        press(input, KeyEvent.VK_SPACE);
        player.update(world, input);
        assert player.vy > vyBeforeSecond : "Chỉ được nhảy đôi 1 lần mỗi lần rời đất";
        release(input, KeyEvent.VK_SPACE);
        for (int t = 0; t < 100 && !player.onGround(); t++) player.update(world, input);
        assert player.onGround();

        player.inventory().setAccessorySlot(1, Lootable.ITEM_BLIZZARD_IN_BOTTLE);
        press(input, KeyEvent.VK_SPACE);
        player.update(world, input);
        for (int jump = 0; jump < 3; jump++) {
            release(input, KeyEvent.VK_SPACE);
            for (int t = 0; t < 5; t++) player.update(world, input);
            float beforeJump = player.vy;
            press(input, KeyEvent.VK_SPACE);
            player.update(world, input);
            assert jump < 2 ? player.vy < beforeJump : player.vy > beforeJump;
        }
        release(input, KeyEvent.VK_SPACE);
        for (int t = 0; t < 100 && !player.onGround(); t++) player.update(world, input);
        assert player.onGround();

        // 4. Band of Regeneration heals +1 HP after 90 ticks
        player.inventory().setAccessorySlot(2, Lootable.ITEM_BAND_OF_REGEN);
        player.takeDamage(20, 0f, 0f);
        int damagedHp = player.hp();
        for (int t = 0; t < 90; t++) player.update(world, input);
        assert player.hp() == damagedHp + 1;

        // 5. Review Focus #2: Grappling hook latches thin 1-tile wall, pulls player, releases on Jump or broken anchor or knockback
        int wallX = cx + 6;
        int wallY = Math.min(sy - 2, world.surfaceY(wallX) - 1);
        for (int y = world.surfaceY(wallX) - 1; y >= wallY; y--) {
            assert world.placeBlock(wallX, y, StoneBlock.ID, player);
        }
        player.pickupItem(Lootable.ITEM_GRAPPLING_HOOK, 1, 1);
        player.setAim((wallX + 0.5f) * World.TILE_SIZE, (wallY + 0.5f) * World.TILE_SIZE);
        press(input, KeyEvent.VK_F);
        player.update(world, input);
        assert player.isHookActive();
        release(input, KeyEvent.VK_F);
        for (int t = 0; t < 20 && !player.isHookLatched(); t++) player.update(world, input);
        assert player.isHookLatched() : "Móc neo phải bám được khối tường dày 1 ô (không xuyên qua)";
        float startDist = Math.abs(player.centerX() - player.hookX());
        for (int t = 0; t < 5; t++) player.update(world, input);
        assert Math.abs(player.centerX() - player.hookX()) < startDist : "Móc neo phải kéo người chơi tới gần";

        // Breaking anchored tile releases hook immediately
        world.mineBlock(wallX, wallY, 100);
        player.update(world, input);
        assert !player.isHookActive() : "Phá khối neo phải nhả móc ngay";

        // Jump press while latched releases with jump boost; knockback also releases
        assert world.placeBlock(wallX, wallY, StoneBlock.ID, player);
        player.shootHook(world);
        for (int t = 0; t < 20 && !player.isHookLatched(); t++) player.update(world, input);
        assert player.isHookLatched();
        press(input, KeyEvent.VK_SPACE);
        player.update(world, input);
        assert !player.isHookActive() && player.vy < -9.0f;
        release(input, KeyEvent.VK_SPACE);
        assert player.shootHook(world) && player.isHookActive();
        assert player.takeDamage(1, -4f, 0f);
        assert !player.isHookActive() : "Đẩy lùi phải nhả móc ngay";
        verifyJumpOnLatch(world, wallX, wallY);
    }

    private static void verifyJumpOnLatch(World world, int wallX, int wallY) {
        Player player = new Player(world);
        InputHandler input = new InputHandler();
        player.inventory().setAccessorySlot(0, Lootable.ITEM_CLOUD_IN_BOTTLE);
        player.setBagSlot(4, Lootable.ITEM_GRAPPLING_HOOK, 1);
        int[] doubleJumps = {0};
        world.setEventListener(new World.EventListener() {
            @Override
            public void onDoubleJump(float x, float y) { doubleJumps[0]++; }
        });
        press(input, KeyEvent.VK_SPACE);
        player.update(world, input);
        release(input, KeyEvent.VK_SPACE);
        player.update(world, input);
        press(input, KeyEvent.VK_SPACE);
        player.update(world, input);
        assert doubleJumps[0] == 1;
        release(input, KeyEvent.VK_SPACE);
        player.update(world, input);

        float wallLeft = wallX * World.TILE_SIZE;
        player.resetBody(wallLeft - player.width(), (wallY + 0.5f) * World.TILE_SIZE - player.height() / 2f);
        player.setAim(wallLeft + 16f, player.centerY());
        assert player.shootHook(world);
        press(input, KeyEvent.VK_SPACE);
        player.update(world, input);
        assert !player.isHookActive() && player.vy < -9.0f;
        release(input, KeyEvent.VK_SPACE);
        player.update(world, input);
        press(input, KeyEvent.VK_SPACE);
        player.update(world, input);
        assert doubleJumps[0] == 2 : "Bám và nhảy khỏi móc cùng tick phải nạp lại nhảy đôi";
    }
}
