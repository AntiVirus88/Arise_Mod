package arisemod.shadow;

import arisemod.config.AriseConfig;

/** Batas wilayah Guard. Murni Java supaya bisa diuji. */
public final class GuardRules {
	/** Keluar dari radius berarti harus pulang, sampai benar-benar dekat pos lagi. */
	public static boolean returning(boolean wasReturning, double distance) {
		return distance > (wasReturning ? AriseConfig.GUARD_HOME_RADIUS : AriseConfig.GUARD_RADIUS);
	}

	public static boolean shouldTeleport(double distance, int stuckSeconds) {
		return distance > AriseConfig.GUARD_STRAY_LIMIT || stuckSeconds >= AriseConfig.GUARD_STUCK_SECONDS;
	}

	private GuardRules() {
	}
}
