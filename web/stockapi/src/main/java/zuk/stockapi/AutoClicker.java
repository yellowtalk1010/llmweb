package zuk.stockapi;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

public class AutoClicker {

    private static final int INTERVAL_MS = 5000;
    private static final int GAP = 10;
    private static final int CLOSE_SIZE = 16;     // 运行态 × 尺寸

    private static final AtomicBoolean running = new AtomicBoolean(true);
    private static final AtomicBoolean userMoved = new AtomicBoolean(false);

    private static ScheduledExecutorService scheduler;
    private static JWindow hintWindow;
    private static JPanel panel;
    private static JButton toggleBtn;
    private static JButton closeBtn;

    /** 基准尺寸：以「取消」按钮为准，两个状态共用 */
    private static int baseW;
    private static int baseH;

    public static void main(String[] args) throws Exception {
        Robot robot = new Robot();

        SwingUtilities.invokeAndWait(() -> {
            toggleBtn = new JButton("取消");
            toggleBtn.setFont(new Font("微软雅黑", Font.BOLD, 14));
            toggleBtn.setBackground(new Color(200, 30, 30));
            toggleBtn.setForeground(Color.WHITE);
            toggleBtn.setFocusPainted(false);
            toggleBtn.setMargin(new Insets(4, 14, 4, 14)); // 统一内边距
            toggleBtn.addActionListener(e -> toggleState());

            closeBtn = new JButton("x");
            closeBtn.setFont(new Font("Arial", Font.BOLD, 14));
            closeBtn.setForeground(Color.WHITE);
            closeBtn.setBackground(new Color(150, 20, 20));
            closeBtn.setBorder(BorderFactory.createEmptyBorder());
            closeBtn.setFocusPainted(false);
            closeBtn.setMargin(new Insets(0, 0, 0, 0));
            closeBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            closeBtn.addActionListener(e -> shutdownAndExit());

            panel = new JPanel(null);
            panel.setOpaque(false);
            panel.add(toggleBtn);
            panel.add(closeBtn);

            hintWindow = new JWindow();
            hintWindow.getContentPane().add(panel);
            hintWindow.setAlwaysOnTop(true);
            hintWindow.setFocusableWindowState(false);

            installDrag(toggleBtn);
            installDrag(closeBtn);

            // 计算基准尺寸（以「取消」按钮为准，此时文字为"取消"）
            toggleBtn.setPreferredSize(null);
            toggleBtn.setSize(toggleBtn.getPreferredSize());
            Dimension base = toggleBtn.getPreferredSize();
            baseW = base.width;
            baseH = base.height;

            layoutForState(true);
            hintWindow.setVisible(true);
        });

        scheduler = Executors.newSingleThreadScheduledExecutor();
        scheduler.scheduleAtFixedRate(() -> {
            if (!running.get()) return;
            if (!userMoved.get()) moveAboveMouse();

            robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
            robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
            System.out.println("左键点击于 " + java.time.LocalTime.now());
        }, 0, INTERVAL_MS, TimeUnit.MILLISECONDS);

        System.out.println("开始：每 " + INTERVAL_MS / 1000 + " 秒左键一次；点击按钮暂停/继续，× 关闭程序。");
    }

    /** 按状态布局，总宽度固定为 baseW，高度固定为 baseH */
    private static void layoutForState(boolean isRunning) {
        SwingUtilities.invokeLater(() -> {
            int w = baseW, h = baseH;

            if (isRunning) {
                // 运行态：取消按钮铺满，× 缩右上角
                toggleBtn.setText("取消");
                toggleBtn.setBackground(new Color(200, 30, 30));

                panel.setPreferredSize(new Dimension(w, h));
                hintWindow.pack();
                panel.setSize(w, h);

                toggleBtn.setBounds(0, 0, w, h);
            } else {
                // 暂停态：继续(绿) + ×(灰) 各占一半，总宽仍为 w
                toggleBtn.setText("C");
                toggleBtn.setBackground(new Color(30, 140, 60));
                closeBtn.setText("X");
                closeBtn.setBackground(new Color(160, 160, 160));
                closeBtn.setForeground(Color.WHITE);

                panel.setPreferredSize(new Dimension(w, h));
                hintWindow.pack();
                panel.setSize(w, h);

                int halfW = w / 2;
                toggleBtn.setBounds(0, 0, halfW, h);
                closeBtn.setBounds(halfW, 0, w - halfW, h);
            }

            if (!userMoved.get()) moveAboveMouse();
        });
    }

    private static void toggleState() {
        boolean wasRunning = running.getAndSet(!running.get());
        System.out.println(wasRunning ? "已暂停自动点击。" : "已恢复自动点击。");
        layoutForState(!wasRunning);
    }

    private static void installDrag(JComponent comp) {
        final Point[] offset = new Point[1];
        final boolean[] dragged = new boolean[1];

        comp.addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                offset[0] = e.getPoint();
                dragged[0] = false;
            }
        });
        comp.addMouseMotionListener(new MouseMotionAdapter() {
            @Override public void mouseDragged(MouseEvent e) {
                if (offset[0] == null) return;
                if (!dragged[0]) {
                    dragged[0] = true;
                    userMoved.set(true);
                }
                Point loc = e.getLocationOnScreen();
                hintWindow.setLocation(loc.x - offset[0].x, loc.y - offset[0].y);
            }
        });
    }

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

    private static void shutdownAndExit() {
        System.out.println("点击 ×，正在关闭程序...");
        if (scheduler != null) scheduler.shutdownNow();
        SwingUtilities.invokeLater(() -> {
            if (hintWindow != null) hintWindow.dispose();
        });
        new Timer(150, ev -> {
            ((Timer) ev.getSource()).stop();
            System.exit(0);
        }).start();
    }
}