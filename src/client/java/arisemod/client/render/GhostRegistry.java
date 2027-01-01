package arisemod.client.render;

import java.util.HashMap;
import java.util.Map;

import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;

/** Warna (ARGB) untuk entity visual milik client, per id entity. */
public final class GhostRegistry {
	/** Warna pengali hampir hitam; alpha diatur terpisah. */
	public static final int DARK = 0x100E16;
	public static final int SHADOW_TINT = 0xFF000000 | DARK;
	/** {yaw, pitch, roll, bob} gerakan diam, null bila tidak diam. */
	public static final RenderStateDataKey<float[]> IDLE = RenderStateDataKey.create(() -> "arise idle");
	public static final RenderStateDataKey<Integer> TINT = RenderStateDataKey.create(() -> "arise tint");
	public static final Map<Integer, Integer> TINTS = new HashMap<>();

	private GhostRegistry() {
	}
}
