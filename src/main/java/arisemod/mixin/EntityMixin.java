package arisemod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.entity.Entity;

import arisemod.shadow.ShadowRules;

/** Bayangan tidak pernah ditulis ke chunk, tidak lewat portal, dan tidak terbakar. */
@Mixin(Entity.class)
abstract class EntityMixin {
	@Inject(method = "shouldBeSaved", at = @At("HEAD"), cancellable = true)
	private void arise$neverSave(CallbackInfoReturnable<Boolean> cir) {
		if (ShadowRules.isShadow((Entity) (Object) this)) cir.setReturnValue(false);
	}

	@Inject(method = "canUsePortal", at = @At("HEAD"), cancellable = true)
	private void arise$noPortal(boolean ignorePassenger, CallbackInfoReturnable<Boolean> cir) {
		if (ShadowRules.isShadow((Entity) (Object) this)) cir.setReturnValue(false);
	}

	@Inject(method = "fireImmune", at = @At("HEAD"), cancellable = true)
	private void arise$fireImmune(CallbackInfoReturnable<Boolean> cir) {
		if (ShadowRules.isShadow((Entity) (Object) this)) cir.setReturnValue(true);
	}
}
