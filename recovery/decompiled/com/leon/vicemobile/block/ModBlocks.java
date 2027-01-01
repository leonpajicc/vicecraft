package com.leon.vicemobile.block;

import net.minecraft.class_1747;
import net.minecraft.class_2248;
import net.minecraft.class_2378;
import net.minecraft.class_2960;
import net.minecraft.class_5321;
import net.minecraft.class_7923;
import net.minecraft.class_7924;
import net.minecraft.class_1792.class_1793;
import net.minecraft.class_4970.class_2251;

public class ModBlocks {
   public static class_2248 ANTENNA_CONTROLLER;
   public static class_2248 OPERATOR_TERMINAL;

   static class_2960 id(String path) {
      return class_2960.method_60655("vice-mobile", path);
   }

   public static void register() {
      ANTENNA_CONTROLLER = regBlock(
         "antenna_controller",
         new AntennaControllerBlock(
            class_2251.method_9637().method_9632(3.0F).method_63500(class_5321.method_29179(class_7924.field_41254, id("antenna_controller")))
         )
      );
      OPERATOR_TERMINAL = regBlock(
         "operator_terminal",
         new OperatorTerminalBlock(
            class_2251.method_9637().method_9632(3.0F).method_63500(class_5321.method_29179(class_7924.field_41254, id("operator_terminal")))
         )
      );
   }

   static class_2248 regBlock(String path, class_2248 block) {
      class_2378.method_10230(class_7923.field_41175, id(path), block);
      class_2378.method_10230(
         class_7923.field_41178, id(path), new class_1747(block, new class_1793().method_63686(class_5321.method_29179(class_7924.field_41197, id(path))))
      );
      return block;
   }
}
