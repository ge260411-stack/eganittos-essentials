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
		int a = Math.round(EssentialsConfig.get().menuOpacity * 240f);
		return withAlpha(0x0D111B, a);
	}

	public static int sidebarBg() {
		int a = Math.round(EssentialsConfig.get().menuOpacity * 248f);
		return withAlpha(0x090C14, a);
	}

	public static int cardBg() {
		return 0xE6141A29;
	}

	public static int cardHoverBg() {
		return 0xF01B2338;
	}

	public static int surfaceBg() {
		return 0xD8101522;
	}

	public static int borderSubtle() {
		return 0x553B4A6B;
	}

	public static int textPrimary() {
		return 0xFFF3F6FF;
	}

	public static int textMuted() {
		return 0xFF94A3B8;
	}

	public static int success() {
		return 0xFF22C55E;
	}

	public static int danger() {
		return 0xFFEF4444;
	}

	public static void drawPanel(GuiGraphics g, int x, int y, int w, int h, int bgColor, int borderColor) {
		// Soft outer drop shadow
		g.fill(x + 2, y + 2, x + w + 2, y + h + 2, 0x55000000);
		// Main fill
		g.fill(x, y, x + w, y + h, bgColor);
		// Crisp 1px border with subtle rounded-corner pixel cutouts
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
		int border = active ? withAlpha(accent(), hovered ? 255 : 195) : (hovered ? 0xAA64748B : borderSubtle());
		drawPanel(g, x, y, w, h, bg, border);
		if (active) {
			g.fill(x + 1, y + 2, x + 3, y + h - 2, accent());
		}
	}

	public static void drawPillToggle(GuiGraphics g, int x, int y, boolean enabled) {
		int w = 30;
		int h = 14;
		int trackColor = enabled ? withAlpha(accent(), 220) : 0xFF283247;
		int border = enabled ? accent() : 0xFF475569;
		g.fill(x + 1, y, x + w - 1, y + h, trackColor);
		g.fill(x, y + 1, x + w, y + h - 1, trackColor);
		// Top & bottom subtle highlight
		g.fill(x + 2, y, x + w - 2, y + 1, border);
		int knobX = enabled ? (x + w - 12) : (x + 2);
		g.fill(knobX, y + 2, knobX + 10, y + h - 2, 0xFFFFFFFF);
	}

	public static void drawButton(GuiGraphics g, Font font, int x, int y, int w, int h, String label, boolean hovered, boolean primary) {
		int bg;
		int border;
		int txtColor;
		if (primary) {
			bg = hovered ? withAlpha(accent(), 240) : withAlpha(accentSecondary(), 220);
			border = accent();
			txtColor = 0xFFFFFFFF;
		} else {
			bg = hovered ? 0xFF232E47 : 0xFF171E30;
			border = hovered ? withAlpha(accent(), 200) : borderSubtle();
			txtColor = hovered ? 0xFFFFFFFF : textPrimary();
		}
		g.fill(x, y, x + w, y + h, bg);
		g.fill(x, y, x + w, y + 1, border);
		g.fill(x, y + h - 1, x + w, y + h, border);
		g.fill(x, y, x + 1, y + h, border);
		g.fill(x + w - 1, y, x + w, y + h, border);

		int textW = font.width(label);
		g.drawString(font, label, x + (w - textW) / 2, y + (h - 8) / 2, txtColor, true);
	}

	public static void drawSlider(GuiGraphics g, Font font, int x, int y, int w, int h, String label, float normalized, String valueText, boolean hovered) {
		float clamped = Math.max(0f, Math.min(1f, normalized));
		g.fill(x, y, x + w, y + h, 0xFF121826);
		int fillW = Math.round((w - 2) * clamped);
		if (fillW > 0) {
			g.fill(x + 1, y + 1, x + 1 + fillW, y + h - 1, withAlpha(accent(), hovered ? 190 : 145));
		}
		int border = hovered ? accent() : borderSubtle();
		g.fill(x, y, x + w, y + 1, border);
		g.fill(x, y + h - 1, x + w, y + h, border);
		g.fill(x, y, x + 1, y + h, border);
		g.fill(x + w - 1, y, x + w, y + h, border);

		g.drawString(font, label, x + 5, y + (h - 8) / 2, textPrimary(), true);
		int vw = font.width(valueText);
		g.drawString(font, valueText, x + w - vw - 5, y + (h - 8) / 2, accent(), true);
	}

	public static boolean isInside(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}
}
