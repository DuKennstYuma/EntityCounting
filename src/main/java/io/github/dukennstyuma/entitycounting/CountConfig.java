package io.github.dukennstyuma.entitycounting;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Persistent settings, stored as JSON in config/entitycounting.json.
 */
public final class CountConfig {
	public enum AreaMode { OFF, RADIUS, BOX }

	public enum Corner { TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT }

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("entitycounting.json");

	/** Entity type IDs to count, e.g. "minecraft:sheep". Empty means: all mobs. */
	public Set<String> filter = new LinkedHashSet<>();

	public AreaMode areaMode = AreaMode.OFF;
	public int radius = 16;

	/** Corners of the box area (block coordinates, inclusive) and the dimension it belongs to. */
	public int[] boxPos1 = null;
	public int[] boxPos2 = null;
	public String boxDimension = null;

	public boolean hudVisible = true;
	public Corner hudCorner = Corner.TOP_LEFT;

	private static CountConfig instance;

	public static CountConfig get() {
		if (instance == null) {
			instance = load();
		}
		return instance;
	}

	private static CountConfig load() {
		if (Files.exists(FILE)) {
			try (Reader reader = Files.newBufferedReader(FILE)) {
				CountConfig config = GSON.fromJson(reader, CountConfig.class);
				if (config != null) {
					config.sanitize();
					return config;
				}
			} catch (IOException | RuntimeException e) {
				EntityCountingClient.LOGGER.warn("Could not read {}, using defaults", FILE, e);
			}
		}
		return new CountConfig();
	}

	private void sanitize() {
		if (filter == null) filter = new LinkedHashSet<>();
		if (areaMode == null) areaMode = AreaMode.OFF;
		if (hudCorner == null) hudCorner = Corner.TOP_LEFT;
		radius = Math.clamp(radius, 1, EntityCounter.MAX_DISTANCE);
		if (boxPos1 != null && boxPos1.length != 3) boxPos1 = null;
		if (boxPos2 != null && boxPos2.length != 3) boxPos2 = null;
		if (areaMode == AreaMode.BOX && (boxPos1 == null || boxPos2 == null)) areaMode = AreaMode.OFF;
	}

	public void save() {
		try {
			Files.createDirectories(FILE.getParent());
			try (Writer writer = Files.newBufferedWriter(FILE)) {
				GSON.toJson(this, writer);
			}
		} catch (IOException e) {
			EntityCountingClient.LOGGER.warn("Could not save {}", FILE, e);
		}
	}
}
