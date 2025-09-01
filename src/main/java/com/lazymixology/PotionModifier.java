package com.lazymixology;

public enum PotionModifier {
	CRYSTALISED("Crystalised", "Alembic", AlchemyObject.ALEMBIC),
	CONCENTRATED("Concentrated", "Retort", AlchemyObject.RETORT),
	HOMOGENISED("Homogenised", "Agitator", AlchemyObject.AGITATOR);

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

	@Override
	public String toString() {
		return displayName;
	}
}