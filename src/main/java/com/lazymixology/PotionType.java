package com.lazymixology;

import java.util.HashMap;
import java.util.Map;
import net.runelite.api.gameval.ItemID;

import static com.lazymixology.PotionComponent.*;

public enum PotionType {
	// Complete potion types in game order (matching reference implementation)
	MAMMOTH_MIGHT_MIX("Mammoth-might mix", ItemID.MM_POTION_MMM_UNFINISHED, ItemID.MM_POTION_MMM_FINISHED, MOX, MOX, MOX),
	MYSTIC_MANA_AMALGAM("Mystic mana amalgam", ItemID.MM_POTION_MMA_UNFINISHED, ItemID.MM_POTION_MMA_FINISHED, MOX, MOX, AGA), // MMA
	MARLEYS_MOONLIGHT("Marley's moonlight", ItemID.MM_POTION_MML_UNFINISHED, ItemID.MM_POTION_MML_FINISHED, MOX, MOX, LYE),    // MML
	ALCO_AUGMENTATOR("Alco-augmentator", ItemID.MM_POTION_AAA_UNFINISHED, ItemID.MM_POTION_AAA_FINISHED, AGA, AGA, AGA),
	AZURE_AURA_MIX("Azure aura mix", ItemID.MM_POTION_AAM_UNFINISHED, ItemID.MM_POTION_AAM_FINISHED, AGA, AGA, MOX),           // AAM
	AQUALUX_AMALGAM("Aqualux amalgam", ItemID.MM_POTION_AAL_UNFINISHED, ItemID.MM_POTION_AAL_FINISHED, AGA, LYE, AGA),         // ALA
	LIPLACK_LIQUOR("Liplack liquor", ItemID.MM_POTION_LLL_UNFINISHED, ItemID.MM_POTION_LLL_FINISHED, LYE, LYE, LYE),
	MEGALITE_LIQUID("Megalite liquid", ItemID.MM_POTION_LLM_UNFINISHED, ItemID.MM_POTION_LLM_FINISHED, MOX, LYE, LYE),         // MLL
	ANTI_LEECH_LOTION("Anti-leech lotion", ItemID.MM_POTION_LLA_UNFINISHED, ItemID.MM_POTION_LLA_FINISHED, AGA, LYE, LYE),     // ALL
	MIXALOT("Mixalot", ItemID.MM_POTION_MAL_UNFINISHED, ItemID.MM_POTION_MAL_FINISHED, MOX, AGA, LYE);                         // MAL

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

	public static PotionType fromIdx(int index) {
		PotionType[] values = values();
		if (index < 0 || index >= values.length) {
			return null;
		}
		return values[index];
	}

	@Override
	public String toString() {
		return abbreviation;
	}
}