package io.github.dukennstyuma.entitycounting;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Client entry point for Minecraft 1.21.11. */
public final class EntityCountingClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		EntityCounting.init();

		KeyMapping.Category category = KeyMapping.Category.register(
				Identifier.fromNamespaceAndPath(EntityCounting.MOD_ID, EntityCounting.MOD_ID));
		// Unbound by default so it does not clash with other key bindings; set it in the controls menu.
		KeyMapping toggleHudKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				EntityCounting.TOGGLE_HUD_KEY, InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), category));

		ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) -> CountCommands.register(dispatcher));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			int presses = 0;
			while (toggleHudKey.consumeClick()) {
				presses++;
			}
			EntityCounting.endClientTick(client, presses);
		});

		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(EntityCounting.MOD_ID, "counter"),
				(graphics, deltaTracker) -> HudLayout.draw(new Canvas(graphics), Minecraft.getInstance().getDebugOverlay().showDebugScreen()));
	}

	private record Canvas(GuiGraphics graphics) implements HudLayout.Canvas {
		@Override
		public int width() {
			return graphics.guiWidth();
		}

		@Override
		public int height() {
			return graphics.guiHeight();
		}

		@Override
		public void fill(int x1, int y1, int x2, int y2, int argb) {
			graphics.fill(x1, y1, x2, y2, argb);
		}

		@Override
		public void text(Font font, Component text, int x, int y, int argb) {
			graphics.drawString(font, text, x, y, argb, true);
		}
	}
}
