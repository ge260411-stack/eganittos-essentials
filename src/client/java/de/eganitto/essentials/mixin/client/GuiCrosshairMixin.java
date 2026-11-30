package de.eganitto.essentials.mixin.client;

import de.eganitto.essentials.config.EssentialsConfig;
import de.eganitto.essentials.feature.HudRenderer;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public class GuiCrosshairMixin {
	@Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
	private void eganitto$renderCustomCrosshair(GuiGraphics guiGraphics, DeltaTracker deltaTracker, CallbackInfo ci) {
		if (EssentialsConfig.get().customCrosshair) {
			HudRenderer.renderCustomCrosshair(guiGraphics);
			ci.cancel();
		}
	}
}
