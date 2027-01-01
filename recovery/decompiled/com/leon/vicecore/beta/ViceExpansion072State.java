package com.leon.vicecore.beta;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.leon.vicecore.ViceCoreState;
import com.leon.vicecore.storage.ViceAtomicStorage;
import com.leon.vicecore.storage.ViceWorldStorage;
import java.lang.reflect.Type;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;

public final class ViceExpansion072State {
   public static final ViceExpansion072State INSTANCE = new ViceExpansion072State();
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   public int schemaVersion = 1;
   public String savedByViceVersion = "0.7.2-beta";
   public String storageFormat = "atomic-record-maps";
   public String lastSave = "";
   public String migrationStatus = "0.7.2-initialized";
   private transient MinecraftServer server;
   public Map<String, ViceExpansion072State.Record> bankruptcyCases = new LinkedHashMap<>();
   public Map<String, ViceExpansion072State.Record> bankruptcyClaims = new LinkedHashMap<>();
   public Map<String, ViceExpansion072State.Record> capTables = new LinkedHashMap<>();
   public Map<String, ViceExpansion072State.Record> stakeOffers = new LinkedHashMap<>();
   public Map<String, ViceExpansion072State.Record> mergers = new LinkedHashMap<>();
   public Map<String, ViceExpansion072State.Record> shareholderRegistries = new LinkedHashMap<>();
   public Map<String, ViceExpansion072State.Record> stockVotes = new LinkedHashMap<>();
   public Map<String, ViceExpansion072State.Record> justiceReports = new LinkedHashMap<>();
   public Map<String, ViceExpansion072State.Record> rulings = new LinkedHashMap<>();
   public Map<String, ViceExpansion072State.Record> borderAlerts = new LinkedHashMap<>();
   public Map<String, ViceExpansion072State.Record> mortgages = new LinkedHashMap<>();
   public Map<String, ViceExpansion072State.Record> liens = new LinkedHashMap<>();
   public Map<String, ViceExpansion072State.Record> evictions = new LinkedHashMap<>();
   public Map<String, ViceExpansion072State.Record> zoning = new LinkedHashMap<>();
   public Map<String, ViceExpansion072State.Record> permits = new LinkedHashMap<>();
   public Map<String, ViceExpansion072State.Record> mobileGroups = new LinkedHashMap<>();
   public Map<String, ViceExpansion072State.Record> emergencyCalls = new LinkedHashMap<>();
   public Map<String, ViceExpansion072State.Record> mobileOutages = new LinkedHashMap<>();
   public Map<String, ViceExpansion072State.Record> creditProfiles = new LinkedHashMap<>();
   public Map<String, ViceExpansion072State.Record> payrolls = new LinkedHashMap<>();
   public Map<String, ViceExpansion072State.Record> taxCases = new LinkedHashMap<>();
   public Map<String, ViceExpansion072State.Record> shopRecords = new LinkedHashMap<>();
   public Map<String, ViceExpansion072State.Record> licenses = new LinkedHashMap<>();
   public Map<String, ViceExpansion072State.Record> setupWizards = new LinkedHashMap<>();
   public Map<String, ViceExpansion072State.OfficialDocument> officialDocuments = new LinkedHashMap<>();

   public void attachServer(MinecraftServer server) {
      this.server = server;
      this.clear();
      this.load();
   }

   public void clear() {
      this.bankruptcyCases.clear();
      this.bankruptcyClaims.clear();
      this.capTables.clear();
      this.stakeOffers.clear();
      this.mergers.clear();
      this.shareholderRegistries.clear();
      this.stockVotes.clear();
      this.justiceReports.clear();
      this.rulings.clear();
      this.borderAlerts.clear();
      this.mortgages.clear();
      this.liens.clear();
      this.evictions.clear();
      this.zoning.clear();
      this.permits.clear();
      this.mobileGroups.clear();
      this.emergencyCalls.clear();
      this.mobileOutages.clear();
      this.creditProfiles.clear();
      this.payrolls.clear();
      this.taxCases.clear();
      this.shopRecords.clear();
      this.licenses.clear();
      this.setupWizards.clear();
      this.officialDocuments.clear();
   }

   public void save() {
      if (this.server != null) {
         try {
            Path root = ViceWorldStorage.module(this.server, "vice-core").resolve("0.7.2");
            this.schemaVersion = Math.max(1, this.schemaVersion);
            this.savedByViceVersion = "0.7.2-beta";
            this.storageFormat = "atomic-record-maps";
            this.lastSave = ViceCoreState.now();
            ViceAtomicStorage.writeJson(root.resolve("manifest.json"), this.manifest(), "VICE 0.7.2");
            write(root.resolve("bankruptcy-cases.json"), this.bankruptcyCases);
            write(root.resolve("bankruptcy-claims.json"), this.bankruptcyClaims);
            write(root.resolve("cap-tables.json"), this.capTables);
            write(root.resolve("stake-offers.json"), this.stakeOffers);
            write(root.resolve("mergers.json"), this.mergers);
            write(root.resolve("shareholder-registries.json"), this.shareholderRegistries);
            write(root.resolve("stock-votes.json"), this.stockVotes);
            write(root.resolve("justice-reports.json"), this.justiceReports);
            write(root.resolve("rulings.json"), this.rulings);
            write(root.resolve("border-alerts.json"), this.borderAlerts);
            write(root.resolve("mortgages.json"), this.mortgages);
            write(root.resolve("liens.json"), this.liens);
            write(root.resolve("evictions.json"), this.evictions);
            write(root.resolve("zoning.json"), this.zoning);
            write(root.resolve("permits.json"), this.permits);
            write(root.resolve("mobile-groups.json"), this.mobileGroups);
            write(root.resolve("emergency-calls.json"), this.emergencyCalls);
            write(root.resolve("mobile-outages.json"), this.mobileOutages);
            write(root.resolve("credit-profiles.json"), this.creditProfiles);
            write(root.resolve("payrolls.json"), this.payrolls);
            write(root.resolve("tax-cases.json"), this.taxCases);
            write(root.resolve("shop-records.json"), this.shopRecords);
            write(root.resolve("licenses-permits.json"), this.licenses);
            write(root.resolve("setup-wizards.json"), this.setupWizards);
            write(root.resolve("official-documents.json"), this.officialDocuments);
         } catch (Exception e) {
            System.err.println("[VICE 0.7.2] save failed: " + e.getMessage());
         }
      }
   }

   private void load() {
      if (this.server != null) {
         try {
            Path root = ViceWorldStorage.module(this.server, "vice-core").resolve("0.7.2");
            Type type = (new TypeToken<LinkedHashMap<String, ViceExpansion072State.Record>>() {}).getType();
            ViceExpansion072State.StorageManifest manifest = ViceAtomicStorage.readJson(
               root.resolve("manifest.json"), ViceExpansion072State.StorageManifest.class, new ViceExpansion072State.StorageManifest(), "VICE 0.7.2"
            );
            this.schemaVersion = Math.max(1, manifest.schemaVersion);
            this.savedByViceVersion = manifest.modVersion != null && !manifest.modVersion.isBlank() ? manifest.modVersion : "0.7.2-beta";
            this.storageFormat = manifest.storageFormat != null && !manifest.storageFormat.isBlank() ? manifest.storageFormat : "atomic-record-maps";
            this.migrationStatus = manifest.migrationStatus != null && !manifest.migrationStatus.isBlank() ? manifest.migrationStatus : "0.7.2-initialized";
            this.bankruptcyCases = read(root.resolve("bankruptcy-cases.json"), type);
            this.bankruptcyClaims = read(root.resolve("bankruptcy-claims.json"), type);
            this.capTables = read(root.resolve("cap-tables.json"), type);
            this.stakeOffers = read(root.resolve("stake-offers.json"), type);
            this.mergers = read(root.resolve("mergers.json"), type);
            this.shareholderRegistries = read(root.resolve("shareholder-registries.json"), type);
            this.stockVotes = read(root.resolve("stock-votes.json"), type);
            this.justiceReports = read(root.resolve("justice-reports.json"), type);
            this.rulings = read(root.resolve("rulings.json"), type);
            this.borderAlerts = read(root.resolve("border-alerts.json"), type);
            this.mortgages = read(root.resolve("mortgages.json"), type);
            this.liens = read(root.resolve("liens.json"), type);
            this.evictions = read(root.resolve("evictions.json"), type);
            this.zoning = read(root.resolve("zoning.json"), type);
            this.permits = read(root.resolve("permits.json"), type);
            this.mobileGroups = read(root.resolve("mobile-groups.json"), type);
            this.emergencyCalls = read(root.resolve("emergency-calls.json"), type);
            this.mobileOutages = read(root.resolve("mobile-outages.json"), type);
            this.creditProfiles = read(root.resolve("credit-profiles.json"), type);
            this.payrolls = read(root.resolve("payrolls.json"), type);
            this.taxCases = read(root.resolve("tax-cases.json"), type);
            this.shopRecords = read(root.resolve("shop-records.json"), type);
            this.licenses = read(root.resolve("licenses-permits.json"), type);
            this.setupWizards = read(root.resolve("setup-wizards.json"), type);
            Type docType = (new TypeToken<LinkedHashMap<String, ViceExpansion072State.OfficialDocument>>() {}).getType();
            this.officialDocuments = ViceAtomicStorage.readJson(root.resolve("official-documents.json"), docType, new LinkedHashMap<>(), "VICE 0.7.2");
            this.migrateRecordMetadata();
         } catch (Exception e) {
            System.err.println("[VICE 0.7.2] load failed: " + e.getMessage());
         }
      }
   }

   private static LinkedHashMap<String, ViceExpansion072State.Record> read(Path path, Type type) {
      return ViceAtomicStorage.readJson(path, type, new LinkedHashMap<>(), "VICE 0.7.2");
   }

   private static void write(Path path, Object value) throws Exception {
      ViceAtomicStorage.writeJson(path, value, "VICE 0.7.2");
   }

   private ViceExpansion072State.StorageManifest manifest() {
      ViceExpansion072State.StorageManifest m = new ViceExpansion072State.StorageManifest();
      m.schemaVersion = this.schemaVersion;
      m.modVersion = this.savedByViceVersion;
      m.storageFormat = this.storageFormat;
      m.lastSave = this.lastSave;
      m.migrationStatus = this.migrationStatus;
      m.recordCounts.put("bankruptcyCases", this.bankruptcyCases.size());
      m.recordCounts.put("rulings", this.rulings.size());
      m.recordCounts.put("mortgages", this.mortgages.size());
      m.recordCounts.put("liens", this.liens.size());
      m.recordCounts.put("officialDocuments", this.officialDocuments.size());
      return m;
   }

   private void migrateRecordMetadata() {
      for (Map<String, ViceExpansion072State.Record> map : List.of(
         this.bankruptcyCases,
         this.bankruptcyClaims,
         this.capTables,
         this.stakeOffers,
         this.mergers,
         this.shareholderRegistries,
         this.stockVotes,
         this.justiceReports,
         this.rulings,
         this.borderAlerts,
         this.mortgages,
         this.liens,
         this.evictions,
         this.zoning,
         this.permits,
         this.mobileGroups,
         this.emergencyCalls,
         this.mobileOutages,
         this.creditProfiles,
         this.payrolls,
         this.taxCases,
         this.shopRecords,
         this.licenses,
         this.setupWizards
      )) {
         for (ViceExpansion072State.Record r : map.values()) {
            if (r != null) {
               if (r.fields == null) {
                  r.fields = new LinkedHashMap<>();
               }

               if (r.createdAt == null || r.createdAt.isBlank()) {
                  r.createdAt = ViceCoreState.now();
               }

               if (r.updatedAt == null || r.updatedAt.isBlank()) {
                  r.updatedAt = r.createdAt;
               }

               if (!r.fields.containsKey("schemaVersion")) {
                  r.fields.put("schemaVersion", Integer.toString(this.schemaVersion));
               }

               if (!r.fields.containsKey("storageFormat")) {
                  r.fields.put("storageFormat", this.storageFormat);
               }
            }
         }
      }
   }

   public ViceExpansion072State.Record create(Map<String, ViceExpansion072State.Record> map, String prefix, String type, String actor) {
      return this.createTyped(map, prefix, type, actor, new ViceExpansion072State.Record());
   }

   public <T extends ViceExpansion072State.Record> T createTyped(Map<String, ViceExpansion072State.Record> map, String prefix, String type, String actor, T r) {
      String id = nextId(prefix, map);
      r.id = id;
      r.type = type;
      r.status = "ACTIVE";
      r.createdAt = r.updatedAt = ViceCoreState.now();
      r.actor = actor == null ? "system" : actor;
      r.fields.put("schemaVersion", Integer.toString(this.schemaVersion));
      r.fields.put("storageFormat", this.storageFormat);
      map.put(id, r);
      return r;
   }

   public ViceExpansion072State.OfficialDocument createDocument(
      String type, String issuerInstitutionId, String jurisdictionId, String subjectOwnerRef, String summary, String actor, Map<String, String> refs
   ) {
      String id = nextId("doc", this.officialDocuments);
      ViceExpansion072State.OfficialDocument d = new ViceExpansion072State.OfficialDocument();
      d.documentId = id;
      d.type = type == null ? "OFFICIAL_DOCUMENT" : type.toUpperCase(Locale.ROOT);
      d.issuerInstitutionId = issuerInstitutionId == null ? "" : issuerInstitutionId;
      d.jurisdictionId = jurisdictionId == null ? "" : jurisdictionId;
      d.subjectOwnerRef = subjectOwnerRef == null ? "" : subjectOwnerRef;
      d.status = "ACTIVE";
      d.createdAt = d.updatedAt = ViceCoreState.now();
      d.signedBy = actor == null ? "system" : actor;
      d.summary = summary == null ? "" : summary;
      if (refs != null) {
         d.relatedEntityRefs.putAll(refs);
      }

      this.officialDocuments.put(id, d);
      this.save();
      return d;
   }

   public ViceExpansion072State.Record findByField(Map<String, ViceExpansion072State.Record> map, String key, String value) {
      if (key != null && value != null) {
         for (ViceExpansion072State.Record r : map.values()) {
            if (r != null && r.fields != null && value.equalsIgnoreCase(r.fields.getOrDefault(key, ""))) {
               return r;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   public boolean hasActiveRecord(Map<String, ViceExpansion072State.Record> map, String key, String value, String... types) {
      if (key != null && value != null) {
         Set<String> accepted = new LinkedHashSet<>();
         if (types != null) {
            for (String type : types) {
               if (type != null) {
                  accepted.add(type.toUpperCase(Locale.ROOT));
               }
            }
         }

         for (ViceExpansion072State.Record r : map.values()) {
            if (r != null && r.fields != null && (accepted.isEmpty() || accepted.contains((r.type == null ? "" : r.type).toUpperCase(Locale.ROOT)))) {
               String status = r.status == null ? "" : r.status.toUpperCase(Locale.ROOT);
               if (!status.equals("RELEASED")
                  && !status.equals("PAID")
                  && !status.equals("CANCELLED")
                  && !status.equals("CLOSED")
                  && !status.equals("DISMISSED")
                  && value.equalsIgnoreCase(r.fields.getOrDefault(key, ""))) {
                  return true;
               }
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public ViceExpansion072State.BorderDecision borderDecisionFor(UUID playerId, String jurisdictionIdOrCode) {
      if (playerId == null) {
         return ViceExpansion072State.BorderDecision.allow();
      }

      String playerRef = "player:" + playerId;
      String playerRaw = playerId.toString();
      String jurisdiction = jurisdictionIdOrCode == null ? "" : jurisdictionIdOrCode.trim().toLowerCase(Locale.ROOT);
      ViceExpansion072State.BorderDecision strongest = ViceExpansion072State.BorderDecision.allow();

      for (ViceExpansion072State.Record r : this.borderAlerts.values()) {
         if (isActive(r)) {
            String type = r.type == null ? "" : r.type.toUpperCase(Locale.ROOT);
            if (type.contains("WARRANT") || type.contains("BORDER_ALERT")) {
               String haystack = ((r.ownerRef == null ? "" : r.ownerRef)
                     + " "
                     + (r.targetRef == null ? "" : r.targetRef)
                     + " "
                     + (r.description == null ? "" : r.description)
                     + " "
                     + r.fields.getOrDefault("details", ""))
                  .toLowerCase(Locale.ROOT);
               if (haystack.contains(playerRef) || haystack.contains(playerRaw.toLowerCase(Locale.ROOT))) {
                  String recordJurisdiction = ((r.jurisdictionId == null ? "" : r.jurisdictionId)
                        + " "
                        + r.fields.getOrDefault("jurisdiction", "")
                        + " "
                        + r.fields.getOrDefault("jurisdictionId", ""))
                     .toLowerCase(Locale.ROOT);
                  if (jurisdiction.isBlank() || recordJurisdiction.isBlank() || recordJurisdiction.contains(jurisdiction)) {
                     ViceExpansion072State.BorderDecision candidate = type.contains("WARRANT")
                        ? ViceExpansion072State.BorderDecision.detain(
                           r.id, r.description != null && !r.description.isBlank() ? r.description : "active warrant"
                        )
                        : ViceExpansion072State.BorderDecision.alert(
                           r.id, r.description != null && !r.description.isBlank() ? r.description : "active border alert"
                        );
                     if (candidate.severity > strongest.severity) {
                        strongest = candidate;
                     }
                  }
               }
            }
         }
      }

      return strongest;
   }

   public boolean isMobileOperatorOutageActive(String operatorId) {
      if (operatorId != null && !operatorId.isBlank()) {
         String needle = operatorId.toLowerCase(Locale.ROOT);

         for (ViceExpansion072State.Record r : this.mobileOutages.values()) {
            if (isActive(r)) {
               String type = r.type == null ? "" : r.type.toUpperCase(Locale.ROOT);
               if (type.contains("OUTAGE")) {
                  String haystack = ((r.ownerRef == null ? "" : r.ownerRef)
                        + " "
                        + (r.targetRef == null ? "" : r.targetRef)
                        + " "
                        + (r.description == null ? "" : r.description)
                        + " "
                        + r.fields.getOrDefault("details", "")
                        + " "
                        + r.fields.getOrDefault("operator", ""))
                     .toLowerCase(Locale.ROOT);
                  if (haystack.contains(needle) || haystack.contains("all operators") || haystack.contains("all")) {
                     return true;
                  }
               }
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private static boolean isActive(ViceExpansion072State.Record r) {
      if (r == null) {
         return false;
      }

      String status = r.status == null ? "" : r.status.toUpperCase(Locale.ROOT);
      return !status.equals("RELEASED")
         && !status.equals("PAID")
         && !status.equals("CANCELLED")
         && !status.equals("CLOSED")
         && !status.equals("DISMISSED")
         && !status.equals("RESOLVED")
         && !status.equals("REVOKED")
         && !status.equals("INACTIVE");
   }

   public int markByField(Map<String, ViceExpansion072State.Record> map, String key, String value, String status) {
      int changed = 0;
      if (key != null && value != null && status != null) {
         for (ViceExpansion072State.Record r : map.values()) {
            if (r != null && r.fields != null && value.equalsIgnoreCase(r.fields.getOrDefault(key, ""))) {
               r.status = status;
               r.updatedAt = ViceCoreState.now();
               changed++;
            }
         }

         if (changed > 0) {
            this.save();
         }

         return changed;
      } else {
         return 0;
      }
   }

   public static String nextId(String prefix, Map<String, ?> map) {
      String id;
      do {
         id = prefix + "-" + UUID.randomUUID().toString().substring(0, 8).toLowerCase(Locale.ROOT);
      } while (map.containsKey(id));

      return id;
   }

   public static class BankruptcyCase extends ViceExpansion072State.Record {
      public String ownerRef;
      public String courtInstitutionId;
      public String trusteeOwnerRef;
      public long totalAssets;
      public long totalLiabilities;
   }

   public static class BankruptcyClaim extends ViceExpansion072State.Record {
      public String caseId;
      public String creditorOwnerRef;
      public String priority;
      public String currency;
      public long amountMinor;
      public long paidMinor;
   }

   public static class BorderAlert extends ViceExpansion072State.Record {
      public String targetOwnerRef;
      public String alertType;
   }

   public static final class BorderDecision {
      public final boolean allowed;
      public final boolean detain;
      public final boolean alertAuthorities;
      public final String recordId;
      public final String reason;
      private final int severity;

      private BorderDecision(boolean allowed, boolean detain, boolean alertAuthorities, String recordId, String reason, int severity) {
         this.allowed = allowed;
         this.detain = detain;
         this.alertAuthorities = alertAuthorities;
         this.recordId = recordId;
         this.reason = reason;
         this.severity = severity;
      }

      public static ViceExpansion072State.BorderDecision allow() {
         return new ViceExpansion072State.BorderDecision(true, false, false, "", "", 0);
      }

      public static ViceExpansion072State.BorderDecision alert(String recordId, String reason) {
         return new ViceExpansion072State.BorderDecision(true, false, true, recordId, reason, 1);
      }

      public static ViceExpansion072State.BorderDecision detain(String recordId, String reason) {
         return new ViceExpansion072State.BorderDecision(false, true, true, recordId, reason, 2);
      }
   }

   public static class BusinessLicense extends ViceExpansion072State.Record {
      public String shopId;
      public String companyId;
      public String jurisdictionId;
   }

   public static class CompanyAcquisitionRecord extends ViceExpansion072State.Record {
      public String targetCompanyId;
      public String buyerCompanyId;
      public String sellerOwnerRef;
      public double percent;
   }

   public static class CourtRuling extends ViceExpansion072State.Record {
      public String caseId;
      public String courtInstitutionId;
      public String legalBasis;
      public long fineMinor;
   }

   public static class EmergencyCall extends ViceExpansion072State.Record {
      public String callerOwnerRef;
      public String phoneNumber;
      public String location;
      public String responderInstitutionId;
   }

   public static class EvictionCase extends ViceExpansion072State.Record {
      public String leaseId;
      public String propertyId;
      public String tenantOwnerRef;
      public String landlordOwnerRef;
   }

   public static class EvidenceRecord extends ViceExpansion072State.Record {
      public String reportId;
      public String caseId;
      public String evidenceType;
      public String reference;
   }

   public static class JusticeReport extends ViceExpansion072State.Record {
      public String reporterOwnerRef;
      public String accusedOwnerRef;
      public String assignedAuthorityId;
   }

   public static class LienRecord extends ViceExpansion072State.Record {
      public String propertyId;
      public String claimantOwnerRef;
      public String currency;
      public String priority;
      public long amountMinor;
   }

   public static class MergerRecord extends ViceExpansion072State.Record {
      public String companyA;
      public String companyB;
      public String successorCompanyId;
   }

   public static class MobileOutage extends ViceExpansion072State.Record {
      public String operatorId;
      public String territoryId;
      public long startsAt;
      public long endsAt;
   }

   public static class MortgageRecord extends ViceExpansion072State.Record {
      public String propertyId;
      public String borrowerOwnerRef;
      public String bankInstitutionId;
      public String currency;
      public long principalMinor;
      public long outstandingMinor;
      public double interestRate;
   }

   public static class OfficialDocument {
      public String documentId;
      public String type;
      public String issuerInstitutionId;
      public String jurisdictionId;
      public String subjectOwnerRef;
      public String status;
      public String createdAt;
      public String updatedAt;
      public String signedBy;
      public String summary;
      public String body;
      public String auditRef;
      public String expiresAt;
      public boolean appealable;
      public Map<String, String> relatedEntityRefs = new LinkedHashMap<>();
      public List<String> attachments = new ArrayList<>();
   }

   public static class PayrollRecord extends ViceExpansion072State.Record {
      public String companyId;
      public String employeeOwnerRef;
      public String fromAccount;
      public String currency;
      public String interval;
      public long amountMinor;
   }

   public static class Record {
      public String id;
      public String type;
      public String status;
      public String ownerRef;
      public String targetRef;
      public String jurisdictionId;
      public String title;
      public String description;
      public String actor;
      public String createdAt;
      public String updatedAt;
      public Map<String, String> fields = new LinkedHashMap<>();

      public ViceExpansion072State.Record put(String key, Object value) {
         this.fields.put(key, value == null ? "" : String.valueOf(value));
         this.updatedAt = ViceCoreState.now();
         return this;
      }
   }

   public static class ShopLicense extends ViceExpansion072State.Record {
      public String shopId;
      public String companyId;
      public String jurisdictionId;
      public String licenseType;
   }

   public static class StakeOffer extends ViceExpansion072State.Record {
      public String targetCompanyId;
      public String buyerOwnerRef;
      public String sellerOwnerRef;
      public String currency;
      public double percent;
      public long priceMinor;
   }

   public static class StockVote extends ViceExpansion072State.Record {
      public String ticker;
      public String proposalTitle;
      public long yesShares;
      public long noShares;
      public long abstainShares;
   }

   public static class StorageManifest {
      public int schemaVersion = 1;
      public String modVersion = "0.7.2-beta";
      public String storageFormat = "atomic-record-maps";
      public String lastSave = "";
      public String migrationStatus = "0.7.2-initialized";
      public Map<String, Integer> recordCounts = new LinkedHashMap<>();
   }

   public static class TaxCase extends ViceExpansion072State.Record {
      public String noticeId;
      public String taxpayerOwnerRef;
      public String authorityId;
      public String appealReason;
      public long assessedMinor;
   }

   public static class ZoningPermit extends ViceExpansion072State.Record {
      public String propertyId;
      public String permitType;
      public String zoneType;
   }
}
