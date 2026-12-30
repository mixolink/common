package com.amituofo.common.ui.swingexts.dialog;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

import com.formdev.flatlaf.FlatLaf;

/**
 * 父窗口聚焦遮罩与轻柔焦渲染工具（不截取 JDialog 本体，确保零缺标题栏、零闪烁）
 */
final class DialogAnimationRenderer {

	private DialogAnimationRenderer() {
	}

	/**
	 * 解析默认遮罩透明度：浅色主题克制压暗 (~15%)，深色主题稍深 (~30%)
	 */
	static int resolveDimAlpha(int configuredAlpha, DialogAnimationEffect effect) {
		if (configuredAlpha >= 0) {
			return configuredAlpha;
		}
		boolean dark = FlatLaf.isLafDark();
		if (effect == DialogAnimationEffect.SOFT_FROST) {
			return dark ? 48 : 20;
		}
		return dark ? 76 : 38;
	}

	/**
	 * 生成极轻柔焦底图（1/2 缩放 + 1-pass 半径 1 盒式模糊，保留底层轮廓避免发糊）
	 */
	static BufferedImage captureSoftBlur(Container contentPane) {
		if (contentPane == null || contentPane.getWidth() <= 4 || contentPane.getHeight() <= 4) {
			return null;
		}
		int w = Math.max(1, contentPane.getWidth() / 2);
		int h = Math.max(1, contentPane.getHeight() / 2);
		BufferedImage small = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g2 = small.createGraphics();
		g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		g2.scale(0.5, 0.5);
		contentPane.printAll(g2);
		g2.dispose();

		int[] pixels = small.getRGB(0, 0, w, h, null, 0, w);
		int[] temp = new int[pixels.length];
		boxBlurH(pixels, temp, w, h, 1);
		boxBlurV(temp, pixels, w, h, 1);
		small.setRGB(0, 0, w, h, pixels, 0, w);
		return small;
	}

	static void paintBackdrop(Graphics2D g2, int width, int height, DialogAnimationEffect effect,
			BufferedImage softBlur, float alphaFactor, int dimAlpha) {
		float clamped = clamp01(alphaFactor);
		if (clamped <= 0f) {
			return;
		}
		if (effect == DialogAnimationEffect.SOFT_FROST && softBlur != null) {
			g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
			g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, clamped * 0.55f));
			g2.drawImage(softBlur, 0, 0, width, height, null);
			g2.setComposite(AlphaComposite.SrcOver);
		}
		if (dimAlpha > 0) {
			g2.setColor(new Color(0, 0, 0, Math.round(dimAlpha * clamped)));
			g2.fillRect(0, 0, width, height);
		}
	}

	private static void boxBlurH(int[] src, int[] dst, int w, int h, int radius) {
		int div = radius * 2 + 1;
		for (int y = 0; y < h; y++) {
			int row = y * w;
			for (int x = 0; x < w; x++) {
				int r = 0, g = 0, b = 0;
				for (int k = -radius; k <= radius; k++) {
					int idx = Math.max(0, Math.min(w - 1, x + k));
					int rgb = src[row + idx];
					r += (rgb >> 16) & 0xFF;
					g += (rgb >> 8) & 0xFF;
					b += rgb & 0xFF;
				}
				dst[row + x] = (0xFF << 24) | ((r / div) << 16) | ((g / div) << 8) | (b / div);
			}
		}
	}

	private static void boxBlurV(int[] src, int[] dst, int w, int h, int radius) {
		int div = radius * 2 + 1;
		for (int x = 0; x < w; x++) {
			for (int y = 0; y < h; y++) {
				int r = 0, g = 0, b = 0;
				for (int k = -radius; k <= radius; k++) {
					int idy = Math.max(0, Math.min(h - 1, y + k));
					int rgb = src[idy * w + x];
					r += (rgb >> 16) & 0xFF;
					g += (rgb >> 8) & 0xFF;
					b += rgb & 0xFF;
				}
				dst[y * w + x] = (0xFF << 24) | ((r / div) << 16) | ((g / div) << 8) | (b / div);
			}
		}
	}

	static float clamp01(float v) {
		return Math.max(0f, Math.min(1f, v));
	}

	static float easeOutQuad(float t) {
		float p = 1f - clamp01(t);
		return 1f - p * p;
	}

	static float easeOutCubic(float t) {
		float p = 1f - clamp01(t);
		return 1f - p * p * p;
	}
}
