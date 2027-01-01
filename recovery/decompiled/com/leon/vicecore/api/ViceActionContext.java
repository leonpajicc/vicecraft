package com.leon.vicecore.api;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.class_1937;
import net.minecraft.class_2168;
import net.minecraft.class_2338;
import net.minecraft.class_3222;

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

   public static ViceActionContext playerCommand(class_2168 src) {
      ViceActionContext c = new ViceActionContext();
      c.source = ViceActionContext.Source.PLAYER_COMMAND;

      try {
         class_3222 p = src.method_9207();
         VicePersonDirectory.INSTANCE.registerRealPlayer(p);
         c.actorPlayerUuid = p.method_5667();
         c.actorRef = "player:" + p.method_5667();
         c.world = src.method_9225().method_27983().method_29177().toString();
         c.position = formatPos(p.method_24515());
      } catch (Exception e) {
         c.actorRef = "system:console";
         c.source = ViceActionContext.Source.ADMIN;
      }

      return c;
   }

   public static ViceActionContext simulator(UUID actor, UUID supervisedBy, class_1937 world, String reason) {
      ViceActionContext c = new ViceActionContext();
      c.source = ViceActionContext.Source.SIMULATOR;
      c.actorPlayerUuid = actor;
      c.actorRef = "player:" + actor;
      c.supervisedBy = supervisedBy == null ? "" : supervisedBy.toString();
      c.world = world == null ? "" : world.method_27983().method_29177().toString();
      c.reason = reason == null ? "" : reason;
      return c;
   }

   private static String formatPos(class_2338 p) {
      return p == null ? "" : p.method_10263() + "," + p.method_10264() + "," + p.method_10260();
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
