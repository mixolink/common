package demo;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

import com.amituofo.common.ui.swingexts.component.CardSlideDirection;
import com.amituofo.common.ui.swingexts.component.JECardContainerPanel;
import com.amituofo.common.ui.util.UIUtils;

/**
 * 调查 JECardContainerPanel 在 disableAnimation == false 时组件不显示/尺寸为 0 问题的测试程序。
 *
 * 运行方式：
 * 1. 命令行自动诊断（无需窗口，可直接输出所有异常点）：
 *    java -Djava.awt.headless=true -cp ... demo.JECardContainerPanelDebugTest
 * 2. 图形界面直观对比测试：
 *    java -cp ... demo.JECardContainerPanelDebugTest --gui
 */
public class JECardContainerPanelDebugTest {

	public static void main(String[] args) throws Exception {
		boolean gui = args != null && args.length > 0 && "--gui".equalsIgnoreCase(args[0]);
		if (gui) {
			launchGuiDemo();
		} else {
			runDiagnostics();
		}
	}

	private static void runDiagnostics() throws Exception {
		System.out.println("============================================================");
		System.out.println("JECardContainerPanel 诊断测试开始");
		System.out.println("============================================================\n");

		test1_ConstructorHierarchy();
		test2_SwitchBeforeLayout_FixedSizeParent();
		test3_PreferredSizeAndPack();
		test4_SnapshotDuringSlideAnimation();
		test5_RemoveCardWhenAnimationEnabled();

		System.out.println("============================================================");
		System.out.println("诊断测试结束");
		System.out.println("============================================================");
	}

	private static JPanel createColoredCard(String title, Color bgColor) {
		JPanel card = new JPanel(new BorderLayout());
		card.setName(title);
		card.setBackground(bgColor);
		card.setOpaque(true);
		card.setPreferredSize(new Dimension(300, 200));

		JLabel label = new JLabel(title, SwingConstants.CENTER);
		label.setName(title + "-label");
		label.setOpaque(true);
		label.setBackground(bgColor);
		label.setForeground(Color.WHITE);
		card.add(label, BorderLayout.CENTER);
		return card;
	}

	private static JLayeredPane getLayeredPane(JECardContainerPanel<?, ?> container) throws Exception {
		Field f = JECardContainerPanel.class.getDeclaredField("layeredPane");
		f.setAccessible(true);
		return (JLayeredPane) f.get(container);
	}

	private static int countPixelsOfColor(BufferedImage img, Color target) {
		int rgb = target.getRGB();
		int count = 0;
		for (int y = 0; y < img.getHeight(); y++) {
			for (int x = 0; x < img.getWidth(); x++) {
				if (img.getRGB(x, y) == rgb) {
					count++;
				}
			}
		}
		return count;
	}

	private static BufferedImage renderToImage(JComponent comp, int w, int h) {
		BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = img.createGraphics();
		g.setColor(Color.BLACK);
		g.fillRect(0, 0, w, h);
		comp.paint(g);
		g.dispose();
		return img;
	}

	/**
	 * 测试 1：检查构造函数中 layeredPane 是否真的被添加到了 JECardContainerPanel 中
	 */
	private static void test1_ConstructorHierarchy() throws Exception {
		System.out.println("--- [Test 1] 构造函数组件层级检查 ---");
		JECardContainerPanel<JPanel, Object> container = new JECardContainerPanel<>(false);
		JLayeredPane lp = getLayeredPane(container);

		System.out.println("container.getComponentCount() = " + container.getComponentCount());
		System.out.println("layeredPane                   = " + lp);
		System.out.println("layeredPane.getParent()       = " + (lp == null ? "null" : lp.getParent()));
		System.out.println("预期: componentCount == 1 且 layeredPane.getParent() == container");
		if (container.getComponentCount() == 0 || (lp != null && lp.getParent() != container)) {
			System.out.println(">>> [BUG 复现] layeredPane 没有被添加到 container 中！");
			System.out.println("    原因: 构造函数调用了 add(layeredPane, BorderLayout.CENTER)，");
			System.out.println("    但子类重写了 add(Component, Object) 为空方法，应调用 super.add(layeredPane, BorderLayout.CENTER)！");
		}
		System.out.println();
	}

	/**
	 * 测试 2：在容器尚无尺寸 (0x0) 时调用 switchTo，随后父容器给予固定尺寸并触发布局，对比 disableAnimation=true vs false
	 */
	private static void test2_SwitchBeforeLayout_FixedSizeParent() throws Exception {
		System.out.println("--- [Test 2] 0x0 初始化时 switchTo，随后父容器布局为 400x300 ---");

		for (boolean disableAnim : new boolean[] { true, false }) {
			System.out.println("  >> disableAnimation = " + disableAnim);
			JPanel root = new JPanel(new BorderLayout());
			JECardContainerPanel<JPanel, Object> container = new JECardContainerPanel<>(disableAnim);
			JPanel card1 = createColoredCard("Card1", Color.RED);

			container.addCard("c1", card1, null);
			// 此时 root / container 尚未布局，尺寸都是 0x0
			container.switchTo("c1");

			root.add(container, BorderLayout.CENTER);
			root.setSize(400, 300);
			// 模拟 Swing 真实的 validateTree 流程（不手动调用 card1.doLayout()）
			root.doLayout();
			container.doLayout();
			for (Component child : container.getComponents()) {
				child.doLayout();
				if (child instanceof JComponent) {
					for (Component grandChild : ((JComponent) child).getComponents()) {
						grandChild.doLayout();
					}
				}
			}

			JLayeredPane lp = getLayeredPane(container);
			Component childLabel = card1.getComponent(0);

			BufferedImage img = renderToImage(container, 400, 300);
			int redPixels = countPixelsOfColor(img, Color.RED);

			System.out.println("     container.size       = " + container.getSize() + ", componentCount=" + container.getComponentCount());
			System.out.println("     layeredPane.size     = " + (lp == null ? "N/A" : lp.getSize() + ", parent=" + (lp.getParent() == container ? "container" : lp.getParent())));
			System.out.println("     card1.size           = " + card1.getSize() + ", parent=" + (card1.getParent() == null ? "null" : card1.getParent().getClass().getSimpleName()));
			System.out.println("     card1.label.size     = " + childLabel.getSize());
			System.out.println("     绘制出的红色像素数   = " + redPixels + " (满屏应为 120000)");
		}
		System.out.println();
	}

	/**
	 * 测试 3：检查 PreferredSize（模拟 JFrame.pack() 或 FlowLayout/BoxLayout/GridBagLayout 等依赖 preferredSize 的场景）
	 */
	private static void test3_PreferredSizeAndPack() throws Exception {
		System.out.println("--- [Test 3] PreferredSize / pack() 场景检查 ---");
		for (boolean disableAnim : new boolean[] { true, false }) {
			JECardContainerPanel<JPanel, Object> container = new JECardContainerPanel<>(disableAnim);
			JPanel card1 = createColoredCard("Card1", Color.BLUE);
			container.addCard("c1", card1, null);
			container.switchTo("c1");

			Dimension pref = container.getPreferredSize();
			System.out.println("  >> disableAnimation=" + disableAnim + " -> container.getPreferredSize() = " + pref + " (card1 preferredSize=" + card1.getPreferredSize() + ")");
			if (!disableAnim && (pref.width == 0 || pref.height == 0)) {
				System.out.println("     >>> [BUG 复现] disableAnimation=false 时 preferredSize 为 0x0！");
				System.out.println("         原因: JLayeredPane 默认使用 null 布局，其 getPreferredSize() 永远返回 (0, 0)。");
				System.out.println("         当父容器使用 pack() / FlowLayout / BoxLayout / GridBagLayout 时，组件会被分配 0x0 宽高导致不可见！");
			}
		}
		System.out.println();
	}

	/**
	 * 测试 4：动画切换时，检查 UIUtils.createSnapshot(nextPanel) 在 replaceContentPanel 之后是否能正确绘制子组件
	 */
	private static void test4_SnapshotDuringSlideAnimation() throws Exception {
		System.out.println("--- [Test 4] 动画切换时 nextPanel 快照检查 ---");
		JECardContainerPanel<JPanel, Object> container = new JECardContainerPanel<>(false);
		JLayeredPane lp = getLayeredPane(container);

		// 模拟容器已经有正常大小（400x300）
		container.setSize(400, 300);
		lp.setBounds(0, 0, 400, 300);

		JPanel card1 = createColoredCard("Card1", Color.RED);
		JPanel card2 = createColoredCard("Card2", Color.GREEN);
		container.addCard("c1", card1, null);
		container.addCard("c2", card2, null);

		container.switchTo("c1");
		container.doLayout();
		card1.doLayout();

		// 模拟 slideTo 中 replaceContentPanel(card2) 紧接着 UIUtils.createSnapshot(card2) 的过程
		card2.setSize(lp.getSize());
		lp.add(card2, JLayeredPane.DEFAULT_LAYER);
		// 注意：源码中这里只调用了 super.revalidate()（异步），没有同步 validate/doLayout
		Component card2Label = card2.getComponent(0);
		Dimension labelSizeBefore = card2Label.getSize();
		BufferedImage snapBeforeValidate = UIUtils.createSnapshot(card2);
		int greenBefore = countPixelsOfColor(snapBeforeValidate, Color.GREEN);
		int whiteBefore = countPixelsOfColor(snapBeforeValidate, Color.WHITE);

		// 如果同步 validate / doLayout：
		card2.validate();
		card2.doLayout();
		Dimension labelSizeAfter = card2Label.getSize();
		BufferedImage snapAfterValidate = UIUtils.createSnapshot(card2);
		int greenAfter = countPixelsOfColor(snapAfterValidate, Color.GREEN);
		int whiteAfter = countPixelsOfColor(snapAfterValidate, Color.WHITE);

		System.out.println("  validate 前: card2.size=" + card2.getSize() + ", card2.label.size=" + labelSizeBefore + ", 快照绿色像素=" + greenBefore + ", 白色文字像素=" + whiteBefore);
		System.out.println("  validate 后: card2.size=" + card2.getSize() + ", card2.label.size=" + labelSizeAfter + ", 快照绿色像素=" + greenAfter + ", 白色文字像素=" + whiteAfter);
		if (labelSizeBefore.width == 0 || labelSizeBefore.height == 0) {
			System.out.println("  >>> [BUG 复现] replaceContentPanel 中仅调用 setSize + revalidate(异步)，");
			System.out.println("      紧接着 createSnapshot(nextPanel) 时，nextPanel 内部子组件尺寸仍为 0x0，导致滑入动画期间新页面子组件空白！");
		}
		System.out.println();
	}

	/**
	 * 测试 5：disableAnimation == false 时调用 removeAndDestroyCard
	 */
	private static void test5_RemoveCardWhenAnimationEnabled() throws Exception {
		System.out.println("--- [Test 5] removeAndDestroyCard 清理检查 ---");
		JECardContainerPanel<JPanel, Object> container = new JECardContainerPanel<>(false);
		JLayeredPane lp = getLayeredPane(container);
		JPanel card1 = createColoredCard("Card1", Color.ORANGE);
		container.addCard("c1", card1, null);
		container.switchTo("c1");

		System.out.println("  移除前 layeredPane.getComponentCount() = " + lp.getComponentCount());
		container.removeAndDestroyCard("c1");
		System.out.println("  移除后 layeredPane.getComponentCount() = " + lp.getComponentCount());
		if (lp.getComponentCount() > 0) {
			System.out.println("  >>> [BUG 复现] removeAndDestroyCard 调用的是 this.remove(comp)，");
			System.out.println("      但 comp 实际在 layeredPane 中，导致旧组件残留在 layeredPane 中未被移除！");
		}
		System.out.println();
	}

	/**
	 * 图形界面对比测试：左侧 disableAnimation=true，右侧 disableAnimation=false
	 */
	private static void launchGuiDemo() {
		SwingUtilities.invokeLater(() -> {
			JFrame frame = new JFrame("JECardContainerPanel Debug Demo");
			frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
			frame.setLayout(new BorderLayout(10, 10));

			JECardContainerPanel<JPanel, Object> noAnimPanel = new JECardContainerPanel<>(true);
			JECardContainerPanel<JPanel, Object> animPanel = new JECardContainerPanel<>(false);
			animPanel.setSwitchAnimation(CardSlideDirection.LEFT);

			noAnimPanel.addCard("c1", createColoredCard("NoAnim - Card 1", new Color(200, 60, 60)), null);
			noAnimPanel.addCard("c2", createColoredCard("NoAnim - Card 2", new Color(60, 150, 60)), null);
			noAnimPanel.switchTo("c1");

			animPanel.addCard("c1", createColoredCard("Anim - Card 1", new Color(60, 100, 200)), null);
			animPanel.addCard("c2", createColoredCard("Anim - Card 2", new Color(180, 120, 40)), null);
			animPanel.switchTo("c1");

			JPanel center = new JPanel(new java.awt.GridLayout(1, 2, 10, 10));
			center.add(noAnimPanel);
			center.add(animPanel);
			frame.add(center, BorderLayout.CENTER);

			JPanel controls = new JPanel(new FlowLayout());
			JButton btn1 = new JButton("Switch to Card 1");
			JButton btn2 = new JButton("Switch to Card 2");
			btn1.addActionListener(e -> {
				noAnimPanel.switchTo("c1");
				animPanel.switchTo("c1");
			});
			btn2.addActionListener(e -> {
				noAnimPanel.switchTo("c2");
				animPanel.switchTo("c2");
			});
			controls.add(btn1);
			controls.add(btn2);
			frame.add(controls, BorderLayout.SOUTH);

			frame.setSize(700, 400);
			frame.setLocationRelativeTo(null);
			frame.setVisible(true);
		});
	}
}
