package com.leon.viceeconomy.data;

import net.minecraft.class_3218;
import net.minecraft.class_3222;

public class MobileInternetBridge {
   public static boolean hasInternet(class_3222 player, class_3218 world) {
      return hasInternet(player, world, 1);
   }

   public static boolean hasInternet(class_3222 player, class_3218 world, int minSignal) {
      try {
         Class<?> cls = Class.forName("com.leon.vicemobile.data.MobileState");
         Object inst = cls.getField("INSTANCE").get(null);
         Object profile = cls.getMethod("internetProfile", class_3222.class, class_3218.class).invoke(inst, player, world);
         Object reason = profile.getClass().getMethod("reason").invoke(profile);
         Object net = profile.getClass().getMethod("network").invoke(profile);
         int signal = (Integer)net.getClass().getMethod("signal").invoke(net);
         return reason == null && signal >= Math.max(1, minSignal);
      } catch (Throwable t) {
         return false;
      }
   }

   public static boolean useInternet(class_3222 player, class_3218 world, String service, int megabytes, int minSignal, String minNetwork) {
      try {
         Class<?> cls = Class.forName("com.leon.vicemobile.data.MobileState");
         Object inst = cls.getField("INSTANCE").get(null);
         Object result = cls.getMethod("useInternet", class_3222.class, class_3218.class, String.class, int.class, int.class, String.class)
            .invoke(inst, player, world, service, megabytes, minSignal, minNetwork);
         return (Boolean)result.getClass().getMethod("success").invoke(result);
      } catch (Throwable t) {
         return false;
      }
   }
}
