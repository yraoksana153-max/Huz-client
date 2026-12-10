package com.huz.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public final class ClientConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path ROOT = FabricLoader.getInstance().getConfigDir().resolve("huzclient");
    private static final Path CONFIG_FILE = ROOT.resolve("settings.json");

    public static final class Module {
        public boolean enabled = false;
        public int delayMs = 50;
        public double range = 4.0;
        public int bind = -1;
        public int health = 8;
        public boolean autoPlaceRails = true;
        public boolean flamingArrowActivation = true;
    }

    public final Map<String, Module> modules = new LinkedHashMap<>();
    public boolean hudEnabled = true;
    public String activeProfile = "default";

    public ClientConfig() {
        modules.put("Auto Crystal", new Module());
        modules.put("Auto Totem", new Module());
        modules.put("Auto Anchor", new Module());
        modules.put("Auto Minecart", new Module());
    }

    public static ClientConfig load() {
        try {
            Files.createDirectories(ROOT);
            if (Files.exists(CONFIG_FILE)) {
                ClientConfig loaded = GSON.fromJson(Files.readString(CONFIG_FILE), ClientConfig.class);
                if (loaded != null) {
                    if (loaded.modules == null) return new ClientConfig();
                    ClientConfig defaults = new ClientConfig();
                    defaults.modules.forEach(loaded.modules::putIfAbsent);
                    return loaded;
                }
            }
        } catch (Exception e) {
            System.err.println("[HUZ CLIENT] Could not load settings: " + e.getMessage());
        }
        return new ClientConfig();
    }

    public void save() {
        try {
            Files.createDirectories(ROOT);
            Files.writeString(CONFIG_FILE, GSON.toJson(this), StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("[HUZ CLIENT] Could not save settings: " + e.getMessage());
        }
    }

    public Path profilePath(String name) {
        String safe = name == null ? "default" : name.trim().replaceAll("[^a-zA-Z0-9_-]", "_");
        if (safe.isBlank()) safe = "default";
        return ROOT.resolve("profiles").resolve(safe + ".json");
    }

    public boolean saveProfile(String name) {
        try {
            Path file = profilePath(name);
            Files.createDirectories(file.getParent());
            activeProfile = file.getFileName().toString().replaceFirst("\\.json$", "");
            Files.writeString(file, GSON.toJson(this), StandardCharsets.UTF_8);
            save();
            return true;
        } catch (IOException e) {
            System.err.println("[HUZ CLIENT] Could not save profile: " + e.getMessage());
            return false;
        }
    }

    public boolean loadProfile(String name) {
        try {
            Path file = profilePath(name);
            if (!Files.exists(file)) return false;
            ClientConfig loaded = GSON.fromJson(Files.readString(file), ClientConfig.class);
            if (loaded == null || loaded.modules == null) return false;
            modules.clear();
            modules.putAll(loaded.modules);
            new ClientConfig().modules.forEach(modules::putIfAbsent);
            hudEnabled = loaded.hudEnabled;
            activeProfile = file.getFileName().toString().replaceFirst("\\.json$", "");
            save();
            return true;
        } catch (Exception e) {
            System.err.println("[HUZ CLIENT] Could not load profile: " + e.getMessage());
            return false;
        }
    }
}
