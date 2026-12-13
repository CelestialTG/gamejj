package com.gamejj.pickaxeautoswap;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.core.component.DataComponents;

/** Client-side automation toggled with F4. */
public final class PickaxeAutoswap {
	private static boolean enabled = false;
	private static boolean wasHoldingPickaxe;
	private static Item lastPickaxeItem;

	private PickaxeAutoswap() {}

	public static boolean toggle() {
		enabled = !enabled;
		return enabled;
	}

	public static void onClientTick(Minecraft client) {
		LocalPlayer player = client.player;
		if (player == null || client.gameMode == null) {
			releaseControls(client);
			wasHoldingPickaxe = false;
			lastPickaxeItem = null;
			return;
		}

		if (!enabled || client.isPaused() || client.screen != null) {
			releaseControls(client);
			wasHoldingPickaxe = false;
			return;
		}

		// Keep the vanilla sneak binding held while the feature is on.
		client.options.keyShift.setDown(true);

		boolean eating = tryEat(client, player);
		if (eating) {
			wasHoldingPickaxe = false;
			return;
		}
		// Release use as soon as eating is complete or no suitable food is available.
		client.options.keyUse.setDown(false);

		ItemStack hand = player.getMainHandItem();
		boolean holdingPickaxe = hand.getItem() instanceof PickaxeItem;
		if (holdingPickaxe) {
			lastPickaxeItem = hand.getItem();
		} else if (wasHoldingPickaxe && hand.isEmpty()) {
			trySwapPickaxe(client, player);
		}
		wasHoldingPickaxe = holdingPickaxe;

		// Holding attack uses vanilla block breaking and respects normal game rules.
		client.options.keyAttack.setDown(true);
	}

	/** Returns true while the use key should remain held to consume food. */
	private static boolean tryEat(Minecraft client, LocalPlayer player) {
		if (player.getFoodData().getFoodLevel() >= 10 || player.getAbilities().invulnerable) {
			return false;
		}

		Inventory inventory = player.getInventory();
		int selected = inventory.selected;
		ItemStack held = player.getMainHandItem();
		if (!isEdible(held)) {
			int foodSlot = findFoodSlot(inventory, selected);
			if (foodSlot < 0) {
				return false;
			}
			if (!(player.containerMenu instanceof InventoryMenu)
				|| !player.containerMenu.getCarried().isEmpty()) {
				return false;
			}
			int screenSlot = foodSlot < 9 ? 36 + foodSlot : foodSlot;
			client.gameMode.handleInventoryMouseClick(
				player.containerMenu.containerId, screenSlot, selected, ClickType.SWAP, player);
			held = player.getMainHandItem();
		}

		if (!isEdible(held)) {
			return false;
		}
		client.options.keyUse.setDown(true);
		return true;
	}

	private static int findFoodSlot(Inventory inventory, int selected) {
		// Prefer already-accessible hotbar food, then food from the main inventory.
		for (int slot = 0; slot < 36; slot++) {
			if (slot == selected) continue;
			if (isEdible(inventory.getItem(slot))) return slot;
		}
		return -1;
	}

	private static boolean isEdible(ItemStack stack) {
		if (stack.isEmpty()) return false;
		FoodProperties food = stack.get(DataComponents.FOOD);
		return food != null && food.nutrition() > 0;
	}

	private static void trySwapPickaxe(Minecraft client, LocalPlayer player) {
		if (!(player.containerMenu instanceof InventoryMenu)
			|| !player.containerMenu.getCarried().isEmpty()) {
			return;
		}

		Inventory inventory = player.getInventory();
		int selected = inventory.selected;
		int bestSlot = -1;
		int bestScore = -1;
		int bestDurability = -1;

		// Search hotbar first; only fall back to the main inventory if it has no pickaxe.
		for (int range = 0; range < 2 && bestSlot < 0; range++) {
			int start = range == 0 ? 0 : 9;
			int end = range == 0 ? 9 : 36;
			for (int slot = start; slot < end; slot++) {
				if (slot == selected) continue;
				ItemStack stack = inventory.getItem(slot);
				if (stack.isEmpty() || !(stack.getItem() instanceof PickaxeItem)) continue;
				int score = pickaxeScore(stack.getItem(), lastPickaxeItem);
				int durability = stack.getMaxDamage() - stack.getDamageValue();
				if (score > bestScore || (score == bestScore && durability > bestDurability)) {
					bestSlot = slot;
					bestScore = score;
					bestDurability = durability;
				}
			}
		}

		if (bestSlot < 0) {
			player.displayClientMessage(Component.literal("Кирка сломалась, запасной кирки нет."), true);
			return;
		}

		String replacementName = inventory.getItem(bestSlot).getHoverName().getString();
		int screenSlot = bestSlot < 9 ? 36 + bestSlot : bestSlot;
		client.gameMode.handleInventoryMouseClick(
			player.containerMenu.containerId, screenSlot, selected, ClickType.SWAP, player);
		player.displayClientMessage(Component.literal(
			"Кирка заменена: " + replacementName), true);
	}

	private static int pickaxeScore(Item item, Item broken) {
		if (item == broken) return 100;
		if (item == Items.NETHERITE_PICKAXE) return 6;
		if (item == Items.DIAMOND_PICKAXE) return 5;
		if (item == Items.IRON_PICKAXE) return 4;
		if (item == Items.STONE_PICKAXE) return 3;
		if (item == Items.WOODEN_PICKAXE) return 2;
		if (item == Items.GOLDEN_PICKAXE) return 1;
		return 0;
	}

	private static void releaseControls(Minecraft client) {
		client.options.keyAttack.setDown(false);
		client.options.keyShift.setDown(false);
		client.options.keyUse.setDown(false);
	}
}
