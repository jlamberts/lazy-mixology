package com.lazymixology;

import java.util.HashMap;
import java.util.Map;

import static com.lazymixology.PotionComponent.*;

public enum PotionType {
	// The 7 core potion types specified in requirements
	MMA("Mystic Mana Amalgam", 30003, 30022, MOX, MOX, AGA),
	MML("Marley's Moonlight", 30004, 30023, MOX, MOX, LYE),
	AAM("Azure Aura Mix", 30007, 30026, AGA, AGA, MOX),
	ALA("Aqualux Amalgam", 30006, 30025, AGA, LYE, AGA),
	MLL("Megalite Liquid", 30009, 30029, MOX, LYE, LYE),
	ALL("Anti-Leech Lotion", 30008, 30028, AGA, LYE, LYE),
	MAL("Mixalot", 30010, 30030, MOX, AGA, LYE);

	private final String displayName;
	private final int baseItemId;
	private final int modifiedItemId;
	private final PotionComponent[] recipe;
	private final String abbreviation;

	private static final Map<Integer, PotionType> BY_BASE_ITEM_ID = new HashMap<>();
	private static final Map<Integer, PotionType> BY_MODIFIED_ITEM_ID = new HashMap<>();
	private static final Map<String, PotionType> BY_ABBREVIATION = new HashMap<>();

	static {
		for (PotionType type : values()) {
			BY_BASE_ITEM_ID.put(type.baseItemId, type);
			BY_MODIFIED_ITEM_ID.put(type.modifiedItemId, type);
			BY_ABBREVIATION.put(type.abbreviation, type);
		}
	}

	PotionType(String displayName, int baseItemId, int modifiedItemId, PotionComponent... recipe) {
		this.displayName = displayName;
		this.baseItemId = baseItemId;
		this.modifiedItemId = modifiedItemId;
		this.recipe = recipe;
		
		// Generate abbreviation from recipe components
		StringBuilder sb = new StringBuilder();
		for (PotionComponent component : recipe) {
			sb.append(component.getCharacter());
		}
		this.abbreviation = sb.toString();
	}

	public String getDisplayName() {
		return displayName;
	}

	public int getBaseItemId() {
		return baseItemId;
	}

	public int getModifiedItemId() {
		return modifiedItemId;
	}

	public PotionComponent[] getRecipe() {
		return recipe.clone();
	}

	public String getAbbreviation() {
		return abbreviation;
	}

	public static PotionType fromBaseItemId(int itemId) {
		return BY_BASE_ITEM_ID.get(itemId);
	}

	public static PotionType fromModifiedItemId(int itemId) {
		return BY_MODIFIED_ITEM_ID.get(itemId);
	}

	public static PotionType fromAbbreviation(String abbreviation) {
		return BY_ABBREVIATION.get(abbreviation);
	}

	public static PotionType fromItemId(int itemId) {
		PotionType type = fromBaseItemId(itemId);
		return type != null ? type : fromModifiedItemId(itemId);
	}

	@Override
	public String toString() {
		return abbreviation;
	}
}