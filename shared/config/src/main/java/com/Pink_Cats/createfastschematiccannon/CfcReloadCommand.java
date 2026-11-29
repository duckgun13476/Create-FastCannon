package com.Pink_Cats.createfastschematiccannon;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.io.ParsingException;
import com.electronwill.nightconfig.toml.TomlParser;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.LiteralMessage;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

final class CfcReloadCommand {
    static final String FILE_NAME = "createfastschematiccannon-common.toml";

    private CfcReloadCommand() {}

    static <S> void register(CommandDispatcher<S> dispatcher, Predicate<S> isOperator, Path configDirectory,
                             BiPredicate<String, Object> isValid, BiConsumer<S, String> feedback) {
        dispatcher.register(LiteralArgumentBuilder.<S>literal("cfc").requires(isOperator)
                .then(LiteralArgumentBuilder.<S>literal("reload").executes(context -> {
                    reload(configDirectory.resolve(FILE_NAME), isValid);
                    feedback.accept(context.getSource(), "CFC configuration reloaded.");
                    return 1;
                })));
    }

    static void reload(Path file, BiPredicate<String, Object> isValid) throws CommandSyntaxException {
        // Coordinate with the normal loader callback without replacing its config or watcher.
        synchronized (Config.class) {
            final CommentedConfig input;
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                input = new TomlParser().parse(reader);
            } catch (IOException | ParsingException exception) {
                throw invalid("Cannot read " + FILE_NAME + "; check that it exists and contains valid TOML.");
            }
            CfcRuntimeConfig.applySettings(
                    read(input, "EnableCannonSpeedUp", Boolean.class, isValid),
                    read(input, "SpeedupPerTick", Integer.class, isValid),
                    read(input, "MaxCannonWorkMillisPerTick", Integer.class, isValid),
                    read(input, "EnableCannonTickProtection", Boolean.class, isValid),
                    read(input, "lazyTick", Integer.class, isValid),
                    readProtectedBlocks(input, isValid),
                    read(input, "debug", Boolean.class, isValid),
                    read(input, "gunpowder_blocks_compat", Boolean.class, isValid));
        }
    }

    private static <T> T read(CommentedConfig input, String key, Class<T> type, BiPredicate<String, Object> isValid)
            throws CommandSyntaxException {
        Object value = input.get(key);
        if (!type.isInstance(value) || !validValue(isValid, key, value)) {
            throw invalid("Invalid or missing CFC setting: " + key);
        }
        return type.cast(value);
    }

    private static List<String> readProtectedBlocks(CommentedConfig input, BiPredicate<String, Object> isValid)
            throws CommandSyntaxException {
        List<?> values = read(input, "blocks_unbreak", List.class, isValid);
        List<String> blocks = new ArrayList<>(values.size());
        for (Object value : values) {
            if (!(value instanceof String)) throw invalid("Invalid or missing CFC setting: blocks_unbreak");
            blocks.add((String) value);
        }
        return blocks;
    }

    private static boolean validValue(BiPredicate<String, Object> validator, String key, Object value) {
        try {
            return validator.test(key, value);
        } catch (RuntimeException exception) {
            // Registry ID validators in older loaders can throw for malformed strings.
            return false;
        }
    }

    private static CommandSyntaxException invalid(String message) {
        return new SimpleCommandExceptionType(new LiteralMessage(message)).create();
    }
}
