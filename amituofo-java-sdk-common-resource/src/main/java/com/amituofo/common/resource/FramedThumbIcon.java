package com.amituofo.common.resource;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Transparency;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;

import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.UIManager;

/**
 * Reusable modern borderless rounded thumbnail icon (Apple Photos / Win11 style).
 * <p>
 * Paints in strict z-order with zero layout shift between normal and selected states:
 * <ol>
 *   <li>Soft ambient drop shadow</li>
 *   <li>Smoothly rounded-clipped thumbnail image (safe clip intersection/restoration)</li>
 *   <li>Subtle 1px inset hairline (Light &amp; Dark adaptive) for clear edge separation</li>
 *   <li>Crisp 2px accent ring with a breathing gap when selected</li>
 * </ol>
 */
public class FramedThumbIcon implements Icon {
	private static final int PAD = 4;
	private static final float IMAGE_ARC = 6f; // 6px corner radius
	private static final float RING_GAP = 3f;

	private Icon delegate;
	private boolean selected;

	public FramedThumbIcon() {
		this(null, false);
	}

	public FramedThumbIcon(Icon delegate) {
		this(delegate, false);
	}

	public FramedThumbIcon(Icon delegate, boolean selected) {
		this.delegate = delegate;
		this.selected = selected;
	}

	public void configure(Icon delegate, boolean selected) {
		this.delegate = delegate;
		this.selected = selected;
	}

	public Icon getDelegate() {
		return delegate;
	}

	public void setDelegate(Icon delegate) {
		this.delegate = delegate;
	}

	public boolean isSelected() {
		return selected;
	}

	public void setSelected(boolean selected) {
		this.selected = selected;
	}

	@Override
	public int getIconWidth() {
		if (delegate == null) {
			return 0;
		}
		return delegate.getIconWidth() + PAD * 2;
	}

	@Override
	public int getIconHeight() {
		if (delegate == null) {
			return 0;
		}
		return delegate.getIconHeight() + PAD * 2;
	}

	@Override
	public void paintIcon(Component c, Graphics g, int x, int y) {
		if (delegate == null) {
			return;
		}
		int iw = delegate.getIconWidth();
		int ih = delegate.getIconHeight();
		if (iw <= 0 || ih <= 0) {
			return;
		}

		int imgX = x + PAD;
		int imgY = y + PAD;

		Graphics2D g2 = (Graphics2D) g.create();
		try {
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
			g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);

			boolean opaque = isOpaque(delegate);
			boolean dark = false;
			if (opaque) {
				Color panelBg = UIManager.getColor("Panel.background");
				if (panelBg == null) {
					panelBg = new Color(0xF2F2F2);
				}
				dark = isDark(panelBg);

				// 1. Soft diffused ambient drop shadow (opaque images only; transparent images would let it bleed through)
				g2.setColor(dark ? new Color(0, 0, 0, 26) : new Color(0, 0, 0, 10));
				g2.fill(new RoundRectangle2D.Float(imgX - 1f, imgY + 2.5f, iw + 2f, ih + 1f, IMAGE_ARC + 2f, IMAGE_ARC + 2f));
				g2.setColor(dark ? new Color(0, 0, 0, 42) : new Color(0, 0, 0, 16));
				g2.fill(new RoundRectangle2D.Float(imgX - 0.25f, imgY + 1.5f, iw + 0.5f, ih + 0.25f, IMAGE_ARC + 0.5f, IMAGE_ARC + 0.5f));
				g2.setColor(dark ? new Color(0, 0, 0, 52) : new Color(0, 0, 0, 18));
				g2.fill(new RoundRectangle2D.Float(imgX, imgY + 0.75f, iw, ih, IMAGE_ARC, IMAGE_ARC));
			}

			// 2. Thumbnail image clipped to clean rounded corners
			Shape oldClip = g2.getClip();
			g2.clip(new RoundRectangle2D.Float(imgX, imgY, iw, ih, IMAGE_ARC, IMAGE_ARC));
			delegate.paintIcon(c, g2, imgX, imgY);
			g2.setClip(oldClip);

			// 3. Subtle 1px inset hairline for crisp edge separation on opaque images
			if (opaque) {
				Color hairline = dark ? new Color(255, 255, 255, 32) : new Color(0, 0, 0, 24);
				g2.setColor(hairline);
				g2.setStroke(new BasicStroke(1f));
				g2.draw(new RoundRectangle2D.Float(imgX + 0.5f, imgY + 0.5f, iw - 1f, ih - 1f, Math.max(0f, IMAGE_ARC - 1f), Math.max(0f, IMAGE_ARC - 1f)));
			}

			// 4. Crisp 2px accent selection ring with breathing gap
			if (selected) {
				Color accent = UIManager.getColor("Component.accentColor");
				if (accent == null) {
					accent = new Color(0x2575F5);
				}
				g2.setColor(accent);
				g2.setStroke(new BasicStroke(2f));
				float ringArc = IMAGE_ARC + RING_GAP * 1.6f;
				g2.draw(new RoundRectangle2D.Float(
						imgX - RING_GAP,
						imgY - RING_GAP,
						iw + RING_GAP * 2f,
						ih + RING_GAP * 2f,
						ringArc,
						ringArc));
			}
		} finally {
			g2.dispose();
		}
	}

	private static boolean isOpaque(Icon icon) {
		if (icon instanceof ImageIcon) {
			Image image = ((ImageIcon) icon).getImage();
			if (image instanceof BufferedImage) {
				return ((BufferedImage) image).getTransparency() == Transparency.OPAQUE;
			}
		}
		return false;
	}

	private static boolean isDark(Color c) {
		double luminance = (0.299 * c.getRed() + 0.587 * c.getGreen() + 0.114 * c.getBlue()) / 255.0;
		return luminance < 0.5;
	}
}
