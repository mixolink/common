package com.amituofo.common.ui.swingexts.component;

import java.awt.LayoutManager;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import com.amituofo.common.api.DestroyListener;
import com.amituofo.common.ui.action.CardAction;
import com.amituofo.common.ui.listener.ActiveListener;
import com.amituofo.common.ui.util.UIUtils;

public abstract class JECardPanel extends JEPanel implements CardAction {
	private AtomicBoolean activated = new AtomicBoolean(false);
	private List<ActiveListener> activeListeners = null;

	public JECardPanel() {
		super();
	}

	public JECardPanel(LayoutManager layout) {
		super(layout);
	}

	@Override
	public void addActiveListener(ActiveListener listener) {
		if (listener == null) {
			return;
		}

		if (activeListeners == null) {
			activeListeners = new ArrayList<>();
		}

		activeListeners.add(listener);
	}

	@Override
	public synchronized void destroy() {
		synchronized (activated) {
			activeListeners = null;
			super.destroy();
		}
	}

	@Override
	public void forceActiving() {
		_Activing_();
	}

	@Override
	public void forceDeactiving() {
		_Deactiving_();
	}

	@Override
	public void deactiving() {
		synchronized (activated) {
			if (isDestroyed()) {
				return;
			}

			if (activated.get() == false) {
				return;
			}
			activated.set(false);
			_Deactiving_();

			if (activeListeners != null) {
				for (ActiveListener activeListener : activeListeners) {
					try {
						activeListener.deactived();
					} catch (Exception e) {
						e.printStackTrace();
					}
				}
			}
		}
	}

	protected abstract void _Deactiving_();

	@Override
	public void activing() {
		synchronized (activated) {
			if (isDestroyed()) {
				return;
			}

			if (activated.get()) {
				return;
			}
			activated.set(true);
			_Activing_();

			if (activeListeners != null) {
				for (ActiveListener activeListener : activeListeners) {
					try {
						activeListener.actived();
					} catch (Exception e) {
						e.printStackTrace();
					}
				}
			}
		}
	}

	protected abstract void _Activing_();

	@Override
	public boolean isActivated() {
		return activated.get();
	}

}
