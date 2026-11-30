package de.eganitto.essentials.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import de.eganitto.essentials.config.EssentialsConfig;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ScreenEffectRenderer.class)
public class ScreenEffectRendererMixin {
	@Inject(method = "renderFire", at = @At("HEAD"))
	private static void eganitto$pushLowFire(PoseStack poseStack, MultiBufferSource bufferSource, TextureAtlasSprite sprite, CallbackInfo ci) {
		EssentialsConfig cfg = EssentialsConfig.get();
		if (cfg.lowFire && cfg.lowFireOffset > 0.0f) {
			poseStack.pushPose();
			poseStack.translate(0.0f, -cfg.lowFireOffset, 0.0f);
		}
	}

	@Inject(method = "renderFire", at = @At("RETURN"))
	private static void eganitto$popLowFire(PoseStack poseStack, MultiBufferSource bufferSource, TextureAtlasSprite sprite, CallbackInfo ci) {
		EssentialsConfig cfg = EssentialsConfig.get();
		if (cfg.lowFire && cfg.lowFireOffset > 0.0f) {
			poseStack.popPose();
		}
	}
}
