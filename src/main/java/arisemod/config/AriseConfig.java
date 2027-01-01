package arisemod.config;

/** Konstanta gameplay terpusat. Ubah di sini untuk menyeimbangkan mod. */
public final class AriseConfig {
	/** Peluang penuh saat mob baru mati, turun sampai batas bawah seiring waktu. */
	public static final float EXTRACTION_CHANCE = 0.5F;
	public static final float CHANCE_FLOOR = 0.10F;
	public static final int CHANCE_GRACE_TICKS = 20 * 5;
	public static final int CHANCE_DECAY_END_TICKS = 20 * 120;
	public static final int MAX_ATTEMPTS = 3;
	public static final int MAX_SHADOWS = 15;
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

	// Summon: lingkaran di pemain, menyebar, lalu bayangan naik (tick kumulatif).
	public static final int SUMMON_OPEN_END = 10;
	public static final int SUMMON_SPREAD_END = 18;
	public static final int SUMMON_TICKS = 36;
	// Recall: bayangan turun, lalu lingkarannya kembali ke pemain.
	public static final int RECALL_SINK_END = 14;
	public static final int RECALL_TICKS = 32;
	/** Jeda tegang di panel sebelum percobaan ekstraksi dikirim ke server. */
	public static final int EXTRACTION_WAIT_MS = 800;

	public static final double GUARD_RADIUS = 10.0;
	/** Bayangan Guard yang tersangkut sejauh ini dipindahkan kembali ke posnya. */
	public static final double GUARD_STRAY_LIMIT = 14.0;
	/** Saat pulang, Guard baru boleh bertarung lagi setelah sedekat ini dengan pos. */
	public static final double GUARD_HOME_RADIUS = 3.0;
	public static final int GUARD_STUCK_SECONDS = 5;
	/** Pos Guard yang lebih jauh dari ini saat summon dipindah ke posisi pemain. */
	public static final double GUARD_RESUMMON_RANGE = 32.0;
	public static final double ATTACK_RADIUS = 20.0;
	/** Mode Attack langsung menyerang mob hostile yang terlihat dalam jarak ini dari pemain. */
	public static final double ENGAGE_RADIUS = 12.0;

	private AriseConfig() {
	}
}
