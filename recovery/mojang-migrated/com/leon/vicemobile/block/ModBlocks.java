package com.leon.vicemobile.block;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;

public class ModBlocks {
   public static Block ANTENNA_CONTROLLER;
   public static Block OPERATOR_TERMINAL;

   static Identifier id(String path) {
      return Identifier.fromNamespaceAndPath("vice-mobile", path);
   }

   public static void register() {
      ANTENNA_CONTROLLER = regBlock(
         "antenna_controller",
         new AntennaControllerBlock(
            Properties.of().strength(3.0F).setId(ResourceKey.create(Registries.BLOCK, id("antenna_controller")))
         )
      );
      OPERATOR_TERMINAL = regBlock(
         "operator_terminal",
         new OperatorTerminalBlock(
            Properties.of().strength(3.0F).setId(ResourceKey.create(Registries.BLOCK, id("operator_terminal")))
         )
      );
   }

   static Block regBlock(String path, Block block) {
      Registry.register(BuiltInRegistries.BLOCK, id(path), block);
      Registry.register(
         BuiltInRegistries.ITEM, id(path), new BlockItem(block, new net.minecraft.world.item.Item.Properties().setId(ResourceKey.create(Registries.ITEM, id(path))))
      );
      return block;
   }
}
