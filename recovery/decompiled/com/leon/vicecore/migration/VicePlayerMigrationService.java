package com.leon.vicecore.migration;

import com.leon.vicecore.ViceCoreState;
import com.leon.vicecore.api.VicePermissionService;
import com.leon.vicecore.api.VicePersonDirectory;
import com.leon.vicecore.beta.ViceContractState;
import com.leon.vicecore.beta.ViceDebtState;
import com.leon.vicecore.beta.ViceInsuranceState;
import com.leon.vicecore.beta.ViceLoanV2State;
import com.leon.vicecore.storage.ViceWorldStorage;
import com.leon.viceeconomy.data.MoneyState;
import com.leon.vicejustice.JusticeState;
import com.leon.vicemobile.data.MobileState;
import com.leon.viceproperty.AddressState;
import com.leon.viceproperty.PropertyState;
import com.leon.vicestock.StockState;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.SortedMap;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.stream.Stream;
import net.minecraft.server.MinecraftServer;

public final class VicePlayerMigrationService {
   private VicePlayerMigrationService() {
   }

   public static VicePlayerMigrationService.MigrationReport migrate(MinecraftServer server, String oldUuidRaw, String newUuidRaw) {
      UUID oldUuid = UUID.fromString(oldUuidRaw.trim());
      UUID newUuid = UUID.fromString(newUuidRaw.trim());
      if (oldUuid.equals(newUuid)) {
         throw new IllegalArgumentException("Old and new UUID are identical.");
      }

      saveKnownStates();
      VicePlayerMigrationService.ReplacementCounter counter = new VicePlayerMigrationService.ReplacementCounter(oldUuid, newUuid);

      for (Object root : knownStateRoots()) {
         counter.patch(root);
      }

      saveKnownStates();
      VicePlayerMigrationService.DiskReport disk = replaceOnDisk(server, oldUuid, newUuid);
      return new VicePlayerMigrationService.MigrationReport(
         oldUuid, newUuid, counter.replacements, disk.filesChanged, disk.replacements, ViceWorldStorage.root(server)
      );
   }

   private static List<Object> knownStateRoots() {
      List<Object> roots = new ArrayList<>();
      roots.add(ViceCoreState.INSTANCE);
      roots.add(VicePersonDirectory.INSTANCE);
      roots.add(ViceContractState.INSTANCE);
      roots.add(ViceInsuranceState.INSTANCE);
      roots.add(ViceLoanV2State.INSTANCE);
      roots.add(ViceDebtState.INSTANCE);
      roots.add(MoneyState.INSTANCE);
      roots.add(MobileState.INSTANCE);
      roots.add(StockState.INSTANCE);
      roots.add(PropertyState.INSTANCE);
      roots.add(AddressState.INSTANCE);
      roots.add(JusticeState.INSTANCE);
      roots.add(readStaticFieldIfPresent("com.leon.viceidentity.IdentitySystemMod", "STATE"));
      roots.add(readStaticFieldIfPresent("com.leon.viceidentity.IdentitySystemMod", "ENTRY_EXIT"));
      roots.removeIf(v -> v == null);
      return roots;
   }

   private static Object readStaticFieldIfPresent(String className, String fieldName) {
      try {
         Class<?> c = Class.forName(className);
         Field f = c.getDeclaredField(fieldName);
         f.setAccessible(true);
         return f.get(null);
      } catch (Throwable ignored) {
         return null;
      }
   }

   private static void saveKnownStates() {
      try {
         ViceCoreState.INSTANCE.flushNow();
      } catch (Throwable var13) {
      }

      try {
         VicePersonDirectory.INSTANCE.save();
      } catch (Throwable var12) {
      }

      try {
         ViceContractState.INSTANCE.save();
      } catch (Throwable var11) {
      }

      try {
         ViceInsuranceState.INSTANCE.save();
      } catch (Throwable var10) {
      }

      try {
         ViceLoanV2State.INSTANCE.save();
      } catch (Throwable var9) {
      }

      try {
         ViceDebtState.INSTANCE.save();
      } catch (Throwable var8) {
      }

      try {
         VicePermissionService.save();
      } catch (Throwable var7) {
      }

      try {
         MoneyState.INSTANCE.save();
      } catch (Throwable var6) {
      }

      try {
         MobileState.INSTANCE.save();
      } catch (Throwable var5) {
      }

      try {
         StockState.INSTANCE.save();
      } catch (Throwable var4) {
      }

      try {
         PropertyState.INSTANCE.save();
      } catch (Throwable var3) {
      }

      try {
         AddressState.INSTANCE.save();
      } catch (Throwable var2) {
      }

      try {
         JusticeState.INSTANCE.save();
      } catch (Throwable var1) {
      }

      invokeStaticNoArgIfPresent("com.leon.viceidentity.IdentitySystemMod", "save");
   }

   private static void invokeStaticNoArgIfPresent(String className, String methodName) {
      try {
         Class<?> c = Class.forName(className);
         Method m = c.getDeclaredMethod(methodName);
         m.setAccessible(true);
         m.invoke(null);
      } catch (Throwable var4) {
      }
   }

   private static VicePlayerMigrationService.DiskReport replaceOnDisk(MinecraftServer server, UUID oldUuid, UUID newUuid) {
      Path root = ViceWorldStorage.root(server);
      if (!Files.isDirectory(root)) {
         return new VicePlayerMigrationService.DiskReport(0, 0);
      }

      String oldDashed = oldUuid.toString();
      String newDashed = newUuid.toString();
      String oldPlain = oldDashed.replace("-", "");
      String newPlain = newDashed.replace("-", "");
      int filesChanged = 0;
      int replacements = 0;
      String backupSuffix = ".pre-player-migration-" + Instant.now().toString().replace(':', '-') + ".bak";

      try (Stream<Path> paths = Files.walk(root)) {
         for (Path file : paths.filter(x$0 -> Files.isRegularFile(x$0)).toList()) {
            String name = file.getFileName().toString();
            if ((name.endsWith(".json") || name.endsWith(".txt") || name.endsWith(".properties"))
               && !name.endsWith(".backup.json")
               && !name.endsWith(".tmp")
               && !name.contains(".pre-player-migration-")) {
               String text = Files.readString(file, StandardCharsets.UTF_8);
               int count = countOccurrences(text, oldDashed) + countOccurrences(text, oldPlain);
               if (count > 0) {
                  Files.copy(file, file.resolveSibling(name + backupSuffix));
                  String migrated = text.replace(oldDashed, newDashed).replace(oldPlain, newPlain);
                  Files.writeString(file, migrated, StandardCharsets.UTF_8);
                  filesChanged++;
                  replacements += count;
               }
            }
         }

         try (Stream<Path> renamePaths = Files.walk(root)) {
            for (Path path : renamePaths.sorted(Comparator.reverseOrder()).toList()) {
               String name = path.getFileName() == null ? "" : path.getFileName().toString();
               if (!name.isBlank() && !name.contains(".pre-player-migration-")) {
                  String newName = name.replace(oldDashed, newDashed).replace(oldPlain, newPlain);
                  if (!newName.equals(name)) {
                     Files.move(path, path.resolveSibling(newName), StandardCopyOption.REPLACE_EXISTING);
                     filesChanged++;
                     replacements++;
                  }
               }
            }
         }
      } catch (Exception e) {
         throw new IllegalStateException("Could not migrate VICE files in " + root + ": " + e.getMessage(), e);
      }

      return new VicePlayerMigrationService.DiskReport(filesChanged, replacements);
   }

   private static int countOccurrences(String text, String needle) {
      if (needle.isEmpty()) {
         return 0;
      }

      int count = 0;
      int from = 0;

      while ((from = text.indexOf(needle, from)) >= 0) {
         count++;
         from += needle.length();
      }

      return count;
   }

   private record DiskReport(int filesChanged, int replacements) {
   }

   public record MigrationReport(UUID oldUuid, UUID newUuid, int memoryReplacements, int filesChanged, int diskReplacements, Path root) {
      public String toChatLine() {
         return "§aVICE player UUID migration complete. §7Old §f"
            + this.oldUuid
            + " §7→ new §f"
            + this.newUuid
            + "\n§7Memory replacements: §f"
            + this.memoryReplacements
            + " §7Files changed: §f"
            + this.filesChanged
            + " §7Disk replacements: §f"
            + this.diskReplacements
            + "\n§7Root: §f"
            + this.root
            + "\n§eRestart required: live final UUID fields may not fully update until the next server start.";
      }
   }

   private static final class ReplacementCounter {
      private final UUID oldUuid;
      private final UUID newUuid;
      private final String oldDashed;
      private final String newDashed;
      private final String oldPlain;
      private final String newPlain;
      private final IdentityHashMap<Object, Boolean> seen = new IdentityHashMap<>();
      private int replacements;

      private ReplacementCounter(UUID oldUuid, UUID newUuid) {
         this.oldUuid = oldUuid;
         this.newUuid = newUuid;
         this.oldDashed = oldUuid.toString();
         this.newDashed = newUuid.toString();
         this.oldPlain = this.oldDashed.replace("-", "");
         this.newPlain = this.newDashed.replace("-", "");
      }

      private Object patch(Object value) {
         if (value == null) {
            return null;
         }

         if (value instanceof String s) {
            String replaced = s.replace(this.oldDashed, this.newDashed).replace(this.oldPlain, this.newPlain);
            if (!replaced.equals(s)) {
               this.replacements = this.replacements
                  + VicePlayerMigrationService.countOccurrences(s, this.oldDashed)
                  + VicePlayerMigrationService.countOccurrences(s, this.oldPlain);
            }

            return replaced;
         } else if (value instanceof UUID u) {
            if (u.equals(this.oldUuid)) {
               this.replacements++;
               return this.newUuid;
            } else {
               return value;
            }
         } else if (value instanceof Map<?, ?> map) {
            this.patchMap(map);
            return value;
         } else if (value instanceof List<?> list) {
            this.patchList(list);
            return value;
         } else if (value instanceof Set<?> set) {
            this.patchSet(set);
            return value;
         } else {
            Class<?> type = value.getClass();
            if (type.isArray()) {
               this.patchArray(value);
               return value;
            }

            if (!type.isEnum() && !(value instanceof Number) && !(value instanceof Boolean) && !(value instanceof Character)) {
               Package p = type.getPackage();
               String packageName = p == null ? "" : p.getName();
               if (!packageName.startsWith("com.leon")) {
                  return value;
               }

               if (this.seen.put(value, Boolean.TRUE) != null) {
                  return value;
               }

               this.patchFields(value, type);
               return value;
            } else {
               return value;
            }
         }
      }

      private void patchMap(Map map) {
         if (this.seen.put(map, Boolean.TRUE) == null) {
            Map migrated = map instanceof SortedMap ? new TreeMap() : new LinkedHashMap();
            boolean changed = false;

            for (Object entryObj : map.entrySet()) {
               Entry entry = (Entry)entryObj;
               Object oldKey = entry.getKey();
               Object oldValue = entry.getValue();
               Object newKey = this.patch(oldKey);
               Object newValue = this.patch(oldValue);
               if (newKey != oldKey || newValue != oldValue || !Objects.equals(newKey, oldKey) || !Objects.equals(newValue, oldValue)) {
                  changed = true;
               }

               migrated.put(newKey, newValue);
            }

            if (changed) {
               try {
                  map.clear();
                  map.putAll(migrated);
               } catch (UnsupportedOperationException var11) {
               }
            }
         }
      }

      private void patchList(List list) {
         if (this.seen.put(list, Boolean.TRUE) == null) {
            for (int i = 0; i < list.size(); i++) {
               Object oldValue = list.get(i);
               Object newValue = this.patch(oldValue);
               if (newValue != oldValue || !Objects.equals(newValue, oldValue)) {
                  try {
                     list.set(i, newValue);
                  } catch (UnsupportedOperationException var6) {
                  }
               }
            }
         }
      }

      private void patchSet(Set set) {
         if (this.seen.put(set, Boolean.TRUE) == null) {
            Set migrated = set instanceof SortedSet ? new TreeSet() : new LinkedHashSet();
            boolean changed = false;

            for (Object oldValue : set) {
               Object newValue = this.patch(oldValue);
               if (newValue != oldValue || !Objects.equals(newValue, oldValue)) {
                  changed = true;
               }

               migrated.add(newValue);
            }

            if (changed) {
               try {
                  set.clear();
                  set.addAll(migrated);
               } catch (UnsupportedOperationException var7) {
               }
            }
         }
      }

      private void patchArray(Object array) {
         if (this.seen.put(array, Boolean.TRUE) == null) {
            int len = Array.getLength(array);

            for (int i = 0; i < len; i++) {
               Object oldValue = Array.get(array, i);
               Object newValue = this.patch(oldValue);
               if (newValue != oldValue || !Objects.equals(newValue, oldValue)) {
                  try {
                     Array.set(array, i, newValue);
                  } catch (Throwable var7) {
                  }
               }
            }
         }
      }

      private void patchFields(Object object, Class<?> type) {
         for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
               int m = f.getModifiers();
               if (!Modifier.isStatic(m) && !Modifier.isTransient(m)) {
                  try {
                     f.setAccessible(true);
                     Object oldValue = f.get(object);
                     Object newValue = this.patch(oldValue);
                     if (!Modifier.isFinal(m) && (newValue != oldValue || !Objects.equals(newValue, oldValue))) {
                        f.set(object, newValue);
                     }
                  } catch (Throwable var11) {
                  }
               }
            }
         }
      }
   }
}
