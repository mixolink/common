package com.amituofo.common.ui.action;

public interface ActiveAction {
	void deactiving();

	void activing();
	
	boolean isActivated();

	void forceDeactiving();

	void forceActiving();
}
