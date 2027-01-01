package com.leon.vicecore.beta;

import com.leon.vicecore.ViceCoreState;
import com.leon.vicecore.api.ViceActionContext;
import com.leon.vicecore.api.ViceDisplayApi;
import com.leon.vicecore.api.ViceNotificationService;
import com.leon.vicecore.api.ViceOwnerRefService;
import com.leon.vicecore.api.VicePermissionService;
import com.leon.vicecore.api.VicePersonDirectory;
import com.leon.vicecore.api.ViceSuggestionApi;
import com.leon.viceeconomy.data.MoneyState;
import com.leon.vicestock.StockState;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;

public final class ViceBeta07Commands {
   private ViceBeta07Commands() {
   }

   public static void register(CommandDispatcher<CommandSourceStack> d) {
      registerVice(d);
      registerContracts(d);
      registerInsurance(d);
      registerLoanV2(d);
      registerCompany07(d);
      registerDebt(d);
   }

   private static void registerVice(CommandDispatcher<CommandSourceStack> d) {
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                    "vice"
                                 )
                                 .then(
                                    ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                                              "registry"
                                                                           )
                                                                           .executes(c -> registryRoot((CommandSourceStack)c.getSource())))
                                                                        .then(Commands.literal("persons").executes(c -> {
                                                                           lines((CommandSourceStack)c.getSource(), VicePersonDirectory.INSTANCE.listPersons(false));
                                                                           return 1;
                                                                        })))
                                                                     .then(
                                                                        ((LiteralArgumentBuilder)Commands.literal("sim-players").executes(c -> {
                                                                              lines((CommandSourceStack)c.getSource(), VicePersonDirectory.INSTANCE.listPersons(true));
                                                                              return 1;
                                                                           }))
                                                                           .then(
                                                                              ((LiteralArgumentBuilder)Commands.literal("register")
                                                                                    .requires(ViceBeta07Commands::admin))
                                                                                 .then(
                                                                                    Commands.argument("offlineIdentityName", StringArgumentType.word())
                                                                                       .then(
                                                                                          Commands.argument(
                                                                                                "displayName", StringArgumentType.greedyString()
                                                                                             )
                                                                                             .executes(
                                                                                                c -> {
                                                                                                   VicePersonDirectory.PersonRecord r = VicePersonDirectory.INSTANCE
                                                                                                      .registerGeneratedOfflinePerson(
                                                                                                         StringArgumentType.getString(c, "offlineIdentityName"),
                                                                                                         StringArgumentType.getString(c, "displayName"),
                                                                                                         actorUuid((CommandSourceStack)c.getSource()),
                                                                                                         "vice-core-manual"
                                                                                                      );
                                                                                                   msg(
                                                                                                      (CommandSourceStack)c.getSource(),
                                                                                                      "§aRegistered simulated player §f"
                                                                                                         + r.displayName
                                                                                                         + " §8("
                                                                                                         + VicePersonDirectory.shortUuid(r.uuid)
                                                                                                         + ")"
                                                                                                   );
                                                                                                   return 1;
                                                                                                }
                                                                                             )
                                                                                       )
                                                                                 )
                                                                           )
                                                                     ))
                                                                  .then(
                                                                     Commands.literal("companies")
                                                                        .executes(c -> registryCompanies((CommandSourceStack)c.getSource()))
                                                                  ))
                                                               .then(Commands.literal("banks").executes(c -> registryBanks((CommandSourceStack)c.getSource()))))
                                                            .then(
                                                               Commands.literal("currencies")
                                                                  .executes(c -> registryCurrencies((CommandSourceStack)c.getSource()))
                                                            ))
                                                         .then(Commands.literal("jurisdictions").executes(c -> {
                                                            ViceCoreState.INSTANCE
                                                               .jurisdictions
                                                               .values()
                                                               .forEach(j -> msg((CommandSourceStack)c.getSource(), "§f" + j.name + " §8(" + j.id + ")"));
                                                            return 1;
                                                         })))
                                                      .then(Commands.literal("accounts").executes(c -> registryAccounts((CommandSourceStack)c.getSource()))))
                                                   .then(Commands.literal("stocks").executes(c -> registryStocks((CommandSourceStack)c.getSource()))))
                                                .then(Commands.literal("contracts").executes(c -> {
                                                   lines((CommandSourceStack)c.getSource(), ViceContractState.INSTANCE.list(""));
                                                   return 1;
                                                })))
                                             .then(Commands.literal("insurance").executes(c -> {
                                                lines((CommandSourceStack)c.getSource(), ViceInsuranceState.INSTANCE.list(""));
                                                return 1;
                                             })))
                                          .then(Commands.literal("loans").executes(c -> {
                                             lines((CommandSourceStack)c.getSource(), ViceLoanV2State.INSTANCE.list(""));
                                             return 1;
                                          })))
                                       .then(Commands.literal("debts").executes(c -> {
                                          lines((CommandSourceStack)c.getSource(), ViceDebtState.INSTANCE.list(""));
                                          return 1;
                                       }))
                                 ))
                              .then(
                                 ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                                        "doctor"
                                                                     )
                                                                     .executes(c -> doctorRoot((CommandSourceStack)c.getSource())))
                                                                  .then(
                                                                     Commands.literal("economy").executes(c -> doctorEconomy((CommandSourceStack)c.getSource()))
                                                                  ))
                                                               .then(Commands.literal("stock").executes(c -> doctorStock((CommandSourceStack)c.getSource()))))
                                                            .then(Commands.literal("territory").executes(c -> doctorTerritory((CommandSourceStack)c.getSource()))))
                                                         .then(Commands.literal("permissions").executes(c -> {
                                                            lines((CommandSourceStack)c.getSource(), VicePermissionService.doctor());
                                                            return 1;
                                                         })))
                                                      .then(Commands.literal("display").executes(c -> {
                                                         lines((CommandSourceStack)c.getSource(), ViceDisplayApi.doctorUx());
                                                         return 1;
                                                      })))
                                                   .then(Commands.literal("contracts").executes(c -> {
                                                      lines((CommandSourceStack)c.getSource(), ViceContractState.INSTANCE.doctor());
                                                      return 1;
                                                   })))
                                                .then(Commands.literal("loans").executes(c -> {
                                                   lines((CommandSourceStack)c.getSource(), ViceLoanV2State.INSTANCE.doctor());
                                                   return 1;
                                                })))
                                             .then(Commands.literal("debt").executes(c -> {
                                                lines((CommandSourceStack)c.getSource(), ViceDebtState.INSTANCE.doctor());
                                                return 1;
                                             })))
                                          .then(Commands.literal("insurance").executes(c -> {
                                             lines((CommandSourceStack)c.getSource(), ViceInsuranceState.INSTANCE.doctor());
                                             return 1;
                                          })))
                                       .then(Commands.literal("simulator").executes(c -> doctorSimulator((CommandSourceStack)c.getSource()))))
                                    .then(
                                       Commands.literal("fix")
                                          .then(((LiteralArgumentBuilder)Commands.literal("safe").requires(ViceBeta07Commands::admin)).executes(c -> {
                                             int fixed = applySafeMigration((CommandSourceStack)c.getSource());
                                             msg((CommandSourceStack)c.getSource(), "§aSafe fixes applied. Repairs/metadata updates: §f" + fixed);
                                             return 1;
                                          }))
                                    )
                              ))
                           .then(
                              ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("migrate")
                                       .then(Commands.literal("status").executes(c -> {
                                          lines((CommandSourceStack)c.getSource(), migrationStatus());
                                          return 1;
                                       })))
                                    .then(Commands.literal("preview").executes(c -> {
                                       lines((CommandSourceStack)c.getSource(), migrationPreview());
                                       return 1;
                                    })))
                                 .then(
                                    ((LiteralArgumentBuilder)Commands.literal("apply").requires(ViceBeta07Commands::admin))
                                       .executes(c -> migrateApplyCommand((CommandSourceStack)c.getSource()))
                                 )
                           ))
                        .then(
                           Commands.literal("backup")
                              .then(
                                 ((LiteralArgumentBuilder)Commands.literal("create").requires(ViceBeta07Commands::admin))
                                    .executes(c -> backupCreateCommand((CommandSourceStack)c.getSource()))
                              )
                        ))
                     .then(
                        ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("permissions")
                                    .then(
                                       Commands.literal("list")
                                          .then(
                                             Commands.argument("entity", StringArgumentType.string()).suggests(ViceSuggestionApi::allRefs).executes(c -> {
                                                lines((CommandSourceStack)c.getSource(), VicePermissionService.list(StringArgumentType.getString(c, "entity")));
                                                return 1;
                                             })
                                          )
                                    ))
                                 .then(
                                    ((LiteralArgumentBuilder)Commands.literal("grant").requires(ViceBeta07Commands::admin))
                                       .then(
                                          Commands.argument("entity", StringArgumentType.string())
                                             .suggests(ViceSuggestionApi::allRefs)
                                             .then(
                                                Commands.argument("player", StringArgumentType.string())
                                                   .suggests(ViceSuggestionApi::persons)
                                                   .then(Commands.argument("permission", StringArgumentType.word()).executes(c -> {
                                                      String player = playerRef((CommandSourceStack)c.getSource(), StringArgumentType.getString(c, "player"));
                                                      VicePermissionService.grant(
                                                         StringArgumentType.getString(c, "entity"), player, StringArgumentType.getString(c, "permission")
                                                      );
                                                      msg((CommandSourceStack)c.getSource(), "§aPermission granted to §f" + ViceOwnerRefService.display(player));
                                                      return 1;
                                                   }))
                                             )
                                       )
                                 ))
                              .then(
                                 ((LiteralArgumentBuilder)Commands.literal("revoke").requires(ViceBeta07Commands::admin))
                                    .then(
                                       Commands.argument("entity", StringArgumentType.string())
                                          .suggests(ViceSuggestionApi::allRefs)
                                          .then(
                                             Commands.argument("player", StringArgumentType.string())
                                                .suggests(ViceSuggestionApi::persons)
                                                .then(Commands.argument("permission", StringArgumentType.word()).executes(c -> {
                                                   String player = playerRef((CommandSourceStack)c.getSource(), StringArgumentType.getString(c, "player"));
                                                   VicePermissionService.revoke(
                                                      StringArgumentType.getString(c, "entity"), player, StringArgumentType.getString(c, "permission")
                                                   );
                                                   msg((CommandSourceStack)c.getSource(), "§aPermission revoked.");
                                                   return 1;
                                                }))
                                          )
                                    )
                              ))
                           .then(
                              Commands.literal("explain")
                                 .then(Commands.argument("commandOrAction", StringArgumentType.greedyString()).executes(c -> {
                                    msg((CommandSourceStack)c.getSource(), VicePermissionService.explain(StringArgumentType.getString(c, "commandOrAction")));
                                    return 1;
                                 }))
                           )
                     ))
                  .then(
                     ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("notifications")
                                 .executes(c -> notifications((CommandSourceStack)c.getSource(), false)))
                              .then(Commands.literal("mine").executes(c -> notifications((CommandSourceStack)c.getSource(), false))))
                           .then(Commands.literal("unread").executes(c -> notifications((CommandSourceStack)c.getSource(), true))))
                        .then(
                           Commands.literal("read")
                              .then(
                                 Commands.argument("notificationId", StringArgumentType.word())
                                    .executes(c -> notificationRead((CommandSourceStack)c.getSource(), StringArgumentType.getString(c, "notificationId")))
                              )
                        )
                  ))
               .then(
                  ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                "help"
                                             )
                                             .then(Commands.literal("start").executes(c -> help((CommandSourceStack)c.getSource(), "start"))))
                                          .then(Commands.literal("economy").executes(c -> help((CommandSourceStack)c.getSource(), "economy"))))
                                       .then(Commands.literal("company").executes(c -> help((CommandSourceStack)c.getSource(), "company"))))
                                    .then(Commands.literal("bank").executes(c -> help((CommandSourceStack)c.getSource(), "bank"))))
                                 .then(Commands.literal("stock").executes(c -> help((CommandSourceStack)c.getSource(), "stock"))))
                              .then(Commands.literal("shop").executes(c -> help((CommandSourceStack)c.getSource(), "shop"))))
                           .then(Commands.literal("contracts").executes(c -> help((CommandSourceStack)c.getSource(), "contracts"))))
                        .then(Commands.literal("insurance").executes(c -> help((CommandSourceStack)c.getSource(), "insurance"))))
                     .then(Commands.literal("simulator").executes(c -> help((CommandSourceStack)c.getSource(), "simulator")))
               ))
            .then(
               ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                    "setup"
                                 )
                                 .then(Commands.literal("economy").executes(c -> setup((CommandSourceStack)c.getSource(), "economy"))))
                              .then(Commands.literal("country").executes(c -> setup((CommandSourceStack)c.getSource(), "country"))))
                           .then(Commands.literal("company").executes(c -> setup((CommandSourceStack)c.getSource(), "company"))))
                        .then(Commands.literal("stock-market").executes(c -> setup((CommandSourceStack)c.getSource(), "stock-market"))))
                     .then(Commands.literal("contracts").executes(c -> setup((CommandSourceStack)c.getSource(), "contracts"))))
                  .then(Commands.literal("insurance").executes(c -> setup((CommandSourceStack)c.getSource(), "insurance")))
            )
      );
   }

   private static void registerContracts(CommandDispatcher<CommandSourceStack> d) {
      LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("contract");
      root.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                          "create"
                                       )
                                       .then(
                                          Commands.literal("custom")
                                             .then(
                                                Commands.argument("title", StringArgumentType.greedyString())
                                                   .executes(
                                                      c -> {
                                                         ViceContractState.Contract ctr = ViceContractState.INSTANCE
                                                            .create("custom", StringArgumentType.getString(c, "title"), actor((CommandSourceStack)c.getSource()));
                                                         msg((CommandSourceStack)c.getSource(), "§aCreated contract §f" + ctr.id);
                                                         return 1;
                                                      }
                                                   )
                                             )
                                       ))
                                    .then(typedContract("loan")))
                                 .then(typedContract("rent")))
                              .then(typedContract("employment")))
                           .then(typedContract("service")))
                        .then(typedContract("direct_debit")))
                     .then(typedContract("tax_obligation")))
                  .then(typedContract("stock_dividend")))
               .then(typedContract("insurance_policy")))
            .then(typedContract("installment"))
      );
      root.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("list")
                        .executes(c -> loanUsage((CommandSourceStack)c.getSource(), "list")))
                     .then(Commands.literal("mine").executes(c -> {
                        lines((CommandSourceStack)c.getSource(), ViceContractState.INSTANCE.list(actor((CommandSourceStack)c.getSource())));
                        return 1;
                     })))
                  .then(
                     Commands.literal("company")
                        .then(Commands.argument("company", StringArgumentType.word()).suggests(ViceSuggestionApi::companies).executes(c -> {
                           lines((CommandSourceStack)c.getSource(), ViceContractState.INSTANCE.list(companyRef(StringArgumentType.getString(c, "company"))));
                           return 1;
                        }))
                  ))
               .then(
                  Commands.literal("bank")
                     .then(Commands.argument("bank", StringArgumentType.word()).suggests(ViceSuggestionApi::banks).executes(c -> {
                        lines((CommandSourceStack)c.getSource(), ViceContractState.INSTANCE.list("bank:" + StringArgumentType.getString(c, "bank")));
                        return 1;
                     }))
               ))
            .then(
               Commands.literal("jurisdiction")
                  .then(Commands.argument("jurisdiction", StringArgumentType.word()).suggests(ViceSuggestionApi::jurisdictions).executes(c -> {
                     lines((CommandSourceStack)c.getSource(), ViceContractState.INSTANCE.list("jurisdiction:" + StringArgumentType.getString(c, "jurisdiction")));
                     return 1;
                  }))
            )
      );
      root.then(
         Commands.literal("view")
            .then(Commands.argument("contractId", StringArgumentType.word()).suggests(ViceSuggestionApi::contracts).executes(c -> {
               msg((CommandSourceStack)c.getSource(), ViceContractState.INSTANCE.view(StringArgumentType.getString(c, "contractId")));
               return 1;
            }))
      );
      root.then(
         Commands.literal("sign")
            .then(Commands.argument("contractId", StringArgumentType.word()).suggests(ViceSuggestionApi::contracts).executes(c -> {
               boolean ok = ViceContractState.INSTANCE.sign(StringArgumentType.getString(c, "contractId"), actor((CommandSourceStack)c.getSource()));
               msg((CommandSourceStack)c.getSource(), ok ? "§aContract signed." : "§cUnknown contract.");
               return ok ? 1 : 0;
            }))
      );
      root.then(
         Commands.literal("decline")
            .then(
               Commands.argument("contractId", StringArgumentType.word())
                  .suggests(ViceSuggestionApi::contracts)
                  .then(
                     Commands.argument("reason", StringArgumentType.greedyString())
                        .executes(
                           c -> setContract(
                              (CommandSourceStack)c.getSource(), StringArgumentType.getString(c, "contractId"), "cancelled", StringArgumentType.getString(c, "reason")
                           )
                        )
                  )
            )
      );
      root.then(
         Commands.literal("terminate")
            .then(
               Commands.argument("contractId", StringArgumentType.word())
                  .suggests(ViceSuggestionApi::contracts)
                  .then(
                     Commands.argument("reason", StringArgumentType.greedyString())
                        .executes(
                           c -> setContract(
                              (CommandSourceStack)c.getSource(), StringArgumentType.getString(c, "contractId"), "terminated", StringArgumentType.getString(c, "reason")
                           )
                        )
                  )
            )
      );
      root.then(
         Commands.literal("breach")
            .then(
               Commands.argument("contractId", StringArgumentType.word())
                  .suggests(ViceSuggestionApi::contracts)
                  .then(
                     Commands.argument("reason", StringArgumentType.greedyString())
                        .executes(
                           c -> setContract(
                              (CommandSourceStack)c.getSource(), StringArgumentType.getString(c, "contractId"), "breached", StringArgumentType.getString(c, "reason")
                           )
                        )
                  )
            )
      );
      root.then(
         Commands.literal("pay")
            .then(
               Commands.argument("contractId", StringArgumentType.word())
                  .suggests(ViceSuggestionApi::contracts)
                  .executes(
                     c -> {
                        boolean ok = ViceContractState.INSTANCE.pay(StringArgumentType.getString(c, "contractId"));
                        msg(
                           (CommandSourceStack)c.getSource(),
                           ok
                              ? "§aContract payment transferred through Economy."
                              : "§cContract payment failed. Contract needs payerAccount/payeeAccount metadata, balance, and active/payable status."
                        );
                        return ok ? 1 : 0;
                     }
                  )
            )
      );
      root.then(
         Commands.literal("audit")
            .then(Commands.argument("contractId", StringArgumentType.word()).suggests(ViceSuggestionApi::contracts).executes(c -> {
               msg((CommandSourceStack)c.getSource(), ViceContractState.INSTANCE.view(StringArgumentType.getString(c, "contractId")));
               return 1;
            }))
      );
      d.register(root);
   }

   private static LiteralArgumentBuilder<CommandSourceStack> typedContract(String type) {
      return (LiteralArgumentBuilder<CommandSourceStack>)Commands.literal(type)
         .then(
            Commands.argument("title", StringArgumentType.string())
               .then(
                  Commands.argument("ownerRef", StringArgumentType.string())
                     .suggests(ViceSuggestionApi::allRefs)
                     .then(
                        Commands.argument("counterpartyRef", StringArgumentType.string())
                           .suggests(ViceSuggestionApi::allRefs)
                           .then(
                              Commands.argument("amount", DoubleArgumentType.doubleArg(0.0))
                                 .then(
                                    Commands.argument("currency", StringArgumentType.word())
                                       .suggests(ViceSuggestionApi::currencies)
                                       .then(
                                          Commands.argument("payerAccount", StringArgumentType.word())
                                             .suggests(ViceSuggestionApi::accounts)
                                             .then(
                                                Commands.argument("payeeAccount", StringArgumentType.word())
                                                   .suggests(ViceSuggestionApi::accounts)
                                                   .then(
                                                      Commands.argument("interval", StringArgumentType.word())
                                                         .then(
                                                            Commands.argument("reason", StringArgumentType.greedyString())
                                                               .executes(
                                                                  c -> contractCreateStructured(
                                                                     (CommandSourceStack)c.getSource(),
                                                                     type,
                                                                     StringArgumentType.getString(c, "title"),
                                                                     StringArgumentType.getString(c, "ownerRef"),
                                                                     StringArgumentType.getString(c, "counterpartyRef"),
                                                                     MoneyState.toMinor(DoubleArgumentType.getDouble(c, "amount")),
                                                                     StringArgumentType.getString(c, "currency"),
                                                                     StringArgumentType.getString(c, "payerAccount"),
                                                                     StringArgumentType.getString(c, "payeeAccount"),
                                                                     StringArgumentType.getString(c, "interval"),
                                                                     StringArgumentType.getString(c, "reason")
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

   private static void registerDebt(CommandDispatcher<CommandSourceStack> d) {
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                              "debt"
                           )
                           .executes(c -> {
                              debtUsage((CommandSourceStack)c.getSource());
                              return 1;
                           }))
                        .then(
                           ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("list").then(Commands.literal("mine").executes(c -> {
                                    lines((CommandSourceStack)c.getSource(), ViceDebtState.INSTANCE.list(actor((CommandSourceStack)c.getSource())));
                                    return 1;
                                 })))
                                 .then(
                                    Commands.literal("company")
                                       .then(
                                          Commands.argument("company", StringArgumentType.word()).suggests(ViceSuggestionApi::companies).executes(c -> {
                                             lines(
                                                (CommandSourceStack)c.getSource(), ViceDebtState.INSTANCE.list(companyRef(StringArgumentType.getString(c, "company")))
                                             );
                                             return 1;
                                          })
                                       )
                                 ))
                              .then(
                                 Commands.literal("jurisdiction")
                                    .then(
                                       Commands.argument("jurisdiction", StringArgumentType.word())
                                          .suggests(ViceSuggestionApi::jurisdictions)
                                          .executes(c -> {
                                             lines(
                                                (CommandSourceStack)c.getSource(),
                                                ViceDebtState.INSTANCE.list("jurisdiction:" + StringArgumentType.getString(c, "jurisdiction"))
                                             );
                                             return 1;
                                          })
                                    )
                              )
                        ))
                     .then(Commands.literal("view").then(Commands.argument("debtId", StringArgumentType.word()).executes(c -> {
                        msg((CommandSourceStack)c.getSource(), ViceDebtState.INSTANCE.view(StringArgumentType.getString(c, "debtId")));
                        return 1;
                     }))))
                  .then(
                     Commands.literal("pay")
                        .then(
                           Commands.argument("debtId", StringArgumentType.word())
                              .then(
                                 Commands.argument("fromAccount", StringArgumentType.word())
                                    .suggests(ViceSuggestionApi::accounts)
                                    .then(
                                       Commands.argument("amount", DoubleArgumentType.doubleArg(0.01))
                                          .executes(
                                             c -> {
                                                String result = ViceDebtState.INSTANCE
                                                   .payAndDescribe(
                                                      StringArgumentType.getString(c, "debtId"),
                                                      StringArgumentType.getString(c, "fromAccount"),
                                                      MoneyState.toMinor(DoubleArgumentType.getDouble(c, "amount"))
                                                   );
                                                msg((CommandSourceStack)c.getSource(), result);
                                                return result.startsWith("§c") ? 0 : 1;
                                             }
                                          )
                                    )
                              )
                        )
                  ))
               .then(
                  ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                "total"
                                             )
                                             .executes(c -> {
                                                debtTotalUsage((CommandSourceStack)c.getSource());
                                                return 1;
                                             }))
                                          .then(Commands.literal("mine").executes(c -> {
                                             lines((CommandSourceStack)c.getSource(), ViceDebtState.INSTANCE.publicTotal(actor((CommandSourceStack)c.getSource())));
                                             return 1;
                                          })))
                                       .then(
                                          Commands.literal("player")
                                             .then(
                                                Commands.argument("player", StringArgumentType.string())
                                                   .suggests(ViceSuggestionApi::persons)
                                                   .executes(
                                                      c -> {
                                                         lines(
                                                            (CommandSourceStack)c.getSource(),
                                                            ViceDebtState.INSTANCE
                                                               .publicTotal(playerRef((CommandSourceStack)c.getSource(), StringArgumentType.getString(c, "player")))
                                                         );
                                                         return 1;
                                                      }
                                                   )
                                             )
                                       ))
                                    .then(
                                       Commands.literal("company")
                                          .then(
                                             Commands.argument("company", StringArgumentType.word())
                                                .suggests(ViceSuggestionApi::companies)
                                                .executes(c -> {
                                                   lines(
                                                      (CommandSourceStack)c.getSource(),
                                                      ViceDebtState.INSTANCE.publicTotal(companyRef(StringArgumentType.getString(c, "company")))
                                                   );
                                                   return 1;
                                                })
                                          )
                                    ))
                                 .then(
                                    Commands.literal("institution")
                                       .then(
                                          Commands.argument("institution", StringArgumentType.word())
                                             .suggests(ViceSuggestionApi::institutions)
                                             .executes(c -> {
                                                lines(
                                                   (CommandSourceStack)c.getSource(),
                                                   ViceDebtState.INSTANCE.publicTotal("institution:" + StringArgumentType.getString(c, "institution"))
                                                );
                                                return 1;
                                             })
                                       )
                                 ))
                              .then(
                                 Commands.literal("bank")
                                    .then(Commands.argument("bank", StringArgumentType.word()).suggests(ViceSuggestionApi::banks).executes(c -> {
                                       lines((CommandSourceStack)c.getSource(), ViceDebtState.INSTANCE.publicTotal("bank:" + StringArgumentType.getString(c, "bank")));
                                       return 1;
                                    }))
                              ))
                           .then(
                              Commands.literal("authority")
                                 .then(Commands.argument("authority", StringArgumentType.word()).suggests(ViceSuggestionApi::institutions).executes(c -> {
                                    lines(
                                       (CommandSourceStack)c.getSource(),
                                       ViceDebtState.INSTANCE.publicTotal("authority:" + StringArgumentType.getString(c, "authority"))
                                    );
                                    return 1;
                                 }))
                           ))
                        .then(
                           Commands.literal("jurisdiction")
                              .then(
                                 Commands.argument("jurisdiction", StringArgumentType.word()).suggests(ViceSuggestionApi::jurisdictions).executes(c -> {
                                    lines(
                                       (CommandSourceStack)c.getSource(),
                                       ViceDebtState.INSTANCE.publicTotal("jurisdiction:" + StringArgumentType.getString(c, "jurisdiction"))
                                    );
                                    return 1;
                                 })
                              )
                        ))
                     .then(
                        Commands.literal("ref")
                           .then(Commands.argument("ownerRef", StringArgumentType.string()).suggests(ViceSuggestionApi::allRefs).executes(c -> {
                              lines((CommandSourceStack)c.getSource(), ViceDebtState.INSTANCE.publicTotal(StringArgumentType.getString(c, "ownerRef")));
                              return 1;
                           }))
                     )
               ))
            .then(Commands.literal("doctor").executes(c -> {
               lines((CommandSourceStack)c.getSource(), ViceDebtState.INSTANCE.doctor());
               return 1;
            }))
      );
   }

   private static void debtTotalUsage(CommandSourceStack s) {
      msg(
         s,
         "§bPublic debt total commands\n§f/debt total player <player>\n§f/debt total company <company>\n§f/debt total institution <institution>\n§f/debt total bank <bank>\n§f/debt total authority <authority>\n§f/debt total jurisdiction <jurisdiction>\n§f/debt total ref <ownerRef>\n§8Shows total original, paid and outstanding debt by currency. Public by design."
      );
   }

   private static void debtUsage(CommandSourceStack s) {
      msg(
         s,
         "§bVICE Debt commands\n§7/debt total player <player> §8(public)\n§7/debt total company <company> §8(public)\n§7/debt total institution <institution> §8(public)\n§7/debt total jurisdiction <jurisdiction> §8(public)\n§7/debt list mine\n§7/debt list company <company>\n§7/debt list jurisdiction <jurisdiction>\n§7/debt view <debtId>\n§7/debt pay <debtId> <fromAccount> <amount>\n§8Debts are issued when a valid charge cannot be paid immediately, e.g. state build bills, failed obligations, or future Justice/bankruptcy cases."
      );
   }

   private static void registerLoanV2(CommandDispatcher<CommandSourceStack> d) {
      LiteralArgumentBuilder<CommandSourceStack> root = (LiteralArgumentBuilder<CommandSourceStack>)Commands.literal("loan")
         .executes(c -> loanUsage((CommandSourceStack)c.getSource(), "root"));
      root.then(
         ((LiteralArgumentBuilder)Commands.literal("offer").executes(c -> loanUsage((CommandSourceStack)c.getSource(), "offer")))
            .then(
               ((RequiredArgumentBuilder)Commands.argument("bank", StringArgumentType.word())
                     .suggests(ViceSuggestionApi::banks)
                     .then(
                        Commands.literal("player")
                           .then(
                              Commands.argument("player", StringArgumentType.string()).suggests(ViceSuggestionApi::persons).then(loanOfferTail("player"))
                           )
                     ))
                  .then(
                     Commands.literal("company")
                        .then(
                           Commands.argument("company", StringArgumentType.word()).suggests(ViceSuggestionApi::companies).then(loanOfferTail("company"))
                        )
                  )
            )
      );
      root.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("request").executes(c -> loanUsage((CommandSourceStack)c.getSource(), "request")))
               .then(
                  ((LiteralArgumentBuilder)Commands.literal("player").executes(c -> loanUsage((CommandSourceStack)c.getSource(), "request-player")))
                     .then(Commands.argument("bank", StringArgumentType.word()).suggests(ViceSuggestionApi::banks).then(loanRequestTail("player")))
               ))
            .then(
               ((LiteralArgumentBuilder)Commands.literal("company").executes(c -> loanUsage((CommandSourceStack)c.getSource(), "request-company")))
                  .then(
                     Commands.argument("company", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::companies)
                        .then(Commands.argument("bank", StringArgumentType.word()).suggests(ViceSuggestionApi::banks).then(loanRequestTail("company")))
                  )
            )
      );
      root.then(
         Commands.literal("approve")
            .then(
               Commands.argument("requestId", StringArgumentType.word())
                  .suggests(ViceSuggestionApi::pendingLoanRequests)
                  .then(
                     Commands.argument("repaymentAccount", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::accounts)
                        .then(
                           Commands.argument("interest", DoubleArgumentType.doubleArg(0.0))
                              .executes(
                                 c -> loanApprove(
                                    (CommandSourceStack)c.getSource(),
                                    StringArgumentType.getString(c, "requestId"),
                                    StringArgumentType.getString(c, "repaymentAccount"),
                                    DoubleArgumentType.getDouble(c, "interest")
                                 )
                              )
                        )
                  )
            )
      );
      root.then(
         Commands.literal("reject")
            .then(
               Commands.argument("requestId", StringArgumentType.word())
                  .suggests(ViceSuggestionApi::pendingLoanRequests)
                  .then(
                     Commands.argument("reason", StringArgumentType.greedyString())
                        .executes(
                           c -> loanReject((CommandSourceStack)c.getSource(), StringArgumentType.getString(c, "requestId"), StringArgumentType.getString(c, "reason"))
                        )
                  )
            )
      );
      root.then(
         Commands.literal("accept")
            .then(
               Commands.argument("offerId", StringArgumentType.word())
                  .suggests(ViceSuggestionApi::pendingLoanOffers)
                  .then(
                     Commands.argument("borrowerAccount", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::accounts)
                        .executes(
                           c -> loanAccept(
                              (CommandSourceStack)c.getSource(), StringArgumentType.getString(c, "offerId"), StringArgumentType.getString(c, "borrowerAccount")
                           )
                        )
                  )
            )
      );
      root.then(
         Commands.literal("decline")
            .then(
               Commands.argument("offerId", StringArgumentType.word())
                  .suggests(ViceSuggestionApi::pendingLoanOffers)
                  .executes(c -> loanDecline((CommandSourceStack)c.getSource(), StringArgumentType.getString(c, "offerId")))
            )
      );
      root.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("list")
                        .executes(c -> loanUsage((CommandSourceStack)c.getSource(), "list")))
                     .then(Commands.literal("mine").executes(c -> {
                        lines((CommandSourceStack)c.getSource(), ViceLoanV2State.INSTANCE.list(actor((CommandSourceStack)c.getSource())));
                        return 1;
                     })))
                  .then(
                     Commands.literal("company")
                        .then(Commands.argument("company", StringArgumentType.word()).suggests(ViceSuggestionApi::companies).executes(c -> {
                           lines((CommandSourceStack)c.getSource(), ViceLoanV2State.INSTANCE.list(companyRef(StringArgumentType.getString(c, "company"))));
                           return 1;
                        }))
                  ))
               .then(
                  Commands.literal("bank")
                     .then(Commands.argument("bank", StringArgumentType.word()).suggests(ViceSuggestionApi::banks).executes(c -> {
                        lines((CommandSourceStack)c.getSource(), ViceLoanV2State.INSTANCE.list("bank:" + StringArgumentType.getString(c, "bank")));
                        return 1;
                     }))
               ))
            .then(Commands.literal("pending").executes(c -> {
               lines((CommandSourceStack)c.getSource(), ViceLoanV2State.INSTANCE.list("pending"));
               return 1;
            }))
      );
      root.then(
         Commands.literal("view").then(Commands.argument("loanId", StringArgumentType.word()).suggests(ViceSuggestionApi::loans).executes(c -> {
            msg((CommandSourceStack)c.getSource(), ViceLoanV2State.INSTANCE.view(StringArgumentType.getString(c, "loanId")));
            return 1;
         }))
      );
      root.then(
         Commands.literal("pay")
            .then(
               Commands.argument("loanId", StringArgumentType.word())
                  .suggests(ViceSuggestionApi::activeLoans)
                  .then(
                     Commands.argument("fromAccount", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::accounts)
                        .then(
                           Commands.argument("amount", DoubleArgumentType.doubleArg(0.01))
                              .executes(
                                 c -> {
                                    boolean ok = ViceLoanV2State.INSTANCE
                                       .pay(
                                          StringArgumentType.getString(c, "loanId"),
                                          StringArgumentType.getString(c, "fromAccount"),
                                          MoneyState.toMinor(DoubleArgumentType.getDouble(c, "amount"))
                                       );
                                    msg(
                                       (CommandSourceStack)c.getSource(),
                                       ok ? "§aLoan repayment transferred." : "§cLoan repayment failed. Check owner, account, currency and active status."
                                    );
                                    return ok ? 1 : 0;
                                 }
                              )
                        )
                  )
            )
      );
      d.register(root);
   }

   private static RequiredArgumentBuilder<CommandSourceStack, Double> loanOfferTail(String kind) {
      RequiredArgumentBuilder<CommandSourceStack, Double> amount = Commands.argument("amount", DoubleArgumentType.doubleArg(0.01));
      amount.executes(c -> loanMissing((CommandSourceStack)c.getSource(), "offer", "interval", "Allowed intervals: hourly, daily, weekly, monthly."));
      RequiredArgumentBuilder<CommandSourceStack, String> interval = (RequiredArgumentBuilder<CommandSourceStack, String>)Commands.argument(
            "interval", StringArgumentType.word()
         )
         .suggests(ViceSuggestionApi::loanIntervals)
         .executes(c -> loanMissing((CommandSourceStack)c.getSource(), "offer", "term", "Term is the number of intervals, e.g. 12."));
      RequiredArgumentBuilder<CommandSourceStack, Long> term = (RequiredArgumentBuilder<CommandSourceStack, Long>)Commands.argument("term", LongArgumentType.longArg(1L))
         .suggests(ViceSuggestionApi::loanTerms)
         .executes(c -> loanMissing((CommandSourceStack)c.getSource(), "offer", "interest", "Interest is a percent number, e.g. 5."));
      RequiredArgumentBuilder<CommandSourceStack, Double> interest = (RequiredArgumentBuilder<CommandSourceStack, Double>)Commands.argument(
            "interest", DoubleArgumentType.doubleArg(0.0)
         )
         .suggests(ViceSuggestionApi::loanInterestRates)
         .executes(c -> loanMissing((CommandSourceStack)c.getSource(), "offer", "repaymentAccount", "This account must belong to the borrower."));
      RequiredArgumentBuilder<CommandSourceStack, String> repayment = (RequiredArgumentBuilder<CommandSourceStack, String>)Commands.argument(
            "repaymentAccount", StringArgumentType.word()
         )
         .suggests(ViceSuggestionApi::accounts)
         .executes(c -> loanMissing((CommandSourceStack)c.getSource(), "offer", "reason", "Reason can contain spaces; just type the rest of the text."));
      RequiredArgumentBuilder<CommandSourceStack, String> reason = (RequiredArgumentBuilder<CommandSourceStack, String>)Commands.argument(
            "reason", StringArgumentType.greedyString()
         )
         .executes(
            c -> {
               String id = "player".equals(kind) ? StringArgumentType.getString(c, "player") : StringArgumentType.getString(c, "company");
               return loanOffer(
                  (CommandSourceStack)c.getSource(),
                  StringArgumentType.getString(c, "bank"),
                  kind,
                  id,
                  MoneyState.toMinor(DoubleArgumentType.getDouble(c, "amount")),
                  StringArgumentType.getString(c, "interval"),
                  LongArgumentType.getLong(c, "term"),
                  DoubleArgumentType.getDouble(c, "interest"),
                  StringArgumentType.getString(c, "repaymentAccount"),
                  StringArgumentType.getString(c, "reason")
               );
            }
         );
      repayment.then(reason);
      interest.then(repayment);
      term.then(interest);
      interval.then(term);
      amount.then(interval);
      return amount;
   }

   private static RequiredArgumentBuilder<CommandSourceStack, Double> loanRequestTail(String kind) {
      RequiredArgumentBuilder<CommandSourceStack, Double> amount = Commands.argument("amount", DoubleArgumentType.doubleArg(0.01));
      amount.executes(c -> loanMissing((CommandSourceStack)c.getSource(), "request", "interval", "Allowed intervals: hourly, daily, weekly, monthly."));
      RequiredArgumentBuilder<CommandSourceStack, String> interval = (RequiredArgumentBuilder<CommandSourceStack, String>)Commands.argument(
            "interval", StringArgumentType.word()
         )
         .suggests(ViceSuggestionApi::loanIntervals)
         .executes(c -> loanMissing((CommandSourceStack)c.getSource(), "request", "term", "Term is the number of intervals, e.g. 12."));
      RequiredArgumentBuilder<CommandSourceStack, Long> term = (RequiredArgumentBuilder<CommandSourceStack, Long>)Commands.argument("term", LongArgumentType.longArg(1L))
         .suggests(ViceSuggestionApi::loanTerms)
         .executes(c -> loanMissing((CommandSourceStack)c.getSource(), "request", "purpose", "Purpose is one quoted word/string, e.g. \"New ovens\"."));
      RequiredArgumentBuilder<CommandSourceStack, String> purpose = (RequiredArgumentBuilder<CommandSourceStack, String>)Commands.argument(
            "purpose", StringArgumentType.string()
         )
         .executes(c -> loanMissing((CommandSourceStack)c.getSource(), "request", "payoutAccount", "This account must belong to the borrower."));
      RequiredArgumentBuilder<CommandSourceStack, String> payout = (RequiredArgumentBuilder<CommandSourceStack, String>)Commands.argument(
            "payoutAccount", StringArgumentType.word()
         )
         .suggests(ViceSuggestionApi::accounts)
         .executes(
            c -> {
               String id = "company".equals(kind) ? StringArgumentType.getString(c, "company") : currentPlayerUuid((CommandSourceStack)c.getSource());
               return loanRequest(
                  (CommandSourceStack)c.getSource(),
                  kind,
                  id,
                  StringArgumentType.getString(c, "bank"),
                  MoneyState.toMinor(DoubleArgumentType.getDouble(c, "amount")),
                  StringArgumentType.getString(c, "interval"),
                  LongArgumentType.getLong(c, "term"),
                  StringArgumentType.getString(c, "purpose"),
                  StringArgumentType.getString(c, "payoutAccount")
               );
            }
         );
      purpose.then(payout);
      term.then(purpose);
      interval.then(term);
      amount.then(interval);
      return amount;
   }

   private static void registerInsurance(CommandDispatcher<CommandSourceStack> d) {
      LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("insurance");
      LiteralArgumentBuilder<CommandSourceStack> company = Commands.literal("company");
      company.then(
         ((LiteralArgumentBuilder)Commands.literal("register").requires(ViceBeta07Commands::admin))
            .then(
               Commands.argument("company", StringArgumentType.word())
                  .suggests(ViceSuggestionApi::companies)
                  .then(
                     Commands.argument("jurisdiction", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::jurisdictions)
                        .then(
                           Commands.argument("reserveAccount", StringArgumentType.word())
                              .suggests(ViceSuggestionApi::accounts)
                              .executes(
                                 c -> {
                                    boolean ok = ViceInsuranceState.INSTANCE
                                       .registerCompany(
                                          StringArgumentType.getString(c, "company"),
                                          StringArgumentType.getString(c, "jurisdiction"),
                                          StringArgumentType.getString(c, "reserveAccount")
                                       );
                                    msg(
                                       (CommandSourceStack)c.getSource(),
                                       ok ? "§aInsurance company registered." : "§cCould not register insurer. Check company and reserve account."
                                    );
                                    return ok ? 1 : 0;
                                 }
                              )
                        )
                  )
            )
      );
      company.then(
         Commands.literal("info")
            .then(Commands.argument("company", StringArgumentType.word()).suggests(ViceSuggestionApi::companies).executes(c -> {
               msg((CommandSourceStack)c.getSource(), ViceInsuranceState.INSTANCE.insurerInfo(StringArgumentType.getString(c, "company")));
               return 1;
            }))
      );
      company.then(
         Commands.literal("reserves")
            .then(Commands.argument("company", StringArgumentType.word()).suggests(ViceSuggestionApi::companies).executes(c -> {
               msg((CommandSourceStack)c.getSource(), ViceInsuranceState.INSTANCE.insurerInfo(StringArgumentType.getString(c, "company")));
               return 1;
            }))
      );
      root.then(company);
      LiteralArgumentBuilder<CommandSourceStack> policy = Commands.literal("policy");
      LiteralArgumentBuilder<CommandSourceStack> offer = Commands.literal("offer");
      offer.then(
         Commands.literal("player")
            .then(Commands.argument("player", StringArgumentType.string()).suggests(ViceSuggestionApi::persons).then(policyOfferTail("player", false)))
      );
      offer.then(
         Commands.literal("company")
            .then(Commands.argument("company", StringArgumentType.word()).suggests(ViceSuggestionApi::companies).then(policyOfferTail("company", false)))
      );
      policy.then(offer);
      LiteralArgumentBuilder<CommandSourceStack> offerFrom = Commands.literal("offerfrom");
      RequiredArgumentBuilder<CommandSourceStack, String> insurerArg = Commands.argument("insurerCompany", StringArgumentType.word())
         .suggests(ViceSuggestionApi::companies);
      insurerArg.then(
         Commands.literal("player")
            .then(Commands.argument("player", StringArgumentType.string()).suggests(ViceSuggestionApi::persons).then(policyOfferTail("player", true)))
      );
      insurerArg.then(
         Commands.literal("company")
            .then(Commands.argument("company", StringArgumentType.word()).suggests(ViceSuggestionApi::companies).then(policyOfferTail("company", true)))
      );
      offerFrom.then(insurerArg);
      policy.then(offerFrom);
      LiteralArgumentBuilder<CommandSourceStack> requestPolicy = Commands.literal("request");
      RequiredArgumentBuilder<CommandSourceStack, String> reqInsurer = Commands.argument("insurerCompany", StringArgumentType.word())
         .suggests(ViceSuggestionApi::companies);
      RequiredArgumentBuilder<CommandSourceStack, String> reqType = Commands.argument("type", StringArgumentType.word());
      RequiredArgumentBuilder<CommandSourceStack, String> reqTarget = Commands.argument("target", StringArgumentType.string());
      RequiredArgumentBuilder<CommandSourceStack, Double> reqCoverage = (RequiredArgumentBuilder<CommandSourceStack, Double>)Commands.argument(
            "coverage", DoubleArgumentType.doubleArg(0.01)
         )
         .executes(
            c -> insuranceRequest(
               (CommandSourceStack)c.getSource(),
               StringArgumentType.getString(c, "insurerCompany"),
               StringArgumentType.getString(c, "type"),
               StringArgumentType.getString(c, "target"),
               MoneyState.toMinor(DoubleArgumentType.getDouble(c, "coverage"))
            )
         );
      reqTarget.then(reqCoverage);
      reqType.then(reqTarget);
      reqInsurer.then(reqType);
      requestPolicy.then(reqInsurer);
      policy.then(requestPolicy);
      policy.then(
         Commands.literal("accept")
            .then(
               Commands.argument("policyId", StringArgumentType.word())
                  .suggests(ViceSuggestionApi::insurancePolicies)
                  .then(
                     Commands.argument("paymentAccount", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::accounts)
                        .executes(
                           c -> {
                              boolean ok = ViceInsuranceState.INSTANCE
                                 .accept(StringArgumentType.getString(c, "policyId"), StringArgumentType.getString(c, "paymentAccount"));
                              msg(
                                 (CommandSourceStack)c.getSource(),
                                 ok ? "§aPolicy accepted." : "§cCould not accept policy. Check account ownership, premium balance, and reserve requirement."
                              );
                              return ok ? 1 : 0;
                           }
                        )
                  )
            )
      );
      policy.then(
         Commands.literal("cancel")
            .then(Commands.argument("policyId", StringArgumentType.word()).suggests(ViceSuggestionApi::insurancePolicies).executes(c -> {
               boolean ok = ViceInsuranceState.INSTANCE.cancel(StringArgumentType.getString(c, "policyId"));
               msg((CommandSourceStack)c.getSource(), ok ? "§aPolicy cancelled." : "§cUnknown policy.");
               return ok ? 1 : 0;
            }))
      );
      root.then(policy);
      LiteralArgumentBuilder<CommandSourceStack> claim = Commands.literal("claim");
      claim.then(
         Commands.literal("file")
            .then(
               Commands.argument("policyId", StringArgumentType.word())
                  .suggests(ViceSuggestionApi::insurancePolicies)
                  .then(
                     Commands.argument("amount", DoubleArgumentType.doubleArg(0.01))
                        .then(
                           Commands.argument("reason", StringArgumentType.greedyString())
                              .executes(
                                 c -> {
                                    ViceInsuranceState.Claim cl = ViceInsuranceState.INSTANCE
                                       .fileClaim(
                                          StringArgumentType.getString(c, "policyId"),
                                          MoneyState.toMinor(DoubleArgumentType.getDouble(c, "amount")),
                                          StringArgumentType.getString(c, "reason")
                                       );
                                    msg((CommandSourceStack)c.getSource(), cl == null ? "§cUnknown/inactive policy." : "§aClaim filed §f" + cl.id);
                                    return cl == null ? 0 : 1;
                                 }
                              )
                        )
                  )
            )
      );
      claim.then(
         Commands.literal("approve")
            .then(
               Commands.argument("claimId", StringArgumentType.word())
                  .suggests(ViceSuggestionApi::insuranceClaims)
                  .then(
                     Commands.argument("amount", DoubleArgumentType.doubleArg(0.01))
                        .then(
                           Commands.argument("payoutAccount", StringArgumentType.word())
                              .suggests(ViceSuggestionApi::accounts)
                              .executes(
                                 c -> {
                                    ViceInsuranceState.Claim cl = ViceInsuranceState.INSTANCE.claims.get(StringArgumentType.getString(c, "claimId"));
                                    ViceInsuranceState.Policy pol = cl == null ? null : ViceInsuranceState.INSTANCE.policies.get(cl.policyId);
                                    String insurerRef = pol == null ? "" : "company:" + pol.insurerCompany;
                                    if (pol != null && !can((CommandSourceStack)c.getSource(), insurerRef, "approve_claim")) {
                                       msg(
                                          (CommandSourceStack)c.getSource(),
                                          VicePermissionService.failure(insurerRef, "approve_claim", actor((CommandSourceStack)c.getSource()))
                                       );
                                       return 0;
                                    } else {
                                       boolean ok = ViceInsuranceState.INSTANCE
                                          .approve(
                                             StringArgumentType.getString(c, "claimId"),
                                             MoneyState.toMinor(DoubleArgumentType.getDouble(c, "amount")),
                                             StringArgumentType.getString(c, "payoutAccount")
                                          );
                                       msg((CommandSourceStack)c.getSource(), ok ? "§aClaim approved." : "§cUnknown claim.");
                                       return ok ? 1 : 0;
                                    }
                                 }
                              )
                        )
                  )
            )
      );
      claim.then(
         Commands.literal("reject")
            .then(
               Commands.argument("claimId", StringArgumentType.word())
                  .suggests(ViceSuggestionApi::insuranceClaims)
                  .then(Commands.argument("reason", StringArgumentType.greedyString()).executes(c -> {
                     ViceInsuranceState.Claim cl = ViceInsuranceState.INSTANCE.claims.get(StringArgumentType.getString(c, "claimId"));
                     ViceInsuranceState.Policy pol = cl == null ? null : ViceInsuranceState.INSTANCE.policies.get(cl.policyId);
                     String insurerRef = pol == null ? "" : "company:" + pol.insurerCompany;
                     if (pol != null && !can((CommandSourceStack)c.getSource(), insurerRef, "reject_claim")) {
                        msg((CommandSourceStack)c.getSource(), VicePermissionService.failure(insurerRef, "reject_claim", actor((CommandSourceStack)c.getSource())));
                        return 0;
                     } else {
                        boolean ok = ViceInsuranceState.INSTANCE.reject(StringArgumentType.getString(c, "claimId"), StringArgumentType.getString(c, "reason"));
                        msg((CommandSourceStack)c.getSource(), ok ? "§aClaim rejected." : "§cUnknown claim.");
                        return ok ? 1 : 0;
                     }
                  }))
            )
      );
      claim.then(
         Commands.literal("pay")
            .then(
               Commands.argument("claimId", StringArgumentType.word())
                  .suggests(ViceSuggestionApi::insuranceClaims)
                  .executes(
                     c -> {
                        boolean ok = ViceInsuranceState.INSTANCE.pay(StringArgumentType.getString(c, "claimId"));
                        msg(
                           (CommandSourceStack)c.getSource(),
                           ok
                              ? "§aClaim payout transferred through Economy."
                              : "§cClaim payout failed. Check approval, reserve account balance, payout account, and coverage."
                        );
                        return ok ? 1 : 0;
                     }
                  )
            )
      );
      root.then(claim);
      root.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("list")
                     .executes(c -> loanUsage((CommandSourceStack)c.getSource(), "list")))
                  .then(Commands.literal("mine").executes(c -> {
                     lines((CommandSourceStack)c.getSource(), ViceInsuranceState.INSTANCE.list(actor((CommandSourceStack)c.getSource())));
                     return 1;
                  })))
               .then(
                  Commands.literal("company")
                     .then(Commands.argument("company", StringArgumentType.word()).suggests(ViceSuggestionApi::companies).executes(c -> {
                        lines((CommandSourceStack)c.getSource(), ViceInsuranceState.INSTANCE.list(companyRef(StringArgumentType.getString(c, "company"))));
                        return 1;
                     }))
               ))
            .then(
               Commands.literal("insurer")
                  .then(Commands.argument("company", StringArgumentType.word()).suggests(ViceSuggestionApi::companies).executes(c -> {
                     lines((CommandSourceStack)c.getSource(), ViceInsuranceState.INSTANCE.list(StringArgumentType.getString(c, "company")));
                     return 1;
                  }))
            )
      );
      d.register(root);
   }

   private static RequiredArgumentBuilder<CommandSourceStack, String> policyOfferTail(String kind, boolean explicitInsurer) {
      RequiredArgumentBuilder<CommandSourceStack, String> type = Commands.argument("type", StringArgumentType.word());
      RequiredArgumentBuilder<CommandSourceStack, String> target = Commands.argument("target", StringArgumentType.string());
      RequiredArgumentBuilder<CommandSourceStack, Double> premium = Commands.argument("premium", DoubleArgumentType.doubleArg(0.0));
      RequiredArgumentBuilder<CommandSourceStack, Double> coverage = Commands.argument("coverage", DoubleArgumentType.doubleArg(0.01));
      RequiredArgumentBuilder<CommandSourceStack, Double> deductible = (RequiredArgumentBuilder<CommandSourceStack, Double>)Commands.argument(
            "deductible", DoubleArgumentType.doubleArg(0.0)
         )
         .executes(
            c -> {
               String holder = "player".equals(kind)
                  ? playerRef((CommandSourceStack)c.getSource(), StringArgumentType.getString(c, "player"))
                  : companyRef(StringArgumentType.getString(c, "company"));
               String insurer = explicitInsurer ? StringArgumentType.getString(c, "insurerCompany") : resolveSingleInsurer();
               return insuranceOffer(
                  (CommandSourceStack)c.getSource(),
                  insurer,
                  holder,
                  StringArgumentType.getString(c, "type"),
                  StringArgumentType.getString(c, "target"),
                  MoneyState.toMinor(DoubleArgumentType.getDouble(c, "premium")),
                  MoneyState.toMinor(DoubleArgumentType.getDouble(c, "coverage")),
                  MoneyState.toMinor(DoubleArgumentType.getDouble(c, "deductible"))
               );
            }
         );
      coverage.then(deductible);
      premium.then(coverage);
      target.then(premium);
      type.then(target);
      return type;
   }

   private static void registerCompany07(CommandDispatcher<CommandSourceStack> d) {
      LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("company");
      root.then(
         Commands.literal("dashboard")
            .then(
               Commands.argument("company", StringArgumentType.word())
                  .suggests(ViceSuggestionApi::companies)
                  .executes(c -> companyDashboard((CommandSourceStack)c.getSource(), StringArgumentType.getString(c, "company")))
            )
      );
      root.then(
         ((LiteralArgumentBuilder)Commands.literal("capital")
               .then(
                  Commands.literal("inject")
                     .then(
                        Commands.argument("company", StringArgumentType.word())
                           .suggests(ViceSuggestionApi::companies)
                           .then(
                              Commands.argument("fromAccount", StringArgumentType.word())
                                 .suggests(ViceSuggestionApi::accounts)
                                 .then(
                                    Commands.argument("amount", DoubleArgumentType.doubleArg(0.01))
                                       .then(
                                          Commands.argument("reason", StringArgumentType.greedyString())
                                             .executes(
                                                c -> companyCapital(
                                                   (CommandSourceStack)c.getSource(),
                                                   true,
                                                   StringArgumentType.getString(c, "company"),
                                                   StringArgumentType.getString(c, "fromAccount"),
                                                   MoneyState.toMinor(DoubleArgumentType.getDouble(c, "amount")),
                                                   StringArgumentType.getString(c, "reason")
                                                )
                                             )
                                       )
                                 )
                           )
                     )
               ))
            .then(
               Commands.literal("withdraw")
                  .then(
                     Commands.argument("company", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::companies)
                        .then(
                           Commands.argument("toAccount", StringArgumentType.word())
                              .suggests(ViceSuggestionApi::accounts)
                              .then(
                                 Commands.argument("amount", DoubleArgumentType.doubleArg(0.01))
                                    .then(
                                       Commands.argument("reason", StringArgumentType.greedyString())
                                          .executes(
                                             c -> companyCapital(
                                                (CommandSourceStack)c.getSource(),
                                                false,
                                                StringArgumentType.getString(c, "company"),
                                                StringArgumentType.getString(c, "toAccount"),
                                                MoneyState.toMinor(DoubleArgumentType.getDouble(c, "amount")),
                                                StringArgumentType.getString(c, "reason")
                                             )
                                          )
                                    )
                              )
                        )
                  )
            )
      );
      d.register(root);
   }

   private static int contractCreateStructured(
      CommandSourceStack s,
      String type,
      String title,
      String ownerRef,
      String counterpartyRef,
      long amount,
      String currency,
      String payerAccount,
      String payeeAccount,
      String interval,
      String reason
   ) {
      try {
         ViceContractState.Contract ctr = ViceContractState.INSTANCE
            .createRecurring(
               type,
               title,
               ViceOwnerRefService.normalize(ownerRef),
               ViceOwnerRefService.normalize(counterpartyRef),
               amount,
               amount,
               currency.toUpperCase(Locale.ROOT),
               payerAccount,
               payeeAccount,
               interval,
               reason
            );
         msg(s, "§aCreated " + type + " contract §f" + ctr.id + " §7Use /contract sign " + ctr.id + " and /contract pay " + ctr.id);
         return 1;
      } catch (Exception e) {
         msg(s, "§cInvalid contract: " + e.getMessage());
         return 0;
      }
   }

   private static int loanOffer(
      CommandSourceStack s, String bank, String kind, String id, long principal, String interval, long term, double interest, String repayment, String reason
   ) {
      List<String> problems = validateLoanOffer(s, bank, kind, id, principal, interval, term, interest, repayment, reason);
      if (!problems.isEmpty()) {
         return loanFail(
            s,
            "Loan offer was not created",
            problems,
            "§7Syntax: §f/loan offer <bank> player <player> <amount> <hourly|daily|weekly|monthly> <term> <interest> <repaymentAccount> <reason>\n§7     or: §f/loan offer <bank> company <company> <amount> <hourly|daily|weekly|monthly> <term> <interest> <repaymentAccount> <reason>"
         );
      }

      String bankRef = "bank:" + bank.toUpperCase(Locale.ROOT);
      if (!can(s, bankRef, "issue_loan")) {
         msg(s, VicePermissionService.failure(bankRef, "issue_loan", actor(s)));
         return 0;
      }

      if ("player".equalsIgnoreCase(kind)) {
         id = playerRef(s, id).substring(7);
      }

      ViceLoanV2State.LoanOffer o = ViceLoanV2State.INSTANCE.offer(bank, kind, id, principal, interval, term, interest, repayment, reason, actor(s));
      if (o == null) {
         return loanFail(
            s,
            "Loan offer was not created",
            List.of(
               "The Loan V2 service rejected the validated request. This usually means a stale account, borrower, bank, or permission reference changed while running the command."
            ),
            "§7Run §f/vice doctor loans §7or §f/vice doctor §7and retry."
         );
      }

      notifyOwnerActors(
         s,
         o.borrowerRef,
         "Loan offer received: " + o.id,
         "Bank: "
            + ViceOwnerRefService.display(o.lenderRef)
            + "\nAmount: "
            + MoneyState.formatAmount(o.principal, currencyOf(repayment))
            + "\nRepayment: "
            + MoneyState.formatAmount(o.installmentMinor, currencyOf(repayment))
            + " "
            + o.interval
            + " x"
            + o.termCount
            + "\nInterest: "
            + o.interestRate
            + "%\nAccept: /loan accept "
            + o.id
            + " <borrowerAccount>",
         "loan_offer"
      );
      msg(
         s,
         "§aLoan offer created: §f"
            + o.id
            + " §7"
            + MoneyState.formatAmount(o.principal, currencyOf(repayment))
            + " §7"
            + o.interval
            + " x"
            + o.termCount
            + " §7contract on acceptance"
      );
      return 1;
   }

   private static int loanRequest(CommandSourceStack s, String kind, String id, String bank, long principal, String interval, long term, String purpose, String payout) {
      List<String> problems = validateLoanRequest(s, kind, id, bank, principal, interval, term, purpose, payout);
      if (!problems.isEmpty()) {
         return loanFail(
            s,
            "Loan request was not sent",
            problems,
            "§7Player syntax: §f/loan request player <bank> <amount> <hourly|daily|weekly|monthly> <term> <purpose> <payoutAccount>\n§7Company syntax: §f/loan request company <company> <bank> <amount> <hourly|daily|weekly|monthly> <term> <purpose> <payoutAccount>"
         );
      }

      String borrowerRef = "company".equalsIgnoreCase(kind) ? "company:" + id.toUpperCase(Locale.ROOT) : playerRef(s, id);
      if (!can(s, borrowerRef, "request_loan")) {
         msg(s, VicePermissionService.failure(borrowerRef, "request_loan", actor(s)));
         return 0;
      }

      if ("player".equalsIgnoreCase(kind)) {
         id = borrowerRef.substring(7);
      }

      ViceLoanV2State.LoanRequest r = ViceLoanV2State.INSTANCE.request(kind, id, bank, principal, interval, term, purpose, payout, actor(s));
      if (r == null) {
         return loanFail(
            s,
            "Loan request was not sent",
            List.of(
               "The Loan V2 service rejected the validated request. This usually means the bank, borrower, payout account, or owner ref changed while the command was processed."
            ),
            "§7Run §f/loan request ... §7again after checking §f/vice doctor economy§7."
         );
      }

      notifyBankActors(
         s,
         r.lenderRef,
         "New loan request: " + r.id,
         "Borrower: "
            + ViceOwnerRefService.display(r.borrowerRef)
            + "\nAmount: "
            + MoneyState.formatAmount(r.principal, currencyOf(r.payoutAccount))
            + "\nInterval/term: "
            + r.interval
            + " x"
            + r.termCount
            + "\nPurpose: "
            + r.purpose
            + "\nPayout account: "
            + r.payoutAccount
            + "\nReview: /loan approve "
            + r.id
            + " <repaymentAccount> <interest> or /loan reject "
            + r.id
            + " <reason>",
         "loan_request"
      );
      msg(
         s,
         "§aLoan request created: §f"
            + r.id
            + "\n§7Borrower: §f"
            + ViceOwnerRefService.display(r.borrowerRef)
            + "\n§7Bank: §f"
            + ViceOwnerRefService.display(r.lenderRef)
            + "\n§7Amount: §f"
            + MoneyState.formatAmount(r.principal, currencyOf(r.payoutAccount))
            + "\n§7Interval/term: §f"
            + r.interval
            + " x"
            + r.termCount
            + "\n§7Payout account: §f"
            + r.payoutAccount
            + "\n§7Bank decision-makers have been notified."
      );
      return 1;
   }

   private static int loanApprove(CommandSourceStack s, String requestId, String repayment, double interest) {
      ViceLoanV2State.LoanRequest req = ViceLoanV2State.INSTANCE.requests.get(requestId);
      List<String> problems = new ArrayList<>();
      if (req == null) {
         problems.add("No pending loan request exists with ID '" + requestId + "'. Use /loan list pending and pick a REQUEST id like LRQ-1.");
      } else if (!"pending".equalsIgnoreCase(req.status)) {
         problems.add("Request '" + requestId + "' is not pending. Current status: " + req.status + ".");
      }

      if (interest < 0.0) {
         problems.add("Interest cannot be negative.");
      }

      if (req != null) {
         problems.addAll(validateAccountForOwner("repaymentAccount", repayment, req.borrowerRef));
      }

      if (!problems.isEmpty()) {
         return loanFail(s, "Loan approval failed", problems, "§7Syntax: §f/loan approve <requestId> <repaymentAccount> <interest>");
      }

      if (req != null && !can(s, req.lenderRef, "approve_loan")) {
         msg(s, VicePermissionService.failure(req.lenderRef, "approve_loan", actor(s)));
         return 0;
      }

      ViceLoanV2State.LoanOffer o = ViceLoanV2State.INSTANCE.approve(requestId, repayment, interest, actor(s));
      if (o == null) {
         return loanFail(
            s,
            "Loan approval failed",
            List.of("The Loan V2 service rejected approval after validation. Check bank and repayment account state."),
            "§7Use §f/loan view " + requestId + " §7and retry."
         );
      }

      notifyOwnerActors(
         s,
         o.borrowerRef,
         "Loan request approved: " + o.id,
         "Bank: "
            + ViceOwnerRefService.display(o.lenderRef)
            + "\nAmount: "
            + MoneyState.formatAmount(o.principal, currencyOf(o.repaymentAccount))
            + "\nRepayment: "
            + MoneyState.formatAmount(o.installmentMinor, currencyOf(o.repaymentAccount))
            + " "
            + o.interval
            + " x"
            + o.termCount
            + "\nInterest: "
            + o.interestRate
            + "%\nRepayment account: "
            + o.repaymentAccount
            + "\nAccept: /loan accept "
            + o.id
            + " <borrowerAccount>",
         "loan_approved"
      );
      msg(
         s,
         "§aLoan request approved. Offer: §f"
            + o.id
            + "\n§7Borrower notified with conditions.\n§7Borrower must now run: §f/loan accept "
            + o.id
            + " <borrowerAccount>"
      );
      return 1;
   }

   private static int loanAccept(CommandSourceStack s, String offerId, String account) {
      ViceLoanV2State.LoanOffer offer = ViceLoanV2State.INSTANCE.offers.get(offerId);
      List<String> problems = new ArrayList<>();
      if (offer == null) {
         problems.add("No pending loan offer exists with ID '" + offerId + "'. Use /loan list pending or /loan list mine and pick an OFFER id like LOF-1.");
      } else if (!"pending".equalsIgnoreCase(offer.status)) {
         problems.add("Offer '" + offerId + "' is not pending. Current status: " + offer.status + ".");
      }

      if (offer != null) {
         problems.addAll(validateAccountForOwner("borrowerAccount", account, offer.borrowerRef));
         MoneyState.Bank b = MoneyState.INSTANCE.banks.get(idFromRef(offer.lenderRef));
         if (b == null) {
            problems.add("Lender bank no longer exists: " + offer.lenderRef + ".");
         } else if (b.treasuryAccount != null && !b.treasuryAccount.isBlank()) {
            MoneyState.Account treasury = MoneyState.INSTANCE.accounts.get(b.treasuryAccount);
            if (treasury == null) {
               problems.add("Bank treasury account does not exist: " + b.treasuryAccount + ".");
            } else if (treasury.balance < offer.principal) {
               problems.add(
                  "Bank treasury account has insufficient funds. Needed "
                     + MoneyState.formatAmount(offer.principal, treasury.currency)
                     + ", available "
                     + MoneyState.formatAmount(treasury.balance, treasury.currency)
                     + "."
               );
            }
         } else {
            problems.add("Lender bank has no treasury/funding account set.");
         }
      }

      if (!problems.isEmpty()) {
         return loanFail(s, "Loan offer was not accepted", problems, "§7Syntax: §f/loan accept <offerId> <borrowerAccount>");
      }

      if (offer != null && !can(s, offer.borrowerRef, "accept_loan")) {
         msg(s, VicePermissionService.failure(offer.borrowerRef, "accept_loan", actor(s)));
         return 0;
      }

      ViceLoanV2State.Loan l = ViceLoanV2State.INSTANCE.accept(offerId, account, actor(s));
      if (l == null) {
         return loanFail(
            s,
            "Loan offer was not accepted",
            List.of("The Loan V2 service rejected acceptance after validation. Check account currency, frozen status, and bank funding."),
            "§7Use §f/loan view " + offerId + " §7and retry."
         );
      }

      notifyBankActors(
         s,
         l.lenderRef,
         "Loan accepted: " + l.id,
         "Borrower: "
            + ViceOwnerRefService.display(l.borrowerRef)
            + "\nAmount paid out: "
            + MoneyState.formatAmount(l.principal, currencyOf(l.payoutAccount))
            + "\nRemaining: "
            + MoneyState.formatAmount(l.remainingMinor, currencyOf(l.repaymentAccount))
            + "\nContract: "
            + l.contractId,
         "loan_accepted"
      );
      msg(
         s,
         "§aLoan accepted: §f"
            + l.id
            + " §7contract §f"
            + l.contractId
            + "\n§7Payout account: §f"
            + l.payoutAccount
            + "\n§7Repayment account: §f"
            + l.repaymentAccount
            + "\n§7Remaining: §f"
            + MoneyState.formatAmount(l.remainingMinor, currencyOf(l.repaymentAccount))
      );
      return 1;
   }

   private static int loanReject(CommandSourceStack s, String requestId, String reason) {
      ViceLoanV2State.LoanRequest req = ViceLoanV2State.INSTANCE.requests.get(requestId);
      if (req != null && !can(s, req.lenderRef, "reject_loan")) {
         msg(s, VicePermissionService.failure(req.lenderRef, "reject_loan", actor(s)));
         return 0;
      } else {
         boolean ok = ViceLoanV2State.INSTANCE.reject(requestId, reason);
         if (!ok) {
            msg(s, "§cUnknown pending loan request. Use §f/loan list pending §cto select a request ID.");
            return 0;
         } else {
            notifyOwnerActors(
               s,
               req.borrowerRef,
               "Loan request rejected: " + req.id,
               "Bank: " + ViceOwnerRefService.display(req.lenderRef) + "\nReason: " + reason,
               "loan_rejected"
            );
            msg(s, "§aLoan request rejected. Borrower notified.");
            return 1;
         }
      }
   }

   private static int loanDecline(CommandSourceStack s, String offerId) {
      ViceLoanV2State.LoanOffer offer = ViceLoanV2State.INSTANCE.offers.get(offerId);
      if (offer != null && !can(s, offer.borrowerRef, "decline_loan")) {
         msg(s, VicePermissionService.failure(offer.borrowerRef, "decline_loan", actor(s)));
         return 0;
      } else {
         boolean ok = ViceLoanV2State.INSTANCE.decline(offerId);
         if (!ok) {
            msg(s, "§cUnknown pending loan offer. Use §f/loan list mine §cor §f/loan list pending§c.");
            return 0;
         } else {
            notifyBankActors(
               s,
               offer.lenderRef,
               "Loan offer declined: " + offer.id,
               "Borrower: " + ViceOwnerRefService.display(offer.borrowerRef) + "\nReason: borrower declined the offer.",
               "loan_declined"
            );
            msg(s, "§eLoan offer declined. Bank decision-makers notified.");
            return 1;
         }
      }
   }

   private static int loanMissing(CommandSourceStack s, String command, String missing, String hint) {
      String syntax = "request".equals(command)
         ? "§7Player syntax: §f/loan request player <bank> <amount> <interval> <term> <purpose> <payoutAccount>\n§7Company syntax: §f/loan request company <company> <bank> <amount> <interval> <term> <purpose> <payoutAccount>"
         : "§7Syntax: §f/loan offer <bank> player|company <borrower> <amount> <interval> <term> <interest> <repaymentAccount> <reason>";
      msg(s, "§cIncomplete loan " + command + " command. Missing: §f" + missing + "\n§7" + hint + "\n" + syntax);
      return 0;
   }

   private static List<String> validateLoanRequest(
      CommandSourceStack s, String kind, String id, String bank, long principal, String interval, long term, String purpose, String payout
   ) {
      List<String> problems = new ArrayList<>();
      String bankCode = bank == null ? "" : bank.toUpperCase(Locale.ROOT);
      if (!MoneyState.INSTANCE.banks.containsKey(bankCode)) {
         problems.add("Unknown bank '" + bank + "'. Use autocomplete or /vice registry banks.");
      }

      if (principal <= 0L) {
         problems.add("Amount must be greater than 0. Example: 1000.00");
      }

      if (!validInterval(interval)) {
         problems.add("Invalid interval '" + interval + "'. Allowed: hourly, daily, weekly, monthly.");
      }

      if (term <= 0L) {
         problems.add("Loan term must be at least 1 interval.");
      }

      if (purpose == null || purpose.isBlank()) {
         problems.add("Purpose cannot be empty. Put it in quotes if it has spaces, e.g. \"New ovens\".");
      }

      String borrowerRef = borrowerRefForValidation(s, kind, id, problems);
      if (borrowerRef != null) {
         if (!ViceOwnerRefService.exists(borrowerRef)) {
            problems.add("Borrower does not exist or is not registered: " + borrowerRef + ".");
         }

         problems.addAll(validateAccountForOwner("payoutAccount", payout, borrowerRef));
         if (!can(s, borrowerRef, "request_loan")) {
            problems.add("You do not have permission 'request_loan' for " + ViceOwnerRefService.display(borrowerRef) + ".");
         }
      }

      return problems;
   }

   private static List<String> validateLoanOffer(
      CommandSourceStack s, String bank, String kind, String id, long principal, String interval, long term, double interest, String repayment, String reason
   ) {
      List<String> problems = new ArrayList<>();
      String bankCode = bank == null ? "" : bank.toUpperCase(Locale.ROOT);
      MoneyState.Bank b = MoneyState.INSTANCE.banks.get(bankCode);
      if (b == null) {
         problems.add("Unknown bank '" + bank + "'. Use autocomplete or /vice registry banks.");
      } else if (b.treasuryAccount == null || b.treasuryAccount.isBlank()) {
         problems.add("Bank '" + bankCode + "' has no treasury/funding account set.");
      } else if (!MoneyState.INSTANCE.accounts.containsKey(b.treasuryAccount)) {
         problems.add("Bank treasury account does not exist: " + b.treasuryAccount + ".");
      }

      if (principal <= 0L) {
         problems.add("Amount must be greater than 0. Example: 1000.00");
      }

      if (!validInterval(interval)) {
         problems.add("Invalid interval '" + interval + "'. Allowed: hourly, daily, weekly, monthly.");
      }

      if (term <= 0L) {
         problems.add("Loan term must be at least 1 interval.");
      }

      if (interest < 0.0) {
         problems.add("Interest cannot be negative.");
      }

      if (reason == null || reason.isBlank()) {
         problems.add("Reason cannot be empty. Put it in quotes if it has spaces.");
      }

      String borrowerRef = borrowerRefForValidation(s, kind, id, problems);
      if (borrowerRef != null) {
         if (!ViceOwnerRefService.exists(borrowerRef)) {
            problems.add("Borrower does not exist or is not registered: " + borrowerRef + ".");
         }

         problems.addAll(validateAccountForOwner("repaymentAccount", repayment, borrowerRef));
      }

      String bankRef = "bank:" + bankCode;
      if (b != null && !can(s, bankRef, "issue_loan")) {
         problems.add("You do not have permission 'issue_loan' for " + ViceOwnerRefService.display(bankRef) + ".");
      }

      return problems;
   }

   private static String borrowerRefForValidation(CommandSourceStack s, String kind, String id, List<String> problems) {
      if ("company".equalsIgnoreCase(kind)) {
         if (id != null && !id.isBlank()) {
            String key = MoneyState.INSTANCE.canonicalCompanyKey(id);
            MoneyState.Company c = key == null ? null : MoneyState.INSTANCE.companies.get(key);
            if (c == null) {
               problems.add(
                  "Unknown company '"
                     + id
                     + "'. Use /vice registry companies and use the grey command ID shown there. Display names/Core ids are resolved to one canonical company, not stored separately."
               );
               return "company:" + id.toUpperCase(Locale.ROOT);
            } else {
               return "company:" + key;
            }
         } else {
            problems.add("Company borrower is missing.");
            return null;
         }
      } else {
         String ref = playerRef(s, id);
         if (ref == null || ref.equalsIgnoreCase("player:" + id) && VicePersonDirectory.parseUuidOrRef(ref) == null) {
            problems.add("Unknown player/person '" + id + "'. Use autocomplete, an online player name, a registered sim-player display name, or player:<uuid>.");
         }

         return ref;
      }
   }

   private static List<String> validateAccountForOwner(String label, String account, String ownerRef) {
      List<String> problems = new ArrayList<>();
      if (account != null && !account.isBlank()) {
         MoneyState.Account a = MoneyState.INSTANCE.accounts.get(account);
         if (a == null) {
            problems.add(label + " '" + account + "' does not exist. Use autocomplete or /account list mine / /account list company <company>.");
            return problems;
         }

         if (a.frozen) {
            problems.add(label + " '" + account + "' is frozen.");
         }

         String expected = ViceOwnerRefService.normalize(ownerRef);
         String actualRef = ViceOwnerRefService.normalize(a.owner);
         boolean owned = MoneyState.INSTANCE.accountOwnedBy(account, ownerRef) || expected != null && actualRef != null && expected.equalsIgnoreCase(actualRef);
         if (!owned) {
            String actual = MoneyState.INSTANCE.ownerDisplayForRef(a.owner);
            problems.add(label + " '" + account + "' is not owned by " + ViceOwnerRefService.display(ownerRef) + ". Actual owner: " + actual + ".");
         }

         return problems;
      } else {
         problems.add(label + " is missing.");
         return problems;
      }
   }

   private static boolean validInterval(String interval) {
      if (interval == null) {
         return false;
      }

      String s = interval.toLowerCase(Locale.ROOT);
      return s.equals("hourly") || s.equals("daily") || s.equals("weekly") || s.equals("monthly");
   }

   private static String idFromRef(String ref) {
      if (ref == null) {
         return "";
      }

      int idx = ref.indexOf(58);
      return (idx < 0 ? ref : ref.substring(idx + 1)).toUpperCase(Locale.ROOT);
   }

   private static String companyRef(String input) {
      String ref = MoneyState.INSTANCE.canonicalCompanyRef(input);
      return ref == null ? "company:" + (input == null ? "" : input.toUpperCase(Locale.ROOT)) : ref;
   }

   private static int loanFail(CommandSourceStack s, String title, List<String> problems, String syntax) {
      StringBuilder out = new StringBuilder("§c" + title + ".\n");

      for (String p : problems) {
         out.append("§7- §f").append(p).append("\n");
      }

      out.append(syntax).append("\n§7Useful checks: §f/loan list pending §7| §f/vice registry banks §7| §f/account list mine §7| §f/vice registry persons");
      msg(s, out.toString());
      return 0;
   }

   private static int loanUsage(CommandSourceStack s, String topic) {
      String text = switch (topic) {
         case "request", "request-player" -> "§bLoan request syntax\n§7Player: §f/loan request player <bank> <amount> <hourly|daily|weekly|monthly> <term> <purpose> <payoutAccount>\n§7Example: §f/loan request player SRB 1000.00 monthly 12 \"Personal loan test\" 10000001";
         case "request-company" -> "§bCompany loan request syntax\n§7Company: §f/loan request company <company> <bank> <amount> <hourly|daily|weekly|monthly> <term> <purpose> <payoutAccount>\n§7Example: §f/loan request company PADINA SRB 10000.00 monthly 24 \"Expansion financing\" 10000002";
         case "offer" -> "§bLoan offer syntax\n§7Player: §f/loan offer <bank> player <player> <amount> <interval> <term> <interest> <repaymentAccount> <reason>\n§7Company: §f/loan offer <bank> company <company> <amount> <interval> <term> <interest> <repaymentAccount> <reason>";
         case "list" -> "§bLoan list syntax\n§f/loan list mine §7| §f/loan list company <company> §7| §f/loan list bank <bank> §7| §f/loan list pending";
         default -> "§bLoan V2 commands\n§f/loan request player ...\n§f/loan request company ...\n§f/loan offer <bank> player/company ...\n§f/loan approve <requestId> <repaymentAccount> <interest>\n§f/loan accept <offerId> <borrowerAccount>\n§f/loan list mine/company/bank/pending\n§f/loan view <loanId>\n§f/loan pay <loanId> <fromAccount> <amount>";
      };
      msg(s, text);
      return 1;
   }

   private static int insuranceRequest(CommandSourceStack s, String insurer, String type, String target, long coverage) {
      ViceInsuranceState.Policy p = ViceInsuranceState.INSTANCE.offer(insurer, actor(s), type, target, 0L, coverage, 0L);
      msg(
         s,
         p == null
            ? "§cCould not create policy request/offer. Check insurer registration and reserves."
            : "§aInsurance policy request created as offer §f" + p.id + " §7Awaiting /insurance policy accept."
      );
      return p == null ? 0 : 1;
   }

   private static int insuranceOffer(CommandSourceStack s, String insurer, String holder, String type, String target, long premium, long coverage, long deductible) {
      if (insurer != null && !insurer.isBlank()) {
         String insurerRef = "company:" + insurer.toUpperCase(Locale.ROOT);
         if (!can(s, insurerRef, "offer_insurance")) {
            msg(s, VicePermissionService.failure(insurerRef, "offer_insurance", actor(s)));
            return 0;
         } else {
            ViceInsuranceState.Policy p = ViceInsuranceState.INSTANCE.offer(insurer, holder, type, target, premium, coverage, deductible);
            msg(
               s,
               p == null
                  ? "§cCould not create policy offer. Check reserve requirement, insurer registration and coverage amount."
                  : "§aPolicy offered §f" + p.id + " §7contract §f" + p.contractId
            );
            return p == null ? 0 : 1;
         }
      } else {
         msg(s, "§cMultiple or no insurers registered. Use /insurance policy offerfrom <insurerCompany> ...");
         return 0;
      }
   }

   private static int companyDashboard(CommandSourceStack s, String company) {
      MoneyState.Company c = MoneyState.INSTANCE.findCompany(company);
      if (c == null) {
         msg(s, "§cUnknown company.");
         return 0;
      }

      String companyRef = companyRef(company);
      if (!can(s, companyRef, "view_dashboard")) {
         msg(s, VicePermissionService.failure(companyRef, "view_dashboard", actor(s)));
         return 0;
      }

      String acc = c.defaultAccount != null && !c.defaultAccount.isBlank() ? c.defaultAccount : c.account;
      MoneyState.Account a = MoneyState.INSTANCE.accounts.get(acc);
      long bal = a == null ? 0L : a.balance;
      String cur = a == null ? "" : a.currency;
      long bills = MoneyState.INSTANCE.pendingBills.values().stream().filter(b -> b != null && b.toAccount != null && b.toAccount.equals(acc)).count();
      long mandates = MoneyState.INSTANCE
         .mandates
         .values()
         .stream()
         .filter(m -> m != null && (Objects.equals(m.toAccount, acc) || Objects.equals(m.fromAccount, acc) || Objects.equals(m.company, c.name)))
         .count();
      long contracts = ViceContractState.INSTANCE
         .contracts
         .values()
         .stream()
         .filter(x -> x != null && (Objects.equals(x.ownerRef, companyRef) || Objects.equals(x.counterpartyRef, companyRef)))
         .count();
      long policies = ViceInsuranceState.INSTANCE
         .policies
         .values()
         .stream()
         .filter(p -> p != null && (Objects.equals(p.holderRef, companyRef) || Objects.equals("company:" + p.insurerCompany, companyRef)))
         .count();
      String ym = Instant.now().toString().substring(0, 7);
      long receiptsMonth = MoneyState.INSTANCE
         .receipts
         .values()
         .stream()
         .filter(r -> r != null && r.merchant != null && r.merchant.equalsIgnoreCase(c.name) && r.time != null && r.time.startsWith(ym))
         .count();
      long receiptsTotal = MoneyState.INSTANCE
         .receipts
         .values()
         .stream()
         .filter(r -> r != null && r.merchant != null && r.merchant.equalsIgnoreCase(c.name) && r.time != null && r.time.startsWith(ym))
         .mapToLong(r -> r.total)
         .sum();
      String stock = "none";

      for (StockState.ListedSecurity sec : StockState.INSTANCE.securities.values()) {
         if (sec != null
            && (
               company.equalsIgnoreCase(sec.companyCoreId)
                  || c.coreEntityId != null && c.coreEntityId.equals(sec.companyCoreId)
                  || c.name.equalsIgnoreCase(sec.companyCoreId)
            )) {
            stock = sec.ticker;
         }
      }

      String auth = "none";
      if (c.roles != null && !c.roles.isEmpty()) {
         List<String> names = new ArrayList<>();

         for (String ref : c.roles.keySet()) {
            names.add(ViceOwnerRefService.display(ref));
         }

         auth = String.join(", ", names);
      }

      long loanCount = ViceLoanV2State.INSTANCE
         .loans
         .values()
         .stream()
         .filter(l -> l != null && (companyRef.equalsIgnoreCase(l.borrowerRef) || companyRef.equalsIgnoreCase(l.lenderRef)))
         .count();
      msg(
         s,
         "§bCompany Dashboard: §f"
            + c.name
            + "\n§7Jurisdiction: §f"
            + (c.jurisdictionId == null ? "-" : ViceDisplayApi.label("jurisdiction", c.jurisdictionId))
            + "\n§7Default account: §f"
            + acc
            + "\n§7Balance: §f"
            + MoneyState.formatAmount(bal, cur)
            + "\n§7Employees: §f"
            + (c.employees == null ? 0 : c.employees.size())
            + "\n§7Bills: §f"
            + bills
            + " §7Direct debits: §f"
            + mandates
            + "\n§7Loans: §f"
            + loanCount
            + " §7Contracts: §f"
            + contracts
            + "\n§7Insurance policies: §f"
            + policies
            + "\n§7Stock listing: §f"
            + stock
            + "\n§7Receipts this month: §f"
            + receiptsMonth
            + " §7/ §f"
            + MoneyState.formatAmount(receiptsTotal, cur)
            + "\n§7Tax due: §fUse /tax notices and /company taxes if Tax add-on is active\n§7Authorized persons: §f"
            + auth
      );
      return 1;
   }

   private static int companyCapital(CommandSourceStack s, boolean inject, String company, String externalAccount, long amount, String reason) {
      MoneyState.Company c = MoneyState.INSTANCE.findCompany(company);
      if (c == null) {
         msg(s, "§cUnknown company.");
         return 0;
      } else {
         String companyRef = companyRef(company);
         if (!can(s, companyRef, inject ? "capital_inject" : "capital_withdraw")) {
            msg(s, VicePermissionService.failure(companyRef, inject ? "capital_inject" : "capital_withdraw", actor(s)));
            return 0;
         } else {
            String companyAccount = c.defaultAccount != null && !c.defaultAccount.isBlank() ? c.defaultAccount : c.account;
            if (companyAccount == null) {
               msg(s, "§cCompany has no default account.");
               return 0;
            } else {
               boolean ok = inject
                  ? MoneyState.INSTANCE
                     .transferSystem(
                        externalAccount, companyAccount, amount, "Capital injection: " + reason, "CAPITAL_INJECTION", "CAPITAL_WITHDRAWAL", "CAPITAL_INJECTION"
                     )
                  : MoneyState.INSTANCE
                     .transferSystem(
                        companyAccount,
                        externalAccount,
                        amount,
                        "Capital withdrawal: " + reason,
                        "CAPITAL_WITHDRAWAL",
                        "CAPITAL_WITHDRAWAL",
                        "CAPITAL_INJECTION"
                     );
               msg(
                  s,
                  ok
                     ? (inject ? "§aCapital injected." : "§aCapital withdrawn.")
                     : "§cCapital transfer failed. Check accounts, currency conversion, frozen status, and balance."
               );
               return ok ? 1 : 0;
            }
         }
      }
   }

   private static int registryRoot(CommandSourceStack s) {
      msg(
         s,
         "§bVICE Registry §70.7.2-beta\n§7Browse: persons, sim-players, companies, banks, currencies, jurisdictions, accounts, stocks, contracts, insurance, loans. Display names are shown first; command IDs remain in grey."
      );
      return 1;
   }

   private static int doctorRoot(CommandSourceStack s) {
      List<String> out = new ArrayList<>();
      out.add("§bVICE Doctor §70.7.2-beta release-candidate checks");
      out.addAll(ViceDisplayApi.doctorUx());
      out.addAll(VicePermissionService.doctor());
      out.addAll(ViceContractState.INSTANCE.doctor());
      out.addAll(ViceLoanV2State.INSTANCE.doctor());
      out.addAll(ViceDebtState.INSTANCE.doctor());
      out.addAll(ViceInsuranceState.INSTANCE.doctor());
      lines(s, out);
      return 1;
   }

   private static int doctorStock(CommandSourceStack s) {
      long bad = StockState.INSTANCE
         .portfolios
         .values()
         .stream()
         .flatMap(p -> p.holdings.keySet().stream())
         .filter(sec -> !StockState.INSTANCE.securities.containsKey(sec))
         .count();
      msg(
         s,
         "§bVICE Stock Doctor §7securities §f"
            + StockState.INSTANCE.securities.size()
            + " §7exchanges §f"
            + StockState.INSTANCE.exchanges.size()
            + " §7bad holdings §f"
            + bad
      );
      return 1;
   }

   private static int doctorTerritory(CommandSourceStack s) {
      msg(s, "§bVICE Territory Doctor §7territories §f" + ViceCoreState.INSTANCE.territories.size() + " §7drafts/markers are world-save scoped.");
      return 1;
   }

   private static int doctorEconomy(CommandSourceStack s) {
      long badOwners = MoneyState.INSTANCE.accounts.values().stream().filter(a -> a != null && (a.owner == null || a.owner.isBlank())).count();
      msg(
         s,
         "§bVICE Economy Doctor §7currencies §f"
            + MoneyState.INSTANCE.currencies.size()
            + " §7banks §f"
            + MoneyState.INSTANCE.banks.size()
            + " §7accounts §f"
            + MoneyState.INSTANCE.accounts.size()
            + " §7bad owners §f"
            + badOwners
      );
      return 1;
   }

   private static int doctorSimulator(CommandSourceStack s) {
      lines(s, VicePersonDirectory.INSTANCE.listPersons(true));
      return 1;
   }

   private static List<String> migrationStatus() {
      return List.of(
         "§bVICE Migration Status §70.7.2-beta",
         "§7Core schema: §f"
            + ViceCoreState.INSTANCE.schemaVersion
            + " §7Economy schema: §f"
            + MoneyState.INSTANCE.schemaVersion
            + " §7Stock schema: §f"
            + StockState.INSTANCE.schemaVersion,
         "§7Beta states: persons="
            + VicePersonDirectory.INSTANCE.persons.size()
            + ", contracts="
            + ViceContractState.INSTANCE.contracts.size()
            + ", insurance="
            + ViceInsuranceState.INSTANCE.policies.size()
            + ", loansV2="
            + ViceLoanV2State.INSTANCE.loans.size(),
         "§7World-save scoped storage is active. Migration apply always creates a backup first."
      );
   }

   private static List<String> migrationPreview() {
      List<String> out = new ArrayList<>();
      out.add("§bMigration preview for 0.7.2-beta");
      out.add("§7Will create/update person directory, permission grants, contracts, insurance, and Loan V2 files.");
      out.add("§7Will register known account/card/company/bank/stock/receipt owners into the person directory.");
      out.add("§7Will migrate old beta Economy loan records into Loan V2 once, preserving legacy data for rollback.");
      out.add("§7Will normalize contract owner refs, status/type metadata, and due-payment metadata.");
      out.add("§7Will not delete old beta 0.6 state; legacy data is preserved for safe rollback.");
      return out;
   }

   private static int applySafeMigration(CommandSourceStack s) {
      int fixed = 0;
      fixed += migrateKnownPersons();
      fixed += ViceLoanV2State.INSTANCE.migrateLegacyMoneyLoans();
      fixed += ViceContractState.INSTANCE.safeRepair();
      ViceCoreState.INSTANCE.schemaVersion = Math.max(ViceCoreState.INSTANCE.schemaVersion, 7);
      ViceCoreState.INSTANCE.storageFormatVersion = Math.max(ViceCoreState.INSTANCE.storageFormatVersion, 7);
      ViceCoreState.INSTANCE.save();
      ViceCoreState.INSTANCE.flushNow();
      fixed++;
      MoneyState.INSTANCE.schemaVersion = Math.max(MoneyState.INSTANCE.schemaVersion, 7);
      MoneyState.INSTANCE.save();
      fixed++;
      StockState.INSTANCE.schemaVersion = Math.max(StockState.INSTANCE.schemaVersion, 7);
      StockState.INSTANCE.save();
      fixed++;
      VicePersonDirectory.INSTANCE.save();
      ViceContractState.INSTANCE.save();
      ViceInsuranceState.INSTANCE.save();
      ViceLoanV2State.INSTANCE.save();
      VicePermissionService.save();
      return fixed + 5;
   }

   private static int migrateKnownPersons() {
      int fixed = 0;
      Set<String> refs = new LinkedHashSet<>();

      for (MoneyState.Account a : MoneyState.INSTANCE.accounts.values()) {
         if (a != null && a.owner != null) {
            refs.add(a.owner);
         }
      }

      for (MoneyState.Company c : MoneyState.INSTANCE.companies.values()) {
         if (c != null && c.owner != null) {
            refs.add("player:" + c.owner);
         }

         if (c != null && c.employees != null) {
            for (String e : c.employees) {
               refs.add("player:" + e);
            }
         }

         if (c != null && c.roles != null) {
            refs.addAll(c.roles.keySet());
         }
      }

      for (MoneyState.Bank b : MoneyState.INSTANCE.banks.values()) {
         if (b != null && b.owner != null) {
            refs.add("player:" + b.owner);
         }

         if (b != null && b.staff != null) {
            for (String e : b.staff) {
               refs.add("player:" + e);
            }
         }

         if (b != null && b.roles != null) {
            refs.addAll(b.roles.keySet());
         }
      }

      for (StockState.Portfolio p : StockState.INSTANCE.portfolios.values()) {
         if (p != null && p.ownerRef != null) {
            refs.add(p.ownerRef);
         }
      }

      for (MoneyState.Receipt r : MoneyState.INSTANCE.receipts.values()) {
         if (r != null) {
            refs.add(r.buyer);
            refs.add(r.cashier);
         }
      }

      for (String r : refs) {
         UUID u = VicePersonDirectory.parseUuidOrRef(r);
         if (u != null && VicePersonDirectory.INSTANCE.getPerson(u) == null) {
            VicePersonDirectory.INSTANCE.registerRealPlayer(u, "Player " + u.toString().substring(0, 8));
            fixed++;
         }
      }

      return fixed;
   }

   private static int help(CommandSourceStack s, String topic) {
      List<String> out = new ArrayList<>();
      out.add("§bVICE 0.7.1 help: §f" + topic);
      out.add(
         "§7Current world: currencies="
            + MoneyState.INSTANCE.currencies.size()
            + ", banks="
            + MoneyState.INSTANCE.banks.size()
            + ", companies="
            + MoneyState.INSTANCE.companies.size()
            + ", contracts="
            + ViceContractState.INSTANCE.contracts.size()
            + ", insurance="
            + ViceInsuranceState.INSTANCE.policies.size()
            + ", loans="
            + ViceLoanV2State.INSTANCE.loans.size()
      );
      out.add("§7Use /vice setup " + topic + " for live readiness checks, /vice doctor for diagnostics, and /vice registry for IDs/autocomplete.");
      lines(s, out);
      return 1;
   }

   private static int setup(CommandSourceStack s, String topic) {
      List<String> out = new ArrayList<>();
      out.add("§bVICE setup readiness: §f" + topic);
      switch (topic) {
         case "economy":
            out.add(
               MoneyState.INSTANCE.currencies.isEmpty()
                  ? "§eMissing: create a currency with /currency create EUR \"€\" blue Euro"
                  : "§aCurrencies ready: " + MoneyState.INSTANCE.currencies.keySet()
            );
            out.add(MoneyState.INSTANCE.banks.isEmpty() ? "§eMissing: create at least one bank" : "§aBanks ready: " + MoneyState.INSTANCE.banks.keySet());
            break;
         case "company":
            out.add(
               MoneyState.INSTANCE.companies.isEmpty()
                  ? "§eMissing: create/register companies"
                  : "§aCompanies ready: " + MoneyState.INSTANCE.companies.keySet()
            );
            break;
         case "stock-market":
            out.add(StockState.INSTANCE.exchanges.isEmpty() ? "§eMissing: stock exchange" : "§aExchanges ready: " + StockState.INSTANCE.exchanges.keySet());
            out.add(
               StockState.INSTANCE.securities.isEmpty() ? "§eMissing: stock listing/IPO" : "§aSecurities ready: " + StockState.INSTANCE.securities.keySet()
            );
            break;
         case "contracts":
            out.add("§7Use /contract create <type> <title> <ownerRef> <counterpartyRef> <amount> <currency> <payerAccount> <payeeAccount> <interval> <reason>.");
            break;
         case "insurance":
            out.add(
               ViceInsuranceState.INSTANCE.insurers.isEmpty()
                  ? "§eMissing: /insurance company register <company> <jurisdiction> <reserveAccount>"
                  : "§aInsurers ready: " + ViceInsuranceState.INSTANCE.insurers.keySet()
            );
            break;
         case "country":
            out.add(
               ViceCoreState.INSTANCE.jurisdictions.isEmpty()
                  ? "§eMissing jurisdiction/country. Create Core jurisdiction first."
                  : "§aJurisdictions ready: " + ViceCoreState.INSTANCE.jurisdictions.keySet()
            );
            break;
         default:
            out.add("§7Start: economy → country → company → bank/account → stock-market → contracts → insurance.");
      }

      lines(s, out);
      return 1;
   }

   private static int notifications(CommandSourceStack s, boolean unreadOnly) {
      String me = actor(s);
      List<String> out = new ArrayList<>();

      for (ViceCoreState.ViceNotification n : ViceCoreState.INSTANCE.notifications.values()) {
         if (n != null && n.target != null && n.target.equalsIgnoreCase(me) && (!unreadOnly || !n.read)) {
            out.add((n.read ? "§8" : "§e") + n.id + " §f" + n.title + " §7" + n.createdTimestamp + "\n§7" + n.body.replace("\n", "\n§7"));
         }
      }

      if (out.isEmpty()) {
         out.add(unreadOnly ? "§7No unread VICE notifications." : "§7No VICE notifications.");
      }

      lines(s, out);
      return 1;
   }

   private static int notificationRead(CommandSourceStack s, String id) {
      ViceCoreState.ViceNotification n = ViceCoreState.INSTANCE.notifications.get(id);
      if (n == null) {
         msg(s, "§cUnknown notification. Use §f/vice notifications mine§c.");
         return 0;
      } else if (!Objects.equals(n.target, actor(s)) && !admin(s)) {
         msg(s, "§cThat notification is not addressed to you.");
         return 0;
      } else {
         n.read = true;
         ViceCoreState.INSTANCE.markNotificationsDirty();
         ViceCoreState.INSTANCE.save();
         msg(s, "§aNotification marked read: §f" + id);
         return 1;
      }
   }

   private static String resolveSingleInsurer() {
      return ViceInsuranceState.INSTANCE.insurers.size() == 1 ? ViceInsuranceState.INSTANCE.insurers.keySet().iterator().next() : "";
   }

   private static void notifyBankActors(CommandSourceStack s, String bankRef, String title, String body, String type) {
      Set<String> targets = new LinkedHashSet<>();
      String bankCode = idFromRef(bankRef);
      MoneyState.Bank b = MoneyState.INSTANCE.banks.get(bankCode);
      if (b != null) {
         if (b.owner != null && !b.owner.isBlank()) {
            targets.add("player:" + b.owner);
         }

         if (b.staff != null) {
            for (String u : b.staff) {
               if (u != null && !u.isBlank()) {
                  targets.add(u.startsWith("player:") ? u : "player:" + u);
               }
            }
         }

         if (b.roles != null) {
            for (String u : b.roles.keySet()) {
               if (u != null && !u.isBlank()) {
                  targets.add(u.startsWith("player:") ? u : "player:" + u);
               }
            }
         }
      }

      ViceNotificationService.notify(type, bankRef, title, body, "vice-core");

      for (String target : targets) {
         notifyPlayerRef(s, target, title, body, type);
      }
   }

   private static void notifyOwnerActors(CommandSourceStack s, String ownerRef, String title, String body, String type) {
      Set<String> targets = new LinkedHashSet<>();
      String normalized = ViceOwnerRefService.normalize(ownerRef);
      if (normalized == null || normalized.isBlank()) {
         normalized = ownerRef;
      }

      if (normalized != null && normalized.regionMatches(true, 0, "player:", 0, 7)) {
         targets.add(normalized);
      } else if (normalized != null && normalized.regionMatches(true, 0, "company:", 0, 8)) {
         MoneyState.Company c = MoneyState.INSTANCE.findCompany(normalized.substring(8));
         if (c != null) {
            if (c.owner != null && !c.owner.isBlank()) {
               targets.add("player:" + c.owner);
            }

            if (c.employees != null) {
               for (String u : c.employees) {
                  if (u != null && !u.isBlank()) {
                     targets.add(u.startsWith("player:") ? u : "player:" + u);
                  }
               }
            }

            if (c.roles != null) {
               for (String u : c.roles.keySet()) {
                  if (u != null && !u.isBlank()) {
                     targets.add(u.startsWith("player:") ? u : "player:" + u);
                  }
               }
            }
         }
      } else if (normalized != null && normalized.regionMatches(true, 0, "bank:", 0, 5)) {
         notifyBankActors(s, normalized, title, body, type);
         return;
      }

      ViceNotificationService.notify(type, normalized == null ? ownerRef : normalized, title, body, "vice-core");

      for (String target : targets) {
         notifyPlayerRef(s, target, title, body, type);
      }
   }

   private static void notifyPlayerRef(CommandSourceStack s, String playerRef, String title, String body, String type) {
      String normalized = playerRef == null ? "" : playerRef.trim();
      if (normalized.regionMatches(true, 0, "player:", 0, 7)) {
         ViceNotificationService.notify(type, normalized, title, body, "vice-core");
         UUID u = VicePersonDirectory.parseUuidOrRef(normalized);
         if (u != null) {
            ServerPlayer p = s.getServer().getPlayerList().getPlayer(u);
            if (p != null) {
               p.displayClientMessage(Component.literal("§bVICE Notification: §f" + title), false);

               for (String line : body.split("\\n")) {
                  if (!line.isBlank()) {
                     p.displayClientMessage(Component.literal("§7" + line), false);
                  }
               }
            }
         }
      }
   }

   private static String currencyOf(String account) {
      MoneyState.Account a = MoneyState.INSTANCE.accounts.get(account);
      return a == null ? "" : a.currency;
   }

   private static UUID actorUuid(CommandSourceStack s) {
      try {
         ServerPlayer p = s.getPlayerOrException();
         VicePersonDirectory.INSTANCE.registerRealPlayer(p);
         return p.getUUID();
      } catch (Exception e) {
         return null;
      }
   }

   private static String actor(CommandSourceStack s) {
      try {
         ServerPlayer p = s.getPlayerOrException();
         VicePersonDirectory.INSTANCE.registerRealPlayer(p);
         return "player:" + p.getUUID();
      } catch (Exception e) {
         return "system:console";
      }
   }

   private static String currentPlayerUuid(CommandSourceStack s) {
      UUID u = actorUuid(s);
      return u == null ? "" : u.toString();
   }

   private static String playerRef(CommandSourceStack s, String query) {
      String ref = VicePersonDirectory.INSTANCE.resolvePlayerRef(query, s.getServer());
      return ref == null ? (query != null && query.startsWith("player:") ? query : "player:" + query) : ref;
   }

   private static boolean can(CommandSourceStack s, String targetRef, String action) {
      if (admin(s)) {
         return true;
      }

      UUID u = actorUuid(s);
      if (u == null) {
         return false;
      }

      ViceActionContext ctx = ViceActionContext.playerCommand(s);
      ctx.reason = "command:" + action;
      return VicePermissionService.can(ctx, targetRef, action);
   }

   private static int setContract(CommandSourceStack s, String id, String status, String reason) {
      boolean ok = ViceContractState.INSTANCE.setStatus(id, status, reason);
      msg(s, ok ? "§aContract updated." : "§cUnknown contract.");
      return ok ? 1 : 0;
   }

   private static int registryCompanies(CommandSourceStack s) {
      MoneyState.INSTANCE.companies.forEach((k, v) -> {
         String cmd = MoneyState.INSTANCE.companyCommandId(v);
         msg(s, "§f" + v.name + " §8(command id: " + cmd + (k != null && !k.equalsIgnoreCase(cmd) ? ", legacy key: " + k : "") + ")");
      });
      return 1;
   }

   private static int registryBanks(CommandSourceStack s) {
      MoneyState.INSTANCE.banks.forEach((k, v) -> msg(s, "§f" + v.name + " §8(" + k + ")"));
      return 1;
   }

   private static int registryCurrencies(CommandSourceStack s) {
      MoneyState.INSTANCE.currencies.forEach((k, v) -> msg(s, "§f" + v.name + " §7" + v.symbol + " §8(" + k + ")"));
      return 1;
   }

   private static int registryAccounts(CommandSourceStack s) {
      MoneyState.INSTANCE
         .accounts
         .forEach(
            (k, v) -> msg(
               s, "§fAccount " + k + " §7" + MoneyState.formatAmount(v.balance, v.currency) + " §8(" + MoneyState.INSTANCE.ownerDisplayForRef(v.owner) + ")"
            )
         );
      return 1;
   }

   private static int registryStocks(CommandSourceStack s) {
      StockState.INSTANCE.securities.forEach((k, v) -> msg(s, "§f" + v.displayName + " §8(" + k + ")"));
      return 1;
   }

   private static int migrateApplyCommand(CommandSourceStack s) {
      try {
         createBackup(s);
         int fixed = applySafeMigration(s);
         msg(s, "§aMigration applied after backup. Safe repairs/metadata updates: §f" + fixed);
         return 1;
      } catch (IOException ex) {
         msg(s, "§cMigration aborted: backup failed: §f" + ex.getMessage());
         return 0;
      } catch (RuntimeException ex) {
         msg(s, "§cMigration failed: §f" + ex.getMessage());
         return 0;
      }
   }

   private static int backupCreateCommand(CommandSourceStack s) {
      try {
         createBackup(s);
         return 1;
      } catch (IOException ex) {
         msg(s, "§cBackup failed: §f" + ex.getMessage());
         return 0;
      }
   }

   private static void createBackup(CommandSourceStack s) throws IOException {
      Path root = s.getServer().getWorldPath(LevelResource.ROOT).resolve("data").resolve("vice");
      if (!Files.exists(root)) {
         msg(s, "§eNo VICE data folder yet.");
      } else {
         Path backup = root.resolveSibling("vice-backup-" + DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").withZone(ZoneOffset.UTC).format(Instant.now()));
         copy(root, backup);
         msg(s, "§aBackup created: §f" + backup.getFileName());
      }
   }

   private static void copy(Path src, Path dst) throws IOException {
      Files.walk(src).forEach(p -> {
         try {
            Path t = dst.resolve(src.relativize(p).toString());
            if (Files.isDirectory(p)) {
               Files.createDirectories(t);
            } else {
               Files.copy(p, t, StandardCopyOption.REPLACE_EXISTING);
            }
         } catch (IOException e) {
            throw new RuntimeException(e);
         }
      });
   }

   private static boolean admin(CommandSourceStack s) {
      return Commands.hasPermission(Commands.LEVEL_GAMEMASTERS).test(s);
   }

   private static void lines(CommandSourceStack s, List<String> lines) {
      for (String l : lines) {
         msg(s, l);
      }
   }

   private static void msg(CommandSourceStack s, String m) {
      s.sendSuccess(() -> Component.literal(m), false);
   }
}
