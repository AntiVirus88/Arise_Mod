package arisemod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

import arisemod.ritual.RitualManager;
import arisemod.shadow.ShadowRules;

@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
	@Inject(method = "dropAllDeathLoot", at = @At("HEAD"), cancellable = true)
	private void arise$beforeLoot(ServerLevel level, DamageSource source, CallbackInfo ci) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (ShadowRules.isShadow(self)) {
			ci.cancel(); // tanpa loot dan XP
			return;
		}
		RitualManager.beginCapture(self, level, source);
	}

	@Inject(method = "dropAllDeathLoot", at = @At("TAIL"))
	private void arise$afterLoot(ServerLevel level, DamageSource source, CallbackInfo ci) {
		RitualManager.endCapture((LivingEntity) (Object) this, level);
	}
}
