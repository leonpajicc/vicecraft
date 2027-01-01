package com.leon.vicecore.transaction;

public final class ViceTransactionManager {
   private ViceTransactionManager() {
   }

   public static ViceTransaction begin() {
      return new ViceTransaction();
   }
}
