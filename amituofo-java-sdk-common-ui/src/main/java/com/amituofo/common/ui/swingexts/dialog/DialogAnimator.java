package com.amituofo.common.ui.swingexts.dialog;

import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.GraphicsDevice;
import java.awt.Point;
import java.awt.SecondaryLoop;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.util.IdentityHashMap;
import java.util.Map;

import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JRootPane;
import javax.swing.RootPaneContainer;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 * 沉稳克制的通用 JDialog 过渡控制器：
 * <ul>
 *   <li>在 dialog 弹出<b>之前</b>先完成父窗口背景聚焦遮罩（CALM_DIM / SOFT_FROST），再呈现 JDialog，
 *       关闭后背景柔和淡出，并支持嵌套弹窗引用计数。</li>
 *   <li>对无边框 JDialog（isUndecorated() == true）：叠加真窗口 140ms 微淡入 + 轻微上浮，
 *       配合 {@link #close(JDialog, Runnable)} 先淡出再 dispose，彻底零闪烁。</li>
 * </ul>
 */
public final class DialogAnimator {

	private static final String PROP_OPEN_TIMER = "DialogAnimator.openTimer";
	private static final String PROP_CLOSING = "DialogAnimator.closing";
	private static final String PROP_CLOSE_DURATION = "DialogAnimator.closeDurationMs";
	private static final String PROP_SLIDE_PX = "DialogAnimator.slidePx";

	private static volatile boolean enabled = true;
	private static volatile DialogAnimationEffect defaultEffect = DialogAnimationEffect.SOFT_FROST;

	/** 按父窗口维护聚焦遮罩会话，支持嵌套弹窗平滑衔接不互抢 GlassPane */
	private static final Map<RootPaneContainer, BackdropSession> ACTIVE_BACKDROPS = new IdentityHashMap<>();

	private DialogAnimator() {
	}

	public static boolean isEnabled() {
		return enabled;
	}

	public static void setEnabled(boolean enabled) {
		DialogAnimator.enabled = enabled;
	}

	public static DialogAnimationEffect getDefaultEffect() {
		return defaultEffect;
	}

	public static void setDefaultEffect(DialogAnimationEffect effect) {
		DialogAnimator.defaultEffect = (effect != null) ? effect : DialogAnimationEffect.NONE;
	}

	public static void show(JDialog dialog) {
		show(dialog, (DialogAnimationOptions) null);
	}

	public static void show(JDialog dialog, DialogAnimationEffect effect) {
		show(dialog, DialogAnimationOptions.of(effect));
	}

	public static void show(JDialog dialog, DialogAnimationOptions options) {
		if (dialog == null) {
			return;
		}
		if (!SwingUtilities.isEventDispatchThread()) {
			try {
				SwingUtilities.invokeAndWait(() -> show(dialog, options));
			} catch (Exception e) {
				SwingUtilities.invokeLater(() -> show(dialog, options));
			}
			return;
		}

		DialogAnimationOptions opt = (options != null) ? options : DialogAnimationOptions.create();
		DialogAnimationEffect effect = (opt.getEffect() != null) ? opt.getEffect() : defaultEffect;

		if (!enabled || effect == null || effect == DialogAnimationEffect.NONE) {
			dialog.setVisible(true);
			return;
		}

		JRootPane rootPane = dialog.getRootPane();
		if (rootPane != null) {
			rootPane.putClientProperty(PROP_CLOSING, Boolean.FALSE);
			rootPane.putClientProperty(PROP_CLOSE_DURATION, opt.getCloseDurationMs());
			rootPane.putClientProperty(PROP_SLIDE_PX, opt.getUndecoratedSlidePx());
		}

		RootPaneContainer ownerContainer = null;
		if (effect == DialogAnimationEffect.CALM_DIM || effect == DialogAnimationEffect.SOFT_FROST) {
			Window owner = dialog.getOwner();
			if (owner instanceof RootPaneContainer && owner.isShowing() && owner.getWidth() > 0 && owner.getHeight() > 0) {
				ownerContainer = (RootPaneContainer) owner;
			}
		}

		if (dialog.isModal()) {
			// 1. 先让父窗口背景聚焦动画完成，再弹出 JDialog（通过 SecondaryLoop 保持 EDT 流畅绘制）
			if (ownerContainer != null) {
				SecondaryLoop backdropLoop = Toolkit.getDefaultToolkit().getSystemEventQueue().createSecondaryLoop();
				final boolean[] finished = { false };
				acquireBackdrop(ownerContainer, effect, opt, () -> {
					finished[0] = true;
					backdropLoop.exit();
				});
				if (!finished[0]) {
					backdropLoop.enter();
				}
			}

			// 2. 如果在背景淡入期间 dialog 已被外部提前关闭（例如极短的 WaitDialog），则直接回收背景
			if (isClosingOrDisposed(dialog)) {
				if (ownerContainer != null) {
					releaseBackdrop(ownerContainer, opt.getCloseDurationMs());
				}
				return;
			}

			// 3. 对无边框窗口启用真窗口淡入，再阻塞显示 JDialog
			startUndecoratedFadeInIfApplicable(dialog, opt);
			try {
				dialog.setVisible(true);
			} finally {
				stopOpenTimer(dialog);
				if (ownerContainer != null) {
					releaseBackdrop(ownerContainer, opt.getCloseDurationMs());
				}
			}
		} else {
			final RootPaneContainer capturedOwner = ownerContainer;
			Runnable showNonModal = () -> {
				if (isClosingOrDisposed(dialog)) {
					if (capturedOwner != null) {
						releaseBackdrop(capturedOwner, opt.getCloseDurationMs());
					}
					return;
				}
				Timer openTimer = startUndecoratedFadeInIfApplicable(dialog, opt);
				if (capturedOwner != null || openTimer != null) {
					dialog.addWindowListener(new WindowAdapter() {
						private boolean released = false;

						@Override
						public void windowClosed(WindowEvent e) {
							releaseOnce();
						}

						@Override
						public void windowClosing(WindowEvent e) {
							if (dialog.getDefaultCloseOperation() == JDialog.HIDE_ON_CLOSE) {
								releaseOnce();
							}
						}

						private void releaseOnce() {
							if (released) {
								return;
							}
							released = true;
							dialog.removeWindowListener(this);
							stopOpenTimer(dialog);
							if (capturedOwner != null) {
								releaseBackdrop(capturedOwner, opt.getCloseDurationMs());
							}
						}
					});
				}
				dialog.setVisible(true);
			};

			if (capturedOwner != null) {
				acquireBackdrop(capturedOwner, effect, opt, showNonModal);
			} else {
				showNonModal.run();
			}
		}
	}

	/**
	 * 优雅关闭 JDialog：对无边框窗口先淡出再 dispose，彻底零闪烁
	 */
	public static void close(JDialog dialog) {
		close(dialog, null);
	}

	public static void close(JDialog dialog, Runnable onAfterDispose) {
		if (dialog == null) {
			if (onAfterDispose != null) {
				onAfterDispose.run();
			}
			return;
		}
		if (!SwingUtilities.isEventDispatchThread()) {
			SwingUtilities.invokeLater(() -> close(dialog, onAfterDispose));
			return;
		}

		JRootPane rootPane = dialog.getRootPane();
		if (rootPane != null && Boolean.TRUE.equals(rootPane.getClientProperty(PROP_CLOSING))) {
			return;
		}

		stopOpenTimer(dialog);

		if (rootPane != null) {
			rootPane.putClientProperty(PROP_CLOSING, Boolean.TRUE);
		}

		if (!enabled || !dialog.isShowing() || !dialog.isUndecorated() || !isTranslucencySupported(dialog)) {
			dialog.dispose();
			if (onAfterDispose != null) {
				onAfterDispose.run();
			}
			return;
		}

		float startOpacity;
		try {
			startOpacity = dialog.getOpacity();
		} catch (Exception e) {
			dialog.dispose();
			if (onAfterDispose != null) {
				onAfterDispose.run();
			}
			return;
		}

		Point startLoc = dialog.getLocation();
		int durationMs = 95;
		int slidePx = 8;
		if (rootPane != null) {
			Object d = rootPane.getClientProperty(PROP_CLOSE_DURATION);
			if (d instanceof Integer && ((Integer) d) > 0) {
				durationMs = (Integer) d;
			}
			Object s = rootPane.getClientProperty(PROP_SLIDE_PX);
			if (s instanceof Integer && ((Integer) s) >= 0) {
				slidePx = Math.min(8, (Integer) s);
			}
		}

		final int finalDurationMs = durationMs;
		final int finalSlidePx = slidePx;
		final long startNano = System.nanoTime();
		Timer timer = new Timer(8, null);
		timer.addActionListener(e -> {
			if (!dialog.isDisplayable()) {
				timer.stop();
				if (onAfterDispose != null) {
					onAfterDispose.run();
				}
				return;
			}
			float t = Math.min(1f, (System.nanoTime() - startNano) / (finalDurationMs * 1_000_000f));
			float eased = DialogAnimationRenderer.easeOutCubic(t);
			float nextOpacity = Math.max(0f, startOpacity * (1f - eased));
			try {
				dialog.setOpacity(nextOpacity);
			} catch (Exception ignored) {
				timer.stop();
				dialog.dispose();
				if (onAfterDispose != null) {
					onAfterDispose.run();
				}
				return;
			}
			if (finalSlidePx > 0) {
				dialog.setLocation(startLoc.x, Math.round(startLoc.y + finalSlidePx * eased));
			}
			if (t >= 1f) {
				timer.stop();
				dialog.dispose();
				if (onAfterDispose != null) {
					onAfterDispose.run();
				}
			}
		});
		timer.start();
	}

	private static boolean isClosingOrDisposed(JDialog dialog) {
		JRootPane rootPane = dialog.getRootPane();
		return rootPane != null && Boolean.TRUE.equals(rootPane.getClientProperty(PROP_CLOSING));
	}

	private static Timer startUndecoratedFadeInIfApplicable(JDialog dialog, DialogAnimationOptions opt) {
		if (!dialog.isUndecorated() || !isTranslucencySupported(dialog)) {
			return null;
		}
		Timer timer = startUndecoratedFadeIn(dialog, opt);
		JRootPane rootPane = dialog.getRootPane();
		if (rootPane != null && timer != null) {
			rootPane.putClientProperty(PROP_OPEN_TIMER, timer);
		}
		return timer;
	}

	private static void stopOpenTimer(JDialog dialog) {
		JRootPane rootPane = dialog.getRootPane();
		if (rootPane == null) {
			return;
		}
		Object obj = rootPane.getClientProperty(PROP_OPEN_TIMER);
		if (obj instanceof Timer) {
			((Timer) obj).stop();
			rootPane.putClientProperty(PROP_OPEN_TIMER, null);
		}
	}

	private static Timer startUndecoratedFadeIn(JDialog dialog, DialogAnimationOptions opt) {
		int slidePx = opt.getUndecoratedSlidePx();
		Point targetLoc = dialog.getLocation();
		try {
			dialog.setOpacity(0f);
		} catch (Exception e) {
			return null;
		}
		if (slidePx > 0) {
			dialog.setLocation(targetLoc.x, targetLoc.y + slidePx);
		}

		long startNano = System.nanoTime();
		int durationMs = opt.getOpenDurationMs();
		Timer timer = new Timer(8, null);
		timer.addActionListener(e -> {
			if (!dialog.isDisplayable()) {
				timer.stop();
				return;
			}
			float t = Math.min(1f, (System.nanoTime() - startNano) / (durationMs * 1_000_000f));
			float eased = DialogAnimationRenderer.easeOutCubic(t);
			try {
				dialog.setOpacity(eased);
			} catch (Exception ignored) {
				timer.stop();
				return;
			}
			if (slidePx > 0) {
				dialog.setLocation(targetLoc.x, Math.round(targetLoc.y + slidePx * (1f - eased)));
			}
			if (t >= 1f) {
				timer.stop();
			}
		});
		timer.start();
		return timer;
	}

	private static void acquireBackdrop(RootPaneContainer owner, DialogAnimationEffect effect,
			DialogAnimationOptions opt, Runnable onReady) {
		BackdropSession session = ACTIVE_BACKDROPS.get(owner);
		if (session != null) {
			session.refCount++;
			session.fadeTo(1f, opt.getBackdropOpenDurationMs(), onReady);
			return;
		}

		int dimAlpha = DialogAnimationRenderer.resolveDimAlpha(opt.getBackdropDimAlpha(), effect);
		BufferedImage softBlur = (effect == DialogAnimationEffect.SOFT_FROST)
				? DialogAnimationRenderer.captureSoftBlur(owner.getContentPane())
				: null;

		Component previousGlassPane = owner.getGlassPane();
		BackdropPane pane = new BackdropPane(effect, softBlur, dimAlpha);
		BackdropSession newSession = new BackdropSession(owner, previousGlassPane, pane);
		ACTIVE_BACKDROPS.put(owner, newSession);

		owner.setGlassPane(pane);
		pane.setVisible(true);
		newSession.fadeTo(1f, opt.getBackdropOpenDurationMs(), onReady);
	}

	private static void releaseBackdrop(RootPaneContainer owner, int closeDurationMs) {
		BackdropSession session = ACTIVE_BACKDROPS.get(owner);
		if (session == null) {
			return;
		}
		session.refCount--;
		if (session.refCount > 0) {
			return;
		}
		session.fadeTo(0f, closeDurationMs, () -> {
			if (session.refCount <= 0) {
				ACTIVE_BACKDROPS.remove(owner);
				session.pane.setVisible(false);
				if (owner.getGlassPane() == session.pane) {
					owner.setGlassPane(session.previousGlassPane);
				}
			}
		});
	}

	private static boolean isTranslucencySupported(Window w) {
		try {
			GraphicsConfiguration gc = w.getGraphicsConfiguration();
			if (gc == null) {
				return false;
			}
			return gc.getDevice().isWindowTranslucencySupported(GraphicsDevice.WindowTranslucency.TRANSLUCENT);
		} catch (Exception e) {
			return false;
		}
	}

	private static final class BackdropSession {
		final RootPaneContainer owner;
		final Component previousGlassPane;
		final BackdropPane pane;
		int refCount = 1;
		Timer timer;

		BackdropSession(RootPaneContainer owner, Component previousGlassPane, BackdropPane pane) {
			this.owner = owner;
			this.previousGlassPane = previousGlassPane;
			this.pane = pane;
		}

		void fadeTo(float targetAlpha, int durationMs, Runnable onComplete) {
			if (timer != null) {
				timer.stop();
				timer = null;
			}
			float startAlpha = pane.alphaFactor;
			if (Math.abs(targetAlpha - startAlpha) < 0.005f || durationMs <= 1) {
				pane.setAlphaFactor(targetAlpha);
				if (onComplete != null) {
					onComplete.run();
				}
				return;
			}
			long startNano = System.nanoTime();
			timer = new Timer(8, e -> {
				float t = Math.min(1f, (System.nanoTime() - startNano) / (durationMs * 1_000_000f));
				float eased = DialogAnimationRenderer.easeOutCubic(t);
				pane.setAlphaFactor(startAlpha + (targetAlpha - startAlpha) * eased);
				if (t >= 1f) {
					timer.stop();
					timer = null;
					if (onComplete != null) {
						onComplete.run();
					}
				}
			});
			timer.start();
		}
	}

	private static final class BackdropPane extends JComponent {
		private final DialogAnimationEffect effect;
		private final BufferedImage softBlur;
		private final int dimAlpha;
		private float alphaFactor = 0f;

		BackdropPane(DialogAnimationEffect effect, BufferedImage softBlur, int dimAlpha) {
			this.effect = effect;
			this.softBlur = softBlur;
			this.dimAlpha = dimAlpha;
			setOpaque(false);
		}

		void setAlphaFactor(float alphaFactor) {
			this.alphaFactor = DialogAnimationRenderer.clamp01(alphaFactor);
			repaint();
		}

		@Override
		protected void paintComponent(Graphics g) {
			if (alphaFactor <= 0f) {
				return;
			}
			Graphics2D g2 = (Graphics2D) g.create();
			DialogAnimationRenderer.paintBackdrop(g2, getWidth(), getHeight(), effect, softBlur, alphaFactor, dimAlpha);
			g2.dispose();
		}
	}
}
