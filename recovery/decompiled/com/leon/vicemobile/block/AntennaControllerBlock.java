package com.leon.vicemobile.block;

import com.leon.vicemobile.data.MobileState;
import net.minecraft.class_1268;
import net.minecraft.class_1269;
import net.minecraft.class_1657;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1937;
import net.minecraft.class_2248;
import net.minecraft.class_2338;
import net.minecraft.class_2561;
import net.minecraft.class_2680;
import net.minecraft.class_3222;
import net.minecraft.class_3965;
import net.minecraft.class_4970.class_2251;

public class AntennaControllerBlock extends class_2248 {
   public AntennaControllerBlock(class_2251 settings) {
      super(settings);
   }

   protected class_1269 method_55766(class_2680 state, class_1937 world, class_2338 pos, class_1657 player, class_3965 hit) {
      if (world.method_8608()) {
         return class_1269.field_5812;
      }

      if (player instanceof class_3222 sp) {
         class_1799 stack = player.method_5998(class_1268.field_5808);
         MobileState st = MobileState.INSTANCE;
         MobileState.Antenna ant = st.antennaAt(world, pos);
         if (ant == null) {
            player.method_7353(
               class_2561.method_43470("§eUnbound antenna. Look at this controller and use §f/antenna bind <operator> <2G|3G|4G|5G>§e first."), false
            );
            return class_1269.field_5812;
         }

         class_1792 required = upgradeItem(ant.networkType());
         if (stack.method_31574(required)) {
            int add = player.method_5715() ? Math.min(stack.method_7947(), 64 - ant.diamonds()) : 1;
            if (add <= 0) {
               player.method_7353(class_2561.method_43470("§cThis " + ant.networkType() + " antenna is already fully upgraded (64/64)."), false);
               return class_1269.field_5812;
            }

            stack.method_7934(add);
            MobileState.Antenna updated = st.addAntennaUpgrades(world, pos, add);
            player.method_7353(
               class_2561.method_43470(
                  "§aAntenna upgraded: §f"
                     + st.displayName(updated.operator())
                     + " "
                     + updated.networkType()
                     + " §7"
                     + updated.diamonds()
                     + "/64 "
                     + st.upgradeItemNameForNetwork(updated.networkType())
                     + ", range="
                     + updated.range()
                     + "/"
                     + st.maxRangeForNetwork(updated.networkType())
                     + " blocks"
               ),
               false
            );
         } else {
            player.method_7353(
               class_2561.method_43470(
                  "§bAntenna: §f"
                     + st.displayName(ant.operator())
                     + " "
                     + ant.networkType()
                     + " §7"
                     + ant.diamonds()
                     + "/64 "
                     + st.upgradeItemNameForNetwork(ant.networkType())
                     + ", range="
                     + ant.range()
                     + "/"
                     + st.maxRangeForNetwork(ant.networkType())
                     + ". Right-click with "
                     + st.upgradeItemNameForNetwork(ant.networkType())
                     + " to upgrade."
               ),
               false
            );
         }

         return class_1269.field_5812;
      } else {
         return class_1269.field_5812;
      }
   }

   private static class_1792 upgradeItem(String network) {
      return switch (MobileState.normalizeNetwork(network)) {
         case "5G" -> class_1802.field_8603;
         case "4G" -> class_1802.field_8494;
         case "3G" -> class_1802.field_8773;
         case "2G" -> class_1802.field_27071;
         default -> class_1802.field_8773;
      };
   }
}
