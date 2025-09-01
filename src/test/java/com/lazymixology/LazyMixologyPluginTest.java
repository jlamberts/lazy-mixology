package com.lazymixology;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public class LazyMixologyPluginTest
{
	public static void main(String[] args) throws Exception
	{
		ExternalPluginManager.loadBuiltin(LazyMixologyPlugin.class);
		RuneLite.main(args);
	}
}