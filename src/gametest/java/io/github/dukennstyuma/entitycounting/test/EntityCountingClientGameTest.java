package io.github.dukennstyuma.entitycounting.test;

import io.github.dukennstyuma.entitycounting.CountConfig;
import io.github.dukennstyuma.entitycounting.EntityCounter;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Leashable;

/**
 * Builds a small scene in a superflat test world and checks the counts.
 *
 * <pre>
 * Player at (0.5, -60, 0.5)
 *  - 3 sheep in the open at z = 4.5            -> visible
 *  - 1 sheep leashed to the player             -> visible + leashed
 *  - 2 sheep behind a stone wall (z = 8)       -> NOT visible
 *  - 1 sheep behind a glass wall (z = -8)      -> visible
 *  - 1 sheep inside a sealed stone box         -> NOT visible
 *  - 1 cow in the open                         -> filtered out while the filter is "sheep"
 * </pre>
 */
public class EntityCountingClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			TestServerContext server = singleplayer.getServer();

			server.runCommand("difficulty peaceful");
			server.runCommand("kill @e[type=!player]");
			server.runCommand("tp @p 0.5 -60 0.5 0 0");

			server.runCommand("fill -10 -60 8 10 -54 8 stone");
			server.runCommand("fill -10 -60 -8 10 -54 -8 glass");
			// Sealed stone box with a sheep inside, off to the side.
			server.runCommand("fill -12 -61 -3 -8 -57 1 stone hollow");

			for (String pos : new String[]{"0.5 -60 4.5", "2.5 -60 4.5", "-1.5 -60 4.5", // open
					"0.5 -60 10.5", "3.5 -60 10.5",                                        // behind stone
					"0.5 -60 -10.5",                                                       // behind glass
					"-10 -60 -1"}) {                                                       // in sealed box
				server.runCommand("summon sheep " + pos + " {NoAI:1b}");
			}
			server.runCommand("summon sheep 1.5 -60 1.5 {NoAI:1b,Tags:[\"leashed\"]}");
			server.runCommand("summon cow -3.5 -60 3.5 {NoAI:1b}");

			server.runOnServer(mcServer -> {
				var player = mcServer.getPlayerList().getPlayers().getFirst();
				for (Entity entity : player.level().getAllEntities()) {
					if (entity.entityTags().contains("leashed") && entity instanceof Leashable leashable) {
						leashable.setLeashedTo(player, true);
					}
				}
			});

			context.waitTicks(40);
			singleplayer.getConnection().waitForChunksRender();

			// Reset settings, then drive the mod through its real client commands.
			context.runOnClient(client -> {
				CountConfig config = CountConfig.get();
				config.filter.clear();
				config.areaMode = CountConfig.AreaMode.OFF;
				config.hudVisible = true;
				config.hudCorner = CountConfig.Corner.TOP_LEFT;
				client.player.connection.sendCommand("entcount filter add sheep");
			});
			context.waitTicks(25);

			check(context.computeOnClient(client -> ClientCommands.getActiveDispatcher().getRoot().getChild("ec") == null),
					"no client command named 'ec' (would hide the HugoSMP server command)");
			check(context.computeOnClient(client -> ClientCommands.getActiveDispatcher().getRoot().getChild("entcount") != null),
					"client command 'entcount' is registered");

			EntityCounter.Result result = latest(context);
			check(CountConfig.get().filter.contains("minecraft:sheep"), "filter contains sheep");
			check(result.visible() == 5, "visible sheep = 5 (3 open, 1 leashed, 1 behind glass), got " + result.visible());
			check(result.leashed() == 1, "leashed sheep = 1, got " + result.leashed());
			check(!result.areaActive(), "area is off");

			command(context, "entcount area radius 5");
			result = latest(context);
			check(result.areaActive(), "radius area active");
			check(result.inArea() == 4, "sheep within radius 5 = 4, got " + result.inArea());

			command(context, "entcount area box -2 -61 3 3 -58 6");
			result = latest(context);
			check(result.inArea() == 3, "sheep in box = 3, got " + result.inArea());
			context.takeScreenshot("entitycounting-sheep");

			command(context, "entcount filter clear");
			result = latest(context);
			check(result.visible() == 6, "visible mobs with empty filter = 6 (5 sheep + cow), got " + result.visible());
			check(result.perType().size() == 2, "two types in breakdown, got " + result.perType().size());

			command(context, "entcount filter add player");
			check(CountConfig.get().filter.isEmpty(), "player must be rejected by the filter");

			command(context, "entcount filter add cow");
			command(context, "entcount filter add sheep");
			command(context, "entcount area radius 5");
			context.takeScreenshot("entitycounting-cow-and-sheep");

			// Leave a clean config behind.
			context.runOnClient(client -> {
				CountConfig config = CountConfig.get();
				config.filter.clear();
				config.areaMode = CountConfig.AreaMode.OFF;
				config.boxPos1 = null;
				config.boxPos2 = null;
				config.boxDimension = null;
				config.save();
			});
		}
	}

	private static void command(ClientGameTestContext context, String command) {
		context.runOnClient(client -> client.player.connection.sendCommand(command));
		context.waitTicks(25);
	}

	private static EntityCounter.Result latest(ClientGameTestContext context) {
		return context.computeOnClient(client -> EntityCounter.latest());
	}

	private static void check(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError("EntityCounting test failed: " + message);
		}
		System.out.println("[EntityCounting test] OK: " + message);
	}
}
