package arisemod.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.renderer.entity.CreeperRenderer;
import net.minecraft.client.renderer.entity.state.CreeperRenderState;
import net.minecraft.world.entity.monster.Creeper;

import arisemod.Arise;

/** Creeper bayangan bermuatan memakai aura petir vanilla. */
@Mixin(CreeperRenderer.class)
abstract class CreeperChargeMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/monster/Creeper;Lnet/minecraft/client/renderer/entity/state/CreeperRenderState;F)V",
			at = @At("TAIL"), require = 0)
	private void arise$charged(Creeper creeper, CreeperRenderState state, float partial, CallbackInfo ci) {
		if (creeper.getAttached(Arise.POWERED) != null) state.isPowered = true;
	}
}
