package com.martinqertius.bottiertagger;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class BotTierTaggerConfig {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("bot-tier-tagger.properties");

    public static volatile String mode = "Overall";
    public static volatile boolean enabled = true;

    private BotTierTaggerConfig() {
    }

    public static void load() {
        if (!Files.exists(FILE)) {
            save();
            return;
        }

        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(FILE)) {
            properties.load(reader);
            String loadedMode = properties.getProperty("mode", "Overall");
            String canonical = TierDataManager.canonicalMode(loadedMode);
            mode = canonical == null ? "Overall" : canonical;
            enabled = Boolean.parseBoolean(properties.getProperty("enabled", "true"));
        } catch (IOException exception) {
            mode = "Overall";
            enabled = true;
        }
    }

    public static synchronized void save() {
        Properties properties = new Properties();
        properties.setProperty("mode", mode);
        properties.setProperty("enabled", Boolean.toString(enabled));
        try {
            Files.createDirectories(FILE.getParent());
            try (Writer writer = Files.newBufferedWriter(FILE)) {
                properties.store(writer, "Bot Tier Tagger settings");
            }
        } catch (IOException ignored) {
            // The mod can still run with in-memory settings if the config cannot be written.
        }
    }
}
