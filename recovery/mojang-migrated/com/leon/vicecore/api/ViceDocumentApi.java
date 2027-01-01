package com.leon.vicecore.api;

import com.leon.vicecore.ViceCoreState;

public final class ViceDocumentApi {
   private ViceDocumentApi() {
   }

   public static ViceCoreState.DocumentRecord createDocument(
      ViceCoreState.DocumentType type, String issuerInstitutionId, String targetId, String title, Long amount, String currency, String sourceMod
   ) {
      return ViceCoreState.INSTANCE.createDocument(type, issuerInstitutionId, targetId, title, amount, currency, sourceMod);
   }

   public static ViceCoreState.DocumentRecord get(String id) {
      return ViceCoreState.INSTANCE.documents.get(id);
   }
}
