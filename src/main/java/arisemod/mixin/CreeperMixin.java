package arisemod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.world.entity.monster.Creeper;

import arisemod.shadow.ShadowManager;
import arisemod.shadow.ShadowRules;

@Mixin(Creeper.class)
abstract class CreeperMixin {
	@Inject(method = "explodeCreeper", at = @At("HEAD"), cancellable = true)
	private void arise$safeExplosion(CallbackInfo ci) {
		Creeper self = (Creeper) (Object) this;
		if (ShadowRules.isShadow(self)) {
			ci.cancel();
			ShadowManager.explode(self);
		}
	}
}
