package io.github.dukennstyuma.entitycounting;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;

import java.util.Locale;
import java.util.concurrent.CompletableFuture;


/**
 * Client-side commands: /entcount (alias /entitycounting). They never reach the server.
 */
public final class CountCommands {
	/** Not "ec": that name is already a server command on HugoSMP, and a client command would hide it. */
	public static final String COMMAND = "entcount";

	private CountCommands() {
	}

	private static final SuggestionProvider<FabricClientCommandSource> ENTITY_TYPES = CountCommands::suggestEntityTypes;
	private static final SuggestionProvider<FabricClientCommandSource> FILTERED_TYPES = (ctx, builder) -> {
		for (String id : CountConfig.get().filter) {
			suggestId(builder, id);
		}
		return builder.buildFuture();
	};

	public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
		LiteralArgumentBuilder<FabricClientCommandSource> root = literal(COMMAND)
				.executes(CountCommands::help)
				.then(literal("help").executes(CountCommands::help))
				.then(literal("status").executes(CountCommands::status))
				.then(literal("filter")
						.executes(CountCommands::filterList)
						.then(literal("list").executes(CountCommands::filterList))
						.then(literal("add").then(argument("type", IdentifierArgument.id())
								.suggests(ENTITY_TYPES)
								.executes(CountCommands::filterAdd)))
						.then(literal("remove").then(argument("type", IdentifierArgument.id())
								.suggests(FILTERED_TYPES)
								.executes(CountCommands::filterRemove)))
						.then(literal("clear").executes(CountCommands::filterClear)))
				.then(literal("area")
						.executes(CountCommands::areaInfo)
						.then(literal("off").executes(CountCommands::areaOff))
						.then(literal("radius").then(argument("blocks", IntegerArgumentType.integer(1, EntityCounter.MAX_DISTANCE))
								.executes(CountCommands::areaRadius)))
						.then(literal("pos1").executes(ctx -> areaPos(ctx, 1)))
						.then(literal("pos2").executes(ctx -> areaPos(ctx, 2)))
						.then(literal("box")
								.then(argument("x1", IntegerArgumentType.integer())
										.then(argument("y1", IntegerArgumentType.integer())
												.then(argument("z1", IntegerArgumentType.integer())
														.then(argument("x2", IntegerArgumentType.integer())
																.then(argument("y2", IntegerArgumentType.integer())
																		.then(argument("z2", IntegerArgumentType.integer())
																				.executes(CountCommands::areaBox)))))))))
				.then(literal("hud")
						.executes(CountCommands::hudToggle)
						.then(literal("on").executes(ctx -> hudSet(ctx, true)))
						.then(literal("off").executes(ctx -> hudSet(ctx, false)))
						.then(literal("corner")
								.then(literal("top_left").executes(ctx -> hudCorner(ctx, CountConfig.Corner.TOP_LEFT)))
								.then(literal("top_right").executes(ctx -> hudCorner(ctx, CountConfig.Corner.TOP_RIGHT)))
								.then(literal("bottom_left").executes(ctx -> hudCorner(ctx, CountConfig.Corner.BOTTOM_LEFT)))
								.then(literal("bottom_right").executes(ctx -> hudCorner(ctx, CountConfig.Corner.BOTTOM_RIGHT)))));

		var main = dispatcher.register(root);
		dispatcher.register(literal("entitycounting").executes(CountCommands::help).redirect(main));
	}

	// ---- help & status ----

	private static int help(CommandContext<FabricClientCommandSource> ctx) {
		FabricClientCommandSource source = ctx.getSource();
		source.sendFeedback(prefix().append(Component.literal("Befehle:").withStyle(ChatFormatting.GOLD)));
		helpLine(source, "/" + COMMAND + " filter add <entity>", "Entity-Typ zum Filter hinzufügen");
		helpLine(source, "/" + COMMAND + " filter remove <entity>", "Entity-Typ entfernen");
		helpLine(source, "/" + COMMAND + " filter clear", "Filter leeren (zählt dann alle Mobs)");
		helpLine(source, "/" + COMMAND + " filter list", "Filter anzeigen");
		helpLine(source, "/" + COMMAND + " area radius <blöcke>", "Bereich = Kugel um dich");
		helpLine(source, "/" + COMMAND + " area pos1 | pos2", "Box-Ecke an deiner Position setzen");
		helpLine(source, "/" + COMMAND + " area box x1 y1 z1 x2 y2 z2", "Box per Koordinaten");
		helpLine(source, "/" + COMMAND + " area off", "Bereich ausschalten");
		helpLine(source, "/" + COMMAND + " hud [on|off|corner …]", "Anzeige steuern");
		helpLine(source, "/" + COMMAND + " status", "Aktuelle Zahlen im Chat");
		source.sendFeedback(Component.literal("Gezählt wird nur, was du direkt sehen kannst (max. "
				+ EntityCounter.MAX_DISTANCE + " Blöcke, nichts hinter Wänden, keine Spieler).").withStyle(ChatFormatting.GRAY));
		return Command.SINGLE_SUCCESS;
	}

	private static void helpLine(FabricClientCommandSource source, String command, String description) {
		source.sendFeedback(Component.literal(command).withStyle(ChatFormatting.YELLOW)
				.append(Component.literal(" – " + description).withStyle(ChatFormatting.GRAY)));
	}

	private static int status(CommandContext<FabricClientCommandSource> ctx) {
		EntityCounter.refresh();
		CountConfig config = CountConfig.get();
		EntityCounter.Result result = EntityCounter.latest();
		FabricClientCommandSource source = ctx.getSource();
		source.sendFeedback(prefix().append("Filter: " + HudLayout.describeFilter(config)
				+ " | Bereich: " + HudLayout.describeArea(config)));
		source.sendFeedback(Component.literal("Angeleint: " + result.leashed()
				+ (result.areaActive() ? " | Im Bereich: " + result.inArea() : "")
				+ " | Sichtbar: " + result.visible()));
		for (EntityCounter.TypeCount count : result.perType()) {
			MutableComponent line = Component.literal("  ").append(count.type().getDescription())
					.append(": " + count.visible() + " sichtbar, " + count.leashed() + " angeleint");
			if (result.areaActive()) {
				line.append(", " + count.inArea() + " im Bereich");
			}
			source.sendFeedback(line.withStyle(ChatFormatting.GRAY));
		}
		return Command.SINGLE_SUCCESS;
	}

	// ---- filter ----

	private static int filterList(CommandContext<FabricClientCommandSource> ctx) {
		CountConfig config = CountConfig.get();
		if (config.filter.isEmpty()) {
			ctx.getSource().sendFeedback(prefix().append("Filter ist leer, es werden alle Mobs gezählt."));
		} else {
			ctx.getSource().sendFeedback(prefix().append("Filter: " + String.join(", ",
					config.filter.stream().map(HudLayout::shortId).toList())));
		}
		return Command.SINGLE_SUCCESS;
	}

	private static int filterAdd(CommandContext<FabricClientCommandSource> ctx) {
		Identifier id = ctx.getArgument("type", Identifier.class);
		if (!BuiltInRegistries.ENTITY_TYPE.containsKey(id)) {
			ctx.getSource().sendError(prefix().append("Unbekannter Entity-Typ: " + id));
			return 0;
		}
		if (Compat.isPlayerType(BuiltInRegistries.ENTITY_TYPE.getValue(id))) {
			ctx.getSource().sendError(prefix().append("Spieler werden bewusst nicht gezählt."));
			return 0;
		}
		CountConfig config = CountConfig.get();
		if (config.filter.add(id.toString())) {
			config.save();
			EntityCounter.refresh();
			ctx.getSource().sendFeedback(prefix().append("Hinzugefügt: ")
					.append(BuiltInRegistries.ENTITY_TYPE.getValue(id).getDescription()));
		} else {
			ctx.getSource().sendFeedback(prefix().append(HudLayout.shortId(id.toString()) + " ist schon im Filter."));
		}
		return Command.SINGLE_SUCCESS;
	}

	private static int filterRemove(CommandContext<FabricClientCommandSource> ctx) {
		Identifier id = ctx.getArgument("type", Identifier.class);
		CountConfig config = CountConfig.get();
		if (config.filter.remove(id.toString())) {
			config.save();
			EntityCounter.refresh();
			ctx.getSource().sendFeedback(prefix().append("Entfernt: " + HudLayout.shortId(id.toString())));
			return Command.SINGLE_SUCCESS;
		}
		ctx.getSource().sendError(prefix().append(HudLayout.shortId(id.toString()) + " ist nicht im Filter."));
		return 0;
	}

	private static int filterClear(CommandContext<FabricClientCommandSource> ctx) {
		CountConfig config = CountConfig.get();
		config.filter.clear();
		config.save();
		EntityCounter.refresh();
		ctx.getSource().sendFeedback(prefix().append("Filter geleert, es werden alle Mobs gezählt."));
		return Command.SINGLE_SUCCESS;
	}

	private static CompletableFuture<Suggestions> suggestEntityTypes(CommandContext<FabricClientCommandSource> ctx, SuggestionsBuilder builder) {
		for (Identifier id : BuiltInRegistries.ENTITY_TYPE.keySet()) {
			if (!Compat.isPlayerType(BuiltInRegistries.ENTITY_TYPE.getValue(id))) {
				suggestId(builder, id.toString());
			}
		}
		return builder.buildFuture();
	}

	private static void suggestId(SuggestionsBuilder builder, String id) {
		String input = builder.getRemaining().toLowerCase(Locale.ROOT);
		String shortId = HudLayout.shortId(id);
		if (id.startsWith(input)) {
			builder.suggest(id);
		} else if (shortId.startsWith(input)) {
			builder.suggest(shortId);
		}
	}

	// ---- area ----

	private static int areaInfo(CommandContext<FabricClientCommandSource> ctx) {
		CountConfig config = CountConfig.get();
		String text = switch (config.areaMode) {
			case OFF -> "Kein Bereich gesetzt.";
			case RADIUS -> "Bereich: Kugel mit Radius " + config.radius + " um dich.";
			case BOX -> "Bereich: Box von " + formatPos(config.boxPos1) + " bis " + formatPos(config.boxPos2)
					+ " (" + config.boxDimension + ").";
		};
		ctx.getSource().sendFeedback(prefix().append(text));
		if (config.areaMode != CountConfig.AreaMode.BOX && (config.boxPos1 != null || config.boxPos2 != null)) {
			ctx.getSource().sendFeedback(Component.literal("Box-Ecken: pos1 " + formatPos(config.boxPos1)
					+ ", pos2 " + formatPos(config.boxPos2)).withStyle(ChatFormatting.GRAY));
		}
		return Command.SINGLE_SUCCESS;
	}

	private static int areaOff(CommandContext<FabricClientCommandSource> ctx) {
		CountConfig config = CountConfig.get();
		config.areaMode = CountConfig.AreaMode.OFF;
		config.save();
		EntityCounter.refresh();
		ctx.getSource().sendFeedback(prefix().append("Bereich ausgeschaltet."));
		return Command.SINGLE_SUCCESS;
	}

	private static int areaRadius(CommandContext<FabricClientCommandSource> ctx) {
		CountConfig config = CountConfig.get();
		config.radius = IntegerArgumentType.getInteger(ctx, "blocks");
		config.areaMode = CountConfig.AreaMode.RADIUS;
		config.save();
		EntityCounter.refresh();
		ctx.getSource().sendFeedback(prefix().append("Bereich: Kugel mit Radius " + config.radius + " um dich."));
		return Command.SINGLE_SUCCESS;
	}

	private static int areaPos(CommandContext<FabricClientCommandSource> ctx, int corner) {
		FabricClientCommandSource source = ctx.getSource();
		BlockPos pos = source.getPlayer().blockPosition();
		int[] coords = {pos.getX(), pos.getY(), pos.getZ()};
		CountConfig config = CountConfig.get();
		String dimension = source.getPlayer().level().dimension().identifier().toString();
		if (config.boxDimension != null && !config.boxDimension.equals(dimension)) {
			// Corners from another dimension make no sense together.
			config.boxPos1 = null;
			config.boxPos2 = null;
		}
		config.boxDimension = dimension;
		if (corner == 1) {
			config.boxPos1 = coords;
		} else {
			config.boxPos2 = coords;
		}
		MutableComponent message = prefix().append("pos" + corner + " gesetzt: " + formatPos(coords) + ".");
		if (config.boxPos1 != null && config.boxPos2 != null) {
			config.areaMode = CountConfig.AreaMode.BOX;
			message.append(" Box ist aktiv.");
		} else {
			message.append(" Jetzt noch pos" + (corner == 1 ? 2 : 1) + " setzen.");
		}
		config.save();
		EntityCounter.refresh();
		source.sendFeedback(message);
		return Command.SINGLE_SUCCESS;
	}

	private static int areaBox(CommandContext<FabricClientCommandSource> ctx) {
		CountConfig config = CountConfig.get();
		config.boxPos1 = new int[]{IntegerArgumentType.getInteger(ctx, "x1"), IntegerArgumentType.getInteger(ctx, "y1"), IntegerArgumentType.getInteger(ctx, "z1")};
		config.boxPos2 = new int[]{IntegerArgumentType.getInteger(ctx, "x2"), IntegerArgumentType.getInteger(ctx, "y2"), IntegerArgumentType.getInteger(ctx, "z2")};
		config.boxDimension = ctx.getSource().getPlayer().level().dimension().identifier().toString();
		config.areaMode = CountConfig.AreaMode.BOX;
		config.save();
		EntityCounter.refresh();
		ctx.getSource().sendFeedback(prefix().append("Bereich: Box von " + formatPos(config.boxPos1) + " bis " + formatPos(config.boxPos2) + "."));
		return Command.SINGLE_SUCCESS;
	}

	private static String formatPos(int[] pos) {
		return pos == null ? "-" : pos[0] + " " + pos[1] + " " + pos[2];
	}

	// ---- hud ----

	private static int hudToggle(CommandContext<FabricClientCommandSource> ctx) {
		return hudSet(ctx, !CountConfig.get().hudVisible);
	}

	private static int hudSet(CommandContext<FabricClientCommandSource> ctx, boolean visible) {
		CountConfig config = CountConfig.get();
		config.hudVisible = visible;
		config.save();
		ctx.getSource().sendFeedback(prefix().append("Anzeige " + (visible ? "an." : "aus.")));
		return Command.SINGLE_SUCCESS;
	}

	private static int hudCorner(CommandContext<FabricClientCommandSource> ctx, CountConfig.Corner corner) {
		CountConfig config = CountConfig.get();
		config.hudCorner = corner;
		config.hudVisible = true;
		config.save();
		ctx.getSource().sendFeedback(prefix().append("Anzeige-Ecke: " + corner.name().toLowerCase(Locale.ROOT)));
		return Command.SINGLE_SUCCESS;
	}

	private static LiteralArgumentBuilder<FabricClientCommandSource> literal(String name) {
		return LiteralArgumentBuilder.literal(name);
	}

	private static <T> RequiredArgumentBuilder<FabricClientCommandSource, T> argument(String name, ArgumentType<T> type) {
		return RequiredArgumentBuilder.argument(name, type);
	}

	static MutableComponent prefix() {
		return Component.literal("").append(Component.literal("[EntCount] ").withStyle(ChatFormatting.DARK_AQUA));
	}
}
