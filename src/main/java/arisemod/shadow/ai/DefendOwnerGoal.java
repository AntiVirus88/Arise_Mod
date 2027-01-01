package arisemod.shadow.ai;

import java.util.EnumSet;
import java.util.UUID;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;

import arisemod.shadow.ShadowAi;

/** Satu-satunya goal target: menggantikan semua target vanilla. */
public final class DefendOwnerGoal extends Goal implements ShadowGoal {
	private final Mob mob;
	private final UUID ownerId;
	private final TargetSelection selection;
	private LivingEntity found;
	private int delay;

	public DefendOwnerGoal(Mob mob, UUID ownerId, TargetSelection selection) {
		this.mob = mob;
		this.ownerId = ownerId;
		this.selection = selection;
		setFlags(EnumSet.of(Goal.Flag.TARGET));
	}

	@Override
	public boolean canUse() {
		// Jeda acak supaya banyak bayangan tidak mencari target di tick yang sama.
		if (--delay > 0) return false;
		delay = 6 + mob.getRandom().nextInt(5);
		ServerPlayer player = ShadowAi.owner(mob, ownerId);
		if (player == null) return false;
		found = selection.search(player);
		return found != null;
	}

	@Override
	public void start() {
		mob.setTarget(found);
	}

	@Override
	public boolean canContinueToUse() {
		ServerPlayer player = ShadowAi.owner(mob, ownerId);
		return player != null && mob.getTarget() != null && selection.valid(player, mob.getTarget());
	}

	@Override
	public void stop() {
		mob.setTarget(null);
		mob.getNavigation().stop();
		found = null;
	}
}
