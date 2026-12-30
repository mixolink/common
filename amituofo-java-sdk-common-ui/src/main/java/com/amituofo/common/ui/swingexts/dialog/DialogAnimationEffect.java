package com.amituofo.common.ui.swingexts.dialog;

/**
 * 沉稳克制的 Swing 弹窗视觉过渡风格
 */
public enum DialogAnimationEffect {
	/** 无过渡效果，直接原生显示 */
	NONE,
	/**
	 * 沉稳聚焦（默认）：
	 * - 先在父窗口平滑完成柔和压暗聚焦，再弹出 JDialog，关闭后柔和淡出（零缺标题栏、零闪烁）
	 * - 无边框 JDialog：叠加真窗口微淡入 + 轻微上浮
	 */
	CALM_DIM,
	/**
	 * 轻柔焦聚焦：
	 * 在 CALM_DIM 基础上叠加低半径柔和毛玻璃，景深感更强但保持克制
	 */
	SOFT_FROST,
	/**
	 * 仅真窗口极速淡入（不在父窗口叠加遮罩，适合轻量气泡/无边框提示框）
	 */
	FADE_ONLY
}
