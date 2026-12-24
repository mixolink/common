package com.amituofo.common.ui.swingexts.component;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.LinearGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JSlider;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.UIManager;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;

import com.formdev.flatlaf.themes.FlatMacDarkLaf;
import com.formdev.flatlaf.themes.FlatMacLightLaf;

/**
 * Modern macOS / Linear-inspired sleek progress bar:
 * <ul>
 *   <li>Fully rounded capsule track with subtle recessed surface contrast (Light & Dark adaptive)</li>
 *   <li>Luminous gradient fill with gentle specular highlight and gliding shimmer sweep</li>
 *   <li>Smooth 60fps eased value interpolation (auto-pauses when idle or detached)</li>
 *   <li>Fluid comet-style indeterminate animation</li>
 *   <li>Dual-contrast split-clipped text rendering when {@code stringPainted} is enabled</li>
 * </ul>
 */
public class JEModernProgressBar extends JProgressBar {
	private static final long serialVersionUID = 1L;

	public enum Style {
		ACCENT,
		SUCCESS,
		WARNING,
		DANGER
	}

	private static final int FPS_DELAY_MS = 16;

	private Style style = Style.ACCENT;
	private Color customStartColor;
	private Color customEndColor;
	private int barHeight = 6;
	private boolean shimmerEnabled = true;
	private boolean smoothAnimation = true;

	private double displayedProgress = 0.0;
	private double targetProgress = 0.0;
	private float shimmerPhase = -0.35f;
	private float indeterminatePhase = 0.0f;

	private Timer animTimer;

	public JEModernProgressBar() {
		this(0, 100);
	}

	public JEModernProgressBar(int min, int max) {
		super(min, max);
		setOpaque(false);
		setBorderPainted(false);
		setBorder(BorderFactory.createEmptyBorder());
		setPreferredSize(new Dimension(220, barHeight));
		setMinimumSize(new Dimension(48, barHeight));
	}

	public Style getStyle() {
		return style;
	}

	public void setStyle(Style style) {
		this.style = style == null ? Style.ACCENT : style;
		this.customStartColor = null;
		this.customEndColor = null;
		repaint();
	}

	public void setGradientColors(Color startColor, Color endColor) {
		this.customStartColor = startColor;
		this.customEndColor = endColor;
		repaint();
	}

	public int getBarHeight() {
		return barHeight;
	}

	public void setBarHeight(int barHeight) {
		this.barHeight = Math.max(1, barHeight);
		Dimension pref = getPreferredSize();
		setPreferredSize(new Dimension(pref != null ? pref.width : 220, this.barHeight));
		Dimension min = getMinimumSize();
		setMinimumSize(new Dimension(min != null ? min.width : 48, this.barHeight));
		revalidate();
		repaint();
	}

	public boolean isShimmerEnabled() {
		return shimmerEnabled;
	}

	public void setShimmerEnabled(boolean shimmerEnabled) {
		this.shimmerEnabled = shimmerEnabled;
		updateAnimationState();
		repaint();
	}

	public boolean isSmoothAnimation() {
		return smoothAnimation;
	}

	public void setSmoothAnimation(boolean smoothAnimation) {
		this.smoothAnimation = smoothAnimation;
		if (!smoothAnimation) {
			displayedProgress = targetProgress;
			updateAnimationState();
			repaint();
		}
	}

	@Override
	public void setValue(int n) {
		super.setValue(n);
		targetProgress = computeTargetFraction();
		if (!smoothAnimation || !isDisplayable()) {
			displayedProgress = targetProgress;
		}
		updateAnimationState();
		repaint();
	}

	@Override
	public void setIndeterminate(boolean newValue) {
		boolean changed = isIndeterminate() != newValue;
		super.setIndeterminate(newValue);
		if (changed) {
			indeterminatePhase = 0.0f;
			updateAnimationState();
			repaint();
		}
	}

	@Override
	public void addNotify() {
		super.addNotify();
		targetProgress = computeTargetFraction();
		if (!smoothAnimation) {
			displayedProgress = targetProgress;
		}
		updateAnimationState();
	}

	@Override
	public void removeNotify() {
		stopAnimation();
		super.removeNotify();
	}

	private double computeTargetFraction() {
		int range = getMaximum() - getMinimum();
		if (range <= 0) {
			return 0.0;
		}
		double fraction = (double) (getValue() - getMinimum()) / (double) range;
		return Math.max(0.0, Math.min(1.0, fraction));
	}

	private boolean needsAnimation() {
		if (!isDisplayable() || !isShowing()) {
			return false;
		}
		if (isIndeterminate()) {
			return true;
		}
		if (Math.abs(targetProgress - displayedProgress) > 0.001) {
			return true;
		}
		return shimmerEnabled && displayedProgress > 0.01 && displayedProgress < 0.999;
	}

	private void updateAnimationState() {
		if (!isDisplayable()) {
			stopAnimation();
			return;
		}
		if (isIndeterminate()
				|| Math.abs(targetProgress - displayedProgress) > 0.001
				|| (shimmerEnabled && targetProgress > 0.01 && targetProgress < 0.999)) {
			startAnimation();
		} else {
			stopAnimation();
		}
	}

	private void startAnimation() {
		if (animTimer == null) {
			animTimer = new Timer(FPS_DELAY_MS, new ActionListener() {
				@Override
				public void actionPerformed(ActionEvent e) {
					stepAnimation();
				}
			});
			animTimer.setCoalesce(true);
		}
		if (!animTimer.isRunning()) {
			animTimer.start();
		}
	}

	private void stopAnimation() {
		if (animTimer != null && animTimer.isRunning()) {
			animTimer.stop();
		}
	}

	private void stepAnimation() {
		if (!isDisplayable()) {
			stopAnimation();
			return;
		}

		boolean active = false;
		if (isIndeterminate()) {
			indeterminatePhase += 0.0105f;
			if (indeterminatePhase >= 1.0f) {
				indeterminatePhase -= 1.0f;
			}
			active = true;
		} else {
			double diff = targetProgress - displayedProgress;
			if (Math.abs(diff) > 0.001) {
				displayedProgress += diff * 0.16;
				if (Math.abs(targetProgress - displayedProgress) <= 0.001) {
					displayedProgress = targetProgress;
				}
				active = true;
			}
			if (shimmerEnabled && displayedProgress > 0.01 && displayedProgress < 0.999) {
				shimmerPhase += 0.022f;
				if (shimmerPhase > 1.45f) {
					shimmerPhase = -0.45f;
				}
				active = true;
			}
		}

		repaint();
		if (!active && !needsAnimation()) {
			stopAnimation();
		}
	}

	@Override
	protected void paintComponent(Graphics g) {
		int w = getWidth();
		int h = getHeight();
		if (w <= 0 || h <= 0) {
			return;
		}

		Graphics2D g2 = (Graphics2D) g.create();
		try {
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
			g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

			float trackH = Math.min(h, Math.max(barHeight, isStringPainted() ? 16 : barHeight));
			float trackY = (h - trackH) / 2f;
			float arc = trackH;

			Color panelBg = UIManager.getColor("Panel.background");
			if (panelBg == null) {
				panelBg = new Color(0xF2F2F2);
			}
			boolean dark = isDark(panelBg);

			RoundRectangle2D.Float trackShape = new RoundRectangle2D.Float(0f, trackY, w, trackH, arc, arc);

			// 1. Subtle recessed capsule track
			Color trackFill = dark ? new Color(255, 255, 255, 26) : new Color(0, 0, 0, 20);
			g2.setColor(trackFill);
			g2.fill(trackShape);

			Color[] gradColors = resolveGradientColors(dark);
			Color startColor = gradColors[0];
			Color endColor = gradColors[1];

			// Clip inside the capsule track safely (never call setClip(null))
			Shape oldClip = g2.getClip();
			g2.clip(trackShape);

			float fillEndX = 0f;
			if (isIndeterminate()) {
				paintIndeterminateComet(g2, w, trackY, trackH, arc, startColor, endColor);
			} else if (displayedProgress > 0.001) {
				float fillW = (float) Math.max(trackH * 0.75f, w * displayedProgress);
				if (fillW > w) {
					fillW = w;
				}
				fillEndX = fillW;
				paintDeterminateFill(g2, 0f, trackY, fillW, trackH, arc, startColor, endColor);
			}

			g2.setClip(oldClip);

			// 2. Whisper-thin track inner rim (skip for ultra-slim bars < 4px)
			if (trackH >= 4f) {
				Color rimColor = dark ? new Color(255, 255, 255, 22) : new Color(0, 0, 0, 14);
				g2.setColor(rimColor);
				g2.draw(new RoundRectangle2D.Float(0.5f, trackY + 0.5f, w - 1f, trackH - 1f, arc, arc));
			}

			// 3. Optional dual-contrast split-clipped text
			if (isStringPainted() && trackH >= 14f) {
				paintSplitText(g2, w, trackY, trackH, fillEndX, dark);
			}
		} finally {
			g2.dispose();
		}
	}

	private void paintDeterminateFill(Graphics2D g2, float x, float y, float w, float h, float arc, Color startColor, Color endColor) {
		RoundRectangle2D.Float fillShape = new RoundRectangle2D.Float(x, y, w, h, arc, arc);

		// Main luminous horizontal gradient
		g2.setPaint(new GradientPaint(x, y, startColor, x + Math.max(1f, w), y, endColor));
		g2.fill(fillShape);

		// Subtle glassy top highlight
		Shape prevClip = g2.getClip();
		g2.clip(fillShape);

		g2.setPaint(new GradientPaint(
				x, y, new Color(255, 255, 255, 72),
				x, y + h * 0.55f, new Color(255, 255, 255, 0)));
		g2.fill(new Rectangle2D.Float(x, y, w, h * 0.55f));

		// Gliding shimmer light sweep while in progress
		if (shimmerEnabled && displayedProgress > 0.01 && displayedProgress < 0.999 && w > 18f) {
			float bandW = Math.max(36f, w * 0.35f);
			float center = shimmerPhase * w;
			float left = center - bandW / 2f;
			float right = center + bandW / 2f;
			if (right > x && left < x + w) {
				LinearGradientPaint shimmer = new LinearGradientPaint(
						left, y, right, y,
						new float[] { 0f, 0.5f, 1f },
						new Color[] {
								new Color(255, 255, 255, 0),
								new Color(255, 255, 255, 92),
								new Color(255, 255, 255, 0)
						});
				g2.setPaint(shimmer);
				g2.fill(new Rectangle2D.Float(left, y, bandW, h));
			}
		}

		g2.setClip(prevClip);
	}

	private void paintIndeterminateComet(Graphics2D g2, float totalW, float y, float h, float arc, Color startColor, Color endColor) {
		// Smooth ease-in-out glide with dynamic elastic stretch in the middle
		float t = indeterminatePhase;
		float eased = (float) (0.5 - 0.5 * Math.cos(t * Math.PI * 2.0));
		float stretch = (float) Math.sin(t * Math.PI);
		float segW = totalW * (0.24f + 0.16f * stretch);
		float travel = totalW + segW;
		float segX = -segW + travel * t;

		RoundRectangle2D.Float comet = new RoundRectangle2D.Float(segX, y, segW, h, arc, arc);
		LinearGradientPaint cometPaint = new LinearGradientPaint(
				segX, y, segX + segW, y,
				new float[] { 0f, 0.35f, 0.8f, 1f },
				new Color[] {
						withAlpha(startColor, 40),
						startColor,
						endColor,
						withAlpha(endColor, (int) (180 + 75 * eased))
				});
		g2.setPaint(cometPaint);
		g2.fill(comet);

		// Subtle specular sheen on the comet
		Shape prevClip = g2.getClip();
		g2.clip(comet);
		g2.setPaint(new GradientPaint(
				segX, y, new Color(255, 255, 255, 80),
				segX, y + h * 0.55f, new Color(255, 255, 255, 0)));
		g2.fill(new Rectangle2D.Float(segX, y, segW, h * 0.55f));
		g2.setClip(prevClip);
	}

	private void paintSplitText(Graphics2D g2, float totalW, float trackY, float trackH, float fillEndX, boolean dark) {
		String text = getString();
		if (text == null || text.isEmpty()) {
			return;
		}
		Font baseFont = getFont();
		if (baseFont == null) {
			baseFont = UIManager.getFont("Label.font");
		}
		Font font = baseFont != null
				? baseFont.deriveFont(Font.BOLD, Math.min(12f, Math.max(10f, trackH - 5f)))
				: new Font(Font.SANS_SERIF, Font.BOLD, 11);
		g2.setFont(font);
		FontMetrics fm = g2.getFontMetrics(font);
		float textX = (totalW - fm.stringWidth(text)) / 2f;
		float textY = trackY + (trackH - fm.getHeight()) / 2f + fm.getAscent();

		Color trackTextColor = UIManager.getColor("Label.foreground");
		if (trackTextColor == null) {
			trackTextColor = dark ? Color.WHITE : Color.DARK_GRAY;
		}

		if (isIndeterminate() || fillEndX <= 0f) {
			g2.setColor(trackTextColor);
			g2.drawString(text, textX, textY);
			return;
		}

		Shape oldClip = g2.getClip();

		// Unfilled right portion: theme label foreground
		g2.clip(new Rectangle2D.Float(fillEndX, trackY, Math.max(0f, totalW - fillEndX), trackH));
		g2.setColor(trackTextColor);
		g2.drawString(text, textX, textY);
		g2.setClip(oldClip);

		// Filled left portion: crisp white text
		g2.clip(new Rectangle2D.Float(0f, trackY, fillEndX, trackH));
		g2.setColor(Color.WHITE);
		g2.drawString(text, textX, textY);
		g2.setClip(oldClip);
	}

	private Color[] resolveGradientColors(boolean dark) {
		if (customStartColor != null && customEndColor != null) {
			return new Color[] { customStartColor, customEndColor };
		}
		if (style == Style.SUCCESS) {
			return new Color[] { new Color(0x10B981), new Color(0x34D399) };
		}
		if (style == Style.WARNING) {
			return new Color[] { new Color(0xF59E0B), new Color(0xFBBF24) };
		}
		if (style == Style.DANGER) {
			return new Color[] { new Color(0xEF4444), new Color(0xFB7185) };
		}
		Color accent = UIManager.getColor("Component.accentColor");
		if (accent == null) {
			accent = new Color(0x2575F5);
		}
		Color brightTip = mix(accent, dark ? new Color(0x7DD3FC) : new Color(0x38BDF8), 0.36f);
		return new Color[] { accent, brightTip };
	}

	private static boolean isDark(Color c) {
		double luminance = (0.299 * c.getRed() + 0.587 * c.getGreen() + 0.114 * c.getBlue()) / 255.0;
		return luminance < 0.5;
	}

	private static Color withAlpha(Color c, int alpha) {
		return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, alpha)));
	}

	private static Color mix(Color a, Color b, float ratio) {
		float r = Math.max(0f, Math.min(1f, ratio));
		int red = Math.round(a.getRed() * (1f - r) + b.getRed() * r);
		int green = Math.round(a.getGreen() * (1f - r) + b.getGreen() * r);
		int blue = Math.round(a.getBlue() * (1f - r) + b.getBlue() * r);
		return new Color(red, green, blue);
	}

	// =========================================================================
	// Interactive Showcase Demo
	// =========================================================================
	public static void main(String[] args) {
		SwingUtilities.invokeLater(new Runnable() {
			@Override
			public void run() {
				FlatMacLightLaf.setup();

				final JFrame frame = new JFrame("JEModernProgressBar Demo");
				frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

				final JPanel root = new JPanel(new BorderLayout(0, 16));
				root.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

				JPanel header = new JPanel(new BorderLayout());
				header.setOpaque(false);
				JLabel title = new JLabel("JEModernProgressBar Showcase");
				title.setFont(title.getFont().deriveFont(Font.BOLD, 17f));
				header.add(title, BorderLayout.WEST);

				final boolean[] darkMode = new boolean[] { false };
				final JButton themeBtn = new JButton("Switch Dark");
				themeBtn.setFocusable(false);
				themeBtn.addActionListener(new ActionListener() {
					@Override
					public void actionPerformed(ActionEvent e) {
						darkMode[0] = !darkMode[0];
						if (darkMode[0]) {
							FlatMacDarkLaf.setup();
							themeBtn.setText("Switch Light");
						} else {
							FlatMacLightLaf.setup();
							themeBtn.setText("Switch Dark");
						}
						SwingUtilities.updateComponentTreeUI(frame);
					}
				});
				header.add(themeBtn, BorderLayout.EAST);
				root.add(header, BorderLayout.NORTH);

				JPanel barsPanel = new JPanel(new GridLayout(0, 1, 0, 14));
				barsPanel.setOpaque(false);

				// 1. Indeterminate fluid comet
				JEModernProgressBar indeterminateBar = new JEModernProgressBar();
				indeterminateBar.setBarHeight(6);
				indeterminateBar.setIndeterminate(true);
				barsPanel.add(labeledRow("Indeterminate (Fluid Comet)", indeterminateBar));

				// 2. Smooth determinate + shimmer
				final JEModernProgressBar accentBar = new JEModernProgressBar(0, 100);
				accentBar.setBarHeight(10);
				accentBar.setValue(64);
				barsPanel.add(labeledRow("Accent Gradient + Shimmer", accentBar));

				// 3. Split-contrast percentage text bar
				final JEModernProgressBar textBar = new JEModernProgressBar(0, 100);
				textBar.setBarHeight(20);
				textBar.setStringPainted(true);
				textBar.setValue(48);
				barsPanel.add(labeledRow("Split-Contrast Percentage Text", textBar));

				// 4. Semantic styles
				final JEModernProgressBar successBar = new JEModernProgressBar(0, 100);
				successBar.setStyle(Style.SUCCESS);
				successBar.setBarHeight(10);
				successBar.setValue(85);
				barsPanel.add(labeledRow("Success (Emerald)", successBar));

				final JEModernProgressBar warningBar = new JEModernProgressBar(0, 100);
				warningBar.setStyle(Style.WARNING);
				warningBar.setBarHeight(10);
				warningBar.setValue(58);
				barsPanel.add(labeledRow("Warning (Amber)", warningBar));

				final JEModernProgressBar dangerBar = new JEModernProgressBar(0, 100);
				dangerBar.setStyle(Style.DANGER);
				dangerBar.setBarHeight(10);
				dangerBar.setValue(92);
				barsPanel.add(labeledRow("Danger (Coral)", dangerBar));

				root.add(barsPanel, BorderLayout.CENTER);

				// Interactive controls
				JPanel controls = new JPanel(new BorderLayout(12, 0));
				controls.setOpaque(false);
				final JSlider slider = new JSlider(0, 100, 64);
				slider.addChangeListener(new ChangeListener() {
					@Override
					public void stateChanged(ChangeEvent e) {
						int v = slider.getValue();
						accentBar.setValue(v);
						textBar.setValue(v);
					}
				});
				controls.add(slider, BorderLayout.CENTER);

				JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
				btnPanel.setOpaque(false);
				final Timer[] simTimer = new Timer[1];
				final JButton simBtn = new JButton("Simulate");
				simBtn.setFocusable(false);
				simBtn.addActionListener(new ActionListener() {
					@Override
					public void actionPerformed(ActionEvent e) {
						if (simTimer[0] != null && simTimer[0].isRunning()) {
							simTimer[0].stop();
							simBtn.setText("Simulate");
							return;
						}
						slider.setValue(0);
						simBtn.setText("Pause");
						simTimer[0] = new Timer(80, new ActionListener() {
							@Override
							public void actionPerformed(ActionEvent ev) {
								int next = slider.getValue() + 2;
								if (next > 100) {
									next = 0;
								}
								slider.setValue(next);
							}
						});
						simTimer[0].start();
					}
				});
				btnPanel.add(simBtn);
				controls.add(btnPanel, BorderLayout.EAST);

				root.add(controls, BorderLayout.SOUTH);

				frame.setContentPane(root);
				frame.setSize(480, 460);
				frame.setLocationRelativeTo(null);
				frame.setVisible(true);
			}
		});
	}

	private static JPanel labeledRow(String title, JEModernProgressBar bar) {
		JPanel row = new JPanel(new BorderLayout(0, 5));
		row.setOpaque(false);
		JLabel lbl = new JLabel(title);
		lbl.setFont(lbl.getFont().deriveFont(Font.PLAIN, 12f));
		row.add(lbl, BorderLayout.NORTH);
		row.add(bar, BorderLayout.CENTER);
		return row;
	}
}
