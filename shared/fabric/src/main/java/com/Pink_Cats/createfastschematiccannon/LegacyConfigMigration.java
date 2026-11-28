package com.Pink_Cats.createfastschematiccannon;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Properties;
import java.util.stream.Collectors;

/** One-way migration. Existing TOML always wins; the legacy file is never modified. */
public final class LegacyConfigMigration {
    public static final String TOML = "createfastschematiccannon-common.toml";
    public static final String PROPERTIES = "createfastschematiccannon.properties";

    private LegacyConfigMigration() {}

    public static void migrate(Path directory) throws IOException {
        Path target = directory.resolve(TOML);
        Path legacy = directory.resolve(PROPERTIES);
        if (Files.exists(target) || !Files.exists(legacy)) return;
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(legacy)) {
            properties.load(reader);
        }
        // Validate all fields before creating any output. Missing fields retain old defaults.
        String toml = "# Imported from " + PROPERTIES + "; this TOML is now authoritative.\n"
                + "EnableCannonSpeedUp = " + bool(properties, "EnableCannonSpeedUp", true) + "\n"
                + "SpeedupPerTick = " + integer(properties, "SpeedupPerTick", 20, 1, 400) + "\n"
                + "MaxCannonWorkMillisPerTick = " + integer(properties, "MaxCannonWorkMillisPerTick", 20, 1, 50) + "\n"
                + "EnableCannonTickProtection = " + bool(properties, "EnableCannonTickProtection", true) + "\n"
                + "lazyTick = " + integer(properties, "lazyTick", 5, 1, 200) + "\n"
                + "blocks_unbreak = [" + Arrays.stream(properties.getProperty("blocks_unbreak", "create:blaze_burner").split(","))
                        .map(LegacyConfigMigration::quote).collect(Collectors.joining(", ")) + "]\n"
                + "debug = " + bool(properties, "debug", true) + "\n"
                + "gunpowder_blocks_compat = " + bool(properties, "gunpowder_blocks_compat", false) + "\n";
        Path temporary = Files.createTempFile(directory, "cfc-config-", ".tmp");
        try {
            Files.writeString(temporary, toml);
            try {
                // Same-directory rename, never REPLACE_EXISTING: a concurrently created TOML wins.
                Files.move(temporary, target);
            } catch (FileAlreadyExistsException exception) {
                // Another initializer completed first. Do not overwrite its authoritative TOML.
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static int integer(Properties properties, String key, int fallback, int min, int max) {
        int value = Integer.parseInt(properties.getProperty(key, Integer.toString(fallback)).trim());
        if (value < min || value > max) throw new IllegalArgumentException("CFC config " + key + " must be in [" + min + ", " + max + "]");
        return value;
    }

    private static boolean bool(Properties properties, String key, boolean fallback) {
        String value = properties.getProperty(key, Boolean.toString(fallback)).trim();
        if (!value.equalsIgnoreCase("true") && !value.equalsIgnoreCase("false"))
            throw new IllegalArgumentException("CFC config " + key + " must be true or false");
        return Boolean.parseBoolean(value);
    }

    private static String quote(String value) {
        StringBuilder result = new StringBuilder("\"");
        for (char character : value.toCharArray()) {
            if (character == '\\' || character == '"') result.append('\\').append(character);
            else if (character < 0x20 || character == 0x7f) result.append(String.format("\\u%04x", (int) character));
            else result.append(character);
        }
        return result.append('"').toString();
    }
}
