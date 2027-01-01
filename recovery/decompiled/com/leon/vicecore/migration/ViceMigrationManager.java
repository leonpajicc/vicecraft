package com.leon.vicecore.migration;

import com.leon.vicecore.ViceCoreState;
import com.leon.vicecore.territory.TerritorySpatialIndex;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ViceMigrationManager {
   public static final ViceMigrationManager INSTANCE = new ViceMigrationManager();
   private final List<CoreMigration> migrations = List.of(
      new ViceMigrationManager.Migration1SplitCoreState(),
      new ViceMigrationManager.Migration2AddTerritoryPurposes(),
      new ViceMigrationManager.Migration3NormalizeTerritoryGeometry(),
      new ViceMigrationManager.Migration4BuildSpatialIndex(),
      new ViceMigrationManager.Migration5AddLocationApiData(),
      new ViceMigrationManager.Migration6AddJusticePropertyProtection()
   );

   public int runPending(ViceCoreState state, String actor) {
      int ran = 0;

      for (CoreMigration migration : this.migrations) {
         if (!state.migrations.completedMigrations.containsKey(migration.id()) && migration.canRun(state)) {
            try {
               migration.run(state, actor);
               state.migrations.completedMigrations.put(migration.id(), ViceCoreState.now());
               state.migrations.lastMigrationVersion = Math.max(state.migrations.lastMigrationVersion, migration.version());
               state.log(
                  actor,
                  "vice-core",
                  "migration." + migration.id(),
                  "migration",
                  migration.id(),
                  null,
                  "completed",
                  Map.of("description", migration.description())
               );
               ran++;
            } catch (Exception e) {
               state.migrations.failedMigrations.put(migration.id(), e.getMessage());
               state.log(
                  actor,
                  "vice-core",
                  "migration." + migration.id(),
                  "migration",
                  migration.id(),
                  null,
                  "failed",
                  Map.of("error", e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage())
               );
            }
         }
      }

      state.markMigrationsDirty();
      return ran;
   }

   public List<String> pending(ViceCoreState state) {
      List<String> out = new ArrayList<>();

      for (CoreMigration migration : this.migrations) {
         if (!state.migrations.completedMigrations.containsKey(migration.id())) {
            out.add(migration.id() + " - " + migration.description());
         }
      }

      return out;
   }

   private static class Migration1SplitCoreState implements CoreMigration {
      @Override
      public int version() {
         return 1;
      }

      @Override
      public String id() {
         return "Migration_1_SplitCoreState";
      }

      @Override
      public String description() {
         return "Write legacy single-file state into split storage.";
      }

      @Override
      public boolean canRun(ViceCoreState state) {
         return true;
      }

      @Override
      public void run(ViceCoreState state, String actor) {
         state.markAllDirty();
      }
   }

   private static class Migration2AddTerritoryPurposes implements CoreMigration {
      @Override
      public int version() {
         return 2;
      }

      @Override
      public String id() {
         return "Migration_2_AddTerritoryPurposes";
      }

      @Override
      public String description() {
         return "Infer semantic territory purposes from owner institution types.";
      }

      @Override
      public boolean canRun(ViceCoreState state) {
         return true;
      }

      @Override
      public void run(ViceCoreState state, String actor) {
         for (ViceCoreState.Territory t : state.territories.values()) {
            if (t.purpose == null || t.purpose == ViceCoreState.TerritoryPurpose.OTHER) {
               ViceCoreState.Institution owner = state.institutions.get(t.ownerInstitutionId);
               if (owner != null && owner.type != null) {
                  t.purpose = switch (owner.type) {
                     case STATE -> ViceCoreState.TerritoryPurpose.STATE_BORDER;
                     case SUBDIVISION -> ViceCoreState.TerritoryPurpose.SUBDIVISION_BORDER;
                     case MUNICIPALITY -> ViceCoreState.TerritoryPurpose.MUNICIPALITY_BORDER;
                     default -> ViceCoreState.TerritoryPurpose.OTHER;
                  };
               } else {
                  t.purpose = ViceCoreState.TerritoryPurpose.OTHER;
               }
            }
         }

         state.markTerritoriesDirty();
      }
   }

   private static class Migration3NormalizeTerritoryGeometry implements CoreMigration {
      @Override
      public int version() {
         return 3;
      }

      @Override
      public String id() {
         return "Migration_3_NormalizeTerritoryGeometry";
      }

      @Override
      public String description() {
         return "Ensure territory geometry collections and owner references are initialized.";
      }

      @Override
      public boolean canRun(ViceCoreState state) {
         return true;
      }

      @Override
      public void run(ViceCoreState state, String actor) {
         for (ViceCoreState.Territory t : state.territories.values()) {
            if (t.points == null) {
               t.points = new ArrayList<>();
            }

            if (t.addedAreas == null) {
               t.addedAreas = new ArrayList<>();
            }

            if (t.removedAreas == null) {
               t.removedAreas = new ArrayList<>();
            }

            if (t.history == null) {
               t.history = new ArrayList<>();
            }

            if (t.legalOwnerInstitutionId == null) {
               t.legalOwnerInstitutionId = t.ownerInstitutionId;
            }

            if (t.controllerInstitutionId == null) {
               t.controllerInstitutionId = t.ownerInstitutionId;
            }
         }

         state.markTerritoriesDirty();
      }
   }

   private static class Migration4BuildSpatialIndex implements CoreMigration {
      @Override
      public int version() {
         return 4;
      }

      @Override
      public String id() {
         return "Migration_4_BuildSpatialIndex";
      }

      @Override
      public String description() {
         return "Rebuild the chunk spatial index for active territories.";
      }

      @Override
      public boolean canRun(ViceCoreState state) {
         return true;
      }

      @Override
      public void run(ViceCoreState state, String actor) {
         TerritorySpatialIndex.INSTANCE.rebuild(state.territories.values());
      }
   }

   private static class Migration5AddLocationApiData implements CoreMigration {
      @Override
      public int version() {
         return 5;
      }

      @Override
      public String id() {
         return "Migration_5_AddLocationApiData";
      }

      @Override
      public String description() {
         return "Normalize administrative location metadata for the VICE Location API.";
      }

      @Override
      public boolean canRun(ViceCoreState state) {
         return true;
      }

      @Override
      public void run(ViceCoreState state, String actor) {
         state.markTerritoriesDirty();
      }
   }

   private static class Migration6AddJusticePropertyProtection implements CoreMigration {
      @Override
      public int version() {
         return 6;
      }

      @Override
      public String id() {
         return "Migration_6_AddJusticePropertyProtection";
      }

      @Override
      public String description() {
         return "Register v0.5.0 justice, property, protection capabilities and normalize territory rights.";
      }

      @Override
      public boolean canRun(ViceCoreState state) {
         return true;
      }

      @Override
      public void run(ViceCoreState state, String actor) {
         for (String capability : List.of(
            "court_authority",
            "prosecutor_authority",
            "prison_authority",
            "detention_authority",
            "land_registry",
            "property_owner",
            "property_manager",
            "protection_authority",
            "law_enforcement",
            "fine_issuer",
            "warrant_requester",
            "warrant_issuer",
            "case_authority",
            "sentence_executor"
         )) {
            state.integrationRegistry.registerCapability(capability, "vice-core", "VICE v0.5.0 capability");
         }

         for (ViceCoreState.Territory t : state.territories.values()) {
            if (t.rights == null) {
               t.rights = new LinkedHashMap<>();
            }

            if (t.metadata == null) {
               t.metadata = new LinkedHashMap<>();
            }

            if (t.history == null) {
               t.history = new ArrayList<>();
            }

            if (t.legalOwnerInstitutionId == null) {
               t.legalOwnerInstitutionId = t.ownerInstitutionId;
            }

            if (t.controllerInstitutionId == null) {
               t.controllerInstitutionId = t.ownerInstitutionId;
            }
         }

         state.schemaVersion = Math.max(state.schemaVersion, 6);
         state.markTerritoriesDirty();
         state.markIntegrationsDirty();
      }
   }
}
