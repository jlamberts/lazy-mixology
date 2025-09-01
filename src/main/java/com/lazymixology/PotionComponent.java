package com.lazymixology;

public enum PotionComponent {
	MOX('M', "03a9f4"),
	AGA('A', "00e676"),
	LYE('L', "e91e63");

	private final char character;
	private final String colorHex;

	PotionComponent(char character, String colorHex) {
		this.character = character;
		this.colorHex = colorHex;
	}

	public char getCharacter() {
		return character;
	}

	public String getColorHex() {
		return colorHex;
	}

	@Override
	public String toString() {
		return String.valueOf(character);
	}
}