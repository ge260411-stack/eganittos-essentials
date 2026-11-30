package de.eganitto.essentials.feature;

import de.eganitto.essentials.EganittosEssentialsClient;
import de.eganitto.essentials.config.EssentialsConfig;
import net.minecraft.client.Minecraft;

public final class ZoomController {
	private static float currentMultiplier = 1.0f;
	private static float dynamicFactor = 0.28f;
	private static boolean wasZooming = false;

	private ZoomController() {
	}

	public static boolean isZooming() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.screen != null || mc.player == null) return false;
		if (!EssentialsConfig.get().smoothZoom) return false;
		return EganittosEssentialsClient.getZoomKey() != null && EganittosEssentialsClient.getZoomKey().isDown();
	}

	public static void tick() {
		boolean zooming = isZooming();
		if (zooming && !wasZooming) {
			dynamicFactor = EssentialsConfig.get().zoomFactor;
		}
		wasZooming = zooming;

		float target = zooming ? dynamicFactor : 1.0f;
		currentMultiplier += (target - currentMultiplier) * 0.35f;
		if (Math.abs(target - currentMultiplier) < 0.002f) {
			currentMultiplier = target;
		}
	}

	public static float modifyFov(float baseFov) {
		if (!EssentialsConfig.get().smoothZoom && currentMultiplier >= 0.999f) {
			return baseFov;
		}
		return baseFov * currentMultiplier;
	}

	public static boolean handleMouseScroll(double scrollY) {
		if (!isZooming()) return false;
		float step = (scrollY > 0) ? -0.04f : 0.04f;
		dynamicFactor = Math.max(0.08f, Math.min(0.65f, dynamicFactor + step));
		return true;
	}
}
