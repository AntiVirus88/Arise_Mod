package arisemod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import arisemod.ritual.RitualManager;
import arisemod.shadow.ShadowRules;

@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
	/** Model visual di client (id sangat negatif) tidak boleh menghalangi klik pemain. */
	@Inject(method = "isPickable", at = @At("HEAD"), cancellable = true, require = 0)
	private void arise$ghostNotPickable(CallbackInfoReturnable<Boolean> cir) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (self.getId() <= -1_000_000) cir.setReturnValue(false);
	}

	/** Golem dan villager tidak pernah memilih bayangan sebagai target. */
	@Inject(method = "canAttack(Lnet/minecraft/world/entity/LivingEntity;)Z", at = @At("HEAD"), cancellable = true, require = 0)
	private void arise$friendly(LivingEntity target, CallbackInfoReturnable<Boolean> cir) {
		if (ShadowRules.isShadow(target) && ShadowRules.ignoresShadows((LivingEntity) (Object) this)) cir.setReturnValue(false);
	}

	@Inject(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z",
			at = @At("HEAD"), cancellable = true)
	private void arise$allySafeEffects(MobEffectInstance effect, Entity source, CallbackInfoReturnable<Boolean> cir) {
		if (ShadowRules.blocksEffect((LivingEntity) (Object) this, effect, source)) cir.setReturnValue(false);
	}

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
