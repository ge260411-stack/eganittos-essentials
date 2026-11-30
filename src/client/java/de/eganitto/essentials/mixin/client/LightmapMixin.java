package de.eganitto.essentials.mixin.client;

import de.eganitto.essentials.config.EssentialsConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LightTexture.class)
public class LightmapMixin {
	@Shadow
	@Final
	private Minecraft minecraft;

	@Redirect(
		method = "updateLightTexture",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/OptionInstance;get()Ljava/lang/Object;")
	)
	private Object eganitto$overrideGamma(OptionInstance<?> instance) {
		if (instance == this.minecraft.options.gamma() && EssentialsConfig.get().fullbright) {
			return 15.0;
		}
		return instance.get();
	}
}
