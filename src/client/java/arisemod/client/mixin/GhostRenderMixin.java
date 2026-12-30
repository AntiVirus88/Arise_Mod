package arisemod.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.LivingEntity;

import arisemod.client.render.GhostRegistry;
import arisemod.shadow.ShadowRules;

/**
 * Menggelapkan dan menembuspandangkan model vanilla untuk bayangan.
 * Murni kosmetik, jadi require = 0: jika signature berubah, game tetap jalan.
 */
@Mixin(LivingEntityRenderer.class)
abstract class GhostRenderMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
			at = @At("TAIL"), require = 0)
	private void arise$extract(LivingEntity entity, LivingEntityRenderState state, float partial, CallbackInfo ci) {
		Integer tint = GhostRegistry.TINTS.get(entity.getId());
		if (tint == null && ShadowRules.isShadow(entity)) tint = GhostRegistry.SHADOW_TINT;
		state.setData(GhostRegistry.TINT, tint); // selalu ditulis karena state dipakai ulang
	}

	@Inject(method = "getModelTint(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;)I",
			at = @At("RETURN"), cancellable = true, require = 0)
	private void arise$tint(LivingEntityRenderState state, CallbackInfoReturnable<Integer> cir) {
		Integer tint = state.getData(GhostRegistry.TINT);
		if (tint != null) cir.setReturnValue(ARGB.multiply(cir.getReturnValueI(), tint));
	}

	@ModifyVariable(method = "getRenderType", at = @At("HEAD"), argsOnly = true, ordinal = 1, require = 0)
	private boolean arise$translucent(boolean forceTransparent, LivingEntityRenderState state) {
		Integer tint = state.getData(GhostRegistry.TINT);
		return forceTransparent || (tint != null && (tint >>> 24) < 0xFF);
	}
}
