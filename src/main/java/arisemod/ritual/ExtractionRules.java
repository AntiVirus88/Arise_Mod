package arisemod.ritual;

import arisemod.config.AriseConfig;

/** Aturan murni tanpa dependensi Minecraft, supaya bisa diuji terpisah. */
public final class ExtractionRules {
	public enum Outcome { SUCCESS, RETRY, EXHAUSTED }

	/**
	 * @param attemptsUsed percobaan yang sudah terpakai sebelum percobaan ini
	 * @param roll         angka acak 0 (inklusif) sampai 1 (eksklusif)
	 */
	public static Outcome resolve(int attemptsUsed, float roll) {
		if (attemptsUsed >= AriseConfig.MAX_ATTEMPTS) return Outcome.EXHAUSTED;
		if (roll < AriseConfig.EXTRACTION_CHANCE) return Outcome.SUCCESS;
		return attemptsUsed + 1 >= AriseConfig.MAX_ATTEMPTS ? Outcome.EXHAUSTED : Outcome.RETRY;
	}

	public static boolean hasCapacity(int owned) {
		return owned < AriseConfig.MAX_SHADOWS;
	}

	private ExtractionRules() {
	}
}
