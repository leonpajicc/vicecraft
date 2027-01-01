package com.leon.vicemobile.item;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.Properties;

public class ModItems {
   public static Item SIM_CARD;
   public static Item MOBILE_PHONE;

   static Identifier id(String path) {
      return Identifier.fromNamespaceAndPath("vice-mobile", path);
   }

   public static void register() {
      SIM_CARD = register(
         "sim_card", new SimCardItem(new Properties().stacksTo(1).setId(ResourceKey.create(Registries.ITEM, id("sim_card"))))
      );
      MOBILE_PHONE = register(
         "mobile_phone", new MobilePhoneItem(new Properties().stacksTo(1).setId(ResourceKey.create(Registries.ITEM, id("mobile_phone"))))
      );
   }

   static Item register(String path, Item item) {
      return (Item)Registry.register(BuiltInRegistries.ITEM, id(path), item);
   }
}
