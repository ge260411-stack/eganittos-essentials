package de.eganitto.essentials.gui;

import de.eganitto.essentials.config.EssentialsConfig;
import de.eganitto.essentials.feature.HudRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

public class HudEditorScreen extends Screen {
	private final Screen parent;
	private WidgetHandle dragging = null;
	private int dragOffsetX = 0;
	private int dragOffsetY = 0;

	private record WidgetHandle(String name, EssentialsConfig.HudPos pos, int width, int height) {
	}

	public HudEditorScreen(Screen parent) {
		super(Component.literal("Eganitto's Essentials – HUD Editor"));
		this.parent = parent;
	}

	private List<WidgetHandle> buildHandles() {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		EssentialsConfig cfg = EssentialsConfig.get();
		List<WidgetHandle> list = new ArrayList<>();
		if (player == null) return list;

		int[] fpsSz = HudRenderer.getFpsPingSize(this.font, mc, player);
		list.add(new WidgetHandle("FPS & Ping", cfg.fpsPingPos, fpsSz[0], fpsSz[1]));

		int[] coordSz = HudRenderer.getCoordsSize(this.font, player);
		list.add(new WidgetHandle("Koordinaten", cfg.coordsPos, coordSz[0], coordSz[1]));

		int[] ksSz = HudRenderer.getKeystrokesSize();
		list.add(new WidgetHandle("Keystrokes", cfg.keystrokesPos, ksSz[0], ksSz[1]));

		int[] armorSz = HudRenderer.getArmorSize();
		list.add(new WidgetHandle("Rüstung", cfg.armorPos, armorSz[0], armorSz[1]));

		int[] potSz = HudRenderer.getPotionsSize(this.font, player, true);
		list.add(new WidgetHandle("Tränke", cfg.potionsPos, potSz[0], potSz[1]));

		int[] clkSz = HudRenderer.getClockSize(this.font);
		list.add(new WidgetHandle("Uhrzeit", cfg.clockPos, clkSz[0], clkSz[1]));

		int[] tgtSz = HudRenderer.getTargetSize();
		list.add(new WidgetHandle("Ziel-Info", cfg.targetPos, tgtSz[0], tgtSz[1]));

		return list;
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		g.fill(0, 0, this.width, this.height, 0x55060912);

		// Center alignment guides
		int cx = this.width / 2;
		int cy = this.height / 2;
		g.fill(cx, 0, cx + 1, this.height, 0x33FFFFFF);
		g.fill(0, cy, this.width, cy + 1, 0x33FFFFFF);

		// Render all HUD widgets in preview mode
		HudRenderer.renderAllWidgets(g, true);

		// Render draggable frames
		for (WidgetHandle h : buildHandles()) {
			boolean hovered = UiTheme.isInside(mouseX, mouseY, h.pos.x, h.pos.y, h.width, h.height);
			boolean isDrag = dragging != null && dragging.pos == h.pos;
			int border = isDrag ? UiTheme.accent() : (hovered ? 0xFFFFFFFF : UiTheme.withAlpha(UiTheme.accent(), 140));
			g.fill(h.pos.x - 1, h.pos.y - 1, h.pos.x + h.width + 1, h.pos.y, border);
			g.fill(h.pos.x - 1, h.pos.y + h.height, h.pos.x + h.width + 1, h.pos.y + h.height + 1, border);
			g.fill(h.pos.x - 1, h.pos.y, h.pos.x, h.pos.y + h.height, border);
			g.fill(h.pos.x + h.width, h.pos.y, h.pos.x + h.width + 1, h.pos.y + h.height, border);

			if (hovered || isDrag) {
				g.drawString(this.font, h.name, h.pos.x, Math.max(2, h.pos.y - 10), UiTheme.accent(), true);
			}
		}

		// Bottom toolbar
		int barW = 290;
		int barH = 34;
		int barX = (this.width - barW) / 2;
		int barY = this.height - 44;
		UiTheme.drawPanel(g, barX, barY, barW, barH, UiTheme.panelBg(), UiTheme.accent());
		g.drawString(this.font, "HUD-Elemente per Maus ziehen", barX + 10, barY + 6, UiTheme.textPrimary(), true);
		g.drawString(this.font, "ESC = Speichern & Zurück", barX + 10, barY + 18, UiTheme.textMuted(), true);

		int resetX = barX + barW - 122;
		int resetY = barY + 7;
		UiTheme.drawButton(g, this.font, resetX, resetY, 56, 20, "Reset", UiTheme.isInside(mouseX, mouseY, resetX, resetY, 56, 20), false);

		int doneX = barX + barW - 62;
		UiTheme.drawButton(g, this.font, doneX, resetY, 54, 20, "Fertig", UiTheme.isInside(mouseX, mouseY, doneX, resetY, 54, 20), true);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x();
		double my = event.y();

		int barW = 290;
		int barX = (this.width - barW) / 2;
		int barY = this.height - 44;
		int resetX = barX + barW - 122;
		int resetY = barY + 7;
		int doneX = barX + barW - 62;

		if (UiTheme.isInside(mx, my, resetX, resetY, 56, 20)) {
			EssentialsConfig.get().resetHudPositions();
			return true;
		}
		if (UiTheme.isInside(mx, my, doneX, resetY, 54, 20)) {
			onClose();
			return true;
		}

		if (event.button() == 0) {
			List<WidgetHandle> handles = buildHandles();
			for (int i = handles.size() - 1; i >= 0; i--) {
				WidgetHandle h = handles.get(i);
				if (UiTheme.isInside(mx, my, h.pos.x, h.pos.y, h.width, h.height)) {
					this.dragging = h;
					this.dragOffsetX = (int) mx - h.pos.x;
					this.dragOffsetY = (int) my - h.pos.y;
					return true;
				}
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
		if (this.dragging != null) {
			int nx = (int) event.x() - this.dragOffsetX;
			int ny = (int) event.y() - this.dragOffsetY;
			nx = Math.max(2, Math.min(this.width - this.dragging.width - 2, nx));
			ny = Math.max(2, Math.min(this.height - this.dragging.height - 2, ny));
			this.dragging.pos.x = nx;
			this.dragging.pos.y = ny;
			return true;
		}
		return super.mouseDragged(event, dragX, dragY);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (this.dragging != null) {
			EssentialsConfig.get().save();
			this.dragging = null;
			return true;
		}
		return super.mouseReleased(event);
	}

	@Override
	public void onClose() {
		EssentialsConfig.get().save();
		Minecraft.getInstance().setScreen(this.parent);
	}
}
