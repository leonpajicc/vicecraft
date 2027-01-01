package com.leon.vicemobile.gui;

import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class MobileGui {
   public static void openPhone(Player player) {
      SimpleContainer inv = new SimpleContainer(27);
      inv.setItem(0, new ItemStack(Items.PAPER));
      inv.setItem(4, new ItemStack(Items.LIME_STAINED_GLASS_PANE));
      inv.setItem(8, new ItemStack(Items.WRITABLE_BOOK));
      player.openMenu(
         new SimpleMenuProvider(
            (syncId, playerInventory, p) -> ChestMenu.threeRows(syncId, playerInventory, inv), Component.literal("Mobile Phone - SIM / Contacts")
         )
      );
   }

   public static void openOperator(Player player) {
      SimpleContainer inv = new SimpleContainer(27);
      inv.setItem(0, new ItemStack(Items.EMERALD));
      inv.setItem(4, new ItemStack(Items.MAP));
      inv.setItem(8, new ItemStack(Items.NAME_TAG));
      player.openMenu(
         new SimpleMenuProvider((syncId, playerInventory, p) -> ChestMenu.threeRows(syncId, playerInventory, inv), Component.literal("Operator Management"))
      );
   }

   public static void openAntenna(Player player) {
      SimpleContainer inv = new SimpleContainer(27);
      inv.setItem(13, new ItemStack(Items.DIAMOND));
      player.openMenu(
         new SimpleMenuProvider((syncId, playerInventory, p) -> ChestMenu.threeRows(syncId, playerInventory, inv), Component.literal("Antenna Controller"))
      );
   }
}
