package com.packofblocks.tinydebug.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public final class TinyDebugConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("tinydebug.json");

    public boolean enabled = true;
    public String presetName = "Compact";

    public int x = 6;
    public int y = 6;
    public int textColor = 0xFFFFFFFF;
    public int labelColor = 0xFFBFBFBF;
    public int backgroundColor = 0x88000000;
    public int borderColor = 0x55FFFFFF;
    public boolean shadow = true;
    public boolean showBackground = true;
    public boolean showLabels = true;
    public boolean compactSingleLine = true;

    public Modules modules = new Modules();

    public String copyFormat = "spaces";

    public boolean hasLastDeath = false;
    public int lastDeathX = 0;
    public int lastDeathY = 0;
    public int lastDeathZ = 0;

    public static TinyDebugConfig load() {
        if (!Files.exists(CONFIG_PATH)) {
            TinyDebugConfig config = new TinyDebugConfig();
            config.applyCompactPreset();
            config.save();
            return config;
        }

        try (Reader reader = Files.newBufferedReader(CONFIG_PATH)) {
            TinyDebugConfig config = GSON.fromJson(reader, TinyDebugConfig.class);
            if (config == null) {
                config = new TinyDebugConfig();
            }
            config.fixNulls();
            return config;
        } catch (Exception exception) {
            TinyDebugConfig config = new TinyDebugConfig();
            config.applyCompactPreset();
            config.save();
            return config;
        }
    }

    public void save() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            try (Writer writer = Files.newBufferedWriter(CONFIG_PATH)) {
                GSON.toJson(this, writer);
            }
        } catch (IOException ignored) {
            // We intentionally do not crash the game if config saving fails.
        }
    }

    public void cyclePreset() {
        switch (presetName) {
            case "Compact" -> applySurvivalPreset();
            case "Survival" -> applyBuilderPreset();
            case "Builder" -> applyNetherPreset();
            case "Nether" -> applyPerformancePreset();
            case "Performance" -> applyCompactPreset();
            default -> applyCompactPreset();
        }
    }

    public void applyCompactPreset() {
        presetName = "Compact";
        compactSingleLine = true;
        modules = new Modules();
        modules.coordinates = true;
        modules.facing = true;
        modules.fps = true;
    }

    public void applySurvivalPreset() {
        presetName = "Survival";
        compactSingleLine = false;
        modules = new Modules();
        modules.coordinates = true;
        modules.facing = true;
        modules.biome = true;
        modules.fps = true;
        modules.day = true;
        modules.lastDeath = true;
        modules.portalConversion = true;
    }

    public void applyBuilderPreset() {
        presetName = "Builder";
        compactSingleLine = false;
        modules = new Modules();
        modules.coordinates = true;
        modules.facing = true;
        modules.biome = true;
        modules.targetBlock = true;
        modules.targetPosition = true;
        modules.light = true;
        modules.spawnWarning = true;
    }

    public void applyNetherPreset() {
        presetName = "Nether";
        compactSingleLine = false;
        modules = new Modules();
        modules.coordinates = true;
        modules.facing = true;
        modules.biome = true;
        modules.portalConversion = true;
        modules.fps = true;
    }

    public void applyPerformancePreset() {
        presetName = "Performance";
        compactSingleLine = false;
        modules = new Modules();
        modules.fps = true;
        modules.memory = true;
        modules.coordinates = true;
        modules.biome = true;
    }

    private void fixNulls() {
        if (presetName == null || presetName.isBlank()) {
            presetName = "Custom";
        }
        if (modules == null) {
            modules = new Modules();
        }
        if (copyFormat == null || copyFormat.isBlank()) {
            copyFormat = "spaces";
        }
    }

    public static final class Modules {
        public boolean coordinates = true;
        public boolean facing = true;
        public boolean biome = false;
        public boolean fps = true;
        public boolean memory = false;
        public boolean chunk = false;
        public boolean targetBlock = false;
        public boolean targetPosition = false;
        public boolean light = false;
        public boolean spawnWarning = false;
        public boolean day = false;
        public boolean portalConversion = false;
        public boolean lastDeath = false;
    }
}
