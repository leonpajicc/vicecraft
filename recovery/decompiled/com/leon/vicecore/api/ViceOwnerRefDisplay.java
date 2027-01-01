package com.leon.vicecore.api;

public final class ViceOwnerRefDisplay {
   private ViceOwnerRefDisplay() {
   }

   public static String display(String ownerRef) {
      return ViceOwnerRefService.display(ownerRef);
   }
}
