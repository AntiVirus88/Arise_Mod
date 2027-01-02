package arisemod.data;

import java.util.Iterator;
import java.util.Map;

import arisemod.config.AriseConfig;

/** Validasi nilai dari disk. Murni Java supaya bisa diuji tanpa Minecraft. */
public final class DataRules {
	/** 1 = data sampai 1.0.4, 2 = 1.0.5 (catatan ritual selesai dan entri tak dikenal), 3 = 1.1.0 (traits). */
	public static final int CURRENT_VERSION = 3;

	public static float maxHealth(float value) {
		return Float.isFinite(value) && value > 0 ? Math.min(value, 1024.0F) : 20.0F;
	}

	public static float health(float value, float max) {
		return Float.isFinite(value) ? Math.max(0.0F, Math.min(value, max)) : max;
	}

	public static int attempts(int value) {
		return Math.max(0, Math.min(value, AriseConfig.MAX_ATTEMPTS));
	}

	public static boolean finite(double x, double y, double z) {
		return Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z);
	}

	/** Membuang entri tertua sampai ukuran map tidak melebihi batas. */
	public static <K, V> void trim(Map<K, V> ordered, int limit) {
		Iterator<K> oldest = ordered.keySet().iterator();
		while (ordered.size() > limit && oldest.hasNext()) {
			oldest.next();
			oldest.remove();
		}
	}

	private DataRules() {
	}
}
