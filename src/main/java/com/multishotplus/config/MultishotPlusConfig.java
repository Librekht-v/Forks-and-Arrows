package com.multishotplus.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.multishotplus.MultishotPlusMod;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class MultishotPlusConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance()
            .getConfigDir()
            .resolve("multishot_plus.json");

    private static MultishotPlusConfig instance = new MultishotPlusConfig();

    public int multishotSpreadAngle = TensionLevel.LEVEL_1.spreadAngle();

    public static MultishotPlusConfig get() {
        return instance;
    }

    public TensionLevel tensionLevel() {
        return TensionLevel.fromAngle(this.multishotSpreadAngle);
    }

    public void setTensionLevel(TensionLevel level) {
        this.multishotSpreadAngle = (level != null ? level : TensionLevel.LEVEL_1).spreadAngle();
    }

    public static void load() {
        if (!Files.exists(CONFIG_PATH)) {
            instance = new MultishotPlusConfig();
            save();
            return;
        }
        try (Reader reader = Files.newBufferedReader(CONFIG_PATH, StandardCharsets.UTF_8)) {
            MultishotPlusConfig loaded = GSON.fromJson(reader, MultishotPlusConfig.class);
            if (loaded != null) {
                loaded.sanitize();
                instance = loaded;
            } else {
                instance = new MultishotPlusConfig();
            }
        } catch (Exception e) {
            MultishotPlusMod.LOGGER.warn("Failed to load config {}, using defaults", CONFIG_PATH, e);
            instance = new MultishotPlusConfig();
        }
    }

    public static void save() {
        instance.sanitize();
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            try (Writer writer = Files.newBufferedWriter(CONFIG_PATH, StandardCharsets.UTF_8)) {
                GSON.toJson(instance, writer);
            }
        } catch (IOException e) {
            MultishotPlusMod.LOGGER.warn("Failed to save config {}", CONFIG_PATH, e);
        }
    }

    public void sanitize() {
        this.multishotSpreadAngle = TensionLevel.fromAngle(this.multishotSpreadAngle).spreadAngle();
    }
}
