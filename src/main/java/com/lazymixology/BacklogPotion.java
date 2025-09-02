package com.lazymixology;

public class BacklogPotion {
	private final PotionType type;
	private final PotionModifier modifier;
	private final boolean hasBase;
	private final boolean hasProcessed;

	public BacklogPotion(PotionType type, PotionModifier modifier, boolean hasBase, boolean hasProcessed) {
		this.type = type;
		this.modifier = modifier;
		this.hasBase = hasBase;
		this.hasProcessed = hasProcessed;
	}

	public PotionType getType() {
		return type;
	}

	public PotionModifier getModifier() {
		return modifier;
	}

	public boolean hasBase() {
		return hasBase;
	}

	public boolean hasProcessed() {
		return hasProcessed;
	}

	public boolean isComplete() {
		return hasProcessed;  // Complete only if we have processed potions
	}

	public BacklogStatus getStatus() {
		if (isComplete()) {
			return BacklogStatus.COMPLETE;
		} else if (hasBase) {
			return BacklogStatus.NEEDS_PROCESSING;
		} else {
			return BacklogStatus.NEEDS_BASE;
		}
	}

	public String getDisplayName() {
		return type.getAbbreviation() + ": " + modifier.getDisplayName();
	}

	@Override
	public String toString() {
		return getDisplayName() + " (" + getStatus() + ")";
	}

	public enum BacklogStatus {
		COMPLETE("Complete", "00e676"),      // Green
		NEEDS_PROCESSING("Processing", "ffeb3b"),  // Yellow  
		NEEDS_BASE("Missing", "f44336");           // Red

		private final String displayName;
		private final String colorHex;

		BacklogStatus(String displayName, String colorHex) {
			this.displayName = displayName;
			this.colorHex = colorHex;
		}

		public String getDisplayName() {
			return displayName;
		}

		public String getColorHex() {
			return colorHex;
		}
	}
}