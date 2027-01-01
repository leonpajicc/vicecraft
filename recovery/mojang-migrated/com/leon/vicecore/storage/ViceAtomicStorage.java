package com.leon.vicecore.storage;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;

public final class ViceAtomicStorage {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

   private ViceAtomicStorage() {
   }

   public static <T> T readJson(Path file, Class<T> type, T fallback, String moduleName) {
      return readJson(file, (Type)type, fallback, moduleName);
   }

   public static <T> T readJson(Path file, Type type, T fallback, String moduleName) {
      if (!Files.exists(file)) {
         return fallback;
      }

      try (Reader reader = Files.newBufferedReader(file)) {
         T value = (T)GSON.fromJson(reader, type);
         return value == null ? fallback : value;
      } catch (Exception e) {
         Path backup = file.resolveSibling(file.getFileName() + ".backup.json");
         if (Files.exists(backup)) {
            try (Reader reader = Files.newBufferedReader(backup)) {
               T value = (T)GSON.fromJson(reader, type);
               if (value != null) {
                  return value;
               }
            } catch (Exception backupError) {
               System.err.println("[" + moduleName + "] backup recovery failed for " + file + ": " + backupError.getMessage());
            }
         }

         System.err.println("[" + moduleName + "] load failed for " + file + ": " + e.getMessage());
         return fallback;
      }
   }

   public static void writeJson(Path file, Object value, String moduleName) {
      try {
         Files.createDirectories(file.getParent());
         Path backup = file.resolveSibling(file.getFileName() + ".backup.json");
         if (Files.exists(file)) {
            Files.copy(file, backup, StandardCopyOption.REPLACE_EXISTING);
         }

         Path tmp = file.resolveSibling(file.getFileName() + ".tmp");

         try (Writer writer = Files.newBufferedWriter(tmp, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
            GSON.toJson(value, writer);
         }

         try {
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
         } catch (Exception atomicMoveFailed) {
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
         }
      } catch (Exception e) {
         System.err.println("[" + moduleName + "] save failed for " + file + ": " + e.getMessage());
         throw new IllegalStateException("Could not save " + moduleName + " state to " + file, e);
      }
   }
}
