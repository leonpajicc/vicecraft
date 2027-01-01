package com.leon.vicemobile.integration;

import com.leon.vicecore.ViceCoreState;
import com.leon.vicecore.api.ViceInstitutionApi;
import com.leon.vicecore.api.ViceIntegrationApi;
import com.leon.vicemobile.data.MobileState;
import java.util.UUID;

public final class ViceMobileBridge {
   private ViceMobileBridge() {
   }

   public static void migrateLegacyOperators(MobileState state) {
      ViceIntegrationApi.registerProvider("telecom", "vice-mobile", "0.7.2-beta");
      ViceIntegrationApi.registerCapability("mobile_operator", "vice-mobile", "Company may issue SIMs and operate antennas");
      ViceIntegrationApi.registerCapability("sim_issuer", "vice-mobile", "Company may issue SIM cards");
      ViceIntegrationApi.registerCapability("antenna_operator", "vice-mobile", "Company may operate antennas");
      ViceIntegrationApi.registerNumberProvider("mobile.phone_number", "vice-mobile", "Gameplay-facing telephone numbers", false);
      ViceIntegrationApi.registerNumberProvider("mobile.sim_number", "vice-mobile", "Gameplay-facing SIM serials", false);
      ViceIntegrationApi.registerCommandSubtree("/vice mobile /vice sim /vice antenna /vice operator", "vice-mobile");

      for (MobileState.Operator operator : state.operators.values()) {
         ViceCoreState.Institution inst = ensureOperator(operator);
         operator.coreCompanyId = inst.id;

         for (UUID authorized : operator.authorized) {
            ViceInstitutionApi.addEmployee(inst.id, authorized, ViceCoreState.EmployeeTier.EMPLOYEE, "system");
         }
      }
   }

   public static ViceCoreState.Institution ensureOperator(MobileState.Operator operator) {
      String id = "mobile-company-" + operator.name.toLowerCase().replaceAll("[^a-z0-9]+", "-");
      ViceCoreState.Institution inst = operator.coreCompanyId != null && !operator.coreCompanyId.isBlank()
         ? ViceInstitutionApi.get(operator.coreCompanyId)
         : ViceInstitutionApi.ensureInstitution(id, ViceCoreState.InstitutionType.COMPANY, operator.displayName, operator.owner, "vice-mobile");
      if (inst == null) {
         inst = ViceInstitutionApi.ensureInstitution(id, ViceCoreState.InstitutionType.COMPANY, operator.displayName, operator.owner, "vice-mobile");
      }

      ViceInstitutionApi.addCapability(inst.id, "mobile_operator", "system", "vice-mobile");
      ViceInstitutionApi.addCapability(inst.id, "sim_issuer", "system", "vice-mobile");
      ViceInstitutionApi.addCapability(inst.id, "antenna_operator", "system", "vice-mobile");
      ViceInstitutionApi.addAlias(inst.id, "operator", "system");
      return inst;
   }
}
