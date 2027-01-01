package com.leon.viceproperty;

import com.leon.vicecore.ViceCoreState;
import com.leon.vicecore.api.ViceAuditApi;
import com.leon.vicecore.api.ViceDisplayApi;
import com.leon.vicecore.api.ViceOwnerRefService;
import com.leon.vicecore.beta.ViceExpansion072State;
import com.leon.viceeconomy.data.MoneyState;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public final class PropertyPermissionService {
   private PropertyPermissionService() {
   }

   public static boolean canViewProperty(UUID actor, PropertyState.PropertyRecord property) {
      return can(actor, property, PropertyPermissionService.PropertyAction.VIEW);
   }

   public static boolean canManageProperty(UUID actor, PropertyState.PropertyRecord property) {
      return can(actor, property, PropertyPermissionService.PropertyAction.MANAGE);
   }

   public static boolean canEditProperty(UUID actor, PropertyState.PropertyRecord property) {
      return can(actor, property, PropertyPermissionService.PropertyAction.EDIT);
   }

   public static boolean canLeaseProperty(UUID actor, PropertyState.PropertyRecord property) {
      return can(actor, property, PropertyPermissionService.PropertyAction.LEASE);
   }

   public static boolean canCollectRent(UUID actor, PropertyState.PropertyRecord property) {
      return can(actor, property, PropertyPermissionService.PropertyAction.COLLECT_RENT);
   }

   public static boolean canTransferProperty(UUID actor, PropertyState.PropertyRecord property) {
      return can(actor, property, PropertyPermissionService.PropertyAction.TRANSFER);
   }

   public static boolean canSellProperty(UUID actor, PropertyState.PropertyRecord property) {
      return can(actor, property, PropertyPermissionService.PropertyAction.SELL);
   }

   public static boolean canManagePropertyAccess(UUID actor, PropertyState.PropertyRecord property) {
      return can(actor, property, PropertyPermissionService.PropertyAction.ACCESS_MANAGE);
   }

   public static boolean canSetCompanyAddress(UUID actor, PropertyState.PropertyRecord property, String company) {
      return canUsePropertyAsCompanyPremises(actor, property, company) && can(actor, property, PropertyPermissionService.PropertyAction.SET_ADDRESS);
   }

   public static boolean canUsePropertyAsCompanyPremises(UUID actor, PropertyState.PropertyRecord property, String company) {
      String owner = ownerRef(property);
      String companyRef = canonicalCompanyRef(company);
      if (companyRef == null || actor == null || property == null) {
         return false;
      }

      if (owner.equals(companyRef)) {
         return can(actor, property, PropertyPermissionService.PropertyAction.USE_AS_PREMISES);
      }

      if (!hasAccess(property.id, companyRef, PropertyState.PropertyAccessRight.ADMIN)
         && !hasAccess(property.id, companyRef, PropertyState.PropertyAccessRight.ENTER)) {
         for (PropertyState.LeaseRecord lease : PropertyState.INSTANCE.leases.values()) {
            if (lease != null
               && property.id.equals(lease.propertyId)
               && companyRef.equals(ViceOwnerRefService.normalize(lease.tenantInstitutionId))
               && "ACTIVE".equalsIgnoreCase(lease.status)) {
               return true;
            }
         }

         return false;
      } else {
         return MoneyState.INSTANCE.companyCan(companyRef.substring("company:".length()), actor, "COMPANY_PROPERTY_USE_AS_PREMISES");
      }
   }

   public static boolean can(UUID actor, PropertyState.PropertyRecord property, PropertyPermissionService.PropertyAction action) {
      if (actor == null || property == null || action == null) {
         return false;
      } else if (isFrozenByCourtOrBankruptcy(property) && action.majorAssetAction) {
         return false;
      } else {
         String owner = ownerRef(property);
         if (owner.equals("player:" + actor)) {
            return true;
         } else if (hasAccess(property.id, "player:" + actor, accessRightFor(action))) {
            return true;
         } else if (owner.startsWith("company:")) {
            return companyCan(owner.substring("company:".length()), actor, action);
         } else {
            return owner.startsWith("institution:")
               ? ViceCoreState.INSTANCE.can(actor, action.companyPermission, owner.substring("institution:".length()))
               : false;
         }
      }
   }

   public static boolean canSellWithReason(UUID actor, PropertyState.PropertyRecord property, StringBuilder reason) {
      if (property == null) {
         append(reason, "Unknown property.");
         return false;
      }

      if (isFrozenByCourtOrBankruptcy(property)) {
         append(reason, "Company property is frozen by bankruptcy or court order.");
         return false;
      }

      if (hasActiveLienOrMortgage(property)) {
         append(reason, "This property has an active lien or mortgage. Release or pay the claim before a clean sale.");
         return false;
      }

      String owner = ownerRef(property);
      if (!owner.startsWith("company:")) {
         boolean ok = can(actor, property, PropertyPermissionService.PropertyAction.SELL);
         if (!ok) {
            append(reason, "You do not have property sale rights.");
         }

         return ok;
      } else {
         if (companyCan(owner.substring("company:".length()), actor, PropertyPermissionService.PropertyAction.SELL)) {
            return true;
         }

         append(
            reason,
            "This property is owned by "
               + ViceDisplayApi.label("owner", owner)
               + ". Selling requires COMPANY_PROPERTY_SELL, COMPANY_SELL_MAJOR_ASSET, or owner/controlling-owner authority."
         );
         return false;
      }
   }

   public static String ownerRef(PropertyState.PropertyRecord property) {
      if (property == null) {
         return "";
      } else {
         String meta = property.metadata == null ? "" : property.metadata.getOrDefault("ownerRef", "");
         if (meta != null && !meta.isBlank()) {
            return ViceOwnerRefService.normalize(meta);
         } else if (property.legalOwnerInstitutionId != null && !property.legalOwnerInstitutionId.isBlank()) {
            String type = property.metadata == null ? "" : property.metadata.getOrDefault("legalOwnerType", "");
            return "COMPANY".equalsIgnoreCase(type)
               ? ViceOwnerRefService.normalize("company:" + property.legalOwnerInstitutionId)
               : ViceOwnerRefService.normalize("institution:" + property.legalOwnerInstitutionId);
         } else {
            return property.legalOwnerPlayerUuid != null && !property.legalOwnerPlayerUuid.isBlank()
               ? ViceOwnerRefService.normalize("player:" + property.legalOwnerPlayerUuid)
               : "";
         }
      }
   }

   public static String rentAccountFor(PropertyState.PropertyRecord property) {
      if (property == null) {
         return "";
      }

      String configured = property.metadata == null ? "" : property.metadata.getOrDefault("rentAccount", "");
      if (configured != null && !configured.isBlank() && MoneyState.INSTANCE.accounts.containsKey(configured)) {
         return configured;
      }

      String owner = ownerRef(property);
      if (owner.startsWith("company:")) {
         MoneyState.Company company = MoneyState.INSTANCE.findCompany(owner.substring("company:".length()));
         if (company != null) {
            if (company.defaultAccount != null && MoneyState.INSTANCE.accounts.containsKey(company.defaultAccount)) {
               return company.defaultAccount;
            }

            if (company.account != null && MoneyState.INSTANCE.accounts.containsKey(company.account)) {
               return company.account;
            }

            if (company.accounts != null) {
               for (String account : company.accounts) {
                  if (MoneyState.INSTANCE.accounts.containsKey(account)) {
                     return account;
                  }
               }
            }
         }
      }

      return "";
   }

   public static void audit(String actor, String action, PropertyState.PropertyRecord property, Map<String, String> metadata) {
      if (property != null) {
         Map<String, String> meta = new LinkedHashMap<>(metadata == null ? Map.of() : metadata);
         meta.putIfAbsent("propertyId", property.id);
         meta.putIfAbsent("ownerRef", ownerRef(property));
         meta.putIfAbsent("jurisdiction", property.jurisdictionId == null ? "" : property.jurisdictionId);
         ViceAuditApi.log(actor == null ? "system" : actor, "vice-property", action, "property", property.id, null, ownerRef(property), meta);
      }
   }

   public static String denial(PropertyState.PropertyRecord property, PropertyPermissionService.PropertyAction action) {
      String owner = ownerRef(property);
      return owner.startsWith("company:")
         ? "§cThis property is owned by §f"
            + ViceDisplayApi.label("owner", owner)
            + "§c. You need §f"
            + action.companyPermission
            + "§c or owner/director authority."
         : "§cYou do not have permission to " + action.name().toLowerCase(Locale.ROOT).replace('_', ' ') + " this property.";
   }

   public static String canonicalCompanyRef(String company) {
      String key = MoneyState.INSTANCE.canonicalCompanyKey(company);
      if (key != null) {
         return ViceOwnerRefService.normalize("company:" + key);
      }

      ViceCoreState.Institution inst = ViceCoreState.INSTANCE.findCompany(company);
      return inst == null ? null : ViceOwnerRefService.normalize("company:" + inst.id);
   }

   private static boolean companyCan(String company, UUID actor, PropertyPermissionService.PropertyAction action) {
      MoneyState.Company c = MoneyState.INSTANCE.findCompany(company);
      if (c != null) {
         if (c.owner != null && c.owner.equals(actor.toString())) {
            return true;
         }

         if (MoneyState.INSTANCE.companyCan(c.name, actor, action.companyPermission)) {
            return true;
         }

         if (action.majorAssetAction && MoneyState.INSTANCE.companyCan(c.name, actor, "COMPANY_SELL_MAJOR_ASSET")) {
            return true;
         }
      }

      ViceCoreState.Institution inst = ViceCoreState.INSTANCE.findCompany(company);
      return inst != null && ViceCoreState.INSTANCE.can(actor, action.companyPermission, inst.id);
   }

   private static boolean isFrozenByCourtOrBankruptcy(PropertyState.PropertyRecord p) {
      if (p == null) {
         return false;
      }

      if (p.status != PropertyState.PropertyStatus.FROZEN && p.status != PropertyState.PropertyStatus.SEIZED) {
         if (p.metadata == null
            || !Boolean.parseBoolean(p.metadata.getOrDefault("bankruptcyEstate", "false"))
               && !Boolean.parseBoolean(p.metadata.getOrDefault("bankruptcyStay", "false"))
               && !Boolean.parseBoolean(p.metadata.getOrDefault("courtFrozen", "false"))) {
            String owner = ownerRef(p);
            return !owner.isBlank()
               && ViceExpansion072State.INSTANCE
                  .hasActiveRecord(
                     ViceExpansion072State.INSTANCE.bankruptcyCases,
                     "ownerRef",
                     owner,
                     "COMPANY_BANKRUPTCY_FILE",
                     "PLAYER_BANKRUPTCY_FILE",
                     "COMPANY_BANKRUPTCY_LIQUIDATE"
                  );
         } else {
            return true;
         }
      } else {
         return true;
      }
   }

   public static boolean hasActiveLienOrMortgage(PropertyState.PropertyRecord p) {
      return p == null
         ? false
         : ViceExpansion072State.INSTANCE.hasActiveRecord(ViceExpansion072State.INSTANCE.liens, "propertyId", p.id, "PROPERTY_LIEN", "MORTGAGE_LIEN")
            || ViceExpansion072State.INSTANCE.hasActiveRecord(ViceExpansion072State.INSTANCE.mortgages, "propertyId", p.id, "MORTGAGE");
   }

   private static boolean hasAccess(String propertyId, String target, PropertyState.PropertyAccessRight right) {
      if (propertyId != null && target != null && right != null) {
         String canonical = ViceOwnerRefService.normalize(target);

         for (PropertyState.PropertyAccessGrant grant : PropertyState.INSTANCE.accessGrants.values()) {
            if (grant != null
               && grant.active
               && propertyId.equals(grant.propertyId)
               && canonical.equals(ViceOwnerRefService.normalize(grant.targetOwnerRef))
               && ("ADMIN".equalsIgnoreCase(grant.right) || right.name().equalsIgnoreCase(grant.right))) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private static PropertyState.PropertyAccessRight accessRightFor(PropertyPermissionService.PropertyAction action) {
      return switch (action) {
         case VIEW -> PropertyState.PropertyAccessRight.VIEW;
         case MANAGE, EDIT, TRANSFER, SELL, SET_ADDRESS, ACCESS_MANAGE, USE_AS_PREMISES, PLEDGE -> PropertyState.PropertyAccessRight.ADMIN;
         case LEASE -> PropertyState.PropertyAccessRight.LEASE_MANAGE;
         case COLLECT_RENT -> PropertyState.PropertyAccessRight.LEASE_MANAGE;
      };
   }

   private static void append(StringBuilder b, String text) {
      if (b != null) {
         b.append(text);
      }
   }

   public enum PropertyAction {
      VIEW("COMPANY_PROPERTY_VIEW", false),
      MANAGE("COMPANY_PROPERTY_MANAGE", false),
      EDIT("COMPANY_PROPERTY_MANAGE", false),
      LEASE("COMPANY_PROPERTY_LEASE", false),
      COLLECT_RENT("COMPANY_PROPERTY_COLLECT_RENT", false),
      TRANSFER("COMPANY_PROPERTY_TRANSFER", true),
      SELL("COMPANY_PROPERTY_SELL", true),
      SET_ADDRESS("COMPANY_PROPERTY_SET_ADDRESS", false),
      ACCESS_MANAGE("COMPANY_PROPERTY_ACCESS_MANAGE", false),
      USE_AS_PREMISES("COMPANY_PROPERTY_USE_AS_PREMISES", false),
      PLEDGE("COMPANY_PROPERTY_PLEDGE", true);

      public final String companyPermission;
      public final boolean majorAssetAction;

      PropertyAction(String companyPermission, boolean majorAssetAction) {
         this.companyPermission = companyPermission;
         this.majorAssetAction = majorAssetAction;
      }
   }
}
