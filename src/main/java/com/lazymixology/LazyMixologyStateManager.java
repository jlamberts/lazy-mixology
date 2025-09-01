package com.lazymixology;

import java.util.*;
import java.util.stream.Collectors;

public class LazyMixologyStateManager {
	
	public static class ActionSuggestion {
		public enum ActionType {
			MAKE_POTION("Make Base Potion"),
			PROCESS_CRYSTALISED("Process at Alembic"),
			PROCESS_CONCENTRATED("Process at Retort"),
			PROCESS_HOMOGENISED("Process at Agitator"),
			DELIVER_ORDER("Deliver to Conveyor"),
			ALL_COMPLETE("All Complete");

			private final String displayName;

			ActionType(String displayName) {
				this.displayName = displayName;
			}

			public String getDisplayName() {
				return displayName;
			}
		}

		private final ActionType actionType;
		private final String description;
		private final List<String> potions;

		public ActionSuggestion(ActionType actionType, String description, List<String> potions) {
			this.actionType = actionType;
			this.description = description;
			this.potions = new ArrayList<>(potions);
		}

		public ActionType getActionType() {
			return actionType;
		}

		public String getDescription() {
			return description;
		}

		public List<String> getPotions() {
			return potions;
		}

		@Override
		public String toString() {
			return actionType.getDisplayName() + ": " + description;
		}
	}

	public static ActionSuggestion determineNextAction(List<BacklogPotion> backlogStatus, List<CurrentOrder> currentOrders) {
		
		// Get incomplete backlog items
		List<BacklogPotion> incomplete = backlogStatus.stream()
				.filter(potion -> !potion.isComplete())
				.collect(Collectors.toList());

		// Add current orders to requirements (if they're not already complete in backlog)
		Set<String> requiredPotions = new HashSet<>();
		
		// Add incomplete backlog
		for (BacklogPotion potion : incomplete) {
			requiredPotions.add(potion.getDisplayName());
		}
		
		// Add current orders if not already covered
		for (CurrentOrder order : currentOrders) {
			if (!order.isFulfilled() && order.getPotionType() != null && order.getModifier() != null) {
				String orderName = order.getPotionType().getAbbreviation() + ": " + order.getModifier().getDisplayName();
				requiredPotions.add(orderName);
			}
		}

		if (requiredPotions.isEmpty()) {
			return new ActionSuggestion(ActionSuggestion.ActionType.ALL_COMPLETE, 
										"All backlog and orders complete!", 
										new ArrayList<>());
		}

		// Determine action based on processing strategy:
		// 1. Make all missing base potions first
		// 2. Process all crystalised potions
		// 3. Process all concentrated potions  
		// 4. Process all homogenised potions

		// Check for missing base potions
		List<String> needsBase = incomplete.stream()
				.filter(potion -> potion.getStatus() == BacklogPotion.BacklogStatus.NEEDS_BASE)
				.map(BacklogPotion::getDisplayName)
				.sorted()
				.collect(Collectors.toList());

		if (!needsBase.isEmpty()) {
			return new ActionSuggestion(ActionSuggestion.ActionType.MAKE_POTION,
										"Make base potions first",
										needsBase);
		}

		// Check for potions needing processing in order: Crystalised -> Concentrated -> Homogenised
		Map<PotionModifier, List<String>> needsProcessing = incomplete.stream()
				.filter(potion -> potion.getStatus() == BacklogPotion.BacklogStatus.NEEDS_PROCESSING)
				.collect(Collectors.groupingBy(
					BacklogPotion::getModifier,
					Collectors.mapping(BacklogPotion::getDisplayName, Collectors.toList())
				));

		// Process in the specified order
		if (needsProcessing.containsKey(PotionModifier.CRYSTALISED)) {
			List<String> crystalised = needsProcessing.get(PotionModifier.CRYSTALISED);
			crystalised.sort(String::compareTo);
			return new ActionSuggestion(ActionSuggestion.ActionType.PROCESS_CRYSTALISED,
										"Process crystalised potions at Alembic",
										crystalised);
		}

		if (needsProcessing.containsKey(PotionModifier.CONCENTRATED)) {
			List<String> concentrated = needsProcessing.get(PotionModifier.CONCENTRATED);
			concentrated.sort(String::compareTo);
			return new ActionSuggestion(ActionSuggestion.ActionType.PROCESS_CONCENTRATED,
										"Process concentrated potions at Retort", 
										concentrated);
		}

		if (needsProcessing.containsKey(PotionModifier.HOMOGENISED)) {
			List<String> homogenised = needsProcessing.get(PotionModifier.HOMOGENISED);
			homogenised.sort(String::compareTo);
			return new ActionSuggestion(ActionSuggestion.ActionType.PROCESS_HOMOGENISED,
										"Process homogenised potions at Agitator",
										homogenised);
		}

		// If we get here, check if orders need delivery
		List<String> readyOrders = currentOrders.stream()
				.filter(order -> !order.isFulfilled())
				.map(CurrentOrder::getDisplayName)
				.collect(Collectors.toList());

		if (!readyOrders.isEmpty()) {
			return new ActionSuggestion(ActionSuggestion.ActionType.DELIVER_ORDER,
										"Deliver completed orders",
										readyOrders);
		}

		// Fallback
		return new ActionSuggestion(ActionSuggestion.ActionType.ALL_COMPLETE,
									"All tasks complete!",
									new ArrayList<>());
	}
}