package arisemod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.skeleton.Bogged;

import arisemod.shadow.ShadowRules;

/** Dispenser tidak boleh mencukur Bogged bayangan: jamurnya akan bisa dipanen berulang. */
@Mixin(Bogged.class)
abstract class BoggedMixin {
	@Inject(method = "readyForShearing", at = @At("HEAD"), cancellable = true)
	private void arise$notShearable(CallbackInfoReturnable<Boolean> cir) {
		if (ShadowRules.isShadow((Entity) (Object) this)) cir.setReturnValue(false);
	}
}
