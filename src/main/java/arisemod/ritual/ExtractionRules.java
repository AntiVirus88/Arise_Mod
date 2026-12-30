package arisemod.ritual;

import arisemod.config.AriseConfig;

/** Aturan murni tanpa dependensi Minecraft, supaya bisa diuji terpisah. */
public final class ExtractionRules {
	public enum Outcome { SUCCESS, RETRY, EXHAUSTED }

	/**
	 * @param attemptsUsed percobaan yang sudah terpakai sebelum percobaan ini
	 * @param roll         angka acak 0 (inklusif) sampai 1 (eksklusif)
	 * @param chance       peluang berhasil saat ini, lihat {@link #chanceAt}
	 */
	public static Outcome resolve(int attemptsUsed, float roll, float chance) {
		if (attemptsUsed >= AriseConfig.MAX_ATTEMPTS) return Outcome.EXHAUSTED;
		if (roll < chance) return Outcome.SUCCESS;
		return attemptsUsed + 1 >= AriseConfig.MAX_ATTEMPTS ? Outcome.EXHAUSTED : Outcome.RETRY;
	}

	/** Peluang menurun linear setelah masa tenggang. */
	public static float chanceAt(int ageTicks) {
		float span = AriseConfig.CHANCE_DECAY_END_TICKS - AriseConfig.CHANCE_GRACE_TICKS;
		float passed = Math.min(1.0F, Math.max(0, ageTicks - AriseConfig.CHANCE_GRACE_TICKS) / span);
		return AriseConfig.EXTRACTION_CHANCE - (AriseConfig.EXTRACTION_CHANCE - AriseConfig.CHANCE_FLOOR) * passed;
	}

	public static boolean hasCapacity(int owned) {
		return owned < AriseConfig.MAX_SHADOWS;
	}

	private ExtractionRules() {
	}
}
