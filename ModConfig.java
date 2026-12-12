package com.abyssaltech.config;

import com.abyssaltech.AbyssalTech;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * All balance numbers live here (config/abyssaltech.json), so balance can be tuned without touching code.
 * Add new fields with defaults: old config files keep working.
 */
public class ModConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static ModConfig instance = new ModConfig();

    // ---------- Leviathan: stats ----------
    public double leviathanHealth = 1500.0;      // Warden = 500, Ender Dragon = 200
    public double leviathanSpeed = 0.7;
    public double tailSwipeDamage = 30.0;
    public double pressureSpitDamage = 20.0;
    public double tailSwipeRange = 14.0;
    public double pressureSpitRange = 48.0;
    public int tailSwipeCooldownTicks = 120;
    public int pressureSpitCooldownTicks = 160;

    // ---------- Leviathan: deep-ocean event ----------
    public boolean leviathanEventEnabled = true;
    public int minWaterColumn = 40;              // total water column height at the player position
    public int maxLightLevel = 4;                // "dark water" threshold
    public boolean requireOceanBiome = true;
    public int checkIntervalTicks = 200;         // how often each player is checked
    public double chancePerCheck = 0.01;         // chance per check when all conditions are met
    public int cooldownTicks = 24000;            // per player, 20 minutes
    public double aggressiveChance = 0.05;       // chance that the visit is a real attack
    public int spawnDistanceMin = 28;
    public int spawnDistanceMax = 48;
    public int visitDurationTicks = 1800;        // peaceful pass, 90 seconds
    public int attackDurationTicks = 2400;       // hostile event, 2 minutes

    // ---------- Dragon lair rings ----------
    public int ringBaseDistance = 1000;
    public double ringGrowth = 1.3;              // ring k multiplier = ringGrowth^(k-1)  (placeholder rule)
    public int ringMinGap = 250;                 // each ring is at least this far beyond the previous one

    public static ModConfig get() {
        return instance;
    }

    public static void load() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve(AbyssalTech.MOD_ID + ".json");
        if (Files.exists(path)) {
            try (Reader reader = Files.newBufferedReader(path)) {
                ModConfig loaded = GSON.fromJson(reader, ModConfig.class);
                if (loaded != null) instance = loaded;
            } catch (Exception e) {
                AbyssalTech.LOGGER.error("Could not read config, using defaults", e);
            }
        }
        save(path); // rewrite so new fields appear in the file
    }

    private static void save(Path path) {
        try (Writer writer = Files.newBufferedWriter(path)) {
            GSON.toJson(instance, writer);
        } catch (IOException e) {
            AbyssalTech.LOGGER.error("Could not write config", e);
        }
    }
}
