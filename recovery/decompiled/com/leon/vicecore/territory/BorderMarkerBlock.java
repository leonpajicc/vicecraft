package com.leon.vicecore.territory;

import net.minecraft.class_1309;
import net.minecraft.class_1657;
import net.minecraft.class_1799;
import net.minecraft.class_1937;
import net.minecraft.class_2248;
import net.minecraft.class_2338;
import net.minecraft.class_2680;
import net.minecraft.class_4970.class_2251;

public class BorderMarkerBlock extends class_2248 {
   public BorderMarkerBlock(class_2251 settings) {
      super(settings);
   }

   public class_2680 method_9576(class_1937 world, class_2338 pos, class_2680 state, class_1657 player) {
      ViceTerritoryService.markerBroken(world, pos, player);
      return super.method_9576(world, pos, state, player);
   }

   public void method_9567(class_1937 world, class_2338 pos, class_2680 state, class_1309 placer, class_1799 itemStack) {
      super.method_9567(world, pos, state, placer, itemStack);
      ViceTerritoryService.markerPlaced(world, pos, placer);
   }
}
