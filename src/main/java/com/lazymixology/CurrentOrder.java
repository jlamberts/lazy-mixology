package com.lazymixology;

public class CurrentOrder {
	private final int orderSlot;
	private final PotionType potionType;
	private final PotionModifier modifier;
	private final boolean fulfilled;

	public CurrentOrder(int orderSlot, PotionType potionType, PotionModifier modifier, boolean fulfilled) {
		this.orderSlot = orderSlot;
		this.potionType = potionType;
		this.modifier = modifier;
		this.fulfilled = fulfilled;
	}

	public int getOrderSlot() {
		return orderSlot;
	}

	public PotionType getPotionType() {
		return potionType;
	}

	public PotionModifier getModifier() {
		return modifier;
	}

	public boolean isFulfilled() {
		return fulfilled;
	}

	public String getDisplayName() {
		return (potionType != null ? potionType.getAbbreviation() : "???") + ": " + 
			   (modifier != null ? modifier.getDisplayName() : "???");
	}

	@Override
	public String toString() {
		return "Order " + orderSlot + ": " + getDisplayName() + (fulfilled ? " [DONE]" : "");
	}
}