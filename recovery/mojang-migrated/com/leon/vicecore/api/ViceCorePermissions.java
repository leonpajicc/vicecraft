package com.leon.vicecore.api;

import com.leon.vicecore.ViceCoreState;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;

public final class ViceCorePermissions {
   private ViceCorePermissions() {
   }

   public static boolean can(ServerPlayer player, String permission, String institutionId) {
      return player != null && can(player.getUUID(), permission, institutionId);
   }

   public static boolean can(UUID playerUuid, String permission, String institutionId) {
      return ViceCoreState.INSTANCE.can(playerUuid, permission, institutionId);
   }

   public static boolean can(ServerPlayer player, String permission, ViceCoreState.ScopeType scopeType, String scopeId) {
      return player != null && ViceCoreState.INSTANCE.can(player.getUUID(), permission, scopeType, scopeId);
   }

   public static ViceCoreState.PermissionExplanation explain(ServerPlayer player, String permission, ViceCoreState.ScopeType scopeType, String scopeId) {
      return player == null
         ? new ViceCoreState.PermissionExplanation(false, "DENY", "missing player")
         : ViceCoreState.INSTANCE.explain(player.getUUID(), permission, scopeType, scopeId);
   }
}
