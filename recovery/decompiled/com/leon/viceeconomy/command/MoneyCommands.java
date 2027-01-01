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
import net.minecraft.class_1799;
import net.minecraft.class_2168;
import net.minecraft.class_2170;
import net.minecraft.class_2186;
import net.minecraft.class_2561;
import net.minecraft.class_3222;

public class MoneyCommands {
   public static void register(CommandDispatcher<class_2168> d) {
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

   private static void msg(class_3222 p, boolean ok, String yes, String no) {
      p.method_7353(class_2561.method_43470(ok ? yes : no), false);
   }

   private static long amount(CommandContext<class_2168> c) {
      return MoneyState.toMinor(DoubleArgumentType.getDouble(c, "amount"));
   }

   private static long limit(CommandContext<class_2168> c) {
      return MoneyState.toMinor(DoubleArgumentType.getDouble(c, "limit"));
   }

   private static Boolean tryChestShopPayment(class_3222 p, class_2168 source) {
      try {
         Class<?> cls = Class.forName("com.leon.viceshops.ChestShopAddonMod");
         if (cls.getMethod("hasPendingChestPurchase", UUID.class).invoke(null, p.method_5667()) instanceof Boolean b && b) {
            return cls.getMethod("confirmPendingFor", class_3222.class, class_2168.class).invoke(null, p, source) instanceof Boolean ok ? ok : Boolean.FALSE;
         } else {
            return null;
         }
      } catch (ClassNotFoundException e) {
         return null;
      } catch (Throwable t) {
         p.method_7353(class_2561.method_43470("§cChest shop payment failed: " + t.getClass().getSimpleName()), false);
         return Boolean.FALSE;
      }
   }

   private static Boolean tryDeclineChestShopPayment(class_3222 p) {
      try {
         Class<?> cls = Class.forName("com.leon.viceshops.ChestShopAddonMod");
         if (cls.getMethod("hasPendingChestPurchase", UUID.class).invoke(null, p.method_5667()) instanceof Boolean b && b) {
            return cls.getMethod("declinePendingFor", UUID.class).invoke(null, p.method_5667()) instanceof Boolean ok ? ok : Boolean.FALSE;
         } else {
            return null;
         }
      } catch (ClassNotFoundException e) {
         return null;
      } catch (Throwable t) {
         p.method_7353(class_2561.method_43470("§cChest shop decline failed: " + t.getClass().getSimpleName()), false);
         return Boolean.FALSE;
      }
   }

   private static boolean isAdmin(class_2168 source, class_3222 p) {
      return ViceGameplayAuthorityService.canRun(source, "economy_authority", "bank_officer", "banking", "treasury_owner", "business_registry");
   }

   private static void registerCurrency(CommandDispatcher<class_2168> d) {
      d.register(
         (LiteralArgumentBuilder)class_2170.method_9247("currency")
            .then(
               class_2170.method_9247("create")
                  .then(
                     class_2170.method_9244("code", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::currencies)
                        .then(
                           class_2170.method_9244("symbol", StringArgumentType.string())
                              .then(
                                 class_2170.method_9244("color", StringArgumentType.word())
                                    .then(
                                       class_2170.method_9244("name", StringArgumentType.greedyString())
                                          .executes(
                                             c -> {
                                                class_3222 p = ((class_2168)c.getSource()).method_9207();
                                                if (!isAdmin((class_2168)c.getSource(), p)) {
                                                   p.method_7353(class_2561.method_43470("§cOnly admins can create currencies."), false);
                                                   return 0;
                                                } else {
                                                   boolean ok = MoneyState.INSTANCE
                                                      .createCurrency(
                                                         StringArgumentType.getString(c, "code"),
                                                         StringArgumentType.getString(c, "name"),
                                                         StringArgumentType.getString(c, "symbol"),
                                                         StringArgumentType.getString(c, "color"),
                                                         p.method_5667()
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
         (LiteralArgumentBuilder)class_2170.method_9247("currency")
            .then(
               class_2170.method_9247("print")
                  .then(
                     class_2170.method_9244("code", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::currencies)
                        .then(class_2170.method_9244("amount", DoubleArgumentType.doubleArg(0.01)).executes(c -> {
                           class_3222 p = ((class_2168)c.getSource()).method_9207();
                           if (!isAdmin((class_2168)c.getSource(), p)) {
                              p.method_7353(class_2561.method_43470("§cOnly admins can print currency."), false);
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
         (LiteralArgumentBuilder)class_2170.method_9247("currency")
            .then(
               class_2170.method_9247("rate")
                  .then(
                     class_2170.method_9244("from", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::currencies)
                        .then(
                           class_2170.method_9244("to", StringArgumentType.word())
                              .suggests(ViceSuggestionApi::currencies)
                              .then(
                                 class_2170.method_9244("rate", DoubleArgumentType.doubleArg(1.0E-4))
                                    .executes(
                                       c -> {
                                          class_3222 p = ((class_2168)c.getSource()).method_9207();
                                          if (!isAdmin((class_2168)c.getSource(), p)) {
                                             p.method_7353(class_2561.method_43470("§cOnly admins can set currency rates."), false);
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
         (LiteralArgumentBuilder)class_2170.method_9247("currency")
            .then(
               class_2170.method_9247("info")
                  .then(
                     class_2170.method_9244("code", StringArgumentType.string())
                        .executes(
                           c -> {
                              ((class_2168)c.getSource())
                                 .method_9226(() -> class_2561.method_43470(MoneyState.INSTANCE.currencyInfo(StringArgumentType.getString(c, "code"))), false);
                              return 1;
                           }
                        )
                  )
            )
      );
      d.register(
         (LiteralArgumentBuilder)class_2170.method_9247("currency")
            .then(class_2170.method_9247("resolve").then(class_2170.method_9244("input", StringArgumentType.greedyString()).executes(c -> {
               MoneyState.CurrencyResolver.Result r = MoneyState.CurrencyResolver.resolve(StringArgumentType.getString(c, "input"));
               ((class_2168)c.getSource())
                  .method_9226(() -> class_2561.method_43470(r.ok() ? "§aCurrency resolves to §f" + r.code() : "§c" + r.message()), false);
               return r.ok() ? 1 : 0;
            })))
      );
   }

   private static void registerMoney(CommandDispatcher<class_2168> d) {
      d.register(
         (LiteralArgumentBuilder)class_2170.method_9247("money")
            .then(
               class_2170.method_9247("add")
                  .then(
                     class_2170.method_9244("account", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::accounts)
                        .then(class_2170.method_9244("amount", DoubleArgumentType.doubleArg(0.01)).executes(c -> {
                           class_3222 p = ((class_2168)c.getSource()).method_9207();
                           if (!isAdmin((class_2168)c.getSource(), p)) {
                              p.method_7353(class_2561.method_43470("§cOnly admins can add money."), false);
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
         (LiteralArgumentBuilder)class_2170.method_9247("money")
            .then(
               class_2170.method_9247("take")
                  .then(
                     class_2170.method_9244("account", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::accounts)
                        .then(class_2170.method_9244("amount", DoubleArgumentType.doubleArg(0.01)).executes(c -> {
                           class_3222 p = ((class_2168)c.getSource()).method_9207();
                           if (!isAdmin((class_2168)c.getSource(), p)) {
                              p.method_7353(class_2561.method_43470("§cOnly admins can remove money."), false);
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

   private static void registerCash(CommandDispatcher<class_2168> d) {
      d.register(
         (LiteralArgumentBuilder)class_2170.method_9247("cash")
            .then(
               class_2170.method_9247("give")
                  .then(
                     class_2170.method_9244("currency", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::currencies)
                        .then(class_2170.method_9244("amount", DoubleArgumentType.doubleArg(0.01)).executes(c -> {
                           class_3222 p = ((class_2168)c.getSource()).method_9207();
                           if (!isAdmin((class_2168)c.getSource(), p)) {
                              p.method_7353(class_2561.method_43470("§cOnly admins can create cash directly."), false);
                              return 0;
                           }

                           MoneyState.Currency cur = MoneyState.INSTANCE.currencies.get(StringArgumentType.getString(c, "currency").toUpperCase());
                           if (cur == null) {
                              p.method_7353(class_2561.method_43470("§cUnknown currency."), false);
                              return 0;
                           }

                           for (class_1799 st : CashItem.createDenominated(cur.code, Math.round(DoubleArgumentType.getDouble(c, "amount")), cur.color)) {
                              p.method_31548().method_7394(st);
                           }

                           p.method_7353(class_2561.method_43470("§aCreated cash notes/coins."), false);
                           return 1;
                        }))
                  )
            )
      );
   }

   private static void registerBank(CommandDispatcher<class_2168> d) {
      LiteralArgumentBuilder<class_2168> bankRoot = class_2170.method_9247("bank");
      bankRoot.then(
         ((LiteralArgumentBuilder)class_2170.method_9247("create")
               .then(
                  class_2170.method_9244("name", StringArgumentType.string())
                     .then(
                        ((RequiredArgumentBuilder)class_2170.method_9244("jurisdictionCode", StringArgumentType.word())
                              .suggests(MoneyCommands::suggestJurisdictions)
                              .executes(c -> {
                                 class_3222 p = ((class_2168)c.getSource()).method_9207();
                                 if (!isAdmin((class_2168)c.getSource(), p)) {
                                    p.method_7353(class_2561.method_43470("§cOnly admins can create banks."), false);
                                    return 0;
                                 } else {
                                    String code = StringArgumentType.getString(c, "jurisdictionCode");
                                    if (ViceJurisdictionService.findStateByCode(code) == null) {
                                       p.method_7353(class_2561.method_43470(ViceJurisdictionService.unknownCodeMessage(code)), false);
                                       return 0;
                                    } else {
                                       boolean ok = MoneyState.INSTANCE
                                          .createBankInJurisdiction(StringArgumentType.getString(c, "name"), code, p.method_5667());
                                       msg(p, ok, "§aBank created as a Core institution in §f" + code.toUpperCase(), "§cCould not create bank.");
                                       return ok ? 1 : 0;
                                    }
                                 }
                              }))
                           .then(
                              class_2170.method_9244("bankCode", StringArgumentType.word())
                                 .executes(
                                    c -> {
                                       class_3222 p = ((class_2168)c.getSource()).method_9207();
                                       if (!isAdmin((class_2168)c.getSource(), p)) {
                                          p.method_7353(class_2561.method_43470("§cOnly admins can create banks."), false);
                                          return 0;
                                       } else {
                                          String code = StringArgumentType.getString(c, "jurisdictionCode");
                                          if (ViceJurisdictionService.findStateByCode(code) == null) {
                                             p.method_7353(class_2561.method_43470(ViceJurisdictionService.unknownCodeMessage(code)), false);
                                             return 0;
                                          } else {
                                             boolean ok = MoneyState.INSTANCE
                                                .createBankInJurisdiction(
                                                   StringArgumentType.getString(c, "name"), code, StringArgumentType.getString(c, "bankCode"), p.method_5667()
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
               class_2170.method_9247("legacy")
                  .then(
                     class_2170.method_9244("owner", class_2186.method_9305())
                        .then(
                           class_2170.method_9244("currency", StringArgumentType.word())
                              .suggests(ViceSuggestionApi::currencies)
                              .then(
                                 class_2170.method_9244("country", StringArgumentType.word())
                                    .suggests(MoneyCommands::suggestJurisdictions)
                                    .then(
                                       class_2170.method_9244("bankCode", StringArgumentType.word())
                                          .then(
                                             class_2170.method_9244("name", StringArgumentType.greedyString())
                                                .executes(
                                                   c -> {
                                                      class_3222 p = ((class_2168)c.getSource()).method_9207();
                                                      if (!isAdmin((class_2168)c.getSource(), p)) {
                                                         p.method_7353(class_2561.method_43470("§cOnly admins can create banks."), false);
                                                         return 0;
                                                      } else {
                                                         class_3222 owner = class_2186.method_9315(c, "owner");
                                                         boolean ok = MoneyState.INSTANCE
                                                            .createBank(
                                                               StringArgumentType.getString(c, "name"),
                                                               StringArgumentType.getString(c, "currency"),
                                                               StringArgumentType.getString(c, "country"),
                                                               StringArgumentType.getString(c, "bankCode"),
                                                               owner.method_5667()
                                                            );
                                                         msg(
                                                            p,
                                                            ok,
                                                            "§aBank created for §f" + owner.method_5477().getString() + "§a with treasury account.",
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
         class_2170.method_9247("authorize")
            .then(
               class_2170.method_9244("bank", StringArgumentType.word())
                  .suggests(ViceSuggestionApi::banks)
                  .then(
                     class_2170.method_9244("player", class_2186.method_9305())
                        .then(
                           class_2170.method_9244("role", StringArgumentType.word())
                              .executes(
                                 c -> {
                                    class_3222 p = ((class_2168)c.getSource()).method_9207();
                                    boolean ok = MoneyState.INSTANCE
                                       .authorizeBank(
                                          StringArgumentType.getString(c, "bank"),
                                          p.method_5667(),
                                          class_2186.method_9315(c, "player").method_5667(),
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
         class_2170.method_9247("revoke")
            .then(
               class_2170.method_9244("bank", StringArgumentType.word())
                  .suggests(ViceSuggestionApi::banks)
                  .then(
                     class_2170.method_9244("player", class_2186.method_9305())
                        .executes(
                           c -> {
                              class_3222 p = ((class_2168)c.getSource()).method_9207();
                              boolean ok = MoneyState.INSTANCE
                                 .revokeBank(StringArgumentType.getString(c, "bank"), p.method_5667(), class_2186.method_9315(c, "player").method_5667());
                              msg(p, ok, "§aBank employee revoked.", "§cOnly bank owner can revoke employees.");
                              return ok ? 1 : 0;
                           }
                        )
                  )
            )
      );
      bankRoot.then(
         class_2170.method_9247("employees").then(class_2170.method_9244("bank", StringArgumentType.word()).suggests(ViceSuggestionApi::banks).executes(c -> {
            class_3222 p = ((class_2168)c.getSource()).method_9207();

            for (String line : MoneyState.INSTANCE.bankEmployees(StringArgumentType.getString(c, "bank"))) {
               p.method_7353(class_2561.method_43470(line), false);
            }

            return 1;
         }))
      );
      bankRoot.then(
         class_2170.method_9247("info").then(class_2170.method_9244("bank", StringArgumentType.word()).suggests(ViceSuggestionApi::banks).executes(c -> {
            ((class_2168)c.getSource())
               .method_9226(() -> class_2561.method_43470(MoneyState.INSTANCE.bankInfo(StringArgumentType.getString(c, "bank"))), false);
            return 1;
         }))
      );
      bankRoot.then(
         class_2170.method_9247("list")
            .executes(
               c -> {
                  String banks = String.join(
                     ", ",
                     ViceCapabilityService.withCapability("bank")
                        .stream()
                        .map(i -> i.displayName + " [" + i.metadata.getOrDefault("jurisdictionCode", "?") + "]")
                        .toList()
                  );
                  ((class_2168)c.getSource()).method_9226(() -> class_2561.method_43470("Banks: " + (banks.isBlank() ? "(none)" : banks)), false);
                  return 1;
               }
            )
      );
      d.register(bankRoot);
   }

   private static void registerAccount(CommandDispatcher<class_2168> d) {
      d.register(
         (LiteralArgumentBuilder)class_2170.method_9247("account")
            .then(
               class_2170.method_9247("create")
                  .then(
                     class_2170.method_9244("bank", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::banks)
                        .then(
                           class_2170.method_9244("player", class_2186.method_9305())
                              .then(
                                 class_2170.method_9244("type", StringArgumentType.word())
                                    .executes(
                                       c -> {
                                          class_3222 p = ((class_2168)c.getSource()).method_9207();
                                          MoneyState.Account a = MoneyState.INSTANCE
                                             .createAccount(
                                                StringArgumentType.getString(c, "bank"),
                                                p.method_5667(),
                                                class_2186.method_9315(c, "player").method_5667(),
                                                StringArgumentType.getString(c, "type")
                                             );
                                          if (a == null) {
                                             p.method_7353(class_2561.method_43470("§cCould not create account."), false);
                                             return 0;
                                          } else {
                                             p.method_7353(class_2561.method_43470("§aAccount created: §f" + a.id), false);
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
         (LiteralArgumentBuilder)class_2170.method_9247("account")
            .then(
               class_2170.method_9247("create-for")
                  .then(
                     ((RequiredArgumentBuilder)((RequiredArgumentBuilder)((RequiredArgumentBuilder)((RequiredArgumentBuilder)class_2170.method_9244(
                                       "bank", StringArgumentType.word()
                                    )
                                    .suggests(ViceSuggestionApi::banks)
                                    .then(
                                       class_2170.method_9244("ownerRef", StringArgumentType.string())
                                          .then(
                                             class_2170.method_9244("type", StringArgumentType.word())
                                                .executes(
                                                   c -> createAccountForOwnerRefCommand(
                                                      c, StringArgumentType.getString(c, "ownerRef"), StringArgumentType.getString(c, "type")
                                                   )
                                                )
                                          )
                                    ))
                                 .then(
                                    class_2170.method_9247("player")
                                       .then(
                                          class_2170.method_9244("ownerId", StringArgumentType.word())
                                             .suggests(ViceSuggestionApi::allRefs)
                                             .then(
                                                class_2170.method_9244("type", StringArgumentType.word())
                                                   .executes(
                                                      c -> createAccountForOwnerRefCommand(
                                                         c, "player:" + StringArgumentType.getString(c, "ownerId"), StringArgumentType.getString(c, "type")
                                                      )
                                                   )
                                             )
                                       )
                                 ))
                              .then(
                                 class_2170.method_9247("company")
                                    .then(
                                       class_2170.method_9244("ownerId", StringArgumentType.word())
                                          .suggests(ViceSuggestionApi::allRefs)
                                          .then(
                                             class_2170.method_9244("type", StringArgumentType.word())
                                                .executes(
                                                   c -> createAccountForOwnerRefCommand(
                                                      c, "company:" + StringArgumentType.getString(c, "ownerId"), StringArgumentType.getString(c, "type")
                                                   )
                                                )
                                          )
                                    )
                              ))
                           .then(
                              class_2170.method_9247("institution")
                                 .then(
                                    class_2170.method_9244("ownerId", StringArgumentType.word())
                                       .suggests(ViceSuggestionApi::allRefs)
                                       .then(
                                          class_2170.method_9244("type", StringArgumentType.word())
                                             .executes(
                                                c -> createAccountForOwnerRefCommand(
                                                   c, "institution:" + StringArgumentType.getString(c, "ownerId"), StringArgumentType.getString(c, "type")
                                                )
                                             )
                                       )
                                 )
                           ))
                        .then(
                           class_2170.method_9247("authority")
                              .then(
                                 class_2170.method_9244("ownerId", StringArgumentType.word())
                                    .suggests(ViceSuggestionApi::allRefs)
                                    .then(
                                       class_2170.method_9244("type", StringArgumentType.word())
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
         (LiteralArgumentBuilder)class_2170.method_9247("account")
            .then(
               ((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247("list")
                        .executes(
                           c -> {
                              class_3222 p = ((class_2168)c.getSource()).method_9207();

                              for (MoneyState.Account a : MoneyState.INSTANCE.playerAccounts(p.method_5667())) {
                                 p.method_7353(
                                    class_2561.method_43470(
                                       "§b" + a.id + " §7" + a.bank + " §f" + MoneyState.formatAmount(a.balance, a.currency) + " §8" + a.type
                                    ),
                                    false
                                 );
                              }

                              return 1;
                           }
                        ))
                     .then(class_2170.method_9247("mine").executes(c -> {
                        class_3222 p = ((class_2168)c.getSource()).method_9207();

                        for (String line : MoneyState.INSTANCE.accountAliasList(p.method_5667())) {
                           p.method_7353(class_2561.method_43470(line), false);
                        }

                        return 1;
                     })))
                  .then(
                     class_2170.method_9247("company")
                        .then(class_2170.method_9244("company", StringArgumentType.greedyString()).suggests(ViceSuggestionApi::companies).executes(c -> {
                           for (String line : MoneyState.INSTANCE.companyAccountList(StringArgumentType.getString(c, "company"))) {
                              ((class_2168)c.getSource()).method_9226(() -> class_2561.method_43470(line), false);
                           }

                           return 1;
                        }))
                  )
            )
      );
      d.register(
         (LiteralArgumentBuilder)class_2170.method_9247("account")
            .then(
               ((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247("alias")
                        .then(
                           class_2170.method_9247("set")
                              .then(
                                 class_2170.method_9244("account", StringArgumentType.word())
                                    .suggests(ViceSuggestionApi::accounts)
                                    .then(
                                       class_2170.method_9244("alias", StringArgumentType.greedyString())
                                          .executes(
                                             c -> {
                                                class_3222 p = ((class_2168)c.getSource()).method_9207();
                                                boolean ok = MoneyState.INSTANCE
                                                   .setAccountAlias(
                                                      p.method_5667(), StringArgumentType.getString(c, "account"), StringArgumentType.getString(c, "alias")
                                                   );
                                                msg(p, ok, "§aAccount alias saved.", "§cCould not set alias.");
                                                return ok ? 1 : 0;
                                             }
                                          )
                                    )
                              )
                        ))
                     .then(class_2170.method_9247("remove").then(class_2170.method_9244("alias", StringArgumentType.greedyString()).executes(c -> {
                        class_3222 p = ((class_2168)c.getSource()).method_9207();
                        String alias = StringArgumentType.getString(c, "alias");
                        boolean ok = MoneyState.INSTANCE.removeAccountAliasByAlias(p.method_5667(), alias);
                        if (!ok) {
                           ok = MoneyState.INSTANCE.setAccountAlias(p.method_5667(), alias, "");
                        }

                        msg(p, ok, "§aAccount alias removed.", "§cCould not remove alias. Use either the alias text or account number.");
                        return ok ? 1 : 0;
                     }))))
                  .then(class_2170.method_9247("list").executes(c -> {
                     class_3222 p = ((class_2168)c.getSource()).method_9207();

                     for (String line : MoneyState.INSTANCE.accountAliasList(p.method_5667())) {
                        p.method_7353(class_2561.method_43470(line), false);
                     }

                     return 1;
                  }))
            )
      );
      d.register(
         (LiteralArgumentBuilder)class_2170.method_9247("account")
            .then(
               class_2170.method_9247("info")
                  .then(
                     class_2170.method_9244("account", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::accounts)
                        .executes(
                           c -> {
                              ((class_2168)c.getSource())
                                 .method_9226(
                                    () -> class_2561.method_43470(MoneyState.INSTANCE.accountPublicInfo(StringArgumentType.getString(c, "account"))), false
                                 );
                              return 1;
                           }
                        )
                  )
            )
      );
      d.register(
         (LiteralArgumentBuilder)class_2170.method_9247("account")
            .then(
               class_2170.method_9247("history")
                  .then(class_2170.method_9244("account", StringArgumentType.word()).suggests(ViceSuggestionApi::accounts).executes(c -> {
                     class_3222 p = ((class_2168)c.getSource()).method_9207();

                     for (String line : MoneyState.INSTANCE.accountHistory(StringArgumentType.getString(c, "account"), p.method_5667())) {
                        p.method_7353(class_2561.method_43470(line), false);
                     }

                     return 1;
                  }))
            )
      );
      d.register(
         (LiteralArgumentBuilder)class_2170.method_9247("account")
            .then(
               class_2170.method_9247("insight")
                  .then(class_2170.method_9244("account", StringArgumentType.word()).suggests(ViceSuggestionApi::accounts).executes(c -> {
                     class_3222 p = ((class_2168)c.getSource()).method_9207();

                     for (String line : MoneyState.INSTANCE.accountInsight(StringArgumentType.getString(c, "account"), p.method_5667())) {
                        p.method_7353(class_2561.method_43470(line), false);
                     }

                     return 1;
                  }))
            )
      );
      LiteralArgumentBuilder<class_2168> accountBusiness = class_2170.method_9247("account");
      accountBusiness.then(
         class_2170.method_9247("business")
            .then(
               class_2170.method_9244("bank", StringArgumentType.word())
                  .suggests(ViceSuggestionApi::banks)
                  .then(
                     class_2170.method_9244("company", StringArgumentType.greedyString())
                        .suggests(ViceSuggestionApi::companies)
                        .executes(
                           c -> {
                              class_3222 p = ((class_2168)c.getSource()).method_9207();
                              MoneyState.Account a = MoneyState.INSTANCE
                                 .createBusinessAccount(StringArgumentType.getString(c, "company"), StringArgumentType.getString(c, "bank"), p.method_5667());
                              if (a == null) {
                                 p.method_7353(class_2561.method_43470("§cCould not create business account. You need company account permission."), false);
                                 return 0;
                              } else {
                                 p.method_7353(class_2561.method_43470("§aBusiness account created: §f" + a.id), false);
                                 return 1;
                              }
                           }
                        )
                  )
            )
      );
      d.register(accountBusiness);
   }

   private static void registerCard(CommandDispatcher<class_2168> d) {
      d.register(
         (LiteralArgumentBuilder)class_2170.method_9247("card")
            .then(
               class_2170.method_9247("issue")
                  .then(
                     class_2170.method_9244("bank", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::banks)
                        .then(
                           class_2170.method_9244("player", class_2186.method_9305())
                              .then(
                                 class_2170.method_9244("account", StringArgumentType.word())
                                    .suggests(ViceSuggestionApi::accounts)
                                    .then(
                                       class_2170.method_9244("type", StringArgumentType.word())
                                          .then(
                                             ((RequiredArgumentBuilder)class_2170.method_9244("color", StringArgumentType.word())
                                                   .executes(c -> issueCardCommand(c, false)))
                                                .then(
                                                   class_2170.method_9244("limit", DoubleArgumentType.doubleArg(0.01))
                                                      .then(
                                                         class_2170.method_9244("interest", DoubleArgumentType.doubleArg(0.0))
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
      d.register((LiteralArgumentBuilder)class_2170.method_9247("card").then(class_2170.method_9247("list").executes(c -> {
         class_3222 p = ((class_2168)c.getSource()).method_9207();

         for (MoneyState.Card card : MoneyState.INSTANCE.playerCards(p.method_5667())) {
            p.method_7353(class_2561.method_43470("§b" + card.id + " §7" + card.bank + " §f" + card.account + " §8" + card.type), false);
         }

         return 1;
      })));
      d.register(
         (LiteralArgumentBuilder)class_2170.method_9247("card")
            .then(
               class_2170.method_9247("express")
                  .then(class_2170.method_9244("card", StringArgumentType.word()).suggests(ViceSuggestionApi::cards).executes(c -> {
                     class_3222 p = ((class_2168)c.getSource()).method_9207();
                     boolean ok = MoneyState.INSTANCE.setExpress(p.method_5667(), StringArgumentType.getString(c, "card"));
                     msg(p, ok, "§aExpress card set.", "§cCould not set express card.");
                     return ok ? 1 : 0;
                  }))
            )
      );
      d.register(
         (LiteralArgumentBuilder)class_2170.method_9247("card")
            .then(
               class_2170.method_9247("freeze")
                  .then(
                     class_2170.method_9244("bank", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::banks)
                        .then(
                           class_2170.method_9244("card", StringArgumentType.word())
                              .suggests(ViceSuggestionApi::cards)
                              .executes(
                                 c -> {
                                    class_3222 p = ((class_2168)c.getSource()).method_9207();
                                    boolean ok = MoneyState.INSTANCE
                                       .freezeCard(StringArgumentType.getString(c, "bank"), p.method_5667(), StringArgumentType.getString(c, "card"), true);
                                    msg(p, ok, "§aCard frozen.", "§cCould not freeze card.");
                                    return ok ? 1 : 0;
                                 }
                              )
                        )
                  )
            )
      );
      d.register(
         (LiteralArgumentBuilder)class_2170.method_9247("card")
            .then(
               class_2170.method_9247("unfreeze")
                  .then(
                     class_2170.method_9244("bank", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::banks)
                        .then(
                           class_2170.method_9244("card", StringArgumentType.word())
                              .suggests(ViceSuggestionApi::cards)
                              .executes(
                                 c -> {
                                    class_3222 p = ((class_2168)c.getSource()).method_9207();
                                    boolean ok = MoneyState.INSTANCE
                                       .freezeCard(StringArgumentType.getString(c, "bank"), p.method_5667(), StringArgumentType.getString(c, "card"), false);
                                    msg(p, ok, "§aCard unfrozen.", "§cCould not unfreeze card.");
                                    return ok ? 1 : 0;
                                 }
                              )
                        )
                  )
            )
      );
   }

   private static int issueCardCommand(CommandContext<class_2168> c, boolean hasCreditTerms) throws CommandSyntaxException {
      class_3222 p = ((class_2168)c.getSource()).method_9207();
      class_3222 target = class_2186.method_9315(c, "player");
      String type = StringArgumentType.getString(c, "type");
      boolean credit = "CREDIT".equalsIgnoreCase(type);
      if (hasCreditTerms && !credit) {
         p.method_7353(class_2561.method_43470("§cLimit and interest are only valid when card type is CREDIT."), false);
         return 0;
      } else if (credit && !hasCreditTerms) {
         p.method_7353(
            class_2561.method_43470(
               "§cCredit cards need a limit and interest. Use §f/card issue <bank> <player> <repaymentAccount> credit <color> <limit> <interest>§c or §f/credit issue§c."
            ),
            false
         );
         return 0;
      } else {
         MoneyState.Card card = MoneyState.INSTANCE
            .issueCard(
               StringArgumentType.getString(c, "bank"),
               p.method_5667(),
               target.method_5667(),
               StringArgumentType.getString(c, "account"),
               "0000",
               StringArgumentType.getString(c, "color"),
               type,
               hasCreditTerms ? limit(c) : -1L,
               hasCreditTerms ? DoubleArgumentType.getDouble(c, "interest") : -1.0
            );
         if (card == null) {
            p.method_7353(
               class_2561.method_43470(
                  credit
                     ? "§cCould not issue credit card. Check bank permission, repayment account ownership, treasury balance/currency setup, limit, and interest."
                     : "§cCould not issue card. Check bank permission and target account."
               ),
               false
            );
            return 0;
         } else {
            target.method_31548().method_7394(CardItem.create(card.id, card.account, card.bank, card.type, card.color));
            p.method_7353(class_2561.method_43470((credit ? "§aCredit card issued: §f" : "§aCard issued: §f") + card.id + " §7(" + card.color + ")"), false);
            return 1;
         }
      }
   }

   private static void registerCredit(CommandDispatcher<class_2168> d) {
      LiteralArgumentBuilder<class_2168> root = class_2170.method_9247("credit");
      root.then(
         class_2170.method_9247("issue")
            .then(
               class_2170.method_9244("bank", StringArgumentType.word())
                  .suggests(ViceSuggestionApi::banks)
                  .then(
                     class_2170.method_9244("player", class_2186.method_9305())
                        .then(
                           class_2170.method_9244("paymentAccount", StringArgumentType.word())
                              .suggests(ViceSuggestionApi::accounts)
                              .then(
                                 class_2170.method_9244("limit", DoubleArgumentType.doubleArg(0.01))
                                    .then(
                                       class_2170.method_9244("interest", DoubleArgumentType.doubleArg(0.0))
                                          .then(
                                             class_2170.method_9244("color", StringArgumentType.word())
                                                .executes(
                                                   c -> {
                                                      class_3222 issuer = ((class_2168)c.getSource()).method_9207();
                                                      class_3222 target = class_2186.method_9315(c, "player");
                                                      MoneyState.Card card = MoneyState.INSTANCE
                                                         .issueCreditCard(
                                                            StringArgumentType.getString(c, "bank"),
                                                            issuer.method_5667(),
                                                            target.method_5667(),
                                                            StringArgumentType.getString(c, "paymentAccount"),
                                                            limit(c),
                                                            DoubleArgumentType.getDouble(c, "interest"),
                                                            StringArgumentType.getString(c, "color")
                                                         );
                                                      if (card == null) {
                                                         issuer.method_7353(
                                                            class_2561.method_43470(
                                                               MoneyState.INSTANCE
                                                                  .explainCreditIssueFailure(
                                                                     StringArgumentType.getString(c, "bank"),
                                                                     issuer.method_5667(),
                                                                     target.method_5667(),
                                                                     StringArgumentType.getString(c, "paymentAccount"),
                                                                     limit(c),
                                                                     DoubleArgumentType.getDouble(c, "interest")
                                                                  )
                                                            ),
                                                            false
                                                         );
                                                         return 0;
                                                      } else {
                                                         target.method_31548()
                                                            .method_7394(CardItem.create(card.id, card.account, card.bank, card.type, card.color));
                                                         issuer.method_7353(class_2561.method_43470("§aCredit card issued: §f" + card.id), false);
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
         class_2170.method_9247("info").then(class_2170.method_9244("card", StringArgumentType.word()).suggests(ViceSuggestionApi::cards).executes(c -> {
            class_3222 p = ((class_2168)c.getSource()).method_9207();
            p.method_7353(class_2561.method_43470(MoneyState.INSTANCE.creditInfo(StringArgumentType.getString(c, "card"), p.method_5667())), false);
            return 1;
         }))
      );
      root.then(
         class_2170.method_9247("pay")
            .then(
               class_2170.method_9244("card", StringArgumentType.word())
                  .suggests(ViceSuggestionApi::cards)
                  .then(class_2170.method_9244("amount", DoubleArgumentType.doubleArg(0.01)).executes(c -> {
                     class_3222 p = ((class_2168)c.getSource()).method_9207();
                     boolean ok = MoneyState.INSTANCE.creditPay(p.method_5667(), StringArgumentType.getString(c, "card"), amount(c));
                     msg(p, ok, "§aCredit repayment sent.", "§cCredit repayment failed. Set a different express card first.");
                     return ok ? 1 : 0;
                  }))
            )
      );
      root.then(
         class_2170.method_9247("payfull").then(class_2170.method_9244("card", StringArgumentType.word()).suggests(ViceSuggestionApi::cards).executes(c -> {
            class_3222 p = ((class_2168)c.getSource()).method_9207();
            boolean ok = MoneyState.INSTANCE.creditPayFull(p.method_5667(), StringArgumentType.getString(c, "card"));
            msg(p, ok, "§aCredit repaid in full.", "§cFull repayment failed. Set a different express card first.");
            return ok ? 1 : 0;
         }))
      );
      root.then(
         class_2170.method_9247("bill")
            .then(
               class_2170.method_9244("card", StringArgumentType.word())
                  .suggests(ViceSuggestionApi::cards)
                  .then(
                     class_2170.method_9244("player", class_2186.method_9305())
                        .then(
                           class_2170.method_9244("amount", DoubleArgumentType.doubleArg(0.01))
                              .then(
                                 class_2170.method_9244("reason", StringArgumentType.greedyString())
                                    .executes(
                                       c -> {
                                          class_3222 issuer = ((class_2168)c.getSource()).method_9207();
                                          class_3222 target = class_2186.method_9315(c, "player");
                                          boolean ok = MoneyState.INSTANCE
                                             .creditBill(
                                                issuer, target, StringArgumentType.getString(c, "card"), amount(c), StringArgumentType.getString(c, "reason")
                                             );
                                          if (ok) {
                                             MoneyState.PendingBill b = MoneyState.INSTANCE.pendingBill(target.method_5667());
                                             target.method_7353(
                                                class_2561.method_43470(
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
         class_2170.method_9247("freeze")
            .then(
               class_2170.method_9244("bank", StringArgumentType.word())
                  .suggests(ViceSuggestionApi::banks)
                  .then(
                     class_2170.method_9244("card", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::cards)
                        .executes(
                           c -> {
                              class_3222 p = ((class_2168)c.getSource()).method_9207();
                              boolean ok = MoneyState.INSTANCE
                                 .creditFreeze(StringArgumentType.getString(c, "bank"), p.method_5667(), StringArgumentType.getString(c, "card"), true);
                              msg(p, ok, "§aCredit card frozen.", "§cCould not freeze credit card.");
                              return ok ? 1 : 0;
                           }
                        )
                  )
            )
      );
      root.then(
         class_2170.method_9247("unfreeze")
            .then(
               class_2170.method_9244("bank", StringArgumentType.word())
                  .suggests(ViceSuggestionApi::banks)
                  .then(
                     class_2170.method_9244("card", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::cards)
                        .executes(
                           c -> {
                              class_3222 p = ((class_2168)c.getSource()).method_9207();
                              boolean ok = MoneyState.INSTANCE
                                 .creditFreeze(StringArgumentType.getString(c, "bank"), p.method_5667(), StringArgumentType.getString(c, "card"), false);
                              msg(p, ok, "§aCredit card unfrozen.", "§cCould not unfreeze credit card.");
                              return ok ? 1 : 0;
                           }
                        )
                  )
            )
      );
      root.then(
         class_2170.method_9247("limit")
            .then(
               class_2170.method_9244("bank", StringArgumentType.word())
                  .suggests(ViceSuggestionApi::banks)
                  .then(
                     class_2170.method_9244("card", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::cards)
                        .then(
                           class_2170.method_9244("limit", DoubleArgumentType.doubleArg(0.01))
                              .executes(
                                 c -> {
                                    class_3222 p = ((class_2168)c.getSource()).method_9207();
                                    boolean ok = MoneyState.INSTANCE
                                       .creditLimit(StringArgumentType.getString(c, "bank"), p.method_5667(), StringArgumentType.getString(c, "card"), limit(c));
                                    msg(p, ok, "§aCredit limit updated.", "§cCould not update credit limit.");
                                    return ok ? 1 : 0;
                                 }
                              )
                        )
                  )
            )
      );
      root.then(
         class_2170.method_9247("cycle").then(class_2170.method_9244("bank", StringArgumentType.word()).suggests(ViceSuggestionApi::banks).executes(c -> {
            class_3222 p = ((class_2168)c.getSource()).method_9207();
            boolean ok = MoneyState.INSTANCE.creditCycle(StringArgumentType.getString(c, "bank"), p.method_5667());
            msg(p, ok, "§aCredit cycle applied.", "§cCould not run credit cycle.");
            return ok ? 1 : 0;
         }))
      );
      d.register(root);
   }

   private static void registerLoans(CommandDispatcher<class_2168> d) {
      LiteralArgumentBuilder<class_2168> root = class_2170.method_9247("loan");
      root.then(
         class_2170.method_9247("offer")
            .then(
               class_2170.method_9244("bank", StringArgumentType.word())
                  .suggests(ViceSuggestionApi::banks)
                  .then(
                     class_2170.method_9244("player", class_2186.method_9305())
                        .then(
                           class_2170.method_9244("amount", DoubleArgumentType.doubleArg(0.01))
                              .then(
                                 class_2170.method_9244("months", LongArgumentType.longArg(1L, 600L))
                                    .then(
                                       class_2170.method_9244("interest", DoubleArgumentType.doubleArg(0.0))
                                          .then(
                                             class_2170.method_9244("repaymentAccount", StringArgumentType.word())
                                                .then(
                                                   class_2170.method_9244("reason", StringArgumentType.greedyString())
                                                      .executes(
                                                         c -> {
                                                            class_3222 p = ((class_2168)c.getSource()).method_9207();
                                                            class_3222 target = class_2186.method_9315(c, "player");
                                                            String id = MoneyState.INSTANCE
                                                               .offerLoan(
                                                                  p.method_5667(),
                                                                  StringArgumentType.getString(c, "bank"),
                                                                  target.method_5667(),
                                                                  amount(c),
                                                                  (int)LongArgumentType.getLong(c, "months"),
                                                                  DoubleArgumentType.getDouble(c, "interest"),
                                                                  StringArgumentType.getString(c, "repaymentAccount"),
                                                                  StringArgumentType.getString(c, "reason")
                                                               );
                                                            boolean ok = id != null;
                                                            msg(p, ok, ok ? "§aLoan offer created: §f" + id : "", "§cCould not create loan offer.");
                                                            if (ok) {
                                                               target.method_7353(
                                                                  class_2561.method_43470(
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
         class_2170.method_9247("accept")
            .then(
               class_2170.method_9244("offerId", StringArgumentType.word())
                  .then(
                     class_2170.method_9244("account", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::accounts)
                        .executes(
                           c -> {
                              class_3222 p = ((class_2168)c.getSource()).method_9207();
                              boolean ok = MoneyState.INSTANCE
                                 .acceptLoan(p.method_5667(), StringArgumentType.getString(c, "offerId"), StringArgumentType.getString(c, "account"));
                              msg(p, ok, "§aLoan accepted. Payout received and repayment direct debit created.", "§cCould not accept loan offer.");
                              return ok ? 1 : 0;
                           }
                        )
                  )
            )
      );
      root.then(class_2170.method_9247("decline").then(class_2170.method_9244("offerId", StringArgumentType.word()).executes(c -> {
         class_3222 p = ((class_2168)c.getSource()).method_9207();
         boolean ok = MoneyState.INSTANCE.declineLoan(p.method_5667(), StringArgumentType.getString(c, "offerId"));
         msg(p, ok, "§eLoan offer declined.", "§cCould not decline loan offer.");
         return ok ? 1 : 0;
      })));
      root.then(class_2170.method_9247("canceloffer").then(class_2170.method_9244("offerId", StringArgumentType.word()).executes(c -> {
         class_3222 p = ((class_2168)c.getSource()).method_9207();
         boolean ok = MoneyState.INSTANCE.cancelLoanOffer(p.method_5667(), StringArgumentType.getString(c, "offerId"));
         msg(p, ok, "§eLoan offer cancelled.", "§cCould not cancel loan offer.");
         return ok ? 1 : 0;
      })));
      root.then(
         class_2170.method_9247("repay")
            .then(
               class_2170.method_9244("loanId", StringArgumentType.word())
                  .then(class_2170.method_9244("amount", DoubleArgumentType.doubleArg(0.01)).executes(c -> {
                     class_3222 p = ((class_2168)c.getSource()).method_9207();
                     boolean ok = MoneyState.INSTANCE.manualLoanRepay(p.method_5667(), StringArgumentType.getString(c, "loanId"), amount(c));
                     msg(p, ok, "§aLoan repayment made.", "§cLoan repayment failed.");
                     return ok ? 1 : 0;
                  }))
            )
      );
      root.then(class_2170.method_9247("list").executes(c -> {
         class_3222 p = ((class_2168)c.getSource()).method_9207();

         for (String line : MoneyState.INSTANCE.loanList(p.method_5667())) {
            p.method_7353(class_2561.method_43470(line), false);
         }

         return 1;
      }));
      root.then(class_2170.method_9247("info").then(class_2170.method_9244("id", StringArgumentType.word()).executes(c -> {
         class_3222 p = ((class_2168)c.getSource()).method_9207();
         p.method_7353(class_2561.method_43470(MoneyState.INSTANCE.loanInfo(p.method_5667(), StringArgumentType.getString(c, "id"))), false);
         return 1;
      })));
      d.register(root);
   }

   private static void registerAtm(CommandDispatcher<class_2168> d) {
      d.register(
         (LiteralArgumentBuilder)class_2170.method_9247("atm")
            .then(
               class_2170.method_9247("bind")
                  .then(
                     class_2170.method_9244("bank", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::banks)
                        .then(
                           class_2170.method_9244("currency", StringArgumentType.word())
                              .suggests(ViceSuggestionApi::currencies)
                              .executes(
                                 c -> {
                                    class_3222 p = ((class_2168)c.getSource()).method_9207();
                                    boolean ok = MoneyState.INSTANCE
                                       .bindAtm(
                                          ((class_2168)c.getSource()).method_9225(),
                                          p.method_24515(),
                                          StringArgumentType.getString(c, "bank"),
                                          StringArgumentType.getString(c, "currency"),
                                          p.method_5667()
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
         (LiteralArgumentBuilder)class_2170.method_9247("atm")
            .then(class_2170.method_9247("withdraw").then(class_2170.method_9244("amount", DoubleArgumentType.doubleArg(0.01)).executes(c -> {
               class_3222 p = ((class_2168)c.getSource()).method_9207();
               String card = MoneyState.INSTANCE.selectedAtmCard.get(p.method_5667());
               boolean ok = card != null && MoneyState.INSTANCE.withdraw(p, ((class_2168)c.getSource()).method_9225(), card, amount(c));
               msg(p, ok, "§aWithdrawal successful.", "§cWithdrawal failed. Right-click ATM with card first.");
               return ok ? 1 : 0;
            })))
      );
      d.register((LiteralArgumentBuilder)class_2170.method_9247("atm").then(class_2170.method_9247("deposit").executes(c -> {
         class_3222 p = ((class_2168)c.getSource()).method_9207();
         String card = MoneyState.INSTANCE.selectedAtmCard.get(p.method_5667());
         if (card == null) {
            p.method_7353(class_2561.method_43470("§cRight-click ATM with card first."), false);
            return 0;
         } else {
            MoneyState.Card cd = MoneyState.INSTANCE.cards.get(card);
            boolean ok = cd != null && MoneyState.INSTANCE.deposit(p, cd.account, p.method_6047());
            msg(p, ok, "§aDeposit successful.", "§cDeposit failed. Hold cash.");
            return ok ? 1 : 0;
         }
      })));
   }

   private static void registerOnline(CommandDispatcher<class_2168> d) {
      d.register(
         (LiteralArgumentBuilder)class_2170.method_9247("online")
            .then(
               class_2170.method_9247("balance")
                  .then(class_2170.method_9244("account", StringArgumentType.word()).suggests(ViceSuggestionApi::accounts).executes(c -> {
                     class_3222 p = ((class_2168)c.getSource()).method_9207();
                     if (!MobileInternetBridge.hasInternet(p, ((class_2168)c.getSource()).method_9225())) {
                        p.method_7353(class_2561.method_43470("§cOnline banking requires mobile internet."), false);
                        return 0;
                     } else {
                        MoneyState.Account a = MoneyState.INSTANCE.accounts.get(StringArgumentType.getString(c, "account"));
                        if (a != null && MoneyState.INSTANCE.canAccessAccount(a.id, p.method_5667())) {
                           p.method_7353(class_2561.method_43470("§bBalance: §f" + MoneyState.formatAmount(a.balance, a.currency)), false);
                           return 1;
                        } else {
                           p.method_7353(class_2561.method_43470("§cNo access."), false);
                           return 0;
                        }
                     }
                  }))
            )
      );
      LiteralArgumentBuilder<class_2168> transfer = (LiteralArgumentBuilder<class_2168>)class_2170.method_9247("transfer")
         .then(
            class_2170.method_9244("from", StringArgumentType.word())
               .suggests(ViceSuggestionApi::accounts)
               .then(
                  class_2170.method_9244("to", StringArgumentType.word())
                     .suggests(ViceSuggestionApi::accounts)
                     .then(
                        ((RequiredArgumentBuilder)class_2170.method_9244("amount", DoubleArgumentType.doubleArg(0.01)).executes(c -> doTransfer(c, "")))
                           .then(
                              class_2170.method_9244("reference", StringArgumentType.greedyString())
                                 .executes(c -> doTransfer(c, StringArgumentType.getString(c, "reference")))
                           )
                     )
               )
         );
      d.register((LiteralArgumentBuilder)class_2170.method_9247("online").then(transfer));
   }

   private static void registerWallet(CommandDispatcher<class_2168> d) {
      d.register(
         (LiteralArgumentBuilder)class_2170.method_9247("wallet")
            .then(
               class_2170.method_9247("express")
                  .then(
                     class_2170.method_9247("set")
                        .then(class_2170.method_9244("card", StringArgumentType.word()).suggests(ViceSuggestionApi::cards).executes(c -> {
                           class_3222 p = ((class_2168)c.getSource()).method_9207();
                           boolean ok = MoneyState.INSTANCE.setExpress(p.method_5667(), StringArgumentType.getString(c, "card"));
                           msg(p, ok, "§aExpress card set.", "§cCould not set express card.");
                           return ok ? 1 : 0;
                        }))
                  )
            )
      );
   }

   private static void registerPay(CommandDispatcher<class_2168> d) {
      d.register((LiteralArgumentBuilder)class_2170.method_9247("pay").executes(c -> {
         class_3222 p = ((class_2168)c.getSource()).method_9207();
         Boolean chestShop = tryChestShopPayment(p, (class_2168)c.getSource());
         if (chestShop != null) {
            return chestShop ? 1 : 0;
         }

         boolean ok = MoneyState.INSTANCE.confirmAnyPayment(p);
         msg(p, ok, "§aPayment confirmed.", "§cNo pending payment or payment failed.");
         return ok ? 1 : 0;
      }));
      d.register((LiteralArgumentBuilder)class_2170.method_9247("decline").executes(c -> {
         class_3222 p = ((class_2168)c.getSource()).method_9207();
         Boolean chestShop = tryDeclineChestShopPayment(p);
         if (chestShop != null) {
            msg(p, chestShop, "§eChest shop payment declined.", "§cNo pending payment.");
            return chestShop ? 1 : 0;
         } else {
            boolean ok = MoneyState.INSTANCE.declinePayment(p.method_5667());
            msg(p, ok, "§ePayment declined.", "§cNo pending payment.");
            return ok ? 1 : 0;
         }
      }));
      LiteralArgumentBuilder<class_2168> transfer = (LiteralArgumentBuilder<class_2168>)class_2170.method_9247("transfer")
         .then(
            class_2170.method_9244("from", StringArgumentType.word())
               .suggests(ViceSuggestionApi::accounts)
               .then(
                  class_2170.method_9244("to", StringArgumentType.word())
                     .suggests(ViceSuggestionApi::accounts)
                     .then(
                        ((RequiredArgumentBuilder)class_2170.method_9244("amount", DoubleArgumentType.doubleArg(0.01)).executes(c -> doTransfer(c, "")))
                           .then(
                              class_2170.method_9244("reference", StringArgumentType.greedyString())
                                 .executes(c -> doTransfer(c, StringArgumentType.getString(c, "reference")))
                           )
                     )
               )
         );
      d.register(transfer);
   }

   private static int doTransfer(CommandContext<class_2168> c, String reference) throws CommandSyntaxException {
      class_3222 p = ((class_2168)c.getSource()).method_9207();
      ViceInternetAccessService.Decision internet = ViceInternetAccessService.canUseInternet(
         p, ((class_2168)c.getSource()).method_9225(), InternetUseCase.BANKING
      );
      if (!internet.allowed()) {
         p.method_7353(class_2561.method_43470("§cMobile internet required for /transfer: §f" + internet.message()), false);
         return 0;
      } else {
         String from = StringArgumentType.getString(c, "from");
         MoneyState.Account a = MoneyState.INSTANCE.accounts.get(from);
         if (a == null) {
            p.method_7353(class_2561.method_43470("§cTransfer failed: account not found."), false);
            return 0;
         } else if (a.frozen) {
            p.method_7353(class_2561.method_43470("§cTransfer failed: account is frozen."), false);
            return 0;
         } else if (!AccountPermissionService.hasRight(from, p.method_5667(), AccountRight.ACCOUNT_TRANSFER)) {
            p.method_7353(class_2561.method_43470(AccountPermissionService.explain(from, p.method_5667(), AccountRight.ACCOUNT_TRANSFER)), false);
            return 0;
         } else {
            String ref = reference == null ? "" : reference.trim();
            String reason = ref.isBlank() ? "Mobile transfer" : "Mobile transfer; reference " + ref;
            boolean ok = MoneyState.INSTANCE.transfer(p.method_5667(), from, StringArgumentType.getString(c, "to"), amount(c), reason, ref);
            msg(p, ok, ref.isBlank() ? "§aTransfer sent." : "§aTransfer sent with reference §f" + ref, "§cTransfer failed.");
            return ok ? 1 : 0;
         }
      }
   }

   private static void registerPos(CommandDispatcher<class_2168> d) {
      LiteralArgumentBuilder<class_2168> pos = class_2170.method_9247("pos");
      pos.then(
         class_2170.method_9247("bind")
            .then(
               class_2170.method_9244("account", StringArgumentType.word())
                  .suggests(ViceSuggestionApi::accounts)
                  .executes(
                     c -> {
                        class_3222 p = ((class_2168)c.getSource()).method_9207();
                        boolean ok = MoneyState.INSTANCE
                           .bindPos(
                              ((class_2168)c.getSource()).method_9225(),
                              p.method_24515(),
                              StringArgumentType.getString(c, "account"),
                              p.method_5667(),
                              p.method_5477().getString()
                           );
                        msg(p, ok, "§aNearest POS bound.", "§cCould not bind POS.");
                        return ok ? 1 : 0;
                     }
                  )
            )
      );
      pos.then(
         class_2170.method_9247("charge")
            .then(
               ((RequiredArgumentBuilder)class_2170.method_9244("amount", DoubleArgumentType.doubleArg(0.01))
                     .executes(
                        c -> {
                           class_3222 p = ((class_2168)c.getSource()).method_9207();
                           boolean ok = MoneyState.INSTANCE
                              .createCharge(((class_2168)c.getSource()).method_9225(), p.method_24515(), p.method_5667(), amount(c), "POS payment");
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
                     class_2170.method_9244("reason", StringArgumentType.greedyString())
                        .executes(
                           c -> {
                              class_3222 p = ((class_2168)c.getSource()).method_9207();
                              boolean ok = MoneyState.INSTANCE
                                 .createCharge(
                                    ((class_2168)c.getSource()).method_9225(),
                                    p.method_24515(),
                                    p.method_5667(),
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
      pos.then(class_2170.method_9247("cancel").executes(c -> {
         class_3222 p = ((class_2168)c.getSource()).method_9207();
         boolean ok = MoneyState.INSTANCE.cancelPosCharge(((class_2168)c.getSource()).method_9225(), p.method_24515(), p.method_5667());
         msg(p, ok, "§eNearest POS charge cancelled.", "§cNo active authorized POS charge nearby.");
         return ok ? 1 : 0;
      }));
      pos.then(class_2170.method_9247("unlink").executes(c -> {
         class_3222 p = ((class_2168)c.getSource()).method_9207();
         boolean ok = MoneyState.INSTANCE.unlinkNearestPos(((class_2168)c.getSource()).method_9225(), p.method_24515(), p.method_5667());
         msg(p, ok, "§aNearest POS unlinked.", "§cNo authorized bound POS nearby.");
         return ok ? 1 : 0;
      }));
      pos.then(
         class_2170.method_9247("authorize")
            .then(
               class_2170.method_9244("player", StringArgumentType.word())
                  .then(
                     class_2170.method_9247("charge")
                        .executes(
                           c -> {
                              class_3222 p = ((class_2168)c.getSource()).method_9207();
                              UUID targetUuid = VicePersonDirectory.INSTANCE
                                 .resolveUuid(StringArgumentType.getString(c, "player"), ((class_2168)c.getSource()).method_9211());
                              if (targetUuid == null) {
                                 p.method_7353(
                                    class_2561.method_43470(
                                       "§cUnknown person. Use an online player, registered sim player, player:<uuid>, UUID, display name, or offline identity name."
                                    ),
                                    false
                                 );
                                 return 0;
                              } else {
                                 MoneyState.PosTerminal terminal = MoneyState.INSTANCE
                                    .nearestAuthorizedPos(((class_2168)c.getSource()).method_9225(), p.method_24515(), p.method_5667());
                                 if (terminal == null) {
                                    p.method_7353(class_2561.method_43470("§cNo authorized POS nearby."), false);
                                    return 0;
                                 } else {
                                    boolean ok = MoneyState.INSTANCE.authorizeAccountCharge(p.method_5667(), terminal.account, targetUuid);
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
         class_2170.method_9247("status")
            .executes(
               c -> {
                  class_3222 p = ((class_2168)c.getSource()).method_9207();
                  p.method_7353(
                     class_2561.method_43470(MoneyState.INSTANCE.posStatus(((class_2168)c.getSource()).method_9225(), p.method_24515(), p.method_5667())),
                     false
                  );
                  return 1;
               }
            )
      );
      pos.then(
         class_2170.method_9247("info")
            .executes(
               c -> {
                  class_3222 p = ((class_2168)c.getSource()).method_9207();
                  p.method_7353(
                     class_2561.method_43470(MoneyState.INSTANCE.posStatus(((class_2168)c.getSource()).method_9225(), p.method_24515(), p.method_5667())),
                     false
                  );
                  return 1;
               }
            )
      );
      pos.then(
         class_2170.method_9247("cashreceipt")
            .then(
               class_2170.method_9244("amount", DoubleArgumentType.doubleArg(0.01))
                  .then(
                     class_2170.method_9244("reason", StringArgumentType.greedyString())
                        .executes(
                           c -> {
                              class_3222 p = ((class_2168)c.getSource()).method_9207();
                              String id = MoneyState.INSTANCE
                                 .createCashReceiptFromNearestPos(
                                    ((class_2168)c.getSource()).method_9225(),
                                    p.method_24515(),
                                    p.method_5667(),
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
      pos.then(class_2170.method_9247("print").then(class_2170.method_9247("last").executes(c -> {
         class_3222 p = ((class_2168)c.getSource()).method_9207();
         String id = MoneyState.INSTANCE.lastReceiptIdForNearestPos(((class_2168)c.getSource()).method_9225(), p.method_24515(), p.method_5667());
         if (id == null) {
            p.method_7353(class_2561.method_43470("§cNo accessible receipt found."), false);
            return 0;
         }

         class_1799 book = MoneyState.INSTANCE.physicalReceipt(p.method_5667(), id, false);
         if (book != null && !book.method_7960()) {
            if (!p.method_31548().method_7394(book)) {
               p.method_7328(book, false);
            }

            p.method_7353(class_2561.method_43470("§aPhysical receipt printed: §f" + id), false);
            return 1;
         } else {
            p.method_7353(class_2561.method_43470("§cCould not print receipt."), false);
            return 0;
         }
      })));
      pos.then(
         class_2170.method_9247("cashreceiptlegacy")
            .then(
               class_2170.method_9244("company", StringArgumentType.string())
                  .then(
                     class_2170.method_9244("account", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::accounts)
                        .then(
                           class_2170.method_9244("amount", DoubleArgumentType.doubleArg(0.01))
                              .then(
                                 class_2170.method_9244("reason", StringArgumentType.greedyString())
                                    .executes(
                                       c -> {
                                          class_3222 p = ((class_2168)c.getSource()).method_9207();
                                          String id = MoneyState.INSTANCE
                                             .createCashReceipt(
                                                p.method_5667(),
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
         (LiteralArgumentBuilder)class_2170.method_9247("charge")
            .then(
               ((RequiredArgumentBuilder)class_2170.method_9244("amount", DoubleArgumentType.doubleArg(0.01))
                     .executes(
                        c -> {
                           class_3222 p = ((class_2168)c.getSource()).method_9207();
                           boolean ok = MoneyState.INSTANCE
                              .createCharge(((class_2168)c.getSource()).method_9225(), p.method_24515(), p.method_5667(), amount(c), "POS payment");
                           msg(p, ok, "§aCharge created. Customer taps POS and uses §f/pay§a.", "§cCould not create charge.");
                           return ok ? 1 : 0;
                        }
                     ))
                  .then(
                     class_2170.method_9244("reason", StringArgumentType.greedyString())
                        .executes(
                           c -> {
                              class_3222 p = ((class_2168)c.getSource()).method_9207();
                              boolean ok = MoneyState.INSTANCE
                                 .createCharge(
                                    ((class_2168)c.getSource()).method_9225(),
                                    p.method_24515(),
                                    p.method_5667(),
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

   private static boolean canCreateCompanyIn(class_2168 source, class_3222 actor, String jurisdictionCode) {
      return !isAdmin(source, actor) && !MoneyState.INSTANCE.isRegistryOfficial(actor.method_5667())
         ? ViceCoreState.INSTANCE.isAuthorized(jurisdictionCode, actor.method_5667())
         : true;
   }

   private static void registerCompany(CommandDispatcher<class_2168> d) {
      LiteralArgumentBuilder<class_2168> companyRoot = class_2170.method_9247("company");
      companyRoot.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247("create")
                  .then(
                     class_2170.method_9244("name", StringArgumentType.string())
                        .then(
                           class_2170.method_9244("jurisdictionCode", StringArgumentType.word())
                              .suggests(MoneyCommands::suggestJurisdictions)
                              .executes(
                                 c -> {
                                    class_3222 p = ((class_2168)c.getSource()).method_9207();
                                    String code = StringArgumentType.getString(c, "jurisdictionCode");
                                    if (ViceJurisdictionService.findStateByCode(code) == null) {
                                       p.method_7353(class_2561.method_43470(ViceJurisdictionService.unknownCodeMessage(code)), false);
                                       return 0;
                                    } else if (!canCreateCompanyIn((class_2168)c.getSource(), p, code)) {
                                       p.method_7353(
                                          class_2561.method_43470(
                                             "§cYou need to be admin, registry official, or authorized in jurisdiction §f"
                                                + code.toUpperCase()
                                                + "§c to create companies there."
                                          ),
                                          false
                                       );
                                       return 0;
                                    } else {
                                       boolean ok = MoneyState.INSTANCE
                                          .createCompanyInJurisdiction(StringArgumentType.getString(c, "name"), code, p.method_5667());
                                       msg(p, ok, "§aCompany created in §f" + code.toUpperCase(), "§cCould not create company.");
                                       return ok ? 1 : 0;
                                    }
                                 }
                              )
                        )
                  ))
               .then(
                  class_2170.method_9247("for")
                     .then(
                        class_2170.method_9244("owner", StringArgumentType.word())
                           .suggests(ViceSuggestionApi::persons)
                           .then(
                              class_2170.method_9244("name", StringArgumentType.string())
                                 .then(
                                    class_2170.method_9244("jurisdictionCode", StringArgumentType.word())
                                       .suggests(MoneyCommands::suggestJurisdictions)
                                       .executes(
                                          c -> {
                                             class_3222 p = ((class_2168)c.getSource()).method_9207();
                                             String ownerName = StringArgumentType.getString(c, "owner");
                                             UUID ownerUuid = VicePersonDirectory.INSTANCE.resolveUuid(ownerName, ((class_2168)c.getSource()).method_9211());
                                             if (ownerUuid == null) {
                                                p.method_7353(
                                                   class_2561.method_43470(
                                                      "§cUnknown owner. Use an online player, registered sim player, player:<uuid>, UUID, display name, or offline identity name."
                                                   ),
                                                   false
                                                );
                                                return 0;
                                             } else {
                                                String code = StringArgumentType.getString(c, "jurisdictionCode");
                                                if (ViceJurisdictionService.findStateByCode(code) == null) {
                                                   p.method_7353(class_2561.method_43470(ViceJurisdictionService.unknownCodeMessage(code)), false);
                                                   return 0;
                                                } else if (!canCreateCompanyIn((class_2168)c.getSource(), p, code)) {
                                                   p.method_7353(
                                                      class_2561.method_43470(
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
               class_2170.method_9247("legacy")
                  .then(
                     class_2170.method_9244("owner", class_2186.method_9305())
                        .then(class_2170.method_9244("name", StringArgumentType.greedyString()).executes(c -> {
                           class_3222 p = ((class_2168)c.getSource()).method_9207();
                           if (!isAdmin((class_2168)c.getSource(), p) && !MoneyState.INSTANCE.isRegistryOfficial(p.method_5667())) {
                              p.method_7353(class_2561.method_43470("§cOnly admins or registry officials can create companies."), false);
                              return 0;
                           } else {
                              class_3222 owner = class_2186.method_9315(c, "owner");
                              boolean ok = false;
                              msg(p, ok, "§aCompany created for §f" + owner.method_5477().getString(), "§cCould not create company.");
                              return ok ? 1 : 0;
                           }
                        }))
                  )
            )
      );
      companyRoot.then(
         class_2170.method_9247("authorize")
            .then(
               class_2170.method_9244("player", class_2186.method_9305())
                  .then(
                     class_2170.method_9244("role", StringArgumentType.word())
                        .then(
                           class_2170.method_9244("company", StringArgumentType.greedyString())
                              .suggests(ViceSuggestionApi::companies)
                              .executes(
                                 c -> {
                                    class_3222 p = ((class_2168)c.getSource()).method_9207();
                                    boolean ok = MoneyState.INSTANCE
                                       .authorizeCompany(
                                          StringArgumentType.getString(c, "company"),
                                          p.method_5667(),
                                          class_2186.method_9315(c, "player").method_5667(),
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
         class_2170.method_9247("revoke")
            .then(
               class_2170.method_9244("player", class_2186.method_9305())
                  .then(
                     class_2170.method_9244("company", StringArgumentType.greedyString())
                        .suggests(ViceSuggestionApi::companies)
                        .executes(
                           c -> {
                              class_3222 p = ((class_2168)c.getSource()).method_9207();
                              boolean ok = MoneyState.INSTANCE
                                 .revokeCompany(StringArgumentType.getString(c, "company"), p.method_5667(), class_2186.method_9315(c, "player").method_5667());
                              msg(p, ok, "§aEmployee revoked.", "§cOnly company owner can revoke.");
                              return ok ? 1 : 0;
                           }
                        )
                  )
            )
      );
      companyRoot.then(
         class_2170.method_9247("account")
            .then(
               class_2170.method_9247("add")
                  .then(
                     class_2170.method_9244("account", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::accounts)
                        .then(
                           class_2170.method_9244("company", StringArgumentType.greedyString())
                              .suggests(ViceSuggestionApi::companies)
                              .executes(
                                 c -> {
                                    class_3222 p = ((class_2168)c.getSource()).method_9207();
                                    boolean ok = MoneyState.INSTANCE
                                       .linkCompanyAccount(
                                          StringArgumentType.getString(c, "company"), StringArgumentType.getString(c, "account"), p.method_5667(), false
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
         class_2170.method_9247("account")
            .then(
               class_2170.method_9247("default")
                  .then(
                     class_2170.method_9244("account", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::accounts)
                        .then(
                           class_2170.method_9244("company", StringArgumentType.greedyString())
                              .suggests(ViceSuggestionApi::companies)
                              .executes(
                                 c -> {
                                    class_3222 p = ((class_2168)c.getSource()).method_9207();
                                    boolean ok = MoneyState.INSTANCE
                                       .defaultCompanyAccount(
                                          StringArgumentType.getString(c, "company"), StringArgumentType.getString(c, "account"), p.method_5667()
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
         class_2170.method_9247("account")
            .then(
               class_2170.method_9247("alias")
                  .then(
                     class_2170.method_9244("account", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::accounts)
                        .then(
                           class_2170.method_9244("alias", StringArgumentType.greedyString())
                              .executes(
                                 c -> {
                                    class_3222 p = ((class_2168)c.getSource()).method_9207();
                                    boolean ok = MoneyState.INSTANCE
                                       .setAccountAlias(p.method_5667(), StringArgumentType.getString(c, "account"), StringArgumentType.getString(c, "alias"));
                                    msg(p, ok, "§aAccount alias saved. Account number remains authoritative.", "§cCould not set alias.");
                                    return ok ? 1 : 0;
                                 }
                              )
                        )
                  )
            )
      );
      companyRoot.then(
         class_2170.method_9247("vat")
            .then(
               class_2170.method_9247("set")
                  .then(
                     class_2170.method_9244("rate", DoubleArgumentType.doubleArg(0.0, 100.0))
                        .then(
                           class_2170.method_9244("company", StringArgumentType.greedyString())
                              .suggests(ViceSuggestionApi::companies)
                              .executes(
                                 c -> {
                                    class_3222 p = ((class_2168)c.getSource()).method_9207();
                                    boolean ok = MoneyState.INSTANCE
                                       .setCompanyVat(p.method_5667(), StringArgumentType.getString(c, "company"), DoubleArgumentType.getDouble(c, "rate"));
                                    msg(p, ok, "§aState VAT rate set for company.", "§cOnly registry/state officials can set VAT.");
                                    return ok ? 1 : 0;
                                 }
                              )
                        )
                  )
            )
      );
      companyRoot.then(
         class_2170.method_9247("payroll")
            .then(
               class_2170.method_9247("set")
                  .then(
                     class_2170.method_9244("company", StringArgumentType.string())
                        .then(
                           class_2170.method_9244("employeeAccount", StringArgumentType.word())
                              .then(
                                 class_2170.method_9244("amount", DoubleArgumentType.doubleArg(0.01))
                                    .then(
                                       class_2170.method_9244("interval", StringArgumentType.word())
                                          .executes(
                                             c -> {
                                                class_3222 p = ((class_2168)c.getSource()).method_9207();
                                                String id = MoneyState.INSTANCE
                                                   .setPayroll(
                                                      p.method_5667(),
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
         class_2170.method_9247("payroll")
            .then(
               class_2170.method_9247("account")
                  .then(
                     class_2170.method_9244("company", StringArgumentType.string())
                        .then(
                           class_2170.method_9244("payrollId", StringArgumentType.word())
                              .then(
                                 class_2170.method_9244("fromAccount", StringArgumentType.word())
                                    .executes(
                                       c -> {
                                          class_3222 p = ((class_2168)c.getSource()).method_9207();
                                          boolean ok = MoneyState.INSTANCE
                                             .setPayrollAccount(
                                                p.method_5667(),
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
         class_2170.method_9247("payroll")
            .then(
               class_2170.method_9247("setlegacy")
                  .then(
                     class_2170.method_9244("employeeAccount", StringArgumentType.word())
                        .then(
                           class_2170.method_9244("fromAccount", StringArgumentType.word())
                              .then(
                                 class_2170.method_9244("amount", DoubleArgumentType.doubleArg(0.01))
                                    .then(
                                       class_2170.method_9244("interval", StringArgumentType.word())
                                          .then(
                                             class_2170.method_9244("company", StringArgumentType.greedyString())
                                                .suggests(ViceSuggestionApi::companies)
                                                .executes(
                                                   c -> {
                                                      class_3222 p = ((class_2168)c.getSource()).method_9207();
                                                      String id = MoneyState.INSTANCE
                                                         .setPayroll(
                                                            p.method_5667(),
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
         class_2170.method_9247("payroll").then(class_2170.method_9247("run").then(class_2170.method_9244("id", StringArgumentType.word()).executes(c -> {
            class_3222 p = ((class_2168)c.getSource()).method_9207();
            boolean ok = MoneyState.INSTANCE.runPayroll(p.method_5667(), StringArgumentType.getString(c, "id"));
            msg(p, ok, "§aPayroll payment executed.", "§cPayroll failed.");
            return ok ? 1 : 0;
         })))
      );
      companyRoot.then(
         class_2170.method_9247("payroll")
            .then(
               class_2170.method_9247("list")
                  .then(class_2170.method_9244("company", StringArgumentType.greedyString()).suggests(ViceSuggestionApi::companies).executes(c -> {
                     class_3222 p = ((class_2168)c.getSource()).method_9207();

                     for (String line : MoneyState.INSTANCE.payrollList(p.method_5667(), StringArgumentType.getString(c, "company"))) {
                        p.method_7353(class_2561.method_43470(line), false);
                     }

                     return 1;
                  }))
            )
      );
      companyRoot.then(
         class_2170.method_9247("payroll")
            .then(
               class_2170.method_9247("rundue")
                  .then(class_2170.method_9244("company", StringArgumentType.greedyString()).suggests(ViceSuggestionApi::companies).executes(c -> {
                     class_3222 p = ((class_2168)c.getSource()).method_9207();
                     int n = MoneyState.INSTANCE.runDuePayroll(p.method_5667(), StringArgumentType.getString(c, "company"));
                     p.method_7353(class_2561.method_43470("§aDue payroll payments run: §f" + n), false);
                     return n;
                  }))
            )
      );
      companyRoot.then(
         class_2170.method_9247("receipts")
            .then(class_2170.method_9244("company", StringArgumentType.greedyString()).suggests(ViceSuggestionApi::companies).executes(c -> {
               class_3222 p = ((class_2168)c.getSource()).method_9207();

               for (String line : MoneyState.INSTANCE.receiptsFor(p.method_5667(), StringArgumentType.getString(c, "company"))) {
                  p.method_7353(class_2561.method_43470(line), false);
               }

               return 1;
            }))
      );
      companyRoot.then(
         class_2170.method_9247("receipts")
            .then(
               class_2170.method_9247("printbook")
                  .then(class_2170.method_9244("company", StringArgumentType.greedyString()).suggests(ViceSuggestionApi::companies).executes(c -> {
                     class_3222 p = ((class_2168)c.getSource()).method_9207();
                     class_1799 book = MoneyState.INSTANCE.printReceiptBook(p.method_5667(), StringArgumentType.getString(c, "company"));
                     if (book != null && !book.method_7960()) {
                        if (!p.method_31548().method_7394(book)) {
                           p.method_7328(book, false);
                        }

                        p.method_7353(class_2561.method_43470("§aReceipt book printed."), false);
                        return 1;
                     } else {
                        p.method_7353(class_2561.method_43470("§cNo unprinted receipts or no permission."), false);
                        return 0;
                     }
                  }))
            )
      );
      companyRoot.then(
         class_2170.method_9247("receipt").then(class_2170.method_9247("print").then(class_2170.method_9244("id", StringArgumentType.word()).executes(c -> {
            class_3222 p = ((class_2168)c.getSource()).method_9207();
            class_1799 book = MoneyState.INSTANCE.physicalReceipt(p.method_5667(), StringArgumentType.getString(c, "id"), true);
            if (book != null && !book.method_7960()) {
               if (!p.method_31548().method_7394(book)) {
                  p.method_7328(book, false);
               }

               p.method_7353(class_2561.method_43470("§aMerchant receipt copy printed."), false);
               return 1;
            } else {
               p.method_7353(class_2561.method_43470("§cCould not print merchant receipt copy."), false);
               return 0;
            }
         })))
      );
      companyRoot.then(
         class_2170.method_9247("employees")
            .then(class_2170.method_9244("company", StringArgumentType.greedyString()).suggests(ViceSuggestionApi::companies).executes(c -> {
               class_3222 p = ((class_2168)c.getSource()).method_9207();

               for (String line : MoneyState.INSTANCE.companyEmployees(StringArgumentType.getString(c, "company"))) {
                  p.method_7353(class_2561.method_43470(line), false);
               }

               return 1;
            }))
      );
      companyRoot.then(
         class_2170.method_9247("info")
            .then(
               class_2170.method_9244("company", StringArgumentType.greedyString())
                  .suggests(ViceSuggestionApi::companies)
                  .executes(
                     c -> {
                        ((class_2168)c.getSource())
                           .method_9226(() -> class_2561.method_43470(MoneyState.INSTANCE.companyInfo(StringArgumentType.getString(c, "company"))), false);
                        return 1;
                     }
                  )
            )
      );
      companyRoot.then(
         class_2170.method_9247("list")
            .executes(
               c -> {
                  ((class_2168)c.getSource())
                     .method_9226(() -> class_2561.method_43470("Companies: " + String.join(", ", MoneyState.INSTANCE.companies.keySet())), false);
                  return 1;
               }
            )
      );
      d.register(companyRoot);
   }

   private static void registerBill(CommandDispatcher<class_2168> d) {
      d.register(
         (LiteralArgumentBuilder)class_2170.method_9247("bill")
            .then(
               class_2170.method_9244("player", class_2186.method_9305())
                  .then(
                     class_2170.method_9244("amount", DoubleArgumentType.doubleArg(0.01))
                        .then(
                           class_2170.method_9244("reasonOrCompany", StringArgumentType.greedyString())
                              .executes(
                                 c -> {
                                    class_3222 from = ((class_2168)c.getSource()).method_9207();
                                    class_3222 to = class_2186.method_9315(c, "player");
                                    long amount = amount(c);
                                    String rest = StringArgumentType.getString(c, "reasonOrCompany");
                                    boolean ok = MoneyState.INSTANCE.createBill(from, to, amount, rest);
                                    if (ok) {
                                       MoneyState.PendingBill b = MoneyState.INSTANCE.pendingBill(to.method_5667());
                                       to.method_7353(
                                          class_2561.method_43470(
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

   private static void registerDirectDebit(CommandDispatcher<class_2168> d) {
      LiteralArgumentBuilder<class_2168> root = class_2170.method_9247("directdebit");
      root.then(
         class_2170.method_9247("create")
            .then(
               class_2170.method_9244("fromAccount", StringArgumentType.word())
                  .then(
                     class_2170.method_9244("toAccount", StringArgumentType.word())
                        .then(
                           class_2170.method_9244("amount", DoubleArgumentType.doubleArg(0.01))
                              .then(
                                 class_2170.method_9244("reason", StringArgumentType.greedyString())
                                    .executes(
                                       c -> {
                                          class_3222 p = ((class_2168)c.getSource()).method_9207();
                                          boolean ok = MoneyState.INSTANCE
                                             .createMandate(
                                                p.method_5667(),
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
         class_2170.method_9247("request")
            .then(
               class_2170.method_9244("player", class_2186.method_9305())
                  .then(
                     class_2170.method_9244("amount", DoubleArgumentType.doubleArg(0.01))
                        .then(
                           class_2170.method_9244("interval", StringArgumentType.word())
                              .then(
                                 class_2170.method_9244("companyAndReason", StringArgumentType.greedyString())
                                    .executes(
                                       c -> {
                                          class_3222 issuer = ((class_2168)c.getSource()).method_9207();
                                          class_3222 target = class_2186.method_9315(c, "player");
                                          String line = StringArgumentType.getString(c, "companyAndReason").trim();
                                          MoneyCommands.CompanyAndReason cr = splitCompanyAndReason(line);
                                          if (cr != null && cr.company != null && !cr.company.isBlank()) {
                                             String id = MoneyState.INSTANCE
                                                .requestCompanyMandate(
                                                   issuer.method_5667(),
                                                   cr.company,
                                                   target.method_5667(),
                                                   amount(c),
                                                   StringArgumentType.getString(c, "interval"),
                                                   cr.reason
                                                );
                                             boolean ok = id != null;
                                             msg(
                                                issuer,
                                                ok,
                                                ok ? "§aDirect debit request created for §f" + target.method_5477().getString() + "§a: §f" + id : "",
                                                "§cCould not create direct debit request. Check company permissions and default account."
                                             );
                                             if (ok) {
                                                target.method_7353(
                                                   class_2561.method_43470(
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
         class_2170.method_9247("requestcompany")
            .then(
               class_2170.method_9244("company", StringArgumentType.string())
                  .then(
                     class_2170.method_9244("player", class_2186.method_9305())
                        .then(
                           class_2170.method_9244("amount", DoubleArgumentType.doubleArg(0.01))
                              .then(
                                 class_2170.method_9244("interval", StringArgumentType.word())
                                    .then(
                                       class_2170.method_9244("reason", StringArgumentType.greedyString())
                                          .executes(
                                             c -> {
                                                class_3222 issuer = ((class_2168)c.getSource()).method_9207();
                                                class_3222 target = class_2186.method_9315(c, "player");
                                                String company = StringArgumentType.getString(c, "company");
                                                String id = MoneyState.INSTANCE
                                                   .requestCompanyMandate(
                                                      issuer.method_5667(),
                                                      company,
                                                      target.method_5667(),
                                                      amount(c),
                                                      StringArgumentType.getString(c, "interval"),
                                                      StringArgumentType.getString(c, "reason")
                                                   );
                                                boolean ok = id != null;
                                                msg(
                                                   issuer,
                                                   ok,
                                                   ok ? "§aDirect debit request created for §f" + target.method_5477().getString() + "§a: §f" + id : "",
                                                   "§cCould not create direct debit request. Check company permissions and default account."
                                                );
                                                if (ok) {
                                                   target.method_7353(
                                                      class_2561.method_43470(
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
         class_2170.method_9247("requestpos")
            .then(
               class_2170.method_9244("player", class_2186.method_9305())
                  .then(
                     class_2170.method_9244("amount", DoubleArgumentType.doubleArg(0.01))
                        .then(
                           class_2170.method_9244("interval", StringArgumentType.word())
                              .then(
                                 class_2170.method_9244("reason", StringArgumentType.greedyString())
                                    .executes(
                                       c -> {
                                          class_3222 issuer = ((class_2168)c.getSource()).method_9207();
                                          class_3222 target = class_2186.method_9315(c, "player");
                                          String id = MoneyState.INSTANCE
                                             .requestCompanyMandateFromNearestPos(
                                                ((class_2168)c.getSource()).method_9225(),
                                                issuer.method_24515(),
                                                issuer.method_5667(),
                                                target.method_5667(),
                                                amount(c),
                                                StringArgumentType.getString(c, "interval"),
                                                StringArgumentType.getString(c, "reason")
                                             );
                                          boolean ok = id != null;
                                          msg(
                                             issuer,
                                             ok,
                                             ok ? "§aDirect debit request created for §f" + target.method_5477().getString() + "§a: §f" + id : "",
                                             "§cCould not infer company from nearby linked POS. Use /directdebit request <player> <amount> <interval> <company name> <reason> instead."
                                          );
                                          if (ok) {
                                             target.method_7353(
                                                class_2561.method_43470(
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
         class_2170.method_9247("requestlegacy")
            .then(
               class_2170.method_9244("company", StringArgumentType.string())
                  .then(
                     class_2170.method_9244("payerAccount", StringArgumentType.word())
                        .then(
                           class_2170.method_9244("toAccount", StringArgumentType.word())
                              .then(
                                 class_2170.method_9244("amount", DoubleArgumentType.doubleArg(0.01))
                                    .then(
                                       class_2170.method_9244("interval", StringArgumentType.word())
                                          .then(
                                             class_2170.method_9244("reason", StringArgumentType.greedyString())
                                                .executes(
                                                   c -> {
                                                      class_3222 p = ((class_2168)c.getSource()).method_9207();
                                                      String id = MoneyState.INSTANCE
                                                         .requestMandate(
                                                            p.method_5667(),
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
         class_2170.method_9247("accept")
            .then(
               ((RequiredArgumentBuilder)class_2170.method_9244("requestId", StringArgumentType.word()).executes(c -> {
                     class_3222 p = ((class_2168)c.getSource()).method_9207();
                     boolean ok = MoneyState.INSTANCE.acceptMandate(p.method_5667(), StringArgumentType.getString(c, "requestId"));
                     msg(p, ok, "§aDirect debit mandate accepted.", "§cCould not accept mandate request.");
                     return ok ? 1 : 0;
                  }))
                  .then(
                     class_2170.method_9244("account", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::accounts)
                        .executes(
                           c -> {
                              class_3222 p = ((class_2168)c.getSource()).method_9207();
                              boolean ok = MoneyState.INSTANCE
                                 .acceptMandate(p.method_5667(), StringArgumentType.getString(c, "requestId"), StringArgumentType.getString(c, "account"));
                              msg(p, ok, "§aDirect debit mandate accepted.", "§cCould not accept mandate request.");
                              return ok ? 1 : 0;
                           }
                        )
                  )
            )
      );
      root.then(class_2170.method_9247("decline").then(class_2170.method_9244("requestId", StringArgumentType.word()).executes(c -> {
         class_3222 p = ((class_2168)c.getSource()).method_9207();
         boolean ok = MoneyState.INSTANCE.declineMandate(p.method_5667(), StringArgumentType.getString(c, "requestId"));
         msg(p, ok, "§eDirect debit request declined.", "§cCould not decline mandate request.");
         return ok ? 1 : 0;
      })));
      root.then(class_2170.method_9247("cancel").then(class_2170.method_9244("mandateId", StringArgumentType.word()).executes(c -> {
         class_3222 p = ((class_2168)c.getSource()).method_9207();
         boolean ok = MoneyState.INSTANCE.cancelMandate(p.method_5667(), StringArgumentType.getString(c, "mandateId"));
         msg(p, ok, "§eDirect debit mandate cancelled.", "§cCould not cancel mandate.");
         return ok ? 1 : 0;
      })));
      root.then(class_2170.method_9247("run").then(class_2170.method_9244("mandateId", StringArgumentType.word()).executes(c -> {
         class_3222 p = ((class_2168)c.getSource()).method_9207();
         boolean ok = MoneyState.INSTANCE.runMandate(p.method_5667(), StringArgumentType.getString(c, "mandateId"));
         msg(p, ok, "§aDirect debit executed.", "§cDirect debit failed.");
         return ok ? 1 : 0;
      })));
      root.then(class_2170.method_9247("rundue").executes(c -> {
         class_3222 p = ((class_2168)c.getSource()).method_9207();
         int n = MoneyState.INSTANCE.runDueMandates();
         p.method_7353(class_2561.method_43470("§aDue direct debits run: §f" + n), false);
         return n;
      }));
      root.then(class_2170.method_9247("list").executes(c -> {
         class_3222 p = ((class_2168)c.getSource()).method_9207();

         for (String line : MoneyState.INSTANCE.mandateList(p.method_5667())) {
            p.method_7353(class_2561.method_43470(line), false);
         }

         return 1;
      }));
      d.register(root);
   }

   private static void registerReceiptsAndRefunds(CommandDispatcher<class_2168> d) {
      d.register((LiteralArgumentBuilder)class_2170.method_9247("receipts").executes(c -> {
         class_3222 p = ((class_2168)c.getSource()).method_9207();

         for (String line : MoneyState.INSTANCE.receiptsFor(p.method_5667(), "MINE")) {
            p.method_7353(class_2561.method_43470(line), false);
         }

         return 1;
      }));
      d.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247("receipt").executes(c -> {
         class_3222 p = ((class_2168)c.getSource()).method_9207();
         String id = MoneyState.INSTANCE.lastReceiptIdFor(p.method_5667());
         if (id == null) {
            p.method_7353(class_2561.method_43470("§cNo accessible receipt found."), false);
            return 0;
         } else {
            p.method_7353(class_2561.method_43470(MoneyState.INSTANCE.receiptText(p.method_5667(), id)), false);
            return 1;
         }
      })).then(class_2170.method_9247("print").executes(c -> {
         class_3222 p = ((class_2168)c.getSource()).method_9207();
         String id = MoneyState.INSTANCE.lastReceiptIdFor(p.method_5667());
         if (id == null) {
            p.method_7353(class_2561.method_43470("§cNo accessible receipt found."), false);
            return 0;
         }

         class_1799 book = MoneyState.INSTANCE.physicalReceipt(p.method_5667(), id, false);
         if (book != null && !book.method_7960()) {
            if (!p.method_31548().method_7394(book)) {
               p.method_7328(book, false);
            }

            p.method_7353(class_2561.method_43470("§aPhysical receipt printed: §f" + id), false);
            return 1;
         } else {
            p.method_7353(class_2561.method_43470("§cCould not print receipt."), false);
            return 0;
         }
      }))).then(((RequiredArgumentBuilder)class_2170.method_9244("id", StringArgumentType.word()).executes(c -> {
         class_3222 p = ((class_2168)c.getSource()).method_9207();
         p.method_7353(class_2561.method_43470(MoneyState.INSTANCE.receiptText(p.method_5667(), StringArgumentType.getString(c, "id"))), false);
         return 1;
      })).then(class_2170.method_9247("print").executes(c -> {
         class_3222 p = ((class_2168)c.getSource()).method_9207();
         class_1799 book = MoneyState.INSTANCE.physicalReceipt(p.method_5667(), StringArgumentType.getString(c, "id"), false);
         if (book != null && !book.method_7960()) {
            if (!p.method_31548().method_7394(book)) {
               p.method_7328(book, false);
            }

            p.method_7353(class_2561.method_43470("§aPhysical receipt printed."), false);
            return 1;
         } else {
            p.method_7353(class_2561.method_43470("§cCould not print receipt."), false);
            return 0;
         }
      }))));
      d.register(
         (LiteralArgumentBuilder)class_2170.method_9247("refund")
            .then(((RequiredArgumentBuilder)class_2170.method_9244("receiptId", StringArgumentType.word()).executes(c -> {
               class_3222 p = ((class_2168)c.getSource()).method_9207();
               String id = StringArgumentType.getString(c, "receiptId");
               MoneyState.Receipt r = MoneyState.INSTANCE.receipts.get(id);
               long amt = r == null ? 0L : r.total - r.refunded;
               boolean ok = MoneyState.INSTANCE.refund(p.method_5667(), id, amt);
               msg(p, ok, "§aRefund issued.", "§cRefund failed.");
               return ok ? 1 : 0;
            })).then(class_2170.method_9244("amount", DoubleArgumentType.doubleArg(0.01)).executes(c -> {
               class_3222 p = ((class_2168)c.getSource()).method_9207();
               boolean ok = MoneyState.INSTANCE.refund(p.method_5667(), StringArgumentType.getString(c, "receiptId"), amount(c));
               msg(p, ok, "§aPartial refund issued.", "§cRefund failed.");
               return ok ? 1 : 0;
            })))
      );
      d.register(
         (LiteralArgumentBuilder)class_2170.method_9247("card")
            .then(
               class_2170.method_9247("limit")
                  .then(
                     class_2170.method_9244("card", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::cards)
                        .then(
                           class_2170.method_9244("type", StringArgumentType.word())
                              .then(
                                 class_2170.method_9244("limit", DoubleArgumentType.doubleArg(0.0))
                                    .executes(
                                       c -> {
                                          class_3222 p = ((class_2168)c.getSource()).method_9207();
                                          boolean ok = MoneyState.INSTANCE
                                             .setCardLimit(
                                                p.method_5667(), StringArgumentType.getString(c, "card"), StringArgumentType.getString(c, "type"), limit(c)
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

   private static void registerRegistry(CommandDispatcher<class_2168> d) {
      d.register(
         (LiteralArgumentBuilder)class_2170.method_9247("registry")
            .then(class_2170.method_9247("authorize").then(class_2170.method_9244("player", class_2186.method_9305()).executes(c -> {
               class_3222 p = ((class_2168)c.getSource()).method_9207();
               if (!isAdmin((class_2168)c.getSource(), p)) {
                  p.method_7353(class_2561.method_43470("§cOnly admins can authorize registry officials."), false);
                  return 0;
               } else {
                  boolean ok = MoneyState.INSTANCE.authorizeRegistryOfficial(p.method_5667(), class_2186.method_9315(c, "player").method_5667());
                  msg(p, ok, "§aRegistry official authorized.", "§cCould not authorize registry official.");
                  return ok ? 1 : 0;
               }
            })))
      );
   }

   private static int createAccountForOwnerRefCommand(CommandContext<class_2168> c, String ownerRef, String type) throws CommandSyntaxException {
      class_3222 p = ((class_2168)c.getSource()).method_9207();
      MoneyState.Account a = MoneyState.INSTANCE.createAccountForOwnerRef(StringArgumentType.getString(c, "bank"), p.method_5667(), ownerRef, type);
      if (a == null) {
         p.method_7353(
            class_2561.method_43470(
               "§cCould not create account. Use either §f/account create-for <bank> institution:<id> <type> §cor §f/account create-for <bank> institution <id> <type>§c. Owner must exist and you need bank account-opening permission."
            ),
            false
         );
         return 0;
      } else {
         p.method_7353(
            class_2561.method_43470("§aInstitutional account created: §f" + a.id + " §7Owner: §f" + MoneyState.INSTANCE.ownerDisplayForRef(a.owner)), false
         );
         return 1;
      }
   }

   private static CompletableFuture<Suggestions> suggestJurisdictions(CommandContext<class_2168> ctx, SuggestionsBuilder builder) {
      ViceJurisdictionService.codes().forEach(builder::suggest);
      return builder.buildFuture();
   }

   private record CompanyAndReason(String company, String reason) {
   }
}
