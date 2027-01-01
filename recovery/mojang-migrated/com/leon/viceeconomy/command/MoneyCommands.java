package com.leon.viceeconomy.command;

import com.leon.vicecore.ViceCoreState;
import com.leon.vicecore.api.ViceCapabilityService;
import com.leon.vicecore.api.ViceGameplayAuthorityService;
import com.leon.vicecore.api.ViceJurisdictionService;
import com.leon.vicecore.api.VicePersonDirectory;
import com.leon.vicecore.api.ViceSuggestionApi;
import com.leon.vicecore.command.ViceCommandRoot;
import com.leon.viceeconomy.data.MobileInternetBridge;
import com.leon.viceeconomy.data.MoneyState;
import com.leon.viceeconomy.item.CardItem;
import com.leon.viceeconomy.item.CashItem;
import com.leon.viceeconomy.permission.AccountPermissionService;
import com.leon.viceeconomy.permission.AccountRight;
import com.leon.vicemobile.service.InternetUseCase;
import com.leon.vicemobile.service.ViceInternetAccessService;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public class MoneyCommands {
   public static void register(CommandDispatcher<CommandSourceStack> d) {
      registerCurrency(d);
      registerMoney(d);
      registerCash(d);
      registerBank(d);
      registerAccount(d);
      registerCard(d);
      registerCredit(d);
      registerAtm(d);
      registerOnline(d);
      registerWallet(d);
      registerPay(d);
      registerPos(d);
      registerCompany(d);
      registerBill(d);
      registerDirectDebit(d);
      registerReceiptsAndRefunds(d);
      registerRegistry(d);
      ViceCommandRoot.aliases(d, "bank", "bank", "account", "account", "card", "card", "credit", "credit", "company", "company");
   }

   private static void msg(ServerPlayer p, boolean ok, String yes, String no) {
      p.displayClientMessage(Component.literal(ok ? yes : no), false);
   }

   private static long amount(CommandContext<CommandSourceStack> c) {
      return MoneyState.toMinor(DoubleArgumentType.getDouble(c, "amount"));
   }

   private static long limit(CommandContext<CommandSourceStack> c) {
      return MoneyState.toMinor(DoubleArgumentType.getDouble(c, "limit"));
   }

   private static Boolean tryChestShopPayment(ServerPlayer p, CommandSourceStack source) {
      try {
         Class<?> cls = Class.forName("com.leon.viceshops.ChestShopAddonMod");
         if (cls.getMethod("hasPendingChestPurchase", UUID.class).invoke(null, p.getUUID()) instanceof Boolean b && b) {
            return cls.getMethod("confirmPendingFor", ServerPlayer.class, CommandSourceStack.class).invoke(null, p, source) instanceof Boolean ok ? ok : Boolean.FALSE;
         } else {
            return null;
         }
      } catch (ClassNotFoundException e) {
         return null;
      } catch (Throwable t) {
         p.displayClientMessage(Component.literal("§cChest shop payment failed: " + t.getClass().getSimpleName()), false);
         return Boolean.FALSE;
      }
   }

   private static Boolean tryDeclineChestShopPayment(ServerPlayer p) {
      try {
         Class<?> cls = Class.forName("com.leon.viceshops.ChestShopAddonMod");
         if (cls.getMethod("hasPendingChestPurchase", UUID.class).invoke(null, p.getUUID()) instanceof Boolean b && b) {
            return cls.getMethod("declinePendingFor", UUID.class).invoke(null, p.getUUID()) instanceof Boolean ok ? ok : Boolean.FALSE;
         } else {
            return null;
         }
      } catch (ClassNotFoundException e) {
         return null;
      } catch (Throwable t) {
         p.displayClientMessage(Component.literal("§cChest shop decline failed: " + t.getClass().getSimpleName()), false);
         return Boolean.FALSE;
      }
   }

   private static boolean isAdmin(CommandSourceStack source, ServerPlayer p) {
      return ViceGameplayAuthorityService.canRun(source, "economy_authority", "bank_officer", "banking", "treasury_owner", "business_registry");
   }

   private static void registerCurrency(CommandDispatcher<CommandSourceStack> d) {
      d.register(
         (LiteralArgumentBuilder)Commands.literal("currency")
            .then(
               Commands.literal("create")
                  .then(
                     Commands.argument("code", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::currencies)
                        .then(
                           Commands.argument("symbol", StringArgumentType.string())
                              .then(
                                 Commands.argument("color", StringArgumentType.word())
                                    .then(
                                       Commands.argument("name", StringArgumentType.greedyString())
                                          .executes(
                                             c -> {
                                                ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                                if (!isAdmin((CommandSourceStack)c.getSource(), p)) {
                                                   p.displayClientMessage(Component.literal("§cOnly admins can create currencies."), false);
                                                   return 0;
                                                } else {
                                                   boolean ok = MoneyState.INSTANCE
                                                      .createCurrency(
                                                         StringArgumentType.getString(c, "code"),
                                                         StringArgumentType.getString(c, "name"),
                                                         StringArgumentType.getString(c, "symbol"),
                                                         StringArgumentType.getString(c, "color"),
                                                         p.getUUID()
                                                      );
                                                   msg(p, ok, "§aCurrency created.", "§cCould not create currency.");
                                                   return ok ? 1 : 0;
                                                }
                                             }
                                          )
                                    )
                              )
                        )
                  )
            )
      );
      d.register(
         (LiteralArgumentBuilder)Commands.literal("currency")
            .then(
               Commands.literal("print")
                  .then(
                     Commands.argument("code", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::currencies)
                        .then(Commands.argument("amount", DoubleArgumentType.doubleArg(0.01)).executes(c -> {
                           ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                           if (!isAdmin((CommandSourceStack)c.getSource(), p)) {
                              p.displayClientMessage(Component.literal("§cOnly admins can print currency."), false);
                              return 0;
                           } else {
                              boolean ok = MoneyState.INSTANCE.print(StringArgumentType.getString(c, "code"), amount(c));
                              msg(p, ok, "§aCurrency supply printed.", "§cCould not print.");
                              return ok ? 1 : 0;
                           }
                        }))
                  )
            )
      );
      d.register(
         (LiteralArgumentBuilder)Commands.literal("currency")
            .then(
               Commands.literal("rate")
                  .then(
                     Commands.argument("from", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::currencies)
                        .then(
                           Commands.argument("to", StringArgumentType.word())
                              .suggests(ViceSuggestionApi::currencies)
                              .then(
                                 Commands.argument("rate", DoubleArgumentType.doubleArg(1.0E-4))
                                    .executes(
                                       c -> {
                                          ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                          if (!isAdmin((CommandSourceStack)c.getSource(), p)) {
                                             p.displayClientMessage(Component.literal("§cOnly admins can set currency rates."), false);
                                             return 0;
                                          } else {
                                             boolean ok = MoneyState.INSTANCE
                                                .setRate(
                                                   StringArgumentType.getString(c, "from"),
                                                   StringArgumentType.getString(c, "to"),
                                                   DoubleArgumentType.getDouble(c, "rate")
                                                );
                                             msg(p, ok, "§aRate set.", "§cCould not set rate.");
                                             return ok ? 1 : 0;
                                          }
                                       }
                                    )
                              )
                        )
                  )
            )
      );
      d.register(
         (LiteralArgumentBuilder)Commands.literal("currency")
            .then(
               Commands.literal("info")
                  .then(
                     Commands.argument("code", StringArgumentType.string())
                        .executes(
                           c -> {
                              ((CommandSourceStack)c.getSource())
                                 .sendSuccess(() -> Component.literal(MoneyState.INSTANCE.currencyInfo(StringArgumentType.getString(c, "code"))), false);
                              return 1;
                           }
                        )
                  )
            )
      );
      d.register(
         (LiteralArgumentBuilder)Commands.literal("currency")
            .then(Commands.literal("resolve").then(Commands.argument("input", StringArgumentType.greedyString()).executes(c -> {
               MoneyState.CurrencyResolver.Result r = MoneyState.CurrencyResolver.resolve(StringArgumentType.getString(c, "input"));
               ((CommandSourceStack)c.getSource())
                  .sendSuccess(() -> Component.literal(r.ok() ? "§aCurrency resolves to §f" + r.code() : "§c" + r.message()), false);
               return r.ok() ? 1 : 0;
            })))
      );
   }

   private static void registerMoney(CommandDispatcher<CommandSourceStack> d) {
      d.register(
         (LiteralArgumentBuilder)Commands.literal("money")
            .then(
               Commands.literal("add")
                  .then(
                     Commands.argument("account", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::accounts)
                        .then(Commands.argument("amount", DoubleArgumentType.doubleArg(0.01)).executes(c -> {
                           ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                           if (!isAdmin((CommandSourceStack)c.getSource(), p)) {
                              p.displayClientMessage(Component.literal("§cOnly admins can add money."), false);
                              return 0;
                           } else {
                              boolean ok = MoneyState.INSTANCE.adminAdd(StringArgumentType.getString(c, "account"), amount(c));
                              msg(p, ok, "§aMoney added.", "§cCould not add money.");
                              return ok ? 1 : 0;
                           }
                        }))
                  )
            )
      );
      d.register(
         (LiteralArgumentBuilder)Commands.literal("money")
            .then(
               Commands.literal("take")
                  .then(
                     Commands.argument("account", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::accounts)
                        .then(Commands.argument("amount", DoubleArgumentType.doubleArg(0.01)).executes(c -> {
                           ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                           if (!isAdmin((CommandSourceStack)c.getSource(), p)) {
                              p.displayClientMessage(Component.literal("§cOnly admins can remove money."), false);
                              return 0;
                           } else {
                              boolean ok = MoneyState.INSTANCE.adminTake(StringArgumentType.getString(c, "account"), amount(c));
                              msg(p, ok, "§aMoney removed.", "§cCould not remove money.");
                              return ok ? 1 : 0;
                           }
                        }))
                  )
            )
      );
   }

   private static void registerCash(CommandDispatcher<CommandSourceStack> d) {
      d.register(
         (LiteralArgumentBuilder)Commands.literal("cash")
            .then(
               Commands.literal("give")
                  .then(
                     Commands.argument("currency", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::currencies)
                        .then(Commands.argument("amount", DoubleArgumentType.doubleArg(0.01)).executes(c -> {
                           ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                           if (!isAdmin((CommandSourceStack)c.getSource(), p)) {
                              p.displayClientMessage(Component.literal("§cOnly admins can create cash directly."), false);
                              return 0;
                           }

                           MoneyState.Currency cur = MoneyState.INSTANCE.currencies.get(StringArgumentType.getString(c, "currency").toUpperCase());
                           if (cur == null) {
                              p.displayClientMessage(Component.literal("§cUnknown currency."), false);
                              return 0;
                           }

                           for (ItemStack st : CashItem.createDenominated(cur.code, Math.round(DoubleArgumentType.getDouble(c, "amount")), cur.color)) {
                              p.getInventory().add(st);
                           }

                           p.displayClientMessage(Component.literal("§aCreated cash notes/coins."), false);
                           return 1;
                        }))
                  )
            )
      );
   }

   private static void registerBank(CommandDispatcher<CommandSourceStack> d) {
      LiteralArgumentBuilder<CommandSourceStack> bankRoot = Commands.literal("bank");
      bankRoot.then(
         ((LiteralArgumentBuilder)Commands.literal("create")
               .then(
                  Commands.argument("name", StringArgumentType.string())
                     .then(
                        ((RequiredArgumentBuilder)Commands.argument("jurisdictionCode", StringArgumentType.word())
                              .suggests(MoneyCommands::suggestJurisdictions)
                              .executes(c -> {
                                 ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                 if (!isAdmin((CommandSourceStack)c.getSource(), p)) {
                                    p.displayClientMessage(Component.literal("§cOnly admins can create banks."), false);
                                    return 0;
                                 } else {
                                    String code = StringArgumentType.getString(c, "jurisdictionCode");
                                    if (ViceJurisdictionService.findStateByCode(code) == null) {
                                       p.displayClientMessage(Component.literal(ViceJurisdictionService.unknownCodeMessage(code)), false);
                                       return 0;
                                    } else {
                                       boolean ok = MoneyState.INSTANCE
                                          .createBankInJurisdiction(StringArgumentType.getString(c, "name"), code, p.getUUID());
                                       msg(p, ok, "§aBank created as a Core institution in §f" + code.toUpperCase(), "§cCould not create bank.");
                                       return ok ? 1 : 0;
                                    }
                                 }
                              }))
                           .then(
                              Commands.argument("bankCode", StringArgumentType.word())
                                 .executes(
                                    c -> {
                                       ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                       if (!isAdmin((CommandSourceStack)c.getSource(), p)) {
                                          p.displayClientMessage(Component.literal("§cOnly admins can create banks."), false);
                                          return 0;
                                       } else {
                                          String code = StringArgumentType.getString(c, "jurisdictionCode");
                                          if (ViceJurisdictionService.findStateByCode(code) == null) {
                                             p.displayClientMessage(Component.literal(ViceJurisdictionService.unknownCodeMessage(code)), false);
                                             return 0;
                                          } else {
                                             boolean ok = MoneyState.INSTANCE
                                                .createBankInJurisdiction(
                                                   StringArgumentType.getString(c, "name"), code, StringArgumentType.getString(c, "bankCode"), p.getUUID()
                                                );
                                             msg(
                                                p,
                                                ok,
                                                "§aBank created with code §f" + StringArgumentType.getString(c, "bankCode").toUpperCase(),
                                                "§cCould not create bank. Check duplicate/custom four-letter bank code."
                                             );
                                             return ok ? 1 : 0;
                                          }
                                       }
                                    }
                                 )
                           )
                     )
               ))
            .then(
               Commands.literal("legacy")
                  .then(
                     Commands.argument("owner", EntityArgument.player())
                        .then(
                           Commands.argument("currency", StringArgumentType.word())
                              .suggests(ViceSuggestionApi::currencies)
                              .then(
                                 Commands.argument("country", StringArgumentType.word())
                                    .suggests(MoneyCommands::suggestJurisdictions)
                                    .then(
                                       Commands.argument("bankCode", StringArgumentType.word())
                                          .then(
                                             Commands.argument("name", StringArgumentType.greedyString())
                                                .executes(
                                                   c -> {
                                                      ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                                      if (!isAdmin((CommandSourceStack)c.getSource(), p)) {
                                                         p.displayClientMessage(Component.literal("§cOnly admins can create banks."), false);
                                                         return 0;
                                                      } else {
                                                         ServerPlayer owner = EntityArgument.getPlayer(c, "owner");
                                                         boolean ok = MoneyState.INSTANCE
                                                            .createBank(
                                                               StringArgumentType.getString(c, "name"),
                                                               StringArgumentType.getString(c, "currency"),
                                                               StringArgumentType.getString(c, "country"),
                                                               StringArgumentType.getString(c, "bankCode"),
                                                               owner.getUUID()
                                                            );
                                                         msg(
                                                            p,
                                                            ok,
                                                            "§aBank created for §f" + owner.getName().getString() + "§a with treasury account.",
                                                            "§cCould not create bank."
                                                         );
                                                         return ok ? 1 : 0;
                                                      }
                                                   }
                                                )
                                          )
                                    )
                              )
                        )
                  )
            )
      );
      bankRoot.then(
         Commands.literal("authorize")
            .then(
               Commands.argument("bank", StringArgumentType.word())
                  .suggests(ViceSuggestionApi::banks)
                  .then(
                     Commands.argument("player", EntityArgument.player())
                        .then(
                           Commands.argument("role", StringArgumentType.word())
                              .executes(
                                 c -> {
                                    ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                    boolean ok = MoneyState.INSTANCE
                                       .authorizeBank(
                                          StringArgumentType.getString(c, "bank"),
                                          p.getUUID(),
                                          EntityArgument.getPlayer(c, "player").getUUID(),
                                          StringArgumentType.getString(c, "role")
                                       );
                                    msg(p, ok, "§aBank employee authorized.", "§cOnly bank owner/manager can authorize employees.");
                                    return ok ? 1 : 0;
                                 }
                              )
                        )
                  )
            )
      );
      bankRoot.then(
         Commands.literal("revoke")
            .then(
               Commands.argument("bank", StringArgumentType.word())
                  .suggests(ViceSuggestionApi::banks)
                  .then(
                     Commands.argument("player", EntityArgument.player())
                        .executes(
                           c -> {
                              ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                              boolean ok = MoneyState.INSTANCE
                                 .revokeBank(StringArgumentType.getString(c, "bank"), p.getUUID(), EntityArgument.getPlayer(c, "player").getUUID());
                              msg(p, ok, "§aBank employee revoked.", "§cOnly bank owner can revoke employees.");
                              return ok ? 1 : 0;
                           }
                        )
                  )
            )
      );
      bankRoot.then(
         Commands.literal("employees").then(Commands.argument("bank", StringArgumentType.word()).suggests(ViceSuggestionApi::banks).executes(c -> {
            ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();

            for (String line : MoneyState.INSTANCE.bankEmployees(StringArgumentType.getString(c, "bank"))) {
               p.displayClientMessage(Component.literal(line), false);
            }

            return 1;
         }))
      );
      bankRoot.then(
         Commands.literal("info").then(Commands.argument("bank", StringArgumentType.word()).suggests(ViceSuggestionApi::banks).executes(c -> {
            ((CommandSourceStack)c.getSource())
               .sendSuccess(() -> Component.literal(MoneyState.INSTANCE.bankInfo(StringArgumentType.getString(c, "bank"))), false);
            return 1;
         }))
      );
      bankRoot.then(
         Commands.literal("list")
            .executes(
               c -> {
                  String banks = String.join(
                     ", ",
                     ViceCapabilityService.withCapability("bank")
                        .stream()
                        .map(i -> i.displayName + " [" + i.metadata.getOrDefault("jurisdictionCode", "?") + "]")
                        .toList()
                  );
                  ((CommandSourceStack)c.getSource()).sendSuccess(() -> Component.literal("Banks: " + (banks.isBlank() ? "(none)" : banks)), false);
                  return 1;
               }
            )
      );
      d.register(bankRoot);
   }

   private static void registerAccount(CommandDispatcher<CommandSourceStack> d) {
      d.register(
         (LiteralArgumentBuilder)Commands.literal("account")
            .then(
               Commands.literal("create")
                  .then(
                     Commands.argument("bank", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::banks)
                        .then(
                           Commands.argument("player", EntityArgument.player())
                              .then(
                                 Commands.argument("type", StringArgumentType.word())
                                    .executes(
                                       c -> {
                                          ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                          MoneyState.Account a = MoneyState.INSTANCE
                                             .createAccount(
                                                StringArgumentType.getString(c, "bank"),
                                                p.getUUID(),
                                                EntityArgument.getPlayer(c, "player").getUUID(),
                                                StringArgumentType.getString(c, "type")
                                             );
                                          if (a == null) {
                                             p.displayClientMessage(Component.literal("§cCould not create account."), false);
                                             return 0;
                                          } else {
                                             p.displayClientMessage(Component.literal("§aAccount created: §f" + a.id), false);
                                             return 1;
                                          }
                                       }
                                    )
                              )
                        )
                  )
            )
      );
      d.register(
         (LiteralArgumentBuilder)Commands.literal("account")
            .then(
               Commands.literal("create-for")
                  .then(
                     ((RequiredArgumentBuilder)((RequiredArgumentBuilder)((RequiredArgumentBuilder)((RequiredArgumentBuilder)Commands.argument(
                                       "bank", StringArgumentType.word()
                                    )
                                    .suggests(ViceSuggestionApi::banks)
                                    .then(
                                       Commands.argument("ownerRef", StringArgumentType.string())
                                          .then(
                                             Commands.argument("type", StringArgumentType.word())
                                                .executes(
                                                   c -> createAccountForOwnerRefCommand(
                                                      c, StringArgumentType.getString(c, "ownerRef"), StringArgumentType.getString(c, "type")
                                                   )
                                                )
                                          )
                                    ))
                                 .then(
                                    Commands.literal("player")
                                       .then(
                                          Commands.argument("ownerId", StringArgumentType.word())
                                             .suggests(ViceSuggestionApi::allRefs)
                                             .then(
                                                Commands.argument("type", StringArgumentType.word())
                                                   .executes(
                                                      c -> createAccountForOwnerRefCommand(
                                                         c, "player:" + StringArgumentType.getString(c, "ownerId"), StringArgumentType.getString(c, "type")
                                                      )
                                                   )
                                             )
                                       )
                                 ))
                              .then(
                                 Commands.literal("company")
                                    .then(
                                       Commands.argument("ownerId", StringArgumentType.word())
                                          .suggests(ViceSuggestionApi::allRefs)
                                          .then(
                                             Commands.argument("type", StringArgumentType.word())
                                                .executes(
                                                   c -> createAccountForOwnerRefCommand(
                                                      c, "company:" + StringArgumentType.getString(c, "ownerId"), StringArgumentType.getString(c, "type")
                                                   )
                                                )
                                          )
                                    )
                              ))
                           .then(
                              Commands.literal("institution")
                                 .then(
                                    Commands.argument("ownerId", StringArgumentType.word())
                                       .suggests(ViceSuggestionApi::allRefs)
                                       .then(
                                          Commands.argument("type", StringArgumentType.word())
                                             .executes(
                                                c -> createAccountForOwnerRefCommand(
                                                   c, "institution:" + StringArgumentType.getString(c, "ownerId"), StringArgumentType.getString(c, "type")
                                                )
                                             )
                                       )
                                 )
                           ))
                        .then(
                           Commands.literal("authority")
                              .then(
                                 Commands.argument("ownerId", StringArgumentType.word())
                                    .suggests(ViceSuggestionApi::allRefs)
                                    .then(
                                       Commands.argument("type", StringArgumentType.word())
                                          .executes(
                                             c -> createAccountForOwnerRefCommand(
                                                c, "authority:" + StringArgumentType.getString(c, "ownerId"), StringArgumentType.getString(c, "type")
                                             )
                                          )
                                    )
                              )
                        )
                  )
            )
      );
      d.register(
         (LiteralArgumentBuilder)Commands.literal("account")
            .then(
               ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("list")
                        .executes(
                           c -> {
                              ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();

                              for (MoneyState.Account a : MoneyState.INSTANCE.playerAccounts(p.getUUID())) {
                                 p.displayClientMessage(
                                    Component.literal(
                                       "§b" + a.id + " §7" + a.bank + " §f" + MoneyState.formatAmount(a.balance, a.currency) + " §8" + a.type
                                    ),
                                    false
                                 );
                              }

                              return 1;
                           }
                        ))
                     .then(Commands.literal("mine").executes(c -> {
                        ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();

                        for (String line : MoneyState.INSTANCE.accountAliasList(p.getUUID())) {
                           p.displayClientMessage(Component.literal(line), false);
                        }

                        return 1;
                     })))
                  .then(
                     Commands.literal("company")
                        .then(Commands.argument("company", StringArgumentType.greedyString()).suggests(ViceSuggestionApi::companies).executes(c -> {
                           for (String line : MoneyState.INSTANCE.companyAccountList(StringArgumentType.getString(c, "company"))) {
                              ((CommandSourceStack)c.getSource()).sendSuccess(() -> Component.literal(line), false);
                           }

                           return 1;
                        }))
                  )
            )
      );
      d.register(
         (LiteralArgumentBuilder)Commands.literal("account")
            .then(
               ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("alias")
                        .then(
                           Commands.literal("set")
                              .then(
                                 Commands.argument("account", StringArgumentType.word())
                                    .suggests(ViceSuggestionApi::accounts)
                                    .then(
                                       Commands.argument("alias", StringArgumentType.greedyString())
                                          .executes(
                                             c -> {
                                                ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                                boolean ok = MoneyState.INSTANCE
                                                   .setAccountAlias(
                                                      p.getUUID(), StringArgumentType.getString(c, "account"), StringArgumentType.getString(c, "alias")
                                                   );
                                                msg(p, ok, "§aAccount alias saved.", "§cCould not set alias.");
                                                return ok ? 1 : 0;
                                             }
                                          )
                                    )
                              )
                        ))
                     .then(Commands.literal("remove").then(Commands.argument("alias", StringArgumentType.greedyString()).executes(c -> {
                        ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                        String alias = StringArgumentType.getString(c, "alias");
                        boolean ok = MoneyState.INSTANCE.removeAccountAliasByAlias(p.getUUID(), alias);
                        if (!ok) {
                           ok = MoneyState.INSTANCE.setAccountAlias(p.getUUID(), alias, "");
                        }

                        msg(p, ok, "§aAccount alias removed.", "§cCould not remove alias. Use either the alias text or account number.");
                        return ok ? 1 : 0;
                     }))))
                  .then(Commands.literal("list").executes(c -> {
                     ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();

                     for (String line : MoneyState.INSTANCE.accountAliasList(p.getUUID())) {
                        p.displayClientMessage(Component.literal(line), false);
                     }

                     return 1;
                  }))
            )
      );
      d.register(
         (LiteralArgumentBuilder)Commands.literal("account")
            .then(
               Commands.literal("info")
                  .then(
                     Commands.argument("account", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::accounts)
                        .executes(
                           c -> {
                              ((CommandSourceStack)c.getSource())
                                 .sendSuccess(
                                    () -> Component.literal(MoneyState.INSTANCE.accountPublicInfo(StringArgumentType.getString(c, "account"))), false
                                 );
                              return 1;
                           }
                        )
                  )
            )
      );
      d.register(
         (LiteralArgumentBuilder)Commands.literal("account")
            .then(
               Commands.literal("history")
                  .then(Commands.argument("account", StringArgumentType.word()).suggests(ViceSuggestionApi::accounts).executes(c -> {
                     ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();

                     for (String line : MoneyState.INSTANCE.accountHistory(StringArgumentType.getString(c, "account"), p.getUUID())) {
                        p.displayClientMessage(Component.literal(line), false);
                     }

                     return 1;
                  }))
            )
      );
      d.register(
         (LiteralArgumentBuilder)Commands.literal("account")
            .then(
               Commands.literal("insight")
                  .then(Commands.argument("account", StringArgumentType.word()).suggests(ViceSuggestionApi::accounts).executes(c -> {
                     ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();

                     for (String line : MoneyState.INSTANCE.accountInsight(StringArgumentType.getString(c, "account"), p.getUUID())) {
                        p.displayClientMessage(Component.literal(line), false);
                     }

                     return 1;
                  }))
            )
      );
      LiteralArgumentBuilder<CommandSourceStack> accountBusiness = Commands.literal("account");
      accountBusiness.then(
         Commands.literal("business")
            .then(
               Commands.argument("bank", StringArgumentType.word())
                  .suggests(ViceSuggestionApi::banks)
                  .then(
                     Commands.argument("company", StringArgumentType.greedyString())
                        .suggests(ViceSuggestionApi::companies)
                        .executes(
                           c -> {
                              ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                              MoneyState.Account a = MoneyState.INSTANCE
                                 .createBusinessAccount(StringArgumentType.getString(c, "company"), StringArgumentType.getString(c, "bank"), p.getUUID());
                              if (a == null) {
                                 p.displayClientMessage(Component.literal("§cCould not create business account. You need company account permission."), false);
                                 return 0;
                              } else {
                                 p.displayClientMessage(Component.literal("§aBusiness account created: §f" + a.id), false);
                                 return 1;
                              }
                           }
                        )
                  )
            )
      );
      d.register(accountBusiness);
   }

   private static void registerCard(CommandDispatcher<CommandSourceStack> d) {
      d.register(
         (LiteralArgumentBuilder)Commands.literal("card")
            .then(
               Commands.literal("issue")
                  .then(
                     Commands.argument("bank", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::banks)
                        .then(
                           Commands.argument("player", EntityArgument.player())
                              .then(
                                 Commands.argument("account", StringArgumentType.word())
                                    .suggests(ViceSuggestionApi::accounts)
                                    .then(
                                       Commands.argument("type", StringArgumentType.word())
                                          .then(
                                             ((RequiredArgumentBuilder)Commands.argument("color", StringArgumentType.word())
                                                   .executes(c -> issueCardCommand(c, false)))
                                                .then(
                                                   Commands.argument("limit", DoubleArgumentType.doubleArg(0.01))
                                                      .then(
                                                         Commands.argument("interest", DoubleArgumentType.doubleArg(0.0))
                                                            .executes(c -> issueCardCommand(c, true))
                                                      )
                                                )
                                          )
                                    )
                              )
                        )
                  )
            )
      );
      d.register((LiteralArgumentBuilder)Commands.literal("card").then(Commands.literal("list").executes(c -> {
         ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();

         for (MoneyState.Card card : MoneyState.INSTANCE.playerCards(p.getUUID())) {
            p.displayClientMessage(Component.literal("§b" + card.id + " §7" + card.bank + " §f" + card.account + " §8" + card.type), false);
         }

         return 1;
      })));
      d.register(
         (LiteralArgumentBuilder)Commands.literal("card")
            .then(
               Commands.literal("express")
                  .then(Commands.argument("card", StringArgumentType.word()).suggests(ViceSuggestionApi::cards).executes(c -> {
                     ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                     boolean ok = MoneyState.INSTANCE.setExpress(p.getUUID(), StringArgumentType.getString(c, "card"));
                     msg(p, ok, "§aExpress card set.", "§cCould not set express card.");
                     return ok ? 1 : 0;
                  }))
            )
      );
      d.register(
         (LiteralArgumentBuilder)Commands.literal("card")
            .then(
               Commands.literal("freeze")
                  .then(
                     Commands.argument("bank", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::banks)
                        .then(
                           Commands.argument("card", StringArgumentType.word())
                              .suggests(ViceSuggestionApi::cards)
                              .executes(
                                 c -> {
                                    ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                    boolean ok = MoneyState.INSTANCE
                                       .freezeCard(StringArgumentType.getString(c, "bank"), p.getUUID(), StringArgumentType.getString(c, "card"), true);
                                    msg(p, ok, "§aCard frozen.", "§cCould not freeze card.");
                                    return ok ? 1 : 0;
                                 }
                              )
                        )
                  )
            )
      );
      d.register(
         (LiteralArgumentBuilder)Commands.literal("card")
            .then(
               Commands.literal("unfreeze")
                  .then(
                     Commands.argument("bank", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::banks)
                        .then(
                           Commands.argument("card", StringArgumentType.word())
                              .suggests(ViceSuggestionApi::cards)
                              .executes(
                                 c -> {
                                    ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                    boolean ok = MoneyState.INSTANCE
                                       .freezeCard(StringArgumentType.getString(c, "bank"), p.getUUID(), StringArgumentType.getString(c, "card"), false);
                                    msg(p, ok, "§aCard unfrozen.", "§cCould not unfreeze card.");
                                    return ok ? 1 : 0;
                                 }
                              )
                        )
                  )
            )
      );
   }

   private static int issueCardCommand(CommandContext<CommandSourceStack> c, boolean hasCreditTerms) throws CommandSyntaxException {
      ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
      ServerPlayer target = EntityArgument.getPlayer(c, "player");
      String type = StringArgumentType.getString(c, "type");
      boolean credit = "CREDIT".equalsIgnoreCase(type);
      if (hasCreditTerms && !credit) {
         p.displayClientMessage(Component.literal("§cLimit and interest are only valid when card type is CREDIT."), false);
         return 0;
      } else if (credit && !hasCreditTerms) {
         p.displayClientMessage(
            Component.literal(
               "§cCredit cards need a limit and interest. Use §f/card issue <bank> <player> <repaymentAccount> credit <color> <limit> <interest>§c or §f/credit issue§c."
            ),
            false
         );
         return 0;
      } else {
         MoneyState.Card card = MoneyState.INSTANCE
            .issueCard(
               StringArgumentType.getString(c, "bank"),
               p.getUUID(),
               target.getUUID(),
               StringArgumentType.getString(c, "account"),
               "0000",
               StringArgumentType.getString(c, "color"),
               type,
               hasCreditTerms ? limit(c) : -1L,
               hasCreditTerms ? DoubleArgumentType.getDouble(c, "interest") : -1.0
            );
         if (card == null) {
            p.displayClientMessage(
               Component.literal(
                  credit
                     ? "§cCould not issue credit card. Check bank permission, repayment account ownership, treasury balance/currency setup, limit, and interest."
                     : "§cCould not issue card. Check bank permission and target account."
               ),
               false
            );
            return 0;
         } else {
            target.getInventory().add(CardItem.create(card.id, card.account, card.bank, card.type, card.color));
            p.displayClientMessage(Component.literal((credit ? "§aCredit card issued: §f" : "§aCard issued: §f") + card.id + " §7(" + card.color + ")"), false);
            return 1;
         }
      }
   }

   private static void registerCredit(CommandDispatcher<CommandSourceStack> d) {
      LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("credit");
      root.then(
         Commands.literal("issue")
            .then(
               Commands.argument("bank", StringArgumentType.word())
                  .suggests(ViceSuggestionApi::banks)
                  .then(
                     Commands.argument("player", EntityArgument.player())
                        .then(
                           Commands.argument("paymentAccount", StringArgumentType.word())
                              .suggests(ViceSuggestionApi::accounts)
                              .then(
                                 Commands.argument("limit", DoubleArgumentType.doubleArg(0.01))
                                    .then(
                                       Commands.argument("interest", DoubleArgumentType.doubleArg(0.0))
                                          .then(
                                             Commands.argument("color", StringArgumentType.word())
                                                .executes(
                                                   c -> {
                                                      ServerPlayer issuer = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                                      ServerPlayer target = EntityArgument.getPlayer(c, "player");
                                                      MoneyState.Card card = MoneyState.INSTANCE
                                                         .issueCreditCard(
                                                            StringArgumentType.getString(c, "bank"),
                                                            issuer.getUUID(),
                                                            target.getUUID(),
                                                            StringArgumentType.getString(c, "paymentAccount"),
                                                            limit(c),
                                                            DoubleArgumentType.getDouble(c, "interest"),
                                                            StringArgumentType.getString(c, "color")
                                                         );
                                                      if (card == null) {
                                                         issuer.displayClientMessage(
                                                            Component.literal(
                                                               MoneyState.INSTANCE
                                                                  .explainCreditIssueFailure(
                                                                     StringArgumentType.getString(c, "bank"),
                                                                     issuer.getUUID(),
                                                                     target.getUUID(),
                                                                     StringArgumentType.getString(c, "paymentAccount"),
                                                                     limit(c),
                                                                     DoubleArgumentType.getDouble(c, "interest")
                                                                  )
                                                            ),
                                                            false
                                                         );
                                                         return 0;
                                                      } else {
                                                         target.getInventory()
                                                            .add(CardItem.create(card.id, card.account, card.bank, card.type, card.color));
                                                         issuer.displayClientMessage(Component.literal("§aCredit card issued: §f" + card.id), false);
                                                         return 1;
                                                      }
                                                   }
                                                )
                                          )
                                    )
                              )
                        )
                  )
            )
      );
      root.then(
         Commands.literal("info").then(Commands.argument("card", StringArgumentType.word()).suggests(ViceSuggestionApi::cards).executes(c -> {
            ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
            p.displayClientMessage(Component.literal(MoneyState.INSTANCE.creditInfo(StringArgumentType.getString(c, "card"), p.getUUID())), false);
            return 1;
         }))
      );
      root.then(
         Commands.literal("pay")
            .then(
               Commands.argument("card", StringArgumentType.word())
                  .suggests(ViceSuggestionApi::cards)
                  .then(Commands.argument("amount", DoubleArgumentType.doubleArg(0.01)).executes(c -> {
                     ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                     boolean ok = MoneyState.INSTANCE.creditPay(p.getUUID(), StringArgumentType.getString(c, "card"), amount(c));
                     msg(p, ok, "§aCredit repayment sent.", "§cCredit repayment failed. Set a different express card first.");
                     return ok ? 1 : 0;
                  }))
            )
      );
      root.then(
         Commands.literal("payfull").then(Commands.argument("card", StringArgumentType.word()).suggests(ViceSuggestionApi::cards).executes(c -> {
            ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
            boolean ok = MoneyState.INSTANCE.creditPayFull(p.getUUID(), StringArgumentType.getString(c, "card"));
            msg(p, ok, "§aCredit repaid in full.", "§cFull repayment failed. Set a different express card first.");
            return ok ? 1 : 0;
         }))
      );
      root.then(
         Commands.literal("bill")
            .then(
               Commands.argument("card", StringArgumentType.word())
                  .suggests(ViceSuggestionApi::cards)
                  .then(
                     Commands.argument("player", EntityArgument.player())
                        .then(
                           Commands.argument("amount", DoubleArgumentType.doubleArg(0.01))
                              .then(
                                 Commands.argument("reason", StringArgumentType.greedyString())
                                    .executes(
                                       c -> {
                                          ServerPlayer issuer = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                          ServerPlayer target = EntityArgument.getPlayer(c, "player");
                                          boolean ok = MoneyState.INSTANCE
                                             .creditBill(
                                                issuer, target, StringArgumentType.getString(c, "card"), amount(c), StringArgumentType.getString(c, "reason")
                                             );
                                          if (ok) {
                                             MoneyState.PendingBill b = MoneyState.INSTANCE.pendingBill(target.getUUID());
                                             target.displayClientMessage(
                                                Component.literal(
                                                   "§e"
                                                      + b.displayName
                                                      + " requests §f"
                                                      + MoneyState.format(b.amount)
                                                      + "§e for credit repayment. Reason: §f"
                                                      + b.reason
                                                      + "§e. Type §a/pay §eor §c/decline"
                                                ),
                                                false
                                             );
                                          }

                                          msg(issuer, ok, "§aCredit repayment bill sent.", "§cCould not send credit bill.");
                                          return ok ? 1 : 0;
                                       }
                                    )
                              )
                        )
                  )
            )
      );
      root.then(
         Commands.literal("freeze")
            .then(
               Commands.argument("bank", StringArgumentType.word())
                  .suggests(ViceSuggestionApi::banks)
                  .then(
                     Commands.argument("card", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::cards)
                        .executes(
                           c -> {
                              ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                              boolean ok = MoneyState.INSTANCE
                                 .creditFreeze(StringArgumentType.getString(c, "bank"), p.getUUID(), StringArgumentType.getString(c, "card"), true);
                              msg(p, ok, "§aCredit card frozen.", "§cCould not freeze credit card.");
                              return ok ? 1 : 0;
                           }
                        )
                  )
            )
      );
      root.then(
         Commands.literal("unfreeze")
            .then(
               Commands.argument("bank", StringArgumentType.word())
                  .suggests(ViceSuggestionApi::banks)
                  .then(
                     Commands.argument("card", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::cards)
                        .executes(
                           c -> {
                              ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                              boolean ok = MoneyState.INSTANCE
                                 .creditFreeze(StringArgumentType.getString(c, "bank"), p.getUUID(), StringArgumentType.getString(c, "card"), false);
                              msg(p, ok, "§aCredit card unfrozen.", "§cCould not unfreeze credit card.");
                              return ok ? 1 : 0;
                           }
                        )
                  )
            )
      );
      root.then(
         Commands.literal("limit")
            .then(
               Commands.argument("bank", StringArgumentType.word())
                  .suggests(ViceSuggestionApi::banks)
                  .then(
                     Commands.argument("card", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::cards)
                        .then(
                           Commands.argument("limit", DoubleArgumentType.doubleArg(0.01))
                              .executes(
                                 c -> {
                                    ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                    boolean ok = MoneyState.INSTANCE
                                       .creditLimit(StringArgumentType.getString(c, "bank"), p.getUUID(), StringArgumentType.getString(c, "card"), limit(c));
                                    msg(p, ok, "§aCredit limit updated.", "§cCould not update credit limit.");
                                    return ok ? 1 : 0;
                                 }
                              )
                        )
                  )
            )
      );
      root.then(
         Commands.literal("cycle").then(Commands.argument("bank", StringArgumentType.word()).suggests(ViceSuggestionApi::banks).executes(c -> {
            ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
            boolean ok = MoneyState.INSTANCE.creditCycle(StringArgumentType.getString(c, "bank"), p.getUUID());
            msg(p, ok, "§aCredit cycle applied.", "§cCould not run credit cycle.");
            return ok ? 1 : 0;
         }))
      );
      d.register(root);
   }

   private static void registerLoans(CommandDispatcher<CommandSourceStack> d) {
      LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("loan");
      root.then(
         Commands.literal("offer")
            .then(
               Commands.argument("bank", StringArgumentType.word())
                  .suggests(ViceSuggestionApi::banks)
                  .then(
                     Commands.argument("player", EntityArgument.player())
                        .then(
                           Commands.argument("amount", DoubleArgumentType.doubleArg(0.01))
                              .then(
                                 Commands.argument("months", LongArgumentType.longArg(1L, 600L))
                                    .then(
                                       Commands.argument("interest", DoubleArgumentType.doubleArg(0.0))
                                          .then(
                                             Commands.argument("repaymentAccount", StringArgumentType.word())
                                                .then(
                                                   Commands.argument("reason", StringArgumentType.greedyString())
                                                      .executes(
                                                         c -> {
                                                            ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                                            ServerPlayer target = EntityArgument.getPlayer(c, "player");
                                                            String id = MoneyState.INSTANCE
                                                               .offerLoan(
                                                                  p.getUUID(),
                                                                  StringArgumentType.getString(c, "bank"),
                                                                  target.getUUID(),
                                                                  amount(c),
                                                                  (int)LongArgumentType.getLong(c, "months"),
                                                                  DoubleArgumentType.getDouble(c, "interest"),
                                                                  StringArgumentType.getString(c, "repaymentAccount"),
                                                                  StringArgumentType.getString(c, "reason")
                                                               );
                                                            boolean ok = id != null;
                                                            msg(p, ok, ok ? "§aLoan offer created: §f" + id : "", "§cCould not create loan offer.");
                                                            if (ok) {
                                                               target.displayClientMessage(
                                                                  Component.literal(
                                                                     "§eLoan offer §f"
                                                                        + id
                                                                        + "§e received. Use §a/loan info "
                                                                        + id
                                                                        + " §eand §a/loan accept "
                                                                        + id
                                                                        + " <yourAccount>§e."
                                                                  ),
                                                                  false
                                                               );
                                                            }

                                                            return ok ? 1 : 0;
                                                         }
                                                      )
                                                )
                                          )
                                    )
                              )
                        )
                  )
            )
      );
      root.then(
         Commands.literal("accept")
            .then(
               Commands.argument("offerId", StringArgumentType.word())
                  .then(
                     Commands.argument("account", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::accounts)
                        .executes(
                           c -> {
                              ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                              boolean ok = MoneyState.INSTANCE
                                 .acceptLoan(p.getUUID(), StringArgumentType.getString(c, "offerId"), StringArgumentType.getString(c, "account"));
                              msg(p, ok, "§aLoan accepted. Payout received and repayment direct debit created.", "§cCould not accept loan offer.");
                              return ok ? 1 : 0;
                           }
                        )
                  )
            )
      );
      root.then(Commands.literal("decline").then(Commands.argument("offerId", StringArgumentType.word()).executes(c -> {
         ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
         boolean ok = MoneyState.INSTANCE.declineLoan(p.getUUID(), StringArgumentType.getString(c, "offerId"));
         msg(p, ok, "§eLoan offer declined.", "§cCould not decline loan offer.");
         return ok ? 1 : 0;
      })));
      root.then(Commands.literal("canceloffer").then(Commands.argument("offerId", StringArgumentType.word()).executes(c -> {
         ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
         boolean ok = MoneyState.INSTANCE.cancelLoanOffer(p.getUUID(), StringArgumentType.getString(c, "offerId"));
         msg(p, ok, "§eLoan offer cancelled.", "§cCould not cancel loan offer.");
         return ok ? 1 : 0;
      })));
      root.then(
         Commands.literal("repay")
            .then(
               Commands.argument("loanId", StringArgumentType.word())
                  .then(Commands.argument("amount", DoubleArgumentType.doubleArg(0.01)).executes(c -> {
                     ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                     boolean ok = MoneyState.INSTANCE.manualLoanRepay(p.getUUID(), StringArgumentType.getString(c, "loanId"), amount(c));
                     msg(p, ok, "§aLoan repayment made.", "§cLoan repayment failed.");
                     return ok ? 1 : 0;
                  }))
            )
      );
      root.then(Commands.literal("list").executes(c -> {
         ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();

         for (String line : MoneyState.INSTANCE.loanList(p.getUUID())) {
            p.displayClientMessage(Component.literal(line), false);
         }

         return 1;
      }));
      root.then(Commands.literal("info").then(Commands.argument("id", StringArgumentType.word()).executes(c -> {
         ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
         p.displayClientMessage(Component.literal(MoneyState.INSTANCE.loanInfo(p.getUUID(), StringArgumentType.getString(c, "id"))), false);
         return 1;
      })));
      d.register(root);
   }

   private static void registerAtm(CommandDispatcher<CommandSourceStack> d) {
      d.register(
         (LiteralArgumentBuilder)Commands.literal("atm")
            .then(
               Commands.literal("bind")
                  .then(
                     Commands.argument("bank", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::banks)
                        .then(
                           Commands.argument("currency", StringArgumentType.word())
                              .suggests(ViceSuggestionApi::currencies)
                              .executes(
                                 c -> {
                                    ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                    boolean ok = MoneyState.INSTANCE
                                       .bindAtm(
                                          ((CommandSourceStack)c.getSource()).getLevel(),
                                          p.blockPosition(),
                                          StringArgumentType.getString(c, "bank"),
                                          StringArgumentType.getString(c, "currency"),
                                          p.getUUID()
                                       );
                                    msg(p, ok, "§aNearest ATM bound.", "§cCould not bind ATM.");
                                    return ok ? 1 : 0;
                                 }
                              )
                        )
                  )
            )
      );
      d.register(
         (LiteralArgumentBuilder)Commands.literal("atm")
            .then(Commands.literal("withdraw").then(Commands.argument("amount", DoubleArgumentType.doubleArg(0.01)).executes(c -> {
               ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
               String card = MoneyState.INSTANCE.selectedAtmCard.get(p.getUUID());
               boolean ok = card != null && MoneyState.INSTANCE.withdraw(p, ((CommandSourceStack)c.getSource()).getLevel(), card, amount(c));
               msg(p, ok, "§aWithdrawal successful.", "§cWithdrawal failed. Right-click ATM with card first.");
               return ok ? 1 : 0;
            })))
      );
      d.register((LiteralArgumentBuilder)Commands.literal("atm").then(Commands.literal("deposit").executes(c -> {
         ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
         String card = MoneyState.INSTANCE.selectedAtmCard.get(p.getUUID());
         if (card == null) {
            p.displayClientMessage(Component.literal("§cRight-click ATM with card first."), false);
            return 0;
         } else {
            MoneyState.Card cd = MoneyState.INSTANCE.cards.get(card);
            boolean ok = cd != null && MoneyState.INSTANCE.deposit(p, cd.account, p.getMainHandItem());
            msg(p, ok, "§aDeposit successful.", "§cDeposit failed. Hold cash.");
            return ok ? 1 : 0;
         }
      })));
   }

   private static void registerOnline(CommandDispatcher<CommandSourceStack> d) {
      d.register(
         (LiteralArgumentBuilder)Commands.literal("online")
            .then(
               Commands.literal("balance")
                  .then(Commands.argument("account", StringArgumentType.word()).suggests(ViceSuggestionApi::accounts).executes(c -> {
                     ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                     if (!MobileInternetBridge.hasInternet(p, ((CommandSourceStack)c.getSource()).getLevel())) {
                        p.displayClientMessage(Component.literal("§cOnline banking requires mobile internet."), false);
                        return 0;
                     } else {
                        MoneyState.Account a = MoneyState.INSTANCE.accounts.get(StringArgumentType.getString(c, "account"));
                        if (a != null && MoneyState.INSTANCE.canAccessAccount(a.id, p.getUUID())) {
                           p.displayClientMessage(Component.literal("§bBalance: §f" + MoneyState.formatAmount(a.balance, a.currency)), false);
                           return 1;
                        } else {
                           p.displayClientMessage(Component.literal("§cNo access."), false);
                           return 0;
                        }
                     }
                  }))
            )
      );
      LiteralArgumentBuilder<CommandSourceStack> transfer = (LiteralArgumentBuilder<CommandSourceStack>)Commands.literal("transfer")
         .then(
            Commands.argument("from", StringArgumentType.word())
               .suggests(ViceSuggestionApi::accounts)
               .then(
                  Commands.argument("to", StringArgumentType.word())
                     .suggests(ViceSuggestionApi::accounts)
                     .then(
                        ((RequiredArgumentBuilder)Commands.argument("amount", DoubleArgumentType.doubleArg(0.01)).executes(c -> doTransfer(c, "")))
                           .then(
                              Commands.argument("reference", StringArgumentType.greedyString())
                                 .executes(c -> doTransfer(c, StringArgumentType.getString(c, "reference")))
                           )
                     )
               )
         );
      d.register((LiteralArgumentBuilder)Commands.literal("online").then(transfer));
   }

   private static void registerWallet(CommandDispatcher<CommandSourceStack> d) {
      d.register(
         (LiteralArgumentBuilder)Commands.literal("wallet")
            .then(
               Commands.literal("express")
                  .then(
                     Commands.literal("set")
                        .then(Commands.argument("card", StringArgumentType.word()).suggests(ViceSuggestionApi::cards).executes(c -> {
                           ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                           boolean ok = MoneyState.INSTANCE.setExpress(p.getUUID(), StringArgumentType.getString(c, "card"));
                           msg(p, ok, "§aExpress card set.", "§cCould not set express card.");
                           return ok ? 1 : 0;
                        }))
                  )
            )
      );
   }

   private static void registerPay(CommandDispatcher<CommandSourceStack> d) {
      d.register((LiteralArgumentBuilder)Commands.literal("pay").executes(c -> {
         ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
         Boolean chestShop = tryChestShopPayment(p, (CommandSourceStack)c.getSource());
         if (chestShop != null) {
            return chestShop ? 1 : 0;
         }

         boolean ok = MoneyState.INSTANCE.confirmAnyPayment(p);
         msg(p, ok, "§aPayment confirmed.", "§cNo pending payment or payment failed.");
         return ok ? 1 : 0;
      }));
      d.register((LiteralArgumentBuilder)Commands.literal("decline").executes(c -> {
         ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
         Boolean chestShop = tryDeclineChestShopPayment(p);
         if (chestShop != null) {
            msg(p, chestShop, "§eChest shop payment declined.", "§cNo pending payment.");
            return chestShop ? 1 : 0;
         } else {
            boolean ok = MoneyState.INSTANCE.declinePayment(p.getUUID());
            msg(p, ok, "§ePayment declined.", "§cNo pending payment.");
            return ok ? 1 : 0;
         }
      }));
      LiteralArgumentBuilder<CommandSourceStack> transfer = (LiteralArgumentBuilder<CommandSourceStack>)Commands.literal("transfer")
         .then(
            Commands.argument("from", StringArgumentType.word())
               .suggests(ViceSuggestionApi::accounts)
               .then(
                  Commands.argument("to", StringArgumentType.word())
                     .suggests(ViceSuggestionApi::accounts)
                     .then(
                        ((RequiredArgumentBuilder)Commands.argument("amount", DoubleArgumentType.doubleArg(0.01)).executes(c -> doTransfer(c, "")))
                           .then(
                              Commands.argument("reference", StringArgumentType.greedyString())
                                 .executes(c -> doTransfer(c, StringArgumentType.getString(c, "reference")))
                           )
                     )
               )
         );
      d.register(transfer);
   }

   private static int doTransfer(CommandContext<CommandSourceStack> c, String reference) throws CommandSyntaxException {
      ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
      ViceInternetAccessService.Decision internet = ViceInternetAccessService.canUseInternet(
         p, ((CommandSourceStack)c.getSource()).getLevel(), InternetUseCase.BANKING
      );
      if (!internet.allowed()) {
         p.displayClientMessage(Component.literal("§cMobile internet required for /transfer: §f" + internet.message()), false);
         return 0;
      } else {
         String from = StringArgumentType.getString(c, "from");
         MoneyState.Account a = MoneyState.INSTANCE.accounts.get(from);
         if (a == null) {
            p.displayClientMessage(Component.literal("§cTransfer failed: account not found."), false);
            return 0;
         } else if (a.frozen) {
            p.displayClientMessage(Component.literal("§cTransfer failed: account is frozen."), false);
            return 0;
         } else if (!AccountPermissionService.hasRight(from, p.getUUID(), AccountRight.ACCOUNT_TRANSFER)) {
            p.displayClientMessage(Component.literal(AccountPermissionService.explain(from, p.getUUID(), AccountRight.ACCOUNT_TRANSFER)), false);
            return 0;
         } else {
            String ref = reference == null ? "" : reference.trim();
            String reason = ref.isBlank() ? "Mobile transfer" : "Mobile transfer; reference " + ref;
            boolean ok = MoneyState.INSTANCE.transfer(p.getUUID(), from, StringArgumentType.getString(c, "to"), amount(c), reason, ref);
            msg(p, ok, ref.isBlank() ? "§aTransfer sent." : "§aTransfer sent with reference §f" + ref, "§cTransfer failed.");
            return ok ? 1 : 0;
         }
      }
   }

   private static void registerPos(CommandDispatcher<CommandSourceStack> d) {
      LiteralArgumentBuilder<CommandSourceStack> pos = Commands.literal("pos");
      pos.then(
         Commands.literal("bind")
            .then(
               Commands.argument("account", StringArgumentType.word())
                  .suggests(ViceSuggestionApi::accounts)
                  .executes(
                     c -> {
                        ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                        boolean ok = MoneyState.INSTANCE
                           .bindPos(
                              ((CommandSourceStack)c.getSource()).getLevel(),
                              p.blockPosition(),
                              StringArgumentType.getString(c, "account"),
                              p.getUUID(),
                              p.getName().getString()
                           );
                        msg(p, ok, "§aNearest POS bound.", "§cCould not bind POS.");
                        return ok ? 1 : 0;
                     }
                  )
            )
      );
      pos.then(
         Commands.literal("charge")
            .then(
               ((RequiredArgumentBuilder)Commands.argument("amount", DoubleArgumentType.doubleArg(0.01))
                     .executes(
                        c -> {
                           ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                           boolean ok = MoneyState.INSTANCE
                              .createCharge(((CommandSourceStack)c.getSource()).getLevel(), p.blockPosition(), p.getUUID(), amount(c), "POS payment");
                           msg(
                              p,
                              ok,
                              "§aPOS charge created. Customer taps POS and uses §f/pay§a if prompted.",
                              "§cCould not create charge. POS may already have an active session."
                           );
                           return ok ? 1 : 0;
                        }
                     ))
                  .then(
                     Commands.argument("reason", StringArgumentType.greedyString())
                        .executes(
                           c -> {
                              ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                              boolean ok = MoneyState.INSTANCE
                                 .createCharge(
                                    ((CommandSourceStack)c.getSource()).getLevel(),
                                    p.blockPosition(),
                                    p.getUUID(),
                                    amount(c),
                                    StringArgumentType.getString(c, "reason")
                                 );
                              msg(
                                 p,
                                 ok,
                                 "§aPOS charge created. Customer taps POS and uses §f/pay§a if prompted.",
                                 "§cCould not create charge. POS may already have an active session."
                              );
                              return ok ? 1 : 0;
                           }
                        )
                  )
            )
      );
      pos.then(Commands.literal("cancel").executes(c -> {
         ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
         boolean ok = MoneyState.INSTANCE.cancelPosCharge(((CommandSourceStack)c.getSource()).getLevel(), p.blockPosition(), p.getUUID());
         msg(p, ok, "§eNearest POS charge cancelled.", "§cNo active authorized POS charge nearby.");
         return ok ? 1 : 0;
      }));
      pos.then(Commands.literal("unlink").executes(c -> {
         ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
         boolean ok = MoneyState.INSTANCE.unlinkNearestPos(((CommandSourceStack)c.getSource()).getLevel(), p.blockPosition(), p.getUUID());
         msg(p, ok, "§aNearest POS unlinked.", "§cNo authorized bound POS nearby.");
         return ok ? 1 : 0;
      }));
      pos.then(
         Commands.literal("authorize")
            .then(
               Commands.argument("player", StringArgumentType.word())
                  .then(
                     Commands.literal("charge")
                        .executes(
                           c -> {
                              ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                              UUID targetUuid = VicePersonDirectory.INSTANCE
                                 .resolveUuid(StringArgumentType.getString(c, "player"), ((CommandSourceStack)c.getSource()).getServer());
                              if (targetUuid == null) {
                                 p.displayClientMessage(
                                    Component.literal(
                                       "§cUnknown person. Use an online player, registered sim player, player:<uuid>, UUID, display name, or offline identity name."
                                    ),
                                    false
                                 );
                                 return 0;
                              } else {
                                 MoneyState.PosTerminal terminal = MoneyState.INSTANCE
                                    .nearestAuthorizedPos(((CommandSourceStack)c.getSource()).getLevel(), p.blockPosition(), p.getUUID());
                                 if (terminal == null) {
                                    p.displayClientMessage(Component.literal("§cNo authorized POS nearby."), false);
                                    return 0;
                                 } else {
                                    boolean ok = MoneyState.INSTANCE.authorizeAccountCharge(p.getUUID(), terminal.account, targetUuid);
                                    msg(p, ok, "§aPlayer authorized to charge this POS account.", "§cCould not authorize player.");
                                    return ok ? 1 : 0;
                                 }
                              }
                           }
                        )
                  )
            )
      );
      pos.then(
         Commands.literal("status")
            .executes(
               c -> {
                  ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                  p.displayClientMessage(
                     Component.literal(MoneyState.INSTANCE.posStatus(((CommandSourceStack)c.getSource()).getLevel(), p.blockPosition(), p.getUUID())),
                     false
                  );
                  return 1;
               }
            )
      );
      pos.then(
         Commands.literal("info")
            .executes(
               c -> {
                  ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                  p.displayClientMessage(
                     Component.literal(MoneyState.INSTANCE.posStatus(((CommandSourceStack)c.getSource()).getLevel(), p.blockPosition(), p.getUUID())),
                     false
                  );
                  return 1;
               }
            )
      );
      pos.then(
         Commands.literal("cashreceipt")
            .then(
               Commands.argument("amount", DoubleArgumentType.doubleArg(0.01))
                  .then(
                     Commands.argument("reason", StringArgumentType.greedyString())
                        .executes(
                           c -> {
                              ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                              String id = MoneyState.INSTANCE
                                 .createCashReceiptFromNearestPos(
                                    ((CommandSourceStack)c.getSource()).getLevel(),
                                    p.blockPosition(),
                                    p.getUUID(),
                                    amount(c),
                                    StringArgumentType.getString(c, "reason")
                                 );
                              boolean ok = id != null;
                              msg(
                                 p,
                                 ok,
                                 ok ? "§aCash receipt created from linked POS: §f" + id : "",
                                 "§cCould not create cash receipt. Stand near a linked POS you are authorized to use."
                              );
                              return ok ? 1 : 0;
                           }
                        )
                  )
            )
      );
      pos.then(Commands.literal("print").then(Commands.literal("last").executes(c -> {
         ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
         String id = MoneyState.INSTANCE.lastReceiptIdForNearestPos(((CommandSourceStack)c.getSource()).getLevel(), p.blockPosition(), p.getUUID());
         if (id == null) {
            p.displayClientMessage(Component.literal("§cNo accessible receipt found."), false);
            return 0;
         }

         ItemStack book = MoneyState.INSTANCE.physicalReceipt(p.getUUID(), id, false);
         if (book != null && !book.isEmpty()) {
            if (!p.getInventory().add(book)) {
               p.drop(book, false);
            }

            p.displayClientMessage(Component.literal("§aPhysical receipt printed: §f" + id), false);
            return 1;
         } else {
            p.displayClientMessage(Component.literal("§cCould not print receipt."), false);
            return 0;
         }
      })));
      pos.then(
         Commands.literal("cashreceiptlegacy")
            .then(
               Commands.argument("company", StringArgumentType.string())
                  .then(
                     Commands.argument("account", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::accounts)
                        .then(
                           Commands.argument("amount", DoubleArgumentType.doubleArg(0.01))
                              .then(
                                 Commands.argument("reason", StringArgumentType.greedyString())
                                    .executes(
                                       c -> {
                                          ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                          String id = MoneyState.INSTANCE
                                             .createCashReceipt(
                                                p.getUUID(),
                                                StringArgumentType.getString(c, "company"),
                                                StringArgumentType.getString(c, "account"),
                                                amount(c),
                                                StringArgumentType.getString(c, "reason")
                                             );
                                          boolean ok = id != null;
                                          msg(p, ok, ok ? "§aCash receipt created: §f" + id : "", "§cCould not create cash receipt.");
                                          return ok ? 1 : 0;
                                       }
                                    )
                              )
                        )
                  )
            )
      );
      d.register(pos);
      d.register(
         (LiteralArgumentBuilder)Commands.literal("charge")
            .then(
               ((RequiredArgumentBuilder)Commands.argument("amount", DoubleArgumentType.doubleArg(0.01))
                     .executes(
                        c -> {
                           ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                           boolean ok = MoneyState.INSTANCE
                              .createCharge(((CommandSourceStack)c.getSource()).getLevel(), p.blockPosition(), p.getUUID(), amount(c), "POS payment");
                           msg(p, ok, "§aCharge created. Customer taps POS and uses §f/pay§a.", "§cCould not create charge.");
                           return ok ? 1 : 0;
                        }
                     ))
                  .then(
                     Commands.argument("reason", StringArgumentType.greedyString())
                        .executes(
                           c -> {
                              ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                              boolean ok = MoneyState.INSTANCE
                                 .createCharge(
                                    ((CommandSourceStack)c.getSource()).getLevel(),
                                    p.blockPosition(),
                                    p.getUUID(),
                                    amount(c),
                                    StringArgumentType.getString(c, "reason")
                                 );
                              msg(p, ok, "§aCharge created. Customer taps POS and uses §f/pay§a.", "§cCould not create charge.");
                              return ok ? 1 : 0;
                           }
                        )
                  )
            )
      );
   }

   private static boolean canCreateCompanyIn(CommandSourceStack source, ServerPlayer actor, String jurisdictionCode) {
      return !isAdmin(source, actor) && !MoneyState.INSTANCE.isRegistryOfficial(actor.getUUID())
         ? ViceCoreState.INSTANCE.isAuthorized(jurisdictionCode, actor.getUUID())
         : true;
   }

   private static void registerCompany(CommandDispatcher<CommandSourceStack> d) {
      LiteralArgumentBuilder<CommandSourceStack> companyRoot = Commands.literal("company");
      companyRoot.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("create")
                  .then(
                     Commands.argument("name", StringArgumentType.string())
                        .then(
                           Commands.argument("jurisdictionCode", StringArgumentType.word())
                              .suggests(MoneyCommands::suggestJurisdictions)
                              .executes(
                                 c -> {
                                    ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                    String code = StringArgumentType.getString(c, "jurisdictionCode");
                                    if (ViceJurisdictionService.findStateByCode(code) == null) {
                                       p.displayClientMessage(Component.literal(ViceJurisdictionService.unknownCodeMessage(code)), false);
                                       return 0;
                                    } else if (!canCreateCompanyIn((CommandSourceStack)c.getSource(), p, code)) {
                                       p.displayClientMessage(
                                          Component.literal(
                                             "§cYou need to be admin, registry official, or authorized in jurisdiction §f"
                                                + code.toUpperCase()
                                                + "§c to create companies there."
                                          ),
                                          false
                                       );
                                       return 0;
                                    } else {
                                       boolean ok = MoneyState.INSTANCE
                                          .createCompanyInJurisdiction(StringArgumentType.getString(c, "name"), code, p.getUUID());
                                       msg(p, ok, "§aCompany created in §f" + code.toUpperCase(), "§cCould not create company.");
                                       return ok ? 1 : 0;
                                    }
                                 }
                              )
                        )
                  ))
               .then(
                  Commands.literal("for")
                     .then(
                        Commands.argument("owner", StringArgumentType.word())
                           .suggests(ViceSuggestionApi::persons)
                           .then(
                              Commands.argument("name", StringArgumentType.string())
                                 .then(
                                    Commands.argument("jurisdictionCode", StringArgumentType.word())
                                       .suggests(MoneyCommands::suggestJurisdictions)
                                       .executes(
                                          c -> {
                                             ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                             String ownerName = StringArgumentType.getString(c, "owner");
                                             UUID ownerUuid = VicePersonDirectory.INSTANCE.resolveUuid(ownerName, ((CommandSourceStack)c.getSource()).getServer());
                                             if (ownerUuid == null) {
                                                p.displayClientMessage(
                                                   Component.literal(
                                                      "§cUnknown owner. Use an online player, registered sim player, player:<uuid>, UUID, display name, or offline identity name."
                                                   ),
                                                   false
                                                );
                                                return 0;
                                             } else {
                                                String code = StringArgumentType.getString(c, "jurisdictionCode");
                                                if (ViceJurisdictionService.findStateByCode(code) == null) {
                                                   p.displayClientMessage(Component.literal(ViceJurisdictionService.unknownCodeMessage(code)), false);
                                                   return 0;
                                                } else if (!canCreateCompanyIn((CommandSourceStack)c.getSource(), p, code)) {
                                                   p.displayClientMessage(
                                                      Component.literal(
                                                         "§cYou need to be admin, registry official, or authorized in jurisdiction §f"
                                                            + code.toUpperCase()
                                                            + "§c to create companies there."
                                                      ),
                                                      false
                                                   );
                                                   return 0;
                                                } else {
                                                   boolean ok = MoneyState.INSTANCE
                                                      .createCompanyInJurisdiction(StringArgumentType.getString(c, "name"), code, ownerUuid);
                                                   msg(
                                                      p,
                                                      ok,
                                                      "§aCompany created for §f"
                                                         + VicePersonDirectory.INSTANCE.displayName(ownerUuid.toString())
                                                         + " §ain §f"
                                                         + code.toUpperCase(),
                                                      "§cCould not create company."
                                                   );
                                                   return ok ? 1 : 0;
                                                }
                                             }
                                          }
                                       )
                                 )
                           )
                     )
               ))
            .then(
               Commands.literal("legacy")
                  .then(
                     Commands.argument("owner", EntityArgument.player())
                        .then(Commands.argument("name", StringArgumentType.greedyString()).executes(c -> {
                           ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                           if (!isAdmin((CommandSourceStack)c.getSource(), p) && !MoneyState.INSTANCE.isRegistryOfficial(p.getUUID())) {
                              p.displayClientMessage(Component.literal("§cOnly admins or registry officials can create companies."), false);
                              return 0;
                           } else {
                              ServerPlayer owner = EntityArgument.getPlayer(c, "owner");
                              boolean ok = false;
                              msg(p, ok, "§aCompany created for §f" + owner.getName().getString(), "§cCould not create company.");
                              return ok ? 1 : 0;
                           }
                        }))
                  )
            )
      );
      companyRoot.then(
         Commands.literal("authorize")
            .then(
               Commands.argument("player", EntityArgument.player())
                  .then(
                     Commands.argument("role", StringArgumentType.word())
                        .then(
                           Commands.argument("company", StringArgumentType.greedyString())
                              .suggests(ViceSuggestionApi::companies)
                              .executes(
                                 c -> {
                                    ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                    boolean ok = MoneyState.INSTANCE
                                       .authorizeCompany(
                                          StringArgumentType.getString(c, "company"),
                                          p.getUUID(),
                                          EntityArgument.getPlayer(c, "player").getUUID(),
                                          StringArgumentType.getString(c, "role")
                                       );
                                    msg(p, ok, "§aEmployee authorized.", "§cYou cannot authorize employees for this company.");
                                    return ok ? 1 : 0;
                                 }
                              )
                        )
                  )
            )
      );
      companyRoot.then(
         Commands.literal("revoke")
            .then(
               Commands.argument("player", EntityArgument.player())
                  .then(
                     Commands.argument("company", StringArgumentType.greedyString())
                        .suggests(ViceSuggestionApi::companies)
                        .executes(
                           c -> {
                              ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                              boolean ok = MoneyState.INSTANCE
                                 .revokeCompany(StringArgumentType.getString(c, "company"), p.getUUID(), EntityArgument.getPlayer(c, "player").getUUID());
                              msg(p, ok, "§aEmployee revoked.", "§cOnly company owner can revoke.");
                              return ok ? 1 : 0;
                           }
                        )
                  )
            )
      );
      companyRoot.then(
         Commands.literal("account")
            .then(
               Commands.literal("add")
                  .then(
                     Commands.argument("account", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::accounts)
                        .then(
                           Commands.argument("company", StringArgumentType.greedyString())
                              .suggests(ViceSuggestionApi::companies)
                              .executes(
                                 c -> {
                                    ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                    boolean ok = MoneyState.INSTANCE
                                       .linkCompanyAccount(
                                          StringArgumentType.getString(c, "company"), StringArgumentType.getString(c, "account"), p.getUUID(), false
                                       );
                                    msg(p, ok, "§aCompany account linked.", "§cCould not link account.");
                                    return ok ? 1 : 0;
                                 }
                              )
                        )
                  )
            )
      );
      companyRoot.then(
         Commands.literal("account")
            .then(
               Commands.literal("default")
                  .then(
                     Commands.argument("account", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::accounts)
                        .then(
                           Commands.argument("company", StringArgumentType.greedyString())
                              .suggests(ViceSuggestionApi::companies)
                              .executes(
                                 c -> {
                                    ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                    boolean ok = MoneyState.INSTANCE
                                       .defaultCompanyAccount(
                                          StringArgumentType.getString(c, "company"), StringArgumentType.getString(c, "account"), p.getUUID()
                                       );
                                    msg(p, ok, "§aDefault company account set.", "§cCould not set default account.");
                                    return ok ? 1 : 0;
                                 }
                              )
                        )
                  )
            )
      );
      companyRoot.then(
         Commands.literal("account")
            .then(
               Commands.literal("alias")
                  .then(
                     Commands.argument("account", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::accounts)
                        .then(
                           Commands.argument("alias", StringArgumentType.greedyString())
                              .executes(
                                 c -> {
                                    ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                    boolean ok = MoneyState.INSTANCE
                                       .setAccountAlias(p.getUUID(), StringArgumentType.getString(c, "account"), StringArgumentType.getString(c, "alias"));
                                    msg(p, ok, "§aAccount alias saved. Account number remains authoritative.", "§cCould not set alias.");
                                    return ok ? 1 : 0;
                                 }
                              )
                        )
                  )
            )
      );
      companyRoot.then(
         Commands.literal("vat")
            .then(
               Commands.literal("set")
                  .then(
                     Commands.argument("rate", DoubleArgumentType.doubleArg(0.0, 100.0))
                        .then(
                           Commands.argument("company", StringArgumentType.greedyString())
                              .suggests(ViceSuggestionApi::companies)
                              .executes(
                                 c -> {
                                    ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                    boolean ok = MoneyState.INSTANCE
                                       .setCompanyVat(p.getUUID(), StringArgumentType.getString(c, "company"), DoubleArgumentType.getDouble(c, "rate"));
                                    msg(p, ok, "§aState VAT rate set for company.", "§cOnly registry/state officials can set VAT.");
                                    return ok ? 1 : 0;
                                 }
                              )
                        )
                  )
            )
      );
      companyRoot.then(
         Commands.literal("payroll")
            .then(
               Commands.literal("set")
                  .then(
                     Commands.argument("company", StringArgumentType.string())
                        .then(
                           Commands.argument("employeeAccount", StringArgumentType.word())
                              .then(
                                 Commands.argument("amount", DoubleArgumentType.doubleArg(0.01))
                                    .then(
                                       Commands.argument("interval", StringArgumentType.word())
                                          .executes(
                                             c -> {
                                                ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                                String id = MoneyState.INSTANCE
                                                   .setPayroll(
                                                      p.getUUID(),
                                                      StringArgumentType.getString(c, "company"),
                                                      StringArgumentType.getString(c, "employeeAccount"),
                                                      amount(c),
                                                      StringArgumentType.getString(c, "interval")
                                                   );
                                                boolean ok = id != null;
                                                msg(
                                                   p,
                                                   ok,
                                                   ok ? "§aPayroll entry created using company default account: §f" + id : "",
                                                   "§cCould not create payroll entry. Check company permission/default account."
                                                );
                                                return ok ? 1 : 0;
                                             }
                                          )
                                    )
                              )
                        )
                  )
            )
      );
      companyRoot.then(
         Commands.literal("payroll")
            .then(
               Commands.literal("account")
                  .then(
                     Commands.argument("company", StringArgumentType.string())
                        .then(
                           Commands.argument("payrollId", StringArgumentType.word())
                              .then(
                                 Commands.argument("fromAccount", StringArgumentType.word())
                                    .executes(
                                       c -> {
                                          ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                          boolean ok = MoneyState.INSTANCE
                                             .setPayrollAccount(
                                                p.getUUID(),
                                                StringArgumentType.getString(c, "company"),
                                                StringArgumentType.getString(c, "payrollId"),
                                                StringArgumentType.getString(c, "fromAccount")
                                             );
                                          msg(p, ok, "§aPayroll source account updated.", "§cCould not update payroll account.");
                                          return ok ? 1 : 0;
                                       }
                                    )
                              )
                        )
                  )
            )
      );
      companyRoot.then(
         Commands.literal("payroll")
            .then(
               Commands.literal("setlegacy")
                  .then(
                     Commands.argument("employeeAccount", StringArgumentType.word())
                        .then(
                           Commands.argument("fromAccount", StringArgumentType.word())
                              .then(
                                 Commands.argument("amount", DoubleArgumentType.doubleArg(0.01))
                                    .then(
                                       Commands.argument("interval", StringArgumentType.word())
                                          .then(
                                             Commands.argument("company", StringArgumentType.greedyString())
                                                .suggests(ViceSuggestionApi::companies)
                                                .executes(
                                                   c -> {
                                                      ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                                      String id = MoneyState.INSTANCE
                                                         .setPayroll(
                                                            p.getUUID(),
                                                            StringArgumentType.getString(c, "company"),
                                                            StringArgumentType.getString(c, "employeeAccount"),
                                                            amount(c),
                                                            StringArgumentType.getString(c, "interval"),
                                                            StringArgumentType.getString(c, "fromAccount")
                                                         );
                                                      boolean ok = id != null;
                                                      msg(p, ok, ok ? "§aPayroll entry created: §f" + id : "", "§cCould not create payroll entry.");
                                                      return ok ? 1 : 0;
                                                   }
                                                )
                                          )
                                    )
                              )
                        )
                  )
            )
      );
      companyRoot.then(
         Commands.literal("payroll").then(Commands.literal("run").then(Commands.argument("id", StringArgumentType.word()).executes(c -> {
            ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
            boolean ok = MoneyState.INSTANCE.runPayroll(p.getUUID(), StringArgumentType.getString(c, "id"));
            msg(p, ok, "§aPayroll payment executed.", "§cPayroll failed.");
            return ok ? 1 : 0;
         })))
      );
      companyRoot.then(
         Commands.literal("payroll")
            .then(
               Commands.literal("list")
                  .then(Commands.argument("company", StringArgumentType.greedyString()).suggests(ViceSuggestionApi::companies).executes(c -> {
                     ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();

                     for (String line : MoneyState.INSTANCE.payrollList(p.getUUID(), StringArgumentType.getString(c, "company"))) {
                        p.displayClientMessage(Component.literal(line), false);
                     }

                     return 1;
                  }))
            )
      );
      companyRoot.then(
         Commands.literal("payroll")
            .then(
               Commands.literal("rundue")
                  .then(Commands.argument("company", StringArgumentType.greedyString()).suggests(ViceSuggestionApi::companies).executes(c -> {
                     ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                     int n = MoneyState.INSTANCE.runDuePayroll(p.getUUID(), StringArgumentType.getString(c, "company"));
                     p.displayClientMessage(Component.literal("§aDue payroll payments run: §f" + n), false);
                     return n;
                  }))
            )
      );
      companyRoot.then(
         Commands.literal("receipts")
            .then(Commands.argument("company", StringArgumentType.greedyString()).suggests(ViceSuggestionApi::companies).executes(c -> {
               ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();

               for (String line : MoneyState.INSTANCE.receiptsFor(p.getUUID(), StringArgumentType.getString(c, "company"))) {
                  p.displayClientMessage(Component.literal(line), false);
               }

               return 1;
            }))
      );
      companyRoot.then(
         Commands.literal("receipts")
            .then(
               Commands.literal("printbook")
                  .then(Commands.argument("company", StringArgumentType.greedyString()).suggests(ViceSuggestionApi::companies).executes(c -> {
                     ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                     ItemStack book = MoneyState.INSTANCE.printReceiptBook(p.getUUID(), StringArgumentType.getString(c, "company"));
                     if (book != null && !book.isEmpty()) {
                        if (!p.getInventory().add(book)) {
                           p.drop(book, false);
                        }

                        p.displayClientMessage(Component.literal("§aReceipt book printed."), false);
                        return 1;
                     } else {
                        p.displayClientMessage(Component.literal("§cNo unprinted receipts or no permission."), false);
                        return 0;
                     }
                  }))
            )
      );
      companyRoot.then(
         Commands.literal("receipt").then(Commands.literal("print").then(Commands.argument("id", StringArgumentType.word()).executes(c -> {
            ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
            ItemStack book = MoneyState.INSTANCE.physicalReceipt(p.getUUID(), StringArgumentType.getString(c, "id"), true);
            if (book != null && !book.isEmpty()) {
               if (!p.getInventory().add(book)) {
                  p.drop(book, false);
               }

               p.displayClientMessage(Component.literal("§aMerchant receipt copy printed."), false);
               return 1;
            } else {
               p.displayClientMessage(Component.literal("§cCould not print merchant receipt copy."), false);
               return 0;
            }
         })))
      );
      companyRoot.then(
         Commands.literal("employees")
            .then(Commands.argument("company", StringArgumentType.greedyString()).suggests(ViceSuggestionApi::companies).executes(c -> {
               ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();

               for (String line : MoneyState.INSTANCE.companyEmployees(StringArgumentType.getString(c, "company"))) {
                  p.displayClientMessage(Component.literal(line), false);
               }

               return 1;
            }))
      );
      companyRoot.then(
         Commands.literal("info")
            .then(
               Commands.argument("company", StringArgumentType.greedyString())
                  .suggests(ViceSuggestionApi::companies)
                  .executes(
                     c -> {
                        ((CommandSourceStack)c.getSource())
                           .sendSuccess(() -> Component.literal(MoneyState.INSTANCE.companyInfo(StringArgumentType.getString(c, "company"))), false);
                        return 1;
                     }
                  )
            )
      );
      companyRoot.then(
         Commands.literal("list")
            .executes(
               c -> {
                  ((CommandSourceStack)c.getSource())
                     .sendSuccess(() -> Component.literal("Companies: " + String.join(", ", MoneyState.INSTANCE.companies.keySet())), false);
                  return 1;
               }
            )
      );
      d.register(companyRoot);
   }

   private static void registerBill(CommandDispatcher<CommandSourceStack> d) {
      d.register(
         (LiteralArgumentBuilder)Commands.literal("bill")
            .then(
               Commands.argument("player", EntityArgument.player())
                  .then(
                     Commands.argument("amount", DoubleArgumentType.doubleArg(0.01))
                        .then(
                           Commands.argument("reasonOrCompany", StringArgumentType.greedyString())
                              .executes(
                                 c -> {
                                    ServerPlayer from = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                    ServerPlayer to = EntityArgument.getPlayer(c, "player");
                                    long amount = amount(c);
                                    String rest = StringArgumentType.getString(c, "reasonOrCompany");
                                    boolean ok = MoneyState.INSTANCE.createBill(from, to, amount, rest);
                                    if (ok) {
                                       MoneyState.PendingBill b = MoneyState.INSTANCE.pendingBill(to.getUUID());
                                       to.displayClientMessage(
                                          Component.literal(
                                             "§ePayment request from §f"
                                                + b.displayName
                                                + "§e: §f"
                                                + MoneyState.format(b.amount)
                                                + "§e. Reason: §f"
                                                + b.reason
                                                + "§e. Type §a/pay §eor §c/decline"
                                          ),
                                          false
                                       );
                                    }

                                    msg(
                                       from,
                                       ok,
                                       "§aBill sent.",
                                       "§cCould not send bill. For personal billing set an express card; for company billing use company name first and be authorized."
                                    );
                                    return ok ? 1 : 0;
                                 }
                              )
                        )
                  )
            )
      );
   }

   private static MoneyCommands.CompanyAndReason splitCompanyAndReason(String line) {
      if (line == null) {
         return null;
      }

      String cleaned = line.trim();
      if (cleaned.isEmpty()) {
         return null;
      }

      if (cleaned.startsWith("\"")) {
         int end = cleaned.indexOf(34, 1);
         if (end > 1) {
            String company = cleaned.substring(1, end).trim();
            String reason = cleaned.substring(end + 1).trim();
            if (reason.isEmpty()) {
               reason = "Direct debit";
            }

            return new MoneyCommands.CompanyAndReason(company, reason);
         }
      }

      MoneyState.Company company = MoneyState.INSTANCE.findCompanyPrefix(cleaned);
      if (company != null && company.name != null) {
         String reason = cleaned.substring(company.name.length()).trim();
         if (reason.isEmpty()) {
            reason = "Direct debit";
         }

         return new MoneyCommands.CompanyAndReason(company.name, reason);
      } else {
         return null;
      }
   }

   private static void registerDirectDebit(CommandDispatcher<CommandSourceStack> d) {
      LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("directdebit");
      root.then(
         Commands.literal("create")
            .then(
               Commands.argument("fromAccount", StringArgumentType.word())
                  .then(
                     Commands.argument("toAccount", StringArgumentType.word())
                        .then(
                           Commands.argument("amount", DoubleArgumentType.doubleArg(0.01))
                              .then(
                                 Commands.argument("reason", StringArgumentType.greedyString())
                                    .executes(
                                       c -> {
                                          ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                          boolean ok = MoneyState.INSTANCE
                                             .createMandate(
                                                p.getUUID(),
                                                StringArgumentType.getString(c, "fromAccount"),
                                                StringArgumentType.getString(c, "toAccount"),
                                                amount(c),
                                                StringArgumentType.getString(c, "reason")
                                             );
                                          msg(p, ok, "§aDirect debit mandate created.", "§cCould not create mandate.");
                                          return ok ? 1 : 0;
                                       }
                                    )
                              )
                        )
                  )
            )
      );
      root.then(
         Commands.literal("request")
            .then(
               Commands.argument("player", EntityArgument.player())
                  .then(
                     Commands.argument("amount", DoubleArgumentType.doubleArg(0.01))
                        .then(
                           Commands.argument("interval", StringArgumentType.word())
                              .then(
                                 Commands.argument("companyAndReason", StringArgumentType.greedyString())
                                    .executes(
                                       c -> {
                                          ServerPlayer issuer = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                          ServerPlayer target = EntityArgument.getPlayer(c, "player");
                                          String line = StringArgumentType.getString(c, "companyAndReason").trim();
                                          MoneyCommands.CompanyAndReason cr = splitCompanyAndReason(line);
                                          if (cr != null && cr.company != null && !cr.company.isBlank()) {
                                             String id = MoneyState.INSTANCE
                                                .requestCompanyMandate(
                                                   issuer.getUUID(),
                                                   cr.company,
                                                   target.getUUID(),
                                                   amount(c),
                                                   StringArgumentType.getString(c, "interval"),
                                                   cr.reason
                                                );
                                             boolean ok = id != null;
                                             msg(
                                                issuer,
                                                ok,
                                                ok ? "§aDirect debit request created for §f" + target.getName().getString() + "§a: §f" + id : "",
                                                "§cCould not create direct debit request. Check company permissions and default account."
                                             );
                                             if (ok) {
                                                target.displayClientMessage(
                                                   Component.literal(
                                                      "§eDirect debit request §f"
                                                         + id
                                                         + "§e from §f"
                                                         + cr.company
                                                         + "§e. Use §a/directdebit accept "
                                                         + id
                                                         + " §eor §a/directdebit accept "
                                                         + id
                                                         + " <account>§e."
                                                   ),
                                                   false
                                                );
                                             }

                                             return ok ? 1 : 0;
                                          } else {
                                             msg(
                                                issuer,
                                                false,
                                                "",
                                                "§cCould not find company at the start of the text. Use: /directdebit request <player> <amount> <interval> <company name> <reason>"
                                             );
                                             return 0;
                                          }
                                       }
                                    )
                              )
                        )
                  )
            )
      );
      root.then(
         Commands.literal("requestcompany")
            .then(
               Commands.argument("company", StringArgumentType.string())
                  .then(
                     Commands.argument("player", EntityArgument.player())
                        .then(
                           Commands.argument("amount", DoubleArgumentType.doubleArg(0.01))
                              .then(
                                 Commands.argument("interval", StringArgumentType.word())
                                    .then(
                                       Commands.argument("reason", StringArgumentType.greedyString())
                                          .executes(
                                             c -> {
                                                ServerPlayer issuer = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                                ServerPlayer target = EntityArgument.getPlayer(c, "player");
                                                String company = StringArgumentType.getString(c, "company");
                                                String id = MoneyState.INSTANCE
                                                   .requestCompanyMandate(
                                                      issuer.getUUID(),
                                                      company,
                                                      target.getUUID(),
                                                      amount(c),
                                                      StringArgumentType.getString(c, "interval"),
                                                      StringArgumentType.getString(c, "reason")
                                                   );
                                                boolean ok = id != null;
                                                msg(
                                                   issuer,
                                                   ok,
                                                   ok ? "§aDirect debit request created for §f" + target.getName().getString() + "§a: §f" + id : "",
                                                   "§cCould not create direct debit request. Check company permissions and default account."
                                                );
                                                if (ok) {
                                                   target.displayClientMessage(
                                                      Component.literal(
                                                         "§eDirect debit request §f"
                                                            + id
                                                            + "§e from §f"
                                                            + company
                                                            + "§e. Use §a/directdebit accept "
                                                            + id
                                                            + " §eor §a/directdebit accept "
                                                            + id
                                                            + " <account>§e."
                                                      ),
                                                      false
                                                   );
                                                }

                                                return ok ? 1 : 0;
                                             }
                                          )
                                    )
                              )
                        )
                  )
            )
      );
      root.then(
         Commands.literal("requestpos")
            .then(
               Commands.argument("player", EntityArgument.player())
                  .then(
                     Commands.argument("amount", DoubleArgumentType.doubleArg(0.01))
                        .then(
                           Commands.argument("interval", StringArgumentType.word())
                              .then(
                                 Commands.argument("reason", StringArgumentType.greedyString())
                                    .executes(
                                       c -> {
                                          ServerPlayer issuer = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                          ServerPlayer target = EntityArgument.getPlayer(c, "player");
                                          String id = MoneyState.INSTANCE
                                             .requestCompanyMandateFromNearestPos(
                                                ((CommandSourceStack)c.getSource()).getLevel(),
                                                issuer.blockPosition(),
                                                issuer.getUUID(),
                                                target.getUUID(),
                                                amount(c),
                                                StringArgumentType.getString(c, "interval"),
                                                StringArgumentType.getString(c, "reason")
                                             );
                                          boolean ok = id != null;
                                          msg(
                                             issuer,
                                             ok,
                                             ok ? "§aDirect debit request created for §f" + target.getName().getString() + "§a: §f" + id : "",
                                             "§cCould not infer company from nearby linked POS. Use /directdebit request <player> <amount> <interval> <company name> <reason> instead."
                                          );
                                          if (ok) {
                                             target.displayClientMessage(
                                                Component.literal(
                                                   "§eDirect debit request §f"
                                                      + id
                                                      + "§e. Use §a/directdebit accept "
                                                      + id
                                                      + " §eor §a/directdebit accept "
                                                      + id
                                                      + " <account>§e."
                                                ),
                                                false
                                             );
                                          }

                                          return ok ? 1 : 0;
                                       }
                                    )
                              )
                        )
                  )
            )
      );
      root.then(
         Commands.literal("requestlegacy")
            .then(
               Commands.argument("company", StringArgumentType.string())
                  .then(
                     Commands.argument("payerAccount", StringArgumentType.word())
                        .then(
                           Commands.argument("toAccount", StringArgumentType.word())
                              .then(
                                 Commands.argument("amount", DoubleArgumentType.doubleArg(0.01))
                                    .then(
                                       Commands.argument("interval", StringArgumentType.word())
                                          .then(
                                             Commands.argument("reason", StringArgumentType.greedyString())
                                                .executes(
                                                   c -> {
                                                      ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                                      String id = MoneyState.INSTANCE
                                                         .requestMandate(
                                                            p.getUUID(),
                                                            StringArgumentType.getString(c, "company"),
                                                            StringArgumentType.getString(c, "payerAccount"),
                                                            StringArgumentType.getString(c, "toAccount"),
                                                            amount(c),
                                                            StringArgumentType.getString(c, "interval"),
                                                            StringArgumentType.getString(c, "reason")
                                                         );
                                                      boolean ok = id != null;
                                                      msg(
                                                         p, ok, ok ? "§aDirect debit request created: §f" + id : "", "§cCould not create direct debit request."
                                                      );
                                                      return ok ? 1 : 0;
                                                   }
                                                )
                                          )
                                    )
                              )
                        )
                  )
            )
      );
      root.then(
         Commands.literal("accept")
            .then(
               ((RequiredArgumentBuilder)Commands.argument("requestId", StringArgumentType.word()).executes(c -> {
                     ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                     boolean ok = MoneyState.INSTANCE.acceptMandate(p.getUUID(), StringArgumentType.getString(c, "requestId"));
                     msg(p, ok, "§aDirect debit mandate accepted.", "§cCould not accept mandate request.");
                     return ok ? 1 : 0;
                  }))
                  .then(
                     Commands.argument("account", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::accounts)
                        .executes(
                           c -> {
                              ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                              boolean ok = MoneyState.INSTANCE
                                 .acceptMandate(p.getUUID(), StringArgumentType.getString(c, "requestId"), StringArgumentType.getString(c, "account"));
                              msg(p, ok, "§aDirect debit mandate accepted.", "§cCould not accept mandate request.");
                              return ok ? 1 : 0;
                           }
                        )
                  )
            )
      );
      root.then(Commands.literal("decline").then(Commands.argument("requestId", StringArgumentType.word()).executes(c -> {
         ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
         boolean ok = MoneyState.INSTANCE.declineMandate(p.getUUID(), StringArgumentType.getString(c, "requestId"));
         msg(p, ok, "§eDirect debit request declined.", "§cCould not decline mandate request.");
         return ok ? 1 : 0;
      })));
      root.then(Commands.literal("cancel").then(Commands.argument("mandateId", StringArgumentType.word()).executes(c -> {
         ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
         boolean ok = MoneyState.INSTANCE.cancelMandate(p.getUUID(), StringArgumentType.getString(c, "mandateId"));
         msg(p, ok, "§eDirect debit mandate cancelled.", "§cCould not cancel mandate.");
         return ok ? 1 : 0;
      })));
      root.then(Commands.literal("run").then(Commands.argument("mandateId", StringArgumentType.word()).executes(c -> {
         ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
         boolean ok = MoneyState.INSTANCE.runMandate(p.getUUID(), StringArgumentType.getString(c, "mandateId"));
         msg(p, ok, "§aDirect debit executed.", "§cDirect debit failed.");
         return ok ? 1 : 0;
      })));
      root.then(Commands.literal("rundue").executes(c -> {
         ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
         int n = MoneyState.INSTANCE.runDueMandates();
         p.displayClientMessage(Component.literal("§aDue direct debits run: §f" + n), false);
         return n;
      }));
      root.then(Commands.literal("list").executes(c -> {
         ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();

         for (String line : MoneyState.INSTANCE.mandateList(p.getUUID())) {
            p.displayClientMessage(Component.literal(line), false);
         }

         return 1;
      }));
      d.register(root);
   }

   private static void registerReceiptsAndRefunds(CommandDispatcher<CommandSourceStack> d) {
      d.register((LiteralArgumentBuilder)Commands.literal("receipts").executes(c -> {
         ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();

         for (String line : MoneyState.INSTANCE.receiptsFor(p.getUUID(), "MINE")) {
            p.displayClientMessage(Component.literal(line), false);
         }

         return 1;
      }));
      d.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("receipt").executes(c -> {
         ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
         String id = MoneyState.INSTANCE.lastReceiptIdFor(p.getUUID());
         if (id == null) {
            p.displayClientMessage(Component.literal("§cNo accessible receipt found."), false);
            return 0;
         } else {
            p.displayClientMessage(Component.literal(MoneyState.INSTANCE.receiptText(p.getUUID(), id)), false);
            return 1;
         }
      })).then(Commands.literal("print").executes(c -> {
         ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
         String id = MoneyState.INSTANCE.lastReceiptIdFor(p.getUUID());
         if (id == null) {
            p.displayClientMessage(Component.literal("§cNo accessible receipt found."), false);
            return 0;
         }

         ItemStack book = MoneyState.INSTANCE.physicalReceipt(p.getUUID(), id, false);
         if (book != null && !book.isEmpty()) {
            if (!p.getInventory().add(book)) {
               p.drop(book, false);
            }

            p.displayClientMessage(Component.literal("§aPhysical receipt printed: §f" + id), false);
            return 1;
         } else {
            p.displayClientMessage(Component.literal("§cCould not print receipt."), false);
            return 0;
         }
      }))).then(((RequiredArgumentBuilder)Commands.argument("id", StringArgumentType.word()).executes(c -> {
         ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
         p.displayClientMessage(Component.literal(MoneyState.INSTANCE.receiptText(p.getUUID(), StringArgumentType.getString(c, "id"))), false);
         return 1;
      })).then(Commands.literal("print").executes(c -> {
         ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
         ItemStack book = MoneyState.INSTANCE.physicalReceipt(p.getUUID(), StringArgumentType.getString(c, "id"), false);
         if (book != null && !book.isEmpty()) {
            if (!p.getInventory().add(book)) {
               p.drop(book, false);
            }

            p.displayClientMessage(Component.literal("§aPhysical receipt printed."), false);
            return 1;
         } else {
            p.displayClientMessage(Component.literal("§cCould not print receipt."), false);
            return 0;
         }
      }))));
      d.register(
         (LiteralArgumentBuilder)Commands.literal("refund")
            .then(((RequiredArgumentBuilder)Commands.argument("receiptId", StringArgumentType.word()).executes(c -> {
               ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
               String id = StringArgumentType.getString(c, "receiptId");
               MoneyState.Receipt r = MoneyState.INSTANCE.receipts.get(id);
               long amt = r == null ? 0L : r.total - r.refunded;
               boolean ok = MoneyState.INSTANCE.refund(p.getUUID(), id, amt);
               msg(p, ok, "§aRefund issued.", "§cRefund failed.");
               return ok ? 1 : 0;
            })).then(Commands.argument("amount", DoubleArgumentType.doubleArg(0.01)).executes(c -> {
               ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
               boolean ok = MoneyState.INSTANCE.refund(p.getUUID(), StringArgumentType.getString(c, "receiptId"), amount(c));
               msg(p, ok, "§aPartial refund issued.", "§cRefund failed.");
               return ok ? 1 : 0;
            })))
      );
      d.register(
         (LiteralArgumentBuilder)Commands.literal("card")
            .then(
               Commands.literal("limit")
                  .then(
                     Commands.argument("card", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::cards)
                        .then(
                           Commands.argument("type", StringArgumentType.word())
                              .then(
                                 Commands.argument("limit", DoubleArgumentType.doubleArg(0.0))
                                    .executes(
                                       c -> {
                                          ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                          boolean ok = MoneyState.INSTANCE
                                             .setCardLimit(
                                                p.getUUID(), StringArgumentType.getString(c, "card"), StringArgumentType.getString(c, "type"), limit(c)
                                             );
                                          msg(p, ok, "§aCard limit updated.", "§cCould not update card limit. Type must be tap or daily.");
                                          return ok ? 1 : 0;
                                       }
                                    )
                              )
                        )
                  )
            )
      );
   }

   private static void registerRegistry(CommandDispatcher<CommandSourceStack> d) {
      d.register(
         (LiteralArgumentBuilder)Commands.literal("registry")
            .then(Commands.literal("authorize").then(Commands.argument("player", EntityArgument.player()).executes(c -> {
               ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
               if (!isAdmin((CommandSourceStack)c.getSource(), p)) {
                  p.displayClientMessage(Component.literal("§cOnly admins can authorize registry officials."), false);
                  return 0;
               } else {
                  boolean ok = MoneyState.INSTANCE.authorizeRegistryOfficial(p.getUUID(), EntityArgument.getPlayer(c, "player").getUUID());
                  msg(p, ok, "§aRegistry official authorized.", "§cCould not authorize registry official.");
                  return ok ? 1 : 0;
               }
            })))
      );
   }

   private static int createAccountForOwnerRefCommand(CommandContext<CommandSourceStack> c, String ownerRef, String type) throws CommandSyntaxException {
      ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
      MoneyState.Account a = MoneyState.INSTANCE.createAccountForOwnerRef(StringArgumentType.getString(c, "bank"), p.getUUID(), ownerRef, type);
      if (a == null) {
         p.displayClientMessage(
            Component.literal(
               "§cCould not create account. Use either §f/account create-for <bank> institution:<id> <type> §cor §f/account create-for <bank> institution <id> <type>§c. Owner must exist and you need bank account-opening permission."
            ),
            false
         );
         return 0;
      } else {
         p.displayClientMessage(
            Component.literal("§aInstitutional account created: §f" + a.id + " §7Owner: §f" + MoneyState.INSTANCE.ownerDisplayForRef(a.owner)), false
         );
         return 1;
      }
   }

   private static CompletableFuture<Suggestions> suggestJurisdictions(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder) {
      ViceJurisdictionService.codes().forEach(builder::suggest);
      return builder.buildFuture();
   }

   private record CompanyAndReason(String company, String reason) {
   }
}
