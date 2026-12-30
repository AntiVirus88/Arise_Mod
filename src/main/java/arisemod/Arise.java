package arisemod;

import net.minecraft.resources.Identifier;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.server.level.ServerPlayer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.network.codec.ByteBufCodecs;

import arisemod.data.AriseData;
import arisemod.network.AriseNetwork;
import arisemod.ritual.RitualManager;
import arisemod.shadow.ShadowManager;
import arisemod.shadow.ShadowRules;

public class Arise implements ModInitializer {
	public static final String MOD_ID = "arise";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	/** Penanda bayangan: disinkronkan ke client, sengaja tidak persisten. */
	public static final AttachmentType<String> SHADOW_OWNER = AttachmentRegistry.create(id("shadow_owner"),
			builder -> builder.syncWith(ByteBufCodecs.STRING_UTF8, AttachmentSyncPredicate.all()));
	public static final AttachmentType<Boolean> POWERED = AttachmentRegistry.create(id("powered"),
			builder -> builder.syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all()));

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		AriseNetwork.register();
		ServerPlayNetworking.registerGlobalReceiver(AriseNetwork.ExtractPayload.TYPE,
				(payload, context) -> RitualManager.attempt(context.player(), payload.ritualId()));
		ServerPlayNetworking.registerGlobalReceiver(AriseNetwork.TogglePayload.TYPE,
				(payload, context) -> ShadowManager.toggle(context.player()));

		ServerPlayNetworking.registerGlobalReceiver(AriseNetwork.SelectPayload.TYPE,
				(payload, context) -> ShadowManager.select(context.player(), payload.all(), payload.id(), payload.selected()));
		ServerPlayNetworking.registerGlobalReceiver(AriseNetwork.ReleasePayload.TYPE,
				(payload, context) -> ShadowManager.release(context.player(), payload.id()));

		ServerLifecycleEvents.SERVER_STARTED.register(server -> AriseData.get(server).resetTransientStates());
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			ShadowManager.reset();
			RitualManager.reset();
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			RitualManager.discardStaleCapture();
			ShadowManager.tick(server);
			if (server.getTickCount() % 20 == 0) RitualManager.tickExpiry(server);
		});

		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> ShadowManager.sync(handler.getPlayer()));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> ShadowManager.recallAll(server, handler.getPlayer().getUUID()));

		ServerEntityEvents.ALLOW_LOAD.register((entity, level, reason, fromDisk) ->
				!(entity instanceof ItemEntity item) || fromDisk || RitualManager.allowItem(item));
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> ShadowRules.allowDamage(entity, source.getEntity())
						// Air dan hujan tidak melukai bayangan (penting untuk Enderman dan Blaze).
						&& !(source.is(DamageTypeTags.IS_DROWNING) && ShadowRules.isShadow(entity)));
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			ShadowManager.onDeath(entity);
			if (entity instanceof ServerPlayer player) ShadowManager.recallAll(player.level().getServer(), player.getUUID());
		});

		// Bayangan tidak bisa diutak-atik (mis. flint and steel pada creeper).
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) ->
				ShadowRules.isShadow(entity) ? InteractionResult.FAIL : InteractionResult.PASS);
	}
}
