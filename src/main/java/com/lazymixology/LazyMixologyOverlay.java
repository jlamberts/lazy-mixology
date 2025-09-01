package com.lazymixology;

import net.runelite.api.Client;
import net.runelite.client.ui.overlay.OverlayPanel;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.components.LineComponent;
import net.runelite.client.ui.overlay.components.TitleComponent;

import javax.inject.Inject;
import java.awt.*;
import java.util.List;

public class LazyMixologyOverlay extends OverlayPanel {
	private final Client client;
	private final LazyMixologyPlugin plugin;
	private final LazyMixologyConfig config;

	@Inject
	private LazyMixologyOverlay(Client client, LazyMixologyPlugin plugin, LazyMixologyConfig config) {
		this.client = client;
		this.plugin = plugin;
		this.config = config;
		setPosition(OverlayPosition.TOP_LEFT);
	}

	@Override
	public Dimension render(Graphics2D graphics) {
		if (!plugin.isInLab()) {
			return null;
		}

		// Title
		panelComponent.getChildren().add(TitleComponent.builder()
				.text("Lazy Mixology Backlog")
				.color(Color.CYAN)
				.build());

		// Current action suggestion
		LazyMixologyStateManager.ActionSuggestion currentAction = plugin.getCurrentAction();
		if (currentAction != null) {
			panelComponent.getChildren().add(LineComponent.builder()
					.left("Next:")
					.right(currentAction.getActionType().getDisplayName())
					.rightColor(getActionColor(currentAction.getActionType()))
					.build());

			if (!currentAction.getPotions().isEmpty()) {
				String potions = String.join(", ", currentAction.getPotions().subList(0, Math.min(3, currentAction.getPotions().size())));
				if (currentAction.getPotions().size() > 3) {
					potions += "...";
				}
				panelComponent.getChildren().add(LineComponent.builder()
						.left("  ")
						.right(potions)
						.rightColor(Color.LIGHT_GRAY)
						.build());
			}

			panelComponent.getChildren().add(LineComponent.builder().left("").build()); // Spacer
		}

		// Backlog status
		List<BacklogPotion> backlogStatus = plugin.getBacklogStatus();
		if (!backlogStatus.isEmpty()) {
			panelComponent.getChildren().add(LineComponent.builder()
					.left("Backlog Status:")
					.leftColor(Color.WHITE)
					.build());

			// Group by status and display
			long complete = backlogStatus.stream().filter(BacklogPotion::isComplete).count();
			long needsProcessing = backlogStatus.stream().filter(p -> p.getStatus() == BacklogPotion.BacklogStatus.NEEDS_PROCESSING).count();
			long needsBase = backlogStatus.stream().filter(p -> p.getStatus() == BacklogPotion.BacklogStatus.NEEDS_BASE).count();

			panelComponent.getChildren().add(LineComponent.builder()
					.left("Complete:")
					.right(String.valueOf(complete))
					.rightColor(Color.GREEN)
					.build());

			panelComponent.getChildren().add(LineComponent.builder()
					.left("Need Processing:")
					.right(String.valueOf(needsProcessing))
					.rightColor(Color.YELLOW)
					.build());

			panelComponent.getChildren().add(LineComponent.builder()
					.left("Need Base:")
					.right(String.valueOf(needsBase))
					.rightColor(Color.RED)
					.build());

			// Show incomplete items in detail
			List<BacklogPotion> incomplete = plugin.getIncompleteBacklog();
			if (!incomplete.isEmpty() && incomplete.size() <= 10) {
				panelComponent.getChildren().add(LineComponent.builder().left("").build()); // Spacer
				panelComponent.getChildren().add(LineComponent.builder()
						.left("Missing:")
						.leftColor(Color.WHITE)
						.build());

				for (BacklogPotion potion : incomplete.subList(0, Math.min(10, incomplete.size()))) {
					panelComponent.getChildren().add(LineComponent.builder()
							.left("  " + potion.getType().getAbbreviation())
							.right(potion.getModifier().getDisplayName())
							.rightColor(getStatusColor(potion.getStatus()))
							.build());
				}

				if (incomplete.size() > 10) {
					panelComponent.getChildren().add(LineComponent.builder()
							.left("  ...")
							.right("+" + (incomplete.size() - 10) + " more")
							.rightColor(Color.GRAY)
							.build());
				}
			}
		}

		// Current orders
		List<CurrentOrder> orders = plugin.getCurrentOrders();
		if (!orders.isEmpty()) {
			panelComponent.getChildren().add(LineComponent.builder().left("").build()); // Spacer
			panelComponent.getChildren().add(LineComponent.builder()
					.left("Current Orders:")
					.leftColor(Color.WHITE)
					.build());

			for (CurrentOrder order : orders) {
				String orderText = order.getDisplayName();
				Color color = order.isFulfilled() ? Color.GREEN : Color.ORANGE;
				
				panelComponent.getChildren().add(LineComponent.builder()
						.left("  Order " + order.getOrderSlot())
						.right(orderText)
						.rightColor(color)
						.build());
			}
		}

		return super.render(graphics);
	}

	private Color getStatusColor(BacklogPotion.BacklogStatus status) {
		switch (status) {
			case COMPLETE:
				return Color.GREEN;
			case NEEDS_PROCESSING:
				return Color.YELLOW;
			case NEEDS_BASE:
				return Color.RED;
			default:
				return Color.WHITE;
		}
	}

	private Color getActionColor(LazyMixologyStateManager.ActionSuggestion.ActionType actionType) {
		switch (actionType) {
			case MAKE_POTION:
				return Color.RED;
			case PROCESS_CRYSTALISED:
			case PROCESS_CONCENTRATED:
			case PROCESS_HOMOGENISED:
				return Color.YELLOW;
			case DELIVER_ORDER:
				return Color.ORANGE;
			case ALL_COMPLETE:
				return Color.GREEN;
			default:
				return Color.WHITE;
		}
	}
}