package com.leon.vicecore.api;

import com.leon.vicecore.ViceCoreState;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class ViceCompanyService {
   private ViceCompanyService() {
   }

   public static ViceCoreState.Institution createCompany(String displayName, String jurisdictionCode, UUID owner, String sourceMod) {
      ViceCoreState.Institution jurisdiction = ViceCoreState.INSTANCE.findStateByCode(jurisdictionCode);
      if (jurisdiction == null) {
         return null;
      }

      ViceCoreState.Institution existing = ViceCoreState.INSTANCE.findCompany(displayName);
      ViceCoreState.Institution company = existing == null
         ? ViceCoreState.INSTANCE.createInstitution(ViceCoreState.InstitutionType.COMPANY, displayName, owner)
         : existing;
      company.jurisdictionId = jurisdiction.jurisdictionId;
      company.metadata.put("jurisdictionCode", ViceCoreState.normalizeJurisdictionCode(jurisdictionCode));
      ViceCoreState.INSTANCE.addCapability(company.id, "can_own_bank_account", owner == null ? "system" : owner.toString(), sourceMod);
      ViceCoreState.INSTANCE.addCapability(company.id, "can_receive_payments", owner == null ? "system" : owner.toString(), sourceMod);
      ViceCoreState.INSTANCE.addCapability(company.id, "can_employ_players", owner == null ? "system" : owner.toString(), sourceMod);
      ViceCoreState.INSTANCE
         .relate("COMPANY_REGISTERED_IN", company.id, jurisdiction.id, sourceMod, Map.of("code", ViceCoreState.normalizeJurisdictionCode(jurisdictionCode)));
      ViceCoreState.INSTANCE.markInstitutionsDirty();
      return company;
   }

   public static ViceCoreState.Institution findCompany(String nameOrId) {
      return ViceCoreState.INSTANCE.findCompany(nameOrId);
   }

   public static List<ViceCoreState.Institution> companies() {
      return ViceCoreState.INSTANCE.companies();
   }
}
