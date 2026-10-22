package com.Pink_Cats.createfastschematiccannon;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Properties;
import java.util.Set;

/**
 * Fabric equivalent of the CFC common config. Read once during mod
 * initialization, just as the Forge config requires a restart on hybrid hosts.
 */
public final class Config {
    private Config() {}

    public static boolean enable_CFC = true;
    public static int lazyTick = 5;
    public static int SchematicSpeedupPerTick = 20;
    public static int maxCannonWorkMillisPerTick = 20;
    public static Set<String> blocks_unbreak = Set.of("create:blaze_burner");
    public static boolean enable_debug = true;
    public static boolean enable_gunpowder_blocks_compat = false;

    public static void load() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve("createfastschematiccannon.properties");
        Properties properties = new Properties();
        properties.setProperty("EnableCannonSpeedUp", "true");
        properties.setProperty("SpeedupPerTick", "20");
        properties.setProperty("MaxCannonWorkMillisPerTick", "20");
        properties.setProperty("lazyTick", "5");
        properties.setProperty("blocks_unbreak", "create:blaze_burner");
        properties.setProperty("debug", "true");
        properties.setProperty("gunpowder_blocks_compat", "false");
        try {
            if (Files.exists(path)) {
                try (Reader reader = Files.newBufferedReader(path)) {
                    properties.load(reader);
                }
            } else {
                Files.createDirectories(path.getParent());
                try (Writer writer = Files.newBufferedWriter(path)) {
                    properties.store(writer, "Create Fast Schematic Cannon Fabric common configuration");
                }
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot load CFC configuration: " + path, exception);
        }

        enable_CFC = parseBoolean(properties, "EnableCannonSpeedUp");
        SchematicSpeedupPerTick = parseInt(properties, "SpeedupPerTick", 1, 400);
        maxCannonWorkMillisPerTick = parseInt(properties, "MaxCannonWorkMillisPerTick", 1, 50);
        lazyTick = parseInt(properties, "lazyTick", 1, 200);
        blocks_unbreak = new HashSet<>(Arrays.asList(properties.getProperty("blocks_unbreak").split(",")));
        enable_debug = parseBoolean(properties, "debug");
        enable_gunpowder_blocks_compat = parseBoolean(properties, "gunpowder_blocks_compat");
    }

    private static int parseInt(Properties properties, String key, int minimum, int maximum) {
        int value = Integer.parseInt(properties.getProperty(key).trim());
        if (value < minimum || value > maximum)
            throw new IllegalArgumentException("CFC config " + key + " must be in [" + minimum + ", " + maximum + "]");
        return value;
    }

    private static boolean parseBoolean(Properties properties, String key) {
        String value = properties.getProperty(key).trim();
        if (!value.equalsIgnoreCase("true") && !value.equalsIgnoreCase("false"))
            throw new IllegalArgumentException("CFC config " + key + " must be true or false");
        return Boolean.parseBoolean(value);
    }
}
