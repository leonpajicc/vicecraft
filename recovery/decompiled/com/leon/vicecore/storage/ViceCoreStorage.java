package com.leon.vicecore.storage;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.leon.vicecore.ViceCoreState;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.lang.reflect.Type;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;
import net.minecraft.server.MinecraftServer;

public class ViceCoreStorage {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final Gson LINE_GSON = new GsonBuilder().create();
   private final MinecraftServer server;
   private final Path root;
   private final Path oldSplitRoot;
   private final Path legacyFile;

   public ViceCoreStorage(MinecraftServer server) {
      this.server = server;
      this.root = ViceWorldStorage.module(server, "vice-core");
      this.oldSplitRoot = ViceWorldStorage.legacyRootFile(server, "data/vice-core");
      this.legacyFile = ViceWorldStorage.legacyRootFile(server, "vice-core_state.json");
   }

   public Path root() {
      return this.root;
   }

   public boolean legacyFound() {
      return Files.exists(this.legacyFile);
   }

   public boolean splitStorageFound() {
      return this.splitStorageFound(this.root);
   }

   private boolean splitStorageFound(Path base) {
      return Files.exists(base.resolve("institutions.json")) || Files.exists(base.resolve("migrations.json"));
   }

   private Path readRoot() {
      return this.root;
   }

   public void load(ViceCoreState state) {
      try {
         if (this.splitStorageFound()) {
            this.loadSplit(state);
         }
      } catch (Exception e) {
         System.err.println("[VICE Core] storage load failed: " + e.getMessage());
      }
   }

   private void loadSplit(ViceCoreState state) throws Exception {
      Path base = this.readRoot();
      Type institutionMap = (new TypeToken<LinkedHashMap<String, ViceCoreState.Institution>>() {}).getType();
      Type membershipMap = (new TypeToken<LinkedHashMap<String, ViceCoreState.Membership>>() {}).getType();
      Type tierMap = (new TypeToken<LinkedHashMap<String, Set<String>>>() {}).getType();
      Type jurisdictionMap = (new TypeToken<LinkedHashMap<String, ViceCoreState.Jurisdiction>>() {}).getType();
      Type delegationMap = (new TypeToken<LinkedHashMap<String, ViceCoreState.Delegation>>() {}).getType();
      Type relationshipMap = (new TypeToken<LinkedHashMap<String, ViceCoreState.ViceEntityRelationship>>() {}).getType();
      Type domainNumberMap = (new TypeToken<LinkedHashMap<String, ViceCoreState.DomainNumberRecord>>() {}).getType();
      Type notificationMap = (new TypeToken<LinkedHashMap<String, ViceCoreState.ViceNotification>>() {}).getType();
      Type scheduledTaskMap = (new TypeToken<LinkedHashMap<String, ViceCoreState.ViceScheduledTask>>() {}).getType();
      state.institutions = this.read(base.resolve("institutions.json"), institutionMap, new LinkedHashMap<>());
      state.memberships = this.read(base.resolve("memberships.json"), membershipMap, new LinkedHashMap<>());
      state.tierPermissions = this.read(base.resolve("tier_permissions.json"), tierMap, new LinkedHashMap<>());
      state.jurisdictions = this.read(base.resolve("jurisdictions.json"), jurisdictionMap, new LinkedHashMap<>());
      state.relationships = this.read(base.resolve("relationships.json"), relationshipMap, new LinkedHashMap<>());
      state.domainNumbers = this.read(base.resolve("domain_numbers.json"), domainNumberMap, new LinkedHashMap<>());
      state.notifications = this.read(base.resolve("notifications.json"), notificationMap, new LinkedHashMap<>());
      state.scheduledTasks = this.read(base.resolve("scheduled_tasks.json"), scheduledTaskMap, new LinkedHashMap<>());
      state.integrationRegistry = this.read(base.resolve("integrations.json"), ViceCoreState.IntegrationRegistry.class, new ViceCoreState.IntegrationRegistry());
      state.delegations = this.read(base.resolve("delegations.json"), delegationMap, new LinkedHashMap<>());
      state.migrations = this.read(base.resolve("migrations.json"), ViceCoreState.MigrationState.class, new ViceCoreState.MigrationState());
      state.storageFormatVersion = Math.max(2, state.migrations.storageFormatVersion);
      state.legacyStateFound = false;
      state.territories.clear();
      Path territories = base.resolve("territories");
      if (Files.isDirectory(territories)) {
         try (DirectoryStream<Path> ds = Files.newDirectoryStream(territories, "*.json")) {
            for (Path p : ds) {
               ViceCoreState.Territory t = this.read(p, ViceCoreState.Territory.class, null);
               if (t != null && t.id != null) {
                  state.territories.put(t.id, t);
               }
            }
         }
      }

      state.documents.clear();
      Path documents = base.resolve("documents");
      if (Files.isDirectory(documents)) {
         try (DirectoryStream<Path> ds = Files.newDirectoryStream(documents, "*.json")) {
            for (Path p : ds) {
               ViceCoreState.DocumentRecord d = this.read(p, ViceCoreState.DocumentRecord.class, null);
               if (d != null && d.id != null) {
                  state.documents.put(d.id, d);
               }
            }
         }
      }

      state.audit.clear();
      state.audit.addAll(this.readRecentAudit(base, 250));
   }

   public void flush(ViceCoreState state) {
      try {
         Files.createDirectories(this.root);
         if (state.institutionsDirty) {
            this.write(this.root.resolve("institutions.json"), state.institutions);
         }

         if (state.membershipsDirty) {
            this.write(this.root.resolve("memberships.json"), state.memberships);
         }

         if (state.permissionsDirty) {
            this.write(this.root.resolve("tier_permissions.json"), state.tierPermissions);
         }

         if (state.jurisdictionsDirty) {
            this.write(this.root.resolve("jurisdictions.json"), state.jurisdictions);
         }

         if (state.relationshipsDirty) {
            this.write(this.root.resolve("relationships.json"), state.relationships);
         }

         if (state.domainNumbersDirty) {
            this.write(this.root.resolve("domain_numbers.json"), state.domainNumbers);
         }

         if (state.notificationsDirty) {
            this.write(this.root.resolve("notifications.json"), state.notifications);
         }

         if (state.scheduledTasksDirty) {
            this.write(this.root.resolve("scheduled_tasks.json"), state.scheduledTasks);
         }

         if (state.integrationsDirty) {
            this.write(this.root.resolve("integrations.json"), state.integrationRegistry);
         }

         if (state.delegationsDirty) {
            this.write(this.root.resolve("delegations.json"), state.delegations);
         }

         if (state.migrationsDirty) {
            state.migrations.storageFormatVersion = state.storageFormatVersion;
            this.write(this.root.resolve("migrations.json"), state.migrations);
         }

         if (state.territoriesDirty) {
            Files.createDirectories(this.root.resolve("territories"));

            for (ViceCoreState.Territory t : state.territories.values()) {
               this.write(this.root.resolve("territories").resolve(this.safe(t.id) + ".json"), t);
            }
         }

         if (state.documentsDirty) {
            Files.createDirectories(this.root.resolve("documents"));

            for (ViceCoreState.DocumentRecord d : state.documents.values()) {
               this.write(this.root.resolve("documents").resolve(this.safe(d.id) + ".json"), d);
            }
         }

         if (state.auditDirty) {
            Files.createDirectories(this.root.resolve("audit"));
            Path segment = this.root.resolve("audit").resolve(YearMonth.now() + ".log");

            try (BufferedWriter writer = Files.newBufferedWriter(segment, StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
               for (ViceCoreState.AuditRecord record : state.pendingAuditWrites) {
                  writer.write(LINE_GSON.toJson(record));
                  writer.newLine();
               }
            }

            state.pendingAuditWrites.clear();
         }

         state.clearDirty();
      } catch (Exception e) {
         System.err.println("[VICE Core] split storage flush failed: " + e.getMessage());
      }
   }

   public List<ViceCoreState.AuditRecord> readRecentAudit(int limit) {
      return this.readRecentAudit(this.root, limit);
   }

   private List<ViceCoreState.AuditRecord> readRecentAudit(Path base, int limit) {
      List<ViceCoreState.AuditRecord> out = new ArrayList<>();

      try {
         Path audit = base.resolve("audit");
         if (!Files.isDirectory(audit)) {
            return out;
         }

         List<Path> segments = new ArrayList<>();

         try (DirectoryStream<Path> ds = Files.newDirectoryStream(audit, "*.log")) {
            for (Path p : ds) {
               segments.add(p);
            }
         }

         segments.sort(Comparator.naturalOrder());
         Collections.reverse(segments);

         for (Path segment : segments) {
            List<String> lines = Files.readAllLines(segment);

            for (int i = lines.size() - 1; i >= 0 && out.size() < limit; i--) {
               try {
                  out.add((ViceCoreState.AuditRecord)LINE_GSON.fromJson(lines.get(i), ViceCoreState.AuditRecord.class));
               } catch (Exception var12) {
               }
            }

            if (out.size() >= limit) {
               break;
            }
         }
      } catch (Exception var14) {
      }

      return out;
   }

   public List<ViceCoreState.AuditRecord> searchAudit(String value, boolean actor) {
      List<ViceCoreState.AuditRecord> out = new ArrayList<>();

      try {
         Path audit = this.root.resolve("audit");
         if (!Files.isDirectory(audit)) {
            return out;
         }

         List<Path> segments = new ArrayList<>();

         try (DirectoryStream<Path> ds = Files.newDirectoryStream(audit, "*.log")) {
            for (Path p : ds) {
               segments.add(p);
            }
         }

         segments.sort(Comparator.reverseOrder());

         for (Path segment : segments) {
            String line;
            try (BufferedReader reader = Files.newBufferedReader(segment)) {
               while ((line = reader.readLine()) != null) {
                  ViceCoreState.AuditRecord r = (ViceCoreState.AuditRecord)LINE_GSON.fromJson(line, ViceCoreState.AuditRecord.class);
                  if (r != null && (actor ? value.equals(r.actor) : value.equals(r.targetId))) {
                     out.add(r);
                  }

                  if (out.size() >= 100) {
                     return out;
                  }
               }
            }
         }
      } catch (Exception var16) {
      }

      return out;
   }

   public int auditSegmentCount() {
      try {
         Path audit = this.root.resolve("audit");
         if (!Files.isDirectory(audit)) {
            return 0;
         }

         int count = 0;

         try (DirectoryStream<Path> ds = Files.newDirectoryStream(audit, "*.log")) {
            for (Path ignored : ds) {
               count++;
            }
         }

         return count;
      } catch (Exception e) {
         return 0;
      }
   }

   private <T> T read(Path path, Type type, T fallback) throws Exception {
      if (!Files.exists(path)) {
         return fallback;
      }

      try (BufferedReader reader = Files.newBufferedReader(path)) {
         T value = (T)GSON.fromJson(reader, type);
         return value == null ? fallback : value;
      }
   }

   private <T> T read(Path path, Class<T> type, T fallback) throws Exception {
      if (!Files.exists(path)) {
         return fallback;
      }

      try (BufferedReader reader = Files.newBufferedReader(path)) {
         T value = (T)GSON.fromJson(reader, type);
         return value == null ? fallback : value;
      }
   }

   private void write(Path path, Object value) throws Exception {
      Files.createDirectories(path.getParent());
      Path tmp = path.resolveSibling(path.getFileName() + ".tmp");

      try (BufferedWriter writer = Files.newBufferedWriter(tmp)) {
         GSON.toJson(value, writer);
      }

      Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
   }

   private String safe(String id) {
      return id.replaceAll("[^a-zA-Z0-9_.-]+", "_");
   }
}
