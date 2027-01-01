package com.windowsizeutils;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class WindowSizeConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("WindowSizeUtils");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("windowsizeutils.json");

    public static final int MIN_WINDOW_WIDTH = 160;
    public static final int MIN_WINDOW_HEIGHT = 120;
    public static final int MAX_WINDOW_DIMENSION = 16384;
    public static final int MIN_RATIO = 1;
    public static final int MAX_RATIO = 10000;

    private static WindowSizeConfig instance = new WindowSizeConfig();

    public boolean lockAspectRatio = false;
    public int aspectRatioWidth = 16;
    public int aspectRatioHeight = 9;
    public boolean applySizeOnStartup = false;
    public int targetWidth = 1280;
    public int targetHeight = 720;

    public static WindowSizeConfig get() {
        return instance;
    }

    public static void load() {
        if (!Files.exists(CONFIG_PATH)) {
            instance = new WindowSizeConfig();
            return;
        }
        try (Reader reader = Files.newBufferedReader(CONFIG_PATH, StandardCharsets.UTF_8)) {
            WindowSizeConfig loaded = GSON.fromJson(reader, WindowSizeConfig.class);
            instance = loaded != null ? loaded : new WindowSizeConfig();
            instance.sanitize();
        } catch (Exception e) {
            LOGGER.warn("Failed to load config from {}, using defaults", CONFIG_PATH, e);
            instance = new WindowSizeConfig();
        }
    }

    public void save() {
        sanitize();
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            try (Writer writer = Files.newBufferedWriter(CONFIG_PATH, StandardCharsets.UTF_8)) {
                GSON.toJson(this, writer);
            }
        } catch (IOException e) {
            LOGGER.error("Failed to save config to {}", CONFIG_PATH, e);
        }
    }

    private void sanitize() {
        aspectRatioWidth = clampOrDefault(aspectRatioWidth, MIN_RATIO, MAX_RATIO, 16);
        aspectRatioHeight = clampOrDefault(aspectRatioHeight, MIN_RATIO, MAX_RATIO, 9);
        targetWidth = clampOrDefault(targetWidth, MIN_WINDOW_WIDTH, MAX_WINDOW_DIMENSION, 1280);
        targetHeight = clampOrDefault(targetHeight, MIN_WINDOW_HEIGHT, MAX_WINDOW_DIMENSION, 720);
    }

    private static int clampOrDefault(int value, int min, int max, int defaultValue) {
        if (value < min || value > max) {
            return defaultValue;
        }
        return value;
    }
}
