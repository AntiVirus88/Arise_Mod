package arisemod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Enderman;

import arisemod.shadow.ShadowRules;

/** Enderman bayangan tidak berteleportasi sembarangan menjauhi pemiliknya. */
@Mixin(Enderman.class)
abstract class EndermanMixin {
	@Inject(method = "teleport", at = @At("HEAD"), cancellable = true, require = 0)
	private void arise$stay(CallbackInfoReturnable<Boolean> cir) {
		if (ShadowRules.isShadow((Entity) (Object) this)) cir.setReturnValue(false);
	}
}
