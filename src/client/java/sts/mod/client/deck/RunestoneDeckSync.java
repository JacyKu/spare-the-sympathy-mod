package sts.mod.client.deck;

import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import sts.mod.api.StsApiClient;
import sts.mod.client.armoury.ArmouryTracker;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Upload actions for the Runestone Codex GUI button: decks go to My Decks and
 * Card Storage updates the account's owned-card checklist.
 */
public final class RunestoneDeckSync {
	private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor(runnable -> {
		Thread thread = new Thread(runnable, "SpareTheSympathy-RunestoneSync");
		thread.setDaemon(true);
		return thread;
	});

	private RunestoneDeckSync() {
	}

	/** Dispatches to the deck or card upload depending on the open Codex view. */
	public static void syncCurrent(Minecraft minecraft) {
		RunestoneDeckScanner.Scan scan = RunestoneDeckScanner.scan(minecraft);
		switch (scan.kind()) {
			case DECK_OVERVIEW -> syncDeck(minecraft);
			case CARD_STORAGE -> syncCards(minecraft);
			default -> ArmouryTracker.showMessage("No Runestone deck or cards found in the open Codex view.");
		}
	}

	public static void syncDeck(Minecraft minecraft) {
		RunestoneDeckScanner.Scan scan = RunestoneDeckScanner.scan(minecraft);
		if (scan.kind() != RunestoneDeckScanner.ScreenKind.DECK_OVERVIEW || scan.deckCardCount() <= 0) {
			ArmouryTracker.showMessage("No Runestone deck found in the Codex Deck Overview.");
			return;
		}
		String uuid = currentUuid(minecraft);
		if (uuid == null) {
			ArmouryTracker.showMessage("Could not read your Minecraft profile UUID.");
			return;
		}
		JsonObject cards = new JsonObject();
		for (Map.Entry<Integer, Integer> entry : scan.deckCards().entrySet()) {
			cards.addProperty(String.valueOf(entry.getKey()), entry.getValue());
		}
		String deckName = scan.deckName();
		int cardCount = scan.deckCardCount();
		ArmouryTracker.showMessage("Uploading deck \"" + deckName + "\" (" + cardCount + " cards) to My Decks...");
		EXECUTOR.execute(() -> {
			try {
				if (!StsApiClient.isLinked(uuid)) {
					ArmouryTracker.showMessage(linkMessage());
					return;
				}
				StsApiClient.SavedDeck saved = StsApiClient.uploadDeck(uuid, deckName, cards, true);
				int savedCount = saved.cardCount() > 0 ? saved.cardCount() : cardCount;
				ArmouryTracker.showMessage("Uploaded deck \"" + saved.name() + "\" to My Decks (" + savedCount + " cards).");
			} catch (Exception exception) {
				ArmouryTracker.showMessage(syncError("Deck upload failed", exception));
			}
		});
	}

	public static void syncCards(Minecraft minecraft) {
		RunestoneDeckScanner.Scan scan = RunestoneDeckScanner.scan(minecraft);
		if (scan.kind() != RunestoneDeckScanner.ScreenKind.CARD_STORAGE || scan.cardIds().isEmpty()) {
			ArmouryTracker.showMessage("No Runestone cards found in Codex Card Storage.");
			return;
		}
		String uuid = currentUuid(minecraft);
		if (uuid == null) {
			ArmouryTracker.showMessage("Could not read your Minecraft profile UUID.");
			return;
		}
		int cardCount = scan.cardIds().size();
		ArmouryTracker.showMessage("Updating owned cards on STS (" + cardCount + " cards)...");
		EXECUTOR.execute(() -> {
			try {
				if (!StsApiClient.isLinked(uuid)) {
					ArmouryTracker.showMessage(linkMessage());
					return;
				}
				int updated = StsApiClient.uploadOwnedCards(uuid, scan.cardIds());
				ArmouryTracker.showMessage("Updated owned cards on STS (" + updated + " cards).");
			} catch (Exception exception) {
				ArmouryTracker.showMessage(syncError("Card upload failed", exception));
			}
		});
	}

	private static String currentUuid(Minecraft minecraft) {
		if (minecraft == null || minecraft.getUser() == null || minecraft.getUser().getProfileId() == null) {
			return null;
		}
		return minecraft.getUser().getProfileId().toString();
	}

	private static String linkMessage() {
		return "Link your Minecraft profile first with /sts link, then confirm the link in your browser.";
	}

	private static String syncError(String prefix, Exception exception) {
		String message = exception == null || exception.getMessage() == null ? "" : exception.getMessage();
		String lower = message.toLowerCase(Locale.ROOT);
		if (lower.contains("not linked") || lower.contains("invalid device token")) {
			return "Run /sts link to link or re-link your Minecraft profile, then try again.";
		}
		return prefix + ": " + message;
	}
}
