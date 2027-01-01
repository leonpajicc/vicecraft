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

public final class ViceLoanV2State {
   public static final ViceLoanV2State INSTANCE = new ViceLoanV2State();
   private transient MinecraftServer server;
   public int schemaVersion = 7;
   public String savedByViceVersion = "0.7.2-beta";
   public String savedAt = "";
   public long nextRequest = 1L;
   public long nextOffer = 1L;
   public long nextLoan = 1L;
   public final Map<String, ViceLoanV2State.LoanRequest> requests = new LinkedHashMap<>();
   public final Map<String, ViceLoanV2State.LoanOffer> offers = new LinkedHashMap<>();
   public final Map<String, ViceLoanV2State.Loan> loans = new LinkedHashMap<>();

   public synchronized void attachServer(MinecraftServer s) {
      this.server = s;
      this.load(s);
   }

   private Path file(MinecraftServer s) {
      return ViceWorldStorage.file(s, "vice-core", "loans-v2.json");
   }

   private void load(MinecraftServer s) {
      Path f = this.file(s);
      if (Files.exists(f)) {
         ViceLoanV2State d = ViceAtomicStorage.readJson(f, ViceLoanV2State.class, null, "VICE Loans V2");
         if (d != null) {
            this.schemaVersion = Math.max(7, d.schemaVersion);
            this.nextRequest = Math.max(1L, d.nextRequest);
            this.nextOffer = Math.max(1L, d.nextOffer);
            this.nextLoan = Math.max(1L, d.nextLoan);
            this.requests.clear();
            if (d.requests != null) {
               this.requests.putAll(d.requests);
            }

            this.offers.clear();
            if (d.offers != null) {
               this.offers.putAll(d.offers);
            }

            this.loans.clear();
            if (d.loans != null) {
               this.loans.putAll(d.loans);
            }
         }
      }
   }

   public synchronized void save() {
      if (this.server != null) {
         this.savedAt = Instant.now().toString();
         this.savedByViceVersion = "0.7.2-beta";
         ViceAtomicStorage.writeJson(this.file(this.server), this, "VICE Loans V2");
      }
   }

   public synchronized ViceLoanV2State.LoanOffer offer(
      String bank,
      String borrowerKind,
      String borrowerId,
      long principal,
      String interval,
      long termCount,
      double interest,
      String repaymentAccount,
      String reason,
      String actorRef
   ) {
      String bankCode = bank == null ? "" : bank.toUpperCase(Locale.ROOT);
      MoneyState.Bank b = MoneyState.INSTANCE.banks.get(bankCode);
      if (b != null && principal > 0L && termCount > 0L && !(interest < 0.0)) {
         String borrowerRef = borrowerRef(borrowerKind, borrowerId);
         if (!ViceOwnerRefService.exists(borrowerRef)) {
            return null;
         }

         if (!accountOwnedBy(repaymentAccount, borrowerRef)) {
            return null;
         }

         long total = principal + (long)Math.ceil(principal * (interest / 100.0));
         ViceLoanV2State.LoanOffer o = new ViceLoanV2State.LoanOffer();
         o.id = "LOF-" + this.nextOffer++;
         o.borrowerRef = borrowerRef;
         o.lenderRef = "bank:" + bankCode;
         o.offeredByRef = actorRef;
         o.principal = principal;
         o.interval = normalizeInterval(interval);
         o.termCount = termCount;
         o.interestRate = interest;
         o.repaymentAccount = repaymentAccount;
         o.reason = clean(reason, "Loan offer");
         o.status = "pending";
         o.createdAt = Instant.now().toString();
         o.totalRepayable = total;
         o.installmentMinor = (long)Math.ceil((double)total / termCount);
         this.offers.put(o.id, o);
         this.save();
         return o;
      } else {
         return null;
      }
   }

   public synchronized ViceLoanV2State.LoanRequest request(
      String borrowerKind,
      String borrowerId,
      String bank,
      long principal,
      String interval,
      long termCount,
      String purpose,
      String payoutAccount,
      String actorRef
   ) {
      String bankCode = bank == null ? "" : bank.toUpperCase(Locale.ROOT);
      if (MoneyState.INSTANCE.banks.containsKey(bankCode) && principal > 0L && termCount > 0L) {
         String borrowerRef = borrowerRef(borrowerKind, borrowerId);
         if (ViceOwnerRefService.exists(borrowerRef) && accountOwnedBy(payoutAccount, borrowerRef)) {
            ViceLoanV2State.LoanRequest r = new ViceLoanV2State.LoanRequest();
            r.id = "LRQ-" + this.nextRequest++;
            r.borrowerRef = borrowerRef;
            r.lenderRef = "bank:" + bankCode;
            r.requestedByRef = actorRef;
            r.principal = principal;
            r.interval = normalizeInterval(interval);
            r.termCount = termCount;
            r.purpose = clean(purpose, "Loan request");
            r.payoutAccount = payoutAccount;
            r.status = "pending";
            r.createdAt = Instant.now().toString();
            this.requests.put(r.id, r);
            this.save();
            return r;
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   public synchronized ViceLoanV2State.LoanOffer approve(String requestId, String repaymentAccount, double interest, String actorRef) {
      ViceLoanV2State.LoanRequest r = this.requests.get(requestId);
      if (r == null || !"pending".equalsIgnoreCase(r.status)) {
         return null;
      }

      if (!accountOwnedBy(repaymentAccount, r.borrowerRef)) {
         return null;
      }

      String bank = id(r.lenderRef);
      long total = r.principal + (long)Math.ceil(r.principal * (interest / 100.0));
      ViceLoanV2State.LoanOffer o = new ViceLoanV2State.LoanOffer();
      o.id = "LOF-" + this.nextOffer++;
      o.borrowerRef = r.borrowerRef;
      o.lenderRef = r.lenderRef;
      o.offeredByRef = actorRef;
      o.payoutAccount = r.payoutAccount;
      o.repaymentAccount = repaymentAccount;
      o.principal = r.principal;
      o.interval = r.interval;
      o.termCount = r.termCount;
      o.interestRate = interest;
      o.reason = r.purpose;
      o.status = "pending";
      o.createdAt = Instant.now().toString();
      o.totalRepayable = total;
      o.installmentMinor = (long)Math.ceil((double)total / r.termCount);
      this.offers.put(o.id, o);
      r.status = "approved";
      this.save();
      return o;
   }

   public synchronized boolean reject(String requestId, String reason) {
      ViceLoanV2State.LoanRequest r = this.requests.get(requestId);
      if (r != null && "pending".equalsIgnoreCase(r.status)) {
         r.status = "rejected";
         r.rejectionReason = clean(reason, "Rejected");
         this.save();
         return true;
      } else {
         return false;
      }
   }

   public synchronized boolean decline(String offerId) {
      ViceLoanV2State.LoanOffer o = this.offers.get(offerId);
      if (o != null && "pending".equalsIgnoreCase(o.status)) {
         o.status = "declined";
         this.save();
         return true;
      } else {
         return false;
      }
   }

   public synchronized ViceLoanV2State.Loan accept(String offerId, String borrowerAccount, String actorRef) {
      ViceLoanV2State.LoanOffer o = this.offers.get(offerId);
      if (o == null || !"pending".equalsIgnoreCase(o.status)) {
         return null;
      }

      if (!accountOwnedBy(borrowerAccount, o.borrowerRef)) {
         return null;
      }

      if (o.repaymentAccount != null && !o.repaymentAccount.isBlank()) {
         String bankCode = id(o.lenderRef);
         MoneyState.Bank b = MoneyState.INSTANCE.banks.get(bankCode);
         if (b != null && b.treasuryAccount != null) {
            if (!MoneyState.INSTANCE
               .transferSystem(b.treasuryAccount, borrowerAccount, o.principal, "Loan payout " + offerId, offerId, "LOAN_PAYOUT_OUT", "LOAN_PROCEEDS")) {
               return null;
            }

            ViceLoanV2State.Loan l = new ViceLoanV2State.Loan();
            l.id = "LON-" + this.nextLoan++;
            l.offerId = offerId;
            l.borrowerRef = o.borrowerRef;
            l.lenderRef = o.lenderRef;
            l.requestedByRef = actorRef;
            l.approvedByRef = o.offeredByRef;
            l.payoutAccount = borrowerAccount;
            l.repaymentAccount = o.repaymentAccount;
            l.fundingAccount = b.treasuryAccount;
            l.interval = o.interval;
            l.principal = o.principal;
            l.termCount = o.termCount;
            l.interestRate = o.interestRate;
            l.installmentMinor = o.installmentMinor;
            l.totalRepayable = o.totalRepayable;
            l.remainingMinor = o.totalRepayable;
            l.status = "active";
            l.createdAt = Instant.now().toString();
            l.nextDueAt = Instant.ofEpochMilli(nextDueMillis(o.interval)).toString();
            l.contractId = ViceContractState.INSTANCE
               .createObligation(
                  "loan",
                  "Loan " + l.id,
                  o.lenderRef,
                  o.borrowerRef,
                  o.totalRepayable,
                  currencyOf(o.repaymentAccount),
                  o.repaymentAccount,
                  b.treasuryAccount,
                  o.reason
               )
               .id;
            ViceContractState.Contract ctr = ViceContractState.INSTANCE.contracts.get(l.contractId);
            if (ctr != null) {
               ctr.recurringMinor = l.installmentMinor;
               ctr.nextDue = System.currentTimeMillis() + intervalMillis(l.interval);
               ctr.metadata.put("loanId", l.id);
               ctr.metadata.put("interval", l.interval);
               ctr.metadata.put("remainingMinor", Long.toString(l.remainingMinor));
            }

            ViceContractState.INSTANCE.setStatus(l.contractId, "active", "loan accepted");
            this.loans.put(l.id, l);
            o.status = "accepted";
            o.loanId = l.id;
            this.save();
            return l;
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   public synchronized boolean pay(String loanId, String fromAccount, long amount) {
      ViceLoanV2State.Loan l = this.loans.get(loanId);
      if (l == null || !"active".equalsIgnoreCase(l.status) || amount <= 0L) {
         return false;
      }

      if (!accountOwnedBy(fromAccount, l.borrowerRef)) {
         return false;
      }

      long pay = Math.min(amount, l.remainingMinor);
      if (!MoneyState.INSTANCE.transferSystem(fromAccount, l.repaymentAccount, pay, "Loan repayment " + loanId, loanId, "LOAN_REPAYMENT", "LOAN_REPAYMENT_IN")) {
         return false;
      }

      l.paidMinor += pay;
      l.remainingMinor = Math.max(0L, l.remainingMinor - pay);
      if (l.remainingMinor <= 0L) {
         l.status = "fulfilled";
         if (l.contractId != null) {
            ViceContractState.INSTANCE.setStatus(l.contractId, "fulfilled", "loan paid");
         }
      }

      this.save();
      return true;
   }

   public synchronized int processDue() {
      int paid = 0;
      boolean changed = false;
      long now = System.currentTimeMillis();

      for (ViceLoanV2State.Loan l : this.loans.values()) {
         if (l != null && "active".equalsIgnoreCase(l.status) && l.remainingMinor > 0L) {
            long due = parseDue(l.nextDueAt);
            if (due <= now) {
               long amount = Math.min(l.installmentMinor <= 0L ? l.remainingMinor : l.installmentMinor, l.remainingMinor);
               if (MoneyState.INSTANCE
                  .transferSystem(l.repaymentAccount, l.fundingAccount, amount, "Scheduled loan repayment " + l.id, l.id, "LOAN_REPAYMENT", "LOAN_REPAYMENT_IN")
                  )
                {
                  l.paidMinor += amount;
                  l.remainingMinor = Math.max(0L, l.remainingMinor - amount);
                  paid++;
                  l.nextDueAt = Instant.ofEpochMilli(now + intervalMillis(l.interval)).toString();
                  changed = true;
                  if (l.contractId != null) {
                     ViceContractState.Contract c = ViceContractState.INSTANCE.contracts.get(l.contractId);
                     if (c != null) {
                        c.nextDue = now + intervalMillis(l.interval);
                        c.metadata.put("remainingMinor", Long.toString(l.remainingMinor));
                     }
                  }

                  if (l.remainingMinor <= 0L) {
                     l.status = "fulfilled";
                     if (l.contractId != null) {
                        ViceContractState.INSTANCE.setStatus(l.contractId, "fulfilled", "loan paid by scheduler");
                     }
                  }
               } else {
                  Map<String, String> meta = new LinkedHashMap<>();
                  meta.put("loanId", l.id);
                  meta.put("contractId", l.contractId == null ? "" : l.contractId);
                  meta.put("missedInstallment", Long.toString(amount));
                  ViceDebtState.INSTANCE
                     .issue(
                        l.borrowerRef,
                        l.lenderRef,
                        l.repaymentAccount,
                        l.fundingAccount,
                        amount,
                        currencyOf(l.repaymentAccount),
                        "loan_repayment",
                        l.id,
                        "",
                        "Missed scheduled loan repayment " + l.id,
                        meta
                     );
                  if (l.contractId != null) {
                     ViceContractState.INSTANCE.setStatus(l.contractId, "defaulted", "scheduled repayment failed; debt issued");
                  }

                  l.status = "defaulted";
                  changed = true;
               }
            }
         }
      }

      if (paid > 0 || changed) {
         this.save();
      }

      return paid;
   }

   private static long parseDue(String s) {
      try {
         return Instant.parse(s).toEpochMilli();
      } catch (Exception e) {
         return 0L;
      }
   }

   public synchronized int migrateLegacyMoneyLoans() {
      int migrated = 0;

      for (MoneyState.LoanOffer old : MoneyState.INSTANCE.loanOffers.values()) {
         if (old != null && old.id != null) {
            boolean exists = this.offers.containsKey("LOF-MIG-" + old.id);
            if (!exists) {
               ViceLoanV2State.LoanOffer o = new ViceLoanV2State.LoanOffer();
               o.id = "LOF-MIG-" + old.id;
               o.borrowerRef = old.player != null && !old.player.startsWith("player:") ? "player:" + old.player : old.player;
               o.lenderRef = "bank:" + safeUpper(old.bank);
               o.offeredByRef = old.createdBy != null && !old.createdBy.startsWith("player:") ? "player:" + old.createdBy : old.createdBy;
               o.principal = old.principal;
               o.interval = "monthly";
               o.termCount = old.months;
               o.interestRate = old.interestRate;
               o.repaymentAccount = old.repaymentAccount;
               o.reason = old.reason;
               o.status = old.status == null ? "pending" : old.status.toLowerCase(Locale.ROOT);
               o.createdAt = old.createdAt <= 0L ? Instant.now().toString() : Instant.ofEpochMilli(old.createdAt).toString();
               o.totalRepayable = old.totalRepayable;
               o.installmentMinor = old.monthlyPayment;
               o.payoutAccount = "";
               this.offers.putIfAbsent(o.id, o);
               migrated++;
            }
         }
      }

      for (MoneyState.LoanContract old : MoneyState.INSTANCE.loans.values()) {
         if (old != null && old.id != null && !this.loans.containsKey("LON-MIG-" + old.id)) {
            ViceLoanV2State.Loan l = new ViceLoanV2State.Loan();
            l.id = "LON-MIG-" + old.id;
            l.offerId = old.offerId == null ? "" : "LOF-MIG-" + old.offerId;
            l.borrowerRef = old.player != null && !old.player.startsWith("player:") ? "player:" + old.player : old.player;
            l.lenderRef = "bank:" + safeUpper(old.bank);
            l.requestedByRef = l.borrowerRef;
            l.approvedByRef = l.lenderRef;
            l.payoutAccount = old.borrowerAccount;
            l.repaymentAccount = old.repaymentAccount;
            MoneyState.Bank b = MoneyState.INSTANCE.banks.get(safeUpper(old.bank));
            l.fundingAccount = b == null ? "" : b.treasuryAccount;
            l.interval = "monthly";
            l.principal = old.principal;
            l.termCount = old.months;
            l.interestRate = old.interestRate;
            l.installmentMinor = old.monthlyPayment;
            l.totalRepayable = old.totalRepayable;
            l.paidMinor = old.paid;
            l.remainingMinor = old.remaining;
            l.status = old.status == null ? "active" : old.status.toLowerCase(Locale.ROOT);
            l.createdAt = old.startedAt <= 0L ? Instant.now().toString() : Instant.ofEpochMilli(old.startedAt).toString();
            l.nextDueAt = old.nextDue <= 0L ? Instant.now().toString() : Instant.ofEpochMilli(old.nextDue).toString();
            l.mandateId = old.mandateId;
            String cur = currencyOf(l.repaymentAccount);
            ViceContractState.Contract ctr = ViceContractState.INSTANCE
               .createRecurring(
                  "loan",
                  "Migrated loan " + old.id,
                  l.lenderRef,
                  l.borrowerRef,
                  l.totalRepayable,
                  l.installmentMinor,
                  cur,
                  l.repaymentAccount,
                  l.fundingAccount,
                  "monthly",
                  "Migrated beta loan"
               );
            l.contractId = ctr.id;
            ViceContractState.INSTANCE.setStatus(ctr.id, "active", "legacy loan migrated");
            this.loans.put(l.id, l);
            migrated++;
         }
      }

      if (migrated > 0) {
         this.save();
      }

      return migrated;
   }

   public List<String> list(String filter) {
      List<String> out = new ArrayList<>();
      String f = filter == null ? "" : filter;

      for (ViceLoanV2State.LoanOffer o : this.offers.values()) {
         if (matches(o.borrowerRef, o.lenderRef, o.id, f)) {
            out.add(
               "§eOFFER "
                  + o.id
                  + " §7borrower §f"
                  + disp(o.borrowerRef)
                  + " §7amount §f"
                  + MoneyState.formatAmount(o.principal, currencyOf(o.repaymentAccount))
                  + " §7"
                  + o.interval
                  + " x"
                  + o.termCount
                  + " §8"
                  + o.status
            );
         }
      }

      for (ViceLoanV2State.LoanRequest r : this.requests.values()) {
         if (matches(r.borrowerRef, r.lenderRef, r.id, f)) {
            out.add(
               "§dREQUEST "
                  + r.id
                  + " §7borrower §f"
                  + disp(r.borrowerRef)
                  + " §7amount §f"
                  + MoneyState.formatAmountPlain(r.principal)
                  + " §7"
                  + r.interval
                  + " x"
                  + r.termCount
                  + " §8"
                  + r.status
            );
         }
      }

      for (ViceLoanV2State.Loan l : this.loans.values()) {
         if (matches(l.borrowerRef, l.lenderRef, l.id, f)) {
            out.add(
               "§bLOAN "
                  + l.id
                  + " §7borrower §f"
                  + disp(l.borrowerRef)
                  + " §7remaining §f"
                  + MoneyState.formatAmount(l.remainingMinor, currencyOf(l.repaymentAccount))
                  + " §8"
                  + l.status
            );
         }
      }

      if (out.isEmpty()) {
         out.add("§7No beta 0.7 loans.");
      }

      return out;
   }

   public String view(String id) {
      ViceLoanV2State.Loan l = this.loans.get(id);
      if (l != null) {
         return "§bLoan §f"
            + l.id
            + "\n§7Borrower: §f"
            + disp(l.borrowerRef)
            + "\n§7Lender: §f"
            + disp(l.lenderRef)
            + "\n§7Principal: §f"
            + MoneyState.formatAmount(l.principal, currencyOf(l.repaymentAccount))
            + "\n§7Total: §f"
            + MoneyState.formatAmount(l.totalRepayable, currencyOf(l.repaymentAccount))
            + "\n§7Remaining: §f"
            + MoneyState.formatAmount(l.remainingMinor, currencyOf(l.repaymentAccount))
            + "\n§7Interval: §f"
            + l.interval
            + " x"
            + l.termCount
            + "\n§7Contract: §f"
            + l.contractId
            + "\n§7Status: §f"
            + l.status;
      }

      ViceLoanV2State.LoanOffer o = this.offers.get(id);
      if (o != null) {
         return "§eLoan Offer §f"
            + o.id
            + "\n§7Borrower: §f"
            + disp(o.borrowerRef)
            + "\n§7Lender: §f"
            + disp(o.lenderRef)
            + "\n§7Amount: §f"
            + MoneyState.formatAmount(o.principal, currencyOf(o.repaymentAccount))
            + "\n§7Installment: §f"
            + MoneyState.formatAmount(o.installmentMinor, currencyOf(o.repaymentAccount))
            + "\n§7Status: §f"
            + o.status;
      }

      ViceLoanV2State.LoanRequest r = this.requests.get(id);
      return r != null
         ? "§dLoan Request §f"
            + r.id
            + "\n§7Borrower: §f"
            + disp(r.borrowerRef)
            + "\n§7Bank: §f"
            + disp(r.lenderRef)
            + "\n§7Amount: §f"
            + MoneyState.formatAmountPlain(r.principal)
            + "\n§7Purpose: §f"
            + r.purpose
            + "\n§7Status: §f"
            + r.status
         : "§cUnknown loan/request/offer.";
   }

   public List<String> doctor() {
      List<String> out = new ArrayList<>();
      long bad = 0L;

      for (ViceLoanV2State.Loan l : this.loans.values()) {
         if (!MoneyState.INSTANCE.accounts.containsKey(l.payoutAccount)
            || !MoneyState.INSTANCE.accounts.containsKey(l.repaymentAccount)
            || !MoneyState.INSTANCE.accounts.containsKey(l.fundingAccount)) {
            bad++;
         }
      }

      out.add((bad == 0L ? "§a" : "§c") + "Loans V2 checked: §f" + this.loans.size() + " §7bad account refs: §f" + bad);
      return out;
   }

   private static boolean matches(String a, String b, String id, String f) {
      return f != null && !f.isBlank()
         ? id.equalsIgnoreCase(f)
            || a.equalsIgnoreCase(f)
            || b.equalsIgnoreCase(f)
            || a.toLowerCase(Locale.ROOT).contains(f.toLowerCase(Locale.ROOT))
            || b.toLowerCase(Locale.ROOT).contains(f.toLowerCase(Locale.ROOT))
         : true;
   }

   private static String borrowerRef(String kind, String id) {
      String k = kind == null ? "player" : kind.toLowerCase(Locale.ROOT);
      if ("company".equals(k)) {
         String key = MoneyState.INSTANCE.canonicalCompanyKey(id);
         return "company:" + (key == null ? (id == null ? "" : id.toUpperCase(Locale.ROOT)) : key);
      } else {
         return id != null && id.startsWith("player:") ? id : "player:" + id;
      }
   }

   private static boolean accountOwnedBy(String account, String ref) {
      if (account == null || ref == null) {
         return false;
      }

      if (MoneyState.INSTANCE.accountOwnedBy(account, ref)) {
         return true;
      }

      MoneyState.Account a = MoneyState.INSTANCE.accounts.get(account);
      if (a == null) {
         return false;
      }

      String r = ViceOwnerRefService.normalize(ref);
      String owner = ViceOwnerRefService.normalize(a.owner);
      return r.equalsIgnoreCase(owner);
   }

   private static String currencyOf(String account) {
      MoneyState.Account a = MoneyState.INSTANCE.accounts.get(account);
      return a == null ? "" : a.currency;
   }

   private static String disp(String ref) {
      return ViceOwnerRefService.display(ref);
   }

   private static String id(String ref) {
      int i = ref == null ? -1 : ref.indexOf(58);
      return i < 0 ? ref : ref.substring(i + 1).toUpperCase(Locale.ROOT);
   }

   public static String normalizeInterval(String in) {
      String s = in == null ? "monthly" : in.toLowerCase(Locale.ROOT);

      return switch (s) {
         case "hourly", "daily", "weekly", "monthly" -> s;
         default -> "monthly";
      };
   }

   private static long nextDueMillis(String interval) {
      return System.currentTimeMillis() + intervalMillis(interval);
   }

   public static long intervalMillis(String interval) {
      return switch (normalizeInterval(interval)) {
         case "hourly" -> 3600000L;
         case "daily" -> 86400000L;
         case "weekly" -> 604800000L;
         default -> 2592000000L;
      };
   }

   private static String safeUpper(String s) {
      return s == null ? "" : s.toUpperCase(Locale.ROOT);
   }

   private static String clean(String s, String fallback) {
      String v = s == null ? "" : s.replaceAll("[\\p{Cntrl}§]", "").trim();
      return v.isBlank() ? fallback : (v.length() > 160 ? v.substring(0, 160) : v);
   }

   public static class Loan {
      public String id;
      public String offerId;
      public String requestId;
      public String borrowerRef;
      public String lenderRef;
      public String requestedByRef;
      public String approvedByRef;
      public String payoutAccount;
      public String repaymentAccount;
      public String fundingAccount;
      public String interval;
      public String status;
      public String contractId;
      public String mandateId;
      public String createdAt;
      public String nextDueAt;
      public long principal;
      public long termCount;
      public long installmentMinor;
      public long totalRepayable;
      public long paidMinor;
      public long remainingMinor;
      public double interestRate;
   }

   public static class LoanOffer {
      public String id;
      public String borrowerRef;
      public String lenderRef;
      public String offeredByRef;
      public String payoutAccount;
      public String repaymentAccount;
      public String reason;
      public String interval;
      public String status;
      public String createdAt;
      public String loanId;
      public long principal;
      public long termCount;
      public long installmentMinor;
      public long totalRepayable;
      public double interestRate;
   }

   public static class LoanRequest {
      public String id;
      public String borrowerRef;
      public String lenderRef;
      public String requestedByRef;
      public String payoutAccount;
      public String purpose;
      public String interval;
      public String status;
      public String createdAt;
      public String rejectionReason;
      public long principal;
      public long termCount;
      public double interestRate;
   }
}
