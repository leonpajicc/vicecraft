package com.leon.viceeconomy.block;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;

public class ModBlocks {
   public static Block ATM;
   public static Block POS_TERMINAL;
   public static Block EXCHANGE_TERMINAL;
   public static Block CENTRAL_BANK_TERMINAL;

   static Identifier id(String path) {
      return Identifier.fromNamespaceAndPath("vice-economy", path);
   }

   public static void register() {
      ATM = regBlock("atm", new AtmBlock(Properties.of().strength(3.0F).setId(ResourceKey.create(Registries.BLOCK, id("atm")))));
      POS_TERMINAL = regBlock(
         "pos_terminal",
         new PosTerminalBlock(Properties.of().strength(2.0F).setId(ResourceKey.create(Registries.BLOCK, id("pos_terminal"))))
      );
      EXCHANGE_TERMINAL = regBlock(
         "exchange_terminal",
         new InfoBlock(
            Properties.of().strength(3.0F).setId(ResourceKey.create(Registries.BLOCK, id("exchange_terminal"))),
            "Exchange terminal: use /exchange."
         )
      );
      CENTRAL_BANK_TERMINAL = regBlock(
         "central_bank_terminal",
         new InfoBlock(
            Properties.of().strength(4.0F).setId(ResourceKey.create(Registries.BLOCK, id("central_bank_terminal"))),
            "Central bank terminal: currencies are managed with /currency."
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
