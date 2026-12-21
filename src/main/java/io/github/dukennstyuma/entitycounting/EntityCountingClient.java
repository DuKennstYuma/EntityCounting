package io.github.dukennstyuma.entitycounting;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client entry point. The mod is purely client-side: it only reads what the client already knows,
 * never sends packets of its own and does not automate anything.
 */
public final class EntityCountingClient implements ClientModInitializer {
	public static final String MOD_ID = "entitycounting";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static KeyMapping toggleHudKey;

	@Override
	public void onInitializeClient() {
		CountConfig.get();

		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, MOD_ID));
		// Unbound by default so it does not clash with other key bindings; set it in the controls menu.
		toggleHudKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.entitycounting.toggle_hud", InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), category));

		ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) -> CountCommands.register(dispatcher));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (toggleHudKey.consumeClick()) {
				CountConfig config = CountConfig.get();
				config.hudVisible = !config.hudVisible;
				config.save();
			}
			EntityCounter.tick(client);
		});

		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(MOD_ID, "counter"), new CountHud());
	}
}
