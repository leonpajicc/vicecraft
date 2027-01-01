package com.leon.viceeconomy.data;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public class MobileInternetBridge {
   public static boolean hasInternet(ServerPlayer player, ServerLevel world) {
      return hasInternet(player, world, 1);
   }

   public static boolean hasInternet(ServerPlayer player, ServerLevel world, int minSignal) {
      try {
         Class<?> cls = Class.forName("com.leon.vicemobile.data.MobileState");
         Object inst = cls.getField("INSTANCE").get(null);
         Object profile = cls.getMethod("internetProfile", ServerPlayer.class, ServerLevel.class).invoke(inst, player, world);
         Object reason = profile.getClass().getMethod("reason").invoke(profile);
         Object net = profile.getClass().getMethod("network").invoke(profile);
         int signal = (Integer)net.getClass().getMethod("signal").invoke(net);
         return reason == null && signal >= Math.max(1, minSignal);
      } catch (Throwable t) {
         return false;
      }
   }

   public static boolean useInternet(ServerPlayer player, ServerLevel world, String service, int megabytes, int minSignal, String minNetwork) {
      try {
         Class<?> cls = Class.forName("com.leon.vicemobile.data.MobileState");
         Object inst = cls.getField("INSTANCE").get(null);
         Object result = cls.getMethod("useInternet", ServerPlayer.class, ServerLevel.class, String.class, int.class, int.class, String.class)
            .invoke(inst, player, world, service, megabytes, minSignal, minNetwork);
         return (Boolean)result.getClass().getMethod("success").invoke(result);
      } catch (Throwable t) {
         return false;
      }
   }
}
