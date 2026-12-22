package com.amituofo.common.ui.swingexts.guide;

import java.awt.Component;
import java.awt.Window;
import java.awt.event.HierarchyEvent;
import java.awt.event.HierarchyListener;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Supplier;

import javax.swing.Icon;
import javax.swing.RootPaneContainer;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 * Fluent entry point for building and displaying a first-use onboarding / feature guide tour
 * on any Swing {@link javax.swing.JFrame}, {@link javax.swing.JDialog}, or child {@link Component}.
 *
 * <p>Supports both standalone tours and cross-panel coordinated {@link GuideGroup} queues:
 * <pre>{@code
 * // Define a group expecting 2 tours from different panels
 * GuideTour.defineGroup("main.home", 2);
 *
 * // Panel A
 * GuideTour.of(btnEntrys)
 *     .group("main.home")
 *     .order(1)
 *     .id("guide.entrys")
 *     .addStep(btnEntrys, "Entries", "Manage your connections.", icon)
 *     .showWhenVisibleIfFirstTime();
 *
 * // Panel B
 * GuideTour.of(btnPicker)
 *     .group("main.home")
 *     .order(2)
 *     .id("guide.picker")
 *     .addStep(btnPicker, "Quick Switch", "Hover to open the picker.", icon)
 *     .showWhenVisibleIfFirstTime();
 * }</pre>
 */
public class GuideTour {

	public static final int DEFAULT_DELAY_MS = 1000;

	private static volatile GuideStorage defaultStorage = new PreferencesGuideStorage();
	private static volatile int defaultDelayMs = DEFAULT_DELAY_MS;
	private static volatile String defaultSkipText;
	private static volatile String defaultPrevText;
	private static volatile String defaultNextText;
	private static volatile String defaultFinishText;

	private static final Set<String> REGISTERED_STANDALONE_IDS = Collections.synchronizedSet(new HashSet<>());

	static {
		boolean zh = Locale.CHINESE.getLanguage().equals(Locale.getDefault().getLanguage());
		defaultSkipText = zh ? "跳过" : "Skip";
		defaultPrevText = zh ? "上一步" : "Previous";
		defaultNextText = zh ? "下一步" : "Next";
		defaultFinishText = zh ? "完成" : "Finish";
	}

	private final Component ownerComponent;
	private final List<GuideStep> steps = new ArrayList<>();

	private String guideId;
	private String groupName;
	private boolean hasExplicitOrder = false;
	private int order = 0;

	private GuideTheme theme;
	private GuideStorage storage = defaultStorage;
	private GuideListener listener;

	private int delayMs = defaultDelayMs;
	private boolean animate = true;
	private boolean dismissOnOutsideClick = false;
	private boolean markShownOnSkip = true;

	private String skipText = defaultSkipText;
	private String prevText = defaultPrevText;
	private String nextText = defaultNextText;
	private String finishText = defaultFinishText;

	private GuideOverlayPane activeOverlay;
	private Timer pendingTimer;
	private boolean dismissed = false;

	private GuideTour(Component ownerComponent) {
		this.ownerComponent = ownerComponent;
	}

	/**
	 * Creates a guide tour attached to the given {@link RootPaneContainer} (e.g. JFrame or JDialog)
	 * or any child {@link Component} inside it.
	 */
	public static GuideTour of(Component ownerOrChild) {
		return new GuideTour(ownerOrChild);
	}

	/**
	 * Defines a named {@link GuideGroup} with the expected number of participating tours.
	 * The group triggers automatically once all expected tours have registered.
	 */
	public static GuideGroup defineGroup(String groupName, int expectedCount) {
		return GuideGroup.define(groupName, expectedCount);
	}

	/**
	 * Resets runtime state for a {@link GuideGroup}.
	 */
	public static void resetGroup(String groupName) {
		GuideGroup.reset(groupName);
	}

	/**
	 * Sets the process-wide default {@link GuideStorage} used by all subsequently created tours.
	 */
	public static void setDefaultStorage(GuideStorage storage) {
		if (storage != null) {
			defaultStorage = storage;
		}
	}

	/**
	 * Sets the process-wide default lazy initialization delay in milliseconds (default {@value #DEFAULT_DELAY_MS}ms).
	 */
	public static void setDefaultDelayMs(int delayMs) {
		defaultDelayMs = Math.max(0, delayMs);
	}

	/**
	 * Sets process-wide default button texts for all subsequently created tours.
	 */
	public static void setDefaultTexts(String skipText, String prevText, String nextText, String finishText) {
		if (skipText != null) defaultSkipText = skipText;
		if (prevText != null) defaultPrevText = prevText;
		if (nextText != null) defaultNextText = nextText;
		if (finishText != null) defaultFinishText = finishText;
	}

	/**
	 * Unique identifier used for deduplication (each id can only join once) and {@link GuideStorage} persistence.
	 */
	public GuideTour id(String guideId) {
		this.guideId = guideId;
		return this;
	}

	/**
	 * Assigns this tour to a named {@link GuideGroup}.
	 */
	public GuideTour group(String groupName) {
		this.groupName = groupName;
		return this;
	}

	/**
	 * Assigns this tour to a named {@link GuideGroup} and ensures its expected member count.
	 */
	public GuideTour group(String groupName, int expectedCount) {
		this.groupName = groupName;
		GuideGroup.define(groupName, expectedCount);
		return this;
	}

	/**
	 * Sets an explicit display order within a {@link GuideGroup} (lower values appear first).
	 * When omitted, an auto-incrementing order is assigned upon joining the group.
	 */
	public GuideTour order(int order) {
		this.order = order;
		this.hasExplicitOrder = true;
		return this;
	}

	/**
	 * Sets a custom {@link GuideTheme}. Defaults to {@link GuideTheme#auto()}.
	 */
	public GuideTour theme(GuideTheme theme) {
		this.theme = theme;
		return this;
	}

	/**
	 * Sets a custom {@link GuideStorage} backend for first-time persistence.
	 */
	public GuideTour storage(GuideStorage storage) {
		if (storage != null) {
			this.storage = storage;
		}
		return this;
	}

	/**
	 * Registers a lifecycle {@link GuideListener}.
	 */
	public GuideTour listener(GuideListener listener) {
		this.listener = listener;
		return this;
	}

	/**
	 * Sets the lazy-load delay in milliseconds before initializing and showing the guide overlay.
	 * Defaults to {@value #DEFAULT_DELAY_MS}ms to avoid competing with startup CPU and provide a smoother entrance.
	 * Use {@code 0} to display immediately.
	 */
	public GuideTour delay(int delayMs) {
		this.delayMs = Math.max(0, delayMs);
		return this;
	}

	/**
	 * Enables or disables smooth fade, spotlight transition, and breathing halo animations.
	 */
	public GuideTour animate(boolean animate) {
		this.animate = animate;
		return this;
	}

	/**
	 * Whether clicking on the dimmed backdrop outside the callout card closes the guide.
	 * Defaults to {@code false}.
	 */
	public GuideTour dismissOnOutsideClick(boolean dismissOnOutsideClick) {
		this.dismissOnOutsideClick = dismissOnOutsideClick;
		return this;
	}

	/**
	 * Whether skipping/closing the guide early should still mark it as shown in {@link GuideStorage}.
	 * Defaults to {@code true}.
	 */
	public GuideTour markShownOnSkip(boolean markShownOnSkip) {
		this.markShownOnSkip = markShownOnSkip;
		return this;
	}

	/**
	 * Customizes button texts (useful for i18n).
	 */
	public GuideTour texts(String skipText, String prevText, String nextText, String finishText) {
		if (skipText != null) this.skipText = skipText;
		if (prevText != null) this.prevText = prevText;
		if (nextText != null) this.nextText = nextText;
		if (finishText != null) this.finishText = finishText;
		return this;
	}

	public GuideTour finishText(String finishText) {
		if (finishText != null) {
			this.finishText = finishText;
		}
		return this;
	}

	public GuideTour addStep(GuideStep step) {
		if (step != null) {
			steps.add(step);
		}
		return this;
	}

	public GuideTour addStep(Component target, String title, String description) {
		return addStep(GuideStep.builder(target).title(title).description(description).build());
	}

	public GuideTour addStep(Component target, String title, String description, GuidePlacement placement) {
		return addStep(GuideStep.builder(target).title(title).description(description).placement(placement).build());
	}

	public GuideTour addStep(Component target, String title, String description, Icon icon) {
		return addStep(GuideStep.builder(target).title(title).description(description).icon(icon).build());
	}

	public GuideTour addStep(Component target, String title, String description, Icon icon, String badge) {
		return addStep(GuideStep.builder(target).title(title).description(description).icon(icon).badge(badge).build());
	}

	public GuideTour addStep(Supplier<Component> targetSupplier, String title, String description) {
		return addStep(GuideStep.builder(targetSupplier).title(title).description(description).build());
	}

	/**
	 * Shows the guide (or joins its configured {@link GuideGroup}) only if not already shown for {@link #id(String)}.
	 *
	 * @return {@code true} if scheduled/enqueued, {@code false} if already shown, duplicate, or empty.
	 */
	public boolean showIfFirstTime() {
		if (steps.isEmpty()) {
			return false;
		}
		if (hasGroup()) {
			return GuideGroup.getOrCreate(groupName).register(this, true, false);
		}
		if (isShownBefore() || !claimStandaloneId()) {
			return false;
		}
		show();
		return true;
	}

	/**
	 * Waits until the owner component becomes visible on screen (or joins its configured {@link GuideGroup}),
	 * then shows the guide once if not already shown for {@link #id(String)}.
	 *
	 * @return {@code true} if scheduled/enqueued, {@code false} if already shown, duplicate, or empty.
	 */
	public boolean showWhenVisibleIfFirstTime() {
		if (steps.isEmpty() || ownerComponent == null) {
			return false;
		}
		if (hasGroup()) {
			return GuideGroup.getOrCreate(groupName).register(this, true, true);
		}
		if (isShownBefore() || !claimStandaloneId()) {
			return false;
		}
		showWhenVisible(true);
		return true;
	}

	/**
	 * Waits until the owner component becomes visible on screen (or joins its configured {@link GuideGroup}),
	 * then shows the guide.
	 */
	public void showWhenVisible() {
		if (steps.isEmpty() || ownerComponent == null) {
			return;
		}
		if (hasGroup()) {
			GuideGroup.getOrCreate(groupName).register(this, false, true);
			return;
		}
		showWhenVisible(false);
	}

	/**
	 * Forces the guide to display (or joins its configured {@link GuideGroup}), honoring {@link #delay(int)}.
	 */
	public void show() {
		if (steps.isEmpty()) {
			return;
		}
		if (hasGroup()) {
			GuideGroup.getOrCreate(groupName).register(this, false, false);
			return;
		}
		dismissed = false;
		scheduleShow(false);
	}

	private boolean hasGroup() {
		return groupName != null && !groupName.trim().isEmpty();
	}

	private boolean claimStandaloneId() {
		if (guideId == null || guideId.trim().isEmpty()) {
			return true;
		}
		return REGISTERED_STANDALONE_IDS.add(guideId);
	}

	private void showWhenVisible(final boolean onlyIfFirstTime) {
		dismissed = false;
		if (ownerComponent.isShowing()) {
			scheduleShow(onlyIfFirstTime);
			return;
		}

		ownerComponent.addHierarchyListener(new HierarchyListener() {
			@Override
			public void hierarchyChanged(HierarchyEvent e) {
				if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) == 0 || !ownerComponent.isShowing()) {
					return;
				}
				ownerComponent.removeHierarchyListener(this);
				if (dismissed || (onlyIfFirstTime && isShownBefore())) {
					return;
				}
				scheduleShow(onlyIfFirstTime);
			}
		});
	}

	private void scheduleShow(final boolean onlyIfFirstTime) {
		Runnable scheduler = new Runnable() {
			@Override
			public void run() {
				cancelPendingTimer();
				if (dismissed || (onlyIfFirstTime && isShownBefore())) {
					return;
				}
				if (delayMs <= 0) {
					showNow(onlyIfFirstTime);
					return;
				}
				pendingTimer = new Timer(delayMs, e -> {
					pendingTimer = null;
					showNow(onlyIfFirstTime);
				});
				pendingTimer.setRepeats(false);
				pendingTimer.start();
			}
		};

		if (SwingUtilities.isEventDispatchThread()) {
			scheduler.run();
		} else {
			SwingUtilities.invokeLater(scheduler);
		}
	}

	private void showNow(boolean onlyIfFirstTime) {
		if (dismissed || steps.isEmpty()) {
			return;
		}
		if (onlyIfFirstTime && isShownBefore()) {
			return;
		}
		if (ownerComponent != null && !ownerComponent.isShowing()) {
			return;
		}
		RootPaneContainer container = resolveContainer(ownerComponent);
		if (container == null) {
			return;
		}
		GuideTheme effectiveTheme = theme != null ? theme : GuideTheme.auto();
		GuideListener wrappedListener = new GuideListener() {
			@Override
			public void onStart() {
				if (listener != null) {
					listener.onStart();
				}
			}

			@Override
			public void onStepChanged(int stepIndex, GuideStep step) {
				if (listener != null) {
					listener.onStepChanged(stepIndex, step);
				}
			}

			@Override
			public void onSkip(int stepIndex) {
				if (markShownOnSkip) {
					markShownInternal();
				}
				activeOverlay = null;
				if (listener != null) {
					listener.onSkip(stepIndex);
				}
			}

			@Override
			public void onFinish() {
				markShownInternal();
				activeOverlay = null;
				if (listener != null) {
					listener.onFinish();
				}
			}
		};

		activeOverlay = new GuideOverlayPane(
				container,
				steps,
				effectiveTheme,
				wrappedListener,
				animate,
				dismissOnOutsideClick,
				skipText,
				prevText,
				nextText,
				finishText);
		activeOverlay.start();
	}

	private void cancelPendingTimer() {
		if (pendingTimer != null) {
			pendingTimer.stop();
			pendingTimer = null;
		}
	}

	/**
	 * Programmatically dismisses the active guide overlay or cancels a pending delayed launch.
	 */
	public void dismiss() {
		dismissed = true;
		Runnable r = () -> {
			cancelPendingTimer();
			if (activeOverlay != null) {
				activeOverlay.dismiss();
			}
		};
		if (SwingUtilities.isEventDispatchThread()) {
			r.run();
		} else {
			SwingUtilities.invokeLater(r);
		}
	}

	/**
	 * Resets the persisted first-time flag for this tour's {@link #id(String)}.
	 */
	public GuideTour resetFirstTime() {
		if (guideId != null && !guideId.trim().isEmpty()) {
			REGISTERED_STANDALONE_IDS.remove(guideId);
			storage.reset(guideId);
		}
		return this;
	}

	public boolean isShownBefore() {
		return guideId != null && !guideId.trim().isEmpty() && storage.isShown(guideId);
	}

	public String getGuideId() {
		return guideId;
	}

	public boolean hasExplicitOrder() {
		return hasExplicitOrder;
	}

	public int getOrder() {
		return order;
	}

	// Package-private accessors for GuideGroup merging
	Component getOwnerComponentInternal() {
		return ownerComponent;
	}

	List<GuideStep> getStepsInternal() {
		return steps;
	}

	GuideTheme getThemeInternal() {
		return theme;
	}

	GuideStorage getStorageInternal() {
		return storage;
	}

	GuideListener getListenerInternal() {
		return listener;
	}

	int getDelayMsInternal() {
		return delayMs;
	}

	boolean isAnimateInternal() {
		return animate;
	}

	boolean isDismissOnOutsideClickInternal() {
		return dismissOnOutsideClick;
	}

	boolean isMarkShownOnSkipInternal() {
		return markShownOnSkip;
	}

	String getSkipTextInternal() {
		return skipText;
	}

	String getPrevTextInternal() {
		return prevText;
	}

	String getNextTextInternal() {
		return nextText;
	}

	String getFinishTextInternal() {
		return finishText;
	}

	void markShownInternal() {
		if (guideId != null && !guideId.trim().isEmpty()) {
			storage.markShown(guideId);
		}
	}

	private static RootPaneContainer resolveContainer(Component comp) {
		if (comp == null) {
			return null;
		}
		if (comp instanceof RootPaneContainer) {
			return (RootPaneContainer) comp;
		}
		Window win = SwingUtilities.getWindowAncestor(comp);
		if (win instanceof RootPaneContainer) {
			return (RootPaneContainer) win;
		}
		return null;
	}
}
