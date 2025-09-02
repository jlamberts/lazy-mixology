package com.lazymixology;

import com.google.inject.Provides;
import javax.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.InventoryID;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.Player;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.TileObject;
import net.runelite.client.events.ConfigChanged;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.events.WidgetClosed;
import net.runelite.api.events.WidgetLoaded;
import net.runelite.api.widgets.Widget;
import java.awt.Color;
import java.util.*;
import java.util.stream.Collectors;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;

@Slf4j
@PluginDescriptor(
	name = "Lazy Mixology"
)
public class LazyMixologyPlugin extends Plugin
{
	@Inject
	private Client client;

	@Inject
	private LazyMixologyConfig config;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private LazyMixologyOverlay overlay;

	@Inject
	private StationHighlightOverlay stationHighlightOverlay;

	// Mixology detection constants
	private static final int LABS_REGION_ID = 5521;
	private static final int LABS_REGION_PLANE = 0;
	private static final int COMPONENT_POTION_ORDERS_GROUP_ID = 882;

	// Varbit constants for tracking orders
	private static final int VARBIT_POTION_ORDER_1 = 11315;
	private static final int VARBIT_POTION_MODIFIER_1 = 11316;
	private static final int VARBIT_POTION_ORDER_2 = 11317;
	private static final int VARBIT_POTION_MODIFIER_2 = 11318;
	private static final int VARBIT_POTION_ORDER_3 = 11319;
	private static final int VARBIT_POTION_MODIFIER_3 = 11320;

	// Station varbit constants for tracking processing
	private static final int VARBIT_ALEMBIC_POTION = 11342;    // Crystalised processing
	private static final int VARBIT_AGITATOR_POTION = 11340;   // Homogenised processing
	private static final int VARBIT_RETORT_POTION = 11341;     // Concentrated processing

	// Plugin state
	private boolean inLab = false;
	private final Map<Integer, Integer> inventoryPotions = new HashMap<>();
	private List<BacklogPotion> backlogStatus = new ArrayList<>();
	private List<CurrentOrder> currentOrders = new ArrayList<>();
	private LazyMixologyStateManager.ActionSuggestion currentAction;

	// Processing tracking state
	private final Map<String, ProcessedPotion> processedPotions = new HashMap<>();
	private PotionType alembicPotionType;    // What's currently being processed at Alembic
	private PotionType agitatorPotionType;   // What's currently being processed at Agitator  
	private PotionType retortPotionType;     // What's currently being processed at Retort

	// Station highlighting
	private final Map<AlchemyObject, HighlightedObject> highlightedObjects = new LinkedHashMap<>();

	@Override
	protected void startUp() throws Exception
	{
		log.info("Lazy Mixology started!");
		overlayManager.add(overlay);
		overlayManager.add(stationHighlightOverlay);
	}

	@Override
	protected void shutDown() throws Exception
	{
		log.info("Lazy Mixology stopped!");
		overlayManager.remove(overlay);
		overlayManager.remove(stationHighlightOverlay);
		highlightedObjects.clear();
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged gameStateChanged)
	{
		if (gameStateChanged.getGameState() == GameState.LOGGED_IN)
		{
			client.addChatMessage(ChatMessageType.GAMEMESSAGE, "", "Lazy Mixology says " + config.greeting(), null);
		}
		
		if (gameStateChanged.getGameState() == GameState.LOGIN_SCREEN || gameStateChanged.getGameState() == GameState.HOPPING)
		{
			highlightedObjects.clear();
		}
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (!event.getGroup().equals("lazymixology"))
		{
			return;
		}

		if ("highlightStations".equals(event.getKey()))
		{
			if (!config.highlightStations())
			{
				unHighlightAllStations();
			}
			else if (inLab)
			{
				updateStationHighlighting();
			}
		}
	}

	@Subscribe
	public void onWidgetLoaded(WidgetLoaded event)
	{
		if (event.getGroupId() != COMPONENT_POTION_ORDERS_GROUP_ID)
		{
			return;
		}
		inLab = true;
		log.info("Entered Mixology lab - plugin activated");
		
		// Initialize inventory tracking
		ItemContainer inventory = client.getItemContainer(InventoryID.INVENTORY);
		if (inventory != null)
		{
			updateInventoryTracking(inventory);
		}
		
		// Initialize order tracking
		updateCurrentOrders();
		updateBacklogStatus();
	}

	@Subscribe
	public void onWidgetClosed(WidgetClosed event)
	{
		if (event.getGroupId() != COMPONENT_POTION_ORDERS_GROUP_ID)
		{
			return;
		}
		inLab = false;
		log.info("Left Mixology lab - plugin deactivated");
		
		// Clear tracking data
		inventoryPotions.clear();
		backlogStatus.clear();
		currentOrders.clear();
		highlightedObjects.clear();
		processedPotions.clear();
		alembicPotionType = null;
		agitatorPotionType = null;
		retortPotionType = null;
	}

	@Subscribe
	public void onVarbitChanged(VarbitChanged event)
	{
		if (!inLab)
		{
			return;
		}

		int varbitId = event.getVarbitId();
		int value = event.getValue();

		// Track potion order changes
		switch (varbitId)
		{
			case VARBIT_POTION_ORDER_1:
			case VARBIT_POTION_ORDER_2:
			case VARBIT_POTION_ORDER_3:
			case VARBIT_POTION_MODIFIER_1:
			case VARBIT_POTION_MODIFIER_2:
			case VARBIT_POTION_MODIFIER_3:
				log.debug("Potion order changed: varbit={}, value={}", varbitId, value);
				updateCurrentOrders();
				updateBacklogStatus();
				break;
			
			// Track station processing
			case VARBIT_ALEMBIC_POTION:
				handleStationProcessing(varbitId, value, PotionModifier.CRYSTALISED, "Alembic");
				break;
			case VARBIT_AGITATOR_POTION:
				handleStationProcessing(varbitId, value, PotionModifier.HOMOGENISED, "Agitator");
				break;
			case VARBIT_RETORT_POTION:
				handleStationProcessing(varbitId, value, PotionModifier.CONCENTRATED, "Retort");
				break;
		}
	}

	public boolean isInLabRegion()
	{
		Player player = client.getLocalPlayer();
		return player != null && player.getWorldLocation().getRegionID() == LABS_REGION_ID
				&& player.getWorldLocation().getPlane() == LABS_REGION_PLANE;
	}

	public boolean isInLab()
	{
		return inLab;
	}

	@Subscribe
	public void onChatMessage(ChatMessage event)
	{
		if (!inLab || event.getType() != ChatMessageType.GAMEMESSAGE)
		{
			return;
		}
		
		String message = event.getMessage();
		
		// Check for order delivery messages
		if (message.contains("deposit some") && (message.contains("fulfil an order") || message.contains("fail to fulfil an order")))
		{
			handlePotionDelivery(message);
		}
	}

	@Subscribe
	public void onItemContainerChanged(ItemContainerChanged event)
	{
		if (!inLab || event.getContainerId() != InventoryID.INVENTORY.getId())
		{
			return;
		}

		updateInventoryTracking(event.getItemContainer());
		updateBacklogStatus();
		updateStationHighlighting();
	}

	private void updateInventoryTracking(ItemContainer inventory)
	{
		inventoryPotions.clear();
		
		if (inventory == null)
		{
			return;
		}

		for (Item item : inventory.getItems())
		{
			if (item == null)
			{
				continue;
			}

			PotionType potionType = PotionType.fromItemId(item.getId());
			if (potionType != null)
			{
				inventoryPotions.merge(item.getId(), item.getQuantity(), Integer::sum);
			}
		}

		// Clean up ProcessedPotion records for potions no longer in inventory
		cleanupProcessedPotions();

		log.info("Updated inventory tracking: {} potions found - {}", inventoryPotions.size(), inventoryPotions);
	}

	private void cleanupProcessedPotions()
	{
		// Remove ProcessedPotion records for potions that are no longer in inventory
		// This happens when potions are delivered to orders or consumed somehow
		log.info("Running cleanup - before: {} records", processedPotions.size());
		processedPotions.entrySet().removeIf(entry -> {
			ProcessedPotion processedPotion = entry.getValue();
			PotionType type = processedPotion.getType();
			
			// Check if we have any processed potions of this type in inventory
			int inventoryCount = inventoryPotions.getOrDefault(type.getModifiedItemId(), 0);
			
			if (inventoryCount == 0)
			{
				log.info("Removing processed potion record: {} (no longer in inventory)", entry.getKey());
				return true; // Remove this entry
			}
			
			return false; // Keep this entry
		});
		log.info("Running cleanup - after: {} records", processedPotions.size());
	}

	private void updateBacklogStatus()
	{
		log.info("Starting backlog update - ProcessedPotion records: {}", processedPotions.keySet());
		List<BacklogPotion> newBacklog = new ArrayList<>();

		// Generate 21 specific backlog combinations (7 types × 3 modifiers)
		// Use ProcessedPotion records to accurately track which modifiers are complete
		for (PotionType type : PotionType.values())
		{
			// Skip triple-same-element potions (they should only appear in current orders)
			if (type == PotionType.ALCO_AUGMENTATOR ||     // AAA
				type == PotionType.LIPLACK_LIQUOR ||       // LLL  
				type == PotionType.MAMMOTH_MIGHT_MIX)      // MMM
			{
				continue;
			}

			int basePotions = inventoryPotions.getOrDefault(type.getBaseItemId(), 0);
			int remainingBase = basePotions;
			
			// Check each modifier combination in processing priority order (Crystalised -> Concentrated -> Homogenised)
			PotionModifier[] priorityOrder = {PotionModifier.CRYSTALISED, PotionModifier.CONCENTRATED, PotionModifier.HOMOGENISED};
			for (PotionModifier modifier : priorityOrder)
			{
				String key = type.getAbbreviation() + ":" + modifier.name();
				ProcessedPotion processedPotion = processedPotions.get(key);
				
				boolean hasProcessed = processedPotion != null && processedPotion.getQuantity() > 0;
				boolean hasBase = false;
				
				log.info("Checking {}: hasProcessed={} (record={})", key, hasProcessed, processedPotion);
				
				// If we have a processed potion of this exact type, we're complete
				if (hasProcessed)
				{
					hasBase = false; // Don't need base if we have processed
				}
				// If we have remaining base potions, allocate one to this modifier requirement
				else if (remainingBase > 0)
				{
					hasBase = true;
					remainingBase--;
				}
				// Otherwise we need to make a base potion for this modifier
				
				newBacklog.add(new BacklogPotion(type, modifier, hasBase, hasProcessed));
			}
		}

		// Add current orders to backlog (including triple-same-element potions if they're ordered)
		for (CurrentOrder order : currentOrders)
		{
			if (!order.isFulfilled() && order.getPotionType() != null && order.getModifier() != null)
			{
				String key = order.getPotionType().getAbbreviation() + ":" + order.getModifier().name();
				ProcessedPotion processedPotion = processedPotions.get(key);
				
				boolean hasProcessed = processedPotion != null && processedPotion.getQuantity() > 0;
				boolean hasBase = inventoryPotions.getOrDefault(order.getPotionType().getBaseItemId(), 0) > 0 && !hasProcessed;
				
				newBacklog.add(new BacklogPotion(order.getPotionType(), order.getModifier(), hasBase, hasProcessed));
			}
		}

		backlogStatus = newBacklog;
		
		// Update current action suggestion
		currentAction = LazyMixologyStateManager.determineNextAction(backlogStatus, currentOrders);
		
		log.debug("Updated backlog status: {} potions tracked", backlogStatus.size());
		log.debug("Next action: {}", currentAction);
		
		// Update station highlighting based on current action
		updateStationHighlighting();
	}

	private void handleStationProcessing(int varbitId, int value, PotionModifier modifier, String stationName)
	{
		if (value == 0)
		{
			// Processing finished - record the completed potion
			PotionType completedType = getStationPotionType(varbitId);
			if (completedType != null)
			{
				recordProcessedPotion(completedType, modifier);
				log.info("Finished processing {} at {} -> {}", completedType.getAbbreviation(), stationName, modifier.getDisplayName());
			}
			setStationPotionType(varbitId, null);
		}
		else
		{
			// Processing started - track what type is being processed
			PotionType startedType = PotionType.fromIdx(value - 1); // Convert 1-based to 0-based
			setStationPotionType(varbitId, startedType);
			log.info("Started processing {} at {}", startedType != null ? startedType.getAbbreviation() : "unknown", stationName);
		}
		
		// Update backlog status after processing changes
		updateBacklogStatus();
	}

	private PotionType getStationPotionType(int varbitId)
	{
		switch (varbitId)
		{
			case VARBIT_ALEMBIC_POTION: return alembicPotionType;
			case VARBIT_AGITATOR_POTION: return agitatorPotionType;
			case VARBIT_RETORT_POTION: return retortPotionType;
			default: return null;
		}
	}

	private void setStationPotionType(int varbitId, PotionType potionType)
	{
		switch (varbitId)
		{
			case VARBIT_ALEMBIC_POTION: alembicPotionType = potionType; break;
			case VARBIT_AGITATOR_POTION: agitatorPotionType = potionType; break;
			case VARBIT_RETORT_POTION: retortPotionType = potionType; break;
		}
	}

	private void recordProcessedPotion(PotionType type, PotionModifier modifier)
	{
		String key = type.getAbbreviation() + ":" + modifier.name();
		ProcessedPotion existingPotion = processedPotions.get(key);
		
		if (existingPotion != null)
		{
			existingPotion.addQuantity(1);
		}
		else
		{
			processedPotions.put(key, new ProcessedPotion(type, modifier, 1));
		}
		
		log.info("Recorded processed potion: {} (total: {})", key, processedPotions.get(key).getQuantity());
	}

	private void handlePotionDelivery(String message)
	{
		log.info("Detected potion delivery: {}", message);
		
		// Extract potion name from message like "You deposit some Anti-leech lotion and fulfil an order."
		// or "You deposit some Azure aura mix, but fail to fulfil an order."
		String potionName = extractPotionName(message);
		if (potionName == null)
		{
			log.warn("Could not extract potion name from delivery message: {}", message);
			return;
		}
		
		// Find the PotionType from the name
		PotionType deliveredType = findPotionTypeByName(potionName);
		if (deliveredType == null)
		{
			log.warn("Could not find PotionType for delivered potion: {}", potionName);
			return;
		}
		
		log.info("Delivered potion type: {}", deliveredType.getAbbreviation());
		
		// Remove ProcessedPotion record - prioritize current orders, then fallback to priority order
		removeDeliveredPotion(deliveredType);
		
		// Update backlog after removal
		updateBacklogStatus();
	}

	private String extractPotionName(String message)
	{
		// Pattern: "You deposit some [POTION NAME] and fulfil an order." or "..., but fail to fulfil an order."
		int startIdx = message.indexOf("deposit some ");
		if (startIdx == -1) return null;
		
		startIdx += "deposit some ".length();
		
		int endIdx = message.indexOf(" and fulfil", startIdx);
		if (endIdx == -1) 
		{
			endIdx = message.indexOf(", but fail", startIdx);
		}
		
		if (endIdx == -1) return null;
		
		return message.substring(startIdx, endIdx);
	}

	private PotionType findPotionTypeByName(String potionName)
	{
		// Map common potion names to PotionType
		String lowerName = potionName.toLowerCase();
		
		// Check each PotionType's display name
		for (PotionType type : PotionType.values())
		{
			if (lowerName.contains(type.getDisplayName().toLowerCase()))
			{
				return type;
			}
		}
		
		return null;
	}

	private void removeDeliveredPotion(PotionType deliveredType)
	{
		// Priority 1: Remove ProcessedPotion that matches current orders first
		for (CurrentOrder order : currentOrders)
		{
			if (order.getPotionType() == deliveredType)
			{
				String orderKey = order.getPotionType().getAbbreviation() + ":" + order.getModifier().name();
				ProcessedPotion processedPotion = processedPotions.get(orderKey);
				
				if (processedPotion != null && processedPotion.getQuantity() > 0)
				{
					processedPotion.removeQuantity(1);
					if (processedPotion.getQuantity() <= 0)
					{
						processedPotions.remove(orderKey);
					}
					log.info("Removed processed potion for order: {} (remaining: {})", orderKey, 
						processedPotion.getQuantity() > 0 ? processedPotion.getQuantity() : 0);
					return;
				}
			}
		}
		
		// Priority 2: Fallback to priority order (Crystalised -> Concentrated -> Homogenised)
		PotionModifier[] priorityOrder = {PotionModifier.CRYSTALISED, PotionModifier.CONCENTRATED, PotionModifier.HOMOGENISED};
		for (PotionModifier modifier : priorityOrder)
		{
			String key = deliveredType.getAbbreviation() + ":" + modifier.name();
			ProcessedPotion processedPotion = processedPotions.get(key);
			
			if (processedPotion != null && processedPotion.getQuantity() > 0)
			{
				processedPotion.removeQuantity(1);
				if (processedPotion.getQuantity() <= 0)
				{
					processedPotions.remove(key);
				}
				log.info("Removed processed potion (fallback priority): {} (remaining: {})", key,
					processedPotion.getQuantity() > 0 ? processedPotion.getQuantity() : 0);
				return;
			}
		}
		
		log.warn("No ProcessedPotion found to remove for delivered type: {}", deliveredType.getAbbreviation());
	}

	public List<BacklogPotion> getBacklogStatus()
	{
		return new ArrayList<>(backlogStatus);
	}

	public List<BacklogPotion> getIncompleteBacklog()
	{
		return backlogStatus.stream()
				.filter(potion -> !potion.isComplete())
				.collect(Collectors.toList());
	}

	private void updateCurrentOrders()
	{
		List<CurrentOrder> newOrders = new ArrayList<>();

		// Parse the 3 order slots
		for (int slot = 1; slot <= 3; slot++)
		{
			int orderVarbitId = getOrderVarbitForSlot(slot);
			int modifierVarbitId = getModifierVarbitForSlot(slot);

			int orderValue = client.getVarbitValue(orderVarbitId);
			int modifierValue = client.getVarbitValue(modifierVarbitId);

			if (orderValue > 0)  // 0 means no order in this slot
			{
				// TODO: Add proper mapping from varbit values to potion types and modifiers
				// For now, create placeholder orders
				PotionType potionType = getPotionTypeFromVarbit(orderValue);
				PotionModifier modifier = getModifierFromVarbit(modifierValue);
				
				newOrders.add(new CurrentOrder(slot, potionType, modifier, false));
			}
		}

		currentOrders = newOrders;
		log.debug("Updated current orders: {} active orders", currentOrders.size());
	}

	private int getOrderVarbitForSlot(int slot)
	{
		switch (slot)
		{
			case 1: return VARBIT_POTION_ORDER_1;
			case 2: return VARBIT_POTION_ORDER_2;
			case 3: return VARBIT_POTION_ORDER_3;
			default: return -1;
		}
	}

	private int getModifierVarbitForSlot(int slot)
	{
		switch (slot)
		{
			case 1: return VARBIT_POTION_MODIFIER_1;
			case 2: return VARBIT_POTION_MODIFIER_2;
			case 3: return VARBIT_POTION_MODIFIER_3;
			default: return -1;
		}
	}

	private PotionType getPotionTypeFromVarbit(int varbitValue)
	{
		if (varbitValue <= 0) {
			return null;
		}
		return PotionType.fromIdx(varbitValue - 1); // Convert 1-based to 0-based
	}

	private PotionModifier getModifierFromVarbit(int varbitValue)
	{
		if (varbitValue <= 0) {
			return null;
		}
		return PotionModifier.from(varbitValue - 1); // Convert 1-based to 0-based
	}

	public List<CurrentOrder> getCurrentOrders()
	{
		return new ArrayList<>(currentOrders);
	}

	public LazyMixologyStateManager.ActionSuggestion getCurrentAction()
	{
		return currentAction;
	}

	public Map<AlchemyObject, HighlightedObject> getHighlightedObjects()
	{
		return highlightedObjects;
	}

	// Station highlighting methods

	public void highlightObject(AlchemyObject alchemyObject, Color color)
	{
		var worldView = client.getTopLevelWorldView();
		if (worldView == null)
		{
			return;
		}

		var localPoint = LocalPoint.fromWorld(worldView, alchemyObject.getCoordinate());
		if (localPoint == null)
		{
			return;
		}

		var tiles = worldView.getScene().getTiles();
		var tile = tiles[worldView.getPlane()][localPoint.getSceneX()][localPoint.getSceneY()];

		// Check game objects first (most processing stations are game objects)
		for (var gameObject : tile.getGameObjects())
		{
			if (gameObject == null)
			{
				continue;
			}

			if (gameObject.getId() == alchemyObject.getObjectId())
			{
				highlightedObjects.put(alchemyObject, new HighlightedObject(
					gameObject, 
					color, 
					config.highlightBorderWidth(), 
					config.highlightFeather()
				));
				return;
			}
		}

		// Check decorative objects (some objects like levers might be decorative)
		var decorativeObject = tile.getDecorativeObject();
		if (decorativeObject != null && decorativeObject.getId() == alchemyObject.getObjectId())
		{
			highlightedObjects.put(alchemyObject, new HighlightedObject(
				decorativeObject, 
				color, 
				config.highlightBorderWidth(), 
				config.highlightFeather()
			));
		}
	}

	public void unHighlightObject(AlchemyObject alchemyObject)
	{
		highlightedObjects.remove(alchemyObject);
	}

	private void unHighlightAllStations()
	{
		unHighlightObject(AlchemyObject.ALEMBIC);
		unHighlightObject(AlchemyObject.RETORT);
		unHighlightObject(AlchemyObject.AGITATOR);
	}

	private void updateStationHighlighting()
	{
		if (!config.highlightStations() || !inLab)
		{
			return;
		}

		// Clear existing station highlights
		unHighlightAllStations();

		// Find potions in inventory that need processing based on current action
		if (currentAction != null)
		{
			AlchemyObject stationToHighlight = null;
			
			switch (currentAction.getActionType())
			{
				case PROCESS_CRYSTALISED:
					stationToHighlight = AlchemyObject.ALEMBIC;
					break;
				case PROCESS_CONCENTRATED:
					stationToHighlight = AlchemyObject.RETORT;
					break;
				case PROCESS_HOMOGENISED:
					stationToHighlight = AlchemyObject.AGITATOR;
					break;
				default:
					// No station highlighting needed for other actions
					break;
			}

			if (stationToHighlight != null)
			{
				highlightObject(stationToHighlight, config.stationHighlightColor());
				log.debug("Highlighting station: {} for action: {}", stationToHighlight, currentAction.getActionType());
			}
		}
	}

	@Provides
	LazyMixologyConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(LazyMixologyConfig.class);
	}
}
