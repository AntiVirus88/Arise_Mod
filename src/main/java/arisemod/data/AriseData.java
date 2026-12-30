package arisemod.data;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.UUIDUtil;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import arisemod.Arise;

/** Seluruh data mod, disimpan terpisah di data/arise/ tanpa menyentuh chunk. */
public final class AriseData extends SavedData {
	private static final Codec<AriseData> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.unboundedMap(UUIDUtil.STRING_CODEC, ShadowRecord.CODEC.listOf()).fieldOf("players").forGetter(d -> d.shadows),
			RitualRecord.CODEC.listOf().fieldOf("rituals").forGetter(d -> List.copyOf(d.rituals.values()))
	).apply(i, AriseData::new));

	private static final SavedDataType<AriseData> TYPE = new SavedDataType<>(Arise.id("shadows"), AriseData::new, CODEC, null);

	private final Map<UUID, List<ShadowRecord>> shadows = new HashMap<>();
	public final Map<UUID, RitualRecord> rituals = new LinkedHashMap<>();

	public AriseData() {
	}

	private AriseData(Map<UUID, List<ShadowRecord>> players, List<RitualRecord> pending) {
		players.forEach((owner, list) -> shadows.put(owner, new ArrayList<>(list)));
		pending.forEach(ritual -> rituals.put(ritual.id, ritual));
	}

	public static AriseData get(MinecraftServer server) {
		return server.getDataStorage().computeIfAbsent(TYPE);
	}

	public List<ShadowRecord> shadows(UUID owner) {
		return shadows.computeIfAbsent(owner, key -> new ArrayList<>());
	}

	/** Setelah restart tidak ada entity bayangan yang tersisa, jadi status sementara direset. */
	public void resetTransientStates() {
		for (List<ShadowRecord> list : shadows.values()) {
			for (ShadowRecord record : list) {
				if (record.state == ShadowState.ACTIVE || record.state == ShadowState.AWAKENING || record.state == ShadowState.SUMMONING) {
					record.state = ShadowState.STORED;
					record.timer = 0;
				}
			}
		}
		setDirty();
	}
}
