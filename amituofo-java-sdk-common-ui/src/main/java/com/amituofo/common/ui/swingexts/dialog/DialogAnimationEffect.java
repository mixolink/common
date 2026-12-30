package com.amituofo.common.ui.swingexts.dialog;

/**
 * 沉稳克制的 Swing 弹窗视觉过渡风格
 */
public enum DialogAnimationEffect {
	/** 无过渡效果，直接原生显示 */
	NONE,
	/**
	 * 沉稳聚焦（默认）：
	 * - 常规带标题栏 JDialog：原生瞬时显示，父窗口 110ms 极轻压暗聚焦，关闭后 90ms 柔和淡出（零缺标题栏、零闪烁）
	 * - 无边框 JDialog：叠加真窗口 110ms 微淡入 + 6px 上浮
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
