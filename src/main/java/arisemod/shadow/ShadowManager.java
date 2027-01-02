package arisemod.shadow;

import java.util.ArrayList;
import java.util.Comparator;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import arisemod.Arise;
import arisemod.config.AriseConfig;
import arisemod.data.AriseData;
import arisemod.data.RitualRecord;
import arisemod.data.ShadowMode;
import arisemod.data.ShadowRecord;
import arisemod.data.ShadowState;
import arisemod.data.ShadowType;
import arisemod.network.AriseNetwork;
import arisemod.shadow.ai.BrainAdapter;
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
			data.commit(player.level().getServer());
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

	/** Mengganti mode satu bayangan. Posisi pemain menjadi pusat Guard. */
	public static void command(ServerPlayer player, UUID id, ShadowMode mode) {
		AriseData data = AriseData.get(player.level().getServer());
		for (ShadowRecord record : data.shadows(player.getUUID())) {
			if (!record.id.equals(id)) continue;
			record.mode = mode;
			record.returning = false;
			record.stuckSeconds = 0;
			if (mode == ShadowMode.GUARD) post(player, record);
			Mob mob = LIVE.get(id);
			if (mob != null) {
				mob.setTarget(null);
				mob.getNavigation().stop();
			}
			player.sendOverlayMessage(Component.translatable(
					mode == ShadowMode.GUARD ? "message.arise.guard" : "message.arise.attack", record.type.label));
			data.setDirty();
			sync(player);
			return;
		}
	}

	private static void post(ServerPlayer player, ShadowRecord record) {
		record.guardPos = player.position();
		record.guardDimension = player.level().dimension().identifier().toString();
	}

	/** Shift + klik kanan pada bayangan sendiri. */
	public static void openCommand(ServerPlayer player, Entity entity) {
		for (ShadowRecord record : AriseData.get(player.level().getServer()).shadows(player.getUUID())) {
			if (LIVE.get(record.id) == entity) {
				sync(player);
				ServerPlayNetworking.send(player, new AriseNetwork.OpenCommandPayload(record.id));
				return;
			}
		}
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
		List<AABB> taken = new ArrayList<>();
		int count = (int) records.stream().filter(r -> r.state == ShadowState.STORED && r.selected).count();
		int index = 0;
		int waiting = 0;
		for (ShadowRecord record : records) {
			if (record.state != ShadowState.STORED || !record.selected) continue;
			// Pos Guard yang terlalu jauh atau di dimensi lain pindah ke tempat summon.
			if (record.mode == ShadowMode.GUARD
					&& (!record.guardDimension.equals(level.dimension().identifier().toString())
					|| player.position().distanceTo(record.guardPos) > AriseConfig.GUARD_RESUMMON_RANGE)) {
				post(player, record);
			}
			Mob mob = ShadowFactory.create(level, record, player.getUUID());
			if (mob == null || !place(level, player, mob, taken, index++, count)) {
				waiting++;
				continue;
			}
			record.state = ShadowState.SUMMONING;
			record.timer = AriseConfig.SUMMON_TICKS;
			PENDING.put(record.id, mob);
			taken.add(mob.getBoundingBox());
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
		return new AriseNetwork.Member(record.type.name(), record.baby, record.powered, mob.getX(), mob.getY(), mob.getZ());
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
		if (!level.noCollision(mob) && !place(level, player, mob, List.of(), 0, 1)) return;
		if (!level.addFreshEntity(mob)) return;
		record.state = ShadowState.ACTIVE;
		LIVE.put(record.id, mob);
		level.sendParticles(ParticleTypes.PORTAL, mob.getX(), mob.getY() + 0.8, mob.getZ(), 20, 0.3, 0.6, 0.3, 0.1);
	}

	/**
	 * Mencari block berpijak 2-4 block dari pemain, sedekat mungkin dengan titik formasi.
	 * Menolak cairan, api, tumpang tindih, dan tempat di balik dinding.
	 */
	private static boolean place(ServerLevel level, ServerPlayer player, Mob mob, List<AABB> taken, int index, int count) {
		double[] want = Formation.preferred(index, count, player.getYRot());
		BlockPos center = player.blockPosition();
		int reach = (int) Formation.MAX_RADIUS;
		List<int[]> cells = new ArrayList<>();
		for (int dx = -reach; dx <= reach; dx++) {
			for (int dz = -reach; dz <= reach; dz++) {
				double distance = Math.sqrt(dx * dx + dz * dz);
				if (distance >= Formation.MIN_RADIUS && distance <= Formation.MAX_RADIUS) cells.add(new int[] {dx, dz});
			}
		}
		cells.sort(Comparator.comparingDouble(c -> (c[0] - want[0]) * (c[0] - want[0]) + (c[1] - want[1]) * (c[1] - want[1])));

		for (int[] cell : cells) {
			for (int dy : new int[] {0, 1, -1, 2, -2}) {
				BlockPos pos = center.offset(cell[0], dy, cell[1]);
				if (!level.isLoaded(pos) || !isSafeFloor(level, pos.below())) continue;
				mob.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, player.getYRot(), 0.0F);
				AABB box = mob.getBoundingBox();
				if (!level.noCollision(mob) || level.containsAnyLiquid(box)) continue;
				// Seluruh badan diperiksa, bukan hanya satu block di kaki.
				if (level.getBlockStates(box).anyMatch(ShadowManager::isHarmful)) continue;
				if (taken.stream().anyMatch(box::intersects)) continue;
				Vec3 middle = new Vec3(pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5);
				if (level.clip(new ClipContext(player.getEyePosition(), middle, ClipContext.Block.COLLIDER,
						ClipContext.Fluid.NONE, player)).getType() != HitResult.Type.MISS) continue;
				return true;
			}
		}
		return false;
	}

	private static boolean isHarmful(BlockState state) {
		return state.is(BlockTags.FIRE) || state.is(Blocks.POWDER_SNOW) || state.is(Blocks.SWEET_BERRY_BUSH)
				|| state.is(Blocks.WITHER_ROSE);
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
			ShadowFactory.syncCrossbow(mob, record);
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
							if (second) keepClose(player, record, mob);
							if (BrainAdapter.uses(record.type)) BrainAdapter.tick(mob, player, record);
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

	/** Attack: kembali ke pemain bila tertinggal. Guard: kembali ke pos bila tersangkut jauh. */
	private static void keepClose(ServerPlayer player, ShadowRecord record, Mob mob) {
		double x = mob.getX(), y = mob.getY(), z = mob.getZ();
		if (record.mode == ShadowMode.GUARD) {
			double distance = mob.position().distanceTo(record.guardPos);
			record.returning = GuardRules.returning(record.returning, distance);
			if (!record.returning) {
				record.stuckSeconds = 0;
				record.lastPostDistance = distance;
				return;
			}
			mob.setTarget(null);
			record.stuckSeconds = distance < record.lastPostDistance - 0.5 ? 0 : record.stuckSeconds + 1;
			record.lastPostDistance = distance;
			if (GuardRules.shouldTeleport(distance, record.stuckSeconds)) {
				backToPost(player.level(), record, mob);
				record.stuckSeconds = 0;
			}
		} else if (mob.distanceTo(player) > AriseConfig.LEASH_DISTANCE && player.onGround()) {
			mob.setTarget(null);
			if (!place(player.level(), player, mob, List.of(), 0, 1)) mob.snapTo(x, y, z, mob.getYRot(), mob.getXRot());
		}
	}

	/** Pindah ke pos Guard atau tempat aman di dekatnya; bila tidak ada, tetap di tempat. */
	private static void backToPost(ServerLevel level, ShadowRecord record, Mob mob) {
		BlockPos post = BlockPos.containing(record.guardPos);
		if (!level.isLoaded(post)) return;
		double x = mob.getX(), y = mob.getY(), z = mob.getZ();
		int[][] offsets = {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}, {2, 0}, {-2, 0}, {0, 2}, {0, -2}};
		for (int[] offset : offsets) {
			for (int dy : new int[] {0, 1, -1}) {
				BlockPos pos = post.offset(offset[0], dy, offset[1]);
				if (!isSafeFloor(level, pos.below())) continue;
				mob.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, mob.getYRot(), mob.getXRot());
				if (level.noCollision(mob) && !level.containsAnyLiquid(mob.getBoundingBox())) {
					mob.getNavigation().stop();
					return;
				}
			}
		}
		mob.snapTo(x, y, z, mob.getYRot(), mob.getXRot());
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
				.map(r -> new AriseNetwork.ShadowView(r.id, r.selected, r.mode.name(), r.type.name(), r.state.name(), r.health, r.maxHealth, r.timer))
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
