package com.leon.viceproperty;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.leon.vicecore.storage.ViceAtomicStorage;
import com.leon.vicecore.storage.ViceWorldStorage;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.server.MinecraftServer;

public class PropertyState {
   public static final PropertyState INSTANCE = new PropertyState();
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   public int schemaVersion = 1;
   public Map<String, PropertyState.PropertyRecord> properties = new LinkedHashMap<>();
   public Map<String, PropertyState.PropertyTransfer> transfers = new LinkedHashMap<>();
   public Map<String, PropertyState.LeaseRecord> leases = new LinkedHashMap<>();
   public Map<String, PropertyState.RentalUnitRecord> rentalUnits = new LinkedHashMap<>();
   public Map<String, PropertyState.PropertyAccessGrant> accessGrants = new LinkedHashMap<>();
   public Map<String, PropertyState.CompanyPremisesRecord> companyPremises = new LinkedHashMap<>();
   private transient MinecraftServer server;

   public void attachServer(MinecraftServer server) {
      this.server = server;
      this.properties.clear();
      this.transfers.clear();
      this.leases.clear();
      this.rentalUnits.clear();
      this.accessGrants.clear();
      this.companyPremises.clear();
      this.load();
   }

   public void save() {
      if (this.server != null) {
         try {
            Path root = ViceWorldStorage.module(this.server, "vice-property");
            Files.createDirectories(root);
            write(root.resolve("properties.json"), this.properties);
            write(root.resolve("transfers.json"), this.transfers);
            write(root.resolve("leases.json"), this.leases);
            write(root.resolve("rental-units.json"), this.rentalUnits);
            write(root.resolve("access-grants.json"), this.accessGrants);
            write(root.resolve("company-premises.json"), this.companyPremises);
         } catch (Exception e) {
            System.err.println("[VICE Property] save failed: " + e.getMessage());
         }
      }
   }

   private void load() {
      if (this.server != null) {
         try {
            Path root = ViceWorldStorage.module(this.server, "vice-property");
            Type prop = (new TypeToken<LinkedHashMap<String, PropertyState.PropertyRecord>>() {}).getType();
            Type tr = (new TypeToken<LinkedHashMap<String, PropertyState.PropertyTransfer>>() {}).getType();
            Type le = (new TypeToken<LinkedHashMap<String, PropertyState.LeaseRecord>>() {}).getType();
            Type unit = (new TypeToken<LinkedHashMap<String, PropertyState.RentalUnitRecord>>() {}).getType();
            Type access = (new TypeToken<LinkedHashMap<String, PropertyState.PropertyAccessGrant>>() {}).getType();
            Type premises = (new TypeToken<LinkedHashMap<String, PropertyState.CompanyPremisesRecord>>() {}).getType();
            this.properties = read(root.resolve("properties.json"), prop, new LinkedHashMap<>());
            this.transfers = read(root.resolve("transfers.json"), tr, new LinkedHashMap<>());
            this.leases = read(root.resolve("leases.json"), le, new LinkedHashMap<>());
            this.rentalUnits = read(root.resolve("rental-units.json"), unit, new LinkedHashMap<>());
            this.accessGrants = read(root.resolve("access-grants.json"), access, new LinkedHashMap<>());
            this.companyPremises = read(root.resolve("company-premises.json"), premises, new LinkedHashMap<>());
         } catch (Exception e) {
            System.err.println("[VICE Property] load failed: " + e.getMessage());
         }
      }
   }

   private static <T> T read(Path p, Type t, T fallback) {
      return ViceAtomicStorage.readJson(p, t, fallback, "VICE Property");
   }

   private static void write(Path p, Object o) throws Exception {
      ViceAtomicStorage.writeJson(p, o, "VICE Property");
   }

   public static class CompanyPremisesRecord {
      public String id;
      public String companyRef;
      public String propertyId;
      public String type;
      public String createdBy;
      public String createdTimestamp;
      public String status = "ACTIVE";
      public Map<String, String> metadata = new LinkedHashMap<>();
   }

   public static class LeaseRecord {
      public String id;
      public String leaseNumber;
      public String propertyId;
      public String territoryId;
      public String landlordPlayerUuid;
      public String landlordInstitutionId;
      public String tenantPlayerUuid;
      public String tenantInstitutionId;
      public String paymentAccountNumber;
      public String currency = "";
      public String status = PropertyState.LeaseStatus.DRAFT.name();
      public String startTimestamp;
      public String endTimestamp;
      public String linkedDocumentId;
      public long rentAmount;
      public List<String> rightsGranted = new ArrayList<>();
      public Map<String, String> metadata = new LinkedHashMap<>();
   }

   public enum LeaseStatus {
      DRAFT,
      OFFERED,
      ACTIVE,
      OVERDUE,
      TERMINATED,
      EXPIRED,
      EVICTION_PENDING,
      EVICTED;
   }

   public static class PropertyAccessGrant {
      public String id;
      public String propertyId;
      public String targetOwnerRef;
      public String right;
      public String grantedBy;
      public String createdTimestamp;
      public boolean active = true;
      public Map<String, String> metadata = new LinkedHashMap<>();
   }

   public enum PropertyAccessRight {
      VIEW,
      ENTER,
      BUILD,
      BREAK,
      CONTAINER,
      LEASE_MANAGE,
      ADMIN;
   }

   public static class PropertyRecord {
      public String id;
      public String propertyNumber;
      public String territoryId;
      public String jurisdictionId;
      public PropertyState.PropertyType type = PropertyState.PropertyType.OTHER;
      public PropertyState.PropertyStatus status = PropertyState.PropertyStatus.REGISTERED;
      public String legalOwnerPlayerUuid;
      public String legalOwnerInstitutionId;
      public String managerPlayerUuid;
      public String managerInstitutionId;
      public long assessedValue;
      public long salePrice;
      public long monthlyRent;
      public String currency = "";
      public boolean forSale;
      public boolean forRent;
      public List<String> leaseIds = new ArrayList<>();
      public List<String> transferIds = new ArrayList<>();
      public String createdTimestamp;
      public String updatedTimestamp;
      public Map<String, String> metadata = new LinkedHashMap<>();
   }

   public enum PropertyStatus {
      REGISTERED,
      FOR_SALE,
      SALE_PENDING,
      SOLD,
      FOR_RENT,
      RENTED,
      LEASED,
      SEIZED,
      FROZEN,
      CONDEMNED,
      ARCHIVED;
   }

   public static class PropertyTransfer {
      public String id;
      public String propertyId;
      public String territoryId;
      public String sellerPlayerUuid;
      public String sellerInstitutionId;
      public String buyerPlayerUuid;
      public String buyerInstitutionId;
      public String buyerAccountNumber;
      public String sellerAccountNumber;
      public String currency = "";
      public String status = PropertyState.TransferStatus.OFFERED.name();
      public String createdTimestamp;
      public String completedTimestamp;
      public String linkedTransactionReference;
      public String linkedDocumentId;
      public long price;
   }

   public enum PropertyType {
      LAND_PLOT,
      BUILDING,
      HOUSE,
      APARTMENT,
      CONDO_UNIT,
      RENTAL_UNIT,
      SHOP_UNIT,
      GARAGE,
      STORAGE_UNIT,
      FARM,
      INDUSTRIAL,
      GOVERNMENT,
      DETENTION_CELL,
      OTHER;
   }

   public static class RentalUnitRecord {
      public String id;
      public String propertyId;
      public String unitName;
      public String tenantOwnerRef;
      public String leaseId;
      public String rentAccountNumber;
      public String currency = "";
      public String status = "VACANT";
      public String createdTimestamp;
      public String updatedTimestamp;
      public long rentAmount;
      public Map<String, String> metadata = new LinkedHashMap<>();
   }

   public enum TransferStatus {
      OFFERED,
      BUYER_ACCEPTED,
      COMPLETED,
      CANCELLED,
      BLOCKED_BY_COURT,
      BLOCKED_BY_REGISTRY;
   }
}
