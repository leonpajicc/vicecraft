package com.leon.vicecore.api;

import com.leon.vicecore.ViceCoreState;

public final class ViceNotificationService {
   private ViceNotificationService() {
   }

   public static ViceCoreState.ViceNotification notify(String type, String target, String title, String body, String sourceMod) {
      return ViceCoreState.INSTANCE.notify(type, target, title, body, sourceMod);
   }
}
