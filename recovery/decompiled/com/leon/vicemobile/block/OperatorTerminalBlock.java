package com.leon.vicemobile.block;

import com.leon.vicemobile.gui.MobileGui;
import net.minecraft.class_1269;
import net.minecraft.class_1657;
import net.minecraft.class_1937;
import net.minecraft.class_2248;
import net.minecraft.class_2338;
import net.minecraft.class_2680;
import net.minecraft.class_3965;
import net.minecraft.class_4970.class_2251;

public class OperatorTerminalBlock extends class_2248 {
   public OperatorTerminalBlock(class_2251 settings) {
      super(settings);
   }

   protected class_1269 method_55766(class_2680 state, class_1937 world, class_2338 pos, class_1657 player, class_3965 hit) {
      if (!world.method_8608()) {
         MobileGui.openOperator(player);
      }

      return class_1269.field_5812;
   }
}
