package arisemod.shadow;

import java.util.UUID;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.GoalSelector;

import arisemod.data.ShadowRecord;
import arisemod.mixin.MobGoalsAccessor;
import arisemod.shadow.ai.BrainAdapter;
import arisemod.shadow.ai.DefendOwnerGoal;
import arisemod.shadow.ai.FollowOwnerGoal;
import arisemod.shadow.ai.GuardPostGoal;
import arisemod.shadow.ai.TargetSelection;
import arisemod.shadow.ai.VanillaCompat;

/** Shadow AI Controller: merangkai AI vanilla dengan perintah pemilik. Aman dipanggil ulang. */
public final class ShadowAi {
	public static void install(Mob mob, UUID owner, ShadowRecord record) {
		GoalSelector goals = ((MobGoalsAccessor) mob).arise$goalSelector();
		GoalSelector targets = ((MobGoalsAccessor) mob).arise$targetSelector();

		// Semua target vanilla bertentangan dengan kepemilikan (pemain, villager, golem).
		targets.removeAllGoals(goal -> true);
		// Spesies berbasis Brain diatur BrainAdapter tiap tick; goal tambahan akan bertabrakan.
		if (BrainAdapter.uses(record.type)) return;
		VanillaCompat.apply(mob, goals);

		goals.addGoal(5, new FollowOwnerGoal(mob, owner, record));
		goals.addGoal(5, new GuardPostGoal(mob, record));
		targets.addGoal(1, new DefendOwnerGoal(mob, owner, new TargetSelection(mob, record)));
	}

	public static ServerPlayer owner(Mob mob, UUID owner) {
		return ((ServerLevel) mob.level()).getServer().getPlayerList().getPlayer(owner);
	}

	private ShadowAi() {
	}
}
