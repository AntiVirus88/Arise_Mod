package arisemod.client.render;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;

import arisemod.config.AriseConfig;
import arisemod.data.ShadowType;
import arisemod.network.AriseNetwork;

/** Animasi summon dan recall pasukan. Hanya visual; entity asli diatur server. */
public final class SquadAnimator {
	private static final class Unit {
		AriseNetwork.Member info;
		Vec3 spot;
		Mob ghost;
		Vec3 circle;
		Vec3 previous;
		float radius;
	}

	private static final class Squad {
		boolean summon;
		int ownerId;
		int age;
		final List<Unit> units = new ArrayList<>();
		/** Lingkaran besar di bawah pemain (hanya saat summon). */
		float ownerRadius;
	}

	private static final List<Squad> SQUADS = new ArrayList<>();
	private static ClientLevel currentLevel;

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(minecraft -> tick(minecraft));
		LevelRenderEvents.COLLECT_SUBMITS.register(SquadAnimator::render);
	}

	public static void start(AriseNetwork.SquadPayload payload) {
		ClientLevel level = Minecraft.getInstance().level;
		if (level == null) return;
		currentLevel = level;
		// Perintah baru menggantikan animasi pasukan yang sama (mis. summon dibatalkan).
		SQUADS.removeIf(squad -> {
			if (squad.ownerId != payload.ownerId()) return false;
			squad.units.forEach(unit -> AwakeningAnimator.remove(unit.ghost));
			return true;
		});
		Entity owner = level.getEntity(payload.ownerId());
		Squad squad = new Squad();
		squad.summon = payload.summon();
		squad.ownerId = payload.ownerId();
		for (AriseNetwork.Member member : payload.members()) {
			Unit unit = new Unit();
			unit.info = member;
			unit.spot = new Vec3(member.x(), member.y(), member.z());
			unit.circle = unit.previous = squad.summon && owner != null ? owner.position() : unit.spot;
			if (!squad.summon) unit.ghost = ghost(level, member, unit.spot);
			squad.units.add(unit);
		}
		SQUADS.add(squad);
		if (owner != null && !squad.units.isEmpty()) {
			level.playLocalSound(owner.getX(), owner.getY(), owner.getZ(), SoundEvents.EVOKER_PREPARE_SUMMON,
					SoundSource.PLAYERS, 0.6F, squad.summon ? 0.8F : 1.4F, false);
		}
	}

	public static void clear() {
		for (Squad squad : SQUADS) squad.units.forEach(unit -> AwakeningAnimator.remove(unit.ghost));
		SQUADS.clear();
	}

	private static Mob ghost(ClientLevel level, AriseNetwork.Member member, Vec3 pos) {
		Mob mob = AwakeningAnimator.spawn(level, member.mob(), member.baby(), pos, GhostRegistry.SHADOW_TINT);
		if (mob == null) return null;
		switch (ShadowType.byName(member.mob())) {
			case SKELETON, STRAY -> mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
			case WITHER_SKELETON -> mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STONE_SWORD));
			default -> {
			}
		}
		return mob;
	}

	private static void tick(Minecraft minecraft) {
		ClientLevel level = minecraft.level;
		if (level != currentLevel) {
			SQUADS.clear();
			currentLevel = level;
		}
		if (level == null || minecraft.isPaused()) return;
		for (var it = SQUADS.iterator(); it.hasNext(); ) {
			Squad squad = it.next();
			squad.age++;
			if (squad.age >= (squad.summon ? AriseConfig.SUMMON_TICKS : AriseConfig.RECALL_TICKS)) {
				squad.units.forEach(unit -> AwakeningAnimator.remove(unit.ghost));
				it.remove();
				continue;
			}
			Entity owner = level.getEntity(squad.ownerId);
			for (Unit unit : squad.units) {
				unit.previous = unit.circle;
				if (squad.summon) summonStep(level, squad, unit, owner);
				else recallStep(level, squad, unit, owner);
			}
			squad.ownerRadius = squad.summon ? ownerRadius(squad.age) : 0;
		}
	}

	/** Membesar saat dibuka, bertahan saat menyebar, lalu menyusut. */
	private static float ownerRadius(int t) {
		if (t < AriseConfig.SUMMON_OPEN_END) return 2.2F * AwakeningAnimator.ease(t / (float) AriseConfig.SUMMON_OPEN_END);
		if (t < AriseConfig.SUMMON_SPREAD_END) return 2.2F;
		return 2.2F * Math.max(0, 1 - (t - AriseConfig.SUMMON_SPREAD_END) / 10.0F);
	}

	private static void summonStep(ClientLevel level, Squad squad, Unit unit, Entity owner) {
		int t = squad.age;
		if (t < AriseConfig.SUMMON_OPEN_END) {
			unit.radius = 0;
			if (owner != null) unit.circle = unit.previous = owner.position();
		} else if (t <= AriseConfig.SUMMON_SPREAD_END) {
			unit.radius = 0.7F;
			int left = AriseConfig.SUMMON_SPREAD_END - t + 1;
			unit.circle = unit.circle.lerp(unit.spot, 1.0 / left);
		} else {
			unit.circle = unit.spot;
			if (unit.ghost == null) {
				unit.ghost = ghost(level, unit.info, unit.spot.add(0, -2, 0));
			}
			float rise = AwakeningAnimator.ease((t - AriseConfig.SUMMON_SPREAD_END)
					/ (float) (AriseConfig.SUMMON_TICKS - AriseConfig.SUMMON_SPREAD_END));
			move(unit.ghost, unit.spot.add(0, -2.0 * (1 - rise), 0));
			if (t % 3 == 0) AwakeningAnimator.particles(level, unit.spot, 1, 0.06);
		}
	}

	private static void recallStep(ClientLevel level, Squad squad, Unit unit, Entity owner) {
		int t = squad.age;
		if (t <= AriseConfig.RECALL_SINK_END) {
			unit.radius = 0.7F;
			float sink = AwakeningAnimator.ease(t / (float) AriseConfig.RECALL_SINK_END);
			move(unit.ghost, unit.spot.add(0, -2.0 * sink, 0));
			if (t % 3 == 0) AwakeningAnimator.particles(level, unit.spot, 1, 0.04);
			return;
		}
		AwakeningAnimator.remove(unit.ghost);
		unit.ghost = null;
		if (owner == null) return;
		int left = Math.max(1, AriseConfig.RECALL_TICKS - t);
		unit.circle = unit.circle.lerp(owner.position(), 1.0 / left);
		unit.radius = 0.7F * Math.min(1.0F, left / 6.0F);
	}

	private static void move(Mob ghost, Vec3 to) {
		if (ghost == null) return;
		ghost.setOldPosAndRot();
		ghost.setPos(to.x, to.y, to.z);
	}

	private static void render(LevelRenderContext context) {
		ClientLevel level = Minecraft.getInstance().level;
		if (level == null) return;
		Vec3 camera = context.levelState().cameraRenderState.pos;
		float partial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
		for (Squad squad : SQUADS) {
			Entity owner = level.getEntity(squad.ownerId);
			if (owner != null && squad.ownerRadius > 0) {
				AwakeningAnimator.circle(context, owner.getPosition(partial).subtract(camera), squad.ownerRadius);
			}
			for (Unit unit : squad.units) {
				// Sedikit lebih tinggi agar tidak berkedip saat menimpa lingkaran pemain.
				AwakeningAnimator.circle(context,
						unit.previous.lerp(unit.circle, partial).add(0, 0.01, 0).subtract(camera), unit.radius);
			}
		}
	}

	private SquadAnimator() {
	}
}
