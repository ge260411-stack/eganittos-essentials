package de.eganitto.essentials.gui;

import com.mojang.blaze3d.platform.InputConstants;
import de.eganitto.essentials.EganittosEssentialsClient;
import de.eganitto.essentials.config.EssentialsConfig;
import de.eganitto.essentials.feature.QuickCommandRunner;
import de.eganitto.essentials.module.ClientModule;
import de.eganitto.essentials.module.ModuleRegistry;
import de.eganitto.essentials.textures.TextureCanvas;
import de.eganitto.essentials.textures.TexturePackManager;
import de.eganitto.essentials.textures.TextureTarget;
import de.eganitto.essentials.textures.TextureTemplates;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class EssentialsMenuScreen extends Screen {
	private enum MainTab {
		MODULES("Module", "✦"),
		STUDIO("Texturen", "✎"),
		HUD("HUD-Editor", "▦"),
		COMMANDS("Commands", "⌘"),
		SETTINGS("Design & Keys", "⚙");

		final String label;
		final String icon;

		MainTab(String label, String icon) {
			this.label = label;
			this.icon = icon;
		}
	}

	private enum StudioSubTab {
		TARGETS("Ziele"),
		TEMPLATES("Vorlagen"),
		IMPORTS("Import");

		final String label;

		StudioSubTab(String label) {
			this.label = label;
		}
	}

	private enum StudioCenterMode {
		EDITOR,
		PRESET_PREVIEW,
		TEMPLATE_PREVIEW,
		BACKUPS
	}

	private static final int[] SWATCHES = {
		0xFF00E5FF, 0xFF38BDF8, 0xFF3B82F6, 0xFFA855F7, 0xFFE879F9, 0xFFF43F5E, 0xFFFF7A18, 0xFFFACC15,
		0xFF22C55E, 0xFF10B981, 0xFFFFFFFF, 0xFFCBD5E1, 0xFF64748B, 0xFF334155, 0xFF0F172A, 0xFF000000
	};

	private final Screen parent;

	// Layout bounds
	private int winX, winY, winW, winH;
	private int sidebarW = 116;
	private int contentX, contentY, contentW, contentH;

	// Navigation & Search
	private MainTab activeTab = MainTab.MODULES;
	private ClientModule.Category activeModuleCat = ClientModule.Category.ALL;
	private String searchQuery = "";
	private EditBox searchBox;
	private int moduleScroll = 0;

	// Toast & hover tooltip
	private String toastMessage = "";
	private long toastUntilMs = 0L;
	private int toastColor = 0xFF22C55E;
	private String pendingTooltip = null;

	// Texture Studio state
	private StudioSubTab studioSubTab = StudioSubTab.TARGETS;
	private StudioCenterMode studioCenterMode = StudioCenterMode.EDITOR;
	private TextureTarget.Category studioCategory = TextureTarget.Category.ALL;
	private TextureTarget selectedTarget = TextureTarget.byId("diamond_sword");
	private final TextureCanvas canvas = new TextureCanvas();
	private TextureCanvas.Tool activeTool = TextureCanvas.Tool.PEN;
	private boolean mirrorX = false;
	private int colorR = 0, colorG = 229, colorB = 255, colorA = 255;
	private int studioListScroll = 0;
	private boolean paintingCanvas = false;
	private int lineStartX = -1, lineStartY = -1;
	private int hoverPixelX = -1, hoverPixelY = -1;
	private int draggingColorSlider = -1;
	private EditBox packNameBox;
	private List<Path> cachedImportFiles = List.of();
	private List<TexturePackManager.BackupEntry> cachedBackups = List.of();

	// Safe Preview & Confirmation state (prevents accidental pack overwrites!)
	private TextureTemplates.StylePreset previewingPreset = null;
	private List<Map.Entry<TextureTarget, int[]>> previewPresetEntries = List.of();
	private int previewSelectedItemIdx = 0;
	private int previewScroll = 0;
	private boolean confirmOverwriteArmed = false;
	private TextureTemplates.SingleTemplate previewingTemplate = null;
	private int backupsScroll = 0;

	// Quick Commands state
	private int selectedCmdIndex = 0;
	private EditBox cmdLabelBox;
	private EditBox cmdTextBox;
	private int cmdScroll = 0;

	// Settings & Keybind state
	private KeyMapping activeKeybind = null;
	private boolean draggingOpacity = false;
	private int settingsScroll = 0;

	public EssentialsMenuScreen(Screen parent) {
		super(Component.literal("Eganitto's Essentials"));
		this.parent = parent;
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		// Backdrop is rendered cleanly at the start of render() without blurring menu text.
	}

	@Override
	protected void init() {
		super.init();

		this.winW = Math.min(this.width - 16, 656);
		this.winH = Math.min(this.height - 16, 404);
		this.winX = (this.width - this.winW) / 2;
		this.winY = (this.height - this.winH) / 2;

		this.sidebarW = Math.min(118, Math.max(94, this.winW / 5));
		this.contentX = this.winX + this.sidebarW + 8;
		this.contentY = this.winY + 38;
		this.contentW = this.winW - this.sidebarW - 16;
		this.contentH = this.winH - 46;

		// Global Search Bar
		int searchW = Math.max(90, Math.min(240, this.contentW - 106));
		this.searchBox = new EditBox(this.font, this.contentX, this.winY + 10, searchW, 18, Component.literal("Suche"));
		this.searchBox.setHint(Component.literal("§7Suchen..."));
		this.searchBox.setValue(this.searchQuery);
		this.searchBox.setResponder(val -> {
			this.searchQuery = val;
			this.moduleScroll = 0;
			this.studioListScroll = 0;
			this.cmdScroll = 0;
		});
		addRenderableWidget(this.searchBox);

		// Studio pack name EditBox
		int rightColX = getStudioRightX();
		int rightColW = getStudioRightW();
		this.packNameBox = new EditBox(this.font, rightColX, this.contentY + this.contentH - 80, rightColW, 15, Component.literal("Packname"));
		this.packNameBox.setMaxLength(36);
		this.packNameBox.setValue(EssentialsConfig.get().activeCustomPack);
		this.packNameBox.setResponder(val -> {
			if (!val.isBlank()) {
				EssentialsConfig.get().activeCustomPack = TexturePackManager.sanitizePackName(val);
				EssentialsConfig.get().save();
				refreshBackupList();
			}
		});
		addRenderableWidget(this.packNameBox);

		// Quick Command EditBoxes
		int cmdEditY = this.contentY + this.contentH - 46;
		int labelW = Math.max(76, Math.min(115, this.contentW / 3 - 8));
		int cmdX = this.contentX + labelW + 14;
		int cmdW = Math.max(80, this.contentX + this.contentW - cmdX - 6);

		this.cmdLabelBox = new EditBox(this.font, this.contentX + 6, cmdEditY + 18, labelW, 18, Component.literal("Name"));
		this.cmdLabelBox.setMaxLength(24);
		this.cmdLabelBox.setResponder(val -> {
			EssentialsConfig cfg = EssentialsConfig.get();
			if (selectedCmdIndex >= 0 && selectedCmdIndex < cfg.quickCommands.size()) {
				cfg.quickCommands.get(selectedCmdIndex).label = val;
				cfg.save();
			}
		});
		addRenderableWidget(this.cmdLabelBox);

		this.cmdTextBox = new EditBox(this.font, cmdX, cmdEditY + 18, cmdW, 18, Component.literal("Befehl"));
		this.cmdTextBox.setMaxLength(120);
		this.cmdTextBox.setResponder(val -> {
			EssentialsConfig cfg = EssentialsConfig.get();
			if (selectedCmdIndex >= 0 && selectedCmdIndex < cfg.quickCommands.size()) {
				cfg.quickCommands.get(selectedCmdIndex).command = val;
				cfg.save();
			}
		});
		addRenderableWidget(this.cmdTextBox);

		loadSelectedCommandToInputs();
		refreshImportList();
		refreshBackupList();
		if (canvas.getSize() == 16 && isCanvasEmpty()) {
			loadTargetIntoCanvas(this.selectedTarget);
		}
		updateWidgetVisibility();
	}

	private boolean isCanvasEmpty() {
		int s = canvas.getSize();
		for (int y = 0; y < s; y++) {
			for (int x = 0; x < s; x++) {
				if (canvas.getPixel(x, y) != 0) return false;
			}
		}
		return true;
	}

	private void updateWidgetVisibility() {
		boolean inStudio = (activeTab == MainTab.STUDIO);
		boolean inCommands = (activeTab == MainTab.COMMANDS);
		if (packNameBox != null) {
			packNameBox.visible = inStudio;
			packNameBox.active = inStudio;
		}
		if (cmdLabelBox != null) {
			cmdLabelBox.visible = inCommands;
			cmdLabelBox.active = inCommands;
		}
		if (cmdTextBox != null) {
			cmdTextBox.visible = inCommands;
			cmdTextBox.active = inCommands;
		}
	}

	private void loadSelectedCommandToInputs() {
		EssentialsConfig cfg = EssentialsConfig.get();
		if (selectedCmdIndex >= 0 && selectedCmdIndex < cfg.quickCommands.size()) {
			EssentialsConfig.QuickCommandEntry entry = cfg.quickCommands.get(selectedCmdIndex);
			if (cmdLabelBox != null) cmdLabelBox.setValue(entry.label != null ? entry.label : "");
			if (cmdTextBox != null) cmdTextBox.setValue(entry.command != null ? entry.command : "");
		}
	}

	private void refreshImportList() {
		this.cachedImportFiles = TexturePackManager.listImportPngFiles();
	}

	private void refreshBackupList() {
		this.cachedBackups = TexturePackManager.listBackups();
	}

	private void loadTargetIntoCanvas(TextureTarget target) {
		this.selectedTarget = target;
		this.studioCenterMode = StudioCenterMode.EDITOR;
		this.confirmOverwriteArmed = false;
		Path customFile = TexturePackManager.getTextureFileInPack(target);
		if (Files.exists(customFile) && canvas.loadFromPngFile(customFile)) {
			canvas.markClean();
			return;
		}
		if (canvas.loadFromMinecraftResource(target.toIdentifier())) {
			canvas.markClean();
			return;
		}
		canvas.clear();
		canvas.markClean();
	}

	private void openPresetPreview(TextureTemplates.StylePreset preset) {
		this.previewingPreset = preset;
		this.previewPresetEntries = new ArrayList<>(TextureTemplates.buildCompleteStylePack(preset).entrySet());
		this.previewSelectedItemIdx = 0;
		this.previewScroll = 0;
		this.confirmOverwriteArmed = false;
		this.studioCenterMode = StudioCenterMode.PRESET_PREVIEW;
	}

	private void openTemplatePreview(TextureTemplates.SingleTemplate tpl) {
		this.previewingTemplate = tpl;
		this.confirmOverwriteArmed = false;
		this.studioCenterMode = StudioCenterMode.TEMPLATE_PREVIEW;
	}

	private int currentArgb() {
		return ((colorA & 0xFF) << 24) | ((colorR & 0xFF) << 16) | ((colorG & 0xFF) << 8) | (colorB & 0xFF);
	}

	private void setColorFromArgb(int argb) {
		colorA = (argb >>> 24) & 0xFF;
		colorR = (argb >>> 16) & 0xFF;
		colorG = (argb >>> 8) & 0xFF;
		colorB = argb & 0xFF;
		if (colorA == 0) colorA = 255;
	}

	private void showToast(String msg, int color) {
		this.toastMessage = msg;
		this.toastColor = color;
		this.toastUntilMs = System.currentTimeMillis() + 3800L;
	}

	// Studio column geometry
	private int getStudioLeftW() {
		return Math.min(148, Math.max(106, (int) (contentW * 0.28f)));
	}

	private int getStudioRightW() {
		return Math.min(156, Math.max(118, (int) (contentW * 0.30f)));
	}

	private int getStudioCenterX() {
		return contentX + getStudioLeftW() + 6;
	}

	private int getStudioCenterW() {
		return Math.max(104, contentW - getStudioLeftW() - getStudioRightW() - 12);
	}

	private int getStudioRightX() {
		return contentX + contentW - getStudioRightW();
	}

	private int[] getCanvasRect() {
		int cx = getStudioCenterX();
		int cw = getStudioCenterW();
		int maxSide = Math.max(64, Math.min(cw - 6, contentH - 72));
		int gridCount = canvas.getSize();
		int cell = Math.max(2, maxSide / gridCount);
		int side = cell * gridCount;
		int rx = cx + (cw - side) / 2;
		int ry = contentY + 18;
		return new int[]{rx, ry, side, cell};
	}

	/** Helper to draw any 16x16 ARGB pixel array crisply at arbitrary pixel scale! */
	private static void drawPixelArt16(GuiGraphics g, int[] pixels16, int x, int y, int scale) {
		if (pixels16 == null || pixels16.length < 256) return;
		for (int py = 0; py < 16; py++) {
			int rowOff = py * 16;
			int dy = y + py * scale;
			for (int px = 0; px < 16; px++) {
				int col = pixels16[rowOff + px];
				if ((col >>> 24) > 0) {
					int dx = x + px * scale;
					g.fill(dx, dy, dx + scale, dy + scale, col);
				}
			}
		}
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		this.pendingTooltip = null;

		g.fill(0, 0, this.width, this.height, 0x99040710);

		UiTheme.drawPanel(g, winX, winY, winW, winH, UiTheme.panelBg(), UiTheme.withAlpha(UiTheme.accent(), 180));
		UiTheme.drawAccentTopBar(g, winX + 1, winY + 1, winW - 2);

		g.fill(winX + 1, winY + 3, winX + sidebarW, winY + winH - 1, UiTheme.sidebarBg());
		g.fill(winX + sidebarW, winY + 3, winX + sidebarW + 1, winY + winH - 1, UiTheme.borderSubtle());

		int sbTextMax = sidebarW - 18;
		g.drawString(this.font, UiTheme.clip(this.font, "EGANITTO'S", sbTextMax), winX + 10, winY + 10, UiTheme.accent(), true);
		g.drawString(this.font, UiTheme.clip(this.font, "Essentials 1.21.11", sbTextMax), winX + 10, winY + 21, UiTheme.textMuted(), false);
		g.fill(winX + 8, winY + 34, winX + sidebarW - 8, winY + 35, UiTheme.borderSubtle());

		int tabY = winY + 42;
		for (MainTab tab : MainTab.values()) {
			int tx = winX + 6;
			int tw = sidebarW - 12;
			int th = 22;
			boolean active = (tab == activeTab);
			boolean hov = UiTheme.isInside(mouseX, mouseY, tx, tabY, tw, th);
			if (active) {
				g.fill(tx, tabY, tx + tw, tabY + th, UiTheme.withAlpha(UiTheme.accent(), 52));
				g.fill(tx, tabY + 2, tx + 3, tabY + th - 2, UiTheme.accent());
			} else if (hov) {
				g.fill(tx, tabY, tx + tw, tabY + th, 0x33FFFFFF);
			}
			int txtCol = active ? 0xFFFFFFFF : (hov ? 0xFFE2E8F0 : UiTheme.textMuted());
			String tabText = UiTheme.clip(this.font, tab.icon + " " + tab.label, tw - 10);
			g.drawString(this.font, tabText, tx + 7, tabY + 7, txtCol, true);
			tabY += 25;
		}

		if (winY + winH - 38 > tabY + 6) {
			String menuKeyTxt = EganittosEssentialsClient.getOpenMenuKey().getTranslatedKeyMessage().getString();
			g.fill(winX + 6, winY + winH - 34, winX + sidebarW - 6, winY + winH - 8, 0xAA141A29);
			g.drawString(this.font, UiTheme.clip(this.font, "Menü-Taste:", sidebarW - 18), winX + 10, winY + winH - 30, UiTheme.textMuted(), false);
			g.drawString(this.font, UiTheme.clip(this.font, menuKeyTxt, sidebarW - 18), winX + 10, winY + winH - 19, UiTheme.accent(), true);
		}

		int closeX = winX + winW - 26;
		int closeY = winY + 10;
		UiTheme.drawButton(g, this.font, closeX, closeY, 18, 18, "✕", UiTheme.isInside(mouseX, mouseY, closeX, closeY, 18, 18), false);

		long enabledCount = ModuleRegistry.all().stream().filter(ClientModule::isEnabled).count();
		String badge = enabledCount + "/" + ModuleRegistry.all().size() + " aktiv";
		int badgeW = this.font.width(badge) + 12;
		int badgeX = closeX - badgeW - 6;
		if (this.searchBox != null && badgeX > this.searchBox.getX() + this.searchBox.getWidth() + 8) {
			g.fill(badgeX, winY + 11, badgeX + badgeW, winY + 27, 0xCC162033);
			g.drawString(this.font, badge, badgeX + 6, winY + 15, UiTheme.accent(), true);
		}

		g.fill(contentX, winY + 33, winX + winW - 8, winY + 34, UiTheme.borderSubtle());

		switch (activeTab) {
			case MODULES -> renderModulesTab(g, mouseX, mouseY);
			case STUDIO -> renderStudioTab(g, mouseX, mouseY);
			case HUD -> renderHudTab(g, mouseX, mouseY);
			case COMMANDS -> renderCommandsTab(g, mouseX, mouseY);
			case SETTINGS -> renderSettingsTab(g, mouseX, mouseY);
		}

		super.render(g, mouseX, mouseY, partialTick);

		if (!toastMessage.isEmpty() && System.currentTimeMillis() < toastUntilMs) {
			String clippedToast = UiTheme.clip(this.font, toastMessage, winW - 28);
			int tw = this.font.width(clippedToast) + 16;
			int tx = winX + (winW - tw) / 2;
			int ty = winY + winH - 22;
			UiTheme.drawPanel(g, tx, ty, tw, 17, 0xF80C1220, toastColor);
			g.drawString(this.font, clippedToast, tx + 8, ty + 4, toastColor, true);
		}

		if (pendingTooltip != null) {
			UiTheme.drawTooltip(g, this.font, mouseX, mouseY, this.width, this.height, pendingTooltip);
		}
	}

	// ==================== TAB 1: MODULES ====================

	private void renderModulesTab(GuiGraphics g, int mouseX, int mouseY) {
		ClientModule.Category[] cats = ClientModule.Category.values();
		int chipGap = 4;
		int totalChipsW = 0;
		for (ClientModule.Category c : cats) totalChipsW += this.font.width(c.label) + 14 + chipGap;
		boolean compactChips = totalChipsW > contentW;

		int chipX = contentX;
		int chipY = contentY;
		int uniformW = (contentW - chipGap * (cats.length - 1)) / cats.length;
		for (ClientModule.Category cat : cats) {
			int cw = compactChips ? uniformW : (this.font.width(cat.label) + 14);
			boolean active = (cat == activeModuleCat);
			boolean hov = UiTheme.isInside(mouseX, mouseY, chipX, chipY, cw, 16);
			UiTheme.drawButton(g, this.font, chipX, chipY, cw, 16, cat.label, hov, active);
			chipX += cw + chipGap;
		}

		List<ClientModule> modules = ModuleRegistry.filter(activeModuleCat, searchQuery);
		int gridTop = contentY + 22;
		int gridH = contentH - 24;
		int cols = (contentW >= 340) ? 2 : 1;
		int gap = 7;
		int cardW = (contentW - gap * (cols - 1)) / cols;
		int cardH = 62;

		int rows = (modules.size() + cols - 1) / cols;
		int totalH = rows * (cardH + gap);
		int maxScroll = Math.max(0, totalH - gridH);
		moduleScroll = Math.max(0, Math.min(maxScroll, moduleScroll));

		g.enableScissor(contentX - 2, gridTop, contentX + contentW + 2, gridTop + gridH);

		if (modules.isEmpty()) {
			g.drawCenteredString(this.font, UiTheme.clip(this.font, "Keine Module für \"" + searchQuery + "\"", contentW - 12),
				contentX + contentW / 2, gridTop + 36, UiTheme.textMuted());
		}

		for (int i = 0; i < modules.size(); i++) {
			ClientModule m = modules.get(i);
			int col = i % cols;
			int row = i / cols;
			int cx = contentX + col * (cardW + gap);
			int cy = gridTop + row * (cardH + gap) - moduleScroll;
			if (cy + cardH < gridTop || cy > gridTop + gridH) continue;

			boolean hovered = UiTheme.isInside(mouseX, mouseY, cx, cy, cardW, cardH)
				&& mouseY >= gridTop && mouseY < gridTop + gridH;
			boolean enabled = m.isEnabled();
			UiTheme.drawCard(g, cx, cy, cardW, cardH, hovered, enabled);

			String title = UiTheme.clip(this.font, m.name, cardW - 48);
			g.drawString(this.font, title, cx + 9, cy + 7, UiTheme.textPrimary(), true);
			UiTheme.drawPillToggle(g, cx + cardW - 36, cy + 6, enabled);

			g.drawString(this.font, m.category.label, cx + 9, cy + 20, UiTheme.accent(), false);

			String desc = UiTheme.clip(this.font, m.description, cardW - 18);
			g.drawString(this.font, desc, cx + 9, cy + 32, UiTheme.textMuted(), false);

			if (m.hasExtraOption()) {
				String ex = UiTheme.clip(this.font, m.getExtraLabel(), cardW - 26);
				int exW = this.font.width(ex) + 10;
				int exX = cx + 9;
				int exY = cy + 45;
				boolean exHov = UiTheme.isInside(mouseX, mouseY, exX, exY, exW, 13)
					&& mouseY >= gridTop && mouseY < gridTop + gridH;
				g.fill(exX, exY, exX + exW, exY + 13, exHov ? UiTheme.withAlpha(UiTheme.accent(), 160) : 0xCC1E293B);
				g.drawString(this.font, ex, exX + 5, exY + 3, 0xFFFFFFFF, true);
			}
		}

		g.disableScissor();
	}

	// ==================== TAB 2: TEXTUREN-STUDIO ====================

	private void renderStudioTab(GuiGraphics g, int mouseX, int mouseY) {
		int leftX = contentX;
		int leftW = getStudioLeftW();
		int centerX = getStudioCenterX();
		int centerW = getStudioCenterW();
		int rightX = getStudioRightX();
		int rightW = getStudioRightW();

		// --- LEFT COLUMN: Subtabs ---
		int subW = (leftW - 4) / 3;
		int sx = leftX;
		for (StudioSubTab st : StudioSubTab.values()) {
			boolean act = (st == studioSubTab);
			boolean hov = UiTheme.isInside(mouseX, mouseY, sx, contentY, subW, 16);
			UiTheme.drawButton(g, this.font, sx, contentY, subW, 16, st.label, hov, act);
			sx += subW + 2;
		}

		int listTop = contentY + 20;
		int listH = contentH - 22;
		UiTheme.drawPanel(g, leftX, listTop, leftW, listH, UiTheme.surfaceBg(), UiTheme.borderSubtle());

		if (studioSubTab == StudioSubTab.TARGETS) {
			String catTxt = "Kat: " + studioCategory.label;
			boolean catHov = UiTheme.isInside(mouseX, mouseY, leftX + 4, listTop + 4, leftW - 8, 16);
			UiTheme.drawButton(g, this.font, leftX + 4, listTop + 4, leftW - 8, 16, catTxt, catHov, false);

			List<TextureTarget> targets = TextureTarget.filter(studioCategory, searchQuery);
			int itemsTop = listTop + 24;
			int itemsH = listH - 28;
			int rowH = 18;
			int maxScroll = Math.max(0, targets.size() * rowH - itemsH);
			studioListScroll = Math.max(0, Math.min(maxScroll, studioListScroll));

			g.enableScissor(leftX + 2, itemsTop, leftX + leftW - 2, itemsTop + itemsH);
			for (int i = 0; i < targets.size(); i++) {
				TextureTarget t = targets.get(i);
				int ry = itemsTop + i * rowH - studioListScroll;
				if (ry + rowH < itemsTop || ry > itemsTop + itemsH) continue;
				boolean sel = (t == selectedTarget && studioCenterMode == StudioCenterMode.EDITOR);
				boolean hov = UiTheme.isInside(mouseX, mouseY, leftX + 4, ry, leftW - 8, rowH - 2)
					&& mouseY >= itemsTop && mouseY < itemsTop + itemsH;
				if (sel) {
					g.fill(leftX + 4, ry, leftX + leftW - 4, ry + rowH - 2, UiTheme.withAlpha(UiTheme.accent(), 75));
					g.fill(leftX + 4, ry, leftX + 6, ry + rowH - 2, UiTheme.accent());
				} else if (hov) {
					g.fill(leftX + 4, ry, leftX + leftW - 4, ry + rowH - 2, 0x33FFFFFF);
				}
				boolean custom = TexturePackManager.hasCustomTexture(t);
				g.fill(leftX + 8, ry + 6, leftX + 12, ry + 10, custom ? UiTheme.success() : 0xFF64748B);
				g.drawString(this.font, UiTheme.clip(this.font, t.displayName, leftW - 22), leftX + 16, ry + 4, sel ? 0xFFFFFFFF : UiTheme.textPrimary(), true);
			}
			g.disableScissor();
		} else if (studioSubTab == StudioSubTab.TEMPLATES) {
			List<TextureTemplates.StylePreset> presets = TextureTemplates.presets();
			List<TextureTemplates.SingleTemplate> singles = TextureTemplates.standaloneTemplates();

			int itemsTop = listTop + 4;
			int itemsH = listH - 8;
			int totalH = 16 + presets.size() * 28 + 20 + singles.size() * 22;
			int maxScroll = Math.max(0, totalH - itemsH);
			studioListScroll = Math.max(0, Math.min(maxScroll, studioListScroll));

			g.enableScissor(leftX + 2, itemsTop, leftX + leftW - 2, itemsTop + itemsH);
			int ry = itemsTop - studioListScroll;
			g.drawString(this.font, UiTheme.clip(this.font, "Style-Packs (Vorschau):", leftW - 12), leftX + 6, ry + 2, UiTheme.accent(), true);
			ry += 15;
			for (TextureTemplates.StylePreset p : presets) {
				if (!searchQuery.isBlank()
					&& !p.name.toLowerCase().contains(searchQuery.toLowerCase())
					&& !p.description.toLowerCase().contains(searchQuery.toLowerCase())) {
					continue;
				}
				boolean sel = (studioCenterMode == StudioCenterMode.PRESET_PREVIEW && previewingPreset == p);
				boolean hov = UiTheme.isInside(mouseX, mouseY, leftX + 4, ry, leftW - 8, 24)
					&& mouseY >= itemsTop && mouseY < itemsTop + itemsH;
				g.fill(leftX + 4, ry, leftX + leftW - 4, ry + 24, sel ? UiTheme.withAlpha(p.primary, 65) : (hov ? 0xFF232F4A : 0xFF151C2E));
				g.fill(leftX + 4, ry, leftX + 7, ry + 24, p.primary);
				// Live 16x16 sword thumbnail right in the list!
				int[] swordPreview = TextureTemplates.generateShortSword(p.primary, p.secondary, p.accent, p.dark, p.highlight);
				g.fill(leftX + 9, ry + 4, leftX + 25, ry + 20, 0xFF0C101B);
				drawPixelArt16(g, swordPreview, leftX + 9, ry + 4, 1);

				g.drawString(this.font, UiTheme.clip(this.font, p.name, leftW - 34), leftX + 28, ry + 3, 0xFFFFFFFF, true);
				g.drawString(this.font, UiTheme.clip(this.font, "Klick = Vorschau", leftW - 34), leftX + 28, ry + 14, UiTheme.accent(), false);
				if (hov) pendingTooltip = "Vorschau öffnen (überschreibt nichts!): " + p.name;
				ry += 28;
			}
			ry += 4;
			g.drawString(this.font, UiTheme.clip(this.font, "Einzelvorlagen:", leftW - 12), leftX + 6, ry + 2, 0xFFFACC15, true);
			ry += 15;
			for (TextureTemplates.SingleTemplate st : singles) {
				if (!searchQuery.isBlank()
					&& !st.name.toLowerCase().contains(searchQuery.toLowerCase())
					&& !st.categoryHint.toLowerCase().contains(searchQuery.toLowerCase())) {
					continue;
				}
				boolean sel = (studioCenterMode == StudioCenterMode.TEMPLATE_PREVIEW && previewingTemplate == st);
				boolean hov = UiTheme.isInside(mouseX, mouseY, leftX + 4, ry, leftW - 8, 20)
					&& mouseY >= itemsTop && mouseY < itemsTop + itemsH;
				g.fill(leftX + 4, ry, leftX + leftW - 4, ry + 20, sel ? UiTheme.withAlpha(UiTheme.accent(), 70) : (hov ? 0xFF232F4A : 0xFF131929));
				// Live 16x16 thumbnail right in the list!
				g.fill(leftX + 6, ry + 2, leftX + 22, ry + 18, 0xFF0C101B);
				drawPixelArt16(g, st.pixels16, leftX + 6, ry + 2, 1);
				g.drawString(this.font, UiTheme.clip(this.font, st.name, leftW - 30), leftX + 25, ry + 6, UiTheme.textPrimary(), true);
				if (hov) pendingTooltip = "Klick für große Vorschau: " + st.name;
				ry += 22;
			}
			g.disableScissor();
		} else {
			int btnY = listTop + 4;
			int half = (leftW - 10) / 2;
			UiTheme.drawButton(g, this.font, leftX + 4, btnY, half, 16, "Ordner", UiTheme.isInside(mouseX, mouseY, leftX + 4, btnY, half, 16), true);
			UiTheme.drawButton(g, this.font, leftX + 6 + half, btnY, half, 16, "Neu", UiTheme.isInside(mouseX, mouseY, leftX + 6 + half, btnY, half, 16), false);

			g.drawString(this.font, UiTheme.clip(this.font, "PNG per Drag&Drop", leftW - 12), leftX + 6, btnY + 21, UiTheme.accent(), false);
			g.drawString(this.font, UiTheme.clip(this.font, "ins Fenster ziehen!", leftW - 12), leftX + 6, btnY + 32, UiTheme.textMuted(), false);

			int itemsTop = btnY + 46;
			int itemsH = listH - 52;
			int rowH = 18;
			int maxScroll = Math.max(0, cachedImportFiles.size() * rowH - itemsH);
			studioListScroll = Math.max(0, Math.min(maxScroll, studioListScroll));

			g.enableScissor(leftX + 2, itemsTop, leftX + leftW - 2, itemsTop + itemsH);
			if (cachedImportFiles.isEmpty()) {
				g.drawString(this.font, UiTheme.clip(this.font, "Keine PNGs in", leftW - 12), leftX + 6, itemsTop + 6, UiTheme.textMuted(), false);
				g.drawString(this.font, UiTheme.clip(this.font, "imports/ gefunden.", leftW - 12), leftX + 6, itemsTop + 17, UiTheme.textMuted(), false);
			} else {
				for (int i = 0; i < cachedImportFiles.size(); i++) {
					Path p = cachedImportFiles.get(i);
					String fname = p.getFileName().toString();
					int ry = itemsTop + i * rowH - studioListScroll;
					if (ry + rowH < itemsTop || ry > itemsTop + itemsH) continue;
					boolean hov = UiTheme.isInside(mouseX, mouseY, leftX + 4, ry, leftW - 8, rowH - 2)
						&& mouseY >= itemsTop && mouseY < itemsTop + itemsH;
					g.fill(leftX + 4, ry, leftX + leftW - 4, ry + rowH - 2, hov ? 0xFF232F4A : 0xFF131929);
					g.drawString(this.font, UiTheme.clip(this.font, fname, leftW - 14), leftX + 7, ry + 4, UiTheme.textPrimary(), true);
				}
			}
			g.disableScissor();
		}

		// --- CENTER COLUMN: Editor OR Safe Visual Preview OR Backups ---
		switch (studioCenterMode) {
			case EDITOR -> renderStudioCenterEditor(g, mouseX, mouseY, centerX, centerW);
			case PRESET_PREVIEW -> renderStudioCenterPresetPreview(g, mouseX, mouseY, centerX, centerW);
			case TEMPLATE_PREVIEW -> renderStudioCenterTemplatePreview(g, mouseX, mouseY, centerX, centerW);
			case BACKUPS -> renderStudioCenterBackups(g, mouseX, mouseY, centerX, centerW);
		}

		// --- RIGHT COLUMN: Color Picker, Live Preview & Safe Pack Manager ---
		renderStudioRightColumn(g, mouseX, mouseY, rightX, rightW);
	}

	private void renderStudioCenterEditor(GuiGraphics g, int mouseX, int mouseY, int centerX, int centerW) {
		String resTag = canvas.getSize() + "x" + canvas.getSize();
		int resW = this.font.width(resTag);
		String header = selectedTarget.displayName + (canvas.isDirty() ? " *" : "");
		g.drawString(this.font, UiTheme.clip(this.font, header, centerW - resW - 8), centerX, contentY + 4, UiTheme.textPrimary(), true);
		g.drawString(this.font, resTag, centerX + centerW - resW, contentY + 4, UiTheme.accent(), true);

		int[] rect = getCanvasRect();
		int crx = rect[0], cry = rect[1], cside = rect[2], cell = rect[3];
		int gridSize = canvas.getSize();

		UiTheme.drawPanel(g, crx - 2, cry - 2, cside + 4, cside + 4, 0xFF0A0D16, UiTheme.accent());

		hoverPixelX = -1;
		hoverPixelY = -1;
		for (int py = 0; py < gridSize; py++) {
			for (int px = 0; px < gridSize; px++) {
				int x0 = crx + px * cell;
				int y0 = cry + py * cell;
				int checker = ((px + py) & 1) == 0 ? 0xFF202838 : 0xFF171D2A;
				g.fill(x0, y0, x0 + cell, y0 + cell, checker);

				int argb = canvas.getPixel(px, py);
				if ((argb >>> 24) > 0) {
					g.fill(x0, y0, x0 + cell, y0 + cell, argb);
				}

				if (EssentialsConfig.get().studioShowGrid && cell >= 6) {
					g.fill(x0, y0, x0 + cell, y0 + 1, 0x24FFFFFF);
					g.fill(x0, y0, x0 + 1, y0 + cell, 0x24FFFFFF);
				}

				if (mouseX >= x0 && mouseX < x0 + cell && mouseY >= y0 && mouseY < y0 + cell) {
					hoverPixelX = px;
					hoverPixelY = py;
				}
			}
		}

		if (mirrorX) {
			int midX = crx + cside / 2;
			g.fill(midX, cry, midX + 1, cry + cside, 0xBB00E5FF);
		}

		if (hoverPixelX >= 0 && hoverPixelY >= 0) {
			int hx = crx + hoverPixelX * cell;
			int hy = cry + hoverPixelY * cell;
			g.fill(hx, hy, hx + cell, hy + 1, 0xFFFFFFFF);
			g.fill(hx, hy + cell - 1, hx + cell, hy + cell, 0xFFFFFFFF);
			g.fill(hx, hy, hx + 1, hy + cell, 0xFFFFFFFF);
			g.fill(hx + cell - 1, hy, hx + cell, hy + cell, 0xFFFFFFFF);
		}

		// Tools row 1
		int toolY1 = cry + cside + 7;
		TextureCanvas.Tool[] tools = TextureCanvas.Tool.values();
		String[] shortToolLabels = {"Stift", "Radier", "Füll", "Pip.", "Linie"};
		int tw1 = (centerW - (tools.length - 1) * 3) / tools.length;
		int tx = centerX;
		for (int i = 0; i < tools.length; i++) {
			TextureCanvas.Tool tool = tools[i];
			boolean act = (tool == activeTool);
			boolean hov = UiTheme.isInside(mouseX, mouseY, tx, toolY1, tw1, 16);
			UiTheme.drawButton(g, this.font, tx, toolY1, tw1, 16, shortToolLabels[i], hov, act);
			if (hov) pendingTooltip = "Werkzeug: " + tool.label;
			tx += tw1 + 3;
		}

		// Tools row 2
		int toolY2 = toolY1 + 20;
		String[] shortActions = {
			mirrorX ? "Sym:AN" : "Sym",
			"Undo",
			"Redo",
			canvas.getSize() == 16 ? "32px" : "16px",
			"Orig.",
			"Leer"
		};
		String[] actionTooltips = {
			"Spiegel-Modus (horizontale Symmetrie)",
			"Rückgängig im Editor (Strg+Z)",
			"Wiederholen im Editor (Strg+Y)",
			"Auflösung wechseln (16x16 / 32x32)",
			"Original Minecraft-Textur laden",
			"Leinwand leeren (Undo möglich)"
		};
		int tw2 = (centerW - (shortActions.length - 1) * 3) / shortActions.length;
		int ax = centerX;
		for (int i = 0; i < shortActions.length; i++) {
			boolean primary = (i == 0 && mirrorX);
			boolean hov = UiTheme.isInside(mouseX, mouseY, ax, toolY2, tw2, 16);
			UiTheme.drawButton(g, this.font, ax, toolY2, tw2, 16, shortActions[i], hov, primary);
			if (hov) pendingTooltip = actionTooltips[i];
			ax += tw2 + 3;
		}
	}

	/** Full interactive grid preview of ALL textures inside a Style-Pack BEFORE applying! */
	private void renderStudioCenterPresetPreview(GuiGraphics g, int mouseX, int mouseY, int centerX, int centerW) {
		if (previewingPreset == null) {
			studioCenterMode = StudioCenterMode.EDITOR;
			return;
		}
		int backW = 54;
		UiTheme.drawButton(g, this.font, centerX, contentY, backW, 16, "← Editor",
			UiTheme.isInside(mouseX, mouseY, centerX, contentY, backW, 16), false);

		String title = "Vorschau: " + previewingPreset.name;
		g.drawString(this.font, UiTheme.clip(this.font, title, centerW - backW - 8), centerX + backW + 6, contentY + 4, previewingPreset.primary, true);
		g.drawString(this.font, UiTheme.clip(this.font, "Sicher: Nichts überschrieben! Wähle 1 Textur oder ganzes Set.", centerW), centerX, contentY + 19, UiTheme.textMuted(), false);

		int gridTop = contentY + 31;
		int bottomAreaH = 44;
		int gridH = Math.max(60, contentH - 31 - bottomAreaH - 4);
		UiTheme.drawPanel(g, centerX, gridTop, centerW, gridH, UiTheme.surfaceBg(), UiTheme.withAlpha(previewingPreset.primary, 170));

		int pad = 5;
		int tileW = 46;
		int tileH = 48;
		int cols = Math.max(2, (centerW - pad * 2 + 4) / (tileW + 4));
		int actualTileW = (centerW - pad * 2 - (cols - 1) * 4) / cols;
		int rows = (previewPresetEntries.size() + cols - 1) / cols;
		int totalH = rows * (tileH + 4) + pad * 2;
		int maxScroll = Math.max(0, totalH - gridH);
		previewScroll = Math.max(0, Math.min(maxScroll, previewScroll));

		g.enableScissor(centerX + 2, gridTop + 2, centerX + centerW - 2, gridTop + gridH - 2);
		for (int i = 0; i < previewPresetEntries.size(); i++) {
			Map.Entry<TextureTarget, int[]> entry = previewPresetEntries.get(i);
			int col = i % cols;
			int row = i / cols;
			int tx = centerX + pad + col * (actualTileW + 4);
			int ty = gridTop + pad + row * (tileH + 4) - previewScroll;
			if (ty + tileH < gridTop || ty > gridTop + gridH) continue;

			boolean sel = (i == previewSelectedItemIdx);
			boolean hov = UiTheme.isInside(mouseX, mouseY, tx, ty, actualTileW, tileH)
				&& mouseY >= gridTop + 2 && mouseY < gridTop + gridH - 2;
			int bg = sel ? UiTheme.withAlpha(previewingPreset.primary, 65) : (hov ? 0xFF232F4A : 0xFF141A29);
			int border = sel ? previewingPreset.primary : (hov ? 0xAAFFFFFF : UiTheme.borderSubtle());
			g.fill(tx, ty, tx + actualTileW, ty + tileH, bg);
			g.fill(tx, ty, tx + actualTileW, ty + 1, border);
			g.fill(tx, ty + tileH - 1, tx + actualTileW, ty + tileH, border);
			g.fill(tx, ty, tx + 1, ty + tileH, border);
			g.fill(tx + actualTileW - 1, ty, tx + actualTileW, ty + tileH, border);

			// Draw 32x32 crisp pixel art centered in tile
			int artX = tx + (actualTileW - 32) / 2;
			int artY = ty + 3;
			g.fill(artX, artY, artX + 32, artY + 32, 0xFF0D111C);
			drawPixelArt16(g, entry.getValue(), artX, artY, 2);

			String itemLabel = UiTheme.clip(this.font, entry.getKey().displayName, actualTileW - 4);
			g.drawString(this.font, itemLabel, tx + (actualTileW - this.font.width(itemLabel)) / 2, ty + 37, UiTheme.textPrimary(), false);
			if (hov) pendingTooltip = entry.getKey().displayName + " (Klick zum Auswählen)";
		}
		g.disableScissor();

		// Bottom safe actions
		int actY1 = contentY + contentH - 42;
		String selName = (previewSelectedItemIdx >= 0 && previewSelectedItemIdx < previewPresetEntries.size())
			? previewPresetEntries.get(previewSelectedItemIdx).getKey().displayName : "Textur";
		UiTheme.drawButton(g, this.font, centerX, actY1, centerW, 18, "Nur '" + selName + "' in Editor laden",
			UiTheme.isInside(mouseX, mouseY, centerX, actY1, centerW, 18), false);

		int actY2 = contentY + contentH - 20;
		int half = (centerW - 4) / 2;
		boolean newPackHov = UiTheme.isInside(mouseX, mouseY, centerX, actY2, half, 18);
		UiTheme.drawButton(g, this.font, centerX, actY2, half, 18, "Als neues Pack", newPackHov, true);
		if (newPackHov) pendingTooltip = "Sicher! Erstellt separates Pack 'Eganittos_" + previewingPreset.name + "' (dein Pack bleibt erhalten).";

		boolean ovHov = UiTheme.isInside(mouseX, mouseY, centerX + half + 4, actY2, half, 18);
		String ovLabel = confirmOverwriteArmed ? "WIRKLICH? (Backup)" : "Überschreiben";
		if (confirmOverwriteArmed) {
			// Prominent red warning button on 2nd confirmation step
			int bx = centerX + half + 4;
			g.fill(bx, actY2, bx + half, actY2 + 18, ovHov ? 0xFFDC2626 : 0xFFB91C1C);
			g.fill(bx, actY2, bx + half, actY2 + 1, 0xFFFCA5A5);
			g.fill(bx, actY2 + 17, bx + half, actY2 + 18, 0xFFFCA5A5);
			String safe = UiTheme.clip(this.font, ovLabel, half - 6);
			g.drawString(this.font, safe, bx + (half - this.font.width(safe)) / 2, actY2 + 5, 0xFFFFFFFF, true);
		} else {
			UiTheme.drawButton(g, this.font, centerX + half + 4, actY2, half, 18, ovLabel, ovHov, false);
		}
		if (ovHov) pendingTooltip = "Erstellt zuerst ein automatisches Backup (mit Pack-Undo rückgängig machbar).";
	}

	/** Enlarged safe visual preview of a single template before loading into canvas */
	private void renderStudioCenterTemplatePreview(GuiGraphics g, int mouseX, int mouseY, int centerX, int centerW) {
		if (previewingTemplate == null) {
			studioCenterMode = StudioCenterMode.EDITOR;
			return;
		}
		int backW = 54;
		UiTheme.drawButton(g, this.font, centerX, contentY, backW, 16, "← Editor",
			UiTheme.isInside(mouseX, mouseY, centerX, contentY, backW, 16), false);
		g.drawString(this.font, UiTheme.clip(this.font, "Vorschau: " + previewingTemplate.name, centerW - backW - 8),
			centerX + backW + 6, contentY + 4, UiTheme.accent(), true);

		int maxArt = Math.max(64, Math.min(centerW - 24, contentH - 86));
		int scale = Math.max(3, maxArt / 16);
		int side = scale * 16;
		int ax = centerX + (centerW - side) / 2;
		int ay = contentY + 24;

		UiTheme.drawPanel(g, ax - 3, ay - 3, side + 6, side + 6, 0xFF0A0D16, UiTheme.accent());
		for (int py = 0; py < 16; py++) {
			for (int px = 0; px < 16; px++) {
				int checker = ((px + py) & 1) == 0 ? 0xFF202838 : 0xFF171D2A;
				g.fill(ax + px * scale, ay + py * scale, ax + (px + 1) * scale, ay + (py + 1) * scale, checker);
			}
		}
		drawPixelArt16(g, previewingTemplate.pixels16, ax, ay, scale);

		g.drawCenteredString(this.font, UiTheme.clip(this.font, "Ziel im Editor: " + selectedTarget.displayName, centerW),
			centerX + centerW / 2, ay + side + 8, UiTheme.textMuted());

		int btnY = contentY + contentH - 22;
		int loadW = (centerW - 4) * 2 / 3;
		int cancelW = centerW - loadW - 4;
		UiTheme.drawButton(g, this.font, centerX, btnY, loadW, 20, "In Editor laden (Undo ok)",
			UiTheme.isInside(mouseX, mouseY, centerX, btnY, loadW, 20), true);
		UiTheme.drawButton(g, this.font, centerX + loadW + 4, btnY, cancelW, 20, "Abbrechen",
			UiTheme.isInside(mouseX, mouseY, centerX + loadW + 4, btnY, cancelW, 20), false);
	}

	/** Full list of automatic Pack Backups with 1-click Restore */
	private void renderStudioCenterBackups(GuiGraphics g, int mouseX, int mouseY, int centerX, int centerW) {
		int backW = 54;
		UiTheme.drawButton(g, this.font, centerX, contentY, backW, 16, "← Editor",
			UiTheme.isInside(mouseX, mouseY, centerX, contentY, backW, 16), false);
		g.drawString(this.font, UiTheme.clip(this.font, "Auto-Backups (" + cachedBackups.size() + ")", centerW - backW - 8),
			centerX + backW + 6, contentY + 4, UiTheme.accent(), true);
		g.drawString(this.font, UiTheme.clip(this.font, "Vor jedem Speichern/Set wird automatisch gesichert.", centerW),
			centerX, contentY + 19, UiTheme.textMuted(), false);

		int listTop = contentY + 32;
		int listH = contentH - 34;
		UiTheme.drawPanel(g, centerX, listTop, centerW, listH, UiTheme.surfaceBg(), UiTheme.borderSubtle());

		if (cachedBackups.isEmpty()) {
			g.drawCenteredString(this.font, "Noch keine Backups vorhanden.", centerX + centerW / 2, listTop + 28, UiTheme.textMuted());
			return;
		}

		int rowH = 24;
		int maxScroll = Math.max(0, cachedBackups.size() * rowH - (listH - 8));
		backupsScroll = Math.max(0, Math.min(maxScroll, backupsScroll));

		g.enableScissor(centerX + 2, listTop + 2, centerX + centerW - 2, listTop + listH - 2);
		for (int i = 0; i < cachedBackups.size(); i++) {
			TexturePackManager.BackupEntry b = cachedBackups.get(i);
			int ry = listTop + 4 + i * rowH - backupsScroll;
			if (ry + rowH < listTop || ry > listTop + listH) continue;
			g.fill(centerX + 5, ry, centerX + centerW - 5, ry + 21, 0xFF141B2D);
			int restoreW = 64;
			g.drawString(this.font, UiTheme.clip(this.font, b.displayLabel(), centerW - restoreW - 18), centerX + 9, ry + 6, UiTheme.textPrimary(), true);
			int rx = centerX + centerW - restoreW - 8;
			UiTheme.drawButton(g, this.font, rx, ry + 2, restoreW, 17, "Laden",
				UiTheme.isInside(mouseX, mouseY, rx, ry + 2, restoreW, 17), i == 0);
		}
		g.disableScissor();
	}

	private void renderStudioRightColumn(GuiGraphics g, int mouseX, int mouseY, int rightX, int rightW) {
		int ry = contentY;
		int color = currentArgb();
		int gridSize = canvas.getSize();

		g.drawString(this.font, "Farbe", rightX, ry + 2, UiTheme.textPrimary(), true);
		String hex = String.format("#%02X%02X%02X", colorR, colorG, colorB);
		g.drawString(this.font, hex, rightX + rightW - this.font.width(hex), ry + 2, UiTheme.accent(), true);
		ry += 13;

		// Current color swatch (26x26) + live preview (32x32)
		g.fill(rightX, ry, rightX + 26, ry + 26, 0xFF28344B);
		g.fill(rightX + 2, ry + 2, rightX + 24, ry + 24, color);

		int prevX = rightX + 32;
		int prevSize = 32;
		g.fill(prevX - 1, ry - 1, prevX + prevSize + 1, ry + prevSize + 1, 0xFF0A0D16);
		int pScale = Math.max(1, prevSize / gridSize);
		for (int py = 0; py < gridSize; py++) {
			for (int px = 0; px < gridSize; px++) {
				int pCol = canvas.getPixel(px, py);
				if ((pCol >>> 24) > 0) {
					g.fill(prevX + px * pScale, ry + py * pScale, prevX + (px + 1) * pScale, ry + (py + 1) * pScale, pCol);
				}
			}
		}
		int infoX = prevX + prevSize + 5;
		int infoMaxW = Math.max(16, rightX + rightW - infoX);
		g.drawString(this.font, UiTheme.clip(this.font, "Live", infoMaxW), infoX, ry + 5, UiTheme.textMuted(), false);
		g.drawString(this.font, UiTheme.clip(this.font, gridSize + "px", infoMaxW), infoX, ry + 17, UiTheme.accent(), true);
		ry += 35;

		// RGB + Alpha sliders
		String[] chNames = {"R", "G", "B", "A"};
		int[] chVals = {colorR, colorG, colorB, colorA};
		for (int i = 0; i < 4; i++) {
			boolean hov = UiTheme.isInside(mouseX, mouseY, rightX, ry, rightW, 11);
			UiTheme.drawSlider(g, this.font, rightX, ry, rightW, 11, chNames[i], chVals[i] / 255.0f, String.valueOf(chVals[i]), hov);
			ry += 13;
		}

		ry += 3;
		int packSectionTop = contentY + contentH - 92;
		int maxSwatchH = (packSectionTop - ry - 5) / 2;
		int swSize = Math.min(12, Math.min(maxSwatchH, (rightW - 14) / 8));
		if (swSize >= 6) {
			for (int i = 0; i < SWATCHES.length; i++) {
				int colIdx = i % 8;
				int rowIdx = i / 8;
				int swx = rightX + colIdx * (swSize + 2);
				int swy = ry + rowIdx * (swSize + 2);
				boolean selected = (SWATCHES[i] == (0xFF000000 | (colorR << 16) | (colorG << 8) | colorB));
				if (selected) {
					g.fill(swx - 1, swy - 1, swx + swSize + 1, swy + swSize + 1, 0xFFFFFFFF);
				}
				g.fill(swx, swy, swx + swSize, swy + swSize, SWATCHES[i]);
			}
		}

		// Pack Manager bottom section (packNameBox sits at contentY + contentH - 80)
		g.drawString(this.font, "Pack-Name:", rightX, packSectionTop, UiTheme.textMuted(), false);

		// Row 1: Speichern | ZIP | Pack Aus
		int row1Y = contentY + contentH - 61;
		int thirdW = (rightW - 6) / 3;
		boolean saveHov = UiTheme.isInside(mouseX, mouseY, rightX, row1Y, thirdW, 15);
		boolean zipHov = UiTheme.isInside(mouseX, mouseY, rightX + thirdW + 3, row1Y, thirdW, 15);
		boolean offHov = UiTheme.isInside(mouseX, mouseY, rightX + (thirdW + 3) * 2, row1Y, rightW - (thirdW + 3) * 2, 15);
		UiTheme.drawButton(g, this.font, rightX, row1Y, thirdW, 15, "Save", saveHov, false);
		UiTheme.drawButton(g, this.font, rightX + thirdW + 3, row1Y, thirdW, 15, "ZIP", zipHov, false);
		UiTheme.drawButton(g, this.font, rightX + (thirdW + 3) * 2, row1Y, rightW - (thirdW + 3) * 2, 15, "Aus", offHov, false);
		if (saveHov) pendingTooltip = "Aktuelle Textur ins Pack speichern (erstellt Auto-Backup)";
		if (zipHov) pendingTooltip = "Aktives Pack als .zip exportieren";
		if (offHov) pendingTooltip = "Dieses Custom-Pack in Minecraft deaktivieren";

		// Row 2: Pack-Undo (N) | Backups
		int row2Y = contentY + contentH - 43;
		int halfW = (rightW - 4) / 2;
		boolean undoHov = UiTheme.isInside(mouseX, mouseY, rightX, row2Y, halfW, 15);
		boolean bkHov = UiTheme.isInside(mouseX, mouseY, rightX + halfW + 4, row2Y, halfW, 15);
		UiTheme.drawButton(g, this.font, rightX, row2Y, halfW, 15, "Undo(" + cachedBackups.size() + ")", undoHov, !cachedBackups.isEmpty());
		UiTheme.drawButton(g, this.font, rightX + halfW + 4, row2Y, halfW, 15, "Backups", bkHov, studioCenterMode == StudioCenterMode.BACKUPS);
		if (undoHov) pendingTooltip = "Pack-Undo: Letztes automatisches Backup wiederherstellen!";
		if (bkHov) pendingTooltip = "Alle automatischen Pack-Backups anzeigen & wiederherstellen";

		// Row 3: Apply & Live-Reload
		int applyY = contentY + contentH - 23;
		UiTheme.drawButton(g, this.font, rightX, applyY, rightW, 19, "Anwenden & Reload",
			UiTheme.isInside(mouseX, mouseY, rightX, applyY, rightW, 19), true);
	}

	// ==================== TAB 3: HUD EDITOR ====================

	private void renderHudTab(GuiGraphics g, int mouseX, int mouseY) {
		g.drawString(this.font, "HUD-Layout & Elemente", contentX, contentY + 2, UiTheme.textPrimary(), true);
		g.drawString(this.font, UiTheme.clip(this.font, "Verschiebe alle HUD-Anzeigen frei per Drag & Drop.", contentW), contentX, contentY + 15, UiTheme.textMuted(), false);

		int btnGap = 8;
		int btn1W = Math.min(206, (contentW - btnGap) / 2 + 16);
		int btn2W = Math.max(90, contentW - btn1W - btnGap);
		int openY = contentY + 32;
		UiTheme.drawButton(g, this.font, contentX, openY, btn1W, 22, "HUD-Editor öffnen", UiTheme.isInside(mouseX, mouseY, contentX, openY, btn1W, 22), true);
		UiTheme.drawButton(g, this.font, contentX + btn1W + btnGap, openY, btn2W, 22, "Reset Positionen", UiTheme.isInside(mouseX, mouseY, contentX + btn1W + btnGap, openY, btn2W, 22), false);

		List<ClientModule> hudMods = ModuleRegistry.filter(ClientModule.Category.HUD, searchQuery);
		int listTop = contentY + 64;
		int listH = contentH - 66;
		int cols = (contentW >= 320) ? 2 : 1;
		int gap = 7;
		int cw = (contentW - gap * (cols - 1)) / cols;

		g.enableScissor(contentX - 2, listTop, contentX + contentW + 2, listTop + listH);
		for (int i = 0; i < hudMods.size(); i++) {
			ClientModule m = hudMods.get(i);
			int cx = contentX + (i % cols) * (cw + gap);
			int cy = listTop + (i / cols) * 33;
			if (cy + 27 > listTop + listH) break;
			boolean hov = UiTheme.isInside(mouseX, mouseY, cx, cy, cw, 27);
			UiTheme.drawCard(g, cx, cy, cw, 27, hov, m.isEnabled());
			g.drawString(this.font, UiTheme.clip(this.font, m.name, cw - 46), cx + 9, cy + 9, UiTheme.textPrimary(), true);
			UiTheme.drawPillToggle(g, cx + cw - 36, cy + 7, m.isEnabled());
		}
		g.disableScissor();
	}

	// ==================== TAB 4: QUICK COMMANDS ====================

	private void renderCommandsTab(GuiGraphics g, int mouseX, int mouseY) {
		EssentialsConfig cfg = EssentialsConfig.get();
		g.drawString(this.font, UiTheme.clip(this.font, "Quick-Commands (wie Invsee QuickCmd)", contentW), contentX, contentY + 2, UiTheme.textPrimary(), true);
		g.drawString(this.font, UiTheme.clip(this.font, "Platzhalter {player} = Spieler im Fadenkreuz.", contentW), contentX, contentY + 14, UiTheme.textMuted(), false);

		int listTop = contentY + 28;
		int editY = contentY + contentH - 46;
		int listH = Math.max(40, editY - listTop - 6);
		int rowStep = 31;
		int maxScroll = Math.max(0, cfg.quickCommands.size() * rowStep - listH);
		cmdScroll = Math.max(0, Math.min(maxScroll, cmdScroll));

		g.enableScissor(contentX - 2, listTop, contentX + contentW + 2, listTop + listH);
		int drawIdx = 0;
		for (int i = 0; i < cfg.quickCommands.size(); i++) {
			EssentialsConfig.QuickCommandEntry entry = cfg.quickCommands.get(i);
			if (!searchQuery.isBlank()
				&& !entry.label.toLowerCase().contains(searchQuery.toLowerCase())
				&& !entry.command.toLowerCase().contains(searchQuery.toLowerCase())) {
				continue;
			}
			int ry = listTop + drawIdx * rowStep - cmdScroll;
			drawIdx++;
			if (ry + 27 < listTop || ry > listTop + listH) continue;

			boolean sel = (i == selectedCmdIndex);
			boolean hov = UiTheme.isInside(mouseX, mouseY, contentX, ry, contentW, 27)
				&& mouseY >= listTop && mouseY < listTop + listH;
			UiTheme.drawCard(g, contentX, ry, contentW, 27, hov || sel, entry.enabled);

			String slotBadge = (i < 4) ? ("T" + (i + 1)) : "Menü";
			int textMax = Math.max(60, contentW - 104);
			g.drawString(this.font, UiTheme.clip(this.font, "[" + slotBadge + "] " + entry.label, textMax), contentX + 9, ry + 4, UiTheme.textPrimary(), true);
			g.drawString(this.font, UiTheme.clip(this.font, entry.command, textMax), contentX + 9, ry + 15, UiTheme.textMuted(), false);

			int testX = contentX + contentW - 90;
			UiTheme.drawButton(g, this.font, testX, ry + 5, 46, 17, "Start", UiTheme.isInside(mouseX, mouseY, testX, ry + 5, 46, 17), sel);
			UiTheme.drawPillToggle(g, contentX + contentW - 36, ry + 7, entry.enabled);
		}
		g.disableScissor();

		int labelW = Math.max(76, Math.min(115, this.contentW / 3 - 8));
		int cmdX = this.contentX + labelW + 14;
		UiTheme.drawPanel(g, contentX, editY, contentW, 42, UiTheme.surfaceBg(), UiTheme.accent());
		g.drawString(this.font, UiTheme.clip(this.font, "Name (Slot " + (selectedCmdIndex + 1) + "):", labelW), contentX + 6, editY + 5, UiTheme.textMuted(), false);
		g.drawString(this.font, UiTheme.clip(this.font, "Befehl (/invsee {player}):", Math.max(60, contentX + contentW - cmdX - 6)), cmdX, editY + 5, UiTheme.textMuted(), false);
	}

	// ==================== TAB 5: DESIGN & TASTEN ====================

	private void renderSettingsTab(GuiGraphics g, int mouseX, int mouseY) {
		EssentialsConfig cfg = EssentialsConfig.get();
		int leftW = (contentW - 10) / 2;
		int rightX = contentX + leftW + 10;
		int rightW = contentW - leftW - 10;

		g.drawString(this.font, UiTheme.clip(this.font, "Tastenbelegungen", leftW), contentX, contentY + 2, UiTheme.textPrimary(), true);
		String hint = activeKeybind != null ? "Taste/Maus drücken (ESC=Aus)" : "Klick zum Ändern";
		g.drawString(this.font, UiTheme.clip(this.font, hint, leftW), contentX, contentY + 13, activeKeybind != null ? 0xFFFACC15 : UiTheme.textMuted(), false);

		KeyMapping[] bindings = getAllKeyMappings();
		String[] shortKeyNames = {
			"Menü öffnen",
			"Toggle Sprint",
			"Smooth Zoom",
			"Fullbright",
			"Quick-Cmd 1",
			"Quick-Cmd 2",
			"Quick-Cmd 3",
			"Quick-Cmd 4"
		};

		int listTop = contentY + 26;
		int listH = contentH - 28;
		int rowStep = 22;
		int maxScroll = Math.max(0, bindings.length * rowStep - listH);
		settingsScroll = Math.max(0, Math.min(maxScroll, settingsScroll));

		g.enableScissor(contentX - 2, listTop, contentX + leftW + 2, listTop + listH);
		for (int i = 0; i < bindings.length; i++) {
			KeyMapping km = bindings[i];
			int ky = listTop + i * rowStep - settingsScroll;
			if (ky + 19 < listTop || ky > listTop + listH) continue;

			int btnW = leftW - 22;
			boolean isEditing = (activeKeybind == km);
			boolean hov = UiTheme.isInside(mouseX, mouseY, contentX, ky, btnW, 19)
				&& mouseY >= listTop && mouseY < listTop + listH;

			int bg = isEditing ? UiTheme.withAlpha(UiTheme.accentSecondary(), 230) : (hov ? 0xFF25324D : 0xFF171E30);
			int border = isEditing ? UiTheme.accent() : (hov ? UiTheme.withAlpha(UiTheme.accent(), 200) : UiTheme.borderSubtle());
			g.fill(contentX, ky, contentX + btnW, ky + 19, bg);
			g.fill(contentX, ky, contentX + btnW, ky + 1, border);
			g.fill(contentX, ky + 18, contentX + btnW, ky + 19, border);
			g.fill(contentX, ky, contentX + 1, ky + 19, border);
			g.fill(contentX + btnW - 1, ky, contentX + btnW, ky + 19, border);

			String keyStr = isEditing ? "..." : (km.isUnbound() ? "Aus" : km.getTranslatedKeyMessage().getString());
			String clippedKey = UiTheme.clip(this.font, keyStr, Math.max(24, btnW / 3));
			int kw = this.font.width(clippedKey);
			int nameMaxW = Math.max(30, btnW - kw - 14);
			String clippedName = UiTheme.clip(this.font, shortKeyNames[i], nameMaxW);

			g.drawString(this.font, clippedName, contentX + 5, ky + 6, UiTheme.textPrimary(), true);
			g.drawString(this.font, clippedKey, contentX + btnW - kw - 5, ky + 6, isEditing ? 0xFFFACC15 : (km.isUnbound() ? UiTheme.textMuted() : UiTheme.accent()), true);

			int clrX = contentX + leftW - 19;
			UiTheme.drawButton(g, this.font, clrX, ky, 19, 19, "✕", UiTheme.isInside(mouseX, mouseY, clrX, ky, 19, 19), false);
		}
		g.disableScissor();

		int ry = contentY + 2;
		g.drawString(this.font, "Akzentfarbe", rightX, ry, UiTheme.textPrimary(), true);
		ry += 13;

		EssentialsConfig.ThemeAccent[] themes = EssentialsConfig.ThemeAccent.values();
		int tw = (rightW - 8) / 3;
		for (int i = 0; i < themes.length; i++) {
			int col = i % 3;
			int row = i / 3;
			int tx = rightX + col * (tw + 4);
			int ty = ry + row * 20;
			boolean sel = (themes[i] == cfg.accent);
			boolean hov = UiTheme.isInside(mouseX, mouseY, tx, ty, tw, 17);
			g.fill(tx, ty, tx + tw, ty + 17, sel ? UiTheme.withAlpha(themes[i].primary, 95) : (hov ? 0xFF232F4A : 0xFF141B2D));
			g.fill(tx, ty, tx + 4, ty + 17, themes[i].primary);
			if (sel) {
				g.fill(tx, ty, tx + tw, ty + 1, themes[i].primary);
				g.fill(tx, ty + 16, tx + tw, ty + 17, themes[i].primary);
			}
			g.drawString(this.font, UiTheme.clip(this.font, themes[i].displayName, tw - 9), tx + 7, ty + 5, 0xFFFFFFFF, true);
		}
		ry += 44;

		float normOp = (cfg.menuOpacity - 0.55f) / 0.45f;
		boolean opHov = UiTheme.isInside(mouseX, mouseY, rightX, ry, rightW, 17);
		UiTheme.drawSlider(g, this.font, rightX, ry, rightW, 17, "Deckkraft", normOp, Math.round(cfg.menuOpacity * 100) + "%", opHov);
		ry += 21;

		int halfR = (rightW - 4) / 2;
		UiTheme.drawButton(g, this.font, rightX, ry, halfR, 17, "HUD-BG: " + (cfg.hudBackground ? "AN" : "AUS"),
			UiTheme.isInside(mouseX, mouseY, rightX, ry, halfR, 17), cfg.hudBackground);
		UiTheme.drawButton(g, this.font, rightX + halfR + 4, ry, halfR, 17, "Schatten: " + (cfg.hudShadow ? "AN" : "AUS"),
			UiTheme.isInside(mouseX, mouseY, rightX + halfR + 4, ry, halfR, 17), cfg.hudShadow);
		ry += 24;

		int availH = (contentY + contentH) - ry;
		if (availH >= 36) {
			g.drawString(this.font, UiTheme.clip(this.font, "Begleit-Mods", rightW), rightX, ry, UiTheme.textPrimary(), true);
			ry += 12;
			int boxH = Math.min(76, (contentY + contentH) - ry - 2);
			UiTheme.drawPanel(g, rightX, ry, rightW, boxH, UiTheme.surfaceBg(), UiTheme.borderSubtle());
			String[][] companions = {
				{"bauloo_styles", "Bauloo Styles"},
				{"invsee_quickcmd", "Invsee QuickCmd"},
				{"keymacro", "Keymacro"},
				{"modmenu", "Mod Menu"},
				{"sodium", "Sodium"}
			};
			g.enableScissor(rightX + 2, ry + 2, rightX + rightW - 2, ry + boxH - 2);
			int my = ry + 4;
			for (String[] pair : companions) {
				if (my + 11 > ry + boxH) break;
				boolean loaded = FabricLoader.getInstance().isModLoaded(pair[0]);
				String status = loaded ? "Aktiv" : "Optional";
				int sw = this.font.width(status);
				g.drawString(this.font, UiTheme.clip(this.font, pair[1], rightW - sw - 18), rightX + 6, my, UiTheme.textPrimary(), false);
				g.drawString(this.font, status, rightX + rightW - sw - 6, my, loaded ? UiTheme.success() : UiTheme.textMuted(), true);
				my += 13;
			}
			g.disableScissor();
		}
	}

	private KeyMapping[] getAllKeyMappings() {
		KeyMapping[] qk = EganittosEssentialsClient.getQuickCmdKeys();
		return new KeyMapping[]{
			EganittosEssentialsClient.getOpenMenuKey(),
			EganittosEssentialsClient.getToggleSprintKey(),
			EganittosEssentialsClient.getZoomKey(),
			EganittosEssentialsClient.getFullbrightKey(),
			qk[0], qk[1], qk[2], qk[3]
		};
	}

	// ==================== INPUT HANDLING ====================

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x();
		double my = event.y();

		if (this.activeKeybind != null) {
			applyKeybind(this.activeKeybind, InputConstants.Type.MOUSE.getOrCreate(event.button()));
			return true;
		}

		if (UiTheme.isInside(mx, my, winX + winW - 26, winY + 10, 18, 18)) {
			onClose();
			return true;
		}

		int tabY = winY + 42;
		for (MainTab tab : MainTab.values()) {
			if (UiTheme.isInside(mx, my, winX + 6, tabY, sidebarW - 12, 22)) {
				this.activeTab = tab;
				this.activeKeybind = null;
				this.confirmOverwriteArmed = false;
				if (tab == MainTab.STUDIO) refreshBackupList();
				updateWidgetVisibility();
				return true;
			}
			tabY += 25;
		}

		if (super.mouseClicked(event, doubleClick)) {
			return true;
		}

		return switch (activeTab) {
			case MODULES -> handleModulesClick(mx, my);
			case STUDIO -> handleStudioClick(mx, my, event.button());
			case HUD -> handleHudClick(mx, my);
			case COMMANDS -> handleCommandsClick(mx, my);
			case SETTINGS -> handleSettingsClick(mx, my);
		};
	}

	private boolean handleModulesClick(double mx, double my) {
		ClientModule.Category[] cats = ClientModule.Category.values();
		int chipGap = 4;
		int totalChipsW = 0;
		for (ClientModule.Category c : cats) totalChipsW += this.font.width(c.label) + 14 + chipGap;
		boolean compactChips = totalChipsW > contentW;
		int uniformW = (contentW - chipGap * (cats.length - 1)) / cats.length;

		int chipX = contentX;
		int chipY = contentY;
		for (ClientModule.Category cat : cats) {
			int cw = compactChips ? uniformW : (this.font.width(cat.label) + 14);
			if (UiTheme.isInside(mx, my, chipX, chipY, cw, 16)) {
				this.activeModuleCat = cat;
				this.moduleScroll = 0;
				return true;
			}
			chipX += cw + chipGap;
		}

		List<ClientModule> modules = ModuleRegistry.filter(activeModuleCat, searchQuery);
		int gridTop = contentY + 22;
		int gridH = contentH - 24;
		if (my < gridTop || my >= gridTop + gridH) return false;

		int cols = (contentW >= 340) ? 2 : 1;
		int gap = 7;
		int cardW = (contentW - gap * (cols - 1)) / cols;
		int cardH = 62;

		for (int i = 0; i < modules.size(); i++) {
			ClientModule m = modules.get(i);
			int cx = contentX + (i % cols) * (cardW + gap);
			int cy = gridTop + (i / cols) * (cardH + gap) - moduleScroll;
			if (!UiTheme.isInside(mx, my, cx, cy, cardW, cardH)) continue;

			if (m.hasExtraOption()) {
				String ex = UiTheme.clip(this.font, m.getExtraLabel(), cardW - 26);
				int exW = this.font.width(ex) + 10;
				if (UiTheme.isInside(mx, my, cx + 9, cy + 45, exW, 13)) {
					m.triggerExtra();
					return true;
				}
			}

			m.toggle();
			return true;
		}
		return false;
	}

	private boolean handleStudioClick(double mx, double my, int button) {
		int leftX = contentX;
		int leftW = getStudioLeftW();
		int centerX = getStudioCenterX();
		int centerW = getStudioCenterW();
		int rightX = getStudioRightX();
		int rightW = getStudioRightW();

		// Subtabs
		int subW = (leftW - 4) / 3;
		int sx = leftX;
		for (StudioSubTab st : StudioSubTab.values()) {
			if (UiTheme.isInside(mx, my, sx, contentY, subW, 16)) {
				this.studioSubTab = st;
				this.studioListScroll = 0;
				this.confirmOverwriteArmed = false;
				if (st == StudioSubTab.IMPORTS) refreshImportList();
				return true;
			}
			sx += subW + 2;
		}

		int listTop = contentY + 20;
		int listH = contentH - 22;

		// LEFT COLUMN clicks
		if (UiTheme.isInside(mx, my, leftX, listTop, leftW, listH)) {
			this.confirmOverwriteArmed = false;
			if (studioSubTab == StudioSubTab.TARGETS) {
				if (UiTheme.isInside(mx, my, leftX + 4, listTop + 4, leftW - 8, 16)) {
					TextureTarget.Category[] vals = TextureTarget.Category.values();
					studioCategory = vals[(studioCategory.ordinal() + 1) % vals.length];
					studioListScroll = 0;
					return true;
				}
				List<TextureTarget> targets = TextureTarget.filter(studioCategory, searchQuery);
				int itemsTop = listTop + 24;
				for (int i = 0; i < targets.size(); i++) {
					int ry = itemsTop + i * 18 - studioListScroll;
					if (UiTheme.isInside(mx, my, leftX + 4, ry, leftW - 8, 16) && my >= itemsTop) {
						loadTargetIntoCanvas(targets.get(i));
						return true;
					}
				}
			} else if (studioSubTab == StudioSubTab.TEMPLATES) {
				int itemsTop = listTop + 4;
				int ry = itemsTop - studioListScroll + 15;
				for (TextureTemplates.StylePreset p : TextureTemplates.presets()) {
					if (!searchQuery.isBlank()
						&& !p.name.toLowerCase().contains(searchQuery.toLowerCase())
						&& !p.description.toLowerCase().contains(searchQuery.toLowerCase())) {
						continue;
					}
					if (UiTheme.isInside(mx, my, leftX + 4, ry, leftW - 8, 24)) {
						// SAFE: Opens visual preview ONLY — NEVER overwrites on click!
						openPresetPreview(p);
						return true;
					}
					ry += 28;
				}
				ry += 19;
				for (TextureTemplates.SingleTemplate st : TextureTemplates.standaloneTemplates()) {
					if (!searchQuery.isBlank()
						&& !st.name.toLowerCase().contains(searchQuery.toLowerCase())
						&& !st.categoryHint.toLowerCase().contains(searchQuery.toLowerCase())) {
						continue;
					}
					if (UiTheme.isInside(mx, my, leftX + 4, ry, leftW - 8, 20)) {
						// SAFE: Opens enlarged visual preview ONLY!
						openTemplatePreview(st);
						return true;
					}
					ry += 22;
				}
			} else {
				int btnY = listTop + 4;
				int half = (leftW - 10) / 2;
				if (UiTheme.isInside(mx, my, leftX + 4, btnY, half, 16)) {
					Util.getPlatform().openPath(EssentialsConfig.getImportsDir());
					showToast("Import-Ordner geöffnet.", UiTheme.accent());
					return true;
				}
				if (UiTheme.isInside(mx, my, leftX + 6 + half, btnY, half, 16)) {
					refreshImportList();
					showToast(cachedImportFiles.size() + " PNG-Dateien gefunden.", UiTheme.accent());
					return true;
				}
				int itemsTop = btnY + 46;
				for (int i = 0; i < cachedImportFiles.size(); i++) {
					int ry = itemsTop + i * 18 - studioListScroll;
					if (UiTheme.isInside(mx, my, leftX + 4, ry, leftW - 8, 16) && my >= itemsTop) {
						Path p = cachedImportFiles.get(i);
						this.studioCenterMode = StudioCenterMode.EDITOR;
						if (canvas.loadFromPngFile(p)) {
							showToast("Importiert (Strg+Z = Undo): " + p.getFileName(), UiTheme.success());
						} else {
							showToast("Konnte PNG nicht lesen!", UiTheme.danger());
						}
						return true;
					}
				}
			}
			return true;
		}

		// CENTER COLUMN clicks
		if (mx >= centerX && mx < centerX + centerW) {
			return switch (studioCenterMode) {
				case EDITOR -> handleStudioCenterEditorClick(mx, my, button, centerX, centerW);
				case PRESET_PREVIEW -> handleStudioPresetPreviewClick(mx, my, centerX, centerW);
				case TEMPLATE_PREVIEW -> handleStudioTemplatePreviewClick(mx, my, centerX, centerW);
				case BACKUPS -> handleStudioBackupsClick(mx, my, centerX, centerW);
			};
		}

		// RIGHT COLUMN clicks
		this.confirmOverwriteArmed = false;
		return handleStudioRightClick(mx, my, rightX, rightW);
	}

	private boolean handleStudioCenterEditorClick(double mx, double my, int button, int centerX, int centerW) {
		int[] rect = getCanvasRect();
		int crx = rect[0], cry = rect[1], cside = rect[2], cell = rect[3];
		if (UiTheme.isInside(mx, my, crx, cry, cside, cside)) {
			int px = Math.min(canvas.getSize() - 1, Math.max(0, (int) ((mx - crx) / cell)));
			int py = Math.min(canvas.getSize() - 1, Math.max(0, (int) ((my - cry) / cell)));

			if (button == 1 || activeTool == TextureCanvas.Tool.EYEDROPPER) {
				int picked = canvas.getPixel(px, py);
				if ((picked >>> 24) > 0) {
					setColorFromArgb(picked);
					showToast("Farbe aufgenommen!", UiTheme.accent());
				}
				return true;
			}

			switch (activeTool) {
				case PEN -> {
					canvas.pushUndoSnapshot();
					canvas.setPixelWithMirror(px, py, currentArgb(), mirrorX);
					paintingCanvas = true;
				}
				case ERASER -> {
					canvas.pushUndoSnapshot();
					canvas.setPixelWithMirror(px, py, 0, mirrorX);
					paintingCanvas = true;
				}
				case FILL -> canvas.floodFill(px, py, currentArgb());
				case LINE -> {
					lineStartX = px;
					lineStartY = py;
				}
				default -> {}
			}
			return true;
		}

		int toolY1 = cry + cside + 7;
		TextureCanvas.Tool[] tools = TextureCanvas.Tool.values();
		int tw1 = (centerW - (tools.length - 1) * 3) / tools.length;
		int tx = centerX;
		for (TextureCanvas.Tool tool : tools) {
			if (UiTheme.isInside(mx, my, tx, toolY1, tw1, 16)) {
				activeTool = tool;
				return true;
			}
			tx += tw1 + 3;
		}

		int toolY2 = toolY1 + 20;
		int tw2 = (centerW - 5 * 3) / 6;
		int ax = centerX;
		for (int i = 0; i < 6; i++) {
			if (UiTheme.isInside(mx, my, ax, toolY2, tw2, 16)) {
				switch (i) {
					case 0 -> mirrorX = !mirrorX;
					case 1 -> canvas.undo();
					case 2 -> canvas.redo();
					case 3 -> canvas.resize(canvas.getSize() == 16 ? 32 : 16);
					case 4 -> {
						canvas.loadFromMinecraftResource(selectedTarget.toIdentifier());
						showToast("Original-Textur geladen (Strg+Z = Undo).", UiTheme.accent());
					}
					case 5 -> canvas.clear();
				}
				return true;
			}
			ax += tw2 + 3;
		}
		return false;
	}

	private boolean handleStudioPresetPreviewClick(double mx, double my, int centerX, int centerW) {
		if (previewingPreset == null) return false;

		if (UiTheme.isInside(mx, my, centerX, contentY, 54, 16)) {
			studioCenterMode = StudioCenterMode.EDITOR;
			confirmOverwriteArmed = false;
			return true;
		}

		// Click on grid tiles to select single texture
		int gridTop = contentY + 31;
		int gridH = Math.max(60, contentH - 31 - 44 - 4);
		if (UiTheme.isInside(mx, my, centerX, gridTop, centerW, gridH)) {
			int pad = 5;
			int tileW = 46;
			int tileH = 48;
			int cols = Math.max(2, (centerW - pad * 2 + 4) / (tileW + 4));
			int actualTileW = (centerW - pad * 2 - (cols - 1) * 4) / cols;
			for (int i = 0; i < previewPresetEntries.size(); i++) {
				int tx = centerX + pad + (i % cols) * (actualTileW + 4);
				int ty = gridTop + pad + (i / cols) * (tileH + 4) - previewScroll;
				if (UiTheme.isInside(mx, my, tx, ty, actualTileW, tileH)) {
					previewSelectedItemIdx = i;
					confirmOverwriteArmed = false;
					return true;
				}
			}
			return true;
		}

		// Load ONLY selected single texture into canvas (completely safe + undoable!)
		int actY1 = contentY + contentH - 42;
		if (UiTheme.isInside(mx, my, centerX, actY1, centerW, 18)) {
			if (previewSelectedItemIdx >= 0 && previewSelectedItemIdx < previewPresetEntries.size()) {
				Map.Entry<TextureTarget, int[]> entry = previewPresetEntries.get(previewSelectedItemIdx);
				this.selectedTarget = entry.getKey();
				canvas.loadPixels(16, entry.getValue());
				studioCenterMode = StudioCenterMode.EDITOR;
				confirmOverwriteArmed = false;
				showToast("'" + entry.getKey().displayName + "' in Editor geladen (noch nicht gespeichert, Strg+Z = Undo).", UiTheme.accent());
			}
			return true;
		}

		// Save as NEW separate pack (100% safe!)
		int actY2 = contentY + contentH - 20;
		int half = (centerW - 4) / 2;
		if (UiTheme.isInside(mx, my, centerX, actY2, half, 18)) {
			try {
				String newPack = TexturePackManager.savePresetAsNewPack(previewingPreset);
				TexturePackManager.activateAndReloadPackByName(newPack);
				confirmOverwriteArmed = false;
				studioCenterMode = StudioCenterMode.EDITOR;
				showToast("Neues Pack '" + newPack + "' erstellt! Dein eigenes Pack blieb unberührt.", UiTheme.success());
			} catch (Exception e) {
				showToast("Fehler beim Erstellen des neuen Packs!", UiTheme.danger());
			}
			return true;
		}

		// Overwrite active pack — REQUIRES 2-STEP CONFIRMATION + AUTO-BACKUP!
		if (UiTheme.isInside(mx, my, centerX + half + 4, actY2, half, 18)) {
			if (!confirmOverwriteArmed) {
				confirmOverwriteArmed = true;
				showToast("Achtung: Nochmal klicken zum Überschreiben (Backup wird automatisch erstellt).", 0xFFFACC15);
			} else {
				try {
					TexturePackManager.applyCompletePresetWithBackup(previewingPreset);
					refreshBackupList();
					loadTargetIntoCanvas(selectedTarget);
					TexturePackManager.activateAndReloadPack();
					confirmOverwriteArmed = false;
					showToast("Style-Pack angewendet! Mit 'Undo(" + cachedBackups.size() + ")' jederzeit rückgängig.", UiTheme.success());
				} catch (Exception e) {
					showToast("Fehler beim Anwenden!", UiTheme.danger());
				}
			}
			return true;
		}

		return false;
	}

	private boolean handleStudioTemplatePreviewClick(double mx, double my, int centerX, int centerW) {
		if (previewingTemplate == null) return false;

		if (UiTheme.isInside(mx, my, centerX, contentY, 54, 16)) {
			studioCenterMode = StudioCenterMode.EDITOR;
			return true;
		}

		int btnY = contentY + contentH - 22;
		int loadW = (centerW - 4) * 2 / 3;
		int cancelW = centerW - loadW - 4;
		if (UiTheme.isInside(mx, my, centerX, btnY, loadW, 20)) {
			canvas.loadPixels(16, previewingTemplate.pixels16);
			studioCenterMode = StudioCenterMode.EDITOR;
			showToast("Vorlage im Editor geladen (Strg+Z = Undo). Erst 'Save' speichert ins Pack.", UiTheme.success());
			return true;
		}
		if (UiTheme.isInside(mx, my, centerX + loadW + 4, btnY, cancelW, 20)) {
			studioCenterMode = StudioCenterMode.EDITOR;
			return true;
		}
		return false;
	}

	private boolean handleStudioBackupsClick(double mx, double my, int centerX, int centerW) {
		if (UiTheme.isInside(mx, my, centerX, contentY, 54, 16)) {
			studioCenterMode = StudioCenterMode.EDITOR;
			return true;
		}
		int listTop = contentY + 32;
		int listH = contentH - 34;
		if (!UiTheme.isInside(mx, my, centerX, listTop, centerW, listH)) return false;

		int rowH = 24;
		int restoreW = 64;
		int rx = centerX + centerW - restoreW - 8;
		for (int i = 0; i < cachedBackups.size(); i++) {
			int ry = listTop + 4 + i * rowH - backupsScroll;
			if (UiTheme.isInside(mx, my, rx, ry + 2, restoreW, 17)) {
				TexturePackManager.BackupEntry entry = cachedBackups.get(i);
				if (TexturePackManager.restoreBackup(entry.folder())) {
					refreshBackupList();
					loadTargetIntoCanvas(selectedTarget);
					showToast("Backup wiederhergestellt & neu geladen!", UiTheme.success());
				} else {
					showToast("Konnte Backup nicht laden!", UiTheme.danger());
				}
				return true;
			}
		}
		return false;
	}

	private boolean handleStudioRightClick(double mx, double my, int rightX, int rightW) {
		// RGB / Alpha sliders
		int ry = contentY + 48;
		for (int i = 0; i < 4; i++) {
			if (UiTheme.isInside(mx, my, rightX, ry, rightW, 11)) {
				draggingColorSlider = i;
				updateColorSlider(i, mx, rightX, rightW);
				return true;
			}
			ry += 13;
		}

		// Swatches
		ry += 3;
		int packSectionTop = contentY + contentH - 92;
		int maxSwatchH = (packSectionTop - ry - 5) / 2;
		int swSize = Math.min(12, Math.min(maxSwatchH, (rightW - 14) / 8));
		if (swSize >= 6) {
			for (int i = 0; i < SWATCHES.length; i++) {
				int swx = rightX + (i % 8) * (swSize + 2);
				int swy = ry + (i / 8) * (swSize + 2);
				if (UiTheme.isInside(mx, my, swx, swy, swSize, swSize)) {
					setColorFromArgb(SWATCHES[i]);
					return true;
				}
			}
		}

		// Row 1: Save | ZIP | Aus
		int row1Y = contentY + contentH - 61;
		int thirdW = (rightW - 6) / 3;
		if (UiTheme.isInside(mx, my, rightX, row1Y, thirdW, 15)) {
			try {
				TexturePackManager.saveCanvasToActivePack(selectedTarget, canvas);
				refreshBackupList();
				showToast("Gespeichert (Backup erstellt): " + selectedTarget.displayName, UiTheme.success());
			} catch (Exception e) {
				showToast("Speichern fehlgeschlagen!", UiTheme.danger());
			}
			return true;
		}
		if (UiTheme.isInside(mx, my, rightX + thirdW + 3, row1Y, thirdW, 15)) {
			try {
				if (canvas.isDirty()) TexturePackManager.saveCanvasToActivePack(selectedTarget, canvas);
				Path zip = TexturePackManager.exportActivePackAsZip();
				refreshBackupList();
				showToast("ZIP exportiert: " + zip.getFileName(), UiTheme.success());
			} catch (Exception e) {
				showToast("ZIP-Export fehlgeschlagen!", UiTheme.danger());
			}
			return true;
		}
		if (UiTheme.isInside(mx, my, rightX + (thirdW + 3) * 2, row1Y, rightW - (thirdW + 3) * 2, 15)) {
			if (TexturePackManager.deactivateActivePack()) {
				showToast("Custom-Pack deaktiviert! Andere Packs sind wieder aktiv.", UiTheme.accent());
			} else {
				showToast("Pack war nicht aktiviert.", UiTheme.textMuted());
			}
			return true;
		}

		// Row 2: Pack-Undo | Backups
		int row2Y = contentY + contentH - 43;
		int halfW = (rightW - 4) / 2;
		if (UiTheme.isInside(mx, my, rightX, row2Y, halfW, 15)) {
			if (TexturePackManager.restoreLatestBackup()) {
				refreshBackupList();
				loadTargetIntoCanvas(selectedTarget);
				showToast("Pack-Undo erfolgreich! Vorheriger Stand wiederhergestellt.", UiTheme.success());
			} else {
				showToast("Kein Pack-Backup zum Rückgängigmachen vorhanden.", 0xFFFACC15);
			}
			return true;
		}
		if (UiTheme.isInside(mx, my, rightX + halfW + 4, row2Y, halfW, 15)) {
			refreshBackupList();
			this.backupsScroll = 0;
			this.studioCenterMode = (this.studioCenterMode == StudioCenterMode.BACKUPS)
				? StudioCenterMode.EDITOR : StudioCenterMode.BACKUPS;
			return true;
		}

		// Row 3: Apply & Live-Reload
		int applyY = contentY + contentH - 23;
		if (UiTheme.isInside(mx, my, rightX, applyY, rightW, 19)) {
			try {
				if (canvas.isDirty()) TexturePackManager.saveCanvasToActivePack(selectedTarget, canvas);
				refreshBackupList();
				boolean ok = TexturePackManager.activateAndReloadPack();
				if (ok) {
					showToast("Pack aktiviert & Texturen neu geladen!", UiTheme.success());
				} else {
					showToast("Pack gespeichert (im MC-Menü aktivierbar).", 0xFFFACC15);
				}
			} catch (Exception e) {
				showToast("Fehler beim Aktivieren des Packs!", UiTheme.danger());
			}
			return true;
		}

		return false;
	}

	private void updateColorSlider(int channel, double mx, int sx, int sw) {
		int val = (int) Math.round(Math.max(0.0, Math.min(1.0, (mx - sx) / (double) sw)) * 255.0);
		switch (channel) {
			case 0 -> colorR = val;
			case 1 -> colorG = val;
			case 2 -> colorB = val;
			case 3 -> colorA = val;
		}
	}

	private boolean handleHudClick(double mx, double my) {
		int btnGap = 8;
		int btn1W = Math.min(206, (contentW - btnGap) / 2 + 16);
		int btn2W = Math.max(90, contentW - btn1W - btnGap);
		int openY = contentY + 32;

		if (UiTheme.isInside(mx, my, contentX, openY, btn1W, 22)) {
			Minecraft.getInstance().setScreen(new HudEditorScreen(this));
			return true;
		}
		if (UiTheme.isInside(mx, my, contentX + btn1W + btnGap, openY, btn2W, 22)) {
			EssentialsConfig.get().resetHudPositions();
			showToast("HUD-Positionen zurückgesetzt.", UiTheme.accent());
			return true;
		}

		List<ClientModule> hudMods = ModuleRegistry.filter(ClientModule.Category.HUD, searchQuery);
		int listTop = contentY + 64;
		int cols = (contentW >= 320) ? 2 : 1;
		int gap = 7;
		int cw = (contentW - gap * (cols - 1)) / cols;
		for (int i = 0; i < hudMods.size(); i++) {
			int cx = contentX + (i % cols) * (cw + gap);
			int cy = listTop + (i / cols) * 33;
			if (UiTheme.isInside(mx, my, cx, cy, cw, 27)) {
				hudMods.get(i).toggle();
				return true;
			}
		}
		return false;
	}

	private boolean handleCommandsClick(double mx, double my) {
		EssentialsConfig cfg = EssentialsConfig.get();
		int listTop = contentY + 28;
		int editY = contentY + contentH - 46;
		int listH = Math.max(40, editY - listTop - 6);
		if (my < listTop || my >= listTop + listH) return false;

		int drawIdx = 0;
		for (int i = 0; i < cfg.quickCommands.size(); i++) {
			EssentialsConfig.QuickCommandEntry entry = cfg.quickCommands.get(i);
			if (!searchQuery.isBlank()
				&& !entry.label.toLowerCase().contains(searchQuery.toLowerCase())
				&& !entry.command.toLowerCase().contains(searchQuery.toLowerCase())) {
				continue;
			}
			int ry = listTop + drawIdx * 31 - cmdScroll;
			drawIdx++;
			if (!UiTheme.isInside(mx, my, contentX, ry, contentW, 27)) continue;

			int testX = contentX + contentW - 90;
			if (UiTheme.isInside(mx, my, testX, ry + 5, 46, 17)) {
				QuickCommandRunner.executeEntry(entry);
				return true;
			}
			if (UiTheme.isInside(mx, my, contentX + contentW - 40, ry + 5, 34, 18)) {
				entry.enabled = !entry.enabled;
				cfg.save();
				return true;
			}
			this.selectedCmdIndex = i;
			loadSelectedCommandToInputs();
			return true;
		}
		return false;
	}

	private boolean handleSettingsClick(double mx, double my) {
		EssentialsConfig cfg = EssentialsConfig.get();
		int leftW = (contentW - 10) / 2;
		int rightX = contentX + leftW + 10;
		int rightW = contentW - leftW - 10;

		KeyMapping[] bindings = getAllKeyMappings();
		int listTop = contentY + 26;
		int listH = contentH - 28;
		if (mx >= contentX && mx < contentX + leftW && my >= listTop && my < listTop + listH) {
			for (int i = 0; i < bindings.length; i++) {
				KeyMapping km = bindings[i];
				int ky = listTop + i * 22 - settingsScroll;
				if (UiTheme.isInside(mx, my, contentX, ky, leftW - 22, 19)) {
					this.activeKeybind = (this.activeKeybind == km) ? null : km;
					return true;
				}
				int clrX = contentX + leftW - 19;
				if (UiTheme.isInside(mx, my, clrX, ky, 19, 19)) {
					applyKeybind(km, InputConstants.UNKNOWN);
					return true;
				}
			}
		}

		int ry = contentY + 15;
		EssentialsConfig.ThemeAccent[] themes = EssentialsConfig.ThemeAccent.values();
		int tw = (rightW - 8) / 3;
		for (int i = 0; i < themes.length; i++) {
			int tx = rightX + (i % 3) * (tw + 4);
			int ty = ry + (i / 3) * 20;
			if (UiTheme.isInside(mx, my, tx, ty, tw, 17)) {
				cfg.accent = themes[i];
				cfg.crosshairColor = themes[i].primary;
				cfg.save();
				showToast("Design: " + themes[i].displayName, themes[i].primary);
				return true;
			}
		}

		int opY = ry + 44;
		if (UiTheme.isInside(mx, my, rightX, opY, rightW, 17)) {
			draggingOpacity = true;
			updateOpacityFromMouse(mx, rightX, rightW);
			return true;
		}

		int halfR = (rightW - 4) / 2;
		if (UiTheme.isInside(mx, my, rightX, opY + 21, halfR, 17)) {
			cfg.hudBackground = !cfg.hudBackground;
			cfg.save();
			return true;
		}
		if (UiTheme.isInside(mx, my, rightX + halfR + 4, opY + 21, halfR, 17)) {
			cfg.hudShadow = !cfg.hudShadow;
			cfg.save();
			return true;
		}

		return false;
	}

	private void updateOpacityFromMouse(double mx, int rx, int rw) {
		float norm = (float) Math.max(0.0, Math.min(1.0, (mx - rx) / (double) rw));
		EssentialsConfig.get().menuOpacity = 0.55f + norm * 0.45f;
		EssentialsConfig.get().save();
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
		double mx = event.x();
		double my = event.y();

		if (activeTab == MainTab.STUDIO) {
			if (draggingColorSlider >= 0) {
				updateColorSlider(draggingColorSlider, mx, getStudioRightX(), getStudioRightW());
				return true;
			}
			if (paintingCanvas && studioCenterMode == StudioCenterMode.EDITOR) {
				int[] rect = getCanvasRect();
				if (UiTheme.isInside(mx, my, rect[0], rect[1], rect[2], rect[2])) {
					int px = Math.min(canvas.getSize() - 1, Math.max(0, (int) ((mx - rect[0]) / rect[3])));
					int py = Math.min(canvas.getSize() - 1, Math.max(0, (int) ((my - rect[1]) / rect[3])));
					int paintColor = (activeTool == TextureCanvas.Tool.ERASER) ? 0 : currentArgb();
					canvas.setPixelWithMirror(px, py, paintColor, mirrorX);
					return true;
				}
			}
		}

		if (activeTab == MainTab.SETTINGS && draggingOpacity) {
			int leftW = (contentW - 10) / 2;
			int rightX = contentX + leftW + 10;
			int rightW = contentW - leftW - 10;
			updateOpacityFromMouse(mx, rightX, rightW);
			return true;
		}

		return super.mouseDragged(event, dragX, dragY);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (activeTab == MainTab.STUDIO && studioCenterMode == StudioCenterMode.EDITOR
			&& activeTool == TextureCanvas.Tool.LINE && lineStartX >= 0) {
			int[] rect = getCanvasRect();
			if (UiTheme.isInside(event.x(), event.y(), rect[0], rect[1], rect[2], rect[2])) {
				int ex = Math.min(canvas.getSize() - 1, Math.max(0, (int) ((event.x() - rect[0]) / rect[3])));
				int ey = Math.min(canvas.getSize() - 1, Math.max(0, (int) ((event.y() - rect[1]) / rect[3])));
				canvas.drawLine(lineStartX, lineStartY, ex, ey, currentArgb(), mirrorX);
			}
			lineStartX = -1;
			lineStartY = -1;
		}
		paintingCanvas = false;
		draggingColorSlider = -1;
		draggingOpacity = false;
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		int delta = (int) (-scrollY * 18);
		if (activeTab == MainTab.MODULES) {
			moduleScroll = Math.max(0, moduleScroll + delta);
			return true;
		}
		if (activeTab == MainTab.STUDIO) {
			if (mouseX < getStudioCenterX()) {
				studioListScroll = Math.max(0, studioListScroll + delta);
				return true;
			}
			if (mouseX >= getStudioCenterX() && mouseX < getStudioRightX()) {
				if (studioCenterMode == StudioCenterMode.PRESET_PREVIEW) {
					previewScroll = Math.max(0, previewScroll + delta);
					return true;
				}
				if (studioCenterMode == StudioCenterMode.BACKUPS) {
					backupsScroll = Math.max(0, backupsScroll + delta);
					return true;
				}
			}
		}
		if (activeTab == MainTab.COMMANDS) {
			cmdScroll = Math.max(0, cmdScroll + delta);
			return true;
		}
		if (activeTab == MainTab.SETTINGS) {
			settingsScroll = Math.max(0, settingsScroll + delta);
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (this.activeKeybind != null) {
			if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
				applyKeybind(this.activeKeybind, InputConstants.UNKNOWN);
			} else {
				applyKeybind(this.activeKeybind, InputConstants.getKey(event));
			}
			return true;
		}

		boolean anyBoxFocused = (searchBox != null && searchBox.isFocused())
			|| (packNameBox != null && packNameBox.isFocused())
			|| (cmdLabelBox != null && cmdLabelBox.isFocused())
			|| (cmdTextBox != null && cmdTextBox.isFocused());

		if (!anyBoxFocused && activeTab == MainTab.STUDIO && studioCenterMode == StudioCenterMode.EDITOR && event.hasControlDown()) {
			if (event.key() == GLFW.GLFW_KEY_Z) {
				canvas.undo();
				return true;
			}
			if (event.key() == GLFW.GLFW_KEY_Y) {
				canvas.redo();
				return true;
			}
		}

		return super.keyPressed(event);
	}

	@Override
	public void onFilesDrop(List<Path> paths) {
		if (paths == null || paths.isEmpty()) return;
		for (Path p : paths) {
			if (p != null && p.getFileName().toString().toLowerCase().endsWith(".png")) {
				try {
					TexturePackManager.copyExternalPngToImports(p);
					refreshImportList();
					this.activeTab = MainTab.STUDIO;
					this.studioCenterMode = StudioCenterMode.EDITOR;
					updateWidgetVisibility();
					if (canvas.loadFromPngFile(p)) {
						showToast("PNG geladen (Strg+Z = Undo): " + p.getFileName(), UiTheme.success());
					}
					return;
				} catch (Exception e) {
					showToast("Fehler beim PNG-Import!", UiTheme.danger());
				}
			}
		}
		showToast("Bitte ziehe eine .png-Datei ins Fenster.", 0xFFFACC15);
	}

	private void applyKeybind(KeyMapping mapping, InputConstants.Key key) {
		mapping.setKey(key);
		KeyMapping.resetMapping();
		Minecraft.getInstance().options.save();
		this.activeKeybind = null;
		showToast("Tastenbelegung gespeichert!", UiTheme.success());
	}

	@Override
	public void onClose() {
		EssentialsConfig.get().save();
		Minecraft.getInstance().setScreen(this.parent);
	}
}
