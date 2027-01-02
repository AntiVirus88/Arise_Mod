package arisemod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;

import arisemod.shadow.ShadowRules;

/** Bayangan tidak pernah memulai zombifikasi; AbstractPiglin liar tetap seperti vanilla. */
@Mixin(AbstractPiglin.class)
abstract class AbstractPiglinMixin {
	@Inject(method = "isConverting", at = @At("HEAD"), cancellable = true)
	private void arise$keepSpecies(CallbackInfoReturnable<Boolean> cir) {
		if (ShadowRules.isShadow((Entity) (Object) this)) cir.setReturnValue(false);
	}
}
