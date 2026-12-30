package com.amituofo.common.ui.swingexts.dialog;

/**
 * 弹窗视觉过渡配置项（链式调用）
 */
public class DialogAnimationOptions {
	private DialogAnimationEffect effect;
	/** 背景聚焦淡入时长（在 dialog 弹出前完成，默认 100ms，干脆不拖沓） */
	private int backdropOpenDurationMs = 100;
	/** 无边框窗口本体淡入时长（默认 140ms） */
	private int openDurationMs = 140;
	/** 关闭时淡出时长（默认 95ms） */
	private int closeDurationMs = 95;
	/** 背景压暗透明度（0-255）；< 0 表示根据 FlatLaf 浅色/深色主题自动适配 */
	private int backdropDimAlpha = -1;
	/** 无边框窗口淡入时的轻微上浮距离（像素，默认 10px） */
	private int undecoratedSlidePx = 10;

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

	public DialogAnimationOptions backdropOpenDurationMs(int backdropOpenDurationMs) {
		this.backdropOpenDurationMs = Math.max(1, backdropOpenDurationMs);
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

	public int getBackdropOpenDurationMs() {
		return backdropOpenDurationMs;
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
