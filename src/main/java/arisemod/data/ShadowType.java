package arisemod.data;

public enum ShadowType {
	ZOMBIE("Zombie"), SKELETON("Skeleton"), CREEPER("Creeper");

	public final String label;

	ShadowType(String label) {
		this.label = label;
	}

	public static ShadowType byName(String name) {
		for (ShadowType type : values()) {
			if (type.name().equals(name)) return type;
		}
		return ZOMBIE;
	}
}
