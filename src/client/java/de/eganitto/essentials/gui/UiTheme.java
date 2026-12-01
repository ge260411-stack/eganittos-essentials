package de.eganitto.essentials.gui;

import de.eganitto.essentials.config.EssentialsConfig;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

public final class UiTheme {
	private UiTheme() {
	}

	public static int accent() {
		return EssentialsConfig.get().accent.primary;
	}

	public static int accentSecondary() {
		return EssentialsConfig.get().accent.secondary;
	}

	public static int withAlpha(int rgb, int alpha) {
		int a = Math.max(0, Math.min(255, alpha));
		return (a << 24) | (rgb & 0x00FFFFFF);
	}

	public static int panelBg() {
		int a = Math.round(EssentialsConfig.get().menuOpacity * 244f);
		return withAlpha(0x0D111B, a);
	}

	public static int sidebarBg() {
		int a = Math.round(EssentialsConfig.get().menuOpacity * 250f);
		return withAlpha(0x090C14, a);
	}

	public static int cardBg() {
		return 0xEE141A29;
	}

	public static int cardHoverBg() {
		return 0xF51D263C;
	}

	public static int surfaceBg() {
		return 0xE6101522;
	}

	public static int borderSubtle() {
		return 0x6647597E;
	}

	public static int textPrimary() {
		return 0xFFF8FAFC;
	}

	public static int textMuted() {
		return 0xFFA3B2C7;
	}

	public static int success() {
		return 0xFF22C55E;
	}

	public static int danger() {
		return 0xFFEF4444;
	}

	public static String clip(Font font, String text, int maxWidth) {
		if (text == null || maxWidth <= 6) return "";
		if (font.width(text) <= maxWidth) return text;
		String out = text;
		while (out.length() > 1 && font.width(out + "…") > maxWidth) {
			out = out.substring(0, out.length() - 1);
		}
		return out + "…";
	}

	public static void drawPanel(GuiGraphics g, int x, int y, int w, int h, int bgColor, int borderColor) {
		g.fill(x + 2, y + 2, x + w + 2, y + h + 2, 0x55000000);
		g.fill(x, y, x + w, y + h, bgColor);
		g.fill(x + 1, y, x + w - 1, y + 1, borderColor);
		g.fill(x + 1, y + h - 1, x + w - 1, y + h, borderColor);
		g.fill(x, y + 1, x + 1, y + h - 1, borderColor);
		g.fill(x + w - 1, y + 1, x + w, y + h - 1, borderColor);
	}

	public static void drawAccentTopBar(GuiGraphics g, int x, int y, int w) {
		g.fill(x, y, x + w, y + 2, accent());
		g.fill(x + w / 2, y, x + w, y + 2, accentSecondary());
	}

	public static void drawCard(GuiGraphics g, int x, int y, int w, int h, boolean hovered, boolean active) {
		int bg = hovered ? cardHoverBg() : cardBg();
		int border = active ? withAlpha(accent(), hovered ? 255 : 200) : (hovered ? 0xBB64748B : borderSubtle());
		drawPanel(g, x, y, w, h, bg, border);
		if (active) {
			g.fill(x + 1, y + 2, x + 3, y + h - 2, accent());
		}
	}

	public static void drawPillToggle(GuiGraphics g, int x, int y, boolean enabled) {
		int w = 28;
		int h = 13;
		int trackColor = enabled ? withAlpha(accent(), 230) : 0xFF283247;
		int border = enabled ? accent() : 0xFF475569;
		g.fill(x + 1, y, x + w - 1, y + h, trackColor);
		g.fill(x, y + 1, x + w, y + h - 1, trackColor);
		g.fill(x + 2, y, x + w - 2, y + 1, border);
		int knobX = enabled ? (x + w - 11) : (x + 2);
		g.fill(knobX, y + 2, knobX + 9, y + h - 2, 0xFFFFFFFF);
	}

	public static void drawButton(GuiGraphics g, Font font, int x, int y, int w, int h, String label, boolean hovered, boolean primary) {
		int bg;
		int border;
		int txtColor;
		if (primary) {
			bg = hovered ? withAlpha(accent(), 245) : withAlpha(accentSecondary(), 230);
			border = accent();
			txtColor = 0xFFFFFFFF;
		} else {
			bg = hovered ? 0xFF26334F : 0xFF182033;
			border = hovered ? withAlpha(accent(), 210) : borderSubtle();
			txtColor = hovered ? 0xFFFFFFFF : textPrimary();
		}
		g.fill(x, y, x + w, y + h, bg);
		g.fill(x, y, x + w, y + 1, border);
		g.fill(x, y + h - 1, x + w, y + h, border);
		g.fill(x, y, x + 1, y + h, border);
		g.fill(x + w - 1, y, x + w, y + h, border);

		String safe = clip(font, label, Math.max(8, w - 6));
		int textW = font.width(safe);
		g.drawString(font, safe, x + (w - textW) / 2, y + (h - 8) / 2, txtColor, true);
	}

	public static void drawSlider(GuiGraphics g, Font font, int x, int y, int w, int h, String label, float normalized, String valueText, boolean hovered) {
		float clamped = Math.max(0f, Math.min(1f, normalized));
		g.fill(x, y, x + w, y + h, 0xFF121826);
		int fillW = Math.round((w - 2) * clamped);
		if (fillW > 0) {
			g.fill(x + 1, y + 1, x + 1 + fillW, y + h - 1, withAlpha(accent(), hovered ? 200 : 150));
		}
		int border = hovered ? accent() : borderSubtle();
		g.fill(x, y, x + w, y + 1, border);
		g.fill(x, y + h - 1, x + w, y + h, border);
		g.fill(x, y, x + 1, y + h, border);
		g.fill(x + w - 1, y, x + w, y + h, border);

		int vw = font.width(valueText);
		int maxLabelW = Math.max(8, w - vw - 14);
		String safeLabel = clip(font, label, maxLabelW);
		g.drawString(font, safeLabel, x + 5, y + (h - 8) / 2, textPrimary(), true);
		g.drawString(font, valueText, x + w - vw - 5, y + (h - 8) / 2, 0xFFFFFFFF, true);
	}

	public static void drawTooltip(GuiGraphics g, Font font, int mouseX, int mouseY, int screenW, int screenH, String text) {
		if (text == null || text.isEmpty()) return;
		int tw = font.width(text) + 10;
		int th = 16;
		int tx = Math.min(screenW - tw - 4, mouseX + 8);
		int ty = Math.max(4, mouseY - th - 4);
		drawPanel(g, tx, ty, tw, th, 0xF50B101B, accent());
		g.drawString(font, text, tx + 5, ty + 4, textPrimary(), true);
	}

	public static boolean isInside(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}
}
