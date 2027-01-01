package com.leon.vicemobile.item;

import com.leon.vicemobile.gui.MobileGui;
import net.minecraft.class_1268;
import net.minecraft.class_1269;
import net.minecraft.class_1657;
import net.minecraft.class_1792;
import net.minecraft.class_1937;
import net.minecraft.class_1792.class_1793;

public class MobilePhoneItem extends class_1792 {
   public MobilePhoneItem(class_1793 settings) {
      super(settings);
   }

   public class_1269 method_7836(class_1937 world, class_1657 user, class_1268 hand) {
      if (!world.method_8608()) {
         MobileGui.openPhone(user);
      }

      return class_1269.field_5812;
   }
}
