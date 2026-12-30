package demo;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;

/**
 * 纯 JDK Swing 弹窗动画对比演示（零外部依赖）
 * 运行方式（JDK 11+）:
 *   java SwingDialogAnimationDemo.java
 */
public class SwingDialogAnimationDemo {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
            }

            JFrame frame = new JFrame("Swing Dialog Animation Demo");
            frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
            frame.setSize(720, 460);
            frame.setLocationRelativeTo(null);

            JPanel root = new JPanel(new GridBagLayout());
            root.setBackground(new Color(0xF5F6F8));

            JPanel btnBar = new JPanel(new GridLayout(3, 1, 0, 14));
            btnBar.setOpaque(false);

            JButton btn1 = new JButton("1. GlassPane 缩放淡入（仿 macOS 弹窗 / swing-modal-dialog 原理）");
            JButton btn2 = new JButton("2. 原生 JDialog 淡入 + 上浮（独立 OS 窗口）");
            JButton btn3 = new JButton("3. 仿 macOS Dock 从按钮位置缩放弹出 & 缩回");

            Dimension btnSize = new Dimension(460, 42);
            btn1.setPreferredSize(btnSize);
            btn2.setPreferredSize(btnSize);
            btn3.setPreferredSize(btnSize);

            btn1.addActionListener(e -> showGlassPaneScaleDialog(frame, null));
            btn2.addActionListener(e -> showNativeFadeSlideDialog(frame));
            btn3.addActionListener(e -> showGlassPaneScaleDialog(frame, btn3));

            btnBar.add(btn1);
            btnBar.add(btn2);
            btnBar.add(btn3);
            root.add(btnBar);

            frame.setContentPane(root);
            frame.setVisible(true);
        });
    }

    /**
     * 方案 1 & 3：基于 GlassPane 的离屏截图缩放动画
     * - sourceComponent == null: 居中弹性缩放淡入（类似 macOS 现代弹窗）
     * - sourceComponent != null: 从触发按钮位置飞出缩放（仿 macOS Dock 弹出与收回）
     */
    private static void showGlassPaneScaleDialog(JFrame owner, JComponent sourceComponent) {
        JPanel dialogCard = createDemoCard(
                sourceComponent == null ? "GlassPane 缩放弹出" : "仿 macOS Dock 弹出",
                sourceComponent == null
                        ? "使用离屏截图 + ease-out-back 缓动，动画结束后无缝切换为真实组件。"
                        : "从你点击的按钮坐标缩放飞出，关闭时会沿着原路径缩回按钮位置。"
        );
        dialogCard.setSize(dialogCard.getPreferredSize());
        dialogCard.doLayout();

        // 计算起点（屏幕居中 或 触发按钮中心）
        Point originInOwner = null;
        if (sourceComponent != null) {
            Point p = SwingUtilities.convertPoint(
                    sourceComponent,
                    sourceComponent.getWidth() / 2,
                    sourceComponent.getHeight() / 2,
                    owner.getLayeredPane()
            );
            originInOwner = p;
        }

        AnimatedGlassOverlay overlay = new AnimatedGlassOverlay(owner, dialogCard, originInOwner);
        // 绑定卡片内关闭按钮
        JButton closeBtn = (JButton) dialogCard.getClientProperty("closeButton");
        closeBtn.addActionListener(e -> overlay.closeAnimated());

        overlay.openAnimated();
    }

    /**
     * 方案 2：原生 JDialog 淡入 + 轻微上浮（独立 OS 窗口，可拖出主窗口）
     */
    private static void showNativeFadeSlideDialog(JFrame owner) {
        JDialog dialog = new JDialog(owner, true);
        dialog.setUndecorated(true);

        JPanel card = createDemoCard(
                "原生 JDialog 淡入 + 上浮",
                "真正的独立 JDialog 窗口，使用 Timer 同步驱动 setOpacity 和 setLocation。"
        );
        JButton closeBtn = (JButton) card.getClientProperty("closeButton");

        dialog.setContentPane(card);
        dialog.pack();
        dialog.setLocationRelativeTo(owner);

        Point targetLoc = dialog.getLocation();
        int slideOffset = 20;
        boolean supportsTranslucency = isTranslucencySupported(owner);

        if (supportsTranslucency) {
            dialog.setOpacity(0f);
        }
        dialog.setLocation(targetLoc.x, targetLoc.y + slideOffset);

        // 打开动画（必须在 modal dialog.setVisible(true) 之前启动 Timer）
        long startTime = System.nanoTime();
        int durationMs = 180;
        Timer openTimer = new Timer(8, null);
        openTimer.addActionListener(e -> {
            float t = Math.min(1f, (System.nanoTime() - startTime) / (durationMs * 1_000_000f));
            float eased = easeOutCubic(t);
            if (supportsTranslucency) {
                dialog.setOpacity(eased);
            }
            int y = Math.round(targetLoc.y + slideOffset * (1f - eased));
            dialog.setLocation(targetLoc.x, y);
            if (t >= 1f) {
                openTimer.stop();
            }
        });

        closeBtn.addActionListener(e -> {
            openTimer.stop();
            if (!supportsTranslucency) {
                dialog.dispose();
                return;
            }
            long closeStart = System.nanoTime();
            int closeDurationMs = 130;
            Timer closeTimer = new Timer(8, null);
            closeTimer.addActionListener(ev -> {
                float t = Math.min(1f, (System.nanoTime() - closeStart) / (closeDurationMs * 1_000_000f));
                float eased = easeOutCubic(t);
                dialog.setOpacity(Math.max(0f, 1f - eased));
                dialog.setLocation(targetLoc.x, Math.round(targetLoc.y + 12 * eased));
                if (t >= 1f) {
                    closeTimer.stop();
                    dialog.dispose();
                }
            });
            closeTimer.start();
        });

        openTimer.start();
        dialog.setVisible(true);
    }

    private static JPanel createDemoCard(String title, String message) {
        JPanel card = new JPanel(new BorderLayout(0, 12)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Color.WHITE);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 14, 14));
                g2.setColor(new Color(0xD8DCE3));
                g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1f, getHeight() - 1f, 14, 14));
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(20, 24, 18, 24));
        card.setPreferredSize(new Dimension(380, 170));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 16f));
        card.add(titleLabel, BorderLayout.NORTH);

        JLabel msgLabel = new JLabel("<html><body style='width:310px'>" + message + "</body></html>");
        msgLabel.setForeground(new Color(0x4A5568));
        card.add(msgLabel, BorderLayout.CENTER);

        JButton okBtn = new JButton("确定 / 关闭");
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        footer.setOpaque(false);
        footer.add(okBtn);
        card.add(footer, BorderLayout.SOUTH);

        card.putClientProperty("closeButton", okBtn);
        return card;
    }

    private static boolean isTranslucencySupported(Window w) {
        try {
            GraphicsConfiguration gc = w.getGraphicsConfiguration();
            if (gc == null) {
                return false;
            }
            return gc.getDevice().isWindowTranslucencySupported(GraphicsDevice.WindowTranslucency.TRANSLUCENT);
        } catch (Exception e) {
            return false;
        }
    }

    private static float easeOutCubic(float t) {
        float p = 1f - t;
        return 1f - p * p * p;
    }

    private static float easeOutBack(float t) {
        float c1 = 1.15f;
        float c3 = c1 + 1f;
        float p = t - 1f;
        return 1f + c3 * p * p * p + c1 * p * p;
    }

    /**
     * 覆盖在 JFrame GlassPane 上的轻量级动画弹窗容器
     */
    private static class AnimatedGlassOverlay extends JComponent {
        private final JFrame owner;
        private final JPanel contentCard;
        private final Point originPoint;
        private final Component previousGlassPane;

        private BufferedImage snapshot;
        private float progress = 0f;
        private boolean animating = true;
        private boolean closing = false;
        private Timer timer;

        AnimatedGlassOverlay(JFrame owner, JPanel contentCard, Point originPoint) {
            this.owner = owner;
            this.contentCard = contentCard;
            this.originPoint = originPoint;
            this.previousGlassPane = owner.getGlassPane();

            setOpaque(false);
            setLayout(null);

            // 拦截底层点击（点击遮罩关闭）
            addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    if (!animating && !contentCard.getBounds().contains(e.getPoint())) {
                        closeAnimated();
                    }
                }
            });
        }

        void openAnimated() {
            snapshot = captureSnapshot(contentCard);
            owner.setGlassPane(this);
            setVisible(true);

            long start = System.nanoTime();
            int durationMs = originPoint == null ? 210 : 250;
            timer = new Timer(8, e -> {
                float t = Math.min(1f, (System.nanoTime() - start) / (durationMs * 1_000_000f));
                progress = t;
                repaint();
                if (t >= 1f) {
                    timer.stop();
                    animating = false;
                    // 动画结束，放入真实可交互组件
                    int x = (getWidth() - contentCard.getWidth()) / 2;
                    int y = (getHeight() - contentCard.getHeight()) / 2;
                    contentCard.setBounds(x, y, contentCard.getWidth(), contentCard.getHeight());
                    add(contentCard);
                    revalidate();
                    repaint();
                }
            });
            timer.start();
        }

        void closeAnimated() {
            if (closing) {
                return;
            }
            closing = true;
            if (timer != null) {
                timer.stop();
            }
            snapshot = captureSnapshot(contentCard);
            remove(contentCard);
            animating = true;

            long start = System.nanoTime();
            int durationMs = originPoint == null ? 150 : 200;
            timer = new Timer(8, e -> {
                float t = Math.min(1f, (System.nanoTime() - start) / (durationMs * 1_000_000f));
                progress = 1f - t;
                repaint();
                if (t >= 1f) {
                    timer.stop();
                    setVisible(false);
                    owner.setGlassPane(previousGlassPane);
                }
            });
            timer.start();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

            float backdropAlpha = animating ? 0.32f * Math.max(0f, Math.min(1f, progress)) : 0.32f;
            g2.setColor(new Color(0, 0, 0, Math.round(backdropAlpha * 255)));
            g2.fillRect(0, 0, getWidth(), getHeight());

            if (animating && snapshot != null) {
                float eased = closing ? easeOutCubic(progress) : (originPoint == null ? easeOutBack(progress) : easeOutCubic(progress));
                float alpha = Math.max(0f, Math.min(1f, progress));
                float minScale = originPoint == null ? 0.85f : 0.12f;
                float scale = minScale + (1f - minScale) * eased;

                double targetCx = getWidth() / 2.0;
                double targetCy = getHeight() / 2.0;
                double cx = originPoint == null
                        ? targetCx
                        : originPoint.x + (targetCx - originPoint.x) * eased;
                double cy = originPoint == null
                        ? targetCy + (1f - eased) * 14.0
                        : originPoint.y + (targetCy - originPoint.y) * eased;

                double drawW = contentCard.getWidth() * scale;
                double drawH = contentCard.getHeight() * scale;

                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
                g2.drawImage(
                        snapshot,
                        (int) Math.round(cx - drawW / 2.0),
                        (int) Math.round(cy - drawH / 2.0),
                        (int) Math.round(drawW),
                        (int) Math.round(drawH),
                        null
                );
            }
            g2.dispose();
        }

        private BufferedImage captureSnapshot(JComponent comp) {
            // 按 2x 离屏渲染，保证 Retina/HiDPI 缩放动画边缘清晰
            int scale = 2;
            BufferedImage img = new BufferedImage(
                    Math.max(1, comp.getWidth() * scale),
                    Math.max(1, comp.getHeight() * scale),
                    BufferedImage.TYPE_INT_ARGB
            );
            Graphics2D g2 = img.createGraphics();
            g2.scale(scale, scale);
            comp.printAll(g2);
            g2.dispose();
            return img;
        }
    }
}