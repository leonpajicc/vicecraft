package com.leon.vicemobile;

import com.leon.vicemobile.block.ModBlocks;
import com.leon.vicemobile.command.MobileCommands;
import com.leon.vicemobile.data.MobileState;
import com.leon.vicemobile.item.ModItems;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStarted;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopping;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndWorldTick;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.After;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Join;
import net.minecraft.class_2540;
import net.minecraft.class_2561;
import net.minecraft.class_2960;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_8710;
import net.minecraft.class_9139;
import net.minecraft.class_8710.class_9154;

public class MobileOperatorsMod implements ModInitializer {
   public static final String MOD_ID = "vice-mobile";
   public static final String MOD_VERSION = "0.7.2-beta";
   public static final String API_VERSION = "0.7.2-beta";
   public static final String REQUIRED_CORE_VERSION = "0.7.2-beta";
   public static final class_2960 MOBILE_STATUS_PACKET_ID = class_2960.method_60655("vice", "mobile_status");
   private int roamingCheckTicks = 0;

   public void onInitialize() {
      System.out.println("[VICE Mobile] Registered telecom provider");
      PayloadTypeRegistry.playS2C().register(MobileOperatorsMod.MobileStatusPayload.ID, MobileOperatorsMod.MobileStatusPayload.CODEC);
      ModItems.register();
      ModBlocks.register();
      ServerLifecycleEvents.SERVER_STARTED.register((ServerStarted)server -> MobileState.INSTANCE.attachServer(server));
      ServerLifecycleEvents.SERVER_STOPPING.register((ServerStopping)server -> MobileState.INSTANCE.save());
      ServerPlayConnectionEvents.JOIN.register((Join)(handler, sender, server) -> {
         MobileState.INSTANCE.deliverPending(handler.method_32311());
         syncMobileStatus(handler.method_32311());
      });
      ServerTickEvents.END_WORLD_TICK.register((EndWorldTick)world -> {
         if (++this.roamingCheckTicks >= 100) {
            this.roamingCheckTicks = 0;

            for (class_3222 player : world.method_18456()) {
               try {
                  MobileState.INSTANCE.connection(player, world);
                  syncMobileStatus(player);
               } catch (Throwable var5) {
               }
            }
         }
      });
      CommandRegistrationCallback.EVENT.register((CommandRegistrationCallback)(dispatcher, registryAccess, environment) -> MobileCommands.register(dispatcher));
      PlayerBlockBreakEvents.AFTER.register((After)(world, player, pos, state, blockEntity) -> {
         if (state.method_27852(ModBlocks.ANTENNA_CONTROLLER)) {
            boolean removed = MobileState.INSTANCE.removeAntennaAt(world, pos);
            if (removed && !world.method_8608()) {
               player.method_7353(class_2561.method_43470("§eVICE Mobile: antenna removed from network."), false);
            }
         }
      });
   }

   public static void syncMobileStatus(class_3222 player) {
      if (player != null) {
         try {
            MobileState st = MobileState.INSTANCE;
            class_3218 world = player.method_64396().method_9225();
            MobileState.InternetProfile profile = st.internetProfile(player, world);
            String sim = profile.simNumber() == null ? "" : profile.simNumber();
            String operator = profile.connection().operator() == null
               ? ""
               : st.displayName(profile.connection().roaming() ? profile.connection().servingOperator() : profile.connection().operator());
            String network = profile.connection().networkType() == null ? "NONE" : profile.connection().networkType();
            String reason = profile.reason() == null ? "" : profile.reason();
            ServerPlayNetworking.send(player, new MobileOperatorsMod.MobileStatusPayload(sim, operator, network, profile.connection().signal(), reason));
         } catch (Throwable var8) {
         }
      }
   }

   public record MobileStatusPayload(String simNumber, String operatorName, String networkType, int signal, String reason) implements class_8710 {
      public static final class_9154<MobileOperatorsMod.MobileStatusPayload> ID = new class_9154(MobileOperatorsMod.MOBILE_STATUS_PACKET_ID);
      public static final class_9139<class_2540, MobileOperatorsMod.MobileStatusPayload> CODEC = class_8710.method_56484((payload, buf) -> {
         buf.method_10814(payload.simNumber);
         buf.method_10814(payload.operatorName);
         buf.method_10814(payload.networkType);
         buf.method_53002(payload.signal);
         buf.method_10814(payload.reason);
      }, buf -> new MobileOperatorsMod.MobileStatusPayload(buf.method_19772(), buf.method_19772(), buf.method_19772(), buf.readInt(), buf.method_19772()));

      public class_9154<? extends class_8710> method_56479() {
         return ID;
      }
   }
}
