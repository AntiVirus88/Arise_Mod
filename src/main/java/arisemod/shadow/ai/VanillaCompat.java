package arisemod.shadow.ai;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.RangedBowAttackGoal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.monster.zombie.Drowned;
import net.minecraft.world.item.Items;

/** Mempertahankan AI bawaan dan hanya menambal yang kurang. */
public final class VanillaCompat {
	public static void apply(Mob mob, GoalSelector goals) {
		goals.removeAllGoals(goal -> goal instanceof ShadowGoal || GoalPolicy.conflicts(goal.getClass().getSimpleName()));

		if (!(mob instanceof Drowned) && !has(goals, FloatGoal.class)) {
			goals.addGoal(0, new FloatGoal(mob));
		}
		if (mob instanceof AbstractSkeleton archer && mob.getMainHandItem().is(Items.BOW)) {
			if (!has(goals, RangedBowAttackGoal.class)) {
				goals.addGoal(4, new RangedBowAttackGoal<>(archer, 1.0, 20, 15.0F));
			}
		} else if (!canAttack(goals) && mob instanceof PathfinderMob walker) {
			// Misalnya Spider, yang goal serangan aslinya menyerah saat terang.
			goals.addGoal(4, new MeleeAttackGoal(walker, 1.2, true));
		}
	}

	public static boolean canAttack(GoalSelector goals) {
		return goals.getAvailableGoals().stream().map(WrappedGoal::getGoal).anyMatch(goal ->
				goal instanceof MeleeAttackGoal || goal instanceof RangedBowAttackGoal
						|| goal instanceof RangedAttackGoal || goal.getClass().getSimpleName().contains("Attack"));
	}

	public static boolean has(GoalSelector goals, Class<? extends Goal> type) {
		return goals.getAvailableGoals().stream().map(WrappedGoal::getGoal).anyMatch(type::isInstance);
	}

	private VanillaCompat() {
	}
}
