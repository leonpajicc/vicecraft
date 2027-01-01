package com.leon.vicecore.api;

import com.leon.vicecore.ViceCoreState;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

public final class ViceCoreCapabilityGraph {
   private ViceCoreCapabilityGraph() {
   }

   public static boolean hasCapability(String entityId, String capability) {
      ViceCoreState.Institution entity = ViceCoreState.INSTANCE.institutions.get(entityId);
      if (entity != null && capability != null) {
         String wanted = normalize(capability);
         if (typeImplies(entity, wanted)) {
            return true;
         }

         Set<String> aliases = aliases(wanted);
         if (entity.capabilities != null) {
            for (String cap : entity.capabilities) {
               if (aliases.contains(normalize(cap))) {
                  return true;
               }
            }
         }

         if (entity.aliases != null) {
            for (String alias : entity.aliases) {
               if (aliases.contains(normalize(alias))) {
                  return true;
               }
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static boolean isBank(String entityId) {
      return hasCapability(entityId, "bank");
   }

   public static boolean isCompany(String entityId) {
      return hasCapability(entityId, "company");
   }

   public static boolean isMobileOperator(String entityId) {
      return hasCapability(entityId, "mobile_operator");
   }

   public static boolean isTaxAuthority(String entityId) {
      return hasCapability(entityId, "tax_authority");
   }

   public static boolean isStockExchange(String entityId) {
      return hasCapability(entityId, "stock_exchange");
   }

   public static boolean isCourt(String entityId) {
      return hasCapability(entityId, "court");
   }

   public static boolean isPolice(String entityId) {
      return hasCapability(entityId, "police");
   }

   public static boolean isLandRegistry(String entityId) {
      return hasCapability(entityId, "land_registry");
   }

   public static boolean isShopOperator(String entityId) {
      return hasCapability(entityId, "shop_operator");
   }

   public static boolean isCustomsAuthority(String entityId) {
      return hasCapability(entityId, "customs_authority");
   }

   public static Set<String> capabilitiesOf(String entityId) {
      ViceCoreState.Institution entity = ViceCoreState.INSTANCE.institutions.get(entityId);
      LinkedHashSet<String> out = new LinkedHashSet<>();
      if (entity == null) {
         return out;
      }

      if (entity.capabilities != null) {
         entity.capabilities.forEach(c -> out.add(normalize(c)));
      }

      if (entity.aliases != null) {
         entity.aliases.forEach(a -> out.add(normalize(a)));
      }

      if (entity.type != null) {
         out.add(normalize(entity.type.name()));
      }

      return out;
   }

   private static boolean typeImplies(ViceCoreState.Institution entity, String capability) {
      if (entity.type == null) {
         return false;
      }

      return switch (entity.type) {
         case BANK -> aliases(capability).contains("bank") || aliases(capability).contains("banking") || aliases(capability).contains("company");
         case COMPANY -> aliases(capability).contains("company");
         case MOBILE_OPERATOR -> aliases(capability).contains("mobile_operator")
            || aliases(capability).contains("operator")
            || aliases(capability).contains("company");
         case STOCK_EXCHANGE -> aliases(capability).contains("stock_exchange") || aliases(capability).contains("exchange");
         case COURT -> aliases(capability).contains("court");
         case AUTHORITY -> entity.capabilities != null
            && entity.capabilities.stream().map(ViceCoreCapabilityGraph::normalize).anyMatch(aliases(capability)::contains);
         default -> false;
      };
   }

   private static Set<String> aliases(String capability) {
      String c = normalize(capability);
      LinkedHashSet<String> out = new LinkedHashSet<>();
      out.add(c);
      switch (c) {
         case "bank":
         case "banking":
            out.add("bank");
            out.add("banking");
            break;
         case "company":
         case "can_receive_payments":
            out.add("company");
            out.add("can_receive_payments");
            break;
         case "mobile":
         case "mobile_operator":
         case "operator":
            out.add("mobile_operator");
            out.add("operator");
            break;
         case "tax":
         case "tax_authority":
         case "tax_notice_issuer":
            out.add("tax_authority");
            out.add("tax_notice_issuer");
            break;
         case "customs":
         case "customs_authority":
         case "customs_officer":
            out.add("customs_authority");
            out.add("customs_officer");
            break;
         case "stock":
         case "stock_exchange":
         case "exchange":
            out.add("stock_exchange");
            out.add("exchange");
            break;
         case "court":
         case "court_authority":
            out.add("court");
            out.add("court_authority");
            break;
         case "police":
         case "police_authority":
         case "law_enforcement":
            out.add("police");
            out.add("police_authority");
            out.add("law_enforcement");
            break;
         case "land_registry":
         case "property_registry":
         case "property_authority":
            out.add("land_registry");
            out.add("property_registry");
            out.add("property_authority");
            break;
         case "shop_operator":
         case "merchant":
         case "shop":
            out.add("shop_operator");
            out.add("merchant");
            out.add("shop");
      }

      return out;
   }

   private static String normalize(String value) {
      return value == null ? "" : value.trim().toLowerCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
   }
}
