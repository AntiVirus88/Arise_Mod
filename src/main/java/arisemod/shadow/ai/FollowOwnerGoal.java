package arisemod.shadow.ai;

import java.util.EnumSet;
import java.util.UUID;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;

import arisemod.data.ShadowMode;
import arisemod.data.ShadowRecord;
import arisemod.shadow.ShadowAi;

/** Mode Attack: kembali ke dekat pemilik saat tidak bertarung. */
public final class FollowOwnerGoal extends Goal implements ShadowGoal {
	private final Mob mob;
	private final UUID ownerId;
	private final ShadowRecord record;
	private int repath;

	public FollowOwnerGoal(Mob mob, UUID ownerId, ShadowRecord record) {
		this.mob = mob;
		this.ownerId = ownerId;
		this.record = record;
		setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		ServerPlayer player = ShadowAi.owner(mob, ownerId);
		return record.mode == ShadowMode.ATTACK && mob.getTarget() == null && player != null
				&& player.level() == mob.level() && mob.distanceToSqr(player) > 16.0;
	}

	@Override
	public void stop() {
		mob.getNavigation().stop();
	}

	@Override
	public void tick() {
		ServerPlayer player = ShadowAi.owner(mob, ownerId);
		if (player == null) return;
		mob.getLookControl().setLookAt(player);
		if (--repath <= 0) {
			repath = 5;
			mob.getNavigation().moveTo(player, 1.25);
		}
	}
}
