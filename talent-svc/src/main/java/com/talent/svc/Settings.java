package com.talent.svc;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import net.fabricmc.loader.api.FabricLoader;

/** Everything this mod remembers, kept in config/talentsvc.properties. */
final class Settings {
    static final Properties data = new Properties();

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("talentsvc.properties");
    }

    static void load() {
        if (!Files.exists(file())) return;
        try (Reader in = Files.newBufferedReader(file())) {
            data.load(in);
            // 2.4 merged the two outline colours into one
            Object block = data.remove("custom.7");
            if (block != null) data.setProperty("custom.6", block.toString());
        } catch (IOException | IllegalArgumentException e) {
            System.err.println("Could not load voice settings: " + e);
        }
    }

    static void save() {
        try (Writer out = Files.newBufferedWriter(file())) {
            data.store(out, "Talent`s Simple Voice Chat");
        } catch (IOException e) {
            System.err.println("Could not save voice settings: " + e);
        }
    }

    static double number(String key, double fallback) {
        String value = data.getProperty(key);
        if (value == null) return fallback;
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    /** Fast mode: fewer moving things, for more FPS. */
    static boolean fast() {
        return flag("fast", false);
    }

    static int whole(String key, int fallback) {
        return (int) number(key, fallback);
    }

    static boolean flag(String key, boolean fallback) {
        return Boolean.parseBoolean(data.getProperty(key, String.valueOf(fallback)));
    }

    static void set(String key, Object value) {
        data.setProperty(key, String.valueOf(value));
        save();
    }
}
