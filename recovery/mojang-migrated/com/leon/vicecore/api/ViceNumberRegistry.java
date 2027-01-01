package com.leon.vicecore.api;

import com.leon.vicecore.ViceCoreState;
import java.util.Map;
import java.util.Set;

public final class ViceNumberRegistry {
   private ViceNumberRegistry() {
   }

   public static String nextReference(String prefix, Set<String> existing) {
      return ViceCoreState.INSTANCE.nextReference(prefix, existing);
   }

   public static ViceCoreState.DomainNumberRecord registerDomainNumber(
      String providerId, String value, String ownerId, String displayValue, String sourceMod, Map<String, String> metadata
   ) {
      return ViceCoreState.INSTANCE.registerDomainNumber(providerId, value, ownerId, displayValue, sourceMod, metadata);
   }

   public static ViceCoreState.DomainNumberRecord getDomainNumber(String providerId, String value) {
      return ViceCoreState.INSTANCE.domainNumbers.get(ViceCoreState.normalizeToken(providerId) + ":" + ViceCoreState.normalizeSearchName(value));
   }
}
