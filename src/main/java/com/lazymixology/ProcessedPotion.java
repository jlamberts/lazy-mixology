package com.lazymixology;

import java.util.Objects;

/**
 * Represents a processed potion with its specific modifier type.
 * Used to track which modifier was applied during processing.
 */
public class ProcessedPotion {
	private final PotionType type;
	private final PotionModifier modifier;
	private int quantity;

	public ProcessedPotion(PotionType type, PotionModifier modifier, int quantity) {
		this.type = type;
		this.modifier = modifier;
		this.quantity = quantity;
	}

	public PotionType getType() {
		return type;
	}

	public PotionModifier getModifier() {
		return modifier;
	}

	public int getQuantity() {
		return quantity;
	}

	public void setQuantity(int quantity) {
		this.quantity = quantity;
	}

	public void addQuantity(int amount) {
		this.quantity += amount;
	}

	public void removeQuantity(int amount) {
		this.quantity = Math.max(0, this.quantity - amount);
	}

	/**
	 * Creates a key for tracking this specific potion type + modifier combination
	 */
	public String getKey() {
		return type.getAbbreviation() + ":" + modifier.name();
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj) return true;
		if (obj == null || getClass() != obj.getClass()) return false;
		ProcessedPotion that = (ProcessedPotion) obj;
		return type == that.type && modifier == that.modifier;
	}

	@Override
	public int hashCode() {
		return Objects.hash(type, modifier);
	}

	@Override
	public String toString() {
		return String.format("%s:%s (x%d)", type.getAbbreviation(), modifier.name(), quantity);
	}
}