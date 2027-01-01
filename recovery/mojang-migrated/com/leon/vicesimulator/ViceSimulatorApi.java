package com.leon.vicesimulator;

import java.util.List;
import java.util.UUID;

/**
 * Small public API for ViceCraft modules that need to recognize or inspect
 * simulated people without depending on Vice Simulator's persistence details.
 */
public final class ViceSimulatorApi {
   private ViceSimulatorApi() {
   }

   public static boolean isSimulatedPlayer(UUID uuid) {
      return ViceSimulatorState.INSTANCE.isSimulatedPlayer(uuid);
   }

   public static ViceSimulatorAgent getAgent(UUID uuid) {
      return ViceSimulatorState.INSTANCE.getAgent(uuid);
   }

   public static List<ViceSimulatorAgent> getAgents() {
      return ViceSimulatorState.INSTANCE.agents();
   }

   public static int getPopulation() {
      return ViceSimulatorState.INSTANCE.population();
   }

   public static boolean isEnabled() {
      return ViceSimulatorState.INSTANCE.enabled;
   }
}
