package sts.mod.client.deck;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/**
 * Adds the upload button to the Runestone Codex. Deck Overview uploads the
 * open deck to My Decks; Card Storage updates the account's owned cards.
 */
public final class RunestoneDeckButton {
	private static final int BUTTON_WIDTH = 170;

	private RunestoneDeckButton() {
	}

	public static void register() {
		ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
			if (!(screen instanceof AbstractContainerScreen<?> containerScreen)) {
				return;
			}
			Component titleComponent = screen.getTitle();
			String title = titleComponent == null ? "" : titleComponent.getString().toLowerCase(Locale.ROOT);
			if (!title.contains("runestone") && !title.contains("codex")) {
				return;
			}

			// Container slots and the active Codex view are populated after
			// screen init, so create/update the button once they are available.
			Button[] buttonRef = new Button[1];
			RunestoneDeckScanner.ScreenKind[] kindRef = {RunestoneDeckScanner.ScreenKind.OTHER};
			ScreenEvents.afterTick(screen).register(ignored -> {
				RunestoneDeckScanner.Scan scan = RunestoneDeckScanner.scanMenu(client, containerScreen.getMenu());
				if (scan.kind() == RunestoneDeckScanner.ScreenKind.OTHER || scan.kind() == kindRef[0]) {
					return;
				}
				kindRef[0] = scan.kind();
				boolean deckOverview = scan.kind() == RunestoneDeckScanner.ScreenKind.DECK_OVERVIEW;
				String label = deckOverview ? "Upload Deck to My Decks" : "Update Owned Cards on STS";
				String tooltip = deckOverview
					? "Upload the open Runestone deck to My Decks on your linked STS account."
					: "Update your owned Runestone cards on your linked STS account from Card Storage.";
				if (buttonRef[0] == null) {
					Button button = Button.builder(
							Component.literal(label),
							ignoredClick -> RunestoneDeckSync.syncCurrent(client)
						)
						.bounds(Math.max(4, screen.width - BUTTON_WIDTH - 4), 4, BUTTON_WIDTH, 16)
						.tooltip(Tooltip.create(Component.literal(tooltip)))
						.build();
					buttonRef[0] = button;
					Screens.getButtons(screen).add(button);
				} else {
					buttonRef[0].setMessage(Component.literal(label));
					buttonRef[0].setTooltip(Tooltip.create(Component.literal(tooltip)));
				}
			});
		});
	}
}
