package com.leon.vicecore.api;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;

public final class ViceOpOverrideService {
   private static final Set<UUID> ENABLED = new LinkedHashSet<>();

   private ViceOpOverrideService() {
   }

   public static boolean isServerAdmin(CommandSourceStack source) {
      return Commands.hasPermission(Commands.LEVEL_GAMEMASTERS).test(source);
   }

   public static boolean enable(ServerPlayer player, CommandSourceStack source) {
      if (!isServerAdmin(source)) {
         return false;
      }

      ENABLED.add(player.getUUID());
      return true;
   }

   public static boolean disable(ServerPlayer player) {
      ENABLED.remove(player.getUUID());
      return true;
   }

   public static boolean isEnabled(UUID player) {
      return player != null && ENABLED.contains(player);
   }

   public static boolean hasGameplayOverride(CommandSourceStack source) {
      try {
         ServerPlayer player = source.getPlayer();
         return player != null && isServerAdmin(source) && isEnabled(player.getUUID());
      } catch (Exception ignored) {
         return false;
      }
   }
}
