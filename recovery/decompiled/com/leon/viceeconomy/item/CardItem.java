package com.leon.viceeconomy.item;

import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_2561;
import net.minecraft.class_9334;
import net.minecraft.class_1792.class_1793;

public class CardItem extends class_1792 {
   public CardItem(class_1793 settings) {
      super(settings);
   }

   public static class_1799 create(String cardId, String account, String bank, String type, String color) {
      class_1799 s = new class_1799(ModItems.cardForColor(color));
      s.method_57379(class_9334.field_49631, class_2561.method_43470(type.toUpperCase() + " Card " + cardId + " | " + bank));
      return s;
   }

   public static String cardId(class_1799 s) {
      if (s != null && !s.method_7960() && s.method_7909() instanceof CardItem) {
         String n = s.method_7964().getString();
         int idx = n.indexOf("Card ");
         if (idx < 0) {
            return null;
         }

         int start = idx + 5;
         int bar = n.indexOf("|");
         return (bar > start ? n.substring(start, bar) : n.substring(start)).trim();
      } else {
         return null;
      }
   }
}
