package com.amituofo.common.ui.swingexts.guide;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Coordinates multiple {@link GuideTour} instances registered from different UI panels/modules
 * under the same group name.
 *
 * <ul>
 *   <li>Tracks expected member count ({@link #define(String, int)}) and waits until all members arrive.</li>
 *   <li>Deduplicates registrations by tour {@code id} so repeated panel instantiations never register twice.</li>
 *   <li>Sorts member tours by explicit {@code order} (or auto-incrementing registration order when omitted).</li>
 *   <li>Merges all unshown steps into one cohesive multi-step {@link GuideTour}, automatically choosing
 *       single-step (Finish only) vs. multi-step (Skip / Previous / Next / Finish) controls.</li>
 * </ul>
 */
public final class GuideGroup {

	private static final Map<String, GuideGroup> GROUPS = new ConcurrentHashMap<>();

	private final String name;
	private int expectedCount = 1;
	private int arrivedCount = 0;
	private int nextAutoOrder = 0;
	private int sequenceCounter = 0;
	private boolean triggered = false;

	private final Set<String> registeredTourIds = new HashSet<>();
	private final List<GroupEntry> pendingEntries = new ArrayList<>();

	private GuideGroup(String name) {
		this.name = name;
	}

	/**
	 * Defines (or updates) a guide group with the expected number of participating tours.
	 */
	public static GuideGroup define(String groupName, int expectedCount) {
		GuideGroup group = getOrCreate(groupName);
		synchronized (group) {
			group.expectedCount = Math.max(1, expectedCount);
			group.tryTriggerIfReadyLocked();
		}
		return group;
	}

	/**
	 * Resets runtime registration state for the specified group (e.g. for replaying or tests).
	 */
	public static void reset(String groupName) {
		if (groupName == null) {
			return;
		}
		GROUPS.remove(groupName);
	}

	static GuideGroup getOrCreate(String groupName) {
		if (groupName == null || groupName.trim().isEmpty()) {
			throw new IllegalArgumentException("groupName must not be blank");
		}
		return GROUPS.computeIfAbsent(groupName, GuideGroup::new);
	}

	synchronized boolean register(GuideTour tour, boolean onlyIfFirstTime, boolean waitForVisible) {
		if (tour == null || tour.getStepsInternal().isEmpty()) {
			return false;
		}

		String tourId = tour.getGuideId();
		if (tourId != null && !tourId.trim().isEmpty()) {
			if (!registeredTourIds.add(tourId)) {
				// Same tour id already registered in this group -> ignore duplicate instantiation
				return false;
			}
		}

		arrivedCount++;

		int assignedOrder;
		if (tour.hasExplicitOrder()) {
			assignedOrder = tour.getOrder();
			if (assignedOrder >= nextAutoOrder) {
				nextAutoOrder = assignedOrder + 1;
			}
		} else {
			assignedOrder = nextAutoOrder++;
		}

		boolean alreadyShown = onlyIfFirstTime && tour.isShownBefore();
		if (!alreadyShown) {
			pendingEntries.add(new GroupEntry(tour, assignedOrder, sequenceCounter++, waitForVisible));
		}

		tryTriggerIfReadyLocked();
		return !alreadyShown;
	}

	private void tryTriggerIfReadyLocked() {
		if (triggered || arrivedCount < expectedCount) {
			return;
		}
		triggered = true;

		if (pendingEntries.isEmpty()) {
			return;
		}

		List<GroupEntry> sorted = new ArrayList<>(pendingEntries);
		sorted.sort(Comparator.comparingInt((GroupEntry e) -> e.order)
				.thenComparingInt(e -> e.sequence));

		GuideTour primary = sorted.get(0).tour;
		boolean shouldWaitForVisible = false;
		int maxDelay = 0;

		GuideTour merged = GuideTour.of(primary.getOwnerComponentInternal())
				.theme(primary.getThemeInternal())
				.storage(primary.getStorageInternal())
				.animate(primary.isAnimateInternal())
				.dismissOnOutsideClick(primary.isDismissOnOutsideClickInternal())
				.markShownOnSkip(primary.isMarkShownOnSkipInternal())
				.texts(
						primary.getSkipTextInternal(),
						primary.getPrevTextInternal(),
						primary.getNextTextInternal(),
						primary.getFinishTextInternal());

		final List<GuideTour> memberTours = new ArrayList<>(sorted.size());
		for (GroupEntry entry : sorted) {
			GuideTour member = entry.tour;
			memberTours.add(member);
			if (entry.waitForVisible) {
				shouldWaitForVisible = true;
			}
			maxDelay = Math.max(maxDelay, member.getDelayMsInternal());
			for (GuideStep step : member.getStepsInternal()) {
				merged.addStep(step);
			}
		}

		merged.delay(maxDelay);
		merged.listener(new GuideListener() {
			@Override
			public void onStart() {
				for (GuideTour member : memberTours) {
					GuideListener l = member.getListenerInternal();
					if (l != null) {
						l.onStart();
					}
				}
			}

			@Override
			public void onStepChanged(int stepIndex, GuideStep step) {
				for (GuideTour member : memberTours) {
					GuideListener l = member.getListenerInternal();
					if (l != null) {
						l.onStepChanged(stepIndex, step);
					}
				}
			}

			@Override
			public void onSkip(int stepIndex) {
				if (primary.isMarkShownOnSkipInternal() && primary.getStorageInternal() != null) {
					primary.getStorageInternal().markShown(name);
				}
				for (GuideTour member : memberTours) {
					if (member.isMarkShownOnSkipInternal()) {
						member.markShownInternal();
					}
					GuideListener l = member.getListenerInternal();
					if (l != null) {
						l.onSkip(stepIndex);
					}
				}
			}

			@Override
			public void onFinish() {
				if (primary.getStorageInternal() != null) {
					primary.getStorageInternal().markShown(name);
				}
				for (GuideTour member : memberTours) {
					member.markShownInternal();
					GuideListener l = member.getListenerInternal();
					if (l != null) {
						l.onFinish();
					}
				}
			}
		});

		if (shouldWaitForVisible) {
			merged.showWhenVisible();
		} else {
			merged.show();
		}
	}

	public String getName() {
		return name;
	}

	private static final class GroupEntry {
		final GuideTour tour;
		final int order;
		final int sequence;
		final boolean waitForVisible;

		GroupEntry(GuideTour tour, int order, int sequence, boolean waitForVisible) {
			this.tour = tour;
			this.order = order;
			this.sequence = sequence;
			this.waitForVisible = waitForVisible;
		}
	}
}
