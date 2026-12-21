package io.github.dukennstyuma.entitycounting;

import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Version-independent core of the mod. The per-version entry point ({@code EntityCountingClient})
 * registers commands, the key mapping and the HUD element and forwards the client tick here.
 *
 * <p>The mod is purely client-side: it only reads what the client already knows, never sends
 * packets of its own and does not automate anything.
 */
public final class EntityCounting {
	public static final String MOD_ID = "entitycounting";
	public static final String TOGGLE_HUD_KEY = "key.entitycounting.toggle_hud";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private EntityCounting() {
	}

	public static void init() {
		CountConfig.get();
	}

	/**
	 * @param toggleHudPresses how often the "toggle HUD" key was pressed since the last tick
	 */
	public static void endClientTick(Minecraft client, int toggleHudPresses) {
		if (toggleHudPresses % 2 == 1) {
			CountConfig config = CountConfig.get();
			config.hudVisible = !config.hudVisible;
			config.save();
		}
		EntityCounter.tick(client);
	}
}
