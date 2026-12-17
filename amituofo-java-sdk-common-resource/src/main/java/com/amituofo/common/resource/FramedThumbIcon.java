package com.amituofo.common.resource;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.RoundRectangle2D;

import javax.swing.Icon;
import javax.swing.UIManager;

/**
 * Reusable macOS Finder / Apple Photos style framed thumbnail icon.
 * <p>
 * Paints in strict z-order so the image is never obscured by borders:
 * <ol>
 *   <li>Soft multi-layer ambient drop shadow</li>
 *   <li>Rounded elevated photo mat surface (Light &amp; Dark adaptive)</li>
 *   <li>Smoothly rounded-clipped thumbnail image (safe clip intersection/restoration)</li>
 *   <li>Crisp 1px hairline (normal) or 2px accent ring (selected) with zero layout shift</li>
 * </ol>
 */
public class FramedThumbIcon implements Icon {
	private static final int SHADOW_LEFT = 3;
	private static final int SHADOW_RIGHT = 3;
	private static final int SHADOW_TOP = 2;
	private static final int SHADOW_BOTTOM = 5;
	private static final int MAT_PAD = 3;
	private static final int FRAME_ARC = 11;
	private static final int IMAGE_ARC = 8;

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
		return delegate.getIconWidth() + SHADOW_LEFT + SHADOW_RIGHT + MAT_PAD * 2;
	}

	@Override
	public int getIconHeight() {
		if (delegate == null) {
			return 0;
		}
		return delegate.getIconHeight() + SHADOW_TOP + SHADOW_BOTTOM + MAT_PAD * 2;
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

		float fx = x + SHADOW_LEFT;
		float fy = y + SHADOW_TOP;
		float fw = iw + MAT_PAD * 2f;
		float fh = ih + MAT_PAD * 2f;

		Graphics2D g2 = (Graphics2D) g.create();
		try {
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
			g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);

			Color panelBg = UIManager.getColor("Panel.background");
			if (panelBg == null) {
				panelBg = new Color(0xF2F2F2);
			}
			boolean dark = isDark(panelBg);

			// 1. Soft multi-layer ambient drop shadow
			g2.setColor(dark ? new Color(0, 0, 0, 56) : new Color(0, 0, 0, 16));
			g2.fill(new RoundRectangle2D.Float(fx - 0.5f, fy + 3f, fw + 1f, fh, FRAME_ARC + 1, FRAME_ARC + 1));
			g2.setColor(dark ? new Color(0, 0, 0, 74) : new Color(0, 0, 0, 22));
			g2.fill(new RoundRectangle2D.Float(fx, fy + 1.5f, fw, fh, FRAME_ARC, FRAME_ARC));

			// 2. Clean elevated photo mat surface
			Color matFill = UIManager.getColor("Mixo.surface.card");
			if (matFill == null) {
				matFill = dark ? new Color(0x3A3D42) : Color.WHITE;
			}
			RoundRectangle2D.Float frameShape = new RoundRectangle2D.Float(fx, fy, fw, fh, FRAME_ARC, FRAME_ARC);
			g2.setColor(matFill);
			g2.fill(frameShape);

			// 3. Thumbnail image clipped to smooth rounded corners
			int imgX = x + SHADOW_LEFT + MAT_PAD;
			int imgY = y + SHADOW_TOP + MAT_PAD;
			Shape oldClip = g2.getClip();
			g2.clip(new RoundRectangle2D.Float(imgX, imgY, iw, ih, IMAGE_ARC, IMAGE_ARC));
			delegate.paintIcon(c, g2, imgX, imgY);
			g2.setClip(oldClip);

			// 4. Refined outer rim (delicate hairline normally, crisp accent ring when selected)
			if (selected) {
				Color accent = UIManager.getColor("Component.accentColor");
				if (accent == null) {
					accent = new Color(0x2575F5);
				}
				g2.setColor(accent);
				g2.setStroke(new BasicStroke(2f));
				g2.draw(new RoundRectangle2D.Float(fx + 0.5f, fy + 0.5f, fw - 1f, fh - 1f, FRAME_ARC, FRAME_ARC));
			} else {
				Color rim = dark ? new Color(255, 255, 255, 34) : new Color(0, 0, 0, 22);
				g2.setColor(rim);
				g2.setStroke(new BasicStroke(1f));
				g2.draw(new RoundRectangle2D.Float(fx + 0.5f, fy + 0.5f, fw - 1f, fh - 1f, FRAME_ARC, FRAME_ARC));
			}
		} finally {
			g2.dispose();
		}
	}

	private static boolean isDark(Color c) {
		double luminance = (0.299 * c.getRed() + 0.587 * c.getGreen() + 0.114 * c.getBlue()) / 255.0;
		return luminance < 0.5;
	}
}
