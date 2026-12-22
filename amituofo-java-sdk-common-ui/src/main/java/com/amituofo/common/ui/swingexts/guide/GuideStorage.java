package com.amituofo.common.ui.swingexts.guide;

/**
 * Persistence abstraction for tracking whether a guide tour has already been shown.
 */
public interface GuideStorage {

	boolean isShown(String guideId);

	void markShown(String guideId);

	void reset(String guideId);
}
