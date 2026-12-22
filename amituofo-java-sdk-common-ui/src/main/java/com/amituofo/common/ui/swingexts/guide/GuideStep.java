package com.amituofo.common.ui.swingexts.guide;

import java.awt.Component;
import java.awt.Rectangle;
import java.util.function.Supplier;

import javax.swing.Icon;
import javax.swing.JTabbedPane;

/**
 * Immutable definition of a single step in a {@link GuideTour}.
 */
public class GuideStep {

	private final Supplier<Component> targetSupplier;
	private final Supplier<Rectangle> localBoundsSupplier;
	private final String title;
	private final String description;
	private final String badge;
	private final Icon icon;
	private final GuidePlacement placement;
	private final int spotlightPadding;
	private final int spotlightArc;
	private final int cardWidth;
	private final Runnable beforeShow;
	private final Runnable afterHide;

	private GuideStep(Builder builder) {
		this.targetSupplier = builder.targetSupplier;
		this.localBoundsSupplier = builder.localBoundsSupplier;
		this.title = builder.title;
		this.description = builder.description;
		this.badge = builder.badge;
		this.icon = builder.icon;
		this.placement = builder.placement;
		this.spotlightPadding = builder.spotlightPadding;
		this.spotlightArc = builder.spotlightArc;
		this.cardWidth = builder.cardWidth;
		this.beforeShow = builder.beforeShow;
		this.afterHide = builder.afterHide;
	}

	public static Builder builder(Component target) {
		return new Builder(() -> target, null);
	}

	public static Builder builder(Supplier<Component> targetSupplier) {
		return new Builder(targetSupplier, null);
	}

	/**
	 * Creates a step targeting a specific sub-region (in {@code host}'s coordinate space).
	 */
	public static Builder builder(Component host, Supplier<Rectangle> localBoundsSupplier) {
		return new Builder(() -> host, localBoundsSupplier);
	}

	/**
	 * Creates a step targeting a specific tab header inside a {@link JTabbedPane}.
	 */
	public static Builder builder(JTabbedPane tabbedPane, Component tabContent) {
		return new Builder(() -> tabbedPane, () -> {
			if (tabbedPane == null || tabContent == null) {
				return null;
			}
			int idx = tabbedPane.indexOfComponent(tabContent);
			return idx >= 0 ? tabbedPane.getBoundsAt(idx) : null;
		});
	}

	public Component resolveTarget() {
		return targetSupplier != null ? targetSupplier.get() : null;
	}

	public Rectangle resolveLocalBounds() {
		return localBoundsSupplier != null ? localBoundsSupplier.get() : null;
	}

	public String getTitle() {
		return title;
	}

	public String getDescription() {
		return description;
	}

	public String getBadge() {
		return badge;
	}

	public Icon getIcon() {
		return icon;
	}

	public GuidePlacement getPlacement() {
		return placement;
	}

	public int getSpotlightPadding() {
		return spotlightPadding;
	}

	public int getSpotlightArc() {
		return spotlightArc;
	}

	public int getCardWidth() {
		return cardWidth;
	}

	public Runnable getBeforeShow() {
		return beforeShow;
	}

	public Runnable getAfterHide() {
		return afterHide;
	}

	public static class Builder {
		private final Supplier<Component> targetSupplier;
		private final Supplier<Rectangle> localBoundsSupplier;
		private String title = "";
		private String description = "";
		private String badge;
		private Icon icon;
		private GuidePlacement placement = GuidePlacement.AUTO;
		private int spotlightPadding = 6;
		private int spotlightArc = 10;
		private int cardWidth = 0;
		private Runnable beforeShow;
		private Runnable afterHide;

		private Builder(Supplier<Component> targetSupplier, Supplier<Rectangle> localBoundsSupplier) {
			this.targetSupplier = targetSupplier;
			this.localBoundsSupplier = localBoundsSupplier;
		}

		public Builder title(String title) {
			this.title = title != null ? title : "";
			return this;
		}

		public Builder description(String description) {
			this.description = description != null ? description : "";
			return this;
		}

		/**
		 * Optional badge text displayed near the title (e.g. "NEW", "TIP").
		 */
		public Builder badge(String badge) {
			this.badge = badge;
			return this;
		}

		public Builder icon(Icon icon) {
			this.icon = icon;
			return this;
		}

		public Builder placement(GuidePlacement placement) {
			this.placement = placement != null ? placement : GuidePlacement.AUTO;
			return this;
		}

		public Builder spotlightPadding(int padding) {
			this.spotlightPadding = Math.max(0, padding);
			return this;
		}

		public Builder spotlightArc(int arc) {
			this.spotlightArc = Math.max(0, arc);
			return this;
		}

		/**
		 * Optional custom card width in pixels. Use 0 to inherit theme default.
		 */
		public Builder cardWidth(int width) {
			this.cardWidth = Math.max(0, width);
			return this;
		}

		/**
		 * Hook invoked on EDT right before this step is measured and displayed
		 * (e.g. switch tabs, expand a panel, or focus a section).
		 */
		public Builder beforeShow(Runnable beforeShow) {
			this.beforeShow = beforeShow;
			return this;
		}

		/**
		 * Hook invoked on EDT when leaving this step.
		 */
		public Builder afterHide(Runnable afterHide) {
			this.afterHide = afterHide;
			return this;
		}

		public GuideStep build() {
			return new GuideStep(this);
		}
	}
}
