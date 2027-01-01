package com.leon.viceeconomy.integration;

import com.leon.vicecore.ViceCoreState;
import com.leon.vicecore.api.ViceInstitutionApi;
import com.leon.vicecore.api.ViceIntegrationApi;
import com.leon.viceeconomy.data.MoneyState;
import java.util.UUID;

public final class ViceMonetaryBridge {
   private ViceMonetaryBridge() {
   }

   public static void registerProvider() {
      ViceIntegrationApi.registerProvider("economy", "vice-economy", "0.7.2-beta");
      ViceIntegrationApi.registerCapability("bank", "vice-economy", "Provides bank accounts and banking services");
      ViceIntegrationApi.registerCapability("account_provider", "vice-economy", "Can issue bank accounts");
      ViceIntegrationApi.registerCapability("loan_provider", "vice-economy", "Can issue loans");
      ViceIntegrationApi.registerCapability("pos_provider", "vice-economy", "Can bind POS terminals");
      ViceIntegrationApi.registerCapability("can_own_bank_account", "vice-economy", "Can own bank accounts");
      ViceIntegrationApi.registerCapability("can_receive_payments", "vice-economy", "Can receive payments");
      ViceIntegrationApi.registerNumberProvider("economy.bank_account", "vice-economy", "Realistic gameplay bank account numbers", false);
      ViceIntegrationApi.registerNumberProvider("economy.receipt_reference", "vice-economy", "Random receipt references", true);
      ViceIntegrationApi.registerCommandSubtree("/vice account /vice pay /vice pos /vice bank", "vice-economy");
   }

   public static void migrateLegacyInstitutions(MoneyState state) {
      registerProvider();

      for (MoneyState.Bank bank : state.banks.values()) {
         UUID owner = parseUuid(bank.owner);
         ViceCoreState.Institution inst = ensureBank(bank.bankCode, bank.name, owner);
         bank.coreEntityId = inst.id;
         if (bank.staff != null) {
            for (String staff : bank.staff) {
               addEmployee(inst.id, staff, ViceCoreState.EmployeeTier.EMPLOYEE);
            }
         }
      }

      for (MoneyState.Company company : state.companies.values()) {
         UUID owner = parseUuid(company.owner);
         ViceCoreState.Institution inst = ensureCompany(company.name, owner);
         company.coreEntityId = inst.id;
         if (company.employees != null) {
            for (String employee : company.employees) {
               addEmployee(inst.id, employee, ViceCoreState.EmployeeTier.EMPLOYEE);
            }
         }
      }
   }

   public static ViceCoreState.Institution ensureCompany(String name, UUID owner) {
      ViceCoreState.Institution inst = ViceInstitutionApi.ensureInstitution(
         "monetary-company-" + name.toLowerCase().replaceAll("[^a-z0-9]+", "-"), ViceCoreState.InstitutionType.COMPANY, name, owner, "vice-economy"
      );
      ViceInstitutionApi.addCapability(inst.id, "can_own_bank_account", "system", "vice-economy");
      ViceInstitutionApi.addCapability(inst.id, "can_receive_payments", "system", "vice-economy");
      ViceInstitutionApi.addCapability(inst.id, "can_employ_players", "system", "vice-economy");
      return inst;
   }

   public static ViceCoreState.Institution ensureBank(String bankCode, String name, UUID owner) {
      ViceCoreState.Institution inst = ViceInstitutionApi.ensureInstitution(
         "monetary-bank-" + bankCode.toLowerCase(), ViceCoreState.InstitutionType.BANK, name, owner, "vice-economy"
      );
      ViceInstitutionApi.addCapability(inst.id, "bank", "system", "vice-economy");
      ViceInstitutionApi.addCapability(inst.id, "account_provider", "system", "vice-economy");
      ViceInstitutionApi.addCapability(inst.id, "loan_provider", "system", "vice-economy");
      ViceInstitutionApi.addCapability(inst.id, "pos_provider", "system", "vice-economy");
      return inst;
   }

   private static void addEmployee(String institutionId, String uuid, ViceCoreState.EmployeeTier tier) {
      UUID parsed = parseUuid(uuid);
      if (parsed != null) {
         ViceInstitutionApi.addEmployee(institutionId, parsed, tier, "system");
      }
   }

   private static UUID parseUuid(String uuid) {
      try {
         return uuid != null && !uuid.isBlank() ? UUID.fromString(uuid) : null;
      } catch (Exception e) {
         return null;
      }
   }
}
