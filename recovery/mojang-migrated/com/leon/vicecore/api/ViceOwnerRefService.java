package com.leon.vicecore.api;

import com.leon.vicecore.ViceCoreState;
import com.leon.viceeconomy.data.MoneyState;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

public final class ViceOwnerRefService {
   private static final Set<String> TYPES = Set.of("player", "company", "institution", "bank", "authority", "jurisdiction", "state", "country", "system");

   private ViceOwnerRefService() {
   }

   public static String normalize(String input) {
      if (input != null && !input.isBlank()) {
         String s = input.trim();
         int colon = s.indexOf(58);
         if (colon > 0) {
            String type = s.substring(0, colon).toLowerCase(Locale.ROOT);
            String id = s.substring(colon + 1).trim();
            if (type.equals("state") || type.equals("country")) {
               type = "jurisdiction";
            }

            if (TYPES.contains(type) && !id.isBlank()) {
               if (type.equals("company")) {
                  String key = MoneyState.INSTANCE.canonicalCompanyKey(id);
                  if (key != null) {
                     id = key;
                  }
               } else if (type.equals("bank")) {
                  id = id.toLowerCase(Locale.ROOT);
               } else if (type.equals("jurisdiction")) {
                  ViceCoreState.Jurisdiction j = ViceCoreState.INSTANCE.findJurisdiction(id);
                  if (j != null) {
                     id = j.id;
                  }
               }

               return type + ":" + id.toLowerCase(Locale.ROOT);
            }
         }

         try {
            return "player:" + UUID.fromString(s);
         } catch (Exception var6) {
            String companyKey = MoneyState.INSTANCE.canonicalCompanyKey(s);
            if (companyKey != null) {
               return "company:" + companyKey.toLowerCase(Locale.ROOT);
            } else if (MoneyState.INSTANCE.banks.containsKey(s.toUpperCase(Locale.ROOT))) {
               return "bank:" + s.toLowerCase(Locale.ROOT);
            } else if (ViceCoreState.INSTANCE.institutions.containsKey(s)) {
               return "institution:" + s.toLowerCase(Locale.ROOT);
            } else {
               ViceCoreState.Jurisdiction jurisdiction = ViceCoreState.INSTANCE.findJurisdiction(s);
               if (jurisdiction != null) {
                  return "jurisdiction:" + jurisdiction.id.toLowerCase(Locale.ROOT);
               } else {
                  return ViceCoreState.INSTANCE.jurisdictions.containsKey(s) ? "jurisdiction:" + s.toLowerCase(Locale.ROOT) : s.toLowerCase(Locale.ROOT);
               }
            }
         }
      } else {
         return "";
      }
   }

   public static boolean exists(String ref) {
      String r = normalize(ref);
      if (r.startsWith("player:")) {
         return true;
      } else if (r.startsWith("system:")) {
         return true;
      } else {
         String id = id(r);
         if (r.startsWith("company:")) {
            return MoneyState.INSTANCE.canonicalCompanyKey(id) != null;
         } else if (r.startsWith("bank:")) {
            return MoneyState.INSTANCE.banks.containsKey(id.toUpperCase(Locale.ROOT));
         } else if (r.startsWith("institution:") || r.startsWith("authority:")) {
            return ViceCoreState.INSTANCE.institutions.containsKey(id);
         } else {
            return !r.startsWith("jurisdiction:")
               ? false
               : ViceCoreState.INSTANCE.findJurisdiction(id) != null || ViceCoreState.INSTANCE.jurisdictions.containsKey(id);
         }
      }
   }

   public static String display(String ref) {
      String n = normalize(ref);

      try {
         UUID u = UUID.fromString(n);
         n = "player:" + u;
      } catch (Exception var3) {
      }

      return ViceDisplayApi.resolve("owner", n).visible();
   }

   public static boolean canAct(UUID actorUuid, String ownerRef, String permission) {
      String r = normalize(ownerRef);
      if (actorUuid == null) {
         return false;
      }

      if (r.equals("player:" + actorUuid)) {
         return true;
      }

      String id = id(r);

      try {
         if (r.startsWith("company:")) {
            if (MoneyState.INSTANCE.companyAuth(id, actorUuid)) {
               return true;
            }

            ViceCoreState.Institution company = ViceCoreState.INSTANCE.findCompany(id);
            if (company != null) {
               String permissionName = permission != null && !permission.isBlank() ? permission : "core.territory.view";
               if (ViceCoreState.INSTANCE.can(actorUuid, permissionName, company.id)) {
                  return true;
               }

               if (ViceCoreState.INSTANCE.can(actorUuid, "core.territory.edit", company.id)) {
                  return true;
               }

               if (ViceCoreState.INSTANCE.can(actorUuid, "core.institution.manage", company.id)) {
                  return true;
               }
            }

            return false;
         }

         if (r.startsWith("bank:")) {
            return MoneyState.INSTANCE.bankCan(id, actorUuid, permission == null ? "VIEW_BANK" : permission);
         }
      } catch (Throwable var7) {
      }

      return false;
   }

   public static List<String> ownedAccounts(String ownerRef) {
      List<String> out = new ArrayList<>();

      for (MoneyState.Account a : MoneyState.INSTANCE.accounts.values()) {
         if (a != null && MoneyState.INSTANCE.ownerRefsEquivalent(a.owner, ownerRef)) {
            out.add(a.id);
         }
      }

      return out;
   }

   private static String id(String ref) {
      int i = ref.indexOf(58);
      return i < 0 ? ref : ref.substring(i + 1);
   }
}
