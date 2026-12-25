package ru.easymine;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class EasyMineConfig {
    private static final Path FILE = FabricLoader.getInstance()
            .getConfigDir().resolve("easymine.properties");

    public static boolean enabled = true;
    public static MiningMode mode = MiningMode.SINGLE;
    public static int width = 3;
    public static int height = 3;

    private EasyMineConfig() {
    }

    public static void load() {
        if (!Files.exists(FILE)) {
            save();
            return;
        }

        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(FILE)) {
            properties.load(input);
            enabled = Boolean.parseBoolean(properties.getProperty("enabled", "true"));
            mode = parseMode(properties.getProperty("mode", "SINGLE"));
            width = parseInt(properties.getProperty("width"), 3);
            height = parseInt(properties.getProperty("height"), 3);
            clamp();
        } catch (IOException ignored) {
            // Defaults remain active if the config file cannot be read.
        }
    }

    public static void save() {
        clamp();
        Properties properties = new Properties();
        properties.setProperty("enabled", Boolean.toString(enabled));
        properties.setProperty("mode", mode.name());
        properties.setProperty("width", Integer.toString(width));
        properties.setProperty("height", Integer.toString(height));

        try {
            Files.createDirectories(FILE.getParent());
            try (OutputStream output = Files.newOutputStream(FILE)) {
                properties.store(output, "EasyMine settings");
            }
        } catch (IOException ignored) {
            // The mod remains usable for this session if saving fails.
        }
    }

    public static void clamp() {
        width = Math.max(1, Math.min(5, width));
        height = Math.max(1, Math.min(5, height));
        if (mode == null) mode = MiningMode.SINGLE;
    }

    private static int parseInt(String value, int fallback) {
        try {
            return Integer.parseInt(value);
        } catch (RuntimeException ignored) {
            return fallback;
        }
    }

    private static MiningMode parseMode(String value) {
        try {
            return MiningMode.valueOf(value.toUpperCase());
        } catch (RuntimeException ignored) {
            return MiningMode.SINGLE;
        }
    }
}
