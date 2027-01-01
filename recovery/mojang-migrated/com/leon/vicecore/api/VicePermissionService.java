package com.leon.vicecore.api;

import com.leon.vicecore.storage.ViceAtomicStorage;
import com.leon.vicecore.storage.ViceWorldStorage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;

public final class VicePermissionService {
   private static MinecraftServer server;
   private static int schemaVersion = 7;
   private static String savedByViceVersion = "0.7.2-beta";
   private static String savedAt = "";
   private static final Map<String, Map<String, Set<String>>> grants = new LinkedHashMap<>();

   private VicePermissionService() {
   }

   public static synchronized void attachServer(MinecraftServer s) {
      server = s;
      load(s);
   }

   private static Path file(MinecraftServer s) {
      return ViceWorldStorage.file(s, "vice-core", "permissions.json");
   }

   private static synchronized void load(MinecraftServer s) {
      Path f = file(s);
      if (Files.exists(f)) {
         VicePermissionService.Persisted d = ViceAtomicStorage.readJson(f, VicePermissionService.Persisted.class, null, "VICE Permissions");
         if (d != null) {
            schemaVersion = Math.max(7, d.schemaVersion);
            savedByViceVersion = d.savedByViceVersion == null ? "0.7.2-beta" : d.savedByViceVersion;
            savedAt = d.savedAt == null ? "" : d.savedAt;
            grants.clear();
            if (d.grants != null) {
               d.grants.forEach((entity, byPlayer) -> {
                  Map<String, Set<String>> m = new LinkedHashMap<>();
                  if (byPlayer != null) {
                     byPlayer.forEach((player, perms) -> m.put(ViceOwnerRefService.normalize(player), normalizePermissions((Set<String>)perms)));
                  }

                  grants.put(ViceOwnerRefService.normalize(entity), m);
               });
            }
         }
      }
   }

   public static synchronized void save() {
      if (server != null) {
         VicePermissionService.Persisted d = new VicePermissionService.Persisted();
         d.schemaVersion = schemaVersion;
         d.savedByViceVersion = savedByViceVersion;
         d.savedAt = Instant.now().toString();
         d.grants = grants;
         savedAt = d.savedAt;
         ViceAtomicStorage.writeJson(file(server), d, "VICE Permissions");
      }
   }

   public static boolean can(ViceActionContext ctx, String targetRef, String action) {
      if (ctx == null) {
         return false;
      }

      String target = ViceOwnerRefService.normalize(targetRef);
      if (ctx.source != ViceActionContext.Source.SYSTEM && ctx.source != ViceActionContext.Source.MIGRATION && ctx.source != ViceActionContext.Source.SCHEDULER
         )
       {
         if (ctx.actingAsRef != null && !ctx.actingAsRef.isBlank()) {
            String acting = ViceOwnerRefService.normalize(ctx.actingAsRef);
            if (acting.equals(target) || hasGrant(target, acting, action)) {
               return true;
            }
         }

         if (ctx.actorPlayerUuid == null) {
            return false;
         }

         if (ViceOwnerRefService.canAct(ctx.actorPlayerUuid, target, action)) {
            return true;
         }

         String actor = "player:" + ctx.actorPlayerUuid;
         if (hasGrant(target, actor, action)) {
            return true;
         }

         if (ctx.supervisedBy != null && !ctx.supervisedBy.isBlank()) {
            try {
               return hasGrant(target, "player:" + UUID.fromString(ctx.supervisedBy), action);
            } catch (Exception var6) {
            }
         }

         return false;
      } else {
         return true;
      }
   }

   public static boolean hasGrant(String entityRef, String playerRef, String permission) {
      String e = ViceOwnerRefService.normalize(entityRef);
      String p = ViceOwnerRefService.normalize(playerRef);
      String perm = norm(permission);
      Set<String> perms = grants.getOrDefault(e, Map.of()).getOrDefault(p, Set.of());
      return perms.contains(perm) || perms.contains("*") || perms.contains("admin") || perms.contains("manage");
   }

   public static synchronized void grant(String entityRef, String playerRef, String permission) {
      grants.computeIfAbsent(ViceOwnerRefService.normalize(entityRef), k -> new LinkedHashMap<>())
         .computeIfAbsent(ViceOwnerRefService.normalize(playerRef), k -> new LinkedHashSet<>())
         .add(norm(permission));
      save();
   }

   public static synchronized void revoke(String entityRef, String playerRef, String permission) {
      Map<String, Set<String>> m = grants.get(ViceOwnerRefService.normalize(entityRef));
      if (m != null) {
         Set<String> s = m.get(ViceOwnerRefService.normalize(playerRef));
         if (s != null) {
            s.remove(norm(permission));
         }
      }

      save();
   }

   public static List<String> list(String entityRef) {
      List<String> out = new ArrayList<>();
      String e = ViceOwnerRefService.normalize(entityRef);
      out.add("§bPermissions for §f" + ViceOwnerRefService.display(e) + " §8(" + e + ")");
      grants.getOrDefault(e, Map.of()).forEach((player, perms) -> out.add("§7- §f" + ViceOwnerRefService.display(player) + " §7" + perms));
      if (out.size() == 1) {
         out.add("§7No explicit beta 0.7 grants. Native owner/company/bank permissions may still apply.");
      }

      out.add("§8schemaVersion=" + schemaVersion + " savedAt=" + savedAt);
      return out;
   }

   public static String explain(String action) {
      return "§bPermission action §f"
         + action
         + "\n§7VICE checks native owner authority first, then persistent beta 0.7 grants on the target owner ref.\n§7Grant with §f/vice permissions grant <entity> <player> <permission>§7. Use §fmanage§7 or §f*§7 for broad admin-like authority.";
   }

   public static String failure(String targetRef, String action, String actorRef) {
      Set<String> actorPerms = grants.getOrDefault(ViceOwnerRefService.normalize(targetRef), Map.of())
         .getOrDefault(ViceOwnerRefService.normalize(actorRef), Set.of());
      return "§cPermission denied. Required §f"
         + norm(action)
         + "§c on §f"
         + ViceOwnerRefService.display(targetRef)
         + "§c. Actor has: §f"
         + (actorPerms.isEmpty() ? "none" : actorPerms.toString());
   }

   public static List<String> doctor() {
      List<String> out = new ArrayList<>();
      int entityCount = grants.size();
      int grantCount = grants.values().stream().mapToInt(m -> m.values().stream().mapToInt(Set::size).sum()).sum();
      long broken = grants.entrySet().stream().filter(e -> !ViceOwnerRefService.exists(e.getKey()) && !e.getKey().startsWith("system:")).count();
      out.add(
         (broken == 0L ? "§a" : "§e")
            + "Permissions checked: §f"
            + grantCount
            + " §7grants across §f"
            + entityCount
            + " §7entities; broken target refs: §f"
            + broken
      );
      out.add("§8Stored world-locally in vice-core/permissions.json, schemaVersion=" + schemaVersion);
      return out;
   }

   private static String norm(String p) {
      return p == null ? "" : p.trim().toLowerCase(Locale.ROOT);
   }

   private static Set<String> normalizePermissions(Set<String> in) {
      Set<String> out = new LinkedHashSet<>();
      if (in != null) {
         for (String p : in) {
            if (p != null && !p.isBlank()) {
               out.add(norm(p));
            }
         }
      }

      return out;
   }

   public static final class Persisted {
      public int schemaVersion = 7;
      public String savedByViceVersion = "0.7.2-beta";
      public String savedAt = "";
      public Map<String, Map<String, Set<String>>> grants = new LinkedHashMap<>();
   }
}
