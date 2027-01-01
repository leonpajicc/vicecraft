package com.leon.vicemobile.item;

import com.leon.vicemobile.data.MobileState;
import java.time.Instant;
import java.util.UUID;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

public class SimCardItem extends Item {
   public SimCardItem(Properties settings) {
      super(settings);
   }

   public static ItemStack create(String number, String operator, String plan) {
      return create(number, operator, plan, null, true, null);
   }

   public static ItemStack create(String number, String operator, String plan, UUID issuedTo, boolean active, String label) {
      ItemStack stack = new ItemStack(ModItems.SIM_CARD);
      attachData(stack, number, operator, plan, issuedTo, active, label);
      return stack;
   }

   public static String numberFrom(ItemStack stack) {
      if (stack != null && !stack.isEmpty() && stack.is(ModItems.SIM_CARD)) {
         String structured = dataString(stack, "simNumber");
         if (structured != null && !structured.isBlank()) {
            return structured;
         }

         String name = stack.getHoverName().getString();
         if (name.startsWith("SIM ")) {
            return name.substring(4).trim();
         }

         String digits = name.replaceAll("[^0-9]", "");
         return digits.isBlank() ? null : digits;
      } else {
         return null;
      }
   }

   public static void migrateLegacyNameData(ItemStack stack, MobileState.Sim sim) {
      if (stack != null && !stack.isEmpty() && stack.is(ModItems.SIM_CARD)) {
         if (dataString(stack, "simNumber") == null) {
            String number = numberFrom(stack);
            if (number != null && sim != null && number.equals(sim.number)) {
               attachData(stack, sim.number, sim.operator, sim.plan, sim.owner, sim.enabled, null);
            }
         }
      }
   }

   private static void attachData(ItemStack stack, String number, String operator, String plan, UUID issuedTo, boolean active, String label) {
      CompoundTag nbt = new CompoundTag();
      nbt.putString("viceType", "sim_card");
      nbt.putString("simNumber", number == null ? "" : number);
      nbt.putString("operatorId", operator == null ? "" : operator);
      nbt.putString("planId", plan == null ? "" : plan);
      nbt.putString("issuedTo", issuedTo == null ? "" : "player:" + issuedTo);
      nbt.putString("issuedAt", Instant.now().toString());
      nbt.putBoolean("active", active);
      if (label != null && !label.isBlank()) {
         nbt.putString("label", label);
      }

      stack.set(DataComponents.CUSTOM_DATA, CustomData.of(nbt));
      stack.set(DataComponents.CUSTOM_NAME, Component.literal(label != null && !label.isBlank() ? label : "SIM " + number));
   }

   private static String dataString(ItemStack stack, String key) {
      try {
         CustomData c = (CustomData)stack.get(DataComponents.CUSTOM_DATA);
         return c == null ? null : (String)c.copyTag().getString(key).orElse(null);
      } catch (Throwable ignored) {
         return null;
      }
   }

   public InteractionResult use(Level world, Player user, InteractionHand hand) {
      if (!world.isClientSide() && user instanceof ServerPlayer player) {
         ItemStack stack = user.getItemInHand(hand);
         String number = numberFrom(stack);
         if (number == null) {
            player.displayClientMessage(Component.literal("§cThis SIM card has no number."), false);
            return InteractionResult.FAIL;
         } else if (MobileState.INSTANCE.insertSimFromHand(player, stack, number)) {
            player.displayClientMessage(Component.literal("§aInserted SIM §f" + number + "§a. This is now your active number."), false);
            return InteractionResult.SUCCESS;
         } else {
            player.displayClientMessage(Component.literal("§cCould not insert SIM. It must be issued to you."), false);
            return InteractionResult.FAIL;
         }
      } else {
         return InteractionResult.SUCCESS;
      }
   }
}
