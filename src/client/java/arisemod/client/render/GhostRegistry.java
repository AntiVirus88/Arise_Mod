package arisemod.client.render;

import java.util.HashMap;
import java.util.Map;

import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;

/** Warna (ARGB) untuk entity visual milik client, per id entity. */
public final class GhostRegistry {
	/** Siluet gelap keunguan untuk bayangan aktif. */
	public static final int SHADOW_TINT = 0xFF4A3380;
	public static final RenderStateDataKey<Integer> TINT = RenderStateDataKey.create(() -> "arise tint");
	public static final Map<Integer, Integer> TINTS = new HashMap<>();

	private GhostRegistry() {
	}
}
