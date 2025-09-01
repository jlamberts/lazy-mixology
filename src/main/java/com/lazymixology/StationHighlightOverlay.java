package com.lazymixology;

import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.outline.ModelOutlineRenderer;

import javax.inject.Inject;
import java.awt.Dimension;
import java.awt.Graphics2D;

public class StationHighlightOverlay extends Overlay {

    private final LazyMixologyPlugin plugin;
    private final ModelOutlineRenderer modelOutlineRenderer;

    @Inject
    StationHighlightOverlay(LazyMixologyPlugin plugin, ModelOutlineRenderer modelOutlineRenderer) {
        this.plugin = plugin;
        this.modelOutlineRenderer = modelOutlineRenderer;
        setPosition(OverlayPosition.DYNAMIC);
        setLayer(OverlayLayer.ABOVE_SCENE);
    }

    @Override
    public Dimension render(Graphics2D graphics) {
        if (!plugin.isInLab()) {
            return null;
        }

        // Render all highlighted objects
        for (var highlightedObject : plugin.getHighlightedObjects().values()) {
            modelOutlineRenderer.drawOutline(
                highlightedObject.getObject(), 
                highlightedObject.getOutlineWidth(), 
                highlightedObject.getColor(), 
                highlightedObject.getFeather()
            );
        }
        
        return null;
    }
}