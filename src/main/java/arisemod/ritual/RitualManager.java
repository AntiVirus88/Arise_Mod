package arisemod.ritual;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import arisemod.config.AriseConfig;
import arisemod.data.AriseData;
import arisemod.data.RitualRecord;
import arisemod.data.ShadowRecord;
import arisemod.data.ShadowState;
import arisemod.network.AriseNetwork;
import arisemod.shadow.ShadowFactory;
import arisemod.shadow.ShadowManager;

public final class RitualManager {
	private record Capture(LivingEntity victim, UUID owner, ShadowRecord shadow, UUID ritualId) {
	}

	private static Capture capture;
	private static final List<Mob> ARRIVED = new ArrayList<>();
	private static final Map<UUID, Long> LAST_ATTEMPT = new HashMap<>();

	/** Dipanggil tepat sebelum vanilla menjatuhkan loot. */
	public static void beginCapture(LivingEntity victim, ServerLevel level, DamageSource source) {
		capture = null;
		if (!(source.getEntity() instanceof ServerPlayer player) || !(victim instanceof Mob mob)) return;
		if (ShadowFactory.typeOf(mob) == null) return;

		int owned = AriseData.get(level.getServer()).count(player.getUUID());
		if (!ExtractionRules.hasCapacity(owned)) {
			player.sendOverlayMessage(Component.translatable("message.arise.full", owned, AriseConfig.MAX_SHADOWS));
			return;
		}
		capture = new Capture(victim, player.getUUID(), ShadowFactory.snapshot(mob), UUID.randomUUID());
	}

	/** Loot mob dikunci begitu masuk dunia, sebagai bagian dari ritual yang sedang dibuat. */
	public static void onItemAdded(ItemEntity item) {
		if (capture != null && item.level() == capture.victim().level()) HeldLoot.lock(item, capture.ritualId());
	}

	/** Jaring pengaman: capture tidak pernah boleh bertahan melewati satu tick. */
	public static void discardStaleCapture() {
		capture = null;
	}

	public static void endCapture(LivingEntity victim, ServerLevel level) {
		Capture done = capture;
		if (done == null || done.victim() != victim) return;
		capture = null;

		MinecraftServer server = level.getServer();
		AriseData data = AriseData.get(server);
		RitualRecord ritual = new RitualRecord(done.ritualId(), done.owner(), victim.position(),
				level.dimension().identifier().toString(), done.shadow(), List.of());
		ritual.victim = victim.getUUID().toString();
		data.rituals.put(ritual.id, ritual);

		List<RitualRecord> mine = data.rituals.values().stream().filter(r -> r.owner.equals(done.owner())).toList();
		if (mine.size() > AriseConfig.MAX_PENDING_RITUALS) {
			RitualRecord oldest = mine.get(0);
			ServerLevel oldLevel = levelOf(server, oldest.dimension);
			if (oldLevel != null) release(data, oldLevel, oldest);
			HeldLoot.tick(server);
		}
		data.commit(server);
		ShadowManager.sync(server, done.owner());
	}

	public static void attempt(ServerPlayer player, UUID ritualId) {
		ServerLevel level = player.level();
		MinecraftServer server = level.getServer();
		AriseData data = AriseData.get(server);
		RitualRecord ritual = data.rituals.get(ritualId);

		if (ritual == null || !ritual.owner.equals(player.getUUID()) || !player.isAlive() || player.isSpectator()) return;
		if (!ritual.dimension.equals(level.dimension().identifier().toString())) return;
		if (player.position().distanceTo(ritual.pos) > AriseConfig.INTERACT_RANGE + 1) return;

		long now = level.getGameTime();
		Long last = LAST_ATTEMPT.get(player.getUUID());
		if (last != null && now >= last && now - last < AriseConfig.ATTEMPT_COOLDOWN_TICKS) return;
		LAST_ATTEMPT.put(player.getUUID(), now);

		int owned = data.count(player.getUUID());
		if (!ExtractionRules.hasCapacity(owned)) {
			player.sendOverlayMessage(Component.translatable("message.arise.full", owned, AriseConfig.MAX_SHADOWS));
			release(data, level, ritual);
			data.commit(server);
			HeldLoot.tick(server);
			ShadowManager.sync(server, player.getUUID());
			return;
		}

		ExtractionRules.Outcome outcome = ExtractionRules.resolve(ritual.attemptsUsed, level.getRandom().nextFloat(),
				ExtractionRules.chanceAt(ritual.age));
		ritual.attemptsUsed++;

		if (outcome == ExtractionRules.Outcome.SUCCESS) {
			succeed(data, level, player, ritual);
		} else if (outcome == ExtractionRules.Outcome.EXHAUSTED) {
			release(data, level, ritual);
		}
		data.commit(server);
		HeldLoot.tick(server);
		ServerPlayNetworking.send(player, new AriseNetwork.ResultPayload(
				outcome == ExtractionRules.Outcome.SUCCESS, AriseConfig.MAX_ATTEMPTS - ritual.attemptsUsed));
		ShadowManager.sync(server, player.getUUID());
	}

	private static void succeed(AriseData data, ServerLevel level, ServerPlayer player, RitualRecord ritual) {
		ShadowRecord shadow = ritual.shadow;
		// Barang yang dipungut mob dari pemain dikembalikan utuh; loot kematian lainnya digantikan bayangan.
		List<ItemStack> equipment = shadow.equipment;
		List<ItemStack> returned = new ArrayList<>();
		Predicate<ItemStack> pickedUp = drop -> {
			for (int slot = 0; slot < equipment.size(); slot++) {
				if (!equipment.get(slot).isEmpty() && ItemStack.matches(equipment.get(slot), drop)) {
					equipment.set(slot, ItemStack.EMPTY);
					returned.add(drop.copy());
					return true;
				}
			}
			return false;
		};
		HeldLoot.consume(ritual.id, pickedUp);
		for (ItemStack drop : ritual.drops) {
			if (pickedUp.test(drop)) spawnItem(level, ritual, drop);
		}
		shadow.state = ShadowState.AWAKENING;
		shadow.timer = AriseConfig.AWAKENING_TICKS;
		data.shadows(player.getUUID()).add(shadow);
		data.rituals.remove(ritual.id);
		// Bila dunia kembali ke keadaan lama, sisa loot ritual ini tidak diberikan lagi.
		data.markConsumed(ritual.id, returned);

		var payload = new AriseNetwork.AwakeningPayload(shadow.type.name(), ritual.pos.x, ritual.pos.y, ritual.pos.z,
				shadow.baby, player.getId());
		for (ServerPlayer viewer : PlayerLookup.around(level, ritual.pos, 48.0)) {
			ServerPlayNetworking.send(viewer, payload);
		}
	}

	private static void release(AriseData data, ServerLevel level, RitualRecord ritual) {
		if (data.rituals.remove(ritual.id) == null) return;
		for (ItemStack stack : ritual.drops) {
			if (!stack.isEmpty()) spawnItem(level, ritual, stack);
		}
		data.setDirty();
	}

	private static void spawnItem(ServerLevel level, RitualRecord ritual, ItemStack stack) {
		level.addFreshEntity(new ItemEntity(level, ritual.pos.x, ritual.pos.y + 0.25, ritual.pos.z, stack.copy()));
	}

	private static ServerLevel levelOf(MinecraftServer server, String dimension) {
		for (ServerLevel level : server.getAllLevels()) {
			if (level.dimension().identifier().toString().equals(dimension)) return level;
		}
		return null;
	}

	/** Dipanggil sekali per detik: melepaskan loot ritual yang sudah terlalu lama. */
	public static void tickExpiry(MinecraftServer server) {
		AriseData data = AriseData.get(server);
		Set<UUID> owners = new HashSet<>();
		for (RitualRecord ritual : List.copyOf(data.rituals.values())) {
			ServerLevel level = levelOf(server, ritual.dimension);
			if (level == null || !level.isLoaded(BlockPos.containing(ritual.pos))) continue;
			ritual.age += 20;
			data.setDirty();
			owners.add(ritual.owner);
			if (ritual.age >= AriseConfig.RITUAL_EXPIRY_TICKS) {
				release(data, level, ritual);
				data.commit(server);
			}
		}
		HeldLoot.tick(server);
		// Peluang di panel berubah tiap detik.
		owners.forEach(owner -> ShadowManager.sync(server, owner));
	}

	/**
	 * Menyelesaikan ritual tertunda dan mengembalikan loot-nya.
	 *
	 * @param owner null berarti semua pemain
	 * @return jumlah ritual yang dipulihkan
	 */
	public static int recover(MinecraftServer server, UUID owner, ServerLevel here, Vec3 at) {
		AriseData data = AriseData.get(server);
		Set<UUID> owners = new HashSet<>();
		int count = 0;
		for (RitualRecord ritual : List.copyOf(data.rituals.values())) {
			if (owner != null && !ritual.owner.equals(owner)) continue;
			data.rituals.remove(ritual.id);
			// Loot lama (sebelum 1.0.3) diberikan di posisi pemanggil perintah.
			for (ItemStack stack : ritual.drops) {
				if (!stack.isEmpty()) here.addFreshEntity(new ItemEntity(here, at.x, at.y, at.z, stack.copy()));
			}
			owners.add(ritual.owner);
			count++;
		}
		data.commit(server);
		HeldLoot.tick(server);
		owners.forEach(id -> ShadowManager.sync(server, id));
		return count;
	}

	/** Mob yang baru termuat; diperiksa pada tick berikutnya. */
	public static void onEntityLoad(Entity entity) {
		if (entity instanceof Mob mob) ARRIVED.add(mob);
	}

	/** Mob korban ritual yang hidup kembali berarti dunia mundur: batalkan ritualnya. */
	public static void cancelResurrected(MinecraftServer server) {
		if (ARRIVED.isEmpty()) return;
		AriseData data = AriseData.get(server);
		for (RitualRecord ritual : List.copyOf(data.rituals.values())) {
			if (ARRIVED.stream().anyMatch(mob -> mob.isAlive() && mob.getUUID().toString().equals(ritual.victim))) {
				data.rituals.remove(ritual.id);
				data.markConsumed(ritual.id, List.of());
				data.commit(server);
				ShadowManager.sync(server, ritual.owner);
			}
		}
		ARRIVED.clear();
	}

	public static void reset() {
		ARRIVED.clear();
		capture = null;
		LAST_ATTEMPT.clear();
	}

	private RitualManager() {
	}
}
