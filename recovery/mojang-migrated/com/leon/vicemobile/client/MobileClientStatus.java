package com.leon.vicemobile.client;

import com.leon.vicemobile.MobileOperatorsMod;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class MobileClientStatus implements ClientModInitializer {
   public static String simNumber = "";
   public static String operatorName = "";
   public static String networkType = "NONE";
   public static int signal = 0;
   public static String reason = "No active SIM.";
   public static long lastUpdateMillis = 0L;

   public void onInitializeClient() {
      ClientPlayNetworking.registerGlobalReceiver(MobileOperatorsMod.MobileStatusPayload.ID, (payload, context) -> context.client().execute(() -> {
         simNumber = payload.simNumber();
         operatorName = payload.operatorName();
         networkType = payload.networkType();
         signal = Math.max(0, Math.min(100, payload.signal()));
         reason = payload.reason();
         lastUpdateMillis = System.currentTimeMillis();
      }));
   }

   public static boolean hasSim() {
      return simNumber != null && !simNumber.isBlank();
   }

   public static boolean isFresh() {
      return lastUpdateMillis > 0L && System.currentTimeMillis() - lastUpdateMillis < 15000L;
   }
}
