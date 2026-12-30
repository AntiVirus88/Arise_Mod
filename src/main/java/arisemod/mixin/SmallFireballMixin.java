package arisemod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.world.entity.projectile.hurtingprojectile.SmallFireball;

import arisemod.shadow.ShadowRules;

/** Fireball bayangan tidak menyalakan api atau TNT: dunia tetap utuh. */
@Mixin(SmallFireball.class)
abstract class SmallFireballMixin {
	@Inject(method = "onHitBlock", at = @At("HEAD"), cancellable = true)
	private void arise$noFire(CallbackInfo ci) {
		if (ShadowRules.isShadow(((SmallFireball) (Object) this).getOwner())) ci.cancel();
	}
}
