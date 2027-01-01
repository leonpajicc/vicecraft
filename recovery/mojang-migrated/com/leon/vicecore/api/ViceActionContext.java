package com.leon.vicecore.api;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

public final class ViceActionContext {
   public UUID actorPlayerUuid;
   public String actorRef;
   public String actingAsRef;
   public ViceActionContext.Source source;
   public String supervisedBy;
   public String world;
   public String position;
   public String reason;
   public Map<String, String> metadata = new LinkedHashMap<>();

   public static ViceActionContext playerCommand(CommandSourceStack src) {
      ViceActionContext c = new ViceActionContext();
      c.source = ViceActionContext.Source.PLAYER_COMMAND;

      try {
         ServerPlayer p = src.getPlayerOrException();
         VicePersonDirectory.INSTANCE.registerRealPlayer(p);
         c.actorPlayerUuid = p.getUUID();
         c.actorRef = "player:" + p.getUUID();
         c.world = src.getLevel().dimension().identifier().toString();
         c.position = formatPos(p.blockPosition());
      } catch (Exception e) {
         c.actorRef = "system:console";
         c.source = ViceActionContext.Source.ADMIN;
      }

      return c;
   }

   public static ViceActionContext simulator(UUID actor, UUID supervisedBy, Level world, String reason) {
      ViceActionContext c = new ViceActionContext();
      c.source = ViceActionContext.Source.SIMULATOR;
      c.actorPlayerUuid = actor;
      c.actorRef = "player:" + actor;
      c.supervisedBy = supervisedBy == null ? "" : supervisedBy.toString();
      c.world = world == null ? "" : world.dimension().identifier().toString();
      c.reason = reason == null ? "" : reason;
      return c;
   }

   private static String formatPos(BlockPos p) {
      return p == null ? "" : p.getX() + "," + p.getY() + "," + p.getZ();
   }

   public enum Source {
      PLAYER_COMMAND,
      SIMULATOR,
      SCHEDULER,
      SYSTEM,
      MIGRATION,
      ADMIN;
   }
}
