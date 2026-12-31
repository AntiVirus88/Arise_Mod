package arisemod.data;

/** Perintah per bayangan. */
public enum ShadowMode {
	ATTACK("Attack"), GUARD("Guard");

	public final String label;

	ShadowMode(String label) {
		this.label = label;
	}

	public static ShadowMode byName(String name) {
		return GUARD.name().equals(name) ? GUARD : ATTACK;
	}
}
