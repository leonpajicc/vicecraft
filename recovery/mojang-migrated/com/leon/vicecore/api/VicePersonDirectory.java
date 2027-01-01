package com.leon.vicecore.api;

import com.leon.vicecore.storage.ViceAtomicStorage;
import com.leon.vicecore.storage.ViceWorldStorage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class VicePersonDirectory {
   public static final VicePersonDirectory INSTANCE = new VicePersonDirectory();
   private transient MinecraftServer server;
   public int schemaVersion = 7;
   public String savedByViceVersion = "0.7.2-beta";
   public String savedAt = "";
   public final Map<String, VicePersonDirectory.PersonRecord> persons = new LinkedHashMap<>();

   private VicePersonDirectory() {
   }

   public synchronized void attachServer(MinecraftServer s) {
      this.server = s;
      this.load(s);
      this.registerSystemPerson("system", "VICE System");
   }

   public synchronized void save() {
      if (this.server != null) {
         this.savedAt = Instant.now().toString();
         this.savedByViceVersion = "0.7.2-beta";
         ViceAtomicStorage.writeJson(this.file(this.server), this, "VICE Person Directory");
      }
   }

   private Path file(MinecraftServer s) {
      return ViceWorldStorage.file(s, "vice-core", "persons.json");
   }

   private synchronized void load(MinecraftServer s) {
      Path f = this.file(s);
      if (Files.exists(f)) {
         VicePersonDirectory d = ViceAtomicStorage.readJson(f, VicePersonDirectory.class, null, "VICE Person Directory");
         if (d != null) {
            this.schemaVersion = Math.max(7, d.schemaVersion);
            this.savedByViceVersion = d.savedByViceVersion == null ? "0.7.2-beta" : d.savedByViceVersion;
            this.savedAt = d.savedAt == null ? "" : d.savedAt;
            this.persons.clear();
            if (d.persons != null) {
               this.persons.putAll(d.persons);
            }
         }
      }
   }

   public synchronized VicePersonDirectory.PersonRecord registerRealPlayer(UUID uuid, String name) {
      if (uuid == null) {
         return null;
      }

      String key = uuid.toString();
      VicePersonDirectory.PersonRecord r = this.persons.get(key);
      String now = Instant.now().toString();
      if (r == null) {
         r = new VicePersonDirectory.PersonRecord();
         r.uuid = key;
         r.type = VicePersonDirectory.PersonType.REAL_PLAYER;
         r.generated = false;
         r.createdAt = now;
         this.persons.put(key, r);
      }

      r.displayName = cleanName(name, fallbackShort(uuid));
      r.lastUpdatedAt = now;
      this.save();
      return r;
   }

   public synchronized VicePersonDirectory.PersonRecord registerRealPlayer(ServerPlayer player) {
      return player == null ? null : this.registerRealPlayer(player.getUUID(), player.getName().getString());
   }

   public synchronized VicePersonDirectory.PersonRecord registerGeneratedOfflinePerson(
      String offlineIdentityName, String displayName, UUID supervisedBy, String sourceMod
   ) {
      String identity = validateOfflineIdentityName(offlineIdentityName);
      UUID uuid = generateOfflinePlayerUuid(identity);
      String key = uuid.toString();
      VicePersonDirectory.PersonRecord r = this.persons.get(key);
      String now = Instant.now().toString();
      if (r != null && r.offlineIdentityName != null && !r.offlineIdentityName.equals(identity)) {
         return r;
      }

      if (r == null) {
         r = new VicePersonDirectory.PersonRecord();
         r.uuid = key;
         r.offlineIdentityName = identity;
         r.type = VicePersonDirectory.PersonType.SIM_PLAYER;
         r.generated = true;
         r.createdAt = now;
         this.persons.put(key, r);
      }

      r.displayName = cleanName(displayName, identity);
      r.sourceMod = cleanName(sourceMod, "vice-simulator");
      r.supervisedBy = supervisedBy == null ? "" : supervisedBy.toString();
      r.lastUpdatedAt = now;
      this.save();
      return r;
   }

   public synchronized String resolvePlayerRef(String query, MinecraftServer server) {
      UUID uuid = this.resolveUuid(query, server);
      return uuid == null ? null : "player:" + uuid;
   }

   public synchronized UUID resolveUuid(String query, MinecraftServer server) {
      if (query != null && !query.isBlank()) {
         String q = query.trim();
         if (q.toLowerCase(Locale.ROOT).startsWith("player:")) {
            q = q.substring(q.indexOf(58) + 1);
         }

         try {
            return UUID.fromString(q);
         } catch (Exception var6) {
            if (server != null) {
               ServerPlayer online = server.getPlayerList().getPlayerByName(q);
               if (online != null) {
                  this.registerRealPlayer(online);
                  return online.getUUID();
               }
            }

            for (VicePersonDirectory.PersonRecord r : this.persons.values()) {
               if (r != null && r.uuid != null) {
                  if (r.offlineIdentityName != null && r.offlineIdentityName.equalsIgnoreCase(q)) {
                     return parseUuidOrRef(r.uuid);
                  }

                  if (r.displayName != null && r.displayName.equalsIgnoreCase(q)) {
                     return parseUuidOrRef(r.uuid);
                  }
               }
            }

            if (q.matches("[A-Za-z0-9_]{3,48}")) {
               UUID generated = generateOfflinePlayerUuid(q);
               VicePersonDirectory.PersonRecord existing = this.persons.get(generated.toString());
               if (existing != null) {
                  return generated;
               }
            }

            return null;
         }
      } else {
         return null;
      }
   }

   public synchronized VicePersonDirectory.PersonRecord registerSystemPerson(String name, String displayName) {
      UUID uuid = UUID.nameUUIDFromBytes(("VICE System:" + name).getBytes(StandardCharsets.UTF_8));
      VicePersonDirectory.PersonRecord r = this.persons.get(uuid.toString());
      String now = Instant.now().toString();
      if (r == null) {
         r = new VicePersonDirectory.PersonRecord();
         r.uuid = uuid.toString();
         r.type = VicePersonDirectory.PersonType.SYSTEM_PERSON;
         r.generated = true;
         r.offlineIdentityName = name;
         r.createdAt = now;
         this.persons.put(r.uuid, r);
      }

      r.displayName = cleanName(displayName, name);
      r.lastUpdatedAt = now;
      this.save();
      return r;
   }

   public synchronized VicePersonDirectory.PersonRecord getPerson(UUID uuid) {
      return uuid == null ? null : this.persons.get(uuid.toString());
   }

   public synchronized String displayName(UUID uuid) {
      if (uuid == null) {
         return "Unknown Player";
      }

      VicePersonDirectory.PersonRecord r = this.getPerson(uuid);
      return r != null && r.displayName != null && !r.displayName.isBlank() ? r.displayName : "Unknown Player (" + fallbackShort(uuid) + ")";
   }

   public synchronized String displayName(String uuidOrRef) {
      UUID u = parseUuidOrRef(uuidOrRef);
      return u == null ? "Unknown Player" : this.displayName(u);
   }

   public synchronized String displayNameWithType(UUID uuid) {
      VicePersonDirectory.PersonRecord r = this.getPerson(uuid);
      String base = this.displayName(uuid);
      return r != null && r.type != null ? base + " [" + r.type + "]" : base + " [UNKNOWN]";
   }

   public synchronized boolean isSimPlayer(UUID uuid) {
      VicePersonDirectory.PersonRecord r = this.getPerson(uuid);
      return r != null && r.type == VicePersonDirectory.PersonType.SIM_PLAYER;
   }

   public synchronized boolean isGenerated(UUID uuid) {
      VicePersonDirectory.PersonRecord r = this.getPerson(uuid);
      return r != null && r.generated;
   }

   public synchronized boolean updateDisplayName(UUID uuid, String displayName) {
      VicePersonDirectory.PersonRecord r = this.getPerson(uuid);
      if (r == null) {
         return false;
      }

      r.displayName = cleanName(displayName, r.displayName);
      r.lastUpdatedAt = Instant.now().toString();
      this.save();
      return true;
   }

   public static UUID generateOfflinePlayerUuid(String offlineIdentityName) {
      return UUID.nameUUIDFromBytes(("OfflinePlayer:" + validateOfflineIdentityName(offlineIdentityName)).getBytes(StandardCharsets.UTF_8));
   }

   public synchronized List<String> listPersons(boolean simOnly) {
      List<String> out = new ArrayList<>();

      for (VicePersonDirectory.PersonRecord r : this.persons.values()) {
         if (!simOnly || r.type == VicePersonDirectory.PersonType.SIM_PLAYER) {
            out.add(
               "§f"
                  + (r.displayName == null ? "Unknown Player" : r.displayName)
                  + " §7"
                  + r.type
                  + " §8("
                  + shortUuid(r.uuid)
                  + ")"
                  + (r.offlineIdentityName != null && !r.offlineIdentityName.isBlank() ? " §7identity §f" + r.offlineIdentityName : "")
            );
         }
      }

      if (out.isEmpty() && simOnly) {
         out.add("§7No simulated players registered. VICE Core is ready for Vice Simulator, but no companion mod has registered NPC economic actors yet.");
      }

      if (out.isEmpty()) {
         out.add("§7No persons registered yet.");
      }

      return out;
   }

   public static UUID parseUuidOrRef(String s) {
      if (s != null && !s.isBlank()) {
         String v = s.trim();
         if (v.toLowerCase(Locale.ROOT).startsWith("player:")) {
            v = v.substring(v.indexOf(58) + 1);
         }

         try {
            return UUID.fromString(v);
         } catch (Exception e) {
            return null;
         }
      } else {
         return null;
      }
   }

   public static String shortUuid(String uuid) {
      return uuid != null && uuid.length() >= 8 ? uuid.substring(0, 8) : "unknown";
   }

   private static String fallbackShort(UUID uuid) {
      return uuid.toString().substring(0, 8);
   }

   private static String cleanName(String s, String fallback) {
      String v = s == null ? "" : s.replaceAll("[\\p{Cntrl}§]", "").trim();
      if (v.isBlank()) {
         v = fallback != null && !fallback.isBlank() ? fallback : "Unknown";
      }

      return v.length() > 64 ? v.substring(0, 64) : v;
   }

   private static String validateOfflineIdentityName(String s) {
      String v = s == null ? "" : s.trim();
      if (!v.matches("[A-Za-z0-9_]{3,48}")) {
         throw new IllegalArgumentException("offlineIdentityName must be 3-48 chars, letters/numbers/underscore only");
      } else {
         return v;
      }
   }

   public static class PersonRecord {
      public String uuid;
      public String offlineIdentityName;
      public String displayName;
      public VicePersonDirectory.PersonType type;
      public boolean generated;
      public String sourceMod;
      public String supervisedBy;
      public String createdAt;
      public String lastUpdatedAt;
      public Map<String, String> metadata = new LinkedHashMap<>();
   }

   public enum PersonType {
      REAL_PLAYER,
      SIM_PLAYER,
      SYSTEM_PERSON;
   }
}
