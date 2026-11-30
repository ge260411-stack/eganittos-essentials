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
import java.util.List;

public class EssentialsMenuScreen extends Screen {
	private enum MainTab {
		MODULES("Module", "✦"),
		STUDIO("Texturen-Studio", "✎"),
		HUD("HUD-Editor", "▦"),
		COMMANDS("Quick-Cmds", "⌘"),
		SETTINGS("Design & Tasten", "⚙");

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

	private static final int[] SWATCHES = {
		0xFF00E5FF, 0xFF38BDF8, 0xFF3B82F6, 0xFFA855F7, 0xFFE879F9, 0xFFF43F5E, 0xFFFF7A18, 0xFFFACC15,
		0xFF22C55E, 0xFF10B981, 0xFFFFFFFF, 0xFFCBD5E1, 0xFF64748B, 0xFF334155, 0xFF0F172A, 0xFF000000
	};

	private final Screen parent;

	// Layout bounds
	private int winX, winY, winW, winH;
	private int sidebarW = 124;
	private int contentX, contentY, contentW, contentH;

	// Navigation & Search
	private MainTab activeTab = MainTab.MODULES;
	private ClientModule.Category activeModuleCat = ClientModule.Category.ALL;
	private String searchQuery = "";
	private EditBox searchBox;
	private int moduleScroll = 0;

	// Toast feedback
	private String toastMessage = "";
	private long toastUntilMs = 0L;
	private int toastColor = 0xFF22C55E;

	// Texture Studio state
	private StudioSubTab studioSubTab = StudioSubTab.TARGETS;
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
	private int draggingColorSlider = -1; // 0=R, 1=G, 2=B, 3=A
	private EditBox packNameBox;
	private List<Path> cachedImportFiles = List.of();

	// Quick Commands state
	private int selectedCmdIndex = 0;
	private EditBox cmdLabelBox;
	private EditBox cmdTextBox;

	// Settings & Keybind state
	private KeyMapping activeKeybind = null;
	private boolean draggingOpacity = false;
	private int settingsScroll = 0;

	public EssentialsMenuScreen(Screen parent) {
		super(Component.literal("Eganitto's Essentials"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		super.init();

		this.winW = Math.min(this.width - 20, 640);
		this.winH = Math.min(this.height - 20, 386);
		this.winX = (this.width - this.winW) / 2;
		this.winY = (this.height - this.winH) / 2;

		this.sidebarW = Math.min(126, Math.max(106, this.winW / 5));
		this.contentX = this.winX + this.sidebarW + 8;
		this.contentY = this.winY + 38;
		this.contentW = this.winW - this.sidebarW - 16;
		this.contentH = this.winH - 46;

		// Global Search Bar
		int searchW = Math.min(260, this.contentW - 40);
		this.searchBox = new EditBox(this.font, this.contentX, this.winY + 11, searchW, 18, Component.literal("Suche"));
		this.searchBox.setHint(Component.literal("§7Suchen (Module, Texturen, Vorlagen, Befehle)..."));
		this.searchBox.setValue(this.searchQuery);
		this.searchBox.setResponder(val -> {
			this.searchQuery = val;
			this.moduleScroll = 0;
			this.studioListScroll = 0;
		});
		addRenderableWidget(this.searchBox);

		// Studio pack name EditBox
		int rightColX = getStudioRightX();
		int rightColW = getStudioRightW();
		this.packNameBox = new EditBox(this.font, rightColX, this.contentY + this.contentH - 76, rightColW, 16, Component.literal("Packname"));
		this.packNameBox.setMaxLength(36);
		this.packNameBox.setValue(EssentialsConfig.get().activeCustomPack);
		this.packNameBox.setResponder(val -> {
			if (!val.isBlank()) {
				EssentialsConfig.get().activeCustomPack = TexturePackManager.sanitizePackName(val);
				EssentialsConfig.get().save();
			}
		});
		addRenderableWidget(this.packNameBox);

		// Quick Command EditBoxes
		int cmdEditY = this.contentY + this.contentH - 64;
		this.cmdLabelBox = new EditBox(this.font, this.contentX + 6, cmdEditY + 14, 130, 18, Component.literal("Name"));
		this.cmdLabelBox.setMaxLength(24);
		this.cmdLabelBox.setResponder(val -> {
			EssentialsConfig cfg = EssentialsConfig.get();
			if (selectedCmdIndex >= 0 && selectedCmdIndex < cfg.quickCommands.size()) {
				cfg.quickCommands.get(selectedCmdIndex).label = val;
				cfg.save();
			}
		});
		addRenderableWidget(this.cmdLabelBox);

		this.cmdTextBox = new EditBox(this.font, this.contentX + 144, cmdEditY + 14, Math.max(120, this.contentW - 220), 18, Component.literal("Befehl"));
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

	private void loadTargetIntoCanvas(TextureTarget target) {
		this.selectedTarget = target;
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
		this.toastUntilMs = System.currentTimeMillis() + 3400L;
	}

	// Studio column coordinates
	private int getStudioLeftW() {
		return Math.min(152, Math.max(120, contentW / 3 - 10));
	}

	private int getStudioRightW() {
		return Math.min(156, Math.max(126, contentW / 3 - 6));
	}

	private int getStudioCenterX() {
		return contentX + getStudioLeftW() + 8;
	}

	private int getStudioCenterW() {
		return contentW - getStudioLeftW() - getStudioRightW() - 16;
	}

	private int getStudioRightX() {
		return contentX + contentW - getStudioRightW();
	}

	private int[] getCanvasRect() {
		int cx = getStudioCenterX();
		int cw = getStudioCenterW();
		int maxSide = Math.min(cw - 8, contentH - 96);
		int gridCount = canvas.getSize();
		int cell = Math.max(4, maxSide / gridCount);
		int side = cell * gridCount;
		int rx = cx + (cw - side) / 2;
		int ry = contentY + 20;
		return new int[]{rx, ry, side, cell};
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		// Dim world backdrop
		g.fill(0, 0, this.width, this.height, 0x88050811);

		// Main window frame
		UiTheme.drawPanel(g, winX, winY, winW, winH, UiTheme.panelBg(), UiTheme.withAlpha(UiTheme.accent(), 160));
		UiTheme.drawAccentTopBar(g, winX + 1, winY + 1, winW - 2);

		// Sidebar background
		g.fill(winX + 1, winY + 3, winX + sidebarW, winY + winH - 1, UiTheme.sidebarBg());
		g.fill(winX + sidebarW, winY + 3, winX + sidebarW + 1, winY + winH - 1, UiTheme.borderSubtle());

		// Sidebar Brand Header
		g.drawString(this.font, "§lEGANITTO'S", winX + 12, winY + 12, UiTheme.accent(), true);
		g.drawString(this.font, "Essentials 1.21.11", winX + 12, winY + 23, UiTheme.textMuted(), false);
		g.fill(winX + 10, winY + 36, winX + sidebarW - 10, winY + 37, UiTheme.borderSubtle());

		// Sidebar Navigation Tabs
		int tabY = winY + 46;
		for (MainTab tab : MainTab.values()) {
			int tx = winX + 8;
			int tw = sidebarW - 16;
			int th = 24;
			boolean active = (tab == activeTab);
			boolean hov = UiTheme.isInside(mouseX, mouseY, tx, tabY, tw, th);
			if (active) {
				g.fill(tx, tabY, tx + tw, tabY + th, UiTheme.withAlpha(UiTheme.accent(), 42));
				g.fill(tx, tabY + 3, tx + 3, tabY + th - 3, UiTheme.accent());
			} else if (hov) {
				g.fill(tx, tabY, tx + tw, tabY + th, 0x33FFFFFF);
			}
			int txtCol = active ? UiTheme.textPrimary() : (hov ? 0xFFE2E8F0 : UiTheme.textMuted());
			g.drawString(this.font, tab.icon + " " + tab.label, tx + 8, tabY + 8, txtCol, active);
			tabY += 28;
		}

		// Sidebar bottom status pill
		String menuKeyTxt = EganittosEssentialsClient.getOpenMenuKey().getTranslatedKeyMessage().getString();
		g.fill(winX + 8, winY + winH - 36, winX + sidebarW - 8, winY + winH - 10, 0x88141A29);
		g.drawString(this.font, "Menü-Taste:", winX + 13, winY + winH - 32, UiTheme.textMuted(), false);
		g.drawString(this.font, menuKeyTxt, winX + 13, winY + winH - 21, UiTheme.accent(), true);

		// Top bar close button
		int closeX = winX + winW - 26;
		int closeY = winY + 11;
		UiTheme.drawButton(g, this.font, closeX, closeY, 18, 18, "✕", UiTheme.isInside(mouseX, mouseY, closeX, closeY, 18, 18), false);

		// Top bar active module count badge
		long enabledCount = ModuleRegistry.all().stream().filter(ClientModule::isEnabled).count();
		String badge = enabledCount + "/" + ModuleRegistry.all().size() + " aktiv";
		int badgeW = this.font.width(badge) + 12;
		int badgeX = closeX - badgeW - 6;
		if (badgeX > this.contentX + 266) {
			g.fill(badgeX, winY + 12, badgeX + badgeW, winY + 28, 0xAA162033);
			g.drawString(this.font, badge, badgeX + 6, winY + 16, UiTheme.accent(), false);
		}

		// Top separator
		g.fill(contentX, winY + 34, winX + winW - 8, winY + 35, UiTheme.borderSubtle());

		// Active tab body
		switch (activeTab) {
			case MODULES -> renderModulesTab(g, mouseX, mouseY);
			case STUDIO -> renderStudioTab(g, mouseX, mouseY);
			case HUD -> renderHudTab(g, mouseX, mouseY);
			case COMMANDS -> renderCommandsTab(g, mouseX, mouseY);
			case SETTINGS -> renderSettingsTab(g, mouseX, mouseY);
		}

		// Render child EditBoxes on top
		super.render(g, mouseX, mouseY, partialTick);

		// Toast notification banner
		if (!toastMessage.isEmpty() && System.currentTimeMillis() < toastUntilMs) {
			int tw = this.font.width(toastMessage) + 18;
			int tx = winX + (winW - tw) / 2;
			int ty = winY + winH - 24;
			UiTheme.drawPanel(g, tx, ty, tw, 18, 0xF0101624, toastColor);
			g.drawString(this.font, toastMessage, tx + 9, ty + 5, toastColor, true);
		}
	}

	// ==================== TAB 1: MODULES ====================

	private void renderModulesTab(GuiGraphics g, int mouseX, int mouseY) {
		// Category filter chips
		int chipX = contentX;
		int chipY = contentY;
		for (ClientModule.Category cat : ClientModule.Category.values()) {
			int cw = this.font.width(cat.label) + 14;
			boolean active = (cat == activeModuleCat);
			boolean hov = UiTheme.isInside(mouseX, mouseY, chipX, chipY, cw, 16);
			UiTheme.drawButton(g, this.font, chipX, chipY, cw, 16, cat.label, hov, active);
			chipX += cw + 5;
		}

		List<ClientModule> modules = ModuleRegistry.filter(activeModuleCat, searchQuery);
		int gridTop = contentY + 22;
		int gridH = contentH - 24;
		int cols = 2;
		int gap = 7;
		int cardW = (contentW - gap) / cols;
		int cardH = 54;

		int rows = (modules.size() + cols - 1) / cols;
		int totalH = rows * (cardH + gap);
		int maxScroll = Math.max(0, totalH - gridH);
		moduleScroll = Math.max(0, Math.min(maxScroll, moduleScroll));

		g.enableScissor(contentX - 2, gridTop, contentX + contentW + 2, gridTop + gridH);

		if (modules.isEmpty()) {
			g.drawCenteredString(this.font, "Keine Module für \"" + searchQuery + "\" gefunden.", contentX + contentW / 2, gridTop + 40, UiTheme.textMuted());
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

			g.drawString(this.font, m.name, cx + 9, cy + 7, UiTheme.textPrimary(), true);
			String catBadge = m.category.label;
			g.drawString(this.font, catBadge, cx + 9, cy + 18, UiTheme.accent(), false);

			// Toggle pill top-right
			UiTheme.drawPillToggle(g, cx + cardW - 38, cy + 6, enabled);

			// Clipped 1-line description
			String desc = clipText(m.description, cardW - 18);
			g.drawString(this.font, desc, cx + 9, cy + 30, UiTheme.textMuted(), false);

			// Inline extra setting chip if present
			if (m.hasExtraOption()) {
				String ex = m.getExtraLabel();
				int exW = this.font.width(ex) + 10;
				int exX = cx + cardW - exW - 8;
				int exY = cy + 39;
				boolean exHov = UiTheme.isInside(mouseX, mouseY, exX, exY, exW, 12);
				g.fill(exX, exY, exX + exW, exY + 12, exHov ? UiTheme.withAlpha(UiTheme.accent(), 140) : 0xAA1E293B);
				g.drawString(this.font, ex, exX + 5, exY + 2, 0xFFFFFFFF, false);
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

		// --- LEFT COLUMN: Subtabs (Ziele / Vorlagen / Import) ---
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
			// Category cycle bar
			String catTxt = "Kat: " + studioCategory.label;
			boolean catHov = UiTheme.isInside(mouseX, mouseY, leftX + 4, listTop + 4, leftW - 8, 15);
			UiTheme.drawButton(g, this.font, leftX + 4, listTop + 4, leftW - 8, 15, catTxt, catHov, false);

			List<TextureTarget> targets = TextureTarget.filter(studioCategory, searchQuery);
			int itemsTop = listTop + 23;
			int itemsH = listH - 27;
			int rowH = 18;
			int maxScroll = Math.max(0, targets.size() * rowH - itemsH);
			studioListScroll = Math.max(0, Math.min(maxScroll, studioListScroll));

			g.enableScissor(leftX + 2, itemsTop, leftX + leftW - 2, itemsTop + itemsH);
			for (int i = 0; i < targets.size(); i++) {
				TextureTarget t = targets.get(i);
				int ry = itemsTop + i * rowH - studioListScroll;
				if (ry + rowH < itemsTop || ry > itemsTop + itemsH) continue;
				boolean sel = t == selectedTarget;
				boolean hov = UiTheme.isInside(mouseX, mouseY, leftX + 4, ry, leftW - 8, rowH - 2)
					&& mouseY >= itemsTop && mouseY < itemsTop + itemsH;
				if (sel) {
					g.fill(leftX + 4, ry, leftX + leftW - 4, ry + rowH - 2, UiTheme.withAlpha(UiTheme.accent(), 70));
					g.fill(leftX + 4, ry, leftX + 6, ry + rowH - 2, UiTheme.accent());
				} else if (hov) {
					g.fill(leftX + 4, ry, leftX + leftW - 4, ry + rowH - 2, 0x33FFFFFF);
				}
				boolean custom = TexturePackManager.hasCustomTexture(t);
				String prefix = custom ? "§a● §r" : "§7○ §r";
				g.drawString(this.font, prefix + clipText(t.displayName, leftW - 24), leftX + 8, ry + 4, sel ? 0xFFFFFFFF : UiTheme.textPrimary(), false);
			}
			g.disableScissor();
		} else if (studioSubTab == StudioSubTab.TEMPLATES) {
			// Style Packs + Single Templates
			List<TextureTemplates.StylePreset> presets = TextureTemplates.presets();
			List<TextureTemplates.SingleTemplate> singles = TextureTemplates.standaloneTemplates();

			int itemsTop = listTop + 4;
			int itemsH = listH - 8;
			int totalH = 14 + presets.size() * 28 + 18 + singles.size() * 20;
			int maxScroll = Math.max(0, totalH - itemsH);
			studioListScroll = Math.max(0, Math.min(maxScroll, studioListScroll));

			g.enableScissor(leftX + 2, itemsTop, leftX + leftW - 2, itemsTop + itemsH);
			int ry = itemsTop - studioListScroll;
			g.drawString(this.font, "§bStyle-Packs (Komplett):", leftX + 6, ry + 2, UiTheme.accent(), false);
			ry += 14;
			for (TextureTemplates.StylePreset p : presets) {
				if (searchQuery != null && !searchQuery.isBlank()
					&& !p.name.toLowerCase().contains(searchQuery.toLowerCase())
					&& !p.description.toLowerCase().contains(searchQuery.toLowerCase())) {
					continue;
				}
				boolean hov = UiTheme.isInside(mouseX, mouseY, leftX + 4, ry, leftW - 8, 24)
					&& mouseY >= itemsTop && mouseY < itemsTop + itemsH;
				g.fill(leftX + 4, ry, leftX + leftW - 4, ry + 24, hov ? 0xFF212B44 : 0xFF151C2E);
				g.fill(leftX + 4, ry, leftX + 8, ry + 24, p.primary);
				g.drawString(this.font, clipText(p.name, leftW - 20), leftX + 12, ry + 3, 0xFFFFFFFF, true);
				g.drawString(this.font, "Klick = Set anwenden", leftX + 12, ry + 14, UiTheme.textMuted(), false);
				ry += 28;
			}
			ry += 4;
			g.drawString(this.font, "§eVorlagen für Canvas:", leftX + 6, ry + 2, 0xFFFACC15, false);
			ry += 14;
			for (TextureTemplates.SingleTemplate st : singles) {
				if (searchQuery != null && !searchQuery.isBlank()
					&& !st.name.toLowerCase().contains(searchQuery.toLowerCase())
					&& !st.categoryHint.toLowerCase().contains(searchQuery.toLowerCase())) {
					continue;
				}
				boolean hov = UiTheme.isInside(mouseX, mouseY, leftX + 4, ry, leftW - 8, 18)
					&& mouseY >= itemsTop && mouseY < itemsTop + itemsH;
				g.fill(leftX + 4, ry, leftX + leftW - 4, ry + 18, hov ? 0xFF212B44 : 0xFF131929);
				g.drawString(this.font, clipText(st.name, leftW - 14), leftX + 8, ry + 5, UiTheme.textPrimary(), false);
				ry += 20;
			}
			g.disableScissor();
		} else {
			// IMPORTS subtab
			int btnY = listTop + 4;
			int half = (leftW - 10) / 2;
			UiTheme.drawButton(g, this.font, leftX + 4, btnY, half, 16, "Ordner", UiTheme.isInside(mouseX, mouseY, leftX + 4, btnY, half, 16), true);
			UiTheme.drawButton(g, this.font, leftX + 6 + half, btnY, half, 16, "Refresh", UiTheme.isInside(mouseX, mouseY, leftX + 6 + half, btnY, half, 16), false);

			g.drawString(this.font, "§bTipp: §7PNG ins Fenster", leftX + 6, btnY + 21, UiTheme.textMuted(), false);
			g.drawString(this.font, "§7ziehen (Drag & Drop)!", leftX + 6, btnY + 31, UiTheme.textMuted(), false);

			int itemsTop = btnY + 44;
			int itemsH = listH - 50;
			int rowH = 18;
			int maxScroll = Math.max(0, cachedImportFiles.size() * rowH - itemsH);
			studioListScroll = Math.max(0, Math.min(maxScroll, studioListScroll));

			g.enableScissor(leftX + 2, itemsTop, leftX + leftW - 2, itemsTop + itemsH);
			if (cachedImportFiles.isEmpty()) {
				g.drawString(this.font, "Keine PNGs im Ordner", leftX + 6, itemsTop + 8, UiTheme.textMuted(), false);
				g.drawString(this.font, "imports/ gefunden.", leftX + 6, itemsTop + 20, UiTheme.textMuted(), false);
			} else {
				for (int i = 0; i < cachedImportFiles.size(); i++) {
					Path p = cachedImportFiles.get(i);
					String fname = p.getFileName().toString();
					int ry = itemsTop + i * rowH - studioListScroll;
					if (ry + rowH < itemsTop || ry > itemsTop + itemsH) continue;
					boolean hov = UiTheme.isInside(mouseX, mouseY, leftX + 4, ry, leftW - 8, rowH - 2)
						&& mouseY >= itemsTop && mouseY < itemsTop + itemsH;
					g.fill(leftX + 4, ry, leftX + leftW - 4, ry + rowH - 2, hov ? 0xFF212B44 : 0xFF131929);
					g.drawString(this.font, clipText(fname, leftW - 14), leftX + 7, ry + 4, UiTheme.textPrimary(), false);
				}
			}
			g.disableScissor();
		}

		// --- CENTER COLUMN: Pixel Canvas & Toolbar ---
		String header = selectedTarget.displayName + (canvas.isDirty() ? " §e*" : "");
		g.drawString(this.font, clipText(header, centerW - 36), centerX, contentY + 4, UiTheme.textPrimary(), true);
		String resTag = canvas.getSize() + "x" + canvas.getSize();
		g.drawString(this.font, resTag, centerX + centerW - this.font.width(resTag), contentY + 4, UiTheme.accent(), false);

		int[] rect = getCanvasRect();
		int crx = rect[0], cry = rect[1], cside = rect[2], cell = rect[3];
		int gridSize = canvas.getSize();

		// Canvas border
		UiTheme.drawPanel(g, crx - 2, cry - 2, cside + 4, cside + 4, 0xFF0A0D16, UiTheme.accent());

		hoverPixelX = -1;
		hoverPixelY = -1;
		for (int py = 0; py < gridSize; py++) {
			for (int px = 0; px < gridSize; px++) {
				int x0 = crx + px * cell;
				int y0 = cry + py * cell;
				// Transparency checkerboard
				int checker = ((px + py) & 1) == 0 ? 0xFF1F2636 : 0xFF171C28;
				g.fill(x0, y0, x0 + cell, y0 + cell, checker);

				int argb = canvas.getPixel(px, py);
				if ((argb >>> 24) > 0) {
					g.fill(x0, y0, x0 + cell, y0 + cell, argb);
				}

				if (EssentialsConfig.get().studioShowGrid && cell >= 6) {
					g.fill(x0, y0, x0 + cell, y0 + 1, 0x22FFFFFF);
					g.fill(x0, y0, x0 + 1, y0 + cell, 0x22FFFFFF);
				}

				if (mouseX >= x0 && mouseX < x0 + cell && mouseY >= y0 && mouseY < y0 + cell) {
					hoverPixelX = px;
					hoverPixelY = py;
				}
			}
		}

		// Mirror symmetry axis guide
		if (mirrorX) {
			int midX = crx + cside / 2;
			g.fill(midX, cry, midX + 1, cry + cside, 0xAA00E5FF);
		}

		// Hover highlight
		if (hoverPixelX >= 0 && hoverPixelY >= 0) {
			int hx = crx + hoverPixelX * cell;
			int hy = cry + hoverPixelY * cell;
			g.fill(hx, hy, hx + cell, hy + 1, 0xFFFFFFFF);
			g.fill(hx, hy + cell - 1, hx + cell, hy + cell, 0xFFFFFFFF);
			g.fill(hx, hy, hx + 1, hy + cell, 0xFFFFFFFF);
			g.fill(hx + cell - 1, hy, hx + cell, hy + cell, 0xFFFFFFFF);
		}

		// Studio Tools row 1 (Drawing tools)
		int toolY1 = cry + cside + 8;
		TextureCanvas.Tool[] tools = TextureCanvas.Tool.values();
		int tw1 = (centerW - (tools.length - 1) * 3) / tools.length;
		int tx = centerX;
		for (TextureCanvas.Tool tool : tools) {
			boolean act = (tool == activeTool);
			boolean hov = UiTheme.isInside(mouseX, mouseY, tx, toolY1, tw1, 16);
			UiTheme.drawButton(g, this.font, tx, toolY1, tw1, 16, tool.label, hov, act);
			tx += tw1 + 3;
		}

		// Studio Tools row 2 (Mirror, Grid, Undo, Redo, 16/32, Vanilla, Clear)
		int toolY2 = toolY1 + 20;
		String[] actions = {
			mirrorX ? "Spiegel:AN" : "Spiegel",
			"Undo",
			"Redo",
			canvas.getSize() == 16 ? "->32x" : "->16x",
			"Vanilla",
			"Leeren"
		};
		int tw2 = (centerW - (actions.length - 1) * 3) / actions.length;
		int ax = centerX;
		for (int i = 0; i < actions.length; i++) {
			boolean primary = (i == 0 && mirrorX);
			boolean hov = UiTheme.isInside(mouseX, mouseY, ax, toolY2, tw2, 16);
			UiTheme.drawButton(g, this.font, ax, toolY2, tw2, 16, actions[i], hov, primary);
			ax += tw2 + 3;
		}

		// --- RIGHT COLUMN: Color Picker, Live Preview & Pack Manager ---
		int ry = contentY;
		int color = currentArgb();

		// Color header + current swatch + live miniature preview
		g.drawString(this.font, "Farbe", rightX, ry + 2, UiTheme.textPrimary(), true);
		String hex = String.format("#%02X%02X%02X", colorR, colorG, colorB);
		g.drawString(this.font, hex, rightX + rightW - this.font.width(hex), ry + 2, UiTheme.accent(), false);
		ry += 14;

		// Current color swatch + 3x live preview
		g.fill(rightX, ry, rightX + 34, ry + 34, 0xFF1E293B);
		g.fill(rightX + 2, ry + 2, rightX + 32, ry + 32, color);

		// Live 32x32 preview box next to swatch
		int prevX = rightX + 42;
		int prevSize = 32;
		g.fill(prevX - 1, ry, prevX + prevSize + 1, ry + prevSize + 2, 0xFF0A0D16);
		int pScale = prevSize / gridSize;
		for (int py = 0; py < gridSize; py++) {
			for (int px = 0; px < gridSize; px++) {
				int pCol = canvas.getPixel(px, py);
				if ((pCol >>> 24) > 0) {
					g.fill(prevX + px * pScale, ry + 1 + py * pScale, prevX + (px + 1) * pScale, ry + 1 + (py + 1) * pScale, pCol);
				}
			}
		}
		g.drawString(this.font, "Vorschau", prevX + prevSize + 6, ry + 6, UiTheme.textMuted(), false);
		g.drawString(this.font, gridSize + "px", prevX + prevSize + 6, ry + 18, UiTheme.accent(), false);
		ry += 40;

		// RGB + Alpha sliders
		String[] chNames = {"R", "G", "B", "A"};
		int[] chVals = {colorR, colorG, colorB, colorA};
		for (int i = 0; i < 4; i++) {
			boolean hov = UiTheme.isInside(mouseX, mouseY, rightX, ry, rightW, 13);
			UiTheme.drawSlider(g, this.font, rightX, ry, rightW, 13, chNames[i], chVals[i] / 255.0f, String.valueOf(chVals[i]), hov);
			ry += 15;
		}

		ry += 3;
		// 16 color swatches (2 rows x 8)
		int swSize = (rightW - 7 * 2) / 8;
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

		// Pack Manager bottom section (packNameBox sits at contentY + contentH - 76)
		int pmY = contentY + contentH - 88;
		g.drawString(this.font, "Pack-Name:", rightX, pmY, UiTheme.textMuted(), false);

		int saveY = contentY + contentH - 56;
		int halfW = (rightW - 4) / 2;
		UiTheme.drawButton(g, this.font, rightX, saveY, halfW, 16, "Speichern", UiTheme.isInside(mouseX, mouseY, rightX, saveY, halfW, 16), false);
		UiTheme.drawButton(g, this.font, rightX + halfW + 4, saveY, halfW, 16, "ZIP Export", UiTheme.isInside(mouseX, mouseY, rightX + halfW + 4, saveY, halfW, 16), false);

		int applyY = contentY + contentH - 36;
		UiTheme.drawButton(g, this.font, rightX, applyY, rightW, 20, "Anwenden & Live-Reload", UiTheme.isInside(mouseX, mouseY, rightX, applyY, rightW, 20), true);
	}

	// ==================== TAB 3: HUD EDITOR ====================

	private void renderHudTab(GuiGraphics g, int mouseX, int mouseY) {
		g.drawString(this.font, "HUD-Layout & Elemente", contentX, contentY + 2, UiTheme.textPrimary(), true);
		g.drawString(this.font, "Verschiebe alle HUD-Anzeigen frei per Drag & Drop über das Spielfeld.", contentX, contentY + 15, UiTheme.textMuted(), false);

		int openX = contentX;
		int openY = contentY + 34;
		UiTheme.drawButton(g, this.font, openX, openY, 210, 24, "Interaktiven HUD-Editor öffnen", UiTheme.isInside(mouseX, mouseY, openX, openY, 210, 24), true);

		int resetX = openX + 218;
		UiTheme.drawButton(g, this.font, resetX, openY, 150, 24, "Positionen zurücksetzen", UiTheme.isInside(mouseX, mouseY, resetX, openY, 150, 24), false);

		// Quick toggle list for HUD widgets
		List<ClientModule> hudMods = ModuleRegistry.filter(ClientModule.Category.HUD, searchQuery);
		int y = contentY + 72;
		int cols = 2;
		int gap = 8;
		int cw = (contentW - gap) / cols;
		for (int i = 0; i < hudMods.size(); i++) {
			ClientModule m = hudMods.get(i);
			int cx = contentX + (i % cols) * (cw + gap);
			int cy = y + (i / cols) * 34;
			boolean hov = UiTheme.isInside(mouseX, mouseY, cx, cy, cw, 28);
			UiTheme.drawCard(g, cx, cy, cw, 28, hov, m.isEnabled());
			g.drawString(this.font, m.name, cx + 10, cy + 10, UiTheme.textPrimary(), true);
			UiTheme.drawPillToggle(g, cx + cw - 38, cy + 7, m.isEnabled());
		}
	}

	// ==================== TAB 4: QUICK COMMANDS ====================

	private void renderCommandsTab(GuiGraphics g, int mouseX, int mouseY) {
		EssentialsConfig cfg = EssentialsConfig.get();
		g.drawString(this.font, "Quick-Commands (inspiriert von Invsee QuickCmd)", contentX, contentY + 2, UiTheme.textPrimary(), true);
		g.drawString(this.font, "Nutze {player} als Platzhalter für den Spieler im Fadenkreuz.", contentX, contentY + 14, UiTheme.textMuted(), false);

		int listY = contentY + 30;
		for (int i = 0; i < cfg.quickCommands.size(); i++) {
			EssentialsConfig.QuickCommandEntry entry = cfg.quickCommands.get(i);
			if (!searchQuery.isBlank()
				&& !entry.label.toLowerCase().contains(searchQuery.toLowerCase())
				&& !entry.command.toLowerCase().contains(searchQuery.toLowerCase())) {
				continue;
			}
			int ry = listY + i * 32;
			if (ry + 28 > contentY + contentH - 72) break;
			boolean sel = (i == selectedCmdIndex);
			boolean hov = UiTheme.isInside(mouseX, mouseY, contentX, ry, contentW, 28);
			UiTheme.drawCard(g, contentX, ry, contentW, 28, hov || sel, entry.enabled);

			String slotBadge = (i < 4) ? ("Taste " + (i + 1)) : "Menü";
			g.drawString(this.font, "§b[" + slotBadge + "] §f" + entry.label, contentX + 10, ry + 5, UiTheme.textPrimary(), true);
			g.drawString(this.font, clipText(entry.command, contentW - 150), contentX + 10, ry + 16, UiTheme.textMuted(), false);

			int testX = contentX + contentW - 94;
			UiTheme.drawButton(g, this.font, testX, ry + 6, 48, 16, "Starten", UiTheme.isInside(mouseX, mouseY, testX, ry + 6, 48, 16), sel);
			UiTheme.drawPillToggle(g, contentX + contentW - 38, ry + 7, entry.enabled);
		}

		// Bottom editor bar for selected command
		int editY = contentY + contentH - 64;
		UiTheme.drawPanel(g, contentX, editY, contentW, 42, UiTheme.surfaceBg(), UiTheme.accent());
		g.drawString(this.font, "Name (Slot " + (selectedCmdIndex + 1) + "):", contentX + 6, editY + 3, UiTheme.textMuted(), false);
		g.drawString(this.font, "Befehl (z. B. /invsee {player}):", contentX + 144, editY + 3, UiTheme.textMuted(), false);
	}

	// ==================== TAB 5: DESIGN & TASTEN ====================

	private void renderSettingsTab(GuiGraphics g, int mouseX, int mouseY) {
		EssentialsConfig cfg = EssentialsConfig.get();
		int leftW = (contentW - 12) / 2;
		int rightX = contentX + leftW + 12;
		int rightW = contentW - leftW - 12;

		// Left: Keybinds
		g.drawString(this.font, "Tastenbelegungen (Klick + Taste)", contentX, contentY + 2, UiTheme.textPrimary(), true);
		g.drawString(this.font, activeKeybind != null ? "§eDrücke beliebige Taste oder Maustaste (ESC = Löschen)" : "§7Menü-Taste & Shortcuts direkt hier änderbar", contentX, contentY + 14, UiTheme.textMuted(), false);

		KeyMapping[] bindings = getAllKeyMappings();
		int ky = contentY + 28;
		for (KeyMapping km : bindings) {
			if (ky + 20 > contentY + contentH) break;
			String actionName = Component.translatable(km.getName()).getString();
			String keyStr = (activeKeybind == km)
				? "§e> Taste drücken <"
				: (km.isUnbound() ? "§7Nicht belegt" : "§b" + km.getTranslatedKeyMessage().getString());
			boolean hov = UiTheme.isInside(mouseX, mouseY, contentX, ky, leftW - 24, 19);
			UiTheme.drawButton(g, this.font, contentX, ky, leftW - 24, 19, actionName + ": " + keyStr, hov, activeKeybind == km);

			int clrX = contentX + leftW - 21;
			UiTheme.drawButton(g, this.font, clrX, ky, 21, 19, "✕", UiTheme.isInside(mouseX, mouseY, clrX, ky, 21, 19), false);
			ky += 23;
		}

		// Right: Theme Accent, Opacity, HUD Styling, Companion Mods
		int ry = contentY + 2;
		g.drawString(this.font, "Akzentfarbe", rightX, ry, UiTheme.textPrimary(), true);
		ry += 14;

		EssentialsConfig.ThemeAccent[] themes = EssentialsConfig.ThemeAccent.values();
		int tw = (rightW - 10) / 3;
		for (int i = 0; i < themes.length; i++) {
			int col = i % 3;
			int row = i / 3;
			int tx = rightX + col * (tw + 5);
			int ty = ry + row * 22;
			boolean sel = (themes[i] == cfg.accent);
			boolean hov = UiTheme.isInside(mouseX, mouseY, tx, ty, tw, 18);
			g.fill(tx, ty, tx + tw, ty + 18, sel ? UiTheme.withAlpha(themes[i].primary, 90) : (hov ? 0xFF222D45 : 0xFF141B2D));
			g.fill(tx, ty, tx + 4, ty + 18, themes[i].primary);
			if (sel) {
				g.fill(tx, ty, tx + tw, ty + 1, themes[i].primary);
				g.fill(tx, ty + 17, tx + tw, ty + 18, themes[i].primary);
			}
			g.drawString(this.font, clipText(themes[i].displayName, tw - 10), tx + 8, ty + 5, 0xFFFFFFFF, false);
		}
		ry += 50;

		// Opacity slider
		float normOp = (cfg.menuOpacity - 0.55f) / 0.45f;
		boolean opHov = UiTheme.isInside(mouseX, mouseY, rightX, ry, rightW, 18);
		UiTheme.drawSlider(g, this.font, rightX, ry, rightW, 18, "Menü-Deckkraft", normOp, Math.round(cfg.menuOpacity * 100) + "%", opHov);
		ry += 24;

		// HUD background & shadow toggles
		UiTheme.drawButton(g, this.font, rightX, ry, rightW, 18, "HUD-Hintergrund: " + (cfg.hudBackground ? "§aAN" : "§cAUS"),
			UiTheme.isInside(mouseX, mouseY, rightX, ry, rightW, 18), false);
		ry += 22;
		UiTheme.drawButton(g, this.font, rightX, ry, rightW, 18, "HUD-Textschatten: " + (cfg.hudShadow ? "§aAN" : "§cAUS"),
			UiTheme.isInside(mouseX, mouseY, rightX, ry, rightW, 18), false);
		ry += 28;

		// Companion Mods Detection Panel
		g.drawString(this.font, "Erkannte Begleit-Mods", rightX, ry, UiTheme.textPrimary(), true);
		ry += 13;
		String[][] companions = {
			{"bauloo_styles", "Bauloo Styles"},
			{"invsee_quickcmd", "Invsee QuickCmd"},
			{"keymacro", "Keymacro"},
			{"modmenu", "Mod Menu"},
			{"sodium", "Sodium"}
		};
		UiTheme.drawPanel(g, rightX, ry, rightW, companions.length * 14 + 8, UiTheme.surfaceBg(), UiTheme.borderSubtle());
		int my = ry + 5;
		for (String[] pair : companions) {
			boolean loaded = FabricLoader.getInstance().isModLoaded(pair[0]);
			g.drawString(this.font, pair[1], rightX + 8, my, UiTheme.textPrimary(), false);
			String status = loaded ? "§aAktiv" : "§7Optional";
			g.drawString(this.font, status, rightX + rightW - this.font.width(status) - 8, my, 0xFFFFFFFF, false);
			my += 14;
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

		// Active keybind capture (mouse button)
		if (this.activeKeybind != null) {
			applyKeybind(this.activeKeybind, InputConstants.Type.MOUSE.getOrCreate(event.button()));
			return true;
		}

		// Close button
		if (UiTheme.isInside(mx, my, winX + winW - 26, winY + 11, 18, 18)) {
			onClose();
			return true;
		}

		// Sidebar tabs
		int tabY = winY + 46;
		for (MainTab tab : MainTab.values()) {
			if (UiTheme.isInside(mx, my, winX + 8, tabY, sidebarW - 16, 24)) {
				this.activeTab = tab;
				this.activeKeybind = null;
				updateWidgetVisibility();
				return true;
			}
			tabY += 28;
		}

		// Let EditBoxes handle clicks inside themselves first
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
		// Category chips
		int chipX = contentX;
		int chipY = contentY;
		for (ClientModule.Category cat : ClientModule.Category.values()) {
			int cw = this.font.width(cat.label) + 14;
			if (UiTheme.isInside(mx, my, chipX, chipY, cw, 16)) {
				this.activeModuleCat = cat;
				this.moduleScroll = 0;
				return true;
			}
			chipX += cw + 5;
		}

		List<ClientModule> modules = ModuleRegistry.filter(activeModuleCat, searchQuery);
		int gridTop = contentY + 22;
		int gridH = contentH - 24;
		if (my < gridTop || my >= gridTop + gridH) return false;

		int cols = 2;
		int gap = 7;
		int cardW = (contentW - gap) / cols;
		int cardH = 54;

		for (int i = 0; i < modules.size(); i++) {
			ClientModule m = modules.get(i);
			int cx = contentX + (i % cols) * (cardW + gap);
			int cy = gridTop + (i / cols) * (cardH + gap) - moduleScroll;
			if (!UiTheme.isInside(mx, my, cx, cy, cardW, cardH)) continue;

			if (m.hasExtraOption()) {
				int exW = this.font.width(m.getExtraLabel()) + 10;
				int exX = cx + cardW - exW - 8;
				int exY = cy + 39;
				if (UiTheme.isInside(mx, my, exX, exY, exW, 12)) {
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
				if (st == StudioSubTab.IMPORTS) refreshImportList();
				return true;
			}
			sx += subW + 2;
		}

		int listTop = contentY + 20;
		int listH = contentH - 22;

		// Left column click
		if (UiTheme.isInside(mx, my, leftX, listTop, leftW, listH)) {
			if (studioSubTab == StudioSubTab.TARGETS) {
				if (UiTheme.isInside(mx, my, leftX + 4, listTop + 4, leftW - 8, 15)) {
					TextureTarget.Category[] vals = TextureTarget.Category.values();
					studioCategory = vals[(studioCategory.ordinal() + 1) % vals.length];
					studioListScroll = 0;
					return true;
				}
				List<TextureTarget> targets = TextureTarget.filter(studioCategory, searchQuery);
				int itemsTop = listTop + 23;
				int rowH = 18;
				for (int i = 0; i < targets.size(); i++) {
					int ry = itemsTop + i * rowH - studioListScroll;
					if (UiTheme.isInside(mx, my, leftX + 4, ry, leftW - 8, rowH - 2)) {
						loadTargetIntoCanvas(targets.get(i));
						return true;
					}
				}
			} else if (studioSubTab == StudioSubTab.TEMPLATES) {
				int itemsTop = listTop + 4;
				int ry = itemsTop - studioListScroll + 14;
				for (TextureTemplates.StylePreset p : TextureTemplates.presets()) {
					if (!searchQuery.isBlank()
						&& !p.name.toLowerCase().contains(searchQuery.toLowerCase())
						&& !p.description.toLowerCase().contains(searchQuery.toLowerCase())) {
						continue;
					}
					if (UiTheme.isInside(mx, my, leftX + 4, ry, leftW - 8, 24)) {
						try {
							TexturePackManager.applyCompletePreset(p);
							loadTargetIntoCanvas(selectedTarget);
							showToast("Style-Pack '" + p.name + "' ins Pack geschrieben! Jetzt 'Anwenden & Reload'.", UiTheme.success());
						} catch (Exception e) {
							showToast("Fehler beim Anwenden des Style-Packs!", UiTheme.danger());
						}
						return true;
					}
					ry += 28;
				}
				ry += 18;
				for (TextureTemplates.SingleTemplate st : TextureTemplates.standaloneTemplates()) {
					if (!searchQuery.isBlank()
						&& !st.name.toLowerCase().contains(searchQuery.toLowerCase())
						&& !st.categoryHint.toLowerCase().contains(searchQuery.toLowerCase())) {
						continue;
					}
					if (UiTheme.isInside(mx, my, leftX + 4, ry, leftW - 8, 18)) {
						canvas.loadPixels(16, st.pixels16);
						showToast("Vorlage '" + st.name + "' in den Editor geladen!", UiTheme.accent());
						return true;
					}
					ry += 20;
				}
			} else {
				int btnY = listTop + 4;
				int half = (leftW - 10) / 2;
				if (UiTheme.isInside(mx, my, leftX + 4, btnY, half, 16)) {
					Util.getPlatform().openPath(EssentialsConfig.getImportsDir());
					showToast("Import-Ordner geöffnet – lege PNGs dort hinein.", UiTheme.accent());
					return true;
				}
				if (UiTheme.isInside(mx, my, leftX + 6 + half, btnY, half, 16)) {
					refreshImportList();
					showToast(cachedImportFiles.size() + " PNG-Dateien gefunden.", UiTheme.accent());
					return true;
				}
				int itemsTop = btnY + 44;
				for (int i = 0; i < cachedImportFiles.size(); i++) {
					int ry = itemsTop + i * 18 - studioListScroll;
					if (UiTheme.isInside(mx, my, leftX + 4, ry, leftW - 8, 16)) {
						Path p = cachedImportFiles.get(i);
						if (canvas.loadFromPngFile(p)) {
							showToast("Importiert: " + p.getFileName(), UiTheme.success());
						} else {
							showToast("Konnte PNG nicht lesen!", UiTheme.danger());
						}
						return true;
					}
				}
			}
			return true;
		}

		// Center: Pixel Canvas click
		int[] rect = getCanvasRect();
		int crx = rect[0], cry = rect[1], cside = rect[2], cell = rect[3];
		if (UiTheme.isInside(mx, my, crx, cry, cside, cside)) {
			int px = Math.min(canvas.getSize() - 1, Math.max(0, (int) ((mx - crx) / cell)));
			int py = Math.min(canvas.getSize() - 1, Math.max(0, (int) ((my - cry) / cell)));

			// Right-click acts as quick eyedropper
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

		// Center: Tools Row 1
		int toolY1 = cry + cside + 8;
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

		// Center: Tools Row 2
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
						showToast("Vanilla-Textur geladen.", UiTheme.accent());
					}
					case 5 -> canvas.clear();
				}
				return true;
			}
			ax += tw2 + 3;
		}

		// Right: RGB / Alpha sliders
		int ry = contentY + 54;
		for (int i = 0; i < 4; i++) {
			if (UiTheme.isInside(mx, my, rightX, ry, rightW, 13)) {
				draggingColorSlider = i;
				updateColorSlider(i, mx, rightX, rightW);
				return true;
			}
			ry += 15;
		}

		// Right: Swatches
		ry += 3;
		int swSize = (rightW - 7 * 2) / 8;
		for (int i = 0; i < SWATCHES.length; i++) {
			int swx = rightX + (i % 8) * (swSize + 2);
			int swy = ry + (i / 8) * (swSize + 2);
			if (UiTheme.isInside(mx, my, swx, swy, swSize, swSize)) {
				setColorFromArgb(SWATCHES[i]);
				return true;
			}
		}

		// Right: Pack actions
		int saveY = contentY + contentH - 56;
		int halfW = (rightW - 4) / 2;
		if (UiTheme.isInside(mx, my, rightX, saveY, halfW, 16)) {
			try {
				TexturePackManager.saveCanvasToActivePack(selectedTarget, canvas);
				showToast("Gespeichert: " + selectedTarget.displayName, UiTheme.success());
			} catch (Exception e) {
				showToast("Speichern fehlgeschlagen!", UiTheme.danger());
			}
			return true;
		}
		if (UiTheme.isInside(mx, my, rightX + halfW + 4, saveY, halfW, 16)) {
			try {
				if (canvas.isDirty()) TexturePackManager.saveCanvasToActivePack(selectedTarget, canvas);
				Path zip = TexturePackManager.exportActivePackAsZip();
				showToast("ZIP exportiert: " + zip.getFileName(), UiTheme.success());
			} catch (Exception e) {
				showToast("ZIP-Export fehlgeschlagen!", UiTheme.danger());
			}
			return true;
		}

		int applyY = contentY + contentH - 36;
		if (UiTheme.isInside(mx, my, rightX, applyY, rightW, 20)) {
			try {
				if (canvas.isDirty()) TexturePackManager.saveCanvasToActivePack(selectedTarget, canvas);
				boolean ok = TexturePackManager.activateAndReloadPack();
				if (ok) {
					showToast("Pack aktiviert & Minecraft-Texturen neu geladen!", UiTheme.success());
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
		int openX = contentX;
		int openY = contentY + 34;
		if (UiTheme.isInside(mx, my, openX, openY, 210, 24)) {
			Minecraft.getInstance().setScreen(new HudEditorScreen(this));
			return true;
		}
		if (UiTheme.isInside(mx, my, openX + 218, openY, 150, 24)) {
			EssentialsConfig.get().resetHudPositions();
			showToast("HUD-Positionen zurückgesetzt.", UiTheme.accent());
			return true;
		}

		List<ClientModule> hudMods = ModuleRegistry.filter(ClientModule.Category.HUD, searchQuery);
		int y = contentY + 72;
		int cols = 2;
		int gap = 8;
		int cw = (contentW - gap) / cols;
		for (int i = 0; i < hudMods.size(); i++) {
			int cx = contentX + (i % cols) * (cw + gap);
			int cy = y + (i / cols) * 34;
			if (UiTheme.isInside(mx, my, cx, cy, cw, 28)) {
				hudMods.get(i).toggle();
				return true;
			}
		}
		return false;
	}

	private boolean handleCommandsClick(double mx, double my) {
		EssentialsConfig cfg = EssentialsConfig.get();
		int listY = contentY + 30;
		for (int i = 0; i < cfg.quickCommands.size(); i++) {
			EssentialsConfig.QuickCommandEntry entry = cfg.quickCommands.get(i);
			int ry = listY + i * 32;
			if (ry + 28 > contentY + contentH - 72) break;
			if (!UiTheme.isInside(mx, my, contentX, ry, contentW, 28)) continue;

			int testX = contentX + contentW - 94;
			if (UiTheme.isInside(mx, my, testX, ry + 6, 48, 16)) {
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
		int leftW = (contentW - 12) / 2;
		int rightX = contentX + leftW + 12;
		int rightW = contentW - leftW - 12;

		// Keybind buttons
		KeyMapping[] bindings = getAllKeyMappings();
		int ky = contentY + 28;
		for (KeyMapping km : bindings) {
			if (ky + 20 > contentY + contentH) break;
			if (UiTheme.isInside(mx, my, contentX, ky, leftW - 24, 19)) {
				this.activeKeybind = (this.activeKeybind == km) ? null : km;
				return true;
			}
			int clrX = contentX + leftW - 21;
			if (UiTheme.isInside(mx, my, clrX, ky, 21, 19)) {
				applyKeybind(km, InputConstants.UNKNOWN);
				return true;
			}
			ky += 23;
		}

		// Theme accent swatches
		int ry = contentY + 16;
		EssentialsConfig.ThemeAccent[] themes = EssentialsConfig.ThemeAccent.values();
		int tw = (rightW - 10) / 3;
		for (int i = 0; i < themes.length; i++) {
			int tx = rightX + (i % 3) * (tw + 5);
			int ty = ry + (i / 3) * 22;
			if (UiTheme.isInside(mx, my, tx, ty, tw, 18)) {
				cfg.accent = themes[i];
				cfg.crosshairColor = themes[i].primary;
				cfg.save();
				showToast("Design geändert: " + themes[i].displayName, themes[i].primary);
				return true;
			}
		}

		// Opacity slider
		int opY = ry + 50;
		if (UiTheme.isInside(mx, my, rightX, opY, rightW, 18)) {
			draggingOpacity = true;
			updateOpacityFromMouse(mx, rightX, rightW);
			return true;
		}

		// HUD background & shadow toggles
		if (UiTheme.isInside(mx, my, rightX, opY + 24, rightW, 18)) {
			cfg.hudBackground = !cfg.hudBackground;
			cfg.save();
			return true;
		}
		if (UiTheme.isInside(mx, my, rightX, opY + 46, rightW, 18)) {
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
			if (paintingCanvas) {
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
			int leftW = (contentW - 12) / 2;
			int rightX = contentX + leftW + 12;
			int rightW = contentW - leftW - 12;
			updateOpacityFromMouse(mx, rightX, rightW);
			return true;
		}

		return super.mouseDragged(event, dragX, dragY);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (activeTab == MainTab.STUDIO && activeTool == TextureCanvas.Tool.LINE && lineStartX >= 0) {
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
		if (activeTab == MainTab.STUDIO && mouseX < getStudioCenterX()) {
			studioListScroll = Math.max(0, studioListScroll + delta);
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

		// Studio Undo / Redo hotkeys (Ctrl+Z / Ctrl+Y)
		boolean anyBoxFocused = (searchBox != null && searchBox.isFocused())
			|| (packNameBox != null && packNameBox.isFocused())
			|| (cmdLabelBox != null && cmdLabelBox.isFocused())
			|| (cmdTextBox != null && cmdTextBox.isFocused());

		if (!anyBoxFocused && activeTab == MainTab.STUDIO && event.hasControlDown()) {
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
					updateWidgetVisibility();
					if (canvas.loadFromPngFile(p)) {
						showToast("PNG per Drag & Drop geladen: " + p.getFileName(), UiTheme.success());
					}
					return;
				} catch (Exception e) {
					showToast("Fehler beim PNG-Import!", UiTheme.danger());
				}
			}
		}
		showToast("Bitte ziehe eine .png-Texturdatei ins Fenster.", 0xFFFACC15);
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

	private String clipText(String text, int maxWidth) {
		if (text == null) return "";
		if (this.font.width(text) <= maxWidth) return text;
		String out = text;
		while (out.length() > 1 && this.font.width(out + "…") > maxWidth) {
			out = out.substring(0, out.length() - 1);
		}
		return out + "…";
	}
}
