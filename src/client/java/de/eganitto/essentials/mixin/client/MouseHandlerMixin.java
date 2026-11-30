package de.eganitto.essentials.mixin.client;

import de.eganitto.essentials.feature.CpsTracker;
import de.eganitto.essentials.feature.ZoomController;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public class MouseHandlerMixin {
	@Inject(method = "onButton", at = @At("HEAD"))
	private void eganitto$trackCps(long window, MouseButtonInfo buttonInfo, int action, CallbackInfo ci) {
		if (action != GLFW.GLFW_PRESS) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.screen != null) return;
		if (buttonInfo.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
			CpsTracker.recordLeftClick();
		} else if (buttonInfo.button() == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
			CpsTracker.recordRightClick();
		}
	}

	@Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
	private void eganitto$scrollZoom(long window, double horizontal, double vertical, CallbackInfo ci) {
		if (ZoomController.handleMouseScroll(vertical)) {
			ci.cancel();
		}
	}
}
