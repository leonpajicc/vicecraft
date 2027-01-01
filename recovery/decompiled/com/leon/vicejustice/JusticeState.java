package com.leon.vicejustice;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.leon.vicecore.storage.ViceWorldStorage;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.server.MinecraftServer;

public class JusticeState {
   public static final JusticeState INSTANCE = new JusticeState();
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   public int schemaVersion = 1;
   public Map<String, JusticeState.JusticeCase> cases = new LinkedHashMap<>();
   public Map<String, JusticeState.Fine> fines = new LinkedHashMap<>();
   public Map<String, JusticeState.Warrant> warrants = new LinkedHashMap<>();
   public Map<String, JusticeState.DetentionFacility> facilities = new LinkedHashMap<>();
   public Map<String, JusticeState.DetentionRecord> detentions = new LinkedHashMap<>();
   public Map<String, JusticeState.LawRule> laws = new LinkedHashMap<>();
   private transient MinecraftServer server;

   public void attachServer(MinecraftServer server) {
      this.server = server;
      this.cases.clear();
      this.fines.clear();
      this.warrants.clear();
      this.facilities.clear();
      this.detentions.clear();
      this.laws.clear();
      this.load();
   }

   public void save() {
      if (this.server != null) {
         try {
            Path root = ViceWorldStorage.module(this.server, "vice-justice");
            Files.createDirectories(root);
            write(root.resolve("cases.json"), this.cases);
            write(root.resolve("fines.json"), this.fines);
            write(root.resolve("warrants.json"), this.warrants);
            write(root.resolve("facilities.json"), this.facilities);
            write(root.resolve("detentions.json"), this.detentions);
            write(root.resolve("laws.json"), this.laws);
         } catch (Exception e) {
            System.err.println("[VICE Justice] save failed: " + e.getMessage());
         }
      }
   }

   private void load() {
      if (this.server != null) {
         try {
            Path root = ViceWorldStorage.module(this.server, "vice-justice");
            this.cases = read(
               root.resolve("cases.json"), (new TypeToken<LinkedHashMap<String, JusticeState.JusticeCase>>() {}).getType(), new LinkedHashMap<>()
            );
            this.fines = read(root.resolve("fines.json"), (new TypeToken<LinkedHashMap<String, JusticeState.Fine>>() {}).getType(), new LinkedHashMap<>());
            this.warrants = read(
               root.resolve("warrants.json"), (new TypeToken<LinkedHashMap<String, JusticeState.Warrant>>() {}).getType(), new LinkedHashMap<>()
            );
            this.facilities = read(
               root.resolve("facilities.json"), (new TypeToken<LinkedHashMap<String, JusticeState.DetentionFacility>>() {}).getType(), new LinkedHashMap<>()
            );
            this.detentions = read(
               root.resolve("detentions.json"), (new TypeToken<LinkedHashMap<String, JusticeState.DetentionRecord>>() {}).getType(), new LinkedHashMap<>()
            );
            this.laws = read(root.resolve("laws.json"), (new TypeToken<LinkedHashMap<String, JusticeState.LawRule>>() {}).getType(), new LinkedHashMap<>());
         } catch (Exception e) {
            System.err.println("[VICE Justice] load failed: " + e.getMessage());
         }
      }
   }

   private static <T> T read(Path p, Type t, T fallback) {
      try {
         return (T)(Files.exists(p) ? GSON.fromJson(Files.readString(p), t) : fallback);
      } catch (Exception e) {
         return fallback;
      }
   }

   private static void write(Path p, Object o) throws Exception {
      Files.createDirectories(p.getParent());
      Files.writeString(p, GSON.toJson(o));
   }

   public enum CaseStatus {
      OPEN,
      UNDER_INVESTIGATION,
      REFERRED_TO_PROSECUTOR,
      CHARGED,
      IN_COURT,
      JUDGMENT_ISSUED,
      SENTENCED,
      SETTLED,
      DISMISSED,
      CLOSED;
   }

   public static class DetentionFacility {
      public String id;
      public String name;
      public String jurisdictionId;
      public String operatingInstitutionId;
      public String territoryId;
      public String type = JusticeState.FacilityType.JAIL.name();
      public int spawnX;
      public int spawnY;
      public int spawnZ;
      public int releaseX;
      public int releaseY;
      public int releaseZ;
      public List<String> cellTerritoryIds = new ArrayList<>();
      public Map<String, String> occupiedCells = new LinkedHashMap<>();
      public boolean active = true;
   }

   public static class DetentionRecord {
      public String id;
      public String playerUuid;
      public String playerName;
      public String caseId;
      public String warrantId;
      public String jurisdictionId;
      public String facilityId;
      public String cellTerritoryId;
      public String reason;
      public String status = JusticeState.DetentionStatus.ACTIVE.name();
      public String detainedTimestamp;
      public String releaseTimestamp;
      public int originalX;
      public int originalY;
      public int originalZ;
      public boolean intakePending;
   }

   public enum DetentionStatus {
      ACTIVE,
      RELEASED,
      ESCAPED,
      TRANSFERRED,
      VOIDED;
   }

   public enum FacilityType {
      JAIL,
      PRISON,
      DETENTION_CENTER,
      HOLDING_CELL;
   }

   public static class Fine {
      public String id;
      public String fineNumber;
      public String caseId;
      public String jurisdictionId;
      public String issuingInstitutionId;
      public String targetPlayerUuid;
      public String reason;
      public String currency = "";
      public String status = JusticeState.FineStatus.ISSUED.name();
      public String dueTimestamp;
      public String paidTimestamp;
      public String linkedDocumentId;
      public String linkedTransactionReference;
      public long amount;
   }

   public enum FineStatus {
      ISSUED,
      APPEALED,
      DUE,
      OVERDUE,
      PAID,
      VOIDED,
      CONVERTED_TO_CASE;
   }

   public static class JusticeCase {
      public String id;
      public String caseNumber;
      public String jurisdictionId;
      public String policeAuthorityId;
      public String prosecutorAuthorityId;
      public String courtInstitutionId;
      public String suspectPlayerUuid;
      public String suspectName;
      public String title;
      public String description;
      public String status = JusticeState.CaseStatus.OPEN.name();
      public String createdTimestamp;
      public String updatedTimestamp;
      public List<String> evidence = new ArrayList<>();
      public List<String> fines = new ArrayList<>();
      public List<String> warrants = new ArrayList<>();
   }

   public static class LawRule {
      public String id;
      public String jurisdictionId;
      public String code;
      public String title;
      public String description;
      public String category = "OTHER";
      public String severity = "ADMINISTRATIVE";
      public String currency = "";
      public long defaultFineAmount;
      public int defaultJailMinutes;
      public boolean jailPossible;
      public boolean active = true;
   }

   public static class Warrant {
      public String id;
      public String warrantNumber;
      public String caseId;
      public String jurisdictionId;
      public String issuingCourtId;
      public String requestingAuthorityId;
      public String type = JusticeState.WarrantType.ARREST.name();
      public String status = JusticeState.WarrantStatus.REQUESTED.name();
      public String targetPlayerUuid;
      public String targetTerritoryId;
      public String targetAccountNumber;
      public String reason;
      public String createdTimestamp;
      public String expiresTimestamp;
      public String executedTimestamp;
   }

   public enum WarrantStatus {
      REQUESTED,
      ISSUED,
      ACTIVE,
      EXECUTED,
      EXPIRED,
      REVOKED,
      DENIED;
   }

   public enum WarrantType {
      ARREST,
      SEARCH_PROPERTY,
      SEARCH_PLAYER,
      SEIZE_ITEMS,
      EVICTION,
      FREEZE_ACCOUNT,
      BORDER_HOLD,
      SUMMONS;
   }
}
