package de.eganitto.essentials.mixin.client;

import de.eganitto.essentials.config.EssentialsConfig;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientLevel.ClientLevelData.class)
public class ClientLevelMixin {
	@Inject(method = "getDayTime", at = @At("RETURN"), cancellable = true)
	private void eganitto$overrideVisualTime(CallbackInfoReturnable<Long> cir) {
		EssentialsConfig cfg = EssentialsConfig.get();
		if (cfg.timeChanger && cfg.timePreset != null) {
			cir.setReturnValue(cfg.timePreset.ticks);
		}
	}
}
