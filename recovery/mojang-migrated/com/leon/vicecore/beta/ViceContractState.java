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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

public final class ViceContractState {
   public static final ViceContractState INSTANCE = new ViceContractState();
   private transient MinecraftServer server;
   public int schemaVersion = 7;
   public String savedByViceVersion = "0.7.2-beta";
   public String savedAt = "";
   public String worldId = "";
   public long nextContract = 1L;
   public final Map<String, ViceContractState.Contract> contracts = new LinkedHashMap<>();

   public synchronized void attachServer(MinecraftServer s) {
      this.server = s;
      this.load(s);
   }

   private Path file(MinecraftServer s) {
      return ViceWorldStorage.file(s, "vice-core", "contracts.json");
   }

   private void load(MinecraftServer s) {
      Path f = this.file(s);
      if (Files.exists(f)) {
         ViceContractState d = ViceAtomicStorage.readJson(f, ViceContractState.class, null, "VICE Contracts");
         if (d != null) {
            this.schemaVersion = Math.max(7, d.schemaVersion);
            this.savedByViceVersion = d.savedByViceVersion == null ? "0.7.2-beta" : d.savedByViceVersion;
            this.savedAt = d.savedAt == null ? "" : d.savedAt;
            this.worldId = d.worldId == null ? "" : d.worldId;
            this.nextContract = Math.max(1L, d.nextContract);
            this.contracts.clear();
            if (d.contracts != null) {
               this.contracts.putAll(d.contracts);
            }

            this.normalizeLoaded();
         }
      }
   }

   private void normalizeLoaded() {
      for (ViceContractState.Contract c : this.contracts.values()) {
         if (c != null) {
            c.type = normalizeType(c.type);
            c.status = normalizeStatus(c.status);
            c.ownerRef = ViceOwnerRefService.normalize(c.ownerRef);
            c.counterpartyRef = ViceOwnerRefService.normalize(c.counterpartyRef);
            if (c.signers == null) {
               c.signers = new ArrayList<>();
            }

            if (c.signedBy == null) {
               c.signedBy = new LinkedHashSet<>();
            }

            if (c.metadata == null) {
               c.metadata = new LinkedHashMap<>();
            }

            if (c.createdAt == null || c.createdAt.isBlank()) {
               c.createdAt = Instant.now().toString();
            }
         }
      }
   }

   public synchronized void save() {
      if (this.server != null) {
         this.schemaVersion = Math.max(7, this.schemaVersion);
         this.savedByViceVersion = "0.7.2-beta";
         this.savedAt = Instant.now().toString();

         try {
            this.worldId = this.server.getWorldPath(LevelResource.ROOT).toString();
         } catch (Throwable var2) {
         }

         ViceAtomicStorage.writeJson(this.file(this.server), this, "VICE Contracts");
      }
   }

   public synchronized ViceContractState.Contract create(String type, String title, String createdByRef) {
      ViceContractState.Contract c = new ViceContractState.Contract();
      c.id = "CTR-" + this.nextContract++;
      c.type = normalizeType(type);
      c.title = clean(title, c.type + " contract", 96);
      c.status = ViceContractState.Status.draft.name();
      c.createdAt = Instant.now().toString();
      c.createdByRef = ViceOwnerRefService.normalize(createdByRef == null ? "system:unknown" : createdByRef);
      c.metadata = new LinkedHashMap<>();
      this.contracts.put(c.id, c);
      this.save();
      return c;
   }

   public synchronized ViceContractState.Contract createObligation(
      String type, String title, String ownerRef, String counterpartyRef, long amount, String currency, String reason
   ) {
      ViceContractState.Contract c = this.create(type, title, ownerRef);
      c.ownerRef = ViceOwnerRefService.normalize(ownerRef);
      c.counterpartyRef = ViceOwnerRefService.normalize(counterpartyRef);
      c.amountMinor = Math.max(0L, amount);
      c.currency = currency == null ? "" : currency.toUpperCase(Locale.ROOT);
      c.reason = clean(reason, "", 160);
      c.status = ViceContractState.Status.pending_signatures.name();
      addSigner(c, c.ownerRef);
      addSigner(c, c.counterpartyRef);
      this.save();
      return c;
   }

   public synchronized ViceContractState.Contract createObligation(
      String type, String title, String ownerRef, String counterpartyRef, long amount, String currency, String payerAccount, String payeeAccount, String reason
   ) {
      ViceContractState.Contract c = this.createObligation(type, title, ownerRef, counterpartyRef, amount, currency, reason);
      if (payerAccount != null && !payerAccount.isBlank()) {
         c.metadata.put("payerAccount", payerAccount);
      }

      if (payeeAccount != null && !payeeAccount.isBlank()) {
         c.metadata.put("payeeAccount", payeeAccount);
      }

      this.save();
      return c;
   }

   public synchronized ViceContractState.Contract createRecurring(
      String type,
      String title,
      String ownerRef,
      String counterpartyRef,
      long totalAmount,
      long recurringMinor,
      String currency,
      String payerAccount,
      String payeeAccount,
      String interval,
      String reason
   ) {
      ViceContractState.Contract c = this.createObligation(type, title, ownerRef, counterpartyRef, totalAmount, currency, payerAccount, payeeAccount, reason);
      c.recurringMinor = Math.max(0L, recurringMinor);
      c.nextDue = System.currentTimeMillis() + intervalMillis(interval);
      c.metadata.put("interval", normalizeInterval(interval));
      c.metadata.put("remainingMinor", Long.toString(Math.max(0L, totalAmount)));
      this.save();
      return c;
   }

   public synchronized boolean configureRecurring(String id, long recurringMinor, String interval) {
      ViceContractState.Contract c = this.contracts.get(id);
      if (c == null) {
         return false;
      }

      c.recurringMinor = Math.max(0L, recurringMinor);
      c.nextDue = System.currentTimeMillis() + intervalMillis(interval);
      c.metadata.put("interval", normalizeInterval(interval));
      this.save();
      return true;
   }

   public synchronized boolean pay(String id) {
      ViceContractState.Contract c = this.contracts.get(id);
      if (c == null) {
         return false;
      }

      long amount = c.recurringMinor > 0L && c.nextDue > 0L ? c.recurringMinor : c.amountMinor;
      return this.payAmount(id, amount, false);
   }

   private synchronized boolean payAmount(String id, long amount, boolean scheduler) {
      ViceContractState.Contract c = this.contracts.get(id);
      if (c == null) {
         return false;
      }

      String from = c.metadata.get("payerAccount");
      String to = c.metadata.get("payeeAccount");
      if (from != null && to != null && amount > 0L) {
         boolean ok = MoneyState.INSTANCE
            .transferSystem(
               from, to, amount, (scheduler ? "Scheduled contract payment " : "Contract payment ") + id, id, "CONTRACT_PAYMENT_OUT", "CONTRACT_PAYMENT_IN"
            );
         if (ok) {
            c.paidMinor += amount;
            long remaining = parseLong(c.metadata.get("remainingMinor"), Math.max(0L, c.amountMinor - c.paidMinor));
            remaining = Math.max(0L, remaining - amount);
            c.metadata.put("remainingMinor", Long.toString(remaining));
            c.metadata.put("lastPaidAt", Instant.now().toString());
            c.failedAttempts = 0L;
            if (c.recurringMinor > 0L && remaining > 0L) {
               c.nextDue = System.currentTimeMillis() + intervalMillis(c.metadata.get("interval"));
               c.status = ViceContractState.Status.active.name();
            } else {
               c.status = ViceContractState.Status.fulfilled.name();
               c.nextDue = 0L;
            }

            this.save();
         }

         return ok;
      } else {
         return false;
      }
   }

   public synchronized int processDue() {
      int paid = 0;
      boolean changed = false;
      long now = System.currentTimeMillis();

      for (ViceContractState.Contract c : this.contracts.values()) {
         if (c != null && ViceContractState.Status.active.name().equalsIgnoreCase(c.status) && c.recurringMinor > 0L && c.nextDue > 0L && c.nextDue <= now) {
            long remaining = parseLong(c.metadata.get("remainingMinor"), Math.max(0L, c.amountMinor - c.paidMinor));
            long amount = Math.min(c.recurringMinor, remaining <= 0L ? c.recurringMinor : remaining);
            if (this.payAmount(c.id, amount, true)) {
               paid++;
               changed = true;
            } else {
               c.failedAttempts++;
               c.status = c.failedAttempts >= 2L ? ViceContractState.Status.defaulted.name() : ViceContractState.Status.breached.name();
               c.reason = "scheduled payment failed; debt issued";
               c.metadata.put("lastFailureAt", Instant.now().toString());
               String payerAccount = c.metadata.getOrDefault("payerAccount", "");
               String payeeAccount = c.metadata.getOrDefault("payeeAccount", "");
               Map<String, String> meta = new LinkedHashMap<>();
               meta.put("contractId", c.id);
               meta.put("contractType", c.type);
               ViceDebtState.INSTANCE
                  .issue(
                     c.ownerRef,
                     c.counterpartyRef,
                     payerAccount,
                     payeeAccount,
                     amount,
                     c.currency,
                     "contract_obligation",
                     c.id,
                     "",
                     "Failed scheduled contract obligation " + c.id,
                     meta
                  );
               changed = true;
            }
         }
      }

      if (changed) {
         this.save();
      }

      return paid;
   }

   public synchronized boolean sign(String id, String signerRef) {
      ViceContractState.Contract c = this.contracts.get(id);
      if (c == null) {
         return false;
      }

      String signer = ViceOwnerRefService.normalize(signerRef);
      c.signedBy.add(signer);
      if (c.status.equals(ViceContractState.Status.draft.name()) || c.status.equals(ViceContractState.Status.pending_signatures.name())) {
         if (!c.signers.isEmpty() && !c.signedBy.containsAll(c.signers)) {
            c.status = ViceContractState.Status.pending_signatures.name();
         } else {
            c.status = ViceContractState.Status.active.name();
         }
      }

      this.save();
      return true;
   }

   public synchronized boolean setStatus(String id, String status, String reason) {
      ViceContractState.Contract c = this.contracts.get(id);
      if (c == null) {
         return false;
      }

      c.status = normalizeStatus(status);
      c.reason = reason == null ? c.reason : clean(reason, c.reason, 160);
      this.save();
      return true;
   }

   public String view(String id) {
      ViceContractState.Contract c = this.contracts.get(id);
      if (c == null) {
         return "§cUnknown contract.";
      }

      String remaining = c.metadata == null ? "0" : c.metadata.getOrDefault("remainingMinor", Long.toString(Math.max(0L, c.amountMinor - c.paidMinor)));
      return "§b"
         + c.title
         + " §8("
         + c.id
         + ")\n§7Type: §f"
         + c.type
         + " §7Status: §f"
         + c.status
         + "\n§7Owner: §f"
         + ViceOwnerRefService.display(c.ownerRef)
         + "\n§7Counterparty: §f"
         + ViceOwnerRefService.display(c.counterpartyRef)
         + "\n§7Amount: §f"
         + MoneyState.formatAmount(c.amountMinor, c.currency)
         + " §7Paid: §f"
         + MoneyState.formatAmount(c.paidMinor, c.currency)
         + " §7Remaining: §f"
         + MoneyState.formatAmount(parseLong(remaining, 0L), c.currency)
         + "\n§7Recurring: §f"
         + (c.recurringMinor <= 0L ? "none" : MoneyState.formatAmount(c.recurringMinor, c.currency) + " / " + c.metadata.getOrDefault("interval", "manual"))
         + "\n§7Payer account: §f"
         + c.metadata.getOrDefault("payerAccount", "-")
         + " §7Payee account: §f"
         + c.metadata.getOrDefault("payeeAccount", "-")
         + "\n§7Signatures: §f"
         + c.signedBy.size()
         + "/"
         + c.signers.size()
         + "\n§7Reason: §f"
         + (c.reason == null ? "" : c.reason);
   }

   public List<String> list(String filter) {
      List<String> out = new ArrayList<>();

      for (ViceContractState.Contract c : this.contracts.values()) {
         if (this.matches(c, filter)) {
            out.add(
               "§e"
                  + c.id
                  + " §f"
                  + c.title
                  + " §7"
                  + c.type
                  + " §8"
                  + c.status
                  + " §7"
                  + ViceOwnerRefService.display(c.ownerRef)
                  + " ↔ "
                  + ViceOwnerRefService.display(c.counterpartyRef)
            );
         }
      }

      if (out.isEmpty()) {
         out.add("§7No contracts.");
      }

      return out;
   }

   private boolean matches(ViceContractState.Contract c, String filter) {
      if (filter != null && !filter.isBlank()) {
         String f = filter.toLowerCase(Locale.ROOT);
         return eq(c.id, f) || eq(c.ownerRef, f) || eq(c.counterpartyRef, f) || contains(c.title, f) || contains(c.type, f) || contains(c.status, f);
      } else {
         return true;
      }
   }

   public List<String> doctor() {
      List<String> out = new ArrayList<>();
      long broken = 0L;
      long badOwners = 0L;
      long badAccounts = 0L;
      long due = 0L;
      long defaulted = 0L;

      for (ViceContractState.Contract c : this.contracts.values()) {
         if (c == null || c.title == null || c.title.isBlank() || c.type == null || c.status == null) {
            broken++;
         }

         if (c != null
            && (
               c.ownerRef != null && !c.ownerRef.isBlank() && !ViceOwnerRefService.exists(c.ownerRef)
                  || c.counterpartyRef != null && !c.counterpartyRef.isBlank() && !ViceOwnerRefService.exists(c.counterpartyRef)
            )) {
            badOwners++;
         }

         if (c != null && c.metadata != null) {
            String p = c.metadata.get("payerAccount");
            String q = c.metadata.get("payeeAccount");
            if (p != null && !MoneyState.INSTANCE.accounts.containsKey(p) || q != null && !MoneyState.INSTANCE.accounts.containsKey(q)) {
               badAccounts++;
            }
         }

         if (c != null && ViceContractState.Status.active.name().equalsIgnoreCase(c.status) && c.nextDue > 0L && c.nextDue <= System.currentTimeMillis()) {
            due++;
         }

         if (c != null
            && (ViceContractState.Status.defaulted.name().equalsIgnoreCase(c.status) || ViceContractState.Status.breached.name().equalsIgnoreCase(c.status))) {
            defaulted++;
         }
      }

      out.add(
         (broken == 0L && badOwners == 0L && badAccounts == 0L ? "§a" : "§e")
            + "Contracts checked: §f"
            + this.contracts.size()
            + " §7broken basics: §f"
            + broken
            + " §7bad owners: §f"
            + badOwners
            + " §7bad accounts: §f"
            + badAccounts
            + " §7due now: §f"
            + due
            + " §7breached/defaulted: §f"
            + defaulted
      );
      return out;
   }

   public synchronized int safeRepair() {
      int fixed = 0;

      for (ViceContractState.Contract c : this.contracts.values()) {
         if (c != null) {
            String nt = normalizeType(c.type);
            if (!Objects.equals(c.type, nt)) {
               c.type = nt;
               fixed++;
            }

            String ns = normalizeStatus(c.status);
            if (!Objects.equals(c.status, ns)) {
               c.status = ns;
               fixed++;
            }

            String no = ViceOwnerRefService.normalize(c.ownerRef);
            if (!Objects.equals(c.ownerRef, no)) {
               c.ownerRef = no;
               fixed++;
            }

            String nc = ViceOwnerRefService.normalize(c.counterpartyRef);
            if (!Objects.equals(c.counterpartyRef, nc)) {
               c.counterpartyRef = nc;
               fixed++;
            }

            if (c.signers == null) {
               c.signers = new ArrayList<>();
               fixed++;
            }

            if (c.signedBy == null) {
               c.signedBy = new LinkedHashSet<>();
               fixed++;
            }

            if (c.metadata == null) {
               c.metadata = new LinkedHashMap<>();
               fixed++;
            }
         }
      }

      if (fixed > 0) {
         this.save();
      }

      return fixed;
   }

   private static void addSigner(ViceContractState.Contract c, String ref) {
      if (ref != null && !ref.isBlank() && !c.signers.contains(ref)) {
         c.signers.add(ref);
      }
   }

   private static boolean eq(String a, String f) {
      return a != null && a.equalsIgnoreCase(f);
   }

   private static boolean contains(String a, String f) {
      return a != null && a.toLowerCase(Locale.ROOT).contains(f);
   }

   private static long parseLong(String s, long fallback) {
      try {
         return Long.parseLong(s);
      } catch (Exception e) {
         return fallback;
      }
   }

   public static String normalizeType(String t) {
      try {
         return ViceContractState.Type.valueOf((t == null ? "custom" : t).trim().toLowerCase(Locale.ROOT)).name();
      } catch (Exception e) {
         return ViceContractState.Type.custom.name();
      }
   }

   public static String normalizeStatus(String s) {
      try {
         return ViceContractState.Status.valueOf((s == null ? "draft" : s).trim().toLowerCase(Locale.ROOT)).name();
      } catch (Exception e) {
         return ViceContractState.Status.draft.name();
      }
   }

   public static String normalizeInterval(String in) {
      String s = in == null ? "monthly" : in.toLowerCase(Locale.ROOT);

      return switch (s) {
         case "hourly", "daily", "weekly", "monthly" -> s;
         default -> "monthly";
      };
   }

   public static long intervalMillis(String interval) {
      return switch (normalizeInterval(interval)) {
         case "hourly" -> 3600000L;
         case "daily" -> 86400000L;
         case "weekly" -> 604800000L;
         default -> 2592000000L;
      };
   }

   private static String clean(String s, String fallback, int max) {
      String v = s == null ? "" : s.replaceAll("[\\p{Cntrl}§]", "").trim();
      if (v.isBlank()) {
         v = fallback == null ? "" : fallback;
      }

      return v.length() > max ? v.substring(0, max) : v;
   }

   public static class Contract {
      public String id;
      public String title;
      public String type;
      public String status;
      public String createdAt;
      public String createdByRef;
      public String ownerRef;
      public String counterpartyRef;
      public String currency;
      public String reason;
      public long amountMinor;
      public long recurringMinor;
      public long nextDue;
      public long paidMinor;
      public long dueCount;
      public long failedAttempts;
      public List<String> signers = new ArrayList<>();
      public Set<String> signedBy = new LinkedHashSet<>();
      public Map<String, String> metadata = new LinkedHashMap<>();
   }

   public enum Status {
      draft,
      pending_signatures,
      active,
      fulfilled,
      terminated,
      breached,
      defaulted,
      cancelled,
      expired;
   }

   public enum Type {
      loan,
      rent,
      employment,
      service,
      direct_debit,
      tax_obligation,
      stock_dividend,
      insurance_policy,
      installment,
      custom;
   }
}
