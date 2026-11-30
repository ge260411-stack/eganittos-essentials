package de.eganitto.essentials.module;

import de.eganitto.essentials.config.EssentialsConfig;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ModuleRegistry {
	private static final List<ClientModule> MODULES = new ArrayList<>();

	static {
		EssentialsConfig cfg = EssentialsConfig.get();

		// HUD Modules
		MODULES.add(new ClientModule(
			"fps_ping",
			"FPS & Ping HUD",
			ClientModule.Category.HUD,
			"Zeigt Live-FPS und Server-Latenz (ms) in einer modernen Box.",
			"fps ping ms latenz performance anzeige hud",
			() -> EssentialsConfig.get().fpsPingHud,
			v -> { EssentialsConfig.get().fpsPingHud = v; EssentialsConfig.get().save(); },
			null, null
		));

		MODULES.add(new ClientModule(
			"coords",
			"Koordinaten & Biom",
			ClientModule.Category.HUD,
			"X/Y/Z Position, Himmelsrichtung, Biom und Nether-Umrechnung.",
			"coords koordinaten xyz biom nether richtung kompass hud",
			() -> EssentialsConfig.get().coordsHud,
			v -> { EssentialsConfig.get().coordsHud = v; EssentialsConfig.get().save(); },
			null, null
		));

		MODULES.add(new ClientModule(
			"keystrokes",
			"Keystrokes & CPS",
			ClientModule.Category.HUD,
			"Animierte WASD-, Space- und Maus-Anzeige mit Live-CPS-Zähler.",
			"keystrokes wasd cps clicks klicks pvp tasten hud",
			() -> EssentialsConfig.get().keystrokesHud,
			v -> { EssentialsConfig.get().keystrokesHud = v; EssentialsConfig.get().save(); },
			null, null
		));

		MODULES.add(new ClientModule(
			"armor_hud",
			"Rüstungs-HUD",
			ClientModule.Category.HUD,
			"Zeigt Rüstungsteile & Hand-Item inkl. farbiger Haltbarkeit.",
			"armor rüstung durability haltbarkeit item pvp hud",
			() -> EssentialsConfig.get().armorHud,
			v -> { EssentialsConfig.get().armorHud = v; EssentialsConfig.get().save(); },
			null, null
		));

		MODULES.add(new ClientModule(
			"potions_hud",
			"Trank-Effekte HUD",
			ClientModule.Category.HUD,
			"Kompakte Liste aller aktiven Trank- und Status-Effekte mit Timer.",
			"potion trank effekte status zeit timer hud",
			() -> EssentialsConfig.get().potionsHud,
			v -> { EssentialsConfig.get().potionsHud = v; EssentialsConfig.get().save(); },
			null, null
		));

		MODULES.add(new ClientModule(
			"target_hud",
			"Ziel-Info HUD",
			ClientModule.Category.HUD,
			"Zeigt Name & Lebensbalken für das direkt anvisierte Ziel im Sichtfeld.",
			"target ziel info leben herzen pvp hud",
			() -> EssentialsConfig.get().targetHud,
			v -> { EssentialsConfig.get().targetHud = v; EssentialsConfig.get().save(); },
			null, null
		));

		MODULES.add(new ClientModule(
			"clock_hud",
			"Uhrzeit & Ingame-Tag",
			ClientModule.Category.HUD,
			"Zeigt echte Uhrzeit sowie Minecraft-Tageszeit und Tag-Nummer.",
			"clock uhr uhrzeit zeit tag nacht hud",
			() -> EssentialsConfig.get().clockHud,
			v -> { EssentialsConfig.get().clockHud = v; EssentialsConfig.get().save(); },
			null, null
		));

		// Visual Modules
		MODULES.add(new ClientModule(
			"low_fire",
			"Low Fire Overlay",
			ClientModule.Category.VISUAL,
			"Senkt das Feuer-Overlay im Sichtfeld für klare PvP-Übersicht.",
			"fire feuer lowfire flammen sicht pvp visual",
			() -> EssentialsConfig.get().lowFire,
			v -> { EssentialsConfig.get().lowFire = v; EssentialsConfig.get().save(); },
			() -> "Höhe: -" + Math.round(EssentialsConfig.get().lowFireOffset * 100) + "%",
			() -> {
				EssentialsConfig c = EssentialsConfig.get();
				c.lowFireOffset = (c.lowFireOffset >= 0.40f) ? 0.12f : Math.round((c.lowFireOffset + 0.08f) * 100f) / 100f;
				c.save();
			}
		));

		MODULES.add(new ClientModule(
			"fullbright",
			"Fullbright",
			ClientModule.Category.VISUAL,
			"Hellt dunkle Höhlen und Nächte clientseitig angenehm auf.",
			"fullbright helligkeit gamma nacht licht höhle visual",
			() -> EssentialsConfig.get().fullbright,
			v -> { EssentialsConfig.get().fullbright = v; EssentialsConfig.get().save(); },
			null, null
		));

		MODULES.add(new ClientModule(
			"no_hurt_cam",
			"No Hurt Cam",
			ClientModule.Category.VISUAL,
			"Entfernt das störende Kamera-Wackeln bei erhaltenem Schaden.",
			"hurtcam kamera wackeln schaden shake pvp visual",
			() -> EssentialsConfig.get().noHurtCam,
			v -> { EssentialsConfig.get().noHurtCam = v; EssentialsConfig.get().save(); },
			null, null
		));

		MODULES.add(new ClientModule(
			"custom_crosshair",
			"Custom Crosshair",
			ClientModule.Category.VISUAL,
			"Modernes, anpassbares Fadenkreuz (Kreuz, Punkt, Kreis, Dynamisch).",
			"crosshair fadenkreuz zielpunkt aim visual",
			() -> EssentialsConfig.get().customCrosshair,
			v -> { EssentialsConfig.get().customCrosshair = v; EssentialsConfig.get().save(); },
			() -> "Stil: " + EssentialsConfig.get().crosshairStyle.displayName,
			() -> {
				EssentialsConfig c = EssentialsConfig.get();
				c.crosshairStyle = c.crosshairStyle.next();
				c.save();
			}
		));

		MODULES.add(new ClientModule(
			"time_changer",
			"Time Changer",
			ClientModule.Category.VISUAL,
			"Ändert die lokale visuelle Tageszeit (z. B. Immer Mittag/Sonnenuntergang).",
			"time zeit tag nacht sonnenuntergang wetter himmel visual",
			() -> EssentialsConfig.get().timeChanger,
			v -> { EssentialsConfig.get().timeChanger = v; EssentialsConfig.get().save(); },
			() -> "Zeit: " + EssentialsConfig.get().timePreset.displayName,
			() -> {
				EssentialsConfig c = EssentialsConfig.get();
				c.timePreset = c.timePreset.next();
				c.save();
			}
		));

		// Comfort & Utility Modules
		MODULES.add(new ClientModule(
			"toggle_sprint",
			"Toggle Sprint",
			ClientModule.Category.COMFORT,
			"Dauerhaftes Sprinten umschaltbar per Taste — schont den kleinen Finger.",
			"sprint togglesprint laufen rennen pvp komfort",
			() -> EssentialsConfig.get().toggleSprint,
			v -> { EssentialsConfig.get().toggleSprint = v; EssentialsConfig.get().save(); },
			() -> EssentialsConfig.get().sprintToggled ? "Status: Aktiv" : "Status: Pausiert",
			() -> {
				EssentialsConfig c = EssentialsConfig.get();
				c.sprintToggled = !c.sprintToggled;
				c.save();
			}
		));

		MODULES.add(new ClientModule(
			"smooth_zoom",
			"Smooth Zoom",
			ClientModule.Category.COMFORT,
			"Flüssiger Zoom (Taste C halten, Mausrad ändert Zoomstufe).",
			"zoom optifine fernglas fov lupe kamera komfort",
			() -> EssentialsConfig.get().smoothZoom,
			v -> { EssentialsConfig.get().smoothZoom = v; EssentialsConfig.get().save(); },
			() -> "Stärke: " + Math.round((1.0f - EssentialsConfig.get().zoomFactor) * 100) + "%",
			() -> {
				EssentialsConfig c = EssentialsConfig.get();
				c.zoomFactor = (c.zoomFactor <= 0.16f) ? 0.45f : Math.round((c.zoomFactor - 0.10f) * 100f) / 100f;
				c.save();
			}
		));

		MODULES.add(new ClientModule(
			"quick_commands",
			"Quick Commands",
			ClientModule.Category.UTILITY,
			"Schnellbefehle per Taste (z. B. /invsee {player}, /tpa, /spawn).",
			"invsee quickcmd commands befehle chat shortcut utility",
			() -> EssentialsConfig.get().quickCommandsEnabled,
			v -> { EssentialsConfig.get().quickCommandsEnabled = v; EssentialsConfig.get().save(); },
			null, null
		));

		// Silence unused warning
		if (cfg == null) {
			throw new IllegalStateException();
		}
	}

	private ModuleRegistry() {
	}

	public static List<ClientModule> all() {
		return Collections.unmodifiableList(MODULES);
	}

	public static List<ClientModule> filter(ClientModule.Category category, String query) {
		List<ClientModule> out = new ArrayList<>();
		for (ClientModule m : MODULES) {
			if (category != ClientModule.Category.ALL && m.category != category) {
				continue;
			}
			if (m.matchesSearch(query)) {
				out.add(m);
			}
		}
		return out;
	}
}
