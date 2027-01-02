package arisemod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.hoglin.Hoglin;

import arisemod.shadow.ShadowRules;

/** Bayangan tidak pernah memulai zombifikasi; Hoglin liar tetap seperti vanilla. */
@Mixin(Hoglin.class)
abstract class HoglinMixin {
	/** Piglin liar tidak berburu Hoglin bayangan. */
	@Inject(method = "canBeHunted", at = @At("HEAD"), cancellable = true, require = 0)
	private void arise$notPrey(CallbackInfoReturnable<Boolean> cir) {
		if (ShadowRules.isShadow((Entity) (Object) this)) cir.setReturnValue(false);
	}

	@Inject(method = "isConverting", at = @At("HEAD"), cancellable = true)
	private void arise$keepSpecies(CallbackInfoReturnable<Boolean> cir) {
		if (ShadowRules.isShadow((Entity) (Object) this)) cir.setReturnValue(false);
	}
}
