package com.leon.viceeconomy.item;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.Properties;

public class ModItems {
   public static Item WALLET;
   public static Item CREDIT_CARD;
   public static final Map<String, Item> DEBIT_CARDS = new LinkedHashMap<>();
   public static final Map<String, Item> CASH = new LinkedHashMap<>();
   public static final Map<Long, Item> CASH_DENOMS = new LinkedHashMap<>();
   public static final Map<String, Map<Long, Item>> COLORED_CASH_DENOMS = new LinkedHashMap<>();

   static Identifier id(String path) {
      return Identifier.fromNamespaceAndPath("vice-economy", path);
   }

   public static void register() {
      WALLET = reg("wallet", new WalletItem(new Properties().stacksTo(1).setId(ResourceKey.create(Registries.ITEM, id("wallet")))));
      CREDIT_CARD = reg(
         "credit_card", new CardItem(new Properties().stacksTo(1).setId(ResourceKey.create(Registries.ITEM, id("credit_card"))))
      );

      for (String c : List.of("blue", "cyan", "green", "gold", "red", "purple", "pink", "black")) {
         DEBIT_CARDS.put(
            c,
            reg(
               "debit_card_" + c,
               new CardItem(new Properties().stacksTo(1).setId(ResourceKey.create(Registries.ITEM, id("debit_card_" + c))))
            )
         );
         CASH.put(c, reg("cash_" + c, new CashItem(new Properties().setId(ResourceKey.create(Registries.ITEM, id("cash_" + c))))));
      }

      for (long v : List.of(1L, 5L, 10L, 20L, 50L, 100L)) {
         String name = v <= 10L ? "coin_" + v : "note_" + v;
         CASH_DENOMS.put(v, reg(name, new CashItem(new Properties().setId(ResourceKey.create(Registries.ITEM, id(name))))));
      }

      for (String c : List.of("blue", "cyan", "green", "gold", "red", "purple", "pink", "black")) {
         Map<Long, Item> byDenom = new LinkedHashMap<>();

         for (long v : List.of(1L, 5L, 10L, 20L, 50L, 100L)) {
            String base = v <= 10L ? "coin_" + v : "note_" + v;
            String name = base + "_" + c;
            byDenom.put(v, reg(name, new CashItem(new Properties().setId(ResourceKey.create(Registries.ITEM, id(name))))));
         }

         COLORED_CASH_DENOMS.put(c, byDenom);
      }
   }

   public static Item cardForColor(String color) {
      return DEBIT_CARDS.getOrDefault(color.toLowerCase(Locale.ROOT), DEBIT_CARDS.get("blue"));
   }

   public static Item cashForColor(String color) {
      return CASH.getOrDefault(color.toLowerCase(Locale.ROOT), CASH.get("green"));
   }

   public static Item cashForDenomination(long denomination) {
      return CASH_DENOMS.getOrDefault(denomination, cashForColor("green"));
   }

   public static Item cashForDenomination(long denomination, String color) {
      String c = color == null ? "green" : color.toLowerCase(Locale.ROOT);
      Map<Long, Item> byDenom = COLORED_CASH_DENOMS.get(c);
      return byDenom != null && byDenom.containsKey(denomination) ? byDenom.get(denomination) : cashForDenomination(denomination);
   }

   static Item reg(String path, Item item) {
      return (Item)Registry.register(BuiltInRegistries.ITEM, id(path), item);
   }
}
