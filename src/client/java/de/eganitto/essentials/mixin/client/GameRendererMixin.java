package de.eganitto.essentials.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import de.eganitto.essentials.config.EssentialsConfig;
import de.eganitto.essentials.feature.ZoomController;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
	@Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
	private void eganitto$applySmoothZoom(Camera camera, float partialTick, boolean useFovSetting, CallbackInfoReturnable<Float> cir) {
		float base = cir.getReturnValue();
		float modified = ZoomController.modifyFov(base);
		if (modified != base) {
			cir.setReturnValue(modified);
		}
	}

	@Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true)
	private void eganitto$cancelHurtCam(PoseStack poseStack, float partialTick, CallbackInfo ci) {
		if (EssentialsConfig.get().noHurtCam) {
			ci.cancel();
		}
	}
}
