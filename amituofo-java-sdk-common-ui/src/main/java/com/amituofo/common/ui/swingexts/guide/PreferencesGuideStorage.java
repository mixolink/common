package com.amituofo.common.ui.swingexts.guide;

import java.util.prefs.Preferences;

/**
 * Default {@link GuideStorage} backed by {@link Preferences}.
 */
public class PreferencesGuideStorage implements GuideStorage {

	private static final String KEY_PREFIX = "guide.shown.";
	private final Preferences prefs;

	public PreferencesGuideStorage() {
		this(Preferences.userNodeForPackage(PreferencesGuideStorage.class));
	}

	public PreferencesGuideStorage(Class<?> scopeClass) {
		this(Preferences.userNodeForPackage(scopeClass));
	}

	public PreferencesGuideStorage(Preferences prefs) {
		this.prefs = prefs;
	}

	@Override
	public boolean isShown(String guideId) {
		if (guideId == null || guideId.trim().isEmpty()) {
			return false;
		}
		return prefs.getBoolean(KEY_PREFIX + guideId, false);
	}

	@Override
	public void markShown(String guideId) {
		if (guideId == null || guideId.trim().isEmpty()) {
			return;
		}
		prefs.putBoolean(KEY_PREFIX + guideId, true);
		try {
			prefs.flush();
		} catch (Exception ignored) {
		}
	}

	@Override
	public void reset(String guideId) {
		if (guideId == null || guideId.trim().isEmpty()) {
			return;
		}
		prefs.remove(KEY_PREFIX + guideId);
		try {
			prefs.flush();
		} catch (Exception ignored) {
		}
	}
}
