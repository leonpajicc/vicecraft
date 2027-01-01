package com.leon.vicecore.transaction;

import java.util.ArrayList;
import java.util.List;

public class ViceTransaction {
   private final List<Runnable> rollbacks = new ArrayList<>();
   private boolean committed;

   public void rollbackWith(Runnable rollback) {
      if (rollback != null) {
         this.rollbacks.add(rollback);
      }
   }

   public void commit() {
      this.committed = true;
   }

   public void rollback() {
      if (!this.committed) {
         for (int i = this.rollbacks.size() - 1; i >= 0; i--) {
            this.rollbacks.get(i).run();
         }
      }
   }
}
