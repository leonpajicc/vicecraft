package com.leon.viceeconomy.api;

import com.leon.vicecore.api.ViceJurisdictionService;
import com.leon.viceeconomy.data.MoneyState;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public final class ViceEconomyApi {
   private ViceEconomyApi() {
   }

   public static MoneyState.Receipt getReceipt(String reference) {
      return MoneyState.INSTANCE.receipts.get(reference);
   }

   public static MoneyState.ReceiptBook getReceiptBook(String reference) {
      return MoneyState.INSTANCE.receiptBooks.get(reference);
   }

   public static MoneyState.Company getCompany(String name) {
      return MoneyState.INSTANCE.findCompany(name);
   }

   public static List<MoneyState.Receipt> listReceiptsForMerchant(String merchant) {
      return MoneyState.INSTANCE
         .receipts
         .values()
         .stream()
         .filter(r -> r != null && (Objects.equals(r.merchant, merchant) || Objects.equals(r.merchantAccount, merchant)))
         .toList();
   }

   public static List<MoneyState.Receipt> listTaxableReceipts(String merchant) {
      return listReceiptsForMerchant(merchant).stream().filter(r -> r.vat > 0L && !"REFUNDED".equalsIgnoreCase(r.status)).toList();
   }

   public static MoneyState.Account getAccountByNumber(String accountNumber) {
      return MoneyState.INSTANCE.accounts.get(accountNumber);
   }

   public static List<MoneyState.Account> getAccountByOwner(String owner) {
      return MoneyState.INSTANCE.accounts.values().stream().filter(a -> a != null && Objects.equals(a.owner, owner)).toList();
   }

   public static String getTreasuryAccount(String bankCode) {
      MoneyState.Bank bank = MoneyState.INSTANCE.banks.get(bankCode == null ? "" : bankCode.toUpperCase(Locale.ROOT));
      return bank == null ? null : bank.treasuryAccount;
   }

   public static boolean validateTreasuryAccount(String accountNumber, String entityId) {
      MoneyState.Account account = getAccountByNumber(accountNumber);
      return account != null && !account.frozen;
   }

   public static boolean bindTreasuryAccountToEntity(String entityId, String accountNumber) {
      return !validateTreasuryAccount(accountNumber, entityId) ? false : ViceJurisdictionService.setTreasury(entityId, accountNumber, "vice-economy");
   }

   public static String getTreasuryAccountForEntity(String entityId) {
      return ViceJurisdictionService.getTreasuryAccount(entityId);
   }

   public static ViceEconomyApi.VatSummary getVatSummary(String merchant) {
      long gross = 0L;
      long vat = 0L;
      long routed = 0L;

      for (MoneyState.Receipt receipt : listTaxableReceipts(merchant)) {
         gross += receipt.total;
         vat += receipt.vat;
         if (receipt.vatRouted) {
            routed += receipt.vat;
         }
      }

      return new ViceEconomyApi.VatSummary(gross, vat, routed, Math.max(0L, vat - routed));
   }

   public static boolean createTransaction(UUID actor, String from, String to, long amount, String reason, String reference) {
      return MoneyState.INSTANCE.transfer(actor, from, to, amount, reason, reference);
   }

   public static long paymentsToTreasury(String treasury, String company, List<String> bookIds, String noticeId) {
      if (treasury != null && !treasury.isBlank()) {
         Set<String> companyAccounts = new HashSet<>();
         MoneyState.Company c = MoneyState.INSTANCE.findCompany(company);
         if (c != null) {
            if (c.account != null) {
               companyAccounts.add(c.account);
            }

            if (c.defaultAccount != null) {
               companyAccounts.add(c.defaultAccount);
            }

            if (c.accounts != null) {
               companyAccounts.addAll(c.accounts);
            }
         }

         Set<String> wantedBooks = new HashSet<>();
         if (bookIds != null) {
            for (String b : bookIds) {
               if (b != null && !b.isBlank()) {
                  wantedBooks.add(b.trim().toUpperCase(Locale.ROOT));
               }
            }
         }

         String wantedNotice = noticeId == null ? "" : noticeId.trim().toUpperCase(Locale.ROOT);
         Set<String> seen = new HashSet<>();
         long sum = 0L;
         List<MoneyState.Transaction> incoming = MoneyState.INSTANCE.history.getOrDefault(treasury, List.of());
         sum += sumMatchingTreasuryPayments(incoming, treasury, companyAccounts, wantedBooks, wantedNotice, seen);
         if (sum == 0L) {
            for (List<MoneyState.Transaction> list : MoneyState.INSTANCE.history.values()) {
               sum += sumMatchingTreasuryPayments(list, treasury, companyAccounts, wantedBooks, wantedNotice, seen);
            }
         }

         return sum;
      } else {
         return 0L;
      }
   }

   private static long sumMatchingTreasuryPayments(
      List<MoneyState.Transaction> txs, String treasury, Set<String> companyAccounts, Set<String> wantedBooks, String wantedNotice, Set<String> seen
   ) {
      long sum = 0L;
      if (txs == null) {
         return 0L;
      }

      for (MoneyState.Transaction t : txs) {
         if (t != null && Objects.equals(t.to, treasury)) {
            String type = t.type == null ? "" : t.type.toUpperCase(Locale.ROOT);
            if (type.endsWith("_IN") || "TRANSFER_IN".equals(type)) {
               String ref = t.reference == null ? "" : t.reference.trim().toUpperCase(Locale.ROOT);
               String reason = t.reason == null ? "" : t.reason.toUpperCase(Locale.ROOT);
               boolean noticeMatch = !wantedNotice.isBlank() && (wantedNotice.equals(ref) || reason.contains(wantedNotice));
               if (noticeMatch || companyAccounts.isEmpty() || companyAccounts.contains(t.from)) {
                  boolean match = noticeMatch;
                  if (!match) {
                     for (String b : wantedBooks) {
                        if (b.equals(ref) || reason.contains(b)) {
                           match = true;
                           break;
                        }
                     }
                  }

                  if (match) {
                     String unique = t.from + "|" + t.to + "|" + t.amount + "|" + ref + "|" + t.time;
                     if (seen.add(unique)) {
                        sum += t.amount;
                     }
                  }
               }
            }
         }
      }

      return sum;
   }

   public record VatSummary(long gross, long vat, long routed, long remaining) {
   }
}
