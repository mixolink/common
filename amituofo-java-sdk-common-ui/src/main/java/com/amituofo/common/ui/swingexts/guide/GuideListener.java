package com.amituofo.common.ui.swingexts.guide;

/**
 * Lifecycle listener for a {@link GuideTour}.
 */
public interface GuideListener {

	default void onStart() {
	}

	default void onStepChanged(int stepIndex, GuideStep step) {
	}

	default void onSkip(int stepIndex) {
	}

	default void onFinish() {
	}
}
