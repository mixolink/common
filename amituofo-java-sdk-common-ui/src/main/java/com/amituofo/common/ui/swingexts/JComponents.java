package com.amituofo.common.ui.swingexts;

import java.awt.Canvas;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GraphicsEnvironment;
import java.awt.font.FontRenderContext;
import java.awt.geom.Rectangle2D;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import javax.swing.UIManager;
import javax.swing.plaf.FontUIResource;

import com.amituofo.common.ui.util.UIUtils;
import com.amituofo.common.util.StringUtils;
import com.amituofo.common.util.SystemUtils;

public enum JComponents {
	Button("Button", "font"), CheckBox("CheckBox", "font"), CheckBoxMenuItem("CheckBoxMenuItem", "font", "acceleratorFont"), ColorChooser("ColorChooser", "font"),
	ComboBox("ComboBox", "font"), EditorPane("EditorPane", "font"), FileChooser("FileChooser", "listFont"), FormattedTextField("FormattedTextField", "font"),
	InternalFrame("InternalFrame", "titleFont"), Label("Label", "font"), List("List", "font"), Menu("Menu", "font", "acceleratorFont"), MenuBar("MenuBar", "font"),
	MenuItem("MenuItem", "font", "acceleratorFont"), OptionPane("OptionPane", "font", "messageFont", "buttonFont"), Panel("Panel", "font"), PasswordField("PasswordField", "font"),
	PopupMenu("PopupMenu", "font"), ProgressBar("ProgressBar", "font"), RadioButton("RadioButton", "font"), RadioButtonMenuItem("RadioButtonMenuItem", "font", "acceleratorFont"),
	ScrollPane("ScrollPane", "font"), Slider("Slider", "font"), Spinner("Spinner", "font"), TabbedPane("TabbedPane", "font"), Table("Table", "font"),
	TableHeader("TableHeader", "font"), TextArea("TextArea", "font"), TextField("TextField", "font"), TextPane("TextPane", "font"), TitledBorder("TitledBorder", "font"),
	ToggleButton("ToggleButton", "font"), ToolBar("ToolBar", "font"), ToolTip("ToolTip", "font"), Tree("Tree", "font"), Viewport("Viewport", "font");

	private final String componentName;
	private String[] fontKeyNames;

	// Enumerate installed fonts only when a preferred font actually needs resolving.
	private static class InstalledFontsHolder {
		private static final Set<String> NAMES = new HashSet<>(Arrays.asList(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
	}
	private static final String MULTILINGUAL_TEST_TEXT = "Aa09äöüßéñçРусский简体中文繁體中文空日本語한국어";

	JComponents(String componentName, String... fontKeyNames) {
		this.componentName = componentName;
		this.fontKeyNames = new String[fontKeyNames.length];
		for (int i = 0; i < fontKeyNames.length; i++) {
			this.fontKeyNames[i] = componentName + "." + fontKeyNames[i];
		}
	}

	private static final Map<String, Font> PREFER_FONT_CACHE = new ConcurrentHashMap<>();
	private static final Locale INITIAL_SYSTEM_LOCALE = Locale.getDefault();
	private static final Set<String> EXCLUDED_OS_DEFAULT_FONTS = new HashSet<>(Arrays.asList(
			"dialog", "dialoginput", "sansserif", "serif", "monospaced",
			"simsun", "nsimsun", "pmingliu", "mingliu", "ms gothic", "ms ui gothic", "ms pgothic", "gulim", "batang", "dotum"
	));
	private static Font SYSTEM_DEFAULT_FONT;

	static {
		SYSTEM_DEFAULT_FONT = Label.getFont();
	}

	public static void resetDefaultSystemFont() {
		SYSTEM_DEFAULT_FONT = Label.getFont();
		PREFER_FONT_CACHE.clear();
	}

	public static Font getDefaultSystemFont() {
		return SYSTEM_DEFAULT_FONT;
	}

	public static String getPreferFontKeyworld(Locale localeCode) {
		String country = localeCode.getCountry().toUpperCase();
		switch (country) {
		case "CN":
			return "SC";
		case "TW":
			return "TC";
		case "JP":
			return "JP";
		case "KR":
			return "KR";
		}
		return null;
	}

	public static Font getDefaultTerminalFont(Locale localeCode) {
		Locale locale = localeCode != null ? localeCode : Locale.getDefault();
		String[] fonts = UIUtils.getMonospacedFontsForLocale(localeCode);
		if (fonts != null && fonts.length > 0) {
			String testText = getTestText(locale);
			Font preferredFont;
			String preferFontKeyworld = getPreferFontKeyworld(locale);
			if (preferFontKeyworld != null) {
				String[] matchFonts = StringUtils.filterInclude(fonts, preferFontKeyworld);
				if (matchFonts != null && matchFonts.length > 0) {
					preferredFont = getFirstSupportedFont(matchFonts, matchFonts, testText);
					if (preferredFont != null) {
						return preferredFont;
					}
				}
			}

			preferredFont = getFirstSupportedFont(fonts, new String[] { "DialogInput", "Monospaced", "Courier New" }, testText);
			if (preferredFont != null) {
				return preferredFont;
			}

			preferredFont = getFirstSupportedFont(fonts, fonts, testText);
			if (preferredFont != null) {
				return preferredFont;
			}
		}

		return new Font(Font.MONOSPACED, Font.PLAIN, getDefaultSystemFont().getSize());
	}

	public static Font newPlainFont(String name) {
		return new Font(name, Font.PLAIN, JComponents.getDefaultFont().getSize());
	}

	public static Font newBoldFont(String name) {
		return new Font(name, Font.BOLD, JComponents.getDefaultFont().getSize());
	}

	public static boolean isFixedWidth(Font font) {
		Canvas canvas = new Canvas();
		FontMetrics fm = canvas.getFontMetrics(font);
		int refWidth = fm.charWidth('M');
		if (refWidth == 0)
			return false;

		// ASCII 可打印字符必须等宽
		for (char c = '!'; c <= '~'; c++) {
			if (fm.charWidth(c) != refWidth)
				return false;
		}

		// 宽高比 0.3~0.75（过滤间距异常字体）
		double ratio = (double) refWidth / fm.getHeight();
		return ratio >= 0.3 && ratio <= 0.75;
	}

	public static Font getPreferFont(Locale locale) {
		return getPreferFont(locale, INITIAL_SYSTEM_LOCALE);
	}

	public static Font getPreferFont(Locale uiLocale, Locale envLocale) {
		Locale targetLocale = uiLocale != null ? uiLocale : Locale.getDefault();
		Locale systemLocale = envLocale != null ? envLocale : INITIAL_SYSTEM_LOCALE;
		String cacheKey = targetLocale.toLanguageTag() + "|" + systemLocale.toLanguageTag();
		return PREFER_FONT_CACHE.computeIfAbsent(cacheKey, k -> resolvePreferFont(targetLocale, systemLocale));
	}

	private static Font resolvePreferFont(Locale targetLocale, Locale systemLocale) {
		Font baseDefaultFont = SYSTEM_DEFAULT_FONT != null ? SYSTEM_DEFAULT_FONT : Label.getFont();
		int size = baseDefaultFont.getSize();
		boolean isLinux = !SystemUtils.isWindows() && !SystemUtils.isMacOS() && SystemUtils.isPosixSystem();

		// 1. 优先尝试复用当前 OS/LaF 默认字体（天然适配用户系统地区，如东亚英文自动复用系统 CJK 字体，欧美英文复用原生拉丁字体）
		Font osFont = tryUseSystemDefaultFont(baseDefaultFont, targetLocale, systemLocale, isLinux);
		if (osFont != null) {
			return osFont;
		}

		// 2. OS 默认字体不适用时（跨语系缺字、跨 CJK 字形、低质量/逻辑默认字体等），按平台候选列表精确回退
		String[] candidates = getCandidates(targetLocale, systemLocale);
		for (String name : candidates) {
			if (!InstalledFontsHolder.NAMES.contains(name)) {
				continue;
			}

			Font font = new Font(name, Font.PLAIN, size);
			// Fedora 等发行版默认使用 Noto CJK 可变字体（默认字重为 Thin 100），
			// 按候选优先级命中 CJK 字体后若过细，直接以 BOLD 合成加粗返回
			if (isLinux && font.canDisplay('一') && isTooThinCJKFont(font)) {
				return new Font(name, Font.BOLD, size);
			}

			return font;
		}

		// 最终 fallback（JVM 自己处理）
		return baseDefaultFont;
	}

	private static Font tryUseSystemDefaultFont(Font osFont, Locale uiLocale, Locale envLocale, boolean isLinux) {
		if (osFont == null) {
			return null;
		}

		String family = osFont.getFamily();
		if (family == null || EXCLUDED_OS_DEFAULT_FONTS.contains(family.toLowerCase(Locale.ROOT))) {
			return null;
		}

		String uiLang = uiLocale.getLanguage().toLowerCase(Locale.ROOT);

		// CJK 界面仅在系统语言（含简繁）一致时直接复用 OS 默认字体，避免跨 CJK 切语言时字形不地道
		if (isCJKLanguage(uiLang) && !isSameCJKLocale(uiLocale, envLocale)) {
			return null;
		}

		// macOS 原生系统字体由 CoreText 自动做多语言 fallback，英文及拉丁/西里尔语系可直接复用
		if (SystemUtils.isMacOS() && ".AppleSystemUIFont".equalsIgnoreCase(family)) {
			if (!isCJKLanguage(uiLang) && !"ar".equals(uiLang) && !"hi".equals(uiLang)) {
				return osFont;
			}
		}

		String sampleText = getValidationSampleText(uiLocale, envLocale);
		if (!canDisplay(osFont, sampleText)) {
			return null;
		}

		if (isLinux && osFont.canDisplay('一') && isTooThinCJKFont(osFont)) {
			return osFont.deriveFont(Font.BOLD);
		}

		return osFont;
	}

	private static String[] getCandidates(Locale locale, Locale envLocale) {
		String lang = locale.getLanguage().toLowerCase(Locale.ROOT);
		boolean traditionalChinese = isTraditionalChinese(locale);
		Locale eastAsianForEnglish = "en".equals(lang) ? resolveEastAsianLocaleForEnglish(locale, envLocale) : null;

		// ===== Windows =====
		if (SystemUtils.isWindows()) {
			switch (lang) {
			case "zh":
				return traditionalChinese
						? new String[] { "Microsoft JhengHei UI", "Microsoft JhengHei", "Segoe UI", "Dialog" }
						: new String[] { "Microsoft YaHei UI", "Microsoft YaHei", "Segoe UI", "Dialog" };
			case "ja":
				return new String[] { "Yu Gothic UI", "Meiryo UI", "Meiryo", "Segoe UI", "Dialog" };
			case "ko":
				return new String[] { "Malgun Gothic", "Segoe UI", "Dialog" };
			case "ar":
				return new String[] { "Segoe UI", "Tahoma", "Dialog" };
			case "hi":
				return new String[] { "Nirmala UI", "Segoe UI", "Dialog" };
			case "en":
				if (eastAsianForEnglish != null) {
					String eaLang = eastAsianForEnglish.getLanguage().toLowerCase(Locale.ROOT);
					if ("ja".equals(eaLang)) {
						return new String[] { "Yu Gothic UI", "Meiryo UI", "Segoe UI", "Microsoft YaHei UI", "Arial Unicode MS", "Dialog" };
					}
					if ("ko".equals(eaLang)) {
						return new String[] { "Malgun Gothic", "Segoe UI", "Microsoft YaHei UI", "Arial Unicode MS", "Dialog" };
					}
					if (isTraditionalChinese(eastAsianForEnglish)) {
						return new String[] { "Microsoft JhengHei UI", "Microsoft YaHei UI", "Segoe UI", "Arial Unicode MS", "Dialog" };
					}
					return new String[] { "Microsoft YaHei UI", "Microsoft JhengHei UI", "Segoe UI", "Arial Unicode MS", "Dialog" };
				}
				return new String[] { "Segoe UI", "Arial", "Dialog" };
			default:
				return new String[] { "Segoe UI", "Arial", "Dialog" };
			}
		}

		// ===== macOS =====
		if (SystemUtils.isMacOS()) {
			switch (lang) {
			case "zh":
				if (traditionalChinese) {
					return isHongKongChinese(locale)
							? new String[] { "PingFang HK", "PingFang TC", "Heiti TC", "Dialog" }
							: new String[] { "PingFang TC", "PingFang HK", "Heiti TC", "Dialog" };
				}
				return new String[] { "PingFang SC", "Hiragino Sans GB", "Heiti SC", "Dialog" };
			case "ja":
				return new String[] { ".AppleSystemUIFont", "PingFang TC", "Dialog" };
			case "ko":
				return new String[] { "Apple SD Gothic Neo", "AppleGothic", "PingFang TC", "Dialog" };
			case "en":
				if (eastAsianForEnglish != null) {
					String eaLang = eastAsianForEnglish.getLanguage().toLowerCase(Locale.ROOT);
					if ("ja".equals(eaLang)) {
						return new String[] { ".AppleSystemUIFont", "PingFang SC", "Arial Unicode MS", "Dialog" };
					}
					if ("ko".equals(eaLang)) {
						return new String[] { "Apple SD Gothic Neo", "PingFang SC", "Arial Unicode MS", "Dialog" };
					}
					if (isTraditionalChinese(eastAsianForEnglish)) {
						return isHongKongChinese(eastAsianForEnglish)
								? new String[] { "PingFang HK", "PingFang TC", "Arial Unicode MS", "Dialog" }
								: new String[] { "PingFang TC", "PingFang HK", "Arial Unicode MS", "Dialog" };
					}
					return new String[] { "PingFang SC", "Arial Unicode MS", "Dialog" };
				}
				return new String[] { ".AppleSystemUIFont", "Helvetica Neue", "Arial", "Dialog" };
			default:
				// ❗不要再用 Helvetica / Zapf / Geeza
				return new String[] { ".AppleSystemUIFont", "Helvetica Neue", "Arial", "Dialog" };
			}
		}
		
		// ===== Linux =====
		if (SystemUtils.isPosixSystem()) {
			switch (lang) {
			case "zh":
				return traditionalChinese
						? new String[] { "Noto Sans CJK TC", "Noto Sans TC", "Source Han Sans TC", "WenQuanYi Micro Hei", "WenQuanYi Zen Hei", "Noto Sans Mono CJK TC", "Noto Sans", "DejaVu Sans", "Dialog" }
						: new String[] { "Noto Sans CJK SC", "Noto Sans SC", "Source Han Sans SC", "WenQuanYi Micro Hei", "WenQuanYi Zen Hei", "Noto Sans Mono CJK SC", "Noto Sans", "DejaVu Sans", "Dialog" };
			case "ja":
				return new String[] { "Noto Sans CJK JP", "Noto Sans JP", "Source Han Sans JP", "IPAPGothic", "VL PGothic", "TakaoPGothic", "Noto Sans Mono CJK JP", "Noto Sans", "DejaVu Sans", "Dialog" };
			case "ko":
				return new String[] { "Noto Sans CJK KR", "Noto Sans KR", "Source Han Sans K", "NanumGothic", "UnDotum", "Noto Sans Mono CJK KR", "Noto Sans", "DejaVu Sans", "Dialog" };
			case "ar":
				return new String[] { "Noto Sans Arabic", "DejaVu Sans", "Dialog" };
			case "hi":
				return new String[] { "Noto Sans Devanagari", "DejaVu Sans", "Dialog" };
			case "en":
				if (eastAsianForEnglish != null) {
					String eaLang = eastAsianForEnglish.getLanguage().toLowerCase(Locale.ROOT);
					if ("ja".equals(eaLang)) {
						return new String[] { "Noto Sans CJK JP", "Noto Sans JP", "Source Han Sans JP", "Noto Sans", "DejaVu Sans", "Dialog" };
					}
					if ("ko".equals(eaLang)) {
						return new String[] { "Noto Sans CJK KR", "Noto Sans KR", "Source Han Sans K", "Noto Sans", "DejaVu Sans", "Dialog" };
					}
					if (isTraditionalChinese(eastAsianForEnglish)) {
						return new String[] { "Noto Sans CJK TC", "Noto Sans TC", "Source Han Sans TC", "WenQuanYi Micro Hei", "Noto Sans", "DejaVu Sans", "Dialog" };
					}
					return new String[] { "Noto Sans CJK SC", "Noto Sans SC", "Source Han Sans SC", "WenQuanYi Micro Hei", "Noto Sans", "DejaVu Sans", "Dialog" };
				}
				return new String[] { "Noto Sans", "Ubuntu", "Cantarell", "Liberation Sans", "DejaVu Sans", "Dialog" };
			default:
				return new String[] { "Noto Sans", "Ubuntu", "Cantarell", "Liberation Sans", "DejaVu Sans", "Dialog" };
			}
		}

		// fallback（极少情况）
		return new String[] { "Dialog" };
	}

	private static boolean isCJKLanguage(String lang) {
		return "zh".equals(lang) || "ja".equals(lang) || "ko".equals(lang);
	}

	private static boolean isTraditionalChinese(Locale locale) {
		if (locale == null) {
			return false;
		}
		String script = locale.getScript();
		if ("Hant".equalsIgnoreCase(script)) {
			return true;
		}
		if ("Hans".equalsIgnoreCase(script)) {
			return false;
		}
		String country = locale.getCountry();
		return "TW".equalsIgnoreCase(country) || "HK".equalsIgnoreCase(country) || "MO".equalsIgnoreCase(country);
	}

	private static boolean isHongKongChinese(Locale locale) {
		return locale != null && "HK".equalsIgnoreCase(locale.getCountry());
	}

	private static boolean isSameCJKLocale(Locale uiLocale, Locale envLocale) {
		if (uiLocale == null || envLocale == null) {
			return false;
		}
		String uiLang = uiLocale.getLanguage().toLowerCase(Locale.ROOT);
		String envLang = envLocale.getLanguage().toLowerCase(Locale.ROOT);
		if (!uiLang.equals(envLang)) {
			return false;
		}
		if ("zh".equals(uiLang)) {
			return isTraditionalChinese(uiLocale) == isTraditionalChinese(envLocale);
		}
		return true;
	}

	private static Locale resolveEastAsianLocaleForEnglish(Locale uiLocale, Locale envLocale) {
		Locale byUiCountry = mapEastAsianCountryToLocale(uiLocale != null ? uiLocale.getCountry() : null);
		if (byUiCountry != null) {
			return byUiCountry;
		}
		if (envLocale != null) {
			String envLang = envLocale.getLanguage().toLowerCase(Locale.ROOT);
			if (isCJKLanguage(envLang)) {
				return envLocale;
			}
			return mapEastAsianCountryToLocale(envLocale.getCountry());
		}
		return null;
	}

	private static Locale mapEastAsianCountryToLocale(String country) {
		if (country == null || country.isEmpty()) {
			return null;
		}
		switch (country.toUpperCase(Locale.ROOT)) {
		case "CN":
		case "SG":
			return Locale.SIMPLIFIED_CHINESE;
		case "TW":
			return Locale.TRADITIONAL_CHINESE;
		case "HK":
			return new Locale("zh", "HK");
		case "MO":
			return new Locale("zh", "MO");
		case "JP":
			return Locale.JAPAN;
		case "KR":
			return Locale.KOREA;
		default:
			return null;
		}
	}

	private static String getValidationSampleText(Locale uiLocale, Locale envLocale) {
		String lang = uiLocale.getLanguage().toLowerCase(Locale.ROOT);
		if ("en".equals(lang)) {
			Locale eastAsian = resolveEastAsianLocaleForEnglish(uiLocale, envLocale);
			return eastAsian != null ? getLanguageSampleText(eastAsian) : "Aa09File folder";
		}
		return getLanguageSampleText(uiLocale);
	}

	private static String getLanguageSampleText(Locale locale) {
		String lang = locale.getLanguage().toLowerCase(Locale.ROOT);
		if ("zh".equals(lang)) {
			return isTraditionalChinese(locale) ? "Aa09繁體中文檔案資料夾空" : "Aa09简体中文文件夹空";
		}
		switch (lang) {
		case "ar":
			return "Aa09ملفمجلد";
		case "hi":
			return "Aa09फ़ाइलफ़ोल्डर";
		default:
			return getTestText(locale);
		}
	}

	private static Font getFirstSupportedFont(String[] availableFonts, String[] candidates, String testText) {
		int size = getDefaultSystemFont().getSize();
		for (String candidate : candidates) {
			if (StringUtils.contains(availableFonts, candidate)) {
				Font font = new Font(candidate, Font.PLAIN, size);
//				if (canDisplay(font, testText)) {
					return font;
//				}
			}
		}
		return null;
	}

	private static String getTestText(Locale locale) {
		String lang = locale.getLanguage().toLowerCase();
		if ("en".equals(lang)) {
			return MULTILINGUAL_TEST_TEXT;
		}
		if ("zh".equals(lang)) {
			return "TW".equalsIgnoreCase(locale.getCountry()) || "HK".equalsIgnoreCase(locale.getCountry())
					? "Aa09繁體中文檔案資料夾空"
					: "Aa09简体中文文件夹空";
		}
		switch (lang) {
		case "ja":
			return "Aa09日本語ファイル空";
		case "ko":
			return "Aa09한국어파일폴더";
		case "ru":
			return "Aa09Русскийфайл";
		case "pl":
			return "Aa09Zażółćgęśląjaźń";
		case "de":
			return "Aa09ÄÖÜäöüß";
		case "es":
			return "Aa09ÁÉÍÓÚÜÑ¿¡";
		case "fr":
			return "Aa09ÀÂÇÉÈÊËÎÏÔÙÛÜŸŒÆ";
		case "pt":
			return "Aa09ÁÂÃÀÇÉÊÍÓÔÕÚ";
		case "it":
			return "Aa09ÀÈÉÌÍÎÒÓÙÚ";
		default:
			return "Aa09File folder";
		}
	}

	private static boolean isComfortableUIFont(Font font) {
		FontMetrics metrics = new Canvas().getFontMetrics(font);
		if (metrics.getHeight() <= 0) {
			return false;
		}
		double averageWidthRatio = metrics.stringWidth("AaMmWw09") / 8.0 / metrics.getHeight();
		double ascentRatio = (double) metrics.getAscent() / metrics.getHeight();
		return averageWidthRatio >= 0.30 && averageWidthRatio <= 0.70 && ascentRatio >= 0.68 && ascentRatio <= 0.90;
	}

	/**
	 * 通过测量 CJK 横画（'一'）的视觉轮廓高度判断字体是否过细（如 Linux 可变字体回退到 Thin 100 的情况）
	 */
	private static boolean isTooThinCJKFont(Font font) {
		String psName = font.getPSName();
		if (psName != null && psName.toLowerCase(Locale.ROOT).contains("thin")) {
			return true;
		}
		if (!font.canDisplay('一')) {
			return false;
		}
		try {
			Font probe = font.deriveFont(Font.PLAIN, 100f);
			FontRenderContext frc = new FontRenderContext(null, true, true);
			Rectangle2D bounds = probe.createGlyphVector(frc, "一").getVisualBounds();
			return bounds.getHeight() > 0 && bounds.getHeight() < 4.5;
		} catch (Exception ignored) {
			return false;
		}
	}

	/**
	 * 检测字体是否能正确显示字符串
	 */
	private static boolean canDisplay(Font font, String text) {
		for (int i = 0; i < text.length(); i++) {
			if (!font.canDisplay(text.charAt(i))) {
				return false;
			}
		}
		return true;
	}

	public String[] getFontKeys() {
		return fontKeyNames;
	}

	public String getForegroundKey() {
		return componentName + ".foreground";
	}

	public void setFont(String fontFamily) {
		for (String fontKeyName : fontKeyNames) {
			Object value = UIManager.get(fontKeyName);
			// if (value instanceof FontUIResource) {
			FontUIResource oldf = (FontUIResource) value;
			Font newfont = new Font(fontFamily, oldf.getStyle(), oldf.getSize());
			FontUIResource fontRes = new FontUIResource(newfont);
			UIManager.put(fontKeyName, fontRes);
			// }
		}
	}

	public Font getFont() {
		Object value = UIManager.get(fontKeyNames[0]);
		// if (value instanceof FontUIResource) {
//		Font oldf = (Font) value;
		return (Font) value;
		// }
	}

	public void setFont(Font font) {
		FontUIResource fontRes = new FontUIResource(font);
		for (String fontKeyName : fontKeyNames) {
			UIManager.put(fontKeyName, fontRes);
		}
	}

	public static void setAllFont(Font font) {
		JComponents[] vs = JComponents.values();
		for (JComponents fontComponmentKey : vs) {
			fontComponmentKey.setFont(font);
		}
	}

	public static void setAllForeground(Color clr) {
		if (clr != null) {
			JComponents[] vs = JComponents.values();
			for (JComponents fontComponmentKey : vs) {
				UIManager.put(fontComponmentKey.getForegroundKey(), clr);
			}
		}
	}

	public static void setAllFont(String fontFamily) {
		JComponents[] vs = JComponents.values();
		for (JComponents fontComponmentKey : vs) {
			fontComponmentKey.setFont(fontFamily);
		}
	}

	public static Font getDefaultFont() {
		Font defaultFont = UIManager.getFont("Label.font");
		return defaultFont;
	}

	public static Font deriveFont(int style, float size) {
		return getDefaultFont().deriveFont(style, size);
	}

	public static Font deriveFontSize(float size) {
		return getDefaultFont().deriveFont(size);
	}

	public static Font deriveFontStyle(int style) {
		return getDefaultFont().deriveFont(style);
	}

}
