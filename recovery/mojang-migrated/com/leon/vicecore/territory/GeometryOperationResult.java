package com.leon.vicecore.territory;

public class GeometryOperationResult {
   private final boolean ok;
   private final String message;

   private GeometryOperationResult(boolean ok, String message) {
      this.ok = ok;
      this.message = message;
   }

   public boolean ok() {
      return this.ok;
   }

   public String message() {
      return this.message;
   }

   public static GeometryOperationResult success() {
      return new GeometryOperationResult(true, "ok");
   }

   public static GeometryOperationResult fail(String message) {
      return new GeometryOperationResult(false, message);
   }
}
