package arisemod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;

import arisemod.shadow.ShadowRules;

/** Mencegah konversi (drowned, stray) yang akan membuat mob biasa permanen. */
@Mixin(Mob.class)
abstract class MobMixin {
	@Inject(method = "convertTo(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/entity/ConversionParams;Lnet/minecraft/world/entity/EntitySpawnReason;Lnet/minecraft/world/entity/ConversionParams$AfterConversion;)Lnet/minecraft/world/entity/Mob;", at = @At("HEAD"), cancellable = true)
	private void arise$noConversion(EntityType<?> type, ConversionParams params, EntitySpawnReason reason,
			ConversionParams.AfterConversion<?> after, CallbackInfoReturnable<Mob> cir) {
		if (ShadowRules.isShadow((Mob) (Object) this)) cir.setReturnValue(null);
	}

	/** Iron Golem juga menetapkan target saat tersenggol, tanpa lewat canAttack. */
	@Inject(method = "setTarget", at = @At("HEAD"), cancellable = true)
	private void arise$noFriendlyTarget(LivingEntity target, CallbackInfo ci) {
		Mob self = (Mob) (Object) this;
		if (ShadowRules.isShadow(target) && ShadowRules.ignoresShadows(self)) ci.cancel();
		// Apa pun AI spesiesnya, bayangan tidak pernah menarget pemain atau sekutu.
		if (ShadowRules.isShadow(self) && (target instanceof Player || ShadowRules.isShadow(target))) ci.cancel();
	}
}
