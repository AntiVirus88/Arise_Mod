package arisemod.shadow;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

import arisemod.Arise;

/** Siapa boleh menyerang siapa. */
public final class ShadowRules {
	public static boolean isShadow(Entity entity) {
		return entity != null && entity.getAttached(Arise.SHADOW_OWNER) != null;
	}

	/** Pemain dan sesama bayangan tidak pernah menjadi target. */
	public static boolean isValidVictim(Mob shadow, LivingEntity victim) {
		if (victim == null || !victim.isAlive() || victim instanceof Player || isShadow(victim)) return false;
		return victim instanceof Enemy || shadow.getTarget() == victim;
	}

	/** Golem dan villager menganggap bayangan sebagai kawan. */
	public static boolean ignoresShadows(Entity entity) {
		if (entity == null) return false;
		Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
		return switch (id.getPath()) {
			case "iron_golem", "snow_golem", "villager", "wandering_trader" -> id.getNamespace().equals("minecraft");
			default -> false;
		};
	}

	public static boolean allowDamage(LivingEntity victim, Entity attacker) {
		if (attacker == null) return true;
		if (isShadow(victim)) {
			boolean fromOwner = attacker.getUUID().toString().equals(victim.getAttached(Arise.SHADOW_OWNER));
			return !fromOwner && !isShadow(attacker) && !ignoresShadows(attacker);
		}
		return !(attacker instanceof Mob shadow && isShadow(shadow)) || isValidVictim(shadow, victim);
	}

	private ShadowRules() {
	}
}
