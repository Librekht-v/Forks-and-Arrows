package com.forksandarrows.config;

import com.forksandarrows.ForksAndArrowsMod;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ForksAndArrowsConfig {
    public static final float DEFAULT_MULTISHOT_SPREAD_ANGLE = 20.0f;
    public static final float MIN_MULTISHOT_SPREAD_ANGLE = 3.0f;
    public static final float MAX_MULTISHOT_SPREAD_ANGLE = 20.0f;
    public static final float BASE_CROSSBOW_RELOAD_SECONDS = 1.25f;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance()
            .getConfigDir()
            .resolve("forks_and_arrows.json");

    private static ForksAndArrowsConfig instance = new ForksAndArrowsConfig();

    public float multishotSpreadAngle = DEFAULT_MULTISHOT_SPREAD_ANGLE;

    public static ForksAndArrowsConfig get() {
        return instance;
    }

    public static void load() {
        if (!Files.exists(CONFIG_PATH)) {
            instance = new ForksAndArrowsConfig();
            save();
            return;
        }
        try (Reader reader = Files.newBufferedReader(CONFIG_PATH, StandardCharsets.UTF_8)) {
            ForksAndArrowsConfig loaded = GSON.fromJson(reader, ForksAndArrowsConfig.class);
            if (loaded != null) {
                loaded.sanitize();
                instance = loaded;
            } else {
                instance = new ForksAndArrowsConfig();
            }
        } catch (Exception e) {
            ForksAndArrowsMod.LOGGER.warn("Failed to load config {}, using defaults", CONFIG_PATH, e);
            instance = new ForksAndArrowsConfig();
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
            ForksAndArrowsMod.LOGGER.warn("Failed to save config {}", CONFIG_PATH, e);
        }
    }

    public void resetToVanilla() {
        this.multishotSpreadAngle = DEFAULT_MULTISHOT_SPREAD_ANGLE;
    }

    public void sanitize() {
        if (Float.isNaN(this.multishotSpreadAngle) || Float.isInfinite(this.multishotSpreadAngle)) {
            this.multishotSpreadAngle = DEFAULT_MULTISHOT_SPREAD_ANGLE;
        }
        this.multishotSpreadAngle = clamp(this.multishotSpreadAngle);
    }

    public static float clamp(float angle) {
        return Math.max(MIN_MULTISHOT_SPREAD_ANGLE, Math.min(MAX_MULTISHOT_SPREAD_ANGLE, angle));
    }

    /**
     * Additive reload time penalty (in seconds) for tightening Multishot spread below 20 deg:
     * - 19..10 deg: +0.025s per degree (0.250s total at 10 deg)
     * - 9..6 deg:   +0.030s per degree (0.370s total at 6 deg)
     * - 5..3 deg:   +0.100s per degree (0.470s at 5 deg, 0.570s at 4 deg, 0.670s at 3 deg)
     */
    public static float computeReloadPenaltySeconds(float angle) {
        int a = Math.round(clamp(angle));
        if (a >= 20) {
            return 0.0f;
        }
        double penalty = 0.0;
        for (int deg = 19; deg >= a; deg--) {
            if (deg >= 10) {
                penalty += 0.025;
            } else if (deg >= 6) {
                penalty += 0.030;
            } else {
                penalty += 0.100;
            }
        }
        return (float) penalty;
    }
}
