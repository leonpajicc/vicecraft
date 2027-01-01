package com.leon.vicecore.api;

import com.leon.vicecore.ViceCoreState;

public final class ViceIntegrationApi {
   private ViceIntegrationApi() {
   }

   public static void registerProvider(String kind, String modId, String version) {
      ViceCoreState.INSTANCE.integrationRegistry.register(kind, modId, version);
   }

   public static void registerEntityType(String id, String label, String sourceMod) {
      ViceCoreState.INSTANCE.integrationRegistry.registerEntityType(id, label, sourceMod);
   }

   public static void registerCapability(String id, String sourceMod, String description) {
      ViceCoreState.INSTANCE.integrationRegistry.registerCapability(id, sourceMod, description);
   }

   public static void registerNumberProvider(String id, String sourceMod, String description, boolean globalReference) {
      ViceCoreState.INSTANCE.integrationRegistry.registerNumberProvider(id, sourceMod, description, globalReference);
   }

   public static void registerCommandSubtree(String root, String sourceMod) {
      ViceCoreState.INSTANCE.integrationRegistry.registerCommandSubtree(root, sourceMod);
   }
}
