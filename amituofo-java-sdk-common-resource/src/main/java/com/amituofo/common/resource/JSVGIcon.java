package com.amituofo.common.resource;

import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.net.URL;
import java.util.function.Supplier;

import javax.swing.Icon;
import javax.swing.ImageIcon;

import com.github.weisj.jsvg.SVGDocument;
import com.github.weisj.jsvg.attributes.ViewBox;

public class JSVGIcon implements Icon {
	private volatile SVGDocument document;
	private Supplier<SVGDocument> documentSupplier;
	private final int width;
	private final int height;
	private URL url;

	public JSVGIcon(SVGDocument document, int width, int height) {
		this.document = document;
		this.width = width;
		this.height = height;
	}

	public JSVGIcon(URL url, SVGDocument document, int width, int height) {
		this.url = url;
		this.document = document;
		this.width = width;
		this.height = height;
	}

	public JSVGIcon(URL url, Supplier<SVGDocument> documentSupplier, int width, int height) {
		this.url = url;
		this.documentSupplier = documentSupplier;
		this.width = width;
		this.height = height;
	}

	public URL getUrl() {
		return url;
	}

	private SVGDocument resolveDocument() {
		SVGDocument doc = document;
		if (doc != null || documentSupplier == null) {
			return doc;
		}
		synchronized (this) {
			doc = document;
			if (doc == null && documentSupplier != null) {
				doc = documentSupplier.get();
				document = doc;
				documentSupplier = null;
			}
			return doc;
		}
	}

	public ImageIcon getImage() {
		BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g2d = image.createGraphics();
		paintIcon(null, g2d, 0, 0);
		g2d.dispose();
		return new ImageIcon(image);
	}

	@Override
	public void paintIcon(Component c, Graphics g, int x, int y) {
		SVGDocument doc = resolveDocument();
		if (doc == null) {
			return;
		}
		Graphics2D g2d = (Graphics2D) g.create();

		// 1. 开启抗锯齿，确保 4K 屏渲染质量
		g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2d.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

		g2d.setColor(Color.white);
		// 2. 移动到绘制位置
		g2d.translate(x, y);

		// 4. 调用你定义的那个 render 方法
		doc.render(c, g2d, new ViewBox(0, 0, width, height));

		g2d.dispose();
	}

	@Override
	public int getIconWidth() {
		return width;
	}

	@Override
	public int getIconHeight() {
		return height;
	}
}
