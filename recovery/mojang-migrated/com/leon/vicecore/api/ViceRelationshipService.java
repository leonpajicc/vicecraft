package com.leon.vicecore.api;

import com.leon.vicecore.ViceCoreState;
import java.util.Map;

public final class ViceRelationshipService {
   private ViceRelationshipService() {
   }

   public static ViceCoreState.ViceEntityRelationship relate(
      String type, String sourceEntityId, String targetEntityId, String sourceMod, Map<String, String> metadata
   ) {
      return ViceCoreState.INSTANCE.relate(type, sourceEntityId, targetEntityId, sourceMod, metadata);
   }
}
