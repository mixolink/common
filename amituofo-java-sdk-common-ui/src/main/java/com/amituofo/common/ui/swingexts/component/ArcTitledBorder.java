package com.amituofo.common.ui.swingexts.component;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;

import javax.swing.UIManager;
import javax.swing.border.TitledBorder;
import javax.swing.plaf.UIResource;

/**
 * Modern macOS / Mixolink section card titled border:
 * - Clean bold section title with a vertical rounded accent bar positioned above a borderless 12px rounded tonal card
 * - Theme-aware surface hierarchy using Mixo.surface.section / Panel.background
 */
public class ArcTitledBorder extends TitledBorder {
	private static final long serialVersionUID = 1L;

	private static final int DEFAULT_ARC = 12;
	private static final int TITLE_LEFT_INSET = 4;
	private static final float ACCENT_BAR_WIDTH = 3f;
	private static final int ACCENT_BAR_GAP = 7;
	private static final int DIVIDER_LEFT_GAP = 10;
	private static final int DIVIDER_RIGHT_INSET = 4;
	private static final int TITLE_TOP_GAP = 2;
	private static final int TITLE_BOTTOM_GAP = 7;
	private static final int CARD_PADDING_H = 10;
	private static final int CARD_PADDING_V = 8;

	private final int arc;

	public ArcTitledBorder(String title) {
		this(title, DEFAULT_ARC);
	}

	public ArcTitledBorder(String title, int arc) {
		super(null, title, TitledBorder.LEADING, TitledBorder.ABOVE_TOP, null, null);
		this.arc = Math.max(0, arc);
	}

	@Override
	public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
		if (width <= 2 || height <= 2) {
			return;
		}

		Graphics2D g2 = (Graphics2D) g.create();
		try {
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
			g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

			String title = getTitle();
			boolean hasTitle = title != null && !title.trim().isEmpty();
			int cardTop = y;

			Color panelBg = UIManager.getColor("Panel.background");
			if (panelBg == null) {
				panelBg = c != null && c.getBackground() != null ? c.getBackground() : new Color(0xF2F2F2);
			}
			boolean dark = isDark(panelBg);

			if (hasTitle) {
				Font font = resolveTitleFont(c);
				g2.setFont(font);
				FontMetrics fm = g2.getFontMetrics(font);
				int textHeight = fm.getHeight();
				int textBaseline = y + TITLE_TOP_GAP + fm.getAscent();

				float barHeight = Math.max(10f, fm.getAscent() * 0.85f);
				float barY = y + TITLE_TOP_GAP + (textHeight - barHeight) / 2f;
				float barX = x + TITLE_LEFT_INSET;
				g2.setColor(resolveAccentColor());
				g2.fill(new RoundRectangle2D.Float(barX, barY, ACCENT_BAR_WIDTH, barHeight, ACCENT_BAR_WIDTH, ACCENT_BAR_WIDTH));

				int titleX = Math.round(barX + ACCENT_BAR_WIDTH + ACCENT_BAR_GAP);
				g2.setColor(resolveTitleColor(c));
				g2.drawString(title, titleX, textBaseline);

				// Subtle fading 1px horizontal divider extending from the title to the right edge
				float lineStartX = titleX + fm.stringWidth(title) + DIVIDER_LEFT_GAP;
				float lineEndX = x + width - DIVIDER_RIGHT_INSET;
				if (lineEndX - lineStartX > 12f) {
					float lineY = barY + barHeight / 2f;
					Color divBase = dark ? Color.WHITE : Color.BLACK;
					Color divStart = withAlpha(divBase, dark ? 34 : 28);
					Color divEnd = withAlpha(divBase, dark ? 8 : 5);
					g2.setPaint(new GradientPaint(lineStartX, lineY, divStart, lineEndX, lineY, divEnd));
					g2.setStroke(new BasicStroke(1f));
					g2.draw(new Line2D.Float(lineStartX, lineY, lineEndX, lineY));
				}

				cardTop = y + TITLE_TOP_GAP + textHeight + TITLE_BOTTOM_GAP;
			}

			int cardHeight = (y + height) - cardTop - 1;
			if (cardHeight <= 2) {
				return;
			}

			// Whisper-soft ambient shadow underneath the borderless card for gentle layered depth
			Color shadowColor = dark ? new Color(0, 0, 0, 42) : new Color(0, 0, 0, 12);
			g2.setColor(shadowColor);
			g2.fill(new RoundRectangle2D.Float(x, cardTop + 1f, width, cardHeight, arc, arc));

			Color cardFill = resolveCardFill(panelBg, dark);
			RoundRectangle2D.Float cardShape = new RoundRectangle2D.Float(
					x,
					cardTop,
					width,
					cardHeight,
					arc,
					arc);

			g2.setColor(cardFill);
			g2.fill(cardShape);
		} finally {
			g2.dispose();
		}
	}

	@Override
	public Insets getBorderInsets(Component c, Insets insets) {
		if (insets == null) {
			insets = new Insets(0, 0, 0, 0);
		}

		int headerHeight = 0;
		String title = getTitle();
		if (title != null && !title.trim().isEmpty()) {
			Font font = resolveTitleFont(c);
			FontMetrics fm = c != null ? c.getFontMetrics(font) : null;
			int textHeight = fm != null ? fm.getHeight() : (int) Math.ceil(font.getSize2D() * 1.35);
			headerHeight = TITLE_TOP_GAP + textHeight + TITLE_BOTTOM_GAP;
		}

		insets.top = headerHeight + CARD_PADDING_V;
		insets.left = CARD_PADDING_H;
		insets.bottom = CARD_PADDING_V + 1;
		insets.right = CARD_PADDING_H;
		return insets;
	}

	@Override
	public boolean isBorderOpaque() {
		return false;
	}

	private Font resolveTitleFont(Component c) {
		Font custom = getTitleFont();
		if (custom != null && !(custom instanceof UIResource)) {
			return custom;
		}
		Font base = UIManager.getFont("Label.font");
		if (base == null && c != null) {
			base = c.getFont();
		}
		if (base == null) {
			base = new Font(Font.SANS_SERIF, Font.PLAIN, 12);
		}
		return base.deriveFont(Font.BOLD);
	}

	private Color resolveTitleColor(Component c) {
		Color custom = getTitleColor();
		if (custom != null && !(custom instanceof UIResource)) {
			return custom;
		}
		Color fg = UIManager.getColor("Label.foreground");
		if (fg == null && c != null) {
			fg = c.getForeground();
		}
		if (fg == null) {
			fg = Color.DARK_GRAY;
		}
		return withAlpha(fg, 210);
	}

	private static Color resolveCardFill(Color panelBg, boolean dark) {
		return dark ? mix(panelBg, Color.WHITE, 0.04f) : mix(panelBg, Color.WHITE, 0.32f);
	}

	private static Color resolveAccentColor() {
		Color accent = UIManager.getColor("Component.accentColor");
		return accent != null ? accent : new Color(0x2575F5);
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
}
