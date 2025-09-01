package com.lazymixology;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;

import java.awt.Color;

@ConfigGroup("lazymixology")
public interface LazyMixologyConfig extends Config
{
	@ConfigItem(
		keyName = "greeting",
		name = "Welcome Greeting",
		description = "The message to show to the user when they login"
	)
	default String greeting()
	{
		return "Hello";
	}

	@ConfigSection(
		name = "Station Highlighting",
		description = "Configuration for station highlighting",
		position = 10
	)
	String STATION_HIGHLIGHTING = "stationHighlighting";

	@ConfigItem(
		section = STATION_HIGHLIGHTING,
		keyName = "highlightStations",
		name = "Highlight Processing Stations",
		description = "Highlight stations when you need to process potions there"
	)
	default boolean highlightStations()
	{
		return true;
	}

	@ConfigItem(
		section = STATION_HIGHLIGHTING,
		keyName = "stationHighlightColor",
		name = "Station Highlight Color",
		description = "Color used to highlight processing stations"
	)
	default Color stationHighlightColor()
	{
		return Color.MAGENTA;
	}

	@ConfigItem(
		section = STATION_HIGHLIGHTING,
		keyName = "highlightBorderWidth",
		name = "Highlight Border Width",
		description = "Width of the highlight border around stations"
	)
	default int highlightBorderWidth()
	{
		return 2;
	}

	@ConfigItem(
		section = STATION_HIGHLIGHTING,
		keyName = "highlightFeather",
		name = "Highlight Feather",
		description = "Amount of feathering applied to the highlight border"
	)
	default int highlightFeather()
	{
		return 1;
	}
}
