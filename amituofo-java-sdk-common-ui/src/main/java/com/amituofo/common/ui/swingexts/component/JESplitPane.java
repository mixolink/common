package com.amituofo.common.ui.swingexts.component;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.LayoutManager;

import javax.swing.AbstractButton;
import javax.swing.JSplitPane;
import javax.swing.plaf.basic.BasicSplitPaneDivider;
import javax.swing.plaf.basic.BasicSplitPaneUI;

public class JESplitPane extends JSplitPane {
	private static final long serialVersionUID = 1L;

	private boolean centerOneTouchButtons = true;

	public JESplitPane() {
		super();
		init();
	}

	public JESplitPane(int newOrientation) {
		super(newOrientation);
		init();
	}

	public JESplitPane(int newOrientation, boolean newContinuousLayout) {
		super(newOrientation, newContinuousLayout);
		init();
	}

	public JESplitPane(int newOrientation, Component newLeftComponent, Component newRightComponent) {
		super(newOrientation, newLeftComponent, newRightComponent);
		init();
	}

	public JESplitPane(int newOrientation, boolean newContinuousLayout, Component newLeftComponent, Component newRightComponent) {
		super(newOrientation, newContinuousLayout, newLeftComponent, newRightComponent);
		init();
	}

	private void init() {
		setOneTouchExpandable(true);
		installCenteredDividerLayout();
		setBorder(null);
	}

	public boolean isCenterOneTouchButtons() {
		return centerOneTouchButtons;
	}

	public void setCenterOneTouchButtons(boolean centerOneTouchButtons) {
		if (this.centerOneTouchButtons != centerOneTouchButtons) {
			this.centerOneTouchButtons = centerOneTouchButtons;
			if (getUI() instanceof BasicSplitPaneUI) {
				BasicSplitPaneDivider divider = ((BasicSplitPaneUI) getUI()).getDivider();
				if (divider != null) {
					divider.revalidate();
					divider.repaint();
				}
			}
		}
	}

	@Override
	public void updateUI() {
		super.updateUI();
		installCenteredDividerLayout();
	}

	private void installCenteredDividerLayout() {
		if (!(getUI() instanceof BasicSplitPaneUI)) {
			return;
		}
		BasicSplitPaneDivider divider = ((BasicSplitPaneUI) getUI()).getDivider();
		if (divider == null) {
			return;
		}
		LayoutManager orig = divider.getLayout();
		if (orig == null || orig instanceof CenterOneTouchDividerLayout) {
			return;
		}
		divider.setLayout(new CenterOneTouchDividerLayout(orig));
	}

	private class CenterOneTouchDividerLayout implements LayoutManager {
		private final LayoutManager delegate;

		CenterOneTouchDividerLayout(LayoutManager delegate) {
			this.delegate = delegate;
		}

		@Override
		public void addLayoutComponent(String name, Component comp) {
			delegate.addLayoutComponent(name, comp);
		}

		@Override
		public void removeLayoutComponent(Component comp) {
			delegate.removeLayoutComponent(comp);
		}

		@Override
		public Dimension preferredLayoutSize(Container parent) {
			return delegate.preferredLayoutSize(parent);
		}

		@Override
		public Dimension minimumLayoutSize(Container parent) {
			return delegate.minimumLayoutSize(parent);
		}

		@Override
		public void layoutContainer(Container parent) {
			delegate.layoutContainer(parent);
			if (!isOneTouchExpandable() || !centerOneTouchButtons) {
				return;
			}

			boolean isVerticalDivider = getOrientation() == JSplitPane.HORIZONTAL_SPLIT;
			int min = Integer.MAX_VALUE;
			int max = Integer.MIN_VALUE;

			for (Component c : parent.getComponents()) {
				if (c instanceof AbstractButton && c.isVisible()) {
					int start = isVerticalDivider ? c.getY() : c.getX();
					int size = isVerticalDivider ? c.getHeight() : c.getWidth();
					min = Math.min(min, start);
					max = Math.max(max, start + size);
				}
			}

			if (min < max) {
				int parentSize = isVerticalDivider ? parent.getHeight() : parent.getWidth();
				int delta = (parentSize - (max - min)) / 2 - min;
				if (delta != 0) {
					for (Component c : parent.getComponents()) {
						if (c instanceof AbstractButton && c.isVisible()) {
							if (isVerticalDivider) {
								c.setLocation(c.getX(), c.getY() + delta);
							} else {
								c.setLocation(c.getX() + delta, c.getY());
							}
						}
					}
				}
			}
		}
	}
}
