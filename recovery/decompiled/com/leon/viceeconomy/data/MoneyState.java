package com.leon.viceeconomy.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.leon.vicecore.ViceCoreState;
import com.leon.vicecore.api.ViceActionContext;
import com.leon.vicecore.api.ViceCompanyService;
import com.leon.vicecore.api.ViceDisplayApi;
import com.leon.vicecore.api.ViceJurisdictionService;
import com.leon.vicecore.api.ViceLocationApi;
import com.leon.vicecore.api.ViceNumberRegistry;
import com.leon.vicecore.api.ViceOwnerRefService;
import com.leon.vicecore.api.VicePersonDirectory;
import com.leon.vicecore.api.ViceRelationshipService;
import com.leon.vicecore.beta.ViceExpansion072State;
import com.leon.vicecore.storage.ViceAtomicStorage;
import com.leon.vicecore.storage.ViceWorldStorage;
import com.leon.viceeconomy.block.ModBlocks;
import com.leon.viceeconomy.integration.ViceMonetaryBridge;
import com.leon.viceeconomy.item.CardItem;
import com.leon.viceeconomy.item.CashItem;
import com.leon.viceeconomy.permission.AccountPermissionService;
import com.leon.viceeconomy.permission.AccountRight;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1937;
import net.minecraft.class_2248;
import net.minecraft.class_2338;
import net.minecraft.class_2561;
import net.minecraft.class_2960;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_5218;
import net.minecraft.class_5321;
import net.minecraft.class_7924;
import net.minecraft.class_9262;
import net.minecraft.class_9302;
import net.minecraft.class_9334;
import net.minecraft.server.MinecraftServer;

public class MoneyState {
   public static final MoneyState INSTANCE = new MoneyState();
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final SecureRandom RECEIPT_RANDOM = new SecureRandom();
   private static final String RECEIPT_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
   private static final SecureRandom RNG = new SecureRandom();
   private transient MinecraftServer server;
   public int schemaVersion = 7;
   public String savedByViceVersion = "0.7.2-beta";
   public String savedAt = "";
   public String worldId = "";
   public final Map<String, MoneyState.Currency> currencies = new HashMap<>();
   public final Map<String, MoneyState.Bank> banks = new HashMap<>();
   public final Map<String, MoneyState.Account> accounts = new HashMap<>();
   public final Map<String, MoneyState.Card> cards = new HashMap<>();
   public final Map<String, MoneyState.CreditLine> creditLines = new HashMap<>();
   public final Map<String, MoneyState.Atm> atms = new HashMap<>();
   public final Map<String, MoneyState.PosTerminal> posTerminals = new HashMap<>();
   public final Map<String, MoneyState.PosCharge> posCharges = new HashMap<>();
   public final Map<UUID, String> expressCard = new HashMap<>();
   public final Map<UUID, String> selectedAtmCard = new HashMap<>();
   public final Map<UUID, MoneyState.PendingPosPayment> pendingPosPayment = new HashMap<>();
   public final Map<String, MoneyState.Company> companies = new HashMap<>();
   public final Map<UUID, MoneyState.PendingBill> pendingBills = new HashMap<>();
   public final Map<String, List<MoneyState.Transaction>> history = new HashMap<>();
   public final Map<String, MoneyState.DirectDebitMandate> mandates = new HashMap<>();
   public final Map<String, MoneyState.DirectDebitRequest> mandateRequests = new HashMap<>();
   public final Map<String, MoneyState.PayrollEntry> payroll = new HashMap<>();
   public final Map<String, MoneyState.Receipt> receipts = new HashMap<>();
   public final Map<String, MoneyState.ReceiptBook> receiptBooks = new HashMap<>();
   public final Map<String, String> accountAliases = new HashMap<>();
   public final Set<String> registryOfficials = new HashSet<>();
   public final Map<String, MoneyState.LoanOffer> loanOffers = new HashMap<>();
   public final Map<String, MoneyState.LoanContract> loans = new HashMap<>();
   public int nextCard = 400000;
   public int nextMandate = 1;
   public int nextMandateRequest = 1;
   public int nextPayroll = 1;
   public long nextReceipt = 1L;
   public long nextReceiptBook = 1L;
   public long nextTransaction = 1L;
   public int nextLoanOffer = 1;
   public int nextLoan = 1;
   public int moneyScaleVersion = 0;
   public static final int MONEY_SCALE_VERSION = 12;
   public static final long MONEY_SCALE = 100L;

   public static long toMinor(double amount) {
      return Double.isFinite(amount) && !(amount <= 0.0) ? Math.round(amount * 100.0) : -1L;
   }

   public static long parseMinor(String amount) {
      if (amount == null) {
         return -1L;
      }

      try {
         return toMinor(Double.parseDouble(amount.trim().replace(",", ".")));
      } catch (Exception e) {
         return -1L;
      }
   }

   public static String format(long minor) {
      return formatAmountPlain(minor);
   }

   public static String formatMinorGrouped(long minor) {
      boolean neg = minor < 0L;
      long v = Math.abs(minor);
      long whole = v / 100L;
      long cents = v % 100L;
      String grouped = String.format(Locale.ROOT, "%,d", whole).replace(',', ' ');
      String out = grouped + "." + (cents < 10L ? "0" : "") + cents;
      return neg ? "-" + out : out;
   }

   public static String formatAmountPlain(long minor) {
      return formatMinorGrouped(minor);
   }

   public static String formatAmount(long minor, String currency) {
      String code = currency == null ? "" : currency.trim().toUpperCase(Locale.ROOT);
      String symbol = code;

      try {
         MoneyState.Currency c = INSTANCE.currencies.get(code);
         if (c != null && c.symbol != null && !c.symbol.isBlank()) {
            symbol = c.symbol;
         }
      } catch (Throwable var6) {
      }

      return formatAmountPlain(minor) + (symbol != null && !symbol.isBlank() ? " " + symbol : "");
   }

   public static String formatAmountWithCode(long minor, String currencyCode) {
      String code = currencyCode == null ? "" : currencyCode.trim().toUpperCase(Locale.ROOT);
      return formatAmount(minor, code) + (code.isBlank() ? "" : " (" + code + ")");
   }

   public void attachServer(MinecraftServer s) {
      this.resetPersistentState();
      this.server = s;
      this.load(s);
      ViceMonetaryBridge.migrateLegacyInstitutions(this);
   }

   private void resetPersistentState() {
      this.schemaVersion = 7;
      this.savedByViceVersion = "0.7.2-beta";
      this.savedAt = "";
      this.worldId = "";
      this.currencies.clear();
      this.banks.clear();
      this.accounts.clear();
      this.cards.clear();
      this.creditLines.clear();
      this.atms.clear();
      this.posTerminals.clear();
      this.posCharges.clear();
      this.expressCard.clear();
      this.selectedAtmCard.clear();
      this.pendingPosPayment.clear();
      this.companies.clear();
      this.pendingBills.clear();
      this.history.clear();
      this.mandates.clear();
      this.mandateRequests.clear();
      this.payroll.clear();
      this.receipts.clear();
      this.receiptBooks.clear();
      this.accountAliases.clear();
      this.registryOfficials.clear();
      this.loanOffers.clear();
      this.loans.clear();
      this.nextCard = 400000;
      this.nextMandate = 1;
      this.nextMandateRequest = 1;
      this.nextPayroll = 1;
      this.nextReceipt = 1L;
      this.nextReceiptBook = 1L;
      this.nextTransaction = 1L;
      this.nextLoanOffer = 1;
      this.nextLoan = 1;
      this.moneyScaleVersion = 0;
   }

   public void save() {
      if (this.server != null) {
         this.schemaVersion = Math.max(this.schemaVersion, 7);
         this.savedByViceVersion = "0.7.2-beta";
         this.savedAt = Instant.now().toString();

         try {
            this.worldId = this.server.method_27050(class_5218.field_24188).toString();
         } catch (Throwable var2) {
         }

         ViceAtomicStorage.writeJson(this.file(this.server), this, "VICE Economy");
      }
   }

   private Path file(MinecraftServer s) {
      return ViceWorldStorage.file(s, "vice-economy", "state.json");
   }

   private void load(MinecraftServer s) {
      Path f = this.file(s);
      if (Files.exists(f)) {
         try {
            MoneyState d = ViceAtomicStorage.readJson(f, MoneyState.class, null, "VICE Economy");
            if (d == null) {
               return;
            }

            this.schemaVersion = Math.max(7, d.schemaVersion);
            this.savedByViceVersion = d.savedByViceVersion == null ? "0.7.2-beta" : d.savedByViceVersion;
            this.savedAt = d.savedAt == null ? "" : d.savedAt;
            this.worldId = d.worldId == null ? "" : d.worldId;
            this.currencies.clear();
            if (d.currencies != null) {
               this.currencies.putAll(d.currencies);
            }

            this.banks.clear();
            if (d.banks != null) {
               this.banks.putAll(d.banks);
            }

            this.accounts.clear();
            if (d.accounts != null) {
               this.accounts.putAll(d.accounts);
            }

            this.cards.clear();
            if (d.cards != null) {
               this.cards.putAll(d.cards);
            }

            this.creditLines.clear();
            if (d.creditLines != null) {
               this.creditLines.putAll(d.creditLines);
            }

            this.atms.clear();
            if (d.atms != null) {
               this.atms.putAll(d.atms);
            }

            this.posTerminals.clear();
            if (d.posTerminals != null) {
               this.posTerminals.putAll(d.posTerminals);
            }

            this.posCharges.clear();
            if (d.posCharges != null) {
               this.posCharges.putAll(d.posCharges);
            }

            this.expressCard.clear();
            if (d.expressCard != null) {
               this.expressCard.putAll(d.expressCard);
            }

            this.selectedAtmCard.clear();
            this.pendingPosPayment.clear();
            this.companies.clear();
            if (d.companies != null) {
               this.companies.putAll(d.companies);
            }

            this.pendingBills.clear();
            if (d.pendingBills != null) {
               this.pendingBills.putAll(d.pendingBills);
            }

            this.history.clear();
            if (d.history != null) {
               this.history.putAll(d.history);
            }

            this.mandates.clear();
            if (d.mandates != null) {
               this.mandates.putAll(d.mandates);
            }

            this.mandateRequests.clear();
            if (d.mandateRequests != null) {
               this.mandateRequests.putAll(d.mandateRequests);
            }

            this.payroll.clear();
            if (d.payroll != null) {
               this.payroll.putAll(d.payroll);
            }

            this.receipts.clear();
            if (d.receipts != null) {
               this.receipts.putAll(d.receipts);
            }

            this.receiptBooks.clear();
            if (d.receiptBooks != null) {
               this.receiptBooks.putAll(d.receiptBooks);
            }

            this.accountAliases.clear();
            if (d.accountAliases != null) {
               this.accountAliases.putAll(d.accountAliases);
            }

            this.registryOfficials.clear();
            if (d.registryOfficials != null) {
               this.registryOfficials.addAll(d.registryOfficials);
            }

            this.loanOffers.clear();
            if (d.loanOffers != null) {
               this.loanOffers.putAll(d.loanOffers);
            }

            this.loans.clear();
            if (d.loans != null) {
               this.loans.putAll(d.loans);
            }

            this.nextCard = Math.max(400000, d.nextCard);
            this.nextMandate = Math.max(1, d.nextMandate);
            this.nextMandateRequest = Math.max(1, d.nextMandateRequest);
            this.nextPayroll = Math.max(1, d.nextPayroll);
            this.nextReceipt = Math.max(1L, d.nextReceipt);
            this.nextReceiptBook = Math.max(1L, d.nextReceiptBook);
            this.nextTransaction = Math.max(1L, d.nextTransaction);
            this.nextLoanOffer = Math.max(1, d.nextLoanOffer);
            this.nextLoan = Math.max(1, d.nextLoan);
            this.moneyScaleVersion = d.moneyScaleVersion;
            this.ensureBankTreasuries();
            this.migrateMoneyScaleIfNeeded();
         } catch (Exception e) {
            System.err.println("[Monetary] load failed " + e.getMessage());
         }
      }
   }

   private void migrateMoneyScaleIfNeeded() {
      if (this.moneyScaleVersion < 12) {
         for (MoneyState.Currency c : this.currencies.values()) {
            if (c != null) {
               c.supply *= 100L;
            }
         }

         for (MoneyState.Account a : this.accounts.values()) {
            if (a != null) {
               a.balance *= 100L;
            }
         }

         for (MoneyState.Bank b : this.banks.values()) {
            if (b != null) {
               b.fixedFee *= 100L;
            }
         }

         for (MoneyState.Atm a : this.atms.values()) {
            if (a != null) {
               a.fixedFee *= 100L;
            }
         }

         for (MoneyState.PosCharge c : this.posCharges.values()) {
            if (c != null) {
               c.amount *= 100L;
            }
         }

         for (MoneyState.PendingBill b : this.pendingBills.values()) {
            if (b != null) {
               b.amount *= 100L;
            }
         }

         for (List<MoneyState.Transaction> list : this.history.values()) {
            if (list != null) {
               for (MoneyState.Transaction t : list) {
                  if (t != null) {
                     t.amount *= 100L;
                  }
               }
            }
         }

         for (MoneyState.DirectDebitMandate m : this.mandates.values()) {
            if (m != null) {
               m.amount *= 100L;
            }
         }

         for (MoneyState.DirectDebitRequest r : this.mandateRequests.values()) {
            if (r != null) {
               r.amount *= 100L;
            }
         }

         for (MoneyState.PayrollEntry e : this.payroll.values()) {
            if (e != null) {
               e.amount *= 100L;
            }
         }

         for (MoneyState.Receipt r : this.receipts.values()) {
            if (r != null) {
               r.total *= 100L;
               r.net *= 100L;
               r.vat *= 100L;
               r.refunded *= 100L;
               if (r.lines != null) {
                  for (MoneyState.ReceiptLine l : r.lines) {
                     if (l != null) {
                        l.amount *= 100L;
                     }
                  }
               }
            }
         }

         for (MoneyState.ReceiptBook b : this.receiptBooks.values()) {
            if (b != null) {
               b.total *= 100L;
               b.vat *= 100L;
               b.refunds *= 100L;
            }
         }

         for (MoneyState.LoanOffer o : this.loanOffers.values()) {
            if (o != null) {
               o.principal *= 100L;
               o.monthlyPayment *= 100L;
               o.totalRepayable *= 100L;
            }
         }

         for (MoneyState.LoanContract l : this.loans.values()) {
            if (l != null) {
               l.principal *= 100L;
               l.totalRepayable *= 100L;
               l.remaining *= 100L;
               l.monthlyPayment *= 100L;
               l.paid *= 100L;
            }
         }

         for (MoneyState.CreditLine cl : this.creditLines.values()) {
            if (cl != null) {
               cl.creditLimit *= 100L;
               cl.usedCredit *= 100L;
               cl.minimumDue *= 100L;
            }
         }

         this.moneyScaleVersion = 12;
         this.save();
      }
   }

   public boolean createCurrency(String code, String name, String symbol, String color, UUID issuer) {
      code = code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
      name = cleanVisible(name, 48);
      symbol = cleanVisible(symbol, 3);
      if (code.matches("[A-Z0-9]{3}") && name.length() >= 2 && symbol.length() >= 1) {
         if (this.currencies.containsKey(code)) {
            return false;
         }

         for (MoneyState.Currency existing : this.currencies.values()) {
            if (existing != null && existing.symbol != null && existing.symbol.equals(symbol)) {
               return false;
            }
         }

         this.currencies
            .put(code, new MoneyState.Currency(code, name, symbol, color, issuer == null ? "system" : issuer.toString(), 0L, 0.02, new HashMap<>(), 0.01));
         this.save();
         return true;
      } else {
         return false;
      }
   }

   public static String cleanVisible(String in, int max) {
      if (in == null) {
         return "";
      }

      String v = in.replaceAll("[\\r\\n\\t\\u00A7\\p{Cntrl}\\p{Cf}]", "").trim();
      if (v.length() > max) {
         v = v.substring(0, max);
      }

      return v;
   }

   public String resolveCurrencyCode(String input) {
      MoneyState.CurrencyResolver.Result r = MoneyState.CurrencyResolver.resolve(input);
      return r.ok() ? r.code() : null;
   }

   public String currencyInfo(String code) {
      String resolved = this.resolveCurrencyCode(code);
      MoneyState.Currency c = resolved == null ? null : this.currencies.get(resolved);
      return c == null
         ? "§cUnknown currency."
         : "§bCurrency: §f"
            + c.code
            + " §7"
            + c.name
            + "\n§7Symbol: §f"
            + c.symbol
            + " §7Supply: §f"
            + formatAmount(c.supply, c.code)
            + " §7FX spread: §f"
            + c.fxSpread * 100.0
            + "%";
   }

   public boolean setRate(String from, String to, double rate) {
      MoneyState.Currency c = this.currencies.get(from.toUpperCase(Locale.ROOT));
      if (c == null) {
         return false;
      }

      c.rates.put(to.toUpperCase(Locale.ROOT), rate);
      this.save();
      return true;
   }

   public boolean print(String code, long amount) {
      MoneyState.Currency c = this.currencies.get(code.toUpperCase(Locale.ROOT));
      if (c != null && amount > 0L) {
         c.supply += amount;
         this.save();
         return true;
      } else {
         return false;
      }
   }

   public boolean createBank(String name, String currency, String country, String bankCode, UUID owner) {
      currency = currency.toUpperCase(Locale.ROOT);
      ViceCoreState.Institution jurisdiction = ViceJurisdictionService.findStateByCode(country);
      if (jurisdiction == null) {
         return false;
      } else {
         country = ViceCoreState.normalizeJurisdictionCode(country);
         bankCode = this.cleanBankCode(bankCode.length() > 0 ? bankCode : name);
         if (!this.banks.containsKey(bankCode) && this.currencies.containsKey(currency)) {
            MoneyState.Bank b = new MoneyState.Bank(
               name, currency, country, bankCode, owner.toString(), new HashSet<>(), 200L, 1.0, this.treasuryId(country, bankCode)
            );
            this.banks.put(bankCode, b);
            this.createTreasuryAccount(b);
            ViceCoreState.Institution bankEntity = ViceMonetaryBridge.ensureBank(bankCode, name, owner);
            b.coreEntityId = bankEntity.id;
            b.jurisdictionId = jurisdiction.id;
            bankEntity.jurisdictionId = jurisdiction.jurisdictionId;
            bankEntity.metadata.put("jurisdictionCode", country);
            ViceRelationshipService.relate(
               "BANK_IN_JURISDICTION", bankEntity.id, jurisdiction.id, "vice-economy", Map.of("code", country, "bankCode", bankCode)
            );
            ViceNumberRegistry.registerDomainNumber("economy.bank_code", bankCode, "bank:" + bankCode, bankCode, "vice-economy", Map.of("format", "BANK_CODE"));
            this.save();
            return true;
         } else {
            return false;
         }
      }
   }

   public boolean createBankInJurisdiction(String name, String jurisdictionCode, UUID owner) {
      return this.createBankInJurisdiction(name, jurisdictionCode, "", owner);
   }

   public boolean createBankInJurisdiction(String name, String jurisdictionCode, String bankCode, UUID owner) {
      String currency = this.currencies.isEmpty() ? "DIN" : this.currencies.keySet().stream().sorted().findFirst().orElse("DIN");
      if (!this.currencies.containsKey(currency)) {
         this.currencies.put(currency, new MoneyState.Currency(currency, "VICE Dinar", "Đ", "green", owner.toString(), 0L, 0.02, new HashMap<>(), 0.01));
      }

      String code = bankCode != null && !bankCode.isBlank() ? bankCode : name;
      return this.createBank(name, currency, jurisdictionCode, code, owner);
   }

   public boolean createBank(String name, String currency, UUID owner) {
      String cc = currency.length() >= 2 ? currency.substring(0, 2) : "MC";
      return this.createBank(name, currency, cc, name, owner);
   }

   private String treasuryId(String country, String bankCode) {
      return country + bankCode + "0000000001";
   }

   private void createTreasuryAccount(MoneyState.Bank b) {
      if (!this.accounts.containsKey(b.treasuryAccount)) {
         this.accounts
            .put(
               b.treasuryAccount,
               new MoneyState.Account(
                  b.treasuryAccount, b.bankCode, b.currency, "bank:" + b.bankCode.toLowerCase(Locale.ROOT), "BANK_TREASURY", 0L, false, new HashSet<>()
               )
            );
      }
   }

   private void ensureBankTreasuries() {
      for (MoneyState.Bank b : this.banks.values()) {
         if (b.treasuryAccount == null || b.treasuryAccount.isBlank()) {
            b.treasuryAccount = this.treasuryId(b.countryCode, b.bankCode);
         }

         this.createTreasuryAccount(b);
      }
   }

   public boolean bankAuth(String bank, UUID p) {
      return this.bankCan(bank, p, "ANY");
   }

   public boolean bankCan(String bank, UUID p, String perm) {
      MoneyState.Bank b = this.banks.get(bank.toUpperCase(Locale.ROOT));
      if (b != null && p != null) {
         if (b.owner != null && b.owner.equals(p.toString())) {
            return true;
         }

         if (b.staff == null) {
            b.staff = new HashSet<>();
         }

         if (b.roles == null) {
            b.roles = new HashMap<>();
         }

         String role = b.roles.get(p.toString());
         if (role == null && b.staff.contains(p.toString())) {
            role = "TELLER";
         }

         if (role == null) {
            return false;
         }

         role = role.toUpperCase(Locale.ROOT);
         if (perm != null && !perm.equals("ANY")) {
            return switch (perm) {
               case "CREATE_ACCOUNT" -> role.equals("MANAGER") || role.equals("TELLER");
               case "ISSUE_CARD" -> role.equals("MANAGER") || role.equals("CARD_OFFICER");
               case "MANAGE_ACCOUNT" -> role.equals("MANAGER");
               case "MANAGE_ATM" -> role.equals("MANAGER") || role.equals("ATM_TECH");
               case "MANAGE_FX" -> role.equals("MANAGER") || role.equals("FX_TRADER");
               case "ISSUE_LOAN" -> role.equals("MANAGER") || role.equals("TELLER");
               case "MANAGE_STAFF" -> role.equals("MANAGER");
               case "VIEW_BANK" -> true;
               default -> false;
            };
         } else {
            return true;
         }
      } else {
         return false;
      }
   }

   private String normalizeBankRole(String role) {
      if (role != null && !role.isBlank()) {
         String r = role.toUpperCase(Locale.ROOT).replaceAll("[^A-Z_]", "_");

         return switch (r) {
            case "MANAGER", "TELLER", "CARD_OFFICER", "ATM_TECH", "FX_TRADER" -> r;
            default -> "TELLER";
         };
      } else {
         return "TELLER";
      }
   }

   public boolean authorizeBank(String bank, UUID issuer, UUID target) {
      return this.authorizeBank(bank, issuer, target, "TELLER");
   }

   public boolean authorizeBank(String bank, UUID issuer, UUID target, String role) {
      MoneyState.Bank b = this.banks.get(bank.toUpperCase(Locale.ROOT));
      if (b != null && issuer != null && target != null) {
         boolean allowed = b.owner.equals(issuer.toString()) || this.bankCan(bank, issuer, "MANAGE_STAFF");
         if (!allowed) {
            return false;
         }

         if (b.staff == null) {
            b.staff = new HashSet<>();
         }

         if (b.roles == null) {
            b.roles = new HashMap<>();
         }

         String r = this.normalizeBankRole(role);
         b.staff.add(target.toString());
         b.roles.put(target.toString(), r);
         this.save();
         return true;
      } else {
         return false;
      }
   }

   public boolean revokeBank(String bank, UUID issuer, UUID target) {
      MoneyState.Bank b = this.banks.get(bank.toUpperCase(Locale.ROOT));
      if (b != null && issuer != null && target != null && b.owner.equals(issuer.toString())) {
         if (b.staff != null) {
            b.staff.remove(target.toString());
         }

         if (b.roles != null) {
            b.roles.remove(target.toString());
         }

         this.save();
         return true;
      } else {
         return false;
      }
   }

   public List<String> bankEmployees(String bank) {
      MoneyState.Bank b = this.banks.get(bank.toUpperCase(Locale.ROOT));
      if (b == null) {
         return List.of("§cUnknown bank.");
      }

      if (b.staff != null && !b.staff.isEmpty()) {
         List<String> out = new ArrayList<>();

         for (String u : b.staff) {
            out.add("§b" + VicePersonDirectory.INSTANCE.displayName(u) + " §7role §f" + (b.roles == null ? "TELLER" : b.roles.getOrDefault(u, "TELLER")));
         }

         return out;
      } else {
         return List.of("§7No bank employees.");
      }
   }

   public String bankInfo(String bank) {
      MoneyState.Bank b = this.banks.get(bank.toUpperCase(Locale.ROOT));
      if (b == null) {
         return "§cUnknown bank.";
      }

      int employees = b.staff == null ? 0 : b.staff.size();
      return "§bBank: §f"
         + b.name
         + "\n§7Owner: §f"
         + this.ownerDisplayForRef(b.owner)
         + "\n§7Code: §f"
         + b.bankCode
         + " §7Currency: §f"
         + b.currency
         + " §7Country: §f"
         + b.countryCode
         + "\n§7Treasury: §f"
         + b.treasuryAccount
         + " §7ATM fee: §f"
         + formatAmount(b.fixedFee, b.currency)
         + " + "
         + b.percentFee
         + "%\n§7Employees: §f"
         + employees;
   }

   public MoneyState.Account createAccount(String bank, UUID issuer, UUID owner, String type) {
      return this.createAccountForOwnerRef(bank, issuer, owner == null ? null : "player:" + owner, type);
   }

   public MoneyState.Account createAccountForOwnerRef(String bank, UUID issuer, String ownerRef, String type) {
      bank = bank.toUpperCase(Locale.ROOT);
      MoneyState.Bank b = this.banks.get(bank);
      String normalizedOwner = this.normalizeOwnerRef(ownerRef);
      if (b != null && this.bankCan(bank, issuer, "CREATE_ACCOUNT") && normalizedOwner != null) {
         String id = this.randomIbanLike(b);
         MoneyState.Account a = new MoneyState.Account(id, bank, b.currency, normalizedOwner, this.normalizeAccountType(type), 0L, false, new HashSet<>());
         this.accounts.put(id, a);
         ViceNumberRegistry.registerDomainNumber(
            "economy.bank_account",
            id,
            a.owner,
            id,
            "vice-economy",
            Map.of("bank", bank, "format", "<state-code><bank-code><account-number>", "ownerRef", a.owner)
         );
         this.record(id, "CREATE_ACCOUNT", "SYSTEM", id, 0L, a.currency, "Account opened for " + this.ownerDisplayForRef(a.owner));
         this.save();
         return a;
      } else {
         return null;
      }
   }

   public String normalizeOwnerRef(String ownerRef) {
      if (ownerRef != null && !ownerRef.isBlank()) {
         String ref = ownerRef.trim();
         if (ref.startsWith("\"") && ref.endsWith("\"") || ref.startsWith("'") && ref.endsWith("'")) {
            ref = ref.substring(1, ref.length() - 1).trim();
         }

         if (ref.isBlank()) {
            return null;
         }

         try {
            return "player:" + UUID.fromString(ref);
         } catch (Exception var8) {
            String type = "";
            String id = ref;
            int colon = ref.indexOf(58);
            if (colon > 0) {
               type = ref.substring(0, colon).trim().toLowerCase(Locale.ROOT);
               id = ref.substring(colon + 1).trim();
            }

            if (id.isBlank()) {
               return null;
            }

            if (type.equals("player")) {
               try {
                  return "player:" + UUID.fromString(id);
               } catch (Exception e) {
                  return "player:" + id;
               }
            } else {
               if (type.equals("company") || type.isBlank()) {
                  String key = this.canonicalCompanyKey(id);
                  if (key != null) {
                     return "company:" + key;
                  }
               }

               if (type.equals("bank") || type.isBlank()) {
                  String bank = id.toUpperCase(Locale.ROOT);
                  if (this.banks.containsKey(bank)) {
                     return "bank:" + bank;
                  }
               }

               if ((type.equals("institution") || type.isBlank()) && ViceCoreState.INSTANCE.institutions.containsKey(id)) {
                  return "institution:" + id;
               }

               if ((type.equals("authority") || type.isBlank())
                  && ViceCoreState.INSTANCE.institutions.containsKey(id)
                  && ViceCoreState.INSTANCE.institutions.get(id).type == ViceCoreState.InstitutionType.AUTHORITY) {
                  return "authority:" + id;
               }

               if (!type.equals("jurisdiction") && !type.isBlank()
                  || ViceCoreState.INSTANCE.findJurisdiction(id) == null && !ViceCoreState.INSTANCE.jurisdictions.containsKey(id)) {
                  if (type.equals("system")) {
                     return "system:" + id;
                  }

                  String n = ViceOwnerRefService.normalize(ref);
                  return n != null && !n.isBlank() && !n.equals(ref) ? this.normalizeOwnerRef(n) : ref;
               } else {
                  return "jurisdiction:" + id;
               }
            }
         }
      } else {
         return null;
      }
   }

   public boolean accountOwnedBy(String account, String ownerRef) {
      MoneyState.Account a = this.accounts.get(account);
      return a != null && this.ownerRefsEquivalent(a.owner, ownerRef);
   }

   public boolean ownerRefsEquivalent(String left, String right) {
      String a = this.normalizeExistingOwnerRef(left);
      String b = this.normalizeOwnerRef(right);
      if (a == null || b == null) {
         return false;
      } else if (a.equalsIgnoreCase(b)) {
         return true;
      } else if (a.regionMatches(true, 0, "company:", 0, 8) && b.regionMatches(true, 0, "company:", 0, 8)) {
         String ak = this.canonicalCompanyKey(a.substring(8));
         String bk = this.canonicalCompanyKey(b.substring(8));
         return ak != null && bk != null && ak.equalsIgnoreCase(bk);
      } else {
         return false;
      }
   }

   public String accountOwnerRef(String account) {
      MoneyState.Account a = this.accounts.get(account);
      return a == null ? null : this.normalizeExistingOwnerRef(a.owner);
   }

   private String normalizeExistingOwnerRef(String owner) {
      if (owner != null && !owner.isBlank()) {
         String s = owner.trim();
         int colon = s.indexOf(58);
         if (colon > 0) {
            String type = s.substring(0, colon).toLowerCase(Locale.ROOT);
            String id = s.substring(colon + 1).trim();
            if (type.equals("company")) {
               String key = this.canonicalCompanyKey(id);
               return "company:" + (key == null ? id.toLowerCase(Locale.ROOT) : key.toLowerCase(Locale.ROOT));
            } else if (type.equals("bank")) {
               return "bank:" + id.toLowerCase(Locale.ROOT);
            } else if (type.equals("authority")) {
               return "institution:" + id.toLowerCase(Locale.ROOT);
            } else {
               return !type.equals("state") && !type.equals("country")
                  ? type + ":" + id.toLowerCase(Locale.ROOT)
                  : "jurisdiction:" + id.toLowerCase(Locale.ROOT);
            }
         } else {
            try {
               return "player:" + UUID.fromString(s);
            } catch (Exception ignored) {
               return s;
            }
         }
      } else {
         return owner;
      }
   }

   public String ownerDisplayForRef(String ownerRef) {
      String normalized = this.normalizeExistingOwnerRef(ownerRef);
      if (normalized != null && !normalized.isBlank()) {
         String[] parts = normalized.split(":", 2);
         if (parts.length < 2) {
            return normalized;
         }

         return switch (parts[0].toLowerCase(Locale.ROOT)) {
            case "company" -> ViceDisplayApi.label("company", parts[1]);
            case "institution" -> ViceDisplayApi.label("institution", parts[1]);
            case "authority" -> ViceDisplayApi.label("authority", parts[1]);
            case "player" -> VicePersonDirectory.INSTANCE.displayName(parts[1]);
            default -> normalized;
         };
      } else {
         return "Unknown Owner";
      }
   }

   private String normalizeAccountType(String type) {
      return type != null && !type.isBlank() ? type.toUpperCase(Locale.ROOT).replaceAll("[^A-Z_]", "_") : "PERSONAL";
   }

   private String randomIbanLike(MoneyState.Bank b) {
      String id;
      do {
         id = b.countryCode + b.bankCode + String.format("%010d", Math.abs(RNG.nextLong()) % 10000000000L);
      } while (this.accounts.containsKey(id));

      return id;
   }

   private String cleanCountry(String s) {
      s = s.toUpperCase(Locale.ROOT).replaceAll("[^A-Z]", "");
      if (s.length() < 2) {
         s = "MC";
      }

      return s.substring(0, 2);
   }

   private String cleanBankCode(String s) {
      s = s.toUpperCase(Locale.ROOT).replaceAll("[^A-Z]", "");
      if (s.length() < 4) {
         s = (s + "BANK").substring(0, 4);
      }

      return s.substring(0, 4);
   }

   public String accountPublicInfo(String account) {
      MoneyState.Account a = this.accounts.get(account);
      if (a == null) {
         return "§cUnknown account.";
      }

      MoneyState.Bank b = this.banks.get(a.bank);
      String owner = this.ownerDisplayForAccount(account, a.owner);
      String company = this.companyForAccount(account);
      return "§bAccount: §f"
         + a.id
         + this.aliasSuffix(a.id)
         + "\n§7Owner: §f"
         + owner
         + (company == null ? "" : "\n§7Company: §f" + company)
         + "\n§7Bank: §f"
         + (b == null ? a.bank : b.name)
         + " §7("
         + a.bank
         + ")\n§7Currency: §f"
         + a.currency
         + " §7Country: §f"
         + (b == null ? "?" : b.countryCode)
         + "\n§7Type: §f"
         + a.type;
   }

   public List<String> accountHistory(String account, UUID actor) {
      MoneyState.Account a = this.accounts.get(account);
      if (a == null) {
         return List.of("§cUnknown account.");
      }

      if (!this.canAccessAccount(account, actor)) {
         return List.of("§cNo access to private account history.");
      }

      List<MoneyState.Transaction> list = this.history.getOrDefault(account, List.of());
      if (list.isEmpty()) {
         return List.of("§7No transactions.");
      }

      List<String> out = new ArrayList<>();
      int start = Math.max(0, list.size() - 10);

      for (int i = start; i < list.size(); i++) {
         MoneyState.Transaction t = list.get(i);
         out.add("§7#" + t.id + " §f" + t.type + " §b" + formatAmount(t.amount, t.currency) + " §7" + t.from + " → " + t.to + " §8" + t.reason);
      }

      return out;
   }

   public MoneyState.Card issueCard(String bank, UUID issuer, UUID owner, String account, String pin, String color, String type) {
      return this.issueCard(bank, issuer, owner, account, pin, color, type, -1L, -1.0);
   }

   public MoneyState.Card issueCard(
      String bank, UUID issuer, UUID owner, String account, String pin, String color, String type, long creditLimit, double interestRate
   ) {
      String normalizedType = type == null ? "DEBIT" : type.toUpperCase(Locale.ROOT);
      if ("CREDIT".equalsIgnoreCase(normalizedType)) {
         if (creditLimit <= 0L) {
            return null;
         }

         double apr = Math.max(0.0, interestRate);
         return this.issueCreditCard(bank, issuer, owner, account, creditLimit, apr, color);
      } else {
         bank = bank.toUpperCase(Locale.ROOT);
         MoneyState.Account a = this.accounts.get(account);
         if (a != null && a.bank.equals(bank) && this.bankCan(bank, issuer, "ISSUE_CARD")) {
            String id = this.randomCard();
            MoneyState.Card c = new MoneyState.Card(id, bank, account, owner.toString(), pin, color, false, normalizedType);
            this.cards.put(id, c);
            this.record(account, "ISSUE_CARD", "BANK:" + bank, account, 0L, a.currency, "Card issued " + id);
            this.save();
            return c;
         } else {
            return null;
         }
      }
   }

   private String randomCard() {
      String id;
      do {
         id = "5" + (100000000000000L + Math.abs(RNG.nextLong()) % 900000000000000L);
      } while (this.cards.containsKey(id));

      return id;
   }

   public boolean freezeCard(String bank, UUID issuer, String card, boolean frozen) {
      bank = bank.toUpperCase(Locale.ROOT);
      MoneyState.Card c = this.cards.get(card);
      if (c != null && c.bank.equals(bank) && this.bankCan(bank, issuer, "ISSUE_CARD")) {
         c.frozen = frozen;
         this.save();
         return true;
      } else {
         return false;
      }
   }

   public boolean setExpress(UUID player, String card) {
      MoneyState.Card c = this.cards.get(card);
      if (c != null && c.owner.equals(player.toString()) && !c.frozen) {
         this.expressCard.put(player, card);
         this.save();
         return true;
      } else {
         return false;
      }
   }

   public boolean bindAtm(class_1937 w, class_2338 near, String bank, String currency, UUID issuer) {
      bank = bank.toUpperCase(Locale.ROOT);
      class_2338 atmPos = this.findNearestBlock(w, near, 6, ModBlocks.ATM);
      if (atmPos == null) {
         return false;
      } else if (this.bankCan(bank, issuer, "MANAGE_ATM") && this.currencies.containsKey(currency.toUpperCase(Locale.ROOT))) {
         this.atms
            .put(
               this.key(w, atmPos),
               new MoneyState.Atm(bank, currency.toUpperCase(Locale.ROOT), this.key(w, atmPos), this.banks.get(bank).fixedFee, this.banks.get(bank).percentFee)
            );
         this.save();
         return true;
      } else {
         return false;
      }
   }

   public boolean bindPos(class_1937 w, class_2338 near, String account, UUID actor, String actorName) {
      class_2338 pos = this.findNearestBlock(w, near, 6, ModBlocks.POS_TERMINAL);
      MoneyState.Account a = this.accounts.get(account);
      if (pos != null && a != null && this.canAccessAccount(account, actor)) {
         String display = this.ownerDisplayForAccount(account, actorName);
         this.posTerminals.put(this.key(w, pos), new MoneyState.PosTerminal(account, actor.toString(), display, this.key(w, pos)));
         this.save();
         return true;
      } else {
         return false;
      }
   }

   public boolean unlinkNearestPos(class_1937 w, class_2338 near, UUID actor) {
      class_2338 pos = this.findNearestBoundPos(w, near, 16, actor);
      if (pos == null) {
         return false;
      } else {
         String posKey = this.key(w, pos);
         MoneyState.PosTerminal t = this.posTerminals.get(posKey);
         if (t != null && this.canAccessAccount(t.account, actor)) {
            this.removePosTerminal(posKey);
            this.save();
            return true;
         } else {
            return false;
         }
      }
   }

   public boolean authorizeAccountCharge(UUID actor, String account, UUID target) {
      MoneyState.Account a = this.accounts.get(account);
      if (a != null && target != null && this.canAccessAccount(account, actor)) {
         if (a.allowed == null) {
            a.allowed = new HashSet<>();
         }

         a.allowed.add(target.toString());
         this.save();
         return true;
      } else {
         return false;
      }
   }

   public boolean createCharge(class_1937 w, class_2338 near, UUID actor, long amount) {
      return this.createCharge(w, near, actor, amount, "POS payment");
   }

   public boolean createCharge(class_1937 w, class_2338 near, UUID actor, long amount, String reason) {
      if (amount <= 0L) {
         return false;
      }

      class_2338 pos = this.findNearestBoundPos(w, near, 16, actor);
      if (pos == null) {
         return false;
      }

      String posKey = this.key(w, pos);
      MoneyState.PosTerminal t = this.posTerminals.get(posKey);
      if (t != null && this.canAccessAccount(t.account, actor)) {
         MoneyState.PosCharge existing = this.posCharges.get(posKey);
         if (existing != null && existing.expires >= System.currentTimeMillis()) {
            return false;
         }

         this.posCharges.put(posKey, new MoneyState.PosCharge(amount, actor.toString(), System.currentTimeMillis() + 120000L, reason));
         this.save();
         return true;
      } else {
         return false;
      }
   }

   public boolean cancelPosCharge(class_1937 w, class_2338 near, UUID actor) {
      class_2338 pos = this.findNearestBoundPos(w, near, 16, actor);
      if (pos == null) {
         return false;
      }

      String posKey = this.key(w, pos);
      MoneyState.PosTerminal t = this.posTerminals.get(posKey);
      if (t != null && this.canAccessAccount(t.account, actor)) {
         boolean ok = this.posCharges.remove(posKey) != null;
         if (ok) {
            this.save();
         }

         return ok;
      } else {
         return false;
      }
   }

   public String posStatus(class_1937 w, class_2338 near, UUID actor) {
      class_2338 pos = this.findNearestBoundPos(w, near, 16, actor);
      if (pos == null) {
         return "§cNo authorized POS terminal nearby.";
      }

      String posKey = this.key(w, pos);
      MoneyState.PosTerminal t = this.posTerminals.get(posKey);
      if (t == null) {
         return "§cNo bound POS terminal nearby.";
      }

      MoneyState.Account a = this.accounts.get(t.account);
      MoneyState.PosCharge ch = this.posCharges.get(posKey);
      StringBuilder sb = new StringBuilder();
      sb.append("§bPOS Terminal\n§7Position: §f")
         .append(posKey)
         .append("\n§7Merchant: §f")
         .append(this.ownerDisplayForAccount(t.account, t.ownerName))
         .append("\n§7Account: §f")
         .append(t.account)
         .append(this.aliasSuffix(t.account))
         .append("\n§7Currency: §f")
         .append(a == null ? "?" : a.currency);
      if (ch != null && ch.expires >= System.currentTimeMillis()) {
         sb.append("\n§7Active charge: §f").append(formatAmount(ch.amount, a == null ? "" : a.currency)).append(" §8").append(ch.reason);
      } else {
         sb.append("\n§7Active charge: §fnone");
      }

      return sb.toString();
   }

   public MoneyState.PosTerminal nearestAuthorizedPos(class_1937 w, class_2338 near, UUID actor) {
      class_2338 pos = this.findNearestBoundPos(w, near, 16, actor);
      return pos == null ? null : this.posTerminals.get(this.key(w, pos));
   }

   public String companyNameForActor(UUID actor) {
      MoneyState.Company found = null;

      for (MoneyState.Company c : this.companies.values()) {
         if (c != null && this.companyAuth(c.name, actor) && this.companyDefaultAccount(c) != null) {
            if (found != null) {
               return null;
            }

            found = c;
         }
      }

      return found == null ? null : found.name;
   }

   public String requestCompanyMandateFromNearestPos(class_1937 w, class_2338 near, UUID companyActor, UUID payer, long amount, String interval, String reason) {
      MoneyState.PosTerminal pt = this.nearestAuthorizedPos(w, near, companyActor);
      String company = pt == null ? null : this.companyForAccount(pt.account);
      if (company == null || company.isBlank()) {
         company = this.companyNameForActor(companyActor);
      }

      return company != null && !company.isBlank() ? this.requestCompanyMandate(companyActor, company, payer, amount, interval, reason) : null;
   }

   public String createCashReceiptFromNearestPos(class_1937 w, class_2338 near, UUID actor, long amount, String reason) {
      MoneyState.PosTerminal pt = this.nearestAuthorizedPos(w, near, actor);
      if (pt != null && pt.account != null && !pt.account.isBlank()) {
         String company = this.companyForAccount(pt.account);
         if (company != null && !company.isBlank()) {
            String location = this.locationLineForPosKey(pt.pos);
            MoneyState.Account a = this.accounts.get(pt.account);
            return a != null && amount > 0L && this.companyCan(company, actor, "BILL")
               ? this.createReceiptWithLocation(
                  "CASH",
                  pt.account,
                  amount,
                  a.currency,
                  "CASH",
                  null,
                  reason,
                  List.of(new MoneyState.ReceiptLine(reason != null && !reason.isBlank() ? reason : "Cash sale", amount, 1)),
                  company,
                  actor.toString(),
                  location
               )
               : null;
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   private String locationLineForPosKey(String posKey) {
      try {
         if (this.server != null && posKey != null && !posKey.isBlank()) {
            int split = posKey.lastIndexOf(58);
            if (split <= 0) {
               return "Unclaimed Territory";
            }

            String dim = posKey.substring(0, split);
            String[] xyz = posKey.substring(split + 1).split(",");
            if (xyz.length != 3) {
               return "Unclaimed Territory";
            }

            class_3218 world = this.server.method_3847(class_5321.method_29179(class_7924.field_41223, class_2960.method_60654(dim)));
            return world == null
               ? "Unclaimed Territory"
               : ViceLocationApi.getReceiptLocationLine(world, new class_2338(Integer.parseInt(xyz[0]), Integer.parseInt(xyz[1]), Integer.parseInt(xyz[2])));
         } else {
            return "Unclaimed Territory";
         }
      } catch (Exception e) {
         return "Unclaimed Territory";
      }
   }

   public String lastReceiptIdFor(UUID actor) {
      MoneyState.Receipt best = null;

      for (MoneyState.Receipt r : this.receipts.values()) {
         if (r != null) {
            MoneyState.Company c = this.findCompany(r.merchant);
            boolean can = actor.toString().equals(r.buyer) || c != null && this.companyAuth(c.name, actor);
            if (can && (best == null || r.time != null && best.time != null && r.time.compareTo(best.time) > 0)) {
               best = r;
            }
         }
      }

      return best == null ? null : best.id;
   }

   public String lastReceiptIdForNearestPos(class_1937 w, class_2338 near, UUID actor) {
      MoneyState.PosTerminal pt = this.nearestAuthorizedPos(w, near, actor);
      if (pt != null && pt.account != null) {
         MoneyState.Receipt best = null;

         for (MoneyState.Receipt r : this.receipts.values()) {
            if (r != null && pt.account.equals(r.merchantAccount)) {
               MoneyState.Company c = this.findCompany(r.merchant);
               boolean can = actor.toString().equals(r.buyer) || c != null && this.companyAuth(c.name, actor);
               if (can && (best == null || r.time != null && best.time != null && r.time.compareTo(best.time) > 0)) {
                  best = r;
               }
            }
         }

         return best == null ? this.lastReceiptIdFor(actor) : best.id;
      } else {
         return this.lastReceiptIdFor(actor);
      }
   }

   public MoneyState.PosTerminal posAt(class_1937 w, class_2338 p) {
      String k = this.key(w, p);
      if (!w.method_8320(p).method_27852(ModBlocks.POS_TERMINAL)) {
         this.removePosTerminal(k);
         return null;
      } else {
         return this.posTerminals.get(k);
      }
   }

   public MoneyState.PosCharge chargeAt(class_1937 w, class_2338 p) {
      String k = this.key(w, p);
      if (!w.method_8320(p).method_27852(ModBlocks.POS_TERMINAL)) {
         this.removePosTerminal(k);
         return null;
      } else {
         MoneyState.PosCharge c = this.posCharges.get(k);
         if (c != null && c.expires < System.currentTimeMillis()) {
            this.posCharges.remove(k);
            this.save();
            return null;
         } else {
            return c;
         }
      }
   }

   public void removePosTerminal(class_1937 w, class_2338 p) {
      this.removePosTerminal(this.key(w, p));
   }

   private void removePosTerminal(String posKey) {
      boolean changed = false;
      if (this.posTerminals.remove(posKey) != null) {
         changed = true;
      }

      if (this.posCharges.remove(posKey) != null) {
         changed = true;
      }

      Iterator<Entry<UUID, MoneyState.PendingPosPayment>> it = this.pendingPosPayment.entrySet().iterator();

      while (it.hasNext()) {
         Entry<UUID, MoneyState.PendingPosPayment> e = it.next();
         if (e.getValue() != null && posKey.equals(e.getValue().pos)) {
            it.remove();
            changed = true;
         }
      }

      if (changed) {
         this.save();
      }
   }

   private class_2338 findNearestBoundPos(class_1937 w, class_2338 near, int r, UUID actor) {
      class_2338 best = null;
      String bestKey = null;
      double bestDistance = Double.MAX_VALUE;
      String dim = w.method_27983().method_29177().toString() + ":";
      ArrayList<String> stale = new ArrayList<>();

      for (Entry<String, MoneyState.PosTerminal> e : this.posTerminals.entrySet()) {
         String k = e.getKey();
         MoneyState.PosTerminal t = e.getValue();
         if (t != null && t.account != null && k.startsWith(dim) && this.canAccessAccount(t.account, actor)) {
            class_2338 p = this.blockPosFromKey(k);
            if (p != null) {
               if (!w.method_8320(p).method_27852(ModBlocks.POS_TERMINAL)) {
                  stale.add(k);
               } else if (Math.abs(p.method_10263() - near.method_10263()) <= r
                  && Math.abs(p.method_10264() - near.method_10264()) <= r
                  && Math.abs(p.method_10260() - near.method_10260()) <= r) {
                  double d = p.method_10262(near);
                  if (d < bestDistance) {
                     bestDistance = d;
                     best = p;
                  }
               }
            }
         }
      }

      for (String k : stale) {
         this.removePosTerminal(k);
      }

      return best;
   }

   private class_2338 blockPosFromKey(String k) {
      try {
         int idx = k.lastIndexOf(58);
         if (idx >= 0 && idx + 1 < k.length()) {
            String[] parts = k.substring(idx + 1).split(",");
            return parts.length != 3 ? null : new class_2338(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
         } else {
            return null;
         }
      } catch (Exception ignored) {
         return null;
      }
   }

   public class_2338 findNearestBlock(class_1937 w, class_2338 p, int r, class_2248 block) {
      class_2338 best = null;
      double bd = Double.MAX_VALUE;

      for (int dx = -r; dx <= r; dx++) {
         for (int dy = -r; dy <= r; dy++) {
            for (int dz = -r; dz <= r; dz++) {
               class_2338 q = p.method_10069(dx, dy, dz);
               if (w.method_8320(q).method_27852(block)) {
                  double d = q.method_10262(p);
                  if (d < bd) {
                     bd = d;
                     best = q;
                  }
               }
            }
         }
      }

      return best;
   }

   public class_2338 findNearestAtmBlock(class_1937 w, class_2338 p, int r) {
      return this.findNearestBlock(w, p, r, ModBlocks.ATM);
   }

   public MoneyState.Atm atmAt(class_1937 w, class_2338 p) {
      return this.atms.get(this.key(w, p));
   }

   public String key(class_1937 w, class_2338 p) {
      return w.method_27983().method_29177() + ":" + p.method_10263() + "," + p.method_10264() + "," + p.method_10260();
   }

   public MoneyState.Atm nearestAtm(class_1937 w, class_2338 p) {
      class_2338 pos = this.findNearestAtmBlock(w, p, 6);
      return pos == null ? null : this.atmAt(w, pos);
   }

   public boolean selectAtmCard(UUID player, String cardId) {
      MoneyState.Card c = this.cards.get(cardId);
      if (c != null && !c.frozen && c.owner.equals(player.toString())) {
         this.selectedAtmCard.put(player, cardId);
         return true;
      } else {
         return false;
      }
   }

   public boolean withdraw(class_3222 p, class_1937 w, String cardId, long amount) {
      MoneyState.Card c = this.cards.get(cardId);
      if (c != null && !c.frozen && c.owner.equals(p.method_5667().toString())) {
         MoneyState.Atm atm = this.nearestAtm(w, p.method_24515());
         if (atm == null) {
            return false;
         }

         if ("CREDIT".equalsIgnoreCase(c.type)) {
            return this.creditCashAdvance(p, atm, cardId, amount);
         }

         MoneyState.Account a = this.accounts.get(c.account);
         if (a == null) {
            return false;
         }

         long fee = atm.bank.equals(c.bank) ? 0L : atm.fixedFee + (long)Math.ceil(amount * (atm.percentFee / 100.0));
         if (a.balance < amount + fee) {
            return false;
         }

         a.balance -= amount + fee;
         if (fee > 0L) {
            this.creditTreasury(atm.bank, fee, a.currency, "Foreign ATM fee");
         }

         MoneyState.Currency cur = this.currencies.get(a.currency);

         for (class_1799 s : CashItem.createDenominated(a.currency, Math.max(1L, amount / 100L), cur == null ? "green" : cur.color)) {
            p.method_31548().method_7394(s);
         }

         this.record(a.id, "ATM_WITHDRAW", a.id, "CASH", amount, a.currency, "ATM withdrawal");
         if (fee > 0L) {
            this.record(a.id, "ATM_FEE", a.id, this.bankTreasury(atm.bank), fee, a.currency, "Foreign ATM fee");
         }

         this.save();
         return true;
      } else {
         return false;
      }
   }

   public boolean creditCashAdvance(class_3222 p, MoneyState.Atm atm, String cardId, long amount) {
      MoneyState.Card c = this.cards.get(cardId);
      MoneyState.CreditLine cl = this.creditLines.get(cardId);
      MoneyState.Bank bank = c == null ? null : this.banks.get(c.bank);
      MoneyState.Account treasury = bank == null ? null : this.accounts.get(bank.treasuryAccount);
      if (c != null && cl != null && treasury != null && amount > 0L) {
         long treasuryDebit = this.convertedDebitAmount(cl.currency, atm.currency, amount);
         if (treasuryDebit <= 0L) {
            return false;
         }

         long cashAdvanceFee = (long)Math.ceil(treasuryDebit * 0.05);
         long foreignFeeInCredit = atm.bank.equals(c.bank)
            ? 0L
            : this.convertedDebitAmount(cl.currency, atm.currency, atm.fixedFee + (long)Math.ceil(amount * (atm.percentFee / 100.0)));
         if (foreignFeeInCredit < 0L) {
            foreignFeeInCredit = 0L;
         }

         long debtAdd = treasuryDebit + cashAdvanceFee + foreignFeeInCredit;
         if (cl.usedCredit + debtAdd <= cl.creditLimit && treasury.balance >= treasuryDebit) {
            treasury.balance -= treasuryDebit;
            cl.usedCredit += debtAdd;
            if (foreignFeeInCredit > 0L) {
               this.creditTreasury(atm.bank, atm.fixedFee + (long)Math.ceil(amount * (atm.percentFee / 100.0)), atm.currency, "Foreign credit ATM fee");
            }

            MoneyState.Currency cur = this.currencies.get(atm.currency);

            for (class_1799 s : CashItem.createDenominated(atm.currency, Math.max(1L, amount / 100L), cur == null ? "green" : cur.color)) {
               p.method_31548().method_7394(s);
            }

            this.record(treasury.id, "CREDIT_CASH_ADVANCE", treasury.id, "CASH", treasuryDebit, cl.currency, "Cash advance; debt +" + debtAdd);
            this.save();
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public boolean deposit(class_3222 p, String accountId, class_1799 cash) {
      MoneyState.Account a = this.accounts.get(accountId);
      CashItem.CashData d = CashItem.read(cash);
      if (a != null && d != null && this.canAccessAccount(accountId, p.method_5667()) && a.currency.equals(d.code())) {
         long amount = d.amount() * cash.method_7947() * 100L;
         a.balance += amount;
         cash.method_7939(0);
         this.record(a.id, "ATM_DEPOSIT", "CASH", a.id, amount, a.currency, "Cash deposit");
         this.save();
         return true;
      } else {
         return false;
      }
   }

   public boolean transfer(UUID actor, String from, String to, long amount) {
      return this.transfer(actor, from, to, amount, "Transfer");
   }

   public boolean transfer(UUID actor, String from, String to, long amount, String reason) {
      return this.transfer(actor, from, to, amount, reason, "");
   }

   public boolean transfer(UUID actor, String from, String to, long amount, String reason, String reference) {
      MoneyState.Account a = this.accounts.get(from);
      MoneyState.Account b = this.accounts.get(to);
      if (a == null || b == null || a.frozen || b.frozen || amount <= 0L || !AccountPermissionService.hasRight(from, actor, AccountRight.ACCOUNT_TRANSFER)) {
         return false;
      } else if (this.bankruptcyBlocksTransfer(from, reason)) {
         return false;
      } else {
         long debit = this.convertedDebitAmount(a.currency, b.currency, amount);
         if (debit > 0L && a.balance >= debit) {
            a.balance -= debit;
            b.balance += amount;
            this.record(a.id, "TRANSFER_OUT", a.id, b.id, debit, a.currency, reason, reference);
            this.record(b.id, "TRANSFER_IN", a.id, b.id, amount, b.currency, reason, reference);
            this.save();
            return true;
         } else {
            return false;
         }
      }
   }

   public boolean payFromCardDecimal(UUID actor, String cardId, String to, String amountText) {
      long amount = parseMinor(amountText);
      return amount > 0L && this.payFromCard(actor, cardId, to, amount);
   }

   public boolean payFromCardDecimal(UUID actor, String cardId, String to, double amount) {
      long minor = toMinor(amount);
      return minor > 0L && this.payFromCard(actor, cardId, to, minor);
   }

   public boolean payFromCard(UUID actor, String cardId, String to, long amount) {
      return this.payFromCard(actor, cardId, to, amount, "Card payment", null, false);
   }

   public boolean payFromCard(UUID actor, String cardId, String to, long amount, String reason, List<MoneyState.ReceiptLine> lines, boolean makeReceipt) {
      return this.payFromCard(actor, cardId, to, amount, reason, lines, makeReceipt, "");
   }

   public boolean payFromCard(
      UUID actor, String cardId, String to, long amount, String reason, List<MoneyState.ReceiptLine> lines, boolean makeReceipt, String location
   ) {
      MoneyState.Card c = this.cards.get(cardId);
      if (c == null || c.frozen || !c.owner.equals(actor.toString())) {
         return false;
      }

      if (this.exceedsCardLimits(c, amount)) {
         return false;
      }

      if ("CREDIT".equalsIgnoreCase(c.type)) {
         boolean ok = this.payFromCreditCard(actor, cardId, to, amount, reason == null ? "Credit card payment" : reason);
         if (ok && makeReceipt) {
            this.createReceiptWithLocation(
               actor.toString(),
               to,
               amount,
               this.accounts.get(to) == null ? null : this.accounts.get(to).currency,
               "CREDIT_CARD",
               cardId,
               reason,
               lines,
               null,
               null,
               location
            );
         }

         return ok;
      } else {
         MoneyState.Account from = this.accounts.get(c.account);
         MoneyState.Account dest = this.accounts.get(to);
         if (from != null && dest != null) {
            long debit = this.convertedDebitAmount(from.currency, dest.currency, amount);
            if (debit > 0L && from.balance >= debit) {
               from.balance -= debit;
               dest.balance += amount;
               this.record(from.id, "CARD_PAYMENT_OUT", from.id, dest.id, debit, from.currency, reason == null ? "Card payment" : reason);
               this.record(dest.id, "CARD_PAYMENT_IN", from.id, dest.id, amount, dest.currency, reason == null ? "Card payment" : reason);
               if (makeReceipt) {
                  this.createReceiptWithLocation(actor.toString(), dest.id, amount, dest.currency, "CARD", cardId, reason, lines, null, null, location);
               }

               this.save();
               return true;
            } else {
               return false;
            }
         } else {
            return false;
         }
      }
   }

   public boolean payFromCreditCard(UUID actor, String cardId, String to, long amount, String reason) {
      MoneyState.Card c = this.cards.get(cardId);
      MoneyState.CreditLine cl = this.creditLines.get(cardId);
      MoneyState.Account dest = this.accounts.get(to);
      MoneyState.Bank bank = c == null ? null : this.banks.get(c.bank);
      MoneyState.Account treasury = bank == null ? null : this.accounts.get(bank.treasuryAccount);
      if (c != null && cl != null && dest != null && treasury != null && !c.frozen && "ACTIVE".equalsIgnoreCase(cl.status)) {
         if (!c.owner.equals(actor.toString())) {
            return false;
         } else {
            long debit = this.convertedDebitAmount(cl.currency, dest.currency, amount);
            if (debit > 0L && cl.usedCredit + debit <= cl.creditLimit && treasury.balance >= debit) {
               treasury.balance -= debit;
               dest.balance += amount;
               cl.usedCredit += debit;
               this.record(treasury.id, "CREDIT_SETTLEMENT_OUT", treasury.id, dest.id, debit, cl.currency, reason);
               this.record(dest.id, "CREDIT_SETTLEMENT_IN", treasury.id, dest.id, amount, dest.currency, reason);
               this.save();
               return true;
            } else {
               return false;
            }
         }
      } else {
         return false;
      }
   }

   public long convertedDebitAmount(String fromCurrency, String toCurrency, long targetAmount) {
      if (fromCurrency == null || toCurrency == null || targetAmount <= 0L) {
         return -1L;
      }

      if (fromCurrency.equals(toCurrency)) {
         return targetAmount;
      }

      double spread = Math.max(0.0, this.currencies.getOrDefault(fromCurrency, new MoneyState.Currency()).fxSpread);
      MoneyState.Currency from = this.currencies.get(fromCurrency);
      MoneyState.Currency to = this.currencies.get(toCurrency);
      long base = -1L;
      if (from != null && from.rates != null && from.rates.containsKey(toCurrency)) {
         double r = from.rates.get(toCurrency);
         if (r > 0.0) {
            base = (long)Math.ceil(targetAmount / r);
         }
      } else if (to != null && to.rates != null && to.rates.containsKey(fromCurrency)) {
         double r = to.rates.get(fromCurrency);
         if (r > 0.0) {
            base = (long)Math.ceil(targetAmount * r);
         }
      }

      return base < 0L ? -1L : (long)Math.ceil(base * (1.0 + spread));
   }

   public String cardDebitCurrency(String cardId) {
      MoneyState.Card c = this.cards.get(cardId);
      if (c == null) {
         return null;
      }

      if ("CREDIT".equalsIgnoreCase(c.type)) {
         MoneyState.CreditLine cl = this.creditLines.get(cardId);
         if (cl != null && cl.currency != null && !cl.currency.isBlank()) {
            return cl.currency;
         }

         MoneyState.Bank b = this.banks.get(c.bank);
         if (b != null && b.currency != null && !b.currency.isBlank()) {
            return b.currency;
         }
      }

      MoneyState.Account from = this.accounts.get(c.account);
      return from == null ? null : from.currency;
   }

   public long cardDebitAmountForCurrency(String cardId, String targetCurrency, long targetAmount) {
      String debitCurrency = this.cardDebitCurrency(cardId);
      return debitCurrency != null && targetCurrency != null && !targetCurrency.isBlank()
         ? this.convertedDebitAmount(debitCurrency, targetCurrency.toUpperCase(Locale.ROOT), targetAmount)
         : -1L;
   }

   public String cardConversionInfoForCurrency(String cardId, String targetCurrency, long amount) {
      String debitCurrency = this.cardDebitCurrency(cardId);
      if (debitCurrency != null && targetCurrency != null && !targetCurrency.isBlank()) {
         targetCurrency = targetCurrency.toUpperCase(Locale.ROOT);
         long debit = this.convertedDebitAmount(debitCurrency, targetCurrency, amount);
         if (debit < 0L) {
            return " §c(no FX rate from " + debitCurrency + " to " + targetCurrency + ")";
         } else {
            return debitCurrency.equals(targetCurrency) ? "" : " §7(= " + formatAmount(debit, debitCurrency) + " incl. FX spread)";
         }
      } else {
         return "";
      }
   }

   public String conversionInfo(String cardId, String to, long amount) {
      MoneyState.Account dest = this.accounts.get(to);
      return dest == null ? "" : this.cardConversionInfoForCurrency(cardId, dest.currency, amount);
   }

   public boolean startPosPayment(UUID player, String posKey, String cardId) {
      if (posKey != null && cardId != null) {
         MoneyState.Card c = this.cards.get(cardId);
         if (c != null && !c.frozen && c.owner.equals(player.toString())) {
            this.pendingPosPayment.put(player, new MoneyState.PendingPosPayment(posKey, cardId, System.currentTimeMillis() + 120000L));
            this.save();
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public boolean confirmPosPayment(class_3222 p) {
      MoneyState.PendingPosPayment pp = this.pendingPosPayment.remove(p.method_5667());
      if (pp != null && pp.expires >= System.currentTimeMillis()) {
         MoneyState.PosTerminal t = this.posTerminals.get(pp.pos);
         MoneyState.PosCharge ch = this.posCharges.get(pp.pos);
         if (t != null && ch != null && ch.expires >= System.currentTimeMillis()) {
            boolean ok = this.payFromCard(
               p.method_5667(),
               pp.card,
               t.account,
               ch.amount,
               ch.reason == null ? "POS payment" : ch.reason,
               List.of(new MoneyState.ReceiptLine(ch.reason == null ? "POS payment" : ch.reason, ch.amount, 1)),
               true,
               this.locationLineForPosKey(pp.pos)
            );
            if (ok) {
               this.posCharges.remove(pp.pos);
               this.save();
            } else {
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

   public boolean canAccessAccount(String account, UUID actor) {
      MoneyState.Account a = this.accounts.get(account);
      if (a != null && actor != null) {
         String actorId = actor.toString();
         String normalizedPlayer = "player:" + actorId;
         String owner = this.normalizeExistingOwnerRef(a.owner);
         if (a.allowed == null) {
            a.allowed = new HashSet<>();
         }

         if (a.owner == null
            || !a.owner.equals(actorId)
               && !a.owner.equals(normalizedPlayer)
               && !Objects.equals(owner, normalizedPlayer)
               && !this.ownerRefsEquivalent(a.owner, normalizedPlayer)
               && !a.allowed.contains(actorId)
               && !a.allowed.contains(normalizedPlayer)) {
            MoneyState.Bank b = this.banks.get(a.bank);
            if (b == null || !b.owner.equals(actorId) && (b.staff == null || !b.staff.contains(actorId))) {
               for (MoneyState.Company c : this.companies.values()) {
                  if (this.companyHasAccount(c, account) && this.companyAuth(c.name, actor)) {
                     return true;
                  }
               }

               return false;
            } else {
               return true;
            }
         } else {
            return true;
         }
      } else {
         return false;
      }
   }

   public boolean transferWithContext(
      ViceActionContext ctx, String from, String to, long amount, String reason, String reference, String outType, String inType
   ) {
      if (ctx == null) {
         return false;
      }

      String fromOwner = this.accountOwnerRef(from);
      return ctx.actorPlayerUuid != null && fromOwner != null && !ViceOwnerRefService.canAct(ctx.actorPlayerUuid, fromOwner, "transfer")
         ? false
         : this.transferSystem(from, to, amount, reason, reference, outType, inType);
   }

   public String accountCurrency(String account) {
      MoneyState.Account a = this.accounts.get(account);
      return a == null ? "" : a.currency;
   }

   public boolean transferSystem(String from, String to, long amount, String reason, String reference, String outType, String inType) {
      MoneyState.Account a = this.accounts.get(from);
      MoneyState.Account b = this.accounts.get(to);
      if (a == null || b == null || a.frozen || b.frozen || amount <= 0L) {
         return false;
      } else if (this.bankruptcyBlocksTransfer(from, reason)) {
         return false;
      } else {
         long debit = this.convertedDebitAmount(a.currency, b.currency, amount);
         if (debit > 0L && a.balance >= debit) {
            a.balance -= debit;
            b.balance += amount;
            this.record(a.id, outType != null && !outType.isBlank() ? outType : "SYSTEM_TRANSFER_OUT", a.id, b.id, debit, a.currency, reason, reference);
            this.record(b.id, inType != null && !inType.isBlank() ? inType : "SYSTEM_TRANSFER_IN", a.id, b.id, amount, b.currency, reason, reference);
            this.save();
            return true;
         } else {
            return false;
         }
      }
   }

   private boolean bankruptcyBlocksTransfer(String accountId, String reason) {
      String owner = this.accountOwnerRef(accountId);
      if (owner != null && !owner.isBlank()) {
         String r = reason == null ? "" : reason.toLowerCase(Locale.ROOT);
         return !r.contains("bankruptcy")
               && !r.contains("court")
               && !r.contains("trustee")
               && !r.contains("tax")
               && !r.contains("wage")
               && !r.contains("payroll")
            ? ViceExpansion072State.INSTANCE
               .hasActiveRecord(
                  ViceExpansion072State.INSTANCE.bankruptcyCases,
                  "ownerRef",
                  owner,
                  "COMPANY_BANKRUPTCY_FILE",
                  "COMPANY_BANKRUPTCY_LIQUIDATE",
                  "PLAYER_BANKRUPTCY_FILE"
               )
            : false;
      } else {
         return false;
      }
   }

   private boolean companyHasAccount(MoneyState.Company c, String account) {
      if (c == null || account == null) {
         return false;
      } else {
         return !account.equals(c.account) && !account.equals(c.defaultAccount) ? c.accounts != null && c.accounts.contains(account) : true;
      }
   }

   public String ownerDisplayForAccount(String account, String fallback) {
      for (MoneyState.Company c : this.companies.values()) {
         if (this.companyHasAccount(c, account)) {
            return c.name;
         }
      }

      for (MoneyState.Bank b : this.banks.values()) {
         if (b.treasuryAccount != null && b.treasuryAccount.equals(account)) {
            return b.name;
         }
      }

      MoneyState.Account a = this.accounts.get(account);
      if (a != null) {
         return this.ownerDisplayForRef(a.owner);
      } else {
         return fallback != null ? fallback : account;
      }
   }

   public String companyForAccount(String account) {
      for (MoneyState.Company c : this.companies.values()) {
         if (this.companyHasAccount(c, account)) {
            return c.name;
         }
      }

      return null;
   }

   public boolean createCompany(String name, UUID owner) {
      return false;
   }

   public boolean createCompanyInJurisdiction(String name, String jurisdictionCode, UUID owner) {
      String key = name.toUpperCase(Locale.ROOT);
      if (this.companies.containsKey(key)) {
         return false;
      }

      ViceCoreState.Institution institution = ViceCompanyService.createCompany(name, jurisdictionCode, owner, "vice-economy");
      if (institution == null) {
         return false;
      }

      MoneyState.Company c = new MoneyState.Company(name, null, owner.toString(), new HashSet<>());
      c.defaultAccount = null;
      c.accounts = new HashSet<>();
      c.roles = new HashMap<>();
      c.status = "ACTIVE";
      c.coreEntityId = institution.id;
      c.jurisdictionId = institution.jurisdictionId;
      this.companies.put(key, c);
      this.save();
      return true;
   }

   public boolean createCompany(String name, String account, UUID owner) {
      MoneyState.Account a = this.accounts.get(account);
      String jurisdictionCode = a != null && a.bank != null && this.banks.get(a.bank) != null ? this.banks.get(a.bank).countryCode : "";
      return !this.createCompanyInJurisdiction(name, jurisdictionCode, owner) ? false : this.linkCompanyAccount(name, account, owner, true);
   }

   public MoneyState.Company findCompany(String name) {
      String key = this.canonicalCompanyKey(name);
      return key == null ? null : this.companies.get(key);
   }

   public String canonicalCompanyKey(String input) {
      if (input == null) {
         return null;
      }

      String cleaned = input.trim();
      if (cleaned.regionMatches(true, 0, "company:", 0, 8)) {
         cleaned = cleaned.substring(8).trim();
      }

      if (cleaned.startsWith("\"") && cleaned.endsWith("\"") || cleaned.startsWith("'") && cleaned.endsWith("'")) {
         cleaned = cleaned.substring(1, cleaned.length() - 1).trim();
      }

      if (cleaned.isBlank()) {
         return null;
      }

      String direct = cleaned.toUpperCase(Locale.ROOT);
      if (this.companies.containsKey(direct)) {
         return direct;
      }

      for (Entry<String, MoneyState.Company> e : this.companies.entrySet()) {
         MoneyState.Company c = e.getValue();
         if (c != null) {
            if (c.name != null && c.name.equalsIgnoreCase(cleaned)) {
               return e.getKey();
            }

            if (c.coreEntityId != null && c.coreEntityId.equalsIgnoreCase(cleaned)) {
               return e.getKey();
            }
         }
      }

      return null;
   }

   public String canonicalCompanyRef(String input) {
      String key = this.canonicalCompanyKey(input);
      return key == null ? null : "company:" + key;
   }

   public String companyCommandId(MoneyState.Company c) {
      if (c == null) {
         return null;
      }

      if (c.coreEntityId != null && !c.coreEntityId.isBlank()) {
         return c.coreEntityId;
      }

      for (Entry<String, MoneyState.Company> e : this.companies.entrySet()) {
         if (e.getValue() == c) {
            return e.getKey();
         }
      }

      return c.name == null ? null : c.name.toUpperCase(Locale.ROOT);
   }

   public String companyCommandId(String input) {
      MoneyState.Company c = this.findCompany(input);
      return this.companyCommandId(c);
   }

   private String companyDefaultAccount(MoneyState.Company c) {
      if (c == null) {
         return null;
      }

      if (c.defaultAccount != null && this.accounts.containsKey(c.defaultAccount)) {
         return c.defaultAccount;
      }

      if (c.account != null && this.accounts.containsKey(c.account)) {
         return c.account;
      }

      if (c.accounts != null) {
         for (String a : c.accounts) {
            if (this.accounts.containsKey(a)) {
               return a;
            }
         }
      }

      return null;
   }

   private String playerDefaultAccountForCurrency(UUID player, String currency) {
      String fallback = null;

      for (MoneyState.Account a : this.accounts.values()) {
         if (a != null && player.toString().equals(a.owner)) {
            if (fallback == null) {
               fallback = a.id;
            }

            if (currency == null || currency.isBlank() || currency.equalsIgnoreCase(a.currency)) {
               return a.id;
            }
         }
      }

      return fallback;
   }

   public boolean authorizeRegistryOfficial(UUID admin, UUID target) {
      this.registryOfficials.add(target.toString());
      this.save();
      return true;
   }

   public boolean isRegistryOfficial(UUID actor) {
      return this.registryOfficials.contains(actor.toString());
   }

   public boolean authorizeCompany(String company, UUID actor, UUID target) {
      return this.authorizeCompany(company, actor, target, "EMPLOYEE");
   }

   public boolean authorizeCompany(String company, UUID actor, UUID target, String role) {
      MoneyState.Company c = this.findCompany(company);
      if (c != null && this.companyCan(c.name, actor, "MANAGE_EMPLOYEES")) {
         if (c.employees == null) {
            c.employees = new HashSet<>();
         }

         if (c.roles == null) {
            c.roles = new HashMap<>();
         }

         String r = this.normalizeRole(role);
         c.employees.add(target.toString());
         c.roles.put(target.toString(), r);
         this.save();
         return true;
      } else {
         return false;
      }
   }

   public boolean revokeCompany(String company, UUID actor, UUID target) {
      MoneyState.Company c = this.findCompany(company);
      if (c != null && c.owner.equals(actor.toString())) {
         if (c.employees != null) {
            c.employees.remove(target.toString());
         }

         if (c.roles != null) {
            c.roles.remove(target.toString());
         }

         this.save();
         return true;
      } else {
         return false;
      }
   }

   private String normalizeRole(String role) {
      if (role != null && !role.isBlank()) {
         role = role.toUpperCase(Locale.ROOT).replaceAll("[^A-Z_]", "_");
         if (role.startsWith("COMPANY_")) {
            return role;
         }

         return switch (role) {
            case "OWNER", "MANAGER", "ACCOUNTANT", "CASHIER", "EMPLOYEE", "DIRECTOR", "CEO", "MANAGING_DIRECTOR", "AUTHORIZED_REPRESENTATIVE", "CONTROLLING_OWNER" -> role;
            default -> "EMPLOYEE";
         };
      } else {
         return "EMPLOYEE";
      }
   }

   public boolean companyAuth(String company, UUID actor) {
      MoneyState.Company c = this.findCompany(company);
      return c != null && (c.owner.equals(actor.toString()) || c.employees != null && c.employees.contains(actor.toString()));
   }

   public boolean companyCan(String company, UUID actor, String perm) {
      MoneyState.Company c = this.findCompany(company);
      if (c == null) {
         return false;
      }

      if (c.owner.equals(actor.toString())) {
         return true;
      }

      String role = c.roles == null ? null : c.roles.get(actor.toString());
      if (role == null && c.employees != null && c.employees.contains(actor.toString())) {
         role = "EMPLOYEE";
      }

      if (role == null) {
         return false;
      }

      if (role.equals(perm)) {
         return true;
      }

      if (role.equals("CONTROLLING_OWNER")) {
         return true;
      }

      boolean director = role.equals("DIRECTOR") || role.equals("CEO") || role.equals("MANAGING_DIRECTOR");
      if (perm != null && perm.startsWith("COMPANY_PROPERTY_")) {
         return !perm.equals("COMPANY_PROPERTY_SELL") && !perm.equals("COMPANY_PROPERTY_TRANSFER") && !perm.equals("COMPANY_PROPERTY_PLEDGE")
            ? director || role.equals("MANAGER") || role.equals("AUTHORIZED_REPRESENTATIVE")
            : false;
      }

      if ("COMPANY_SELL_MAJOR_ASSET".equals(perm)) {
         return false;
      }

      return switch (perm) {
         case "BILL" -> role.equals("MANAGER") || role.equals("ACCOUNTANT") || role.equals("CASHIER") || role.equals("EMPLOYEE");
         case "POS" -> role.equals("MANAGER") || role.equals("ACCOUNTANT") || role.equals("CASHIER");
         case "FINANCE", "ACCOUNT_VIEW", "ACCOUNT_TRANSFER", "ACCOUNT_STATEMENT" -> role.equals("MANAGER") || role.equals("ACCOUNTANT");
         case "MANAGE_EMPLOYEES" -> role.equals("MANAGER");
         case "ACCOUNTS", "ACCOUNT_LINK_TO_COMPANY", "ACCOUNT_UNLINK_FROM_COMPANY", "ACCOUNT_SET_DEFAULT" -> role.equals("MANAGER")
            || role.equals("ACCOUNTANT");
         case "REFUND" -> role.equals("MANAGER") || role.equals("ACCOUNTANT") || role.equals("CASHIER");
         case "PAYROLL", "ACCOUNT_PAYROLL" -> role.equals("MANAGER") || role.equals("ACCOUNTANT");
         default -> false;
      };
   }

   public boolean linkCompanyAccount(String company, String account, UUID actor, boolean makeDefault) {
      MoneyState.Company c = this.findCompany(company);
      MoneyState.Account a = this.accounts.get(account);
      if (c != null && a != null && this.companyCan(c.name, actor, "ACCOUNTS")) {
         if (this.canAccessAccount(account, actor) || a.owner != null && a.owner.equals("COMPANY:" + c.name.toUpperCase(Locale.ROOT))) {
            if (c.accounts == null) {
               c.accounts = new HashSet<>();
            }

            c.accounts.add(account);
            if (c.account == null) {
               c.account = account;
            }

            if (makeDefault || c.defaultAccount == null) {
               c.defaultAccount = account;
               c.account = account;
            }

            a.type = "BUSINESS";
            a.owner = "COMPANY:" + c.name.toUpperCase(Locale.ROOT);
            this.save();
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public boolean defaultCompanyAccount(String company, String account, UUID actor) {
      return this.linkCompanyAccount(company, account, actor, true);
   }

   public MoneyState.Account createBusinessAccount(String company, String bank, UUID actor) {
      MoneyState.Company c = this.findCompany(company);
      if (c == null) {
         return null;
      }

      bank = bank.toUpperCase(Locale.ROOT);
      MoneyState.Bank b = this.banks.get(bank);
      if (b != null && this.bankCan(bank, actor, "CREATE_ACCOUNT") && this.companyCan(c.name, actor, "ACCOUNTS")) {
         String companyOwner = this.canonicalCompanyRef(c.name);
         if (companyOwner == null) {
            companyOwner = "COMPANY:" + c.name.toUpperCase(Locale.ROOT);
         }

         String id = this.randomIbanLike(b);
         MoneyState.Account a = new MoneyState.Account(id, bank, b.currency, companyOwner, "BUSINESS", 0L, false, new HashSet<>());
         this.accounts.put(id, a);
         if (c.accounts == null) {
            c.accounts = new HashSet<>();
         }

         c.accounts.add(id);
         if (c.defaultAccount == null) {
            c.defaultAccount = id;
            c.account = id;
         }

         this.record(id, "CREATE_BUSINESS_ACCOUNT", "BANK:" + bank, id, 0L, a.currency, "Business account opened for " + c.name + " by " + actor);
         this.save();
         return a;
      } else {
         return null;
      }
   }

   public MoneyState.Company findCompanyPrefix(String text) {
      if (text == null) {
         return null;
      }

      String upper = text.toUpperCase(Locale.ROOT);
      MoneyState.Company best = null;
      int bestLen = -1;

      for (MoneyState.Company c : this.companies.values()) {
         String n = c.name.toUpperCase(Locale.ROOT);
         if ((upper.equals(n) || upper.startsWith(n + " ")) && n.length() > bestLen) {
            best = c;
            bestLen = n.length();
         }
      }

      return best;
   }

   public String companyInfo(String company) {
      MoneyState.Company c = this.findCompany(company);
      if (c == null) {
         return "§cUnknown company.";
      }

      String def = c.defaultAccount != null ? c.defaultAccount : (c.account == null ? "none" : c.account);
      String bank = "none";
      if (def != null && this.accounts.get(def) != null) {
         MoneyState.Bank b = this.banks.get(this.accounts.get(def).bank);
         bank = b == null ? this.accounts.get(def).bank : b.name;
      }

      String owner = this.ownerDisplayForRef(c.owner);
      String auth = this.readablePeople(c.employees, c.roles, 6);
      return "§bCompany: §f"
         + c.name
         + "\n§7Owner: §f"
         + owner
         + "\n§7Default account: §f"
         + def
         + this.aliasSuffix(def)
         + "\n§7Bank: §f"
         + bank
         + "\n§7Employees: §f"
         + (c.employees == null ? 0 : c.employees.size())
         + (auth.isBlank() ? "" : "\n§7Authorized: §f" + auth)
         + "\n§7Status: §f"
         + (c.status == null ? "ACTIVE" : c.status);
   }

   public List<String> companyEmployees(String company) {
      MoneyState.Company c = this.findCompany(company);
      if (c == null) {
         return List.of("§cUnknown company.");
      }

      if (c.employees != null && !c.employees.isEmpty()) {
         List<String> out = new ArrayList<>();

         for (String u : c.employees) {
            out.add("§b" + this.ownerDisplayForRef(u) + " §7role §f" + (c.roles == null ? "EMPLOYEE" : c.roles.getOrDefault(u, "EMPLOYEE")));
         }

         return out;
      } else {
         return List.of("§7No employees.");
      }
   }

   private String readablePeople(Set<String> uuids, Map<String, String> roles, int limit) {
      if (uuids != null && !uuids.isEmpty()) {
         List<String> names = new ArrayList<>();
         int shown = 0;

         for (String u : uuids) {
            if (u != null && !u.isBlank()) {
               String role = roles == null ? "" : roles.getOrDefault(u, "");
               names.add(this.ownerDisplayForRef(u) + (role.isBlank() ? "" : " (" + role + ")"));
               if (++shown >= limit) {
                  break;
               }
            }
         }

         int extra = uuids.size() - shown;
         return String.join(", ", names) + (extra > 0 ? " §7+" + extra + " more" : "");
      } else {
         return "";
      }
   }

   public String explainCreditIssueFailure(String bank, UUID issuer, UUID owner, String paymentAccount, long limit, double interestRate) {
      String bankKey = bank == null ? "" : bank.toUpperCase(Locale.ROOT);
      MoneyState.Bank b = this.banks.get(bankKey);
      MoneyState.Account pay = this.accounts.get(paymentAccount);
      if (b == null) {
         return "§cCould not issue credit card: unknown bank §f" + bankKey + "§c.";
      } else if (pay == null) {
         return "§cCould not issue credit card: repayment account §f" + paymentAccount + "§c does not exist.";
      } else if (!this.bankCan(bankKey, issuer, "ISSUE_CARD")) {
         return "§cCould not issue credit card: you are not authorized to issue cards for bank §f" + bankKey + "§c.";
      } else if (!this.ownerRefsEquivalent(pay.owner, "player:" + owner)) {
         return "§cCould not issue credit card: repayment account owner is §f"
            + this.ownerDisplayForRef(pay.owner)
            + "§c, not target player §f"
            + this.ownerDisplayForRef("player:" + owner)
            + "§c.";
      } else if (limit <= 0L) {
         return "§cCould not issue credit card: limit must be greater than 0.";
      } else if (interestRate < 0.0) {
         return "§cCould not issue credit card: interest cannot be negative.";
      } else {
         return b.treasuryAccount != null && this.accounts.containsKey(b.treasuryAccount)
            ? "§cCould not issue credit card: unknown validation failure."
            : "§cCould not issue credit card: bank has no valid treasury account.";
      }
   }

   public MoneyState.Card issueCreditCard(String bank, UUID issuer, UUID owner, String paymentAccount, long limit, double interestRate, String color) {
      bank = bank.toUpperCase(Locale.ROOT);
      MoneyState.Bank b = this.banks.get(bank);
      MoneyState.Account pay = this.accounts.get(paymentAccount);
      if (b != null && pay != null && this.bankCan(bank, issuer, "ISSUE_CARD") && this.ownerRefsEquivalent(pay.owner, "player:" + owner)) {
         String id = this.randomCard();
         MoneyState.Card c = new MoneyState.Card(id, bank, paymentAccount, owner.toString(), "0000", color, false, "CREDIT");
         MoneyState.CreditLine cl = new MoneyState.CreditLine(id, bank, owner.toString(), b.currency, limit, 0L, interestRate, 0L, "ACTIVE", paymentAccount);
         this.cards.put(id, c);
         this.creditLines.put(id, cl);
         this.record(b.treasuryAccount, "ISSUE_CREDIT_CARD", "BANK:" + bank, owner.toString(), 0L, b.currency, "Credit card issued " + id);
         this.save();
         return c;
      } else {
         return null;
      }
   }

   public boolean reduceCreditDebt(String cardId, long amount) {
      MoneyState.CreditLine cl = this.creditLines.get(cardId);
      if (cl != null && amount > 0L) {
         cl.usedCredit = Math.max(0L, cl.usedCredit - amount);
         if (cl.minimumDue > 0L) {
            cl.minimumDue = Math.max(0L, cl.minimumDue - amount);
         }

         this.save();
         return true;
      } else {
         return false;
      }
   }

   public boolean creditPay(UUID actor, String cardId, long amount) {
      MoneyState.CreditLine cl = this.creditLines.get(cardId);
      MoneyState.Card c = this.cards.get(cardId);
      if (cl != null && c != null && c.owner.equals(actor.toString()) && amount > 0L) {
         MoneyState.Card funding = this.cards.get(this.expressCard.get(actor));
         if (funding != null && !funding.id.equals(cardId)) {
            MoneyState.Bank b = this.banks.get(cl.bank);
            if (b == null) {
               return false;
            }

            boolean ok = this.payFromCard(actor, funding.id, b.treasuryAccount, Math.min(amount, cl.usedCredit));
            if (ok) {
               this.reduceCreditDebt(cardId, Math.min(amount, cl.usedCredit));
            }

            return ok;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public boolean creditPayFull(UUID actor, String cardId) {
      MoneyState.CreditLine cl = this.creditLines.get(cardId);
      return cl == null ? false : this.creditPay(actor, cardId, cl.usedCredit);
   }

   public boolean creditFreeze(String bank, UUID issuer, String cardId, boolean frozen) {
      MoneyState.Card c = this.cards.get(cardId);
      MoneyState.CreditLine cl = this.creditLines.get(cardId);
      bank = bank.toUpperCase(Locale.ROOT);
      if (c != null && cl != null && cl.bank.equals(bank) && this.bankCan(bank, issuer, "ISSUE_CARD")) {
         c.frozen = frozen;
         cl.status = frozen ? "FROZEN" : "ACTIVE";
         this.save();
         return true;
      } else {
         return false;
      }
   }

   public boolean creditLimit(String bank, UUID issuer, String cardId, long limit) {
      MoneyState.CreditLine cl = this.creditLines.get(cardId);
      bank = bank.toUpperCase(Locale.ROOT);
      if (cl != null && cl.bank.equals(bank) && this.bankCan(bank, issuer, "ISSUE_CARD") && limit >= cl.usedCredit) {
         cl.creditLimit = limit;
         this.save();
         return true;
      } else {
         return false;
      }
   }

   public boolean creditBill(class_3222 issuer, class_3222 customer, String cardId, long amount, String reason) {
      MoneyState.CreditLine cl = this.creditLines.get(cardId);
      MoneyState.Card c = this.cards.get(cardId);
      if (cl != null && c != null && amount > 0L && this.bankCan(cl.bank, issuer.method_5667(), "ISSUE_CARD")) {
         MoneyState.Bank b = this.banks.get(cl.bank);
         if (b == null) {
            return false;
         }

         this.pendingBills
            .put(
               customer.method_5667(),
               new MoneyState.PendingBill(
                  b.treasuryAccount,
                  Math.min(amount, cl.usedCredit),
                  b.name,
                  reason == null ? "Credit repayment" : reason,
                  System.currentTimeMillis() + 120000L,
                  "CREDIT_REPAYMENT",
                  cardId
               )
            );
         this.save();
         return true;
      } else {
         return false;
      }
   }

   public String creditInfo(String cardId, UUID viewer) {
      MoneyState.CreditLine cl = this.creditLines.get(cardId);
      MoneyState.Card c = this.cards.get(cardId);
      if (cl != null && c != null) {
         boolean owner = c.owner.equals(viewer.toString());
         boolean staff = this.bankCan(cl.bank, viewer, "VIEW_BANK");
         return !owner && !staff
            ? "§cNo access to credit card info."
            : "§bCredit Card: §f"
               + cardId
               + "\n§7Bank: §f"
               + cl.bank
               + " §7Currency: §f"
               + cl.currency
               + "\n§7Limit: §f"
               + formatAmount(cl.creditLimit, cl.currency)
               + " §7Used: §f"
               + formatAmount(cl.usedCredit, cl.currency)
               + " §7Available: §f"
               + formatAmount(Math.max(0L, cl.creditLimit - cl.usedCredit), cl.currency)
               + "\n§7APR: §f"
               + cl.interestRate
               + "% §7Minimum due: §f"
               + formatAmount(cl.minimumDue, cl.currency)
               + "\n§7Status: §f"
               + cl.status
               + "\n§7Repayment account: §f"
               + cl.paymentAccount;
      } else {
         return "§cUnknown credit card.";
      }
   }

   public List<String> accountInsight(String account, UUID viewer) {
      MoneyState.Account a = this.accounts.get(account);
      if (a == null) {
         return List.of("§cUnknown account.");
      }

      if (!this.bankCan(a.bank, viewer, "VIEW_BANK")) {
         return List.of("§cOnly bank employees can view account insight.");
      }

      List<String> out = new ArrayList<>();
      out.add("§bAccount Insight: §f" + a.id);
      out.add("§7Type: §f" + a.type + " §7Owner: §f" + this.ownerDisplayForAccount(a.id, a.owner));
      out.add("§7Bank: §f" + a.bank + " §7Currency: §f" + a.currency + " §7Balance: §f" + formatAmount(a.balance, a.currency) + " §7Frozen: §f" + a.frozen);
      out.add("§bLinked Cards:");

      for (MoneyState.Card c : this.cards.values()) {
         if (a.id.equals(c.account)) {
            out.add(
               "§7- §f"
                  + c.id
                  + " §8"
                  + c.type
                  + " §7status §f"
                  + (c.frozen ? "frozen" : "active")
                  + (this.expressCard.containsValue(c.id) ? " §aexpress" : "")
            );
         }
      }

      out.add("§bLinked Credit Lines:");

      for (MoneyState.CreditLine cl : this.creditLines.values()) {
         if (a.id.equals(cl.paymentAccount)) {
            out.add(
               "§7- §f"
                  + cl.card
                  + " §7limit §f"
                  + formatAmount(cl.creditLimit, cl.currency)
                  + " §7used §f"
                  + formatAmount(cl.usedCredit, cl.currency)
                  + " §7status §f"
                  + cl.status
            );
         }
      }

      List<MoneyState.Transaction> tx = this.history.getOrDefault(a.id, List.of());
      int start = Math.max(0, tx.size() - 5);

      for (int i = start; i < tx.size(); i++) {
         MoneyState.Transaction t = tx.get(i);
         out.add("§8#" + t.id + " §7" + t.type + " §f" + formatAmount(t.amount, t.currency) + " §8" + t.reason);
      }

      return out;
   }

   public boolean creditCycle(String bank, UUID issuer) {
      bank = bank.toUpperCase(Locale.ROOT);
      if (!this.bankCan(bank, issuer, "ISSUE_CARD")) {
         return false;
      }

      for (MoneyState.CreditLine cl : this.creditLines.values()) {
         if (bank.equals(cl.bank) && cl.usedCredit > 0L) {
            long interest = (long)Math.ceil(cl.usedCredit * (cl.interestRate / 100.0) / 12.0);
            cl.usedCredit += interest;
            cl.minimumDue = Math.max(1000L, (long)Math.ceil(cl.usedCredit * 0.1));
         }
      }

      this.save();
      return true;
   }

   public boolean createBill(class_3222 from, class_3222 to, long amount, String rest) {
      if (amount <= 0L) {
         return false;
      }

      String dest = null;
      String display = from.method_5477().getString();
      String reason = rest != null && !rest.isBlank() ? rest : "Payment";
      MoneyState.Company co = this.findCompanyPrefix(reason);
      if (co != null && this.companyCan(co.name, from.method_5667(), "BILL")) {
         dest = co.defaultAccount != null ? co.defaultAccount : co.account;
         display = co.name;
         reason = reason.length() > co.name.length() ? reason.substring(co.name.length()).trim() : "Payment";
      }

      if (dest == null) {
         String card = this.expressCard.get(from.method_5667());
         MoneyState.Card c = card == null ? null : this.cards.get(card);
         if (c == null) {
            return false;
         }

         dest = c.account;
      }

      MoneyState.Account a = this.accounts.get(dest);
      if (a == null) {
         return false;
      }

      this.pendingBills
         .put(
            to.method_5667(),
            new MoneyState.PendingBill(dest, amount, display, reason, System.currentTimeMillis() + 120000L, co != null ? "COMMERCIAL_BILL" : "NORMAL", null)
         );
      this.save();
      return true;
   }

   public boolean confirmAnyPayment(class_3222 p) {
      MoneyState.PendingBill b = this.pendingBills.remove(p.method_5667());
      if (b != null) {
         if (b.expires < System.currentTimeMillis()) {
            return false;
         }

         String card = this.expressCard.get(p.method_5667());
         if (card == null) {
            this.pendingBills.put(p.method_5667(), b);
            return false;
         }

         if ("CREDIT_REPAYMENT".equalsIgnoreCase(b.type) && card.equals(b.target)) {
            this.pendingBills.put(p.method_5667(), b);
            return false;
         }

         boolean commercial = "COMMERCIAL_BILL".equalsIgnoreCase(b.type);
         boolean ok = this.payFromCard(
            p.method_5667(),
            card,
            b.toAccount,
            b.amount,
            b.reason == null ? "Bill payment" : b.reason,
            commercial ? List.of(new MoneyState.ReceiptLine(b.reason == null ? "Bill payment" : b.reason, b.amount, 1)) : null,
            commercial
         );
         if (ok && "CREDIT_REPAYMENT".equalsIgnoreCase(b.type)) {
            this.reduceCreditDebt(b.target, b.amount);
         }

         if (!ok) {
            this.pendingBills.put(p.method_5667(), b);
         } else {
            this.save();
         }

         return ok;
      } else {
         return this.confirmPosPayment(p);
      }
   }

   public boolean declinePayment(UUID player) {
      boolean ok = this.pendingBills.remove(player) != null || this.pendingPosPayment.remove(player) != null;
      if (ok) {
         this.save();
      }

      return ok;
   }

   public MoneyState.PendingBill pendingBill(UUID p) {
      MoneyState.PendingBill b = this.pendingBills.get(p);
      if (b != null && b.expires < System.currentTimeMillis()) {
         this.pendingBills.remove(p);
         this.save();
         return null;
      } else {
         return b;
      }
   }

   public boolean adminAdd(String account, long amount) {
      MoneyState.Account a = this.accounts.get(account);
      if (a != null && amount > 0L) {
         a.balance += amount;
         MoneyState.Currency c = this.currencies.get(a.currency);
         if (c != null) {
            c.supply += amount;
         }

         this.record(a.id, "ADMIN_ADD", "ADMIN", a.id, amount, a.currency, "Admin money add");
         this.save();
         return true;
      } else {
         return false;
      }
   }

   public boolean adminTake(String account, long amount) {
      MoneyState.Account a = this.accounts.get(account);
      if (a != null && amount > 0L && a.balance >= amount) {
         a.balance -= amount;
         this.record(a.id, "ADMIN_TAKE", a.id, "ADMIN", amount, a.currency, "Admin money take");
         this.save();
         return true;
      } else {
         return false;
      }
   }

   public String cardInHand(class_3222 p) {
      String id = CardItem.cardId(p.method_6047());
      if (id == null) {
         id = CardItem.cardId(p.method_6079());
      }

      return id;
   }

   public List<MoneyState.Account> playerAccounts(UUID u) {
      List<MoneyState.Account> out = new ArrayList<>();

      for (MoneyState.Account a : this.accounts.values()) {
         if (a.owner.equals(u.toString())) {
            out.add(a);
         }
      }

      return out;
   }

   public List<MoneyState.Card> playerCards(UUID u) {
      List<MoneyState.Card> out = new ArrayList<>();

      for (MoneyState.Card c : this.cards.values()) {
         if (c.owner.equals(u.toString())) {
            out.add(c);
         }
      }

      return out;
   }

   public boolean createMandate(UUID actor, String from, String to, long amount, String reason) {
      if (this.canAccessAccount(from, actor) && this.accounts.containsKey(to) && amount > 0L) {
         String id = this.newRandomPublicId(this.mandates, 10);
         this.nextMandate++;
         MoneyState.DirectDebitMandate m = new MoneyState.DirectDebitMandate(id, from, to, amount, reason, actor.toString(), true);
         m.status = "ACTIVE";
         m.interval = "MANUAL";
         m.nextDue = 0L;
         m.acceptedBy = actor.toString();
         this.mandates.put(id, m);
         this.save();
         return true;
      } else {
         return false;
      }
   }

   public String requestMandate(UUID companyActor, String company, String payerAccount, String toAccount, long amount, String interval, String reason) {
      MoneyState.Company c = this.findCompany(company);
      MoneyState.Account from = this.accounts.get(payerAccount);
      MoneyState.Account to = this.accounts.get(toAccount);
      if (c != null && from != null && to != null && amount > 0L && this.companyHasAccount(c, toAccount) && this.companyCan(c.name, companyActor, "FINANCE")) {
         String id = this.newRandomPublicId(this.mandateRequests, 10);
         this.nextMandateRequest++;
         MoneyState.DirectDebitRequest r = new MoneyState.DirectDebitRequest(
            id, c.name, payerAccount, toAccount, amount, this.normInterval(interval), reason, companyActor.toString(), System.currentTimeMillis(), "PENDING"
         );
         r.currency = to.currency;
         this.mandateRequests.put(id, r);
         this.save();
         return id;
      } else {
         return null;
      }
   }

   public String requestCompanyMandate(UUID companyActor, String company, UUID payer, long amount, String interval, String reason) {
      MoneyState.Company c = this.findCompany(company);
      String toAccount = this.companyDefaultAccount(c);
      MoneyState.Account to = toAccount == null ? null : this.accounts.get(toAccount);
      if (c != null && to != null && amount > 0L && this.companyCan(c.name, companyActor, "FINANCE")) {
         String id = this.newRandomPublicId(this.mandateRequests, 10);
         this.nextMandateRequest++;
         MoneyState.DirectDebitRequest r = new MoneyState.DirectDebitRequest(
            id, c.name, "", toAccount, amount, this.normInterval(interval), reason, companyActor.toString(), System.currentTimeMillis(), "PENDING"
         );
         r.requestedPlayer = payer.toString();
         r.currency = to.currency;
         this.mandateRequests.put(id, r);
         this.save();
         return id;
      } else {
         return null;
      }
   }

   public boolean acceptMandate(UUID actor, String requestId) {
      return this.acceptMandate(actor, requestId, null);
   }

   public boolean acceptMandate(UUID actor, String requestId, String chosenAccount) {
      MoneyState.DirectDebitRequest r = this.mandateRequests.get(requestId);
      if (r != null && "PENDING".equals(r.status)) {
         if (r.requestedPlayer != null && !r.requestedPlayer.isBlank() && !r.requestedPlayer.equals(actor.toString())) {
            return false;
         }

         String fromAccount = r.fromAccount;
         if (chosenAccount != null && !chosenAccount.isBlank()) {
            fromAccount = chosenAccount;
         }

         if (fromAccount == null || fromAccount.isBlank()) {
            fromAccount = this.playerDefaultAccountForCurrency(actor, r.currency);
         }

         if (fromAccount != null && this.canAccessAccount(fromAccount, actor)) {
            MoneyState.Account from = this.accounts.get(fromAccount);
            MoneyState.Account to = this.accounts.get(r.toAccount);
            if (from != null && to != null && (r.currency == null || r.currency.isBlank() || r.currency.equalsIgnoreCase(from.currency))) {
               String id = this.newRandomPublicId(this.mandates, 10);
               this.nextMandate++;
               MoneyState.DirectDebitMandate m = new MoneyState.DirectDebitMandate(id, fromAccount, r.toAccount, r.amount, r.reason, r.createdBy, true);
               m.company = r.company;
               m.interval = r.interval;
               m.nextDue = this.nextDueFor(r.interval);
               m.status = "ACTIVE";
               m.acceptedBy = actor.toString();
               this.mandates.put(id, m);
               r.status = "ACCEPTED";
               r.mandateId = id;
               r.fromAccount = fromAccount;
               this.save();
               return true;
            } else {
               return false;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public boolean declineMandate(UUID actor, String requestId) {
      MoneyState.DirectDebitRequest r = this.mandateRequests.get(requestId);
      if (r != null && "PENDING".equals(r.status)) {
         boolean isRequestedPlayer = r.requestedPlayer != null && !r.requestedPlayer.isBlank() && r.requestedPlayer.equals(actor.toString());
         if (!isRequestedPlayer && !this.canAccessAccount(r.fromAccount, actor)) {
            return false;
         }

         r.status = "DECLINED";
         this.save();
         return true;
      } else {
         return false;
      }
   }

   public boolean cancelMandate(UUID actor, String mandateId) {
      MoneyState.DirectDebitMandate m = this.mandates.get(mandateId);
      if (m == null || !m.active) {
         return false;
      }

      if (!this.canAccessAccount(m.fromAccount, actor) && !this.canAccessAccount(m.toAccount, actor)) {
         return false;
      }

      m.active = false;
      m.status = "CANCELLED";
      this.save();
      return true;
   }

   public boolean runMandate(UUID actor, String mandateId) {
      MoneyState.DirectDebitMandate m = this.mandates.get(mandateId);
      if (m == null || !m.active) {
         return false;
      } else {
         return !this.canAccessAccount(m.toAccount, actor) ? false : this.runMandateInternal(m, true);
      }
   }

   private boolean runMandateInternal(MoneyState.DirectDebitMandate m, boolean advanceDue) {
      if (m != null && m.active) {
         MoneyState.Account from = this.accounts.get(m.fromAccount);
         MoneyState.Account to = this.accounts.get(m.toAccount);
         if (from != null && to != null && !this.amountInvalid(m.amount) && !from.frozen && !to.frozen) {
            long debit = this.convertedDebitAmount(from.currency, to.currency, m.amount);
            if (debit > 0L && from.balance >= debit) {
               from.balance -= debit;
               to.balance = to.balance + m.amount;
               this.record(from.id, "DIRECT_DEBIT_OUT", from.id, to.id, debit, from.currency, "Direct debit: " + m.reason);
               this.record(to.id, "DIRECT_DEBIT_IN", from.id, to.id, m.amount, to.currency, "Direct debit: " + m.reason);
               boolean loanRepayment = m.loanId != null && !m.loanId.isBlank();
               if (loanRepayment) {
                  this.applyLoanPayment(m.loanId, m.amount);
               } else if (this.isCompanyMerchantAccount(m.toAccount, m.company)) {
                  this.createReceipt(
                     m.fromAccount,
                     m.toAccount,
                     m.amount,
                     to.currency,
                     "DIRECT_DEBIT",
                     null,
                     m.reason,
                     List.of(new MoneyState.ReceiptLine("Direct debit: " + m.reason, m.amount, 1)),
                     this.companyForReceipt(m.toAccount, m.company),
                     null
                  );
               }

               if (advanceDue && !"MANUAL".equalsIgnoreCase(m.interval)) {
                  m.nextDue = this.nextDueFor(m.interval);
               }

               this.save();
               return true;
            } else {
               return false;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private boolean amountInvalid(long amount) {
      return amount <= 0L;
   }

   public int runDueMandates() {
      int n = 0;
      long now = System.currentTimeMillis();

      for (MoneyState.DirectDebitMandate m : this.mandates.values()) {
         if (m != null && m.active && m.nextDue > 0L && m.nextDue <= now) {
            if (this.runMandateInternal(m, true)) {
               n++;
            } else {
               m.lastFailure = now;
               m.nextDue = now + 86400000L;
            }
         }
      }

      this.save();
      return n;
   }

   public List<String> mandateList(UUID actor) {
      List<String> out = new ArrayList<>();

      for (MoneyState.DirectDebitRequest r : this.mandateRequests.values()) {
         if (this.canAccessAccount(r.fromAccount, actor) || this.canAccessAccount(r.toAccount, actor)) {
            out.add(
               "§eREQUEST "
                  + r.id
                  + " §7"
                  + r.fromAccount
                  + " → "
                  + r.toAccount
                  + " §f"
                  + formatAmount(r.amount, this.accounts.get(r.toAccount) == null ? "" : this.accounts.get(r.toAccount).currency)
                  + " §7"
                  + r.interval
                  + " §8"
                  + r.status
                  + " "
                  + r.reason
            );
         }
      }

      for (MoneyState.DirectDebitMandate m : this.mandates.values()) {
         if (this.canAccessAccount(m.fromAccount, actor) || this.canAccessAccount(m.toAccount, actor)) {
            out.add(
               "§b"
                  + m.id
                  + " §7"
                  + m.fromAccount
                  + " → "
                  + m.toAccount
                  + " §f"
                  + formatAmount(m.amount, this.accounts.get(m.toAccount) == null ? "" : this.accounts.get(m.toAccount).currency)
                  + " §7"
                  + (m.interval == null ? "MANUAL" : m.interval)
                  + " §8"
                  + (m.active ? "ACTIVE" : "INACTIVE")
                  + " "
                  + m.reason
            );
         }
      }

      if (out.isEmpty()) {
         out.add("§7No direct debit mandates.");
      }

      return out;
   }

   private String normInterval(String interval) {
      if (interval == null) {
         return "MONTHLY";
      }

      String x = interval.toUpperCase(Locale.ROOT);

      return switch (x) {
         case "HOURLY", "DAILY", "WEEKLY", "MONTHLY", "MANUAL" -> x;
         default -> "MONTHLY";
      };
   }

   private long nextDueFor(String interval) {
      long now = System.currentTimeMillis();

      return switch (this.normInterval(interval)) {
         case "HOURLY" -> now + 3600000L;
         case "DAILY" -> now + 86400000L;
         case "WEEKLY" -> now + 604800000L;
         case "MONTHLY" -> now + 2592000000L;
         default -> 0L;
      };
   }

   public String setPayroll(UUID actor, String company, String employeeAccount, String amountText, String interval, String fromAccount) {
      long amt = parseMinor(amountText);
      return this.setPayroll(actor, company, employeeAccount, amt, interval, fromAccount);
   }

   public String setPayroll(UUID actor, String company, String employeeAccount, long amount, String interval) {
      MoneyState.Company c = this.findCompany(company);
      String fromAccount = this.companyDefaultAccount(c);
      return this.setPayroll(actor, company, employeeAccount, amount, interval, fromAccount);
   }

   public boolean setPayrollAccount(UUID actor, String company, String payrollId, String fromAccount) {
      MoneyState.PayrollEntry e = this.payroll.get(payrollId);
      MoneyState.Company c = this.findCompany(company);
      MoneyState.Account src = this.accounts.get(fromAccount);
      if (e != null
         && c != null
         && src != null
         && e.company.equalsIgnoreCase(c.name)
         && this.companyHasAccount(c, fromAccount)
         && this.companyCan(c.name, actor, "PAYROLL")) {
         e.fromAccount = fromAccount;
         this.save();
         return true;
      } else {
         return false;
      }
   }

   public String setPayroll(UUID actor, String company, String employeeAccount, long amount, String interval, String fromAccount) {
      MoneyState.Company c = this.findCompany(company);
      MoneyState.Account emp = this.accounts.get(employeeAccount);
      MoneyState.Account src = this.accounts.get(fromAccount);
      if (c != null && emp != null && src != null && amount > 0L && this.companyHasAccount(c, fromAccount) && this.companyCan(c.name, actor, "PAYROLL")) {
         String id = this.newRandomPublicId(this.payroll, 10);
         this.nextPayroll++;
         this.payroll
            .put(
               id, new MoneyState.PayrollEntry(id, c.name, fromAccount, employeeAccount, amount, this.normInterval(interval), this.nextDueFor(interval), true)
            );
         this.save();
         return id;
      } else {
         return null;
      }
   }

   public boolean removePayroll(UUID actor, String id) {
      MoneyState.PayrollEntry e = this.payroll.get(id);
      if (e == null) {
         return false;
      }

      if (!this.companyCan(e.company, actor, "PAYROLL")) {
         return false;
      }

      e.active = false;
      this.save();
      return true;
   }

   public boolean runPayroll(UUID actor, String id) {
      MoneyState.PayrollEntry e = this.payroll.get(id);
      if (e != null && e.active && this.companyCan(e.company, actor, "PAYROLL")) {
         boolean ok = this.transfer(actor, e.fromAccount, e.employeeAccount, e.amount, "Salary from " + e.company);
         if (ok) {
            e.nextDue = this.nextDueFor(e.interval);
            this.createReceiptNoVat(
               e.fromAccount,
               e.employeeAccount,
               e.amount,
               this.accounts.get(e.employeeAccount) == null ? "" : this.accounts.get(e.employeeAccount).currency,
               "PAYROLL",
               null,
               "Salary from " + e.company,
               List.of(new MoneyState.ReceiptLine("Salary", e.amount, 1)),
               null,
               null
            );
         }

         this.save();
         return ok;
      } else {
         return false;
      }
   }

   public List<String> payrollList(UUID actor, String company) {
      List<String> out = new ArrayList<>();

      for (MoneyState.PayrollEntry e : this.payroll.values()) {
         if (e != null && e.company.equalsIgnoreCase(company) && this.companyAuth(e.company, actor)) {
            out.add(
               "§b"
                  + e.id
                  + " §7"
                  + e.fromAccount
                  + " → "
                  + e.employeeAccount
                  + " §f"
                  + formatAmount(e.amount, this.accounts.get(e.employeeAccount) == null ? "" : this.accounts.get(e.employeeAccount).currency)
                  + " §7"
                  + e.interval
                  + " §8"
                  + (e.active ? "ACTIVE" : "INACTIVE")
                  + " §7next §f"
                  + (e.nextDue <= 0L ? "manual" : Instant.ofEpochMilli(e.nextDue).toString())
            );
         }
      }

      if (out.isEmpty()) {
         out.add("§7No payroll entries.");
      }

      return out;
   }

   public int runDuePayroll(UUID actor, String company) {
      int n = 0;
      long now = System.currentTimeMillis();

      for (MoneyState.PayrollEntry e : this.payroll.values()) {
         if (e != null && e.active && e.company.equalsIgnoreCase(company) && this.companyCan(e.company, actor, "PAYROLL") && e.nextDue > 0L && e.nextDue <= now
            )
          {
            if (this.runPayroll(actor, e.id)) {
               n++;
            } else {
               e.nextDue = now + 86400000L;
            }
         }
      }

      this.save();
      return n;
   }

   public List<String> accountAliasList(UUID actor) {
      List<String> out = new ArrayList<>();

      for (MoneyState.Account a : this.accounts.values()) {
         if (a != null && this.canAccessAccount(a.id, actor)) {
            String alias = this.accountAliases.get(a.id);
            out.add(
               "§b" + a.id + (alias != null && !alias.isBlank() ? " §7(" + alias + ")" : "") + " §f" + formatAmount(a.balance, a.currency) + " §8" + a.type
            );
         }
      }

      if (out.isEmpty()) {
         out.add("§7No accessible account aliases.");
      }

      return out;
   }

   public List<String> companyAccountList(String company) {
      List<String> out = new ArrayList<>();
      MoneyState.Company c = this.findCompany(company);
      if (c == null) {
         return List.of("§cUnknown company.");
      }

      if (c.accounts != null) {
         for (String id : c.accounts) {
            MoneyState.Account a = this.accounts.get(id);
            if (a != null) {
               out.add("§b" + id + this.aliasSuffix(id) + " §f" + formatAmount(a.balance, a.currency) + " §8" + a.type);
            }
         }
      }

      if (out.isEmpty()) {
         out.add("§7No company accounts.");
      }

      return out;
   }

   public boolean setAccountAlias(UUID actor, String account, String alias) {
      if (!this.canAccessAccount(account, actor)) {
         return false;
      }

      if (alias != null && !alias.isBlank()) {
         this.accountAliases.put(account, alias.trim());
      } else {
         this.accountAliases.remove(account);
      }

      this.save();
      return true;
   }

   public boolean removeAccountAliasByAlias(UUID actor, String alias) {
      if (alias != null && !alias.isBlank()) {
         String needle = alias.trim();

         for (Entry<String, String> e : new ArrayList<>(this.accountAliases.entrySet())) {
            if (needle.equalsIgnoreCase(e.getValue()) && this.canAccessAccount(e.getKey(), actor)) {
               this.accountAliases.remove(e.getKey());
               this.save();
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private String aliasSuffix(String account) {
      String a = this.accountAliases.get(account);
      return a != null && !a.isBlank() ? " §7(" + a + ")" : "";
   }

   private boolean isCompanyMerchantAccount(String account, String companyHint) {
      MoneyState.Company hinted = this.findCompany(companyHint);
      if (hinted != null && this.companyHasAccount(hinted, account)) {
         return true;
      }

      String found = this.companyForAccount(account);
      return found != null && !found.isBlank();
   }

   private String companyForReceipt(String account, String companyHint) {
      MoneyState.Company hinted = this.findCompany(companyHint);
      return hinted != null && this.companyHasAccount(hinted, account) ? hinted.name : this.companyForAccount(account);
   }

   public String createCashReceipt(UUID actor, String company, String account, long amount, String reason) {
      MoneyState.Company c = this.findCompany(company);
      MoneyState.Account a = this.accounts.get(account);
      return c != null && a != null && amount > 0L && this.companyHasAccount(c, account) && this.companyCan(c.name, actor, "BILL")
         ? this.createReceipt(
            "CASH",
            account,
            amount,
            a.currency,
            "CASH",
            null,
            reason,
            List.of(new MoneyState.ReceiptLine(reason == null ? "Cash sale" : reason, amount, 1)),
            c.name,
            actor.toString()
         )
         : null;
   }

   public String createReceipt(
      String buyer,
      String merchantAccount,
      long total,
      String currency,
      String paymentMethod,
      String cardId,
      String reason,
      List<MoneyState.ReceiptLine> lines,
      String merchantOverride,
      String cashier
   ) {
      return this.createReceiptWithLocation(buyer, merchantAccount, total, currency, paymentMethod, cardId, reason, lines, merchantOverride, cashier, "");
   }

   public String createReceiptNoVat(
      String buyer,
      String merchantAccount,
      long total,
      String currency,
      String paymentMethod,
      String cardId,
      String reason,
      List<MoneyState.ReceiptLine> lines,
      String merchantOverride,
      String cashier
   ) {
      return this.createReceiptInternal(buyer, merchantAccount, total, currency, paymentMethod, cardId, reason, lines, merchantOverride, cashier, "", false);
   }

   public String createReceiptWithLocation(
      String buyer,
      String merchantAccount,
      long total,
      String currency,
      String paymentMethod,
      String cardId,
      String reason,
      List<MoneyState.ReceiptLine> lines,
      String merchantOverride,
      String cashier,
      String location
   ) {
      return this.createReceiptInternal(
         buyer, merchantAccount, total, currency, paymentMethod, cardId, reason, lines, merchantOverride, cashier, location, true
      );
   }

   private String createReceiptInternal(
      String buyer,
      String merchantAccount,
      long total,
      String currency,
      String paymentMethod,
      String cardId,
      String reason,
      List<MoneyState.ReceiptLine> lines,
      String merchantOverride,
      String cashier,
      String location,
      boolean taxable
   ) {
      MoneyState.Account merchant = this.accounts.get(merchantAccount);
      if (merchant != null && total > 0L) {
         String id = this.newPublicReceiptId();
         String company = merchantOverride != null ? merchantOverride : this.companyForAccount(merchantAccount);
         MoneyState.ExternalVatInfo vatInfo = taxable ? this.vatInfoForMerchantAccount(merchantAccount, company) : new MoneyState.ExternalVatInfo(0.0, "", "");
         double rate = vatInfo.rate;
         long vat = rate <= 0.0 ? 0L : total - Math.round(total / (1.0 + rate / 100.0));
         long net = total - vat;
         MoneyState.Receipt r = new MoneyState.Receipt(
            id,
            Instant.now().toString(),
            buyer,
            company == null ? merchantAccount : company,
            merchantAccount,
            cashier,
            total,
            net,
            vat,
            currency == null ? merchant.currency : currency,
            paymentMethod,
            cardId == null ? "" : cardId,
            reason == null ? "" : reason,
            lines == null ? new ArrayList<>() : new ArrayList<>(lines),
            "OPEN",
            0L,
            null,
            null
         );
         r.location = location == null ? "" : location;
         r.paymentDisplay = this.paymentDisplay(paymentMethod, cardId);
         r.vatRate = rate;
         r.vatState = vatInfo.state == null ? "" : vatInfo.state;
         r.vatTreasuryAccount = vatInfo.treasuryAccount == null ? "" : vatInfo.treasuryAccount;
         this.receipts.put(id, r);
         ViceNumberRegistry.registerDomainNumber("economy.receipt_reference", id, r.merchant, id, "vice-economy", Map.of("referenceType", "receipt"));
         if (taxable) {
            this.routeVatIfPossible(r);
         }

         this.save();
         return id;
      } else {
         return null;
      }
   }

   private String newPublicReceiptId() {
      String id;
      do {
         StringBuilder sb = new StringBuilder(10);

         for (int i = 0; i < 10; i++) {
            sb.append("ABCDEFGHJKLMNPQRSTUVWXYZ23456789".charAt(RECEIPT_RANDOM.nextInt("ABCDEFGHJKLMNPQRSTUVWXYZ23456789".length())));
         }

         id = sb.substring(0, 4)
            + "-"
            + sb.substring(4, 8)
            + "-"
            + sb.substring(8, 10)
            + "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".charAt(RECEIPT_RANDOM.nextInt("ABCDEFGHJKLMNPQRSTUVWXYZ23456789".length()))
            + "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".charAt(RECEIPT_RANDOM.nextInt("ABCDEFGHJKLMNPQRSTUVWXYZ23456789".length()));
      } while (this.receipts.containsKey(id));

      this.nextReceipt++;
      return id;
   }

   private String newRandomPublicId(Map<String, ?> existing, int length) {
      String id;
      do {
         StringBuilder sb = new StringBuilder(length);

         for (int i = 0; i < length; i++) {
            sb.append("ABCDEFGHJKLMNPQRSTUVWXYZ23456789".charAt(RECEIPT_RANDOM.nextInt("ABCDEFGHJKLMNPQRSTUVWXYZ23456789".length())));
         }

         id = sb.toString();
      } while (existing.containsKey(id));

      return id;
   }

   private String paymentDisplay(String method, String cardId) {
      if (cardId != null && !cardId.isBlank()) {
         MoneyState.Card c = this.cards.get(cardId);
         String type = c != null && c.type != null && !c.type.isBlank() ? c.type : (method == null ? "Card" : method.replace('_', ' '));
         type = type.substring(0, 1).toUpperCase(Locale.ROOT) + type.substring(1).toLowerCase(Locale.ROOT);
         return type + " card ****" + this.last4(cardId);
      } else {
         return method != null && !method.isBlank() ? method.replace('_', ' ') : "Unknown";
      }
   }

   private String last4(String v) {
      return v != null && v.length() >= 4 ? v.substring(v.length() - 4) : "????";
   }

   private MoneyState.ExternalVatInfo vatInfoForMerchantAccount(String merchantAccount, String company) {
      MoneyState.ExternalVatInfo external = this.externalVatInfoByAccountPrefix(merchantAccount);
      if (external != null) {
         return external;
      }

      if (company != null) {
         MoneyState.ExternalVatInfo legacy = this.externalVatInfo(company);
         if (legacy != null) {
            return legacy;
         }

         MoneyState.Company c = this.findCompany(company);
         if (c != null && c.vatRate > 0.0) {
            return new MoneyState.ExternalVatInfo(Math.max(0.0, c.vatRate), "", "");
         }
      }

      return new MoneyState.ExternalVatInfo(0.0, "", "");
   }

   private String accountStatePrefix(String account) {
      if (account == null) {
         return "";
      }

      String trimmed = account.trim().toUpperCase(Locale.ROOT);
      StringBuilder letters = new StringBuilder(2);

      for (int i = 0; i < trimmed.length() && letters.length() < 2; i++) {
         char ch = trimmed.charAt(i);
         if (ch >= 'A' && ch <= 'Z') {
            letters.append(ch);
         }
      }

      return letters.length() == 2 ? letters.toString() : "";
   }

   private MoneyState.ExternalVatInfo externalVatInfoByAccountPrefix(String merchantAccount) {
      if (this.server != null && merchantAccount != null) {
         String prefix = this.accountStatePrefix(merchantAccount);
         if (prefix.isBlank()) {
            return null;
         }

         ViceCoreState.Jurisdiction coreJurisdiction = ViceJurisdictionService.jurisdictionByCode(prefix);
         if (coreJurisdiction != null) {
            double rate = ViceJurisdictionService.vatRate(prefix);
            if (rate > 0.0) {
               return new MoneyState.ExternalVatInfo(
                  rate, prefix, coreJurisdiction.metadata == null ? "" : coreJurisdiction.metadata.getOrDefault("treasuryAccount", "")
               );
            }
         }

         try {
            Path identityFile = ViceWorldStorage.file(this.server, "vice-identity", "state.json");
            if (!Files.exists(identityFile)) {
               return null;
            }

            try (Reader r = Files.newBufferedReader(identityFile)) {
               Map<String, Object> root = (Map<String, Object>)GSON.fromJson(r, Map.class);
               Map<String, Object> states = root == null ? null : (Map)root.get("states");
               if (states == null) {
                  return null;
               }

               for (Entry<String, Object> se : states.entrySet()) {
                  if (se.getValue() instanceof Map<?, ?> rawState) {
                     Object codeObj = rawState.get("code");
                     String stateCode = String.valueOf(codeObj == null ? se.getKey() : codeObj).toUpperCase(Locale.ROOT);
                     if (prefix.equals(stateCode)) {
                        Object rateObj = rawState.get("vatRate");
                        double rate = 0.0;
                        if (rateObj instanceof Number n) {
                           rate = n.doubleValue();
                        } else if (rateObj != null && !String.valueOf(rateObj).isBlank()) {
                           rate = Double.parseDouble(String.valueOf(rateObj));
                        }

                        Object treasuryObj = rawState.get("treasuryAccount");
                        String treasury = treasuryObj == null ? "" : String.valueOf(treasuryObj);
                        return new MoneyState.ExternalVatInfo(Math.max(0.0, rate), stateCode, treasury);
                     }
                  }
               }
            }
         } catch (Exception var21) {
         }

         return null;
      } else {
         return null;
      }
   }

   private MoneyState.ExternalVatInfo externalVatInfo(String company) {
      if (this.server != null && company != null) {
         String key = company.toUpperCase(Locale.ROOT);

         try {
            Path identityFile = ViceWorldStorage.file(this.server, "vice-identity", "state.json");
            if (Files.exists(identityFile)) {
               try (Reader r = Files.newBufferedReader(identityFile)) {
                  Map<String, Object> root = (Map<String, Object>)GSON.fromJson(r, Map.class);
                  Map<String, Object> states = root == null ? null : (Map)root.get("states");
                  if (states != null) {
                     for (Entry<String, Object> se : states.entrySet()) {
                        if (se.getValue() instanceof Map<?, ?> rawState && rawState.get("companyVatRates") instanceof Map<?, ?> rates) {
                           Object val = rates.get(key);
                           if (val == null) {
                              val = rates.get(company);
                           }

                           if (val != null) {
                              double rate = val instanceof Number n ? n.doubleValue() : Double.parseDouble(String.valueOf(val));
                              Object treasuryObj = rawState.get("treasuryAccount");
                              String treasury = treasuryObj == null ? "" : String.valueOf(treasuryObj);
                              Object stateCodeObj = rawState.get("code");
                              String stateCode = String.valueOf(stateCodeObj == null ? se.getKey() : stateCodeObj);
                              return new MoneyState.ExternalVatInfo(Math.max(0.0, rate), stateCode, treasury);
                           }
                        }
                     }
                  }
               }
            }
         } catch (Exception var29) {
         }

         try {
            String[] cfgNames = new String[]{"tax_authority.json", "vice-identity_vat_authority.json"};

            for (String cfgName : cfgNames) {
               Path cfgFile = ViceWorldStorage.legacyRootFile(this.server, cfgName);
               if (Files.exists(cfgFile)) {
                  try (Reader r = Files.newBufferedReader(cfgFile)) {
                     Map<String, Object> root = (Map<String, Object>)GSON.fromJson(r, Map.class);
                     if (root != null) {
                        Map<String, Object> companiesCfg = (Map<String, Object>)root.get("companies");
                        Map<String, Object> treasuries = (Map<String, Object>)root.get("treasuries");
                        if ((companiesCfg == null ? null : companiesCfg.get(key)) instanceof Map<?, ?> raw) {
                           Object rv = raw.get("rate");
                           Object sv = raw.get("state");
                           double rate = rv instanceof Number n ? n.doubleValue() : (rv == null ? 0.0 : Double.parseDouble(String.valueOf(rv)));
                           String state = sv == null ? "" : String.valueOf(sv).toUpperCase(Locale.ROOT);
                           String treasury = "";
                           if (treasuries != null && !state.isBlank()) {
                              Object tv = treasuries.get(state);
                              if (tv != null) {
                                 treasury = String.valueOf(tv);
                              }
                           }

                           return new MoneyState.ExternalVatInfo(Math.max(0.0, rate), state, treasury);
                        }
                     }
                  }
               }
            }

            String[] rateNames = new String[]{"tax_vat_rates.json", "vice-identity_vat_rates.json"};

            for (String rateName : rateNames) {
               Path f = ViceWorldStorage.legacyRootFile(this.server, rateName);
               if (Files.exists(f)) {
                  try (Reader r = Files.newBufferedReader(f)) {
                     Map<String, Object> m = (Map<String, Object>)GSON.fromJson(r, Map.class);
                     if (m != null) {
                        Object v = m.get(key);
                        if (v == null) {
                           v = m.get(company);
                        }

                        if (v instanceof Number n) {
                           return new MoneyState.ExternalVatInfo(n.doubleValue(), "", "");
                        }

                        if (v instanceof String str) {
                           return new MoneyState.ExternalVatInfo(Double.parseDouble(str), "", "");
                        }
                     }
                  }
               }
            }
         } catch (Exception var27) {
         }

         return null;
      } else {
         return null;
      }
   }

   private void routeVatIfPossible(MoneyState.Receipt r) {
      if (r != null && r.vat > 0L && r.vatTreasuryAccount != null && !r.vatTreasuryAccount.isBlank()) {
         if ("CASH".equalsIgnoreCase(r.paymentMethod)) {
            r.vatRoutingStatus = "CASH_DECLARED_NOT_ROUTED";
            this.record(
               r.merchantAccount, "VAT_CASH_DECLARED", r.merchantAccount, r.vatTreasuryAccount, r.vat, r.currency, "Cash VAT declared for receipt " + r.id
            );
         } else {
            MoneyState.Account merchant = this.accounts.get(r.merchantAccount);
            MoneyState.Account treasury = this.accounts.get(r.vatTreasuryAccount);
            if (merchant == null || treasury == null) {
               r.vatRoutingStatus = "TREASURY_NOT_FOUND";
            } else if (!Objects.equals(merchant.currency, treasury.currency) || !Objects.equals(r.currency, treasury.currency)) {
               r.vatRoutingStatus = "CURRENCY_MISMATCH";
            } else if (merchant.balance < r.vat) {
               r.vatRoutingStatus = "INSUFFICIENT_MERCHANT_FUNDS";
            } else {
               merchant.balance = merchant.balance - r.vat;
               treasury.balance = treasury.balance + r.vat;
               r.vatRouted = true;
               r.vatRoutingStatus = "ROUTED";
               this.record(merchant.id, "VAT_OUT", merchant.id, treasury.id, r.vat, merchant.currency, "VAT for receipt " + r.id);
               this.record(treasury.id, "VAT_IN", merchant.id, treasury.id, r.vat, treasury.currency, "VAT for receipt " + r.id + " from " + r.merchant);
            }
         }
      }
   }

   public boolean setCompanyVat(UUID actor, String company, double rate) {
      if (!this.isRegistryOfficial(actor)) {
         return false;
      } else {
         MoneyState.Company c = this.findCompany(company);
         if (c != null && !(rate < 0.0) && !(rate > 100.0)) {
            c.vatRate = rate;
            this.save();
            return true;
         } else {
            return false;
         }
      }
   }

   public List<String> receiptsFor(UUID actor, String scope) {
      List<String> out = new ArrayList<>();
      int shown = 0;

      for (MoneyState.Receipt r : this.receipts.values()) {
         boolean can = false;
         if ("MINE".equals(scope)) {
            can = actor.toString().equals(r.buyer);
         } else if (scope != null && !scope.isBlank()) {
            MoneyState.Company c = this.findCompany(scope);
            can = c != null && r.merchant.equalsIgnoreCase(c.name) && this.companyAuth(c.name, actor);
         }

         if (can) {
            String loc = r.location != null && !r.location.isBlank() ? " §7loc §f" + r.location : "";
            out.add(
               "§b"
                  + r.id
                  + " §7"
                  + r.time
                  + " §f"
                  + formatAmount(r.total, r.currency)
                  + " §7"
                  + r.paymentMethod
                  + " §8"
                  + r.reason
                  + loc
                  + " §7refund §f"
                  + formatAmount(r.refunded, r.currency)
            );
            if (++shown >= 20) {
               break;
            }
         }
      }

      if (out.isEmpty()) {
         out.add("§7No receipts.");
      }

      return out;
   }

   public String receiptText(UUID actor, String id) {
      MoneyState.Receipt r = this.receipts.get(id);
      if (r == null) {
         return "§cUnknown receipt.";
      }

      if (!this.canAccessReceipt(actor, r)) {
         return "§cNo access to receipt.";
      }

      StringBuilder sb = new StringBuilder();
      sb.append("§bReceipt §f")
         .append(r.id)
         .append("\n§7Time: §f")
         .append(r.time)
         .append("\n§7Merchant: §f")
         .append(r.merchant)
         .append("\n§7Account: §f")
         .append(r.merchantAccount);
      if (r.buyer != null && !r.buyer.isBlank()) {
         sb.append("\n§7Buyer: §f").append(this.ownerDisplayForRef(r.buyer));
      }

      if (r.cashier != null && !r.cashier.isBlank()) {
         sb.append("\n§7Cashier: §f").append(this.ownerDisplayForRef(r.cashier));
      }

      if (r.location != null && !r.location.isBlank()) {
         sb.append("\n§7Location: §f").append(r.location);
      }

      sb.append("\n§7Payment: §f").append(this.displayPayment(r)).append("\n§7Total: §f").append(formatAmount(r.total, r.currency));
      if (r.vat > 0L) {
         sb.append("\n§7Net: §f").append(formatAmount(r.net, r.currency)).append(" §7VAT incl.: §f").append(formatAmount(r.vat, r.currency));
      }

      if (r.refunded > 0L) {
         sb.append("\n§7Refunded: §f").append(formatAmount(r.refunded, r.currency));
      }

      if (r.lines != null) {
         for (MoneyState.ReceiptLine l : r.lines) {
            sb.append("\n§8- §f").append(l.label).append(" §7x").append(l.quantity).append(" §f").append(formatAmount(l.amount, r.currency));
         }
      }

      return sb.toString();
   }

   private String displayPayment(MoneyState.Receipt r) {
      return r.paymentDisplay != null && !r.paymentDisplay.isBlank() ? r.paymentDisplay : this.paymentDisplay(r.paymentMethod, r.cardId);
   }

   public class_1799 physicalReceipt(UUID actor, String id, boolean merchantCopy) {
      MoneyState.Receipt r = this.receipts.get(id);
      if (r == null) {
         return class_1799.field_8037;
      } else {
         return !this.canAccessReceipt(actor, r) ? class_1799.field_8037 : this.createReceiptBookItem(r, merchantCopy);
      }
   }

   private boolean canAccessReceipt(UUID actor, MoneyState.Receipt r) {
      if (actor != null && r != null) {
         String actorId = actor.toString();
         if (r.buyer != null && !r.buyer.isBlank()) {
            String buyer = this.normalizeExistingOwnerRef(r.buyer);
            if (buyer.equalsIgnoreCase(actorId) || buyer.equalsIgnoreCase("player:" + actorId)) {
               return true;
            }

            if (this.accounts.containsKey(r.buyer) && this.canAccessAccount(r.buyer, actor)) {
               return true;
            }

            if (buyer.regionMatches(true, 0, "company:", 0, 8)) {
               String companyId = buyer.substring(8);
               MoneyState.Company bc = this.findCompany(companyId);
               if (bc != null && this.companyAuth(bc.name, actor)) {
                  return true;
               }
            }

            if (buyer.regionMatches(true, 0, "bank:", 0, 5)) {
               MoneyState.Bank b = this.banks.get(buyer.substring(5));
               if (b != null && (actorId.equals(b.owner) || b.staff != null && b.staff.contains(actorId))) {
                  return true;
               }
            }
         }

         MoneyState.Company merchantCompany = this.findCompany(r.merchant);
         if (merchantCompany != null && this.companyAuth(merchantCompany.name, actor)) {
            return true;
         }

         MoneyState.Account merchantAccount = this.accounts.get(r.merchantAccount);
         return merchantAccount != null && this.canAccessAccount(merchantAccount.id, actor);
      } else {
         return false;
      }
   }

   private class_1799 createReceiptBookItem(MoneyState.Receipt r, boolean merchantCopy) {
      class_1799 book = new class_1799(class_1802.field_8360);
      String title = (merchantCopy ? "Merchant" : "Customer") + " Receipt " + r.id;
      List<class_9262<class_2561>> pages = new ArrayList<>();
      pages.add(
         page(
            (merchantCopy ? "Merchant" : "Customer")
               + " Receipt\nReceipt: "
               + r.id
               + "\nTime: "
               + r.time
               + "\nMerchant: "
               + r.merchant
               + (r.location != null && !r.location.isBlank() ? "\nLocation: " + r.location : "")
         )
      );
      pages.add(
         page(
            "Payment\nMethod: "
               + this.displayPayment(r)
               + "\nAccount: "
               + r.merchantAccount
               + "\nTotal: "
               + formatAmount(r.total, r.currency)
               + "\nNet: "
               + formatAmount(r.net, r.currency)
               + "\nVAT incl.: "
               + formatAmount(r.vat, r.currency)
               + "\nRefunded: "
               + formatAmount(r.refunded, r.currency)
         )
      );
      this.appendReceiptItemPages(pages, r);
      book.method_57379(class_9334.field_49606, new class_9302(class_9262.method_57137(clipBookText(title, 32)), "VICE Economy", 0, pages, true));
      return book;
   }

   private void appendReceiptItemPages(List<class_9262<class_2561>> pages, MoneyState.Receipt r) {
      StringBuilder pageText = new StringBuilder("Items 1/1\n");
      int pageNo = 1;
      int lineNo = 0;
      if (r.lines != null && !r.lines.isEmpty()) {
         for (MoneyState.ReceiptLine l : r.lines) {
            String label = this.receiptItemDisplayName(l.label);
            int qty = Math.max(1, l.quantity);
            long unit = qty <= 0 ? l.amount : Math.round((double)l.amount / qty);
            String entry = qty + "x " + label + "\n  Unit: " + formatAmount(unit, r.currency) + "\n  Total: " + formatAmount(l.amount, r.currency) + "\n";
            if (pageText.length() + entry.length() > 820 && lineNo > 0) {
               pages.add(page(pageText.toString()));
               pageText = new StringBuilder("Items ").append(++pageNo).append("\n");
               lineNo = 0;
            }

            pageText.append(entry);
            lineNo++;
         }

         pages.add(page(pageText.toString()));
      } else {
         pages.add(page("Items\n" + (r.reason != null && !r.reason.isBlank() ? r.reason : "No item breakdown")));
      }
   }

   private String receiptItemDisplayName(String raw) {
      if (raw != null && !raw.isBlank()) {
         String s = raw.trim();
         int at = s.indexOf(" @ ");
         if (at > 0) {
            s = s.substring(0, at);
         }

         int paren = s.indexOf(" (");
         if (paren > 0) {
            s = s.substring(0, paren);
         }

         int colon = s.indexOf(58);
         if (colon >= 0) {
            s = s.substring(colon + 1);
         }

         s = s.replace('_', ' ').replace('-', ' ').trim();
         if (s.isEmpty()) {
            return "Item";
         }

         StringBuilder out = new StringBuilder();

         for (String part : s.split(" +")) {
            if (!part.isBlank()) {
               if (out.length() > 0) {
                  out.append(' ');
               }

               out.append(Character.toUpperCase(part.charAt(0))).append(part.length() > 1 ? part.substring(1) : "");
            }
         }

         return out.length() == 0 ? "Item" : out.toString();
      } else {
         return "Item";
      }
   }

   public class_1799 printReceiptBook(UUID actor, String company) {
      MoneyState.Company c = this.findCompany(company);
      if (c != null && this.companyCan(c.name, actor, "FINANCE")) {
         List<String> ids = new ArrayList<>();
         long total = 0L;
         long vat = 0L;
         long refunds = 0L;
         int cash = 0;
         int digital = 0;

         for (MoneyState.Receipt r : this.receipts.values()) {
            if (r.merchant.equalsIgnoreCase(c.name) && (r.bookId == null || r.bookId.isBlank())) {
               ids.add(r.id);
               total += r.total;
               vat += r.vat;
               refunds += r.refunded;
               if ("CASH".equalsIgnoreCase(r.paymentMethod)) {
                  cash++;
               } else {
                  digital++;
               }
            }
         }

         if (ids.isEmpty()) {
            return class_1799.field_8037;
         }

         String bid = this.newRandomPublicId(this.receiptBooks, 10);
         this.nextReceiptBook++;
         MoneyState.ReceiptBook rb = new MoneyState.ReceiptBook(
            bid,
            c.name,
            Instant.now().toString(),
            ids,
            total,
            vat,
            refunds,
            cash,
            digital,
            UUID.nameUUIDFromBytes((bid + ids.toString() + total + vat + refunds).getBytes()).toString()
         );
         this.receiptBooks.put(bid, rb);

         for (String id : ids) {
            MoneyState.Receipt r = this.receipts.get(id);
            if (r != null) {
               r.bookId = bid;
            }
         }

         this.save();
         class_1799 book = new class_1799(class_1802.field_8360);
         book.method_57379(
            class_9334.field_49606,
            new class_9302(
               class_9262.method_57137(clipBookText("Receipt Book " + bid, 32)),
               "VICE Economy",
               0,
               List.of(
                  page("Receipt Book\nBook: " + bid + "\nCompany: " + c.name + "\nCreated: " + rb.created + "\nSignature: " + rb.signature),
                  page(
                     "Totals\nReceipts: "
                        + ids.size()
                        + "\nTotal: "
                        + formatAmount(total, this.defaultCurrency(c))
                        + "\nVAT incl.: "
                        + formatAmount(vat, this.defaultCurrency(c))
                        + "\nRefunds: "
                        + formatAmount(refunds, this.defaultCurrency(c))
                        + "\nCash receipts: "
                        + cash
                        + "\nDigital receipts: "
                        + digital
                  ),
                  page("Receipt IDs\n" + String.join("\n", ids.subList(0, Math.min(ids.size(), 40))))
               ),
               true
            )
         );
         return book;
      } else {
         return class_1799.field_8037;
      }
   }

   private static class_9262<class_2561> page(String text) {
      return class_9262.method_57137(class_2561.method_43470(clipBookText(text, 900)));
   }

   private static String clipBookText(String text, int max) {
      if (text == null) {
         return "";
      }

      String cleaned = text.replace('\u0000', ' ').replaceAll("\\p{Cntrl}", " ");
      return cleaned.length() <= max ? cleaned : cleaned.substring(0, Math.max(0, max - 3)) + "...";
   }

   private String defaultCurrency(MoneyState.Company c) {
      MoneyState.Account a = this.accounts.get(c.defaultAccount == null ? c.account : c.defaultAccount);
      return a == null ? "" : a.currency;
   }

   public boolean refund(UUID actor, String receiptId, long amount) {
      MoneyState.Receipt r = this.receipts.get(receiptId);
      if (r != null && amount > 0L && r.refunded + amount <= r.total) {
         MoneyState.Company c = this.findCompany(r.merchant);
         if (c != null && this.companyCan(c.name, actor, "REFUND")) {
            MoneyState.Account merchant = this.accounts.get(r.merchantAccount);
            if (merchant == null || merchant.balance < amount) {
               return false;
            }

            if ("CASH".equalsIgnoreCase(r.paymentMethod)) {
               r.refunded += amount;
               r.status = r.refunded >= r.total ? "REFUNDED" : "PARTIAL_REFUND";
               this.record(merchant.id, "CASH_REFUND_DECLARED", merchant.id, r.buyer, amount, r.currency, "Cash refund for " + receiptId);
               this.save();
               return true;
            }

            String targetAccount = null;
            if (r.cardId != null && this.cards.get(r.cardId) != null) {
               targetAccount = this.cards.get(r.cardId).account;
            }

            if (targetAccount != null && this.accounts.containsKey(targetAccount)) {
               boolean ok = this.transfer(actor, merchant.id, targetAccount, amount, "Refund " + receiptId);
               if (!ok) {
                  return false;
               }

               r.refunded += amount;
               r.status = r.refunded >= r.total ? "REFUNDED" : "PARTIAL_REFUND";
               this.createReceiptNoVat(
                  merchant.id,
                  targetAccount,
                  amount,
                  r.currency,
                  "REFUND",
                  r.cardId,
                  "Refund for " + receiptId,
                  List.of(new MoneyState.ReceiptLine("Refund " + receiptId, amount, 1)),
                  r.merchant,
                  actor.toString()
               );
               this.save();
               return true;
            } else {
               return false;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private boolean exceedsCardLimits(MoneyState.Card c, long amount) {
      if (c == null) {
         return true;
      }

      if (c.tapLimit > 0L && amount > c.tapLimit) {
         return true;
      }

      if (c.dailyLimit > 0L) {
         long dayStart = System.currentTimeMillis() - 86400000L;
         long spent = 0L;

         for (MoneyState.Transaction t : this.history.getOrDefault(c.account, List.of())) {
            if (t.time != null && ("CARD_PAYMENT_OUT".equals(t.type) || "CREDIT_SETTLEMENT_OUT".equals(t.type))) {
               try {
                  if (Instant.parse(t.time).toEpochMilli() >= dayStart) {
                     spent += t.amount;
                  }
               } catch (Exception var12) {
               }
            }
         }

         if (spent + amount > c.dailyLimit) {
            return true;
         }
      }

      return false;
   }

   public boolean setCardLimit(UUID actor, String card, String type, long limit) {
      MoneyState.Card c = this.cards.get(card);
      if (c != null && c.owner.equals(actor.toString())) {
         if ("tap".equalsIgnoreCase(type)) {
            c.tapLimit = Math.max(0L, limit);
         } else {
            if (!"daily".equalsIgnoreCase(type)) {
               return false;
            }

            c.dailyLimit = Math.max(0L, limit);
         }

         this.save();
         return true;
      } else {
         return false;
      }
   }

   public String offerLoan(
      UUID bankActor, String bankCode, UUID player, long principal, int months, double interestRate, String repaymentAccount, String reason
   ) {
      bankCode = bankCode.toUpperCase(Locale.ROOT);
      MoneyState.Bank b = this.banks.get(bankCode);
      MoneyState.Account repay = this.accounts.get(repaymentAccount);
      if (b == null
         || repay == null
         || principal <= 0L
         || months <= 0
         || months > 600
         || interestRate < 0.0
         || !this.bankCan(bankCode, bankActor, "ISSUE_LOAN")) {
         return null;
      } else if (b.treasuryAccount != null && this.accounts.containsKey(b.treasuryAccount)) {
         String id = this.newRandomPublicId(this.loanOffers, 10);
         this.nextLoanOffer++;
         long total = principal + (long)Math.ceil(principal * (interestRate / 100.0));
         long monthly = (long)Math.ceil((double)total / months);
         MoneyState.LoanOffer o = new MoneyState.LoanOffer(
            id,
            bankCode,
            bankActor.toString(),
            player.toString(),
            principal,
            months,
            interestRate,
            repaymentAccount,
            reason == null ? "Loan" : reason,
            System.currentTimeMillis(),
            "PENDING",
            monthly,
            total
         );
         this.loanOffers.put(id, o);
         this.save();
         return id;
      } else {
         return null;
      }
   }

   public boolean acceptLoan(UUID player, String offerId, String borrowerAccount) {
      MoneyState.LoanOffer o = this.loanOffers.get(offerId);
      MoneyState.Account dest = this.accounts.get(borrowerAccount);
      if (o != null && "PENDING".equals(o.status) && o.player.equals(player.toString()) && dest != null && this.canAccessAccount(borrowerAccount, player)) {
         MoneyState.Bank bank = this.banks.get(o.bank);
         MoneyState.Account treasury = bank == null ? null : this.accounts.get(bank.treasuryAccount);
         MoneyState.Account repayment = this.accounts.get(o.repaymentAccount);
         if (treasury == null || repayment == null || treasury.balance < o.principal) {
            return false;
         } else if (treasury.currency.equals(dest.currency) && repayment.currency.equals(treasury.currency)) {
            long credit = o.principal;
            treasury.balance = treasury.balance - o.principal;
            dest.balance += credit;
            this.record(treasury.id, "LOAN_PAYOUT_OUT", treasury.id, dest.id, o.principal, treasury.currency, o.reason);
            this.record(dest.id, "LOAN_PAYOUT_IN", treasury.id, dest.id, credit, dest.currency, o.reason);
            String loanId = this.newRandomPublicId(this.loans, 10);
            this.nextLoan++;
            MoneyState.LoanContract lc = new MoneyState.LoanContract(
               loanId,
               offerId,
               o.bank,
               o.player,
               borrowerAccount,
               o.repaymentAccount,
               o.principal,
               o.totalRepayable,
               o.totalRepayable,
               o.monthlyPayment,
               o.months,
               o.interestRate,
               System.currentTimeMillis(),
               this.nextDueFor("MONTHLY"),
               "ACTIVE",
               null,
               0L
            );
            this.loans.put(loanId, lc);
            String mid = this.newRandomPublicId(this.mandates, 10);
            this.nextMandate++;
            MoneyState.DirectDebitMandate m = new MoneyState.DirectDebitMandate(
               mid, borrowerAccount, o.repaymentAccount, o.monthlyPayment, "Loan repayment " + loanId, o.createdBy, true
            );
            m.company = o.bank;
            m.interval = "MONTHLY";
            m.nextDue = lc.nextDue;
            m.status = "ACTIVE";
            m.acceptedBy = player.toString();
            m.loanId = loanId;
            this.mandates.put(mid, m);
            lc.mandateId = mid;
            o.status = "ACCEPTED";
            o.loanId = loanId;
            this.createReceiptNoVat(
               treasury.id,
               borrowerAccount,
               credit,
               dest.currency,
               "LOAN_PAYOUT",
               null,
               o.reason,
               List.of(new MoneyState.ReceiptLine("Loan payout " + loanId, credit, 1)),
               o.bank,
               o.createdBy
            );
            this.save();
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public boolean declineLoan(UUID player, String offerId) {
      MoneyState.LoanOffer o = this.loanOffers.get(offerId);
      if (o != null && "PENDING".equals(o.status) && o.player.equals(player.toString())) {
         o.status = "DECLINED";
         this.save();
         return true;
      } else {
         return false;
      }
   }

   public boolean cancelLoanOffer(UUID actor, String offerId) {
      MoneyState.LoanOffer o = this.loanOffers.get(offerId);
      if (o != null && "PENDING".equals(o.status) && this.bankCan(o.bank, actor, "ISSUE_LOAN")) {
         o.status = "CANCELLED";
         this.save();
         return true;
      } else {
         return false;
      }
   }

   public boolean manualLoanRepay(UUID player, String loanId, long amount) {
      MoneyState.LoanContract l = this.loans.get(loanId);
      if (l != null && "ACTIVE".equals(l.status) && amount > 0L && this.canAccessAccount(l.borrowerAccount, player)) {
         long pay = Math.min(amount, l.remaining);
         boolean ok = this.transfer(player, l.borrowerAccount, l.repaymentAccount, pay, "Loan repayment " + loanId);
         if (ok) {
            this.applyLoanPayment(loanId, pay);
         }

         return ok;
      } else {
         return false;
      }
   }

   private void applyLoanPayment(String loanId, long amount) {
      MoneyState.LoanContract l = this.loans.get(loanId);
      if (l != null && amount > 0L) {
         l.paid += amount;
         l.remaining = Math.max(0L, l.remaining - amount);
         l.nextDue = this.nextDueFor("MONTHLY");
         if (l.remaining <= 0L) {
            l.status = "PAID";
            MoneyState.DirectDebitMandate m = this.mandates.get(l.mandateId);
            if (m != null) {
               m.active = false;
               m.status = "COMPLETED";
            }
         }
      }
   }

   public List<String> loanList(UUID actor) {
      List<String> out = new ArrayList<>();

      for (MoneyState.LoanOffer o : this.loanOffers.values()) {
         if (o != null && (o.player.equals(actor.toString()) || this.bankCan(o.bank, actor, "VIEW_BANK"))) {
            out.add(
               "§eOFFER "
                  + o.id
                  + " §7bank §f"
                  + o.bank
                  + " §7amount §f"
                  + formatAmount(o.principal, this.accounts.get(o.repaymentAccount) == null ? "" : this.accounts.get(o.repaymentAccount).currency)
                  + " §7months §f"
                  + o.months
                  + " §7interest §f"
                  + o.interestRate
                  + "% §8"
                  + o.status
                  + " §7monthly §f"
                  + formatAmount(o.monthlyPayment, this.accounts.get(o.repaymentAccount) == null ? "" : this.accounts.get(o.repaymentAccount).currency)
            );
         }
      }

      for (MoneyState.LoanContract l : this.loans.values()) {
         if (l != null && (l.player.equals(actor.toString()) || this.canAccessAccount(l.repaymentAccount, actor))) {
            out.add(
               "§b"
                  + l.id
                  + " §7bank §f"
                  + l.bank
                  + " §7remaining §f"
                  + formatAmount(l.remaining, this.accounts.get(l.repaymentAccount) == null ? "" : this.accounts.get(l.repaymentAccount).currency)
                  + " §7monthly §f"
                  + formatAmount(l.monthlyPayment, this.accounts.get(l.repaymentAccount) == null ? "" : this.accounts.get(l.repaymentAccount).currency)
                  + " §8"
                  + l.status
            );
         }
      }

      if (out.isEmpty()) {
         out.add("§7No loans or loan offers.");
      }

      return out;
   }

   public String loanInfo(UUID actor, String id) {
      MoneyState.LoanOffer o = this.loanOffers.get(id);
      if (o != null) {
         if (!o.player.equals(actor.toString()) && !this.bankCan(o.bank, actor, "VIEW_BANK")) {
            return "§cNo access to loan offer.";
         }

         String cur = this.accounts.get(o.repaymentAccount) == null ? "" : this.accounts.get(o.repaymentAccount).currency;
         return "§bLoan Offer §f"
            + o.id
            + "\n§7Bank: §f"
            + o.bank
            + "\n§7Principal: §f"
            + formatAmount(o.principal, cur)
            + "\n§7Months: §f"
            + o.months
            + "\n§7Interest: §f"
            + o.interestRate
            + "%\n§7Monthly repayment: §f"
            + formatAmount(o.monthlyPayment, cur)
            + "\n§7Repayment account: §f"
            + o.repaymentAccount
            + "\n§7Status: §f"
            + o.status
            + "\n§7Reason: §f"
            + o.reason;
      } else {
         MoneyState.LoanContract l = this.loans.get(id);
         if (l == null) {
            return "§cUnknown loan.";
         }

         if (!l.player.equals(actor.toString()) && !this.canAccessAccount(l.repaymentAccount, actor)) {
            return "§cNo access to loan.";
         }

         String cur = this.accounts.get(l.repaymentAccount) == null ? "" : this.accounts.get(l.repaymentAccount).currency;
         return "§bLoan §f"
            + l.id
            + "\n§7Bank: §f"
            + l.bank
            + "\n§7Principal: §f"
            + formatAmount(l.principal, cur)
            + "\n§7Total repayable: §f"
            + formatAmount(l.totalRepayable, cur)
            + "\n§7Paid: §f"
            + formatAmount(l.paid, cur)
            + "\n§7Remaining: §f"
            + formatAmount(l.remaining, cur)
            + "\n§7Monthly: §f"
            + formatAmount(l.monthlyPayment, cur)
            + "\n§7Mandate: §f"
            + l.mandateId
            + "\n§7Next due: §f"
            + (l.nextDue <= 0L ? "manual" : Instant.ofEpochMilli(l.nextDue).toString())
            + "\n§7Status: §f"
            + l.status;
      }
   }

   private String bankTreasury(String bank) {
      MoneyState.Bank b = this.banks.get(bank);
      return b == null ? null : b.treasuryAccount;
   }

   private void creditTreasury(String bank, long amount, String currency, String reason) {
      MoneyState.Bank b = this.banks.get(bank);
      if (b != null && b.treasuryAccount != null) {
         MoneyState.Account t = this.accounts.get(b.treasuryAccount);
         if (t != null && t.currency.equals(currency)) {
            t.balance += amount;
            this.record(t.id, "BANK_FEE_IN", "FEE", t.id, amount, currency, reason);
         }
      }
   }

   private void record(String account, String type, String from, String to, long amount, String currency, String reason) {
      this.record(account, type, from, to, amount, currency, reason, "");
   }

   private void record(String account, String type, String from, String to, long amount, String currency, String reason, String reference) {
      if (account != null) {
         MoneyState.Transaction tx = new MoneyState.Transaction(
            this.nextTransaction++, Instant.now().toString(), type, from, to, amount, currency, reason == null ? "" : reason
         );
         tx.reference = reference == null ? "" : reference.trim();
         this.history.computeIfAbsent(account, k -> new ArrayList<>()).add(tx);
      }
   }

   public static class Account {
      public String id;
      public String bank;
      public String currency;
      public String owner;
      public String type;
      public long balance;
      public boolean frozen;
      public Set<String> allowed;

      public Account(String i, String b, String c, String o, String t, long bal, boolean f, Set<String> a) {
         this.id = i;
         this.bank = b;
         this.currency = c;
         this.owner = o;
         this.type = t;
         this.balance = bal;
         this.frozen = f;
         this.allowed = a;
      }
   }

   public static class Atm {
      public String bank;
      public String currency;
      public String pos;
      public long fixedFee;
      public double percentFee;

      public Atm(String b, String c, String p, long f, double pct) {
         this.bank = b;
         this.currency = c;
         this.pos = p;
         this.fixedFee = f;
         this.percentFee = pct;
      }
   }

   public static class Bank {
      public String name;
      public String currency;
      public String countryCode;
      public String bankCode;
      public String owner;
      public String treasuryAccount;
      public String coreEntityId;
      public String jurisdictionId;
      public Set<String> staff;
      public Map<String, String> roles;
      public long fixedFee;
      public double percentFee;

      public Bank(String n, String c, String cc, String bc, String o, Set<String> s, long f, double p, String t) {
         this.name = n;
         this.currency = c;
         this.countryCode = cc;
         this.bankCode = bc;
         this.owner = o;
         this.staff = s;
         this.roles = new HashMap<>();
         this.fixedFee = f;
         this.percentFee = p;
         this.treasuryAccount = t;
      }
   }

   public static class Card {
      public String id;
      public String bank;
      public String account;
      public String owner;
      public String pin;
      public String color;
      public String type;
      public boolean frozen;
      public long tapLimit;
      public long dailyLimit;

      public Card(String i, String b, String a, String o, String p, String col, boolean f, String type) {
         this.id = i;
         this.bank = b;
         this.account = a;
         this.owner = o;
         this.pin = p;
         this.color = col;
         this.frozen = f;
         this.type = type;
         this.tapLimit = 0L;
         this.dailyLimit = 0L;
      }
   }

   public static class Company {
      public String name;
      public String account;
      public String defaultAccount;
      public String owner;
      public String status;
      public String coreEntityId;
      public String jurisdictionId;
      public Set<String> employees;
      public Set<String> accounts;
      public Map<String, String> roles;
      public double vatRate;

      public Company() {
      }

      public Company(String n, String a, String o, Set<String> e) {
         this.name = n;
         this.account = a;
         this.defaultAccount = a;
         this.owner = o;
         this.employees = e;
         this.accounts = new HashSet<>();
         if (a != null) {
            this.accounts.add(a);
         }

         this.roles = new HashMap<>();
         this.status = "ACTIVE";
         this.vatRate = 0.0;
      }
   }

   public static class CreditLine {
      public String card;
      public String bank;
      public String owner;
      public String currency;
      public String status;
      public String paymentAccount;
      public long creditLimit;
      public long usedCredit;
      public long minimumDue;
      public double interestRate;

      public CreditLine() {
      }

      public CreditLine(
         String card,
         String bank,
         String owner,
         String currency,
         long creditLimit,
         long usedCredit,
         double interestRate,
         long minimumDue,
         String status,
         String paymentAccount
      ) {
         this.card = card;
         this.bank = bank;
         this.owner = owner;
         this.currency = currency;
         this.creditLimit = creditLimit;
         this.usedCredit = usedCredit;
         this.interestRate = interestRate;
         this.minimumDue = minimumDue;
         this.status = status;
         this.paymentAccount = paymentAccount;
      }
   }

   public static class Currency {
      public String code;
      public String name;
      public String symbol;
      public String color;
      public String issuer;
      public long supply;
      public double inflation;
      public Map<String, Double> rates;
      public double fxSpread;

      public Currency() {
      }

      public Currency(String c, String n, String s, String col, String i, long sup, double inf, Map<String, Double> r, double spread) {
         this.code = c;
         this.name = n;
         this.symbol = s;
         this.color = col;
         this.issuer = i;
         this.supply = sup;
         this.inflation = inf;
         this.rates = r;
         this.fxSpread = spread;
      }
   }

   public static final class CurrencyResolver {
      public static MoneyState.CurrencyResolver.Result resolve(String input) {
         if (input != null && !input.isBlank()) {
            String q = input.trim();
            String upper = q.toUpperCase(Locale.ROOT);
            if (MoneyState.INSTANCE.currencies.containsKey(upper)) {
               return new MoneyState.CurrencyResolver.Result(true, upper, "");
            }

            List<MoneyState.Currency> matches = new ArrayList<>();

            for (MoneyState.Currency c : MoneyState.INSTANCE.currencies.values()) {
               if (c != null && (q.equals(c.symbol) || q.equalsIgnoreCase(c.name))) {
                  matches.add(c);
               }
            }

            if (matches.size() == 1) {
               return new MoneyState.CurrencyResolver.Result(true, matches.get(0).code, "");
            } else {
               return matches.size() > 1
                  ? new MoneyState.CurrencyResolver.Result(false, null, "Currency symbol " + q + " matches multiple currencies. Use the currency code instead.")
                  : new MoneyState.CurrencyResolver.Result(false, null, "Unknown currency " + q + ".");
            }
         } else {
            return new MoneyState.CurrencyResolver.Result(false, null, "Currency is required.");
         }
      }

      public record Result(boolean ok, String code, String message) {
      }
   }

   public static class DirectDebitMandate {
      public String id;
      public String fromAccount;
      public String toAccount;
      public String reason;
      public String createdBy;
      public String acceptedBy;
      public String company;
      public String interval;
      public String status;
      public String loanId;
      public long amount;
      public long nextDue;
      public long lastFailure;
      public boolean active;

      public DirectDebitMandate(String id, String f, String t, long a, String r, String by, boolean active) {
         this.id = id;
         this.fromAccount = f;
         this.toAccount = t;
         this.amount = a;
         this.reason = r;
         this.createdBy = by;
         this.active = active;
         this.status = active ? "ACTIVE" : "INACTIVE";
         this.interval = "MANUAL";
      }
   }

   public static class DirectDebitRequest {
      public String id;
      public String company;
      public String fromAccount;
      public String toAccount;
      public String interval;
      public String reason;
      public String createdBy;
      public String status;
      public String mandateId;
      public String requestedPlayer;
      public String currency;
      public long amount;
      public long createdAt;

      public DirectDebitRequest(
         String id, String company, String f, String t, long amount, String interval, String reason, String by, long createdAt, String status
      ) {
         this.id = id;
         this.company = company;
         this.fromAccount = f;
         this.toAccount = t;
         this.amount = amount;
         this.interval = interval;
         this.reason = reason;
         this.createdBy = by;
         this.createdAt = createdAt;
         this.status = status;
         this.requestedPlayer = "";
         this.currency = "";
      }
   }

   private static class ExternalVatInfo {
      public double rate;
      public String state;
      public String treasuryAccount;

      ExternalVatInfo(double rate, String state, String treasuryAccount) {
         this.rate = rate;
         this.state = state;
         this.treasuryAccount = treasuryAccount;
      }
   }

   public static class LoanContract {
      public String id;
      public String offerId;
      public String bank;
      public String player;
      public String borrowerAccount;
      public String repaymentAccount;
      public String status;
      public String mandateId;
      public long principal;
      public long totalRepayable;
      public long remaining;
      public long monthlyPayment;
      public long startedAt;
      public long nextDue;
      public long paid;
      public int months;
      public double interestRate;

      public LoanContract(
         String id,
         String offerId,
         String bank,
         String player,
         String borrowerAccount,
         String repaymentAccount,
         long principal,
         long totalRepayable,
         long remaining,
         long monthlyPayment,
         int months,
         double interestRate,
         long startedAt,
         long nextDue,
         String status,
         String mandateId,
         long paid
      ) {
         this.id = id;
         this.offerId = offerId;
         this.bank = bank;
         this.player = player;
         this.borrowerAccount = borrowerAccount;
         this.repaymentAccount = repaymentAccount;
         this.principal = principal;
         this.totalRepayable = totalRepayable;
         this.remaining = remaining;
         this.monthlyPayment = monthlyPayment;
         this.months = months;
         this.interestRate = interestRate;
         this.startedAt = startedAt;
         this.nextDue = nextDue;
         this.status = status;
         this.mandateId = mandateId;
         this.paid = paid;
      }
   }

   public static class LoanOffer {
      public String id;
      public String bank;
      public String createdBy;
      public String player;
      public String repaymentAccount;
      public String reason;
      public String status;
      public String loanId;
      public long principal;
      public long createdAt;
      public long monthlyPayment;
      public long totalRepayable;
      public int months;
      public double interestRate;

      public LoanOffer(
         String id,
         String bank,
         String createdBy,
         String player,
         long principal,
         int months,
         double interestRate,
         String repaymentAccount,
         String reason,
         long createdAt,
         String status,
         long monthlyPayment,
         long totalRepayable
      ) {
         this.id = id;
         this.bank = bank;
         this.createdBy = createdBy;
         this.player = player;
         this.principal = principal;
         this.months = months;
         this.interestRate = interestRate;
         this.repaymentAccount = repaymentAccount;
         this.reason = reason;
         this.createdAt = createdAt;
         this.status = status;
         this.monthlyPayment = monthlyPayment;
         this.totalRepayable = totalRepayable;
      }
   }

   public static class PayrollEntry {
      public String id;
      public String company;
      public String fromAccount;
      public String employeeAccount;
      public String interval;
      public long amount;
      public long nextDue;
      public boolean active;

      public PayrollEntry(String id, String c, String f, String e, long a, String i, long n, boolean active) {
         this.id = id;
         this.company = c;
         this.fromAccount = f;
         this.employeeAccount = e;
         this.amount = a;
         this.interval = i;
         this.nextDue = n;
         this.active = active;
      }
   }

   public static class PendingBill {
      public String toAccount;
      public String displayName;
      public String reason;
      public String type;
      public String target;
      public long amount;
      public long expires;

      public PendingBill(String to, long a, String d, String r, long e, String type, String target) {
         this.toAccount = to;
         this.amount = a;
         this.displayName = d;
         this.reason = r;
         this.expires = e;
         this.type = type;
         this.target = target;
      }
   }

   public static class PendingPosPayment {
      public String pos;
      public String card;
      public long expires;

      public PendingPosPayment(String p, String c, long e) {
         this.pos = p;
         this.card = c;
         this.expires = e;
      }
   }

   public static class PosCharge {
      public long amount;
      public String createdBy;
      public String reason;
      public long expires;

      public PosCharge(long a, String c, long e) {
         this(a, c, e, "POS payment");
      }

      public PosCharge(long a, String c, long e, String r) {
         this.amount = a;
         this.createdBy = c;
         this.expires = e;
         this.reason = r;
      }
   }

   public static class PosTerminal {
      public String account;
      public String owner;
      public String ownerName;
      public String pos;

      public PosTerminal(String a, String o, String n, String p) {
         this.account = a;
         this.owner = o;
         this.ownerName = n;
         this.pos = p;
      }
   }

   public static class Receipt {
      public String id;
      public String time;
      public String buyer;
      public String merchant;
      public String merchantAccount;
      public String cashier;
      public String currency;
      public String paymentMethod;
      public String paymentDisplay;
      public String cardId;
      public String reason;
      public String status;
      public String bookId;
      public String originalReceipt;
      public String location;
      public String vatState;
      public String vatTreasuryAccount;
      public String vatRoutingStatus;
      public long total;
      public long net;
      public long vat;
      public long refunded;
      public double vatRate;
      public boolean vatRouted;
      public List<MoneyState.ReceiptLine> lines;

      public Receipt(
         String id,
         String time,
         String buyer,
         String merchant,
         String merchantAccount,
         String cashier,
         long total,
         long net,
         long vat,
         String currency,
         String paymentMethod,
         String cardId,
         String reason,
         List<MoneyState.ReceiptLine> lines,
         String status,
         long refunded,
         String bookId,
         String originalReceipt
      ) {
         this.id = id;
         this.time = time;
         this.buyer = buyer;
         this.merchant = merchant;
         this.merchantAccount = merchantAccount;
         this.cashier = cashier;
         this.total = total;
         this.net = net;
         this.vat = vat;
         this.currency = currency;
         this.paymentMethod = paymentMethod;
         this.paymentDisplay = "";
         this.cardId = cardId;
         this.reason = reason;
         this.lines = lines;
         this.status = status;
         this.refunded = refunded;
         this.bookId = bookId;
         this.originalReceipt = originalReceipt;
         this.location = "";
         this.vatState = "";
         this.vatTreasuryAccount = "";
         this.vatRoutingStatus = "";
         this.vatRate = 0.0;
         this.vatRouted = false;
      }
   }

   public static class ReceiptBook {
      public String id;
      public String company;
      public String created;
      public String signature;
      public List<String> receipts;
      public long total;
      public long vat;
      public long refunds;
      public int cashCount;
      public int digitalCount;

      public ReceiptBook(
         String id,
         String company,
         String created,
         List<String> receipts,
         long total,
         long vat,
         long refunds,
         int cashCount,
         int digitalCount,
         String signature
      ) {
         this.id = id;
         this.company = company;
         this.created = created;
         this.receipts = receipts;
         this.total = total;
         this.vat = vat;
         this.refunds = refunds;
         this.cashCount = cashCount;
         this.digitalCount = digitalCount;
         this.signature = signature;
      }
   }

   public static class ReceiptLine {
      public String label;
      public long amount;
      public int quantity;

      public ReceiptLine(String label, long amount, int quantity) {
         this.label = label;
         this.amount = amount;
         this.quantity = quantity;
      }
   }

   public static class Transaction {
      public long id;
      public long amount;
      public String time;
      public String type;
      public String from;
      public String to;
      public String currency;
      public String reason;
      public String reference;

      public Transaction(long id, String time, String type, String from, String to, long amount, String currency, String reason) {
         this.id = id;
         this.time = time;
         this.type = type;
         this.from = from;
         this.to = to;
         this.amount = amount;
         this.currency = currency;
         this.reason = reason;
         this.reference = "";
      }
   }
}
