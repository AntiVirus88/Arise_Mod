package arisemod.shadow;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import arisemod.Arise;
import arisemod.config.AriseConfig;
import arisemod.data.AriseData;
import arisemod.data.RitualRecord;
import arisemod.data.ShadowRecord;
import arisemod.data.ShadowState;
import arisemod.data.ShadowType;
import arisemod.network.AriseNetwork;
import arisemod.ritual.ExtractionRules;

/** Server-authoritative: summon, recall, pemulihan dan sinkronisasi. */
public final class ShadowManager {
	/** Entity aktif per id record. Tidak disimpan ke disk. */
	private static final Map<UUID, Mob> LIVE = new HashMap<>();
	private static final Map<UUID, Long> LAST_TOGGLE = new HashMap<>();
	/** Sudah dibuat dan diberi posisi, tetapi belum masuk dunia (animasi summon). */
	private static final Map<UUID, Mob> PENDING = new HashMap<>();

	/** Berapa tick bayangan undead berada di bawah air. */
	private static final Map<UUID, Integer> WET = new HashMap<>();

	public static void select(ServerPlayer player, boolean all, UUID id, boolean selected) {
		AriseData data = AriseData.get(player.level().getServer());
		for (ShadowRecord record : data.shadows(player.getUUID())) {
			if (all || record.id.equals(id)) record.selected = selected;
		}
		data.setDirty();
		sync(player);
	}

	/** Melepaskan bayangan untuk selamanya, tanpa loot dan XP. */
	public static void release(ServerPlayer player, UUID id) {
		AriseData data = AriseData.get(player.level().getServer());
		List<ShadowRecord> records = data.shadows(player.getUUID());
		for (ShadowRecord record : records) {
			if (!record.id.equals(id) || record.state == ShadowState.AWAKENING) continue;
			if (record.state == ShadowState.ACTIVE) store(record, LIVE.remove(id));
			PENDING.remove(id);
			WET.remove(id);
			records.remove(record);
			data.setDirty();
			sync(player);
			return;
		}
	}

	/** Zombie/husk berubah di air dan skeleton membeku di salju; tarik sebelum itu terjadi. */
	private static boolean aboutToConvert(ShadowRecord record, Mob mob) {
		boolean drowns = switch (record.type) {
			case ZOMBIE, HUSK, ZOMBIE_VILLAGER -> true;
			default -> false;
		};
		if (drowns && mob.isUnderWater()) return WET.merge(record.id, 1, Integer::sum) > 400;
		WET.remove(record.id);
		return record.type == ShadowType.SKELETON && mob.getTicksFrozen() > 100;
	}

	public static void toggle(ServerPlayer player) {
		if (!player.isAlive() || player.isSpectator()) return;
		ServerLevel level = player.level();
		long now = level.getGameTime();
		Long last = LAST_TOGGLE.get(player.getUUID());
		if (last != null && now >= last && now - last < AriseConfig.TOGGLE_COOLDOWN_TICKS) return;
		LAST_TOGGLE.put(player.getUUID(), now);

		AriseData data = AriseData.get(level.getServer());
		List<ShadowRecord> records = data.shadows(player.getUUID());
		if (records.stream().anyMatch(r -> r.state == ShadowState.ACTIVE || r.state == ShadowState.SUMMONING)) {
			List<AriseNetwork.Member> leaving = new ArrayList<>();
			for (ShadowRecord record : records) {
				Mob mob = record.state == ShadowState.ACTIVE ? LIVE.get(record.id)
						: record.state == ShadowState.SUMMONING ? PENDING.get(record.id) : null;
				// Yang masih SUMMONING belum terlihat, jadi cukup dibatalkan di client.
				if (mob != null && record.state == ShadowState.ACTIVE && mob.isAlive() && mob.level() == level) {
					leaving.add(member(record, mob));
				}
			}
			recallAll(level.getServer(), player.getUUID());
			broadcast(player, false, leaving);
			return;
		}
		if (level.getDifficulty() == Difficulty.PEACEFUL) {
			player.sendOverlayMessage(Component.translatable("message.arise.peaceful"));
			return;
		}

		List<AriseNetwork.Member> arriving = new ArrayList<>();
		List<Vec3> taken = new ArrayList<>();
		int waiting = 0;
		for (ShadowRecord record : records) {
			if (record.state != ShadowState.STORED || !record.selected) continue;
			Mob mob = ShadowFactory.create(level, record, player.getUUID());
			if (mob == null || !place(level, player, mob, taken)) {
				waiting++;
				continue;
			}
			record.state = ShadowState.SUMMONING;
			record.timer = AriseConfig.SUMMON_TICKS;
			PENDING.put(record.id, mob);
			taken.add(mob.position());
			arriving.add(member(record, mob));
		}
		if (arriving.isEmpty() || waiting > 0) {
			player.sendOverlayMessage(Component.translatable(waiting > 0 ? "message.arise.no_space" : "message.arise.none"));
		}
		broadcast(player, true, arriving);
		data.setDirty();
		sync(level.getServer(), player.getUUID());
	}

	private static AriseNetwork.Member member(ShadowRecord record, Mob mob) {
		return new AriseNetwork.Member(record.type.name(), record.baby, mob.getX(), mob.getY(), mob.getZ());
	}

	private static void broadcast(ServerPlayer player, boolean summon, List<AriseNetwork.Member> members) {
		var payload = new AriseNetwork.SquadPayload(summon, player.getId(), members);
		for (ServerPlayer viewer : PlayerLookup.around(player.level(), player.position(), 48.0)) {
			ServerPlayNetworking.send(viewer, payload);
		}
	}

	/** Akhir animasi summon: masukkan mob ke dunia. */
	private static void arrive(ServerPlayer player, ShadowRecord record) {
		Mob mob = PENDING.remove(record.id);
		record.state = ShadowState.STORED;
		record.timer = 0;
		if (mob == null || mob.level() != player.level()) return;
		ServerLevel level = player.level();
		// Block bisa berubah selama animasi; cari tempat lain bila perlu.
		if (!level.noCollision(mob) && !place(level, player, mob, List.of())) return;
		if (!level.addFreshEntity(mob)) return;
		record.state = ShadowState.ACTIVE;
		LIVE.put(record.id, mob);
		level.sendParticles(ParticleTypes.PORTAL, mob.getX(), mob.getY() + 0.8, mob.getZ(), 20, 0.3, 0.6, 0.3, 0.1);
	}

	/** Mencari tempat berdiri yang aman di sekitar pemain. */
	private static boolean place(ServerLevel level, ServerPlayer player, Mob mob, List<Vec3> taken) {
		BlockPos center = player.blockPosition();
		int start = level.getRandom().nextInt(16);
		for (int radius = 2; radius <= 6; radius++) {
			for (int step = 0; step < 16; step++) {
				double angle = (start + step) * Math.PI / 8;
				int x = center.getX() + (int) Math.round(Math.cos(angle) * radius);
				int z = center.getZ() + (int) Math.round(Math.sin(angle) * radius);
				for (int dy : new int[] {0, 1, -1, 2, -2}) {
					BlockPos pos = new BlockPos(x, center.getY() + dy, z);
					if (!level.isLoaded(pos) || !isSafeFloor(level, pos.below())) continue;
					if (!level.getFluidState(pos).isEmpty() || !level.getFluidState(pos.above()).isEmpty()) continue;
					if (level.getBlockState(pos).is(BlockTags.FIRE)) continue;
					mob.snapTo(x + 0.5, pos.getY(), z + 0.5, player.getYRot(), 0.0F);
					if (level.noCollision(mob) && taken.stream().allMatch(t -> t.distanceToSqr(mob.position()) > 1.4)) return true;
				}
			}
		}
		return false;
	}

	private static boolean isSafeFloor(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.isFaceSturdy(level, pos, Direction.UP) && !state.is(Blocks.MAGMA_BLOCK) && !state.is(BlockTags.CAMPFIRES);
	}

	public static void recallAll(MinecraftServer server, UUID owner) {
		AriseData data = AriseData.get(server);
		for (ShadowRecord record : data.shadows(owner)) {
			if (record.state == ShadowState.ACTIVE) store(record, LIVE.remove(record.id));
			if (record.state == ShadowState.SUMMONING) {
				PENDING.remove(record.id);
				record.state = ShadowState.STORED;
				record.timer = 0;
			}
		}
		data.setDirty();
		sync(server, owner);
	}

	private static void store(ShadowRecord record, Mob mob) {
		record.state = ShadowState.STORED;
		if (mob == null || mob.isRemoved()) return;
		if (!mob.isAlive()) {
			recover(record);
		} else {
			record.health = mob.getHealth();
			if (mob.level() instanceof ServerLevel level) {
				level.sendParticles(ParticleTypes.PORTAL, mob.getX(), mob.getY() + 0.8, mob.getZ(), 20, 0.3, 0.6, 0.3, 0.1);
			}
		}
		mob.discard();
	}

	private static void recover(ShadowRecord record) {
		record.state = ShadowState.RECOVERING;
		record.timer = AriseConfig.RECOVERY_TICKS;
		record.health = 0;
	}

	public static void onDeath(LivingEntity entity) {
		if (!ShadowRules.isShadow(entity) || !(entity.level() instanceof ServerLevel level)) return;
		UUID owner = UUID.fromString(entity.getAttached(Arise.SHADOW_OWNER));
		AriseData data = AriseData.get(level.getServer());
		for (ShadowRecord record : data.shadows(owner)) {
			if (LIVE.get(record.id) == entity) {
				LIVE.remove(record.id);
				recover(record);
				data.setDirty();
				sync(level.getServer(), owner);
				return;
			}
		}
	}

	/** Pengganti ledakan vanilla: hanya melukai target sah, tidak pernah menyentuh block. */
	public static void explode(Creeper creeper) {
		if (!(creeper.level() instanceof ServerLevel level) || !creeper.isAlive()) return;
		float power = creeper.getAttached(Arise.POWERED) != null ? 2.0F : 1.0F;
		double radius = 4.0 * power;
		for (Mob victim : level.getEntitiesOfClass(Mob.class, creeper.getBoundingBox().inflate(radius),
				m -> ShadowRules.isValidVictim(creeper, m))) {
			double falloff = 1.0 - creeper.distanceTo(victim) / radius;
			if (falloff > 0) {
				victim.hurtServer(level, level.damageSources().explosion(creeper, creeper), (float) (24.0 * power * falloff));
			}
		}
		level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, creeper.getX(), creeper.getY() + 0.5, creeper.getZ(), 1, 0, 0, 0, 0);
		level.playSound(null, creeper.getX(), creeper.getY(), creeper.getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.NEUTRAL, 1.0F, 1.0F);
		onDeath(creeper);
		creeper.discard();
	}

	public static void tick(MinecraftServer server) {
		AriseData data = AriseData.get(server);
		boolean second = server.getTickCount() % 20 == 0;
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			boolean changed = false;
			boolean healthMoved = false;
			for (ShadowRecord record : data.shadows(player.getUUID())) {
				switch (record.state) {
					case AWAKENING, RECOVERING -> {
						if (--record.timer <= 0) {
							if (record.state == ShadowState.RECOVERING) record.health = record.maxHealth;
							record.state = ShadowState.STORED;
							record.timer = 0;
							changed = true;
						}
					}
					case SUMMONING -> {
						if (--record.timer <= 0) {
							arrive(player, record);
							changed = true;
						}
					}
					case STORED -> {
						if (server.getTickCount() % 40 == 0 && record.health < record.maxHealth) {
							record.health = Math.min(record.maxHealth, record.health + 1);
							healthMoved = true;
						}
					}
					case ACTIVE -> {
						Mob mob = LIVE.get(record.id);
						if (mob == null || mob.isRemoved()) {
							LIVE.remove(record.id);
							record.state = ShadowState.STORED;
							changed = true;
						} else if (mob.level() != player.level()) {
							store(record, LIVE.remove(record.id));
							changed = true;
						} else if (aboutToConvert(record, mob)) {
							WET.remove(record.id);
							store(record, LIVE.remove(record.id));
							changed = true;
						} else {
							if (record.health != mob.getHealth()) {
								record.health = mob.getHealth();
								healthMoved = true;
							}
							if (second && mob.distanceTo(player) > AriseConfig.LEASH_DISTANCE && player.onGround()) {
								double x = mob.getX(), y = mob.getY(), z = mob.getZ();
								if (!place(player.level(), player, mob, List.of())) mob.snapTo(x, y, z, mob.getYRot(), mob.getXRot());
							}
						}
					}
				}
			}
			if (changed || healthMoved) data.setDirty();
			if (changed || (second && (healthMoved || data.shadows(player.getUUID()).stream().anyMatch(r -> r.timer > 0)))) {
				sync(server, player.getUUID());
			}
		}
	}

	public static void sync(MinecraftServer server, UUID owner) {
		ServerPlayer player = server.getPlayerList().getPlayer(owner);
		if (player != null) sync(player);
	}

	/** Dipakai saat join, ketika pemain mungkin belum ada di PlayerList. */
	public static void sync(ServerPlayer player) {
		UUID owner = player.getUUID();
		MinecraftServer server = player.level().getServer();
		AriseData data = AriseData.get(server);
		List<AriseNetwork.ShadowView> shadows = data.shadows(owner).stream()
				.map(r -> new AriseNetwork.ShadowView(r.id, r.selected, r.type.name(), r.state.name(), r.health, r.maxHealth, r.timer))
				.toList();
		List<AriseNetwork.RitualView> rituals = new ArrayList<>();
		for (RitualRecord r : data.rituals.values()) {
			if (r.owner.equals(owner)) {
				rituals.add(new AriseNetwork.RitualView(r.id, r.shadow.type.name(), r.shadow.baby, r.dimension,
						r.pos.x, r.pos.y, r.pos.z, AriseConfig.MAX_ATTEMPTS - r.attemptsUsed,
						Math.round(ExtractionRules.chanceAt(r.age) * 100)));
			}
		}
		ServerPlayNetworking.send(player, new AriseNetwork.SyncPayload(shadows, rituals));
	}

	public static void reset() {
		LIVE.clear();
		PENDING.clear();
		WET.clear();
		LAST_TOGGLE.clear();
	}

	private ShadowManager() {
	}
}
