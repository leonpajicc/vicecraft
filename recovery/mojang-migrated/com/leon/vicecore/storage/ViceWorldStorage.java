package com.leon.vicecore.storage;

import java.nio.file.Path;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

public final class ViceWorldStorage {
   private ViceWorldStorage() {
   }

   public static Path getWorldViceDataRoot(MinecraftServer server) {
      return server.getWorldPath(LevelResource.ROOT).resolve("data").resolve("vice");
   }

   public static Path root(MinecraftServer server) {
      return getWorldViceDataRoot(server);
   }

   public static Path module(MinecraftServer server, String moduleId) {
      String safe = moduleId != null && !moduleId.isBlank() ? moduleId.replaceFirst("^vice-", "").replaceAll("[^a-zA-Z0-9_.-]+", "_") : "unknown";
      return root(server).resolve(safe);
   }

   public static Path file(MinecraftServer server, String moduleId, String fileName) {
      return module(server, moduleId).resolve(fileName);
   }

   public static Path legacyRootFile(MinecraftServer server, String fileName) {
      return server.getWorldPath(LevelResource.ROOT).resolve(fileName);
   }
}
