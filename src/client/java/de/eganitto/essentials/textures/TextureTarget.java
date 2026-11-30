package de.eganitto.essentials.textures;

import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class TextureTarget {
	public enum Category {
		ALL("Alle"),
		WEAPONS("Schwerter & Tools"),
		PVP("PvP & Effekte"),
		ARMOR("Rüstung"),
		BLOCKS("Blöcke");

		public final String label;

		Category(String label) {
			this.label = label;
		}
	}

	public final String id;
	public final String displayName;
	public final Category category;
	public final String resourcePath; // relative to assets/minecraft/
	public final String tags;

	public TextureTarget(String id, String displayName, Category category, String resourcePath, String tags) {
		this.id = id;
		this.displayName = displayName;
		this.category = category;
		this.resourcePath = resourcePath;
		this.tags = tags.toLowerCase();
	}

	public Identifier toIdentifier() {
		return Identifier.withDefaultNamespace(resourcePath);
	}

	public boolean matches(String query) {
		if (query == null || query.isBlank()) return true;
		String q = query.trim().toLowerCase();
		return displayName.toLowerCase().contains(q)
			|| id.toLowerCase().contains(q)
			|| category.label.toLowerCase().contains(q)
			|| tags.contains(q);
	}

	private static final List<TextureTarget> CATALOG = new ArrayList<>();

	static {
		// Schwerter & Tools
		CATALOG.add(new TextureTarget("diamond_sword", "Diamantschwert", Category.WEAPONS, "textures/item/diamond_sword.png", "sword schwert diamant pvp klinge"));
		CATALOG.add(new TextureTarget("netherite_sword", "Netheritschwert", Category.WEAPONS, "textures/item/netherite_sword.png", "sword schwert netherit pvp klinge"));
		CATALOG.add(new TextureTarget("diamond_axe", "Diamantaxt", Category.WEAPONS, "textures/item/diamond_axe.png", "axe axt diamant pvp"));
		CATALOG.add(new TextureTarget("netherite_axe", "Netheritaxt", Category.WEAPONS, "textures/item/netherite_axe.png", "axe axt netherit pvp"));
		CATALOG.add(new TextureTarget("mace", "Streitkolben (Mace)", Category.WEAPONS, "textures/item/mace.png", "mace kolben streitkolben pvp"));
		CATALOG.add(new TextureTarget("diamond_pickaxe", "Diamantspitzhacke", Category.WEAPONS, "textures/item/diamond_pickaxe.png", "pickaxe spitzhacke tool"));
		CATALOG.add(new TextureTarget("netherite_pickaxe", "Netheritspitzhacke", Category.WEAPONS, "textures/item/netherite_pickaxe.png", "pickaxe spitzhacke tool"));
		CATALOG.add(new TextureTarget("bow", "Bogen", Category.WEAPONS, "textures/item/bow.png", "bow bogen pvp"));

		// PvP & Effekte (Bauloo-Styles-inspiriert: Totem, Perle, Kristall, Anker, Feuer, Apfel)
		CATALOG.add(new TextureTarget("totem_of_undying", "Totem der Unsterblichkeit", Category.PVP, "textures/item/totem_of_undying.png", "totem pvp undying"));
		CATALOG.add(new TextureTarget("ender_pearl", "Enderperle", Category.PVP, "textures/item/ender_pearl.png", "pearl perle ender pvp"));
		CATALOG.add(new TextureTarget("golden_apple", "Goldener Apfel", Category.PVP, "textures/item/golden_apple.png", "gapple apfel gold pvp"));
		CATALOG.add(new TextureTarget("end_crystal", "Endkristall (Item)", Category.PVP, "textures/item/end_crystal.png", "crystal kristall end pvp"));
		CATALOG.add(new TextureTarget("respawn_anchor_side", "Seelenanker (Seite)", Category.PVP, "textures/block/respawn_anchor_side4.png", "anchor anker respawn pvp"));
		CATALOG.add(new TextureTarget("respawn_anchor_top", "Seelenanker (Oben)", Category.PVP, "textures/block/respawn_anchor_top.png", "anchor anker respawn pvp"));
		CATALOG.add(new TextureTarget("fire_0", "Feuer-Textur", Category.PVP, "textures/block/fire_0.png", "fire feuer flamme lowfire"));
		CATALOG.add(new TextureTarget("wind_charge", "Windladung", Category.PVP, "textures/item/wind_charge.png", "wind charge ladung pvp"));

		// Rüstung
		CATALOG.add(new TextureTarget("diamond_helmet", "Diamanthelm", Category.ARMOR, "textures/item/diamond_helmet.png", "armor rüstung helm diamant"));
		CATALOG.add(new TextureTarget("diamond_chestplate", "Diamantbrustplatte", Category.ARMOR, "textures/item/diamond_chestplate.png", "armor rüstung brust diamant"));
		CATALOG.add(new TextureTarget("diamond_leggings", "Diamantbeinschutz", Category.ARMOR, "textures/item/diamond_leggings.png", "armor rüstung hose diamant"));
		CATALOG.add(new TextureTarget("diamond_boots", "Diamantstiefel", Category.ARMOR, "textures/item/diamond_boots.png", "armor rüstung schuhe diamant"));
		CATALOG.add(new TextureTarget("netherite_helmet", "Netherithelm", Category.ARMOR, "textures/item/netherite_helmet.png", "armor rüstung helm netherit"));
		CATALOG.add(new TextureTarget("netherite_chestplate", "Netheritbrustplatte", Category.ARMOR, "textures/item/netherite_chestplate.png", "armor rüstung brust netherit"));

		// Blöcke
		CATALOG.add(new TextureTarget("diamond_ore", "Diamanterz", Category.BLOCKS, "textures/block/diamond_ore.png", "ore erz diamant block"));
		CATALOG.add(new TextureTarget("ancient_debris_side", "Antiker Schrott", Category.BLOCKS, "textures/block/ancient_debris_side.png", "debris netherit erz block"));
		CATALOG.add(new TextureTarget("obsidian", "Obsidian", Category.BLOCKS, "textures/block/obsidian.png", "obsidian block pvp crystal"));
		CATALOG.add(new TextureTarget("glowstone", "Glowstone", Category.BLOCKS, "textures/block/glowstone.png", "glowstone leuchtstein anchor block"));
		CATALOG.add(new TextureTarget("glass", "Glas (Clean)", Category.BLOCKS, "textures/block/glass.png", "glass glas clean klar block"));
		CATALOG.add(new TextureTarget("white_wool", "Weiße Wolle", Category.BLOCKS, "textures/block/white_wool.png", "wool wolle bedwars block"));
	}

	public static List<TextureTarget> all() {
		return Collections.unmodifiableList(CATALOG);
	}

	public static List<TextureTarget> filter(Category category, String query) {
		List<TextureTarget> result = new ArrayList<>();
		for (TextureTarget t : CATALOG) {
			if (category != Category.ALL && t.category != category) continue;
			if (t.matches(query)) result.add(t);
		}
		return result;
	}

	public static TextureTarget byId(String id) {
		for (TextureTarget t : CATALOG) {
			if (t.id.equals(id)) return t;
		}
		return CATALOG.get(0);
	}
}
