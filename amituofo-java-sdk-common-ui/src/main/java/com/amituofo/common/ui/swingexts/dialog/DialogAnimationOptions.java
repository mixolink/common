package com.amituofo.common.ui.swingexts.dialog;

/**
 * 弹窗视觉过渡配置项（链式调用）
 */
public class DialogAnimationOptions {
	private DialogAnimationEffect effect;
	private int openDurationMs = 160;
	private int closeDurationMs = 110;
	/** 背景压暗透明度（0-255）；< 0 表示根据 FlatLaf 浅色/深色主题自动适配 */
	private int backdropDimAlpha = -1;
	/** 无边框窗口淡入时的轻微上浮距离（像素，默认 12px） */
	private int undecoratedSlidePx = 12;

	public static DialogAnimationOptions create() {
		return new DialogAnimationOptions();
	}

	public static DialogAnimationOptions of(DialogAnimationEffect effect) {
		return new DialogAnimationOptions().effect(effect);
	}

	public DialogAnimationOptions effect(DialogAnimationEffect effect) {
		this.effect = effect;
		return this;
	}

	public DialogAnimationOptions openDurationMs(int openDurationMs) {
		this.openDurationMs = Math.max(1, openDurationMs);
		return this;
	}

	public DialogAnimationOptions closeDurationMs(int closeDurationMs) {
		this.closeDurationMs = Math.max(1, closeDurationMs);
		return this;
	}

	/**
	 * 指定父窗口背景压暗透明度（0-255）；不设置则按浅色/深色主题自动匹配
	 */
	public DialogAnimationOptions backdropDimAlpha(int backdropDimAlpha) {
		this.backdropDimAlpha = Math.max(0, Math.min(255, backdropDimAlpha));
		return this;
	}

	/**
	 * 仅对 undecorated 无边框 JDialog 生效的轻微上浮像素（设为 0 则纯淡入）
	 */
	public DialogAnimationOptions undecoratedSlidePx(int undecoratedSlidePx) {
		this.undecoratedSlidePx = Math.max(0, undecoratedSlidePx);
		return this;
	}

	public DialogAnimationEffect getEffect() {
		return effect;
	}

	public int getOpenDurationMs() {
		return openDurationMs;
	}

	public int getCloseDurationMs() {
		return closeDurationMs;
	}

	public int getBackdropDimAlpha() {
		return backdropDimAlpha;
	}

	public int getUndecoratedSlidePx() {
		return undecoratedSlidePx;
	}
}
