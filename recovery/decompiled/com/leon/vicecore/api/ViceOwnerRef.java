package com.leon.vicecore.api;

import java.util.Locale;
import java.util.UUID;

public record ViceOwnerRef(String type, String id) {
   public ViceOwnerRef {
      type = clean(type);
      id = clean(id);
   }

   public static ViceOwnerRef player(UUID uuid) {
      return new ViceOwnerRef("player", uuid == null ? "" : uuid.toString());
   }

   public static ViceOwnerRef company(String coreCompanyId) {
      return new ViceOwnerRef("company", coreCompanyId);
   }

   public static ViceOwnerRef institution(String institutionId) {
      return new ViceOwnerRef("institution", institutionId);
   }

   public static ViceOwnerRef bank(String bankCode) {
      return new ViceOwnerRef("bank", bankCode);
   }

   public static ViceOwnerRef jurisdiction(String jurisdictionId) {
      return new ViceOwnerRef("jurisdiction", jurisdictionId);
   }

   public static ViceOwnerRef system(String id) {
      return new ViceOwnerRef("system", id);
   }

   public String canonical() {
      return this.type + ":" + this.id;
   }

   private static String clean(String value) {
      return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
   }
}
