package arisemod.data;

public enum ShadowType {
	ZOMBIE("zombie", "Zombie", "Zombie", "zombie_head"),
	SKELETON("skeleton", "Skeleton", "Skeleton", "skeleton_skull", "bow"),
	CREEPER("creeper", "Creeper", "Creeper", "creeper_head"),
	SPIDER("spider", "Spider", "Spider", "spider_spawn_egg"),
	ENDERMAN("enderman", "Enderman", "Enderman", "enderman_spawn_egg"),
	HUSK("husk", "Husk", "Husk", "husk_spawn_egg"),
	DROWNED("drowned", "Drowned", "Drowned", "drowned_spawn_egg"),
	STRAY("stray", "Stray", "Stray", "stray_spawn_egg", "bow"),
	BLAZE("blaze", "Blaze", "Blaze", "blaze_spawn_egg"),
	WITHER_SKELETON("wither_skeleton", "Wither Skeleton", "Wither", "wither_skeleton_skull", "stone_sword"),
	ZOMBIE_VILLAGER("zombie_villager", "Zombie Villager", "Villager", "zombie_villager_spawn_egg"),
	CAVE_SPIDER("cave_spider", "Cave Spider", "Cave", "cave_spider_spawn_egg"),
	BOGGED("bogged", "Bogged", "Bogged", "bogged_spawn_egg", "bow"),
	PARCHED("parched", "Parched", "Parched", "parched_spawn_egg", "bow"),
	VINDICATOR("vindicator", "Vindicator", "Vindic.", "vindicator_spawn_egg", "iron_axe"),
	ZOMBIFIED_PIGLIN("zombified_piglin", "Zombified Piglin", "Z.Piglin", "zombified_piglin_spawn_egg", "golden_sword", true),
	PILLAGER("pillager", "Pillager", "Pillager", "pillager_spawn_egg", "crossbow"),
	PIGLIN("piglin", "Piglin", "Piglin", "piglin_spawn_egg", "golden_sword"),
	PIGLIN_BRUTE("piglin_brute", "Piglin Brute", "Brute", "piglin_brute_spawn_egg", "golden_axe"),
	WITCH("witch", "Witch", "Witch", "witch_spawn_egg"),
	HOGLIN("hoglin", "Hoglin", "Hoglin", "hoglin_spawn_egg"),
	ZOGLIN("zoglin", "Zoglin", "Zoglin", "zoglin_spawn_egg");

	/** Id vanilla tipe entity, label penuh, label pendek untuk slot, dan item ikon. */
	public final String id;
	public final String label;
	public final String shortLabel;
	public final String icon;
	/** Id item bawaan bila mob mati tanpa senjata tercatat; null bila tidak perlu. */
	public final String weapon;
	/** Netral: tidak menyerang lebih dulu. */
	public final boolean neutral;

	ShadowType(String id, String label, String shortLabel, String icon) {
		this(id, label, shortLabel, icon, null, false);
	}

	ShadowType(String id, String label, String shortLabel, String icon, String weapon) {
		this(id, label, shortLabel, icon, weapon, false);
	}

	ShadowType(String id, String label, String shortLabel, String icon, String weapon, boolean neutral) {
		this.id = id;
		this.label = label;
		this.shortLabel = shortLabel;
		this.icon = icon;
		this.weapon = weapon;
		this.neutral = neutral;
	}

	/** @return null untuk nama tak dikenal; dipakai saat membaca data. */
	public static ShadowType find(String name) {
		for (ShadowType type : values()) {
			if (type.name().equals(name)) return type;
		}
		return null;
	}

	public static ShadowType byName(String name) {
		for (ShadowType type : values()) {
			if (type.name().equals(name)) return type;
		}
		return ZOMBIE;
	}
}
