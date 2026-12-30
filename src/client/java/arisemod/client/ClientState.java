package arisemod.client;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

import arisemod.config.AriseConfig;
import arisemod.network.AriseNetwork;

/** Salinan data dari server, hanya untuk ditampilkan. */
public final class ClientState {
	public static List<AriseNetwork.ShadowView> shadows = List.of();
	public static List<AriseNetwork.RitualView> rituals = List.of();
	private static AriseNetwork.ResultPayload result;
	private static long resultAt;

	public static void setResult(AriseNetwork.ResultPayload payload) {
		result = payload;
		resultAt = System.currentTimeMillis();
	}

	/** Hasil yang tiba sejak waktu tertentu, supaya hasil lama tidak ikut tampil. */
	public static AriseNetwork.ResultPayload resultSince(long time) {
		return result != null && resultAt >= time ? result : null;
	}

	public static AriseNetwork.RitualView nearestRitual() {
		Minecraft minecraft = Minecraft.getInstance();
		LocalPlayer player = minecraft.player;
		if (player == null || minecraft.level == null) return null;
		String dimension = minecraft.level.dimension().identifier().toString();
		AriseNetwork.RitualView best = null;
		double bestDistance = AriseConfig.INTERACT_RANGE * AriseConfig.INTERACT_RANGE;
		for (AriseNetwork.RitualView ritual : rituals) {
			if (!ritual.dimension().equals(dimension)) continue;
			double distance = player.distanceToSqr(ritual.x(), ritual.y(), ritual.z());
			if (distance <= bestDistance) {
				best = ritual;
				bestDistance = distance;
			}
		}
		return best;
	}

	public static void clear() {
		shadows = List.of();
		rituals = List.of();
		result = null;
	}

	private ClientState() {
	}
}
