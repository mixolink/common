package com.amituofo.common.ui.swingexts.dialog;

import java.awt.Component;
import java.awt.HeadlessException;

import javax.swing.Icon;
import javax.swing.JDialog;
import javax.swing.JOptionPane;

/**
 * 带动画效果的 JOptionPane 替代工具类（与 JOptionPane.show*Dialog 签名保持一致，便于零成本替换）
 */
public final class AnimatedOptionPane {

	private AnimatedOptionPane() {
	}

	// ==================== Message Dialog ====================

	public static void showMessageDialog(Component parentComponent, Object message) throws HeadlessException {
		showMessageDialog(parentComponent, message, "Message", JOptionPane.INFORMATION_MESSAGE, null, null);
	}

	public static void showMessageDialog(Component parentComponent, Object message, String title, int messageType)
			throws HeadlessException {
		showMessageDialog(parentComponent, message, title, messageType, null, null);
	}

	public static void showMessageDialog(Component parentComponent, Object message, String title, int messageType, Icon icon)
			throws HeadlessException {
		showMessageDialog(parentComponent, message, title, messageType, icon, null);
	}

	public static void showMessageDialog(Component parentComponent, Object message, String title, int messageType,
			Icon icon, DialogAnimationOptions options) throws HeadlessException {
		showOptionDialog(parentComponent, message, title, JOptionPane.DEFAULT_OPTION, messageType, icon, null, null, options);
	}

	// ==================== Confirm Dialog ====================

	public static int showConfirmDialog(Component parentComponent, Object message) throws HeadlessException {
		return showConfirmDialog(parentComponent, message, "Confirm", JOptionPane.YES_NO_CANCEL_OPTION,
				JOptionPane.QUESTION_MESSAGE, null, null);
	}

	public static int showConfirmDialog(Component parentComponent, Object message, String title, int optionType)
			throws HeadlessException {
		return showConfirmDialog(parentComponent, message, title, optionType, JOptionPane.QUESTION_MESSAGE, null, null);
	}

	public static int showConfirmDialog(Component parentComponent, Object message, String title, int optionType,
			int messageType) throws HeadlessException {
		return showConfirmDialog(parentComponent, message, title, optionType, messageType, null, null);
	}

	public static int showConfirmDialog(Component parentComponent, Object message, String title, int optionType,
			int messageType, Icon icon) throws HeadlessException {
		return showConfirmDialog(parentComponent, message, title, optionType, messageType, icon, null);
	}

	public static int showConfirmDialog(Component parentComponent, Object message, String title, int optionType,
			int messageType, Icon icon, DialogAnimationOptions options) throws HeadlessException {
		return showOptionDialog(parentComponent, message, title, optionType, messageType, icon, null, null, options);
	}

	// ==================== Option Dialog ====================

	public static int showOptionDialog(Component parentComponent, Object message, String title, int optionType,
			int messageType, Icon icon, Object[] options, Object initialValue) throws HeadlessException {
		return showOptionDialog(parentComponent, message, title, optionType, messageType, icon, options, initialValue, null);
	}

	public static int showOptionDialog(Component parentComponent, Object message, String title, int optionType,
			int messageType, Icon icon, Object[] options, Object initialValue, DialogAnimationOptions animOptions)
			throws HeadlessException {
		JOptionPane pane = new JOptionPane(message, messageType, optionType, icon, options, initialValue);
		pane.setInitialValue(initialValue);
		pane.setComponentOrientation(
				(parentComponent == null ? JOptionPane.getRootFrame() : parentComponent).getComponentOrientation());

		JDialog dialog = pane.createDialog(parentComponent, title);
		pane.selectInitialValue();

		DialogAnimator.show(dialog, animOptions);
		dialog.dispose();

		Object selectedValue = pane.getValue();
		if (selectedValue == null) {
			return JOptionPane.CLOSED_OPTION;
		}
		if (options == null) {
			if (selectedValue instanceof Integer) {
				return ((Integer) selectedValue).intValue();
			}
			return JOptionPane.CLOSED_OPTION;
		}
		for (int i = 0; i < options.length; i++) {
			if (options[i].equals(selectedValue)) {
				return i;
			}
		}
		return JOptionPane.CLOSED_OPTION;
	}

	// ==================== Input Dialog ====================

	public static String showInputDialog(Object message) throws HeadlessException {
		return showInputDialog(null, message);
	}

	public static String showInputDialog(Component parentComponent, Object message) throws HeadlessException {
		return showInputDialog(parentComponent, message, "Input", JOptionPane.QUESTION_MESSAGE);
	}

	public static String showInputDialog(Component parentComponent, Object message, Object initialSelectionValue) {
		return (String) showInputDialog(parentComponent, message, "Input", JOptionPane.QUESTION_MESSAGE,
				null, null, initialSelectionValue, null);
	}

	public static String showInputDialog(Component parentComponent, Object message, String title, int messageType)
			throws HeadlessException {
		return (String) showInputDialog(parentComponent, message, title, messageType, null, null, null, null);
	}

	public static Object showInputDialog(Component parentComponent, Object message, String title, int messageType,
			Icon icon, Object[] selectionValues, Object initialSelectionValue) throws HeadlessException {
		return showInputDialog(parentComponent, message, title, messageType, icon, selectionValues, initialSelectionValue, null);
	}

	public static Object showInputDialog(Component parentComponent, Object message, String title, int messageType,
			Icon icon, Object[] selectionValues, Object initialSelectionValue, DialogAnimationOptions animOptions)
			throws HeadlessException {
		JOptionPane pane = new JOptionPane(message, messageType, JOptionPane.OK_CANCEL_OPTION, icon, null, null);
		pane.setWantsInput(true);
		pane.setSelectionValues(selectionValues);
		pane.setInitialSelectionValue(initialSelectionValue);
		pane.setComponentOrientation(
				(parentComponent == null ? JOptionPane.getRootFrame() : parentComponent).getComponentOrientation());

		JDialog dialog = pane.createDialog(parentComponent, title);
		pane.selectInitialValue();

		DialogAnimator.show(dialog, animOptions);
		dialog.dispose();

		Object value = pane.getInputValue();
		if (value == JOptionPane.UNINITIALIZED_VALUE) {
			return null;
		}
		return value;
	}
}
