package com.leon.vicecore.api;

import com.leon.vicecore.ViceCoreState;
import java.util.UUID;
import net.minecraft.class_3222;

public final class ViceCorePermissions {
   private ViceCorePermissions() {
   }

   public static boolean can(class_3222 player, String permission, String institutionId) {
      return player != null && can(player.method_5667(), permission, institutionId);
   }

   public static boolean can(UUID playerUuid, String permission, String institutionId) {
      return ViceCoreState.INSTANCE.can(playerUuid, permission, institutionId);
   }

   public static boolean can(class_3222 player, String permission, ViceCoreState.ScopeType scopeType, String scopeId) {
      return player != null && ViceCoreState.INSTANCE.can(player.method_5667(), permission, scopeType, scopeId);
   }

   public static ViceCoreState.PermissionExplanation explain(class_3222 player, String permission, ViceCoreState.ScopeType scopeType, String scopeId) {
      return player == null
         ? new ViceCoreState.PermissionExplanation(false, "DENY", "missing player")
         : ViceCoreState.INSTANCE.explain(player.method_5667(), permission, scopeType, scopeId);
   }
}
