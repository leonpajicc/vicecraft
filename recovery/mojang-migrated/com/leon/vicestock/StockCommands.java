package com.leon.vicestock;

import com.leon.vicecore.ViceCoreState;
import com.leon.vicecore.api.ViceCapabilityService;
import com.leon.vicecore.api.ViceCompanyService;
import com.leon.vicecore.api.ViceDisplayApi;
import com.leon.vicecore.api.ViceGameplayAuthorityService;
import com.leon.vicecore.api.ViceInstitutionApi;
import com.leon.vicecore.api.ViceJurisdictionService;
import com.leon.vicecore.api.ViceOwnerRefService;
import com.leon.vicecore.api.VicePersonDirectory;
import com.leon.vicecore.api.ViceSuggestionApi;
import com.leon.vicecore.beta.ViceExpansion072State;
import com.leon.viceeconomy.data.MoneyState;
import com.leon.vicemobile.service.InternetUseCase;
import com.leon.vicemobile.service.ViceInternetAccessService;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import java.util.Map.Entry;

public final class StockCommands {
   private StockCommands() {
   }

   public static void register(CommandDispatcher<CommandSourceStack> d) {
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                                                          "stock"
                                                                                       )
                                                                                       .requires(StockCommands::stockCommandAccess))
                                                                                    .executes(c -> marketHome((CommandSourceStack)c.getSource())))
                                                                                 .then(
                                                                                    ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                                                                                                       "exchange"
                                                                                                                                    )
                                                                                                                                    .then(
                                                                                                                                       ((LiteralArgumentBuilder)Commands.literal(
                                                                                                                                                "create"
                                                                                                                                             )
                                                                                                                                             .requires(
                                                                                                                                                StockCommands::admin
                                                                                                                                             ))
                                                                                                                                          .then(
                                                                                                                                             Commands.argument(
                                                                                                                                                   "code",
                                                                                                                                                   StringArgumentType.word()
                                                                                                                                                )
                                                                                                                                                .then(
                                                                                                                                                   Commands.argument(
                                                                                                                                                         "displayName",
                                                                                                                                                         StringArgumentType.string()
                                                                                                                                                      )
                                                                                                                                                      .then(
                                                                                                                                                         Commands.argument(
                                                                                                                                                               "jurisdiction",
                                                                                                                                                               StringArgumentType.word()
                                                                                                                                                            )
                                                                                                                                                            .suggests(
                                                                                                                                                               ViceSuggestionApi::jurisdictions
                                                                                                                                                            )
                                                                                                                                                            .executes(
                                                                                                                                                               c -> exchangeCreate(
                                                                                                                                                                  (CommandSourceStack)c.getSource(),
                                                                                                                                                                  str(
                                                                                                                                                                     c,
                                                                                                                                                                     "code"
                                                                                                                                                                  ),
                                                                                                                                                                  str(
                                                                                                                                                                     c,
                                                                                                                                                                     "displayName"
                                                                                                                                                                  ),
                                                                                                                                                                  str(
                                                                                                                                                                     c,
                                                                                                                                                                     "jurisdiction"
                                                                                                                                                                  )
                                                                                                                                                               )
                                                                                                                                                            )
                                                                                                                                                      )
                                                                                                                                                )
                                                                                                                                          )
                                                                                                                                    ))
                                                                                                                                 .then(
                                                                                                                                    ((LiteralArgumentBuilder)Commands.literal(
                                                                                                                                             "create-from-institution"
                                                                                                                                          )
                                                                                                                                          .requires(
                                                                                                                                             StockCommands::admin
                                                                                                                                          ))
                                                                                                                                       .then(
                                                                                                                                          Commands.argument(
                                                                                                                                                "code",
                                                                                                                                                StringArgumentType.word()
                                                                                                                                             )
                                                                                                                                             .then(
                                                                                                                                                Commands.argument(
                                                                                                                                                      "institution",
                                                                                                                                                      StringArgumentType.word()
                                                                                                                                                   )
                                                                                                                                                   .suggests(
                                                                                                                                                      ViceSuggestionApi::institutions
                                                                                                                                                   )
                                                                                                                                                   .then(
                                                                                                                                                      Commands.argument(
                                                                                                                                                            "jurisdiction",
                                                                                                                                                            StringArgumentType.word()
                                                                                                                                                         )
                                                                                                                                                         .suggests(
                                                                                                                                                            ViceSuggestionApi::jurisdictions
                                                                                                                                                         )
                                                                                                                                                         .executes(
                                                                                                                                                            c -> exchangeCreateFromInstitution(
                                                                                                                                                               (CommandSourceStack)c.getSource(),
                                                                                                                                                               str(
                                                                                                                                                                  c,
                                                                                                                                                                  "code"
                                                                                                                                                               ),
                                                                                                                                                               str(
                                                                                                                                                                  c,
                                                                                                                                                                  "institution"
                                                                                                                                                               ),
                                                                                                                                                               str(
                                                                                                                                                                  c,
                                                                                                                                                                  "jurisdiction"
                                                                                                                                                               )
                                                                                                                                                            )
                                                                                                                                                         )
                                                                                                                                                   )
                                                                                                                                             )
                                                                                                                                       )
                                                                                                                                 ))
                                                                                                                              .then(
                                                                                                                                 Commands.literal("list")
                                                                                                                                    .executes(c -> {
                                                                                                                                       listExchanges(
                                                                                                                                          (CommandSourceStack)c.getSource()
                                                                                                                                       );
                                                                                                                                       return 1;
                                                                                                                                    })
                                                                                                                              ))
                                                                                                                           .then(
                                                                                                                              Commands.literal("info")
                                                                                                                                 .then(
                                                                                                                                    Commands.argument(
                                                                                                                                          "exchange",
                                                                                                                                          StringArgumentType.word()
                                                                                                                                       )
                                                                                                                                       .suggests(
                                                                                                                                          ViceSuggestionApi::stockExchanges
                                                                                                                                       )
                                                                                                                                       .executes(
                                                                                                                                          c -> exchangeInfo(
                                                                                                                                             (CommandSourceStack)c.getSource(),
                                                                                                                                             str(c, "exchange")
                                                                                                                                          )
                                                                                                                                       )
                                                                                                                                 )
                                                                                                                           ))
                                                                                                                        .then(
                                                                                                                           Commands.literal("currency")
                                                                                                                              .then(
                                                                                                                                 ((LiteralArgumentBuilder)Commands.literal(
                                                                                                                                          "set"
                                                                                                                                       )
                                                                                                                                       .requires(
                                                                                                                                          StockCommands::admin
                                                                                                                                       ))
                                                                                                                                    .then(
                                                                                                                                       Commands.argument(
                                                                                                                                             "exchange",
                                                                                                                                             StringArgumentType.word()
                                                                                                                                          )
                                                                                                                                          .suggests(
                                                                                                                                             ViceSuggestionApi::stockExchanges
                                                                                                                                          )
                                                                                                                                          .then(
                                                                                                                                             Commands.argument(
                                                                                                                                                   "currency",
                                                                                                                                                   StringArgumentType.word()
                                                                                                                                                )
                                                                                                                                                .suggests(
                                                                                                                                                   ViceSuggestionApi::currencies
                                                                                                                                                )
                                                                                                                                                .executes(
                                                                                                                                                   c -> exchangeCurrencySet(
                                                                                                                                                      (CommandSourceStack)c.getSource(),
                                                                                                                                                      str(
                                                                                                                                                         c,
                                                                                                                                                         "exchange"
                                                                                                                                                      ),
                                                                                                                                                      str(
                                                                                                                                                         c,
                                                                                                                                                         "currency"
                                                                                                                                                      )
                                                                                                                                                   )
                                                                                                                                                )
                                                                                                                                          )
                                                                                                                                    )
                                                                                                                              )
                                                                                                                        ))
                                                                                                                     .then(
                                                                                                                        ((LiteralArgumentBuilder)Commands.literal(
                                                                                                                                 "open"
                                                                                                                              )
                                                                                                                              .requires(StockCommands::admin))
                                                                                                                           .then(
                                                                                                                              Commands.argument(
                                                                                                                                    "exchange",
                                                                                                                                    StringArgumentType.word()
                                                                                                                                 )
                                                                                                                                 .suggests(
                                                                                                                                    ViceSuggestionApi::stockExchanges
                                                                                                                                 )
                                                                                                                                 .executes(
                                                                                                                                    c -> exchangeStatus(
                                                                                                                                       (CommandSourceStack)c.getSource(),
                                                                                                                                       str(c, "exchange"),
                                                                                                                                       "OPEN"
                                                                                                                                    )
                                                                                                                                 )
                                                                                                                           )
                                                                                                                     ))
                                                                                                                  .then(
                                                                                                                     ((LiteralArgumentBuilder)Commands.literal(
                                                                                                                              "close"
                                                                                                                           )
                                                                                                                           .requires(StockCommands::admin))
                                                                                                                        .then(
                                                                                                                           Commands.argument(
                                                                                                                                 "exchange",
                                                                                                                                 StringArgumentType.word()
                                                                                                                              )
                                                                                                                              .suggests(
                                                                                                                                 ViceSuggestionApi::stockExchanges
                                                                                                                              )
                                                                                                                              .executes(
                                                                                                                                 c -> exchangeStatus(
                                                                                                                                    (CommandSourceStack)c.getSource(),
                                                                                                                                    str(c, "exchange"),
                                                                                                                                    "CLOSED"
                                                                                                                                 )
                                                                                                                              )
                                                                                                                        )
                                                                                                                  ))
                                                                                                               .then(
                                                                                                                  ((LiteralArgumentBuilder)Commands.literal(
                                                                                                                           "halt"
                                                                                                                        )
                                                                                                                        .requires(StockCommands::admin))
                                                                                                                     .then(
                                                                                                                        Commands.argument(
                                                                                                                              "exchange",
                                                                                                                              StringArgumentType.word()
                                                                                                                           )
                                                                                                                           .suggests(
                                                                                                                              ViceSuggestionApi::stockExchanges
                                                                                                                           )
                                                                                                                           .executes(
                                                                                                                              c -> exchangeStatus(
                                                                                                                                 (CommandSourceStack)c.getSource(),
                                                                                                                                 str(c, "exchange"),
                                                                                                                                 "HALTED"
                                                                                                                              )
                                                                                                                           )
                                                                                                                     )
                                                                                                               ))
                                                                                                            .then(
                                                                                                               ((LiteralArgumentBuilder)Commands.literal(
                                                                                                                        "resume"
                                                                                                                     )
                                                                                                                     .requires(StockCommands::admin))
                                                                                                                  .then(
                                                                                                                     Commands.argument(
                                                                                                                           "exchange",
                                                                                                                           StringArgumentType.word()
                                                                                                                        )
                                                                                                                        .suggests(
                                                                                                                           ViceSuggestionApi::stockExchanges
                                                                                                                        )
                                                                                                                        .executes(
                                                                                                                           c -> exchangeStatus(
                                                                                                                              (CommandSourceStack)c.getSource(),
                                                                                                                              str(c, "exchange"),
                                                                                                                              "OPEN"
                                                                                                                           )
                                                                                                                        )
                                                                                                                  )
                                                                                                            ))
                                                                                                         .then(
                                                                                                            Commands.literal("settlement")
                                                                                                               .then(
                                                                                                                  ((LiteralArgumentBuilder)Commands.literal(
                                                                                                                           "set"
                                                                                                                        )
                                                                                                                        .requires(StockCommands::admin))
                                                                                                                     .then(
                                                                                                                        Commands.argument(
                                                                                                                              "exchange",
                                                                                                                              StringArgumentType.word()
                                                                                                                           )
                                                                                                                           .suggests(
                                                                                                                              ViceSuggestionApi::stockExchanges
                                                                                                                           )
                                                                                                                           .then(
                                                                                                                              Commands.argument(
                                                                                                                                    "account",
                                                                                                                                    StringArgumentType.word()
                                                                                                                                 )
                                                                                                                                 .suggests(
                                                                                                                                    ViceSuggestionApi::accounts
                                                                                                                                 )
                                                                                                                                 .executes(
                                                                                                                                    c -> setExchangeAccount(
                                                                                                                                       (CommandSourceStack)c.getSource(),
                                                                                                                                       str(c, "exchange"),
                                                                                                                                       str(c, "account"),
                                                                                                                                       "settlement"
                                                                                                                                    )
                                                                                                                                 )
                                                                                                                           )
                                                                                                                     )
                                                                                                               )
                                                                                                         ))
                                                                                                      .then(
                                                                                                         Commands.literal("settlement-account")
                                                                                                            .then(
                                                                                                               ((LiteralArgumentBuilder)Commands.literal(
                                                                                                                        "set"
                                                                                                                     )
                                                                                                                     .requires(StockCommands::admin))
                                                                                                                  .then(
                                                                                                                     Commands.argument(
                                                                                                                           "exchange",
                                                                                                                           StringArgumentType.word()
                                                                                                                        )
                                                                                                                        .suggests(
                                                                                                                           ViceSuggestionApi::stockExchanges
                                                                                                                        )
                                                                                                                        .then(
                                                                                                                           Commands.argument(
                                                                                                                                 "account",
                                                                                                                                 StringArgumentType.word()
                                                                                                                              )
                                                                                                                              .suggests(
                                                                                                                                 ViceSuggestionApi::accounts
                                                                                                                              )
                                                                                                                              .executes(
                                                                                                                                 c -> setExchangeAccount(
                                                                                                                                    (CommandSourceStack)c.getSource(),
                                                                                                                                    str(c, "exchange"),
                                                                                                                                    str(c, "account"),
                                                                                                                                    "settlement"
                                                                                                                                 )
                                                                                                                              )
                                                                                                                        )
                                                                                                                  )
                                                                                                            )
                                                                                                      ))
                                                                                                   .then(
                                                                                                      Commands.literal("fee")
                                                                                                         .then(
                                                                                                            ((LiteralArgumentBuilder)Commands.literal(
                                                                                                                     "set"
                                                                                                                  )
                                                                                                                  .requires(StockCommands::admin))
                                                                                                               .then(
                                                                                                                  Commands.argument(
                                                                                                                        "exchange", StringArgumentType.word()
                                                                                                                     )
                                                                                                                     .suggests(
                                                                                                                        ViceSuggestionApi::stockExchanges
                                                                                                                     )
                                                                                                                     .then(
                                                                                                                        Commands.argument(
                                                                                                                              "account",
                                                                                                                              StringArgumentType.word()
                                                                                                                           )
                                                                                                                           .suggests(
                                                                                                                              ViceSuggestionApi::accounts
                                                                                                                           )
                                                                                                                           .executes(
                                                                                                                              c -> setExchangeAccount(
                                                                                                                                 (CommandSourceStack)c.getSource(),
                                                                                                                                 str(c, "exchange"),
                                                                                                                                 str(c, "account"),
                                                                                                                                 "fee"
                                                                                                                              )
                                                                                                                           )
                                                                                                                     )
                                                                                                               )
                                                                                                         )
                                                                                                   ))
                                                                                                .then(
                                                                                                   Commands.literal("fee-account")
                                                                                                      .then(
                                                                                                         ((LiteralArgumentBuilder)Commands.literal("set")
                                                                                                               .requires(StockCommands::admin))
                                                                                                            .then(
                                                                                                               Commands.argument(
                                                                                                                     "exchange", StringArgumentType.word()
                                                                                                                  )
                                                                                                                  .suggests(ViceSuggestionApi::stockExchanges)
                                                                                                                  .then(
                                                                                                                     Commands.argument(
                                                                                                                           "account", StringArgumentType.word()
                                                                                                                        )
                                                                                                                        .suggests(ViceSuggestionApi::accounts)
                                                                                                                        .executes(
                                                                                                                           c -> setExchangeAccount(
                                                                                                                              (CommandSourceStack)c.getSource(),
                                                                                                                              str(c, "exchange"),
                                                                                                                              str(c, "account"),
                                                                                                                              "fee"
                                                                                                                           )
                                                                                                                        )
                                                                                                                  )
                                                                                                            )
                                                                                                      )
                                                                                                ))
                                                                                             .then(
                                                                                                Commands.literal("account")
                                                                                                   .then(
                                                                                                      ((LiteralArgumentBuilder)Commands.literal("set")
                                                                                                            .requires(StockCommands::admin))
                                                                                                         .then(
                                                                                                            Commands.argument(
                                                                                                                  "type", StringArgumentType.word()
                                                                                                               )
                                                                                                               .suggests((c, b) -> {
                                                                                                                  b.suggest("settlement");
                                                                                                                  b.suggest("fee");
                                                                                                                  b.suggest("liquidity");
                                                                                                                  return b.buildFuture();
                                                                                                               })
                                                                                                               .then(
                                                                                                                  Commands.argument(
                                                                                                                        "exchange", StringArgumentType.word()
                                                                                                                     )
                                                                                                                     .suggests(
                                                                                                                        ViceSuggestionApi::stockExchanges
                                                                                                                     )
                                                                                                                     .then(
                                                                                                                        Commands.argument(
                                                                                                                              "account",
                                                                                                                              StringArgumentType.word()
                                                                                                                           )
                                                                                                                           .suggests(
                                                                                                                              ViceSuggestionApi::accounts
                                                                                                                           )
                                                                                                                           .executes(
                                                                                                                              c -> setExchangeAccount(
                                                                                                                                 (CommandSourceStack)c.getSource(),
                                                                                                                                 str(c, "exchange"),
                                                                                                                                 str(c, "account"),
                                                                                                                                 str(c, "type")
                                                                                                                              )
                                                                                                                           )
                                                                                                                     )
                                                                                                               )
                                                                                                         )
                                                                                                   )
                                                                                             ))
                                                                                          .then(
                                                                                             ((LiteralArgumentBuilder)Commands.literal("price-limit")
                                                                                                   .then(
                                                                                                      ((LiteralArgumentBuilder)Commands.literal("set")
                                                                                                            .requires(StockCommands::admin))
                                                                                                         .then(
                                                                                                            Commands.argument(
                                                                                                                  "exchange", StringArgumentType.word()
                                                                                                               )
                                                                                                               .suggests(ViceSuggestionApi::stockExchanges)
                                                                                                               .then(
                                                                                                                  Commands.argument(
                                                                                                                        "percent",
                                                                                                                        DoubleArgumentType.doubleArg(
                                                                                                                           1.0, 1000.0
                                                                                                                        )
                                                                                                                     )
                                                                                                                     .executes(
                                                                                                                        c -> priceLimitSet(
                                                                                                                           (CommandSourceStack)c.getSource(),
                                                                                                                           str(c, "exchange"),
                                                                                                                           DoubleArgumentType.getDouble(
                                                                                                                              c, "percent"
                                                                                                                           )
                                                                                                                        )
                                                                                                                     )
                                                                                                               )
                                                                                                         )
                                                                                                   ))
                                                                                                .then(
                                                                                                   Commands.literal("info")
                                                                                                      .then(
                                                                                                         Commands.argument(
                                                                                                               "exchange", StringArgumentType.word()
                                                                                                            )
                                                                                                            .suggests(ViceSuggestionApi::stockExchanges)
                                                                                                            .executes(
                                                                                                               c -> priceLimitInfo(
                                                                                                                  (CommandSourceStack)c.getSource(), str(c, "exchange")
                                                                                                               )
                                                                                                            )
                                                                                                      )
                                                                                                )
                                                                                          ))
                                                                                       .then(
                                                                                          ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                                                                                  "market-maker"
                                                                                                               )
                                                                                                               .then(
                                                                                                                  ((LiteralArgumentBuilder)Commands.literal(
                                                                                                                           "enable"
                                                                                                                        )
                                                                                                                        .requires(StockCommands::admin))
                                                                                                                     .then(
                                                                                                                        Commands.argument(
                                                                                                                              "exchange",
                                                                                                                              StringArgumentType.word()
                                                                                                                           )
                                                                                                                           .suggests(
                                                                                                                              ViceSuggestionApi::stockExchanges
                                                                                                                           )
                                                                                                                           .executes(
                                                                                                                              c -> marketMaker(
                                                                                                                                 (CommandSourceStack)c.getSource(),
                                                                                                                                 str(c, "exchange"),
                                                                                                                                 "enable",
                                                                                                                                 0.0
                                                                                                                              )
                                                                                                                           )
                                                                                                                     )
                                                                                                               ))
                                                                                                            .then(
                                                                                                               ((LiteralArgumentBuilder)Commands.literal(
                                                                                                                        "disable"
                                                                                                                     )
                                                                                                                     .requires(StockCommands::admin))
                                                                                                                  .then(
                                                                                                                     Commands.argument(
                                                                                                                           "exchange",
                                                                                                                           StringArgumentType.word()
                                                                                                                        )
                                                                                                                        .suggests(
                                                                                                                           ViceSuggestionApi::stockExchanges
                                                                                                                        )
                                                                                                                        .executes(
                                                                                                                           c -> marketMaker(
                                                                                                                              (CommandSourceStack)c.getSource(),
                                                                                                                              str(c, "exchange"),
                                                                                                                              "disable",
                                                                                                                              0.0
                                                                                                                           )
                                                                                                                        )
                                                                                                                  )
                                                                                                            ))
                                                                                                         .then(
                                                                                                            Commands.literal("info")
                                                                                                               .then(
                                                                                                                  Commands.argument(
                                                                                                                        "exchange", StringArgumentType.word()
                                                                                                                     )
                                                                                                                     .suggests(
                                                                                                                        ViceSuggestionApi::stockExchanges
                                                                                                                     )
                                                                                                                     .executes(
                                                                                                                        c -> marketMaker(
                                                                                                                           (CommandSourceStack)c.getSource(),
                                                                                                                           str(c, "exchange"),
                                                                                                                           "info",
                                                                                                                           0.0
                                                                                                                        )
                                                                                                                     )
                                                                                                               )
                                                                                                         ))
                                                                                                      .then(
                                                                                                         ((LiteralArgumentBuilder)Commands.literal(
                                                                                                                  "set-spread"
                                                                                                               )
                                                                                                               .requires(StockCommands::admin))
                                                                                                            .then(
                                                                                                               Commands.argument(
                                                                                                                     "exchange", StringArgumentType.word()
                                                                                                                  )
                                                                                                                  .suggests(ViceSuggestionApi::stockExchanges)
                                                                                                                  .then(
                                                                                                                     Commands.argument(
                                                                                                                           "percent",
                                                                                                                           DoubleArgumentType.doubleArg(
                                                                                                                              0.0, 100.0
                                                                                                                           )
                                                                                                                        )
                                                                                                                        .executes(
                                                                                                                           c -> marketMaker(
                                                                                                                              (CommandSourceStack)c.getSource(),
                                                                                                                              str(c, "exchange"),
                                                                                                                              "spread",
                                                                                                                              DoubleArgumentType.getDouble(
                                                                                                                                 c, "percent"
                                                                                                                              )
                                                                                                                           )
                                                                                                                        )
                                                                                                                  )
                                                                                                            )
                                                                                                      ))
                                                                                                   .then(
                                                                                                      ((LiteralArgumentBuilder)Commands.literal(
                                                                                                               "set-depth"
                                                                                                            )
                                                                                                            .requires(StockCommands::admin))
                                                                                                         .then(
                                                                                                            Commands.argument(
                                                                                                                  "exchange", StringArgumentType.word()
                                                                                                               )
                                                                                                               .suggests(ViceSuggestionApi::stockExchanges)
                                                                                                               .then(
                                                                                                                  Commands.argument(
                                                                                                                        "shares", LongArgumentType.longArg(1L)
                                                                                                                     )
                                                                                                                     .executes(
                                                                                                                        c -> marketMaker(
                                                                                                                           (CommandSourceStack)c.getSource(),
                                                                                                                           str(c, "exchange"),
                                                                                                                           "depth",
                                                                                                                           LongArgumentType.getLong(c, "shares")
                                                                                                                        )
                                                                                                                     )
                                                                                                               )
                                                                                                         )
                                                                                                   ))
                                                                                                .then(
                                                                                                   ((LiteralArgumentBuilder)Commands.literal(
                                                                                                            "set-exposure-limit"
                                                                                                         )
                                                                                                         .requires(StockCommands::admin))
                                                                                                      .then(
                                                                                                         Commands.argument(
                                                                                                               "exchange", StringArgumentType.word()
                                                                                                            )
                                                                                                            .suggests(ViceSuggestionApi::stockExchanges)
                                                                                                            .then(
                                                                                                               Commands.argument(
                                                                                                                     "amount",
                                                                                                                     DoubleArgumentType.doubleArg(0.0)
                                                                                                                  )
                                                                                                                  .executes(
                                                                                                                     c -> marketMaker(
                                                                                                                        (CommandSourceStack)c.getSource(),
                                                                                                                        str(c, "exchange"),
                                                                                                                        "exposure",
                                                                                                                        DoubleArgumentType.getDouble(
                                                                                                                           c, "amount"
                                                                                                                        )
                                                                                                                     )
                                                                                                                  )
                                                                                                            )
                                                                                                      )
                                                                                                ))
                                                                                             .then(
                                                                                                Commands.literal("liquidity-account")
                                                                                                   .then(
                                                                                                      ((LiteralArgumentBuilder)Commands.literal("set")
                                                                                                            .requires(StockCommands::admin))
                                                                                                         .then(
                                                                                                            Commands.argument(
                                                                                                                  "exchange", StringArgumentType.word()
                                                                                                               )
                                                                                                               .suggests(ViceSuggestionApi::stockExchanges)
                                                                                                               .then(
                                                                                                                  Commands.argument(
                                                                                                                        "account", StringArgumentType.word()
                                                                                                                     )
                                                                                                                     .suggests(ViceSuggestionApi::accounts)
                                                                                                                     .executes(
                                                                                                                        c -> setExchangeAccount(
                                                                                                                           (CommandSourceStack)c.getSource(),
                                                                                                                           str(c, "exchange"),
                                                                                                                           str(c, "account"),
                                                                                                                           "liquidity"
                                                                                                                        )
                                                                                                                     )
                                                                                                               )
                                                                                                         )
                                                                                                   )
                                                                                             )
                                                                                       )
                                                                                 ))
                                                                              .then(
                                                                                 ((LiteralArgumentBuilder)Commands.literal("list-company")
                                                                                       .requires(StockCommands::admin))
                                                                                    .then(
                                                                                       Commands.argument("exchange", StringArgumentType.word())
                                                                                          .suggests(ViceSuggestionApi::stockExchanges)
                                                                                          .then(
                                                                                             Commands.argument("company", StringArgumentType.word())
                                                                                                .suggests(ViceSuggestionApi::companies)
                                                                                                .then(
                                                                                                   Commands.argument("ticker", StringArgumentType.word())
                                                                                                      .then(
                                                                                                         Commands.argument(
                                                                                                               "shares", LongArgumentType.longArg(1L)
                                                                                                            )
                                                                                                            .then(
                                                                                                               Commands.argument(
                                                                                                                     "ipoPrice",
                                                                                                                     DoubleArgumentType.doubleArg(0.01)
                                                                                                                  )
                                                                                                                  .executes(
                                                                                                                     c -> listCompany(
                                                                                                                        (CommandSourceStack)c.getSource(),
                                                                                                                        str(c, "exchange"),
                                                                                                                        str(c, "company"),
                                                                                                                        str(c, "ticker"),
                                                                                                                        LongArgumentType.getLong(c, "shares"),
                                                                                                                        DoubleArgumentType.getDouble(
                                                                                                                           c, "ipoPrice"
                                                                                                                        )
                                                                                                                     )
                                                                                                                  )
                                                                                                            )
                                                                                                      )
                                                                                                )
                                                                                          )
                                                                                    )
                                                                              ))
                                                                           .then(
                                                                              ((LiteralArgumentBuilder)Commands.literal("delist")
                                                                                    .requires(StockCommands::admin))
                                                                                 .then(
                                                                                    Commands.argument("ticker", StringArgumentType.word())
                                                                                       .suggests(ViceSuggestionApi::stockTickers)
                                                                                       .executes(c -> delist((CommandSourceStack)c.getSource(), str(c, "ticker")))
                                                                                 )
                                                                           ))
                                                                        .then(
                                                                           ((LiteralArgumentBuilder)Commands.literal("suspend")
                                                                                 .requires(StockCommands::admin))
                                                                              .then(
                                                                                 Commands.argument("ticker", StringArgumentType.word())
                                                                                    .suggests(ViceSuggestionApi::stockTickers)
                                                                                    .then(
                                                                                       Commands.argument("reason", StringArgumentType.greedyString())
                                                                                          .executes(
                                                                                             c -> suspend(
                                                                                                (CommandSourceStack)c.getSource(),
                                                                                                str(c, "ticker"),
                                                                                                StringArgumentType.getString(c, "reason")
                                                                                             )
                                                                                          )
                                                                                    )
                                                                              )
                                                                        ))
                                                                     .then(
                                                                        ((LiteralArgumentBuilder)Commands.literal("resume")
                                                                              .requires(StockCommands::admin))
                                                                           .then(
                                                                              Commands.argument("ticker", StringArgumentType.word())
                                                                                 .suggests(ViceSuggestionApi::stockTickers)
                                                                                 .executes(c -> resume((CommandSourceStack)c.getSource(), str(c, "ticker")))
                                                                           )
                                                                     ))
                                                                  .then(
                                                                     Commands.literal("quote")
                                                                        .then(
                                                                           Commands.argument("ticker", StringArgumentType.word())
                                                                              .suggests(ViceSuggestionApi::stockTickers)
                                                                              .executes(c -> quote((CommandSourceStack)c.getSource(), str(c, "ticker")))
                                                                        )
                                                                  ))
                                                               .then(
                                                                  Commands.literal("info")
                                                                     .then(
                                                                        Commands.argument("ticker", StringArgumentType.word())
                                                                           .suggests(ViceSuggestionApi::stockTickers)
                                                                           .executes(c -> quote((CommandSourceStack)c.getSource(), str(c, "ticker")))
                                                                     )
                                                               ))
                                                            .then(
                                                               Commands.literal("shareholders")
                                                                  .then(
                                                                     Commands.argument("ticker", StringArgumentType.word())
                                                                        .suggests(ViceSuggestionApi::stockTickers)
                                                                        .executes(c -> shareholders((CommandSourceStack)c.getSource(), str(c, "ticker")))
                                                                  )
                                                            ))
                                                         .then(
                                                            Commands.literal("control")
                                                               .then(
                                                                  Commands.argument("ticker", StringArgumentType.word())
                                                                     .suggests(ViceSuggestionApi::stockTickers)
                                                                     .executes(c -> stockControl((CommandSourceStack)c.getSource(), str(c, "ticker")))
                                                               )
                                                         ))
                                                      .then(
                                                         Commands.literal("ownership")
                                                            .then(
                                                               Commands.argument("ticker", StringArgumentType.word())
                                                                  .suggests(ViceSuggestionApi::stockTickers)
                                                                  .then(
                                                                     Commands.argument("ownerRef", StringArgumentType.string())
                                                                        .executes(
                                                                           c -> stockOwnership((CommandSourceStack)c.getSource(), str(c, "ticker"), str(c, "ownerRef"))
                                                                        )
                                                                  )
                                                            )
                                                      ))
                                                   .then(
                                                      Commands.literal("disclosure")
                                                         .then(
                                                            Commands.argument("ticker", StringArgumentType.word())
                                                               .suggests(ViceSuggestionApi::stockTickers)
                                                               .executes(c -> stockDisclosure((CommandSourceStack)c.getSource(), str(c, "ticker")))
                                                         )
                                                   ))
                                                .then(
                                                   Commands.literal("performance")
                                                      .then(
                                                         ((RequiredArgumentBuilder)Commands.argument("ticker", StringArgumentType.word())
                                                               .suggests(ViceSuggestionApi::stockTickers)
                                                               .executes(c -> performance((CommandSourceStack)c.getSource(), str(c, "ticker"))))
                                                            .then(
                                                               Commands.literal("history")
                                                                  .executes(c -> perfHistory((CommandSourceStack)c.getSource(), str(c, "ticker")))
                                                            )
                                                      )
                                                ))
                                             .then(
                                                Commands.literal("valuation")
                                                   .then(
                                                      Commands.argument("ticker", StringArgumentType.word())
                                                         .suggests(ViceSuggestionApi::stockTickers)
                                                         .executes(c -> valuation((CommandSourceStack)c.getSource(), str(c, "ticker")))
                                                   )
                                             ))
                                          .then(
                                             Commands.literal("validation")
                                                .then(
                                                   Commands.argument("ticker", StringArgumentType.word())
                                                      .suggests(ViceSuggestionApi::stockTickers)
                                                      .executes(c -> validation((CommandSourceStack)c.getSource(), str(c, "ticker")))
                                                )
                                          ))
                                       .then(
                                          Commands.literal("validate")
                                             .then(
                                                Commands.argument("ticker", StringArgumentType.word())
                                                   .suggests(ViceSuggestionApi::stockTickers)
                                                   .executes(c -> validation((CommandSourceStack)c.getSource(), str(c, "ticker")))
                                             )
                                       ))
                                    .then(
                                       Commands.literal("captable")
                                          .then(
                                             Commands.argument("ticker", StringArgumentType.word())
                                                .suggests(ViceSuggestionApi::stockTickers)
                                                .executes(c -> captable((CommandSourceStack)c.getSource(), str(c, "ticker")))
                                          )
                                    ))
                                 .then(
                                    Commands.literal("order")
                                       .then(
                                          ((LiteralArgumentBuilder)Commands.literal("preview")
                                                .then(
                                                   Commands.literal("buy")
                                                      .then(
                                                         Commands.argument("ticker", StringArgumentType.word())
                                                            .suggests(ViceSuggestionApi::stockTickers)
                                                            .then(
                                                               ((RequiredArgumentBuilder)Commands.argument("quantity", LongArgumentType.longArg(1L))
                                                                     .executes(
                                                                        c -> orderPreview(
                                                                           (CommandSourceStack)c.getSource(),
                                                                           "BUY",
                                                                           str(c, "ticker"),
                                                                           LongArgumentType.getLong(c, "quantity"),
                                                                           "MARKET",
                                                                           0.0
                                                                        )
                                                                     ))
                                                                  .then(
                                                                     Commands.argument("limitPrice", DoubleArgumentType.doubleArg(0.01))
                                                                        .executes(
                                                                           c -> orderPreview(
                                                                              (CommandSourceStack)c.getSource(),
                                                                              "BUY",
                                                                              str(c, "ticker"),
                                                                              LongArgumentType.getLong(c, "quantity"),
                                                                              "LIMIT",
                                                                              DoubleArgumentType.getDouble(c, "limitPrice")
                                                                           )
                                                                        )
                                                                  )
                                                            )
                                                      )
                                                ))
                                             .then(
                                                Commands.literal("sell")
                                                   .then(
                                                      Commands.argument("ticker", StringArgumentType.word())
                                                         .suggests(ViceSuggestionApi::stockTickers)
                                                         .then(
                                                            ((RequiredArgumentBuilder)Commands.argument("quantity", LongArgumentType.longArg(1L))
                                                                  .executes(
                                                                     c -> orderPreview(
                                                                        (CommandSourceStack)c.getSource(),
                                                                        "SELL",
                                                                        str(c, "ticker"),
                                                                        LongArgumentType.getLong(c, "quantity"),
                                                                        "MARKET",
                                                                        0.0
                                                                     )
                                                                  ))
                                                               .then(
                                                                  Commands.argument("limitPrice", DoubleArgumentType.doubleArg(0.01))
                                                                     .executes(
                                                                        c -> orderPreview(
                                                                           (CommandSourceStack)c.getSource(),
                                                                           "SELL",
                                                                           str(c, "ticker"),
                                                                           LongArgumentType.getLong(c, "quantity"),
                                                                           "LIMIT",
                                                                           DoubleArgumentType.getDouble(c, "limitPrice")
                                                                        )
                                                                     )
                                                               )
                                                         )
                                                   )
                                             )
                                       )
                                 ))
                              .then(
                                 Commands.literal("integrity")
                                    .then(
                                       ((RequiredArgumentBuilder)Commands.argument("ticker", StringArgumentType.word())
                                             .suggests(ViceSuggestionApi::stockTickers)
                                             .executes(c -> integrity((CommandSourceStack)c.getSource(), str(c, "ticker"))))
                                          .then(Commands.literal("scan").executes(c -> integrity((CommandSourceStack)c.getSource(), str(c, "ticker"))))
                                    )
                              ))
                           .then(
                              Commands.literal("buy")
                                 .then(
                                    Commands.argument("ticker", StringArgumentType.word())
                                       .suggests(ViceSuggestionApi::stockTickers)
                                       .then(
                                          ((RequiredArgumentBuilder)Commands.argument("quantity", LongArgumentType.longArg(1L))
                                                .then(
                                                   Commands.literal("market")
                                                      .executes(
                                                         c -> place(
                                                            (CommandSourceStack)c.getSource(),
                                                            "BUY",
                                                            str(c, "ticker"),
                                                            LongArgumentType.getLong(c, "quantity"),
                                                            "MARKET",
                                                            0.0
                                                         )
                                                      )
                                                ))
                                             .then(
                                                Commands.literal("limit")
                                                   .then(
                                                      Commands.argument("price", DoubleArgumentType.doubleArg(0.01))
                                                         .executes(
                                                            c -> place(
                                                               (CommandSourceStack)c.getSource(),
                                                               "BUY",
                                                               str(c, "ticker"),
                                                               LongArgumentType.getLong(c, "quantity"),
                                                               "LIMIT",
                                                               DoubleArgumentType.getDouble(c, "price")
                                                            )
                                                         )
                                                   )
                                             )
                                       )
                                 )
                           ))
                        .then(
                           Commands.literal("sell")
                              .then(
                                 Commands.argument("ticker", StringArgumentType.word())
                                    .suggests(ViceSuggestionApi::stockTickers)
                                    .then(
                                       ((RequiredArgumentBuilder)Commands.argument("quantity", LongArgumentType.longArg(1L))
                                             .then(
                                                Commands.literal("market")
                                                   .executes(
                                                      c -> place(
                                                         (CommandSourceStack)c.getSource(),
                                                         "SELL",
                                                         str(c, "ticker"),
                                                         LongArgumentType.getLong(c, "quantity"),
                                                         "MARKET",
                                                         0.0
                                                      )
                                                   )
                                             ))
                                          .then(
                                             Commands.literal("limit")
                                                .then(
                                                   Commands.argument("price", DoubleArgumentType.doubleArg(0.01))
                                                      .executes(
                                                         c -> place(
                                                            (CommandSourceStack)c.getSource(),
                                                            "SELL",
                                                            str(c, "ticker"),
                                                            LongArgumentType.getLong(c, "quantity"),
                                                            "LIMIT",
                                                            DoubleArgumentType.getDouble(c, "price")
                                                         )
                                                      )
                                                )
                                          )
                                    )
                              )
                        ))
                     .then(Commands.literal("orders").executes(c -> orders((CommandSourceStack)c.getSource()))))
                  .then(
                     Commands.literal("cancel")
                        .then(
                           Commands.argument("order", StringArgumentType.word())
                              .suggests(ViceSuggestionApi::orderIds)
                              .executes(c -> cancel((CommandSourceStack)c.getSource(), str(c, "order")))
                        )
                  ))
               .then(
                  ((LiteralArgumentBuilder)Commands.literal("history").executes(c -> history((CommandSourceStack)c.getSource(), null)))
                     .then(
                        Commands.argument("ticker", StringArgumentType.word())
                           .suggests(ViceSuggestionApi::stockTickers)
                           .executes(c -> history((CommandSourceStack)c.getSource(), str(c, "ticker")))
                     )
               ))
            .then(
               ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                "treasury"
                                             )
                                             .then(
                                                Commands.literal("info")
                                                   .then(
                                                      Commands.argument("ticker", StringArgumentType.word())
                                                         .suggests(ViceSuggestionApi::stockTickers)
                                                         .executes(c -> treasuryInfo((CommandSourceStack)c.getSource(), str(c, "ticker")))
                                                   )
                                             ))
                                          .then(
                                             ((LiteralArgumentBuilder)Commands.literal("offer").requires(StockCommands::admin))
                                                .then(
                                                   Commands.argument("ticker", StringArgumentType.word())
                                                      .suggests(ViceSuggestionApi::stockTickers)
                                                      .then(
                                                         Commands.argument("quantity", LongArgumentType.longArg(1L))
                                                            .then(
                                                               Commands.argument("price", DoubleArgumentType.doubleArg(0.01))
                                                                  .executes(
                                                                     c -> treasuryOffer(
                                                                        (CommandSourceStack)c.getSource(),
                                                                        str(c, "ticker"),
                                                                        LongArgumentType.getLong(c, "quantity"),
                                                                        DoubleArgumentType.getDouble(c, "price")
                                                                     )
                                                                  )
                                                            )
                                                      )
                                                )
                                          ))
                                       .then(
                                          ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("allocate").requires(StockCommands::admin))
                                                .then(
                                                   Commands.argument("ticker", StringArgumentType.word())
                                                      .suggests(ViceSuggestionApi::stockTickers)
                                                      .then(
                                                         ((LiteralArgumentBuilder)Commands.literal("player")
                                                               .then(
                                                                  Commands.argument("player", StringArgumentType.word())
                                                                     .then(
                                                                        Commands.argument("quantity", LongArgumentType.longArg(1L))
                                                                           .executes(
                                                                              c -> treasuryAllocate(
                                                                                 (CommandSourceStack)c.getSource(),
                                                                                 str(c, "ticker"),
                                                                                 resolvePlayerOwner((CommandSourceStack)c.getSource(), str(c, "player")),
                                                                                 LongArgumentType.getLong(c, "quantity")
                                                                              )
                                                                           )
                                                                     )
                                                               ))
                                                            .then(
                                                               Commands.literal("company")
                                                                  .then(
                                                                     Commands.argument("company", StringArgumentType.word())
                                                                        .then(
                                                                           Commands.argument("quantity", LongArgumentType.longArg(1L))
                                                                              .executes(
                                                                                 c -> treasuryAllocate(
                                                                                    (CommandSourceStack)c.getSource(),
                                                                                    str(c, "ticker"),
                                                                                    "company:" + str(c, "company"),
                                                                                    LongArgumentType.getLong(c, "quantity")
                                                                                 )
                                                                              )
                                                                        )
                                                                  )
                                                            )
                                                      )
                                                ))
                                             .then(
                                                ((LiteralArgumentBuilder)Commands.literal("cancel").requires(StockCommands::admin))
                                                   .then(
                                                      Commands.argument("ticker", StringArgumentType.word())
                                                         .suggests(ViceSuggestionApi::stockTickers)
                                                         .executes(c -> treasuryCancel((CommandSourceStack)c.getSource(), str(c, "ticker")))
                                                   )
                                             )
                                       ))
                                    .then(
                                       ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                               "ipo"
                                                            )
                                                            .then(
                                                               Commands.literal("wizard")
                                                                  .executes(
                                                                     c -> {
                                                                        msg(
                                                                           (CommandSourceStack)c.getSource(),
                                                                           "§bIPO Wizard§7: 1) create exchange/company/account, 2) /stock ipo create <ticker> <quantity> <price> <start> <end>, 3) /stock ipo subscribe, 4) /stock ipo allocate."
                                                                        );
                                                                        return 1;
                                                                     }
                                                                  )
                                                            ))
                                                         .then(
                                                            ((LiteralArgumentBuilder)Commands.literal("create").requires(StockCommands::admin))
                                                               .then(
                                                                  Commands.argument("ticker", StringArgumentType.word())
                                                                     .then(
                                                                        Commands.argument("quantity", LongArgumentType.longArg(1L))
                                                                           .then(
                                                                              Commands.argument("price", DoubleArgumentType.doubleArg(0.01))
                                                                                 .then(
                                                                                    Commands.argument("start", StringArgumentType.word())
                                                                                       .then(
                                                                                          Commands.argument("end", StringArgumentType.word())
                                                                                             .executes(
                                                                                                c -> ipoCreateSimple(
                                                                                                   (CommandSourceStack)c.getSource(),
                                                                                                   str(c, "ticker"),
                                                                                                   LongArgumentType.getLong(c, "quantity"),
                                                                                                   DoubleArgumentType.getDouble(c, "price"),
                                                                                                   str(c, "start"),
                                                                                                   str(c, "end")
                                                                                                )
                                                                                             )
                                                                                       )
                                                                                 )
                                                                           )
                                                                     )
                                                               )
                                                         ))
                                                      .then(
                                                         ((LiteralArgumentBuilder)Commands.literal("create-legacy").requires(StockCommands::admin))
                                                            .then(
                                                               Commands.argument("exchange", StringArgumentType.word())
                                                                  .suggests(ViceSuggestionApi::stockExchanges)
                                                                  .then(
                                                                     Commands.argument("company", StringArgumentType.word())
                                                                        .suggests(ViceSuggestionApi::companies)
                                                                        .then(
                                                                           Commands.argument("ticker", StringArgumentType.word())
                                                                              .then(
                                                                                 Commands.argument("shares", LongArgumentType.longArg(1L))
                                                                                    .then(
                                                                                       Commands.argument("price", DoubleArgumentType.doubleArg(0.01))
                                                                                          .executes(
                                                                                             c -> ipoCreate(
                                                                                                (CommandSourceStack)c.getSource(),
                                                                                                str(c, "exchange"),
                                                                                                str(c, "company"),
                                                                                                str(c, "ticker"),
                                                                                                LongArgumentType.getLong(c, "shares"),
                                                                                                DoubleArgumentType.getDouble(c, "price")
                                                                                             )
                                                                                          )
                                                                                    )
                                                                              )
                                                                        )
                                                                  )
                                                            )
                                                      ))
                                                   .then(
                                                      ((LiteralArgumentBuilder)Commands.literal("open").requires(StockCommands::admin))
                                                         .then(
                                                            Commands.argument("ticker", StringArgumentType.word())
                                                               .suggests(ViceSuggestionApi::stockTickers)
                                                               .executes(c -> ipoStatus((CommandSourceStack)c.getSource(), str(c, "ticker"), "OPEN"))
                                                         )
                                                   ))
                                                .then(
                                                   Commands.literal("subscribe")
                                                      .then(
                                                         Commands.argument("ticker", StringArgumentType.word())
                                                            .suggests(ViceSuggestionApi::stockTickers)
                                                            .then(
                                                               Commands.argument("shares", LongArgumentType.longArg(1L))
                                                                  .then(
                                                                     Commands.argument("cashAccount", StringArgumentType.word())
                                                                        .suggests(ViceSuggestionApi::accounts)
                                                                        .executes(
                                                                           c -> ipoSubscribe(
                                                                              (CommandSourceStack)c.getSource(),
                                                                              str(c, "ticker"),
                                                                              LongArgumentType.getLong(c, "shares"),
                                                                              str(c, "cashAccount")
                                                                           )
                                                                        )
                                                                  )
                                                            )
                                                      )
                                                ))
                                             .then(
                                                ((LiteralArgumentBuilder)Commands.literal("allocate").requires(StockCommands::admin))
                                                   .then(
                                                      Commands.argument("ticker", StringArgumentType.word())
                                                         .suggests(ViceSuggestionApi::stockTickers)
                                                         .executes(c -> ipoAllocate((CommandSourceStack)c.getSource(), str(c, "ticker")))
                                                   )
                                             ))
                                          .then(
                                             ((LiteralArgumentBuilder)Commands.literal("cancel").requires(StockCommands::admin))
                                                .then(
                                                   Commands.argument("ticker", StringArgumentType.word())
                                                      .suggests(ViceSuggestionApi::stockTickers)
                                                      .executes(c -> ipoStatus((CommandSourceStack)c.getSource(), str(c, "ticker"), "CANCELLED"))
                                                )
                                          )
                                    ))
                                 .then(
                                    ((LiteralArgumentBuilder)Commands.literal("dividend")
                                          .then(
                                             Commands.literal("preview")
                                                .then(
                                                   Commands.argument("ticker", StringArgumentType.word())
                                                      .suggests(ViceSuggestionApi::stockTickers)
                                                      .then(
                                                         Commands.argument("amountPerShare", DoubleArgumentType.doubleArg(0.01))
                                                            .executes(
                                                               c -> dividendPreview(
                                                                  (CommandSourceStack)c.getSource(),
                                                                  str(c, "ticker"),
                                                                  DoubleArgumentType.getDouble(c, "amountPerShare")
                                                               )
                                                            )
                                                      )
                                                )
                                          ))
                                       .then(
                                          Commands.argument("ticker", StringArgumentType.word())
                                             .suggests(ViceSuggestionApi::stockTickers)
                                             .then(
                                                Commands.argument("amountPerShare", DoubleArgumentType.doubleArg(0.01))
                                                   .then(
                                                      Commands.argument("fromAccount", StringArgumentType.word())
                                                         .suggests(ViceSuggestionApi::accounts)
                                                         .executes(
                                                            c -> dividend(
                                                               (CommandSourceStack)c.getSource(),
                                                               str(c, "ticker"),
                                                               DoubleArgumentType.getDouble(c, "amountPerShare"),
                                                               str(c, "fromAccount")
                                                            )
                                                         )
                                                   )
                                             )
                                       )
                                 ))
                              .then(
                                 ((LiteralArgumentBuilder)Commands.literal("split").requires(StockCommands::admin))
                                    .then(
                                       Commands.argument("ticker", StringArgumentType.word())
                                          .suggests(ViceSuggestionApi::stockTickers)
                                          .then(
                                             Commands.argument("ratio", DoubleArgumentType.doubleArg(0.01))
                                                .executes(c -> split((CommandSourceStack)c.getSource(), str(c, "ticker"), DoubleArgumentType.getDouble(c, "ratio")))
                                          )
                                    )
                              ))
                           .then(
                              ((LiteralArgumentBuilder)Commands.literal("issue-shares").requires(StockCommands::admin))
                                 .then(
                                    Commands.argument("ticker", StringArgumentType.word())
                                       .suggests(ViceSuggestionApi::stockTickers)
                                       .then(
                                          Commands.argument("amount", LongArgumentType.longArg(1L))
                                             .executes(c -> issueShares((CommandSourceStack)c.getSource(), str(c, "ticker"), LongArgumentType.getLong(c, "amount")))
                                       )
                                 )
                           ))
                        .then(
                           ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("buyback")
                                    .then(
                                       ((LiteralArgumentBuilder)Commands.literal("announce").requires(StockCommands::admin))
                                          .then(
                                             Commands.argument("ticker", StringArgumentType.word())
                                                .suggests(ViceSuggestionApi::stockTickers)
                                                .then(
                                                   Commands.argument("quantity", LongArgumentType.longArg(1L))
                                                      .then(
                                                         Commands.argument("maxPrice", DoubleArgumentType.doubleArg(0.01))
                                                            .then(
                                                               Commands.argument("fromAccount", StringArgumentType.word())
                                                                  .suggests(ViceSuggestionApi::accounts)
                                                                  .executes(
                                                                     c -> buybackAnnounce(
                                                                        (CommandSourceStack)c.getSource(),
                                                                        str(c, "ticker"),
                                                                        LongArgumentType.getLong(c, "quantity"),
                                                                        DoubleArgumentType.getDouble(c, "maxPrice"),
                                                                        str(c, "fromAccount")
                                                                     )
                                                                  )
                                                            )
                                                      )
                                                )
                                          )
                                    ))
                                 .then(
                                    ((LiteralArgumentBuilder)Commands.literal("execute").requires(StockCommands::admin))
                                       .then(
                                          Commands.argument("ticker", StringArgumentType.word())
                                             .suggests(ViceSuggestionApi::stockTickers)
                                             .executes(c -> buybackExecute((CommandSourceStack)c.getSource(), str(c, "ticker")))
                                       )
                                 ))
                              .then(
                                 ((LiteralArgumentBuilder)Commands.literal("cancel").requires(StockCommands::admin))
                                    .then(
                                       Commands.argument("ticker", StringArgumentType.word())
                                          .suggests(ViceSuggestionApi::stockTickers)
                                          .executes(c -> buybackCancel((CommandSourceStack)c.getSource(), str(c, "ticker")))
                                    )
                              )
                        ))
                     .then(
                        ((LiteralArgumentBuilder)Commands.literal("suspension")
                              .then(
                                 Commands.literal("info")
                                    .then(
                                       Commands.argument("ticker", StringArgumentType.word())
                                          .suggests(ViceSuggestionApi::stockTickers)
                                          .executes(c -> suspensionInfo((CommandSourceStack)c.getSource(), str(c, "ticker")))
                                    )
                              ))
                           .then(Commands.literal("list").executes(c -> suspensionList((CommandSourceStack)c.getSource())))
                     ))
                  .then(
                     Commands.literal("events")
                        .then(
                           Commands.argument("ticker", StringArgumentType.word())
                              .suggests(ViceSuggestionApi::stockTickers)
                              .executes(c -> news((CommandSourceStack)c.getSource(), str(c, "ticker")))
                        )
                  )
            )
      );
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                            "market"
                                                         )
                                                         .requires(StockCommands::stockCommandAccess))
                                                      .executes(c -> marketHome((CommandSourceStack)c.getSource())))
                                                   .then(Commands.literal("list").executes(c -> {
                                                      listSecurities((CommandSourceStack)c.getSource());
                                                      return 1;
                                                   })))
                                                .then(
                                                   Commands.literal("quote")
                                                      .then(
                                                         Commands.argument("ticker", StringArgumentType.word())
                                                            .suggests(ViceSuggestionApi::stockTickers)
                                                            .executes(c -> quote((CommandSourceStack)c.getSource(), str(c, "ticker")))
                                                      )
                                                ))
                                             .then(
                                                Commands.literal("info")
                                                   .then(
                                                      Commands.argument("ticker", StringArgumentType.word())
                                                         .suggests(ViceSuggestionApi::stockTickers)
                                                         .executes(c -> quote((CommandSourceStack)c.getSource(), str(c, "ticker")))
                                                   )
                                             ))
                                          .then(
                                             Commands.literal("performance")
                                                .then(
                                                   Commands.argument("ticker", StringArgumentType.word())
                                                      .suggests(ViceSuggestionApi::stockTickers)
                                                      .executes(c -> performance((CommandSourceStack)c.getSource(), str(c, "ticker")))
                                                )
                                          ))
                                       .then(
                                          Commands.literal("valuation")
                                             .then(
                                                Commands.argument("ticker", StringArgumentType.word())
                                                   .suggests(ViceSuggestionApi::stockTickers)
                                                   .executes(c -> valuation((CommandSourceStack)c.getSource(), str(c, "ticker")))
                                             )
                                       ))
                                    .then(
                                       Commands.literal("validation")
                                          .then(
                                             Commands.argument("ticker", StringArgumentType.word())
                                                .suggests(ViceSuggestionApi::stockTickers)
                                                .executes(c -> validation((CommandSourceStack)c.getSource(), str(c, "ticker")))
                                          )
                                    ))
                                 .then(
                                    Commands.literal("validate")
                                       .then(
                                          Commands.argument("ticker", StringArgumentType.word())
                                             .suggests(ViceSuggestionApi::stockTickers)
                                             .executes(c -> validation((CommandSourceStack)c.getSource(), str(c, "ticker")))
                                       )
                                 ))
                              .then(
                                 Commands.literal("depth")
                                    .then(
                                       Commands.argument("ticker", StringArgumentType.word())
                                          .suggests(ViceSuggestionApi::stockTickers)
                                          .executes(c -> depth((CommandSourceStack)c.getSource(), str(c, "ticker")))
                                    )
                              ))
                           .then(
                              Commands.literal("trades")
                                 .then(
                                    Commands.argument("ticker", StringArgumentType.word())
                                       .suggests(ViceSuggestionApi::stockTickers)
                                       .executes(c -> history((CommandSourceStack)c.getSource(), str(c, "ticker")))
                                 )
                           ))
                        .then(
                           Commands.literal("history")
                              .then(
                                 Commands.argument("ticker", StringArgumentType.word())
                                    .suggests(ViceSuggestionApi::stockTickers)
                                    .executes(c -> history((CommandSourceStack)c.getSource(), str(c, "ticker")))
                              )
                        ))
                     .then(
                        ((LiteralArgumentBuilder)Commands.literal("news").executes(c -> news((CommandSourceStack)c.getSource(), null)))
                           .then(
                              Commands.argument("ticker", StringArgumentType.word())
                                 .suggests(ViceSuggestionApi::stockTickers)
                                 .executes(c -> news((CommandSourceStack)c.getSource(), str(c, "ticker")))
                           )
                     ))
                  .then(Commands.literal("top").executes(c -> top((CommandSourceStack)c.getSource()))))
               .then(
                  Commands.literal("risk")
                     .then(
                        Commands.argument("ticker", StringArgumentType.word())
                           .suggests(ViceSuggestionApi::stockTickers)
                           .executes(c -> integrity((CommandSourceStack)c.getSource(), str(c, "ticker")))
                     )
               ))
            .then(
               ((LiteralArgumentBuilder)Commands.literal("integrity").executes(c -> marketIntegrity((CommandSourceStack)c.getSource())))
                  .then(Commands.literal("scan").executes(c -> marketIntegrity((CommandSourceStack)c.getSource())))
            )
      );
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                              "portfolio"
                           )
                           .requires(StockCommands::stockCommandAccess))
                        .executes(c -> portfolio((CommandSourceStack)c.getSource())))
                     .then(Commands.literal("holdings").executes(c -> portfolio((CommandSourceStack)c.getSource()))))
                  .then(Commands.literal("value").executes(c -> portfolioValue((CommandSourceStack)c.getSource()))))
               .then(Commands.literal("history").executes(c -> portfolioHistory((CommandSourceStack)c.getSource()))))
            .then(
               Commands.literal("transfer")
                  .then(
                     Commands.argument("targetOwnerRef", StringArgumentType.string())
                        .then(
                           Commands.argument("ticker", StringArgumentType.word())
                              .suggests(ViceSuggestionApi::stockTickers)
                              .then(
                                 Commands.argument("quantity", LongArgumentType.longArg(1L))
                                    .executes(
                                       c -> portfolioTransfer(
                                          (CommandSourceStack)c.getSource(), str(c, "targetOwnerRef"), str(c, "ticker"), LongArgumentType.getLong(c, "quantity")
                                       )
                                    )
                              )
                        )
                  )
            )
      );
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("broker").requires(StockCommands::stockCommandAccess))
               .then(
                  ((LiteralArgumentBuilder)Commands.literal("enable-bank").requires(StockCommands::admin))
                     .then(
                        Commands.argument("bank", StringArgumentType.word())
                           .suggests(ViceSuggestionApi::banks)
                           .executes(c -> brokerEnableBank((CommandSourceStack)c.getSource(), str(c, "bank")))
                     )
               ))
            .then(
               ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("account")
                           .then(
                              Commands.literal("open")
                                 .then(
                                    Commands.argument("bank", StringArgumentType.word())
                                       .suggests(ViceSuggestionApi::banks)
                                       .then(
                                          Commands.argument("cashAccount", StringArgumentType.word())
                                             .suggests(ViceSuggestionApi::accounts)
                                             .executes(c -> brokerOpen((CommandSourceStack)c.getSource(), str(c, "bank"), str(c, "cashAccount")))
                                       )
                                 )
                           ))
                        .then(Commands.literal("list").executes(c -> brokerList((CommandSourceStack)c.getSource()))))
                     .then(
                        Commands.literal("info")
                           .then(
                              Commands.argument("brokerAccount", StringArgumentType.word())
                                 .suggests(ViceSuggestionApi::brokerAccounts)
                                 .executes(c -> brokerInfo((CommandSourceStack)c.getSource(), str(c, "brokerAccount")))
                           )
                     ))
                  .then(
                     Commands.literal("close")
                        .then(
                           Commands.argument("brokerAccount", StringArgumentType.word())
                              .suggests(ViceSuggestionApi::brokerAccounts)
                              .executes(c -> brokerClose((CommandSourceStack)c.getSource(), str(c, "brokerAccount")))
                        )
                  )
            )
      );
   }

   private static String str(CommandContext<CommandSourceStack> c, String n) {
      return StringArgumentType.getString(c, n);
   }

   private static String resolvePlayerOwner(CommandSourceStack s, String q) {
      String ref = VicePersonDirectory.INSTANCE.resolvePlayerRef(q, s.getServer());
      return ref == null ? "player:" + q : ref;
   }

   private static boolean admin(CommandSourceStack s) {
      return ViceGameplayAuthorityService.canRun(s, "stock_exchange_officer", "stock_exchange", "listable_security_issuer", "financial_regulator");
   }

   private static boolean stockCommandAccess(CommandSourceStack s) {
      if (admin(s)) {
         return true;
      }

      try {
         ServerPlayer p = s.getPlayerOrException();
         ViceInternetAccessService.Decision d = ViceInternetAccessService.canUseInternet(p, s.getLevel(), InternetUseCase.STOCK_TRADING);
         return d.allowed();
      } catch (Exception e) {
         return false;
      }
   }

   private static boolean requireStockInternet(CommandSourceStack s) {
      if (admin(s)) {
         return true;
      }

      try {
         ServerPlayer p = s.getPlayerOrException();
         ViceInternetAccessService.Decision r = ViceInternetAccessService.useInternet(p, s.getLevel(), InternetUseCase.STOCK_TRADING, 1);
         if (r.allowed()) {
            return true;
         }

         msg(
            s,
            "§cStock market access requires mobile internet. §7"
               + r.message()
               + "\n§7Requirement: active SIM, internet plan, 3G+ network, at least 15% signal, and available data."
         );
         return false;
      } catch (Exception e) {
         msg(s, "§cStock market access requires a real online player with mobile internet. Admins may run stock infrastructure commands without internet.");
         return false;
      }
   }

   private static boolean useStockInternet(CommandSourceStack s, String service, int mb, int minSignal, String minNetwork) {
      if (admin(s)) {
         return true;
      }

      try {
         ServerPlayer p = s.getPlayerOrException();
         ViceInternetAccessService.Decision r = ViceInternetAccessService.useInternet(p, s.getLevel(), InternetUseCase.STOCK_TRADING, Math.max(0, mb));
         if (r.allowed()) {
            return true;
         }

         String current = r.profile() == null
            ? "unknown"
            : r.profile().connection().networkType()
               + " "
               + r.profile().connection().signal()
               + "% signal, data remaining "
               + r.profile().remainingMb()
               + " MB";
         msg(s, "§c" + service + " requires mobile internet. §7" + r.message() + "\n§7Current: " + current);
         return false;
      } catch (Exception e) {
         msg(s, "§c" + service + " requires mobile internet for non-admin players.");
         return false;
      }
   }

   private static int networkRank(String n) {
      if (n == null) {
         return 0;
      }

      return switch (n.toUpperCase(Locale.ROOT)) {
         case "2G" -> 1;
         case "3G" -> 2;
         case "4G" -> 3;
         case "5G" -> 4;
         default -> 0;
      };
   }

   private static void msg(CommandSourceStack s, String m) {
      s.sendSuccess(() -> Component.literal(m), false);
   }

   private static long minor(double d) {
      return Math.round(d * 100.0);
   }

   private static String money(long m, String c) {
      return MoneyState.formatAmount(m, c);
   }

   private static String owner(CommandSourceStack s) {
      try {
         return "player:" + s.getPlayerOrException().getUUID();
      } catch (Exception e) {
         return "system:console";
      }
   }

   private static int exchangeCreate(CommandSourceStack src, String code, String name, String jur) {
      code = code.toUpperCase(Locale.ROOT);
      if (StockState.INSTANCE.exchanges.containsKey(code)) {
         msg(src, "§cExchange already exists.");
         return 0;
      }

      String institutionId = "stock_exchange_" + code.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]+", "_");
      UUID owner = null;

      try {
         owner = src.getPlayerOrException().getUUID();
      } catch (Exception var10) {
      }

      ViceCoreState.Institution inst = ViceInstitutionApi.ensureInstitution(
         institutionId, ViceCoreState.InstitutionType.STOCK_EXCHANGE, name, owner, "vice-stock"
      );
      ViceCapabilityService.attach(inst.id, "stock_exchange", "vice-stock", "vice-stock");
      ViceCapabilityService.attach(inst.id, "can_own_bank_account", "vice-stock", "vice-stock");
      if (inst.metadata == null) {
         inst.metadata = new LinkedHashMap<>();
      }

      inst.metadata.put("stockExchangeCode", code);
      ViceCoreState.Jurisdiction jurisdiction = ViceJurisdictionService.findJurisdiction(jur);
      if (jurisdiction != null) {
         inst.jurisdictionId = jurisdiction.id;
         jur = jurisdiction.id;
      }

      String currency = resolveExchangeCurrency(jur, null);
      if (currency == null) {
         msg(
            src,
            "§cCould not infer an exchange currency from this jurisdiction. Create a currency/bank first or set it after creation with /stock exchange currency set "
               + code
               + " <currency>."
         );
         return 0;
      } else {
         StockState.Exchange e = new StockState.Exchange();
         e.code = code;
         e.displayName = name;
         e.coreInstitutionId = inst.id;
         e.jurisdictionId = jur;
         e.currency = currency;
         StockState.INSTANCE.exchanges.put(code, e);
         StockState.INSTANCE.event(null, "EXCHANGE_CREATED", name + " exchange created as Core institution " + inst.displayName + ".");
         StockState.INSTANCE.save();
         msg(
            src,
            "§aCreated exchange §f"
               + name
               + " §8("
               + code
               + ")\n§7Core institution: §f"
               + inst.displayName
               + " §8(institution:"
               + inst.id
               + ")\n§7Currency: §f"
               + currency
               + "\n§7Create exchange-owned accounts with §f/account create-for <bank> institution "
               + inst.id
               + " <type>"
         );
         return 1;
      }
   }

   private static int exchangeCreateFromInstitution(CommandSourceStack src, String code, String institution, String jur) {
      code = code.toUpperCase(Locale.ROOT);
      if (StockState.INSTANCE.exchanges.containsKey(code)) {
         msg(src, "§cExchange already exists.");
         return 0;
      }

      ViceCoreState.Institution inst = ViceInstitutionApi.get(institution);
      if (inst == null) {
         msg(src, "§cUnknown institution.");
         return 0;
      }

      if (!ViceCapabilityService.has(inst.id, "stock_exchange")) {
         msg(src, "§cInstitution must have stock_exchange capability before it can operate an exchange.");
         return 0;
      }

      ViceCoreState.Jurisdiction jurisdiction = ViceJurisdictionService.findJurisdiction(jur);
      if (jurisdiction != null) {
         inst.jurisdictionId = jurisdiction.id;
         jur = jurisdiction.id;
      }

      if (inst.metadata == null) {
         inst.metadata = new LinkedHashMap<>();
      }

      inst.metadata.put("stockExchangeCode", code);
      String currency = resolveExchangeCurrency(jur, null);
      if (currency == null) {
         msg(
            src,
            "§cCould not infer an exchange currency from this jurisdiction. Create a currency/bank first or set it after creation with /stock exchange currency set "
               + code
               + " <currency>."
         );
         return 0;
      } else {
         StockState.Exchange e = new StockState.Exchange();
         e.code = code;
         e.displayName = inst.displayName;
         e.coreInstitutionId = inst.id;
         e.jurisdictionId = jur;
         e.currency = currency;
         StockState.INSTANCE.exchanges.put(code, e);
         StockState.INSTANCE.event(null, "EXCHANGE_CREATED", inst.displayName + " exchange registered from existing Core institution.");
         StockState.INSTANCE.save();
         msg(
            src,
            "§aRegistered exchange §f"
               + inst.displayName
               + " §8("
               + code
               + ") §7from Core institution §8(institution:"
               + inst.id
               + ")\n§7Currency: §f"
               + currency
         );
         return 1;
      }
   }

   private static boolean validCurrency(String currency) {
      return currency != null && !currency.isBlank() && MoneyState.INSTANCE.currencies.containsKey(currency.toUpperCase(Locale.ROOT));
   }

   private static String normalizeCurrency(String currency) {
      return validCurrency(currency) ? currency.toUpperCase(Locale.ROOT) : null;
   }

   private static String resolveExchangeCurrency(String jurisdictionRef, String account) {
      String fromAccount = currencyFromAccount(account);
      if (fromAccount != null) {
         return fromAccount;
      }

      ViceCoreState.Jurisdiction j = ViceJurisdictionService.findJurisdiction(jurisdictionRef);
      if (j == null && jurisdictionRef != null) {
         j = ViceCoreState.INSTANCE.jurisdictions.get(jurisdictionRef);
      }

      if (j != null) {
         if (j.metadata != null) {
            for (String k : List.of("currency", "currencyCode", "defaultCurrency", "legalTender")) {
               String c = j.metadata.get(k);
               String n = normalizeCurrency(c);
               if (n != null) {
                  return n;
               }
            }
         }

         for (MoneyState.Bank b : MoneyState.INSTANCE.banks.values()) {
            if (b != null && (Objects.equals(b.jurisdictionId, j.id) || j.code != null && j.code.equalsIgnoreCase(b.countryCode))) {
               String n = normalizeCurrency(b.currency);
               if (n != null) {
                  return n;
               }
            }
         }
      }

      return MoneyState.INSTANCE.currencies.size() == 1 ? MoneyState.INSTANCE.currencies.keySet().iterator().next().toUpperCase(Locale.ROOT) : null;
   }

   private static String currencyFromAccount(String account) {
      if (account != null && !account.isBlank()) {
         MoneyState.Account a = MoneyState.INSTANCE.accounts.get(account);
         return a == null ? null : normalizeCurrency(a.currency);
      } else {
         return null;
      }
   }

   private static int exchangeCurrencySet(CommandSourceStack s, String code, String currency) {
      StockState.Exchange e = StockState.INSTANCE.exchange(code);
      if (e == null) {
         msg(s, "§cUnknown exchange.");
         return 0;
      }

      String cur = normalizeCurrency(currency);
      if (cur == null) {
         msg(s, "§cUnknown Economy currency. Create it with /currency create first, or use an existing currency.");
         return 0;
      }

      for (String acc : List.of(e.settlementAccount, e.feeAccount, e.marketMakerLiquidityAccount)) {
         String ac = currencyFromAccount(acc);
         if (ac != null && !ac.equals(cur)) {
            msg(
               s,
               "§cCannot set exchange currency to §f"
                  + cur
                  + "§c because linked account §f"
                  + acc
                  + "§c uses §f"
                  + ac
                  + "§c. Unlink/recreate matching accounts first."
            );
            return 0;
         }
      }

      e.currency = cur;
      syncListedSecurityCurrencies(e);
      StockState.INSTANCE.save();
      msg(s, "§aCurrency for §f" + e.displayName + " §aset to §f" + ViceDisplayApi.label("currency", cur));
      return 1;
   }

   private static void syncListedSecurityCurrencies(StockState.Exchange e) {
      if (e != null && validCurrency(e.currency)) {
         for (String id : e.listedSecurityIds) {
            StockState.ListedSecurity sec = StockState.INSTANCE.securities.get(id);
            if (sec != null && !validCurrency(sec.currency)) {
               sec.currency = e.currency;
            }
         }
      }
   }

   private static void listExchanges(CommandSourceStack s) {
      for (StockState.Exchange e : StockState.INSTANCE.exchanges.values()) {
         msg(
            s,
            "§b"
               + e.displayName
               + " §8"
               + e.code
               + " §7"
               + e.status
               + " §7Currency §f"
               + (validCurrency(e.currency) ? e.currency : "INVALID/UNSET")
               + " §7Price limit ±"
               + e.dailyPriceLimitPercent
               + "%"
         );
      }
   }

   private static int exchangeInfo(CommandSourceStack s, String code) {
      StockState.Exchange e = StockState.INSTANCE.exchange(code);
      if (e == null) {
         msg(s, "§cUnknown exchange.");
         return 0;
      } else {
         msg(
            s,
            "§b"
               + e.displayName
               + " §8("
               + e.code
               + ")\n§7Core institution: §f"
               + ViceDisplayApi.label("institution", e.coreInstitutionId)
               + " §8(institution:"
               + e.coreInstitutionId
               + ")\n§7Jurisdiction: §f"
               + ViceDisplayApi.label("jurisdiction", e.jurisdictionId)
               + "\n§7Status: §f"
               + e.status
               + "\n§7Currency: §f"
               + (validCurrency(e.currency) ? ViceDisplayApi.label("currency", e.currency) : "§cInvalid/Unset")
               + "\n§7Settlement: §f"
               + ViceDisplayApi.label("account", e.settlementAccount)
               + "\n§7Fee account: §f"
               + ViceDisplayApi.label("account", e.feeAccount)
               + "\n§7Market maker liquidity: §f"
               + ViceDisplayApi.label("account", e.marketMakerLiquidityAccount)
               + "\n§7Market maker: §f"
               + (e.marketMakerEnabled ? "enabled" : "disabled")
               + " §7spread "
               + e.marketMakerSpreadPercent
               + "% depth "
               + e.marketMakerDepthShares
         );
         return 1;
      }
   }

   private static int exchangeStatus(CommandSourceStack s, String code, String status) {
      StockState.Exchange e = StockState.INSTANCE.exchange(code);
      if (e == null) {
         msg(s, "§cUnknown exchange.");
         return 0;
      } else {
         e.status = status;
         StockState.INSTANCE.event(null, "EXCHANGE_STATUS", e.displayName + " is now " + status + ".");
         StockState.INSTANCE.save();
         msg(s, "§a" + e.displayName + " status: §f" + status);
         return 1;
      }
   }

   private static int setExchangeAccount(CommandSourceStack s, String code, String acc, boolean settlement) {
      return setExchangeAccount(s, code, acc, settlement ? "settlement" : "fee");
   }

   private static int setExchangeAccount(CommandSourceStack s, String code, String acc, String kind) {
      StockState.Exchange e = StockState.INSTANCE.exchange(code);
      if (e == null || MoneyState.INSTANCE.accounts.get(acc) == null) {
         msg(s, "§cUnknown exchange or account.");
         return 0;
      }

      if (e.coreInstitutionId == null || e.coreInstitutionId.isBlank()) {
         msg(s, "§cThis exchange has no Core institution link. Recreate or repair it before assigning accounts.");
         return 0;
      }

      if (!isExchangeOwnedOrAuthorizedAccount(e, acc)) {
         msg(
            s,
            "§cAccount must be owned by the exchange institution or an authorized linked institution. Required owner: §finstitution:"
               + e.coreInstitutionId
               + "§c. Actual owner: §f"
               + MoneyState.INSTANCE.accountOwnerRef(acc)
         );
         return 0;
      }

      MoneyState.Account account = MoneyState.INSTANCE.accounts.get(acc);
      if (account != null && validCurrency(account.currency)) {
         if (!validCurrency(e.currency)) {
            e.currency = account.currency.toUpperCase(Locale.ROOT);
         }

         if (!e.currency.equalsIgnoreCase(account.currency)) {
            msg(
               s,
               "§cCurrency mismatch. Exchange uses §f"
                  + e.currency
                  + "§c but this account uses §f"
                  + account.currency
                  + "§c. Use an exchange account in the same currency or change the exchange currency before listing securities."
            );
            return 0;
         }

         switch (kind) {
            case "settlement":
               e.settlementAccount = acc;
               break;
            case "fee":
               e.feeAccount = acc;
               break;
            case "liquidity":
               e.marketMakerLiquidityAccount = acc;
               break;
            default:
               msg(s, "§cUnknown exchange account type.");
               return 0;
         }

         syncListedSecurityCurrencies(e);
         StockState.INSTANCE.save();
         msg(
            s,
            "§a"
               + ("liquidity".equals(kind) ? "Market maker liquidity" : kind.substring(0, 1).toUpperCase(Locale.ROOT) + kind.substring(1))
               + " account set to §f"
               + ViceDisplayApi.label("account", acc)
               + " §7owned by §f"
               + MoneyState.INSTANCE.ownerDisplayForRef(MoneyState.INSTANCE.accountOwnerRef(acc))
               + " §7currency §f"
               + e.currency
         );
         return 1;
      } else {
         msg(s, "§cAccount has an invalid or unknown currency. Create/configure the currency in Economy first.");
         return 0;
      }
   }

   private static boolean isExchangeOwnedOrAuthorizedAccount(StockState.Exchange e, String acc) {
      String ownerRef = MoneyState.INSTANCE.accountOwnerRef(acc);
      if (ownerRef == null) {
         return false;
      } else {
         String required = "institution:" + e.coreInstitutionId;
         if (ownerRef.equals(required)) {
            return true;
         } else if (!ownerRef.startsWith("institution:") && !ownerRef.startsWith("authority:")) {
            return false;
         } else {
            String ownerId = ownerRef.substring(ownerRef.indexOf(58) + 1);
            ViceCoreState.Institution ownerInst = ViceInstitutionApi.get(ownerId);
            if (ownerInst == null) {
               return false;
            } else {
               return Objects.equals(ownerInst.parentInstitutionId, e.coreInstitutionId)
                  ? true
                  : ownerInst.metadata != null && e.coreInstitutionId.equals(ownerInst.metadata.get("authorizedStockExchangeAccountFor"));
            }
         }
      }
   }

   private static int priceLimitSet(CommandSourceStack s, String code, double pct) {
      StockState.Exchange e = StockState.INSTANCE.exchange(code);
      if (e == null) {
         msg(s, "§cUnknown exchange.");
         return 0;
      } else {
         e.dailyPriceLimitPercent = pct;
         StockState.INSTANCE.save();
         msg(s, "§aDaily price limit for §f" + e.displayName + " §ais now ±" + pct + "%.");
         return 1;
      }
   }

   private static int priceLimitInfo(CommandSourceStack s, String code) {
      StockState.Exchange e = StockState.INSTANCE.exchange(code);
      if (e == null) {
         msg(s, "§cUnknown exchange.");
         return 0;
      } else {
         msg(s, "§b" + e.displayName + " price limit: §f±" + e.dailyPriceLimitPercent + "% §7(reference: previous close, IPO price, or fair value)");
         return 1;
      }
   }

   private static int marketMaker(CommandSourceStack s, String code, String action, double val) {
      StockState.Exchange e = StockState.INSTANCE.exchange(code);
      if (e == null) {
         msg(s, "§cUnknown exchange.");
         return 0;
      }

      switch (action) {
         case "enable":
            if (e.marketMakerLiquidityAccount == null || e.marketMakerLiquidityAccount.isBlank()) {
               msg(s, "§cSet a market-maker liquidity account first: /stock exchange market-maker liquidity-account set " + e.code + " <account>");
               return 0;
            }

            e.marketMakerEnabled = true;
            break;
         case "disable":
            e.marketMakerEnabled = false;
            break;
         case "spread":
            e.marketMakerSpreadPercent = val;
            break;
         case "depth":
            e.marketMakerDepthShares = (long)val;
            break;
         case "exposure":
            e.marketMakerExposureLimitMinor = minor(val);
      }

      StockState.INSTANCE.placeMarketMakerQuotes();
      StockState.INSTANCE.save();
      msg(
         s,
         "§bMarket maker for §f"
            + e.displayName
            + "§b: "
            + (e.marketMakerEnabled ? "enabled" : "disabled")
            + " §7spread="
            + e.marketMakerSpreadPercent
            + "% depth="
            + e.marketMakerDepthShares
            + " exposure="
            + money(e.marketMakerExposureLimitMinor, e.currency)
            + "\n§7Liquidity account: §f"
            + ViceDisplayApi.label("account", e.marketMakerLiquidityAccount)
      );
      return 1;
   }

   private static StockCommands.CanonicalCompany resolveListedCompany(String ref) {
      if (ref != null && !ref.isBlank()) {
         MoneyState.Company economy = findEconomyCompany(ref);
         ViceCoreState.Institution core = ViceCoreState.INSTANCE.findCompany(ref);
         if (economy == null && core != null) {
            economy = findEconomyCompanyForCore(core.id);
         }

         if (economy == null) {
            return null;
         }

         if (economy.status != null && !economy.status.isBlank() && !"ACTIVE".equalsIgnoreCase(economy.status)) {
            return null;
         }

         if (core == null && economy.coreEntityId != null && !economy.coreEntityId.isBlank()) {
            core = ViceCoreState.INSTANCE.findCompany(economy.coreEntityId);
         }

         if (core == null) {
            core = ViceCoreState.INSTANCE.findCompany(economy.name);
         }

         if (core == null) {
            core = backfillCoreCompanyForEconomyCompany(economy);
         }

         if (core == null) {
            return null;
         }

         economy.coreEntityId = core.id;
         if (economy.jurisdictionId == null || economy.jurisdictionId.isBlank()) {
            economy.jurisdictionId = core.jurisdictionId;
         }

         MoneyState.INSTANCE.save();
         return new StockCommands.CanonicalCompany(core.id, safe(core.displayName, economy.name), economy.name);
      } else {
         return null;
      }
   }

   private static MoneyState.Company findEconomyCompany(String ref) {
      MoneyState.Company direct = MoneyState.INSTANCE.findCompany(ref);
      if (direct != null) {
         return direct;
      }

      for (MoneyState.Company c : MoneyState.INSTANCE.companies.values()) {
         if (c != null) {
            if (ref.equalsIgnoreCase(safe(c.coreEntityId, ""))) {
               return c;
            }

            ViceCoreState.Institution core = c.coreEntityId == null ? null : ViceCoreState.INSTANCE.findCompany(c.coreEntityId);
            if (core != null && (ref.equalsIgnoreCase(core.id) || ref.equalsIgnoreCase(safe(core.displayName, "")))) {
               return c;
            }
         }
      }

      return null;
   }

   private static MoneyState.Company findEconomyCompanyForCore(String coreId) {
      if (coreId != null && !coreId.isBlank()) {
         for (MoneyState.Company c : MoneyState.INSTANCE.companies.values()) {
            if (c != null && coreId.equals(c.coreEntityId)) {
               return c;
            }
         }

         ViceCoreState.Institution core = ViceCoreState.INSTANCE.findCompany(coreId);
         if (core != null) {
            for (MoneyState.Company c : MoneyState.INSTANCE.companies.values()) {
               if (c != null && c.name != null && c.name.equalsIgnoreCase(core.displayName)) {
                  return c;
               }
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private static ViceCoreState.Institution backfillCoreCompanyForEconomyCompany(MoneyState.Company c) {
      String code = jurisdictionCodeForCompany(c);
      if (code != null && !code.isBlank()) {
         UUID owner = null;

         try {
            if (c.owner != null && !c.owner.isBlank()) {
               owner = UUID.fromString(c.owner);
            }
         } catch (Exception var4) {
         }

         return ViceCompanyService.createCompany(c.name, code, owner, "vice-stock-migration");
      } else {
         return null;
      }
   }

   private static String jurisdictionCodeForCompany(MoneyState.Company c) {
      if (c == null) {
         return "";
      }

      if (c.jurisdictionId != null && !c.jurisdictionId.isBlank()) {
         ViceCoreState.Jurisdiction j = ViceCoreState.INSTANCE.jurisdictions.get(c.jurisdictionId);
         if (j != null && j.code != null && !j.code.isBlank()) {
            return j.code;
         }
      }

      for (String acct : companyAccounts(c)) {
         MoneyState.Account a = MoneyState.INSTANCE.accounts.get(acct);
         if (a != null && a.bank != null) {
            MoneyState.Bank b = MoneyState.INSTANCE.banks.get(a.bank);
            if (b != null && b.countryCode != null && !b.countryCode.isBlank()) {
               return b.countryCode;
            }
         }
      }

      return "";
   }

   private static Set<String> companyAccounts(MoneyState.Company c) {
      Set<String> out = new LinkedHashSet<>();
      if (c == null) {
         return out;
      }

      if (c.account != null && !c.account.isBlank()) {
         out.add(c.account);
      }

      if (c.defaultAccount != null && !c.defaultAccount.isBlank()) {
         out.add(c.defaultAccount);
      }

      if (c.accounts != null) {
         out.addAll(c.accounts);
      }

      return out;
   }

   private static String companyPrimaryAccount(MoneyState.Company c, String currency) {
      for (String acc : companyAccounts(c)) {
         MoneyState.Account a = MoneyState.INSTANCE.accounts.get(acc);
         if (a != null && !a.frozen && currency != null && currency.equalsIgnoreCase(a.currency)) {
            return acc;
         }
      }

      return null;
   }

   private static String safe(String a, String b) {
      return a != null && !a.isBlank() ? a : b;
   }

   private static int listCompany(CommandSourceStack s, String exCode, String company, String ticker, long shares, double price) {
      StockState.Exchange e = StockState.INSTANCE.exchange(exCode);
      if (e == null) {
         msg(s, "§cUnknown exchange.");
         return 0;
      }

      if (!validCurrency(e.currency)) {
         msg(
            s,
            "§cExchange has no valid Economy currency. Set one with /stock exchange currency set " + e.code + " <currency> or link a valid settlement account."
         );
         return 0;
      }

      StockCommands.CanonicalCompany c = resolveListedCompany(company);
      if (c == null) {
         msg(
            s,
            "§cCannot list company: §f"
               + company
               + " §cis not a real registered VICE company. Create/register the company first with the company registry/economy commands, then use its Core company id from autocomplete."
         );
         return 0;
      }

      ticker = ticker.toUpperCase(Locale.ROOT);
      if (StockState.INSTANCE.findSecurity(ticker) != null) {
         msg(s, "§cTicker already listed.");
         return 0;
      }

      for (StockState.ListedSecurity existing : StockState.INSTANCE.securities.values()) {
         if (existing != null
            && Objects.equals(existing.companyCoreId, c.coreId())
            && Objects.equals(existing.exchangeCode, e.code)
            && !"DELISTED".equalsIgnoreCase(existing.status)) {
            msg(
               s,
               "§c"
                  + c.displayName()
                  + " is already listed on §f"
                  + e.displayName
                  + "§c as §f"
                  + existing.ticker
                  + "§c. Delist it first or implement share classes before adding a second listing."
            );
            return 0;
         }
      }

      StockState.ListedSecurity sec = new StockState.ListedSecurity();
      sec.id = "SEC-" + e.code + "-" + ticker;
      sec.ticker = ticker;
      sec.displayName = c.displayName();
      sec.companyCoreId = c.coreId();
      sec.exchangeCode = e.code;
      sec.currency = e.currency;
      sec.issuedShares = shares;
      sec.treasuryShares = shares;
      sec.freeFloatShares = 0L;
      sec.ipoPriceMinor = minor(price);
      sec.lastPriceMinor = 0L;
      sec.previousCloseMinor = 0L;
      sec.metadata.put("phase", "LISTED_NO_REFERENCE_PRICE");
      sec.metadata.put("hasReferencePrice", "false");
      sec.createdAt = Instant.now().toString();
      sec.securityNumber = "VS" + Math.abs(Objects.hash(sec.id, sec.createdAt));
      StockState.INSTANCE.securities.put(sec.id, sec);
      e.listedSecurityIds.add(sec.id);
      addHolding(companyOwnerRef(sec), sec, shares, sec.ipoPriceMinor);
      StockState.INSTANCE
         .event(
            ticker,
            "LISTING",
            sec.displayName
               + " listed on "
               + e.displayName
               + ". Initial shares are held in company treasury until explicitly offered or allocated through IPO."
         );
      StockValuationEngine.valuation(sec);
      StockState.INSTANCE.save();
      msg(
         s,
         "§a"
            + sec.displayName
            + " listed on §f"
            + e.displayName
            + "§a as §f"
            + ticker
            + "§a with no market reference price yet.\n§7Issued shares: §f"
            + shares
            + " §7held by company treasury.\n§7Public float: §f0 §7(no shares are buyable until IPO allocation, a treasury offer, another holder selling, or valid market-maker inventory).\n§7To establish the initial reference price: §f/stock treasury offer "
            + ticker
            + " <quantity> <price>"
      );
      return 1;
   }

   private static String companyOwnerRef(StockState.ListedSecurity sec) {
      return "company:" + (sec == null ? "" : sec.companyCoreId);
   }

   private static int treasuryInfo(CommandSourceStack s, String ticker) {
      StockState.ListedSecurity sec = StockState.INSTANCE.findSecurity(ticker);
      if (sec == null) {
         msg(s, "§cUnknown ticker.");
         return 0;
      } else {
         long companyHolding = holdingQuantity(companyOwnerRef(sec), sec);
         long openTreasuryOffers = StockState.INSTANCE
            .orders
            .values()
            .stream()
            .filter(
               o -> o != null
                  && Objects.equals(o.securityId, sec.id)
                  && Objects.equals(o.ownerRef, companyOwnerRef(sec))
                  && "SELL".equals(o.side)
                  && ("OPEN".equals(o.status) || "PARTIAL_FILLED".equals(o.status))
            )
            .mapToLong(o -> Math.max(0L, o.remainingQuantity))
            .sum();
         msg(
            s,
            "§bTreasury for §f"
               + sec.displayName
               + " §7["
               + sec.ticker
               + "]\n§7Issued shares: §f"
               + sec.issuedShares
               + "\n§7Treasury shares: §f"
               + sec.treasuryShares
               + "\n§7Company portfolio holding: §f"
               + companyHolding
               + "\n§7Public/free float: §f"
               + sec.freeFloatShares
               + "\n§7Open treasury offers: §f"
               + openTreasuryOffers
               + "\n§8Issued shares are not automatically buyable. Use /stock treasury offer "
               + sec.ticker
               + " <quantity> <price> to place company-owned shares for sale."
         );
         return 1;
      }
   }

   private static int treasuryOffer(CommandSourceStack s, String ticker, long quantity, double price) {
      StockState.ListedSecurity sec = StockState.INSTANCE.findSecurity(ticker);
      if (sec == null) {
         msg(s, "§cUnknown ticker.");
         return 0;
      }

      StockState.Exchange ex = StockState.INSTANCE.exchange(sec.exchangeCode);
      if (ex == null) {
         msg(s, "§cSecurity has no valid exchange.");
         return 0;
      }

      if (!"ACTIVE".equalsIgnoreCase(sec.status)) {
         msg(s, "§cCannot offer treasury shares while the security is " + sec.status + ".");
         return 0;
      }

      String companyOwner = companyOwnerRef(sec);
      long available = Math.min(sec.treasuryShares, holdingQuantity(companyOwner, sec));
      if (quantity > available) {
         msg(s, "§cNot enough treasury shares. Available: §f" + available + "§c, requested: §f" + quantity);
         return 0;
      }

      long px = minor(price);
      boolean initialTreasuryOffering = !hasReferencePrice(sec);
      if (!initialTreasuryOffering && !withinLimit(sec, ex, px)) {
         msg(s, "§cTreasury offer rejected by daily price limit ±" + ex.dailyPriceLimitPercent + "%.");
         return 0;
      }

      MoneyState.Company econ = findEconomyCompanyForCore(sec.companyCoreId);
      String companyCash = companyPrimaryAccount(econ, sec.currency);
      if (companyCash == null) {
         msg(s, "§cTreasury offer requires a company cash/proceeds account in §f" + sec.currency + "§c.");
         return 0;
      }

      StockState.Order o = new StockState.Order();
      o.id = "TRO" + StockState.INSTANCE.nextOrder++;
      o.exchangeCode = ex.code;
      o.securityId = sec.id;
      o.ticker = sec.ticker;
      o.ownerRef = companyOwner;
      o.brokerAccountId = "COMPANY_TREASURY";
      o.cashAccount = companyCash;
      o.side = "SELL";
      o.type = "LIMIT";
      o.quantity = quantity;
      o.remainingQuantity = quantity;
      o.limitPriceMinor = px;
      o.currency = sec.currency;
      o.status = "OPEN";
      o.createdAt = Instant.now().toString();
      StockState.INSTANCE.orders.put(o.id, o);
      if (initialTreasuryOffering) {
         sec.metadata.put("phase", "INITIAL_OFFERING");
         sec.metadata.put("initialOfferingPriceMinor", Long.toString(px));
      }

      match(sec, o);
      if (o.remainingQuantity == 0L) {
         o.status = "FILLED";
      } else if (o.remainingQuantity < o.quantity) {
         o.status = "PARTIAL_FILLED";
      }

      StockState.INSTANCE
         .event(sec.ticker, "TREASURY_OFFER", sec.displayName + " treasury offered " + quantity + " shares at " + money(px, sec.currency) + ".");
      StockState.INSTANCE.save();
      msg(
         s,
         "§aTreasury offer placed for §f"
            + sec.displayName
            + " §7["
            + sec.ticker
            + "]\n§7Order: §f"
            + o.id
            + "\n§7Offered: §f"
            + quantity
            + " shares @ "
            + money(px, sec.currency)
            + "\n§7Remaining open: §f"
            + o.remainingQuantity
            + "\n§7Company proceeds account: §f"
            + ViceDisplayApi.label("account", companyCash)
            + (
               initialTreasuryOffering
                  ? "\n§aInitial offering accepted: no reference price existed, so daily price limits did not block the treasury offering."
                  : ""
            )
      );
      return 1;
   }

   private static int treasuryCancel(CommandSourceStack s, String ticker) {
      StockState.ListedSecurity sec = StockState.INSTANCE.findSecurity(ticker);
      if (sec == null) {
         msg(s, "§cUnknown ticker.");
         return 0;
      }

      int cancelled = 0;

      for (StockState.Order o : StockState.INSTANCE.orders.values()) {
         if (o != null
            && Objects.equals(o.securityId, sec.id)
            && Objects.equals(o.ownerRef, companyOwnerRef(sec))
            && "SELL".equals(o.side)
            && ("OPEN".equals(o.status) || "PARTIAL_FILLED".equals(o.status))) {
            o.status = "CANCELLED";
            cancelled++;
         }
      }

      StockState.INSTANCE.save();
      msg(s, "§aCancelled §f" + cancelled + " §atreasury offer order(s) for §f" + sec.displayName + "§a.");
      return 1;
   }

   private static int treasuryAllocate(CommandSourceStack s, String ticker, String targetRef, long quantity) {
      StockState.ListedSecurity sec = StockState.INSTANCE.findSecurity(ticker);
      if (sec == null) {
         msg(s, "§cUnknown ticker.");
         return 0;
      } else {
         String companyOwner = companyOwnerRef(sec);
         long available = Math.min(sec.treasuryShares, holdingQuantity(companyOwner, sec));
         if (quantity > 0L && quantity <= available) {
            addHolding(companyOwner, sec, -quantity, sec.lastPriceMinor);
            addHolding(targetRef, sec, quantity, sec.lastPriceMinor);
            sec.treasuryShares = Math.max(0L, sec.treasuryShares - quantity);
            sec.freeFloatShares = Math.min(sec.issuedShares, sec.freeFloatShares + quantity);
            StockState.INSTANCE
               .event(sec.ticker, "TREASURY_ALLOCATE", "Allocated " + quantity + " treasury shares to " + ViceDisplayApi.label("owner", targetRef) + ".");
            StockState.INSTANCE.save();
            msg(s, "§aAllocated §f" + quantity + " §a" + sec.ticker + " treasury shares to §f" + ViceDisplayApi.label("owner", targetRef));
            return 1;
         } else {
            msg(s, "§cNot enough treasury shares. Available: §f" + available);
            return 0;
         }
      }
   }

   private static int quote(CommandSourceStack s, String ticker) {
      StockState.ListedSecurity sec = StockState.INSTANCE.findSecurity(ticker);
      if (sec == null) {
         msg(s, "§cUnknown ticker.");
         return 0;
      } else {
         StockState.Exchange ex = StockState.INSTANCE.exchange(sec.exchangeCode);
         StockValuationEngine.Valuation v = StockValuationEngine.valuation(sec);
         long bid = best(sec, "BUY");
         long ask = best(sec, "SELL");
         double diff = (sec.lastPriceMinor - v.fairValuePerShareMinor()) * 100.0 / Math.max(1L, v.fairValuePerShareMinor());
         msg(
            s,
            "§b"
               + sec.displayName
               + " §7["
               + sec.ticker
               + "]\n§7Exchange: §f"
               + (ex == null ? sec.exchangeCode : ex.displayName)
               + "\n§7Status: §f"
               + sec.status
               + "\n\n§7Market Price: §f"
               + money(sec.lastPriceMinor, sec.currency)
               + " §8("
               + (sec.lastTradeAt == null ? "no recent trade" : age(sec.lastTradeAt))
               + ")\n§7Fair Value: §f"
               + money(v.fairValuePerShareMinor(), sec.currency)
               + "\n§7Indicative Price: §f"
               + money(v.indicativePriceMinor(), sec.currency)
               + "\n§7Difference: §f"
               + String.format(Locale.ROOT, "%+.1f%%", diff)
               + " vs fair value\n\n§7Performance: §f"
               + v.score().category()
               + ", "
               + Math.round(v.score().total())
               + "/100\n§7Trend: §f"
               + v.score().trend()
               + "\n§7Risk: §f"
               + v.score().risk()
               + "\n§7Liquidity: §f"
               + v.score().liquidity()
               + "\n\n§7Bid/Ask: §f"
               + (bid == 0L ? "-" : money(bid, sec.currency))
               + " / "
               + (ask == 0L ? "-" : money(ask, sec.currency))
               + "\n§7Spread: §f"
               + spread(bid, ask)
               + "\n§7Previous Close: §f"
               + money(sec.previousCloseMinor, sec.currency)
               + "\n§7Volume: §f"
               + sec.dayVolume
               + " shares\n§7Market Cap: §f"
               + money(sec.lastPriceMinor * sec.issuedShares, sec.currency)
               + warnings(sec, v)
               + "\n\n§fAssessment: §7"
               + assessment(sec, v, diff)
         );
         return 1;
      }
   }

   private static String warnings(StockState.ListedSecurity sec, StockValuationEngine.Valuation v) {
      String w = "";
      if ("Thin".equals(v.score().liquidity()) || "Illiquid".equals(v.score().liquidity())) {
         w = w + "\n§eWarning: low-volume price, unreliable valuation.";
      }

      if (sec.lastPriceMinor > v.fairValuePerShareMinor() * 2L) {
         w = w + "\n§eWarning: market price is far above calculated fair value.";
      }

      if (sec.marketIntegrityScore < 70.0) {
         w = w + "\n§cWarning: manipulation/integrity flags are active.";
      }

      return w;
   }

   private static String assessment(StockState.ListedSecurity sec, StockValuationEngine.Valuation v, double diff) {
      return sec.displayName
         + " is "
         + v.score().category().toLowerCase(Locale.ROOT)
         + " with "
         + v.score().risk().toLowerCase(Locale.ROOT)
         + " risk and trades "
         + (diff >= 0.0 ? "above" : "below")
         + " calculated fair value.";
   }

   private static int performance(CommandSourceStack s, String ticker) {
      StockState.ListedSecurity sec = StockState.INSTANCE.findSecurity(ticker);
      if (sec == null) {
         msg(s, "§cUnknown ticker.");
         return 0;
      } else {
         StockValuationEngine.Valuation v = StockValuationEngine.valuation(sec);
         StockValuationEngine.Score sc = v.score();
         StockState.CompanyFinancialSnapshot snap = StockValuationEngine.snapshot(sec.companyCoreId, sec.currency);
         String text = "§b"
            + sec.displayName
            + " performance breakdown:\n\n§7Revenue & Profit:       §f"
            + Math.round(sc.revenueProfit())
            + "/100\n§7Cash Reserve:           §f"
            + Math.round(sc.cash())
            + "/100\n§7Debt & Obligations:     §f"
            + Math.round(sc.debt())
            + "/100 §8(outstanding "
            + money(snap.debtMinor, sec.currency)
            + ", unpaid bills "
            + money(snap.unpaidBillsMinor, sec.currency)
            + ")\n§7Assets:                 §f"
            + Math.round(sc.asset())
            + "/100\n§7Compliance:             §f"
            + Math.round(sc.compliance())
            + "/100 §8(notices "
            + snap.overdueNoticeCount
            + ", failed payments "
            + snap.failedPaymentCount
            + ")\n§7Growth:                 §f"
            + Math.round(sc.growth())
            + "/100\n§7Market Liquidity:       §f"
            + Math.round(sc.marketLiquidity())
            + "/100\n§7Reputation:             §f"
            + Math.round(sc.reputation())
            + "/100\n§7Revenue Quality:        §f"
            + Math.round(sc.revenueQuality())
            + "/100\n§7Market Integrity:       §f"
            + Math.round(sc.integrity())
            + "/100\n\n§7Total: §f"
            + sc.category()
            + ", "
            + Math.round(sc.total())
            + "/100\n§7Trend/Risk: §f"
            + sc.trend()
            + " / "
            + sc.risk();
         msg(s, text);
         return 1;
      }
   }

   private static int valuation(CommandSourceStack s, String ticker) {
      StockState.ListedSecurity sec = StockState.INSTANCE.findSecurity(ticker);
      if (sec == null) {
         msg(s, "§cUnknown ticker.");
         return 0;
      } else {
         StockValuationEngine.Valuation v = StockValuationEngine.valuation(sec);
         msg(
            s,
            "§bFair Value Calculation for §f"
               + sec.displayName
               + " §7["
               + sec.ticker
               + "]\n§7Cash:                 §f"
               + money(v.cashMinor(), sec.currency)
               + "\n§7Recognized Assets:    §f"
               + money(v.assetsMinor(), sec.currency)
               + "\n§7Debt:                §f-"
               + money(v.debtMinor(), sec.currency)
               + "\n§7Profit Contribution:  §f"
               + money(v.profitContributionMinor(), sec.currency)
               + "\n§7Growth Adjustment:    §f"
               + money(v.growthAdjustmentMinor(), sec.currency)
               + "\n§7Risk Penalty:         §f-"
               + money(v.riskPenaltyMinor(), sec.currency)
               + "\n§7Liquidity Discount:   §f-"
               + money(v.liquidityDiscountMinor(), sec.currency)
               + "\n\n§7Fair Company Value:   §f"
               + money(v.fairValueMinor(), sec.currency)
               + "\n§7Shares Outstanding:   §f"
               + sec.issuedShares
               + "\n§7Fair Value / Share:   §f"
               + money(v.fairValuePerShareMinor(), sec.currency)
         );
         return 1;
      }
   }

   private static int validation(CommandSourceStack s, String ticker) {
      StockState.ListedSecurity sec = StockState.INSTANCE.findSecurity(ticker);
      if (sec == null) {
         msg(s, "§cUnknown ticker.");
         return 0;
      }

      StockState.Exchange ex = StockState.INSTANCE.exchange(sec.exchangeCode);
      StockValuationEngine.Valuation v = StockValuationEngine.valuation(sec);
      List<String> issues = new ArrayList<>();
      if (ex == null) {
         issues.add("Missing exchange reference");
      } else {
         if (ex.coreInstitutionId == null || ex.coreInstitutionId.isBlank()) {
            issues.add("Exchange has no Core institution link");
         }

         if (!validCurrency(ex.currency)) {
            issues.add("Exchange currency is invalid or missing");
         }

         if (ex.settlementAccount == null || MoneyState.INSTANCE.accounts.get(ex.settlementAccount) == null) {
            issues.add("Missing/invalid settlement account");
         }

         if (ex.feeAccount == null || MoneyState.INSTANCE.accounts.get(ex.feeAccount) == null) {
            issues.add("Missing/invalid fee account");
         }

         if (ex.marketMakerEnabled && (ex.marketMakerLiquidityAccount == null || MoneyState.INSTANCE.accounts.get(ex.marketMakerLiquidityAccount) == null)) {
            issues.add("Market maker enabled without a valid liquidity account");
         }
      }

      if (sec.companyCoreId != null && !sec.companyCoreId.isBlank()) {
         ViceCoreState.Institution companyInst = ViceCoreState.INSTANCE.findCompany(sec.companyCoreId);
         if (companyInst == null) {
            issues.add("Company ref is not a real canonical Core company: " + sec.companyCoreId);
         } else if (companyInst.status != ViceCoreState.InstitutionStatus.ACTIVE) {
            issues.add("Company is not active in Core: " + companyInst.status);
         }

         if (findEconomyCompanyForCore(companyInst == null ? sec.companyCoreId : companyInst.id) == null) {
            issues.add("No matching Economy company record for Core company: " + (companyInst == null ? sec.companyCoreId : companyInst.id));
         }
      } else {
         issues.add("Missing Core company reference");
      }

      if (!validCurrency(sec.currency)) {
         issues.add("Security currency is invalid or missing");
      }

      if (sec.issuedShares <= 0L) {
         issues.add("Issued shares must be greater than zero");
      }

      if (sec.freeFloatShares < 0L || sec.treasuryShares < 0L) {
         issues.add("Invalid share supply counts");
      }

      if (sec.marketIntegrityScore < 70.0) {
         issues.add("Market integrity warnings are active");
      }

      StringBuilder out = new StringBuilder("§bValidation for §f")
         .append(sec.displayName)
         .append(" §7[")
         .append(sec.ticker)
         .append("]")
         .append("\n§7Exchange: §f")
         .append(ex == null ? sec.exchangeCode : ex.displayName)
         .append("\n§7Currency: §f")
         .append(validCurrency(sec.currency) ? sec.currency : "§cInvalid/Unset")
         .append("\n§7Performance: §f")
         .append(v.score().category())
         .append(", ")
         .append(Math.round(v.score().total()))
         .append("/100")
         .append("\n§7Integrity: §f")
         .append(Math.round(v.score().integrity()))
         .append("/100")
         .append("\n§7Liquidity: §f")
         .append(v.score().liquidity());
      if (issues.isEmpty()) {
         out.append("\n§aValidation passed. No blocking stock setup issues found.");
      } else {
         out.append("\n§cIssues:");

         for (String issue : issues) {
            out.append("\n§c- §f").append(issue);
         }
      }

      msg(s, out.toString());
      return issues.isEmpty() ? 1 : 0;
   }

   private static int delist(CommandSourceStack s, String ticker) {
      StockState.ListedSecurity sec = StockState.INSTANCE.findSecurity(ticker);
      if (sec == null) {
         msg(s, "§cUnknown ticker.");
         return 0;
      } else {
         sec.status = "DELISTED";
         StockState.Exchange ex = StockState.INSTANCE.exchange(sec.exchangeCode);
         StockState.INSTANCE
            .orders
            .values()
            .stream()
            .filter(o -> Objects.equals(o.securityId, sec.id) && ("OPEN".equals(o.status) || "PARTIAL_FILLED".equals(o.status)))
            .forEach(o -> o.status = "CANCELLED");
         StockState.INSTANCE.event(sec.ticker, "DELIST", sec.displayName + " was delisted from " + (ex == null ? sec.exchangeCode : ex.displayName) + ".");
         StockState.INSTANCE.save();
         msg(s, "§cDelisted §f" + sec.displayName + " §7[" + sec.ticker + "]");
         return 1;
      }
   }

   private static int captable(CommandSourceStack s, String ticker) {
      StockState.ListedSecurity sec = StockState.INSTANCE.findSecurity(ticker);
      if (sec == null) {
         msg(s, "§cUnknown ticker.");
         return 0;
      } else {
         refreshShareholderControl(sec);
         long openSell = StockState.INSTANCE
            .orders
            .values()
            .stream()
            .filter(
               o -> o != null
                  && Objects.equals(o.securityId, sec.id)
                  && "SELL".equals(o.side)
                  && ("OPEN".equals(o.status) || "PARTIAL_FILLED".equals(o.status))
            )
            .mapToLong(o -> Math.max(0L, o.remainingQuantity))
            .sum();
         long makerInventory = holdingQuantity("system:market_maker", sec);
         long escrowInventory = StockState.INSTANCE
            .portfolios
            .values()
            .stream()
            .filter(p -> p != null && p.ownerRef != null && (p.ownerRef.contains("escrow") || p.ownerRef.contains("broker")))
            .mapToLong(p -> {
               StockState.Holding h = p.holdings.get(sec.id);
               return h == null ? 0L : h.quantity;
            })
            .sum();
         StringBuilder out = new StringBuilder("§bStock cap table\n")
            .append("§7Company: §f")
            .append(sec.displayName)
            .append("\n")
            .append("§7Ticker: §f")
            .append(sec.ticker)
            .append("\n")
            .append("§7Total issued: §f")
            .append(sec.issuedShares)
            .append("\n")
            .append("§7Treasury: §f")
            .append(sec.treasuryShares)
            .append("\n")
            .append("§7Public float: §f")
            .append(sec.freeFloatShares)
            .append("\n")
            .append("§7Founder locked: §f")
            .append(sec.metadata.getOrDefault("founderLockedShares", "0"))
            .append("\n")
            .append("§7Open sell orders: §f")
            .append(openSell)
            .append("\n")
            .append("§7Market maker inventory: §f")
            .append(makerInventory)
            .append("\n")
            .append("§7Broker/escrow inventory: §f")
            .append(escrowInventory)
            .append("\n\n§7Top holders:");
         StockState.INSTANCE
            .portfolios
            .values()
            .stream()
            .filter(p -> p != null && p.holdings.get(sec.id) != null && p.holdings.get(sec.id).quantity > 0L)
            .sorted((a, b) -> Long.compare(b.holdings.get(sec.id).quantity, a.holdings.get(sec.id).quantity))
            .limit(10L)
            .forEach(
               p -> {
                  long q = p.holdings.get(sec.id).quantity;
                  double pct = q * 100.0 / Math.max(1L, sec.issuedShares);
                  out.append("\n§8- §f")
                     .append(ViceDisplayApi.label("owner", p.ownerRef))
                     .append(" §7")
                     .append(q)
                     .append(" / ")
                     .append(String.format(Locale.ROOT, "%.2f", pct))
                     .append("%");
               }
            );
         msg(s, out.toString());
         return 1;
      }
   }

   private static int orderPreview(CommandSourceStack s, String side, String ticker, long qty, String type, double price) {
      StockState.ListedSecurity sec = StockState.INSTANCE.findSecurity(ticker);
      if (sec == null) {
         msg(s, "§cUnknown ticker.");
         return 0;
      }

      long limit = minor(price);
      long fillable = 0L;
      long total = 0L;

      for (StockState.Order o : StockState.INSTANCE
         .orders
         .values()
         .stream()
         .filter(
            ox -> ox != null
               && Objects.equals(ox.securityId, sec.id)
               && !Objects.equals(ox.side, side)
               && ("OPEN".equals(ox.status) || "PARTIAL_FILLED".equals(ox.status))
               && ox.remainingQuantity > 0L
         )
         .sorted((a, b) -> "BUY".equals(side) ? Long.compare(a.limitPriceMinor, b.limitPriceMinor) : Long.compare(b.limitPriceMinor, a.limitPriceMinor))
         .toList()) {
         long px = o.limitPriceMinor;
         if (!"LIMIT".equals(type) || (!"BUY".equals(side) || px <= limit) && (!"SELL".equals(side) || px >= limit)) {
            long q = Math.min(qty - fillable, o.remainingQuantity);
            if (q <= 0L) {
               break;
            }

            fillable += q;
            total += q * px;
         }
      }

      long fees = Math.max(0L, Math.round(total * 0.0025));
      long taxes = 0L;
      boolean internet = admin(s);
      String internetMsg = admin(s) ? "admin/authority bypass" : "not checked";

      try {
         ViceInternetAccessService.Decision r = ViceInternetAccessService.canUseInternet(s.getPlayerOrException(), s.getLevel(), InternetUseCase.STOCK_TRADING);
         internet = r.allowed();
         internetMsg = r.message();
      } catch (Exception var23) {
      }

      String liquidityReason = fillable >= qty ? "enough matching liquidity is visible now" : "liquidity is insufficient at the requested price/book depth";
      msg(
         s,
         "§bOrder preview §f"
            + side
            + " "
            + qty
            + " "
            + sec.ticker
            + "\n§7Order type: §f"
            + type
            + ("LIMIT".equals(type) ? " " + money(limit, sec.currency) : "")
            + "\n§7Immediately fillable: §f"
            + fillable
            + "\n§7Estimated gross: §f"
            + money(total, sec.currency)
            + "\n§7Estimated fees: §f"
            + money(fees, sec.currency)
            + "\n§7Estimated taxes: §f"
            + money(taxes, sec.currency)
            + "\n§7Unfilled remainder: §f"
            + Math.max(0L, qty - fillable)
            + "\n§7Liquidity: §f"
            + liquidityReason
            + "\n§7Mobile internet: §f"
            + (internet ? "available" : "required/unavailable")
            + " §8"
            + internetMsg
      );
      return 1;
   }

   private static int place(CommandSourceStack s, String side, String ticker, long qty, String type, double price) {
      StockState.ListedSecurity sec = StockState.INSTANCE.findSecurity(ticker);
      if (sec == null) {
         msg(s, "§cUnknown ticker.");
         return 0;
      }

      if (!"ACTIVE".equals(sec.status)) {
         msg(s, "§c" + sec.displayName + " is not trading: " + sec.status);
         return 0;
      }

      StockState.Exchange ex = StockState.INSTANCE.exchange(sec.exchangeCode);
      if (ex == null || !"OPEN".equals(ex.status)) {
         msg(s, "§cExchange is not open.");
         return 0;
      }

      if (!validCurrency(sec.currency)) {
         msg(s, "§cSecurity has no valid Economy currency. Run /stock validation " + sec.ticker);
         return 0;
      }

      String ownerRef = owner(s);
      String cash = resolveTradingCashAccount(s, ownerRef, sec.currency);
      if (cash == null) {
         msg(
            s,
            "§cNo usable trading cash account found. Set an express card/account in the same currency or open a broker account with /broker account open <bank> <cashAccount>."
         );
         return 0;
      }

      long px = minor(price);
      if ("LIMIT".equals(type) && !withinLimit(sec, ex, px)) {
         msg(s, "§cOrder rejected by daily price limit ±" + ex.dailyPriceLimitPercent + "%.");
         return 0;
      }

      if ("SELL".equals(side) && holdingQuantity(ownerRef, sec) < qty) {
         msg(s, "§cYou do not own enough shares to sell §f" + qty + " " + sec.ticker + "§c.");
         return 0;
      }

      if ("BUY".equals(side)) {
         long required = estimateBuyRequirement(sec, type, px, qty);
         MoneyState.Account a = MoneyState.INSTANCE.accounts.get(cash);
         if (a == null || a.balance < required) {
            msg(
               s,
               "§cInsufficient cash for this buy order. Required up to §f"
                  + money(required, sec.currency)
                  + "§c from §f"
                  + ViceDisplayApi.label("account", cash)
            );
            return 0;
         }
      }

      StockState.Order o = new StockState.Order();
      o.id = "ORD" + StockState.INSTANCE.nextOrder++;
      o.exchangeCode = ex.code;
      o.securityId = sec.id;
      o.ticker = sec.ticker;
      o.ownerRef = ownerRef;
      o.brokerAccountId = activeBrokerId(ownerRef, cash);
      o.cashAccount = cash;
      o.side = side;
      o.type = type;
      o.quantity = qty;
      o.remainingQuantity = qty;
      o.limitPriceMinor = px;
      o.currency = sec.currency;
      o.status = "OPEN";
      o.createdAt = Instant.now().toString();
      StockState.INSTANCE.orders.put(o.id, o);
      match(sec, o);
      long filledQuantity = o.quantity - o.remainingQuantity;
      if (o.remainingQuantity > 0L && "MARKET".equals(type)) {
         o.status = filledQuantity > 0L ? "PARTIAL_CANCELLED" : "CANCELLED";
      } else if (o.remainingQuantity == 0L) {
         o.status = "FILLED";
      } else if (filledQuantity > 0L) {
         o.status = "PARTIAL_FILLED";
      }

      StockState.INSTANCE.event(sec.ticker, "ORDER_PLACED", side + " order placed for " + qty + " shares of " + sec.displayName + ".");
      StockState.INSTANCE.save();
      msg(
         s,
         "§aOrder §f"
            + o.id
            + " §a"
            + o.status
            + ": §f"
            + side
            + " "
            + (o.quantity - o.remainingQuantity)
            + "/"
            + qty
            + " "
            + sec.ticker
            + " "
            + ("MARKET".equals(type) ? "market" : money(px, sec.currency))
            + "\n§7Remaining: §f"
            + o.remainingQuantity
            + ("MARKET".equals(type) && o.remainingQuantity > 0L ? " §8(cancelled because no more matching liquidity was available)" : "")
            + "\n§7Cash account: §f"
            + ViceDisplayApi.label("account", cash)
      );
      return 1;
   }

   private static void match(StockState.ListedSecurity sec, StockState.Order incoming) {
      for (StockState.Order other : StockState.INSTANCE
         .orders
         .values()
         .stream()
         .filter(
            o -> o != incoming
               && "OPEN".equals(o.status)
               && Objects.equals(o.securityId, sec.id)
               && !Objects.equals(o.side, incoming.side)
               && o.remainingQuantity > 0L
         )
         .sorted((a, b) -> {
            int pc = "BUY".equals(a.side) ? Long.compare(b.limitPriceMinor, a.limitPriceMinor) : Long.compare(a.limitPriceMinor, b.limitPriceMinor);
            return pc != 0 ? pc : a.createdAt.compareTo(b.createdAt);
         })
         .toList()) {
         if (incoming.remainingQuantity <= 0L) {
            break;
         }

         long exec = other.limitPriceMinor;
         if ((
               "MARKET".equals(incoming.type)
                  || (!"BUY".equals(incoming.side) || incoming.limitPriceMinor >= exec) && (!"SELL".equals(incoming.side) || incoming.limitPriceMinor <= exec)
            )
            && (
               "MARKET".equals(other.type)
                  || (!"BUY".equals(other.side) || other.limitPriceMinor >= exec) && (!"SELL".equals(other.side) || other.limitPriceMinor <= exec)
            )) {
            long q = Math.min(incoming.remainingQuantity, other.remainingQuantity);
            long filled = execute(sec, incoming, other, q, exec);
            if (filled > 0L) {
               incoming.remainingQuantity -= filled;
               other.remainingQuantity -= filled;
               if (other.remainingQuantity == 0L) {
                  other.status = "FILLED";
               } else {
                  other.status = "PARTIAL_FILLED";
               }
            }
         }
      }
   }

   private static long execute(StockState.ListedSecurity sec, StockState.Order a, StockState.Order b, long q, long px) {
      StockState.Order buy = "BUY".equals(a.side) ? a : b;
      StockState.Order sell = "SELL".equals(a.side) ? a : b;
      if (!sell.marketMaker && holdingQuantity(sell.ownerRef, sec) < q) {
         sell.status = "REJECTED";
         StockState.INSTANCE.event(sec.ticker, "ORDER_REJECTED", "Sell order " + sell.id + " rejected: insufficient holdings.");
         return 0L;
      }

      String buyerCash = settlementCashAccount(buy, sec, true);
      String sellerCash = settlementCashAccount(sell, sec, false);
      if (buyerCash != null && sellerCash != null) {
         long amount = Math.multiplyExact(px, q);
         if (!stockSettlementTransfer(buyerCash, sellerCash, amount, sec.currency, "Stock trade " + sec.ticker, "STOCK-" + StockState.INSTANCE.nextTrade)) {
            StockState.INSTANCE
               .event(
                  sec.ticker,
                  "SETTLEMENT_FAILED",
                  "Trade settlement failed for " + sec.ticker + ": insufficient funds, currency mismatch, frozen account, or invalid Economy account."
               );
            return 0L;
         }

         StockState.Trade tr = new StockState.Trade();
         tr.id = "TRD" + StockState.INSTANCE.nextTrade++;
         tr.exchangeCode = sec.exchangeCode;
         tr.securityId = sec.id;
         tr.ticker = sec.ticker;
         tr.buyerOwnerRef = buy.ownerRef;
         tr.sellerOwnerRef = sell.ownerRef;
         tr.buyerOrderId = buy.id;
         tr.sellerOrderId = sell.id;
         tr.quantity = q;
         tr.priceMinor = px;
         tr.currency = sec.currency;
         tr.timestamp = Instant.now().toString();
         tr.settlementTransactionRefs.add(buyerCash + "→" + sellerCash + ":" + amount);
         StockState.INSTANCE.trades.add(tr);
         ViceExpansion072State.OfficialDocument doc = ViceExpansion072State.INSTANCE
            .createDocument(
               "STOCK_TRADE_CONFIRMATION",
               sec.exchangeCode,
               "",
               buy.ownerRef,
               "Trade "
                  + tr.id
                  + ": "
                  + q
                  + " "
                  + sec.ticker
                  + " at "
                  + money(px, sec.currency)
                  + ". Buyer "
                  + ViceDisplayApi.label("owner", buy.ownerRef)
                  + ", seller "
                  + ViceDisplayApi.label("owner", sell.ownerRef)
                  + ".",
               "stock-settlement",
               Map.of("tradeId", tr.id, "buyerOrderId", buy.id, "sellerOrderId", sell.id, "buyerCash", buyerCash, "sellerCash", sellerCash)
            );
         ViceExpansion072State.INSTANCE
            .createDocument(
               "STOCK_TRADE_CONFIRMATION",
               sec.exchangeCode,
               "",
               sell.ownerRef,
               "Trade "
                  + tr.id
                  + ": "
                  + q
                  + " "
                  + sec.ticker
                  + " at "
                  + money(px, sec.currency)
                  + ". Buyer "
                  + ViceDisplayApi.label("owner", buy.ownerRef)
                  + ", seller "
                  + ViceDisplayApi.label("owner", sell.ownerRef)
                  + ".",
               "stock-settlement",
               Map.of("tradeId", tr.id, "buyerOrderId", buy.id, "sellerOrderId", sell.id, "buyerCash", buyerCash, "sellerCash", sellerCash)
            );
         tr.settlementTransactionRefs.add("document:" + doc.documentId);
         sec.lastPriceMinor = px;
         if (!hasReferencePrice(sec)) {
            sec.metadata.put("hasReferencePrice", "true");
            sec.metadata.put("referencePriceMinor", Long.toString(px));
            sec.metadata.put("phase", "ACTIVE_TRADING");
            sec.ipoPriceMinor = px;
            sec.previousCloseMinor = px;
            StockState.INSTANCE
               .event(
                  sec.ticker,
                  "REFERENCE_PRICE_ESTABLISHED",
                  sec.displayName + " reference price established at " + money(px, sec.currency) + " by first trade."
               );
         }

         sec.lastTradeAt = tr.timestamp;
         sec.dayVolume += q;
         if (!tr.buyerOwnerRef.startsWith("system:")) {
            addHolding(tr.buyerOwnerRef, sec, q, px);
         }

         if (!tr.sellerOwnerRef.startsWith("system:")) {
            addHolding(tr.sellerOwnerRef, sec, -q, px);
         }

         if (isTreasurySeller(sec, tr.sellerOwnerRef)) {
            sec.treasuryShares = Math.max(0L, sec.treasuryShares - q);
            sec.freeFloatShares = Math.min(sec.issuedShares, sec.freeFloatShares + q);
            StockState.INSTANCE
               .event(
                  sec.ticker,
                  "TREASURY_SETTLEMENT",
                  "Treasury shares moved to "
                     + ViceDisplayApi.label("owner", tr.buyerOwnerRef)
                     + ": "
                     + q
                     + " shares at "
                     + money(px, sec.currency)
                     + ". Reference "
                     + tr.id
                     + "."
               );
         }

         refreshShareholderControl(sec);
         StockState.INSTANCE
            .event(
               sec.ticker,
               "TRADE",
               q
                  + " shares of "
                  + sec.displayName
                  + " traded at "
                  + money(px, sec.currency)
                  + ". Settlement: "
                  + ViceDisplayApi.label("account", buyerCash)
                  + " → "
                  + ViceDisplayApi.label("account", sellerCash)
                  + ". Trade ref: "
                  + tr.id
                  + ", document: "
                  + doc.documentId
                  + "."
            );
         return q;
      } else {
         StockState.INSTANCE.event(sec.ticker, "SETTLEMENT_FAILED", "Trade settlement failed: missing cash account.");
         return 0L;
      }
   }

   private static boolean isTreasurySeller(StockState.ListedSecurity sec, String ownerRef) {
      return sec != null && ownerRef != null && ownerRef.equals(companyOwnerRef(sec));
   }

   private static void addHolding(String owner, StockState.ListedSecurity sec, long q, long px) {
      StockState.Portfolio pf = StockState.INSTANCE.portfolioFor(owner);
      StockState.Holding h = pf.holdings.computeIfAbsent(sec.id, k -> {
         StockState.Holding x = new StockState.Holding();
         x.securityId = sec.id;
         x.ticker = sec.ticker;
         return x;
      });
      long old = h.quantity;
      h.quantity += q;
      if (q > 0L) {
         h.averageCostMinor = old <= 0L ? px : (h.averageCostMinor * old + px * q) / Math.max(1L, old + q);
      }

      if (h.quantity <= 0L) {
         pf.holdings.remove(sec.id);
      }

      pf.history.add(Instant.now() + " " + (q > 0L ? "BUY " : "SELL ") + Math.abs(q) + " " + sec.ticker + " @ " + money(px, sec.currency));
   }

   private static void refreshShareholderControl(StockState.ListedSecurity sec) {
      if (sec != null && sec.issuedShares > 0L) {
         String controller = "";
         long controllerShares = 0L;

         for (StockState.Portfolio pf : StockState.INSTANCE.portfolios.values()) {
            if (pf != null) {
               StockState.Holding h = pf.holdings.get(sec.id);
               if (h != null && h.quantity > 0L && h.quantity > controllerShares) {
                  controllerShares = h.quantity;
                  controller = pf.ownerRef;
               }
            }
         }

         double percent = controllerShares * 100.0 / Math.max(1L, sec.issuedShares);
         String old = sec.metadata.getOrDefault("controllingOwnerRef", "");
         if (percent > 50.0) {
            sec.metadata.put("controllingOwnerRef", controller);
            sec.metadata.put("controllingOwnerPercent", String.format(Locale.ROOT, "%.4f", percent));
            if (!Objects.equals(old, controller)) {
               StockState.INSTANCE
                  .event(
                     sec.ticker,
                     "CONTROL_CHANGE",
                     ViceDisplayApi.label("owner", controller) + " controls " + String.format(Locale.ROOT, "%.2f", percent) + "% of voting shares."
                  );
            }
         } else {
            sec.metadata.put("controllingOwnerRef", "");
            sec.metadata.put("controllingOwnerPercent", String.format(Locale.ROOT, "%.4f", percent));
            if (old != null && !old.isBlank()) {
               StockState.INSTANCE.event(sec.ticker, "CONTROL_CHANGE", "No controlling shareholder currently holds over 50%.");
            }
         }
      }
   }

   private static long holdingQuantity(String ownerRef, StockState.ListedSecurity sec) {
      StockState.Portfolio pf = StockState.INSTANCE.portfolioFor(ownerRef);
      StockState.Holding h = pf.holdings.get(sec.id);
      return h == null ? 0L : h.quantity;
   }

   private static String activeBrokerId(String ownerRef, String cashAccount) {
      for (StockState.BrokerAccount b : StockState.INSTANCE.brokerAccounts.values()) {
         if (b != null
            && Objects.equals(b.ownerRef, ownerRef)
            && Objects.equals(b.cashAccount, cashAccount)
            && !"CLOSED".equalsIgnoreCase(safe(b.status, "ACTIVE"))) {
            return b.id;
         }
      }

      return "EXPRESS";
   }

   private static String resolveTradingCashAccount(CommandSourceStack s, String ownerRef, String currency) {
      try {
         UUID player = s.getPlayerOrException().getUUID();

         for (StockState.BrokerAccount b : StockState.INSTANCE.brokerAccounts.values()) {
            if (b != null && Objects.equals(b.ownerRef, ownerRef) && !"CLOSED".equalsIgnoreCase(safe(b.status, "ACTIVE"))) {
               MoneyState.Account a = MoneyState.INSTANCE.accounts.get(b.cashAccount);
               if (a != null && !a.frozen && currency.equalsIgnoreCase(a.currency) && MoneyState.INSTANCE.canAccessAccount(a.id, player)) {
                  return a.id;
               }
            }
         }

         String cardId = MoneyState.INSTANCE.expressCard.get(player);
         MoneyState.Card card = cardId == null ? null : MoneyState.INSTANCE.cards.get(cardId);
         MoneyState.Account a = card == null ? null : MoneyState.INSTANCE.accounts.get(card.account);
         if (a != null && !a.frozen && currency.equalsIgnoreCase(a.currency) && MoneyState.INSTANCE.canAccessAccount(a.id, player)) {
            return a.id;
         }

         for (MoneyState.Account a2 : MoneyState.INSTANCE.accounts.values()) {
            if (a2 != null && !a2.frozen && currency.equalsIgnoreCase(a2.currency) && MoneyState.INSTANCE.canAccessAccount(a2.id, player)) {
               return a2.id;
            }
         }
      } catch (Exception var9) {
      }

      return null;
   }

   private static String resolveTradingCashAccountForOwner(String ownerRef, String currency) {
      for (StockState.BrokerAccount b : StockState.INSTANCE.brokerAccounts.values()) {
         if (b != null
            && Objects.equals(b.ownerRef, ownerRef)
            && !"CLOSED".equalsIgnoreCase(safe(b.status, "ACTIVE"))
            && validSettlementAccount(b.cashAccount, currency)) {
            return b.cashAccount;
         }
      }

      for (MoneyState.Account a : MoneyState.INSTANCE.accounts.values()) {
         if (a != null && currency.equalsIgnoreCase(a.currency) && Objects.equals(MoneyState.INSTANCE.accountOwnerRef(a.id), ownerRef)) {
            return a.id;
         }
      }

      return null;
   }

   private static String settlementCashAccount(StockState.Order o, StockState.ListedSecurity sec, boolean buyer) {
      if (o == null) {
         return null;
      }

      if (o.cashAccount != null && validSettlementAccount(o.cashAccount, sec.currency)) {
         return o.cashAccount;
      }

      StockState.Exchange ex = StockState.INSTANCE.exchange(sec.exchangeCode);
      if (o.marketMaker || o.ownerRef != null && o.ownerRef.startsWith("system:")) {
         return ex != null && validSettlementAccount(ex.marketMakerLiquidityAccount, sec.currency) ? ex.marketMakerLiquidityAccount : null;
      }

      StockState.Portfolio pf = StockState.INSTANCE.portfolioFor(o.ownerRef);
      if (pf.cashAccount != null && validSettlementAccount(pf.cashAccount, sec.currency)) {
         return pf.cashAccount;
      }

      for (StockState.BrokerAccount b : StockState.INSTANCE.brokerAccounts.values()) {
         if (b != null
            && Objects.equals(b.ownerRef, o.ownerRef)
            && !"CLOSED".equalsIgnoreCase(safe(b.status, "ACTIVE"))
            && validSettlementAccount(b.cashAccount, sec.currency)) {
            return b.cashAccount;
         }
      }

      return null;
   }

   private static boolean validSettlementAccount(String account, String currency) {
      MoneyState.Account a = MoneyState.INSTANCE.accounts.get(account);
      return a != null && !a.frozen && currency != null && currency.equalsIgnoreCase(a.currency);
   }

   private static long estimateBuyRequirement(StockState.ListedSecurity sec, String type, long px, long qty) {
      if ("LIMIT".equals(type)) {
         return Math.multiplyExact(px, qty);
      }

      long ask = best(sec, "SELL");
      return ask <= 0L ? 0L : Math.multiplyExact(ask, qty);
   }

   private static boolean stockSettlementTransfer(String from, String to, long amount, String currency, String reason, String reference) {
      MoneyState.Account a = MoneyState.INSTANCE.accounts.get(from);
      MoneyState.Account b = MoneyState.INSTANCE.accounts.get(to);
      if (a == null || b == null || a.frozen || b.frozen || amount <= 0L) {
         return false;
      } else {
         return currency.equalsIgnoreCase(a.currency) && currency.equalsIgnoreCase(b.currency)
            ? MoneyState.INSTANCE.transferSystem(from, to, amount, reason, reference, "STOCK_TRADE_BUY", "STOCK_TRADE_SELL")
            : false;
      }
   }

   private static int orders(CommandSourceStack s) {
      String own = owner(s);

      for (StockState.Order o : StockState.INSTANCE.orders.values()) {
         if (Objects.equals(o.ownerRef, own) && ("OPEN".equals(o.status) || "PARTIAL_FILLED".equals(o.status))) {
            msg(
               s,
               "§e"
                  + o.id
                  + " §f"
                  + o.side
                  + " "
                  + o.remainingQuantity
                  + "/"
                  + o.quantity
                  + " "
                  + o.ticker
                  + " §7"
                  + o.type
                  + " "
                  + money(o.limitPriceMinor, o.currency)
            );
         }
      }

      return 1;
   }

   private static int cancel(CommandSourceStack s, String id) {
      StockState.Order o = StockState.INSTANCE.orders.get(id);
      if (o == null) {
         msg(s, "§cUnknown order.");
         return 0;
      } else if (!admin(s) && !Objects.equals(o.ownerRef, owner(s))) {
         msg(s, "§cNot your order.");
         return 0;
      } else {
         o.status = "CANCELLED";
         StockState.INSTANCE.save();
         msg(s, "§aCancelled order §f" + id);
         return 1;
      }
   }

   private static int portfolio(CommandSourceStack s) {
      StockState.Portfolio pf = StockState.INSTANCE.portfolioFor(owner(s));
      if (pf.holdings.isEmpty()) {
         msg(s, "§7Portfolio is empty.");
         return 1;
      }

      for (StockState.Holding h : pf.holdings.values()) {
         StockState.ListedSecurity sec = StockState.INSTANCE.securities.get(h.securityId);
         msg(
            s,
            "§b"
               + (sec == null ? h.ticker : sec.displayName)
               + " §7["
               + h.ticker
               + "] §f"
               + h.quantity
               + " shares §7avg "
               + money(h.averageCostMinor, sec == null ? "" : sec.currency)
         );
      }

      return 1;
   }

   private static int portfolioValue(CommandSourceStack s) {
      StockState.Portfolio pf = StockState.INSTANCE.portfolioFor(owner(s));
      long total = 0L;
      String cur = "";

      for (StockState.Holding h : pf.holdings.values()) {
         StockState.ListedSecurity sec = StockState.INSTANCE.securities.get(h.securityId);
         if (sec != null) {
            total += h.quantity * sec.lastPriceMinor;
            cur = sec.currency;
         }
      }

      msg(s, "§bPortfolio value: §f" + money(total, cur));
      return 1;
   }

   private static int portfolioHistory(CommandSourceStack s) {
      StockState.Portfolio pf = StockState.INSTANCE.portfolioFor(owner(s));
      pf.history.stream().skip(Math.max(0, pf.history.size() - 10)).forEach(line -> msg(s, "§7" + line));
      return 1;
   }

   private static int portfolioTransfer(CommandSourceStack s, String target, String ticker, long q) {
      StockState.ListedSecurity sec = StockState.INSTANCE.findSecurity(ticker);
      if (sec == null) {
         msg(s, "§cUnknown ticker.");
         return 0;
      } else {
         addHolding(owner(s), sec, -q, sec.lastPriceMinor);
         addHolding(target, sec, q, sec.lastPriceMinor);
         StockState.INSTANCE.save();
         msg(s, "§aTransferred §f" + q + " " + sec.ticker + " §ato §f" + ViceDisplayApi.label("owner", target));
         return 1;
      }
   }

   private static int brokerEnableBank(CommandSourceStack s, String bank) {
      MoneyState.Bank b = MoneyState.INSTANCE.banks.get(bank.toUpperCase(Locale.ROOT));
      if (b == null) {
         msg(s, "§cUnknown bank.");
         return 0;
      } else {
         msg(s, "§a" + b.name + " enabled as broker bank.");
         return 1;
      }
   }

   private static int brokerOpen(CommandSourceStack s, String bank, String cash) {
      MoneyState.Account acc = MoneyState.INSTANCE.accounts.get(cash);
      if (acc == null) {
         msg(s, "§cUnknown cash account.");
         return 0;
      }

      try {
         UUID player = s.getPlayerOrException().getUUID();
         if (!MoneyState.INSTANCE.canAccessAccount(cash, player)) {
            msg(s, "§cYou cannot open a broker account with a cash account you cannot access.");
            return 0;
         }
      } catch (Exception e) {
         msg(s, "§cBroker accounts must be opened by a player.");
         return 0;
      }

      MoneyState.Bank bk = MoneyState.INSTANCE.banks.get(bank.toUpperCase(Locale.ROOT));
      if (bk == null) {
         msg(s, "§cUnknown broker bank.");
         return 0;
      } else {
         StockState.BrokerAccount b = new StockState.BrokerAccount();
         b.id = "BRK" + StockState.INSTANCE.nextBroker++;
         b.ownerRef = owner(s);
         b.brokerBankRef = bank.toUpperCase(Locale.ROOT);
         b.cashAccount = cash;
         StockState.INSTANCE.brokerAccounts.put(b.id, b);
         StockState.Portfolio pf = StockState.INSTANCE.portfolioFor(b.ownerRef);
         pf.brokerAccountId = b.id;
         pf.cashAccount = cash;
         StockState.INSTANCE.save();
         msg(s, "§aOpened broker account §f" + b.id + " §7cash: §f" + ViceDisplayApi.label("account", cash));
         return 1;
      }
   }

   private static int brokerList(CommandSourceStack s) {
      for (StockState.BrokerAccount b : StockState.INSTANCE.brokerAccounts.values()) {
         if (admin(s) || Objects.equals(b.ownerRef, owner(s))) {
            msg(s, "§e" + b.id + " §f" + ViceDisplayApi.label("bank", b.brokerBankRef) + " §7cash " + ViceDisplayApi.label("account", b.cashAccount));
         }
      }

      return 1;
   }

   private static int brokerInfo(CommandSourceStack s, String id) {
      StockState.BrokerAccount b = StockState.INSTANCE.brokerAccounts.get(id);
      if (b == null) {
         msg(s, "§cUnknown broker account.");
         return 0;
      } else {
         msg(
            s,
            "§bBroker Account §f"
               + b.id
               + "\n§7Owner: §f"
               + ViceDisplayApi.label("owner", b.ownerRef)
               + "\n§7Bank: §f"
               + ViceDisplayApi.label("bank", b.brokerBankRef)
               + "\n§7Cash: §f"
               + ViceDisplayApi.label("account", b.cashAccount)
               + "\n§7Status: §f"
               + b.status
         );
         return 1;
      }
   }

   private static int shareholders(CommandSourceStack s, String ticker) {
      StockState.ListedSecurity sec = StockState.INSTANCE.findSecurity(ticker);
      if (sec == null) {
         msg(s, "§cUnknown ticker.");
         return 0;
      }

      refreshShareholderControl(sec);
      List<String> rows = new ArrayList<>();
      long total = 0L;

      for (StockState.Portfolio pf : StockState.INSTANCE.portfolios.values()) {
         if (pf != null) {
            StockState.Holding h = pf.holdings.get(sec.id);
            if (h != null && h.quantity > 0L) {
               total += h.quantity;
               double pct = h.quantity * 100.0 / Math.max(1L, sec.issuedShares);
               rows.add(String.format(Locale.ROOT, "§8- §f%s §7%d shares §8(%.2f%%)", ViceDisplayApi.label("owner", pf.ownerRef), h.quantity, pct));
            }
         }
      }

      StringBuilder out = new StringBuilder("§bShareholders for §f")
         .append(sec.displayName)
         .append(" §8(")
         .append(sec.ticker)
         .append(")\n§7Issued: §f")
         .append(sec.issuedShares)
         .append(" §7tracked: §f")
         .append(total)
         .append(" §7treasury: §f")
         .append(sec.treasuryShares)
         .append(" §7public float: §f")
         .append(sec.freeFloatShares);
      rows.stream().limit(25L).forEach(r -> out.append("\n").append(r));
      if (rows.isEmpty()) {
         out.append("\n§7No tracked shareholders.");
      }

      msg(s, out.toString());
      return rows.isEmpty() ? 0 : 1;
   }

   private static int stockControl(CommandSourceStack s, String ticker) {
      StockState.ListedSecurity sec = StockState.INSTANCE.findSecurity(ticker);
      if (sec == null) {
         msg(s, "§cUnknown ticker.");
         return 0;
      } else {
         refreshShareholderControl(sec);
         String controller = sec.metadata.getOrDefault("controllingOwnerRef", "");
         String pct = sec.metadata.getOrDefault("controllingOwnerPercent", "0");
         msg(
            s,
            controller != null && !controller.isBlank()
               ? "§bStock control for §f"
                  + sec.displayName
                  + "\n§7Controller: §f"
                  + ViceDisplayApi.label("owner", controller)
                  + " §8("
                  + controller
                  + ")\n§7Voting power: §f"
                  + pct
                  + "%\n§7This owner is treated as controlling shareholder for stock-governance checks."
               : "§bStock control for §f"
                  + sec.displayName
                  + "\n§7No controlling shareholder above 50%. Public float/treasury distribution controls ordinary votes until governance is configured."
         );
         return 1;
      }
   }

   private static int stockOwnership(CommandSourceStack s, String ticker, String ownerRef) {
      StockState.ListedSecurity sec = StockState.INSTANCE.findSecurity(ticker);
      if (sec == null) {
         msg(s, "§cUnknown ticker.");
         return 0;
      } else {
         String owner = ownerRef.contains(":") ? ownerRef : ViceOwnerRefService.normalize(ownerRef);
         long q = holdingQuantity(owner, sec);
         double pct = q * 100.0 / Math.max(1L, sec.issuedShares);
         msg(
            s,
            "§bOwnership §f"
               + sec.ticker
               + "\n§7Owner: §f"
               + ViceDisplayApi.label("owner", owner)
               + " §8("
               + owner
               + ")\n§7Shares: §f"
               + q
               + " / "
               + sec.issuedShares
               + "\n§7Voting power: §f"
               + String.format(Locale.ROOT, "%.4f", pct)
               + "%"
         );
         return q > 0L ? 1 : 0;
      }
   }

   private static int stockDisclosure(CommandSourceStack s, String ticker) {
      StockState.ListedSecurity sec = StockState.INSTANCE.findSecurity(ticker);
      if (sec == null) {
         msg(s, "§cUnknown ticker.");
         return 0;
      }

      refreshShareholderControl(sec);
      ViceCoreState.Institution inst = ViceCoreState.INSTANCE.institutions.get(sec.companyCoreId);
      String type = inst == null ? "UNKNOWN" : String.valueOf(inst.type);
      boolean bank = inst != null
         && (inst.type == ViceCoreState.InstitutionType.BANK || inst.capabilities.contains("banking") || inst.capabilities.contains("bank"));
      StringBuilder out = new StringBuilder("§bStock disclosure §f")
         .append(sec.displayName)
         .append(" §8(")
         .append(sec.ticker)
         .append(")\n§7Issuer type: §f")
         .append(type)
         .append(bank ? " §e(bank/financial institution)" : "")
         .append("\n§7Jurisdiction: §f")
         .append(inst == null ? "" : inst.jurisdictionId)
         .append("\n§7Status/phase: §f")
         .append(sec.status)
         .append(" / ")
         .append(sec.metadata.getOrDefault("phase", "ACTIVE_TRADING"))
         .append("\n§7Issued/free/treasury: §f")
         .append(sec.issuedShares)
         .append(" / ")
         .append(sec.freeFloatShares)
         .append(" / ")
         .append(sec.treasuryShares)
         .append("\n§7Reference price: §f")
         .append(hasReferencePrice(sec) ? money(referencePriceMinor(sec), sec.currency) : "not established")
         .append("\n§7Controller: §f")
         .append(sec.metadata.getOrDefault("controllingOwnerRef", "none"));
      if (bank) {
         out.append("\n§7Bank disclosure: customer account details hidden; use bank admin dashboards for capital/reserve review.");
      }

      msg(s, out.toString());
      return 1;
   }

   private static int brokerClose(CommandSourceStack s, String id) {
      StockState.BrokerAccount b = StockState.INSTANCE.brokerAccounts.get(id);
      if (b == null) {
         msg(s, "§cUnknown broker account.");
         return 0;
      } else {
         b.status = "CLOSED";
         StockState.INSTANCE.save();
         msg(s, "§aClosed broker account §f" + id);
         return 1;
      }
   }

   private static int depth(CommandSourceStack s, String ticker) {
      StockState.ListedSecurity sec = StockState.INSTANCE.findSecurity(ticker);
      if (sec == null) {
         msg(s, "§cUnknown ticker.");
         return 0;
      } else {
         msg(s, "§bOrder book for §f" + sec.displayName);
         StockState.INSTANCE
            .orders
            .values()
            .stream()
            .filter(o -> Objects.equals(o.securityId, sec.id) && "OPEN".equals(o.status))
            .sorted(Comparator.comparingLong(o -> o.limitPriceMinor))
            .forEach(
               o -> msg(
                  s, "§7" + o.side + " §f" + o.remainingQuantity + " §7@ §f" + money(o.limitPriceMinor, o.currency) + (o.marketMaker ? " §8market-maker" : "")
               )
            );
         return 1;
      }
   }

   private static int history(CommandSourceStack s, String ticker) {
      StockState.INSTANCE
         .trades
         .stream()
         .filter(t -> ticker == null || t.ticker.equalsIgnoreCase(ticker))
         .skip(Math.max(0, StockState.INSTANCE.trades.size() - 15))
         .forEach(t -> msg(s, "§e" + t.timestamp + " §f" + t.quantity + " " + t.ticker + " §7@ §f" + money(t.priceMinor, t.currency)));
      return 1;
   }

   private static int perfHistory(CommandSourceStack s, String ticker) {
      StockState.INSTANCE
         .performanceHistory
         .stream()
         .filter(h -> h.ticker.equalsIgnoreCase(ticker))
         .skip(Math.max(0, StockState.INSTANCE.performanceHistory.size() - 10))
         .forEach(h -> msg(s, "§e" + h.time + " §f" + h.category + " " + Math.round(h.totalScore) + "/100 §7fair " + money(h.fairValuePerShareMinor, "")));
      return 1;
   }

   private static int dividendPreview(CommandSourceStack s, String ticker, double amt) {
      StockState.ListedSecurity sec = StockState.INSTANCE.findSecurity(ticker);
      if (sec == null) {
         msg(s, "§cUnknown ticker.");
         return 0;
      }

      long per = minor(amt);
      long shares = 0L;
      long total = 0L;

      for (StockState.Portfolio pf : StockState.INSTANCE.portfolios.values()) {
         StockState.Holding h = pf.holdings.get(sec.id);
         if (h != null && !pf.ownerRef.equals(companyOwnerRef(sec))) {
            shares += h.quantity;
            total += h.quantity * per;
         }
      }

      msg(
         s,
         "§bDividend preview for §f"
            + sec.displayName
            + "\n§7Eligible public shares: §f"
            + shares
            + "\n§7Amount/share: §f"
            + money(per, sec.currency)
            + "\n§7Total payout: §f"
            + money(total, sec.currency)
      );
      return 1;
   }

   private static int dividend(CommandSourceStack s, String ticker, double amt, String fromAccount) {
      StockState.ListedSecurity sec = StockState.INSTANCE.findSecurity(ticker);
      if (sec == null) {
         msg(s, "§cUnknown ticker.");
         return 0;
      }

      long per = minor(amt);
      long paid = 0L;
      int holders = 0;

      for (StockState.Portfolio pf : StockState.INSTANCE.portfolios.values()) {
         StockState.Holding h = pf.holdings.get(sec.id);
         if (h != null && h.quantity > 0L && !pf.ownerRef.equals(companyOwnerRef(sec))) {
            String cash = resolveTradingCashAccountForOwner(pf.ownerRef, sec.currency);
            if (cash == null) {
               pf.history.add(Instant.now() + " DIVIDEND FAILED " + sec.ticker + " missing cash account");
            } else {
               long amount = h.quantity * per;
               if (MoneyState.INSTANCE
                  .transferSystem(fromAccount, cash, amount, "Stock dividend " + sec.ticker, "DIV-" + sec.ticker, "DIVIDEND_PAYMENT", "STOCK_DIVIDEND")) {
                  pf.history.add(Instant.now() + " DIVIDEND " + h.quantity + " " + sec.ticker + " = " + money(amount, sec.currency));
                  paid += amount;
                  holders++;
               }
            }
         }
      }

      action(sec, "DIVIDEND", "Dividend paid: " + money(per, sec.currency) + " per share, total " + money(paid, sec.currency) + " to " + holders + " holders");
      msg(s, "§aDividend transferred for §f" + sec.displayName + ": §f" + money(paid, sec.currency) + " §7to §f" + holders + " §7holders");
      return 1;
   }

   private static int split(CommandSourceStack s, String ticker, double ratio) {
      StockState.ListedSecurity sec = StockState.INSTANCE.findSecurity(ticker);
      if (sec == null) {
         msg(s, "§cUnknown ticker.");
         return 0;
      }

      for (StockState.Portfolio pf : StockState.INSTANCE.portfolios.values()) {
         StockState.Holding h = pf.holdings.get(sec.id);
         if (h != null) {
            h.quantity = Math.round(h.quantity * ratio);
            h.averageCostMinor = Math.max(1L, Math.round(h.averageCostMinor / ratio));
         }
      }

      sec.issuedShares = Math.round(sec.issuedShares * ratio);
      sec.lastPriceMinor = Math.max(1L, Math.round(sec.lastPriceMinor / ratio));
      action(sec, "SPLIT", "Stock split ratio " + ratio);
      msg(s, "§aSplit complete for §f" + sec.displayName + " §7ratio " + ratio);
      return 1;
   }

   private static int issueShares(CommandSourceStack s, String ticker, long amt) {
      StockState.ListedSecurity sec = StockState.INSTANCE.findSecurity(ticker);
      if (sec == null) {
         msg(s, "§cUnknown ticker.");
         return 0;
      } else {
         sec.issuedShares += amt;
         sec.treasuryShares += amt;
         addHolding(companyOwnerRef(sec), sec, amt, sec.lastPriceMinor);
         action(sec, "ISSUE_SHARES", "Issued " + amt + " shares into company treasury");
         msg(s, "§aIssued §f" + amt + " §ashares for §f" + sec.displayName + " §7(added to company treasury, not public float)");
         return 1;
      }
   }

   private static int buyback(CommandSourceStack s, String ticker, long amt) {
      StockState.ListedSecurity sec = StockState.INSTANCE.findSecurity(ticker);
      if (sec == null) {
         msg(s, "§cUnknown ticker.");
         return 0;
      } else {
         sec.treasuryShares += amt;
         sec.freeFloatShares = Math.max(0L, sec.freeFloatShares - amt);
         action(sec, "BUYBACK", "Administrative buyback " + amt + " shares");
         msg(s, "§aBuyback recorded for §f" + sec.displayName);
         return 1;
      }
   }

   private static int buybackAnnounce(CommandSourceStack s, String ticker, long qty, double maxPrice, String fromAccount) {
      StockState.ListedSecurity sec = StockState.INSTANCE.findSecurity(ticker);
      if (sec == null) {
         msg(s, "§cUnknown ticker.");
         return 0;
      } else {
         sec.metadata.put("buybackQty", Long.toString(qty));
         sec.metadata.put("buybackMax", Long.toString(minor(maxPrice)));
         sec.metadata.put("buybackAccount", fromAccount);
         action(sec, "BUYBACK_ANNOUNCED", "Buyback up to " + qty + " shares at max " + money(minor(maxPrice), sec.currency));
         msg(s, "§aBuyback announced for §f" + sec.displayName);
         return 1;
      }
   }

   private static int buybackExecute(CommandSourceStack s, String ticker) {
      StockState.ListedSecurity sec = StockState.INSTANCE.findSecurity(ticker);
      if (sec == null) {
         msg(s, "§cUnknown ticker.");
         return 0;
      }

      long remain = Long.parseLong(sec.metadata.getOrDefault("buybackQty", "0"));
      long max = Long.parseLong(sec.metadata.getOrDefault("buybackMax", "0"));
      String from = sec.metadata.get("buybackAccount");
      if (remain > 0L && max > 0L && from != null) {
         long bought = 0L;
         long spent = 0L;

         for (StockState.Portfolio pf : StockState.INSTANCE.portfolios.values()) {
            if (remain <= 0L) {
               break;
            }

            StockState.Holding h = pf.holdings.get(sec.id);
            if (h != null && h.quantity > 0L && !pf.ownerRef.equals(companyOwnerRef(sec))) {
               String cash = resolveTradingCashAccountForOwner(pf.ownerRef, sec.currency);
               if (cash != null) {
                  long q = Math.min(remain, h.quantity);
                  long amount = q * max;
                  if (MoneyState.INSTANCE
                     .transferSystem(from, cash, amount, "Stock buyback " + sec.ticker, "BB-" + sec.ticker, "BUYBACK_PAYMENT", "ASSET_SALE")) {
                     addHolding(pf.ownerRef, sec, -q, max);
                     addHolding(companyOwnerRef(sec), sec, q, max);
                     bought += q;
                     spent += amount;
                     remain -= q;
                     sec.treasuryShares += q;
                     sec.freeFloatShares = Math.max(0L, sec.freeFloatShares - q);
                  }
               }
            }
         }

         sec.metadata.put("buybackQty", Long.toString(remain));
         action(sec, "BUYBACK_EXECUTED", "Bought " + bought + " shares for " + money(spent, sec.currency));
         msg(s, "§aBuyback executed: §f" + bought + " §7shares, §f" + money(spent, sec.currency));
         return bought > 0L ? 1 : 0;
      } else {
         msg(s, "§cNo active buyback.");
         return 0;
      }
   }

   private static int buybackCancel(CommandSourceStack s, String ticker) {
      StockState.ListedSecurity sec = StockState.INSTANCE.findSecurity(ticker);
      if (sec == null) {
         msg(s, "§cUnknown ticker.");
         return 0;
      } else {
         sec.metadata.remove("buybackQty");
         sec.metadata.remove("buybackMax");
         sec.metadata.remove("buybackAccount");
         action(sec, "BUYBACK_CANCELLED", "Buyback cancelled");
         msg(s, "§aBuyback cancelled.");
         return 1;
      }
   }

   private static void action(StockState.ListedSecurity sec, String type, String details) {
      StockState.CorporateAction a = new StockState.CorporateAction();
      a.id = "CA" + StockState.INSTANCE.nextAction++;
      a.ticker = sec.ticker;
      a.type = type;
      a.details = details;
      a.timestamp = Instant.now().toString();
      StockState.INSTANCE.corporateActions.add(a);
      StockState.INSTANCE.event(sec.ticker, type, sec.displayName + ": " + details);
      StockState.INSTANCE.save();
   }

   private static int ipoCreateSimple(CommandSourceStack s, String ticker, long shares, double price, String start, String end) {
      if (StockState.INSTANCE.exchanges.size() != 1) {
         msg(
            s,
            "§c/stock ipo create <ticker> ... requires exactly one exchange in the world. You have §f"
               + StockState.INSTANCE.exchanges.size()
               + "§c. Use /stock ipo create-legacy <exchange> <company> <ticker> <shares> <price> for explicit selection."
         );
         return 0;
      }

      if (MoneyState.INSTANCE.companies.size() != 1) {
         msg(
            s,
            "§c/stock ipo create <ticker> ... requires exactly one company in the world. You have §f"
               + MoneyState.INSTANCE.companies.size()
               + "§c. Use /stock ipo create-legacy <exchange> <company> <ticker> <shares> <price> for explicit selection."
         );
         return 0;
      }

      StockState.Exchange ex = StockState.INSTANCE.exchanges.values().iterator().next();
      MoneyState.Company comp = MoneyState.INSTANCE.companies.values().iterator().next();
      String companyRef = comp == null ? "" : (comp.coreEntityId != null && !comp.coreEntityId.isBlank() ? comp.coreEntityId : comp.name);
      StockCommands.CanonicalCompany canonical = resolveListedCompany(companyRef);
      String company = canonical == null ? "" : canonical.coreId();
      if (company != null && !company.isBlank()) {
         int ok = ipoCreate(s, ex.code, company, ticker, shares, price);
         StockState.IPO ipo = StockState.INSTANCE.ipos.get(ticker.toUpperCase(Locale.ROOT));
         if (ipo != null) {
            ipo.status = "OPEN";
            if (ipo.metadata == null) {
               ipo.metadata = new LinkedHashMap<>();
            }

            ipo.metadata.put("start", start);
            ipo.metadata.put("end", end);
            StockState.INSTANCE.save();
         }

         return ok;
      } else {
         msg(s, "§cCreate/register a company first. Legacy explicit form is /stock ipo create-legacy <exchange> <company> <ticker> <shares> <price>.");
         return 0;
      }
   }

   private static int ipoCreate(CommandSourceStack s, String ex, String company, String ticker, long shares, double price) {
      StockState.Exchange e = StockState.INSTANCE.exchange(ex);
      if (e == null) {
         msg(s, "§cUnknown exchange.");
         return 0;
      }

      if (!validCurrency(e.currency)) {
         msg(s, "§cExchange has no valid Economy currency. Set one first.");
         return 0;
      }

      StockCommands.CanonicalCompany c = resolveListedCompany(company);
      if (c == null) {
         msg(
            s,
            "§cCannot create IPO: §f"
               + company
               + " §cis not a real registered VICE company. Create/register the company first, then use its Core company id from autocomplete."
         );
         return 0;
      }

      ticker = ticker.toUpperCase(Locale.ROOT);
      if (StockState.INSTANCE.findSecurity(ticker) == null && !StockState.INSTANCE.ipos.containsKey(ticker)) {
         StockState.IPO ipo = new StockState.IPO();
         ipo.id = "IPO" + StockState.INSTANCE.nextIpo++;
         ipo.exchangeCode = e.code;
         ipo.companyCoreId = c.coreId();
         ipo.ticker = ticker;
         ipo.sharesOffered = shares;
         ipo.priceMinor = minor(price);
         ipo.currency = e.currency;
         MoneyState.Company econ = findEconomyCompanyForCore(c.coreId());
         ipo.proceedsAccount = companyPrimaryAccount(econ, e.currency);
         if (ipo.proceedsAccount == null) {
            msg(s, "§cIPO requires a real company cash/proceeds account in §f" + e.currency + "§c.");
            return 0;
         } else {
            StockState.INSTANCE.ipos.put(ipo.ticker, ipo);
            StockState.INSTANCE.event(ipo.ticker, "IPO_CREATED", c.displayName() + " IPO draft created.");
            StockState.INSTANCE.save();
            msg(s, "§aIPO draft created for §f" + c.displayName() + " §7[" + ipo.ticker + "] §8(company: " + c.coreId() + ")");
            return 1;
         }
      } else {
         msg(s, "§cTicker already exists as a security or IPO.");
         return 0;
      }
   }

   private static int ipoStatus(CommandSourceStack s, String ticker, String status) {
      StockState.IPO ipo = StockState.INSTANCE.ipos.get(ticker.toUpperCase(Locale.ROOT));
      if (ipo == null) {
         msg(s, "§cUnknown IPO.");
         return 0;
      } else {
         ipo.status = status;
         StockState.INSTANCE
            .event(ipo.ticker, "IPO_" + status, ViceDisplayApi.label("company", ipo.companyCoreId) + " IPO " + status.toLowerCase(Locale.ROOT) + ".");
         StockState.INSTANCE.save();
         msg(s, "§aIPO §f" + ipo.ticker + " §a" + status);
         return 1;
      }
   }

   private static int ipoSubscribe(CommandSourceStack s, String ticker, long shares, String acc) {
      StockState.IPO ipo = StockState.INSTANCE.ipos.get(ticker.toUpperCase(Locale.ROOT));
      if (ipo != null && "OPEN".equals(ipo.status)) {
         MoneyState.Account account = MoneyState.INSTANCE.accounts.get(acc);
         if (account == null || account.frozen) {
            msg(s, "§cInvalid cash account.");
            return 0;
         }

         if (!ipo.currency.equalsIgnoreCase(account.currency)) {
            msg(s, "§cIPO currency is §f" + ipo.currency + "§c but cash account uses §f" + account.currency + "§c.");
            return 0;
         }

         try {
            if (!MoneyState.INSTANCE.canAccessAccount(acc, s.getPlayerOrException().getUUID())) {
               msg(s, "§cYou cannot subscribe using an account you cannot access.");
               return 0;
            }
         } catch (Exception e) {
            msg(s, "§cIPO subscriptions must be made by a player.");
            return 0;
         }

         long cost = Math.multiplyExact(ipo.priceMinor, shares);
         if (account.balance < cost) {
            msg(s, "§cInsufficient funds for IPO subscription. Required §f" + money(cost, ipo.currency));
            return 0;
         }

         String owner = owner(s);
         ipo.subscriptions.merge(owner, shares, Long::sum);
         if (ipo.subscriptionAccounts == null) {
            ipo.subscriptionAccounts = new LinkedHashMap<>();
         }

         ipo.subscriptionAccounts.put(owner, acc);
         StockState.INSTANCE.save();
         msg(s, "§aSubscribed to §f" + shares + " §ashares of §f" + ipo.ticker + " §7cash account " + ViceDisplayApi.label("account", acc));
         return 1;
      } else {
         msg(s, "§cIPO is not open.");
         return 0;
      }
   }

   private static int ipoAllocate(CommandSourceStack s, String ticker) {
      StockState.IPO ipo = StockState.INSTANCE.ipos.get(ticker.toUpperCase(Locale.ROOT));
      if (ipo == null) {
         msg(s, "§cUnknown IPO.");
         return 0;
      }

      if (ipo.proceedsAccount != null && MoneyState.INSTANCE.accounts.get(ipo.proceedsAccount) != null) {
         listCompany(s, ipo.exchangeCode, ipo.companyCoreId, ipo.ticker, ipo.sharesOffered, ipo.priceMinor / 100.0);
         StockState.ListedSecurity sec = StockState.INSTANCE.findSecurity(ipo.ticker);
         long remaining = ipo.sharesOffered;
         if (sec != null) {
            for (Entry<String, Long> sub : ipo.subscriptions.entrySet()) {
               if (remaining <= 0L) {
                  break;
               }

               long allocated = Math.min(sub.getValue(), remaining);
               String cash = ipo.subscriptionAccounts == null ? null : ipo.subscriptionAccounts.get(sub.getKey());
               long cost = Math.multiplyExact(ipo.priceMinor, allocated);
               if (cash != null
                  && stockSettlementTransfer(
                     cash, ipo.proceedsAccount, cost, ipo.currency, "Stock IPO subscription " + ipo.ticker, "IPO-" + ipo.id + "-" + sub.getKey()
                  )) {
                  addHolding(sub.getKey(), sec, allocated, ipo.priceMinor);
                  addHolding(companyOwnerRef(sec), sec, -allocated, ipo.priceMinor);
                  sec.treasuryShares = Math.max(0L, sec.treasuryShares - allocated);
                  sec.freeFloatShares = Math.min(sec.issuedShares, sec.freeFloatShares + allocated);
                  remaining -= allocated;
               } else {
                  StockState.INSTANCE.event(ipo.ticker, "IPO_ALLOCATION_FAILED", "Subscription for " + sub.getKey() + " could not settle.");
               }
            }
         }

         ipo.status = "ALLOCATED";
         StockState.INSTANCE.save();
         msg(s, "§aIPO allocated for §f" + ipo.ticker);
         return 1;
      } else {
         msg(s, "§cIPO has no valid company proceeds account.");
         return 0;
      }
   }

   private static int suspend(CommandSourceStack s, String ticker, String reason) {
      StockState.ListedSecurity sec = StockState.INSTANCE.findSecurity(ticker);
      if (sec == null) {
         msg(s, "§cUnknown ticker.");
         return 0;
      } else {
         sec.status = "SUSPENDED";
         StockState.Suspension su = new StockState.Suspension();
         su.ticker = sec.ticker;
         su.reason = reason;
         su.time = Instant.now().toString();
         su.source = "admin";
         StockState.INSTANCE.suspensions.put(sec.ticker, su);
         StockState.INSTANCE.event(sec.ticker, "SUSPENSION", sec.displayName + " suspended: " + reason);
         StockState.INSTANCE.save();
         msg(s, "§cSuspended §f" + sec.displayName + "§c: " + reason);
         return 1;
      }
   }

   private static int resume(CommandSourceStack s, String ticker) {
      StockState.ListedSecurity sec = StockState.INSTANCE.findSecurity(ticker);
      if (sec == null) {
         msg(s, "§cUnknown ticker.");
         return 0;
      } else {
         sec.status = "ACTIVE";
         StockState.INSTANCE.suspensions.remove(sec.ticker);
         StockState.INSTANCE.event(sec.ticker, "RESUME", sec.displayName + " trading resumed.");
         StockState.INSTANCE.save();
         msg(s, "§aResumed trading for §f" + sec.displayName);
         return 1;
      }
   }

   private static int suspensionInfo(CommandSourceStack s, String ticker) {
      StockState.Suspension su = StockState.INSTANCE.suspensions.get(ticker.toUpperCase(Locale.ROOT));
      if (su == null) {
         msg(s, "§aNo active suspension.");
         return 1;
      } else {
         msg(s, "§c" + ticker + " suspended §7" + su.time + "\n§7Reason: §f" + su.reason + "\n§7Source: §f" + su.source);
         return 1;
      }
   }

   private static int suspensionList(CommandSourceStack s) {
      for (StockState.Suspension su : StockState.INSTANCE.suspensions.values()) {
         msg(s, "§c" + su.ticker + " §7" + su.reason);
      }

      return 1;
   }

   private static int integrity(CommandSourceStack s, String ticker) {
      StockState.ListedSecurity sec = StockState.INSTANCE.findSecurity(ticker);
      if (sec == null) {
         msg(s, "§cUnknown ticker.");
         return 0;
      } else {
         StockValuationEngine.Valuation v = StockValuationEngine.valuation(sec);
         msg(
            s,
            "§bMarket integrity for §f"
               + sec.displayName
               + "\n§7Integrity Score: §f"
               + Math.round(v.score().integrity())
               + "/100\n§7Liquidity: §f"
               + v.score().liquidity()
               + "\n§7Risk: §f"
               + v.score().risk()
               + warnings(sec, v)
         );
         return 1;
      }
   }

   private static int marketIntegrity(CommandSourceStack s) {
      for (StockState.ListedSecurity sec : StockState.INSTANCE.securities.values()) {
         integrity(s, sec.ticker);
      }

      return 1;
   }

   private static int news(CommandSourceStack s, String ticker) {
      StockState.INSTANCE
         .events
         .stream()
         .filter(e -> ticker == null || ticker.equalsIgnoreCase(e.ticker))
         .limit(10L)
         .forEach(e -> msg(s, "§e" + e.time + " §7" + e.type + " §f" + e.text));
      return 1;
   }

   private static int top(CommandSourceStack s) {
      StockState.INSTANCE
         .securities
         .values()
         .stream()
         .sorted((a, b) -> Double.compare(b.performanceScore, a.performanceScore))
         .limit(10L)
         .forEach(
            sec -> msg(
               s,
               "§b"
                  + sec.displayName
                  + " §7["
                  + sec.ticker
                  + "] §f"
                  + Math.round(sec.performanceScore)
                  + "/100 §7price "
                  + money(sec.lastPriceMinor, sec.currency)
            )
         );
      return 1;
   }

   private static int marketHome(CommandSourceStack s) {
      msg(s, "§bVICE Stock Market §70.7.2-beta\n§7Use §f/market list§7, §f/stock quote <ticker>§7, §f/portfolio§7, §f/market news§7.");
      return 1;
   }

   private static void listSecurities(CommandSourceStack s) {
      for (StockState.ListedSecurity sec : StockState.INSTANCE.securities.values()) {
         msg(s, "§b" + sec.displayName + " §7[" + sec.ticker + "] §f" + money(sec.lastPriceMinor, sec.currency) + " §7" + sec.status);
      }
   }

   private static boolean hasReferencePrice(StockState.ListedSecurity sec) {
      if (sec == null) {
         return false;
      } else {
         return "true".equalsIgnoreCase(sec.metadata.getOrDefault("hasReferencePrice", "false"))
            ? true
            : sec.previousCloseMinor > 0L
               || sec.lastPriceMinor > 0L
               || sec.ipoPriceMinor > 0L && !"LISTED_NO_REFERENCE_PRICE".equals(sec.metadata.get("phase"));
      }
   }

   private static long referencePriceMinor(StockState.ListedSecurity sec) {
      if (sec == null) {
         return 0L;
      }

      if (sec.previousCloseMinor > 0L) {
         return sec.previousCloseMinor;
      }

      if (sec.lastPriceMinor > 0L) {
         return sec.lastPriceMinor;
      }

      try {
         return Long.parseLong(sec.metadata.getOrDefault("referencePriceMinor", Long.toString(Math.max(0L, sec.ipoPriceMinor))));
      } catch (Exception e) {
         return Math.max(0L, sec.ipoPriceMinor);
      }
   }

   private static boolean withinLimit(StockState.ListedSecurity sec, StockState.Exchange e, long px) {
      if (!hasReferencePrice(sec)) {
         return true;
      }

      long ref = referencePriceMinor(sec);
      double low = ref * (1.0 - e.dailyPriceLimitPercent / 100.0);
      double high = ref * (1.0 + e.dailyPriceLimitPercent / 100.0);
      return px >= low && px <= high;
   }

   private static long best(StockState.ListedSecurity sec, String side) {
      return StockState.INSTANCE
         .orders
         .values()
         .stream()
         .filter(o -> Objects.equals(o.securityId, sec.id) && "OPEN".equals(o.status) && side.equals(o.side) && o.remainingQuantity > 0L)
         .mapToLong(o -> o.limitPriceMinor)
         .filter(x -> x > 0L)
         .reduce(side.equals("BUY") ? Long::max : Long::min)
         .orElse(0L);
   }

   private static String spread(long bid, long ask) {
      return bid > 0L && ask > 0L ? String.format(Locale.ROOT, "%.1f%%", (ask - bid) * 100.0 / ((ask + bid) / 2.0)) : "-";
   }

   private static String age(String iso) {
      try {
         long h = Duration.between(Instant.parse(iso), Instant.now()).toHours();
         return h < 1L ? "just now" : (h < 24L ? h + "h ago" : h / 24L + "d ago");
      } catch (Exception e) {
         return "unknown age";
      }
   }

   private record CanonicalCompany(String coreId, String displayName, String economyName) {
   }
}
