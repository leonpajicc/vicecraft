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
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Join;

public class MobileOperatorsMod implements ModInitializer {
   public static final String MOD_ID = "vice-mobile";
   public static final String MOD_VERSION = "0.7.2-beta";
   public static final String API_VERSION = "0.7.2-beta";
   public static final String REQUIRED_CORE_VERSION = "0.7.2-beta";
   public static final Identifier MOBILE_STATUS_PACKET_ID = Identifier.fromNamespaceAndPath("vice", "mobile_status");
   private int roamingCheckTicks = 0;

   public void onInitialize() {
      System.out.println("[VICE Mobile] Registered telecom provider");
      PayloadTypeRegistry.playS2C().register(MobileOperatorsMod.MobileStatusPayload.ID, MobileOperatorsMod.MobileStatusPayload.CODEC);
      ModItems.register();
      ModBlocks.register();
      ServerLifecycleEvents.SERVER_STARTED.register((ServerStarted)server -> MobileState.INSTANCE.attachServer(server));
      ServerLifecycleEvents.SERVER_STOPPING.register((ServerStopping)server -> MobileState.INSTANCE.save());
      ServerPlayConnectionEvents.JOIN.register((Join)(handler, sender, server) -> {
         MobileState.INSTANCE.deliverPending(handler.getPlayer());
         syncMobileStatus(handler.getPlayer());
      });
      ServerTickEvents.END_WORLD_TICK.register((EndWorldTick)world -> {
         if (++this.roamingCheckTicks >= 100) {
            this.roamingCheckTicks = 0;

            for (ServerPlayer player : world.players()) {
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
         if (state.is(ModBlocks.ANTENNA_CONTROLLER)) {
            boolean removed = MobileState.INSTANCE.removeAntennaAt(world, pos);
            if (removed && !world.isClientSide()) {
               player.displayClientMessage(Component.literal("§eVICE Mobile: antenna removed from network."), false);
            }
         }
      });
   }

   public static void syncMobileStatus(ServerPlayer player) {
      if (player != null) {
         try {
            MobileState st = MobileState.INSTANCE;
            ServerLevel world = player.createCommandSourceStack().getLevel();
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

   public record MobileStatusPayload(String simNumber, String operatorName, String networkType, int signal, String reason) implements CustomPacketPayload {
      public static final Type<MobileOperatorsMod.MobileStatusPayload> ID = new Type(MobileOperatorsMod.MOBILE_STATUS_PACKET_ID);
      public static final StreamCodec<FriendlyByteBuf, MobileOperatorsMod.MobileStatusPayload> CODEC = CustomPacketPayload.codec((payload, buf) -> {
         buf.writeUtf(payload.simNumber);
         buf.writeUtf(payload.operatorName);
         buf.writeUtf(payload.networkType);
         buf.writeInt(payload.signal);
         buf.writeUtf(payload.reason);
      }, buf -> new MobileOperatorsMod.MobileStatusPayload(buf.readUtf(), buf.readUtf(), buf.readUtf(), buf.readInt(), buf.readUtf()));

      public Type<? extends CustomPacketPayload> type() {
         return ID;
      }
   }
}
