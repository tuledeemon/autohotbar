package com.skript.autohotbar.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

public final class ConfigManager {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static Path configPath;
   private static Config current = new Config();

   public static Config get() {
      return current;
   }

   public static void apply(Config next) {
      next.normalize();
      current = next;
      save();
   }

   public static Path path() {
      return configPath;
   }

   public static void init() {
      configPath = FabricLoader.getInstance().getConfigDir().resolve("autohotbar.json");
      load();
   }

   public static void load() {
      try {
         if (Files.exists(configPath)) {
            String json = Files.readString(configPath);
            Config loaded = (Config)GSON.fromJson(json, Config.class);
            if (loaded != null) {
               loaded.normalize();
               current = loaded;
               return;
            }
         }
      } catch (Exception e) {
         AutoHotbarClient.LOGGER.warn("Failed to load config, using defaults: {}", e.getMessage());
      }

      current = new Config();
      current.normalize();
      save();
   }

   public static void save() {
      try {
         Files.createDirectories(configPath.getParent());
         Files.writeString(configPath, GSON.toJson(current));
      } catch (IOException e) {
         AutoHotbarClient.LOGGER.warn("Failed to save config: {}", e.getMessage());
      }
   }
}
