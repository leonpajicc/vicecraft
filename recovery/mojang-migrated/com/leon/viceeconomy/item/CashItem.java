package com.leon.viceeconomy.item;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class CashItem extends Item {
   public CashItem(Properties settings) {
      super(settings);
   }

   public static ItemStack create(String code, long amount, String color) {
      ItemStack s = new ItemStack(ModItems.cashForDenomination(amount, color));
      s.set(DataComponents.CUSTOM_NAME, Component.literal("Cash " + code.toUpperCase() + " " + amount));
      return s;
   }

   public static List<ItemStack> createDenominated(String code, long amount, String color) {
      List<ItemStack> out = new ArrayList<>();
      long remaining = amount;
      long[] denoms = new long[]{100L, 50L, 20L, 10L, 5L, 1L};

      for (long d : denoms) {
         long count = remaining / d;
         remaining %= d;

         while (count > 0L) {
            int stack = (int)Math.min(64L, count);
            ItemStack s = create(code, d, color);
            s.setCount(stack);
            out.add(s);
            count -= stack;
         }
      }

      return out;
   }

   public static CashItem.CashData read(ItemStack s) {
      if (s != null && !s.isEmpty() && s.getItem() instanceof CashItem) {
         String[] p = s.getHoverName().getString().split(" ");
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
