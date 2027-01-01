package com.leon.vicestock;

import com.leon.vicecore.beta.ViceDebtState;
import com.leon.viceeconomy.data.MoneyState;
import java.time.Instant;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public final class StockValuationEngine {
   private StockValuationEngine() {
   }

   public static void recalculateAll() {
      for (StockState.ListedSecurity s : StockState.INSTANCE.securities.values()) {
         valuation(s);
      }
   }

   public static StockValuationEngine.Valuation valuation(StockState.ListedSecurity sec) {
      StockState.CompanyFinancialSnapshot snap = snapshot(sec.companyCoreId, sec.currency);
      StockValuationEngine.Score score = score(sec, snap);
      long profitContribution = Math.max(0L, snap.profit30dMinor * 6L);
      long growthAdj = Math.round(profitContribution * ((score.growth() - 50.0) / 100.0));
      double debtStress = debtBurden(snap);
      long riskPenalty = Math.round(
         (snap.cashMinor + snap.assetValueMinor + profitContribution) * ((100.0 - score.compliance()) / 180.0 + Math.min(0.6, debtStress * 0.35))
      );
      long liquidityDiscount = Math.round((snap.cashMinor + snap.assetValueMinor) * liquidityDiscountRate(score));
      long fair = Math.max(1L, snap.cashMinor + snap.assetValueMinor - snap.debtMinor + profitContribution + growthAdj - riskPenalty - liquidityDiscount);
      long per = Math.max(1L, fair / Math.max(1L, sec.issuedShares));
      long indicative = Math.max(1L, Math.round(per * (0.7 + score.total() / 220.0)));
      sec.performanceScore = score.total();
      sec.revenueQualityScore = score.revenueQuality();
      sec.marketIntegrityScore = score.integrity();
      StockState.PerformanceSnapshot h = new StockState.PerformanceSnapshot();
      h.ticker = sec.ticker;
      h.time = Instant.now().toString();
      h.category = score.category();
      h.trend = score.trend();
      h.risk = score.risk();
      h.liquidity = score.liquidity();
      h.revenueProfitScore = score.revenueProfit();
      h.liquidityScore = score.cash();
      h.debtScore = score.debt();
      h.assetScore = score.asset();
      h.complianceScore = score.compliance();
      h.growthScore = score.growth();
      h.marketLiquidityScore = score.marketLiquidity();
      h.reputationScore = score.reputation();
      h.revenueQualityScore = score.revenueQuality();
      h.marketIntegrityScore = score.integrity();
      h.totalScore = score.total();
      h.fairValueMinor = fair;
      h.fairValuePerShareMinor = per;
      h.marketPriceMinor = sec.lastPriceMinor;
      h.volume = sec.dayVolume;
      StockState.INSTANCE.performanceHistory.add(h);

      while (StockState.INSTANCE.performanceHistory.size() > 1500) {
         StockState.INSTANCE.performanceHistory.remove(0);
      }

      return new StockValuationEngine.Valuation(
         snap.cashMinor, snap.assetValueMinor, snap.debtMinor, profitContribution, growthAdj, riskPenalty, liquidityDiscount, fair, per, indicative, score
      );
   }

   public static StockState.CompanyFinancialSnapshot snapshot(String companyId) {
      return snapshot(companyId, "");
   }

   public static StockState.CompanyFinancialSnapshot snapshot(String companyId, String securityCurrency) {
      StockState.CompanyFinancialSnapshot snap = new StockState.CompanyFinancialSnapshot();
      snap.companyId = companyId;
      snap.timestamp = Instant.now().toString();
      MoneyState.Company company = MoneyState.INSTANCE.findCompany(companyId);
      if (company == null) {
         for (MoneyState.Company c : MoneyState.INSTANCE.companies.values()) {
            if (Objects.equals(c.coreEntityId, companyId)) {
               company = c;
               break;
            }
         }
      }

      Set<String> accounts = new LinkedHashSet<>();
      if (company != null) {
         if (company.account != null) {
            accounts.add(company.account);
         }

         if (company.defaultAccount != null) {
            accounts.add(company.defaultAccount);
         }

         if (company.accounts != null) {
            accounts.addAll(company.accounts);
         }

         snap.employeeCount = company.employees == null ? 0 : company.employees.size();
      }

      long now = System.currentTimeMillis();
      long d1 = 86400000L;
      long d7 = d1 * 7L;
      long d30 = d1 * 30L;
      Set<String> customers = new HashSet<>();

      for (String acc : accounts) {
         MoneyState.Account a = MoneyState.INSTANCE.accounts.get(acc);
         if (a != null) {
            snap.cashMinor = snap.cashMinor + a.balance;
         }

         for (MoneyState.Transaction t : MoneyState.INSTANCE.history.getOrDefault(acc, List.of())) {
            long age = ageMillis(t.time, now);
            boolean incoming = Objects.equals(t.to, acc);
            boolean outgoing = Objects.equals(t.from, acc);
            StockValuationEngine.RevenueClass rc = classify(t, accounts, company);
            if (incoming && rc.revenue) {
               addRevenue(snap, t.amount, age, d1, d7, d30, rc.quality);
               if (t.from != null) {
                  customers.add(t.from);
               }
            }

            if (outgoing && rc.expense) {
               addExpense(snap, t.amount, age, d1, d7, d30);
            }

            if (rc.debt) {
               snap.debtMinor = snap.debtMinor + t.amount;
            }
         }
      }

      for (MoneyState.LoanContract l : MoneyState.INSTANCE.loans.values()) {
         if (accounts.contains(l.borrowerAccount) || accounts.contains(l.repaymentAccount)) {
            snap.loanDebtMinor = snap.loanDebtMinor + Math.max(0L, l.remaining);
            snap.debtMinor = snap.debtMinor + Math.max(0L, l.remaining);
         }
      }

      applyCoreDebtExposure(snap, company, companyId, securityCurrency);
      snap.profit1dMinor = snap.revenue1dMinor - snap.expenses1dMinor;
      snap.profit7dMinor = snap.revenue7dMinor - snap.expenses7dMinor;
      snap.profit30dMinor = snap.revenue30dMinor - snap.expenses30dMinor;
      snap.customerCount = customers.size();
      snap.activePosTerminalCount = (int)MoneyState.INSTANCE.posTerminals.values().stream().filter(p -> accounts.contains(p.account)).count();
      snap.activeContractCount = (int)MoneyState.INSTANCE
         .mandates
         .values()
         .stream()
         .filter(m -> accounts.contains(m.toAccount) || accounts.contains(m.fromAccount))
         .count();
      snap.assetValueMinor = snap.cashMinor + snap.propertyValueMinor + snap.infrastructureValueMinor + snap.ownedSharesValueMinor;
      StockState.INSTANCE.snapshots.add(snap);

      while (StockState.INSTANCE.snapshots.size() > 1500) {
         StockState.INSTANCE.snapshots.remove(0);
      }

      return snap;
   }

   private static void applyCoreDebtExposure(StockState.CompanyFinancialSnapshot snap, MoneyState.Company company, String companyId, String securityCurrency) {
      Set<String> refs = new LinkedHashSet<>();
      addCompanyRefs(refs, companyId);
      if (company != null) {
         addCompanyRefs(refs, company.name);
         addCompanyRefs(refs, company.coreEntityId);
         if (company.account != null) {
            refs.add("account:" + company.account);
         }

         if (company.defaultAccount != null) {
            refs.add("account:" + company.defaultAccount);
         }
      }

      if (!refs.isEmpty()) {
         String wantedCurrency = securityCurrency == null ? "" : securityCurrency.trim().toUpperCase(Locale.ROOT);
         long active = 0L;
         long overdue = 0L;
         long justiceReady = 0L;
         long count = 0L;

         for (ViceDebtState.DebtRecord d : ViceDebtState.INSTANCE.debts.values()) {
            if (d != null && activeDebtStatus(d.status)) {
               String debtor = d.debtorRef == null ? "" : d.debtorRef.trim();
               boolean match = refs.stream().anyMatch(r -> r.equalsIgnoreCase(debtor));
               if (match) {
                  String cur = d.currency == null ? "" : d.currency.trim().toUpperCase(Locale.ROOT);
                  if (wantedCurrency.isBlank() || cur.isBlank() || wantedCurrency.equals(cur)) {
                     long out = Math.max(0L, d.outstandingMinor);
                     active += out;
                     count++;
                     if ("overdue".equalsIgnoreCase(d.status)) {
                        overdue += out;
                     }

                     if (d.justiceEscalationReady) {
                        justiceReady += out;
                     }

                     if ("resource_build_bill".equalsIgnoreCase(d.sourceSystem)
                        || "resource_buy".equalsIgnoreCase(d.sourceSystem)
                        || "contract_obligation".equalsIgnoreCase(d.sourceSystem)) {
                        snap.unpaidBillsMinor += out;
                     }
                  }
               }
            }
         }

         if (active > 0L) {
            snap.debtMinor += active;
            snap.failedPaymentCount = snap.failedPaymentCount + Math.min(Integer.MAX_VALUE, (int)Math.min(count, 1000000L));
            long impaired = overdue + justiceReady;
            if (impaired > 0L) {
               snap.unpaidFinesMinor += impaired;
            }

            int notices = 0;
            if (active > snap.cashMinor) {
               notices++;
            }

            if (active > snap.cashMinor * 2L) {
               notices++;
            }

            if (overdue > 0L) {
               notices += 2;
            }

            if (justiceReady > 0L) {
               notices += 3;
            }

            snap.overdueNoticeCount += notices;
         }
      }
   }

   private static void addCompanyRefs(Set<String> refs, String id) {
      if (id != null && !id.isBlank()) {
         refs.add("company:" + id.trim());
         refs.add(id.trim());
      }
   }

   private static boolean activeDebtStatus(String status) {
      String s = status == null ? "" : status.toLowerCase(Locale.ROOT);
      return !s.equals("paid") && !s.equals("cancelled") && !s.equals("void") && !s.equals("forgiven");
   }

   private static StockValuationEngine.RevenueClass classify(MoneyState.Transaction t, Set<String> companyAccounts, MoneyState.Company company) {
      String type = (t.type == null ? "" : t.type).toUpperCase(Locale.ROOT);
      String reason = (t.reason == null ? "" : t.reason).toUpperCase(Locale.ROOT);
      boolean internal = companyAccounts.contains(t.from) && companyAccounts.contains(t.to);
      if (internal) {
         return new StockValuationEngine.RevenueClass(false, false, false, 0.0);
      } else if (type.contains("LOAN")) {
         return new StockValuationEngine.RevenueClass(false, false, true, 0.0);
      } else if (type.contains("STOCK_IPO") || type.contains("STOCK_TRADE") || type.contains("REFUND")) {
         return new StockValuationEngine.RevenueClass(false, false, false, 0.0);
      } else if (!reason.contains("OWNER CAPITAL") && !reason.contains("CAPITAL INJECTION")) {
         boolean rev = type.contains("POS")
            || type.contains("CARD_PAYMENT_IN")
            || type.contains("CHEST")
            || reason.contains("SALE")
            || reason.contains("BILL PAID")
            || reason.contains("SERVICE");
         boolean exp = type.endsWith("_OUT")
            || reason.contains("PAYROLL")
            || reason.contains("RENT")
            || reason.contains("TAX")
            || reason.contains("FINE")
            || reason.contains("DIVIDEND")
            || reason.contains("BUYBACK")
            || reason.contains("FEE")
            || reason.contains("DEBT PAYMENT");
         double q = !reason.contains("RELATED") && !reason.contains("OWNER") ? (!type.contains("POS") && !type.contains("CHEST") ? 70 : 95) : 25.0;
         return new StockValuationEngine.RevenueClass(rev, exp, false, q);
      } else {
         return new StockValuationEngine.RevenueClass(false, false, false, 0.0);
      }
   }

   private static void addRevenue(StockState.CompanyFinancialSnapshot s, long amount, long age, long d1, long d7, long d30, double q) {
      if (age <= d1) {
         s.revenue1dMinor += amount;
      }

      if (age <= d7) {
         s.revenue7dMinor += amount;
      }

      if (age <= d30) {
         s.revenue30dMinor += amount;
      }

      s.revenueQualityScore = Math.min(s.revenueQualityScore, q);
   }

   private static void addExpense(StockState.CompanyFinancialSnapshot s, long amount, long age, long d1, long d7, long d30) {
      if (age <= d1) {
         s.expenses1dMinor += amount;
      }

      if (age <= d7) {
         s.expenses7dMinor += amount;
      }

      if (age <= d30) {
         s.expenses30dMinor += amount;
      }
   }

   private static long ageMillis(String iso, long now) {
      try {
         return Math.max(0L, now - Instant.parse(iso).toEpochMilli());
      } catch (Exception e) {
         return Long.MAX_VALUE;
      }
   }

   private static StockValuationEngine.Score score(StockState.ListedSecurity sec, StockState.CompanyFinancialSnapshot s) {
      double debtBurden = debtBurden(s);
      double rp = clamp(50.0 + s.profit30dMinor / 10000.0 - Math.min(35.0, debtBurden * 18.0));
      double dailyBurn = Math.max(1.0, s.expenses30dMinor / 30.0);
      double immediateObligation = Math.max(dailyBurn, Math.max(1.0, s.debtMinor / 30.0));
      double cash = clamp(s.cashMinor / immediateObligation * 3.0 - Math.min(45.0, debtBurden * 35.0) - s.failedPaymentCount * 4.0);
      double debt = clamp(100.0 - debtBurden * 105.0 - (s.cashMinor < s.debtMinor ? 25.0 : 0.0) - s.failedPaymentCount * 5.0);
      double asset = clamp(50.0 + s.assetValueMinor / 20000.0 - Math.min(45.0, Math.max(0L, s.debtMinor - s.assetValueMinor) / 10000.0));
      double compliance = clamp(
         100 - s.overdueNoticeCount * 18 - (s.unpaidTaxMinor + s.unpaidFinesMinor) / 7000.0 - Math.min(55.0, Math.max(0L, s.debtMinor - s.cashMinor) / 10000.0)
      );
      double growth = clamp(50.0 + s.profit7dMinor / Math.max(1.0, Math.abs(s.profit30dMinor) / 4.0) * 10.0 - Math.min(30.0, debtBurden * 20.0));
      double ml = marketLiquidityScore(sec);
      double rep = clamp(80 - (sec.status != null && !sec.status.equals("ACTIVE") ? 50 : 0) - s.overdueNoticeCount * 4 - s.failedPaymentCount * 2);
      double rq = clamp(s.revenueQualityScore);
      double integrity = integrity(sec);
      double total = rp * 0.18 + cash * 0.2 + debt * 0.2 + asset * 0.07 + compliance * 0.17 + growth * 0.06 + ml * 0.05 + rep * 0.07;
      total = total * 0.92 + rq * 0.03 + integrity * 0.05;
      if (s.debtMinor > s.cashMinor && s.revenue30dMinor <= 0L) {
         total = Math.min(total, 42.0);
      }

      if (s.debtMinor > s.cashMinor + Math.max(0L, s.assetValueMinor) && s.debtMinor > 0L) {
         total = Math.min(total, 35.0);
      }

      if (s.overdueNoticeCount >= 3 || s.unpaidFinesMinor > 0L) {
         total = Math.min(total, 30.0);
      }

      String cat = category(total);
      String trend = growth > 65.0 && debtBurden < 0.6
         ? "Growing"
         : (!(growth < 40.0) && !(debtBurden > 1.2) && s.failedPaymentCount <= 0 ? "Stable" : "Declining");
      String risk = !(total < 35.0) && !(compliance < 35.0) && !(debt < 25.0)
         ? (!(total < 45.0) && !(compliance < 50.0) ? (total < 70.0 ? "Medium" : "Low") : "High")
         : "Critical";
      String liq = liquidity(sec);
      return new StockValuationEngine.Score(cat, total, rp, cash, debt, asset, compliance, growth, ml, rep, rq, integrity, trend, risk, liq);
   }

   private static double debtBurden(StockState.CompanyFinancialSnapshot s) {
      double capacity = Math.max(1.0, s.cashMinor + Math.max(0L, s.assetValueMinor) * 0.5 + Math.max(0L, s.revenue30dMinor) * 3.0);
      return Math.max(0.0, s.debtMinor / capacity);
   }

   private static double marketLiquidityScore(StockState.ListedSecurity sec) {
      long trades = StockState.INSTANCE.trades.stream().filter(t -> Objects.equals(t.securityId, sec.id)).count();
      return clamp(20L + Math.min(80L, trades * 8L) + Math.min(20L, sec.dayVolume / 100L));
   }

   public static String liquidity(StockState.ListedSecurity sec) {
      double x = marketLiquidityScore(sec);
      return x >= 85.0 ? "Excellent" : (x >= 70.0 ? "Good" : (x >= 50.0 ? "Moderate" : (x >= 30.0 ? "Thin" : "Illiquid")));
   }

   public static double integrity(StockState.ListedSecurity sec) {
      double v = 100.0;
      if (sec.lastPriceMinor > 0L) {
         StockValuationEngine.ValuationLite vl = fairLite(sec);
         if (vl.per > 0L && sec.lastPriceMinor > vl.per * 3L && marketLiquidityScore(sec) < 50.0) {
            v -= 35.0;
         }
      }

      return clamp(v);
   }

   private static StockValuationEngine.ValuationLite fairLite(StockState.ListedSecurity sec) {
      Optional<StockState.PerformanceSnapshot> p = StockState.INSTANCE
         .performanceHistory
         .stream()
         .filter(x -> Objects.equals(x.ticker, sec.ticker))
         .reduce((a, b) -> b);
      return new StockValuationEngine.ValuationLite(p.<Long>map(x -> x.fairValuePerShareMinor).orElse(sec.ipoPriceMinor));
   }

   private static double liquidityDiscountRate(StockValuationEngine.Score s) {
      return switch (s.risk) {
         case "Critical" -> 0.3;
         case "High" -> 0.18;
         case "Medium" -> 0.07;
         default -> {
            switch (s.liquidity) {
               case "Illiquid":
                  yield 0.1;
                  break;
               case "Thin":
                  yield 0.05;
                  break;
               default:
                  yield 0.0;
            }
         }
      };
   }

   public static double riskSpread(StockState.ListedSecurity sec, StockValuationEngine.Valuation v) {
      return (100.0 - v.score().total()) / 1200.0
         + ("Illiquid".equals(v.score().liquidity()) ? 0.05 : 0.0)
         + ("Critical".equals(v.score().risk()) ? 0.12 : 0.0)
         + ("High".equals(v.score().risk()) ? 0.06 : 0.0);
   }

   public static String category(double score) {
      return score >= 90.0
         ? "Excellent"
         : (score >= 75.0 ? "Strong" : (score >= 60.0 ? "Stable" : (score >= 45.0 ? "Weak" : (score >= 30.0 ? "Distressed" : "Critical"))));
   }

   private static double clamp(double v) {
      return Math.max(0.0, Math.min(100.0, v));
   }

   private record RevenueClass(boolean revenue, boolean expense, boolean debt, double quality) {
   }

   public record Score(
      String category,
      double total,
      double revenueProfit,
      double cash,
      double debt,
      double asset,
      double compliance,
      double growth,
      double marketLiquidity,
      double reputation,
      double revenueQuality,
      double integrity,
      String trend,
      String risk,
      String liquidity
   ) {
   }

   public record Valuation(
      long cashMinor,
      long assetsMinor,
      long debtMinor,
      long profitContributionMinor,
      long growthAdjustmentMinor,
      long riskPenaltyMinor,
      long liquidityDiscountMinor,
      long fairValueMinor,
      long fairValuePerShareMinor,
      long indicativePriceMinor,
      StockValuationEngine.Score score
   ) {
   }

   private record ValuationLite(long per) {
   }
}
