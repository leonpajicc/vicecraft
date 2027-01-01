package com.leon.vicemobile.item;

import com.leon.vicemobile.data.MobileState;
import java.time.Instant;
import java.util.UUID;
import net.minecraft.class_1268;
import net.minecraft.class_1269;
import net.minecraft.class_1657;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_1937;
import net.minecraft.class_2487;
import net.minecraft.class_2561;
import net.minecraft.class_3222;
import net.minecraft.class_9279;
import net.minecraft.class_9334;
import net.minecraft.class_1792.class_1793;

public class SimCardItem extends class_1792 {
   public SimCardItem(class_1793 settings) {
      super(settings);
   }

   public static class_1799 create(String number, String operator, String plan) {
      return create(number, operator, plan, null, true, null);
   }

   public static class_1799 create(String number, String operator, String plan, UUID issuedTo, boolean active, String label) {
      class_1799 stack = new class_1799(ModItems.SIM_CARD);
      attachData(stack, number, operator, plan, issuedTo, active, label);
      return stack;
   }

   public static String numberFrom(class_1799 stack) {
      if (stack != null && !stack.method_7960() && stack.method_31574(ModItems.SIM_CARD)) {
         String structured = dataString(stack, "simNumber");
         if (structured != null && !structured.isBlank()) {
            return structured;
         }

         String name = stack.method_7964().getString();
         if (name.startsWith("SIM ")) {
            return name.substring(4).trim();
         }

         String digits = name.replaceAll("[^0-9]", "");
         return digits.isBlank() ? null : digits;
      } else {
         return null;
      }
   }

   public static void migrateLegacyNameData(class_1799 stack, MobileState.Sim sim) {
      if (stack != null && !stack.method_7960() && stack.method_31574(ModItems.SIM_CARD)) {
         if (dataString(stack, "simNumber") == null) {
            String number = numberFrom(stack);
            if (number != null && sim != null && number.equals(sim.number)) {
               attachData(stack, sim.number, sim.operator, sim.plan, sim.owner, sim.enabled, null);
            }
         }
      }
   }

   private static void attachData(class_1799 stack, String number, String operator, String plan, UUID issuedTo, boolean active, String label) {
      class_2487 nbt = new class_2487();
      nbt.method_10582("viceType", "sim_card");
      nbt.method_10582("simNumber", number == null ? "" : number);
      nbt.method_10582("operatorId", operator == null ? "" : operator);
      nbt.method_10582("planId", plan == null ? "" : plan);
      nbt.method_10582("issuedTo", issuedTo == null ? "" : "player:" + issuedTo);
      nbt.method_10582("issuedAt", Instant.now().toString());
      nbt.method_10556("active", active);
      if (label != null && !label.isBlank()) {
         nbt.method_10582("label", label);
      }

      stack.method_57379(class_9334.field_49628, class_9279.method_57456(nbt));
      stack.method_57379(class_9334.field_49631, class_2561.method_43470(label != null && !label.isBlank() ? label : "SIM " + number));
   }

   private static String dataString(class_1799 stack, String key) {
      try {
         class_9279 c = (class_9279)stack.method_58694(class_9334.field_49628);
         return c == null ? null : (String)c.method_57461().method_10558(key).orElse(null);
      } catch (Throwable ignored) {
         return null;
      }
   }

   public class_1269 method_7836(class_1937 world, class_1657 user, class_1268 hand) {
      if (!world.method_8608() && user instanceof class_3222 player) {
         class_1799 stack = user.method_5998(hand);
         String number = numberFrom(stack);
         if (number == null) {
            player.method_7353(class_2561.method_43470("§cThis SIM card has no number."), false);
            return class_1269.field_5814;
         } else if (MobileState.INSTANCE.insertSimFromHand(player, stack, number)) {
            player.method_7353(class_2561.method_43470("§aInserted SIM §f" + number + "§a. This is now your active number."), false);
            return class_1269.field_5812;
         } else {
            player.method_7353(class_2561.method_43470("§cCould not insert SIM. It must be issued to you."), false);
            return class_1269.field_5814;
         }
      } else {
         return class_1269.field_5812;
      }
   }
}
