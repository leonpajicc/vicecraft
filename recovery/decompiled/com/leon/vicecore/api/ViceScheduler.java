package com.leon.vicecore.api;

import com.leon.vicecore.ViceCoreState;

public final class ViceScheduler {
   private ViceScheduler() {
   }

   public static ViceCoreState.ViceScheduledTask schedule(String type, String target, String runAt, String payload, String sourceMod) {
      return ViceCoreState.INSTANCE.schedule(type, target, runAt, payload, sourceMod);
   }
}
