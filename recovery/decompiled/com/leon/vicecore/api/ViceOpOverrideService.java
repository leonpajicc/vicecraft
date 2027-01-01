package com.leon.vicecore.api;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.class_2168;
import net.minecraft.class_2170;
import net.minecraft.class_3222;

public final class ViceOpOverrideService {
   private static final Set<UUID> ENABLED = new LinkedHashSet<>();

   private ViceOpOverrideService() {
   }

   public static boolean isServerAdmin(class_2168 source) {
      return class_2170.method_71774(class_2170.field_31839).method_75032(source);
   }

   public static boolean enable(class_3222 player, class_2168 source) {
      if (!isServerAdmin(source)) {
         return false;
      }

      ENABLED.add(player.method_5667());
      return true;
   }

   public static boolean disable(class_3222 player) {
      ENABLED.remove(player.method_5667());
      return true;
   }

   public static boolean isEnabled(UUID player) {
      return player != null && ENABLED.contains(player);
   }

   public static boolean hasGameplayOverride(class_2168 source) {
      try {
         class_3222 player = source.method_44023();
         return player != null && isServerAdmin(source) && isEnabled(player.method_5667());
      } catch (Exception ignored) {
         return false;
      }
   }
}
