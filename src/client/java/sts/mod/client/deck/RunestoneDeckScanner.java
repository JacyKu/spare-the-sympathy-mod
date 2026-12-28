package sts.mod.client.deck;

import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Reads the visible Runestone Codex menu and distinguishes its two card views:
 * Deck Overview (a deck being edited) and Card Storage (all owned cards).
 */
public final class RunestoneDeckScanner {
	private static final Pattern ACTIVE_SUFFIX = Pattern.compile("\\s*\\[[^\\]]*\\]\\s*$");
	private static final Set<String> DECK_CONTROL_NAMES = Set.of(
		"export deck list",
		"delete deck list",
		"deck validity",
		"deck ownership"
	);

	private RunestoneDeckScanner() {
	}

	public enum ScreenKind {
		DECK_OVERVIEW,
		CARD_STORAGE,
		OTHER
	}

	public record Scan(ScreenKind kind, String deckName, Map<Integer, Integer> deckCards, List<Integer> cardIds) {
		public static Scan other() {
			return new Scan(ScreenKind.OTHER, "", Map.of(), List.of());
		}

		public int deckCardCount() {
			int total = 0;
			for (int copies : deckCards.values()) {
				total += copies;
			}
			return total;
		}
	}

	public static Scan scan(Minecraft minecraft) {
		if (minecraft == null || minecraft.player == null) {
			return Scan.other();
		}
		return scanMenu(minecraft, minecraft.player.containerMenu);
	}

	public static Scan scanMenu(Minecraft minecraft, AbstractContainerMenu menu) {
		if (minecraft == null || minecraft.player == null || menu == null) {
			return Scan.other();
		}
		Map<Integer, Integer> counts = new LinkedHashMap<>();
		boolean deckOverview = false;
		String deckName = null;

		for (Slot slot : menu.slots) {
			if (slot.container == minecraft.player.getInventory()) {
				continue;
			}
			ItemStack stack = slot.getItem();
			if (stack.isEmpty()) {
				continue;
			}
			if (stack.is(Items.CHERRY_HANGING_SIGN)) {
				deckOverview = true;
				if (deckName == null || deckName.isBlank()) {
					deckName = cleanDeckName(stack.getHoverName().getString());
				}
			}
			String itemName = stack.getHoverName().getString().replaceAll("\\s+", " ").trim().toLowerCase(Locale.ROOT);
			if (DECK_CONTROL_NAMES.contains(itemName)) {
				deckOverview = true;
			}
			int id = runestoneCardId(stack);
			if (id > 0) {
				counts.merge(id, 1, Integer::sum);
			}
		}

		if (deckOverview) {
			String name = deckName != null && !deckName.isBlank() ? deckName : "In-game Deck";
			return new Scan(ScreenKind.DECK_OVERVIEW, name, counts, List.of());
		}
		if (!counts.isEmpty()) {
			List<Integer> ids = new ArrayList<>(counts.keySet());
			Collections.sort(ids);
			return new Scan(ScreenKind.CARD_STORAGE, "", Map.of(), ids);
		}
		return Scan.other();
	}

	private static int runestoneCardId(ItemStack stack) {
		CompoundTag tag = stack.getTag();
		if (tag == null) {
			return -1;
		}
		CompoundTag monumenta = tag.getCompound("Monumenta");
		if (!"runestone_card".equals(monumenta.getString("Tier"))) {
			return -1;
		}
		CompoundTag runestone = monumenta.getCompound("runestone");
		if (!runestone.contains("id")) {
			return -1;
		}
		int id = runestone.getInt("id");
		return id > 0 ? id : -1;
	}

	private static String cleanDeckName(String raw) {
		String name = String.valueOf(raw == null ? "" : raw).replaceAll("\\s+", " ").trim();
		name = ACTIVE_SUFFIX.matcher(name).replaceFirst("").trim();
		return name;
	}
}
