package com.leon.vicesimulator;

import com.leon.vicecore.api.VicePersonDirectory;
import com.leon.vicecore.storage.ViceAtomicStorage;
import com.leon.vicecore.storage.ViceWorldStorage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;

/**
 * World-scoped Vice Simulator population and low-cost offline decision loop.
 *
 * This first runtime milestone keeps identity, needs, schedules and decisions
 * persistent. It does not pretend virtual agents are already physical player
 * entities; materializing nearby agents is a separate world-presence layer.
 */
public final class ViceSimulatorState {
   public static final ViceSimulatorState INSTANCE = new ViceSimulatorState();
   public static final int MAX_POPULATION = 256;
   public static final int DEFAULT_POPULATION = 12;
   private static final String MODULE_ID = "vice-simulator";
   private static final long DECISION_INTERVAL_TICKS = 1000L;
   private static final long SAVE_INTERVAL_SERVER_TICKS = 1200L;

   private static final String[] FIRST_NAMES = {
      "Alex", "Avery", "Bailey", "Cameron", "Casey", "Charlie", "Dylan", "Elliot",
      "Harper", "Jordan", "Kai", "Logan", "Maya", "Morgan", "Noah", "Riley",
      "Rowan", "Sofia", "Taylor", "Zoe", "Amira", "Ethan", "Isla", "Mateo"
   };
   private static final String[] LAST_NAMES = {
      "Bennett", "Brooks", "Carter", "Collins", "Cooper", "Diaz", "Evans", "Foster",
      "Garcia", "Hayes", "Hughes", "Kelly", "Miller", "Morgan", "Parker", "Reed",
      "Rivera", "Scott", "Turner", "Ward", "Wright", "Young"
   };
   private static final String[] OCCUPATIONS = {
      "Retail worker", "Courier", "Builder", "Student", "Office worker",
      "Mechanic", "Food service worker", "Healthcare worker", "Tradesperson", "Unemployed"
   };

   public int schemaVersion = 1;
   public boolean enabled = true;
   public int populationTarget = DEFAULT_POPULATION;
   public long worldSeed;
   public String savedAt = "";
   public final Map<String, ViceSimulatorAgent> agents = new LinkedHashMap<>();

   private transient MinecraftServer server;
   private transient long lastSaveServerTick;
   private transient long lastProcessedHour = Long.MIN_VALUE;

   private ViceSimulatorState() {
   }

   public synchronized void attachServer(MinecraftServer minecraftServer) {
      this.server = minecraftServer;
      this.lastSaveServerTick = minecraftServer.getTickCount();
      this.lastProcessedHour = Long.MIN_VALUE;
      this.load(minecraftServer);
      this.worldSeed = minecraftServer.overworld().getSeed();
      this.reconcilePersonDirectory();

      if (this.agents.isEmpty()) {
         int initialPopulation = Math.max(DEFAULT_POPULATION, Math.min(MAX_POPULATION, this.populationTarget));
         this.populate(initialPopulation, null);
         System.out.println("[Vice Simulator] Created the default population of " + this.agents.size() + " virtual players.");
      } else {
         System.out.println("[Vice Simulator] Restored " + this.agents.size() + " persistent virtual players.");
      }

      this.populationTarget = Math.max(this.populationTarget, this.agents.size());
      this.save();
   }

   public synchronized void tick(MinecraftServer minecraftServer) {
      if (this.server == null || minecraftServer != this.server) {
         return;
      }

      if (this.enabled && !this.agents.isEmpty()) {
         long dayTime = minecraftServer.overworld().getDayTime();
         long hourBucket = Math.floorDiv(dayTime, DECISION_INTERVAL_TICKS);
         if (hourBucket != this.lastProcessedHour) {
            this.lastProcessedHour = hourBucket;
            int hour = (int)Math.floorMod(hourBucket, 24L);
            for (ViceSimulatorAgent agent : this.agents.values()) {
               if (agent != null && dayTime > agent.lastDecisionDayTime) {
                  this.advanceAgent(agent, hour, dayTime);
               }
            }
         }
      }

      if (minecraftServer.getTickCount() - this.lastSaveServerTick >= SAVE_INTERVAL_SERVER_TICKS) {
         this.save();
         this.lastSaveServerTick = minecraftServer.getTickCount();
      }
   }

   public synchronized int populate(int requestedCount, UUID supervisedBy) {
      if (this.server == null) {
         return 0;
      }

      int count = Math.max(0, Math.min(MAX_POPULATION - this.agents.size(), requestedCount));
      if (count == 0) {
         return 0;
      }

      Random random = new Random(this.worldSeed ^ this.server.overworld().getDayTime() ^ this.agents.size());
      VicePersonDirectory directory = VicePersonDirectory.INSTANCE;
      int created = 0;

      for (int i = 0; i < count; i++) {
         String[] name = this.nextUniqueName(random, directory);
         String identity = name[0];
         String displayName = name[1];
         String occupation = OCCUPATIONS[random.nextInt(OCCUPATIONS.length)];
         VicePersonDirectory.PersonRecord person = directory.registerGeneratedOfflinePerson(
            identity, displayName, supervisedBy, MODULE_ID
         );
         if (person == null || person.uuid == null || person.type != VicePersonDirectory.PersonType.SIM_PLAYER) {
            continue;
         }
         if (person.metadata == null) {
            person.metadata = new LinkedHashMap<>();
         }
         person.metadata.put("occupation", occupation);
         person.metadata.put("viceSimulator", "1");

         UUID uuid = UUID.fromString(person.uuid);
         ViceSimulatorAgent agent = ViceSimulatorAgent.create(
            uuid.toString(),
            identity,
            displayName,
            occupation,
            Instant.now().toString(),
            random.nextDouble(),
            random.nextDouble(),
            random.nextDouble()
         );
         agent.homeDimension = this.server.overworld().dimension().location().toString();
         agent.lastAction = "Settled into the community as a " + occupation.toLowerCase(Locale.ROOT);
         this.agents.put(agent.uuid, agent);
         created++;
      }

      directory.save();
      this.populationTarget = Math.max(this.populationTarget, this.agents.size());
      this.save();
      return created;
   }

   public synchronized void setEnabled(boolean value) {
      this.enabled = value;
      this.save();
   }

   public synchronized int population() {
      return this.agents.size();
   }

   public synchronized List<ViceSimulatorAgent> agents() {
      return this.agents.values().stream()
         .filter(agent -> agent != null)
         .sorted(Comparator.comparing(agent -> agent.displayName == null ? "" : agent.displayName))
         .toList();
   }

   public synchronized String activitySummary() {
      Map<String, Integer> counts = new LinkedHashMap<>();
      for (ViceSimulatorAgent agent : this.agents.values()) {
         if (agent != null) {
            counts.merge(agent.currentActivity == null ? "UNKNOWN" : agent.currentActivity, 1, Integer::sum);
         }
      }
      if (counts.isEmpty()) {
         return "No activity recorded yet";
      }
      return counts.entrySet().stream()
         .map(entry -> entry.getKey().toLowerCase(Locale.ROOT).replace('_', ' ') + ": " + entry.getValue())
         .reduce((left, right) -> left + ", " + right)
         .orElse("No activity recorded yet");
   }

   public synchronized ViceSimulatorAgent getAgent(UUID uuid) {
      return uuid == null ? null : this.agents.get(uuid.toString());
   }

   public synchronized boolean isSimulatedPlayer(UUID uuid) {
      return uuid != null && this.agents.containsKey(uuid.toString())
         && VicePersonDirectory.INSTANCE.isSimPlayer(uuid);
   }

   public synchronized void save() {
      if (this.server == null) {
         return;
      }
      this.savedAt = Instant.now().toString();
      ViceAtomicStorage.writeJson(this.file(this.server), this, "Vice Simulator");
      this.lastSaveServerTick = this.server.getTickCount();
   }

   private Path file(MinecraftServer minecraftServer) {
      return ViceWorldStorage.file(minecraftServer, MODULE_ID, "state.json");
   }

   private void load(MinecraftServer minecraftServer) {
      Path path = this.file(minecraftServer);
      if (!Files.exists(path)) {
         return;
      }

      ViceSimulatorState loaded = ViceAtomicStorage.readJson(path, ViceSimulatorState.class, null, "Vice Simulator");
      if (loaded == null) {
         return;
      }

      this.schemaVersion = Math.max(1, loaded.schemaVersion);
      this.enabled = loaded.enabled;
      this.populationTarget = Math.max(0, Math.min(MAX_POPULATION, loaded.populationTarget));
      this.worldSeed = loaded.worldSeed;
      this.savedAt = loaded.savedAt == null ? "" : loaded.savedAt;
      this.agents.clear();
      if (loaded.agents != null) {
         this.agents.putAll(loaded.agents);
      }
   }

   private void reconcilePersonDirectory() {
      VicePersonDirectory directory = VicePersonDirectory.INSTANCE;

      for (VicePersonDirectory.PersonRecord person : new ArrayList<>(directory.persons.values())) {
         if (person == null || person.type != VicePersonDirectory.PersonType.SIM_PLAYER || person.uuid == null) {
            continue;
         }
         try {
            UUID uuid = UUID.fromString(person.uuid);
            this.agents.computeIfAbsent(person.uuid, ignored -> {
               ViceSimulatorAgent agent = ViceSimulatorAgent.create(
                  person.uuid,
                  person.offlineIdentityName == null ? "OfflinePerson" : person.offlineIdentityName,
                  person.displayName == null ? "Offline Person" : person.displayName,
                  person.metadata == null ? "Unassigned" : person.metadata.getOrDefault("occupation", "Unassigned"),
                  person.createdAt == null ? Instant.now().toString() : person.createdAt,
                  0.5, 0.5, 0.5
               );
               agent.homeDimension = this.server.overworld().dimension().location().toString();
               return agent;
            });
            if (person.metadata != null) {
               person.metadata.putIfAbsent("viceSimulator", "registered");
            }
         } catch (IllegalArgumentException ignored) {
            System.err.println("[Vice Simulator] Ignoring invalid simulated-player UUID: " + person.uuid);
         }
      }

      for (ViceSimulatorAgent agent : this.agents.values()) {
         if (agent == null || agent.uuid == null || agent.identityName == null) {
            continue;
         }
         try {
            UUID uuid = UUID.fromString(agent.uuid);
            VicePersonDirectory.PersonRecord existing = directory.getPerson(uuid);
            if (existing == null) {
               directory.registerGeneratedOfflinePerson(agent.identityName, agent.displayName, null, MODULE_ID);
            }
         } catch (IllegalArgumentException ignored) {
            System.err.println("[Vice Simulator] Ignoring invalid agent record: " + agent.uuid);
         }
      }
   }

   private String[] nextUniqueName(Random random, VicePersonDirectory directory) {
      for (int attempt = 0; attempt < 1000; attempt++) {
         String first = FIRST_NAMES[random.nextInt(FIRST_NAMES.length)];
         String last = LAST_NAMES[random.nextInt(LAST_NAMES.length)];
         String display = first + " " + last;
         String identity = first + last;
         UUID uuid = VicePersonDirectory.generateOfflinePlayerUuid(identity);
         if (!this.agents.containsKey(uuid.toString()) && !directory.persons.containsKey(uuid.toString())) {
            return new String[] { identity, display };
         }

         String suffix = Integer.toString(2 + attempt);
         identity = first + last + suffix;
         uuid = VicePersonDirectory.generateOfflinePlayerUuid(identity);
         if (!this.agents.containsKey(uuid.toString()) && !directory.persons.containsKey(uuid.toString())) {
            return new String[] { identity, display + " " + suffix };
         }
      }
      throw new IllegalStateException("Could not allocate a unique offline player identity.");
   }

   private void advanceAgent(ViceSimulatorAgent agent, int hour, long dayTime) {
      String activity;
      String action;

      if (hour >= 23 || hour < 6) {
         activity = "SLEEPING";
         action = "Sleeping at home";
         agent.energy = clamp(agent.energy + 12, 0, 100);
         agent.hunger = clamp(agent.hunger + 2, 0, 100);
         agent.socialNeed = clamp(agent.socialNeed + 2, 0, 100);
         agent.mood = clamp(agent.mood + 2, 0, 100);
      } else if (hour >= 8 && hour < 16 && !"Unemployed".equals(agent.occupation)) {
         activity = "WORKING";
         action = "Working as a " + agent.occupation.toLowerCase(Locale.ROOT);
         agent.energy = clamp(agent.energy - 8, 0, 100);
         agent.hunger = clamp(agent.hunger + 7, 0, 100);
         agent.socialNeed = clamp(agent.socialNeed + 5, 0, 100);
      } else if (hour >= 7 && hour < 8) {
         activity = "COMMUTING";
         action = "Travelling to the day's plans";
         agent.energy = clamp(agent.energy - 4, 0, 100);
         agent.hunger = clamp(agent.hunger + 3, 0, 100);
      } else if (hour >= 16 && hour < 18) {
         activity = "RETURNING_HOME";
         action = "Finishing the day and heading home";
         agent.energy = clamp(agent.energy - 3, 0, 100);
         agent.socialNeed = clamp(agent.socialNeed + 2, 0, 100);
      } else if (hour >= 18 && hour < 22 && agent.socialNeed >= 35) {
         activity = "SOCIALIZING";
         action = "Spending time with the local community";
         agent.energy = clamp(agent.energy - 3, 0, 100);
         agent.socialNeed = clamp(agent.socialNeed - 18, 0, 100);
         agent.mood = clamp(agent.mood + 5, 0, 100);
      } else if ("Unemployed".equals(agent.occupation) && hour >= 8 && hour < 16) {
         activity = "SEEKING_WORK";
         action = "Looking for work and opportunities";
         agent.energy = clamp(agent.energy - 2, 0, 100);
         agent.hunger = clamp(agent.hunger + 4, 0, 100);
      } else {
         activity = "ERRANDS_AND_LEISURE";
         action = "Running errands and enjoying free time";
         agent.energy = clamp(agent.energy - 2, 0, 100);
         agent.hunger = clamp(agent.hunger + 4, 0, 100);
         agent.socialNeed = clamp(agent.socialNeed + 3, 0, 100);
      }

      if (agent.hunger >= 80) {
         agent.mood = clamp(agent.mood - 6, 0, 100);
      }
      if (agent.energy <= 15) {
         agent.mood = clamp(agent.mood - 4, 0, 100);
      }
      if (agent.socialNeed >= 85) {
         agent.mood = clamp(agent.mood - 3, 0, 100);
      }

      agent.currentActivity = activity;
      agent.lastAction = action;
      agent.lastDecisionDayTime = dayTime;
      agent.decisionCount++;
   }

   private static int clamp(int value, int min, int max) {
      return Math.max(min, Math.min(max, value));
   }
}
