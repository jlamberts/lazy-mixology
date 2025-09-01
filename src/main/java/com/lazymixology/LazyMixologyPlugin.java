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

	// Plugin state
	private boolean inLab = false;
	private final Map<Integer, Integer> inventoryPotions = new HashMap<>();
	private List<BacklogPotion> backlogStatus = new ArrayList<>();
	private List<CurrentOrder> currentOrders = new ArrayList<>();
	private LazyMixologyStateManager.ActionSuggestion currentAction;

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

		log.debug("Updated inventory tracking: {} potions found", inventoryPotions.size());
	}

	private void updateBacklogStatus()
	{
		List<BacklogPotion> newBacklog = new ArrayList<>();

		// Generate backlog potions (exclude triple-same-element potions: AAA, LLL, MMM)
		for (PotionType type : PotionType.values())
		{
			// Skip triple-same-element potions (they should only appear in current orders)
			if (type == PotionType.ALCO_AUGMENTATOR ||     // AAA
				type == PotionType.LIPLACK_LIQUOR ||       // LLL  
				type == PotionType.MAMMOTH_MIGHT_MIX)      // MMM
			{
				continue;
			}

			for (PotionModifier modifier : PotionModifier.values())
			{
				boolean hasBase = inventoryPotions.getOrDefault(type.getBaseItemId(), 0) > 0;
				// For processed potions, we need to check if we have the processed version
				// TODO: This will need modification once we implement proper modifier tracking
				boolean hasProcessed = inventoryPotions.getOrDefault(type.getModifiedItemId(), 0) > 0;

				newBacklog.add(new BacklogPotion(type, modifier, hasBase, hasProcessed));
			}
		}

		// Add current orders to backlog (including triple-same-element potions if they're ordered)
		for (CurrentOrder order : currentOrders)
		{
			if (!order.isFulfilled() && order.getPotionType() != null && order.getModifier() != null)
			{
				boolean hasBase = inventoryPotions.getOrDefault(order.getPotionType().getBaseItemId(), 0) > 0;
				boolean hasProcessed = inventoryPotions.getOrDefault(order.getPotionType().getModifiedItemId(), 0) > 0;
				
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
