package client;

import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Arrays;
import world.block.GrassBlock;

/** Chuyển sự kiện AWT trên EDT thành ảnh chụp trạng thái cho game loop. */
public final class InputHandler extends MouseAdapter implements KeyListener, FocusListener {
    /** Đủ chỉ số cho toàn bộ phím dùng trong gameplay. */
    private static final int KEY_COUNT = 256;

    private final boolean[] keys = new boolean[KEY_COUNT];
    private int mouseX = -1, mouseY = -1;
    private boolean left, right, leftPressed, rightPressed;
    private byte selected = GrassBlock.ID;

    /** Tạo vùng lưu trạng thái độc lập cho mỗi cửa sổ. */
    public InputHandler() {}

    /** Ghi trạng thái phím và giữ lựa chọn kể cả khi nhấn rồi thả giữa hai tick. */
    @Override
    public synchronized void keyPressed(KeyEvent event) {
        int code = event.getKeyCode();
        if (code >= 0 && code < keys.length) {
            keys[code] = true;
        }
        if (code >= KeyEvent.VK_1 && code <= KeyEvent.VK_3) {
            selected = (byte) (code - KeyEvent.VK_0);
        }
    }

    /** Bỏ cờ của phím đã nhả. */
    @Override
    public synchronized void keyReleased(KeyEvent event) {
        int code = event.getKeyCode();
        if (code >= 0 && code < keys.length) {
            keys[code] = false;
        }
    }

    /** Bỏ qua sự kiện văn bản vì điều khiển dùng mã phím. */
    @Override
    public void keyTyped(KeyEvent event) {}

    /** Cập nhật cả cờ giữ và xung nhấn để giữ được các lượt bấm nhanh. */
    @Override
    public synchronized void mousePressed(MouseEvent event) {
        mouseMoved(event);
        if (event.getButton() == MouseEvent.BUTTON1) {
            left = true;
            leftPressed = true;
        } else if (event.getButton() == MouseEvent.BUTTON3) {
            right = true;
            rightPressed = true;
        }
    }

    /** Cập nhật vị trí cuối và bỏ cờ giữ của nút đã nhả. */
    @Override
    public synchronized void mouseReleased(MouseEvent event) {
        mouseMoved(event);
        if (event.getButton() == MouseEvent.BUTTON1) {
            left = false;
        } else if (event.getButton() == MouseEvent.BUTTON3) {
            right = false;
        }
    }

    /** Cập nhật cả hai tọa độ trong cùng vùng khóa. */
    @Override
    public synchronized void mouseMoved(MouseEvent event) {
        mouseX = event.getX();
        mouseY = event.getY();
    }

    /** Tiếp tục bám con trỏ khi người chơi kéo chuột. */
    @Override
    public void mouseDragged(MouseEvent event) { mouseMoved(event); }

    /** Cập nhật ngay khi chuột quay vào vùng vẽ. */
    @Override
    public void mouseEntered(MouseEvent event) { mouseMoved(event); }

    /** Đánh dấu chuột đã rời vùng vẽ. */
    @Override
    public synchronized void mouseExited(MouseEvent event) {
        mouseX = -1;
        mouseY = -1;
        leftPressed = false;
        rightPressed = false;
    }

    /** Trả hoành độ chuột trong vùng vẽ. */
    public synchronized int mouseX() { return mouseX; }

    /** Trả tung độ chuột trong vùng vẽ. */
    public synchronized int mouseY() { return mouseY; }

    /** Đọc trạng thái chuột trái và tiêu thụ xung nhấn một lần. */
    public synchronized boolean mine() {
        boolean active = left || leftPressed;
        leftPressed = false;
        return active;
    }

    /** Đọc trạng thái chuột phải và tiêu thụ xung nhấn một lần. */
    public synchronized boolean place() {
        boolean active = right || rightPressed;
        rightPressed = false;
        return active;
    }

    /** Đọc cờ giữ của phím điều khiển. */
    public synchronized boolean down(int key) { return keys[key]; }

    /** Trả lựa chọn gần nhất của người chơi. */
    public synchronized byte selectedBlock() { return selected; }

    /** Xóa trạng thái điều khiển để tránh kẹt phím khi mất tiêu điểm. */
    public synchronized void clear() {
        Arrays.fill(keys, false);
        left = false;
        right = false;
        leftPressed = false;
        rightPressed = false;
        mouseX = -1;
        mouseY = -1;
    }

    /** Không suy đoán trạng thái phím khi lấy lại tiêu điểm. */
    @Override
    public void focusGained(FocusEvent event) {}

    /** Bỏ các cờ có thể không nhận được sự kiện nhả. */
    @Override
    public void focusLost(FocusEvent event) { clear(); }
}
