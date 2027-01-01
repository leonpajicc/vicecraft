package com.leon.vicecore.beta;

import com.leon.vicecore.api.ViceActionContext;
import com.leon.vicecore.api.VicePermissionService;
import com.leon.vicecore.api.VicePersonDirectory;
import com.leon.vicecore.api.ViceSuggestionApi;
import com.leon.vicecore.territory.ViceTerritoryService;
import com.leon.viceeconomy.data.MoneyState;
import com.leon.vicetax.TaxAuthorityAddon;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import java.util.Map.Entry;

public final class ViceResourceCommands {
   private static final double STATE_RESOURCE_MARKUP = 1.15;

   private ViceResourceCommands() {
   }

   public static void register(CommandDispatcher<CommandSourceStack> d) {
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("resource")
                  .then(
                     ((LiteralArgumentBuilder)Commands.literal("buy")
                           .then(
                              Commands.literal("item")
                                 .then(
                                    Commands.argument("jurisdiction", StringArgumentType.word())
                                       .suggests(ViceSuggestionApi::jurisdictions)
                                       .then(
                                          Commands.argument("account", StringArgumentType.word())
                                             .suggests(ViceSuggestionApi::accounts)
                                             .then(
                                                Commands.argument("item", StringArgumentType.word())
                                                   .suggests(ViceSuggestionApi::itemIds)
                                                   .then(
                                                      ((RequiredArgumentBuilder)Commands.argument("quantity", IntegerArgumentType.integer(1))
                                                            .executes(c -> buyItem(c, true)))
                                                         .then(
                                                            Commands.argument("includeVat", BoolArgumentType.bool())
                                                               .executes(c -> buyItem(c, BoolArgumentType.getBool(c, "includeVat")))
                                                         )
                                                   )
                                             )
                                       )
                                 )
                           ))
                        .then(
                           Commands.literal("list")
                              .then(
                                 Commands.argument("jurisdiction", StringArgumentType.word())
                                    .suggests(ViceSuggestionApi::jurisdictions)
                                    .then(
                                       Commands.argument("account", StringArgumentType.word())
                                          .suggests(ViceSuggestionApi::accounts)
                                          .then(Commands.argument("items", StringArgumentType.greedyString()).executes(c -> buyList(c, true)))
                                    )
                              )
                        )
                  ))
               .then(
                  Commands.literal("value")
                     .then(
                        Commands.argument("jurisdiction", StringArgumentType.word())
                           .suggests(ViceSuggestionApi::jurisdictions)
                           .then(
                              Commands.argument("item", StringArgumentType.word())
                                 .suggests(ViceSuggestionApi::itemIds)
                                 .then(Commands.argument("quantity", IntegerArgumentType.integer(1)).executes(ViceResourceCommands::valueItem))
                           )
                     )
               ))
            .then(
               ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("build")
                           .then(Commands.literal("pos1").executes(c -> {
                              ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                              return ViceTerritoryService.setBuildValuationCorner(p, 1, p.blockPosition()) ? 1 : 0;
                           })))
                        .then(Commands.literal("pos2").executes(c -> {
                           ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                           return ViceTerritoryService.setBuildValuationCorner(p, 2, p.blockPosition()) ? 1 : 0;
                        })))
                     .then(
                        ((LiteralArgumentBuilder)Commands.literal("assess").requires(ViceResourceCommands::admin))
                           .then(
                              ((RequiredArgumentBuilder)Commands.argument("jurisdiction", StringArgumentType.word())
                                    .suggests(ViceSuggestionApi::jurisdictions)
                                    .executes(c -> assessBuild(c, "")))
                                 .then(
                                    Commands.argument("exclude", StringArgumentType.greedyString())
                                       .executes(c -> assessBuild(c, StringArgumentType.getString(c, "exclude")))
                                 )
                           )
                     ))
                  .then(
                     ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("bill").requires(ViceResourceCommands::admin))
                           .then(
                              Commands.literal("player")
                                 .then(
                                    Commands.argument("player", StringArgumentType.word())
                                       .suggests(ViceSuggestionApi::persons)
                                       .then(
                                          Commands.argument("jurisdiction", StringArgumentType.word())
                                             .suggests(ViceSuggestionApi::jurisdictions)
                                             .then(
                                                Commands.argument("account", StringArgumentType.word())
                                                   .suggests(ViceSuggestionApi::accounts)
                                                   .then(
                                                      ((RequiredArgumentBuilder)Commands.argument("includeVat", BoolArgumentType.bool())
                                                            .executes(c -> billBuild(c, "player", StringArgumentType.getString(c, "player"), "")))
                                                         .then(
                                                            Commands.argument("exclude", StringArgumentType.greedyString())
                                                               .executes(
                                                                  c -> billBuild(
                                                                     c,
                                                                     "player",
                                                                     StringArgumentType.getString(c, "player"),
                                                                     StringArgumentType.getString(c, "exclude")
                                                                  )
                                                               )
                                                         )
                                                   )
                                             )
                                       )
                                 )
                           ))
                        .then(
                           Commands.literal("company")
                              .then(
                                 Commands.argument("company", StringArgumentType.word())
                                    .suggests(ViceSuggestionApi::companies)
                                    .then(
                                       Commands.argument("jurisdiction", StringArgumentType.word())
                                          .suggests(ViceSuggestionApi::jurisdictions)
                                          .then(
                                             Commands.argument("account", StringArgumentType.word())
                                                .suggests(ViceSuggestionApi::accounts)
                                                .then(
                                                   ((RequiredArgumentBuilder)Commands.argument("includeVat", BoolArgumentType.bool())
                                                         .executes(c -> billBuild(c, "company", StringArgumentType.getString(c, "company"), "")))
                                                      .then(
                                                         Commands.argument("exclude", StringArgumentType.greedyString())
                                                            .executes(
                                                               c -> billBuild(
                                                                  c,
                                                                  "company",
                                                                  StringArgumentType.getString(c, "company"),
                                                                  StringArgumentType.getString(c, "exclude")
                                                               )
                                                            )
                                                      )
                                                )
                                          )
                                    )
                              )
                        )
                  )
            )
      );
   }

   private static boolean admin(CommandSourceStack s) {
      return Commands.hasPermission(Commands.LEVEL_GAMEMASTERS).test(s);
   }

   private static int valueItem(CommandContext<CommandSourceStack> c) {
      String jurisdiction = StringArgumentType.getString(c, "jurisdiction");
      String item = normalizeItem(StringArgumentType.getString(c, "item"));
      int qty = IntegerArgumentType.getInteger(c, "quantity");
      if (!validItem(item)) {
         return fail((CommandSourceStack)c.getSource(), "Unknown item/block id: §f" + item + "§c. Use Minecraft ids like §fminecraft:stone§c.");
      }

      ViceResourceCommands.LineValue lv = lineValue((CommandSourceStack)c.getSource(), jurisdiction, item, qty);
      msg(
         (CommandSourceStack)c.getSource(),
         "§bResource value\n§7Item: §f"
            + item
            + "\n§7Quantity: §f"
            + qty
            + "\n§7Market unit: §f"
            + MoneyState.formatAmount(lv.marketUnitMinor, lv.currency)
            + " §8("
            + lv.source
            + ")\n§7State unit price (+15%): §f"
            + MoneyState.formatAmount(lv.stateUnitMinor, lv.currency)
            + "\n§7Total: §f"
            + MoneyState.formatAmount(lv.totalMinor, lv.currency)
      );
      return 1;
   }

   private static int buyItem(CommandContext<CommandSourceStack> c, boolean includeVat) throws CommandSyntaxException {
      String item = normalizeItem(StringArgumentType.getString(c, "item"));
      int qty = IntegerArgumentType.getInteger(c, "quantity");
      return buyLines(
         (CommandSourceStack)c.getSource(),
         StringArgumentType.getString(c, "jurisdiction"),
         StringArgumentType.getString(c, "account"),
         Map.of(item, qty),
         includeVat,
         true,
         "State resource purchase"
      );
   }

   private static int buyList(CommandContext<CommandSourceStack> c, boolean includeVat) throws CommandSyntaxException {
      Map<String, Integer> items = parseItemList(StringArgumentType.getString(c, "items"));
      return items.isEmpty()
         ? fail((CommandSourceStack)c.getSource(), "No resources parsed. Use §f/resource buy list <jurisdiction> <account> minecraft:stone=640,minecraft:glass=128§c.")
         : buyLines(
            (CommandSourceStack)c.getSource(),
            StringArgumentType.getString(c, "jurisdiction"),
            StringArgumentType.getString(c, "account"),
            items,
            includeVat,
            true,
            "State bulk resource purchase"
         );
   }

   private static int buyLines(
      CommandSourceStack s, String jurisdiction, String buyerAccount, Map<String, Integer> items, boolean includeVat, boolean giveItems, String reason
   ) throws CommandSyntaxException {
      ServerPlayer player = s.getPlayerOrException();
      MoneyState.Account buyer = MoneyState.INSTANCE.accounts.get(buyerAccount);
      if (buyer == null) {
         return fail(s, "Buyer account does not exist: §f" + buyerAccount + "§c.");
      }

      if (buyer.frozen) {
         return fail(s, "Buyer account §f" + buyerAccount + " §cis frozen.");
      }

      if (!canUseAccount(s, player, buyer)) {
         return fail(
            s, "You cannot spend from account §f" + buyerAccount + "§c. It belongs to §f" + MoneyState.INSTANCE.ownerDisplayForRef(buyer.owner) + "§c."
         );
      }

      String treasury = TaxAuthorityAddon.publicTreasuryFor(jurisdiction);
      MoneyState.Account stateAccount = MoneyState.INSTANCE.accounts.get(treasury);
      if (stateAccount == null) {
         return fail(s, "Jurisdiction treasury account is missing for §f" + jurisdiction + "§c. Configure the state treasury before selling state resources.");
      }

      ViceResourceCommands.BuildValue value = valueItems(s, jurisdiction, items, Collections.emptySet());
      if (value.totalMinor <= 0L) {
         return fail(s, "Calculated resource value is zero. Check item ids and market values.");
      }

      if (!Objects.equals(buyer.currency, stateAccount.currency)) {
         return fail(s, "Currency mismatch: buyer account uses §f" + buyer.currency + "§c but state treasury uses §f" + stateAccount.currency + "§c.");
      }

      if (buyer.balance < value.totalMinor) {
         return fail(
            s,
            "Insufficient funds in §f"
               + buyerAccount
               + "§c. Need §f"
               + MoneyState.formatAmount(value.totalMinor, buyer.currency)
               + "§c, available §f"
               + MoneyState.formatAmount(buyer.balance, buyer.currency)
               + "§c."
         );
      }

      boolean ok = MoneyState.INSTANCE
         .transferSystem(buyerAccount, stateAccount.id, value.totalMinor, reason, "RESOURCE", "STATE_RESOURCE_SALE", "OPERATING_REVENUE");
      if (!ok) {
         return fail(s, "Economy transfer failed. Check both accounts, balances, and currency.");
      }

      String receipt = createReceipt(player.getUUID().toString(), stateAccount.id, value, includeVat, reason);
      if (giveItems) {
         deliver(player, items);
      }

      msg(
         s,
         "§aResources purchased from state.\n§7Jurisdiction: §f"
            + jurisdiction
            + "\n§7Total: §f"
            + MoneyState.formatAmount(value.totalMinor, value.currency)
            + "\n§7Receipt: §f"
            + receipt
            + "\n§7Pricing: §fmarket value + 15% state markup §8(free market should usually be cheaper when available)"
      );
      return 1;
   }

   private static int assessBuild(CommandContext<CommandSourceStack> c, String exclude) throws CommandSyntaxException {
      ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
      String jurisdiction = StringArgumentType.getString(c, "jurisdiction");
      ViceResourceCommands.BuildValue value = valueSelection((CommandSourceStack)c.getSource(), p, jurisdiction, parseExclude(exclude));
      if (value == null) {
         return 0;
      }

      msg((CommandSourceStack)c.getSource(), buildReport("§bBuild material assessment", jurisdiction, value, null, false));
      return 1;
   }

   private static int billBuild(CommandContext<CommandSourceStack> c, String targetType, String target, String exclude) throws CommandSyntaxException {
      ServerPlayer admin = ((CommandSourceStack)c.getSource()).getPlayerOrException();
      String jurisdiction = StringArgumentType.getString(c, "jurisdiction");
      String account = StringArgumentType.getString(c, "account");
      boolean includeVat = BoolArgumentType.getBool(c, "includeVat");
      MoneyState.Account payer = MoneyState.INSTANCE.accounts.get(account);
      if (payer == null) {
         return fail((CommandSourceStack)c.getSource(), "Builder account does not exist: §f" + account + "§c.");
      }

      String expectedOwner;
      if ("company".equals(targetType)) {
         String key = MoneyState.INSTANCE.canonicalCompanyKey(target);
         if (key == null) {
            return fail((CommandSourceStack)c.getSource(), "Unknown company: §f" + target + "§c. Use /vice registry companies.");
         }

         expectedOwner = "COMPANY:" + key;
      } else {
         UUID uuid = VicePersonDirectory.INSTANCE.resolveUuid(target, ((CommandSourceStack)c.getSource()).getServer());
         if (uuid == null) {
            return fail((CommandSourceStack)c.getSource(), "Unknown person/sim player: §f" + target + "§c. Use /vice registry persons.");
         }

         expectedOwner = uuid.toString();
      }

      if (!ownerMatches(payer.owner, expectedOwner)) {
         return fail(
            (CommandSourceStack)c.getSource(),
            "Account §f"
               + account
               + " §cdoes not belong to billed "
               + targetType
               + " §f"
               + target
               + "§c. Account owner is §f"
               + MoneyState.INSTANCE.ownerDisplayForRef(payer.owner)
               + "§c."
         );
      }

      String treasury = TaxAuthorityAddon.publicTreasuryFor(jurisdiction);
      MoneyState.Account stateAccount = MoneyState.INSTANCE.accounts.get(treasury);
      if (stateAccount == null) {
         return fail((CommandSourceStack)c.getSource(), "Jurisdiction treasury account is missing for §f" + jurisdiction + "§c.");
      }

      ViceResourceCommands.BuildValue value = valueSelection((CommandSourceStack)c.getSource(), admin, jurisdiction, parseExclude(exclude));
      if (value == null) {
         return 0;
      }

      if (!Objects.equals(payer.currency, stateAccount.currency)) {
         return fail(
            (CommandSourceStack)c.getSource(),
            "Currency mismatch: builder account uses §f" + payer.currency + "§c but state treasury uses §f" + stateAccount.currency + "§c."
         );
      }

      String receipt = createReceipt(expectedOwner, stateAccount.id, value, includeVat, "Admin build material valuation charge");
      if (payer.balance < value.totalMinor) {
         String creditorRef = "jurisdiction:" + jurisdiction;
         Map<String, String> meta = new LinkedHashMap<>();
         meta.put("jurisdiction", jurisdiction);
         meta.put("targetType", targetType);
         meta.put("target", target);
         meta.put("receiptId", receipt);
         meta.put("vatIncluded", Boolean.toString(includeVat));
         if (value.selection != null) {
            meta.put("selection", value.selection);
         }

         ViceDebtState.DebtRecord debt = ViceDebtState.INSTANCE
            .issue(
               expectedOwner,
               creditorRef,
               payer.id,
               stateAccount.id,
               value.totalMinor,
               value.currency,
               "resource_build_bill",
               receipt,
               receipt,
               "Build material valuation charge",
               meta
            );
         msg(
            (CommandSourceStack)c.getSource(),
            buildReport("§eBuild material bill issued as state debt", jurisdiction, value, receipt, includeVat)
               + "\n§eBuilder account had insufficient funds. No charge was silently cancelled. Debt: §f"
               + (debt == null ? "not-created" : debt.id)
               + "\n§7Available balance: §f"
               + MoneyState.formatAmount(payer.balance, payer.currency)
               + " §7Outstanding bill: §f"
               + MoneyState.formatAmount(value.totalMinor, value.currency)
               + "\n§7The debtor will receive reminders. Overdue debt is marked for future Justice/bankruptcy handling."
         );
         return 1;
      } else {
         boolean ok = MoneyState.INSTANCE
            .transferSystem(
               payer.id,
               stateAccount.id,
               value.totalMinor,
               "Build material valuation charge",
               "BUILDVAL",
               includeVat ? "BUILD_MATERIAL_CHARGE" : "BUILD_MATERIAL_CHARGE_NO_VAT",
               "ASSET_SALE"
            );
         if (!ok) {
            String creditorRef = "jurisdiction:" + jurisdiction;
            Map<String, String> meta = new LinkedHashMap<>();
            meta.put("jurisdiction", jurisdiction);
            meta.put("targetType", targetType);
            meta.put("target", target);
            meta.put("receiptId", receipt);
            meta.put("transferFailed", "true");
            ViceDebtState.DebtRecord debt = ViceDebtState.INSTANCE
               .issue(
                  expectedOwner,
                  creditorRef,
                  payer.id,
                  stateAccount.id,
                  value.totalMinor,
                  value.currency,
                  "resource_build_bill",
                  receipt,
                  receipt,
                  "Build material valuation charge - transfer failed",
                  meta
               );
            msg(
               (CommandSourceStack)c.getSource(),
               buildReport("§eBuild material bill issued as state debt", jurisdiction, value, receipt, includeVat)
                  + "\n§eEconomy transfer failed, so the bill was preserved as debt: §f"
                  + (debt == null ? "not-created" : debt.id)
            );
            return 1;
         } else {
            msg((CommandSourceStack)c.getSource(), buildReport("§aBuild material bill charged", jurisdiction, value, receipt, includeVat));
            return 1;
         }
      }
   }

   private static ViceResourceCommands.BuildValue valueSelection(CommandSourceStack s, ServerPlayer p, String jurisdiction, Set<String> exclude) {
      BlockPos[] box = ViceTerritoryService.getBuildValuationSelection(p);
      if (box == null) {
         fail(
            s,
            "No build valuation selection. Stand at one corner and run §f/resource build pos1§c, then stand at the opposite corner and run §f/resource build pos2§c."
         );
         return null;
      }

      int minX = Math.min(box[0].getX(), box[1].getX());
      int maxX = Math.max(box[0].getX(), box[1].getX());
      int minY = Math.min(box[0].getY(), box[1].getY());
      int maxY = Math.max(box[0].getY(), box[1].getY());
      int minZ = Math.min(box[0].getZ(), box[1].getZ());
      int maxZ = Math.max(box[0].getZ(), box[1].getZ());
      long volume = (long)(maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1);
      if (volume > 250000L) {
         fail(s, "Selection too large: §f" + volume + " blocks§c. Limit is 250 000 blocks to avoid lag.");
         return null;
      }

      Map<String, Integer> counts = new LinkedHashMap<>();

      for (int x = minX; x <= maxX; x++) {
         for (int y = minY; y <= maxY; y++) {
            for (int z = minZ; z <= maxZ; z++) {
               String id = BuiltInRegistries.BLOCK.getKey(s.getLevel().getBlockState(new BlockPos(x, y, z)).getBlock()).toString();
               if (!"minecraft:air".equals(id) && !id.endsWith(":cave_air") && !id.endsWith(":void_air")) {
                  String itemId = blockToItemId(id);
                  if (!exclude.contains(id.toLowerCase(Locale.ROOT)) && !exclude.contains(itemId.toLowerCase(Locale.ROOT))) {
                     counts.merge(itemId, 1, Integer::sum);
                  }
               }
            }
         }
      }

      if (counts.isEmpty()) {
         fail(s, "Selection contains no billable blocks after exclusions.");
         return null;
      } else {
         ViceResourceCommands.BuildValue v = valueItems(s, jurisdiction, counts, exclude);
         v.scannedBlocks = volume;
         v.selection = minX + "," + minY + "," + minZ + " -> " + maxX + "," + maxY + "," + maxZ;
         return v;
      }
   }

   private static ViceResourceCommands.BuildValue valueItems(CommandSourceStack s, String jurisdiction, Map<String, Integer> items, Set<String> exclude) {
      ViceResourceCommands.BuildValue out = new ViceResourceCommands.BuildValue();
      out.currency = TaxAuthorityAddon.publicJurisdictionCurrency(jurisdiction);

      for (Entry<String, Integer> e : items.entrySet()) {
         String item = normalizeItem(e.getKey());
         int qty = Math.max(0, e.getValue());
         if (qty > 0 && !exclude.contains(item.toLowerCase(Locale.ROOT)) && validItem(item)) {
            ViceResourceCommands.LineValue lv = lineValue(s, jurisdiction, item, qty);
            out.lines.add(lv);
            out.totalMinor = out.totalMinor + lv.totalMinor;
            out.currency = lv.currency != null && !lv.currency.isBlank() ? lv.currency : out.currency;
         }
      }

      return out;
   }

   private static ViceResourceCommands.LineValue lineValue(CommandSourceStack s, String jurisdiction, String item, int qty) {
      TaxAuthorityAddon.MarketValue mv = TaxAuthorityAddon.publicMarketValue(s.getServer(), jurisdiction, item, qty);
      long assessedUnit = Math.max(1L, mv.unitValue());
      long floorUnit = resourceReplacementFloorMinor(item);
      long marketUnit = Math.max(assessedUnit, floorUnit);
      boolean floorApplied = floorUnit > assessedUnit;
      long stateUnit = Math.max(1L, (long)Math.ceil(marketUnit * 1.15));
      ViceResourceCommands.LineValue lv = new ViceResourceCommands.LineValue();
      lv.item = item;
      lv.quantity = qty;
      lv.marketUnitMinor = marketUnit;
      lv.rawMarketUnitMinor = assessedUnit;
      lv.replacementFloorMinor = floorUnit;
      lv.floorApplied = floorApplied;
      lv.stateUnitMinor = stateUnit;
      lv.totalMinor = Math.multiplyExact(stateUnit, qty);
      lv.currency = mv.currency();
      lv.source = floorApplied ? mv.source() + "+RESOURCE_FLOOR" : mv.source();
      lv.explanation = floorApplied
         ? "Tax market value was "
            + MoneyState.formatAmount(assessedUnit, lv.currency)
            + "; VICE Resource used a construction replacement floor of "
            + MoneyState.formatAmount(floorUnit, lv.currency)
            + "."
         : mv.explanation();
      return lv;
   }

   private static long resourceReplacementFloorMinor(String itemId) {
      String id = normalizeItem(itemId).toLowerCase(Locale.ROOT);
      if (id.contains("netherite")) {
         return 500000L;
      } else if (id.contains("diamond_block")) {
         return 900000L;
      } else if (id.contains("diamond")) {
         return 100000L;
      } else if (id.contains("emerald_block")) {
         return 450000L;
      } else if (id.contains("emerald")) {
         return 50000L;
      } else if (id.contains("gold_block")) {
         return 225000L;
      } else if (id.contains("gold")) {
         return 25000L;
      } else if (id.contains("iron_block")) {
         return 45000L;
      } else if (id.contains("iron")) {
         return 5000L;
      } else if (id.contains("copper_block")) {
         return 18000L;
      } else if (id.contains("copper")) {
         return 2500L;
      } else if (id.contains("redstone") || id.contains("lapis")) {
         return 3500L;
      } else if (id.contains("glass")) {
         return 8000L;
      } else if (id.contains("quartz")) {
         return 8000L;
      } else if (id.contains("concrete") || id.contains("terracotta") || id.contains("brick")) {
         return 4500L;
      } else if (id.contains("log") || id.contains("wood")) {
         return 6000L;
      } else if (id.contains("planks") || id.contains("slab") || id.contains("stairs") || id.contains("fence")) {
         return 3500L;
      } else if (id.contains("wool") || id.contains("carpet")) {
         return 2000L;
      } else if (id.contains("stone")
         || id.contains("cobble")
         || id.contains("deepslate")
         || id.contains("andesite")
         || id.contains("diorite")
         || id.contains("granite")
         || id.contains("basalt")
         || id.contains("blackstone")) {
         return 2500L;
      } else if (id.contains("sand") || id.contains("gravel") || id.contains("clay")) {
         return 1200L;
      } else if (id.contains("dirt") || id.contains("mud")) {
         return 500L;
      } else if (id.contains("torch") || id.contains("lantern") || id.contains("light")) {
         return 1500L;
      } else {
         return !id.contains("door") && !id.contains("trapdoor") ? 2500L : 7500L;
      }
   }

   private static String createReceipt(String buyer, String treasuryAccount, ViceResourceCommands.BuildValue value, boolean includeVat, String reason) {
      List<MoneyState.ReceiptLine> lines = new ArrayList<>();

      for (ViceResourceCommands.LineValue l : value.lines) {
         lines.add(new MoneyState.ReceiptLine(itemDisplayName(l.item), l.totalMinor, l.quantity));
      }

      return includeVat
         ? MoneyState.INSTANCE
            .createReceipt(
               buyer,
               treasuryAccount,
               value.totalMinor,
               value.currency,
               "STATE_RESOURCE_SALE",
               null,
               reason,
               lines,
               "State Resource Supply",
               "VICE Resource Authority"
            )
         : MoneyState.INSTANCE
            .createReceiptNoVat(
               buyer,
               treasuryAccount,
               value.totalMinor,
               value.currency,
               "STATE_RESOURCE_SALE_NO_VAT",
               null,
               reason,
               lines,
               "State Resource Supply",
               "VICE Resource Authority"
            );
   }

   private static String itemDisplayName(String rawId) {
      Identifier id = Identifier.tryParse(normalizeItem(rawId));
      if (id != null) {
         Item item = (Item)BuiltInRegistries.ITEM.getValue(id);
         if (item != null) {
            try {
               String name = new ItemStack(item, 1).getHoverName().getString();
               if (name != null && !name.isBlank() && !name.startsWith("item.") && !name.startsWith("block.")) {
                  return name;
               }
            } catch (Exception var9) {
            }
         }
      }

      String s = rawId == null ? "Item" : rawId;
      int colon = s.indexOf(58);
      if (colon >= 0) {
         s = s.substring(colon + 1);
      }

      s = s.replace('_', ' ').replace('-', ' ').trim();
      if (s.isEmpty()) {
         return "Item";
      }

      StringBuilder out = new StringBuilder();

      for (String part : s.split(" +")) {
         if (!part.isBlank()) {
            if (out.length() > 0) {
               out.append(' ');
            }

            out.append(Character.toUpperCase(part.charAt(0))).append(part.length() > 1 ? part.substring(1) : "");
         }
      }

      return out.length() == 0 ? "Item" : out.toString();
   }

   private static String buildReport(String title, String jurisdiction, ViceResourceCommands.BuildValue value, String receipt, boolean vat) {
      StringBuilder sb = new StringBuilder(title).append("\n§7Jurisdiction: §f").append(jurisdiction);
      if (value.selection != null) {
         sb.append("\n§7Selection: §f").append(value.selection).append(" §8(scanned ").append(value.scannedBlocks).append(" blocks)");
      }

      sb.append("\n§7Total material value: §f").append(MoneyState.formatAmount(value.totalMinor, value.currency));
      long floorLines = value.lines.stream().filter(l -> l.floorApplied).count();
      if (floorLines > 0L) {
         sb.append("\n§7Construction replacement floors applied: §f")
            .append(floorLines)
            .append(" line(s) §8(no free-market samples/high enough assessed value)");
      }

      sb.append("\n§7VAT charged: §f").append(vat ? "yes" : "no");
      if (receipt != null) {
         sb.append("\n§7Receipt: §f").append(receipt);
      }

      sb.append("\n§8Lines:");
      value.lines
         .stream()
         .sorted((a, b) -> Long.compare(b.totalMinor, a.totalMinor))
         .limit(12L)
         .forEach(
            l -> sb.append("\n§7- §f")
               .append(l.quantity)
               .append("x ")
               .append(l.item)
               .append(" §7= §f")
               .append(MoneyState.formatAmount(l.totalMinor, l.currency))
               .append(" §8(unit ")
               .append(MoneyState.formatAmount(l.stateUnitMinor, l.currency))
               .append(", ")
               .append(l.source)
               .append(l.floorApplied ? ", floor applied" : "")
               .append(")")
         );
      if (value.lines.size() > 12) {
         sb.append("\n§8…plus ").append(value.lines.size() - 12).append(" more line(s) on the receipt.");
      }

      return sb.toString();
   }

   private static void deliver(ServerPlayer player, Map<String, Integer> items) {
      for (Entry<String, Integer> e : items.entrySet()) {
         Identifier id = Identifier.tryParse(normalizeItem(e.getKey()));
         if (id != null) {
            Item item = (Item)BuiltInRegistries.ITEM.getValue(id);
            int remain = Math.max(0, e.getValue());

            while (remain > 0) {
               int n = Math.min(remain, item.getDefaultMaxStackSize());
               ItemStack stack = new ItemStack(item, n);
               if (!player.addItem(stack)) {
                  player.drop(stack, false);
               }

               remain -= n;
            }
         }
      }
   }

   private static Map<String, Integer> parseItemList(String raw) {
      Map<String, Integer> out = new LinkedHashMap<>();
      if (raw == null) {
         return out;
      }

      for (String part : raw.split("[, ]+")) {
         if (part != null && !part.isBlank()) {
            String[] kv = part.contains("=") ? part.split("=", 2) : part.split(":(?=[0-9]+$)", 2);
            if (kv.length == 2) {
               try {
                  String item = normalizeItem(kv[0]);
                  int q = Integer.parseInt(kv[1].trim());
                  if (q > 0) {
                     out.merge(item, q, Integer::sum);
                  }
               } catch (Exception var9) {
               }
            }
         }
      }

      return out;
   }

   private static Set<String> parseExclude(String raw) {
      Set<String> out = new HashSet<>();
      if (raw != null && !raw.isBlank()) {
         String cleaned = raw.trim();
         if (cleaned.regionMatches(true, 0, "exclude", 0, 7)) {
            cleaned = cleaned.substring(7).trim();
         }

         for (String part : cleaned.split("[, ]+")) {
            if (!part.isBlank()) {
               out.add(normalizeItem(part).toLowerCase(Locale.ROOT));
            }
         }

         return out;
      } else {
         return out;
      }
   }

   private static String normalizeItem(String in) {
      String s = in == null ? "" : in.trim();
      return s.contains(":") ? s : "minecraft:" + s;
   }

   private static boolean validItem(String item) {
      try {
         return BuiltInRegistries.ITEM.getOptional(Identifier.parse(item)).isPresent();
      } catch (Exception e) {
         return false;
      }
   }

   private static String blockToItemId(String blockId) {
      return blockId;
   }

   private static boolean canUseAccount(CommandSourceStack s, ServerPlayer p, MoneyState.Account a) {
      if (a == null) {
         return false;
      } else {
         String u = p.getStringUUID();
         if (ownerMatches(a.owner, u)) {
            return true;
         } else {
            return a.allowed != null && a.allowed.contains(u)
               ? true
               : VicePermissionService.can(ViceActionContext.playerCommand(s), a.owner, "spend")
                  || VicePermissionService.can(ViceActionContext.playerCommand(s), a.owner, "finance");
         }
      }
   }

   private static boolean ownerMatches(String actual, String expected) {
      if (actual != null && expected != null) {
         String a = actual.trim();
         String e = expected.trim();
         if (a.equalsIgnoreCase(e)) {
            return true;
         }

         if (a.regionMatches(true, 0, "player:", 0, 7)) {
            a = a.substring(7);
         }

         if (e.regionMatches(true, 0, "player:", 0, 7)) {
            e = e.substring(7);
         }

         if (a.regionMatches(true, 0, "company:", 0, 8)) {
            a = "COMPANY:" + a.substring(8).toUpperCase(Locale.ROOT);
         }

         if (e.regionMatches(true, 0, "company:", 0, 8)) {
            e = "COMPANY:" + e.substring(8).toUpperCase(Locale.ROOT);
         }

         return a.equalsIgnoreCase(e);
      } else {
         return false;
      }
   }

   private static int fail(CommandSourceStack s, String message) {
      msg(s, "§c" + message.replace("§c§c", "§c"));
      return 0;
   }

   private static void msg(CommandSourceStack s, String m) {
      s.sendSuccess(() -> Component.literal(m), false);
   }

   private static class BuildValue {
      String currency = "";
      long totalMinor = 0L;
      long scannedBlocks = 0L;
      String selection = "";
      List<ViceResourceCommands.LineValue> lines = new ArrayList<>();
   }

   private static class LineValue {
      String item;
      String currency;
      String source;
      String explanation;
      int quantity;
      long marketUnitMinor;
      long rawMarketUnitMinor;
      long replacementFloorMinor;
      long stateUnitMinor;
      long totalMinor;
      boolean floorApplied;
   }
}
