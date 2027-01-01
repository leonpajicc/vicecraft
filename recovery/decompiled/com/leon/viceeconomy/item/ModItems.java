package com.leon.viceeconomy.item;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.class_1792;
import net.minecraft.class_2378;
import net.minecraft.class_2960;
import net.minecraft.class_5321;
import net.minecraft.class_7923;
import net.minecraft.class_7924;
import net.minecraft.class_1792.class_1793;

public class ModItems {
   public static class_1792 WALLET;
   public static class_1792 CREDIT_CARD;
   public static final Map<String, class_1792> DEBIT_CARDS = new LinkedHashMap<>();
   public static final Map<String, class_1792> CASH = new LinkedHashMap<>();
   public static final Map<Long, class_1792> CASH_DENOMS = new LinkedHashMap<>();
   public static final Map<String, Map<Long, class_1792>> COLORED_CASH_DENOMS = new LinkedHashMap<>();

   static class_2960 id(String path) {
      return class_2960.method_60655("vice-economy", path);
   }

   public static void register() {
      WALLET = reg("wallet", new WalletItem(new class_1793().method_7889(1).method_63686(class_5321.method_29179(class_7924.field_41197, id("wallet")))));
      CREDIT_CARD = reg(
         "credit_card", new CardItem(new class_1793().method_7889(1).method_63686(class_5321.method_29179(class_7924.field_41197, id("credit_card"))))
      );

      for (String c : List.of("blue", "cyan", "green", "gold", "red", "purple", "pink", "black")) {
         DEBIT_CARDS.put(
            c,
            reg(
               "debit_card_" + c,
               new CardItem(new class_1793().method_7889(1).method_63686(class_5321.method_29179(class_7924.field_41197, id("debit_card_" + c))))
            )
         );
         CASH.put(c, reg("cash_" + c, new CashItem(new class_1793().method_63686(class_5321.method_29179(class_7924.field_41197, id("cash_" + c))))));
      }

      for (long v : List.of(1L, 5L, 10L, 20L, 50L, 100L)) {
         String name = v <= 10L ? "coin_" + v : "note_" + v;
         CASH_DENOMS.put(v, reg(name, new CashItem(new class_1793().method_63686(class_5321.method_29179(class_7924.field_41197, id(name))))));
      }

      for (String c : List.of("blue", "cyan", "green", "gold", "red", "purple", "pink", "black")) {
         Map<Long, class_1792> byDenom = new LinkedHashMap<>();

         for (long v : List.of(1L, 5L, 10L, 20L, 50L, 100L)) {
            String base = v <= 10L ? "coin_" + v : "note_" + v;
            String name = base + "_" + c;
            byDenom.put(v, reg(name, new CashItem(new class_1793().method_63686(class_5321.method_29179(class_7924.field_41197, id(name))))));
         }

         COLORED_CASH_DENOMS.put(c, byDenom);
      }
   }

   public static class_1792 cardForColor(String color) {
      return DEBIT_CARDS.getOrDefault(color.toLowerCase(Locale.ROOT), DEBIT_CARDS.get("blue"));
   }

   public static class_1792 cashForColor(String color) {
      return CASH.getOrDefault(color.toLowerCase(Locale.ROOT), CASH.get("green"));
   }

   public static class_1792 cashForDenomination(long denomination) {
      return CASH_DENOMS.getOrDefault(denomination, cashForColor("green"));
   }

   public static class_1792 cashForDenomination(long denomination, String color) {
      String c = color == null ? "green" : color.toLowerCase(Locale.ROOT);
      Map<Long, class_1792> byDenom = COLORED_CASH_DENOMS.get(c);
      return byDenom != null && byDenom.containsKey(denomination) ? byDenom.get(denomination) : cashForDenomination(denomination);
   }

   static class_1792 reg(String path, class_1792 item) {
      return (class_1792)class_2378.method_10230(class_7923.field_41178, id(path), item);
   }
}
