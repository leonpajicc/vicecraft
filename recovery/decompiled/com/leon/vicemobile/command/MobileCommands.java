package com.leon.vicemobile.command;

import com.leon.vicecore.api.ViceJurisdictionService;
import com.leon.vicecore.api.ViceSuggestionApi;
import com.leon.vicecore.command.ViceCommandRoot;
import com.leon.vicemobile.MobileOperatorsMod;
import com.leon.vicemobile.data.MobileState;
import com.leon.vicemobile.gui.MobileGui;
import com.leon.vicemobile.item.SimCardItem;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import net.minecraft.class_2168;
import net.minecraft.class_2170;
import net.minecraft.class_2186;
import net.minecraft.class_2338;
import net.minecraft.class_2561;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_3965;

public class MobileCommands {
   public static void register(CommandDispatcher<class_2168> d) {
      MobileState st = MobileState.INSTANCE;
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247(
                                    "operator"
                                 )
                                 .then(
                                    ((LiteralArgumentBuilder)class_2170.method_9247("create")
                                          .then(
                                             class_2170.method_9244("displayName", StringArgumentType.string())
                                                .then(
                                                   class_2170.method_9244("jurisdictionCode", StringArgumentType.word())
                                                      .suggests(MobileCommands::suggestJurisdictions)
                                                      .executes(
                                                         ctx -> {
                                                            class_3222 p = ((class_2168)ctx.getSource()).method_9207();
                                                            String code = StringArgumentType.getString(ctx, "jurisdictionCode");
                                                            if (ViceJurisdictionService.findStateByCode(code) == null) {
                                                               p.method_7353(class_2561.method_43470(ViceJurisdictionService.unknownCodeMessage(code)), false);
                                                               return 0;
                                                            } else {
                                                               String displayName = StringArgumentType.getString(ctx, "displayName");
                                                               if (!st.createOperatorInJurisdiction(displayName, p.method_5667(), code)) {
                                                                  p.method_7353(
                                                                     class_2561.method_43470("§cCould not create operator. Company/operator may already exist."),
                                                                     false
                                                                  );
                                                                  return 0;
                                                               } else {
                                                                  p.method_7353(
                                                                     class_2561.method_43470(
                                                                        "§aCreated Core company/operator §f" + displayName + " §7in §f" + code.toUpperCase()
                                                                     ),
                                                                     false
                                                                  );
                                                                  return 1;
                                                               }
                                                            }
                                                         }
                                                      )
                                                )
                                          ))
                                       .then(
                                          class_2170.method_9247("legacy")
                                             .then(((RequiredArgumentBuilder)class_2170.method_9244("id", StringArgumentType.word()).executes(ctx -> {
                                                class_3222 p = ((class_2168)ctx.getSource()).method_9207();
                                                String id = StringArgumentType.getString(ctx, "id");
                                                if (!st.createOperator(id, p.method_5667())) {
                                                   p.method_7353(class_2561.method_43470("§cOperator already exists."), false);
                                                   return 0;
                                                } else {
                                                   p.method_7353(class_2561.method_43470("§aCreated operator §f" + id), false);
                                                   return 1;
                                                }
                                             })).then(class_2170.method_9244("displayName", StringArgumentType.greedyString()).executes(ctx -> {
                                                class_3222 p = ((class_2168)ctx.getSource()).method_9207();
                                                String id = StringArgumentType.getString(ctx, "id");
                                                String displayName = StringArgumentType.getString(ctx, "displayName");
                                                if (!st.createOperator(id, p.method_5667(), displayName, "XX")) {
                                                   p.method_7353(class_2561.method_43470("§cOperator already exists."), false);
                                                   return 0;
                                                } else {
                                                   p.method_7353(class_2561.method_43470("§aCreated operator §f" + displayName + " §7(id=" + id + ")"), false);
                                                   return 1;
                                                }
                                             })))
                                       )
                                 ))
                              .then(
                                 class_2170.method_9247("rename")
                                    .then(
                                       class_2170.method_9244("operator", StringArgumentType.word())
                                          .suggests(ViceSuggestionApi::mobileOperators)
                                          .then(class_2170.method_9244("displayName", StringArgumentType.greedyString()).executes(ctx -> {
                                             class_3222 p = ((class_2168)ctx.getSource()).method_9207();
                                             String op = StringArgumentType.getString(ctx, "operator");
                                             String displayName = StringArgumentType.getString(ctx, "displayName");
                                             if (!st.renameOperator(op, p.method_5667(), displayName)) {
                                                p.method_7353(class_2561.method_43470("§cOnly the owner can rename this operator."), false);
                                                return 0;
                                             } else {
                                                p.method_7353(class_2561.method_43470("§aOperator display name changed to §f" + displayName), false);
                                                return 1;
                                             }
                                          }))
                                    )
                              ))
                           .then(
                              class_2170.method_9247("country")
                                 .then(
                                    class_2170.method_9244("operator", StringArgumentType.word())
                                       .suggests(ViceSuggestionApi::mobileOperators)
                                       .then(
                                          class_2170.method_9244("countryCode", StringArgumentType.word())
                                             .suggests(MobileCommands::suggestJurisdictions)
                                             .executes(ctx -> {
                                                class_3222 p = ((class_2168)ctx.getSource()).method_9207();
                                                String op = StringArgumentType.getString(ctx, "operator");
                                                String cc = StringArgumentType.getString(ctx, "countryCode");
                                                if (ViceJurisdictionService.findStateByCode(cc) == null) {
                                                   p.method_7353(class_2561.method_43470(ViceJurisdictionService.unknownCodeMessage(cc)), false);
                                                   return 0;
                                                } else if (!st.setOperatorCountry(op, p.method_5667(), cc)) {
                                                   p.method_7353(class_2561.method_43470("§cOnly the owner can set this operator country."), false);
                                                   return 0;
                                                } else {
                                                   p.method_7353(class_2561.method_43470("§aOperator country set to §f" + cc.toUpperCase()), false);
                                                   return 1;
                                                }
                                             })
                                       )
                                 )
                           ))
                        .then(
                           class_2170.method_9247("authorize")
                              .then(
                                 class_2170.method_9244("operator", StringArgumentType.word())
                                    .suggests(ViceSuggestionApi::mobileOperators)
                                    .then(
                                       class_2170.method_9244("player", class_2186.method_9305())
                                          .executes(
                                             ctx -> {
                                                class_3222 issuer = ((class_2168)ctx.getSource()).method_9207();
                                                class_3222 target = class_2186.method_9315(ctx, "player");
                                                String op = StringArgumentType.getString(ctx, "operator");
                                                if (!st.authorize(op, issuer.method_5667(), target.method_5667())) {
                                                   issuer.method_7353(class_2561.method_43470("§cOnly the operator owner can authorize staff."), false);
                                                   return 0;
                                                } else {
                                                   issuer.method_7353(
                                                      class_2561.method_43470(
                                                         "§aAuthorized §f" + target.method_5477().getString() + " §afor §f" + st.displayName(op)
                                                      ),
                                                      false
                                                   );
                                                   return 1;
                                                }
                                             }
                                          )
                                    )
                              )
                        ))
                     .then(
                        ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247("roaming")
                                    .then(
                                       class_2170.method_9247("allow")
                                          .then(
                                             class_2170.method_9244("servingOperator", StringArgumentType.word())
                                                .then(
                                                   class_2170.method_9244("guestOperator", StringArgumentType.word())
                                                      .then(
                                                         class_2170.method_9244("maxNetwork", StringArgumentType.word())
                                                            .executes(
                                                               ctx -> {
                                                                  class_3222 p = ((class_2168)ctx.getSource()).method_9207();
                                                                  String serving = StringArgumentType.getString(ctx, "servingOperator");
                                                                  String guest = StringArgumentType.getString(ctx, "guestOperator");
                                                                  String maxNetwork = StringArgumentType.getString(ctx, "maxNetwork");
                                                                  if (!st.setRoamingAccessAllowed(serving, p.method_5667(), guest, maxNetwork)) {
                                                                     p.method_7353(
                                                                        class_2561.method_43470(
                                                                           "§cCould not create roaming agreement. The serving operator must authorize this."
                                                                        ),
                                                                        false
                                                                     );
                                                                     return 0;
                                                                  } else {
                                                                     p.method_7353(
                                                                        class_2561.method_43470(
                                                                           "§aRoaming access allowed: §f"
                                                                              + st.displayName(serving)
                                                                              + " §7allows §f"
                                                                              + st.displayName(guest)
                                                                              + " §7up to §f"
                                                                              + MobileState.normalizeNetwork(maxNetwork)
                                                                        ),
                                                                        false
                                                                     );
                                                                     return 1;
                                                                  }
                                                               }
                                                            )
                                                      )
                                                )
                                          )
                                    ))
                                 .then(
                                    class_2170.method_9247("agree")
                                       .then(
                                          class_2170.method_9244("servingOperator", StringArgumentType.word())
                                             .then(
                                                class_2170.method_9244("guestOperator", StringArgumentType.word())
                                                   .then(
                                                      class_2170.method_9244("maxNetwork", StringArgumentType.word())
                                                         .executes(
                                                            ctx -> {
                                                               class_3222 p = ((class_2168)ctx.getSource()).method_9207();
                                                               String serving = StringArgumentType.getString(ctx, "servingOperator");
                                                               String guest = StringArgumentType.getString(ctx, "guestOperator");
                                                               String maxNetwork = StringArgumentType.getString(ctx, "maxNetwork");
                                                               if (!st.setRoamingAccessAllowed(serving, p.method_5667(), guest, maxNetwork)) {
                                                                  p.method_7353(
                                                                     class_2561.method_43470(
                                                                        "§cCould not create roaming agreement. The serving operator must authorize this."
                                                                     ),
                                                                     false
                                                                  );
                                                                  return 0;
                                                               } else {
                                                                  p.method_7353(
                                                                     class_2561.method_43470(
                                                                        "§aRoaming access allowed: §f"
                                                                           + st.displayName(serving)
                                                                           + " §7allows §f"
                                                                           + st.displayName(guest)
                                                                           + " §7up to §f"
                                                                           + MobileState.normalizeNetwork(maxNetwork)
                                                                     ),
                                                                     false
                                                                  );
                                                                  return 1;
                                                               }
                                                            }
                                                         )
                                                   )
                                             )
                                       )
                                 ))
                              .then(
                                 class_2170.method_9247("remove")
                                    .then(
                                       class_2170.method_9244("servingOperator", StringArgumentType.word())
                                          .then(class_2170.method_9244("guestOperator", StringArgumentType.word()).executes(ctx -> {
                                             class_3222 p = ((class_2168)ctx.getSource()).method_9207();
                                             String serving = StringArgumentType.getString(ctx, "servingOperator");
                                             String guest = StringArgumentType.getString(ctx, "guestOperator");
                                             if (!st.removeRoamingAccessAllowed(serving, p.method_5667(), guest)) {
                                                p.method_7353(
                                                   class_2561.method_43470("§cCould not remove roaming agreement. The serving operator must authorize this."),
                                                   false
                                                );
                                                return 0;
                                             } else {
                                                p.method_7353(class_2561.method_43470("§eRoaming agreement removed."), false);
                                                return 1;
                                             }
                                          }))
                                    )
                              ))
                           .then(
                              class_2170.method_9247("list")
                                 .executes(
                                    ctx -> {
                                       st.roamingAgreements
                                          .values()
                                          .forEach(
                                             ag -> ((class_2168)ctx.getSource())
                                                .method_9226(
                                                   () -> class_2561.method_43470(
                                                      st.displayName(ag.foreignOperator)
                                                         + " allows "
                                                         + st.displayName(ag.homeOperator)
                                                         + " max="
                                                         + ag.maxNetwork
                                                         + " active="
                                                         + ag.active
                                                   ),
                                                   false
                                                )
                                          );
                                       return 1;
                                    }
                                 )
                           )
                     ))
                  .then(class_2170.method_9247("gui").executes(ctx -> {
                     MobileGui.openOperator(((class_2168)ctx.getSource()).method_9207());
                     return 1;
                  })))
               .then(
                  class_2170.method_9247("list")
                     .executes(
                        ctx -> {
                           st.operators
                              .values()
                              .forEach(
                                 op -> ((class_2168)ctx.getSource())
                                    .method_9226(() -> class_2561.method_43470(op.name + " → " + op.displayName + " [" + op.countryCode + "]"), false)
                              );
                           return 1;
                        }
                     )
               ))
            .then(
               class_2170.method_9247("dm")
                  .then(
                     class_2170.method_9244("operator", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::mobileOperators)
                        .then(
                           class_2170.method_9244("number", StringArgumentType.word())
                              .suggests(ViceSuggestionApi::sims)
                              .then(class_2170.method_9244("message", StringArgumentType.greedyString()).executes(ctx -> {
                                 class_3222 issuer = ((class_2168)ctx.getSource()).method_9207();
                                 String op = StringArgumentType.getString(ctx, "operator");
                                 String number = StringArgumentType.getString(ctx, "number");
                                 String message = StringArgumentType.getString(ctx, "message");
                                 if (!st.sendOperatorDm(op, issuer.method_5667(), number, message)) {
                                    issuer.method_7353(class_2561.method_43470("§cCould not send operator DM. Check authorization/operator/number."), false);
                                    return 0;
                                 } else {
                                    issuer.method_7353(class_2561.method_43470("§aOperator DM sent/queued to §f" + number), false);
                                    return 1;
                                 }
                              }))
                        )
                  )
            )
      );
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247("mobile")
               .then(
                  ((LiteralArgumentBuilder)class_2170.method_9247("operator")
                        .then(
                           class_2170.method_9247("create")
                              .then(
                                 class_2170.method_9244("displayName", StringArgumentType.string())
                                    .then(
                                       class_2170.method_9244("jurisdictionCode", StringArgumentType.word())
                                          .suggests(MobileCommands::suggestJurisdictions)
                                          .executes(ctx -> {
                                             class_3222 p = ((class_2168)ctx.getSource()).method_9207();
                                             String code = StringArgumentType.getString(ctx, "jurisdictionCode");
                                             if (ViceJurisdictionService.findStateByCode(code) == null) {
                                                p.method_7353(class_2561.method_43470(ViceJurisdictionService.unknownCodeMessage(code)), false);
                                                return 0;
                                             } else {
                                                String displayName = StringArgumentType.getString(ctx, "displayName");
                                                if (!st.createOperatorInJurisdiction(displayName, p.method_5667(), code)) {
                                                   p.method_7353(
                                                      class_2561.method_43470("§cCould not create operator. Company/operator may already exist."), false
                                                   );
                                                   return 0;
                                                } else {
                                                   p.method_7353(
                                                      class_2561.method_43470(
                                                         "§aCreated Core company/operator §f" + displayName + " §7in §f" + code.toUpperCase()
                                                      ),
                                                      false
                                                   );
                                                   return 1;
                                                }
                                             }
                                          })
                                    )
                              )
                        ))
                     .then(
                        class_2170.method_9247("list")
                           .executes(
                              ctx -> {
                                 st.operators
                                    .values()
                                    .forEach(
                                       op -> ((class_2168)ctx.getSource())
                                          .method_9226(
                                             () -> class_2561.method_43470(
                                                op.name + " -> " + op.displayName + " [" + op.countryCode + "] core=" + op.coreCompanyId
                                             ),
                                             false
                                          )
                                    );
                                 return 1;
                              }
                           )
                     )
               ))
            .then(
               ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247("sim")
                           .then(
                              class_2170.method_9247("transfer")
                                 .then(
                                    class_2170.method_9244("number", StringArgumentType.word())
                                       .suggests(ViceSuggestionApi::sims)
                                       .then(
                                          class_2170.method_9244("player", class_2186.method_9305())
                                             .executes(
                                                ctx -> simTransfer(
                                                   ((class_2168)ctx.getSource()).method_9207(),
                                                   class_2186.method_9315(ctx, "player"),
                                                   st,
                                                   StringArgumentType.getString(ctx, "number")
                                                )
                                             )
                                       )
                                 )
                           ))
                        .then(
                           class_2170.method_9247("lock")
                              .then(
                                 class_2170.method_9244("number", StringArgumentType.word())
                                    .suggests(ViceSuggestionApi::sims)
                                    .executes(
                                       ctx -> simLock(((class_2168)ctx.getSource()).method_9207(), st, StringArgumentType.getString(ctx, "number"), true)
                                    )
                              )
                        ))
                     .then(
                        class_2170.method_9247("unlock")
                           .then(
                              class_2170.method_9244("number", StringArgumentType.word())
                                 .suggests(ViceSuggestionApi::sims)
                                 .executes(ctx -> simLock(((class_2168)ctx.getSource()).method_9207(), st, StringArgumentType.getString(ctx, "number"), false))
                           )
                     ))
                  .then(
                     class_2170.method_9247("report-stolen")
                        .then(
                           class_2170.method_9244("number", StringArgumentType.word())
                              .suggests(ViceSuggestionApi::sims)
                              .executes(ctx -> simStolen(((class_2168)ctx.getSource()).method_9207(), st, StringArgumentType.getString(ctx, "number")))
                        )
                  )
            )
      );
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247("mobile-country")
               .then(
                  class_2170.method_9247("callingcode")
                     .then(
                        class_2170.method_9244("countryCode", StringArgumentType.word())
                           .suggests(MobileCommands::suggestJurisdictions)
                           .then(
                              class_2170.method_9244("callingCode", StringArgumentType.word())
                                 .executes(
                                    ctx -> {
                                       String cc = StringArgumentType.getString(ctx, "countryCode");
                                       String code = StringArgumentType.getString(ctx, "callingCode");
                                       if (!st.setCountryCallingCode(cc, code)) {
                                          ((class_2168)ctx.getSource()).method_9213(class_2561.method_43470("Invalid country/calling code."));
                                          return 0;
                                       } else {
                                          ((class_2168)ctx.getSource())
                                             .method_9226(
                                                () -> class_2561.method_43470(
                                                   "§aCalling code set: §f"
                                                      + MobileState.normalizeCountryCode(cc)
                                                      + " = +"
                                                      + MobileState.normalizeCallingCode(code)
                                                ),
                                                false
                                             );
                                          return 1;
                                       }
                                    }
                                 )
                           )
                     )
               ))
            .then(class_2170.method_9247("list").executes(ctx -> {
               st.countryCallingCodes
                  .forEach((cc, code) -> ((class_2168)ctx.getSource()).method_9226(() -> class_2561.method_43470(cc + " = +" + code), false));
               return 1;
            }))
      );
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247("plan")
                  .then(
                     class_2170.method_9247("create")
                        .then(
                           class_2170.method_9244("operator", StringArgumentType.word())
                              .suggests(ViceSuggestionApi::mobileOperators)
                              .then(
                                 class_2170.method_9244("name", StringArgumentType.word())
                                    .then(
                                       class_2170.method_9244("dmLimit", StringArgumentType.word())
                                          .then(
                                             class_2170.method_9244("dataMb", StringArgumentType.word())
                                                .then(
                                                   class_2170.method_9244("internet", BoolArgumentType.bool())
                                                      .then(
                                                         class_2170.method_9244("network", StringArgumentType.word())
                                                            .suggests(MobileCommands::suggestNetworks)
                                                            .executes(ctx -> {
                                                               class_3222 p = ((class_2168)ctx.getSource()).method_9207();
                                                               String op = StringArgumentType.getString(ctx, "operator");
                                                               String name = StringArgumentType.getString(ctx, "name");
                                                               MobileState.Limit dm = MobileState.Limit.parse(StringArgumentType.getString(ctx, "dmLimit"));
                                                               MobileState.Limit data = MobileState.Limit.parse(StringArgumentType.getString(ctx, "dataMb"));
                                                               boolean internet = BoolArgumentType.getBool(ctx, "internet");
                                                               String network = StringArgumentType.getString(ctx, "network");
                                                               if (!st.createPlan(op, p.method_5667(), name, dm, data, network, internet)) {
                                                                  p.method_7353(class_2561.method_43470("§cNot authorized or operator missing."), false);
                                                                  return 0;
                                                               } else {
                                                                  p.method_7353(class_2561.method_43470("§aPlan saved: §f" + name), false);
                                                                  return 1;
                                                               }
                                                            })
                                                      )
                                                )
                                          )
                                    )
                              )
                        )
                  ))
               .then(
                  class_2170.method_9247("roaming")
                     .then(
                        class_2170.method_9244("operator", StringArgumentType.word())
                           .suggests(ViceSuggestionApi::mobileOperators)
                           .then(
                              class_2170.method_9244("plan", StringArgumentType.word())
                                 .suggests(MobileCommands::suggestPlans)
                                 .then(
                                    class_2170.method_9244("mode", StringArgumentType.word())
                                       .then(
                                          class_2170.method_9244("dailyFee", IntegerArgumentType.integer(0))
                                             .then(
                                                class_2170.method_9244("dataFee", IntegerArgumentType.integer(0))
                                                   .then(class_2170.method_9244("likeHome", BoolArgumentType.bool()).executes(ctx -> {
                                                      class_3222 p = ((class_2168)ctx.getSource()).method_9207();
                                                      String op = StringArgumentType.getString(ctx, "operator");
                                                      String plan = StringArgumentType.getString(ctx, "plan");
                                                      String mode = StringArgumentType.getString(ctx, "mode");
                                                      int daily = IntegerArgumentType.getInteger(ctx, "dailyFee");
                                                      int dataFee = IntegerArgumentType.getInteger(ctx, "dataFee");
                                                      boolean likeHome = BoolArgumentType.getBool(ctx, "likeHome");
                                                      if (!st.setPlanRoaming(op, p.method_5667(), plan, mode, daily, dataFee, likeHome)) {
                                                         p.method_7353(
                                                            class_2561.method_43470("§cCould not set roaming. Check authorization/operator/plan."), false
                                                         );
                                                         return 0;
                                                      } else {
                                                         p.method_7353(class_2561.method_43470("§aRoaming updated for §f" + plan), false);
                                                         return 1;
                                                      }
                                                   }))
                                             )
                                       )
                                 )
                           )
                     )
               ))
            .then(
               class_2170.method_9247("list")
                  .executes(
                     ctx -> {
                        st.plans
                           .values()
                           .forEach(
                              pl -> ((class_2168)ctx.getSource())
                                 .method_9226(
                                    () -> class_2561.method_43470(
                                       pl.operator
                                          + ":"
                                          + pl.name
                                          + " DM="
                                          + pl.dmLimit.display()
                                          + " DATA="
                                          + pl.dataLimit.display()
                                          + " NET="
                                          + pl.maxNetwork
                                          + " ROAM="
                                          + pl.roamingMode
                                    ),
                                    false
                                 )
                           );
                        return 1;
                     }
                  )
            )
      );
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247(
                                                      "sim"
                                                   )
                                                   .then(
                                                      class_2170.method_9247("issue")
                                                         .then(
                                                            class_2170.method_9244("operator", StringArgumentType.word())
                                                               .suggests(ViceSuggestionApi::mobileOperators)
                                                               .then(
                                                                  class_2170.method_9244("player", class_2186.method_9305())
                                                                     .then(
                                                                        class_2170.method_9244("plan", StringArgumentType.word())
                                                                           .suggests(MobileCommands::suggestPlans)
                                                                           .then(
                                                                              class_2170.method_9244("number", StringArgumentType.word())
                                                                                 .suggests(ViceSuggestionApi::sims)
                                                                                 .executes(
                                                                                    ctx -> issueSim(
                                                                                       ((class_2168)ctx.getSource()).method_9207(),
                                                                                       class_2186.method_9315(ctx, "player"),
                                                                                       st,
                                                                                       StringArgumentType.getString(ctx, "operator"),
                                                                                       StringArgumentType.getString(ctx, "plan"),
                                                                                       StringArgumentType.getString(ctx, "number")
                                                                                    )
                                                                                 )
                                                                           )
                                                                     )
                                                               )
                                                         )
                                                   ))
                                                .then(
                                                   class_2170.method_9247("issueauto")
                                                      .then(
                                                         class_2170.method_9244("operator", StringArgumentType.word())
                                                            .suggests(ViceSuggestionApi::mobileOperators)
                                                            .then(
                                                               class_2170.method_9244("player", class_2186.method_9305())
                                                                  .then(
                                                                     class_2170.method_9244("plan", StringArgumentType.word())
                                                                        .suggests(MobileCommands::suggestPlans)
                                                                        .executes(
                                                                           ctx -> issueSim(
                                                                              ((class_2168)ctx.getSource()).method_9207(),
                                                                              class_2186.method_9315(ctx, "player"),
                                                                              st,
                                                                              StringArgumentType.getString(ctx, "operator"),
                                                                              StringArgumentType.getString(ctx, "plan"),
                                                                              null
                                                                           )
                                                                        )
                                                                  )
                                                            )
                                                      )
                                                ))
                                             .then(
                                                class_2170.method_9247("reissue")
                                                   .then(
                                                      class_2170.method_9244("operator", StringArgumentType.word())
                                                         .suggests(ViceSuggestionApi::mobileOperators)
                                                         .then(
                                                            class_2170.method_9244("player", class_2186.method_9305())
                                                               .then(
                                                                  class_2170.method_9244("number", StringArgumentType.word())
                                                                     .suggests(ViceSuggestionApi::sims)
                                                                     .executes(
                                                                        ctx -> {
                                                                           class_3222 issuer = ((class_2168)ctx.getSource()).method_9207();
                                                                           class_3222 target = class_2186.method_9315(ctx, "player");
                                                                           String op = StringArgumentType.getString(ctx, "operator");
                                                                           String number = StringArgumentType.getString(ctx, "number");
                                                                           MobileState.Sim sim = st.reissueSim(
                                                                              op, issuer.method_5667(), target.method_5667(), number
                                                                           );
                                                                           if (sim == null) {
                                                                              issuer.method_7353(class_2561.method_43470("§cCould not reissue SIM."), false);
                                                                              return 0;
                                                                           } else {
                                                                              target.method_31548()
                                                                                 .method_7394(
                                                                                    SimCardItem.create(
                                                                                       sim.number, sim.operator, sim.plan, sim.owner, sim.enabled, null
                                                                                    )
                                                                                 );
                                                                              target.method_7353(
                                                                                 class_2561.method_43470(
                                                                                    "§aReissued SIM: §f"
                                                                                       + sim.number
                                                                                       + " §7("
                                                                                       + st.displayName(sim.operator)
                                                                                       + " / "
                                                                                       + sim.plan
                                                                                       + ")"
                                                                                 ),
                                                                                 false
                                                                              );
                                                                              return 1;
                                                                           }
                                                                        }
                                                                     )
                                                               )
                                                         )
                                                   )
                                             ))
                                          .then(
                                             class_2170.method_9247("resetlimits")
                                                .then(
                                                   class_2170.method_9244("operator", StringArgumentType.word())
                                                      .suggests(ViceSuggestionApi::mobileOperators)
                                                      .then(
                                                         class_2170.method_9244("number", StringArgumentType.word())
                                                            .suggests(ViceSuggestionApi::sims)
                                                            .executes(
                                                               ctx -> {
                                                                  class_3222 p = ((class_2168)ctx.getSource()).method_9207();
                                                                  if (!st.resetSimLimits(
                                                                     StringArgumentType.getString(ctx, "operator"),
                                                                     p.method_5667(),
                                                                     StringArgumentType.getString(ctx, "number")
                                                                  )) {
                                                                     p.method_7353(class_2561.method_43470("§cCould not reset limits."), false);
                                                                     return 0;
                                                                  } else {
                                                                     p.method_7353(class_2561.method_43470("§aReset plan limits."), false);
                                                                     return 1;
                                                                  }
                                                               }
                                                            )
                                                      )
                                                )
                                          ))
                                       .then(
                                          class_2170.method_9247("deactivate")
                                             .then(
                                                class_2170.method_9244("operator", StringArgumentType.word())
                                                   .suggests(ViceSuggestionApi::mobileOperators)
                                                   .then(
                                                      class_2170.method_9244("number", StringArgumentType.word())
                                                         .suggests(ViceSuggestionApi::sims)
                                                         .executes(
                                                            ctx -> {
                                                               class_3222 p = ((class_2168)ctx.getSource()).method_9207();
                                                               if (!st.setSimEnabled(
                                                                  StringArgumentType.getString(ctx, "operator"),
                                                                  p.method_5667(),
                                                                  StringArgumentType.getString(ctx, "number"),
                                                                  false
                                                               )) {
                                                                  p.method_7353(class_2561.method_43470("§cCould not deactivate SIM."), false);
                                                                  return 0;
                                                               } else {
                                                                  p.method_7353(class_2561.method_43470("§eSIM deactivated."), false);
                                                                  return 1;
                                                               }
                                                            }
                                                         )
                                                   )
                                             )
                                       ))
                                    .then(
                                       class_2170.method_9247("activate")
                                          .then(
                                             class_2170.method_9244("operator", StringArgumentType.word())
                                                .suggests(ViceSuggestionApi::mobileOperators)
                                                .then(
                                                   class_2170.method_9244("number", StringArgumentType.word())
                                                      .suggests(ViceSuggestionApi::sims)
                                                      .executes(
                                                         ctx -> {
                                                            class_3222 p = ((class_2168)ctx.getSource()).method_9207();
                                                            if (!st.setSimEnabled(
                                                               StringArgumentType.getString(ctx, "operator"),
                                                               p.method_5667(),
                                                               StringArgumentType.getString(ctx, "number"),
                                                               true
                                                            )) {
                                                               p.method_7353(class_2561.method_43470("§cCould not activate SIM."), false);
                                                               return 0;
                                                            } else {
                                                               p.method_7353(class_2561.method_43470("§aSIM activated."), false);
                                                               return 1;
                                                            }
                                                         }
                                                      )
                                                )
                                          )
                                    ))
                                 .then(
                                    class_2170.method_9247("transfer")
                                       .then(
                                          class_2170.method_9244("number", StringArgumentType.word())
                                             .suggests(ViceSuggestionApi::sims)
                                             .then(
                                                class_2170.method_9244("player", class_2186.method_9305())
                                                   .executes(
                                                      ctx -> simTransfer(
                                                         ((class_2168)ctx.getSource()).method_9207(),
                                                         class_2186.method_9315(ctx, "player"),
                                                         st,
                                                         StringArgumentType.getString(ctx, "number")
                                                      )
                                                   )
                                             )
                                       )
                                 ))
                              .then(
                                 class_2170.method_9247("lock")
                                    .then(
                                       class_2170.method_9244("number", StringArgumentType.word())
                                          .suggests(ViceSuggestionApi::sims)
                                          .executes(
                                             ctx -> simLock(((class_2168)ctx.getSource()).method_9207(), st, StringArgumentType.getString(ctx, "number"), true)
                                          )
                                    )
                              ))
                           .then(
                              class_2170.method_9247("unlock")
                                 .then(
                                    class_2170.method_9244("number", StringArgumentType.word())
                                       .suggests(ViceSuggestionApi::sims)
                                       .executes(
                                          ctx -> simLock(((class_2168)ctx.getSource()).method_9207(), st, StringArgumentType.getString(ctx, "number"), false)
                                       )
                                 )
                           ))
                        .then(
                           class_2170.method_9247("report-stolen")
                              .then(
                                 class_2170.method_9244("number", StringArgumentType.word())
                                    .suggests(ViceSuggestionApi::sims)
                                    .executes(ctx -> simStolen(((class_2168)ctx.getSource()).method_9207(), st, StringArgumentType.getString(ctx, "number")))
                              )
                        ))
                     .then(
                        ((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247("slot")
                                 .then(
                                    class_2170.method_9247("insert")
                                       .then(class_2170.method_9244("number", StringArgumentType.word()).suggests(ViceSuggestionApi::sims).executes(ctx -> {
                                          class_3222 p = ((class_2168)ctx.getSource()).method_9207();
                                          String number = StringArgumentType.getString(ctx, "number");
                                          if (!st.insertSimFromInventory(p, number)) {
                                             p.method_7353(class_2561.method_43470("§cCould not insert SIM."), false);
                                             return 0;
                                          } else {
                                             p.method_7353(class_2561.method_43470("§aSIM slot active: §f" + number), false);
                                             return 1;
                                          }
                                       }))
                                 ))
                              .then(class_2170.method_9247("remove").executes(ctx -> {
                                 class_3222 p = ((class_2168)ctx.getSource()).method_9207();
                                 if (!st.removeSimToInventory(p)) {
                                    p.method_7353(class_2561.method_43470("§cNo SIM is inserted."), false);
                                    return 0;
                                 } else {
                                    p.method_7353(class_2561.method_43470("§eSIM removed from slot."), false);
                                    return 1;
                                 }
                              })))
                           .then(class_2170.method_9247("repair").executes(ctx -> {
                              class_3222 p = ((class_2168)ctx.getSource()).method_9207();
                              if (!st.repairActiveSimFromInventory(p)) {
                                 p.method_7353(class_2561.method_43470("§cNo owned SIM card item found in your inventory to insert/repair."), false);
                                 return 0;
                              } else {
                                 p.method_7353(class_2561.method_43470("§aSIM slot repaired from inventory item."), false);
                                 return 1;
                              }
                           }))
                     ))
                  .then(
                     class_2170.method_9247("use")
                        .then(
                           class_2170.method_9244("number", StringArgumentType.word())
                              .suggests(ViceSuggestionApi::sims)
                              .executes(
                                 ctx -> {
                                    ((class_2168)ctx.getSource())
                                       .method_9207()
                                       .method_7353(class_2561.method_43470("§cRight-click the SIM card item in your hand to insert it."), false);
                                    return 0;
                                 }
                              )
                        )
                  ))
               .then(class_2170.method_9247("clear").executes(ctx -> {
                  class_3222 p = ((class_2168)ctx.getSource()).method_9207();
                  st.removeSimToInventory(p);
                  p.method_7353(class_2561.method_43470("§eSIM removed from slot."), false);
                  return 1;
               })))
            .then(
               class_2170.method_9247("list")
                  .executes(
                     ctx -> {
                        class_3222 p = ((class_2168)ctx.getSource()).method_9207();
                        st.simsByNumber
                           .values()
                           .stream()
                           .filter(s -> s.owner.equals(p.method_5667()))
                           .forEach(s -> p.method_7353(class_2561.method_43470("§b" + s.number + " §7" + st.displayName(s.operator) + " / " + s.plan), false));
                        return 1;
                     }
                  )
            )
      );
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247("phone").then(class_2170.method_9247("gui").executes(ctx -> {
               MobileGui.openPhone(((class_2168)ctx.getSource()).method_9207());
               return 1;
            })))
            .executes(
               ctx -> {
                  class_3222 p = ((class_2168)ctx.getSource()).method_9207();
                  MobileState.ConnectionInfo info = st.connection(p, ((class_2168)ctx.getSource()).method_9225());
                  MobileState.Sim sim = st.activeSim(p);
                  p.method_7353(
                     class_2561.method_43470(
                        "§b"
                           + (
                              info.reason() == null
                                 ? st.displayName(info.operator())
                                    + " "
                                    + info.networkType()
                                    + " "
                                    + info.signal()
                                    + "% Internet="
                                    + info.internet()
                                    + " DM="
                                    + info.dm()
                                    + (info.roaming() ? " ROAMING on " + st.displayName(info.servingOperator()) + " [" + info.roamingCountryCode() + "]" : "")
                                 : info.reason()
                           )
                     ),
                     false
                  );
                  if (sim != null) {
                     p.method_7353(class_2561.method_43470("§7Number: §f" + sim.number + " §7Plan: §f" + sim.plan), false);
                  }

                  return 1;
               }
            )
      );
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247("contact")
               .then(
                  class_2170.method_9247("add")
                     .then(
                        class_2170.method_9244("name", StringArgumentType.word())
                           .then(class_2170.method_9244("number", StringArgumentType.word()).suggests(ViceSuggestionApi::sims).executes(ctx -> {
                              class_3222 p = ((class_2168)ctx.getSource()).method_9207();
                              MobileState.Sim sim = st.activeSim(p);
                              if (sim == null) {
                                 p.method_7353(class_2561.method_43470("§cNo active SIM."), false);
                                 return 0;
                              } else {
                                 sim.contacts.put(StringArgumentType.getString(ctx, "name"), StringArgumentType.getString(ctx, "number"));
                                 st.save();
                                 p.method_7353(class_2561.method_43470("§aSaved contact."), false);
                                 return 1;
                              }
                           }))
                     )
               ))
            .then(class_2170.method_9247("list").executes(ctx -> {
               class_3222 p = ((class_2168)ctx.getSource()).method_9207();
               MobileState.Sim sim = st.activeSim(p);
               if (sim == null) {
                  p.method_7353(class_2561.method_43470("§cNo active SIM."), false);
                  return 0;
               } else {
                  sim.contacts.forEach((n, num) -> {
                     String resolved = st.resolveDialedNumber(sim, num);
                     p.method_7353(class_2561.method_43470("§b" + n + " §7→ §f" + (resolved == null ? num : st.formatNumberForViewer(sim, resolved))), false);
                  });
                  return 1;
               }
            }))
      );
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247("antenna")
                     .then(
                        class_2170.method_9247("bind")
                           .then(
                              class_2170.method_9244("operator", StringArgumentType.word())
                                 .suggests(ViceSuggestionApi::mobileOperators)
                                 .then(
                                    class_2170.method_9244("network", StringArgumentType.word())
                                       .suggests(MobileCommands::suggestNetworks)
                                       .executes(
                                          ctx -> antennaSetup(
                                             ((class_2168)ctx.getSource()).method_9207(),
                                             st,
                                             ((class_2168)ctx.getSource()).method_9225(),
                                             StringArgumentType.getString(ctx, "operator"),
                                             StringArgumentType.getString(ctx, "network"),
                                             0
                                          )
                                       )
                                 )
                           )
                     ))
                  .then(
                     class_2170.method_9247("setup")
                        .then(
                           class_2170.method_9244("operator", StringArgumentType.word())
                              .suggests(ViceSuggestionApi::mobileOperators)
                              .then(
                                 class_2170.method_9244("network", StringArgumentType.word())
                                    .suggests(MobileCommands::suggestNetworks)
                                    .then(
                                       class_2170.method_9244("upgrades", IntegerArgumentType.integer(0, 64))
                                          .executes(
                                             ctx -> antennaSetup(
                                                ((class_2168)ctx.getSource()).method_9207(),
                                                st,
                                                ((class_2168)ctx.getSource()).method_9225(),
                                                StringArgumentType.getString(ctx, "operator"),
                                                StringArgumentType.getString(ctx, "network"),
                                                IntegerArgumentType.getInteger(ctx, "upgrades")
                                             )
                                          )
                                    )
                              )
                        )
                  ))
               .then(
                  class_2170.method_9247("country")
                     .then(class_2170.method_9244("countryCode", StringArgumentType.word()).suggests(MobileCommands::suggestJurisdictions).executes(ctx -> {
                        class_3222 p = ((class_2168)ctx.getSource()).method_9207();
                        String cc = StringArgumentType.getString(ctx, "countryCode");
                        if (ViceJurisdictionService.findStateByCode(cc) == null) {
                           p.method_7353(class_2561.method_43470(ViceJurisdictionService.unknownCodeMessage(cc)), false);
                           return 0;
                        } else {
                           class_2338 target = targetedAntennaPos(p);
                           if (target != null && st.setAntennaCountry(((class_2168)ctx.getSource()).method_9225(), target, p.method_5667(), cc)) {
                              p.method_7353(class_2561.method_43470("§aAntenna country set to §f" + cc.toUpperCase()), false);
                              return 1;
                           } else {
                              p.method_7353(class_2561.method_43470("§cLook at an antenna controller you are authorized for."), false);
                              return 0;
                           }
                        }
                     }))
               ))
            .then(
               class_2170.method_9247("list")
                  .executes(
                     ctx -> {
                        st.antennas
                           .forEach(
                              a -> ((class_2168)ctx.getSource())
                                 .method_9226(
                                    () -> class_2561.method_43470(
                                       st.displayName(a.operator())
                                          + " "
                                          + a.networkType()
                                          + " ["
                                          + a.countryCode()
                                          + "] pos="
                                          + a.pos().method_23854()
                                          + " upgrades="
                                          + a.diamonds()
                                          + "/64 range="
                                          + a.range()
                                          + "/"
                                          + st.maxRangeForNetwork(a.networkType())
                                    ),
                                    false
                                 )
                           );
                        return 1;
                     }
                  )
            )
      );
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247(
                                          "internet"
                                       )
                                       .executes(ctx -> internetStatus((class_2168)ctx.getSource(), st)))
                                    .then(class_2170.method_9247("status").executes(ctx -> internetStatus((class_2168)ctx.getSource(), st))))
                                 .then(class_2170.method_9247("usage").executes(ctx -> internetUsage((class_2168)ctx.getSource(), st))))
                              .then(class_2170.method_9247("services").executes(ctx -> internetServices((class_2168)ctx.getSource()))))
                           .then(class_2170.method_9247("speedtest").executes(ctx -> internetSpeedtest((class_2168)ctx.getSource(), st))))
                        .then(
                           class_2170.method_9247("ping")
                              .then(
                                 class_2170.method_9244("service", StringArgumentType.word())
                                    .suggests(MobileCommands::suggestInternetServices)
                                    .executes(ctx -> internetPing((class_2168)ctx.getSource(), st, StringArgumentType.getString(ctx, "service")))
                              )
                        ))
                     .then(
                        class_2170.method_9247("browse")
                           .then(
                              class_2170.method_9244("site", StringArgumentType.word())
                                 .suggests(MobileCommands::suggestSites)
                                 .executes(ctx -> internetBrowse((class_2168)ctx.getSource(), st, StringArgumentType.getString(ctx, "site")))
                           )
                     ))
                  .then(
                     class_2170.method_9247("download")
                        .then(
                           class_2170.method_9244("mb", IntegerArgumentType.integer(1, 100000))
                              .executes(ctx -> internetTransfer((class_2168)ctx.getSource(), st, IntegerArgumentType.getInteger(ctx, "mb"), true))
                        )
                  ))
               .then(
                  class_2170.method_9247("upload")
                     .then(
                        class_2170.method_9244("mb", IntegerArgumentType.integer(1, 100000))
                           .executes(ctx -> internetTransfer((class_2168)ctx.getSource(), st, IntegerArgumentType.getInteger(ctx, "mb"), false))
                     )
               ))
            .then(
               class_2170.method_9247("stream")
                  .then(
                     class_2170.method_9244("quality", StringArgumentType.word())
                        .suggests(MobileCommands::suggestStreamQuality)
                        .executes(ctx -> internetStream((class_2168)ctx.getSource(), st, StringArgumentType.getString(ctx, "quality")))
                  )
            )
      );
      d.register(
         (LiteralArgumentBuilder)class_2170.method_9247("dm")
            .then(
               class_2170.method_9244("target", StringArgumentType.word())
                  .then(
                     class_2170.method_9244("message", StringArgumentType.greedyString())
                        .executes(
                           ctx -> {
                              class_3222 sender = ((class_2168)ctx.getSource()).method_9207();
                              MobileState.Sim from = st.activeSim(sender);
                              if (from == null) {
                                 sender.method_7353(class_2561.method_43470("§cDM failed: no active SIM."), false);
                                 return 0;
                              }

                              MobileState.ConnectionInfo senderInfo = st.connection(sender, ((class_2168)ctx.getSource()).method_9225());
                              if (senderInfo.reason() == null && senderInfo.dm()) {
                                 String target = StringArgumentType.getString(ctx, "target");
                                 String dialed = from.contacts.getOrDefault(target, target);
                                 String to = st.resolveDialedNumber(from, dialed);
                                 MobileState.Sim targetSim = to == null ? null : st.simsByNumber.get(to);
                                 if (targetSim == null) {
                                    sender.method_7353(
                                       class_2561.method_43470("§cDM failed: number does not exist. Use +countrycode or 00countrycode for foreign numbers."),
                                       false
                                    );
                                    return 0;
                                 }

                                 if (!st.consumeDm(from)) {
                                    sender.method_7353(class_2561.method_43470("§cDM failed: DM limit reached."), false);
                                    return 0;
                                 }

                                 String msg = StringArgumentType.getString(ctx, "message");
                                 st.rememberReplyTarget(to, from.number);
                                 class_3222 rec = st.onlineHolder(((class_2168)ctx.getSource()).method_9211(), to);
                                 String shownTarget = st.contactLabelFor(from, to);
                                 String shownSender = st.contactLabelFor(targetSim, from.number);
                                 String line = "§d[DM from "
                                    + shownSender
                                    + " | "
                                    + st.displayName(from.operator)
                                    + " "
                                    + senderInfo.networkType()
                                    + "] §f"
                                    + msg;
                                 if (rec == null) {
                                    st.queueUserDm(to, line);
                                    sender.method_7353(class_2561.method_43470("§d[DM to " + shownTarget + "] §f" + msg + " §7(queued)"), false);
                                 } else {
                                    MobileState.ConnectionInfo recInfo = st.connection(rec, ((class_2168)ctx.getSource()).method_9225());
                                    if (recInfo.reason() == null && recInfo.signal() > 0) {
                                       rec.method_7353(class_2561.method_43470(line), false);
                                       sender.method_7353(class_2561.method_43470("§d[DM to " + shownTarget + "] §f" + msg), false);
                                    } else {
                                       st.queueUserDm(to, line);
                                       sender.method_7353(
                                          class_2561.method_43470("§d[DM to " + shownTarget + "] §f" + msg + " §7(queued until reachable)"), false
                                       );
                                    }
                                 }

                                 if (st.dmLimitJustReached(from)) {
                                    st.operatorNotice(from.number, from.operator, "You have used up your DM limit for this plan.");
                                 }

                                 return 1;
                              } else {
                                 sender.method_7353(
                                    class_2561.method_43470("§cDM failed: " + (senderInfo.reason() != null ? senderInfo.reason() : "plan limit/no DM service")),
                                    false
                                 );
                                 return 0;
                              }
                           }
                        )
                  )
            )
      );
      d.register(
         (LiteralArgumentBuilder)class_2170.method_9247("re")
            .then(
               class_2170.method_9244("message", StringArgumentType.greedyString())
                  .executes(
                     ctx -> {
                        class_3222 sender = ((class_2168)ctx.getSource()).method_9207();
                        MobileState.Sim from = st.activeSim(sender);
                        if (from == null) {
                           sender.method_7353(class_2561.method_43470("§cReply failed: no active SIM."), false);
                           return 0;
                        }

                        String to = st.lastReplyTargetFor(sender);
                        if (to != null && st.simsByNumber.containsKey(to)) {
                           MobileState.ConnectionInfo senderInfo = st.connection(sender, ((class_2168)ctx.getSource()).method_9225());
                           if (senderInfo.reason() == null && senderInfo.dm()) {
                              MobileState.Sim targetSim = st.simsByNumber.get(to);
                              if (!st.consumeDm(from)) {
                                 sender.method_7353(class_2561.method_43470("§cReply failed: DM limit reached."), false);
                                 return 0;
                              }

                              String msg = StringArgumentType.getString(ctx, "message");
                              st.rememberReplyTarget(to, from.number);
                              class_3222 rec = st.onlineHolder(((class_2168)ctx.getSource()).method_9211(), to);
                              String shownTarget = st.contactLabelFor(from, to);
                              String shownSender = st.contactLabelFor(targetSim, from.number);
                              String line = "§d[DM from " + shownSender + " | " + st.displayName(from.operator) + " " + senderInfo.networkType() + "] §f" + msg;
                              if (rec == null) {
                                 st.queueUserDm(to, line);
                                 sender.method_7353(class_2561.method_43470("§d[DM to " + shownTarget + "] §f" + msg + " §7(queued)"), false);
                              } else {
                                 MobileState.ConnectionInfo recInfo = st.connection(rec, ((class_2168)ctx.getSource()).method_9225());
                                 if (recInfo.reason() == null && recInfo.signal() > 0) {
                                    rec.method_7353(class_2561.method_43470(line), false);
                                    sender.method_7353(class_2561.method_43470("§d[DM to " + shownTarget + "] §f" + msg), false);
                                 } else {
                                    st.queueUserDm(to, line);
                                    sender.method_7353(class_2561.method_43470("§d[DM to " + shownTarget + "] §f" + msg + " §7(queued until reachable)"), false);
                                 }
                              }

                              if (st.dmLimitJustReached(from)) {
                                 st.operatorNotice(from.number, from.operator, "You have used up your DM limit for this plan.");
                              }

                              return 1;
                           } else {
                              sender.method_7353(
                                 class_2561.method_43470("§cReply failed: " + (senderInfo.reason() != null ? senderInfo.reason() : "plan limit/no DM service")),
                                 false
                              );
                              return 0;
                           }
                        } else {
                           sender.method_7353(class_2561.method_43470("§cReply failed: nobody has messaged your active SIM yet."), false);
                           return 0;
                        }
                     }
                  )
            )
      );
      ViceCommandRoot.aliases(d, "mobile", "mobile", "sim", "sim", "internet", "internet");
   }

   private static int internetStatus(class_2168 s, MobileState st) throws CommandSyntaxException {
      class_3222 p = s.method_9207();
      MobileState.InternetProfile profile = st.internetProfile(p, s.method_9225());
      MobileOperatorsMod.syncMobileStatus(p);
      MobileState.NetworkProfile net = profile.network();
      String operator = profile.connection().operator() == null
         ? "none"
         : st.displayName(profile.connection().roaming() ? profile.connection().servingOperator() : profile.connection().operator());
      String roaming = profile.connection().roaming() ? " §6ROAMING§7 on home SIM via §f" + st.displayName(profile.connection().servingOperator()) : "";
      p.method_7353(
         class_2561.method_43470(
            "§bInternet status\n§7Operator: §f"
               + operator
               + roaming
               + "\n§7Network: §f"
               + net.networkType()
               + " §7Signal: §f"
               + net.signal()
               + "% §8("
               + net.quality()
               + ")\n§7Estimated speed: §f"
               + fmt(net.downMbps())
               + " Mbps down / "
               + fmt(net.upMbps())
               + " Mbps up\n§7Latency/Reliability: §f"
               + net.latencyMs()
               + " ms / "
               + net.reliability()
               + "%\n§7Data: §f"
               + MobileState.dataAmount(profile.usedMb())
               + " used / "
               + (profile.allowanceMb() < 0 ? "unlimited" : MobileState.dataAmount(profile.allowanceMb()))
               + (profile.reason() == null ? "\n§aInternet usable." : "\n§cInternet unavailable: " + profile.reason())
         ),
         false
      );
      return 1;
   }

   private static int internetUsage(class_2168 s, MobileState st) throws CommandSyntaxException {
      class_3222 p = s.method_9207();
      MobileState.InternetProfile profile = st.internetProfile(p, s.method_9225());
      int remaining = profile.remainingMb();
      p.method_7353(
         class_2561.method_43470(
            "§bMobile data usage\n§7SIM: §f"
               + (profile.simNumber() == null ? "none" : profile.simNumber())
               + " §7Plan: §f"
               + (profile.planName() == null ? "none" : profile.planName())
               + "\n§7Used: §f"
               + MobileState.dataAmount(profile.usedMb())
               + "\n§7Allowance: §f"
               + (profile.allowanceMb() < 0 ? "unlimited" : MobileState.dataAmount(profile.allowanceMb()))
               + "\n§7Remaining: §f"
               + (remaining < 0 ? "unlimited" : MobileState.dataAmount(remaining))
         ),
         false
      );
      return 1;
   }

   private static int internetServices(class_2168 s) {
      s.method_9226(
         () -> class_2561.method_43470(
            "§bInternet services\n§7/internet status §8- network type, signal, estimated speed, data allowance\n§7/internet speedtest §8- consumes 25 MB and reports live effective speed\n§7/internet browse <site> §8- light usage, works on weak networks\n§7/internet download <mb> §8- requires data, stronger signal for large transfers\n§7/internet upload <mb> §8- upload speed is lower and more signal-sensitive\n§7/internet stream <360p|480p|720p|1080p|4k> §8- requires network/signal/data"
         ),
         false
      );
      return 1;
   }

   private static int internetSpeedtest(class_2168 s, MobileState st) throws CommandSyntaxException {
      class_3222 p = s.method_9207();
      MobileState.InternetUseResult use = st.useInternet(p, s.method_9225(), "speedtest", 25, 5, "2G");
      if (!use.success()) {
         p.method_7353(class_2561.method_43470("§cSpeedtest failed: " + use.message()), false);
         return 0;
      } else {
         MobileState.NetworkProfile net = use.profile().network();
         p.method_7353(
            class_2561.method_43470(
               "§bSpeedtest complete §8(consumed 25 MB)\n§7Network: §f"
                  + net.networkType()
                  + " §7Signal: §f"
                  + net.signal()
                  + "% §8("
                  + net.quality()
                  + ")\n§7Download: §f"
                  + fmt(net.downMbps())
                  + " Mbps\n§7Upload: §f"
                  + fmt(net.upMbps())
                  + " Mbps\n§7Latency: §f"
                  + net.latencyMs()
                  + " ms §7Reliability: §f"
                  + net.reliability()
                  + "%\n§7Remaining data: §f"
                  + (use.profile().remainingMb() < 0 ? "unlimited" : MobileState.dataAmount(use.profile().remainingMb()))
            ),
            false
         );
         return 1;
      }
   }

   private static int internetPing(class_2168 s, MobileState st, String service) throws CommandSyntaxException {
      class_3222 p = s.method_9207();
      MobileState.InternetProfile profile = st.internetProfile(p, s.method_9225());
      if (profile.reason() == null && profile.network().signal() > 0) {
         int extra = Math.abs(service.hashCode() % 45);
         p.method_7353(
            class_2561.method_43470(
               "§bPing "
                  + service
                  + ": §f"
                  + (profile.network().latencyMs() + extra)
                  + " ms §7("
                  + profile.network().networkType()
                  + ", "
                  + profile.network().signal()
                  + "% signal, reliability "
                  + profile.network().reliability()
                  + "%)"
            ),
            false
         );
         return 1;
      } else {
         p.method_7353(class_2561.method_43470("§cPing failed: " + (profile.reason() == null ? "No signal." : profile.reason())), false);
         return 0;
      }
   }

   private static int internetBrowse(class_2168 s, MobileState st, String site) throws CommandSyntaxException {
      class_3222 p = s.method_9207();

      int mb = switch (site.toLowerCase(Locale.ROOT)) {
         case "bank", "stocks", "shop", "mail" -> 2;
         case "map", "news" -> 4;
         case "video" -> 15;
         default -> 3;
      };
      MobileState.InternetUseResult use = st.useInternet(p, s.method_9225(), "browse " + site, mb, 8, "2G");
      if (!use.success()) {
         p.method_7353(class_2561.method_43470("§cBrowse failed: " + use.message()), false);
         return 0;
      } else {
         p.method_7353(
            class_2561.method_43470(
               "§aLoaded §f"
                  + site
                  + " §7using §f"
                  + mb
                  + " MB §7over §f"
                  + use.profile().network().networkType()
                  + " §7("
                  + use.profile().network().signal()
                  + "% signal)."
            ),
            false
         );
         return 1;
      }
   }

   private static int internetTransfer(class_2168 s, MobileState st, int mb, boolean download) throws CommandSyntaxException {
      class_3222 p = s.method_9207();
      String service = download ? "download" : "upload";
      int minSignal = mb >= 1024 ? 35 : (mb >= 250 ? 20 : 10);
      String minNetwork = mb >= 2048 ? "4G" : (mb >= 250 ? "3G" : "2G");
      MobileState.InternetUseResult use = st.useInternet(p, s.method_9225(), service, mb, minSignal, minNetwork);
      if (!use.success()) {
         p.method_7353(class_2561.method_43470("§c" + cap(service) + " failed: " + use.message()), false);
         return 0;
      } else {
         double speed = download ? use.profile().network().downMbps() : use.profile().network().upMbps();
         double seconds = speed <= 0.01 ? 9999.0 : mb * 8.0 / speed;
         p.method_7353(
            class_2561.method_43470(
               "§a"
                  + cap(service)
                  + " completed: §f"
                  + MobileState.dataAmount(mb)
                  + "\n§7Effective speed: §f"
                  + fmt(speed)
                  + " Mbps §7Estimated time: §f"
                  + fmt(seconds)
                  + "s\n§7Remaining data: §f"
                  + (use.profile().remainingMb() < 0 ? "unlimited" : MobileState.dataAmount(use.profile().remainingMb()))
            ),
            false
         );
         return 1;
      }
   }

   private static int internetStream(class_2168 s, MobileState st, String quality) throws CommandSyntaxException {
      class_3222 p = s.method_9207();
      String q = quality.toLowerCase(Locale.ROOT);

      int mb = switch (q) {
         case "potato", "144p" -> 12;
         case "240p" -> 25;
         case "360p" -> 60;
         case "480p" -> 120;
         case "720p" -> 300;
         case "1080p" -> 700;
         case "4k", "2160p" -> 2500;
         default -> -1;
      };
      if (mb < 0) {
         p.method_7353(class_2561.method_43470("§cUnknown stream quality. Use potato, 144p, 240p, 360p, 480p, 720p, 1080p, or 4k."), false);
         return 0;
      }

      int minSignal = switch (q) {
         case "potato", "144p" -> 1;
         case "240p" -> 5;
         case "360p" -> 10;
         case "480p" -> 20;
         case "720p" -> 35;
         case "1080p" -> 55;
         default -> 70;
      };

      String minNetwork = switch (q) {
         case "potato", "144p", "240p" -> "2G";
         case "360p", "480p" -> "3G";
         case "720p", "1080p" -> "4G";
         default -> "5G";
      };
      MobileState.InternetUseResult use = st.useInternet(p, s.method_9225(), "stream " + quality, mb, minSignal, minNetwork);
      if (!use.success()) {
         p.method_7353(class_2561.method_43470("§cStream failed: " + use.message()), false);
         return 0;
      } else {
         p.method_7353(
            class_2561.method_43470(
               "§aStream test passed: §f"
                  + quality
                  + " §7for one simulated hour consumed §f"
                  + MobileState.dataAmount(mb)
                  + "§7. Network: §f"
                  + use.profile().network().networkType()
                  + " "
                  + use.profile().network().signal()
                  + "%"
            ),
            false
         );
         return 1;
      }
   }

   private static String fmt(double d) {
      return String.format(Locale.ROOT, "%.2f", d);
   }

   private static String cap(String s) {
      return s != null && !s.isEmpty() ? s.substring(0, 1).toUpperCase(Locale.ROOT) + s.substring(1) : s;
   }

   private static CompletableFuture<Suggestions> suggestInternetServices(CommandContext<class_2168> ctx, SuggestionsBuilder builder) {
      for (String s : new String[]{"bank", "stocks", "shop", "mail", "map", "news", "video"}) {
         builder.suggest(s);
      }

      return builder.buildFuture();
   }

   private static CompletableFuture<Suggestions> suggestSites(CommandContext<class_2168> ctx, SuggestionsBuilder builder) {
      for (String s : new String[]{"bank", "stocks", "shop", "mail", "map", "news", "video"}) {
         builder.suggest(s);
      }

      return builder.buildFuture();
   }

   private static CompletableFuture<Suggestions> suggestStreamQuality(CommandContext<class_2168> ctx, SuggestionsBuilder builder) {
      for (String s : new String[]{"potato", "144p", "240p", "360p", "480p", "720p", "1080p", "4k"}) {
         builder.suggest(s);
      }

      return builder.buildFuture();
   }

   private static int simTransfer(class_3222 actor, class_3222 target, MobileState st, String number) {
      if (!st.transferSim(number, actor.method_5667(), target.method_5667())) {
         actor.method_7353(class_2561.method_43470("§cSIM transfer failed. You must own the SIM or be authorized by its operator."), false);
         return 0;
      } else {
         target.method_31548()
            .method_7394(SimCardItem.create(number, st.simsByNumber.get(number).operator, st.simsByNumber.get(number).plan, target.method_5667(), true, null));
         actor.method_7353(class_2561.method_43470("§aSIM §f" + number + " §atransferred to §f" + target.method_5477().getString()), false);
         target.method_7353(class_2561.method_43470("§aYou received SIM §f" + number + "§a. Insert it with §f/sim slot insert " + number), false);
         return 1;
      }
   }

   private static int simLock(class_3222 actor, MobileState st, String number, boolean locked) {
      if (!st.lockSim(number, actor.method_5667(), locked)) {
         actor.method_7353(
            class_2561.method_43470("§cSIM " + (locked ? "lock" : "unlock") + " failed. You must own the SIM or be authorized by its operator."), false
         );
         return 0;
      } else {
         actor.method_7353(class_2561.method_43470(locked ? "§eSIM locked and disconnected: §f" + number : "§aSIM unlocked: §f" + number), false);
         return 1;
      }
   }

   private static int simStolen(class_3222 actor, MobileState st, String number) {
      if (!st.reportSimStolen(number, actor.method_5667())) {
         actor.method_7353(class_2561.method_43470("§cCould not report SIM stolen. You must own the SIM or be authorized by its operator."), false);
         return 0;
      } else {
         actor.method_7353(class_2561.method_43470("§eSIM reported stolen and locked: §f" + number), false);
         return 1;
      }
   }

   private static int issueSim(class_3222 issuer, class_3222 target, MobileState st, String op, String plan, String number) {
      MobileState.Sim sim = st.issueSim(op, issuer.method_5667(), target.method_5667(), plan, number);
      if (sim == null) {
         issuer.method_7353(class_2561.method_43470("§cCould not issue SIM. Check authorization, plan, or number availability."), false);
         return 0;
      } else {
         target.method_31548().method_7394(SimCardItem.create(sim.number, sim.operator, sim.plan, sim.owner, sim.enabled, null));
         target.method_7353(class_2561.method_43470("§aReceived SIM: §f" + sim.number + " §7(" + st.displayName(sim.operator) + " / " + sim.plan + ")"), false);
         issuer.method_7353(class_2561.method_43470("§aIssued SIM §f" + sim.number + " §ato §f" + target.method_5477().getString()), false);
         return 1;
      }
   }

   private static int antennaSetup(class_3222 p, MobileState st, class_3218 world, String op, String net, int upgrades) {
      class_2338 target = targetedAntennaPos(p);
      if (target == null) {
         p.method_7353(class_2561.method_43470("§cLook directly at an antenna controller block first."), false);
         return 0;
      } else {
         String network = MobileState.normalizeNetwork(net);
         if (!st.addAntenna(op, p.method_5667(), world, target, network, upgrades)) {
            p.method_7353(class_2561.method_43470("§cNot authorized for this operator."), false);
            return 0;
         } else {
            int range = st.calculatedRange(target, network, upgrades);
            p.method_7353(
               class_2561.method_43470(
                  "§aAntenna online: §f"
                     + st.displayName(op)
                     + " "
                     + network
                     + " §7country="
                     + st.countryForOperator(op)
                     + " upgrades="
                     + upgrades
                     + "/64 "
                     + st.upgradeItemNameForNetwork(network)
                     + " range="
                     + range
                     + "/"
                     + st.maxRangeForNetwork(network)
                     + " blocks"
               ),
               false
            );
            return 1;
         }
      }
   }

   private static class_2338 targetedAntennaPos(class_3222 p) {
      return p.method_5745(8.0, 0.0F, false) instanceof class_3965 blockHit ? blockHit.method_17777() : null;
   }

   private static CompletableFuture<Suggestions> suggestPlans(CommandContext<class_2168> ctx, SuggestionsBuilder builder) {
      String operator = null;

      try {
         operator = StringArgumentType.getString(ctx, "operator");
      } catch (Exception var4) {
      }

      String op = operator;
      MobileState.INSTANCE
         .plans
         .values()
         .stream()
         .filter(p -> op == null || op.isBlank() || p.operator.equals(op))
         .map(p -> p.name)
         .distinct()
         .sorted()
         .forEach(builder::suggest);
      return builder.buildFuture();
   }

   private static CompletableFuture<Suggestions> suggestNetworks(CommandContext<class_2168> ctx, SuggestionsBuilder builder) {
      for (String n : new String[]{"2G", "3G", "4G", "5G"}) {
         builder.suggest(n);
      }

      return builder.buildFuture();
   }

   private static CompletableFuture<Suggestions> suggestJurisdictions(CommandContext<class_2168> ctx, SuggestionsBuilder builder) {
      ViceJurisdictionService.codes().forEach(builder::suggest);
      return builder.buildFuture();
   }
}
