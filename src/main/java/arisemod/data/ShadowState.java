package arisemod.data;

public enum ShadowState {
	STORED("Tersimpan"), ACTIVE("Aktif"), RECOVERING("Pemulihan"), AWAKENING("Bangkit"), SUMMONING("Muncul");

	public final String label;

	ShadowState(String label) {
		this.label = label;
	}

	public static ShadowState byName(String name) {
		for (ShadowState state : values()) {
			if (state.name().equals(name)) return state;
		}
		return STORED;
	}
}
