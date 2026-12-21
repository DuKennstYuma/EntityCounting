package io.github.dukennstyuma.entitycounting;

import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

import java.util.Set;

/** Small differences between Minecraft versions, Minecraft 1.21.11 variant. */
public final class Compat {
	private Compat() {
	}

	public static boolean isPlayerType(EntityType<?> type) {
		return type == EntityType.PLAYER;
	}

	public static Set<String> entityTags(Entity entity) {
		return entity.getTags();
	}

	public static CommandDispatcher<FabricClientCommandSource> clientCommandDispatcher() {
		return ClientCommandManager.getActiveDispatcher();
	}
}
