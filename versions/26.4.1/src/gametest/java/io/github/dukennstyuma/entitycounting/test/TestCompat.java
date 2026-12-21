package io.github.dukennstyuma.entitycounting.test;

import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** Version-specific parts of the client gametest API, Minecraft 26.4.1 variant. */
final class TestCompat {
	private TestCompat() {
	}

	static void waitForChunksRender(TestSingleplayerContext singleplayer) {
		singleplayer.getConnection().waitForChunksRender();
	}
}
