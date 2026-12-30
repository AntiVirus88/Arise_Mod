package arisemod.config;

/** Konstanta gameplay terpusat. Ubah di sini untuk menyeimbangkan mod. */
public final class AriseConfig {
	public static final float EXTRACTION_CHANCE = 0.5F;
	public static final int MAX_ATTEMPTS = 3;
	public static final int MAX_SHADOWS = 6;
	public static final int MAX_PENDING_RITUALS = 8;
	public static final double INTERACT_RANGE = 5.0;
	public static final int ATTEMPT_COOLDOWN_TICKS = 30;
	/** Ritual yang diabaikan selama ini (di chunk termuat) melepaskan loot-nya. */
	public static final int RITUAL_EXPIRY_TICKS = 20 * 60 * 5;
	public static final int RECOVERY_TICKS = 20 * 30;
	public static final int TOGGLE_COOLDOWN_TICKS = 20;
	public static final double LEASH_DISTANCE = 24.0;

	// Linimasa animasi (tick kumulatif), dipakai server dan client.
	public static final int EMERGE_END = 40;
	public static final int HOLD_END = 50;
	public static final int DESCEND_END = 90;
	public static final int TRANSFORM_END = 100;
	public static final int MOVE_END = 150;
	public static final int AWAKENING_TICKS = 170;

	private AriseConfig() {
	}
}
