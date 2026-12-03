package core;

import client.InputHandler;
import client.WorldRenderer;
import java.awt.Canvas;
import java.awt.Component;
import java.awt.Graphics2D;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import world.World;

/** Kiểm thử bật/tắt toàn màn hình qua phím F11, Alt+Enter, nút Menu/Pause và quy đổi chuột khi phóng to. */
public final class FullscreenToggleTest {
    private FullscreenToggleTest() {}

    public static void main(String[] args) throws Exception {
        testInputHandlerHotkeys();
        testRendererHitboxes();
        testEngineToggleAndScaledMouse();
        System.out.println("FullscreenToggleTest PASS");
    }

    private static void testInputHandlerHotkeys() {
        InputHandler input = new InputHandler();
        Component dummy = new Canvas();

        assert !input.consumeFullscreenToggle();

        // F11 kích hoạt một lần duy nhất cho tới khi nhả phím.
        input.keyPressed(new KeyEvent(dummy, KeyEvent.KEY_PRESSED, 0, 0, KeyEvent.VK_F11, KeyEvent.CHAR_UNDEFINED));
        input.keyPressed(new KeyEvent(dummy, KeyEvent.KEY_PRESSED, 0, 0, KeyEvent.VK_F11, KeyEvent.CHAR_UNDEFINED));
        assert input.consumeFullscreenToggle();
        assert !input.consumeFullscreenToggle();
        input.keyReleased(new KeyEvent(dummy, KeyEvent.KEY_RELEASED, 0, 0, KeyEvent.VK_F11, KeyEvent.CHAR_UNDEFINED));

        // Alt+Enter cũng bật/tắt toàn màn hình, còn Enter thường thì không.
        input.keyPressed(new KeyEvent(dummy, KeyEvent.KEY_PRESSED, 0, 0, KeyEvent.VK_ENTER, '\n'));
        assert !input.consumeFullscreenToggle();
        input.keyReleased(new KeyEvent(dummy, KeyEvent.KEY_RELEASED, 0, 0, KeyEvent.VK_ENTER, '\n'));

        input.keyPressed(new KeyEvent(dummy, KeyEvent.KEY_PRESSED, 0, InputEvent.ALT_DOWN_MASK, KeyEvent.VK_ENTER, '\n'));
        assert input.consumeFullscreenToggle();
        assert !input.consumeFullscreenToggle();
        input.keyReleased(new KeyEvent(dummy, KeyEvent.KEY_RELEASED, 0, 0, KeyEvent.VK_ENTER, '\n'));

        input.keyPressed(new KeyEvent(dummy, KeyEvent.KEY_PRESSED, 0, 0, KeyEvent.VK_F11, KeyEvent.CHAR_UNDEFINED));
        input.clear();
        assert !input.consumeFullscreenToggle();
    }

    private static void testRendererHitboxes() {
        assert WorldRenderer.menuButtonAt(640, 360) == 0;
        assert WorldRenderer.menuButtonAt(640, 424) == 1;
        assert WorldRenderer.menuButtonAt(640, 488) == 2;
        assert WorldRenderer.menuButtonAt(640, 552) == 3;
        assert WorldRenderer.menuButtonAt(10, 10) == -1;

        assert WorldRenderer.isPauseFullscreenButton(640, 628);
        assert !WorldRenderer.isPauseFullscreenButton(640, 300);
        assert !WorldRenderer.isPauseFullscreenButton(10, 10);
    }

    private static void testEngineToggleAndScaledMouse() throws Exception {
        GameEngine engine = new GameEngine();
        Method update = GameEngine.class.getDeclaredMethod("update");
        update.setAccessible(true);
        InputHandler input = (InputHandler) field(engine, "input");
        WorldRenderer renderer = (WorldRenderer) field(engine, "renderer");
        World world = (World) field(engine, "world");

        assert !engine.isFullscreen();

        // F11 trong PLAYING.
        key(input, engine, KeyEvent.VK_F11);
        update.invoke(engine);
        assert engine.isFullscreen();

        // Mở Pause Menu bằng ESC và bấm nút Toàn màn hình ở màn hình 1920x1080 (tỉ lệ 1.5x).
        key(input, engine, KeyEvent.VK_ESCAPE);
        update.invoke(engine);
        assert field(engine, "state").toString().equals("PAUSED");

        engine.setSize(1920, 1080);
        click(input, engine, 960, 942); // (640, 628) * 1.5
        update.invoke(engine);
        assert !engine.isFullscreen();

        // Mở rộng tỉ lệ 16:10 (1920x1200 -> scale 1.5, offsetY = 60) và click nút Toàn màn hình lại.
        engine.setSize(1920, 1200);
        click(input, engine, 960, 60 + 942);
        update.invoke(engine);
        assert engine.isFullscreen();

        // Vẽ Menu và Pause ở cả hai trạng thái để đảm bảo không phát sinh lỗi đồ họa.
        BufferedImage surface = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = surface.createGraphics();
        try {
            renderer.renderMenu(g, world, true, 640, 552, true);
            renderer.renderPause(g, 640, 628, 0, 1f, 1f, true);
        } finally {
            g.dispose();
        }
    }

    private static Object field(GameEngine engine, String name) throws ReflectiveOperationException {
        Field f = GameEngine.class.getDeclaredField(name);
        f.setAccessible(true);
        return f.get(engine);
    }

    private static void key(InputHandler input, Component comp, int code) {
        input.keyPressed(new KeyEvent(comp, KeyEvent.KEY_PRESSED, 0, 0, code, KeyEvent.CHAR_UNDEFINED));
        input.keyReleased(new KeyEvent(comp, KeyEvent.KEY_RELEASED, 0, 0, code, KeyEvent.CHAR_UNDEFINED));
    }

    private static void click(InputHandler input, Component comp, int x, int y) {
        input.mousePressed(new MouseEvent(comp, MouseEvent.MOUSE_PRESSED, 0, 0, x, y, 1, false, MouseEvent.BUTTON1));
        input.mouseReleased(new MouseEvent(comp, MouseEvent.MOUSE_RELEASED, 0, 0, x, y, 1, false, MouseEvent.BUTTON1));
    }
}
