package com.amituofo.common.ui.swingexts.component;

import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;

import javax.swing.Icon;
import javax.swing.JToggleButton;
import javax.swing.UIManager;

import com.formdev.flatlaf.FlatClientProperties;

/**
 * Standalone native FlatLaf borderless rounded toggle button matching
 * {@link FlatActionButton}: keeps rounded corners with no border on hover,
 * renders a soft accent surface when selected, and draws a crisp strikethrough
 * over the label text when disabled.
 */
public class FlatActionToggleButton extends JToggleButton {
	private int arc = FlatActionButton.DEFAULT_ARC;

	public FlatActionToggleButton() {
		this(null, null);
	}

	public FlatActionToggleButton(String text) {
		this(text, null);
	}

	public FlatActionToggleButton(String text, Icon icon) {
		super(text, icon);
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
			return new Dimension(d.width, Math.max(FlatActionButton.DEFAULT_HEIGHT, d.height));
		}
		return d;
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
			FlatActionButton.paintDisabledStrikethrough(this, g);
		}
	}

	private void applyFlatStyle() {
		putClientProperty(FlatClientProperties.STYLE,
				"arc: " + arc + "; borderWidth: 0; focusWidth: 0; innerFocusWidth: 0; margin: 2,10,2,10;"
				+ "background: $Button.background;"
				+ "disabledBackground: $Panel.background;"
				+ "hoverBackground: fade($Component.accentColor, 16%);"
				+ "pressedBackground: fade($Component.accentColor, 24%);"
				+ "selectedBackground: fade($Component.accentColor, 18%);"
				+ "selectedForeground: $Component.accentColor");
	}
}
