package arisemod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.sensing.VillagerHostilesSensor;

import arisemod.shadow.ShadowRules;

/** Villager tidak menganggap bayangan sebagai ancaman, jadi tidak panik. */
@Mixin(VillagerHostilesSensor.class)
abstract class VillagerSensorMixin {
	@Inject(method = "isHostile", at = @At("HEAD"), cancellable = true)
	private void arise$calm(LivingEntity entity, CallbackInfoReturnable<Boolean> cir) {
		if (ShadowRules.isShadow(entity)) cir.setReturnValue(false);
	}
}
