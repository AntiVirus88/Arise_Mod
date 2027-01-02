package arisemod.shadow.ai;

import java.util.EnumSet;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;

import arisemod.data.ShadowMode;
import arisemod.data.ShadowRecord;

/** Mode Guard: diam di sekitar pos, kembali ke sana setelah bertarung. */
public final class GuardPostGoal extends Goal implements ShadowGoal {
	private final Mob mob;
	private final ShadowRecord record;
	private int repath;

	public GuardPostGoal(Mob mob, ShadowRecord record) {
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
