package arisemod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.zombie.ZombifiedPiglin;

import arisemod.shadow.ShadowRules;

/** Bayangan tidak mengajak Zombified Piglin lain ikut marah. */
@Mixin(ZombifiedPiglin.class)
abstract class ZombifiedPiglinMixin {
	@Inject(method = "maybeAlertOthers", at = @At("HEAD"), cancellable = true)
	private void arise$noAlert(CallbackInfo ci) {
		if (ShadowRules.isShadow((Entity) (Object) this)) ci.cancel();
	}
}
