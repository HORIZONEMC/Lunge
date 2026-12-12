package com.example.spearlunge;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public final class SpearLungeConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("spearlunge.json");

    /** Master switch. */
    public boolean enabled = true;
    /** Ticks (20 per second) to wait after an activation before another one is allowed. */
    public int cooldownTicks = 4;
    /** If true, clicking while aiming at a block does nothing, so normal mining is never interrupted. */
    public boolean skipWhenTargetingBlocks = true;

    public static SpearLungeConfig load() {
        SpearLungeConfig cfg = new SpearLungeConfig();
        if (Files.exists(PATH)) {
            try (Reader reader = Files.newBufferedReader(PATH)) {
                SpearLungeConfig loaded = GSON.fromJson(reader, SpearLungeConfig.class);
                if (loaded != null) cfg = loaded;
            } catch (IOException | RuntimeException e) {
                SpearLungeClient.LOGGER.warn("Could not read config, using defaults", e);
            }
        }
        cfg.cooldownTicks = Math.max(0, Math.min(100, cfg.cooldownTicks));
        cfg.save(); // writes defaults / clamped values back
        return cfg;
    }

    public void save() {
        try (Writer writer = Files.newBufferedWriter(PATH)) {
            GSON.toJson(this, writer);
        } catch (IOException e) {
            SpearLungeClient.LOGGER.warn("Could not save config", e);
        }
    }
        }
