package com.leon.vicecore.beta;

import com.leon.vicecore.api.ViceNotificationService;
import com.leon.vicecore.api.ViceOwnerRefService;
import com.leon.vicecore.storage.ViceAtomicStorage;
import com.leon.vicecore.storage.ViceWorldStorage;
import com.leon.viceeconomy.data.MoneyState;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.Map.Entry;
import net.minecraft.server.MinecraftServer;

public final class ViceDebtState {
   public static final ViceDebtState INSTANCE = new ViceDebtState();
   private transient MinecraftServer server;
   public int schemaVersion = 1;
   public String savedByViceVersion = "0.7.2-beta";
   public String savedAt = "";
   public long nextDebt = 1L;
   public final Map<String, ViceDebtState.DebtRecord> debts = new LinkedHashMap<>();

   public synchronized void attachServer(MinecraftServer s) {
      this.server = s;
      this.load(s);
   }

   private Path file(MinecraftServer s) {
      return ViceWorldStorage.file(s, "vice-core", "debts.json");
   }

   private void load(MinecraftServer s) {
      Path f = this.file(s);
      if (Files.exists(f)) {
         ViceDebtState d = ViceAtomicStorage.readJson(f, ViceDebtState.class, null, "VICE Debt");
         if (d != null) {
            this.schemaVersion = Math.max(1, d.schemaVersion);
            this.nextDebt = Math.max(1L, d.nextDebt);
            this.debts.clear();
            if (d.debts != null) {
               this.debts.putAll(d.debts);
            }

            for (ViceDebtState.DebtRecord r : this.debts.values()) {
               this.ensure(r);
            }
         }
      }
   }

   public synchronized void save() {
      if (this.server != null) {
         this.savedAt = Instant.now().toString();
         this.savedByViceVersion = "0.7.2-beta";
         ViceAtomicStorage.writeJson(this.file(this.server), this, "VICE Debt");
      }
   }

   public synchronized ViceDebtState.DebtRecord issue(
      String debtorRef,
      String creditorRef,
      String debtorAccount,
      String creditorAccount,
      long amountMinor,
      String currency,
      String sourceSystem,
      String sourceRef,
      String receiptId,
      String reason,
      Map<String, String> metadata
   ) {
      if (amountMinor <= 0L) {
         return null;
      }

      ViceDebtState.DebtRecord r = new ViceDebtState.DebtRecord();
      r.id = "DEBT-" + this.nextDebt++;
      r.debtorRef = ViceOwnerRefService.normalize(debtorRef);
      r.creditorRef = ViceOwnerRefService.normalize(creditorRef);
      r.debtorAccount = safe(debtorAccount);
      r.creditorAccount = safe(creditorAccount);
      r.currency = safe(currency);
      r.sourceSystem = clean(sourceSystem, "VICE");
      r.sourceRef = clean(sourceRef, "");
      r.receiptId = safe(receiptId);
      r.reason = clean(reason, "Debt issued");
      r.status = "open";
      long now = System.currentTimeMillis();
      r.createdAt = Instant.ofEpochMilli(now).toString();
      r.dueAt = Instant.ofEpochMilli(now + 604800000L).toString();
      r.nextReminderAt = Instant.ofEpochMilli(now + 86400000L).toString();
      r.principalMinor = amountMinor;
      r.outstandingMinor = amountMinor;
      r.metadata = metadata == null ? new LinkedHashMap<>() : new LinkedHashMap<>(metadata);
      this.debts.put(r.id, r);
      this.notifyDebtor(
         r,
         "Debt issued",
         "A new debt has been issued: "
            + r.id
            + "\nAmount: "
            + MoneyState.formatAmount(r.outstandingMinor, r.currency)
            + "\nCreditor: "
            + ViceOwnerRefService.display(r.creditorRef)
            + "\nReason: "
            + r.reason
            + "\nPay: /debt pay "
            + r.id
            + " "
            + r.debtorAccount
            + " <amount>"
      );
      this.save();
      return r;
   }

   public synchronized boolean pay(String debtId, String fromAccount, long amountMinor) {
      return !this.payAndDescribe(debtId, fromAccount, amountMinor).startsWith("§c");
   }

   public synchronized String payAndDescribe(String debtId, String fromAccount, long amountMinor) {
      ViceDebtState.DebtRecord r = this.debts.get(debtId);
      if (r == null) {
         return "§cUnknown debt: §f" + debtId + "§c. Use §f/debt list mine§c.";
      }

      this.ensure(r);
      if (!this.isActive(r)) {
         return "§cDebt is not payable because its status is §f" + r.status + "§c.";
      }

      if (amountMinor <= 0L) {
         return "§cPayment amount must be greater than zero.";
      }

      MoneyState.Account debtor = MoneyState.INSTANCE.accounts.get(fromAccount);
      if (debtor == null) {
         return "§cPayment account does not exist: §f" + fromAccount;
      }

      if (!MoneyState.INSTANCE.accountOwnedBy(fromAccount, r.debtorRef)) {
         String accountOwner = MoneyState.INSTANCE.accountOwnerRef(fromAccount);
         return "§cAccount §f"
            + fromAccount
            + " §cis not owned by this debt's debtor.\n§7Debt debtor: §f"
            + ViceOwnerRefService.display(r.debtorRef)
            + " §8("
            + MoneyState.INSTANCE.normalizeOwnerRef(r.debtorRef)
            + ")\n§7Account owner: §f"
            + MoneyState.INSTANCE.ownerDisplayForRef(accountOwner)
            + " §8("
            + accountOwner
            + ")\n§7This check now accepts canonical aliases such as company command id, company core id, player UUID and player:<uuid>.";
      }

      MoneyState.Account creditor = MoneyState.INSTANCE.accounts.get(r.creditorAccount);
      if (creditor == null) {
         return "§cCreditor account does not exist anymore: §f" + r.creditorAccount;
      }

      if (debtor.frozen) {
         return "§cPayment account is frozen: §f" + fromAccount;
      }

      if (creditor.frozen) {
         return "§cCreditor account is frozen: §f" + r.creditorAccount;
      }

      if (Objects.equals(debtor.currency, creditor.currency) && Objects.equals(debtor.currency, r.currency)) {
         long requested = Math.min(amountMinor, r.outstandingMinor);
         long available = Math.max(0L, debtor.balance);
         long pay = Math.min(requested, available);
         if (pay <= 0L) {
            return "§cNo funds available for partial payment. Account balance: §f"
               + MoneyState.formatAmount(debtor.balance, debtor.currency)
               + "§c. Outstanding: §f"
               + MoneyState.formatAmount(r.outstandingMinor, r.currency);
         } else if (!MoneyState.INSTANCE.transferSystem(fromAccount, r.creditorAccount, pay, "Debt payment " + r.id, r.id, "DEBT_PAYMENT", "DEBT_PAYMENT_IN")) {
            return "§cDebt payment transfer failed. Check account state and currency.";
         } else {
            r.paidMinor += pay;
            r.outstandingMinor = Math.max(0L, r.outstandingMinor - pay);
            String paidText = MoneyState.formatAmount(pay, r.currency);
            if (r.outstandingMinor <= 0L) {
               r.status = "paid";
               this.notifyCreditor(r, "Debt paid", r.id + " has been fully paid by " + ViceOwnerRefService.display(r.debtorRef) + ".");
               this.notifyDebtor(r, "Debt fully paid", r.id + " has been fully paid. Final payment: " + paidText);
               this.save();
               return "§aDebt fully paid. Payment: §f" + paidText + "§a. Total paid: §f" + MoneyState.formatAmount(r.paidMinor, r.currency);
            } else {
               r.status = "partially_paid";
               this.notifyDebtor(
                  r,
                  "Debt payment received",
                  "Payment received for " + r.id + ". Paid: " + paidText + ". Remaining: " + MoneyState.formatAmount(r.outstandingMinor, r.currency)
               );
               this.notifyCreditor(
                  r,
                  "Debt partial payment",
                  r.id
                     + " received "
                     + paidText
                     + " from "
                     + ViceOwnerRefService.display(r.debtorRef)
                     + ". Remaining: "
                     + MoneyState.formatAmount(r.outstandingMinor, r.currency)
               );
               this.save();
               String prefix = pay < requested ? "§ePartial debt payment transferred from available funds. " : "§aPartial debt payment transferred. ";
               return prefix
                  + "Paid: §f"
                  + paidText
                  + " §7/ Remaining: §f"
                  + MoneyState.formatAmount(r.outstandingMinor, r.currency)
                  + " §7/ Total paid: §f"
                  + MoneyState.formatAmount(r.paidMinor, r.currency);
            }
         }
      } else {
         return "§cCurrency mismatch. Debt is §f"
            + r.currency
            + "§c, payment account is §f"
            + debtor.currency
            + "§c, creditor account is §f"
            + creditor.currency
            + "§c.";
      }
   }

   public synchronized int processDue() {
      int touched = 0;
      long now = System.currentTimeMillis();

      for (ViceDebtState.DebtRecord r : this.debts.values()) {
         this.ensure(r);
         if (this.isActive(r)) {
            long reminderAt = parseMillis(r.nextReminderAt, 0L);
            if (reminderAt > 0L && reminderAt <= now) {
               r.reminderCount++;
               r.lastReminderAt = Instant.ofEpochMilli(now).toString();
               r.nextReminderAt = Instant.ofEpochMilli(now + Math.max(1, Math.min(7, r.reminderCount)) * 86400000L).toString();
               this.notifyDebtor(
                  r,
                  "Debt reminder",
                  r.id
                     + " is still unpaid. Outstanding: "
                     + MoneyState.formatAmount(r.outstandingMinor, r.currency)
                     + "\nReason: "
                     + r.reason
                     + "\nPay: /debt pay "
                     + r.id
                     + " "
                     + r.debtorAccount
                     + " <amount>"
               );
               touched++;
            }

            long due = parseMillis(r.dueAt, 0L);
            if (due > 0L && due <= now && ("open".equalsIgnoreCase(r.status) || "partially_paid".equalsIgnoreCase(r.status))) {
               r.status = "overdue";
               this.notifyDebtor(r, "Debt overdue", r.id + " is now overdue. Outstanding: " + MoneyState.formatAmount(r.outstandingMinor, r.currency));
               this.notifyCreditor(r, "Debt overdue", r.id + " owed by " + ViceOwnerRefService.display(r.debtorRef) + " is now overdue.");
               touched++;
            }

            if (due > 0L && now - due > 2592000000L && !r.justiceEscalationReady) {
               r.justiceEscalationReady = true;
               r.bankruptcyFlaggedAt = Instant.ofEpochMilli(now).toString();
               this.notifyDebtor(r, "Debt escalation warning", r.id + " is more than 30 days overdue and is ready for Justice/bankruptcy escalation.");
               this.notifyCreditor(r, "Debt ready for escalation", r.id + " is ready for Justice/bankruptcy escalation.");
               touched++;
            }
         }
      }

      if (touched > 0) {
         this.save();
      }

      return touched;
   }

   public synchronized List<String> list(String filterRef) {
      String f = ViceOwnerRefService.normalize(filterRef == null ? "" : filterRef);
      List<String> out = new ArrayList<>();

      for (ViceDebtState.DebtRecord r : this.debts.values()) {
         this.ensure(r);
         if (f.isBlank() || r.debtorRef.equalsIgnoreCase(f) || r.creditorRef.equalsIgnoreCase(f) || r.id.equalsIgnoreCase(filterRef)) {
            out.add(this.line(r));
         }
      }

      if (out.isEmpty()) {
         out.add("§7No debts found.");
      }

      return out;
   }

   public synchronized String view(String id) {
      ViceDebtState.DebtRecord r = this.debts.get(id);
      if (r == null) {
         return "§cUnknown debt. Use §f/debt list mine§c.";
      }

      this.ensure(r);
      return "§cDebt §f"
         + r.id
         + "\n§7Debtor: §f"
         + ViceOwnerRefService.display(r.debtorRef)
         + "\n§7Creditor: §f"
         + ViceOwnerRefService.display(r.creditorRef)
         + "\n§7Outstanding: §f"
         + MoneyState.formatAmount(r.outstandingMinor, r.currency)
         + "\n§7Original: §f"
         + MoneyState.formatAmount(r.principalMinor, r.currency)
         + "\n§7Paid: §f"
         + MoneyState.formatAmount(r.paidMinor, r.currency)
         + "\n§7Status: §f"
         + r.status
         + "\n§7Due: §f"
         + r.dueAt
         + "\n§7Receipt: §f"
         + (r.receiptId != null && !r.receiptId.isBlank() ? r.receiptId : "none")
         + "\n§7Reason: §f"
         + r.reason
         + (r.justiceEscalationReady ? "\n§cReady for Justice/bankruptcy escalation." : "");
   }

   public synchronized long outstandingFor(String ownerRef) {
      String o = ViceOwnerRefService.normalize(ownerRef);
      long total = 0L;

      for (ViceDebtState.DebtRecord r : this.debts.values()) {
         if (this.isActive(r) && o.equalsIgnoreCase(r.debtorRef)) {
            total += Math.max(0L, r.outstandingMinor);
         }
      }

      return total;
   }

   public synchronized List<String> publicTotal(String ownerRef) {
      String o = ViceOwnerRefService.normalize(ownerRef);
      List<ViceDebtState.DebtRecord> rows = new ArrayList<>();

      for (ViceDebtState.DebtRecord r : this.debts.values()) {
         this.ensure(r);
         if (o.equalsIgnoreCase(r.debtorRef)) {
            rows.add(r);
         }
      }

      rows.sort(Comparator.<ViceDebtState.DebtRecord, Integer>comparing(rx -> this.isActive(rx) ? 0 : 1).thenComparing(rx -> rx.id == null ? "" : rx.id));
      Map<String, long[]> byCurrency = new TreeMap<>();
      int active = 0;
      int overdue = 0;
      int partial = 0;
      int paid = 0;
      int justice = 0;
      long debtCount = rows.size();

      for (ViceDebtState.DebtRecord r : rows) {
         String cur = r.currency != null && !r.currency.isBlank() ? r.currency : "???";
         long[] a = byCurrency.computeIfAbsent(cur, k -> new long[3]);
         a[0] += Math.max(0L, r.principalMinor);
         a[1] += Math.max(0L, r.paidMinor);
         if (this.isActive(r)) {
            a[2] += Math.max(0L, r.outstandingMinor);
         }

         String st = r.status == null ? "open" : r.status.toLowerCase(Locale.ROOT);
         if (this.isActive(r)) {
            active++;
         }

         if ("overdue".equals(st)) {
            overdue++;
         }

         if ("partially_paid".equals(st)) {
            partial++;
         }

         if ("paid".equals(st)) {
            paid++;
         }

         if (r.justiceEscalationReady) {
            justice++;
         }
      }

      List<String> out = new ArrayList<>();
      out.add("§bPublic debt exposure for §f" + ViceOwnerRefService.display(o) + " §8(" + o + ")");
      if (rows.isEmpty()) {
         out.add("§aNo debt records found for this entity.");
         return out;
      }

      out.add(
         "§7Records: §f"
            + debtCount
            + " §7active/open: §f"
            + active
            + " §7partial: §f"
            + partial
            + " §7overdue: §f"
            + overdue
            + " §7paid historical: §f"
            + paid
            + (justice > 0 ? " §cjustice-ready: §f" + justice : "")
      );
      out.add("§7Totals by currency:");

      for (Entry<String, long[]> e : byCurrency.entrySet()) {
         String cur = e.getKey();
         long[] a = e.getValue();
         out.add(
            "§8- §7Original: §f"
               + MoneyState.formatAmount(a[0], cur)
               + " §7/ Paid: §f"
               + MoneyState.formatAmount(a[1], cur)
               + " §7/ Outstanding active: §f"
               + MoneyState.formatAmount(a[2], cur)
         );
      }

      out.add("§7Active debt lines:");
      int shown = 0;

      for (ViceDebtState.DebtRecord r : rows) {
         if (this.isActive(r)) {
            out.add(
               "§8- §f"
                  + r.id
                  + " §7owed to §f"
                  + ViceOwnerRefService.display(r.creditorRef)
                  + " §7outstanding §f"
                  + MoneyState.formatAmount(r.outstandingMinor, r.currency)
                  + " §8"
                  + r.status
                  + (r.justiceEscalationReady ? " §cJustice-ready" : "")
            );
            if (++shown >= 12) {
               long more = rows.stream().filter(this::isActive).count() - shown;
               if (more > 0L) {
                  out.add("§8... and " + more + " more active debt line(s). Use /debt list ... or /debt view <id> for details.");
               }
               break;
            }
         }
      }

      out.add("§8This is public exposure data. Use /debt view <debtId> for line-level details.");
      return out;
   }

   public synchronized boolean hasOverdueDebt(String ownerRef) {
      String o = ViceOwnerRefService.normalize(ownerRef);

      for (ViceDebtState.DebtRecord r : this.debts.values()) {
         if (this.isActive(r) && o.equalsIgnoreCase(r.debtorRef) && ("overdue".equalsIgnoreCase(r.status) || r.justiceEscalationReady)) {
            return true;
         }
      }

      return false;
   }

   public synchronized List<String> doctor() {
      long active = this.debts.values().stream().filter(this::isActive).count();
      long overdue = this.debts.values().stream().filter(r -> "overdue".equalsIgnoreCase(r.status)).count();
      long escalation = this.debts.values().stream().filter(r -> r.justiceEscalationReady).count();
      return List.of("§bDebt ledger: §f" + this.debts.size() + " §7active §f" + active + " §7overdue §f" + overdue + " §7justice-ready §f" + escalation);
   }

   private String line(ViceDebtState.DebtRecord r) {
      return ("paid".equalsIgnoreCase(r.status) ? "§a" : ("overdue".equalsIgnoreCase(r.status) ? "§c" : "§e"))
         + r.id
         + " §7debtor §f"
         + ViceOwnerRefService.display(r.debtorRef)
         + " §7creditor §f"
         + ViceOwnerRefService.display(r.creditorRef)
         + " §7outstanding §f"
         + MoneyState.formatAmount(r.outstandingMinor, r.currency)
         + " §8"
         + r.status;
   }

   private void notifyDebtor(ViceDebtState.DebtRecord r, String title, String body) {
      if (r != null) {
         ViceNotificationService.notify("debt", r.debtorRef, title, body, "vice-core");
      }
   }

   private void notifyCreditor(ViceDebtState.DebtRecord r, String title, String body) {
      if (r != null) {
         ViceNotificationService.notify("debt", r.creditorRef, title, body, "vice-core");
      }
   }

   private boolean isActive(ViceDebtState.DebtRecord r) {
      return r != null && !"paid".equalsIgnoreCase(r.status) && !"cancelled".equalsIgnoreCase(r.status);
   }

   private void ensure(ViceDebtState.DebtRecord r) {
      if (r.metadata == null) {
         r.metadata = new LinkedHashMap<>();
      }

      if (r.status == null || r.status.isBlank()) {
         r.status = "open";
      }

      if (r.outstandingMinor <= 0L && r.principalMinor > r.paidMinor) {
         r.outstandingMinor = r.principalMinor - r.paidMinor;
      }
   }

   private static long parseMillis(String iso, long fallback) {
      try {
         return Instant.parse(iso).toEpochMilli();
      } catch (Exception e) {
         return fallback;
      }
   }

   private static String safe(String s) {
      return s == null ? "" : s.trim();
   }

   private static String clean(String s, String fallback) {
      String v = safe(s).replaceAll("[\\p{Cntrl}§]", "").trim();
      return v.isBlank() ? fallback : (v.length() > 240 ? v.substring(0, 240) : v);
   }

   public static class DebtRecord {
      public String id;
      public String debtorRef;
      public String creditorRef;
      public String debtorAccount;
      public String creditorAccount;
      public String currency;
      public String sourceSystem;
      public String sourceRef;
      public String receiptId;
      public String reason;
      public String status;
      public String createdAt;
      public String dueAt;
      public String nextReminderAt;
      public String lastReminderAt;
      public String bankruptcyFlaggedAt;
      public long principalMinor;
      public long paidMinor;
      public long outstandingMinor;
      public int reminderCount;
      public boolean justiceEscalationReady;
      public Map<String, String> metadata = new LinkedHashMap<>();
   }
}
