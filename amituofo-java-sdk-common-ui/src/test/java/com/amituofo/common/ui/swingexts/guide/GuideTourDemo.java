package com.amituofo.common.ui.swingexts.guide;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLightLaf;

/**
 * Runnable demo showcasing {@link GuideTour} in both Light and Dark FlatLaf themes.
 */
public class GuideTourDemo {

	public static void main(String[] args) {
		SwingUtilities.invokeLater(() -> {
			FlatDarkLaf.setup();
			createAndShowUI();
		});
	}

	private static void createAndShowUI() {
		JFrame frame = new JFrame("GuideTour 组件演示");
		frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		frame.setSize(860, 540);
		frame.setLocationRelativeTo(null);

		JPanel topBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
		topBar.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
		JButton btnNew = new JButton("新建连接");
		JButton btnSync = new JButton("一键同步");
		JTextField searchField = new JTextField(18);
		searchField.putClientProperty("JTextField.placeholderText", "搜索文件、配置或命令...");
		JButton btnReplay = new JButton("重新播放引导");
		JButton btnSwitchTheme = new JButton("切换亮/暗主题");

		topBar.add(btnNew);
		topBar.add(btnSync);
		topBar.add(searchField);
		topBar.add(btnReplay);
		topBar.add(btnSwitchTheme);

		JPanel center = new JPanel(new BorderLayout());
		center.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
		JLabel hero = new JLabel("<html><center><h2>主工作区</h2><p>点击顶部「重新播放引导」或切换亮/暗主题体验自动适配效果</p></center></html>", JLabel.CENTER);
		center.add(hero, BorderLayout.CENTER);

		JPanel bottomBar = new JPanel(new BorderLayout());
		bottomBar.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
		JLabel status = new JLabel("就绪 · 支持方向键 ← / →、Enter 切换步骤，ESC 退出");
		JButton btnSettings = new JButton("系统设置");
		bottomBar.add(status, BorderLayout.WEST);
		bottomBar.add(btnSettings, BorderLayout.EAST);

		frame.add(topBar, BorderLayout.NORTH);
		frame.add(center, BorderLayout.CENTER);
		frame.add(bottomBar, BorderLayout.SOUTH);

		Runnable launchGuide = () -> GuideTour.of(frame)
				.id("demo.guide.v1")
				.theme(GuideTheme.auto())
				.addStep(GuideStep.builder(btnNew)
						.badge("STEP 1")
						.title("快速新建连接")
						.description("点击此处创建新的云存储、SFTP 或本地工作区连接，支持模板复用。")
						.placement(GuidePlacement.BOTTOM)
						.build())
				.addStep(GuideStep.builder(btnSync)
						.badge("NEW")
						.title("一键增量同步")
						.description("自动对比本地与远端差异，仅传输变更文件，并实时展示进度。")
						.placement(GuidePlacement.BOTTOM)
						.build())
				.addStep(GuideStep.builder(searchField)
						.title("全局即时检索")
						.description("输入关键字即可跨目录检索文件或配置项，支持 Ctrl+K 快捷聚焦。")
						.placement(GuidePlacement.BOTTOM)
						.build())
				.addStep(GuideStep.builder(btnSettings)
						.title("个性化偏好设置")
						.description("在这里自定义主题配色、快捷键、代理参数以及缓存策略。")
						.placement(GuidePlacement.TOP)
						.build())
				.show();

		btnReplay.addActionListener(e -> launchGuide.run());
		btnSwitchTheme.addActionListener(e -> {
			try {
				if (UIManager.getLookAndFeel() instanceof FlatDarkLaf) {
					FlatLightLaf.setup();
				} else {
					FlatDarkLaf.setup();
				}
				SwingUtilities.updateComponentTreeUI(frame);
			} catch (Exception ex) {
				ex.printStackTrace();
			}
		});

		frame.setMinimumSize(new Dimension(640, 420));
		frame.setVisible(true);

		SwingUtilities.invokeLater(launchGuide);
	}
}
