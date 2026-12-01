package zuk.test;

import javax.swing.*;
import java.awt.*;
import java.awt.event.InputEvent;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

public class AutoClicker {

    private static final int INTERVAL_MS = 5000;   // 点击间隔
    private static final int GAP = 10;             // 按钮与鼠标间距
    private static final AtomicBoolean running = new AtomicBoolean(true); // true=自动中，false=暂停
    private static ScheduledExecutorService scheduler;
    private static JWindow hintWindow;
    private static JButton toggleBtn;

    public static void main(String[] args) throws Exception {
        Robot robot = new Robot();

        // 1. 创建悬浮按钮
        SwingUtilities.invokeAndWait(() -> {
            toggleBtn = new JButton("取消");
            toggleBtn.setFont(new Font("微软雅黑", Font.BOLD, 14));
            toggleBtn.setBackground(new Color(200, 30, 30));
            toggleBtn.setForeground(Color.WHITE);
            toggleBtn.setFocusPainted(false);
            toggleBtn.setMargin(new Insets(4, 14, 4, 14));
            toggleBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            toggleBtn.addActionListener(e -> toggleState());

            hintWindow = new JWindow();
            hintWindow.getContentPane().add(toggleBtn);
            hintWindow.pack();
            hintWindow.setAlwaysOnTop(true);
            hintWindow.setFocusableWindowState(false);
            hintWindow.setVisible(true);
        });

        // 2. 定时任务：仅运行中才跟随鼠标 + 点击
        scheduler = Executors.newSingleThreadScheduledExecutor();
        scheduler.scheduleAtFixedRate(() -> {
            if (!running.get()) return;   // 暂停：不跟随、不点击，按钮停在原地

            moveAboveMouse();             // 仅运行时才跟随

            robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
            robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
            System.out.println("左键点击于 " + java.time.LocalTime.now());
        }, 0, INTERVAL_MS, TimeUnit.MILLISECONDS);

        System.out.println("开始：每 " + INTERVAL_MS / 1000 + " 秒左键一次；点击按钮暂停/继续。");
    }

    /** 切换 运行/暂停 状态 */
    private static void toggleState() {
        boolean wasRunning = running.getAndSet(!running.get());
        if (wasRunning) {
            // 运行 -> 暂停：按钮留在当前位置不再跟随
            System.out.println("已暂停自动点击，按钮固定。");
            SwingUtilities.invokeLater(() -> {
                toggleBtn.setText("继续");
                toggleBtn.setBackground(new Color(30, 140, 60)); // 绿
            });
        } else {
            // 暂停 -> 运行：立即跟随鼠标并更新外观
            System.out.println("已恢复自动点击，按钮重新跟随鼠标。");
            SwingUtilities.invokeLater(() -> {
                toggleBtn.setText("取消");
                toggleBtn.setBackground(new Color(200, 30, 30)); // 红
            });
            moveAboveMouse();  // 恢复时立刻贴合鼠标位置，避免等下一个周期
        }
    }

    /** 把按钮放到鼠标正上方（水平居中），贴顶翻下方 */
    private static void moveAboveMouse() {
        Point p = MouseInfo.getPointerInfo().getLocation();
        SwingUtilities.invokeLater(() -> {
            if (hintWindow == null) return;
            Dimension size = hintWindow.getSize();
            int x = p.x - size.width / 2;
            int y = p.y - size.height - GAP;

            if (y < 0) y = p.y + GAP + 10;

            Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
            if (x < 0) x = 0;
            if (x + size.width > screen.width) x = screen.width - size.width;

            hintWindow.setLocation(x, y);
        });
    }
}