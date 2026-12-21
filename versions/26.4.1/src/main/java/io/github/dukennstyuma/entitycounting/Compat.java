package io.github.dukennstyuma.entitycounting;

import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;

import java.util.Set;

/** Small differences between Minecraft versions, Minecraft 26.4.1 variant. */
public final class Compat {
	private Compat() {
	}

	public static boolean isPlayerType(EntityType<?> type) {
		return type == EntityTypes.PLAYER;
	}

	public static Set<String> entityTags(Entity entity) {
		return entity.entityTags();
	}

	public static CommandDispatcher<FabricClientCommandSource> clientCommandDispatcher() {
		return ClientCommands.getActiveDispatcher();
	}
}
