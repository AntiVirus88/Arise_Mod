package arisemod.shadow.ai;

import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;

import arisemod.data.ShadowMode;
import arisemod.data.ShadowRecord;
import arisemod.data.ShadowType;

/**
 * Piglin, Piglin Brute, Hoglin, dan Zoglin diatur Brain, bukan GoalSelector.
 * Serangan bawaan Brain tetap dipakai; adapter hanya menentukan target dan tujuan jalan.
 */
public final class BrainAdapter {
	/** Memory yang membuat mob pergi sendiri atau berhenti bertarung (dicari lewat id registry). */
	private static final List<MemoryModuleType<?>> DISTRACTIONS = Stream.of(
			"avoid_target", "pacified", "breed_target", "admiring_item", "nearest_visible_wanted_item",
			"dancing", "universal_anger", "nearest_visible_zombified")
			.<MemoryModuleType<?>>map(id -> BuiltInRegistries.MEMORY_MODULE_TYPE.getValue(Identifier.withDefaultNamespace(id)))
			.filter(Objects::nonNull)
			.toList();

	public static boolean uses(ShadowType type) {
		return switch (type) {
			case PIGLIN, PIGLIN_BRUTE, HOGLIN, ZOGLIN -> true;
			default -> false;
		};
	}

	/** Dipanggil tiap tick server, sebelum Brain berjalan pada tick berikutnya. */
	public static void tick(Mob mob, ServerPlayer owner, ShadowRecord record) {
		Brain<?> brain = mob.getBrain();
		DISTRACTIONS.forEach(memory -> brain.eraseMemory(memory));

		TargetSelection selection = new TargetSelection(mob, record);
		LivingEntity target = brain.getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null);
		if (target != null && !selection.valid(owner, target)) target = null;
		if (target == null && mob.tickCount % 10 == 0) target = selection.search(owner);

		if (target != null) {
			aim(mob, target);
			return;
		}
		brain.eraseMemory(MemoryModuleType.ATTACK_TARGET);
		brain.eraseMemory(MemoryModuleType.ANGRY_AT);
		boolean guard = record.mode == ShadowMode.GUARD;
		var home = guard ? record.guardPos : owner.position();
		double near = guard ? 2.0 : 4.0;
		// Saat sudah dekat, tujuan = posisi sendiri agar Brain tidak berkeliaran.
		brain.setMemory(MemoryModuleType.WALK_TARGET, mob.position().distanceTo(home) > near
				? new WalkTarget(home, 1.2F, 1) : new WalkTarget(mob.position(), 1.0F, 1));
	}

	public static void aim(Mob mob, LivingEntity target) {
		Brain<?> brain = mob.getBrain();
		brain.setMemory(MemoryModuleType.ATTACK_TARGET, target);
		brain.setMemory(MemoryModuleType.ANGRY_AT, target.getUUID());
	}

	private BrainAdapter() {
	}
}
