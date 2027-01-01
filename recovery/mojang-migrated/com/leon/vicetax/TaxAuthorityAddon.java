package com.leon.vicetax;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.leon.vicecore.ViceCoreState;
import com.leon.vicecore.api.ViceAuditApi;
import com.leon.vicecore.api.ViceAuthorityService;
import com.leon.vicecore.api.ViceDocumentApi;
import com.leon.vicecore.api.ViceGameplayAuthorityService;
import com.leon.vicecore.api.ViceIntegrationApi;
import com.leon.vicecore.api.ViceJurisdictionService;
import com.leon.vicecore.api.ViceLocationApi;
import com.leon.vicecore.api.ViceNotificationService;
import com.leon.vicecore.api.ViceNumberRegistry;
import com.leon.vicecore.storage.ViceAtomicStorage;
import com.leon.vicecore.storage.ViceWorldStorage;
import com.leon.viceeconomy.api.ViceEconomyApi;
import com.leon.viceeconomy.data.MoneyState;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndWorldTick;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.phys.AABB;

public class TaxAuthorityAddon implements ModInitializer {
   public static final String MOD_ID = "vice-tax";
   public static final String MOD_VERSION = "0.7.2-beta";
   public static final String API_VERSION = "0.7.2-beta";
   public static final String REQUIRED_CORE_VERSION = "0.7.2-beta";
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   public static final Block TAX_PROCESSOR = new Block(
      Properties.of().strength(2.0F).noOcclusion().setId(ResourceKey.create(Registries.BLOCK, id("tax_processor")))
   );
   private static int tickCounter = 0;
   private static final Map<UUID, Map<String, Integer>> INVENTORY_SNAPSHOTS = new HashMap<>();

   public void onInitialize() {
      System.out.println("[VICE Tax] Registered tax provider");
      ViceIntegrationApi.registerProvider("tax", "vice-tax", "0.7.2-beta");
      ViceIntegrationApi.registerCapability("tax_authority", "vice-tax", "Can issue and settle tax notices");
      ViceIntegrationApi.registerCapability("tax_notice_issuer", "vice-tax", "Can create tax notices");
      ViceIntegrationApi.registerCapability("vat_collector", "vice-tax", "Can collect VAT settlements");
      ViceIntegrationApi.registerCapability("customs_authority", "vice-tax", "Can configure and enforce customs rules");
      ViceIntegrationApi.registerCapability("customs_notice_issuer", "vice-tax", "Can issue customs tax and violation notices");
      ViceIntegrationApi.registerNumberProvider("tax.notice_reference", "vice-tax", "Random tax notice references", true);
      ViceIntegrationApi.registerCommandSubtree("/vice tax /vice notice /vice authority /vice customs", "vice-tax");
      Registry.register(BuiltInRegistries.BLOCK, id("tax_processor"), TAX_PROCESSOR);
      Registry.register(
         BuiltInRegistries.ITEM,
         id("tax_processor"),
         new BlockItem(TAX_PROCESSOR, new net.minecraft.world.item.Item.Properties().setId(ResourceKey.create(Registries.ITEM, id("tax_processor"))))
      );
      CommandRegistrationCallback.EVENT.register((CommandRegistrationCallback)(dispatcher, registryAccess, environment) -> register(dispatcher));
      UseBlockCallback.EVENT.register((UseBlockCallback)(player, world, hand, hit) -> {
         if (!world.isClientSide() && hand == InteractionHand.MAIN_HAND) {
            if (world.getBlockState(hit.getBlockPos()).getBlock() != TAX_PROCESSOR) {
               return InteractionResult.PASS;
            }

            if (player instanceof ServerPlayer sp) {
               ItemStack held = player.getItemInHand(hand);
               if (held.isEmpty()) {
                  sp.displayClientMessage(Component.literal("§7Hold a printed receipt book and right-click, or drop it on the tax processor."), false);
                  return InteractionResult.SUCCESS;
               }

               if (processStack(((ServerLevel)world).getServer(), (ServerLevel)world, hit.getBlockPos(), held, sp) && !sp.isCreative()) {
                  held.shrink(1);
               }

               return InteractionResult.SUCCESS;
            } else {
               return InteractionResult.SUCCESS;
            }
         } else {
            return InteractionResult.PASS;
         }
      });
      ServerTickEvents.END_WORLD_TICK.register((EndWorldTick)world -> {
         if (++tickCounter % 40 == 0) {
            scanDroppedBooks(world);
            scanInventoryAcquisitions(world);
         }
      });
   }

   private static Identifier id(String path) {
      return Identifier.fromNamespaceAndPath("vice-tax", path);
   }

   private static void register(CommandDispatcher<CommandSourceStack> d) {
      d.register((LiteralArgumentBuilder)Commands.literal("vice").then(customsTree()));
      d.register(customsTree());
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                           "tax"
                        )
                        .then(
                           ((LiteralArgumentBuilder)Commands.literal("authority")
                                 .then(
                                    Commands.literal("create")
                                       .then(
                                          Commands.argument("type", StringArgumentType.word())
                                             .then(
                                                Commands.argument("jurisdiction", StringArgumentType.word())
                                                   .suggests(TaxAuthorityAddon::suggestJurisdictions)
                                                   .then(Commands.argument("name", StringArgumentType.string()).executes(c -> createTaxAuthority(c)))
                                             )
                                       )
                                 ))
                              .then(((LiteralArgumentBuilder)Commands.literal("list").executes(c -> {
                                 listAuthorities((CommandSourceStack)c.getSource(), null);
                                 return 1;
                              })).then(
                                 Commands.argument("jurisdiction", StringArgumentType.word())
                                    .suggests(TaxAuthorityAddon::suggestJurisdictions)
                                    .executes(c -> {
                                       listAuthorities((CommandSourceStack)c.getSource(), StringArgumentType.getString(c, "jurisdiction"));
                                       return 1;
                                    })
                              ))
                        ))
                     .then(Commands.literal("process").executes(c -> processNearestProcessor((CommandSourceStack)c.getSource()))))
                  .then(Commands.literal("queue").executes(c -> showNearestQueue((CommandSourceStack)c.getSource()))))
               .then(
                  ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("notice")
                           .then(
                              Commands.argument("id", StringArgumentType.word())
                                 .executes(c -> showNotice((CommandSourceStack)c.getSource(), StringArgumentType.getString(c, "id")))
                           ))
                        .then(
                           Commands.literal("print")
                              .then(
                                 Commands.argument("id", StringArgumentType.word())
                                    .executes(c -> printNotice((CommandSourceStack)c.getSource(), StringArgumentType.getString(c, "id")))
                              )
                        ))
                     .then(
                        Commands.literal("check")
                           .then(
                              Commands.argument("id", StringArgumentType.word())
                                 .executes(c -> checkNotice((CommandSourceStack)c.getSource(), StringArgumentType.getString(c, "id")))
                           )
                     )
               ))
            .then(Commands.literal("notices").executes(c -> listNotices((CommandSourceStack)c.getSource())))
      );
   }

   private static LiteralArgumentBuilder<CommandSourceStack> customsTree() {
      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                    "customs"
                                 )
                                 .then(
                                    ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("import")
                                             .then(
                                                ((LiteralArgumentBuilder)Commands.literal("add").requires(TaxAuthorityAddon::isAdmin))
                                                   .then(
                                                      Commands.argument("jurisdiction", StringArgumentType.word())
                                                         .suggests(TaxAuthorityAddon::suggestJurisdictions)
                                                         .then(
                                                            Commands.argument("item", StringArgumentType.word())
                                                               .suggests(TaxAuthorityAddon::suggestItems)
                                                               .then(
                                                                  Commands.argument("rate", DoubleArgumentType.doubleArg(0.0))
                                                                     .then(
                                                                        Commands.argument("dutyFreeAmount", IntegerArgumentType.integer(0))
                                                                           .executes(c -> customsRuleAdd(c, "IMPORT_TAX"))
                                                                     )
                                                               )
                                                         )
                                                   )
                                             ))
                                          .then(
                                             ((LiteralArgumentBuilder)Commands.literal("remove").requires(TaxAuthorityAddon::isAdmin))
                                                .then(
                                                   Commands.argument("jurisdiction", StringArgumentType.word())
                                                      .suggests(TaxAuthorityAddon::suggestJurisdictions)
                                                      .then(
                                                         Commands.argument("item", StringArgumentType.word())
                                                            .suggests(TaxAuthorityAddon::suggestTaxedItems)
                                                            .executes(c -> customsRuleRemove(c, "IMPORT_TAX"))
                                                      )
                                                )
                                          ))
                                       .then(
                                          Commands.literal("list")
                                             .then(
                                                Commands.argument("jurisdiction", StringArgumentType.word())
                                                   .suggests(TaxAuthorityAddon::suggestJurisdictions)
                                                   .executes(c -> customsRuleList(c, "IMPORT_TAX"))
                                             )
                                       )
                                 ))
                              .then(
                                 ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("goods")
                                          .then(
                                             ((LiteralArgumentBuilder)Commands.literal("add").requires(TaxAuthorityAddon::isAdmin))
                                                .then(
                                                   Commands.argument("jurisdiction", StringArgumentType.word())
                                                      .suggests(TaxAuthorityAddon::suggestJurisdictions)
                                                      .then(
                                                         Commands.argument("item", StringArgumentType.word())
                                                            .suggests(TaxAuthorityAddon::suggestItems)
                                                            .then(
                                                               Commands.argument("rate", DoubleArgumentType.doubleArg(0.0))
                                                                  .then(
                                                                     Commands.argument("dutyFreeAmount", IntegerArgumentType.integer(0))
                                                                        .executes(c -> customsRuleAdd(c, "GOODS_TAX"))
                                                                  )
                                                            )
                                                      )
                                                )
                                          ))
                                       .then(
                                          ((LiteralArgumentBuilder)Commands.literal("remove").requires(TaxAuthorityAddon::isAdmin))
                                             .then(
                                                Commands.argument("jurisdiction", StringArgumentType.word())
                                                   .suggests(TaxAuthorityAddon::suggestJurisdictions)
                                                   .then(
                                                      Commands.argument("item", StringArgumentType.word())
                                                         .suggests(TaxAuthorityAddon::suggestTaxedItems)
                                                         .executes(c -> customsRuleRemove(c, "GOODS_TAX"))
                                                   )
                                             )
                                       ))
                                    .then(
                                       Commands.literal("list")
                                          .then(
                                             Commands.argument("jurisdiction", StringArgumentType.word())
                                                .suggests(TaxAuthorityAddon::suggestJurisdictions)
                                                .executes(c -> customsRuleList(c, "GOODS_TAX"))
                                          )
                                    )
                              ))
                           .then(
                              ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("ban").requires(TaxAuthorityAddon::isAdmin))
                                    .then(
                                       Commands.literal("import")
                                          .then(
                                             Commands.argument("jurisdiction", StringArgumentType.word())
                                                .suggests(TaxAuthorityAddon::suggestJurisdictions)
                                                .then(
                                                   Commands.argument("item", StringArgumentType.word())
                                                      .suggests(TaxAuthorityAddon::suggestItems)
                                                      .executes(c -> customsBan(c, "IMPORT"))
                                                )
                                          )
                                    ))
                                 .then(
                                    Commands.argument("jurisdiction", StringArgumentType.word())
                                       .suggests(TaxAuthorityAddon::suggestJurisdictions)
                                       .then(
                                          Commands.argument("item", StringArgumentType.word())
                                             .suggests(TaxAuthorityAddon::suggestItems)
                                             .executes(c -> customsBan(c, "ANY"))
                                       )
                                 )
                           ))
                        .then(
                           ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("unban").requires(TaxAuthorityAddon::isAdmin))
                                 .then(
                                    Commands.literal("import")
                                       .then(
                                          Commands.argument("jurisdiction", StringArgumentType.word())
                                             .suggests(TaxAuthorityAddon::suggestJurisdictions)
                                             .then(
                                                Commands.argument("item", StringArgumentType.word())
                                                   .suggests(TaxAuthorityAddon::suggestBannedItems)
                                                   .executes(c -> customsUnban(c, "IMPORT"))
                                             )
                                       )
                                 ))
                              .then(
                                 Commands.argument("jurisdiction", StringArgumentType.word())
                                    .suggests(TaxAuthorityAddon::suggestJurisdictions)
                                    .then(
                                       Commands.argument("item", StringArgumentType.word())
                                          .suggests(TaxAuthorityAddon::suggestBannedItems)
                                          .executes(c -> customsUnban(c, "ANY"))
                                    )
                              )
                        ))
                     .then(
                        Commands.literal("banned")
                           .then(
                              Commands.literal("list")
                                 .then(
                                    Commands.argument("jurisdiction", StringArgumentType.word())
                                       .suggests(TaxAuthorityAddon::suggestJurisdictions)
                                       .executes(TaxAuthorityAddon::customsBannedList)
                                 )
                           )
                     ))
                  .then(
                     ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("value")
                                 .then(
                                    ((LiteralArgumentBuilder)Commands.literal("set").requires(TaxAuthorityAddon::isAdmin))
                                       .then(
                                          Commands.argument("jurisdiction", StringArgumentType.word())
                                             .suggests(TaxAuthorityAddon::suggestJurisdictions)
                                             .then(
                                                Commands.argument("item", StringArgumentType.word())
                                                   .suggests(TaxAuthorityAddon::suggestItems)
                                                   .then(
                                                      Commands.argument("amount", DoubleArgumentType.doubleArg(0.0))
                                                         .executes(TaxAuthorityAddon::customsValueSet)
                                                   )
                                             )
                                       )
                                 ))
                              .then(
                                 ((LiteralArgumentBuilder)Commands.literal("remove").requires(TaxAuthorityAddon::isAdmin))
                                    .then(
                                       Commands.argument("jurisdiction", StringArgumentType.word())
                                          .suggests(TaxAuthorityAddon::suggestJurisdictions)
                                          .then(
                                             Commands.argument("item", StringArgumentType.word())
                                                .suggests(TaxAuthorityAddon::suggestItems)
                                                .executes(TaxAuthorityAddon::customsValueRemove)
                                          )
                                    )
                              ))
                           .then(
                              Commands.literal("get")
                                 .then(
                                    Commands.argument("jurisdiction", StringArgumentType.word())
                                       .suggests(TaxAuthorityAddon::suggestJurisdictions)
                                       .then(
                                          Commands.argument("item", StringArgumentType.word())
                                             .suggests(TaxAuthorityAddon::suggestItems)
                                             .executes(TaxAuthorityAddon::customsValueGet)
                                       )
                                 )
                           ))
                        .then(
                           Commands.literal("debug")
                              .then(
                                 Commands.argument("jurisdiction", StringArgumentType.word())
                                    .suggests(TaxAuthorityAddon::suggestJurisdictions)
                                    .then(
                                       Commands.argument("item", StringArgumentType.word())
                                          .suggests(TaxAuthorityAddon::suggestItems)
                                          .executes(TaxAuthorityAddon::customsValueDebug)
                                    )
                              )
                        )
                  ))
               .then(
                  ((LiteralArgumentBuilder)Commands.literal("valuation-policy")
                        .then(
                           ((LiteralArgumentBuilder)Commands.literal("set").requires(TaxAuthorityAddon::isAdmin))
                              .then(
                                 Commands.argument("jurisdiction", StringArgumentType.word())
                                    .suggests(TaxAuthorityAddon::suggestJurisdictions)
                                    .then(Commands.argument("policy", StringArgumentType.word()).suggests((ctx, b) -> {
                                       b.suggest("MARKET_FIRST");
                                       b.suggest("STRICT_OFFICIAL_VALUE");
                                       b.suggest("OFFICIAL_FALLBACK");
                                       return b.buildFuture();
                                    }).executes(TaxAuthorityAddon::customsPolicySet))
                              )
                        ))
                     .then(
                        Commands.literal("get")
                           .then(
                              Commands.argument("jurisdiction", StringArgumentType.word())
                                 .suggests(TaxAuthorityAddon::suggestJurisdictions)
                                 .executes(TaxAuthorityAddon::customsPolicyGet)
                           )
                     )
               ))
            .then(
               ((LiteralArgumentBuilder)Commands.literal("scan").requires(TaxAuthorityAddon::isAdmin))
                  .then(
                     Commands.argument("player", EntityArgument.player())
                        .then(
                           Commands.argument("jurisdiction", StringArgumentType.word())
                              .suggests(TaxAuthorityAddon::suggestJurisdictions)
                              .executes(TaxAuthorityAddon::customsScanCommand)
                        )
                  )
            ))
         .then(
            Commands.literal("debug")
               .then(
                  Commands.argument("jurisdiction", StringArgumentType.word())
                     .suggests(TaxAuthorityAddon::suggestJurisdictions)
                     .then(
                        Commands.argument("item", StringArgumentType.word())
                           .suggests(TaxAuthorityAddon::suggestItems)
                           .executes(TaxAuthorityAddon::customsValueDebug)
                     )
               )
         );
   }

   private static boolean isAdmin(CommandSourceStack source) {
      return ViceGameplayAuthorityService.canRun(source, "tax_authority", "tax_notice_issuer", "customs_authority", "customs_officer", "vat_collector");
   }

   private static int customsRuleAdd(CommandContext<CommandSourceStack> c, String taxType) throws CommandSyntaxException {
      ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
      ViceCoreState.Jurisdiction j = resolveJurisdictionOrTell(p, StringArgumentType.getString(c, "jurisdiction"));
      if (j == null) {
         return 0;
      } else {
         String item = normalizeItemId(StringArgumentType.getString(c, "item"));
         if (!validItem(item)) {
            p.displayClientMessage(Component.literal("§cUnknown Minecraft item: §f" + item), false);
            return 0;
         } else {
            double rate = normalizeRate(DoubleArgumentType.getDouble(c, "rate"));
            int duty = IntegerArgumentType.getInteger(c, "dutyFreeAmount");
            TaxAuthorityAddon.TaxState state = readTaxState(((CommandSourceStack)c.getSource()).getServer());
            TaxAuthorityAddon.CustomsRule r = new TaxAuthorityAddon.CustomsRule();
            r.jurisdictionId = j.id;
            r.jurisdictionCode = safe(j.code);
            r.taxType = taxType;
            r.itemId = item;
            r.rate = rate;
            r.dutyFreeAmount = duty;
            r.createdBy = p.getStringUUID();
            r.createdAt = Instant.now().toString();
            r.updatedAt = r.createdAt;
            state.customsRules.put(ruleKey(j.id, taxType, item), r);
            customsAudit(
               state, "customs.rule.add", j.id, item, Map.of("taxType", taxType, "rate", String.valueOf(rate), "dutyFreeAmount", String.valueOf(duty))
            );
            writeTaxState(((CommandSourceStack)c.getSource()).getServer(), state);
            ViceAuditApi.log(
               p.getStringUUID(),
               "vice-tax",
               "customs.rule.add",
               "customs_rule",
               ruleKey(j.id, taxType, item),
               null,
               taxType,
               Map.of("jurisdiction", j.id, "item", item)
            );
            p.displayClientMessage(
               Component.literal(
                  "§aCustoms rule added: §f" + taxType + " §7" + item + " §7rate §f" + rate * 100.0 + "% §7duty-free §f" + duty + " §7jurisdiction §f" + j.name
               ),
               false
            );
            return 1;
         }
      }
   }

   private static int customsRuleRemove(CommandContext<CommandSourceStack> c, String taxType) throws CommandSyntaxException {
      ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
      ViceCoreState.Jurisdiction j = resolveJurisdictionOrTell(p, StringArgumentType.getString(c, "jurisdiction"));
      if (j == null) {
         return 0;
      } else {
         String item = normalizeItemId(StringArgumentType.getString(c, "item"));
         TaxAuthorityAddon.TaxState state = readTaxState(((CommandSourceStack)c.getSource()).getServer());
         TaxAuthorityAddon.CustomsRule removed = state.customsRules.remove(ruleKey(j.id, taxType, item));
         if (removed == null) {
            p.displayClientMessage(Component.literal("§cNo " + taxType + " customs rule exists for §f" + item + " §cin §f" + j.name), false);
            return 0;
         } else {
            customsAudit(state, "customs.rule.remove", j.id, item, Map.of("taxType", taxType));
            writeTaxState(((CommandSourceStack)c.getSource()).getServer(), state);
            ViceAuditApi.log(
               p.getStringUUID(),
               "vice-tax",
               "customs.rule.remove",
               "customs_rule",
               ruleKey(j.id, taxType, item),
               taxType,
               null,
               Map.of("jurisdiction", j.id, "item", item)
            );
            p.displayClientMessage(Component.literal("§aCustoms rule removed."), false);
            return 1;
         }
      }
   }

   private static int customsRuleList(CommandContext<CommandSourceStack> c, String taxType) throws CommandSyntaxException {
      ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
      ViceCoreState.Jurisdiction j = resolveJurisdictionOrTell(p, StringArgumentType.getString(c, "jurisdiction"));
      if (j == null) {
         return 0;
      }

      TaxAuthorityAddon.TaxState state = readTaxState(((CommandSourceStack)c.getSource()).getServer());
      boolean any = false;

      for (TaxAuthorityAddon.CustomsRule r : state.customsRules.values()) {
         if (r != null && j.id.equals(r.jurisdictionId) && taxType.equals(r.taxType)) {
            any = true;
            p.displayClientMessage(Component.literal("§b" + r.itemId + " §7rate §f" + r.rate * 100.0 + "% §7duty-free §f" + r.dutyFreeAmount), false);
         }
      }

      if (!any) {
         p.displayClientMessage(Component.literal("§7No " + taxType + " rules for " + j.name + "."), false);
      }

      return 1;
   }

   private static int customsBan(CommandContext<CommandSourceStack> c, String scope) throws CommandSyntaxException {
      ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
      ViceCoreState.Jurisdiction j = resolveJurisdictionOrTell(p, StringArgumentType.getString(c, "jurisdiction"));
      if (j == null) {
         return 0;
      } else {
         String item = normalizeItemId(StringArgumentType.getString(c, "item"));
         if (!validItem(item)) {
            p.displayClientMessage(Component.literal("§cUnknown Minecraft item: §f" + item), false);
            return 0;
         } else {
            TaxAuthorityAddon.TaxState state = readTaxState(((CommandSourceStack)c.getSource()).getServer());
            TaxAuthorityAddon.CustomsBan ban = new TaxAuthorityAddon.CustomsBan();
            ban.jurisdictionId = j.id;
            ban.jurisdictionCode = safe(j.code);
            ban.itemId = item;
            ban.scope = scope;
            ban.createdBy = p.getStringUUID();
            ban.createdAt = Instant.now().toString();
            state.customsBans.put(banKey(j.id, scope, item), ban);
            customsAudit(state, "customs.item.ban", j.id, item, Map.of("scope", scope));
            writeTaxState(((CommandSourceStack)c.getSource()).getServer(), state);
            ViceAuditApi.log(
               p.getStringUUID(),
               "vice-tax",
               "customs.item.ban",
               "customs_ban",
               banKey(j.id, scope, item),
               null,
               scope,
               Map.of("jurisdiction", j.id, "item", item)
            );
            p.displayClientMessage(Component.literal("§aBanned §f" + item + " §7scope §f" + scope + " §7in §f" + j.name), false);
            return 1;
         }
      }
   }

   private static int customsUnban(CommandContext<CommandSourceStack> c, String scope) throws CommandSyntaxException {
      ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
      ViceCoreState.Jurisdiction j = resolveJurisdictionOrTell(p, StringArgumentType.getString(c, "jurisdiction"));
      if (j == null) {
         return 0;
      }

      String item = normalizeItemId(StringArgumentType.getString(c, "item"));
      TaxAuthorityAddon.TaxState state = readTaxState(((CommandSourceStack)c.getSource()).getServer());
      TaxAuthorityAddon.CustomsBan removed = state.customsBans.remove(banKey(j.id, scope, item));
      if (removed == null && "ANY".equals(scope)) {
         removed = state.customsBans.remove(banKey(j.id, "IMPORT", item));
      }

      if (removed == null) {
         p.displayClientMessage(Component.literal("§cNo ban found for §f" + item + " §cin §f" + j.name), false);
         return 0;
      } else {
         customsAudit(state, "customs.item.unban", j.id, item, Map.of("scope", scope));
         writeTaxState(((CommandSourceStack)c.getSource()).getServer(), state);
         ViceAuditApi.log(
            p.getStringUUID(),
            "vice-tax",
            "customs.item.unban",
            "customs_ban",
            banKey(j.id, scope, item),
            scope,
            null,
            Map.of("jurisdiction", j.id, "item", item)
         );
         p.displayClientMessage(Component.literal("§aItem unbanned."), false);
         return 1;
      }
   }

   private static int customsBannedList(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
      ViceCoreState.Jurisdiction j = resolveJurisdictionOrTell(p, StringArgumentType.getString(c, "jurisdiction"));
      if (j == null) {
         return 0;
      }

      TaxAuthorityAddon.TaxState state = readTaxState(((CommandSourceStack)c.getSource()).getServer());
      boolean any = false;

      for (TaxAuthorityAddon.CustomsBan b : state.customsBans.values()) {
         if (b != null && j.id.equals(b.jurisdictionId)) {
            any = true;
            p.displayClientMessage(Component.literal("§c" + b.itemId + " §7scope §f" + b.scope), false);
         }
      }

      if (!any) {
         p.displayClientMessage(Component.literal("§7No banned items for " + j.name + "."), false);
      }

      return 1;
   }

   private static int customsValueSet(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
      ViceCoreState.Jurisdiction j = resolveJurisdictionOrTell(p, StringArgumentType.getString(c, "jurisdiction"));
      if (j == null) {
         return 0;
      } else {
         String item = normalizeItemId(StringArgumentType.getString(c, "item"));
         if (!validItem(item)) {
            p.displayClientMessage(Component.literal("§cUnknown Minecraft item: §f" + item), false);
            return 0;
         } else {
            long value = MoneyState.toMinor(DoubleArgumentType.getDouble(c, "amount"));
            if (value <= 0L) {
               p.displayClientMessage(Component.literal("§cValue must be greater than 0."), false);
               return 0;
            } else {
               TaxAuthorityAddon.TaxState state = readTaxState(((CommandSourceStack)c.getSource()).getServer());
               TaxAuthorityAddon.CustomsValueOverride o = new TaxAuthorityAddon.CustomsValueOverride();
               o.jurisdictionId = j.id;
               o.itemId = item;
               o.amount = value;
               o.currency = jurisdictionCurrency(j.id);
               o.updatedAt = Instant.now().toString();
               state.customsValues.put(valueKey(j.id, item), o);
               customsAudit(state, "customs.value.set", j.id, item, Map.of("amount", String.valueOf(value)));
               writeTaxState(((CommandSourceStack)c.getSource()).getServer(), state);
               p.displayClientMessage(Component.literal("§aOfficial customs value set: §f" + item + " = " + fmt(value, o.currency)), false);
               return 1;
            }
         }
      }
   }

   private static int customsValueRemove(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
      ViceCoreState.Jurisdiction j = resolveJurisdictionOrTell(p, StringArgumentType.getString(c, "jurisdiction"));
      if (j == null) {
         return 0;
      }

      String item = normalizeItemId(StringArgumentType.getString(c, "item"));
      TaxAuthorityAddon.TaxState state = readTaxState(((CommandSourceStack)c.getSource()).getServer());
      boolean ok = state.customsValues.remove(valueKey(j.id, item)) != null;
      writeTaxState(((CommandSourceStack)c.getSource()).getServer(), state);
      p.displayClientMessage(Component.literal(ok ? "§aOfficial value removed." : "§cNo official value was set."), false);
      return ok ? 1 : 0;
   }

   private static int customsValueGet(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      return customsValueDebug(c);
   }

   private static int customsPolicySet(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
      ViceCoreState.Jurisdiction j = resolveJurisdictionOrTell(p, StringArgumentType.getString(c, "jurisdiction"));
      if (j == null) {
         return 0;
      } else {
         String policy = StringArgumentType.getString(c, "policy").toUpperCase(Locale.ROOT);
         if (!List.of("MARKET_FIRST", "STRICT_OFFICIAL_VALUE", "OFFICIAL_FALLBACK").contains(policy)) {
            p.displayClientMessage(Component.literal("§cInvalid policy. Use MARKET_FIRST, STRICT_OFFICIAL_VALUE, or OFFICIAL_FALLBACK."), false);
            return 0;
         } else {
            TaxAuthorityAddon.TaxState state = readTaxState(((CommandSourceStack)c.getSource()).getServer());
            state.valuationPolicies.put(j.id, policy);
            writeTaxState(((CommandSourceStack)c.getSource()).getServer(), state);
            p.displayClientMessage(Component.literal("§aValuation policy for §f" + j.name + " §ais now §f" + policy), false);
            return 1;
         }
      }
   }

   private static int customsPolicyGet(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
      ViceCoreState.Jurisdiction j = resolveJurisdictionOrTell(p, StringArgumentType.getString(c, "jurisdiction"));
      if (j == null) {
         return 0;
      }

      TaxAuthorityAddon.TaxState state = readTaxState(((CommandSourceStack)c.getSource()).getServer());
      p.displayClientMessage(Component.literal("§bValuation policy: §f" + policyFor(state, j.id)), false);
      return 1;
   }

   private static int customsValueDebug(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
      ViceCoreState.Jurisdiction j = resolveJurisdictionOrTell(p, StringArgumentType.getString(c, "jurisdiction"));
      if (j == null) {
         return 0;
      }

      String item = normalizeItemId(StringArgumentType.getString(c, "item"));
      TaxAuthorityAddon.TaxState state = readTaxState(((CommandSourceStack)c.getSource()).getServer());
      TaxAuthorityAddon.MarketValue v = TaxAuthorityAddon.ViceMarketValueService.value(((CommandSourceStack)c.getSource()).getServer(), state, j.id, item, 1);
      p.displayClientMessage(
         Component.literal(
            "§bCustoms value debug §f"
               + item
               + "\n§7Jurisdiction: §f"
               + j.name
               + "\n§7Policy: §f"
               + policyFor(state, j.id)
               + "\n§7Unit value: §f"
               + fmt(v.unitValue, v.currency)
               + "\n§7Source: §f"
               + v.source
               + "\n§7Explanation: §f"
               + v.explanation
         ),
         false
      );
      return 1;
   }

   private static int customsScanCommand(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer target = EntityArgument.getPlayer(c, "player");
      ViceCoreState.Jurisdiction j = resolveJurisdictionOrTell((CommandSourceStack)c.getSource(), StringArgumentType.getString(c, "jurisdiction"));
      if (j == null) {
         return 0;
      }

      TaxAuthorityAddon.CustomsScanResult r = scanInventoryForImport(((CommandSourceStack)c.getSource()).getServer(), target, j.id, "manual customs scan", true);
      target.displayClientMessage(Component.literal(r.message), false);
      if (((CommandSourceStack)c.getSource()).getEntity() != target) {
         ((CommandSourceStack)c.getSource()).sendSuccess(() -> Component.literal(r.message), false);
      }

      return r.allowed ? 1 : 0;
   }

   public static boolean scanBorderGate(ServerPlayer player, String jurisdictionCode, BlockPos gatePos) {
      return scanBorderGate(player, player, jurisdictionCode, gatePos);
   }

   public static boolean scanBorderGate(ServerPlayer documentHolder, ServerPlayer scanner, String jurisdictionCode, BlockPos gatePos) {
      if (documentHolder != null && jurisdictionCode != null) {
         ViceCoreState.Jurisdiction j = ViceJurisdictionService.findJurisdiction(jurisdictionCode);
         if (j == null) {
            return true;
         }

         MinecraftServer server = documentHolder.createCommandSourceStack().getServer();
         String source = "border gate scan at " + gatePos.getX() + "," + gatePos.getY() + "," + gatePos.getZ();
         TaxAuthorityAddon.CustomsScanResult r = scanInventoryForImport(server, documentHolder, j.id, source, true);
         documentHolder.displayClientMessage(Component.literal(r.message), false);
         if (scanner != null && scanner != documentHolder) {
            scanner.displayClientMessage(
               Component.literal(
                  "§7Customs scan charged/assigned to document holder §f" + documentHolder.getName().getString() + "§7, not the scanner.\n" + r.message
               ),
               false
            );
         }

         return r.allowed;
      } else {
         return true;
      }
   }

   public static TaxAuthorityAddon.CustomsRule getImportTaxRule(MinecraftServer server, String jurisdictionRef, String itemId) {
      ViceCoreState.Jurisdiction j = ViceJurisdictionService.findJurisdiction(jurisdictionRef);
      return j == null ? null : getRule(readTaxState(server), j.id, "IMPORT_TAX", normalizeItemId(itemId));
   }

   public static TaxAuthorityAddon.CustomsRule getGoodsTaxRule(MinecraftServer server, String jurisdictionRef, String itemId) {
      ViceCoreState.Jurisdiction j = ViceJurisdictionService.findJurisdiction(jurisdictionRef);
      return j == null ? null : getRule(readTaxState(server), j.id, "GOODS_TAX", normalizeItemId(itemId));
   }

   public static boolean isItemBanned(MinecraftServer server, String jurisdictionRef, String itemId) {
      ViceCoreState.Jurisdiction j = ViceJurisdictionService.findJurisdiction(jurisdictionRef);
      return j == null ? false : getBan(readTaxState(server), j.id, normalizeItemId(itemId), true) != null;
   }

   public static TaxAuthorityAddon.CustomsAssessment calculateCustomsAssessment(
      MinecraftServer server, String jurisdictionRef, String itemId, int quantity, String taxType, String source
   ) {
      ViceCoreState.Jurisdiction j = ViceJurisdictionService.findJurisdiction(jurisdictionRef);
      if (j == null) {
         return null;
      }

      TaxAuthorityAddon.TaxState state = readTaxState(server);
      return calculateCustomsAssessment(server, state, j.id, normalizeItemId(itemId), quantity, taxType, source);
   }

   public static TaxAuthorityAddon.TaxNotice issueCustomsNotice(
      MinecraftServer server, ServerPlayer player, TaxAuthorityAddon.CustomsAssessment assessment, boolean violation
   ) {
      return issueCustomsNotice(server, player, assessment, violation, assessment == null ? "CUSTOMS" : assessment.taxType);
   }

   public static TaxAuthorityAddon.MarketValue getItemMarketValue(MinecraftServer server, String jurisdictionRef, String itemId) {
      ViceCoreState.Jurisdiction j = ViceJurisdictionService.findJurisdiction(jurisdictionRef);
      if (j == null) {
         return new TaxAuthorityAddon.MarketValue(0L, "", "INVALID_JURISDICTION", "Jurisdiction was not found in VICE Core.");
      }

      TaxAuthorityAddon.TaxState state = readTaxState(server);
      return TaxAuthorityAddon.ViceMarketValueService.value(server, state, j.id, normalizeItemId(itemId), 1);
   }

   private static TaxAuthorityAddon.CustomsScanResult scanInventoryForImport(
      MinecraftServer server, ServerPlayer player, String jurisdictionId, String source, boolean notify
   ) {
      TaxAuthorityAddon.TaxState state = readTaxState(server);
      Map<String, Integer> counts = inventoryCounts(player);
      boolean allowed = true;
      int notices = 0;
      long totalDue = 0L;
      StringBuilder msg = new StringBuilder("§bCustoms scan §7").append(source).append("\n");

      for (Entry<String, Integer> e : counts.entrySet()) {
         String item = e.getKey();
         int qty = e.getValue();
         TaxAuthorityAddon.CustomsBan ban = getBan(state, jurisdictionId, item, true);
         if (ban != null) {
            allowed = false;
            msg.append("§cBanned item detected: §f").append(qty).append("x ").append(item).append(" §7(border crossing denied)\n");
            TaxAuthorityAddon.CustomsAssessment a = calculateCustomsAssessment(server, state, jurisdictionId, item, qty, "IMPORT_TAX", source);
            issueCustomsNotice(server, player, a, true, "CUSTOMS_VIOLATION");
            customsAudit(state, "customs.banned.detected", jurisdictionId, item, Map.of("quantity", String.valueOf(qty), "source", source));
            ViceAuditApi.log(
               player.getStringUUID(),
               "vice-tax",
               "customs.banned.detected",
               "item",
               item,
               null,
               "DENY",
               Map.of("jurisdiction", jurisdictionId, "quantity", String.valueOf(qty))
            );
         } else {
            TaxAuthorityAddon.CustomsRule rule = getRule(state, jurisdictionId, "IMPORT_TAX", item);
            if (rule != null) {
               TaxAuthorityAddon.CustomsAssessment a = calculateCustomsAssessment(server, state, jurisdictionId, item, qty, "IMPORT_TAX", source);
               if (a.taxDue > 0L) {
                  TaxAuthorityAddon.TaxNotice n = issueCustomsNotice(server, player, a, false, "IMPORT_TAX");
                  state = readTaxState(server);
                  notices++;
                  totalDue += a.taxDue;
                  msg.append("§eImport tax: §f")
                     .append(item)
                     .append(" §7qty §f")
                     .append(qty)
                     .append(" §7taxable §f")
                     .append(a.taxableQuantity)
                     .append(" §7due §f")
                     .append(fmt(a.taxDue, a.currency))
                     .append(" §7notice §f")
                     .append(n.id)
                     .append("\n");
               }
            }
         }
      }

      customsAudit(
         state,
         "customs.scan.completed",
         jurisdictionId,
         player.getStringUUID(),
         Map.of("source", source, "allowed", String.valueOf(allowed), "notices", String.valueOf(notices))
      );
      writeTaxState(server, state);
      if (notices == 0 && allowed) {
         msg.append("§aNo taxable or banned import items detected.");
      } else if (totalDue > 0L) {
         msg.append("§7Total customs tax assessed: §f").append(fmt(totalDue, jurisdictionCurrency(jurisdictionId)));
      }

      return new TaxAuthorityAddon.CustomsScanResult(allowed, msg.toString());
   }

   private static void scanInventoryAcquisitions(ServerLevel world) {
      for (ServerPlayer player : world.players()) {
         Map<String, Integer> now = inventoryCounts(player);
         Map<String, Integer> before = INVENTORY_SNAPSHOTS.get(player.getUUID());
         INVENTORY_SNAPSHOTS.put(player.getUUID(), new LinkedHashMap<>(now));
         if (before != null) {
            String jurisdictionId = jurisdictionAt(world, player.blockPosition());
            if (jurisdictionId == null || jurisdictionId.isBlank()) {
               jurisdictionId = citizenshipJurisdictionId(world.getServer(), player.getStringUUID());
            }

            if (jurisdictionId != null && !jurisdictionId.isBlank() && isCitizenOfJurisdiction(world.getServer(), player.getStringUUID(), jurisdictionId)) {
               for (Entry<String, Integer> e : now.entrySet()) {
                  int old = before.getOrDefault(e.getKey(), 0);
                  int gained = e.getValue() - old;
                  if (gained > 0) {
                     assessGoodsPickup(world.getServer(), player, jurisdictionId, e.getKey(), gained);
                  }
               }
            }
         }
      }
   }

   private static void assessGoodsPickup(MinecraftServer server, ServerPlayer player, String jurisdictionId, String item, int gained) {
      TaxAuthorityAddon.TaxState state = readTaxState(server);
      TaxAuthorityAddon.CustomsRule rule = getRule(state, jurisdictionId, "GOODS_TAX", item);
      if (rule != null) {
         TaxAuthorityAddon.CustomsAssessment a = calculateCustomsAssessment(server, state, jurisdictionId, item, gained, "GOODS_TAX", "item pickup/acquisition");
         if (a.taxDue > 0L) {
            TaxAuthorityAddon.TaxNotice n = issueCustomsNotice(server, player, a, false, "GOODS_TAX");
            state = readTaxState(server);
            customsAudit(
               state,
               "customs.goods.assessed",
               jurisdictionId,
               item,
               Map.of("player", player.getStringUUID(), "quantity", String.valueOf(gained), "notice", n.id)
            );
            writeTaxState(server, state);
            player.displayClientMessage(
               Component.literal(
                  "§eGoods tax assessed for §f"
                     + gained
                     + "x "
                     + item
                     + "§e: §f"
                     + fmt(a.taxDue, a.currency)
                     + " §7notice §f"
                     + n.id
                     + " §7("
                     + a.valuationSource
                     + ")"
               ),
               false
            );
         }
      }
   }

   private static TaxAuthorityAddon.CustomsAssessment calculateCustomsAssessment(
      MinecraftServer server, TaxAuthorityAddon.TaxState state, String jurisdictionId, String item, int quantity, String taxType, String source
   ) {
      TaxAuthorityAddon.CustomsRule rule = getRule(state, jurisdictionId, taxType, item);
      TaxAuthorityAddon.CustomsAssessment a = new TaxAuthorityAddon.CustomsAssessment();
      a.jurisdictionId = jurisdictionId;
      a.jurisdictionCode = codeForJurisdiction(jurisdictionId);
      a.taxType = taxType;
      a.itemId = item;
      a.quantity = quantity;
      a.source = source;
      a.dutyFreeAmount = rule == null ? 0 : Math.max(0, rule.dutyFreeAmount);
      a.taxableQuantity = Math.max(0, quantity - a.dutyFreeAmount);
      a.rate = rule == null ? 0.0 : rule.rate;
      TaxAuthorityAddon.MarketValue v = TaxAuthorityAddon.ViceMarketValueService.value(server, state, jurisdictionId, item, a.taxableQuantity);
      a.unitMarketValue = v.unitValue;
      a.currency = v.currency;
      a.valuationSource = v.source;
      a.valuationPolicy = policyFor(state, jurisdictionId);
      a.valuationExplanation = v.explanation;
      a.totalTaxableValue = a.unitMarketValue * Math.max(0, a.taxableQuantity);
      a.taxDue = Math.round(a.totalTaxableValue * a.rate);
      return a;
   }

   private static TaxAuthorityAddon.TaxNotice issueCustomsNotice(
      MinecraftServer server, ServerPlayer player, TaxAuthorityAddon.CustomsAssessment a, boolean violation, String reason
   ) {
      TaxAuthorityAddon.TaxState state = readTaxState(server);
      TaxAuthorityAddon.TaxNotice n = new TaxAuthorityAddon.TaxNotice();
      n.id = customsReference(state.notices.keySet());
      n.company = player.getName().getString();
      n.stateCode = a.jurisdictionCode;
      ViceCoreState.Jurisdiction j = ViceCoreState.INSTANCE.jurisdictions.get(a.jurisdictionId);
      n.stateName = j == null ? a.jurisdictionId : j.name;
      n.authorityName = taxAuthorityName(a.jurisdictionId);
      n.treasuryAccount = treasuryFor(a.jurisdictionId);
      n.created = Instant.now().toString();
      n.currency = a.currency;
      n.paymentReference = n.id;
      n.signature = UUID.nameUUIDFromBytes((n.id + player.getStringUUID() + a.itemId + a.taxDue).getBytes()).toString();
      n.customs = true;
      n.customsReason = reason;
      n.playerUuid = player.getStringUUID();
      n.playerName = player.getName().getString();
      n.jurisdictionId = a.jurisdictionId;
      n.itemId = a.itemId;
      n.itemQuantity = a.quantity;
      n.dutyFreeAmount = a.dutyFreeAmount;
      n.taxableQuantity = a.taxableQuantity;
      n.unitMarketValue = a.unitMarketValue;
      n.totalMarketValue = a.totalTaxableValue;
      n.taxRate = a.rate;
      n.valuationSource = a.valuationSource;
      n.valuationPolicy = a.valuationPolicy;
      n.customsSource = a.source;
      n.vatDue = violation ? 0L : a.taxDue;
      n.amountDueAtIssue = violation ? 0L : a.taxDue;
      n.remainingDue = n.amountDueAtIssue;
      n.status = violation ? "VIOLATION" : "OPEN";
      if (!violation && n.treasuryAccount != null && !n.treasuryAccount.isBlank() && a.taxDue > 0L) {
         String card = MoneyState.INSTANCE.expressCard.get(player.getUUID());
         if (card != null
            && MoneyState.INSTANCE
               .payFromCard(
                  player.getUUID(),
                  card,
                  n.treasuryAccount,
                  a.taxDue,
                  "Customs " + reason + " " + n.id,
                  List.of(new MoneyState.ReceiptLine("Customs " + a.itemId, a.taxDue, a.taxableQuantity)),
                  false
               )) {
            n.vatPaid = a.taxDue;
            n.remainingDue = 0L;
            n.status = "PAID";
            player.displayClientMessage(
               Component.literal("§aCustoms tax paid automatically using express card: §f" + fmt(a.taxDue, a.currency) + " §7reference §f" + n.id), false
            );
         }
      }

      state.notices.put(n.id, n);
      ViceNumberRegistry.registerDomainNumber(
         "tax.notice_reference", n.id, player.getStringUUID(), n.id, "vice-tax", Map.of("jurisdiction", a.jurisdictionId, "item", a.itemId, "type", reason)
      );
      ViceDocumentApi.createDocument(
         ViceCoreState.DocumentType.TAX_NOTICE, null, player.getStringUUID(), "Customs Notice " + n.id, n.remainingDue, n.currency, "vice-tax"
      );
      ViceNotificationService.notify(
         "customs.notice.created",
         player.getStringUUID(),
         violation ? "Customs violation" : "Customs tax notice",
         "Customs notice " + n.id + " is " + n.status,
         "vice-tax"
      );
      ViceAuditApi.log(
         player.getStringUUID(),
         "vice-tax",
         "customs.notice.issued",
         "tax_notice",
         n.id,
         null,
         n.status,
         Map.of("jurisdiction", a.jurisdictionId, "item", a.itemId, "taxDue", String.valueOf(a.taxDue))
      );
      customsAudit(state, "customs.notice.issued", a.jurisdictionId, n.id, Map.of("item", a.itemId, "taxDue", String.valueOf(a.taxDue), "status", n.status));
      writeTaxState(server, state);
      if (!"PAID".equalsIgnoreCase(n.status)) {
         ItemStack book = noticeBook(n);
         if (!player.getInventory().add(book)) {
            player.drop(book, false);
         }

         player.displayClientMessage(
            Component.literal(
               "§cCustoms notice printed: §f"
                  + n.id
                  + " §7status §f"
                  + n.status
                  + " §7due §f"
                  + fmt(n.remainingDue, n.currency)
                  + "§7. Pay using the reference shown in the book."
            ),
            false
         );
      }

      return n;
   }

   private static int createTaxAuthority(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
      String name = StringArgumentType.getString(c, "name");
      String type = StringArgumentType.getString(c, "type");
      String code = StringArgumentType.getString(c, "jurisdiction");
      ViceCoreState.Jurisdiction jurisdiction = ViceJurisdictionService.findJurisdiction(code);
      if (jurisdiction == null) {
         p.displayClientMessage(Component.literal(ViceJurisdictionService.unknownCodeMessage(code)), false);
         return 0;
      } else {
         ViceCoreState.Institution authority = ViceAuthorityService.createAuthority(jurisdiction.id, type, name, p.getUUID(), p.getStringUUID(), "vice-tax");
         if (authority == null) {
            p.displayClientMessage(
               Component.literal(
                  "§cCould not create tax authority for §f"
                     + code
                     + "§c. The jurisdiction resolved, but Core refused the authority. Check the authority type and try §f/vice authority create tax <jurisdiction> \"<display name>\"§c."
               ),
               false
            );
            return 0;
         } else {
            p.displayClientMessage(
               Component.literal(
                  "§aTax authority created and assigned: §f"
                     + name
                     + " §7type §f"
                     + authority.metadata.getOrDefault("authorityType", "TAX")
                     + " §7local scope §f"
                     + jurisdiction.name
                     + " §7chain §f"
                     + authority.metadata.getOrDefault("jurisdictionChain", jurisdiction.id)
               ),
               false
            );
            return 1;
         }
      }
   }

   private static void listAuthorities(CommandSourceStack source, String jurisdiction) {
      for (ViceCoreState.Institution authority : jurisdiction == null
         ? ViceAuthorityService.listAll()
         : ViceAuthorityService.listForJurisdictionTree(jurisdiction)) {
         if (authority.capabilities.contains("tax_authority") || "TAX".equalsIgnoreCase(authority.metadata.getOrDefault("authorityType", ""))) {
            source.sendSuccess(
               () -> Component.literal("§e" + authority.id + " §f" + authority.displayName + " §7scope=" + authority.jurisdictionId), false
            );
         }
      }
   }

   private static void scanDroppedBooks(ServerLevel world) {
      for (ServerPlayer player : world.players()) {
         AABB area = player.getBoundingBox().inflate(24.0);

         for (ItemEntity entity : world.getEntitiesOfClass(ItemEntity.class, area, e -> e != null && e.isAlive())) {
            ItemStack stack = entity.getItem();
            if (!stack.isEmpty() && stack.getItem() == Items.WRITTEN_BOOK) {
               BlockPos pos = entity.blockPosition();
               Block block = world.getBlockState(pos).getBlock();
               Block below = world.getBlockState(pos.below()).getBlock();
               if (block == TAX_PROCESSOR || below == TAX_PROCESSOR) {
                  BlockPos processor = block == TAX_PROCESSOR ? pos : pos.below();
                  if (processStack(world.getServer(), world, processor, stack, null)) {
                     stack.shrink(1);
                     if (stack.isEmpty()) {
                        entity.discard();
                     } else {
                        entity.setItem(stack);
                     }
                  }
               }
            }
         }
      }
   }

   private static boolean processStack(MinecraftServer server, ServerLevel world, BlockPos pos, ItemStack stack, ServerPlayer actor) {
      String bookId = receiptBookId(stack);
      if (bookId.isBlank()) {
         if (actor != null) {
            actor.displayClientMessage(Component.literal("§cThat is not a Monetary receipt book."), false);
         }

         return false;
      } else {
         TaxAuthorityAddon.QueueResult q = queueReceiptBook(server, world, pos, bookId);
         if (!q.ok) {
            if (actor != null) {
               actor.displayClientMessage(Component.literal("§cCould not queue receipt book: §f" + q.message), false);
            }

            return false;
         } else {
            if (actor != null) {
               actor.displayClientMessage(
                  Component.literal("§aQueued receipt book §f" + bookId + " §7on this tax processor. Use §f/tax process §7when ready."), false
               );
            }

            return true;
         }
      }
   }

   private static TaxAuthorityAddon.QueueResult queueReceiptBook(MinecraftServer server, ServerLevel world, BlockPos pos, String bookId) {
      if (ViceEconomyApi.getReceiptBook(bookId) == null) {
         return TaxAuthorityAddon.QueueResult.fail("unknown electronic receipt book " + bookId);
      }

      TaxAuthorityAddon.TaxState state = readTaxState(server);
      String key = processorKey(world, pos);
      TaxAuthorityAddon.ProcessorQueue queue = state.processors.get(key);
      if (queue == null) {
         queue = new TaxAuthorityAddon.ProcessorQueue();
         queue.world = world.dimension().identifier().toString();
         queue.x = pos.getX();
         queue.y = pos.getY();
         queue.z = pos.getZ();
         state.processors.put(key, queue);
      }

      if (!queue.bookIds.contains(bookId)) {
         queue.bookIds.add(bookId);
      }

      writeTaxState(server, state);
      return TaxAuthorityAddon.QueueResult.success();
   }

   private static int showNearestQueue(CommandSourceStack source) throws CommandSyntaxException {
      ServerPlayer p = source.getPlayerOrException();
      TaxAuthorityAddon.ProcessorTarget target = nearestProcessor(source.getLevel(), p.blockPosition(), 8);
      if (target == null) {
         p.displayClientMessage(Component.literal("§cNo tax processor nearby."), false);
         return 0;
      } else {
         TaxAuthorityAddon.TaxState state = readTaxState(source.getServer());
         TaxAuthorityAddon.ProcessorQueue q = state.processors.get(processorKey(source.getLevel(), target.pos));
         if (q != null && !q.bookIds.isEmpty()) {
            p.displayClientMessage(Component.literal("§bQueued receipt books on nearest processor: §f" + String.join(", ", q.bookIds)), false);
            return 1;
         } else {
            p.displayClientMessage(Component.literal("§7Nearest tax processor queue is empty."), false);
            return 1;
         }
      }
   }

   private static int processNearestProcessor(CommandSourceStack source) throws CommandSyntaxException {
      ServerPlayer p = source.getPlayerOrException();
      if (!isAdmin(source)) {
         p.displayClientMessage(Component.literal("§cOnly authorized tax authority users can run tax processing."), false);
         return 0;
      }

      ServerLevel world = source.getLevel();
      TaxAuthorityAddon.ProcessorTarget target = nearestProcessor(world, p.blockPosition(), 8);
      if (target == null) {
         p.displayClientMessage(Component.literal("§cNo tax processor nearby."), false);
         return 0;
      }

      TaxAuthorityAddon.TaxState state = readTaxState(source.getServer());
      String key = processorKey(world, target.pos);
      TaxAuthorityAddon.ProcessorQueue q = state.processors.get(key);
      if (q != null && !q.bookIds.isEmpty()) {
         List<String> booksToProcess = new ArrayList<>(q.bookIds);
         TaxAuthorityAddon.ProcessResult r = processReceiptBooks(source.getServer(), booksToProcess);
         if (!r.ok) {
            p.displayClientMessage(Component.literal("§cTax processing failed: §f" + r.message), false);
            return 0;
         }

         TaxAuthorityAddon.TaxState savedState = readTaxState(source.getServer());
         TaxAuthorityAddon.ProcessorQueue savedQueue = savedState.processors.get(key);
         if (savedQueue != null) {
            savedQueue.bookIds.clear();
         }

         writeTaxState(source.getServer(), savedState);
         ItemStack notice = noticeBook(r.notice);
         if (!p.getInventory().add(notice)) {
            p.drop(notice, false);
         }

         p.displayClientMessage(Component.literal("§aTax notice issued: §f" + r.notice.id + " §7(" + r.notice.status + ")"), false);
         return 1;
      } else {
         p.displayClientMessage(Component.literal("§7This tax processor has no queued receipt books."), false);
         return 1;
      }
   }

   private static TaxAuthorityAddon.ProcessorTarget nearestProcessor(ServerLevel world, BlockPos center, int radius) {
      BlockPos best = null;
      double bestDist = Double.MAX_VALUE;

      for (BlockPos p : BlockPos.betweenClosed(center.offset(-radius, -radius, -radius), center.offset(radius, radius, radius))) {
         if (world.getBlockState(p).getBlock() == TAX_PROCESSOR) {
            double d = p.distSqr(center);
            if (d < bestDist) {
               bestDist = d;
               best = p.immutable();
            }
         }
      }

      return best == null ? null : new TaxAuthorityAddon.ProcessorTarget(best);
   }

   private static String processorKey(ServerLevel world, BlockPos pos) {
      return world.dimension().identifier().toString() + ":" + pos.getX() + "," + pos.getY() + "," + pos.getZ();
   }

   private static TaxAuthorityAddon.ProcessResult processReceiptBooks(MinecraftServer server, List<String> bookIds) {
      if (bookIds != null && !bookIds.isEmpty()) {
         String company = "";
         String merchantAccount = "";
         List<String> allReceiptIds = new ArrayList<>();

         for (String bookId : bookIds) {
            MoneyState.ReceiptBook rb = ViceEconomyApi.getReceiptBook(bookId);
            if (rb == null) {
               return TaxAuthorityAddon.ProcessResult.fail("unknown electronic receipt book " + bookId);
            }

            String c = rb.company;
            if (company.isBlank()) {
               company = c;
            } else if (!company.equalsIgnoreCase(c)) {
               return TaxAuthorityAddon.ProcessResult.fail("all queued receipt books must belong to the same company");
            }

            if (rb.receipts == null || rb.receipts.isEmpty()) {
               return TaxAuthorityAddon.ProcessResult.fail("receipt book " + bookId + " has no receipts");
            }

            allReceiptIds.addAll(rb.receipts);
            if (merchantAccount.isBlank()) {
               merchantAccount = firstMerchantAccount(rb.receipts);
            }
         }

         if (merchantAccount.isBlank()) {
            merchantAccount = companyDefaultAccount(company);
         }

         String prefix = accountPrefix(merchantAccount);
         TaxAuthorityAddon.IdentityTaxAuthority authority = findTaxAuthority(server, prefix);
         if (authority == null) {
            return TaxAuthorityAddon.ProcessResult.fail("no VICE Identity authority with type Taxation for account prefix/state " + prefix);
         }

         String treasury = authority.treasuryAccount == null ? "" : authority.treasuryAccount;
         if (treasury.isBlank()) {
            return TaxAuthorityAddon.ProcessResult.fail("state treasury account is not set for " + authority.stateName);
         }

         long due = 0L;
         long alreadyRouted = 0L;

         for (String receiptId : allReceiptIds) {
            MoneyState.Receipt r = ViceEconomyApi.getReceipt(receiptId);
            if (r != null) {
               long vat = r.vat;
               due += vat;
               if (r.vatRouted && treasury.equalsIgnoreCase(r.vatTreasuryAccount)) {
                  alreadyRouted += vat;
               }
            }
         }

         long manualPaid = ViceEconomyApi.paymentsToTreasury(treasury, company, bookIds, "");
         long paid = alreadyRouted + manualPaid;
         long balance = due - paid;
         String status = balance > 0L ? "OPEN" : "SETTLED";
         TaxAuthorityAddon.TaxState state = readTaxState(server);
         TaxAuthorityAddon.TaxNotice n = new TaxAuthorityAddon.TaxNotice();
         n.id = ViceNumberRegistry.nextReference("TAX", state.notices.keySet());
         n.bookId = bookIds.get(0);
         n.bookIds = new ArrayList<>(bookIds);
         n.company = company;
         n.stateCode = authority.stateCode;
         n.stateName = authority.stateName;
         n.authorityName = authority.authorityName;
         n.treasuryAccount = treasury;
         n.created = Instant.now().toString();
         n.vatDue = due;
         n.assessedVatPaid = paid;
         n.assessedRemainingDue = Math.max(0L, balance);
         n.amountDueAtIssue = n.assessedRemainingDue;
         n.assessedRefundDue = Math.max(0L, -balance);
         n.vatPaid = paid;
         n.remainingDue = n.assessedRemainingDue;
         n.refundDue = n.assessedRefundDue;
         n.status = status;
         n.currency = currencyForAccount(merchantAccount);
         n.signature = UUID.nameUUIDFromBytes((n.id + bookIds + company + due + paid + authority.authorityName).getBytes()).toString();
         n.paymentReference = n.id;
         state.notices.put(n.id, n);
         ViceNumberRegistry.registerDomainNumber(
            "tax.notice_reference", n.id, company, n.id, "vice-tax", Map.of("state", n.stateCode, "authority", n.authorityName)
         );
         ViceDocumentApi.createDocument(ViceCoreState.DocumentType.TAX_NOTICE, null, company, "Tax Notice " + n.id, n.remainingDue, n.currency, "vice-tax");
         ViceNotificationService.notify("tax.notice.created", company, "Tax notice issued", "Tax notice " + n.id + " is " + n.status, "vice-tax");
         ViceAuditApi.log(
            "system", "vice-tax", "tax.notice.create", "tax_notice", n.id, null, n.status, Map.of("company", company, "vatDue", String.valueOf(due))
         );
         writeTaxState(server, state);
         return TaxAuthorityAddon.ProcessResult.ok(n);
      } else {
         return TaxAuthorityAddon.ProcessResult.fail("no queued receipt books");
      }
   }

   private static CompletableFuture<Suggestions> suggestJurisdictions(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder) {
      ViceJurisdictionService.refs().forEach(builder::suggest);
      return builder.buildFuture();
   }

   private static CompletableFuture<Suggestions> suggestItems(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder) {
      BuiltInRegistries.ITEM.keySet().forEach(id -> builder.suggest(id.toString()));
      return builder.buildFuture();
   }

   private static CompletableFuture<Suggestions> suggestTaxedItems(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder) {
      try {
         TaxAuthorityAddon.TaxState st = readTaxState(((CommandSourceStack)ctx.getSource()).getServer());
         st.customsRules.values().stream().map(r -> r.itemId).distinct().forEach(builder::suggest);
      } catch (Exception var3) {
      }

      return builder.buildFuture();
   }

   private static CompletableFuture<Suggestions> suggestBannedItems(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder) {
      try {
         TaxAuthorityAddon.TaxState st = readTaxState(((CommandSourceStack)ctx.getSource()).getServer());
         st.customsBans.values().stream().map(r -> r.itemId).distinct().forEach(builder::suggest);
      } catch (Exception var3) {
      }

      return builder.buildFuture();
   }

   private static int checkNotice(CommandSourceStack source, String id) throws CommandSyntaxException {
      ServerPlayer p = source.getPlayerOrException();
      TaxAuthorityAddon.TaxState ts = readTaxState(source.getServer());
      TaxAuthorityAddon.TaxNotice n = ts.notices.get(id);
      if (n == null) {
         p.displayClientMessage(Component.literal("§cUnknown tax notice."), false);
         return 0;
      } else {
         reconcileNotice(source.getServer(), ts, n);
         writeTaxState(source.getServer(), ts);
         p.displayClientMessage(
            Component.literal(
               "§bNotice §f"
                  + n.id
                  + " §7status §f"
                  + n.status
                  + " §7paid §f"
                  + fmt(n.vatPaid, n.currency)
                  + " §7remaining §f"
                  + fmt(n.remainingDue, n.currency)
                  + " §7refund §f"
                  + fmt(n.refundDue, n.currency)
            ),
            false
         );
         return 1;
      }
   }

   private static void reconcileAllNotices(MinecraftServer server, TaxAuthorityAddon.TaxState ts) {
      if (ts != null && ts.notices != null && !ts.notices.isEmpty()) {
         boolean changed = false;

         for (TaxAuthorityAddon.TaxNotice n : ts.notices.values()) {
            changed |= reconcileNotice(server, ts, n);
         }

         if (changed) {
            writeTaxState(server, ts);
         }
      }
   }

   private static boolean reconcileNotice(MinecraftServer server, TaxAuthorityAddon.TaxState ts, TaxAuthorityAddon.TaxNotice n) {
      if (n == null || n.treasuryAccount == null || n.treasuryAccount.isBlank() || n.id == null || n.id.isBlank()) {
         return false;
      }

      if ("VIOLATION".equalsIgnoreCase(n.status)) {
         return false;
      }

      long dueAtIssue = n.amountDueAtIssue > 0L ? n.amountDueAtIssue : n.assessedRemainingDue;
      if (dueAtIssue <= 0L && n.vatDue > n.assessedVatPaid) {
         dueAtIssue = n.vatDue - n.assessedVatPaid;
      }

      if (dueAtIssue <= 0L) {
         return false;
      }

      long paidAfterNotice = ViceEconomyApi.paymentsToTreasury(n.treasuryAccount, n.company, List.of(), n.id);
      long balance = dueAtIssue - paidAfterNotice;
      long newVatPaid = n.assessedVatPaid + Math.min(Math.max(0L, paidAfterNotice), dueAtIssue);
      long newRemaining = Math.max(0L, balance);
      long newRefund = Math.max(0L, -balance);
      String newStatus = balance > 0L ? "OPEN" : "PAID";
      boolean changed = n.vatPaid != newVatPaid || n.remainingDue != newRemaining || n.refundDue != newRefund || !newStatus.equals(n.status);
      n.vatPaid = newVatPaid;
      n.remainingDue = newRemaining;
      n.refundDue = newRefund;
      n.status = newStatus;
      if (changed) {
         ViceAuditApi.log(
            "system",
            "vice-tax",
            "tax.notice.reconcile",
            "tax_notice",
            n.id,
            null,
            n.status,
            Map.of("paidAfterNotice", String.valueOf(paidAfterNotice), "remaining", String.valueOf(n.remainingDue))
         );
         customsAudit(
            ts,
            "tax.notice.reconcile",
            n.jurisdictionId == null ? n.stateCode : n.jurisdictionId,
            n.id,
            Map.of("paidAfterNotice", String.valueOf(paidAfterNotice), "status", n.status)
         );
      }

      return changed;
   }

   private static int showNotice(CommandSourceStack source, String id) throws CommandSyntaxException {
      ServerPlayer p = source.getPlayerOrException();
      TaxAuthorityAddon.TaxState ts = readTaxState(source.getServer());
      TaxAuthorityAddon.TaxNotice n = ts.notices.get(id);
      if (n == null) {
         p.displayClientMessage(Component.literal("§cUnknown tax notice."), false);
         return 0;
      }

      if (reconcileNotice(source.getServer(), ts, n)) {
         writeTaxState(source.getServer(), ts);
      }

      p.displayClientMessage(Component.literal(noticeText(n)), false);
      return 1;
   }

   private static int listNotices(CommandSourceStack source) throws CommandSyntaxException {
      ServerPlayer p = source.getPlayerOrException();
      TaxAuthorityAddon.TaxState ts = readTaxState(source.getServer());
      reconcileAllNotices(source.getServer(), ts);
      if (ts.notices.isEmpty()) {
         p.displayClientMessage(Component.literal("§7No tax notices."), false);
         return 1;
      }

      for (TaxAuthorityAddon.TaxNotice n : ts.notices.values()) {
         p.displayClientMessage(
            Component.literal(
               "§b"
                  + n.id
                  + " §7"
                  + n.company
                  + " §f"
                  + n.status
                  + " §7book §f"
                  + n.bookId
                  + " §7due §f"
                  + fmt(n.remainingDue, n.currency)
                  + " §7refund §f"
                  + fmt(n.refundDue, n.currency)
            ),
            false
         );
      }

      return 1;
   }

   private static int printNotice(CommandSourceStack source, String id) throws CommandSyntaxException {
      ServerPlayer p = source.getPlayerOrException();
      TaxAuthorityAddon.TaxState ts = readTaxState(source.getServer());
      TaxAuthorityAddon.TaxNotice n = ts.notices.get(id);
      if (n == null) {
         p.displayClientMessage(Component.literal("§cUnknown tax notice."), false);
         return 0;
      }

      if (reconcileNotice(source.getServer(), ts, n)) {
         writeTaxState(source.getServer(), ts);
      }

      ItemStack book = noticeBook(n);
      if (!p.getInventory().add(book)) {
         p.drop(book, false);
      }

      p.displayClientMessage(Component.literal("§aPrinted tax notice §f" + n.id), false);
      return 1;
   }

   private static String receiptBookId(ItemStack stack) {
      if (stack != null && stack.getItem() == Items.WRITTEN_BOOK) {
         WrittenBookContent c = (WrittenBookContent)stack.get(DataComponents.WRITTEN_BOOK_CONTENT);
         if (c != null && c.title() != null) {
            String title = String.valueOf(c.title().raw());
            if (title.startsWith("Receipt Book ")) {
               return title.substring("Receipt Book ".length()).trim();
            } else {
               return title.startsWith("Tax Notice ") ? "" : "";
            }
         } else {
            return "";
         }
      } else {
         return "";
      }
   }

   private static ItemStack noticeBook(TaxAuthorityAddon.TaxNotice n) {
      ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
      if (n.customs) {
         List<Filterable<Component>> pages = List.of(
            Filterable.passThrough(
               Component.literal(
                  "Customs Notice\nNotice: "
                     + n.id
                     + "\nPlayer: "
                     + n.playerName
                     + "\nJurisdiction: "
                     + n.stateName
                     + " ("
                     + n.stateCode
                     + ")\nReason: "
                     + n.customsReason
               )
            ),
            Filterable.passThrough(
               Component.literal(
                  "Item Assessment\nItem: "
                     + n.itemId
                     + "\nQuantity: "
                     + n.itemQuantity
                     + "\nDuty-free: "
                     + n.dutyFreeAmount
                     + "\nTaxable qty: "
                     + n.taxableQuantity
                     + "\nSource: "
                     + n.customsSource
               )
            ),
            Filterable.passThrough(
               Component.literal(
                  "Valuation\nUnit value: "
                     + fmt(n.unitMarketValue, n.currency)
                     + "\nTotal taxable value: "
                     + fmt(n.totalMarketValue, n.currency)
                     + "\nSource: "
                     + n.valuationSource
                     + "\nPolicy: "
                     + n.valuationPolicy
                     + "\nTax rate: "
                     + n.taxRate * 100.0
                     + "%"
               )
            ),
            Filterable.passThrough(
               Component.literal(
                  "Payment\nDue: "
                     + fmt(n.remainingDue, n.currency)
                     + "\nStatus: "
                     + n.status
                     + "\nTreasury:\n"
                     + n.treasuryAccount
                     + "\nReference:\n"
                     + n.paymentReference
               )
            )
         );
         book.set(
            DataComponents.WRITTEN_BOOK_CONTENT,
            new WrittenBookContent(
               Filterable.passThrough("Customs Notice " + n.id),
               n.authorityName != null && !n.authorityName.isBlank() ? n.authorityName : "VICE Customs",
               0,
               pages,
               true
            )
         );
         return book;
      } else {
         List<Filterable<Component>> pages = List.of(
            Filterable.passThrough(
               Component.literal(
                  "Tax Notice\nNotice: "
                     + n.id
                     + "\nReceipt Books: "
                     + String.join(", ", noticeBookIds(n))
                     + "\nCompany: "
                     + n.company
                     + "\nState: "
                     + n.stateName
                     + " ("
                     + n.stateCode
                     + ")"
               )
            ),
            Filterable.passThrough(
               Component.literal("Authority\n" + n.authorityName + "\nAuthority Type: Taxation\nCreated: " + n.created + "\nSignature: " + n.signature)
            ),
            Filterable.passThrough(
               Component.literal(
                  "Assessment\nVAT due: "
                     + fmt(n.vatDue, n.currency)
                     + "\nVAT paid: "
                     + fmt(n.vatPaid, n.currency)
                     + "\nStill to pay: "
                     + fmt(n.remainingDue, n.currency)
                     + "\nRefund due: "
                     + fmt(n.refundDue, n.currency)
                     + "\nStatus: "
                     + n.status
               )
            ),
            Filterable.passThrough(
               Component.literal(
                  "Payment Instructions\nTreasury account:\n"
                     + n.treasuryAccount
                     + "\nReference:\n"
                     + n.paymentReference
                     + "\nUse /transfer with this reference."
               )
            )
         );
         book.set(
            DataComponents.WRITTEN_BOOK_CONTENT,
            new WrittenBookContent(
               Filterable.passThrough("Tax Notice " + n.id),
               n.authorityName != null && !n.authorityName.isBlank() ? n.authorityName : "VICE Tax",
               0,
               pages,
               true
            )
         );
         return book;
      }
   }

   private static String noticeText(TaxAuthorityAddon.TaxNotice n) {
      return n.customs
         ? "§bCustoms Notice §f"
            + n.id
            + "\n§7Authority: §f"
            + n.authorityName
            + "\n§7Player: §f"
            + n.playerName
            + "\n§7Jurisdiction: §f"
            + n.stateName
            + " ("
            + n.stateCode
            + ")\n§7Reason: §f"
            + n.customsReason
            + "\n§7Source: §f"
            + n.customsSource
            + "\n§7Item: §f"
            + n.itemId
            + "\n§7Quantity: §f"
            + n.itemQuantity
            + " §7Duty-free: §f"
            + n.dutyFreeAmount
            + " §7Taxable: §f"
            + n.taxableQuantity
            + "\n§7Unit market value: §f"
            + fmt(n.unitMarketValue, n.currency)
            + " §7("
            + n.valuationSource
            + ", "
            + n.valuationPolicy
            + ")\n§7Total taxable value: §f"
            + fmt(n.totalMarketValue, n.currency)
            + "\n§7Tax rate: §f"
            + n.taxRate * 100.0
            + "%\n§7Due: §f"
            + fmt(n.remainingDue, n.currency)
            + "\n§7Treasury: §f"
            + n.treasuryAccount
            + "\n§7Reference: §f"
            + n.paymentReference
         : "§bTax Notice §f"
            + n.id
            + "\n§7Authority: §f"
            + n.authorityName
            + "\n§7Company: §f"
            + n.company
            + "\n§7Receipt book: §f"
            + n.bookId
            + "\n§7VAT due: §f"
            + fmt(n.vatDue, n.currency)
            + "\n§7VAT paid: §f"
            + fmt(n.vatPaid, n.currency)
            + "\n§7Still to pay: §f"
            + fmt(n.remainingDue, n.currency)
            + "\n§7Refund due: §f"
            + fmt(n.refundDue, n.currency)
            + "\n§7Treasury: §f"
            + n.treasuryAccount
            + "\n§7Reference: §f"
            + n.paymentReference;
   }

   private static TaxAuthorityAddon.IdentityTaxAuthority findTaxAuthority(MinecraftServer server, String prefix) {
      ViceCoreState.Jurisdiction coreJurisdiction = ViceJurisdictionService.jurisdictionByCode(prefix);
      if (coreJurisdiction != null) {
         for (ViceCoreState.Institution authority : ViceAuthorityService.listForJurisdictionTree(coreJurisdiction.id)) {
            if ("TAX".equalsIgnoreCase(authority.metadata.getOrDefault("authorityType", "")) || authority.capabilities.contains("tax_authority")) {
               TaxAuthorityAddon.IdentityTaxAuthority out = new TaxAuthorityAddon.IdentityTaxAuthority();
               out.stateCode = prefix.toUpperCase(Locale.ROOT);
               out.stateName = coreJurisdiction.name;
               out.authorityName = authority.displayName;
               out.treasuryAccount = coreJurisdiction.metadata == null ? "" : coreJurisdiction.metadata.getOrDefault("treasuryAccount", "");
               return out;
            }
         }
      }

      JsonObject id = readJson(identityPath(server));
      JsonObject states = id == null ? null : obj(id, "states");
      if (states == null) {
         return null;
      }

      for (Entry<String, JsonElement> e : states.entrySet()) {
         JsonObject s = e.getValue().getAsJsonObject();
         String code = str(s, "code");
         if (code.isBlank()) {
            code = e.getKey();
         }

         if (code.equalsIgnoreCase(prefix)) {
            JsonObject authorities = obj(s, "authorities");
            if (authorities != null) {
               for (Entry<String, JsonElement> ae : authorities.entrySet()) {
                  JsonObject a = ae.getValue().getAsJsonObject();
                  if ("Taxation".equalsIgnoreCase(str(a, "type"))) {
                     TaxAuthorityAddon.IdentityTaxAuthority out = new TaxAuthorityAddon.IdentityTaxAuthority();
                     out.stateCode = code.toUpperCase(Locale.ROOT);
                     out.stateName = str(s, "name");
                     out.authorityName = str(a, "name");
                     out.treasuryAccount = str(s, "treasuryAccount");
                     return out;
                  }
               }
            }
         }
      }

      return null;
   }

   private static String firstMerchantAccount(List<String> ids) {
      if (ids == null) {
         return "";
      }

      for (String id : ids) {
         MoneyState.Receipt r = ViceEconomyApi.getReceipt(id);
         if (r != null && r.merchantAccount != null && !r.merchantAccount.isBlank()) {
            return r.merchantAccount;
         }
      }

      return "";
   }

   private static String companyDefaultAccount(String name) {
      MoneyState.Company c = ViceEconomyApi.getCompany(name);
      if (c == null) {
         return "";
      }

      String d = c.defaultAccount;
      return d != null && !d.isBlank() ? d : (c.account == null ? "" : c.account);
   }

   private static String accountPrefix(String account) {
      String s = account == null ? "" : account.trim();
      return s.length() < 2 ? "" : s.substring(0, 2).toUpperCase(Locale.ROOT);
   }

   private static String currencyForAccount(String id) {
      MoneyState.Account a = ViceEconomyApi.getAccountByNumber(id);
      String c = a == null ? "" : a.currency;
      return c != null && !c.isBlank() ? c : "DIN";
   }

   private static List<String> noticeBookIds(TaxAuthorityAddon.TaxNotice n) {
      if (n == null) {
         return List.of();
      } else if (n.bookIds != null && !n.bookIds.isEmpty()) {
         return n.bookIds;
      } else {
         return n.bookId != null && !n.bookId.isBlank() ? List.of(n.bookId) : List.of();
      }
   }

   private static Path identityPath(MinecraftServer s) {
      return ViceWorldStorage.file(s, "vice-identity", "state.json");
   }

   private static Path taxPath(MinecraftServer s) {
      return ViceWorldStorage.file(s, "vice-tax", "state.json");
   }

   private static JsonObject readJson(Path p) {
      try (Reader r = Files.newBufferedReader(p)) {
         JsonElement e = JsonParser.parseReader(r);
         return e != null && e.isJsonObject() ? e.getAsJsonObject() : null;
      } catch (Exception ex) {
         return null;
      }
   }

   private static TaxAuthorityAddon.TaxState readTaxState(MinecraftServer s) {
      TaxAuthorityAddon.TaxState st = ViceAtomicStorage.readJson(taxPath(s), TaxAuthorityAddon.TaxState.class, new TaxAuthorityAddon.TaxState(), "VICE Tax");
      ensureTaxState(st);
      return st;
   }

   private static void ensureTaxState(TaxAuthorityAddon.TaxState st) {
      if (st.notices == null) {
         st.notices = new LinkedHashMap<>();
      }

      if (st.processors == null) {
         st.processors = new LinkedHashMap<>();
      }

      if (st.customsRules == null) {
         st.customsRules = new LinkedHashMap<>();
      }

      if (st.customsBans == null) {
         st.customsBans = new LinkedHashMap<>();
      }

      if (st.customsValues == null) {
         st.customsValues = new LinkedHashMap<>();
      }

      if (st.valuationPolicies == null) {
         st.valuationPolicies = new LinkedHashMap<>();
      }

      if (st.customsAudit == null) {
         st.customsAudit = new ArrayList<>();
      }
   }

   private static void writeTaxState(MinecraftServer s, TaxAuthorityAddon.TaxState st) {
      ensureTaxState(st);
      st.schemaVersion = 4;
      ViceAtomicStorage.writeJson(taxPath(s), st, "VICE Tax");
   }

   private static JsonObject obj(JsonObject o, String key) {
      return o != null && o.has(key) && o.get(key).isJsonObject() ? o.getAsJsonObject(key) : null;
   }

   private static JsonArray arr(JsonObject o, String key) {
      return o != null && o.has(key) && o.get(key).isJsonArray() ? o.getAsJsonArray(key) : null;
   }

   private static String str(JsonObject o, String key) {
      return o != null && o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsString() : "";
   }

   private static long lng(JsonObject o, String key) {
      try {
         return o != null && o.has(key) ? o.get(key).getAsLong() : 0L;
      } catch (Exception e) {
         return 0L;
      }
   }

   private static boolean bool(JsonObject o, String key) {
      try {
         return o != null && o.has(key) && o.get(key).getAsBoolean();
      } catch (Exception e) {
         return false;
      }
   }

   private static ViceCoreState.Jurisdiction resolveJurisdictionOrTell(ServerPlayer p, String ref) {
      return resolveJurisdictionOrTell(p.createCommandSourceStack(), ref);
   }

   private static ViceCoreState.Jurisdiction resolveJurisdictionOrTell(CommandSourceStack source, String ref) {
      ViceCoreState.Jurisdiction j = ViceJurisdictionService.findJurisdiction(ref);
      if (j == null) {
         source.sendSuccess(() -> Component.literal(ViceJurisdictionService.unknownCodeMessage(ref)), false);
      }

      return j;
   }

   private static String safe(String s) {
      return s == null ? "" : s;
   }

   private static String normalizeItemId(String item) {
      if (item == null) {
         return "";
      }

      String s = item.trim().toLowerCase(Locale.ROOT);
      return s.contains(":") ? s : "minecraft:" + s;
   }

   private static boolean validItem(String item) {
      try {
         return BuiltInRegistries.ITEM.getOptional(Identifier.parse(item)).isPresent();
      } catch (Exception e) {
         return false;
      }
   }

   private static double normalizeRate(double r) {
      return r > 1.0 ? r / 100.0 : r;
   }

   private static String ruleKey(String jurisdictionId, String taxType, String item) {
      return jurisdictionId + "|" + taxType + "|" + normalizeItemId(item);
   }

   private static String banKey(String jurisdictionId, String scope, String item) {
      return jurisdictionId + "|" + scope + "|" + normalizeItemId(item);
   }

   private static String valueKey(String jurisdictionId, String item) {
      return jurisdictionId + "|" + normalizeItemId(item);
   }

   private static TaxAuthorityAddon.CustomsRule getRule(TaxAuthorityAddon.TaxState state, String jurisdictionId, String taxType, String item) {
      return state.customsRules.get(ruleKey(jurisdictionId, taxType, item));
   }

   private static TaxAuthorityAddon.CustomsBan getBan(TaxAuthorityAddon.TaxState state, String jurisdictionId, String item, boolean importing) {
      TaxAuthorityAddon.CustomsBan b = state.customsBans.get(banKey(jurisdictionId, "ANY", item));
      if (b != null) {
         return b;
      } else {
         return importing ? state.customsBans.get(banKey(jurisdictionId, "IMPORT", item)) : null;
      }
   }

   private static String policyFor(TaxAuthorityAddon.TaxState state, String jurisdictionId) {
      String p = state.valuationPolicies.get(jurisdictionId);
      return p != null && !p.isBlank() ? p : "MARKET_FIRST";
   }

   private static String codeForJurisdiction(String jurisdictionId) {
      ViceCoreState.Jurisdiction j = ViceCoreState.INSTANCE.jurisdictions.get(jurisdictionId);
      return j == null ? jurisdictionId : (j.code != null && !j.code.isBlank() ? j.code : j.id);
   }

   private static String treasuryFor(String jurisdictionId) {
      String t = ViceJurisdictionService.getTreasuryAccount(jurisdictionId);
      if (t != null && !t.isBlank()) {
         return t;
      }

      ViceCoreState.ResolveResult r = ViceJurisdictionService.resolveTreasuryAccountForJurisdiction(jurisdictionId);
      return r != null && r.success ? r.resolvedValue : "";
   }

   private static String jurisdictionCurrency(String jurisdictionId) {
      String t = treasuryFor(jurisdictionId);
      MoneyState.Account a = ViceEconomyApi.getAccountByNumber(t);
      return a != null && a.currency != null && !a.currency.isBlank() ? a.currency : "DIN";
   }

   private static String taxAuthorityName(String jurisdictionId) {
      ViceCoreState.ResolveResult r = ViceJurisdictionService.resolveAuthorityForJurisdiction(jurisdictionId, "TAX");
      if (r != null && r.success) {
         ViceCoreState.Institution inst = ViceCoreState.INSTANCE.institutions.get(r.resolvedValue);
         return inst == null ? r.resolvedValue : inst.displayName;
      } else {
         return "VICE Customs";
      }
   }

   private static String jurisdictionAt(ServerLevel world, BlockPos pos) {
      try {
         ViceLocationApi.ViceLocationInfo info = ViceLocationApi.getLocationAt(world, pos);
         return info != null && info.jurisdiction() != null ? info.jurisdiction().id : "";
      } catch (Throwable t) {
         return "";
      }
   }

   private static String topStateCode(String jurisdictionId) {
      for (ViceCoreState.Jurisdiction j = ViceCoreState.INSTANCE.jurisdictions.get(jurisdictionId);
         j != null;
         j = j.parentJurisdictionId == null ? null : ViceCoreState.INSTANCE.jurisdictions.get(j.parentJurisdictionId)
      ) {
         if ("STATE".equalsIgnoreCase(j.type)) {
            return j.code == null ? j.id : j.code;
         }
      }

      return codeForJurisdiction(jurisdictionId);
   }

   private static String citizenshipJurisdictionId(MinecraftServer server, String playerUuid) {
      String state = firstCitizenState(server, playerUuid);
      if (state.isBlank()) {
         return "";
      }

      ViceCoreState.Jurisdiction j = ViceJurisdictionService.jurisdictionByCode(state);
      return j == null ? "" : j.id;
   }

   private static boolean isCitizenOfJurisdiction(MinecraftServer server, String playerUuid, String jurisdictionId) {
      String state = firstCitizenState(server, playerUuid);
      return !state.isBlank() && state.equalsIgnoreCase(topStateCode(jurisdictionId));
   }

   private static String firstCitizenState(MinecraftServer server, String playerUuid) {
      JsonObject id = readJson(identityPath(server));
      JsonObject docs = obj(id, "documents");
      if (docs == null) {
         return "";
      }

      for (Entry<String, JsonElement> e : docs.entrySet()) {
         if (e.getValue().isJsonObject()) {
            JsonObject d = e.getValue().getAsJsonObject();
            if (playerUuid.equals(str(d, "uuid")) && !bool(d, "revoked")) {
               String type = str(d, "type");
               if ("PASSPORT".equalsIgnoreCase(type) || "ID".equalsIgnoreCase(type)) {
                  String state = str(d, "state");
                  if (!state.isBlank()) {
                     return state.toUpperCase(Locale.ROOT);
                  }
               }
            }
         }
      }

      return "";
   }

   private static Map<String, Integer> inventoryCounts(ServerPlayer p) {
      Map<String, Integer> out = new LinkedHashMap<>();

      for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
         ItemStack stack = p.getInventory().getItem(i);
         if (stack != null && !stack.isEmpty()) {
            String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            out.merge(id, stack.getCount(), Integer::sum);
         }
      }

      return out;
   }

   private static String customsReference(Set<String> existing) {
      String chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
      Random r = new Random();

      for (int tries = 0; tries < 1000; tries++) {
         String id = ""
            + chars.charAt(r.nextInt(chars.length()))
            + chars.charAt(r.nextInt(chars.length()))
            + chars.charAt(r.nextInt(chars.length()))
            + r.nextInt(10)
            + "-"
            + chars.charAt(r.nextInt(chars.length()))
            + r.nextInt(10)
            + chars.charAt(r.nextInt(chars.length()))
            + r.nextInt(10)
            + "-"
            + chars.charAt(r.nextInt(chars.length()))
            + chars.charAt(r.nextInt(chars.length()))
            + r.nextInt(10)
            + chars.charAt(r.nextInt(chars.length()));
         if (existing == null || !existing.contains(id)) {
            return id;
         }
      }

      return ViceNumberRegistry.nextReference("CTM", existing);
   }

   private static void customsAudit(TaxAuthorityAddon.TaxState state, String action, String jurisdictionId, String target, Map<String, String> details) {
      TaxAuthorityAddon.CustomsAuditEntry e = new TaxAuthorityAddon.CustomsAuditEntry();
      e.id = UUID.randomUUID().toString();
      e.time = Instant.now().toString();
      e.action = action;
      e.jurisdictionId = jurisdictionId;
      e.target = target;
      e.details = new LinkedHashMap<>(details);
      state.customsAudit.add(e);
   }

   private static String fmt(long minor, String cur) {
      return String.format(Locale.ROOT, "%.2f %s", minor / 100.0, cur == null ? "" : cur);
   }

   private static String randomId(Map<String, ?> existing, int len) {
      String chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
      Random r = new Random();

      for (int tries = 0; tries < 1000; tries++) {
         StringBuilder sb = new StringBuilder();

         for (int i = 0; i < len; i++) {
            sb.append(chars.charAt(r.nextInt(chars.length())));
         }

         String id = sb.toString();
         if (existing == null || !existing.containsKey(id)) {
            return id;
         }
      }

      return UUID.randomUUID().toString().replace("-", "").substring(0, len).toUpperCase(Locale.ROOT);
   }

   public static TaxAuthorityAddon.TaxDebtSummary openTaxDebtForJurisdiction(MinecraftServer server, String playerUuid, String jurisdictionRef) {
      if (server != null && playerUuid != null && !playerUuid.isBlank() && jurisdictionRef != null && !jurisdictionRef.isBlank()) {
         TaxAuthorityAddon.TaxState ts = readTaxState(server);
         reconcileAllNotices(server, ts);
         ViceCoreState.Jurisdiction target = ViceJurisdictionService.jurisdictionByCode(jurisdictionRef);
         if (target == null) {
            target = ViceCoreState.INSTANCE.jurisdictions.get(jurisdictionRef);
         }

         String targetStateCode = target == null ? jurisdictionRef.toUpperCase(Locale.ROOT) : topStateCode(target.id);
         long due = 0L;
         int count = 0;
         String currency = "";
         List<String> refs = new ArrayList<>();

         for (TaxAuthorityAddon.TaxNotice n : ts.notices.values()) {
            if (n != null && ("OPEN".equalsIgnoreCase(n.status) || "DUE".equalsIgnoreCase(n.status)) && n.remainingDue > 0L) {
               String owner = n.playerUuid != null && !n.playerUuid.isBlank() ? n.playerUuid : n.company;
               if (owner != null && owner.equalsIgnoreCase(playerUuid)) {
                  String noticeState = n.jurisdictionId != null && !n.jurisdictionId.isBlank()
                     ? topStateCode(n.jurisdictionId)
                     : (n.stateCode == null ? "" : n.stateCode);
                  if (noticeState.equalsIgnoreCase(targetStateCode)) {
                     count++;
                     due += n.remainingDue;
                     if (currency.isBlank() && n.currency != null) {
                        currency = n.currency;
                     }

                     refs.add(n.id);
                  }
               }
            }
         }

         if (!ts.notices.isEmpty()) {
            writeTaxState(server, ts);
         }

         return new TaxAuthorityAddon.TaxDebtSummary(
            count > 0,
            count,
            due,
            currency.isBlank() ? jurisdictionCurrency(target == null ? jurisdictionRef : target.id) : currency,
            targetStateCode,
            String.join(", ", refs)
         );
      } else {
         return new TaxAuthorityAddon.TaxDebtSummary(false, 0, 0L, "", "", "");
      }
   }

   public static TaxAuthorityAddon.MarketValue publicMarketValue(MinecraftServer server, String jurisdictionRef, String itemId, int quantity) {
      TaxAuthorityAddon.TaxState state = readTaxState(server);
      ViceCoreState.Jurisdiction j = ViceCoreState.INSTANCE.findJurisdiction(jurisdictionRef);
      String jurisdictionId = j == null ? jurisdictionRef : j.id;
      ensureTaxState(state);
      return TaxAuthorityAddon.ViceMarketValueService.value(server, state, jurisdictionId, itemId, Math.max(1, quantity));
   }

   public static String publicTreasuryFor(String jurisdictionRef) {
      ViceCoreState.Jurisdiction j = ViceCoreState.INSTANCE.findJurisdiction(jurisdictionRef);
      String jurisdictionId = j == null ? jurisdictionRef : j.id;
      return treasuryFor(jurisdictionId);
   }

   public static String publicJurisdictionCurrency(String jurisdictionRef) {
      ViceCoreState.Jurisdiction j = ViceCoreState.INSTANCE.findJurisdiction(jurisdictionRef);
      String jurisdictionId = j == null ? jurisdictionRef : j.id;
      return jurisdictionCurrency(jurisdictionId);
   }

   public static class CustomsAssessment {
      public String jurisdictionId;
      public String jurisdictionCode;
      public String taxType;
      public String itemId;
      public String source;
      public String currency;
      public String valuationSource;
      public String valuationPolicy;
      public String valuationExplanation;
      public int quantity;
      public int dutyFreeAmount;
      public int taxableQuantity;
      public double rate;
      public long unitMarketValue;
      public long totalTaxableValue;
      public long taxDue;
   }

   public static class CustomsAuditEntry {
      public String id;
      public String time;
      public String action;
      public String jurisdictionId;
      public String target;
      public Map<String, String> details = new LinkedHashMap<>();
   }

   public static class CustomsBan {
      public String jurisdictionId;
      public String jurisdictionCode;
      public String itemId;
      public String scope;
      public String createdBy;
      public String createdAt;
   }

   public static class CustomsRule {
      public String jurisdictionId;
      public String jurisdictionCode;
      public String taxType;
      public String itemId;
      public String createdBy;
      public String createdAt;
      public String updatedAt;
      public double rate;
      public int dutyFreeAmount;
   }

   public record CustomsScanResult(boolean allowed, String message) {
   }

   public static class CustomsValueOverride {
      public String jurisdictionId;
      public String itemId;
      public String currency;
      public String updatedAt;
      public long amount;
   }

   private static class IdentityTaxAuthority {
      String stateCode;
      String stateName;
      String authorityName;
      String treasuryAccount;
   }

   public record MarketValue(long unitValue, String currency, String source, String explanation) {
   }

   private record ProcessResult(boolean ok, String message, TaxAuthorityAddon.TaxNotice notice) {
      static TaxAuthorityAddon.ProcessResult fail(String m) {
         return new TaxAuthorityAddon.ProcessResult(false, m, null);
      }

      static TaxAuthorityAddon.ProcessResult ok(TaxAuthorityAddon.TaxNotice n) {
         return new TaxAuthorityAddon.ProcessResult(true, "", n);
      }
   }

   public static class ProcessorQueue {
      public String world;
      public int x;
      public int y;
      public int z;
      public List<String> bookIds = new ArrayList<>();
   }

   private record ProcessorTarget(BlockPos pos) {
   }

   private record QueueResult(boolean ok, String message) {
      static TaxAuthorityAddon.QueueResult fail(String m) {
         return new TaxAuthorityAddon.QueueResult(false, m);
      }

      static TaxAuthorityAddon.QueueResult success() {
         return new TaxAuthorityAddon.QueueResult(true, "");
      }
   }

   public record TaxDebtSummary(boolean hasDebt, int noticeCount, long totalDue, String currency, String stateCode, String references) {
   }

   public static class TaxNotice {
      public String id;
      public String bookId;
      public String company;
      public String stateCode;
      public String stateName;
      public String authorityName;
      public String treasuryAccount;
      public String created;
      public String status;
      public String currency;
      public String signature;
      public String paymentReference;
      public List<String> bookIds = new ArrayList<>();
      public long vatDue;
      public long vatPaid;
      public long remainingDue;
      public long refundDue;
      public long assessedVatPaid;
      public long assessedRemainingDue;
      public long assessedRefundDue;
      public long amountDueAtIssue;
      public boolean customs;
      public String customsReason;
      public String playerUuid;
      public String playerName;
      public String jurisdictionId;
      public String itemId;
      public String valuationSource;
      public String valuationPolicy;
      public String customsSource;
      public int itemQuantity;
      public int dutyFreeAmount;
      public int taxableQuantity;
      public long unitMarketValue;
      public long totalMarketValue;
      public double taxRate;
   }

   public static class TaxState {
      public int schemaVersion = 4;
      public Map<String, TaxAuthorityAddon.TaxNotice> notices = new LinkedHashMap<>();
      public Map<String, TaxAuthorityAddon.ProcessorQueue> processors = new LinkedHashMap<>();
      public Map<String, TaxAuthorityAddon.CustomsRule> customsRules = new LinkedHashMap<>();
      public Map<String, TaxAuthorityAddon.CustomsBan> customsBans = new LinkedHashMap<>();
      public Map<String, TaxAuthorityAddon.CustomsValueOverride> customsValues = new LinkedHashMap<>();
      public Map<String, String> valuationPolicies = new LinkedHashMap<>();
      public List<TaxAuthorityAddon.CustomsAuditEntry> customsAudit = new ArrayList<>();
   }

   public static class ViceMarketValueService {
      public static TaxAuthorityAddon.MarketValue value(
         MinecraftServer server, TaxAuthorityAddon.TaxState state, String jurisdictionId, String itemId, int quantity
      ) {
         String currency = TaxAuthorityAddon.jurisdictionCurrency(jurisdictionId);
         String policy = TaxAuthorityAddon.policyFor(state, jurisdictionId);
         TaxAuthorityAddon.CustomsValueOverride official = state.customsValues.get(TaxAuthorityAddon.valueKey(jurisdictionId, itemId));
         if ("STRICT_OFFICIAL_VALUE".equals(policy)) {
            return official == null
               ? new TaxAuthorityAddon.MarketValue(
                  defaultValue(itemId),
                  currency,
                  "UNKNOWN_FALLBACK",
                  "Strict official value policy has no override; using safe fallback so the system does not crash."
               )
               : new TaxAuthorityAddon.MarketValue(
                  official.amount,
                  official.currency != null && !official.currency.isBlank() ? official.currency : currency,
                  "OFFICIAL_VALUE",
                  "Strict official value policy uses only the jurisdiction override."
               );
         }

         TaxAuthorityAddon.MarketValue market = marketSalesValue(itemId, currency);
         if ("MARKET_FIRST".equals(policy) && market.unitValue > 0L) {
            return market;
         }

         if (official == null) {
            if (market.unitValue > 0L) {
               return market;
            }

            long def = defaultValue(itemId);
            return new TaxAuthorityAddon.MarketValue(
               def,
               currency,
               def <= 100L ? "RARITY_FALLBACK" : "GLOBAL_DEFAULT",
               "No official value or sufficient market sales; used built-in default/rarity fallback."
            );
         } else {
            return new TaxAuthorityAddon.MarketValue(
               official.amount,
               official.currency != null && !official.currency.isBlank() ? official.currency : currency,
               "OFFICIAL_VALUE",
               "Jurisdiction-specific official customs override."
            );
         }
      }

      private static TaxAuthorityAddon.MarketValue marketSalesValue(String itemId, String currency) {
         List<Long> samples = new ArrayList<>();

         for (MoneyState.Receipt r : MoneyState.INSTANCE.receipts.values()) {
            if (r != null && r.lines != null && (r.status == null || !"REFUNDED".equalsIgnoreCase(r.status)) && r.paymentMethod != null) {
               String pm = r.paymentMethod.toUpperCase(Locale.ROOT);
               if (pm.contains("CARD") || pm.contains("CASH") || pm.contains("POS") || pm.contains("CHEST") || pm.contains("SALE")) {
                  for (MoneyState.ReceiptLine l : r.lines) {
                     if (l != null && l.label != null && l.label.equalsIgnoreCase(itemId) && l.quantity > 0 && l.amount > 0L) {
                        samples.add(Math.max(1L, l.amount / l.quantity));
                     }
                  }
               }
            }
         }

         if (samples.size() < 3) {
            return new TaxAuthorityAddon.MarketValue(0L, currency, "INSUFFICIENT_MARKET", "Fewer than 3 legitimate commercial samples were available.");
         }

         Collections.sort(samples);
         int trim = samples.size() >= 7 ? 1 : 0;
         List<Long> usable = samples.subList(trim, samples.size() - trim);
         long v = usable.get(usable.size() / 2);
         return new TaxAuthorityAddon.MarketValue(
            v, currency, "RECENT_COMMERCIAL_MEDIAN", "Median/trimmed median from " + samples.size() + " commercial receipt line samples."
         );
      }

      private static long defaultValue(String itemId) {
         return switch (itemId) {
            case "minecraft:diamond" -> 100000L;
            case "minecraft:emerald" -> 50000L;
            case "minecraft:gold_ingot" -> 25000L;
            case "minecraft:iron_ingot" -> 5000L;
            case "minecraft:netherite_ingot" -> 500000L;
            case "minecraft:tnt" -> 20000L;
            default -> itemId.contains("diamond") ? 100000L : (itemId.contains("emerald") ? 50000L : (itemId.contains("netherite") ? 500000L : 100L));
         };
      }
   }
}
