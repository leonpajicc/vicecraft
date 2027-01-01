package com.leon.vicecore.migration;

import com.leon.vicecore.ViceCoreState;

public interface CoreMigration {
   int version();

   String id();

   String description();

   boolean canRun(ViceCoreState var1);

   void run(ViceCoreState var1, String var2);
}
