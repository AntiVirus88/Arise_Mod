package arisemod;

import com.mojang.serialization.Codec;

import net.minecraft.resources.Identifier;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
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

import arisemod.command.AriseCommands;
import arisemod.data.AriseData;
import arisemod.data.DataBackup;
import arisemod.debug.SelfTest;
import arisemod.data.ShadowMode;
import arisemod.network.AriseNetwork;
import arisemod.ritual.HeldLoot;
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

	/** Menandai ItemEntity yang ditahan ritual; tersimpan bersama entity vanilla. */
	public static final AttachmentType<String> HELD_LOOT = AttachmentRegistry.createPersistent(id("held_loot"), Codec.STRING);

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

		ServerPlayNetworking.registerGlobalReceiver(AriseNetwork.CommandPayload.TYPE,
				(payload, context) -> ShadowManager.command(context.player(), payload.id(), ShadowMode.byName(payload.mode())));
		AriseCommands.register();

		ServerLifecycleEvents.SERVER_STARTING.register(DataBackup::rotate);
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			if (SelfTest.enabled()) SelfTest.run(server);
			AriseData data = AriseData.get(server);
			data.resetTransientStates();
			if (!data.rituals.isEmpty()) {
				LOGGER.warn("{} ritual masih menahan loot. Jalankan /arise recover all sebelum melepas mod.", data.rituals.size());
			}
		});
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			HeldLoot.onLoad(entity);
			RitualManager.onEntityLoad(entity);
		});
		ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> HeldLoot.onUnload(entity));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			ShadowManager.reset();
			RitualManager.reset();
			HeldLoot.reset();
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			RitualManager.discardStaleCapture();
			RitualManager.cancelResurrected(server);
			ShadowManager.tick(server);
			if (server.getTickCount() % 20 == 0) RitualManager.tickExpiry(server);
		});

		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			ServerPlayer player = handler.getPlayer();
			ShadowManager.sync(player);
			long pending = AriseData.get(server).rituals.values().stream()
					.filter(r -> r.owner.equals(player.getUUID())).count();
			int unknown = AriseData.get(server).unknownCount(player.getUUID());
			if (unknown > 0) player.sendSystemMessage(Component.translatable("message.arise.unknown", unknown));
			if (pending > 0) player.sendSystemMessage(Component.translatable("message.arise.pending", pending));
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> ShadowManager.recallAll(server, handler.getPlayer().getUUID()));

		ServerEntityEvents.ALLOW_LOAD.register((entity, level, reason, fromDisk) ->
				{
					SelfTest.observe(entity); // hanya aktif saat self-test CI
					if (entity instanceof ItemEntity item && !fromDisk) RitualManager.onItemAdded(item);
					return true;
				});
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> ShadowRules.allowDamage(entity, source.getEntity())
						// Air dan hujan tidak melukai bayangan (penting untuk Enderman dan Blaze).
						&& !(source.is(DamageTypeTags.IS_DROWNING) && ShadowRules.isShadow(entity)));
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			ShadowManager.onDeath(entity);
			if (entity instanceof ServerPlayer player) ShadowManager.recallAll(player.level().getServer(), player.getUUID());
		});

		// Bayangan tidak bisa diutak-atik (mis. flint and steel pada creeper).
		// Kecuali Shift + klik kanan oleh pemiliknya, yang membuka menu perintah.
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (!ShadowRules.isShadow(entity)) return InteractionResult.PASS;
			if (hand != InteractionHand.MAIN_HAND || !player.isShiftKeyDown()
					|| !player.getUUID().toString().equals(entity.getAttached(SHADOW_OWNER))) {
				return InteractionResult.FAIL;
			}
			if (player instanceof ServerPlayer owner) ShadowManager.openCommand(owner, entity);
			return InteractionResult.SUCCESS;
		});
	}
}
