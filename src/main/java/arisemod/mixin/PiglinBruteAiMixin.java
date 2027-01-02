package arisemod.mixin;

import com.llamalad7.mixinextras.sugar.Local;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.world.entity.monster.piglin.PiglinBrute;

import arisemod.shadow.ShadowRules;

/** Bayangan yang terluka tidak mengajak kawanannya ikut marah. */
@Mixin(targets = "net.minecraft.world.entity.monster.piglin.PiglinBruteAi")
abstract class PiglinBruteAiMixin {
	@Inject(method = "wasHurtBy", at = @At("HEAD"), cancellable = true)
	private static void arise$noHerdAnger(CallbackInfo ci, @Local(argsOnly = true) PiglinBrute body) {
		if (ShadowRules.isShadow(body)) ci.cancel();
	}
}
