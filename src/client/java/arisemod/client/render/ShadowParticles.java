package arisemod.client.render;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

import arisemod.shadow.ShadowRules;

/** Jejak asap halus saat berjalan dan percikan biru saat menyerang. Hanya di client. */
public final class ShadowParticles {
	private static final double RANGE = 32.0;
	private static final Set<Integer> SWINGING = new HashSet<>();

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(minecraft -> tick(minecraft));
	}

	private static void tick(Minecraft minecraft) {
		ClientLevel level = minecraft.level;
		if (level == null) {
			SWINGING.clear();
			return;
		}
		if (minecraft.player == null || minecraft.isPaused()) return;
		for (Entity entity : level.entitiesForRendering()) {
			if (!(entity instanceof Mob mob) || !ShadowRules.isShadow(mob)) continue;
			if (mob.distanceToSqr(minecraft.player) > RANGE * RANGE) continue;
			int phase = mob.tickCount + mob.getId();
			// Dibagi antar tick supaya 15 bayangan tidak memunculkan partikel serentak.
			if (mob.distanceToSqr(mob.xOld, mob.yOld, mob.zOld) > 0.0004 && Math.floorMod(phase, 3) == 0) {
				puff(level, mob, false, 0.1, 0.01);
			}
			// Percikan sekali di awal tiap ayunan.
			boolean swinging = mob.isSwinging();
			boolean started = swinging && SWINGING.add(mob.getId());
			if (!swinging) SWINGING.remove(mob.getId());
			if (started) {
				for (int i = 0; i < 5; i++) puff(level, mob, true, mob.getBbHeight() * 0.6, 0.04);
			} else if (mob.isAggressive() && Math.floorMod(phase, 5) == 0) {
				puff(level, mob, true, mob.getBbHeight() * 0.6, 0.02);
			}
		}
	}

	private static void puff(ClientLevel level, Mob mob, boolean attack, double height, double speed) {
		RandomSource random = level.getRandom();
		double width = mob.getBbWidth();
		level.addParticle(attack ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.SMOKE,
				mob.getX() + (random.nextDouble() - 0.5) * width,
				mob.getY() + height + (random.nextDouble() - 0.5) * 0.3,
				mob.getZ() + (random.nextDouble() - 0.5) * width,
				(random.nextDouble() - 0.5) * speed, speed, (random.nextDouble() - 0.5) * speed);
	}

	private ShadowParticles() {
	}
}
