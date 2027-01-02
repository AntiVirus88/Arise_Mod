package arisemod.client.render;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;

import arisemod.Arise;
import arisemod.data.ShadowType;
import arisemod.shadow.ShadowFactory;

/** Mata biru menyala (tidak terpengaruh cahaya) untuk mob yang menjadi bayangan. */
public final class ShadowEyesLayer extends RenderLayer<LivingEntityRenderState, EntityModel<LivingEntityRenderState>> {
	private final Identifier adult;
	private final Identifier baby;

	private ShadowEyesLayer(RenderLayerParent<LivingEntityRenderState, EntityModel<LivingEntityRenderState>> parent, ShadowType type) {
		super(parent);
		this.adult = texture(type.id);
		// Versi baby dua tipe ini punya posisi mata berbeda.
		this.baby = switch (type) {
			case ZOMBIE_VILLAGER, ZOMBIFIED_PIGLIN -> texture(type.id + "_baby");
			// Model baby-nya punya tata letak lain; mata tidak digambar daripada salah tempat.
			case PIGLIN, HOGLIN, ZOGLIN -> null;
			default -> this.adult;
		};
	}

	private static Identifier texture(String name) {
		return Arise.id("textures/entity/eyes/" + name + ".png");
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	public static void register() {
		LivingEntityRenderLayerRegistrationCallback.EVENT.register((entityType, renderer, helper, context) -> {
			for (ShadowType type : ShadowType.values()) {
				if (entityType == ShadowFactory.entityType(type)) {
					helper.register((RenderLayer) new ShadowEyesLayer((RenderLayerParent) renderer, type));
				}
			}
		});
	}

	@Override
	public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, LivingEntityRenderState state,
			float yRot, float xRot) {
		if (state.getData(GhostRegistry.TINT) == null || (state.isBaby && baby == null)) return;
		collector.submitModel(getParentModel(), state, poseStack, RenderTypes.eyes(state.isBaby ? baby : adult),
				light, OverlayTexture.NO_OVERLAY, state.outlineColor);
	}
}
