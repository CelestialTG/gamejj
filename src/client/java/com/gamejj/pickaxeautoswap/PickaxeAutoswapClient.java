package com.gamejj.pickaxeautoswap;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class PickaxeAutoswapClient implements ClientModInitializer {
	private static KeyMapping toggleKey;
	private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
		Identifier.fromNamespaceAndPath(PickaxeAutoswapMod.MOD_ID, "main"));

	@Override
	public void onInitializeClient() {
		toggleKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.pickaxe-autoswap.toggle",
			GLFW.GLFW_KEY_F4,
			CATEGORY
		));
		ClientTickEvents.END_CLIENT_TICK.register(this::onClientTick);
	}

	private void onClientTick(Minecraft client) {
		while (toggleKey.consumeClick()) {
			boolean enabled = PickaxeAutoswap.toggle();
			if (client.player != null) {
				client.player.displayClientMessage(Component.literal(enabled
					? "Pickaxe Autoswap: включено (F4 — выключить)"
					: "Pickaxe Autoswap: выключено (F4 — включить)"), true);
			}
		}
		PickaxeAutoswap.onClientTick(client);
	}
}
