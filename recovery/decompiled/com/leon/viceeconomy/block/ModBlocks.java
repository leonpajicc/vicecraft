package com.leon.viceeconomy.block;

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
   public static class_2248 ATM;
   public static class_2248 POS_TERMINAL;
   public static class_2248 EXCHANGE_TERMINAL;
   public static class_2248 CENTRAL_BANK_TERMINAL;

   static class_2960 id(String path) {
      return class_2960.method_60655("vice-economy", path);
   }

   public static void register() {
      ATM = regBlock("atm", new AtmBlock(class_2251.method_9637().method_9632(3.0F).method_63500(class_5321.method_29179(class_7924.field_41254, id("atm")))));
      POS_TERMINAL = regBlock(
         "pos_terminal",
         new PosTerminalBlock(class_2251.method_9637().method_9632(2.0F).method_63500(class_5321.method_29179(class_7924.field_41254, id("pos_terminal"))))
      );
      EXCHANGE_TERMINAL = regBlock(
         "exchange_terminal",
         new InfoBlock(
            class_2251.method_9637().method_9632(3.0F).method_63500(class_5321.method_29179(class_7924.field_41254, id("exchange_terminal"))),
            "Exchange terminal: use /exchange."
         )
      );
      CENTRAL_BANK_TERMINAL = regBlock(
         "central_bank_terminal",
         new InfoBlock(
            class_2251.method_9637().method_9632(4.0F).method_63500(class_5321.method_29179(class_7924.field_41254, id("central_bank_terminal"))),
            "Central bank terminal: currencies are managed with /currency."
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
