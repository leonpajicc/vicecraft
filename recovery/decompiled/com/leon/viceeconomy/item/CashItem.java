package com.leon.viceeconomy.item;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_2561;
import net.minecraft.class_9334;
import net.minecraft.class_1792.class_1793;

public class CashItem extends class_1792 {
   public CashItem(class_1793 settings) {
      super(settings);
   }

   public static class_1799 create(String code, long amount, String color) {
      class_1799 s = new class_1799(ModItems.cashForDenomination(amount, color));
      s.method_57379(class_9334.field_49631, class_2561.method_43470("Cash " + code.toUpperCase() + " " + amount));
      return s;
   }

   public static List<class_1799> createDenominated(String code, long amount, String color) {
      List<class_1799> out = new ArrayList<>();
      long remaining = amount;
      long[] denoms = new long[]{100L, 50L, 20L, 10L, 5L, 1L};

      for (long d : denoms) {
         long count = remaining / d;
         remaining %= d;

         while (count > 0L) {
            int stack = (int)Math.min(64L, count);
            class_1799 s = create(code, d, color);
            s.method_7939(stack);
            out.add(s);
            count -= stack;
         }
      }

      return out;
   }

   public static CashItem.CashData read(class_1799 s) {
      if (s != null && !s.method_7960() && s.method_7909() instanceof CashItem) {
         String[] p = s.method_7964().getString().split(" ");
         if (p.length >= 3 && p[0].equals("Cash")) {
            try {
               return new CashItem.CashData(p[1].toUpperCase(), Long.parseLong(p[2]));
            } catch (Exception var3) {
            }
         }

         return null;
      } else {
         return null;
      }
   }

   public record CashData(String code, long amount) {
   }
}
