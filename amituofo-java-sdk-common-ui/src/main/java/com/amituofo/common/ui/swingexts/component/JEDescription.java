package com.amituofo.common.ui.swingexts.component;

import java.awt.Color;
import java.awt.Dimension;

import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.border.MatteBorder;

import com.amituofo.common.ui.util.UIUtils;

public class JEDescription extends JTextArea {
	private int lastWidth = -1;

	public JEDescription() {
		this(null);
	}

	public JEDescription(String text) {
		super(text);
//		setForeground(new Color(192, 192, 192));
		setFont(UIUtils.deriveFontSizePlus(-1));
		setLineWrap(true);
		setEditable(false);
		setEnabled(false);
		setBorder(new MatteBorder(1, 0, 0, 0, (Color) new Color(211, 211, 211)));
		setWrapStyleWord(true);
	}

	@Override
	public void setBounds(int x, int y, int width, int height) {
		super.setBounds(x, y, width, height);
		if (width > 0 && width != lastWidth) {
			lastWidth = width;
			invalidate();
			SwingUtilities.invokeLater(this::revalidate);
		}
	}

	@Override
	public Dimension getPreferredSize() {
		Dimension pref = super.getPreferredSize();
		return new Dimension(1, pref.height);
	}

}
