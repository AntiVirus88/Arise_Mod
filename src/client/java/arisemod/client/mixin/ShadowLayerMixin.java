package arisemod.client.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.vertex.PoseStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

import arisemod.client.render.GhostRegistry;
import arisemod.client.render.ShadowEyesLayer;

/**
 * Lapisan vanilla yang tidak ikut digelapkan (lapisan luar Drowned, pakaian Stray
 * dan villager, mata merah/ungu) tidak digambar untuk bayangan.
 */
@Mixin(LivingEntityRenderer.class)
abstract class ShadowLayerMixin {
	@WrapWithCondition(method = "submit", require = 0, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/entity/layers/RenderLayer;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/EntityRenderState;FF)V"))
	private boolean arise$skipBrightLayers(RenderLayer<?, ?> layer, PoseStack pose, SubmitNodeCollector collector,
			int light, EntityRenderState state, float yRot, float xRot) {
		if (state.getData(GhostRegistry.TINT) == null || layer instanceof ShadowEyesLayer) return true;
		String name = layer.getClass().getSimpleName();
		return !(name.equals("DrownedOuterLayer") || name.equals("SkeletonClothingLayer")
				|| name.equals("VillagerProfessionLayer") || name.contains("Eyes"));
	}
}
