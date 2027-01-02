package arisemod.shadow;

import arisemod.data.ShadowType;

/** Gerakan kecil saat diam, berbeda tiap jenis. Murni matematika; dipakai renderer client. */
public final class IdleMotion {
	/** @return {yaw derajat, pitch derajat, roll derajat, naik-turun dalam block} */
	public static float[] at(ShadowType type, float age, int seed) {
		float t = age + Math.floorMod(seed * 37, 200); // tidak serempak
		return switch (type) {
			case ZOMBIE -> motion(0, 8 * positive(t, 90), 2 * wave(t, 70), 0);
			case SKELETON -> motion(30 * wave(t, 120), 0, 0, 0);
			case CREEPER -> motion(10 * wave(t, 100), 0, 0, 0.02F * positive(t, 40));
			case SPIDER -> motion(8 * wave(t, 60), 0, 0, 0.03F * positive(t, 24));
			case ENDERMAN -> motion(15 * wave(t, 200), 5 * wave(t, 160), wave(t, 180), 0);
			case HUSK -> motion(0, 3 * wave(t, 140), 4 * wave(t, 110), 0);
			case DROWNED -> motion(0, 0, 3 * wave(t, 60), 0.04F * positive(t, 60));
			case STRAY -> motion(20 * wave(t, 150), 5 * wave(t, 75), 0, 0);
			case BLAZE -> motion(0, 0, 0, 0.12F * positive(t, 50));
			case WITHER_SKELETON -> motion(15 * wave(t, 130), 6 * wave(t, 80), 0, 0);
			case ZOMBIE_VILLAGER -> motion(0, 10 * wave(t, 60), 2 * wave(t, 120), 0);
			case CAVE_SPIDER -> motion(12 * wave(t, 40), 0, 0, 0.02F * positive(t, 16));
			case BOGGED -> motion(20 * wave(t, 140), 0, 3 * wave(t, 90), 0);
			case PARCHED -> motion(25 * wave(t, 110), 4 * wave(t, 95), 0, 0);
			case VINDICATOR -> motion(12 * wave(t, 80), 0, 0, 0);
			case ZOMBIFIED_PIGLIN -> motion(0, 8 * wave(t, 75), 2 * wave(t, 150), 0);
			case PILLAGER -> motion(18 * wave(t, 90), 0, 0, 0);
			case PIGLIN -> motion(10 * wave(t, 70), 5 * wave(t, 130), 0, 0);
			case PIGLIN_BRUTE -> motion(6 * wave(t, 120), 0, 2 * wave(t, 120), 0);
			case WITCH -> motion(12 * wave(t, 160), 6 * wave(t, 55), 0, 0);
			case HOGLIN -> motion(0, 6 * positive(t, 80), 0, 0);
			case ZOGLIN -> motion(5 * wave(t, 30), 5 * positive(t, 60), 0, 0);
		};
	}

	private static float[] motion(float yaw, float pitch, float roll, float bob) {
		return new float[] {yaw, pitch, roll, bob};
	}

	private static float wave(float t, float period) {
		return (float) Math.sin(t * Math.PI * 2 / period);
	}

	private static float positive(float t, float period) {
		return 0.5F + 0.5F * wave(t, period);
	}

	private IdleMotion() {
	}
}
