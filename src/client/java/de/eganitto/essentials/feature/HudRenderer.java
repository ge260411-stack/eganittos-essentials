package de.eganitto.essentials.feature;

import de.eganitto.essentials.config.EssentialsConfig;
import de.eganitto.essentials.gui.UiTheme;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Direction;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public final class HudRenderer {
	private static final DateTimeFormatter CLOCK_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");
	private static LivingEntity lastTarget = null;
	private static long lastTargetSeenMs = 0L;

	private HudRenderer() {
	}

	public static void tickTargetTracker() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) {
			lastTarget = null;
			return;
		}
		Entity picked = mc.crosshairPickEntity;
		if (picked instanceof LivingEntity living && living.isAlive() && living != mc.player) {
			lastTarget = living;
			lastTargetSeenMs = System.currentTimeMillis();
		} else if (lastTarget != null) {
			if (!lastTarget.isAlive() || System.currentTimeMillis() - lastTargetSeenMs > 3000L) {
				lastTarget = null;
			}
		}
	}

	public static void renderAll(GuiGraphics g, DeltaTracker deltaTracker) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.options.hideGui) return;
		renderAllWidgets(g, false);
	}

	public static void renderAllWidgets(GuiGraphics g, boolean previewMode) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null) return;
		EssentialsConfig cfg = EssentialsConfig.get();
		Font font = mc.font;

		if (cfg.fpsPingHud || previewMode) {
			renderFpsPing(g, font, cfg.fpsPingPos.x, cfg.fpsPingPos.y, mc, player);
		}
		if (cfg.coordsHud || previewMode) {
			renderCoords(g, font, cfg.coordsPos.x, cfg.coordsPos.y, player);
		}
		if (cfg.keystrokesHud || previewMode) {
			renderKeystrokes(g, font, cfg.keystrokesPos.x, cfg.keystrokesPos.y, mc);
		}
		if (cfg.armorHud || previewMode) {
			renderArmor(g, font, cfg.armorPos.x, cfg.armorPos.y, player);
		}
		if (cfg.potionsHud || previewMode) {
			renderPotions(g, font, cfg.potionsPos.x, cfg.potionsPos.y, player, previewMode);
		}
		if (cfg.clockHud || previewMode) {
			renderClock(g, font, cfg.clockPos.x, cfg.clockPos.y, player);
		}
		if (cfg.targetHud || previewMode) {
			renderTargetHud(g, font, cfg.targetPos.x, cfg.targetPos.y, player, previewMode);
		}
	}

	public static void renderCustomCrosshair(GuiGraphics g) {
		EssentialsConfig cfg = EssentialsConfig.get();
		Minecraft mc = Minecraft.getInstance();
		int cx = mc.getWindow().getGuiScaledWidth() / 2;
		int cy = mc.getWindow().getGuiScaledHeight() / 2;
		int color = cfg.crosshairColor;
		int size = cfg.crosshairSize;
		int gap = cfg.crosshairGap;
		if (cfg.crosshairStyle == EssentialsConfig.CrosshairStyle.DYNAMIC && mc.player != null) {
			float cd = mc.player.getAttackStrengthScale(0.0f);
			gap += Math.round((1.0f - cd) * 4.0f);
		}

		switch (cfg.crosshairStyle) {
			case DOT -> {
				g.fill(cx - 2, cy - 2, cx + 2, cy + 2, 0xAA000000);
				g.fill(cx - 1, cy - 1, cx + 1, cy + 1, color);
			}
			case CIRCLE -> {
				int r = Math.max(3, size);
				for (int deg = 0; deg < 360; deg += 15) {
					double rad = Math.toRadians(deg);
					int px = cx + (int) Math.round(Math.cos(rad) * r);
					int py = cy + (int) Math.round(Math.sin(rad) * r);
					g.fill(px, py, px + 1, py + 1, color);
				}
				g.fill(cx, cy, cx + 1, cy + 1, color);
			}
			case CROSS, PLUS_DOT, DYNAMIC -> {
				// Top, bottom, left, right arms with subtle dark outline
				drawCrosshairBar(g, cx, cy - gap - size, cx + 1, cy - gap, color);
				drawCrosshairBar(g, cx, cy + gap + 1, cx + 1, cy + gap + 1 + size, color);
				drawCrosshairBar(g, cx - gap - size, cy, cx - gap, cy + 1, color);
				drawCrosshairBar(g, cx + gap + 1, cy, cx + gap + 1 + size, cy + 1, color);
				if (cfg.crosshairStyle == EssentialsConfig.CrosshairStyle.PLUS_DOT) {
					g.fill(cx, cy, cx + 1, cy + 1, color);
				}
			}
		}
	}

	private static void drawCrosshairBar(GuiGraphics g, int x1, int y1, int x2, int y2, int color) {
		g.fill(x1 - 1, y1 - 1, x2 + 1, y2 + 1, 0x88000000);
		g.fill(x1, y1, x2, y2, color);
	}

	private static void drawHudBox(GuiGraphics g, int x, int y, int w, int h) {
		EssentialsConfig cfg = EssentialsConfig.get();
		if (!cfg.hudBackground) return;
		g.fill(x, y, x + w, y + h, 0x990D111B);
		g.fill(x, y, x + 2, y + h, UiTheme.accent());
		g.fill(x, y, x + w, y + 1, 0x44FFFFFF);
		g.fill(x, y + h - 1, x + w, y + h, 0x55000000);
	}

	public static int[] getFpsPingSize(Font font, Minecraft mc, LocalPlayer player) {
		String text = buildFpsPingText(mc, player);
		return new int[]{font.width(text) + 12, 18};
	}

	private static String buildFpsPingText(Minecraft mc, LocalPlayer player) {
		int fps = mc.getFps();
		int ping = 0;
		if (mc.getConnection() != null) {
			PlayerInfo info = mc.getConnection().getPlayerInfo(player.getUUID());
			if (info != null) ping = info.getLatency();
		}
		String sprintTag = (EssentialsConfig.get().toggleSprint && EssentialsConfig.get().sprintToggled) ? " §8| §bSPRINT" : "";
		return "§f" + fps + " §7FPS §8| §f" + ping + " §7ms" + sprintTag;
	}

	private static void renderFpsPing(GuiGraphics g, Font font, int x, int y, Minecraft mc, LocalPlayer player) {
		String text = buildFpsPingText(mc, player);
		int w = font.width(text) + 12;
		drawHudBox(g, x, y, w, 18);
		g.drawString(font, text, x + 6, y + 5, 0xFFFFFFFF, EssentialsConfig.get().hudShadow);
	}

	public static int[] getCoordsSize(Font font, LocalPlayer player) {
		List<String> lines = buildCoordsLines(player);
		int maxW = 0;
		for (String l : lines) maxW = Math.max(maxW, font.width(l));
		return new int[]{maxW + 12, lines.size() * 10 + 8};
	}

	private static List<String> buildCoordsLines(LocalPlayer player) {
		List<String> lines = new ArrayList<>();
		int bx = player.getBlockX();
		int by = player.getBlockY();
		int bz = player.getBlockZ();
		Direction dir = player.getDirection();
		String facing = switch (dir) {
			case NORTH -> "N (-Z)";
			case SOUTH -> "S (+Z)";
			case EAST -> "O (+X)";
			case WEST -> "W (-X)";
			default -> dir.getName();
		};
		lines.add("§bXYZ §f" + bx + " §7/ §f" + by + " §7/ §f" + bz + " §8[" + facing + "]");

		if (player.level().dimension() == Level.NETHER) {
			lines.add("§6Overworld §7" + (bx * 8) + ", " + (bz * 8));
		} else if (player.level().dimension() == Level.OVERWORLD) {
			lines.add("§cNether §7" + (bx / 8) + ", " + (bz / 8));
		}

		String biome = player.level().getBiome(player.blockPosition())
			.unwrapKey()
			.map(k -> k.identifier().getPath().replace('_', ' '))
			.orElse("unbekannt");
		lines.add("§7Biom: §f" + capitalize(biome));
		return lines;
	}

	private static void renderCoords(GuiGraphics g, Font font, int x, int y, LocalPlayer player) {
		List<String> lines = buildCoordsLines(player);
		int maxW = 0;
		for (String l : lines) maxW = Math.max(maxW, font.width(l));
		int w = maxW + 12;
		int h = lines.size() * 10 + 8;
		drawHudBox(g, x, y, w, h);
		int dy = y + 4;
		for (String line : lines) {
			g.drawString(font, line, x + 6, dy, 0xFFFFFFFF, EssentialsConfig.get().hudShadow);
			dy += 10;
		}
	}

	public static int[] getKeystrokesSize() {
		return new int[]{76, 76};
	}

	private static void renderKeystrokes(GuiGraphics g, Font font, int x, int y, Minecraft mc) {
		int k = 24;
		int gap = 2;
		drawKeyTile(g, font, x + k + gap, y, k, k, "W", mc.options.keyUp.isDown());
		drawKeyTile(g, font, x, y + k + gap, k, k, "A", mc.options.keyLeft.isDown());
		drawKeyTile(g, font, x + k + gap, y + k + gap, k, k, "S", mc.options.keyDown.isDown());
		drawKeyTile(g, font, x + (k + gap) * 2, y + k + gap, k, k, "D", mc.options.keyRight.isDown());

		int mouseY = y + (k + gap) * 2;
		int halfW = (k * 3 + gap * 2 - gap) / 2;
		drawKeyTile(g, font, x, mouseY, halfW, 16, "L " + CpsTracker.getLeftCps(), mc.options.keyAttack.isDown());
		drawKeyTile(g, font, x + halfW + gap, mouseY, halfW, 16, "R " + CpsTracker.getRightCps(), mc.options.keyUse.isDown());

		int spaceY = mouseY + 18;
		drawKeyTile(g, font, x, spaceY, k * 3 + gap * 2, 12, "───", mc.options.keyJump.isDown());
	}

	private static void drawKeyTile(GuiGraphics g, Font font, int x, int y, int w, int h, String label, boolean pressed) {
		int bg = pressed ? UiTheme.withAlpha(UiTheme.accent(), 220) : 0x990D111B;
		int border = pressed ? UiTheme.accent() : 0x553B4A6B;
		int textCol = pressed ? 0xFF0A0F1A : 0xFFF3F6FF;
		g.fill(x, y, x + w, y + h, bg);
		g.fill(x, y, x + w, y + 1, border);
		g.fill(x, y + h - 1, x + w, y + h, border);
		g.fill(x, y, x + 1, y + h, border);
		g.fill(x + w - 1, y, x + w, y + h, border);
		int tw = font.width(label);
		g.drawString(font, label, x + (w - tw) / 2, y + (h - 8) / 2, textCol, !pressed);
	}

	public static int[] getArmorSize() {
		return new int[]{118, 28};
	}

	private static void renderArmor(GuiGraphics g, Font font, int x, int y, LocalPlayer player) {
		ItemStack[] stacks = new ItemStack[]{
			player.getItemBySlot(EquipmentSlot.HEAD),
			player.getItemBySlot(EquipmentSlot.CHEST),
			player.getItemBySlot(EquipmentSlot.LEGS),
			player.getItemBySlot(EquipmentSlot.FEET),
			player.getMainHandItem()
		};
		drawHudBox(g, x, y, 118, 28);
		int ix = x + 6;
		for (ItemStack stack : stacks) {
			if (!stack.isEmpty()) {
				g.renderItem(stack, ix, y + 3);
				if (stack.isDamageableItem()) {
					int max = stack.getMaxDamage();
					int rem = Math.max(0, max - stack.getDamageValue());
					int pct = Math.round((rem * 100f) / Math.max(1, max));
					int col = pct > 50 ? 0xFF22C55E : (pct > 20 ? 0xFFFACC15 : 0xFFEF4444);
					String txt = pct + "%";
					g.drawString(font, txt, ix, y + 19, col, true);
				}
			}
			ix += 22;
		}
	}

	public static int[] getPotionsSize(Font font, LocalPlayer player, boolean preview) {
		Collection<MobEffectInstance> effects = player.getActiveEffects();
		if (effects.isEmpty() && !preview) return new int[]{96, 18};
		int count = Math.max(1, effects.size());
		return new int[]{126, count * 11 + 8};
	}

	private static void renderPotions(GuiGraphics g, Font font, int x, int y, LocalPlayer player, boolean preview) {
		Collection<MobEffectInstance> effects = player.getActiveEffects();
		if (effects.isEmpty() && !preview) return;
		List<String> lines = new ArrayList<>();
		if (effects.isEmpty()) {
			lines.add("§bGeschwindigkeit II §702:45");
		} else {
			for (MobEffectInstance inst : effects) {
				String name = inst.getEffect().value().getDisplayName().getString();
				int amp = inst.getAmplifier() + 1;
				int sec = inst.getDuration() / 20;
				String time = inst.isInfiniteDuration() ? "∞" : String.format("%02d:%02d", sec / 60, sec % 60);
				lines.add("§f" + name + (amp > 1 ? " " + amp : "") + " §b" + time);
			}
		}
		int maxW = 0;
		for (String l : lines) maxW = Math.max(maxW, font.width(l));
		int w = Math.max(100, maxW + 12);
		int h = lines.size() * 11 + 8;
		drawHudBox(g, x, y, w, h);
		int dy = y + 4;
		for (String line : lines) {
			g.drawString(font, line, x + 6, dy, 0xFFFFFFFF, EssentialsConfig.get().hudShadow);
			dy += 11;
		}
	}

	public static int[] getClockSize(Font font) {
		return new int[]{118, 18};
	}

	private static void renderClock(GuiGraphics g, Font font, int x, int y, LocalPlayer player) {
		String realTime = LocalTime.now().format(CLOCK_FMT);
		long dayTime = player.level().getDayTime() % 24000L;
		String icon = (dayTime >= 0 && dayTime < 12500) ? "§e☀" : "§9☽";
		String text = icon + " §f" + realTime + " §8| §7Tag " + (player.level().getDayTime() / 24000L);
		int w = font.width(text) + 12;
		drawHudBox(g, x, y, w, 18);
		g.drawString(font, text, x + 6, y + 5, 0xFFFFFFFF, EssentialsConfig.get().hudShadow);
	}

	public static int[] getTargetSize() {
		return new int[]{142, 34};
	}

	private static void renderTargetHud(GuiGraphics g, Font font, int x, int y, LocalPlayer player, boolean preview) {
		LivingEntity target = lastTarget;
		if (target == null && !preview) return;

		String name = (target != null) ? target.getName().getString() : player.getName().getString();
		float hp = (target != null) ? target.getHealth() : player.getHealth();
		float maxHp = (target != null) ? target.getMaxHealth() : player.getMaxHealth();
		float ratio = Math.max(0f, Math.min(1f, hp / Math.max(1f, maxHp)));

		int w = 142;
		int h = 34;
		drawHudBox(g, x, y, w, h);
		g.drawString(font, "§f" + truncate(name, 16), x + 7, y + 5, 0xFFFFFFFF, true);
		String hpTxt = String.format("§c❤ %.1f", hp);
		g.drawString(font, hpTxt, x + w - font.width(hpTxt) - 6, y + 5, 0xFFFFFFFF, true);

		int barX = x + 7;
		int barY = y + 20;
		int barW = w - 14;
		int barH = 7;
		g.fill(barX, barY, barX + barW, barY + barH, 0xAA1E293B);
		int fillW = Math.round(barW * ratio);
		int barColor = ratio > 0.5f ? UiTheme.accent() : (ratio > 0.25f ? 0xFFFACC15 : 0xFFEF4444);
		if (fillW > 0) {
			g.fill(barX, barY, barX + fillW, barY + barH, barColor);
		}
	}

	private static String capitalize(String s) {
		if (s == null || s.isEmpty()) return "";
		return Character.toUpperCase(s.charAt(0)) + s.substring(1);
	}

	private static String truncate(String s, int max) {
		if (s.length() <= max) return s;
		return s.substring(0, max - 1) + "…";
	}
}
