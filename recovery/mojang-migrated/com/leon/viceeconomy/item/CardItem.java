package com.leon.viceeconomy.item;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class CardItem extends Item {
   public CardItem(Properties settings) {
      super(settings);
   }

   public static ItemStack create(String cardId, String account, String bank, String type, String color) {
      ItemStack s = new ItemStack(ModItems.cardForColor(color));
      s.set(DataComponents.CUSTOM_NAME, Component.literal(type.toUpperCase() + " Card " + cardId + " | " + bank));
      return s;
   }

   public static String cardId(ItemStack s) {
      if (s != null && !s.isEmpty() && s.getItem() instanceof CardItem) {
         String n = s.getHoverName().getString();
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
