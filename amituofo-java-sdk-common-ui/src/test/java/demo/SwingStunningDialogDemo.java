package demo;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;

/**
 * 4 种进阶“惊艳级”纯 Java Swing 弹窗动画演示（零外部依赖）
 * 运行方式（JDK 11+）:
 *   java SwingStunningDialogDemo.java
 *
 * 包含效果：
 *   1. 真·macOS Genie 神奇效果（贝塞尔曲线切片扭曲吸入/吐出）
 *   2. 毛玻璃背景虚化（Frosted Glass Blur）+ 真实弹簧物理（Spring Physics）
 *   3. 3D 透视卡片掀开（3D Perspective Flip + 斜面光影）
 *   4. 圆形涟漪展开（Circular Reveal）
 */
public class SwingStunningDialogDemo {

    private enum Mode {
        GENIE,
        FROSTED_SPRING,
        PERSPECTIVE_3D,
        CIRCULAR_REVEAL
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
            }

            JFrame frame = new JFrame("Swing Stunning Dialog Animations");
            frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
            frame.setSize(820, 520);
            frame.setLocationRelativeTo(null);

            // 带渐变与示例元素的背景，方便看清毛玻璃虚化与透明效果
            JPanel bg = new JPanel(new BorderLayout(0, 16)) {
                @Override
                protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    GradientPaint gp = new GradientPaint(
                            0, 0, new Color(0xEEF2FF),
                            getWidth(), getHeight(), new Color(0xE0F2FE)
                    );
                    g2.setPaint(gp);
                    g2.fillRect(0, 0, getWidth(), getHeight());

                    // 装饰色块，让毛玻璃效果更直观
                    g2.setColor(new Color(0x6366F1, false));
                    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.14f));
                    g2.fillOval(-60, -40, 260, 260);
                    g2.setColor(new Color(0x0EA5E9, false));
                    g2.fillOval(getWidth() - 220, getHeight() - 200, 280, 280);
                    g2.dispose();
                }
            };
            bg.setBorder(new EmptyBorder(28, 36, 28, 36));

            JLabel header = new JLabel("点击下方按钮体验 4 种纯 Java2D 弹窗动画（关闭同样带反向动画）");
            header.setFont(header.getFont().deriveFont(Font.BOLD, 16f));
            header.setForeground(new Color(0x1E293B));
            bg.add(header, BorderLayout.NORTH);

            // 模拟一点主界面内容，凸显毛玻璃背景虚化
            JPanel centerGrid = new JPanel(new GridLayout(2, 2, 16, 16));
            centerGrid.setOpaque(false);

            JButton b1 = createTriggerButton("1. 真·macOS Genie 神奇效果", "贝塞尔曲线 80 切片实时扭曲，从按钮吐出 & 吸回");
            JButton b2 = createTriggerButton("2. 毛玻璃背景 + 弹簧物理", "主窗口实时高斯虚化 + 阻尼弹簧微弹入场");
            JButton b3 = createTriggerButton("3. 3D 透视卡片掀开", "绕顶边做 3D 透视翻折 + 动态斜面光影");
            JButton b4 = createTriggerButton("4. 圆形涟漪展开", "以按钮为圆心水波纹裁剪展开弹窗");

            b1.addActionListener(e -> openDemo(frame, b1, Mode.GENIE,
                    "macOS Genie 神奇效果",
                    "将弹窗离屏截图切分为 80 条水平带，沿三次平滑曲线实时映射左右边界，关闭时会优雅地吸回按钮位置。"));
            b2.addActionListener(e -> openDemo(frame, b2, Mode.FROSTED_SPRING,
                    "毛玻璃虚化 + 物理弹簧",
                    "弹窗前对底层主界面做 3-pass 快速盒式模糊生成毛玻璃背景，同时用 F = -kx - cv 阻尼弹簧驱动缩放。"));
            b3.addActionListener(e -> openDemo(frame, b3, Mode.PERSPECTIVE_3D,
                    "3D 透视掀开（Sheet）",
                    "通过透视投影公式 focal / (focal + z) 逐条绘制水平切片，模拟卡片沿 X 轴从上方翻转展开的立体感。"));
            b4.addActionListener(e -> openDemo(frame, b4, Mode.CIRCULAR_REVEAL,
                    "圆形涟漪展开（Circular Reveal）",
                    "以触发按钮中心为圆心平滑扩大圆形裁剪区，配合轻微缩放，轻快利落。"));

            centerGrid.add(b1);
            centerGrid.add(b2);
            centerGrid.add(b3);
            centerGrid.add(b4);
            bg.add(centerGrid, BorderLayout.CENTER);

            frame.setContentPane(bg);
            frame.setVisible(true);
        });
    }

    private static JButton createTriggerButton(String title, String subtitle) {
        JButton btn = new JButton("<html><div style='text-align:center;padding:6px'>"
                + "<b style='font-size:13px;color:#0F172A'>" + title + "</b><br>"
                + "<span style='font-size:11px;color:#64748B'>" + subtitle + "</span></div></html>");
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private static void openDemo(JFrame owner, JComponent anchor, Mode mode, String title, String desc) {
        JPanel card = createCard(title, desc);
        card.setSize(card.getPreferredSize());
        card.doLayout();

        Point anchorCenter = SwingUtilities.convertPoint(
                anchor, anchor.getWidth() / 2, anchor.getHeight() / 2, owner.getLayeredPane()
        );

        StunningOverlay overlay = new StunningOverlay(owner, card, anchorCenter, mode);
        JButton closeBtn = (JButton) card.getClientProperty("closeBtn");
        closeBtn.addActionListener(e -> overlay.closeAnimated());
        overlay.openAnimated();
    }

    private static JPanel createCard(String title, String desc) {
        JPanel card = new JPanel(new BorderLayout(0, 12)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int pad = 12;
                int w = getWidth() - pad * 2;
                int h = getHeight() - pad * 2;

                // 柔和多层投影
                for (int i = 5; i >= 1; i--) {
                    g2.setColor(new Color(15, 23, 42, 7 * (6 - i)));
                    g2.fill(new RoundRectangle2D.Float(pad - i, pad - i + 3, w + i * 2, h + i * 2, 18, 18));
                }
                g2.setColor(Color.WHITE);
                g2.fill(new RoundRectangle2D.Float(pad, pad, w, h, 16, 16));
                g2.setColor(new Color(0xE2E8F0));
                g2.draw(new RoundRectangle2D.Float(pad + 0.5f, pad + 0.5f, w - 1f, h - 1f, 16, 16));
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(30, 34, 28, 34));
        card.setPreferredSize(new Dimension(430, 210));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 17f));
        titleLabel.setForeground(new Color(0x0F172A));
        card.add(titleLabel, BorderLayout.NORTH);

        JLabel descLabel = new JLabel("<html><body style='width:340px;line-height:1.45'>" + desc + "</body></html>");
        descLabel.setForeground(new Color(0x475569));
        card.add(descLabel, BorderLayout.CENTER);

        JButton closeBtn = new JButton("确定 / 播放收回动画");
        closeBtn.setFocusPainted(false);
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        footer.setOpaque(false);
        footer.add(closeBtn);
        card.add(footer, BorderLayout.SOUTH);

        card.putClientProperty("closeBtn", closeBtn);
        return card;
    }

    private static class StunningOverlay extends JComponent {
        private final JFrame owner;
        private final JPanel card;
        private final Point anchor;
        private final Mode mode;
        private final Component previousGlassPane;

        private BufferedImage cardSnapshot;
        private BufferedImage blurredBackdrop;

        private float progress = 0f;
        private double springValue = 0.0;
        private double springVelocity = 0.0;
        private boolean animating = true;
        private boolean closing = false;
        private Timer timer;

        StunningOverlay(JFrame owner, JPanel card, Point anchor, Mode mode) {
            this.owner = owner;
            this.card = card;
            this.anchor = anchor;
            this.mode = mode;
            this.previousGlassPane = owner.getGlassPane();
            setOpaque(false);
            setLayout(null);

            addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    if (!animating && !card.getBounds().contains(e.getPoint())) {
                        closeAnimated();
                    }
                }
            });
        }

        void openAnimated() {
            cardSnapshot = captureHiDpi(card, 2);
            if (mode == Mode.FROSTED_SPRING) {
                blurredBackdrop = captureBlurredBackground(owner.getContentPane());
            }
            owner.setGlassPane(this);
            setVisible(true);

            if (mode == Mode.FROSTED_SPRING) {
                runSpringOpen();
            } else {
                int durationMs = (mode == Mode.GENIE) ? 340 : 280;
                runTimedAnimation(durationMs, false);
            }
        }

        void closeAnimated() {
            if (closing) {
                return;
            }
            closing = true;
            if (timer != null) {
                timer.stop();
            }
            cardSnapshot = captureHiDpi(card, 2);
            remove(card);
            animating = true;

            int durationMs = (mode == Mode.GENIE) ? 280 : 180;
            runTimedAnimation(durationMs, true);
        }

        private void runSpringOpen() {
            springValue = 0.0;
            springVelocity = 0.0;
            final double stiffness = 290.0;
            final double damping = 21.0;
            final long[] lastNano = { System.nanoTime() };

            timer = new Timer(8, e -> {
                long now = System.nanoTime();
                double dt = Math.min(0.032, (now - lastNano[0]) / 1_000_000_000.0);
                lastNano[0] = now;

                double force = -stiffness * (springValue - 1.0) - damping * springVelocity;
                springVelocity += force * dt;
                springValue += springVelocity * dt;
                progress = (float) Math.max(0.0, Math.min(1.0, springValue));
                repaint();

                if (Math.abs(1.0 - springValue) < 0.002 && Math.abs(springVelocity) < 0.02) {
                    timer.stop();
                    springValue = 1.0;
                    progress = 1.0f;
                    finishOpen();
                }
            });
            timer.start();
        }

        private void runTimedAnimation(int durationMs, boolean reverse) {
            long start = System.nanoTime();
            timer = new Timer(8, e -> {
                float t = Math.min(1f, (System.nanoTime() - start) / (durationMs * 1_000_000f));
                progress = reverse ? (1f - t) : t;
                springValue = progress;
                repaint();
                if (t >= 1f) {
                    timer.stop();
                    if (reverse) {
                        setVisible(false);
                        owner.setGlassPane(previousGlassPane);
                    } else {
                        finishOpen();
                    }
                }
            });
            timer.start();
        }

        private void finishOpen() {
            animating = false;
            int x = (getWidth() - card.getWidth()) / 2;
            int y = (getHeight() - card.getHeight()) / 2;
            card.setBounds(x, y, card.getWidth(), card.getHeight());
            add(card);
            revalidate();
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

            float bgAlpha = animating ? Math.max(0f, Math.min(1f, progress)) : 1f;

            // 毛玻璃背景或半透明暗化遮罩
            if (mode == Mode.FROSTED_SPRING && blurredBackdrop != null) {
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, bgAlpha));
                g2.drawImage(blurredBackdrop, 0, 0, getWidth(), getHeight(), null);
                g2.setComposite(AlphaComposite.SrcOver);
                g2.setColor(new Color(15, 23, 42, Math.round(55 * bgAlpha)));
                g2.fillRect(0, 0, getWidth(), getHeight());
            } else {
                g2.setColor(new Color(15, 23, 42, Math.round(80 * bgAlpha)));
                g2.fillRect(0, 0, getWidth(), getHeight());
            }

            if (animating && cardSnapshot != null) {
                int targetX = (getWidth() - card.getWidth()) / 2;
                int targetY = (getHeight() - card.getHeight()) / 2;
                int targetW = card.getWidth();
                int targetH = card.getHeight();

                switch (mode) {
                    case GENIE:
                        paintGenieWarp(g2, targetX, targetY, targetW, targetH);
                        break;
                    case FROSTED_SPRING:
                        paintSpringScale(g2, targetX, targetY, targetW, targetH);
                        break;
                    case PERSPECTIVE_3D:
                        paintPerspective3D(g2, targetX, targetY, targetW, targetH);
                        break;
                    case CIRCULAR_REVEAL:
                        paintCircularReveal(g2, targetX, targetY, targetW, targetH);
                        break;
                }
            }
            g2.dispose();
        }

        /**
         * 1. 真·macOS Genie 效果：80 条水平切片沿三次平滑曲线实时变形
         */
        private void paintGenieWarp(Graphics2D g2, int tx, int ty, int tw, int th) {
            float t = easeInOutCubic(progress); // 0 = 收进按钮, 1 = 完全展开
            int imgW = cardSnapshot.getWidth();
            int imgH = cardSnapshot.getHeight();
            int slices = 80;

            double anchorW = 34.0;
            double anchorL = anchor.x - anchorW / 2.0;
            double anchorR = anchor.x + anchorW / 2.0;
            double anchorY = anchor.y;

            // 让边缘先弯曲收拢，再整体吸入/吐出
            float slideT = clamp01((t - 0.12f) / 0.88f);
            float bendT = clamp01(t / 0.85f);

            double curTop = lerp(anchorY, ty, slideT);
            double curBottom = lerp(anchorY, ty + th, Math.min(1f, slideT * 1.35f));
            double spanY = Math.max(1.0, curBottom - curTop);

            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, clamp01(t * 2.2f)));

            for (int i = 0; i < slices; i++) {
                double v0 = (double) i / slices;
                double v1 = (double) (i + 1) / slices;

                int sy0 = (int) Math.round(v0 * imgH);
                int sy1 = (int) Math.round(v1 * imgH);
                if (sy1 <= sy0) continue;

                double dy0 = curTop + v0 * spanY;
                double dy1 = curTop + v1 * spanY;

                // 计算该切片在“目标顶部 -> 锚点”路径上的归一化位置，用 smoothstep 画出经典 S 型曲线
                double u = clamp01(Math.abs(dy0 - ty) / Math.max(1.0, Math.abs(anchorY - ty)));
                double curve = u * u * (3.0 - 2.0 * u);
                double mix = curve * (1.0 - bendT * 0.88);

                double left = lerp(tx, anchorL, mix);
                double right = lerp(tx + tw, anchorR, mix);

                // 当完全展开时对齐目标边界
                left = lerp(left, tx, t * t);
                right = lerp(right, tx + tw, t * t);

                int dx0 = (int) Math.round(left);
                int dx1 = (int) Math.round(right);
                int idy0 = (int) Math.round(dy0);
                int idy1 = (int) Math.round(dy1);
                if (dx1 <= dx0 || idy1 <= idy0) continue;

                g2.drawImage(cardSnapshot, dx0, idy0, dx1, idy1, 0, sy0, imgW, sy1, null);
            }
        }

        /**
         * 2. 毛玻璃 + 真实弹簧物理缩放
         */
        private void paintSpringScale(Graphics2D g2, int tx, int ty, int tw, int th) {
            double s = closing ? easeOutCubic(progress) : springValue;
            double scale = 0.82 + 0.18 * s;
            double cx = tx + tw / 2.0;
            double cy = ty + th / 2.0 + (1.0 - s) * 18.0;
            double w = tw * scale;
            double h = th * scale;

            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, clamp01(progress * 1.4f)));
            g2.drawImage(
                    cardSnapshot,
                    (int) Math.round(cx - w / 2.0),
                    (int) Math.round(cy - h / 2.0),
                    (int) Math.round(w),
                    (int) Math.round(h),
                    null
            );
        }

        /**
         * 3. 3D 透视掀开（绕顶边沿 X 轴旋转 -55° -> 0°）
         */
        private void paintPerspective3D(Graphics2D g2, int tx, int ty, int tw, int th) {
            float eased = easeOutCubic(progress);
            double angleRad = Math.toRadians(-58.0 * (1.0 - eased));
            double cosA = Math.cos(angleRad);
            double sinA = Math.sin(angleRad);
            double focal = 700.0;

            int imgW = cardSnapshot.getWidth();
            int imgH = cardSnapshot.getHeight();
            int slices = 64;
            double cx = tx + tw / 2.0;
            double pivotY = ty;

            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, clamp01(eased * 1.5f)));

            for (int i = 0; i < slices; i++) {
                double v0 = (double) i / slices;
                double v1 = (double) (i + 1) / slices;
                double y0 = v0 * th;
                double y1 = v1 * th;

                double z0 = -y0 * sinA;
                double z1 = -y1 * sinA;
                double p0 = focal / (focal + z0);
                double p1 = focal / (focal + z1);

                double py0 = pivotY + y0 * cosA * p0;
                double py1 = pivotY + y1 * cosA * p1;
                double halfW = (tw / 2.0) * ((p0 + p1) * 0.5);

                int dx0 = (int) Math.round(cx - halfW);
                int dx1 = (int) Math.round(cx + halfW);
                int dy0 = (int) Math.round(py0);
                int dy1 = (int) Math.round(py1);
                int sy0 = (int) Math.round(v0 * imgH);
                int sy1 = (int) Math.round(v1 * imgH);

                if (dx1 > dx0 && dy1 > dy0 && sy1 > sy0) {
                    g2.drawImage(cardSnapshot, dx0, dy0, dx1, dy1, 0, sy0, imgW, sy1, null);
                }
            }
        }

        /**
         * 4. 点击位置圆形涟漪展开
         */
        private void paintCircularReveal(Graphics2D g2, int tx, int ty, int tw, int th) {
            float eased = easeOutCubic(progress);
            double maxRadius = Math.hypot(
                    Math.max(Math.abs(anchor.x - tx), Math.abs(anchor.x - (tx + tw))),
                    Math.max(Math.abs(anchor.y - ty), Math.abs(anchor.y - (ty + th)))
            );
            double r = maxRadius * eased;

            Shape oldClip = g2.getClip();
            g2.setClip(new Ellipse2D.Double(anchor.x - r, anchor.y - r, r * 2.0, r * 2.0));

            double scale = 0.94 + 0.06 * eased;
            double cx = tx + tw / 2.0;
            double cy = ty + th / 2.0;
            double w = tw * scale;
            double h = th * scale;

            g2.drawImage(
                    cardSnapshot,
                    (int) Math.round(cx - w / 2.0),
                    (int) Math.round(cy - h / 2.0),
                    (int) Math.round(w),
                    (int) Math.round(h),
                    null
            );
            g2.setClip(oldClip);
        }
    }

    private static BufferedImage captureHiDpi(JComponent comp, int scale) {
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

    /**
     * 1/4 分辨率缩略图 + 3-pass 盒式模糊（极快近似高斯模糊，耗时 < 2ms）
     */
    private static BufferedImage captureBlurredBackground(Container contentPane) {
        int w = Math.max(1, contentPane.getWidth() / 4);
        int h = Math.max(1, contentPane.getHeight() / 4);
        BufferedImage small = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = small.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.scale(0.25, 0.25);
        contentPane.printAll(g2);
        g2.dispose();

        int[] pixels = small.getRGB(0, 0, w, h, null, 0, w);
        int[] temp = new int[pixels.length];
        for (int pass = 0; pass < 3; pass++) {
            boxBlurH(pixels, temp, w, h, 3);
            boxBlurV(temp, pixels, w, h, 3);
        }
        small.setRGB(0, 0, w, h, pixels, 0, w);
        return small;
    }

    private static void boxBlurH(int[] src, int[] dst, int w, int h, int radius) {
        int div = radius * 2 + 1;
        for (int y = 0; y < h; y++) {
            int row = y * w;
            for (int x = 0; x < w; x++) {
                int r = 0, g = 0, b = 0;
                for (int k = -radius; k <= radius; k++) {
                    int idx = Math.max(0, Math.min(w - 1, x + k));
                    int rgb = src[row + idx];
                    r += (rgb >> 16) & 0xFF;
                    g += (rgb >> 8) & 0xFF;
                    b += rgb & 0xFF;
                }
                dst[row + x] = (0xFF << 24) | ((r / div) << 16) | ((g / div) << 8) | (b / div);
            }
        }
    }

    private static void boxBlurV(int[] src, int[] dst, int w, int h, int radius) {
        int div = radius * 2 + 1;
        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) {
                int r = 0, g = 0, b = 0;
                for (int k = -radius; k <= radius; k++) {
                    int idy = Math.max(0, Math.min(h - 1, y + k));
                    int rgb = src[idy * w + x];
                    r += (rgb >> 16) & 0xFF;
                    g += (rgb >> 8) & 0xFF;
                    b += rgb & 0xFF;
                }
                dst[y * w + x] = (0xFF << 24) | ((r / div) << 16) | ((g / div) << 8) | (b / div);
            }
        }
    }

    private static float clamp01(float v) {
        return Math.max(0f, Math.min(1f, v));
    }

    private static double clamp01(double v) {
        return Math.max(0.0, Math.min(1.0, v));
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    private static float easeOutCubic(float t) {
        float p = 1f - t;
        return 1f - p * p * p;
    }

    private static float easeInOutCubic(float t) {
        return t < 0.5f ? 4f * t * t * t : 1f - (float) Math.pow(-2f * t + 2f, 3) / 2f;
    }
}