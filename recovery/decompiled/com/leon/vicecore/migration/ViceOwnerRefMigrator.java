package com.leon.vicecore.migration;

import com.google.gson.GsonBuilder;
import com.leon.vicecore.api.ViceOwnerRefService;
import com.leon.vicecore.storage.ViceWorldStorage;
import com.leon.viceeconomy.data.MoneyState;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.server.MinecraftServer;

public final class ViceOwnerRefMigrator {
   private ViceOwnerRefMigrator() {
   }

   public static void migrateWorld(MinecraftServer server) {
      List<Map<String, String>> changes = new ArrayList<>();

      for (MoneyState.Account account : MoneyState.INSTANCE.accounts.values()) {
         if (account != null && account.owner != null) {
            String before = account.owner;
            String after = ViceOwnerRefService.normalize(before);
            if (!after.isBlank() && !before.equals(after)) {
               account.owner = after;
               changes.add(Map.of("kind", "account", "id", account.id, "before", before, "after", after));
            }
         }
      }

      try {
         Map<String, Object> report = new LinkedHashMap<>();
         report.put("createdAt", Instant.now().toString());
         report.put("changedCount", changes.size());
         report.put("changes", changes);
         Path file = ViceWorldStorage.file(server, "vice", "migrations/owner-ref-migration-report.json");
         Files.createDirectories(file.getParent());
         Files.writeString(file, new GsonBuilder().setPrettyPrinting().create().toJson(report));
      } catch (Exception e) {
         System.err.println("[VICE Core] Owner-ref migration report failed: " + e.getMessage());
      }

      if (!changes.isEmpty()) {
         MoneyState.INSTANCE.save();
      }
   }
}
