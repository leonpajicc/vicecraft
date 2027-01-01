package com.leon.vicecore.api;

import com.leon.vicecore.ViceCoreState;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;

public final class CoreAuthorityService {
   public static final String PROPERTY_REGISTRY = "property_registry";
   public static final String PROPERTY_REGISTRAR = "property_registrar";

   private CoreAuthorityService() {
   }

   public static boolean isServerAdmin(CommandSourceStack source) {
      return Commands.hasPermission(Commands.LEVEL_GAMEMASTERS).test(source);
   }

   public static boolean hasGameplayOverride(CommandSourceStack source) {
      return ViceOpOverrideService.hasGameplayOverride(source);
   }

   public static boolean isHeadOfJurisdiction(UUID player, String jurisdictionId) {
      ViceCoreState.Jurisdiction jurisdiction = ViceCoreState.INSTANCE.jurisdictions.get(jurisdictionId);
      if (player != null && jurisdiction != null) {
         ViceCoreState.Institution governing = ViceCoreState.INSTANCE.institutions.get(jurisdiction.governingInstitutionId);
         if (governing == null) {
            return false;
         }

         if (player.toString().equals(governing.founderOwnerUuid)) {
            return true;
         }

         ViceCoreState.Membership membership = ViceCoreState.INSTANCE.memberships.get(ViceCoreState.Membership.key(player.toString(), governing.id));
         return membership != null && membership.status == ViceCoreState.MembershipStatus.ACTIVE && membership.tier == ViceCoreState.EmployeeTier.OWNER;
      } else {
         return false;
      }
   }

   public static boolean hasJurisdictionRole(UUID player, String jurisdictionId, String role) {
      return hasJurisdictionGrant(player, jurisdictionId, role);
   }

   public static boolean hasJurisdictionCapability(UUID player, String jurisdictionId, String capability) {
      return hasJurisdictionGrant(player, jurisdictionId, capability);
   }

   public static boolean hasParentJurisdictionAuthority(UUID player, String jurisdictionId, String capability) {
      ViceCoreState.Jurisdiction jurisdiction = ViceCoreState.INSTANCE.jurisdictions.get(jurisdictionId);
      String parent = jurisdiction == null ? null : jurisdiction.parentJurisdictionId;

      while (parent != null) {
         if (isHeadOfJurisdiction(player, parent) || hasJurisdictionGrant(player, parent, capability)) {
            return true;
         }

         ViceCoreState.Jurisdiction p = ViceCoreState.INSTANCE.jurisdictions.get(parent);
         parent = p == null ? null : p.parentJurisdictionId;
      }

      return false;
   }

   public static boolean canRegisterProperty(CommandSourceStack source, String territoryId) {
      if (hasGameplayOverride(source)) {
         return true;
      }

      try {
         return canRegisterProperty(source.getPlayerOrException(), territoryId).allowed();
      } catch (Exception ignored) {
         return false;
      }
   }

   public static CoreAuthorityService.Explanation canRegisterProperty(ServerPlayer player, String territoryId) {
      if (player == null) {
         return CoreAuthorityService.Explanation.deny("missing player", null);
      } else {
         ViceCoreState.Territory territory = ViceCoreState.INSTANCE.territories.get(territoryId);
         if (territory == null) {
            return CoreAuthorityService.Explanation.deny("unknown territory", null);
         } else {
            ViceCoreState.Jurisdiction jurisdiction = resolveTerritoryJurisdiction(territory);
            if (jurisdiction == null) {
               return CoreAuthorityService.Explanation.deny("territory has no linked municipality or jurisdiction", territory);
            } else {
               UUID actor = player.getUUID();
               if (isHeadOfJurisdiction(actor, jurisdiction.id)) {
                  return CoreAuthorityService.Explanation.allow("head of " + jurisdictionLabel(jurisdiction), territory);
               } else if (hasJurisdictionRole(actor, jurisdiction.id, "property_registrar")) {
                  return CoreAuthorityService.Explanation.allow("PROPERTY_REGISTRAR role in " + jurisdictionLabel(jurisdiction), territory);
               } else if (hasJurisdictionCapability(actor, jurisdiction.id, "property_registry")) {
                  return CoreAuthorityService.Explanation.allow("PROPERTY_REGISTRY capability in " + jurisdictionLabel(jurisdiction), territory);
               } else {
                  return hasParentJurisdictionAuthority(actor, jurisdiction.id, "property_registry")
                     ? CoreAuthorityService.Explanation.allow("parent jurisdiction authority over " + jurisdictionLabel(jurisdiction), territory)
                     : CoreAuthorityService.Explanation.deny("missing municipal property registry authority", territory);
               }
            }
         }
      }
   }

   public static String explainPropertyRegistration(CommandSourceStack source, String territoryId) {
      ViceCoreState.Territory territory = ViceCoreState.INSTANCE.territories.get(territoryId);
      ViceCoreState.Jurisdiction jurisdiction = territory == null ? null : resolveTerritoryJurisdiction(territory);
      if (hasGameplayOverride(source)) {
         return "Permission check: property.register\nTarget territory: "
            + territoryLabel(territory, territoryId)
            + "\nLinked municipality: "
            + jurisdictionLabel(jurisdiction)
            + "\n\nResult: ALLOWED\nReason:\n- server admin VICE gameplay override is enabled with /viceop on";
      }

      try {
         CoreAuthorityService.Explanation e = canRegisterProperty(source.getPlayerOrException(), territoryId);
         return explain("property.register", territory, territoryId, jurisdiction, e);
      } catch (Exception ex) {
         return explain(
            "property.register",
            territory,
            territoryId,
            jurisdiction,
            CoreAuthorityService.Explanation.deny("console must use a real player or /viceop override", territory)
         );
      }
   }

   public static ViceCoreState.Jurisdiction resolveTerritoryJurisdiction(ViceCoreState.Territory territory) {
      if (territory == null) {
         return null;
      }

      String jurisdictionId = territory.metadata == null
         ? null
         : firstNonBlank(territory.metadata.get("municipalityJurisdictionId"), territory.metadata.get("municipality"), territory.metadata.get("jurisdictionId"));
      if (jurisdictionId == null || jurisdictionId.isBlank()) {
         jurisdictionId = territory.jurisdictionId;
      }

      return ViceCoreState.INSTANCE.findJurisdiction(jurisdictionId);
   }

   private static boolean hasJurisdictionGrant(UUID player, String jurisdictionId, String raw) {
      if (player != null && jurisdictionId != null) {
         ViceCoreState.Jurisdiction jurisdiction = ViceCoreState.INSTANCE.jurisdictions.get(jurisdictionId);
         if (jurisdiction == null) {
            return false;
         }

         String permission = normalize(raw);
         Set<String> accepted = new LinkedHashSet<>();
         accepted.add(permission);
         accepted.add(permission.replace('_', '.'));
         accepted.add("jurisdiction." + permission);
         accepted.add("core." + permission);
         accepted.add("property." + permission);
         accepted.add("property_registry".equals(permission) ? "property.registry" : permission);

         for (String p : accepted) {
            if (ViceCoreState.INSTANCE.can(player, p, jurisdiction.governingInstitutionId)) {
               return true;
            }
         }

         ViceCoreState.Membership membership = ViceCoreState.INSTANCE
            .memberships
            .get(ViceCoreState.Membership.key(player.toString(), jurisdiction.governingInstitutionId));
         if (membership == null || membership.status != ViceCoreState.MembershipStatus.ACTIVE) {
            return false;
         }

         if (membership.tier == ViceCoreState.EmployeeTier.OWNER) {
            return true;
         }

         for (String p : accepted) {
            if (containsNormalized(membership.grantedPermissions, p)) {
               return true;
            }

            if (membership.customRoleName != null && normalize(membership.customRoleName).equals(p)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private static boolean containsNormalized(Set<String> values, String permission) {
      if (values == null) {
         return false;
      }

      String p = normalize(permission);

      for (String value : values) {
         if (normalize(value).equals(p)) {
            return true;
         }
      }

      return false;
   }

   private static String normalize(String value) {
      return value == null ? "" : value.trim().toLowerCase(Locale.ROOT).replace('-', '_').replace('.', '_');
   }

   private static String firstNonBlank(String... values) {
      for (String value : values) {
         if (value != null && !value.isBlank()) {
            return value;
         }
      }

      return null;
   }

   private static String explain(
      String action, ViceCoreState.Territory territory, String territoryId, ViceCoreState.Jurisdiction jurisdiction, CoreAuthorityService.Explanation e
   ) {
      StringBuilder out = new StringBuilder("Permission check: ")
         .append(action)
         .append("\nTarget territory: ")
         .append(territoryLabel(territory, territoryId))
         .append("\nLinked municipality: ")
         .append(jurisdictionLabel(jurisdiction))
         .append("\n\nResult: ")
         .append(e.allowed ? "ALLOWED" : "DENIED")
         .append("\n");
      if (e.allowed) {
         out.append("Reason:\n- ").append(e.reason);
      } else {
         out.append(
            "Missing one of:\n- Head of municipality\n- PROPERTY_REGISTRAR role\n- PROPERTY_REGISTRY capability\n- parent jurisdiction authority\n- server admin override enabled with /viceop on"
         );
      }

      return out.toString();
   }

   private static String territoryLabel(ViceCoreState.Territory t, String fallback) {
      if (t == null) {
         return fallback == null ? "unknown" : fallback;
      }

      String name = t.name != null && !t.name.isBlank() ? t.name : t.id;
      return name + " (ID: " + t.id + ")";
   }

   private static String jurisdictionLabel(ViceCoreState.Jurisdiction j) {
      if (j == null) {
         return "none";
      }

      String name = j.name != null && !j.name.isBlank() ? j.name : j.id;
      return name + " (ID: " + j.id + ")";
   }

   public record Explanation(boolean allowed, String reason, ViceCoreState.Territory territory) {
      public static CoreAuthorityService.Explanation allow(String reason, ViceCoreState.Territory territory) {
         return new CoreAuthorityService.Explanation(true, reason, territory);
      }

      public static CoreAuthorityService.Explanation deny(String reason, ViceCoreState.Territory territory) {
         return new CoreAuthorityService.Explanation(false, reason, territory);
      }
   }
}
