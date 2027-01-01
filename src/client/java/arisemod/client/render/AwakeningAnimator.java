package arisemod.client.render;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;

import arisemod.client.ClientState;
import arisemod.config.AriseConfig;
import arisemod.data.ShadowType;
import arisemod.network.AriseNetwork;
import arisemod.shadow.ShadowFactory;

/**
 * Animasi lima tahap dan penanda ritual. Semua visual client-side: model mob
 * ditambahkan hanya ke ClientLevel (server tidak tahu), block tidak disentuh.
 */
public final class AwakeningAnimator {
	private static final class Anim {
		AriseNetwork.AwakeningPayload info;
		Mob ghost;
		Vec3 circle;
		Vec3 previous;
		float radius;
		int age;
	}

	/** Lingkaran ritual: open naik 0..1 saat muncul dan turun saat ritual selesai. */
	private static final class Ring {
		Vec3 pos;
		float open;
	}

	private static final float OPEN_STEP = 0.1F;
	private static final Map<UUID, Ring> RINGS = new HashMap<>();
	private static final List<Anim> ANIMS = new ArrayList<>();
	private static final Map<UUID, Mob> HOLOGRAMS = new HashMap<>();
	private static ClientLevel currentLevel;
	private static int nextId = -1_000_000;

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(minecraft -> tick(minecraft));
		LevelRenderEvents.COLLECT_SUBMITS.register(AwakeningAnimator::render);
	}

	public static void start(AriseNetwork.AwakeningPayload info) {
		ClientLevel level = Minecraft.getInstance().level;
		if (level == null) return;
		Anim anim = new Anim();
		anim.info = info;
		anim.circle = anim.previous = new Vec3(info.x(), info.y(), info.z());
		anim.ghost = spawn(level, info.mob(), info.baby(), anim.circle.add(0, -2, 0), 0xF0000000 | GhostRegistry.DARK);
		ANIMS.add(anim);
		level.playLocalSound(info.x(), info.y(), info.z(), SoundEvents.EVOKER_PREPARE_SUMMON, SoundSource.PLAYERS, 0.8F, 0.6F, false);
	}

	public static void clear() {
		for (Anim anim : ANIMS) remove(anim.ghost);
		HOLOGRAMS.values().forEach(AwakeningAnimator::remove);
		ANIMS.clear();
		HOLOGRAMS.clear();
		RINGS.clear();
		GhostRegistry.TINTS.clear();
	}

	static Mob spawn(ClientLevel level, String type, boolean baby, Vec3 pos, int tint) {
		if (!(ShadowFactory.entityType(ShadowType.byName(type)).create(level, EntitySpawnReason.TRIGGERED) instanceof Mob mob)) {
			return null;
		}
		if (mob instanceof Zombie zombie) zombie.setBaby(baby);
		mob.setId(nextId--);
		mob.setNoGravity(true);
		mob.setSilent(true);
		mob.noPhysics = true;
		mob.snapTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
		GhostRegistry.TINTS.put(mob.getId(), tint);
		level.addEntity(mob);
		return mob;
	}

	static void remove(Mob mob) {
		if (mob == null) return;
		GhostRegistry.TINTS.remove(mob.getId());
		if (mob.level() instanceof ClientLevel level) level.removeEntity(mob.getId(), Entity.RemovalReason.DISCARDED);
	}

	private static void tick(Minecraft minecraft) {
		ClientLevel level = minecraft.level;
		if (level != currentLevel) {
			// Ganti dunia atau dimensi: entity lama ikut hilang bersama level lama.
			ANIMS.clear();
			HOLOGRAMS.clear();
			RINGS.clear();
			GhostRegistry.TINTS.clear();
			currentLevel = level;
		}
		if (level == null || minecraft.isPaused()) return;
		tickHolograms(level);

		for (var it = ANIMS.iterator(); it.hasNext(); ) {
			Anim anim = it.next();
			if (++anim.age >= AriseConfig.AWAKENING_TICKS) {
				remove(anim.ghost);
				it.remove();
				continue;
			}
			advance(level, anim);
		}
	}

	private static void advance(ClientLevel level, Anim anim) {
		int t = anim.age;
		Vec3 origin = new Vec3(anim.info.x(), anim.info.y(), anim.info.z());
		anim.previous = anim.circle;

		if (t < AriseConfig.DESCEND_END) {
			anim.radius = 0.8F * ease(Math.min(1.0F, t / 10.0F));
			float rise;
			int alpha = 0xF0;
			if (t < AriseConfig.EMERGE_END) {
				rise = ease(t / (float) AriseConfig.EMERGE_END);
			} else if (t < AriseConfig.HOLD_END) {
				rise = 1;
			} else {
				float sink = (t - AriseConfig.HOLD_END) / (float) (AriseConfig.DESCEND_END - AriseConfig.HOLD_END);
				rise = 1 - ease(sink);
				alpha = (int) (0xF0 - sink * 0xB0);
			}
			if (anim.ghost != null) {
				anim.ghost.setOldPosAndRot();
				anim.ghost.setPos(origin.x, origin.y - 2.0 * (1 - rise), origin.z);
				GhostRegistry.TINTS.put(anim.ghost.getId(), alpha << 24 | GhostRegistry.DARK);
			}
			if (t % 3 == 0) particles(level, origin, 2, 0.05);
			return;
		}

		remove(anim.ghost);
		anim.ghost = null;
		Entity owner = level.getEntity(anim.info.ownerId());
		if (t < AriseConfig.TRANSFORM_END) {
			anim.radius = 0.8F + 0.4F * (t - AriseConfig.DESCEND_END) / (AriseConfig.TRANSFORM_END - AriseConfig.DESCEND_END);
		} else if (owner != null) {
			// Selalu mengejar posisi pemain terbaru; tiba tepat di akhir tahap gerak.
			int left = Math.max(1, AriseConfig.MOVE_END - t);
			anim.circle = anim.circle.lerp(owner.position(), 1.0 / left);
			if (t >= AriseConfig.MOVE_END) {
				anim.radius = 1.2F * (AriseConfig.AWAKENING_TICKS - t) / (AriseConfig.AWAKENING_TICKS - AriseConfig.MOVE_END);
				particles(level, anim.circle, 2, 0.08);
			}
		}
	}

	static float ease(float x) {
		return x * x * (3 - 2 * x);
	}

	static void particles(ClientLevel level, Vec3 at, int count, double speed) {
		var random = level.getRandom();
		for (int i = 0; i < count; i++) {
			level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, at.x + random.nextDouble() - 0.5, at.y + 0.1,
					at.z + random.nextDouble() - 0.5, 0, speed, 0);
			level.addParticle(ParticleTypes.WITCH, at.x + random.nextDouble() - 0.5, at.y + 0.2,
					at.z + random.nextDouble() - 0.5, 0, speed, 0);
		}
	}

	/** Hologram transparan di tempat mob mati selama ritual masih terbuka. */
	private static void tickHolograms(ClientLevel level) {
		String dimension = level.dimension().identifier().toString();
		Set<UUID> present = new HashSet<>();
		for (AriseNetwork.RitualView ritual : ClientState.rituals) {
			if (!ritual.dimension().equals(dimension)) continue;
			present.add(ritual.id());
			Vec3 pos = new Vec3(ritual.x(), ritual.y(), ritual.z());
			HOLOGRAMS.computeIfAbsent(ritual.id(), id -> spawn(level, ritual.type(), ritual.baby(), pos.add(0, -0.6, 0), 0x70000000 | GhostRegistry.DARK));
			if (level.getGameTime() % 10 == 0) particles(level, pos, 1, 0.03);
		}
		for (AriseNetwork.RitualView ritual : ClientState.rituals) {
			if (!ritual.dimension().equals(dimension)) continue;
			Ring ring = RINGS.computeIfAbsent(ritual.id(), id -> new Ring());
			ring.pos = new Vec3(ritual.x(), ritual.y(), ritual.z());
		}
		RINGS.entrySet().removeIf(entry -> {
			Ring ring = entry.getValue();
			ring.open = Math.clamp(ring.open + (present.contains(entry.getKey()) ? OPEN_STEP : -OPEN_STEP), 0.0F, 1.0F);
			return ring.open <= 0.0F;
		});
		HOLOGRAMS.entrySet().removeIf(entry -> {
			if (present.contains(entry.getKey())) return false;
			remove(entry.getValue());
			return true;
		});
	}

	private static void render(LevelRenderContext context) {
		ClientLevel level = Minecraft.getInstance().level;
		if (level == null) return;
		Vec3 camera = context.levelState().cameraRenderState.pos;
		float partial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
		for (Anim anim : ANIMS) {
			circle(context, anim.previous.lerp(anim.circle, partial).subtract(camera), anim.radius);
		}
		for (Ring ring : RINGS.values()) {
			circle(context, ring.pos.subtract(camera), 0.7F * ease(ring.open));
		}
	}

	/** Ukuran satu "piksel" lingkaran: 2 piksel tekstur vanilla. */
	private static final float CELL = 0.125F;
	private static final int FILL = 0x73060A18;
	private static final int STROKE = 0xC83CB8FF;
	private static final int HALO = 0x4A2F8CFF;

	/** Lingkaran piksel transparan dengan tepi biru menyala, sedikit di atas permukaan. */
	static void circle(LevelRenderContext context, Vec3 at, float radius) {
		if (radius < CELL) return;
		PoseStack pose = context.poseStack();
		pose.pushPose();
		pose.translate(at.x, at.y + 0.02, at.z);
		context.submitNodeCollector().submitCustomGeometry(pose, RenderTypes.debugFilledBox(),
				(matrix, buffer) -> pixelDisc(matrix, buffer, radius));
		pose.popPose();
	}

	/** Digambar per baris (beberapa quad saja), jadi murah walau ada 15 lingkaran. */
	private static void pixelDisc(PoseStack.Pose pose, VertexConsumer buffer, float radius) {
		int rows = (int) Math.ceil(radius / CELL);
		for (int row = -rows; row < rows; row++) {
			int outer = halfWidth(row, radius);
			int inner = Math.max(0, Math.min(outer - 1, Math.min(halfWidth(row - 1, radius), halfWidth(row + 1, radius))));
			int halo = halfWidth(row, radius + CELL);
			span(pose, buffer, row, -inner, inner, FILL);
			span(pose, buffer, row, -outer, -inner, STROKE);
			span(pose, buffer, row, inner, outer, STROKE);
			span(pose, buffer, row, -halo, -outer, HALO);
			span(pose, buffer, row, outer, halo, HALO);
		}
	}

	/** Setengah lebar baris dalam jumlah piksel. */
	private static int halfWidth(int row, float radius) {
		float z = (row + 0.5F) * CELL;
		float square = radius * radius - z * z;
		return square <= 0 ? 0 : Math.round((float) Math.sqrt(square) / CELL);
	}

	private static void span(PoseStack.Pose pose, VertexConsumer buffer, int row, int from, int to, int color) {
		if (from >= to) return;
		float x0 = from * CELL, x1 = to * CELL, z0 = row * CELL, z1 = z0 + CELL;
		float[][] quad = {{x0, z0}, {x0, z1}, {x1, z1}, {x1, z0}};
		// Dua arah putaran supaya tidak hilang oleh face culling.
		for (int v = 0; v < 4; v++) buffer.addVertex(pose, quad[v][0], 0, quad[v][1]).setColor(color);
		for (int v = 3; v >= 0; v--) buffer.addVertex(pose, quad[v][0], 0, quad[v][1]).setColor(color);
	}

	private AwakeningAnimator() {
	}
}
