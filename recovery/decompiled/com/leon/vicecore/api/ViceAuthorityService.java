package com.leon.vicecore.api;

import com.leon.vicecore.ViceCoreState;
import java.util.List;
import java.util.UUID;

public final class ViceAuthorityService {
   private ViceAuthorityService() {
   }

   public static ViceCoreState.Institution createAuthority(
      String jurisdictionRef, String authorityType, String displayName, UUID owner, String actor, String sourceMod
   ) {
      return ViceCoreState.INSTANCE.createAuthority(jurisdictionRef, authorityType, displayName, owner, actor, sourceMod);
   }

   public static List<ViceCoreState.Institution> listAll() {
      return ViceCoreState.INSTANCE.institutions.values().stream().filter(i -> i.type == ViceCoreState.InstitutionType.AUTHORITY).toList();
   }

   public static List<ViceCoreState.Institution> listForJurisdictionTree(String jurisdictionRef) {
      return ViceCoreState.INSTANCE.authoritiesForJurisdictionTree(jurisdictionRef);
   }
}
