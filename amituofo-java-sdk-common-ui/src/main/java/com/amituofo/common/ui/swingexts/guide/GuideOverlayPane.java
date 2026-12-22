package com.amituofo.common.ui.swingexts.guide;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.KeyEventDispatcher;
import java.awt.KeyboardFocusManager;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.font.FontRenderContext;
import java.awt.font.LineBreakMeasurer;
import java.awt.font.TextAttribute;
import java.awt.font.TextLayout;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.text.AttributedCharacterIterator;
import java.text.AttributedString;
import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.List;

import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.RootPaneContainer;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 * High-craft glass-pane overlay that renders a dimmed spotlight mask, breathing highlight halo,
 * smooth animated transitions, and an elevated callout card with a 4-direction seamless arrow.
 */
public class GuideOverlayPane extends JPanel {

	private static final long serialVersionUID = 1L;

	private static final int CARD_PADDING_X = 20;
	private static final int CARD_PADDING_TOP = 18;
	private static final int CARD_PADDING_BOTTOM = 16;
	private static final int WINDOW_MARGIN = 16;
	private static final int ARROW_GAP = 10;
	private static final int BUTTON_HEIGHT = 30;
	private static final int CLOSE_BTN_SIZE = 24;

	private static final int TRANSITION_DURATION_MS = 460;
	private static final int FADE_IN_DURATION_MS = 680;
	private static final int FADE_OUT_DURATION_MS = 320;

	private final RootPaneContainer container;
	private final List<GuideStep> steps;
	private final GuideTheme theme;
	private final GuideListener listener;
	private final boolean animate;
	private final boolean dismissOnOutsideClick;

	private final String skipText;
	private final String prevText;
	private final String nextText;
	private final String finishText;

	private Component previousGlassPane;
	private boolean previousGlassPaneVisible;

	private int currentIndex = -1;
	private boolean active = false;
	private boolean closing = false;
	private boolean finished = false;

	// Visual state for animations
	private float overlayAlpha = 0f;
	private float cardAlpha = 0f;
	private float stepContentAlpha = 1f;
	private double cardOffsetX = 0d;
	private double cardOffsetY = 0d;
	private double cardScale = 1d;
	private double spotlightFocusExpand = 0d;
	private double pulsePhase = 0d;
	private double rippleProgress = 0d;
	private double shimmerProgress = 0d;

	private Rectangle2D.Double fromSpotlight;
	private Rectangle2D.Double currentSpotlight;
	private Rectangle2D.Double targetSpotlight;
	private boolean hasTargetSpotlight = false;

	private Rectangle2D.Double fromCard;
	private Rectangle2D.Double currentCard;
	private Rectangle2D.Double targetCard;

	private GuidePlacement resolvedPlacement = GuidePlacement.BOTTOM;
	private double currentArrowPos = 0d;
	private double fromArrowPos = 0d;
	private double targetArrowPos = 0d;

	private long animStartTime = 0L;
	private long fadeStartTime = 0L;
	private boolean transitioning = false;
	private boolean fadingIn = false;

	// Wrapped description lines measured via LineBreakMeasurer (avoids Swing HTML px scaling/clipping bugs)
	private final List<TextLayout> wrappedDescLines = new ArrayList<>();
	private int descLineHeight = 18;
	private int descTotalHeight = 20;

	// Child interactive widgets inside the card
	private final GuideButton closeBtn;
	private final GuideButton secondaryBtn;
	private final GuideButton primaryBtn;

	// Clickable progress dot hit boxes
	private final List<Rectangle> dotHitBoxes = new ArrayList<>();

	private Timer frameTimer;
	private ComponentAdapter resizeListener;
	private KeyEventDispatcher keyDispatcher;

	GuideOverlayPane(
			RootPaneContainer container,
			List<GuideStep> steps,
			GuideTheme theme,
			GuideListener listener,
			boolean animate,
			boolean dismissOnOutsideClick,
			String skipText,
			String prevText,
			String nextText,
			String finishText) {
		this.container = container;
		this.steps = new ArrayList<>(steps);
		this.theme = theme != null ? theme : GuideTheme.auto();
		this.listener = listener;
		this.animate = animate;
		this.dismissOnOutsideClick = dismissOnOutsideClick;
		this.skipText = skipText;
		this.prevText = prevText;
		this.nextText = nextText;
		this.finishText = finishText;

		setOpaque(false);
		setLayout(null);

		closeBtn = GuideButton.closeButton(this.theme);
		closeBtn.addActionListener(e -> skipAndClose());
		add(closeBtn);

		secondaryBtn = GuideButton.secondaryButton(this.theme);
		secondaryBtn.addActionListener(e -> {
			if (currentIndex <= 0) {
				skipAndClose();
			} else {
				goToStep(currentIndex - 1);
			}
		});
		add(secondaryBtn);

		primaryBtn = GuideButton.primaryButton(this.theme);
		primaryBtn.addActionListener(e -> {
			if (currentIndex < this.steps.size() - 1) {
				goToStep(currentIndex + 1);
			} else {
				finishAndClose();
			}
		});
		add(primaryBtn);

		MouseAdapter mouseHandler = new MouseAdapter() {
			@Override
			public void mousePressed(MouseEvent e) {
				// Consume all events so underlying UI cannot be accidentally clicked
				e.consume();
			}

			@Override
			public void mouseClicked(MouseEvent e) {
				e.consume();
				Point p = e.getPoint();

				// Check clickable progress dots
				for (int i = 0; i < dotHitBoxes.size(); i++) {
					if (dotHitBoxes.get(i).contains(p)) {
						if (i != currentIndex) {
							goToStep(i);
						}
						return;
					}
				}

				if (dismissOnOutsideClick && currentCard != null && !currentCard.contains(p)) {
					skipAndClose();
				}
			}

			@Override
			public void mouseMoved(MouseEvent e) {
				Point p = e.getPoint();
				boolean overDot = false;
				for (Rectangle r : dotHitBoxes) {
					if (r.contains(p)) {
						overDot = true;
						break;
					}
				}
				setCursor(overDot ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
			}
		};
		addMouseListener(mouseHandler);
		addMouseMotionListener(mouseHandler);
	}

	public void start() {
		if (active || steps.isEmpty()) {
			return;
		}
		active = true;
		closing = false;
		finished = false;

		previousGlassPane = container.getGlassPane();
		previousGlassPaneVisible = previousGlassPane != null && previousGlassPane.isVisible();

		container.setGlassPane(this);
		setVisible(true);

		installListeners();

		if (listener != null) {
			listener.onStart();
		}

		if (animate) {
			overlayAlpha = 0f;
			cardAlpha = 0f;
			stepContentAlpha = 1f;
			cardScale = 0.92d;
			spotlightFocusExpand = 28d;
			fadingIn = true;
			fadeStartTime = System.currentTimeMillis();
			startFrameTimer();
		} else {
			overlayAlpha = 1f;
			cardAlpha = 1f;
			stepContentAlpha = 1f;
			cardScale = 1d;
			cardOffsetX = 0d;
			cardOffsetY = 0d;
			spotlightFocusExpand = 0d;
			fadingIn = false;
		}

		if (getWidth() <= 0 || getHeight() <= 0) {
			SwingUtilities.invokeLater(() -> {
				if (active && !closing) {
					if (animate && fadingIn) {
						fadeStartTime = System.currentTimeMillis();
					}
					goToStep(0);
				}
			});
		} else {
			goToStep(0);
		}
	}

	public void dismiss() {
		if (!active || closing) {
			return;
		}
		skipAndClose();
	}

	public boolean isActive() {
		return active;
	}

	private void goToStep(int index) {
		if (index < 0 || index >= steps.size()) {
			return;
		}

		if (currentIndex >= 0 && currentIndex < steps.size()) {
			Runnable afterHide = steps.get(currentIndex).getAfterHide();
			if (afterHide != null) {
				afterHide.run();
			}
		}

		currentIndex = index;
		GuideStep step = steps.get(currentIndex);

		if (step.getBeforeShow() != null) {
			step.getBeforeShow().run();
		}

		// Ensure scrolled into view if inside a JScrollPane
		Component target = step.resolveTarget();
		if (target instanceof JComponent && target.isShowing()) {
			JComponent jc = (JComponent) target;
			jc.scrollRectToVisible(new Rectangle(0, 0, jc.getWidth(), jc.getHeight()));
		}

		updateStepContent(step);
		recomputeLayout(animate && currentCard != null);

		if (listener != null) {
			listener.onStepChanged(currentIndex, step);
		}
	}

	private void skipAndClose() {
		if (closing) {
			return;
		}
		finished = false;
		beginClose();
	}

	private void finishAndClose() {
		if (closing) {
			return;
		}
		finished = true;
		beginClose();
	}

	private void beginClose() {
		closing = true;
		if (currentIndex >= 0 && currentIndex < steps.size()) {
			Runnable afterHide = steps.get(currentIndex).getAfterHide();
			if (afterHide != null) {
				afterHide.run();
			}
		}

		if (animate) {
			fadingIn = false;
			fadeStartTime = System.currentTimeMillis();
			startFrameTimer();
		} else {
			completeClose();
		}
	}

	private void completeClose() {
		stopFrameTimer();
		uninstallListeners();

		active = false;
		closing = false;
		setVisible(false);

		if (previousGlassPane != null) {
			container.setGlassPane(previousGlassPane);
			previousGlassPane.setVisible(previousGlassPaneVisible);
		}

		if (listener != null) {
			if (finished) {
				listener.onFinish();
			} else {
				listener.onSkip(Math.max(0, currentIndex));
			}
		}
	}

	private void installListeners() {
		resizeListener = new ComponentAdapter() {
			@Override
			public void componentResized(ComponentEvent e) {
				if (active && !closing) {
					recomputeLayout(false);
				}
			}
		};
		addComponentListener(resizeListener);

		keyDispatcher = new KeyEventDispatcher() {
			@Override
			public boolean dispatchKeyEvent(KeyEvent e) {
				if (!active || closing) {
					return false;
				}
				if (e.getID() != KeyEvent.KEY_PRESSED) {
					return false;
				}
				int code = e.getKeyCode();
				if (code == KeyEvent.VK_ESCAPE) {
					skipAndClose();
					return true;
				} else if (code == KeyEvent.VK_RIGHT || code == KeyEvent.VK_ENTER || code == KeyEvent.VK_SPACE) {
					if (currentIndex < steps.size() - 1) {
						goToStep(currentIndex + 1);
					} else {
						finishAndClose();
					}
					return true;
				} else if (code == KeyEvent.VK_LEFT) {
					if (currentIndex > 0) {
						goToStep(currentIndex - 1);
					}
					return true;
				}
				return false;
			}
		};
		KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(keyDispatcher);
	}

	private void uninstallListeners() {
		if (resizeListener != null) {
			removeComponentListener(resizeListener);
			resizeListener = null;
		}
		if (keyDispatcher != null) {
			KeyboardFocusManager.getCurrentKeyboardFocusManager().removeKeyEventDispatcher(keyDispatcher);
			keyDispatcher = null;
		}
	}

	private void startFrameTimer() {
		if (frameTimer != null && frameTimer.isRunning()) {
			return;
		}
		frameTimer = new Timer(16, e -> onAnimationTick());
		frameTimer.setCoalesce(true);
		frameTimer.start();
	}

	private void stopFrameTimer() {
		if (frameTimer != null) {
			frameTimer.stop();
			frameTimer = null;
		}
	}

	private void onAnimationTick() {
		long now = System.currentTimeMillis();

		// Ambient micro-animations: breathing glow, dual sonar ripple waves, and accent bar shimmer
		pulsePhase = (now % 2600L) / 2600.0 * Math.PI * 2.0;
		rippleProgress = (now % 2600L) / 2600.0;
		shimmerProgress = (now % 3200L) / 3200.0;

		// Staggered entrance / graceful exit
		if (fadingIn) {
			long elapsed = now - fadeStartTime;
			float backdropT = Math.min(1f, elapsed / 360f);
			overlayAlpha = easeOutCubic(backdropT);

			float focusT = Math.min(1f, elapsed / 480f);
			spotlightFocusExpand = 28.0 * (1.0 - easeOutCubic(focusT));

			float cardT = Math.max(0f, Math.min(1f, (elapsed - 120L) / (float) (FADE_IN_DURATION_MS - 120)));
			cardAlpha = easeOutCubic(cardT);
			double spring = easeOutBackSoft(cardT);
			cardScale = 0.92 + 0.08 * spring;
			double slide = 28.0 * (1.0 - spring);
			applyDirectionalCardOffset(slide);

			if (elapsed >= FADE_IN_DURATION_MS) {
				fadingIn = false;
				overlayAlpha = 1f;
				cardAlpha = 1f;
				cardScale = 1d;
				cardOffsetX = 0d;
				cardOffsetY = 0d;
				spotlightFocusExpand = 0d;
			}
		} else if (closing) {
			float t = Math.min(1f, (now - fadeStartTime) / (float) FADE_OUT_DURATION_MS);
			float eased = easeOutCubic(t);
			overlayAlpha = 1f - eased;
			cardAlpha = Math.max(0f, 1f - eased * 1.15f);
			cardScale = 1.0 - 0.04 * eased;
			applyDirectionalCardOffset(18.0 * eased);
			if (t >= 1f) {
				completeClose();
				return;
			}
		} else if (animate && !transitioning) {
			// Subtle gentle floating motion while idle
			double bob = Math.sin(pulsePhase) * 1.8;
			applyDirectionalCardOffset(bob);
		}

		// Smooth morph transition between steps
		if (transitioning) {
			float t = Math.min(1f, (now - animStartTime) / (float) TRANSITION_DURATION_MS);
			float eased = easeInOutCubic(t);
			stepContentAlpha = easeOutCubic(Math.min(1f, t * 1.35f));

			if (fromSpotlight != null && targetSpotlight != null) {
				currentSpotlight = lerpRect(fromSpotlight, targetSpotlight, eased);
			} else {
				currentSpotlight = targetSpotlight;
			}
			if (fromCard != null && targetCard != null) {
				currentCard = lerpRect(fromCard, targetCard, eased);
			} else {
				currentCard = targetCard;
			}
			currentArrowPos = fromArrowPos + (targetArrowPos - fromArrowPos) * eased;
			layoutCardChildren();

			if (t >= 1f) {
				transitioning = false;
				stepContentAlpha = 1f;
				currentSpotlight = targetSpotlight != null ? (Rectangle2D.Double) targetSpotlight.clone() : null;
				currentCard = targetCard != null ? (Rectangle2D.Double) targetCard.clone() : null;
				currentArrowPos = targetArrowPos;
				layoutCardChildren();
			}
		}

		repaint();
	}

	private void applyDirectionalCardOffset(double distance) {
		switch (resolvedPlacement) {
			case TOP:
				cardOffsetX = 0d;
				cardOffsetY = -distance;
				break;
			case LEFT:
				cardOffsetX = -distance;
				cardOffsetY = 0d;
				break;
			case RIGHT:
				cardOffsetX = distance;
				cardOffsetY = 0d;
				break;
			case BOTTOM:
			case AUTO:
			default:
				cardOffsetX = 0d;
				cardOffsetY = distance;
				break;
		}
	}

	private void updateStepContent(GuideStep step) {
		boolean isSingle = steps.size() == 1;
		boolean isFirst = currentIndex == 0;
		boolean isLast = currentIndex == steps.size() - 1;

		if (isSingle) {
			secondaryBtn.setVisible(false);
		} else {
			secondaryBtn.setVisible(true);
			secondaryBtn.setText(isFirst ? skipText : prevText);
			secondaryBtn.setGhost(isFirst);
		}

		primaryBtn.setText(isLast ? finishText : nextText);
	}

	private void measureDescription(GuideStep step, int maxTextWidth) {
		wrappedDescLines.clear();
		Font descFont = theme.getDescriptionFont();
		FontMetrics fm = getFontMetrics(descFont);
		FontRenderContext frc = fm.getFontRenderContext();
		if (frc == null) {
			frc = new FontRenderContext(null, true, true);
		}

		descLineHeight = Math.max(fm.getHeight(), Math.round(fm.getHeight() * 1.32f));
		String desc = step.getDescription();
		if (desc == null || desc.isEmpty()) {
			descTotalHeight = fm.getHeight();
			return;
		}

		String normalized = desc.replace("\r\n", "\n").replace("\r", "\n");
		String[] paragraphs = normalized.split("\n", -1);
		float wrapWidth = Math.max(40f, maxTextWidth);

		for (String paragraph : paragraphs) {
			if (paragraph.isEmpty()) {
				wrappedDescLines.add(null);
				continue;
			}
			AttributedString attrStr = new AttributedString(paragraph);
			attrStr.addAttribute(TextAttribute.FONT, descFont);
			AttributedCharacterIterator it = attrStr.getIterator();
			LineBreakMeasurer measurer = new LineBreakMeasurer(it, BreakIterator.getLineInstance(), frc);
			while (measurer.getPosition() < it.getEndIndex()) {
				TextLayout layout = measurer.nextLayout(wrapWidth);
				wrappedDescLines.add(layout);
			}
		}

		descTotalHeight = Math.max(fm.getHeight(), wrappedDescLines.size() * descLineHeight + 2);
	}

	private void recomputeLayout(boolean withAnimation) {
		if (currentIndex < 0 || currentIndex >= steps.size()) {
			return;
		}
		int w = getWidth();
		int h = getHeight();
		if (w <= 0 || h <= 0) {
			return;
		}

		GuideStep step = steps.get(currentIndex);
		int cardW = Math.min(step.getCardWidth() > 0 ? step.getCardWidth() : theme.getCardWidth(), w - WINDOW_MARGIN * 2);

		// Measure header + description + footer height dynamically
		int headerH = measureHeaderHeight(step);
		measureDescription(step, cardW - CARD_PADDING_X * 2);
		int descH = descTotalHeight;
		int footerH = BUTTON_HEIGHT;
		int cardH = CARD_PADDING_TOP + headerH + 10 + descH + 18 + footerH + CARD_PADDING_BOTTOM;

		Component target = step.resolveTarget();
		Rectangle2D.Double nextSpotlight = null;
		if (target != null && target.isShowing()) {
			Rectangle localBounds = step.resolveLocalBounds();
			Rectangle r = null;
			if (localBounds != null) {
				r = SwingUtilities.convertRectangle(target, localBounds, this);
			} else if (target.getParent() != null) {
				r = SwingUtilities.convertRectangle(target.getParent(), target.getBounds(), this);
			}
			if (r != null) {
				int pad = step.getSpotlightPadding();
				r.grow(pad, pad);
				nextSpotlight = new Rectangle2D.Double(r.x, r.y, r.width, r.height);
			}
		}

		hasTargetSpotlight = nextSpotlight != null;
		Rectangle2D.Double nextCard;
		double nextArrow;

		if (nextSpotlight != null) {
			resolvedPlacement = resolvePlacement(step.getPlacement(), nextSpotlight, cardW, cardH, w, h);
			nextCard = computeCardRect(resolvedPlacement, nextSpotlight, cardW, cardH, w, h);
			nextArrow = computeArrowPos(resolvedPlacement, nextSpotlight, nextCard);
		} else {
			resolvedPlacement = GuidePlacement.AUTO;
			nextCard = new Rectangle2D.Double((w - cardW) / 2.0, (h - cardH) / 2.0, cardW, cardH);
			nextArrow = 0d;
		}

		if (withAnimation && currentCard != null) {
			fromSpotlight = currentSpotlight != null ? (Rectangle2D.Double) currentSpotlight.clone() : nextSpotlight;
			targetSpotlight = nextSpotlight;
			fromCard = (Rectangle2D.Double) currentCard.clone();
			targetCard = nextCard;
			fromArrowPos = currentArrowPos;
			targetArrowPos = nextArrow;
			transitioning = true;
			animStartTime = System.currentTimeMillis();
			startFrameTimer();
		} else {
			targetSpotlight = nextSpotlight;
			currentSpotlight = nextSpotlight != null ? (Rectangle2D.Double) nextSpotlight.clone() : null;
			targetCard = nextCard;
			currentCard = (Rectangle2D.Double) nextCard.clone();
			targetArrowPos = nextArrow;
			currentArrowPos = nextArrow;
			transitioning = false;
			layoutCardChildren();
			if (animate) {
				startFrameTimer();
			}
			repaint();
		}
	}

	private int measureHeaderHeight(GuideStep step) {
		FontMetrics fm = getFontMetrics(theme.getTitleFont());
		int textH = fm.getHeight();
		int iconH = step.getIcon() != null ? step.getIcon().getIconHeight() : 0;
		return Math.max(Math.max(textH, iconH), CLOSE_BTN_SIZE);
	}

	private GuidePlacement resolvePlacement(
			GuidePlacement preferred,
			Rectangle2D target,
			int cardW,
			int cardH,
			int winW,
			int winH) {
		int neededV = cardH + theme.getArrowSize() + ARROW_GAP + WINDOW_MARGIN;
		int neededH = cardW + theme.getArrowSize() + ARROW_GAP + WINDOW_MARGIN;

		double spaceBelow = winH - (target.getY() + target.getHeight());
		double spaceAbove = target.getY();
		double spaceRight = winW - (target.getX() + target.getWidth());
		double spaceLeft = target.getX();

		if (preferred != null && preferred != GuidePlacement.AUTO) {
			if (preferred == GuidePlacement.BOTTOM && spaceBelow >= neededV) return GuidePlacement.BOTTOM;
			if (preferred == GuidePlacement.TOP && spaceAbove >= neededV) return GuidePlacement.TOP;
			if (preferred == GuidePlacement.RIGHT && spaceRight >= neededH) return GuidePlacement.RIGHT;
			if (preferred == GuidePlacement.LEFT && spaceLeft >= neededH) return GuidePlacement.LEFT;
		}

		// Smart fallback priority: BOTTOM -> TOP -> RIGHT -> LEFT -> side with maximum space
		if (spaceBelow >= neededV) return GuidePlacement.BOTTOM;
		if (spaceAbove >= neededV) return GuidePlacement.TOP;
		if (spaceRight >= neededH) return GuidePlacement.RIGHT;
		if (spaceLeft >= neededH) return GuidePlacement.LEFT;

		double maxSpace = Math.max(Math.max(spaceBelow, spaceAbove), Math.max(spaceRight, spaceLeft));
		if (maxSpace == spaceBelow) return GuidePlacement.BOTTOM;
		if (maxSpace == spaceAbove) return GuidePlacement.TOP;
		if (maxSpace == spaceRight) return GuidePlacement.RIGHT;
		return GuidePlacement.LEFT;
	}

	private Rectangle2D.Double computeCardRect(
			GuidePlacement placement,
			Rectangle2D target,
			int cardW,
			int cardH,
			int winW,
			int winH) {
		int gap = theme.getArrowSize() + ARROW_GAP;
		double x;
		double y;

		switch (placement) {
			case TOP:
				x = target.getCenterX() - cardW / 2.0;
				y = target.getY() - gap - cardH;
				break;
			case LEFT:
				x = target.getX() - gap - cardW;
				y = target.getCenterY() - cardH / 2.0;
				break;
			case RIGHT:
				x = target.getX() + target.getWidth() + gap;
				y = target.getCenterY() - cardH / 2.0;
				break;
			case BOTTOM:
			default:
				x = target.getCenterX() - cardW / 2.0;
				y = target.getY() + target.getHeight() + gap;
				break;
		}

		x = Math.max(WINDOW_MARGIN, Math.min(x, winW - cardW - WINDOW_MARGIN));
		y = Math.max(WINDOW_MARGIN, Math.min(y, winH - cardH - WINDOW_MARGIN));
		return new Rectangle2D.Double(x, y, cardW, cardH);
	}

	private double computeArrowPos(GuidePlacement placement, Rectangle2D target, Rectangle2D card) {
		int safeInset = theme.getCardArc() + theme.getArrowSize() + 6;
		if (placement == GuidePlacement.TOP || placement == GuidePlacement.BOTTOM) {
			double min = card.getX() + safeInset;
			double max = card.getX() + card.getWidth() - safeInset;
			return Math.max(min, Math.min(target.getCenterX(), max));
		} else {
			double min = card.getY() + safeInset;
			double max = card.getY() + card.getHeight() - safeInset;
			return Math.max(min, Math.min(target.getCenterY(), max));
		}
	}

	private void layoutCardChildren() {
		if (currentCard == null || currentIndex < 0 || currentIndex >= steps.size()) {
			return;
		}
		GuideStep step = steps.get(currentIndex);
		int cx = (int) Math.round(currentCard.x);
		int cy = (int) Math.round(currentCard.y);
		int cw = (int) Math.round(currentCard.width);
		int ch = (int) Math.round(currentCard.height);

		// Close button in top-right corner
		closeBtn.setBounds(cx + cw - CARD_PADDING_X + 6 - CLOSE_BTN_SIZE, cy + CARD_PADDING_TOP - 2, CLOSE_BTN_SIZE, CLOSE_BTN_SIZE);

		// Footer buttons (right-aligned)
		int footerY = cy + ch - CARD_PADDING_BOTTOM - BUTTON_HEIGHT;
		Dimension primaryPref = primaryBtn.getPreferredSize();
		int primaryW = Math.max(76, primaryPref.width);
		int primaryX = cx + cw - CARD_PADDING_X - primaryW;
		primaryBtn.setBounds(primaryX, footerY, primaryW, BUTTON_HEIGHT);

		if (secondaryBtn.isVisible()) {
			Dimension secPref = secondaryBtn.getPreferredSize();
			int secW = Math.max(64, secPref.width);
			int secX = primaryX - 8 - secW;
			secondaryBtn.setBounds(secX, footerY, secW, BUTTON_HEIGHT);
		}
	}

	@Override
	protected void paintComponent(Graphics g) {
		super.paintComponent(g);
		if (!active || currentCard == null || overlayAlpha <= 0.001f) {
			return;
		}

		Graphics2D g2 = (Graphics2D) g.create();
		try {
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
			g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
			g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, Math.min(1f, overlayAlpha))));

			GuideStep step = steps.get(currentIndex);

			// 1. Dimmed backdrop mask with rounded spotlight cutout
			paintSpotlightMask(g2, step);

			// 2. Elevated callout card with directional glide, scale settle & staggered fade-in
			if (cardAlpha > 0.001f) {
				Graphics2D cg = (Graphics2D) g2.create();
				try {
					applyCardTransform(cg);
					cg.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, Math.min(1f, cardAlpha))));
					paintCalloutCard(cg, step);
					paintProgressDots(cg);

					if (stepContentAlpha < 0.999f) {
						cg.setComposite(AlphaComposite.getInstance(
								AlphaComposite.SRC_OVER,
								Math.max(0f, Math.min(1f, cardAlpha * stepContentAlpha))));
					}
					paintCardHeader(cg, step);
					paintCardDescription(cg, step);
				} finally {
					cg.dispose();
				}
			}
		} finally {
			g2.dispose();
		}
	}

	private void applyCardTransform(Graphics2D g2) {
		g2.translate(cardOffsetX, cardOffsetY);
		if (Math.abs(cardScale - 1.0) > 0.001 && currentCard != null) {
			double cx = currentCard.getCenterX();
			double cy = currentCard.getCenterY();
			g2.translate(cx, cy);
			g2.scale(cardScale, cardScale);
			g2.translate(-cx, -cy);
		}
	}

	@Override
	protected void paintChildren(Graphics g) {
		if (!active || currentCard == null || cardAlpha <= 0.001f) {
			return;
		}
		if (cardAlpha < 0.999f
				|| Math.abs(cardOffsetX) > 0.05
				|| Math.abs(cardOffsetY) > 0.05
				|| Math.abs(cardScale - 1.0) > 0.001) {
			Graphics2D g2 = (Graphics2D) g.create();
			try {
				applyCardTransform(g2);
				g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, Math.min(1f, cardAlpha))));
				super.paintChildren(g2);
			} finally {
				g2.dispose();
			}
		} else {
			super.paintChildren(g);
		}
	}

	private void paintSpotlightMask(Graphics2D g2, GuideStep step) {
		Area mask = new Area(new Rectangle(0, 0, getWidth(), getHeight()));

		if (hasTargetSpotlight && currentSpotlight != null) {
			int arc = step.getSpotlightArc();
			double focusExp = spotlightFocusExpand;
			RoundRectangle2D cutout = new RoundRectangle2D.Double(
					currentSpotlight.x - focusExp,
					currentSpotlight.y - focusExp,
					currentSpotlight.width + focusExp * 2,
					currentSpotlight.height + focusExp * 2,
					arc + focusExp,
					arc + focusExp);
			mask.subtract(new Area(cutout));

			g2.setColor(theme.getMaskColor());
			g2.fill(mask);

			// Dual staggered expanding sonar ripple waves
			if (animate) {
				for (int wave = 0; wave < 2; wave++) {
					double rp = (rippleProgress + wave * 0.5) % 1.0;
					double rippleExpand = 2.0 + rp * 20.0;
					int rippleAlpha = (int) Math.round(150.0 * Math.pow(1.0 - rp, 1.45));
					if (rippleAlpha > 3) {
						RoundRectangle2D ripple = new RoundRectangle2D.Double(
								cutout.getX() - rippleExpand,
								cutout.getY() - rippleExpand,
								cutout.getWidth() + rippleExpand * 2,
								cutout.getHeight() + rippleExpand * 2,
								arc + focusExp + rippleExpand,
								arc + focusExp + rippleExpand);
						g2.setColor(GuideTheme.withAlpha(theme.getSpotlightRingColor(), rippleAlpha));
						g2.setStroke(new BasicStroke((float) (2.6 - rp * 1.4)));
						g2.draw(ripple);
					}
				}
			}

			// Soft breathing inner halo glow
			double pulse = animate ? (0.5 + 0.5 * Math.sin(pulsePhase)) : 0.5;
			float haloExpand = (float) (2.5 + pulse * 2.5);
			int haloAlpha = (int) Math.round(48 + pulse * 40);

			RoundRectangle2D halo = new RoundRectangle2D.Double(
					cutout.getX() - haloExpand,
					cutout.getY() - haloExpand,
					cutout.getWidth() + haloExpand * 2,
					cutout.getHeight() + haloExpand * 2,
					arc + focusExp + haloExpand,
					arc + focusExp + haloExpand);
			g2.setColor(GuideTheme.withAlpha(theme.getSpotlightRingColor(), haloAlpha));
			g2.setStroke(new BasicStroke(2.2f));
			g2.draw(halo);

			// Crisp inner accent ring
			g2.setColor(GuideTheme.withAlpha(theme.getSpotlightRingColor(), 225));
			g2.setStroke(new BasicStroke(1.8f));
			g2.draw(cutout);
		} else {
			g2.setColor(theme.getMaskColor());
			g2.fill(mask);
		}
	}

	private void paintCalloutCard(Graphics2D g2, GuideStep step) {
		Shape cardBody = buildCalloutShape();

		// Soft multi-pass ambient drop shadow
		int shadowSize = theme.getShadowSize();
		if (shadowSize > 0) {
			Color baseShadow = theme.getShadowColor();
			int maxAlpha = baseShadow.getAlpha();
			int layers = Math.min(10, shadowSize);
			for (int i = layers; i >= 1; i--) {
				float ratio = i / (float) layers;
				int alpha = Math.max(1, Math.round(maxAlpha * (1f - ratio) * (1f - ratio) * 0.45f));
				double expand = i * (shadowSize / (double) layers) * 0.65;
				double yOffset = 3.0 + i * 0.45;
				RoundRectangle2D shadowRect = new RoundRectangle2D.Double(
						currentCard.x - expand * 0.5,
						currentCard.y - expand * 0.25 + yOffset,
						currentCard.width + expand,
						currentCard.height + expand * 0.85,
						theme.getCardArc() + expand * 0.5,
						theme.getCardArc() + expand * 0.5);
				g2.setColor(GuideTheme.withAlpha(baseShadow, alpha));
				g2.fill(shadowRect);
			}
		}

		// Card surface fill
		g2.setColor(theme.getCardBackground());
		g2.fill(cardBody);

		// Subtle 3px top accent gradient bar clipped inside the rounded card
		Shape prevClip = g2.getClip();
		g2.clip(cardBody);
		GradientPaint accentBar = new GradientPaint(
				(float) currentCard.x,
				(float) currentCard.y,
				theme.getAccentColor(),
				(float) (currentCard.x + currentCard.width),
				(float) currentCard.y,
				GuideTheme.lighten(theme.getAccentColor(), 0.28f));
		g2.setPaint(accentBar);
		g2.fill(new Rectangle2D.Double(currentCard.x, currentCard.y, currentCard.width, 3.5));

		// Subtle travelling shimmer highlight across the top accent bar
		if (animate) {
			double shimmerW = 80.0;
			double sx = currentCard.x - shimmerW + shimmerProgress * (currentCard.width + shimmerW * 2.0);
			GradientPaint shimmer = new GradientPaint(
					(float) sx,
					(float) currentCard.y,
					new Color(255, 255, 255, 0),
					(float) (sx + shimmerW * 0.5),
					(float) currentCard.y,
					new Color(255, 255, 255, 105),
					true);
			g2.setPaint(shimmer);
			g2.fill(new Rectangle2D.Double(sx, currentCard.y, shimmerW, 3.5));
		}
		g2.setClip(prevClip);

		// Crisp unified border around card + arrow
		g2.setColor(theme.getCardBorderColor());
		g2.setStroke(new BasicStroke(1.0f));
		g2.draw(cardBody);
	}

	private Shape buildCalloutShape() {
		double x = currentCard.x;
		double y = currentCard.y;
		double w = currentCard.width;
		double h = currentCard.height;
		int arc = theme.getCardArc();

		RoundRectangle2D rect = new RoundRectangle2D.Double(x, y, w, h, arc, arc);
		if (!hasTargetSpotlight || resolvedPlacement == GuidePlacement.AUTO) {
			return rect;
		}

		int a = theme.getArrowSize();
		double halfBase = a * 0.85;
		Path2D arrow = new Path2D.Double();

		switch (resolvedPlacement) {
			case BOTTOM:
				arrow.moveTo(currentArrowPos, y - a);
				arrow.lineTo(currentArrowPos - halfBase, y + 1);
				arrow.lineTo(currentArrowPos + halfBase, y + 1);
				break;
			case TOP:
				arrow.moveTo(currentArrowPos, y + h + a);
				arrow.lineTo(currentArrowPos - halfBase, y + h - 1);
				arrow.lineTo(currentArrowPos + halfBase, y + h - 1);
				break;
			case RIGHT:
				arrow.moveTo(x - a, currentArrowPos);
				arrow.lineTo(x + 1, currentArrowPos - halfBase);
				arrow.lineTo(x + 1, currentArrowPos + halfBase);
				break;
			case LEFT:
				arrow.moveTo(x + w + a, currentArrowPos);
				arrow.lineTo(x + w - 1, currentArrowPos - halfBase);
				arrow.lineTo(x + w - 1, currentArrowPos + halfBase);
				break;
			default:
				return rect;
		}
		arrow.closePath();

		Area union = new Area(rect);
		union.add(new Area(arrow));
		return union;
	}

	private void paintCardHeader(Graphics2D g2, GuideStep step) {
		int headerH = measureHeaderHeight(step);
		int x = (int) Math.round(currentCard.x) + CARD_PADDING_X;
		int y = (int) Math.round(currentCard.y) + CARD_PADDING_TOP;
		int maxRight = closeBtn.getX() - 8;

		// Optional step icon
		Icon icon = step.getIcon();
		if (icon != null) {
			int iy = y + (headerH - icon.getIconHeight()) / 2;
			icon.paintIcon(this, g2, x, iy);
			x += icon.getIconWidth() + 8;
		}

		// Optional badge pill (or step counter pill if badge is explicitly set)
		String badge = step.getBadge();
		if (badge != null && !badge.trim().isEmpty()) {
			Font badgeFont = theme.getButtonFont().deriveFont(Font.BOLD, Math.max(10f, theme.getButtonFont().getSize2D() - 1.5f));
			g2.setFont(badgeFont);
			FontMetrics bfm = g2.getFontMetrics();
			int bw = bfm.stringWidth(badge) + 12;
			int bh = bfm.getHeight() + 4;
			int by = y + (headerH - bh) / 2;

			g2.setColor(theme.getBadgeBackground());
			g2.fill(new RoundRectangle2D.Double(x, by, bw, bh, bh, bh));
			g2.setColor(theme.getBadgeTextColor());
			g2.drawString(badge, x + 6, by + bfm.getAscent() + 2);
			x += bw + 8;
		}

		// Title
		g2.setFont(theme.getTitleFont());
		g2.setColor(theme.getTitleColor());
		FontMetrics fm = g2.getFontMetrics();
		String title = step.getTitle() != null ? step.getTitle() : "";
		int availW = Math.max(20, maxRight - x);
		title = ellipsize(title, fm, availW);
		int baseline = y + (headerH - fm.getHeight()) / 2 + fm.getAscent();
		g2.drawString(title, x, baseline);
	}

	private void paintCardDescription(Graphics2D g2, GuideStep step) {
		if (wrappedDescLines.isEmpty()) {
			return;
		}
		int headerH = measureHeaderHeight(step);
		Font descFont = theme.getDescriptionFont();
		FontMetrics fm = g2.getFontMetrics(descFont);
		g2.setFont(descFont);
		g2.setColor(theme.getDescriptionColor());

		float x = (float) currentCard.x + CARD_PADDING_X;
		float y = (float) currentCard.y + CARD_PADDING_TOP + headerH + 10 + fm.getAscent();

		for (TextLayout layout : wrappedDescLines) {
			if (layout != null) {
				layout.draw(g2, x, y);
			}
			y += descLineHeight;
		}
	}

	private void paintProgressDots(Graphics2D g2) {
		dotHitBoxes.clear();
		int total = steps.size();
		if (total <= 1) {
			return;
		}

		int cx = (int) Math.round(currentCard.x) + CARD_PADDING_X;
		int cy = (int) Math.round(currentCard.y + currentCard.height) - CARD_PADDING_BOTTOM - BUTTON_HEIGHT / 2;

		// If there are many steps (> 7), render clean numeric counter pill instead of crowded dots
		if (total > 7) {
			String counter = (currentIndex + 1) + " / " + total;
			g2.setFont(theme.getButtonFont().deriveFont(Font.PLAIN, Math.max(11.5f, theme.getButtonFont().getSize2D() - 0.5f)));
			g2.setColor(theme.getMutedColor());
			FontMetrics fm = g2.getFontMetrics();
			g2.drawString(counter, cx, cy + fm.getAscent() / 2 - 1);
			return;
		}

		int dotH = 6;
		int dotW = 6;
		int activeW = 18;
		int gap = 6;

		int x = cx;
		int y = cy - dotH / 2;

		for (int i = 0; i < total; i++) {
			boolean isCurrent = (i == currentIndex);
			int w = isCurrent ? activeW : dotW;
			g2.setColor(isCurrent ? theme.getAccentColor() : theme.getDotInactiveColor());
			g2.fill(new RoundRectangle2D.Double(x, y, w, dotH, dotH, dotH));
			dotHitBoxes.add(new Rectangle(x - 2, y - 6, w + 4, dotH + 12));
			x += w + gap;
		}
	}

	private static float easeOutCubic(float t) {
		float inv = 1f - Math.max(0f, Math.min(1f, t));
		return 1f - inv * inv * inv;
	}

	private static float easeInOutCubic(float t) {
		float x = Math.max(0f, Math.min(1f, t));
		return x < 0.5f ? 4f * x * x * x : 1f - (float) Math.pow(-2f * x + 2f, 3) / 2f;
	}

	private static double easeOutBackSoft(float t) {
		double x = Math.max(0f, Math.min(1f, t));
		double c1 = 1.15;
		double c3 = c1 + 1.0;
		double xm1 = x - 1.0;
		return 1.0 + c3 * xm1 * xm1 * xm1 + c1 * xm1 * xm1;
	}

	private static Rectangle2D.Double lerpRect(Rectangle2D a, Rectangle2D b, float t) {
		return new Rectangle2D.Double(
				a.getX() + (b.getX() - a.getX()) * t,
				a.getY() + (b.getY() - a.getY()) * t,
				a.getWidth() + (b.getWidth() - a.getWidth()) * t,
				a.getHeight() + (b.getHeight() - a.getHeight()) * t);
	}

	private static String ellipsize(String text, FontMetrics fm, int maxWidth) {
		if (fm.stringWidth(text) <= maxWidth) {
			return text;
		}
		String ellipsis = "...";
		int ew = fm.stringWidth(ellipsis);
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < text.length(); i++) {
			char c = text.charAt(i);
			if (fm.stringWidth(sb.toString() + c) + ew > maxWidth) {
				break;
			}
			sb.append(c);
		}
		return sb.append(ellipsis).toString();
	}

	/**
	 * Custom-painted modern pill/rounded button used inside the guide card.
	 */
	private static class GuideButton extends JButton {
		private static final long serialVersionUID = 1L;

		private enum Style {
			PRIMARY, SECONDARY, CLOSE
		}

		private final GuideTheme theme;
		private final Style style;
		private boolean ghost = false;
		private boolean hovered = false;
		private boolean pressed = false;

		private GuideButton(GuideTheme theme, Style style) {
			this.theme = theme;
			this.style = style;
			setOpaque(false);
			setContentAreaFilled(false);
			setBorderPainted(false);
			setFocusPainted(false);
			setFont(theme.getButtonFont());
			setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

			addMouseListener(new MouseAdapter() {
				@Override
				public void mouseEntered(MouseEvent e) {
					hovered = true;
					repaint();
				}

				@Override
				public void mouseExited(MouseEvent e) {
					hovered = false;
					pressed = false;
					repaint();
				}

				@Override
				public void mousePressed(MouseEvent e) {
					pressed = true;
					repaint();
				}

				@Override
				public void mouseReleased(MouseEvent e) {
					pressed = false;
					repaint();
				}
			});
		}

		static GuideButton primaryButton(GuideTheme theme) {
			return new GuideButton(theme, Style.PRIMARY);
		}

		static GuideButton secondaryButton(GuideTheme theme) {
			return new GuideButton(theme, Style.SECONDARY);
		}

		static GuideButton closeButton(GuideTheme theme) {
			return new GuideButton(theme, Style.CLOSE);
		}

		void setGhost(boolean ghost) {
			this.ghost = ghost;
			repaint();
		}

		@Override
		public Dimension getPreferredSize() {
			if (style == Style.CLOSE) {
				return new Dimension(CLOSE_BTN_SIZE, CLOSE_BTN_SIZE);
			}
			FontMetrics fm = getFontMetrics(getFont());
			String txt = getText() != null ? getText() : "";
			return new Dimension(fm.stringWidth(txt) + 28, BUTTON_HEIGHT);
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			try {
				g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);

				int w = getWidth();
				int h = getHeight();

				if (style == Style.CLOSE) {
					if (hovered || pressed) {
						g2.setColor(pressed ? theme.getSecondaryButtonHoverBg() : theme.getSecondaryButtonBg());
						g2.fill(new RoundRectangle2D.Double(0, 0, w, h, h, h));
					}
					g2.setColor(hovered ? theme.getTitleColor() : theme.getMutedColor());
					g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
					int pad = 7;
					g2.drawLine(pad, pad, w - pad, h - pad);
					g2.drawLine(w - pad, pad, pad, h - pad);
					return;
				}

				int arc = 8;
				if (style == Style.PRIMARY) {
					Color bg = theme.getAccentColor();
					if (pressed) {
						bg = GuideTheme.darken(bg, 0.14f);
					} else if (hovered) {
						bg = theme.isDark() ? GuideTheme.lighten(bg, 0.08f) : GuideTheme.darken(bg, 0.07f);
					}
					g2.setColor(bg);
					g2.fill(new RoundRectangle2D.Double(0, 0, w, h, arc, arc));
					g2.setColor(theme.getAccentTextColor());
				} else {
					if (ghost) {
						if (hovered || pressed) {
							g2.setColor(pressed ? theme.getSecondaryButtonHoverBg() : theme.getSecondaryButtonBg());
							g2.fill(new RoundRectangle2D.Double(0, 0, w, h, arc, arc));
						}
						g2.setColor(hovered ? theme.getTitleColor() : theme.getMutedColor());
					} else {
						Color bg = pressed
								? GuideTheme.darken(theme.getSecondaryButtonHoverBg(), 0.06f)
								: (hovered ? theme.getSecondaryButtonHoverBg() : theme.getSecondaryButtonBg());
						g2.setColor(bg);
						g2.fill(new RoundRectangle2D.Double(0, 0, w, h, arc, arc));
						g2.setColor(theme.getSecondaryButtonTextColor());
					}
				}

				String txt = getText();
				if (txt != null && !txt.isEmpty()) {
					g2.setFont(getFont());
					FontMetrics fm = g2.getFontMetrics();
					int tx = (w - fm.stringWidth(txt)) / 2;
					int ty = (h - fm.getHeight()) / 2 + fm.getAscent();
					g2.drawString(txt, tx, ty);
				}
			} finally {
				g2.dispose();
			}
		}
	}
}
