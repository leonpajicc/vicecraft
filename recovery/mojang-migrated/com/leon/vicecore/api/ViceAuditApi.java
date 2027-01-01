package com.leon.vicecore.api;

import com.leon.vicecore.ViceCoreState;
import java.util.Map;

public final class ViceAuditApi {
   private ViceAuditApi() {
   }

   public static ViceCoreState.AuditRecord log(
      String actor, String sourceMod, String action, String targetType, String targetId, String oldValue, String newValue, Map<String, String> metadata
   ) {
      ViceCoreState.AuditRecord record = ViceCoreState.INSTANCE.log(actor, sourceMod, action, targetType, targetId, oldValue, newValue, metadata);
      ViceCoreState.INSTANCE.save();
      return record;
   }
}
