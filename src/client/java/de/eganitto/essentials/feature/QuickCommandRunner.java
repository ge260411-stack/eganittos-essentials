package de.eganitto.essentials.feature;

import de.eganitto.essentials.config.EssentialsConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

public final class QuickCommandRunner {
	private QuickCommandRunner() {
	}

	public static void executeIndex(int index) {
		EssentialsConfig cfg = EssentialsConfig.get();
		if (!cfg.quickCommandsEnabled) return;
		if (index < 0 || index >= cfg.quickCommands.size()) return;
		executeEntry(cfg.quickCommands.get(index));
	}

	public static void executeEntry(EssentialsConfig.QuickCommandEntry entry) {
		if (entry == null || !entry.enabled || entry.command == null || entry.command.isBlank()) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.getConnection() == null) return;

		String raw = entry.command.trim();
		if (raw.contains("{player}")) {
			String targetName = findCrosshairPlayerName(mc);
			if (targetName == null) {
				mc.player.displayClientMessage(Component.literal("§b[Eganitto] §cKein Spieler im Fadenkreuz für §f" + entry.label), true);
				return;
			}
			raw = raw.replace("{player}", targetName);
		}

		if (raw.startsWith("/")) {
			String cmd = raw.substring(1).trim();
			if (!cmd.isEmpty()) {
				mc.getConnection().sendCommand(cmd);
				mc.player.displayClientMessage(Component.literal("§b[Eganitto] §aAusgeführt: §f/" + cmd), true);
			}
		} else {
			mc.getConnection().sendChat(raw);
		}
	}

	private static String findCrosshairPlayerName(Minecraft mc) {
		Entity target = mc.crosshairPickEntity;
		if (target instanceof Player p && p != mc.player) {
			return p.getName().getString();
		}
		return null;
	}
}
