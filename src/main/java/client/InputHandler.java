package client;

import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Arrays;

/** Chuyển sự kiện AWT trên EDT thành ảnh chụp trạng thái cho game loop. */
public final class InputHandler extends MouseAdapter implements KeyListener, FocusListener {
    /** Đủ chỉ số cho toàn bộ phím dùng trong gameplay. */
    private static final int KEY_COUNT = 256;

    private final boolean[] keys = new boolean[KEY_COUNT];
    private int mouseX = -1, mouseY = -1, selectedSlot;
    private boolean left, leftPressed;

    /** Tạo vùng lưu trạng thái độc lập cho mỗi cửa sổ. */
    public InputHandler() {}

    /** Ghi trạng thái phím và chọn ô hotbar 0..8 qua phím số 1..9. */
    @Override
    public synchronized void keyPressed(KeyEvent event) {
        int code = event.getKeyCode();
        if (code >= 0 && code < keys.length) {
            keys[code] = true;
        }
        if (code >= KeyEvent.VK_1 && code <= KeyEvent.VK_9) {
            selectedSlot = code - KeyEvent.VK_1;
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

    /** Cập nhật cờ giữ và xung nhấn chuột trái để không bỏ sót lượt bấm nhanh. */
    @Override
    public synchronized void mousePressed(MouseEvent event) {
        mouseMoved(event);
        if (event.getButton() == MouseEvent.BUTTON1) {
            left = true;
            leftPressed = true;
        }
    }

    /** Cập nhật vị trí cuối và bỏ cờ giữ khi nhả chuột trái. */
    @Override
    public synchronized void mouseReleased(MouseEvent event) {
        mouseMoved(event);
        if (event.getButton() == MouseEvent.BUTTON1) {
            left = false;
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
    }

    /** Trả hoành độ chuột trong vùng vẽ. */
    public synchronized int mouseX() { return mouseX; }

    /** Trả tung độ chuột trong vùng vẽ. */
    public synchronized int mouseY() { return mouseY; }

    /** Đọc trạng thái chuột trái để dùng vật phẩm và tiêu thụ xung nhấn một lần. */
    public synchronized boolean useItem() {
        boolean active = left || leftPressed;
        leftPressed = false;
        return active;
    }

    /** Đọc cờ giữ của phím điều khiển. */
    public synchronized boolean down(int key) { return keys[key]; }

    /** Trả chỉ số ô hotbar gần nhất được chọn (0..8). */
    public synchronized int selectedSlot() { return selectedSlot; }

    /** Xóa trạng thái điều khiển để tránh kẹt phím khi mất tiêu điểm. */
    public synchronized void clear() {
        Arrays.fill(keys, false);
        left = false;
        leftPressed = false;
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
