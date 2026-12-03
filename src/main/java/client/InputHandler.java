package client;

import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.event.MouseWheelListener;
import java.util.Arrays;

/** Chuyển sự kiện AWT trên EDT thành ảnh chụp trạng thái cho game loop. */
public final class InputHandler extends MouseAdapter implements KeyListener, FocusListener, MouseWheelListener {
    /** Đủ chỉ số cho toàn bộ phím dùng trong gameplay. */
    private static final int KEY_COUNT = 256;

    private final boolean[] keys = new boolean[KEY_COUNT];
    private int mouseX = -1, mouseY = -1, selectedSlot;
    private int leftPressX, leftPressY, leftReleaseX, leftReleaseY, rightPressX, rightPressY, wheelDelta;
    private boolean left, leftPressed, leftClicked, leftReleased, shiftAtLeftPress, rightClicked, escapePressed;
    private boolean hookPressed, fullscreenTogglePressed;
    private boolean craftOpen, inventoryOpen, mapOpen;

    /** Tạo vùng lưu trạng thái độc lập cho mỗi cửa sổ. */
    public InputHandler() {}

    /** Ghi trạng thái phím, chọn ô hotbar 0..8 và bật/tắt các bảng bằng phím E/C. */
    @Override
    public synchronized void keyPressed(KeyEvent event) {
        int code = event.getKeyCode();
        boolean wasDown = code >= 0 && code < keys.length && keys[code];
        if (code >= 0 && code < keys.length) {
            keys[code] = true;
        }
        if (code >= KeyEvent.VK_1 && code <= KeyEvent.VK_9) {
            selectedSlot = code - KeyEvent.VK_1;
        } else if (code == KeyEvent.VK_C && !wasDown) {
            craftOpen = !craftOpen;
        } else if (code == KeyEvent.VK_E && !wasDown) {
            inventoryOpen = !inventoryOpen;
        } else if (code == KeyEvent.VK_M && !wasDown) {
            mapOpen = !mapOpen;
        } else if (code == KeyEvent.VK_ESCAPE && !wasDown) {
            escapePressed = true;
        } else if (code == KeyEvent.VK_F && !wasDown) {
            hookPressed = true;
        } else if ((code == KeyEvent.VK_F11 || (code == KeyEvent.VK_ENTER && event.isAltDown())) && !wasDown) {
            fullscreenTogglePressed = true;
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

    /** Cập nhật cờ giữ, xung dùng đồ, xung click trái và xung click phải. */
    @Override
    public synchronized void mousePressed(MouseEvent event) {
        mouseMoved(event);
        if (event.getButton() == MouseEvent.BUTTON1) {
            left = true;
            leftPressed = true;
            leftClicked = true;
            // Tọa độ nhả còn chờ của lần nhấn trước không thuộc thao tác mới.
            leftReleased = false;
            leftPressX = event.getX();
            leftPressY = event.getY();
            shiftAtLeftPress = event.isShiftDown() || isShiftDown();
        } else if (event.getButton() == MouseEvent.BUTTON3) {
            rightClicked = true;
            rightPressX = event.getX();
            rightPressY = event.getY();
        }
    }

    /** Cập nhật vị trí cuối và bỏ cờ giữ khi nhả chuột trái. */
    @Override
    public synchronized void mouseReleased(MouseEvent event) {
        mouseMoved(event);
        if (event.getButton() == MouseEvent.BUTTON1) {
            left = false;
            leftReleased = true;
            leftReleaseX = event.getX();
            leftReleaseY = event.getY();
        }
    }

    /** Cộng các nấc cuộn nhận được trước lần cập nhật tiếp theo. */
    @Override
    public synchronized void mouseWheelMoved(MouseWheelEvent event) {
        mouseMoved(event);
        wheelDelta += event.getWheelRotation();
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
    }

    /** Trả hoành độ chuột trong vùng vẽ. */
    public synchronized int mouseX() { return mouseX; }

    /** Trả tung độ chuột trong vùng vẽ. */
    public synchronized int mouseY() { return mouseY; }

    /** Trả hoành độ lúc nhấn chuột trái, độc lập với lần di chuyển sau đó. */
    public synchronized int leftPressX() { return leftPressX; }
    /** Trả tung độ lúc nhấn chuột trái. */
    public synchronized int leftPressY() { return leftPressY; }
    /** Trả trạng thái Shift tại lúc nhấn chuột trái. */
    public synchronized boolean shiftAtLeftPress() { return shiftAtLeftPress; }

    /** Trả hoành độ lúc nhả chuột trái để hoàn tất kéo/thả. */
    public synchronized int leftReleaseX() { return leftReleaseX; }
    /** Trả tung độ lúc nhả chuột trái. */
    public synchronized int leftReleaseY() { return leftReleaseY; }

    /** Trả hoành độ lúc nhấn chuột phải. */
    public synchronized int rightPressX() { return rightPressX; }
    /** Trả tung độ lúc nhấn chuột phải. */
    public synchronized int rightPressY() { return rightPressY; }

    /** Đọc trạng thái chuột trái để dùng vật phẩm và tiêu thụ xung nhấn một lần. */
    public synchronized boolean useItem() {
        boolean active = left || leftPressed;
        leftPressed = false;
        return active;
    }

    /** Tiêu thụ một cú nhấn chuột trái riêng lẻ cho thao tác click nút/công thức trên UI. */
    public synchronized boolean consumeLeftClick() {
        boolean clicked = leftClicked;
        leftClicked = false;
        return clicked;
    }

    /** Tiêu thụ lần nhả chuột trái gần nhất. */
    public synchronized boolean consumeLeftRelease() {
        boolean released = leftReleased;
        leftReleased = false;
        return released;
    }

    /** Trả số nấc cuộn đã nhận và đặt lại tổng. */
    public synchronized int consumeWheelDelta() {
        int delta = wheelDelta;
        wheelDelta = 0;
        return delta;
    }

    /** Tiêu thụ một cú nhấn chuột phải cho tương tác khối Interactable. */
    public synchronized boolean consumeRightClick() {
        boolean clicked = rightClicked;
        rightClicked = false;
        return clicked;
    }

    /** Tiêu thụ một lần nhấn phím ESC để đóng các bảng đang mở. */
    public synchronized boolean consumeEscape() {
        boolean pressed = escapePressed;
        escapePressed = false;
        return pressed;
    }

    /** Cho biết bảng chế tạo có đang mở hay không (bật/tắt bằng phím C). */
    public synchronized boolean isCraftOpen() { return craftOpen; }

    /** Cập nhật trực tiếp trạng thái mở/đóng bảng chế tạo. */
    public synchronized void setCraftOpen(boolean open) { craftOpen = open; }

    /** Cho biết túi đồ đang mở qua phím E hoặc thao tác mở rương. */
    public synchronized boolean isInventoryOpen() { return inventoryOpen; }

    /** Cập nhật trực tiếp trạng thái mở/đóng túi đồ. */
    public synchronized void setInventoryOpen(boolean open) { inventoryOpen = open; }

    /** Cho biết bản đồ lớn (phím M) có đang mở hay không. */
    public synchronized boolean isMapOpen() { return mapOpen; }

    /** Cập nhật trực tiếp trạng thái mở/đóng bản đồ lớn. */
    public synchronized void setMapOpen(boolean open) { mapOpen = open; }

    /** Đọc trạng thái giữ phím Shift. */
    public synchronized boolean isShiftDown() { return keys[KeyEvent.VK_SHIFT]; }

    /** Đọc cờ giữ của phím điều khiển. */
    public synchronized boolean down(int key) { return keys[key]; }

    /** Trả chỉ số ô hotbar gần nhất được chọn (0..8). */
    public synchronized int selectedSlot() { return selectedSlot; }

    /** Cập nhật trực tiếp chỉ số ô hotbar đang chọn (0..8). */
    public synchronized void setSelectedSlot(int slot) {
        if (slot >= 0 && slot < 9) {
            selectedSlot = slot;
        }
    }

    public synchronized boolean consumeHookPress() {
        boolean pressed = hookPressed;
        hookPressed = false;
        return pressed;
    }

    /** Tiêu thụ một lần nhấn phím F11 hoặc Alt+Enter để bật/tắt toàn màn hình. */
    public synchronized boolean consumeFullscreenToggle() {
        boolean pressed = fullscreenTogglePressed;
        fullscreenTogglePressed = false;
        return pressed;
    }

    /** Xóa trạng thái điều khiển để tránh kẹt phím khi mất tiêu điểm. */
    public synchronized void clear() {
        Arrays.fill(keys, false);
        hookPressed = false;
        fullscreenTogglePressed = false;
        left = false;
        leftPressed = false;
        leftClicked = false;
        leftReleased = false;
        rightClicked = false;
        escapePressed = false;
        wheelDelta = 0;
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
