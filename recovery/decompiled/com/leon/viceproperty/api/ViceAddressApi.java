package com.leon.viceproperty.api;

import com.leon.viceproperty.AddressState;
import java.util.List;

public final class ViceAddressApi {
   private ViceAddressApi() {
   }

   public static AddressState.AddressRecord getCurrentPlayerAddress(String playerUuidOrName) {
      return AddressState.INSTANCE.current.get(AddressState.key("PLAYER", playerUuidOrName));
   }

   public static AddressState.AddressRecord getCurrentCompanyAddress(String companyOrInstitutionId) {
      return AddressState.INSTANCE.current.get(AddressState.key("COMPANY", companyOrInstitutionId));
   }

   public static AddressState.AddressRecord getCurrentInstitutionAddress(String institutionId) {
      return AddressState.INSTANCE.current.get(AddressState.key("INSTITUTION", institutionId));
   }

   public static AddressState.AddressRecord getCurrent(String subjectType, String subjectId) {
      return AddressState.INSTANCE.current.get(AddressState.key(subjectType, subjectId));
   }

   public static List<AddressState.AddressRecord> getHistory(String subjectType, String subjectId) {
      return AddressState.INSTANCE.history.getOrDefault(AddressState.key(subjectType, subjectId), List.of());
   }

   public static String format(AddressState.AddressRecord r, boolean includeName) {
      if (r == null) {
         return "No registered address";
      } else if (includeName && r.subjectDisplayName != null && !r.subjectDisplayName.isBlank()) {
         return r.subjectDisplayName + "\n" + r.formattedAddress;
      } else {
         return r.formattedAddress != null && !r.formattedAddress.isBlank() ? r.formattedAddress : "No registered address";
      }
   }
}
