package com.leon.vicecore.beta;

import com.leon.vicecore.api.ViceOwnerRefService;
import com.leon.vicecore.storage.ViceAtomicStorage;
import com.leon.vicecore.storage.ViceWorldStorage;
import com.leon.viceeconomy.data.MoneyState;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.server.MinecraftServer;

public final class ViceInsuranceState {
   public static final ViceInsuranceState INSTANCE = new ViceInsuranceState();
   private transient MinecraftServer server;
   public int schemaVersion = 7;
   public String savedByViceVersion = "0.7.2-beta";
   public String savedAt = "";
   public long nextPolicy = 1L;
   public long nextClaim = 1L;
   public final Map<String, ViceInsuranceState.Insurer> insurers = new LinkedHashMap<>();
   public final Map<String, ViceInsuranceState.Policy> policies = new LinkedHashMap<>();
   public final Map<String, ViceInsuranceState.Claim> claims = new LinkedHashMap<>();

   public synchronized void attachServer(MinecraftServer s) {
      this.server = s;
      this.load(s);
   }

   private Path file(MinecraftServer s) {
      return ViceWorldStorage.file(s, "vice-core", "insurance.json");
   }

   private void load(MinecraftServer s) {
      Path f = this.file(s);
      if (Files.exists(f)) {
         ViceInsuranceState d = ViceAtomicStorage.readJson(f, ViceInsuranceState.class, null, "VICE Insurance");
         if (d != null) {
            this.nextPolicy = Math.max(1L, d.nextPolicy);
            this.nextClaim = Math.max(1L, d.nextClaim);
            this.insurers.clear();
            if (d.insurers != null) {
               this.insurers.putAll(d.insurers);
            }

            this.policies.clear();
            if (d.policies != null) {
               this.policies.putAll(d.policies);
            }

            this.claims.clear();
            if (d.claims != null) {
               this.claims.putAll(d.claims);
            }
         }
      }
   }

   public synchronized void save() {
      if (this.server != null) {
         this.savedAt = Instant.now().toString();
         this.savedByViceVersion = "0.7.2-beta";
         this.recomputeReserves();
         ViceAtomicStorage.writeJson(this.file(this.server), this, "VICE Insurance");
      }
   }

   private void recomputeReserves() {
      for (ViceInsuranceState.Insurer i : this.insurers.values()) {
         long exposure = 0L;

         for (ViceInsuranceState.Policy p : this.policies.values()) {
            if (p.insurerCompany != null && p.insurerCompany.equalsIgnoreCase(i.company) && "active".equalsIgnoreCase(p.status)) {
               exposure += p.coverage;
            }
         }

         i.activeCoverageExposure = exposure;
         i.requiredReserve = Math.round(exposure * 0.1);
      }
   }

   public synchronized boolean registerCompany(String company, String jurisdiction, String reserveAccount) {
      if (company != null && !company.isBlank()) {
         ViceInsuranceState.Insurer i = new ViceInsuranceState.Insurer();
         i.company = company.toUpperCase(Locale.ROOT);
         i.jurisdiction = jurisdiction;
         i.reserveAccount = reserveAccount;
         i.registeredAt = Instant.now().toString();
         this.insurers.put(i.company, i);
         this.save();
         return true;
      } else {
         return false;
      }
   }

   public synchronized ViceInsuranceState.Policy offer(
      String insurer, String holderRef, String type, String target, long premium, long coverage, long deductible
   ) {
      if (!this.insurers.containsKey(insurer.toUpperCase(Locale.ROOT))) {
         return null;
      }

      ViceInsuranceState.Insurer ins = this.insurers.get(insurer.toUpperCase(Locale.ROOT));
      if (!this.reserveCapacityOk(ins, coverage)) {
         return null;
      }

      ViceInsuranceState.Policy p = new ViceInsuranceState.Policy();
      p.id = "POL-" + this.nextPolicy++;
      p.insurerCompany = insurer.toUpperCase(Locale.ROOT);
      p.holderRef = holderRef;
      p.type = type;
      p.target = target;
      p.premium = premium;
      p.coverage = coverage;
      p.deductible = deductible;
      p.status = "offered";
      p.createdAt = Instant.now().toString();
      p.nextPremiumDue = this.nextMonthlyDue();
      p.contractId = ViceContractState.INSTANCE
         .createObligation("insurance_policy", "Insurance policy " + p.id, "company:" + p.insurerCompany, holderRef, premium, "", type + " insurance")
         .id;
      this.policies.put(p.id, p);
      this.save();
      return p;
   }

   private boolean reserveCapacityOk(ViceInsuranceState.Insurer i, long additionalCoverage) {
      if (i == null) {
         return false;
      }

      MoneyState.Account a = MoneyState.INSTANCE.accounts.get(i.reserveAccount);
      if (a == null) {
         return false;
      }

      long projectedRequired = Math.round((i.activeCoverageExposure + Math.max(0L, additionalCoverage)) * 0.1);
      return a.balance >= projectedRequired;
   }

   private long nextMonthlyDue() {
      return System.currentTimeMillis() + 2592000000L;
   }

   public synchronized boolean accept(String id, String account) {
      ViceInsuranceState.Policy p = this.policies.get(id);
      if (p == null) {
         return false;
      }

      ViceInsuranceState.Insurer i = this.insurers.get(p.insurerCompany);
      if (i == null) {
         return false;
      }

      if (!MoneyState.INSTANCE.accounts.containsKey(account) || !MoneyState.INSTANCE.accounts.containsKey(i.reserveAccount)) {
         return false;
      }

      if (!this.reserveCapacityOk(i, p.coverage)) {
         return false;
      }

      if (p.premium > 0L
         && !MoneyState.INSTANCE
            .transferSystem(account, i.reserveAccount, p.premium, "Insurance premium " + id, id, "INSURANCE_PREMIUM", "INSURANCE_PREMIUM_IN")) {
         return false;
      }

      p.paymentAccount = account;
      p.status = "active";
      p.nextPremiumDue = this.nextMonthlyDue();
      if (p.contractId != null) {
         ViceContractState.Contract c = ViceContractState.INSTANCE.contracts.get(p.contractId);
         if (c != null) {
            c.metadata.put("payerAccount", account);
            c.metadata.put("payeeAccount", i.reserveAccount);
            c.recurringMinor = p.premium;
            c.nextDue = p.nextPremiumDue;
            c.currency = MoneyState.INSTANCE.accounts.get(i.reserveAccount) == null ? "" : MoneyState.INSTANCE.accounts.get(i.reserveAccount).currency;
         }

         ViceContractState.INSTANCE.setStatus(p.contractId, "active", "accepted");
      }

      this.save();
      return true;
   }

   public synchronized boolean cancel(String id) {
      ViceInsuranceState.Policy p = this.policies.get(id);
      if (p == null) {
         return false;
      }

      p.status = "cancelled";
      if (p.contractId != null) {
         ViceContractState.INSTANCE.setStatus(p.contractId, "cancelled", "policy cancelled");
      }

      this.save();
      return true;
   }

   public synchronized ViceInsuranceState.Claim fileClaim(String policyId, long amount, String reason) {
      ViceInsuranceState.Policy p = this.policies.get(policyId);
      if (p == null) {
         return null;
      }

      ViceInsuranceState.Claim c = new ViceInsuranceState.Claim();
      c.id = "CLM-" + this.nextClaim++;
      c.policyId = policyId;
      c.requestedAmount = amount;
      c.reason = reason;
      c.status = "filed";
      c.filedAt = Instant.now().toString();
      this.claims.put(c.id, c);
      this.save();
      return c;
   }

   public synchronized boolean approve(String id, long amount, String payoutAccount) {
      ViceInsuranceState.Claim c = this.claims.get(id);
      if (c == null) {
         return false;
      }

      c.approvedAmount = amount;
      c.payoutAccount = payoutAccount;
      c.status = "approved";
      this.save();
      return true;
   }

   public synchronized boolean pay(String id) {
      ViceInsuranceState.Claim c = this.claims.get(id);
      if (c != null && "approved".equalsIgnoreCase(c.status) && c.approvedAmount > 0L) {
         ViceInsuranceState.Policy p = this.policies.get(c.policyId);
         if (p != null && "active".equalsIgnoreCase(p.status)) {
            ViceInsuranceState.Insurer i = this.insurers.get(p.insurerCompany);
            if (i == null) {
               return false;
            }

            long payout = Math.min(c.approvedAmount, Math.max(0L, p.coverage - p.deductible));
            if (payout <= 0L) {
               return false;
            }

            boolean ok = MoneyState.INSTANCE
               .transferSystem(i.reserveAccount, c.payoutAccount, payout, "Insurance claim payout " + id, id, "INSURANCE_PAYOUT_OUT", "INSURANCE_PAYOUT");
            if (ok) {
               c.status = "paid";
               c.approvedAmount = payout;
               this.save();
            }

            return ok;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public synchronized int processPremiums() {
      int paid = 0;
      boolean changed = false;
      long now = System.currentTimeMillis();

      for (ViceInsuranceState.Policy p : this.policies.values()) {
         if (p != null && "active".equalsIgnoreCase(p.status) && p.premium > 0L && p.nextPremiumDue <= now) {
            ViceInsuranceState.Insurer i = this.insurers.get(p.insurerCompany);
            if (i != null && p.paymentAccount != null) {
               boolean ok = MoneyState.INSTANCE
                  .transferSystem(
                     p.paymentAccount, i.reserveAccount, p.premium, "Recurring insurance premium " + p.id, p.id, "INSURANCE_PREMIUM", "INSURANCE_PREMIUM_IN"
                  );
               if (ok) {
                  paid++;
                  p.nextPremiumDue = this.nextMonthlyDue();
                  if (p.contractId != null) {
                     ViceContractState.Contract c = ViceContractState.INSTANCE.contracts.get(p.contractId);
                     if (c != null) {
                        c.nextDue = p.nextPremiumDue;
                     }
                  }
               } else {
                  p.status = "suspended";
                  p.suspendedReason = "unpaid premium";
                  Map<String, String> meta = new LinkedHashMap<>();
                  meta.put("policyId", p.id);
                  meta.put("contractId", p.contractId == null ? "" : p.contractId);
                  ViceDebtState.INSTANCE
                     .issue(
                        p.holderRef,
                        "company:" + p.insurerCompany,
                        p.paymentAccount,
                        i.reserveAccount,
                        p.premium,
                        MoneyState.INSTANCE.accountCurrency(p.paymentAccount),
                        "insurance_premium",
                        p.id,
                        "",
                        "Unpaid insurance premium " + p.id,
                        meta
                     );
                  if (p.contractId != null) {
                     ViceContractState.INSTANCE.setStatus(p.contractId, "defaulted", p.suspendedReason + "; debt issued");
                  }
               }

               changed = true;
            } else {
               p.status = "suspended";
               p.suspendedReason = "missing payment setup";
               if (p.contractId != null) {
                  ViceContractState.INSTANCE.setStatus(p.contractId, "defaulted", p.suspendedReason);
               }

               changed = true;
            }
         }
      }

      if (changed) {
         this.save();
      }

      return paid;
   }

   public synchronized boolean reject(String id, String reason) {
      ViceInsuranceState.Claim c = this.claims.get(id);
      if (c == null) {
         return false;
      }

      c.status = "rejected";
      c.reason = reason;
      this.save();
      return true;
   }

   public String insurerInfo(String company) {
      ViceInsuranceState.Insurer i = this.insurers.get(company.toUpperCase(Locale.ROOT));
      if (i == null) {
         return "§cUnknown insurer.";
      }

      String cur = "";

      try {
         MoneyState.Account a = MoneyState.INSTANCE.accounts.get(i.reserveAccount);
         cur = a == null ? "" : a.currency;
      } catch (Throwable var5) {
      }

      return "§bInsurer §f"
         + i.company
         + "\n§7Jurisdiction: §f"
         + i.jurisdiction
         + "\n§7Reserve account: §f"
         + i.reserveAccount
         + "\n§7Exposure: §f"
         + MoneyState.formatAmount(i.activeCoverageExposure, cur)
         + "\n§7Required reserve: §f"
         + MoneyState.formatAmount(i.requiredReserve, cur);
   }

   public List<String> list(String q) {
      List<String> out = new ArrayList<>();

      for (ViceInsuranceState.Policy p : this.policies.values()) {
         if (q == null || q.isBlank() || p.holderRef.contains(q) || p.insurerCompany.equalsIgnoreCase(q)) {
            String cur = "";
            ViceInsuranceState.Insurer i = this.insurers.get(p.insurerCompany);
            if (i != null && MoneyState.INSTANCE.accounts.get(i.reserveAccount) != null) {
               cur = MoneyState.INSTANCE.accounts.get(i.reserveAccount).currency;
            }

            out.add(
               "§e"
                  + p.id
                  + " §f"
                  + p.type
                  + " §7holder §f"
                  + ViceOwnerRefService.display(p.holderRef)
                  + " §7coverage §f"
                  + MoneyState.formatAmount(p.coverage, cur)
                  + " §8"
                  + p.status
            );
         }
      }

      if (out.isEmpty()) {
         out.add("§7No insurance policies.");
      }

      return out;
   }

   public List<String> doctor() {
      List<String> out = new ArrayList<>();
      this.recomputeReserves();
      long broken = this.policies.values().stream().filter(p -> p.insurerCompany == null || !this.insurers.containsKey(p.insurerCompany)).count();
      long suspended = this.policies.values().stream().filter(p -> p != null && "suspended".equalsIgnoreCase(p.status)).count();
      long under = this.insurers.values().stream().filter(i -> {
         MoneyState.Account a = MoneyState.INSTANCE.accounts.get(i.reserveAccount);
         return a == null || a.balance < i.requiredReserve;
      }).count();
      out.add(
         (broken == 0L && under == 0L ? "§a" : "§e")
            + "Insurance checked: §f"
            + this.policies.size()
            + " §7broken insurer refs: §f"
            + broken
            + " §7suspended: §f"
            + suspended
            + " §7under-reserved insurers: §f"
            + under
      );
      return out;
   }

   public static class Claim {
      public String id;
      public String policyId;
      public String status;
      public String reason;
      public String payoutAccount;
      public String filedAt;
      public long requestedAmount;
      public long approvedAmount;
   }

   public static class Insurer {
      public String company;
      public String jurisdiction;
      public String reserveAccount;
      public String registeredAt;
      public long activeCoverageExposure;
      public long requiredReserve;
   }

   public static class Policy {
      public String id;
      public String insurerCompany;
      public String holderRef;
      public String type;
      public String target;
      public String status;
      public String paymentAccount;
      public String contractId;
      public String createdAt;
      public String suspendedReason;
      public long premium;
      public long coverage;
      public long deductible;
      public long nextPremiumDue;
   }
}
