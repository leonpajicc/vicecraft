package com.leon.vicecore.api;

import com.leon.vicecore.ViceCoreState;
import java.util.List;

public final class ViceCapabilityService {
   private ViceCapabilityService() {
   }

   public static boolean attach(String entityId, String capability, String actor, String sourceMod) {
      return ViceCoreState.INSTANCE.addCapability(entityId, capability, actor, sourceMod);
   }

   public static boolean has(String entityId, String capability) {
      return ViceCoreState.INSTANCE.hasCapability(entityId, capability);
   }

   public static List<ViceCoreState.Institution> withCapability(String capability) {
      return ViceCoreState.INSTANCE.institutionsWithCapability(capability);
   }

   public static List<String> capabilities() {
      return ViceCoreState.INSTANCE.integrationRegistry.capabilities.keySet().stream().sorted().toList();
   }
}
