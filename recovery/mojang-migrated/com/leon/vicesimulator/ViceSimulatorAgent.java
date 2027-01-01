package com.leon.vicesimulator;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Persistent, player-identity-backed virtual person used by Vice Simulator.
 *
 * This record is deliberately separate from Minecraft's Mob/Player classes:
 * the simulation can advance cheaply when an agent is not physically present.
 * A later world-presence layer can materialize selected agents without
 * changing their stable identity or persisted life state.
 */
public final class ViceSimulatorAgent {
   public String uuid;
   public String identityName;
   public String displayName;
   public String occupation;
   public String homeDimension = "minecraft:overworld";
   public String currentActivity = "SETTLING_IN";
   public String lastAction = "Joined the local community";
   public int energy = 80;
   public int hunger = 15;
   public int socialNeed = 35;
   public int mood = 60;
   public long decisionCount;
   public long lastDecisionDayTime = Long.MIN_VALUE;
   public String createdAt;
   public final Map<String, String> traits = new LinkedHashMap<>();

   public ViceSimulatorAgent() {
   }

   public static ViceSimulatorAgent create(
      String uuid,
      String identityName,
      String displayName,
      String occupation,
      String createdAt,
      double sociability,
      double ambition,
      double riskTolerance
   ) {
      ViceSimulatorAgent agent = new ViceSimulatorAgent();
      agent.uuid = uuid;
      agent.identityName = identityName;
      agent.displayName = displayName;
      agent.occupation = occupation;
      agent.createdAt = createdAt;
      agent.traits.put("sociability", Double.toString(sociability));
      agent.traits.put("ambition", Double.toString(ambition));
      agent.traits.put("risk_tolerance", Double.toString(riskTolerance));
      return agent;
   }
}
