package com.lazymixology;

public enum PotionModifier {
	// Order must match reference implementation (0-based indices)
	HOMOGENISED("Homogenised", "Agitator", AlchemyObject.AGITATOR),     // 0
	CONCENTRATED("Concentrated", "Retort", AlchemyObject.RETORT),        // 1
	CRYSTALISED("Crystalised", "Alembic", AlchemyObject.ALEMBIC);        // 2

	private final String displayName;
	private final String stationName;
	private final AlchemyObject alchemyObject;

	PotionModifier(String displayName, String stationName, AlchemyObject alchemyObject) {
		this.displayName = displayName;
		this.stationName = stationName;
		this.alchemyObject = alchemyObject;
	}

	public String getDisplayName() {
		return displayName;
	}

	public String getStationName() {
		return stationName;
	}

	public AlchemyObject getAlchemyObject() {
		return alchemyObject;
	}

	public static PotionModifier from(int index) {
		PotionModifier[] values = values();
		if (index < 0 || index >= values.length) {
			return null;
		}
		return values[index];
	}

	@Override
	public String toString() {
		return displayName;
	}
}