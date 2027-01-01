package arisemod.shadow.ai;

import java.util.List;

/**
 * Goal vanilla mana yang bertentangan dengan kepemilikan atau perintah.
 * Semua goal lain (serangan, ayunan, lompatan, pandangan) dipertahankan.
 */
public final class GoalPolicy {
	private static final List<String> CONFLICTS = List.of(
			// Berkeliaran atau pergi sendiri
			"Stroll", "Avoid", "Flee", "RestrictSun", "Restriction", "MoveTowards", "MoveThrough", "GoTo", "SwimUp",
			"Patrol", "PathfindToRaid", "Banner", "Celebrat", "HoldGround", "Tempt",
			// Mengubah terrain
			"Break", "Door", "TurtleEgg", "RemoveBlock", "TakeBlock", "LeaveBlock",
			// Diam saat dipandang, atau berhenti menyerang saat terang
			"FreezeWhenLookedAt", "SpiderAttack");

	public static boolean conflicts(String goalClassName) {
		return CONFLICTS.stream().anyMatch(goalClassName::contains);
	}

	private GoalPolicy() {
	}
}
