package com.amituofo.common.ui.swingexts.guide;

import java.awt.Color;
import java.awt.Font;

import javax.swing.UIManager;

import com.formdev.flatlaf.FlatLaf;

/**
 * Visual theme for {@link GuideTour} and {@link GuideOverlayPane}.
 * Supports automatic Light/Dark adaptation (including FlatLaf accent color) as well as custom styling.
 */
public class GuideTheme {

	private final boolean dark;
	private final Color maskColor;
	private final Color cardBackground;
	private final Color cardBorderColor;
	private final Color shadowColor;
	private final Color titleColor;
	private final Color descriptionColor;
	private final Color mutedColor;
	private final Color accentColor;
	private final Color accentTextColor;
	private final Color secondaryButtonBg;
	private final Color secondaryButtonHoverBg;
	private final Color secondaryButtonTextColor;
	private final Color spotlightRingColor;
	private final Color badgeBackground;
	private final Color badgeTextColor;
	private final Color dotInactiveColor;

	private final int cardWidth;
	private final int cardArc;
	private final int arrowSize;
	private final int shadowSize;
	private final Font titleFont;
	private final Font descriptionFont;
	private final Font buttonFont;

	private GuideTheme(Builder b) {
		this.dark = b.dark;
		this.maskColor = b.maskColor;
		this.cardBackground = b.cardBackground;
		this.cardBorderColor = b.cardBorderColor;
		this.shadowColor = b.shadowColor;
		this.titleColor = b.titleColor;
		this.descriptionColor = b.descriptionColor;
		this.mutedColor = b.mutedColor;
		this.accentColor = b.accentColor;
		this.accentTextColor = b.accentTextColor;
		this.secondaryButtonBg = b.secondaryButtonBg;
		this.secondaryButtonHoverBg = b.secondaryButtonHoverBg;
		this.secondaryButtonTextColor = b.secondaryButtonTextColor;
		this.spotlightRingColor = b.spotlightRingColor;
		this.badgeBackground = b.badgeBackground;
		this.badgeTextColor = b.badgeTextColor;
		this.dotInactiveColor = b.dotInactiveColor;
		this.cardWidth = b.cardWidth;
		this.cardArc = b.cardArc;
		this.arrowSize = b.arrowSize;
		this.shadowSize = b.shadowSize;
		this.titleFont = b.titleFont;
		this.descriptionFont = b.descriptionFont;
		this.buttonFont = b.buttonFont;
	}

	/**
	 * Automatically creates a light or dark theme matching the active Look & Feel.
	 */
	public static GuideTheme auto() {
		return isDarkLaf() ? dark() : light();
	}

	public static GuideTheme light() {
		Color accent = resolveAccentColor(new Color(59, 130, 246)); // Modern Indigo-Blue
		Font base = resolveBaseFont();
		return new Builder(false)
				.maskColor(new Color(15, 23, 42, 138))
				.cardBackground(new Color(255, 255, 255))
				.cardBorderColor(new Color(15, 23, 42, 26))
				.shadowColor(new Color(15, 23, 42, 42))
				.titleColor(new Color(15, 23, 42))
				.descriptionColor(new Color(71, 85, 105))
				.mutedColor(new Color(148, 163, 184))
				.accentColor(accent)
				.accentTextColor(Color.WHITE)
				.secondaryButtonBg(new Color(241, 245, 249))
				.secondaryButtonHoverBg(new Color(226, 232, 240))
				.secondaryButtonTextColor(new Color(51, 65, 85))
				.spotlightRingColor(accent)
				.badgeBackground(withAlpha(accent, 28))
				.badgeTextColor(darken(accent, 0.15f))
				.dotInactiveColor(new Color(203, 213, 225))
				.titleFont(base.deriveFont(Font.BOLD, Math.max(14f, base.getSize2D() + 2f)))
				.descriptionFont(base.deriveFont(Font.PLAIN, Math.max(12.5f, base.getSize2D() + 0.5f)))
				.buttonFont(base.deriveFont(Font.BOLD, Math.max(12f, base.getSize2D())))
				.build();
	}

	public static GuideTheme dark() {
		Color accent = resolveAccentColor(new Color(96, 165, 250)); // Soft Luminous Blue
		Font base = resolveBaseFont();
		return new Builder(true)
				.maskColor(new Color(0, 0, 0, 168))
				.cardBackground(new Color(34, 39, 46))
				.cardBorderColor(new Color(255, 255, 255, 32))
				.shadowColor(new Color(0, 0, 0, 110))
				.titleColor(new Color(248, 250, 252))
				.descriptionColor(new Color(203, 213, 225))
				.mutedColor(new Color(148, 163, 184))
				.accentColor(accent)
				.accentTextColor(new Color(15, 23, 42))
				.secondaryButtonBg(new Color(51, 58, 68))
				.secondaryButtonHoverBg(new Color(65, 74, 87))
				.secondaryButtonTextColor(new Color(226, 232, 240))
				.spotlightRingColor(accent)
				.badgeBackground(withAlpha(accent, 42))
				.badgeTextColor(lighten(accent, 0.25f))
				.dotInactiveColor(new Color(71, 85, 105))
				.titleFont(base.deriveFont(Font.BOLD, Math.max(14f, base.getSize2D() + 2f)))
				.descriptionFont(base.deriveFont(Font.PLAIN, Math.max(12.5f, base.getSize2D() + 0.5f)))
				.buttonFont(base.deriveFont(Font.BOLD, Math.max(12f, base.getSize2D())))
				.build();
	}

	public Builder toBuilder() {
		return new Builder(this);
	}

	private static boolean isDarkLaf() {
		try {
			if (UIManager.getLookAndFeel() instanceof FlatLaf) {
				return FlatLaf.isLafDark();
			}
		} catch (Throwable ignored) {
		}
		Color bg = UIManager.getColor("Panel.background");
		if (bg != null) {
			double luminance = (0.299 * bg.getRed() + 0.587 * bg.getGreen() + 0.114 * bg.getBlue()) / 255.0;
			return luminance < 0.5;
		}
		return false;
	}

	private static Color resolveAccentColor(Color fallback) {
		Color accent = UIManager.getColor("Component.accentColor");
		if (accent == null) {
			accent = UIManager.getColor("Component.focusColor");
		}
		return accent != null ? accent : fallback;
	}

	private static Font resolveBaseFont() {
		Font f = UIManager.getFont("Label.font");
		if (f == null) {
			f = new Font(Font.SANS_SERIF, Font.PLAIN, 13);
		}
		return f;
	}

	public static Color withAlpha(Color c, int alpha) {
		return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, alpha)));
	}

	public static Color darken(Color c, float factor) {
		float f = Math.max(0f, Math.min(1f, 1f - factor));
		return new Color(
				Math.round(c.getRed() * f),
				Math.round(c.getGreen() * f),
				Math.round(c.getBlue() * f),
				c.getAlpha());
	}

	public static Color lighten(Color c, float factor) {
		float f = Math.max(0f, Math.min(1f, factor));
		return new Color(
				Math.min(255, Math.round(c.getRed() + (255 - c.getRed()) * f)),
				Math.min(255, Math.round(c.getGreen() + (255 - c.getGreen()) * f)),
				Math.min(255, Math.round(c.getBlue() + (255 - c.getBlue()) * f)),
				c.getAlpha());
	}

	public boolean isDark() {
		return dark;
	}

	public Color getMaskColor() {
		return maskColor;
	}

	public Color getCardBackground() {
		return cardBackground;
	}

	public Color getCardBorderColor() {
		return cardBorderColor;
	}

	public Color getShadowColor() {
		return shadowColor;
	}

	public Color getTitleColor() {
		return titleColor;
	}

	public Color getDescriptionColor() {
		return descriptionColor;
	}

	public Color getMutedColor() {
		return mutedColor;
	}

	public Color getAccentColor() {
		return accentColor;
	}

	public Color getAccentTextColor() {
		return accentTextColor;
	}

	public Color getSecondaryButtonBg() {
		return secondaryButtonBg;
	}

	public Color getSecondaryButtonHoverBg() {
		return secondaryButtonHoverBg;
	}

	public Color getSecondaryButtonTextColor() {
		return secondaryButtonTextColor;
	}

	public Color getSpotlightRingColor() {
		return spotlightRingColor;
	}

	public Color getBadgeBackground() {
		return badgeBackground;
	}

	public Color getBadgeTextColor() {
		return badgeTextColor;
	}

	public Color getDotInactiveColor() {
		return dotInactiveColor;
	}

	public int getCardWidth() {
		return cardWidth;
	}

	public int getCardArc() {
		return cardArc;
	}

	public int getArrowSize() {
		return arrowSize;
	}

	public int getShadowSize() {
		return shadowSize;
	}

	public Font getTitleFont() {
		return titleFont;
	}

	public Font getDescriptionFont() {
		return descriptionFont;
	}

	public Font getButtonFont() {
		return buttonFont;
	}

	public static class Builder {
		private boolean dark;
		private Color maskColor;
		private Color cardBackground;
		private Color cardBorderColor;
		private Color shadowColor;
		private Color titleColor;
		private Color descriptionColor;
		private Color mutedColor;
		private Color accentColor;
		private Color accentTextColor;
		private Color secondaryButtonBg;
		private Color secondaryButtonHoverBg;
		private Color secondaryButtonTextColor;
		private Color spotlightRingColor;
		private Color badgeBackground;
		private Color badgeTextColor;
		private Color dotInactiveColor;

		private int cardWidth = 316;
		private int cardArc = 14;
		private int arrowSize = 10;
		private int shadowSize = 16;
		private Font titleFont;
		private Font descriptionFont;
		private Font buttonFont;

		private Builder(boolean dark) {
			this.dark = dark;
		}

		private Builder(GuideTheme source) {
			this.dark = source.dark;
			this.maskColor = source.maskColor;
			this.cardBackground = source.cardBackground;
			this.cardBorderColor = source.cardBorderColor;
			this.shadowColor = source.shadowColor;
			this.titleColor = source.titleColor;
			this.descriptionColor = source.descriptionColor;
			this.mutedColor = source.mutedColor;
			this.accentColor = source.accentColor;
			this.accentTextColor = source.accentTextColor;
			this.secondaryButtonBg = source.secondaryButtonBg;
			this.secondaryButtonHoverBg = source.secondaryButtonHoverBg;
			this.secondaryButtonTextColor = source.secondaryButtonTextColor;
			this.spotlightRingColor = source.spotlightRingColor;
			this.badgeBackground = source.badgeBackground;
			this.badgeTextColor = source.badgeTextColor;
			this.dotInactiveColor = source.dotInactiveColor;
			this.cardWidth = source.cardWidth;
			this.cardArc = source.cardArc;
			this.arrowSize = source.arrowSize;
			this.shadowSize = source.shadowSize;
			this.titleFont = source.titleFont;
			this.descriptionFont = source.descriptionFont;
			this.buttonFont = source.buttonFont;
		}

		public Builder maskColor(Color v) { this.maskColor = v; return this; }
		public Builder cardBackground(Color v) { this.cardBackground = v; return this; }
		public Builder cardBorderColor(Color v) { this.cardBorderColor = v; return this; }
		public Builder shadowColor(Color v) { this.shadowColor = v; return this; }
		public Builder titleColor(Color v) { this.titleColor = v; return this; }
		public Builder descriptionColor(Color v) { this.descriptionColor = v; return this; }
		public Builder mutedColor(Color v) { this.mutedColor = v; return this; }
		public Builder accentColor(Color v) { this.accentColor = v; return this; }
		public Builder accentTextColor(Color v) { this.accentTextColor = v; return this; }
		public Builder secondaryButtonBg(Color v) { this.secondaryButtonBg = v; return this; }
		public Builder secondaryButtonHoverBg(Color v) { this.secondaryButtonHoverBg = v; return this; }
		public Builder secondaryButtonTextColor(Color v) { this.secondaryButtonTextColor = v; return this; }
		public Builder spotlightRingColor(Color v) { this.spotlightRingColor = v; return this; }
		public Builder badgeBackground(Color v) { this.badgeBackground = v; return this; }
		public Builder badgeTextColor(Color v) { this.badgeTextColor = v; return this; }
		public Builder dotInactiveColor(Color v) { this.dotInactiveColor = v; return this; }
		public Builder cardWidth(int v) { this.cardWidth = Math.max(220, v); return this; }
		public Builder cardArc(int v) { this.cardArc = Math.max(4, v); return this; }
		public Builder arrowSize(int v) { this.arrowSize = Math.max(6, v); return this; }
		public Builder shadowSize(int v) { this.shadowSize = Math.max(0, v); return this; }
		public Builder titleFont(Font v) { this.titleFont = v; return this; }
		public Builder descriptionFont(Font v) { this.descriptionFont = v; return this; }
		public Builder buttonFont(Font v) { this.buttonFont = v; return this; }

		public GuideTheme build() {
			return new GuideTheme(this);
		}
	}
}
