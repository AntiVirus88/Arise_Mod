package arisemod.shadow;

import java.util.EnumSet;
import java.util.UUID;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.RangedBowAttackGoal;
import net.minecraft.world.entity.ai.goal.SwellGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.monster.zombie.Drowned;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.hurtingprojectile.SmallFireball;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import arisemod.config.AriseConfig;
import arisemod.data.ShadowMode;
import arisemod.data.ShadowRecord;
import arisemod.data.ShadowType;

/** Mengganti AI permusuhan vanilla dengan AI pengawal. */
public final class ShadowAi {
	private static final EntityType<?> PIGLIN =
			BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace("piglin"));
	/** Warden tidak diserang duluan: itu membahayakan pemilik. */
	private static final EntityType<?> WARDEN =
			BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace("warden"));
	private static final EntityType<?> ZOMBIFIED_PIGLIN =
			BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace("zombified_piglin"));

	public static void install(Mob mob, UUID owner, ShadowRecord record) {
		var goals = ((arisemod.mixin.MobGoalsAccessor) mob).arise$goalSelector();
		var targets = ((arisemod.mixin.MobGoalsAccessor) mob).arise$targetSelector();
		goals.removeAllGoals(goal -> true);
		targets.removeAllGoals(goal -> true);

		goals.addGoal(0, new FloatGoal(mob));
		if (mob instanceof Creeper creeper) {
			goals.addGoal(1, new SwellGoal(creeper));
		}
		if (mob.getType() == ShadowFactory.entityType(ShadowType.SPIDER)) {
			goals.addGoal(1, new LeapAtTargetGoal(mob, 0.4F));
		}

		if (mob.getType() == ShadowFactory.entityType(ShadowType.BLAZE)) {
			goals.addGoal(2, new ShootFireball(mob));
		} else if (mob instanceof AbstractSkeleton archer && mob.getMainHandItem().is(Items.BOW)) {
			goals.addGoal(2, new RangedBowAttackGoal<>(archer, 1.1, 20, 15.0F));
		} else if (mob instanceof Drowned drowned && mob.getMainHandItem().is(Items.TRIDENT)) {
			goals.addGoal(2, new RangedAttackGoal(drowned, 1.0, 40, 12.0F));
		} else if (mob instanceof PathfinderMob walker) {
			goals.addGoal(2, new MeleeAttackGoal(walker, 1.2, true));
		}
		goals.addGoal(4, new FollowOwner(mob, owner, record));
		goals.addGoal(4, new HoldPost(mob, record));
		goals.addGoal(6, new LookAtPlayerGoal(mob, Player.class, 8.0F));
		targets.addGoal(1, new DefendOwner(mob, owner, record));
	}

	private static ServerPlayer owner(Mob mob, UUID owner) {
		return ((ServerLevel) mob.level()).getServer().getPlayerList().getPlayer(owner);
	}

	private static final class FollowOwner extends Goal {
		private final Mob mob;
		private final UUID ownerId;
		private final ShadowRecord record;
		private int repath;

		FollowOwner(Mob mob, UUID ownerId, ShadowRecord record) {
			this.mob = mob;
			this.record = record;
			this.ownerId = ownerId;
			setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			ServerPlayer player = owner(mob, ownerId);
			return record.mode == ShadowMode.ATTACK && mob.getTarget() == null && player != null
					&& player.level() == mob.level() && mob.distanceToSqr(player) > 16.0;
		}

		@Override
		public void stop() {
			mob.getNavigation().stop();
		}

		@Override
		public void tick() {
			ServerPlayer player = owner(mob, ownerId);
			if (player == null) return;
			mob.getLookControl().setLookAt(player);
			if (--repath <= 0) {
				repath = 5;
				mob.getNavigation().moveTo(player, 1.25);
			}
		}
	}

	/** Blaze: menembakkan SmallFireball vanilla. */
	private static final class ShootFireball extends Goal {
		private final Mob mob;
		private int cooldown;

		ShootFireball(Mob mob) {
			this.mob = mob;
			setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			return mob.getTarget() != null && mob.getTarget().isAlive();
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void tick() {
			LivingEntity target = mob.getTarget();
			if (target == null) return;
			mob.getLookControl().setLookAt(target);
			boolean sees = mob.getSensing().hasLineOfSight(target);
			if (!sees || mob.distanceToSqr(target) > 144.0) {
				if (mob.tickCount % 10 == 0) mob.getNavigation().moveTo(target, 1.0);
			} else {
				mob.getNavigation().stop();
			}
			if (--cooldown > 0 || !sees) return;
			cooldown = 30;
			Vec3 from = new Vec3(mob.getX(), mob.getY() + mob.getBbHeight() * 0.6, mob.getZ());
			Vec3 direction = target.getEyePosition().subtract(from).normalize();
			SmallFireball fireball = new SmallFireball(mob.level(), mob, direction);
			fireball.setPos(from.x, from.y, from.z);
			mob.level().addFreshEntity(fireball);
			mob.level().playSound(null, from.x, from.y, from.z, SoundEvents.BLAZE_SHOOT, SoundSource.NEUTRAL, 1.0F, 1.0F);
		}
	}

	/** Mode Guard: diam di sekitar pos, kembali ke sana setelah bertarung. */
	private static final class HoldPost extends Goal {
		private final Mob mob;
		private final ShadowRecord record;
		private int repath;

		HoldPost(Mob mob, ShadowRecord record) {
			this.mob = mob;
			this.record = record;
			setFlags(EnumSet.of(Goal.Flag.MOVE));
		}

		@Override
		public boolean canUse() {
			return record.mode == ShadowMode.GUARD && mob.getTarget() == null
					&& mob.position().distanceToSqr(record.guardPos) > 4.0;
		}

		@Override
		public void stop() {
			mob.getNavigation().stop();
			repath = 0;
		}

		@Override
		public void tick() {
			if (--repath <= 0) {
				repath = 5;
				mob.getNavigation().moveTo(record.guardPos.x, record.guardPos.y, record.guardPos.z, 1.1);
			}
		}
	}

	private static final class DefendOwner extends Goal {
		private final Mob mob;
		private final UUID ownerId;
		private final ShadowRecord record;
		private LivingEntity found;
		private int delay;

		DefendOwner(Mob mob, UUID ownerId, ShadowRecord record) {
			this.mob = mob;
			this.ownerId = ownerId;
			this.record = record;
			setFlags(EnumSet.of(Goal.Flag.TARGET));
		}

		/** Enderman dan zombified piglin yang tenang bukan musuh. */
		private boolean hostile(Mob other) {
			boolean neutral = other instanceof Enderman || other.getType() == ZOMBIFIED_PIGLIN || other.getType() == PIGLIN;
			return other instanceof Enemy && !(neutral && other.getTarget() == null);
		}

		private boolean valid(ServerPlayer player, LivingEntity target) {
			if (!(target instanceof Mob other) || !other.isAlive() || ShadowRules.isShadow(other)) return false;
			if (other.level() != mob.level() || player.level() != mob.level()) return false;
			boolean threatens = other.getTarget() == player || ShadowRules.isShadow(other.getTarget());
			if (record.mode == ShadowMode.GUARD) {
				// Musuh dan bayangan sendiri harus tetap di wilayah penjagaan.
				double radius = AriseConfig.GUARD_RADIUS;
				return !record.returning && (threatens || hostile(other))
						&& other.position().distanceToSqr(record.guardPos) <= radius * radius
						&& mob.position().distanceToSqr(record.guardPos) <= radius * radius;
			}
			boolean threat = threatens || other instanceof Enemy || player.getLastHurtByMob() == other;
			double radius = AriseConfig.ATTACK_RADIUS;
			return threat && player.distanceToSqr(other) <= radius * radius
					&& player.distanceToSqr(mob) <= AriseConfig.LEASH_DISTANCE * AriseConfig.LEASH_DISTANCE;
		}

		/** Attack: apakah mob ini boleh diserang lebih dulu, tanpa menunggu ia bertindak. */
		private boolean engage(ServerPlayer player, Mob other) {
			double radius = AriseConfig.ENGAGE_RADIUS;
			return hostile(other) && other.getType() != WARDEN && player.distanceToSqr(other) <= radius * radius
					&& mob.getSensing().hasLineOfSight(other);
		}

		private LivingEntity search(ServerPlayer player) {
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
				boolean attacking = other.getTarget() == player || ShadowRules.isShadow(other.getTarget());
				if (guard || attacking) {
					if (threat == null || mob.distanceToSqr(other) < mob.distanceToSqr(threat)) threat = other;
				} else if (engage(player, other)) {
					if (nearby == null || mob.distanceToSqr(other) < mob.distanceToSqr(nearby)) nearby = other;
				}
			}
			if (threat != null) return threat;
			if (!guard && valid(player, player.getLastHurtMob())) return player.getLastHurtMob();
			return nearby;
		}

		@Override
		public boolean canUse() {
			// Jeda acak supaya 15 bayangan tidak mencari target di tick yang sama.
			if (--delay > 0) return false;
			delay = 6 + mob.getRandom().nextInt(5);
			ServerPlayer player = owner(mob, ownerId);
			if (player == null) return false;
			found = search(player);
			return found != null;
		}

		@Override
		public void start() {
			mob.setTarget(found);
		}

		@Override
		public boolean canContinueToUse() {
			ServerPlayer player = owner(mob, ownerId);
			return player != null && mob.getTarget() != null && valid(player, mob.getTarget());
		}

		@Override
		public void stop() {
			mob.setTarget(null);
			mob.getNavigation().stop();
			found = null;
		}
	}

	private ShadowAi() {
	}
}
