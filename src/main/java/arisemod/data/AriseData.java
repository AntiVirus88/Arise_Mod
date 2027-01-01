package arisemod.data;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.UUIDUtil;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import arisemod.Arise;

/**
 * Seluruh data mod, disimpan terpisah di data/arise/ tanpa menyentuh chunk.
 * Entri yang tidak bisa dibaca (tipe atau item tak dikenal) disimpan mentah dan
 * ditulis kembali apa adanya, tidak dibuang atau diubah.
 */
public final class AriseData extends SavedData {
	private static final int CONSUMED_LIMIT = 256;

	/** Ritual yang berakhir dengan bayangan; keep = barang pemain yang harus tetap ada. */
	private record Consumed(UUID id, List<ItemStack> keep) {
		static final Codec<Consumed> CODEC = RecordCodecBuilder.create(i -> i.group(
				UUIDUtil.STRING_CODEC.fieldOf("id").forGetter(Consumed::id),
				ItemStack.OPTIONAL_CODEC.listOf().fieldOf("keep").forGetter(Consumed::keep)
		).apply(i, Consumed::new));
	}

	private static final Codec<Either<ShadowRecord, Dynamic<?>>> SHADOW = Codec.either(ShadowRecord.CODEC, Codec.PASSTHROUGH);
	private static final Codec<Either<RitualRecord, Dynamic<?>>> RITUAL = Codec.either(RitualRecord.CODEC, Codec.PASSTHROUGH);

	public static final Codec<AriseData> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.INT.optionalFieldOf("data_version", 1).forGetter(d -> d.version),
			Codec.unboundedMap(UUIDUtil.STRING_CODEC, SHADOW.listOf()).fieldOf("players").forGetter(AriseData::encodePlayers),
			RITUAL.listOf().fieldOf("rituals").forGetter(AriseData::encodeRituals),
			Consumed.CODEC.listOf().optionalFieldOf("consumed", List.of()).forGetter(AriseData::encodeConsumed)
	).apply(i, AriseData::new));

	private static final SavedDataType<AriseData> TYPE = new SavedDataType<>(Arise.id("shadows"), AriseData::new, CODEC, null);

	private final Map<UUID, List<ShadowRecord>> shadows = new HashMap<>();
	private final Map<UUID, List<Dynamic<?>>> unknownShadows = new HashMap<>();
	public final Map<UUID, RitualRecord> rituals = new LinkedHashMap<>();
	private final List<Dynamic<?>> unknownRituals = new ArrayList<>();
	private final LinkedHashMap<UUID, List<ItemStack>> consumed = new LinkedHashMap<>();
	private int version = DataRules.CURRENT_VERSION;

	public AriseData() {
	}

	private AriseData(int loadedVersion, Map<UUID, List<Either<ShadowRecord, Dynamic<?>>>> players,
			List<Either<RitualRecord, Dynamic<?>>> pending, List<Consumed> done) {
		version = Math.max(loadedVersion, DataRules.CURRENT_VERSION);
		if (loadedVersion > DataRules.CURRENT_VERSION) {
			Arise.LOGGER.warn("Data Arise berasal dari versi lebih baru ({}). Cadangan ada di data/arise/.", loadedVersion);
		}
		done.forEach(c -> consumed.put(c.id(), c.keep()));

		Set<UUID> seen = new HashSet<>();
		players.forEach((owner, entries) -> {
			List<ShadowRecord> known = shadows.computeIfAbsent(owner, key -> new ArrayList<>());
			for (Either<ShadowRecord, Dynamic<?>> entry : entries) {
				entry.ifLeft(record -> {
					// Id yang sama tidak boleh muncul dua kali.
					if (seen.add(record.id)) known.add(record);
					else Arise.LOGGER.warn("Bayangan duplikat dibuang: {}", record.id);
				}).ifRight(raw -> unknownShadows.computeIfAbsent(owner, key -> new ArrayList<>()).add(raw));
			}
		});
		for (Either<RitualRecord, Dynamic<?>> entry : pending) {
			entry.ifLeft(ritual -> {
				// Bayangannya sudah dimiliki: ritual ini sudah selesai.
				if (seen.contains(ritual.shadow.id)) markConsumed(ritual.id, List.of());
				else rituals.put(ritual.id, ritual);
			}).ifRight(unknownRituals::add);
		}
		if (loadedVersion < DataRules.CURRENT_VERSION) {
			Arise.LOGGER.info("Data Arise dimigrasikan dari versi {} ke {}.", loadedVersion, DataRules.CURRENT_VERSION);
			setDirty();
		}
	}

	private Map<UUID, List<Either<ShadowRecord, Dynamic<?>>>> encodePlayers() {
		Map<UUID, List<Either<ShadowRecord, Dynamic<?>>>> out = new HashMap<>();
		shadows.forEach((owner, list) -> {
			List<Either<ShadowRecord, Dynamic<?>>> entries = out.computeIfAbsent(owner, key -> new ArrayList<>());
			list.forEach(record -> entries.add(Either.left(record)));
		});
		unknownShadows.forEach((owner, list) -> {
			List<Either<ShadowRecord, Dynamic<?>>> entries = out.computeIfAbsent(owner, key -> new ArrayList<>());
			list.forEach(raw -> entries.add(Either.right(raw)));
		});
		return out;
	}

	private List<Either<RitualRecord, Dynamic<?>>> encodeRituals() {
		List<Either<RitualRecord, Dynamic<?>>> out = new ArrayList<>();
		rituals.values().forEach(ritual -> out.add(Either.left(ritual)));
		unknownRituals.forEach(raw -> out.add(Either.right(raw)));
		return out;
	}

	private List<Consumed> encodeConsumed() {
		List<Consumed> out = new ArrayList<>();
		consumed.forEach((id, keep) -> out.add(new Consumed(id, keep)));
		return out;
	}

	public static AriseData get(MinecraftServer server) {
		return server.getDataStorage().computeIfAbsent(TYPE);
	}

	/**
	 * Tulis ke disk sekarang, sebelum chunk sempat tersimpan. Dipakai setiap transaksi
	 * loot, sehingga setelah crash data tidak pernah lebih lama daripada dunia.
	 */
	public void commit(MinecraftServer server) {
		setDirty();
		try {
			server.getDataStorage().saveAndJoin();
		} catch (RuntimeException e) {
			Arise.LOGGER.error("Gagal menulis data Arise; akan dicoba lagi saat autosave", e);
			setDirty();
		}
	}

	public void markConsumed(UUID ritual, List<ItemStack> keep) {
		consumed.put(ritual, new ArrayList<>(keep));
		DataRules.trim(consumed, CONSUMED_LIMIT);
		setDirty();
	}

	/** @return null bila ritual tidak pernah menghasilkan bayangan */
	public List<ItemStack> consumedKeep(UUID ritual) {
		return consumed.get(ritual);
	}

	public List<ShadowRecord> shadows(UUID owner) {
		return shadows.computeIfAbsent(owner, key -> new ArrayList<>());
	}

	public int unknownCount(UUID owner) {
		List<Dynamic<?>> list = unknownShadows.get(owner);
		return list == null ? 0 : list.size();
	}

	/** Slot terpakai, termasuk entri tak dikenal yang masih disimpan. */
	public int count(UUID owner) {
		return shadows(owner).size() + unknownCount(owner);
	}

	/** Setelah restart tidak ada entity bayangan yang tersisa, jadi status sementara direset. */
	public void resetTransientStates() {
		for (List<ShadowRecord> list : shadows.values()) {
			for (ShadowRecord record : list) {
				if (record.state == ShadowState.ACTIVE || record.state == ShadowState.AWAKENING
						|| record.state == ShadowState.SUMMONING) {
					record.state = ShadowState.STORED;
					record.timer = 0;
				}
			}
		}
		setDirty();
	}
}
