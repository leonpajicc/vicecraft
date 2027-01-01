package com.leon.viceeconomy.permission;

import com.leon.vicecore.api.ViceOwnerRefService;
import com.leon.viceeconomy.data.MoneyState;
import java.util.UUID;

public final class AccountPermissionService {
   private AccountPermissionService() {
   }

   public static boolean hasRight(String accountId, UUID actor, AccountRight right) {
      if (accountId != null && actor != null && right != null) {
         MoneyState.Account account = MoneyState.INSTANCE.accounts.get(accountId);
         if (account == null) {
            return false;
         } else {
            String owner = MoneyState.INSTANCE.accountOwnerRef(accountId);
            if (ViceOwnerRefService.canAct(actor, owner, right.name())) {
               return true;
            } else if (account.allowed == null || !account.allowed.contains(actor.toString()) && !account.allowed.contains("player:" + actor)) {
               MoneyState.Bank bank = MoneyState.INSTANCE.banks.get(account.bank);
               return bank != null && bankAllows(bank.bankCode, actor, right);
            } else {
               return true;
            }
         }
      } else {
         return false;
      }
   }

   private static boolean bankAllows(String bankCode, UUID actor, AccountRight right) {
      String perm = switch (right) {
         case ACCOUNT_CARD_ISSUE, ACCOUNT_CARD_REVOKE -> "ISSUE_CARD";
         case ACCOUNT_FREEZE, ACCOUNT_UNFREEZE, ACCOUNT_CLOSE, ACCOUNT_ADMIN -> "MANAGE_ACCOUNT";
         default -> "VIEW_BANK";
      };
      return MoneyState.INSTANCE.bankCan(bankCode, actor, perm);
   }

   public static String explain(String accountId, UUID actor, AccountRight right) {
      MoneyState.Account account = MoneyState.INSTANCE.accounts.get(accountId);
      if (account == null) {
         return "§cAccount not found: §f" + accountId;
      } else if (account.frozen && right == AccountRight.ACCOUNT_TRANSFER) {
         return "§cAccount is frozen.";
      } else {
         return !hasRight(accountId, actor, right) ? "§cMissing account permission: §f" + right.name() : "§aAllowed.";
      }
   }
}
