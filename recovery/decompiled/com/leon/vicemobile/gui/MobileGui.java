package com.leon.vicemobile.gui;

import net.minecraft.class_1277;
import net.minecraft.class_1657;
import net.minecraft.class_1707;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_2561;
import net.minecraft.class_747;

public class MobileGui {
   public static void openPhone(class_1657 player) {
      class_1277 inv = new class_1277(27);
      inv.method_5447(0, new class_1799(class_1802.field_8407));
      inv.method_5447(4, new class_1799(class_1802.field_8581));
      inv.method_5447(8, new class_1799(class_1802.field_8674));
      player.method_17355(
         new class_747(
            (syncId, playerInventory, p) -> class_1707.method_19245(syncId, playerInventory, inv), class_2561.method_43470("Mobile Phone - SIM / Contacts")
         )
      );
   }

   public static void openOperator(class_1657 player) {
      class_1277 inv = new class_1277(27);
      inv.method_5447(0, new class_1799(class_1802.field_8687));
      inv.method_5447(4, new class_1799(class_1802.field_8895));
      inv.method_5447(8, new class_1799(class_1802.field_8448));
      player.method_17355(
         new class_747((syncId, playerInventory, p) -> class_1707.method_19245(syncId, playerInventory, inv), class_2561.method_43470("Operator Management"))
      );
   }

   public static void openAntenna(class_1657 player) {
      class_1277 inv = new class_1277(27);
      inv.method_5447(13, new class_1799(class_1802.field_8477));
      player.method_17355(
         new class_747((syncId, playerInventory, p) -> class_1707.method_19245(syncId, playerInventory, inv), class_2561.method_43470("Antenna Controller"))
      );
   }
}
