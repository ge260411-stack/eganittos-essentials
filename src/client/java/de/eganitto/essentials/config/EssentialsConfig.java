package de.eganitto.essentials.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class EssentialsConfig {
	private static final Logger LOGGER = LoggerFactory.getLogger("eganittos_essentials");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path CONFIG_DIR = FabricLoader.getInstance().getConfigDir().resolve("eganittos_essentials");
	private static final Path CONFIG_FILE = CONFIG_DIR.resolve("config.json");

	private static EssentialsConfig instance;

	public enum ThemeAccent {
		CYBER_CYAN("Cyber Cyan", 0xFF00E5FF, 0xFF0099CC),
		NEON_PURPLE("Neon Purple", 0xFFA855F7, 0xFF7E22CE),
		EMERALD_MINT("Emerald Mint", 0xFF10B981, 0xFF059669),
		SUNSET_ORANGE("Sunset Orange", 0xFFFF7A18, 0xFFEA580C),
		CRIMSON_ROSE("Crimson Rose", 0xFFF43F5E, 0xFFBE123C),
		SOLAR_GOLD("Solar Gold", 0xFFFACC15, 0xFFCA8A04);

		public final String displayName;
		public final int primary;
		public final int secondary;

		ThemeAccent(String displayName, int primary, int secondary) {
			this.displayName = displayName;
			this.primary = primary;
			this.secondary = secondary;
		}

		public ThemeAccent next() {
			ThemeAccent[] vals = values();
			return vals[(this.ordinal() + 1) % vals.length];
		}
	}

	public enum CrosshairStyle {
		CROSS("Kreuz"),
		PLUS_DOT("Kreuz + Punkt"),
		DOT("Punkt"),
		CIRCLE("Kreis"),
		DYNAMIC("Dynamisch");

		public final String displayName;

		CrosshairStyle(String displayName) {
			this.displayName = displayName;
		}

		public CrosshairStyle next() {
			CrosshairStyle[] vals = values();
			return vals[(this.ordinal() + 1) % vals.length];
		}
	}

	public enum TimePreset {
		DAY("Morgen", 1000L),
		NOON("Mittag", 6000L),
		SUNSET("Sonnenuntergang", 12500L),
		MIDNIGHT("Mitternacht", 18000L),
		DAWN("Morgengrauen", 23000L);

		public final String displayName;
		public final long ticks;

		TimePreset(String displayName, long ticks) {
			this.displayName = displayName;
			this.ticks = ticks;
		}

		public TimePreset next() {
			TimePreset[] vals = values();
			return vals[(this.ordinal() + 1) % vals.length];
		}
	}

	public static class HudPos {
		public int x;
		public int y;

		public HudPos() {
		}

		public HudPos(int x, int y) {
			this.x = x;
			this.y = y;
		}
	}

	public static class QuickCommandEntry {
		public String label;
		public String command;
		public boolean enabled;

		public QuickCommandEntry() {
		}

		public QuickCommandEntry(String label, String command, boolean enabled) {
			this.label = label;
			this.command = command;
			this.enabled = enabled;
		}
	}

	// Appearance
	public ThemeAccent accent = ThemeAccent.CYBER_CYAN;
	public float menuOpacity = 0.92f;
	public boolean hudShadow = true;
	public boolean hudBackground = true;

	// HUD Modules
	public boolean fpsPingHud = true;
	public boolean coordsHud = true;
	public boolean keystrokesHud = true;
	public boolean armorHud = true;
	public boolean potionsHud = true;
	public boolean clockHud = false;
	public boolean targetHud = true;

	// HUD Positions
	public HudPos fpsPingPos = new HudPos(8, 8);
	public HudPos coordsPos = new HudPos(8, 32);
	public HudPos keystrokesPos = new HudPos(8, 76);
	public HudPos armorPos = new HudPos(8, 160);
	public HudPos potionsPos = new HudPos(8, 200);
	public HudPos clockPos = new HudPos(160, 8);
	public HudPos targetPos = new HudPos(240, 22);

	// Gameplay & Visual QoL (100% legitimate)
	public boolean toggleSprint = true;
	public boolean sprintToggled = true;
	public boolean smoothZoom = true;
	public float zoomFactor = 0.28f;
	public boolean fullbright = false;
	public boolean lowFire = true;
	public float lowFireOffset = 0.28f;
	public boolean noHurtCam = false;
	public boolean customCrosshair = false;
	public CrosshairStyle crosshairStyle = CrosshairStyle.PLUS_DOT;
	public int crosshairSize = 5;
	public int crosshairGap = 2;
	public int crosshairColor = 0xFF00E5FF;
	public boolean timeChanger = false;
	public TimePreset timePreset = TimePreset.NOON;

	// Quick Commands (inspired by invsee-quickcmd)
	public boolean quickCommandsEnabled = true;
	public List<QuickCommandEntry> quickCommands = defaultQuickCommands();

	// Texture Pack Studio
	public String activeCustomPack = "Eganittos_Custom_Pack";
	public boolean studioShowGrid = true;

	public static List<QuickCommandEntry> defaultQuickCommands() {
		List<QuickCommandEntry> list = new ArrayList<>();
		list.add(new QuickCommandEntry("Invsee", "/invsee {player}", true));
		list.add(new QuickCommandEntry("TPA", "/tpa {player}", true));
		list.add(new QuickCommandEntry("Nachricht", "/msg {player} Hey!", true));
		list.add(new QuickCommandEntry("Spawn", "/spawn", true));
		list.add(new QuickCommandEntry("Home", "/home", true));
		list.add(new QuickCommandEntry("Enderchest", "/ec", true));
		return list;
	}

	public static Path getConfigDir() {
		return CONFIG_DIR;
	}

	public static Path getImportsDir() {
		return CONFIG_DIR.resolve("imports");
	}

	public static EssentialsConfig get() {
		if (instance == null) {
			instance = load();
		}
		return instance;
	}

	public static EssentialsConfig load() {
		try {
			Files.createDirectories(CONFIG_DIR);
			Files.createDirectories(getImportsDir());
			if (Files.exists(CONFIG_FILE)) {
				String json = Files.readString(CONFIG_FILE, StandardCharsets.UTF_8);
				EssentialsConfig loaded = GSON.fromJson(json, EssentialsConfig.class);
				if (loaded != null) {
					loaded.sanitize();
					return loaded;
				}
			}
		} catch (Exception e) {
			LOGGER.warn("Konnte Konfiguration nicht laden, verwende Standardwerte.", e);
		}
		EssentialsConfig fresh = new EssentialsConfig();
		fresh.save();
		return fresh;
	}

	public void sanitize() {
		if (accent == null) accent = ThemeAccent.CYBER_CYAN;
		if (crosshairStyle == null) crosshairStyle = CrosshairStyle.PLUS_DOT;
		if (timePreset == null) timePreset = TimePreset.NOON;
		if (fpsPingPos == null) fpsPingPos = new HudPos(8, 8);
		if (coordsPos == null) coordsPos = new HudPos(8, 32);
		if (keystrokesPos == null) keystrokesPos = new HudPos(8, 76);
		if (armorPos == null) armorPos = new HudPos(8, 160);
		if (potionsPos == null) potionsPos = new HudPos(8, 200);
		if (clockPos == null) clockPos = new HudPos(160, 8);
		if (targetPos == null) targetPos = new HudPos(240, 22);
		if (quickCommands == null || quickCommands.isEmpty()) {
			quickCommands = defaultQuickCommands();
		}
		while (quickCommands.size() < 6) {
			quickCommands.add(new QuickCommandEntry("Befehl " + (quickCommands.size() + 1), "/spawn", true));
		}
		if (activeCustomPack == null || activeCustomPack.isBlank()) {
			activeCustomPack = "Eganittos_Custom_Pack";
		}
		menuOpacity = Math.max(0.55f, Math.min(1.0f, menuOpacity));
		zoomFactor = Math.max(0.10f, Math.min(0.65f, zoomFactor));
		lowFireOffset = Math.max(0.0f, Math.min(0.45f, lowFireOffset));
		crosshairSize = Math.max(2, Math.min(14, crosshairSize));
		crosshairGap = Math.max(0, Math.min(8, crosshairGap));
	}

	public void resetHudPositions() {
		fpsPingPos = new HudPos(8, 8);
		coordsPos = new HudPos(8, 32);
		keystrokesPos = new HudPos(8, 76);
		armorPos = new HudPos(8, 160);
		potionsPos = new HudPos(8, 200);
		clockPos = new HudPos(160, 8);
		targetPos = new HudPos(240, 22);
		save();
	}

	public void save() {
		try {
			Files.createDirectories(CONFIG_DIR);
			Files.writeString(CONFIG_FILE, GSON.toJson(this), StandardCharsets.UTF_8);
		} catch (IOException e) {
			LOGGER.error("Fehler beim Speichern der Konfiguration.", e);
		}
	}
}
