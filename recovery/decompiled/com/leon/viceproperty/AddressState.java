package com.leon.viceproperty;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.leon.vicecore.ViceCoreState;
import com.leon.vicecore.storage.ViceAtomicStorage;
import com.leon.vicecore.storage.ViceWorldStorage;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;

public class AddressState {
   public static final AddressState INSTANCE = new AddressState();
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   public Map<String, AddressState.AddressRecord> current = new LinkedHashMap<>();
   public Map<String, List<AddressState.AddressRecord>> history = new LinkedHashMap<>();
   private transient MinecraftServer server;

   public void attachServer(MinecraftServer server) {
      this.server = server;
      this.current.clear();
      this.history.clear();
      this.load();
   }

   public void save() {
      if (this.server != null) {
         try {
            Path root = ViceWorldStorage.module(this.server, "vice-property");
            Files.createDirectories(root);
            write(root.resolve("addresses-current.json"), this.current);
            write(root.resolve("addresses-history.json"), this.history);
         } catch (Exception e) {
            System.err.println("[VICE Property] address save failed: " + e.getMessage());
         }
      }
   }

   private void load() {
      if (this.server != null) {
         try {
            Path root = ViceWorldStorage.module(this.server, "vice-property");
            Type cur = (new TypeToken<LinkedHashMap<String, AddressState.AddressRecord>>() {}).getType();
            Type hist = (new TypeToken<LinkedHashMap<String, List<AddressState.AddressRecord>>>() {}).getType();
            this.current = read(root.resolve("addresses-current.json"), cur, new LinkedHashMap<>());
            this.history = read(root.resolve("addresses-history.json"), hist, new LinkedHashMap<>());
         } catch (Exception e) {
            System.err.println("[VICE Property] address load failed: " + e.getMessage());
         }
      }
   }

   private static <T> T read(Path p, Type t, T fallback) {
      return ViceAtomicStorage.readJson(p, t, fallback, "VICE Property Address");
   }

   private static void write(Path p, Object o) throws Exception {
      ViceAtomicStorage.writeJson(p, o, "VICE Property Address");
   }

   public AddressState.AddressRecord set(
      String subjectType, String subjectId, String subjectDisplayName, String propertyId, String territoryId, String formattedAddress, String actor
   ) {
      String key = key(subjectType, subjectId);
      AddressState.AddressRecord old = this.current.get(key);
      if (old != null) {
         old.active = false;
         old.validTo = ViceCoreState.now();
         this.history.computeIfAbsent(key, k -> new ArrayList<>()).add(old.copy());
      }

      AddressState.AddressRecord rec = new AddressState.AddressRecord();
      rec.id = "addr-" + UUID.randomUUID();
      rec.subjectType = subjectType == null ? "UNKNOWN" : subjectType.toUpperCase(Locale.ROOT);
      rec.subjectId = subjectId;
      rec.subjectDisplayName = subjectDisplayName;
      rec.propertyId = propertyId;
      rec.territoryId = territoryId;
      rec.formattedAddress = formattedAddress;
      rec.validFrom = ViceCoreState.now();
      rec.actor = actor;
      rec.active = true;
      this.current.put(key, rec);
      this.history.computeIfAbsent(key, k -> new ArrayList<>()).add(rec.copy());
      this.save();
      return rec;
   }

   public static String key(String type, String id) {
      return (type == null ? "UNKNOWN" : type.toUpperCase(Locale.ROOT)) + ":" + (id == null ? "" : id);
   }

   public static class AddressRecord {
      public String id;
      public String subjectType;
      public String subjectId;
      public String subjectDisplayName;
      public String propertyId;
      public String territoryId;
      public String formattedAddress;
      public String validFrom;
      public String validTo;
      public String actor;
      public boolean active;
      public Map<String, String> metadata = new LinkedHashMap<>();

      public AddressState.AddressRecord copy() {
         AddressState.AddressRecord r = new AddressState.AddressRecord();
         r.id = this.id;
         r.subjectType = this.subjectType;
         r.subjectId = this.subjectId;
         r.subjectDisplayName = this.subjectDisplayName;
         r.propertyId = this.propertyId;
         r.territoryId = this.territoryId;
         r.formattedAddress = this.formattedAddress;
         r.validFrom = this.validFrom;
         r.validTo = this.validTo;
         r.actor = this.actor;
         r.active = this.active;
         r.metadata = new LinkedHashMap<>(this.metadata == null ? Map.of() : this.metadata);
         return r;
      }
   }
}
