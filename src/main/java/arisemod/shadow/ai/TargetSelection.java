package arisemod.shadow.ai;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.AABB;

import arisemod.config.AriseConfig;
import arisemod.data.ShadowMode;
import arisemod.data.ShadowRecord;
import arisemod.shadow.ShadowFactory;
import arisemod.shadow.ShadowRules;
import arisemod.data.ShadowType;

/** Siapa yang boleh dan sebaiknya diserang, per mode dan per spesies. */
public final class TargetSelection {
	private final Mob mob;
	private final ShadowRecord record;

	public TargetSelection(Mob mob, ShadowRecord record) {
		this.mob = mob;
		this.record = record;
	}

	/** Enderman, Piglin, dan Zombified Piglin yang tenang bukan musuh. */
	private static boolean hostile(Mob other) {
		EntityType<?> type = other.getType();
		boolean neutral = other instanceof Enderman || type == ShadowFactory.vanillaType("piglin")
				|| type == ShadowFactory.entityType(ShadowType.ZOMBIFIED_PIGLIN);
		return other instanceof Enemy && !(neutral && other.getTarget() == null);
	}

	/** Mob yang sedang menyerang pemilik, sekutu, atau bayangan ini. */
	private boolean attacking(ServerPlayer player, Mob other) {
		return other.getTarget() == player || ShadowRules.isShadow(other.getTarget()) || mob.getLastHurtByMob() == other;
	}

	public boolean valid(ServerPlayer player, LivingEntity target) {
		if (!(target instanceof Mob other) || !other.isAlive() || ShadowRules.isShadow(other)) return false;
		if (other.level() != mob.level() || player.level() != mob.level()) return false;
		boolean threatens = attacking(player, other);
		if (record.mode == ShadowMode.GUARD) {
			// Musuh dan bayangan sendiri harus tetap di wilayah penjagaan.
			double radius = AriseConfig.GUARD_RADIUS;
			return !record.returning && (threatens || (!record.type.neutral && hostile(other)))
					&& other.position().distanceToSqr(record.guardPos) <= radius * radius
					&& mob.position().distanceToSqr(record.guardPos) <= radius * radius;
		}
		// Spesies netral hanya ikut bila diprovokasi atau pemilik menyerang lebih dulu.
		boolean provoked = threatens || player.getLastHurtByMob() == other || player.getLastHurtMob() == other;
		double radius = AriseConfig.ATTACK_RADIUS;
		return (provoked || (!record.type.neutral && other instanceof Enemy))
				&& player.distanceToSqr(other) <= radius * radius
				&& player.distanceToSqr(mob) <= AriseConfig.LEASH_DISTANCE * AriseConfig.LEASH_DISTANCE;
	}

	/** Attack: boleh diserang lebih dulu tanpa menunggu ia bertindak. */
	private boolean engage(ServerPlayer player, Mob other) {
		double radius = AriseConfig.ENGAGE_RADIUS;
		return !record.type.neutral && hostile(other) && other.getType() != ShadowFactory.vanillaType("warden")
				&& player.distanceToSqr(other) <= radius * radius && mob.getSensing().hasLineOfSight(other);
	}

	public LivingEntity search(ServerPlayer player) {
		boolean guard = record.mode == ShadowMode.GUARD;
		AABB area;
		if (guard) {
			area = new AABB(record.guardPos, record.guardPos).inflate(AriseConfig.GUARD_RADIUS);
		} else {
			// Lindungi pemilik lebih dulu.
			if (valid(player, player.getLastHurtByMob())) return player.getLastHurtByMob();
			area = player.getBoundingBox().inflate(AriseConfig.ENGAGE_RADIUS);
		}
		Mob threat = null;
		Mob nearby = null;
		for (Mob other : mob.level().getEntitiesOfClass(Mob.class, area, m -> !ShadowRules.isShadow(m))) {
			if (!valid(player, other)) continue;
			if (guard || attacking(player, other)) {
				if (threat == null || mob.distanceToSqr(other) < mob.distanceToSqr(threat)) threat = other;
			} else if (engage(player, other)) {
				if (nearby == null || mob.distanceToSqr(other) < mob.distanceToSqr(nearby)) nearby = other;
			}
		}
		if (threat != null) return threat;
		if (!guard && valid(player, player.getLastHurtMob())) return player.getLastHurtMob();
		return nearby;
	}
}
