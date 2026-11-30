package de.eganitto.essentials;

import com.mojang.blaze3d.platform.InputConstants;
import de.eganitto.essentials.config.EssentialsConfig;
import de.eganitto.essentials.feature.HudRenderer;
import de.eganitto.essentials.feature.QuickCommandRunner;
import de.eganitto.essentials.feature.ZoomController;
import de.eganitto.essentials.gui.EssentialsMenuScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EganittosEssentialsClient implements ClientModInitializer {
	public static final String MOD_ID = "eganittos_essentials";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static KeyMapping openMenuKey;
	private static KeyMapping toggleSprintKey;
	private static KeyMapping zoomKey;
	private static KeyMapping fullbrightKey;
	private static final KeyMapping[] quickCmdKeys = new KeyMapping[4];

	private static boolean pendingOpenMenu = false;

	public static KeyMapping getOpenMenuKey() {
		return openMenuKey;
	}

	public static KeyMapping getToggleSprintKey() {
		return toggleSprintKey;
	}

	public static KeyMapping getZoomKey() {
		return zoomKey;
	}

	public static KeyMapping getFullbrightKey() {
		return fullbrightKey;
	}

	public static KeyMapping[] getQuickCmdKeys() {
		return quickCmdKeys;
	}

	public static void requestOpenMenu() {
		pendingOpenMenu = true;
	}

	@Override
	public void onInitializeClient() {
		EssentialsConfig.get();

		KeyMapping.Category keyCategory = KeyMapping.Category.register(
			Identifier.fromNamespaceAndPath(MOD_ID, "main")
		);

		openMenuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.eganittos_essentials.open_menu",
			InputConstants.Type.KEYSYM,
			GLFW.GLFW_KEY_RIGHT_SHIFT,
			keyCategory
		));

		toggleSprintKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.eganittos_essentials.toggle_sprint",
			InputConstants.Type.KEYSYM,
			GLFW.GLFW_KEY_I,
			keyCategory
		));

		zoomKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.eganittos_essentials.zoom",
			InputConstants.Type.KEYSYM,
			GLFW.GLFW_KEY_C,
			keyCategory
		));

		fullbrightKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.eganittos_essentials.fullbright",
			InputConstants.Type.KEYSYM,
			GLFW.GLFW_KEY_G,
			keyCategory
		));

		int unbound = InputConstants.UNKNOWN.getValue();
		for (int i = 0; i < 4; i++) {
			quickCmdKeys[i] = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.eganittos_essentials.quick_cmd_" + (i + 1),
				InputConstants.Type.KEYSYM,
				unbound,
				keyCategory
			));
		}

		// Register HUD overlay
		HudElementRegistry.addLast(
			Identifier.fromNamespaceAndPath(MOD_ID, "essentials_hud"),
			HudRenderer::renderAll
		);

		// Register client fallback commands /eganitto and /ee
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
			dispatcher.register(ClientCommandManager.literal("eganitto").executes(ctx -> {
				requestOpenMenu();
				return 1;
			}));
			dispatcher.register(ClientCommandManager.literal("ee").executes(ctx -> {
				requestOpenMenu();
				return 1;
			}));
		});

		// Main client tick loop
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (pendingOpenMenu) {
				pendingOpenMenu = false;
				mc.setScreen(new EssentialsMenuScreen(mc.screen));
			}

			ZoomController.tick();
			HudRenderer.tickTargetTracker();

			if (mc.player == null) return;

			while (openMenuKey.consumeClick()) {
				if (mc.screen == null) {
					mc.setScreen(new EssentialsMenuScreen(null));
				}
			}

			while (toggleSprintKey.consumeClick()) {
				EssentialsConfig cfg = EssentialsConfig.get();
				cfg.toggleSprint = true;
				cfg.sprintToggled = !cfg.sprintToggled;
				cfg.save();
				mc.player.displayClientMessage(Component.literal(
					"§b[Eganitto] §fToggle Sprint: " + (cfg.sprintToggled ? "§aAN" : "§cAUS")
				), true);
			}

			while (fullbrightKey.consumeClick()) {
				EssentialsConfig cfg = EssentialsConfig.get();
				cfg.fullbright = !cfg.fullbright;
				cfg.save();
				mc.player.displayClientMessage(Component.literal(
					"§b[Eganitto] §fFullbright: " + (cfg.fullbright ? "§aAN" : "§cAUS")
				), true);
			}

			for (int i = 0; i < quickCmdKeys.length; i++) {
				while (quickCmdKeys[i].consumeClick()) {
					QuickCommandRunner.executeIndex(i);
				}
			}

			// Apply Toggle Sprint smoothly when moving forward
			EssentialsConfig cfg = EssentialsConfig.get();
			if (cfg.toggleSprint && cfg.sprintToggled && mc.screen == null) {
				if (mc.options.keyUp.isDown() && !mc.player.isShiftKeyDown() && !mc.player.isUsingItem()) {
					mc.player.setSprinting(true);
				}
			}
		});

		LOGGER.info("Eganitto's Essentials erfolgreich initialisiert!");
	}
}
