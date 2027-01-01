package com.leon.vicestock;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.leon.vicecore.ViceCoreState;
import com.leon.vicecore.api.ViceCapabilityService;
import com.leon.vicecore.api.ViceInstitutionApi;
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

public class StockState {
   public static final StockState INSTANCE = new StockState();
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private transient MinecraftServer server;
   public int schemaVersion = 7;
   public String savedByViceVersion = "0.7.2-beta";
   public String savedAt = "";
   public String worldId = "";
   public Map<String, StockState.Exchange> exchanges = new LinkedHashMap<>();
   public Map<String, StockState.ListedSecurity> securities = new LinkedHashMap<>();
   public Map<String, StockState.Order> orders = new LinkedHashMap<>();
   public List<StockState.Trade> trades = new ArrayList<>();
   public Map<String, StockState.Portfolio> portfolios = new LinkedHashMap<>();
   public Map<String, StockState.BrokerAccount> brokerAccounts = new LinkedHashMap<>();
   public Map<String, StockState.IPO> ipos = new LinkedHashMap<>();
   public List<StockState.CorporateAction> corporateActions = new ArrayList<>();
   public List<StockState.CompanyFinancialSnapshot> snapshots = new ArrayList<>();
   public List<StockState.PerformanceSnapshot> performanceHistory = new ArrayList<>();
   public List<StockState.MarketEvent> events = new ArrayList<>();
   public Map<String, StockState.Suspension> suspensions = new LinkedHashMap<>();
   public long nextOrder = 1L;
   public long nextTrade = 1L;
   public long nextPortfolio = 1L;
   public long nextBroker = 1L;
   public long nextIpo = 1L;
   public long nextEvent = 1L;
   public long nextAction = 1L;

   public void attachServer(MinecraftServer s) {
      this.reset();
      this.server = s;
      this.load(s);
      this.migrateAdditive();
      this.save();
   }

   public void tick() {
      if (this.server != null) {
         long ticks = this.server.getTickCount();
         if (ticks % 200L == 0L) {
            StockValuationEngine.recalculateAll();
            this.placeMarketMakerQuotes();
         }

         if (ticks % 1200L == 0L) {
            this.save();
         }
      }
   }

   private void reset() {
      this.exchanges.clear();
      this.securities.clear();
      this.orders.clear();
      this.trades.clear();
      this.portfolios.clear();
      this.brokerAccounts.clear();
      this.ipos.clear();
      this.corporateActions.clear();
      this.snapshots.clear();
      this.performanceHistory.clear();
      this.events.clear();
      this.suspensions.clear();
      this.nextOrder = this.nextTrade = this.nextPortfolio = this.nextBroker = this.nextIpo = this.nextEvent = this.nextAction = 1L;
      this.schemaVersion = 7;
      this.savedByViceVersion = "0.7.2-beta";
      this.savedAt = "";
      this.worldId = "";
   }

   private Path file(MinecraftServer s) {
      return ViceWorldStorage.file(s, "vice-stock", "state.json");
   }

   public void save() {
      if (this.server != null) {
         this.schemaVersion = Math.max(this.schemaVersion, 7);
         this.savedByViceVersion = "0.7.2-beta";
         this.savedAt = Instant.now().toString();

         try {
            this.worldId = this.server.getWorldPath(LevelResource.ROOT).toString();
         } catch (Throwable var2) {
         }

         ViceAtomicStorage.writeJson(this.file(this.server), this, "VICE Stock Market");
      }
   }

   private void load(MinecraftServer s) {
      Path f = this.file(s);
      if (Files.exists(f)) {
         try {
            StockState d = ViceAtomicStorage.readJson(f, StockState.class, null, "VICE Stock Market");
            if (d == null) {
               return;
            }

            this.copy(d);
         } catch (Exception e) {
            System.err.println("[VICE Stock] load failed " + e.getMessage());
         }
      }
   }

   private void copy(StockState d) {
      this.schemaVersion = Math.max(7, d.schemaVersion);
      this.savedByViceVersion = d.savedByViceVersion == null ? "0.7.2-beta" : d.savedByViceVersion;
      this.savedAt = d.savedAt == null ? "" : d.savedAt;
      this.worldId = d.worldId == null ? "" : d.worldId;
      this.exchanges = nn(d.exchanges);
      this.securities = nn(d.securities);
      this.orders = nn(d.orders);
      this.trades = d.trades == null ? new ArrayList<>() : d.trades;
      this.portfolios = nn(d.portfolios);
      this.brokerAccounts = nn(d.brokerAccounts);
      this.ipos = nn(d.ipos);
      this.corporateActions = d.corporateActions == null ? new ArrayList<>() : d.corporateActions;
      this.snapshots = d.snapshots == null ? new ArrayList<>() : d.snapshots;
      this.performanceHistory = d.performanceHistory == null ? new ArrayList<>() : d.performanceHistory;
      this.events = d.events == null ? new ArrayList<>() : d.events;
      this.suspensions = nn(d.suspensions);
      this.nextOrder = Math.max(1L, d.nextOrder);
      this.nextTrade = Math.max(1L, d.nextTrade);
      this.nextPortfolio = Math.max(1L, d.nextPortfolio);
      this.nextBroker = Math.max(1L, d.nextBroker);
      this.nextIpo = Math.max(1L, d.nextIpo);
      this.nextEvent = Math.max(1L, d.nextEvent);
      this.nextAction = Math.max(1L, d.nextAction);
   }

   private static <K, V> Map<K, V> nn(Map<K, V> in) {
      return in == null ? new LinkedHashMap<>() : new LinkedHashMap<>(in);
   }

   private void migrateAdditive() {
      for (StockState.Exchange e : this.exchanges.values()) {
         if (e != null) {
            if (e.coreInstitutionId == null || e.coreInstitutionId.isBlank()) {
               String id = "stock_exchange_" + (e.code == null ? "exchange" : e.code.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]+", "_"));
               ViceCoreState.Institution inst = ViceInstitutionApi.ensureInstitution(
                  id, ViceCoreState.InstitutionType.STOCK_EXCHANGE, e.displayName == null ? e.code : e.displayName, null, "vice-stock"
               );
               ViceCapabilityService.attach(inst.id, "stock_exchange", "vice-stock", "vice-stock");
               ViceCapabilityService.attach(inst.id, "can_own_bank_account", "vice-stock", "vice-stock");
               if (inst.metadata == null) {
                  inst.metadata = new LinkedHashMap<>();
               }

               if (e.code != null) {
                  inst.metadata.put("stockExchangeCode", e.code.toUpperCase(Locale.ROOT));
               }

               e.coreInstitutionId = inst.id;
            }

            if (!validCurrency(e.currency)) {
               String resolved = currencyFromAccount(e.settlementAccount);
               if (resolved == null) {
                  resolved = currencyFromAccount(e.feeAccount);
               }

               if (resolved == null) {
                  resolved = currencyFromAccount(e.marketMakerLiquidityAccount);
               }

               if (resolved == null) {
                  resolved = currencyFromJurisdiction(e.jurisdictionId);
               }

               e.currency = resolved == null ? "" : resolved;
            } else {
               e.currency = e.currency.toUpperCase(Locale.ROOT);
            }
         }
      }

      for (StockState.ListedSecurity sec : this.securities.values()) {
         if (sec.displayName == null || sec.displayName.isBlank()) {
            sec.displayName = sec.ticker;
         }

         if (sec.status == null) {
            sec.status = "ACTIVE";
         }

         StockState.Exchange e = this.exchange(sec.exchangeCode);
         if (!validCurrency(sec.currency) && e != null && validCurrency(e.currency)) {
            sec.currency = e.currency;
         } else if (validCurrency(sec.currency)) {
            sec.currency = sec.currency.toUpperCase(Locale.ROOT);
         }

         boolean hasTrades = this.trades.stream().anyMatch(t -> t != null && Objects.equals(t.securityId, sec.id));
         String companyOwner = "company:" + (sec.companyCoreId == null ? "" : sec.companyCoreId);
         StockState.Portfolio companyPortfolio = this.portfolioFor(companyOwner);
         StockState.Holding companyHolding = companyPortfolio.holdings.get(sec.id);
         if (!hasTrades && sec.issuedShares > 0L && sec.treasuryShares <= 0L && sec.freeFloatShares >= sec.issuedShares && companyHolding == null) {
            sec.treasuryShares = sec.issuedShares;
            sec.freeFloatShares = 0L;
            StockState.Holding h = new StockState.Holding();
            h.securityId = sec.id;
            h.ticker = sec.ticker;
            h.quantity = sec.issuedShares;
            h.averageCostMinor = Math.max(1L, sec.ipoPriceMinor > 0L ? sec.ipoPriceMinor : sec.lastPriceMinor);
            companyPortfolio.holdings.put(sec.id, h);
            companyPortfolio.history.add(Instant.now() + " MIGRATION treasury assigned " + sec.issuedShares + " " + sec.ticker);
            this.event(
               sec.ticker,
               "TREASURY_MIGRATION",
               sec.displayName + " initial shares assigned to company treasury; use /stock treasury offer to make them public."
            );
         }
      }

      for (StockState.Order o : this.orders.values()) {
         StockState.Exchange e = this.exchange(o.exchangeCode);
         if (!validCurrency(o.currency) && e != null && validCurrency(e.currency)) {
            o.currency = e.currency;
         }
      }

      for (StockState.Trade t : this.trades) {
         StockState.Exchange e = this.exchange(t.exchangeCode);
         if (!validCurrency(t.currency) && e != null && validCurrency(e.currency)) {
            t.currency = e.currency;
         }
      }

      for (StockState.IPO ipo : this.ipos.values()) {
         StockState.Exchange e = this.exchange(ipo.exchangeCode);
         if (!validCurrency(ipo.currency) && e != null && validCurrency(e.currency)) {
            ipo.currency = e.currency;
         }
      }
   }

   private static boolean validCurrency(String currency) {
      return currency != null && !currency.isBlank() && MoneyState.INSTANCE.currencies.containsKey(currency.toUpperCase(Locale.ROOT));
   }

   private static String normCurrency(String currency) {
      return validCurrency(currency) ? currency.toUpperCase(Locale.ROOT) : null;
   }

   private static String currencyFromAccount(String account) {
      if (account != null && !account.isBlank()) {
         MoneyState.Account a = MoneyState.INSTANCE.accounts.get(account);
         return a == null ? null : normCurrency(a.currency);
      } else {
         return null;
      }
   }

   private static String currencyFromJurisdiction(String jurisdictionRef) {
      if (jurisdictionRef != null && !jurisdictionRef.isBlank()) {
         ViceCoreState.Jurisdiction j = ViceCoreState.INSTANCE.findJurisdiction(jurisdictionRef);
         if (j == null) {
            j = ViceCoreState.INSTANCE.jurisdictions.get(jurisdictionRef);
         }

         if (j != null) {
            if (j.metadata != null) {
               for (String k : List.of("currency", "currencyCode", "defaultCurrency", "legalTender")) {
                  String c = normCurrency(j.metadata.get(k));
                  if (c != null) {
                     return c;
                  }
               }
            }

            for (MoneyState.Bank b : MoneyState.INSTANCE.banks.values()) {
               if (b != null && (Objects.equals(b.jurisdictionId, j.id) || j.code != null && j.code.equalsIgnoreCase(b.countryCode))) {
                  String c = normCurrency(b.currency);
                  if (c != null) {
                     return c;
                  }
               }
            }
         }

         return MoneyState.INSTANCE.currencies.size() == 1 ? MoneyState.INSTANCE.currencies.keySet().iterator().next().toUpperCase(Locale.ROOT) : null;
      } else {
         return null;
      }
   }

   public StockState.ListedSecurity findSecurity(String tickerOrId) {
      if (tickerOrId == null) {
         return null;
      }

      String q = tickerOrId.trim();
      StockState.ListedSecurity direct = this.securities.get(q);
      if (direct != null) {
         return direct;
      }

      for (StockState.ListedSecurity s : this.securities.values()) {
         if (q.equalsIgnoreCase(s.ticker) || q.equalsIgnoreCase(s.id)) {
            return s;
         }
      }

      return null;
   }

   public StockState.Exchange exchange(String code) {
      return code == null ? null : this.exchanges.get(code.toUpperCase(Locale.ROOT));
   }

   public StockState.Portfolio portfolioFor(String ownerRef) {
      for (StockState.Portfolio p : this.portfolios.values()) {
         if (Objects.equals(p.ownerRef, ownerRef)) {
            return p;
         }
      }

      StockState.Portfolio p = new StockState.Portfolio();
      p.id = "PF" + this.nextPortfolio++;
      p.ownerRef = ownerRef;
      p.displayName = "Portfolio " + p.id;
      this.portfolios.put(p.id, p);
      return p;
   }

   public void event(String ticker, String type, String text) {
      StockState.MarketEvent e = new StockState.MarketEvent();
      e.id = "EV" + this.nextEvent++;
      e.time = Instant.now().toString();
      e.ticker = ticker;
      e.type = type;
      e.text = text;
      this.events.add(0, e);

      while (this.events.size() > 500) {
         this.events.remove(this.events.size() - 1);
      }
   }

   public void placeMarketMakerQuotes() {
      for (StockState.ListedSecurity s : this.securities.values()) {
         StockState.Exchange e = this.exchange(s.exchangeCode);
         String sellId = "MM-" + (e == null ? s.exchangeCode : e.code) + "-" + s.ticker + "-SELL";
         if (e != null
            && e.marketMakerEnabled
            && e.marketMakerLiquidityAccount != null
            && !e.marketMakerLiquidityAccount.isBlank()
            && "ACTIVE".equals(s.status)) {
            StockValuationEngine.Valuation v = StockValuationEngine.valuation(s);
            long ref = Math.max(1L, v.fairValuePerShareMinor());
            double spread = Math.max(e.marketMakerSpreadPercent / 100.0, StockValuationEngine.riskSpread(s, v));
            long bid = Math.max(1L, Math.round(ref * (1.0 - spread)));
            long ask = Math.max(bid + 1L, Math.round(ref * (1.0 + spread)));
            int qty = (int)Math.max(1L, Math.min(e.marketMakerDepthShares, Math.max(1L, s.freeFloatShares / 100L)));
            this.upsertMakerOrder(e.code, s, "BUY", qty, bid);
            if (s.freeFloatShares > 0L) {
               this.upsertMakerOrder(e.code, s, "SELL", qty, ask);
            } else {
               StockState.Order oldSell = this.orders.get(sellId);
               if (oldSell != null) {
                  oldSell.status = "CANCELLED";
               }
            }
         } else {
            StockState.Order oldSell = this.orders.get(sellId);
            if (oldSell != null) {
               oldSell.status = "CANCELLED";
            }
         }
      }
   }

   private void upsertMakerOrder(String ex, StockState.ListedSecurity s, String side, int qty, long price) {
      String id = "MM-" + ex + "-" + s.ticker + "-" + side;
      StockState.Order o = this.orders.get(id);
      if (o == null) {
         o = new StockState.Order();
         o.id = id;
         this.orders.put(id, o);
      }

      StockState.Exchange e = this.exchange(ex);
      o.exchangeCode = ex;
      o.securityId = s.id;
      o.ticker = s.ticker;
      o.ownerRef = "system:market_maker";
      o.brokerAccountId = "MARKET_MAKER";
      o.cashAccount = e == null ? null : e.marketMakerLiquidityAccount;
      o.side = side;
      o.type = "LIMIT";
      o.quantity = qty;
      o.remainingQuantity = qty;
      o.limitPriceMinor = price;
      o.currency = s.currency;
      o.status = "OPEN";
      o.createdAt = Instant.now().toString();
      o.marketMaker = true;
   }

   public static class BrokerAccount {
      public String id;
      public String ownerRef;
      public String brokerBankRef;
      public String cashAccount;
      public String status = "ACTIVE";
      public Set<String> permissions = new LinkedHashSet<>();
   }

   public static class CompanyFinancialSnapshot {
      public String companyId;
      public String timestamp;
      public long cashMinor;
      public long revenue1dMinor;
      public long revenue7dMinor;
      public long revenue30dMinor;
      public long expenses1dMinor;
      public long expenses7dMinor;
      public long expenses30dMinor;
      public long profit1dMinor;
      public long profit7dMinor;
      public long profit30dMinor;
      public long debtMinor;
      public long loanDebtMinor;
      public long unpaidBillsMinor;
      public long unpaidTaxMinor;
      public long unpaidFinesMinor;
      public long payrollDueMinor;
      public long assetValueMinor;
      public long propertyValueMinor;
      public long infrastructureValueMinor;
      public long ownedSharesValueMinor;
      public int activeShopCount;
      public int activePosTerminalCount;
      public int activeContractCount;
      public int employeeCount;
      public int customerCount;
      public int failedPaymentCount;
      public int overdueNoticeCount;
      public double revenueQualityScore = 100.0;
   }

   public static class CorporateAction {
      public String id;
      public String ticker;
      public String type;
      public String details;
      public String timestamp;
   }

   public static class Exchange {
      public String code;
      public String displayName;
      public String coreInstitutionId;
      public String jurisdictionId;
      public String currency;
      public String settlementAccount;
      public String feeAccount;
      public String marketMakerLiquidityAccount;
      public String status = "OPEN";
      public Set<String> listedSecurityIds = new LinkedHashSet<>();
      public boolean marketMakerEnabled = true;
      public double marketMakerSpreadPercent = 2.5;
      public long marketMakerDepthShares = 100L;
      public long marketMakerExposureLimitMinor = 1000000L;
      public double dailyPriceLimitPercent = 30.0;
   }

   public static class Holding {
      public String securityId;
      public String ticker;
      public long quantity;
      public long averageCostMinor;
      public long realizedGainMinor;
   }

   public static class IPO {
      public String id;
      public String exchangeCode;
      public String companyCoreId;
      public String ticker;
      public String currency;
      public String status = "DRAFT";
      public String proceedsAccount;
      public long sharesOffered;
      public long priceMinor;
      public Map<String, Long> subscriptions = new LinkedHashMap<>();
      public Map<String, String> subscriptionAccounts = new LinkedHashMap<>();
      public Map<String, String> metadata = new LinkedHashMap<>();
   }

   public static class ListedSecurity {
      public String id;
      public String ticker;
      public String displayName;
      public String companyCoreId;
      public String exchangeCode;
      public String securityNumber;
      public String currency;
      public String status = "ACTIVE";
      public String createdAt;
      public long issuedShares;
      public long freeFloatShares;
      public long treasuryShares;
      public long ipoPriceMinor;
      public long lastPriceMinor;
      public long previousCloseMinor;
      public long dayVolume;
      public String lastTradeAt;
      public double performanceScore;
      public double revenueQualityScore = 100.0;
      public double marketIntegrityScore = 100.0;
      public Map<String, String> metadata = new LinkedHashMap<>();
   }

   public static class MarketEvent {
      public String id;
      public String time;
      public String ticker;
      public String type;
      public String text;
   }

   public static class Order {
      public String id;
      public String exchangeCode;
      public String securityId;
      public String ticker;
      public String ownerRef;
      public String brokerAccountId;
      public String cashAccount;
      public String side;
      public String type;
      public String currency;
      public String status = "OPEN";
      public String createdAt;
      public long quantity;
      public long remainingQuantity;
      public long limitPriceMinor;
      public boolean marketMaker;
   }

   public static class PerformanceSnapshot {
      public String ticker;
      public String time;
      public String category;
      public String trend;
      public String risk;
      public String liquidity;
      public double revenueProfitScore;
      public double liquidityScore;
      public double debtScore;
      public double assetScore;
      public double complianceScore;
      public double growthScore;
      public double marketLiquidityScore;
      public double reputationScore;
      public double revenueQualityScore;
      public double marketIntegrityScore;
      public double totalScore;
      public long fairValueMinor;
      public long fairValuePerShareMinor;
      public long marketPriceMinor;
      public long volume;
   }

   public static class Portfolio {
      public String id;
      public String ownerRef;
      public String displayName;
      public String brokerAccountId;
      public String cashAccount;
      public Map<String, StockState.Holding> holdings = new LinkedHashMap<>();
      public List<String> history = new ArrayList<>();
   }

   public static class Suspension {
      public String ticker;
      public String reason;
      public String time;
      public String source = "automatic";
   }

   public static class Trade {
      public String id;
      public String exchangeCode;
      public String securityId;
      public String ticker;
      public String buyerOwnerRef;
      public String sellerOwnerRef;
      public String buyerOrderId;
      public String sellerOrderId;
      public String currency;
      public String timestamp;
      public long quantity;
      public long priceMinor;
      public List<String> settlementTransactionRefs = new ArrayList<>();
   }
}
