package de.eganitto.essentials.textures;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 100% original procedural pixel-art templates and complete style packs
 * for the Eganitto's Essentials Texture Pack Designer.
 */
public final class TextureTemplates {
	public static class StylePreset {
		public final String id;
		public final String name;
		public final String description;
		public final int primary;
		public final int secondary;
		public final int accent;
		public final int dark;
		public final int highlight;

		public StylePreset(String id, String name, String description, int primary, int secondary, int accent, int dark, int highlight) {
			this.id = id;
			this.name = name;
			this.description = description;
			this.primary = primary;
			this.secondary = secondary;
			this.accent = accent;
			this.dark = dark;
			this.highlight = highlight;
		}
	}

	public static class SingleTemplate {
		public final String id;
		public final String name;
		public final String categoryHint;
		public final int[] pixels16;

		public SingleTemplate(String id, String name, String categoryHint, int[] pixels16) {
			this.id = id;
			this.name = name;
			this.categoryHint = categoryHint;
			this.pixels16 = pixels16;
		}
	}

	private static final List<StylePreset> PRESETS = new ArrayList<>();
	private static final List<SingleTemplate> STANDALONE_TEMPLATES = new ArrayList<>();

	static {
		PRESETS.add(new StylePreset(
			"neon_cyber",
			"Neon Cyber",
			"Leuchtendes Cyan & Magenta für modernes PvP",
			0xFF00E5FF, 0xFF0088BB, 0xFFE879F9, 0xFF0F172A, 0xFFE0FFFF
		));
		PRESETS.add(new StylePreset(
			"crimson_pvp",
			"Crimson PvP",
			"Kurzschwert, Rubin-Klinge & Low-Fire Design",
			0xFFF43F5E, 0xFF9F1239, 0xFFFFB703, 0xFF1A0A10, 0xFFFFCBD4
		));
		PRESETS.add(new StylePreset(
			"emerald_royal",
			"Emerald Royal",
			"Edler Smaragd-Look mit Gold-Akzenten",
			0xFF10B981, 0xFF047857, 0xFFFACC15, 0xFF0B1F19, 0xFFD1FAE5
		));
		PRESETS.add(new StylePreset(
			"galaxy_amethyst",
			"Galaxy Amethyst",
			"Kosmisches Violett & Sternen-Glanz",
			0xFFA855F7, 0xFF6B21A8, 0xFF38BDF8, 0xFF150D26, 0xFFF3E8FF
		));
		PRESETS.add(new StylePreset(
			"minimal_clean",
			"Minimal Clean",
			"Klare Kontraste, sauberes Glas & umrandete Erze",
			0xFFE2E8F0, 0xFF64748B, 0xFF38BDF8, 0xFF1E293B, 0xFFFFFFFF
		));

		// Standalone quick-start templates for the pixel canvas
		STANDALONE_TEMPLATES.add(new SingleTemplate("short_sword_cyan", "Kurzschwert (Cyber)", "Schwert",
			generateShortSword(0xFF00E5FF, 0xFF0088BB, 0xFFE879F9, 0xFF0F172A, 0xFFE0FFFF)));
		STANDALONE_TEMPLATES.add(new SingleTemplate("katana_crimson", "Katana (Crimson)", "Schwert",
			generateKatana(0xFFF43F5E, 0xFF9F1239, 0xFFFFB703, 0xFF1A0A10, 0xFFFFD6DD)));
		STANDALONE_TEMPLATES.add(new SingleTemplate("short_sword_emerald", "Kurzschwert (Smaragd)", "Schwert",
			generateShortSword(0xFF10B981, 0xFF047857, 0xFFFACC15, 0xFF0B1F19, 0xFFD1FAE5)));
		STANDALONE_TEMPLATES.add(new SingleTemplate("totem_crown", "Kronen-Totem (Gold)", "Totem",
			generateTotem(0xFFFACC15, 0xFFCA8A04, 0xFF00E5FF, 0xFF422006, 0xFFFEF08A)));
		STANDALONE_TEMPLATES.add(new SingleTemplate("pearl_galaxy", "Galaxy Enderperle", "Perle",
			generateOrb(0xFFA855F7, 0xFF581C87, 0xFF38BDF8, 0xFF1E1B4B, 0xFFF3E8FF)));
		STANDALONE_TEMPLATES.add(new SingleTemplate("crystal_neon", "Neon Endkristall", "Kristall",
			generateCrystal(0xFFE879F9, 0xFF9333EA, 0xFF00E5FF, 0xFF1E1B4B, 0xFFFFFFFF)));
		STANDALONE_TEMPLATES.add(new SingleTemplate("gapple_royal", "Royal Gold-Apfel", "Apfel",
			generateApple(0xFFFACC15, 0xFFD97706, 0xFF22C55E, 0xFF713F12, 0xFFFEF9C3)));
		STANDALONE_TEMPLATES.add(new SingleTemplate("ore_outlined", "Umrandetes Diamanterz", "Block",
			generateOutlinedOre(0xFF00E5FF, 0xFF0284C7, 0xFF525866, 0xFF3E4452)));
		STANDALONE_TEMPLATES.add(new SingleTemplate("clean_glass", "Clean Glas (Rahmen)", "Block",
			generateCleanGlass(0xCC94A3B8, 0x55E2E8F0)));
		STANDALONE_TEMPLATES.add(new SingleTemplate("low_fire_clean", "Low-Fire Flamme", "Feuer",
			generateLowFire(0xFFFF6B00, 0xFFFFD166, 0xFFFF2A54)));
		STANDALONE_TEMPLATES.add(new SingleTemplate("anchor_glow", "Neon Seelenanker", "Anker",
			generateAnchorBlock(0xFFA855F7, 0xFF00E5FF, 0xFF1E1B2E)));
		STANDALONE_TEMPLATES.add(new SingleTemplate("axe_pvp", "PvP Battle-Axt", "Axt",
			generateAxe(0xFF00E5FF, 0xFF0284C7, 0xFF94A3B8, 0xFF1E293B, 0xFFE0FFFF)));
	}

	private TextureTemplates() {
	}

	public static List<StylePreset> presets() {
		return Collections.unmodifiableList(PRESETS);
	}

	public static List<SingleTemplate> standaloneTemplates() {
		return Collections.unmodifiableList(STANDALONE_TEMPLATES);
	}

	public static Map<TextureTarget, int[]> buildCompleteStylePack(StylePreset p) {
		Map<TextureTarget, int[]> map = new LinkedHashMap<>();
		map.put(TextureTarget.byId("diamond_sword"), generateShortSword(p.primary, p.secondary, p.accent, p.dark, p.highlight));
		map.put(TextureTarget.byId("netherite_sword"), generateKatana(p.accent, p.dark, p.primary, 0xFF0B0E14, p.highlight));
		map.put(TextureTarget.byId("diamond_axe"), generateAxe(p.primary, p.secondary, p.accent, p.dark, p.highlight));
		map.put(TextureTarget.byId("netherite_axe"), generateAxe(p.accent, p.dark, p.primary, 0xFF0B0E14, p.highlight));
		map.put(TextureTarget.byId("diamond_pickaxe"), generatePickaxe(p.primary, p.secondary, p.accent, p.dark, p.highlight));
		map.put(TextureTarget.byId("netherite_pickaxe"), generatePickaxe(p.accent, p.dark, p.primary, 0xFF0B0E14, p.highlight));
		map.put(TextureTarget.byId("totem_of_undying"), generateTotem(p.accent, p.secondary, p.primary, p.dark, p.highlight));
		map.put(TextureTarget.byId("ender_pearl"), generateOrb(p.primary, p.secondary, p.accent, p.dark, p.highlight));
		map.put(TextureTarget.byId("golden_apple"), generateApple(0xFFFACC15, 0xFFCA8A04, p.primary, 0xFF713F12, 0xFFFEF9C3));
		map.put(TextureTarget.byId("end_crystal"), generateCrystal(p.accent, p.secondary, p.primary, p.dark, p.highlight));
		map.put(TextureTarget.byId("respawn_anchor_side"), generateAnchorBlock(p.accent, p.primary, p.dark));
		map.put(TextureTarget.byId("respawn_anchor_top"), generateAnchorTop(p.primary, p.accent, p.dark));
		map.put(TextureTarget.byId("fire_0"), generateLowFire(p.primary, p.highlight, p.accent));
		map.put(TextureTarget.byId("diamond_ore"), generateOutlinedOre(p.primary, p.secondary, 0xFF5A606D, 0xFF434854));
		map.put(TextureTarget.byId("ancient_debris_side"), generateOutlinedOre(p.accent, 0xFF6B4423, 0xFF4A3728, 0xFF332419));
		map.put(TextureTarget.byId("obsidian"), generateBorderedBlock(0xFF171123, 0xFF281C3E, p.secondary));
		map.put(TextureTarget.byId("glowstone"), generateGlowBlock(p.accent, p.highlight, 0xFF7C5A1E));
		map.put(TextureTarget.byId("glass"), generateCleanGlass(withAlpha(p.primary, 200), withAlpha(p.highlight, 110)));
		map.put(TextureTarget.byId("white_wool"), generateBorderedBlock(0xFFE9EEF5, 0xFFD5DDE8, withAlpha(p.primary, 160)));
		map.put(TextureTarget.byId("diamond_helmet"), generateHelmet(p.primary, p.secondary, p.accent, p.dark, p.highlight));
		map.put(TextureTarget.byId("diamond_chestplate"), generateChestplate(p.primary, p.secondary, p.accent, p.dark, p.highlight));
		return map;
	}

	private static int withAlpha(int rgb, int alpha) {
		return ((alpha & 0xFF) << 24) | (rgb & 0x00FFFFFF);
	}

	private static void set(int[] px, int x, int y, int color) {
		if (x >= 0 && y >= 0 && x < 16 && y < 16) {
			px[y * 16 + x] = color;
		}
	}

	/** Compact, crisp PvP short sword (16x16) */
	public static int[] generateShortSword(int blade, int bladeDark, int guard, int handle, int shine) {
		int[] px = new int[256];
		// Pommel & handle (bottom-left)
		set(px, 2, 13, guard);
		set(px, 3, 12, handle);
		set(px, 4, 11, handle);
		set(px, 5, 10, handle);
		// Crossguard
		set(px, 3, 8, guard);
		set(px, 4, 9, guard);
		set(px, 5, 9, shine);
		set(px, 6, 10, guard);
		set(px, 7, 11, guard);
		set(px, 6, 9, guard);
		// Short PvP blade (diagonal towards top-right, stops at 12,3 for clean short look)
		for (int i = 0; i < 6; i++) {
			int bx = 6 + i;
			int by = 8 - i;
			set(px, bx, by, blade);
			set(px, bx + 1, by, bladeDark);
			set(px, bx, by - 1, shine);
		}
		// Tip
		set(px, 12, 2, shine);
		set(px, 12, 3, blade);
		set(px, 11, 2, shine);
		return px;
	}

	/** Sleek curved Katana (16x16) */
	public static int[] generateKatana(int blade, int bladeDark, int guard, int handle, int shine) {
		int[] px = new int[256];
		set(px, 1, 14, guard);
		set(px, 2, 13, handle);
		set(px, 3, 12, guard);
		set(px, 4, 11, handle);
		// Tsuba (guard)
		set(px, 4, 9, guard);
		set(px, 5, 10, guard);
		set(px, 6, 11, guard);
		// Slim katana blade
		for (int i = 0; i < 8; i++) {
			int x = 6 + i;
			int y = 9 - i;
			set(px, x, y, blade);
			set(px, x, y - 1, shine);
			if (i > 0) set(px, x, y + 1, bladeDark);
		}
		set(px, 14, 1, shine);
		return px;
	}

	public static int[] generateAxe(int head, int headDark, int accent, int handle, int shine) {
		int[] px = new int[256];
		for (int i = 0; i < 10; i++) {
			set(px, 3 + i, 13 - i, handle);
		}
		set(px, 2, 14, accent);
		// Axe blade
		int[][] bladeCoords = {
			{7, 3}, {8, 3}, {9, 3}, {10, 3}, {11, 3},
			{6, 4}, {7, 4}, {8, 4}, {9, 4}, {10, 4}, {11, 4}, {12, 4},
			{6, 5}, {7, 5}, {8, 5}, {9, 5}, {11, 5}, {12, 5},
			{7, 6}, {8, 6}, {12, 6}, {13, 6},
			{12, 7}, {13, 7}
		};
		for (int[] c : bladeCoords) {
			set(px, c[0], c[1], head);
		}
		set(px, 7, 3, shine); set(px, 8, 3, shine); set(px, 9, 3, shine);
		set(px, 6, 4, shine); set(px, 6, 5, shine);
		set(px, 10, 5, headDark); set(px, 11, 5, headDark); set(px, 12, 6, accent);
		return px;
	}

	public static int[] generatePickaxe(int head, int headDark, int accent, int handle, int shine) {
		int[] px = new int[256];
		for (int i = 0; i < 10; i++) {
			set(px, 3 + i, 13 - i, handle);
		}
		set(px, 2, 14, accent);
		int[][] arc = {
			{5, 2}, {6, 2}, {7, 2}, {8, 2}, {9, 2}, {10, 2}, {11, 2},
			{4, 3}, {10, 3}, {11, 3}, {12, 3},
			{11, 4}, {12, 4}, {13, 4},
			{12, 5}, {13, 5},
			{13, 6}, {13, 7}, {13, 8}, {13, 9}, {12, 10}
		};
		for (int[] c : arc) {
			set(px, c[0], c[1], head);
		}
		set(px, 6, 2, shine); set(px, 7, 2, shine); set(px, 8, 2, shine);
		set(px, 12, 3, accent); set(px, 12, 4, headDark);
		return px;
	}

	public static int[] generateTotem(int body, int shade, int eyes, int outline, int shine) {
		int[] px = new int[256];
		// Symmetrical mini PvP Totem
		for (int y = 3; y <= 13; y++) {
			for (int x = 5; x <= 10; x++) {
				set(px, x, y, (x == 5 || x == 10 || y == 3 || y == 13) ? shade : body);
			}
		}
		// Wings
		for (int x = 2; x <= 4; x++) {
			set(px, x, 6, body); set(px, x, 7, shine); set(px, x, 8, shade);
			set(px, 15 - x, 6, body); set(px, 15 - x, 7, shine); set(px, 15 - x, 8, shade);
		}
		// Crown
		set(px, 5, 2, shine); set(px, 7, 2, shine); set(px, 8, 2, shine); set(px, 10, 2, shine);
		// Glowing eyes
		set(px, 6, 5, eyes); set(px, 9, 5, eyes);
		// Chest gem
		set(px, 7, 8, eyes); set(px, 8, 8, eyes);
		set(px, 7, 9, shine); set(px, 8, 9, shine);
		// Outline accents
		set(px, 6, 13, outline); set(px, 9, 13, outline);
		return px;
	}

	public static int[] generateOrb(int primary, int secondary, int core, int dark, int shine) {
		int[] px = new int[256];
		double cx = 7.5, cy = 7.5;
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				double dist = Math.hypot(x - cx, y - cy);
				if (dist <= 5.6) {
					if (dist > 4.7) set(px, x, y, dark);
					else if (dist > 3.4) set(px, x, y, secondary);
					else if (dist > 1.9) set(px, x, y, primary);
					else set(px, x, y, core);
				}
			}
		}
		set(px, 5, 4, shine); set(px, 6, 4, shine); set(px, 5, 5, shine);
		return px;
	}

	public static int[] generateCrystal(int primary, int secondary, int core, int dark, int shine) {
		int[] px = new int[256];
		for (int y = 1; y <= 14; y++) {
			int half = (y <= 7) ? (y - 1) : (14 - y);
			int clamped = Math.min(5, half);
			for (int x = 7 - clamped; x <= 8 + clamped; x++) {
				if (x == 7 - clamped || x == 8 + clamped) set(px, x, y, dark);
				else if (clamped >= 3 && Math.abs(x - 7.5) < 2.2 && y >= 5 && y <= 10) set(px, x, y, core);
				else set(px, x, y, (x < 8) ? primary : secondary);
			}
		}
		set(px, 7, 3, shine); set(px, 7, 4, shine); set(px, 6, 5, shine);
		return px;
	}

	public static int[] generateApple(int body, int shade, int leaf, int stem, int shine) {
		int[] px = new int[256];
		for (int y = 5; y <= 13; y++) {
			int w = (y == 5 || y == 13) ? 3 : ((y == 6 || y == 12) ? 4 : 5);
			for (int x = 8 - w; x <= 7 + w; x++) {
				set(px, x, y, (x >= 10 || y >= 11) ? shade : body);
			}
		}
		set(px, 7, 5, 0); set(px, 8, 5, 0);
		set(px, 7, 3, stem); set(px, 8, 4, stem);
		set(px, 9, 3, leaf); set(px, 10, 3, leaf); set(px, 9, 2, leaf);
		set(px, 5, 7, shine); set(px, 5, 8, shine); set(px, 6, 7, shine);
		return px;
	}

	public static int[] generateOutlinedOre(int ore, int oreDark, int stone, int stoneDark) {
		int[] px = new int[256];
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				boolean border = (x == 0 || y == 0 || x == 15 || y == 15);
				if (border) {
					set(px, x, y, ore);
				} else {
					set(px, x, y, ((x + y * 3) % 5 == 0) ? stoneDark : stone);
				}
			}
		}
		// Ore clusters
		int[][] gems = {
			{3, 3}, {4, 3}, {4, 4},
			{10, 4}, {11, 4}, {11, 5}, {10, 5},
			{4, 9}, {5, 9}, {5, 10}, {6, 10},
			{10, 11}, {11, 11}, {12, 11}, {11, 12}
		};
		for (int i = 0; i < gems.length; i++) {
			set(px, gems[i][0], gems[i][1], (i % 3 == 0) ? oreDark : ore);
		}
		return px;
	}

	public static int[] generateCleanGlass(int frameColor, int glintColor) {
		int[] px = new int[256];
		for (int i = 0; i < 16; i++) {
			set(px, i, 0, frameColor);
			set(px, i, 15, frameColor);
			set(px, 0, i, frameColor);
			set(px, 15, i, frameColor);
		}
		// Minimal diagonal corner glints
		set(px, 2, 2, glintColor); set(px, 3, 2, glintColor); set(px, 2, 3, glintColor);
		set(px, 13, 13, glintColor); set(px, 12, 13, glintColor); set(px, 13, 12, glintColor);
		return px;
	}

	public static int[] generateLowFire(int baseColor, int innerColor, int tipColor) {
		int[] px = new int[256];
		// Low, clean flame occupying only the lower half for PvP clarity
		for (int x = 0; x < 16; x++) {
			int height = 4 + ((x * 5 + 3) % 4);
			for (int y = 15; y >= 16 - height; y--) {
				if (y >= 14) set(px, x, y, innerColor);
				else if (y == 16 - height) set(px, x, y, tipColor);
				else set(px, x, y, baseColor);
			}
		}
		return px;
	}

	public static int[] generateAnchorBlock(int glow, int accent, int dark) {
		int[] px = new int[256];
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				if (x == 0 || y == 0 || x == 15 || y == 15) set(px, x, y, accent);
				else if (y >= 5 && y <= 10 && x >= 3 && x <= 12) set(px, x, y, ((x + y) % 2 == 0) ? glow : accent);
				else set(px, x, y, dark);
			}
		}
		return px;
	}

	public static int[] generateAnchorTop(int primary, int accent, int dark) {
		int[] px = new int[256];
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				double d = Math.hypot(x - 7.5, y - 7.5);
				if (d < 2.5) set(px, x, y, accent);
				else if (d < 5.2) set(px, x, y, primary);
				else if (x == 0 || y == 0 || x == 15 || y == 15) set(px, x, y, primary);
				else set(px, x, y, dark);
			}
		}
		return px;
	}

	public static int[] generateBorderedBlock(int fill, int alt, int border) {
		int[] px = new int[256];
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				if (x == 0 || y == 0 || x == 15 || y == 15) set(px, x, y, border);
				else set(px, x, y, ((x + y) % 4 == 0) ? alt : fill);
			}
		}
		return px;
	}

	public static int[] generateGlowBlock(int main, int bright, int frame) {
		int[] px = new int[256];
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				if (x == 0 || y == 0 || x == 15 || y == 15) set(px, x, y, frame);
				else if (x >= 4 && x <= 11 && y >= 4 && y <= 11) set(px, x, y, bright);
				else set(px, x, y, main);
			}
		}
		return px;
	}

	public static int[] generateHelmet(int main, int shade, int accent, int dark, int shine) {
		int[] px = new int[256];
		for (int y = 3; y <= 11; y++) {
			for (int x = 3; x <= 12; x++) {
				if (y >= 8 && x >= 6 && x <= 9) continue; // face cutout
				if (y == 3 && (x == 3 || x == 12)) continue;
				set(px, x, y, (x == 3 || x == 12 || y == 11) ? shade : main);
			}
		}
		set(px, 7, 4, accent); set(px, 8, 4, accent);
		set(px, 5, 5, shine); set(px, 6, 5, shine);
		set(px, 3, 11, dark); set(px, 12, 11, dark);
		return px;
	}

	public static int[] generateChestplate(int main, int shade, int accent, int dark, int shine) {
		int[] px = new int[256];
		for (int y = 2; y <= 13; y++) {
			for (int x = 2; x <= 13; x++) {
				if (y == 2 && x >= 6 && x <= 9) continue; // neck
				if (y >= 8 && (x <= 3 || x >= 12)) continue; // waist
				set(px, x, y, (x == 2 || x == 13 || y == 13) ? shade : main);
			}
		}
		// Glowing chest core
		set(px, 7, 5, accent); set(px, 8, 5, accent);
		set(px, 7, 6, shine); set(px, 8, 6, shine);
		set(px, 4, 3, shine); set(px, 5, 3, shine);
		set(px, 4, 13, dark); set(px, 11, 13, dark);
		return px;
	}
}
