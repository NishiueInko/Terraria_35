package core;

import client.AudioManager;
import java.awt.EventQueue;
import java.awt.GraphicsEnvironment;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.lang.reflect.InvocationTargetException;
import javax.swing.JFrame;

/** Khởi tạo cửa sổ trên EDT và dành luồng gọi cho vòng lặp trò chơi. */
public final class Main {
    /** Điểm vào tĩnh không cần khởi tạo đối tượng. */
    private Main() {}d

    /** Tạo bộ đệm sau khi Canvas có peer, rồi chạy tới khi cửa sổ đóng. */
    public static void main(String[] args) throws InvocationTargetException, InterruptedException {
        if (GraphicsEnvironment.isHeadless()) {
            System.err.println("Terraria 35 cần một phiên đồ họa để mở cửa sổ.");
            return;
        }
        AudioManager audio = new AudioManager();
        GameEngine engine = new GameEngine(audio);
        JFrame[] window = new JFrame[1];
        EventQueue.invokeAndWait(() -> window[0] = openWindow(engine, audio));
        audio.start();
        try {
            engine.run(window[0]);
        } finally {
            audio.stop();
            EventQueue.invokeLater(window[0]::dispose);
        }
    }

    /** Căn giữa cửa sổ và cấp đúng ba bộ đệm sau khi hiển thị. */
    private static JFrame openWindow(GameEngine engine, AudioManager audio) {
        JFrame frame = new JFrame(GameEngine.TITLE);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setIgnoreRepaint(true);
        frame.setResizable(false);
        frame.add(engine);
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.addWindowListener(new WindowAdapter() {
            /** Dừng công việc nền ngay khi cửa sổ nhận lệnh đóng. */
            @Override
            public void windowClosing(WindowEvent event) {
                engine.stop();
                audio.stop();
            }
        });
        frame.setVisible(true);
        engine.createBufferStrategy(3);
        engine.requestFocusInWindow();
        return frame;
    }
}
