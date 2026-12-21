package io.github.dukennstyuma.entitycounting;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Small text overlay with the latest counts.
 */
public final class CountHud implements HudElement {
	private static final int PADDING = 3;
	private static final int MARGIN = 4;
	private static final int LINE_HEIGHT = 10;
	private static final int MAX_TYPE_LINES = 8;

	private static final int COLOR_TITLE = 0xFFFFD75E;
	private static final int COLOR_TEXT = 0xFFFFFFFF;
	private static final int COLOR_DIM = 0xFFAAAAAA;
	private static final int COLOR_BACKGROUND = 0x90000000;

	private record Line(Component text, int color) {
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		Minecraft client = Minecraft.getInstance();
		CountConfig config = CountConfig.get();
		if (!config.hudVisible || client.player == null || client.getDebugOverlay().showDebugScreen()) {
			return;
		}

		List<Line> lines = buildLines(config, EntityCounter.latest());
		Font font = client.font;

		int width = 0;
		for (Line line : lines) {
			width = Math.max(width, font.width(line.text()));
		}
		int boxWidth = width + PADDING * 2;
		int boxHeight = lines.size() * LINE_HEIGHT + PADDING * 2 - 1;

		boolean right = config.hudCorner == CountConfig.Corner.TOP_RIGHT || config.hudCorner == CountConfig.Corner.BOTTOM_RIGHT;
		boolean bottom = config.hudCorner == CountConfig.Corner.BOTTOM_LEFT || config.hudCorner == CountConfig.Corner.BOTTOM_RIGHT;
		int x = right ? graphics.guiWidth() - boxWidth - MARGIN : MARGIN;
		// Keep clear of the hotbar when placed at the bottom.
		int y = bottom ? graphics.guiHeight() - boxHeight - MARGIN - 50 : MARGIN;

		graphics.fill(x, y, x + boxWidth, y + boxHeight, COLOR_BACKGROUND);
		int textY = y + PADDING;
		for (Line line : lines) {
			graphics.text(font, line.text(), x + PADDING, textY, line.color(), true);
			textY += LINE_HEIGHT;
		}
	}

	private static List<Line> buildLines(CountConfig config, EntityCounter.Result result) {
		List<Line> lines = new ArrayList<>();
		lines.add(new Line(Component.literal("Entities: " + describeFilter(config)), COLOR_TITLE));
		lines.add(new Line(Component.literal("Angeleint: " + result.leashed()), COLOR_TEXT));
		if (result.areaActive()) {
			lines.add(new Line(Component.literal("Im Bereich (" + describeArea(config) + "): " + result.inArea()), COLOR_TEXT));
		} else if (config.areaMode == CountConfig.AreaMode.BOX) {
			lines.add(new Line(Component.literal("Bereich: andere Dimension"), COLOR_DIM));
		}
		lines.add(new Line(Component.literal("Sichtbar: " + result.visible()), COLOR_TEXT));

		// Per-type breakdown, useful as soon as more than one type is being counted.
		if (result.perType().size() > 1) {
			int shown = 0;
			for (EntityCounter.TypeCount count : result.perType()) {
				if (shown == MAX_TYPE_LINES) {
					lines.add(new Line(Component.literal("  … +" + (result.perType().size() - shown) + " weitere"), COLOR_DIM));
					break;
				}
				StringBuilder details = new StringBuilder().append(": ").append(count.visible());
				if (count.leashed() > 0) details.append(", ").append(count.leashed()).append(" angeleint");
				if (result.areaActive()) details.append(", ").append(count.inArea()).append(" im Bereich");
				lines.add(new Line(Component.literal("  ").append(count.type().getDescription()).append(details.toString()), COLOR_DIM));
				shown++;
			}
		}
		return lines;
	}

	static String describeFilter(CountConfig config) {
		if (config.filter.isEmpty()) {
			return "alle Mobs";
		}
		if (config.filter.size() == 1) {
			return shortId(config.filter.iterator().next());
		}
		return config.filter.size() + " Typen";
	}

	static String describeArea(CountConfig config) {
		return switch (config.areaMode) {
			case OFF -> "aus";
			case RADIUS -> "Radius " + config.radius;
			case BOX -> "Box";
		};
	}

	static String shortId(String id) {
		return id.startsWith("minecraft:") ? id.substring("minecraft:".length()) : id;
	}
}
