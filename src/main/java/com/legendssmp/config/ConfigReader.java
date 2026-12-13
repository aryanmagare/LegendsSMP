package com.legendssmp.config;

import java.util.List;
import java.util.function.Consumer;
import org.bukkit.configuration.ConfigurationSection;

/** Typed reads that report bad values and fall back to a default. */
public final class ConfigReader {

    private final String file;
    private final ConfigurationSection source;
    private final Consumer<String> warn;

    public ConfigReader(String file, ConfigurationSection source, Consumer<String> warn) {
        this.file = file;
        this.source = source;
        this.warn = warn;
    }

    public boolean flag(String path, boolean fallback) {
        Object value = source.get(path);
        if (value == null) {
            return fallback;
        }
        if (value instanceof Boolean bool) {
            return bool;
        }
        return reject(path, value, "true or false", fallback);
    }

    public double number(String path, double fallback, double min, double max) {
        Object value = source.get(path);
        if (value == null) {
            return fallback;
        }
        if (value instanceof Number number && number.doubleValue() >= min && number.doubleValue() <= max) {
            return number.doubleValue();
        }
        return reject(path, value, "a number from " + min + " to " + max, fallback);
    }

    public int integer(String path, int fallback, int min, int max) {
        return (int) number(path, fallback, min, max);
    }

    public String text(String path, String fallback) {
        Object value = source.get(path);
        return value == null ? fallback : value.toString();
    }

    public List<String> list(String path) {
        Object value = source.get(path);
        if (value == null) {
            return List.of();
        }
        if (value instanceof List<?> list) {
            return list.stream().map(String::valueOf).toList();
        }
        return reject(path, value, "a list", List.of());
    }

    private <T> T reject(String path, Object value, String expected, T fallback) {
        warn.accept(file + ": " + path + " must be " + expected + ", got '" + value + "'. Using " + fallback + ".");
        return fallback;
    }
}
