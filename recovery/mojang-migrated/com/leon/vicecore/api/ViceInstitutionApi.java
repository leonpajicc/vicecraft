package com.leon.vicecore.api;

import com.leon.vicecore.ViceCoreState;
import java.util.Collection;
import java.util.UUID;

public final class ViceInstitutionApi {
   private ViceInstitutionApi() {
   }

   public static ViceCoreState.Institution ensureInstitution(String id, ViceCoreState.InstitutionType type, String displayName, UUID owner, String sourceMod) {
      return ViceCoreState.INSTANCE.ensureInstitution(id, type, displayName, owner, sourceMod);
   }

   public static ViceCoreState.Institution createInstitution(ViceCoreState.InstitutionType type, String displayName, UUID owner) {
      return ViceCoreState.INSTANCE.createInstitution(type, displayName, owner);
   }

   public static ViceCoreState.Institution get(String id) {
      return ViceCoreState.INSTANCE.institutions.get(id);
   }

   public static boolean addEmployee(String institutionId, UUID player, ViceCoreState.EmployeeTier tier, String actor) {
      return ViceCoreState.INSTANCE.addEmployee(institutionId, player, tier, actor);
   }

   public static boolean addCapability(String institutionId, String capability, String actor, String sourceMod) {
      return ViceCoreState.INSTANCE.addCapability(institutionId, capability, actor, sourceMod);
   }

   public static boolean addAlias(String institutionId, String alias, String actor) {
      return ViceCoreState.INSTANCE.addAlias(institutionId, alias, actor);
   }

   public static ViceCoreState.Institution findByDisplayOrAlias(String displayName, Collection<String> requiredAliases) {
      return ViceCoreState.INSTANCE.findInstitutionByDisplayOrAlias(displayName, requiredAliases);
   }
}
