package arisemod.data;

public enum ShadowType {
	ZOMBIE("zombie", "Zombie", "Zombie", "zombie_head"),
	SKELETON("skeleton", "Skeleton", "Skeleton", "skeleton_skull"),
	CREEPER("creeper", "Creeper", "Creeper", "creeper_head"),
	SPIDER("spider", "Spider", "Spider", "spider_spawn_egg"),
	ENDERMAN("enderman", "Enderman", "Enderman", "enderman_spawn_egg"),
	HUSK("husk", "Husk", "Husk", "husk_spawn_egg"),
	DROWNED("drowned", "Drowned", "Drowned", "drowned_spawn_egg"),
	STRAY("stray", "Stray", "Stray", "stray_spawn_egg"),
	BLAZE("blaze", "Blaze", "Blaze", "blaze_spawn_egg"),
	WITHER_SKELETON("wither_skeleton", "Wither Skeleton", "Wither", "wither_skeleton_skull"),
	ZOMBIE_VILLAGER("zombie_villager", "Zombie Villager", "Villager", "zombie_villager_spawn_egg");

	/** Id vanilla tipe entity, label penuh, label pendek untuk slot, dan item ikon. */
	public final String id;
	public final String label;
	public final String shortLabel;
	public final String icon;

	ShadowType(String id, String label, String shortLabel, String icon) {
		this.id = id;
		this.label = label;
		this.shortLabel = shortLabel;
		this.icon = icon;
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
