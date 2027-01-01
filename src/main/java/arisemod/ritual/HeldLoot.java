package arisemod.ritual;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

import arisemod.Arise;
import arisemod.data.AriseData;

/**
 * Loot yang ditahan tetap berupa ItemEntity vanilla di dunia, hanya dikunci.
 * Hanya ada satu salinan, jadi tidak bisa terduplikasi. Jika mod dilepas, hitung
 * mundur pickup vanilla tetap berjalan dan item bisa diambil (sekitar 27 menit).
 */
public final class HeldLoot {
	private static final int LOCK_TICKS = 32000;
	/** Item tertahan yang sedang termuat. Diisi oleh event load dan unload. */
	private static final Set<ItemEntity> LOADED = new LinkedHashSet<>();

	static void lock(ItemEntity item, UUID ritual) {
		item.setAttached(Arise.HELD_LOOT, ritual.toString());
		item.setPickUpDelay(LOCK_TICKS);
		item.setUnlimitedLifetime();
		item.setPermanentlyInvulnerable(true);
	}

	public static void onLoad(Entity entity) {
		if (entity instanceof ItemEntity item && item.getAttached(Arise.HELD_LOOT) != null) LOADED.add(item);
	}

	public static void onUnload(Entity entity) {
		LOADED.remove(entity);
	}

	/** Perpanjang kunci; item yang ritualnya sudah tidak ada dikembalikan ke pemain. */
	public static void tick(MinecraftServer server) {
		if (LOADED.isEmpty()) return;
		AriseData data = AriseData.get(server);
		for (ItemEntity item : List.copyOf(LOADED)) {
			if (item.isRemoved()) {
				LOADED.remove(item);
				continue;
			}
			UUID id = ritualOf(item);
			if (data.rituals.containsKey(id)) {
				item.setPickUpDelay(LOCK_TICKS);
				continue;
			}
			List<ItemStack> keep = data.consumedKeep(id);
			if (keep == null || keep.stream().anyMatch(stack -> ItemStack.matches(stack, item.getItem()))) {
				free(item);
			} else {
				// Ritual ini sudah menjadi bayangan (dunia sempat mundur): jangan beri loot lagi.
				LOADED.remove(item);
				item.discard();
			}
		}
	}

	/**
	 * Ekstraksi berhasil: item yang cocok dengan {@code giveBack} (milik pemain yang
	 * dipungut mob) dikembalikan, sisanya digantikan oleh bayangan.
	 */
	static void consume(UUID ritual, Predicate<ItemStack> giveBack) {
		for (ItemEntity item : List.copyOf(LOADED)) {
			if (item.isRemoved() || !ritual.equals(ritualOf(item))) continue;
			if (giveBack.test(item.getItem())) {
				free(item);
			} else {
				LOADED.remove(item);
				item.discard();
			}
		}
	}

	/** Ganti dengan item vanilla biasa di tempat yang sama. */
	private static void free(ItemEntity item) {
		if (!(item.level() instanceof ServerLevel level) || item.getItem().isEmpty()) return;
		ItemEntity fresh = new ItemEntity(level, item.getX(), item.getY() + 0.1, item.getZ(), item.getItem().copy());
		if (item.isInLava()) fresh.setPermanentlyInvulnerable(true); // jangan sampai terbakar
		if (level.addFreshEntity(fresh)) {
			LOADED.remove(item);
			item.discard();
		}
	}

	private static UUID ritualOf(ItemEntity item) {
		try {
			return UUID.fromString(item.getAttached(Arise.HELD_LOOT));
		} catch (IllegalArgumentException | NullPointerException e) {
			return new UUID(0, 0);
		}
	}

	public static void reset() {
		LOADED.clear();
	}

	private HeldLoot() {
	}
}
