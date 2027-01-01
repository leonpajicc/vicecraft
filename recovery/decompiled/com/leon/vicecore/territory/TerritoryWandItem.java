package com.leon.vicecore.territory;

import net.minecraft.class_1269;
import net.minecraft.class_1792;
import net.minecraft.class_1838;
import net.minecraft.class_3222;
import net.minecraft.class_1792.class_1793;

public class TerritoryWandItem extends class_1792 {
   public TerritoryWandItem(class_1793 settings) {
      super(settings);
   }

   public class_1269 method_7884(class_1838 context) {
      if (!context.method_8045().method_8608() && context.method_8036() instanceof class_3222 player) {
         return (class_1269)(ViceTerritoryService.addWandPoint(player, context.method_8037()) ? class_1269.field_5812 : class_1269.field_5814);
      } else {
         return class_1269.field_5812;
      }
   }
}
