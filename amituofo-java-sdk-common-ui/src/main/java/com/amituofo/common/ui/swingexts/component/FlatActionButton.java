package com.amituofo.common.ui.swingexts.component;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;

import javax.swing.AbstractButton;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import com.formdev.flatlaf.FlatClientProperties;

/**
 * Standalone native FlatLaf borderless rounded action button:
 * preserves rounded corners with smooth tonal hover/press feedback,
 * displays no border on hover/press/rest, and renders a crisp strikethrough
 * over the label text when disabled.
 */
public class FlatActionButton extends JButton {
	public static final int DEFAULT_ARC = 14;
	public static final int DEFAULT_HEIGHT = 25;

	public enum Variant {
		DEFAULT,
		PRIMARY,
		DESTRUCTIVE
	}

	private Variant variant;
	private int arc = DEFAULT_ARC;

	public FlatActionButton() {
		this(null, null, Variant.DEFAULT);
	}

	public FlatActionButton(String text) {
		this(text, null, Variant.DEFAULT);
	}

	public FlatActionButton(Variant variant) {
		this(null, null, variant);
	}

	public FlatActionButton(String text, Icon icon, Variant variant) {
		super(text, icon);
		this.variant = variant != null ? variant : Variant.DEFAULT;
		initStyle();
	}

	private void initStyle() {
		setFocusable(false);
		setBorderPainted(false);
		setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		setIconTextGap(5);

		Font uiFont = UIManager.getFont("Label.font");
		if (uiFont != null) {
			setFont(uiFont.deriveFont(Font.PLAIN, Math.max(11f, uiFont.getSize2D() - 0.5f)));
		}
		applyFlatStyle();
	}

	@Override
	public Dimension getPreferredSize() {
		Dimension d = super.getPreferredSize();
		if (!isPreferredSizeSet() && d != null) {
			return new Dimension(d.width, Math.max(DEFAULT_HEIGHT, d.height));
		}
		return d;
	}

	public Variant getVariant() {
		return variant;
	}

	public void setVariant(Variant variant) {
		this.variant = variant != null ? variant : Variant.DEFAULT;
		applyFlatStyle();
	}

	public int getArc() {
		return arc;
	}

	public void setArc(int arc) {
		this.arc = Math.max(0, arc);
		applyFlatStyle();
	}

	@Override
	protected void paintComponent(Graphics g) {
		super.paintComponent(g);
		if (!isEnabled()) {
			paintDisabledStrikethrough(this, g);
		}
	}

	static void paintDisabledStrikethrough(AbstractButton button, Graphics g) {
		String text = button.getText();
		if (text == null || text.isEmpty()) {
			return;
		}
		FontMetrics fm = button.getFontMetrics(button.getFont());
		Insets insets = button.getInsets();
		Rectangle viewR = new Rectangle(
				insets.left,
				insets.top,
				button.getWidth() - insets.left - insets.right,
				button.getHeight() - insets.top - insets.bottom);
		Rectangle iconR = new Rectangle();
		Rectangle textR = new Rectangle();
		Icon icon = button.getDisabledIcon();
		if (icon == null) {
			icon = button.getIcon();
		}
		String clipped = SwingUtilities.layoutCompoundLabel(
				button,
				fm,
				text,
				icon,
				button.getVerticalAlignment(),
				button.getHorizontalAlignment(),
				button.getVerticalTextPosition(),
				button.getHorizontalTextPosition(),
				viewR,
				iconR,
				textR,
				text.isEmpty() ? 0 : button.getIconTextGap());
		if (clipped == null || clipped.isEmpty() || textR.width <= 0) {
			return;
		}

		Graphics2D g2 = (Graphics2D) g.create();
		try {
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			Color strikeColor = UIManager.getColor("Button.disabledText");
			if (strikeColor == null) {
				strikeColor = UIManager.getColor("Label.disabledForeground");
			}
			if (strikeColor == null) {
				strikeColor = button.getForeground();
			}
			g2.setColor(strikeColor);
			g2.setStroke(new BasicStroke(1.1f));
			int y = textR.y + Math.round(fm.getAscent() * 0.62f);
			g2.drawLine(textR.x, y, textR.x + textR.width, y);
		} finally {
			g2.dispose();
		}
	}

	private void applyFlatStyle() {
		String base = "arc: " + arc + "; borderWidth: 0; focusWidth: 0; innerFocusWidth: 0; margin: 2,10,2,10;"
				+ "disabledBackground: $Panel.background;";
		String colors;
		switch (variant) {
		case PRIMARY:
			colors = "background: fade($Component.accentColor, 10%);"
					+ "hoverBackground: fade($Component.accentColor, 18%);"
					+ "pressedBackground: fade($Component.accentColor, 26%)";
			break;
		case DESTRUCTIVE:
			colors = "background: $Button.background;"
					+ "hoverBackground: fade(#FF453A, 16%);"
					+ "pressedBackground: fade(#FF453A, 26%)";
			break;
		case DEFAULT:
		default:
			colors = "background: $Button.background;"
					+ "hoverBackground: fade($Component.accentColor, 16%);"
					+ "pressedBackground: fade($Component.accentColor, 24%)";
			break;
		}
		putClientProperty(FlatClientProperties.STYLE, base + colors);
	}
}
