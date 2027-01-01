package com.leon.vicemobile.item;

import net.minecraft.class_1792;
import net.minecraft.class_2378;
import net.minecraft.class_2960;
import net.minecraft.class_5321;
import net.minecraft.class_7923;
import net.minecraft.class_7924;
import net.minecraft.class_1792.class_1793;

public class ModItems {
   public static class_1792 SIM_CARD;
   public static class_1792 MOBILE_PHONE;

   static class_2960 id(String path) {
      return class_2960.method_60655("vice-mobile", path);
   }

   public static void register() {
      SIM_CARD = register(
         "sim_card", new SimCardItem(new class_1793().method_7889(1).method_63686(class_5321.method_29179(class_7924.field_41197, id("sim_card"))))
      );
      MOBILE_PHONE = register(
         "mobile_phone", new MobilePhoneItem(new class_1793().method_7889(1).method_63686(class_5321.method_29179(class_7924.field_41197, id("mobile_phone"))))
      );
   }

   static class_1792 register(String path, class_1792 item) {
      return (class_1792)class_2378.method_10230(class_7923.field_41178, id(path), item);
   }
}
