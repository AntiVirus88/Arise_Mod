package arisemod.shadow;

/** Titik summon yang diinginkan, relatif terhadap pemain. Murni matematika agar bisa diuji. */
public final class Formation {
	public static final double MIN_RADIUS = 2.0;
	public static final double MAX_RADIUS = 4.0;
	private static final int INNER_RING = 6;

	/** @return {dx, dz} untuk bayangan ke-{@code index} dari {@code count} */
	public static double[] preferred(int index, int count, double yawDegrees) {
		double forward = Math.toRadians(yawDegrees) + Math.PI / 2;
		double angle;
		double radius;
		if (count <= 3) {
			// Busur di depan pemain.
			radius = 2.5;
			angle = forward + (index - (count - 1) / 2.0) * Math.PI / 3;
		} else if (count <= 8) {
			radius = 3.0;
			angle = forward + Math.PI * 2 * index / count;
		} else if (index < INNER_RING) {
			radius = 2.5;
			angle = forward + Math.PI * 2 * index / INNER_RING;
		} else {
			int outer = count - INNER_RING;
			radius = MAX_RADIUS;
			angle = forward + Math.PI * 2 * (index - INNER_RING + 0.5) / outer;
		}
		return new double[] {Math.cos(angle) * radius, Math.sin(angle) * radius};
	}

	private Formation() {
	}
}
