package com.leon.vicecore.api;

import java.util.Optional;

public final class ViceOwnerRefParser {
   private ViceOwnerRefParser() {
   }

   public static String canonical(String input) {
      return ViceOwnerRefService.normalize(input);
   }

   public static Optional<ViceOwnerRef> parse(String input) {
      String n = canonical(input);
      int i = n.indexOf(58);
      return i > 0 && i != n.length() - 1 ? Optional.of(new ViceOwnerRef(n.substring(0, i), n.substring(i + 1))) : Optional.empty();
   }
}
