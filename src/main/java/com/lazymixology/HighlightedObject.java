package com.lazymixology;

import net.runelite.api.TileObject;
import java.awt.Color;

public class HighlightedObject {
    private final TileObject object;
    private final Color color;
    private final int outlineWidth;
    private final int feather;

    public HighlightedObject(TileObject object, Color color, int outlineWidth, int feather) {
        this.object = object;
        this.color = color;
        this.outlineWidth = outlineWidth;
        this.feather = feather;
    }

    public TileObject getObject() {
        return object;
    }

    public Color getColor() {
        return color;
    }

    public int getOutlineWidth() {
        return outlineWidth;
    }

    public int getFeather() {
        return feather;
    }
}