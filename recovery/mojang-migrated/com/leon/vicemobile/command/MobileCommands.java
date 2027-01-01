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
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.BlockHitResult;

public class MobileCommands {
   public static void register(CommandDispatcher<CommandSourceStack> d) {
      MobileState st = MobileState.INSTANCE;
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                    "operator"
                                 )
                                 .then(
                                    ((LiteralArgumentBuilder)Commands.literal("create")
                                          .then(
                                             Commands.argument("displayName", StringArgumentType.string())
                                                .then(
                                                   Commands.argument("jurisdictionCode", StringArgumentType.word())
                                                      .suggests(MobileCommands::suggestJurisdictions)
                                                      .executes(
                                                         ctx -> {
                                                            ServerPlayer p = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
                                                            String code = StringArgumentType.getString(ctx, "jurisdictionCode");
                                                            if (ViceJurisdictionService.findStateByCode(code) == null) {
                                                               p.displayClientMessage(Component.literal(ViceJurisdictionService.unknownCodeMessage(code)), false);
                                                               return 0;
                                                            } else {
                                                               String displayName = StringArgumentType.getString(ctx, "displayName");
                                                               if (!st.createOperatorInJurisdiction(displayName, p.getUUID(), code)) {
                                                                  p.displayClientMessage(
                                                                     Component.literal("§cCould not create operator. Company/operator may already exist."),
                                                                     false
                                                                  );
                                                                  return 0;
                                                               } else {
                                                                  p.displayClientMessage(
                                                                     Component.literal(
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
                                          Commands.literal("legacy")
                                             .then(((RequiredArgumentBuilder)Commands.argument("id", StringArgumentType.word()).executes(ctx -> {
                                                ServerPlayer p = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
                                                String id = StringArgumentType.getString(ctx, "id");
                                                if (!st.createOperator(id, p.getUUID())) {
                                                   p.displayClientMessage(Component.literal("§cOperator already exists."), false);
                                                   return 0;
                                                } else {
                                                   p.displayClientMessage(Component.literal("§aCreated operator §f" + id), false);
                                                   return 1;
                                                }
                                             })).then(Commands.argument("displayName", StringArgumentType.greedyString()).executes(ctx -> {
                                                ServerPlayer p = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
                                                String id = StringArgumentType.getString(ctx, "id");
                                                String displayName = StringArgumentType.getString(ctx, "displayName");
                                                if (!st.createOperator(id, p.getUUID(), displayName, "XX")) {
                                                   p.displayClientMessage(Component.literal("§cOperator already exists."), false);
                                                   return 0;
                                                } else {
                                                   p.displayClientMessage(Component.literal("§aCreated operator §f" + displayName + " §7(id=" + id + ")"), false);
                                                   return 1;
                                                }
                                             })))
                                       )
                                 ))
                              .then(
                                 Commands.literal("rename")
                                    .then(
                                       Commands.argument("operator", StringArgumentType.word())
                                          .suggests(ViceSuggestionApi::mobileOperators)
                                          .then(Commands.argument("displayName", StringArgumentType.greedyString()).executes(ctx -> {
                                             ServerPlayer p = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
                                             String op = StringArgumentType.getString(ctx, "operator");
                                             String displayName = StringArgumentType.getString(ctx, "displayName");
                                             if (!st.renameOperator(op, p.getUUID(), displayName)) {
                                                p.displayClientMessage(Component.literal("§cOnly the owner can rename this operator."), false);
                                                return 0;
                                             } else {
                                                p.displayClientMessage(Component.literal("§aOperator display name changed to §f" + displayName), false);
                                                return 1;
                                             }
                                          }))
                                    )
                              ))
                           .then(
                              Commands.literal("country")
                                 .then(
                                    Commands.argument("operator", StringArgumentType.word())
                                       .suggests(ViceSuggestionApi::mobileOperators)
                                       .then(
                                          Commands.argument("countryCode", StringArgumentType.word())
                                             .suggests(MobileCommands::suggestJurisdictions)
                                             .executes(ctx -> {
                                                ServerPlayer p = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
                                                String op = StringArgumentType.getString(ctx, "operator");
                                                String cc = StringArgumentType.getString(ctx, "countryCode");
                                                if (ViceJurisdictionService.findStateByCode(cc) == null) {
                                                   p.displayClientMessage(Component.literal(ViceJurisdictionService.unknownCodeMessage(cc)), false);
                                                   return 0;
                                                } else if (!st.setOperatorCountry(op, p.getUUID(), cc)) {
                                                   p.displayClientMessage(Component.literal("§cOnly the owner can set this operator country."), false);
                                                   return 0;
                                                } else {
                                                   p.displayClientMessage(Component.literal("§aOperator country set to §f" + cc.toUpperCase()), false);
                                                   return 1;
                                                }
                                             })
                                       )
                                 )
                           ))
                        .then(
                           Commands.literal("authorize")
                              .then(
                                 Commands.argument("operator", StringArgumentType.word())
                                    .suggests(ViceSuggestionApi::mobileOperators)
                                    .then(
                                       Commands.argument("player", EntityArgument.player())
                                          .executes(
                                             ctx -> {
                                                ServerPlayer issuer = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
                                                ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                                String op = StringArgumentType.getString(ctx, "operator");
                                                if (!st.authorize(op, issuer.getUUID(), target.getUUID())) {
                                                   issuer.displayClientMessage(Component.literal("§cOnly the operator owner can authorize staff."), false);
                                                   return 0;
                                                } else {
                                                   issuer.displayClientMessage(
                                                      Component.literal(
                                                         "§aAuthorized §f" + target.getName().getString() + " §afor §f" + st.displayName(op)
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
                        ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("roaming")
                                    .then(
                                       Commands.literal("allow")
                                          .then(
                                             Commands.argument("servingOperator", StringArgumentType.word())
                                                .then(
                                                   Commands.argument("guestOperator", StringArgumentType.word())
                                                      .then(
                                                         Commands.argument("maxNetwork", StringArgumentType.word())
                                                            .executes(
                                                               ctx -> {
                                                                  ServerPlayer p = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
                                                                  String serving = StringArgumentType.getString(ctx, "servingOperator");
                                                                  String guest = StringArgumentType.getString(ctx, "guestOperator");
                                                                  String maxNetwork = StringArgumentType.getString(ctx, "maxNetwork");
                                                                  if (!st.setRoamingAccessAllowed(serving, p.getUUID(), guest, maxNetwork)) {
                                                                     p.displayClientMessage(
                                                                        Component.literal(
                                                                           "§cCould not create roaming agreement. The serving operator must authorize this."
                                                                        ),
                                                                        false
                                                                     );
                                                                     return 0;
                                                                  } else {
                                                                     p.displayClientMessage(
                                                                        Component.literal(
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
                                    Commands.literal("agree")
                                       .then(
                                          Commands.argument("servingOperator", StringArgumentType.word())
                                             .then(
                                                Commands.argument("guestOperator", StringArgumentType.word())
                                                   .then(
                                                      Commands.argument("maxNetwork", StringArgumentType.word())
                                                         .executes(
                                                            ctx -> {
                                                               ServerPlayer p = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
                                                               String serving = StringArgumentType.getString(ctx, "servingOperator");
                                                               String guest = StringArgumentType.getString(ctx, "guestOperator");
                                                               String maxNetwork = StringArgumentType.getString(ctx, "maxNetwork");
                                                               if (!st.setRoamingAccessAllowed(serving, p.getUUID(), guest, maxNetwork)) {
                                                                  p.displayClientMessage(
                                                                     Component.literal(
                                                                        "§cCould not create roaming agreement. The serving operator must authorize this."
                                                                     ),
                                                                     false
                                                                  );
                                                                  return 0;
                                                               } else {
                                                                  p.displayClientMessage(
                                                                     Component.literal(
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
                                 Commands.literal("remove")
                                    .then(
                                       Commands.argument("servingOperator", StringArgumentType.word())
                                          .then(Commands.argument("guestOperator", StringArgumentType.word()).executes(ctx -> {
                                             ServerPlayer p = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
                                             String serving = StringArgumentType.getString(ctx, "servingOperator");
                                             String guest = StringArgumentType.getString(ctx, "guestOperator");
                                             if (!st.removeRoamingAccessAllowed(serving, p.getUUID(), guest)) {
                                                p.displayClientMessage(
                                                   Component.literal("§cCould not remove roaming agreement. The serving operator must authorize this."),
                                                   false
                                                );
                                                return 0;
                                             } else {
                                                p.displayClientMessage(Component.literal("§eRoaming agreement removed."), false);
                                                return 1;
                                             }
                                          }))
                                    )
                              ))
                           .then(
                              Commands.literal("list")
                                 .executes(
                                    ctx -> {
                                       st.roamingAgreements
                                          .values()
                                          .forEach(
                                             ag -> ((CommandSourceStack)ctx.getSource())
                                                .sendSuccess(
                                                   () -> Component.literal(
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
                  .then(Commands.literal("gui").executes(ctx -> {
                     MobileGui.openOperator(((CommandSourceStack)ctx.getSource()).getPlayerOrException());
                     return 1;
                  })))
               .then(
                  Commands.literal("list")
                     .executes(
                        ctx -> {
                           st.operators
                              .values()
                              .forEach(
                                 op -> ((CommandSourceStack)ctx.getSource())
                                    .sendSuccess(() -> Component.literal(op.name + " → " + op.displayName + " [" + op.countryCode + "]"), false)
                              );
                           return 1;
                        }
                     )
               ))
            .then(
               Commands.literal("dm")
                  .then(
                     Commands.argument("operator", StringArgumentType.word())
                        .suggests(ViceSuggestionApi::mobileOperators)
                        .then(
                           Commands.argument("number", StringArgumentType.word())
                              .suggests(ViceSuggestionApi::sims)
                              .then(Commands.argument("message", StringArgumentType.greedyString()).executes(ctx -> {
                                 ServerPlayer issuer = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
                                 String op = StringArgumentType.getString(ctx, "operator");
                                 String number = StringArgumentType.getString(ctx, "number");
                                 String message = StringArgumentType.getString(ctx, "message");
                                 if (!st.sendOperatorDm(op, issuer.getUUID(), number, message)) {
                                    issuer.displayClientMessage(Component.literal("§cCould not send operator DM. Check authorization/operator/number."), false);
                                    return 0;
                                 } else {
                                    issuer.displayClientMessage(Component.literal("§aOperator DM sent/queued to §f" + number), false);
                                    return 1;
                                 }
                              }))
                        )
                  )
            )
      );
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("mobile")
               .then(
                  ((LiteralArgumentBuilder)Commands.literal("operator")
                        .then(
                           Commands.literal("create")
                              .then(
                                 Commands.argument("displayName", StringArgumentType.string())
                                    .then(
                                       Commands.argument("jurisdictionCode", StringArgumentType.word())
                                          .suggests(MobileCommands::suggestJurisdictions)
                                          .executes(ctx -> {
                                             ServerPlayer p = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
                                             String code = StringArgumentType.getString(ctx, "jurisdictionCode");
                                             if (ViceJurisdictionService.findStateByCode(code) == null) {
                                                p.displayClientMessage(Component.literal(ViceJurisdictionService.unknownCodeMessage(code)), false);
                                                return 0;
                                             } else {
                                                String displayName = StringArgumentType.getString(ctx, "displayName");
                                                if (!st.createOperatorInJurisdiction(displayName, p.getUUID(), code)) {
                                                   p.displayClientMessage(
                                                      Component.literal("§cCould not create operator. Company/operator may already exist."), false
                                                   );
                                                   return 0;
                                                } else {
                                                   p.displayClientMessage(
                                                      Component.literal(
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
                        Commands.literal("list")
                           .executes(
                              ctx -> {
                                 st.operators
                                    .values()
                                    .forEach(
                                       op -> ((CommandSourceStack)ctx.getSource())
                                          .sendSuccess(
                                             () -> Component.literal(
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
               ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("sim")
                           .then(
                              Commands.literal("transfer")
                                 .then(
                                    Commands.argument("number", StringArgumentType.word())
                                       .suggests(ViceSuggestionApi::sims)
                                       .then(
                                          Commands.argument("player", EntityArgument.player())
                                             .executes(
                                                ctx -> simTransfer(
                                                   ((CommandSourceStack)ctx.getSource()).getPlayerOrException(),
                                                   EntityArgument.getPlayer(ctx, "player"),
                                                   st,
                                                   StringArgumentType.getString(ctx, "number")
                                                )
                                             )
                                       )
                                 )
                           ))
                        .then(
                           Commands.literal("lock")
                              .then(
                                 Commands.argument("number", StringArgumentType.word())
                                    .suggests(ViceSuggestionApi::sims)
                                    .executes(
                                       ctx -> simLock(((CommandSourceStack)ctx.getSource()).getPlayerOrException(), st, StringArgumentType.getString(ctx, "number"), true)
                                    )
                              )
                        ))
                     .then(
                        Commands.literal("unlock")
                           .then(
                              Commands.argument("number", StringArgumentType.word())
                                 .suggests(ViceSuggestionApi::sims)
                                 .executes(ctx -> simLock(((CommandSourceStack)ctx.getSource()).getPlayerOrException(), st, StringArgumentType.getString(ctx, "number"), false))
                           )
                     ))
                  .then(
                     Commands.literal("report-stolen")
                        .then(
                           Commands.argument("number", StringArgumentType.word())
                              .suggests(ViceSuggestionApi::sims)
                              .executes(ctx -> simStolen(((CommandSourceStack)ctx.getSource()).getPlayerOrException(), st, StringArgumentType.getString(ctx, "number")))
                        )
                  )
            )
      );
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("mobile-country")
               .then(
                  Commands.literal("callingcode")
                     .then(
                        Commands.argument("countryCode", StringArgumentType.word())
                           .suggests(MobileCommands::suggestJurisdictions)
                           .then(
                              Commands.argument("callingCode", StringArgumentType.word())
                                 .executes(
                                    ctx -> {
                                       String cc = StringArgumentType.getString(ctx, "countryCode");
                                       String code = StringArgumentType.getString(ctx, "callingCode");
                                       if (!st.setCountryCallingCode(cc, code)) {
                                          ((CommandSourceStack)ctx.getSource()).sendFailure(Component.literal("Invalid country/calling code."));
                                          return 0;
                                       } else {
                                          ((CommandSourceStack)ctx.getSource())
                                             .sendSuccess(
                                                () -> Component.literal(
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
            .then(Commands.literal("list").executes(ctx -> {
               st.countryCallingCodes
                  .forEach((cc, code) -> ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.literal(cc + " = +" + code), false));
               return 1;
            }))
      );
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("plan")
                  .then(
                     Commands.literal("create")
                        .then(
                           Commands.argument("operator", StringArgumentType.word())
                              .suggests(ViceSuggestionApi::mobileOperators)
                              .then(
                                 Commands.argument("name", StringArgumentType.word())
                                    .then(
                                       Commands.argument("dmLimit", StringArgumentType.word())
                                          .then(
                                             Commands.argument("dataMb", StringArgumentType.word())
                                                .then(
                                                   Commands.argument("internet", BoolArgumentType.bool())
                                                      .then(
                                                         Commands.argument("network", StringArgumentType.word())
                                                            .suggests(MobileCommands::suggestNetworks)
                                                            .executes(ctx -> {
                                                               ServerPlayer p = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
                                                               String op = StringArgumentType.getString(ctx, "operator");
                                                               String name = StringArgumentType.getString(ctx, "name");
                                                               MobileState.Limit dm = MobileState.Limit.parse(StringArgumentType.getString(ctx, "dmLimit"));
                                                               MobileState.Limit data = MobileState.Limit.parse(StringArgumentType.getString(ctx, "dataMb"));
                                                               boolean internet = BoolArgumentType.getBool(ctx, "internet");
                                                               String network = StringArgumentType.getString(ctx, "network");
                                                               if (!st.createPlan(op, p.getUUID(), name, dm, data, network, internet)) {
                                                                  p.displayClientMessage(Component.literal("§cNot authorized or operator missing."), false);
                                                                  return 0;
                                                               } else {
                                                                  p.displayClientMessage(Component.literal("§aPlan saved: §f" + name), false);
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
                  Commands.literal("roaming")
                     .then(
                        Commands.argument("operator", StringArgumentType.word())
                           .suggests(ViceSuggestionApi::mobileOperators)
                           .then(
                              Commands.argument("plan", StringArgumentType.word())
                                 .suggests(MobileCommands::suggestPlans)
                                 .then(
                                    Commands.argument("mode", StringArgumentType.word())
                                       .then(
                                          Commands.argument("dailyFee", IntegerArgumentType.integer(0))
                                             .then(
                                                Commands.argument("dataFee", IntegerArgumentType.integer(0))
                                                   .then(Commands.argument("likeHome", BoolArgumentType.bool()).executes(ctx -> {
                                                      ServerPlayer p = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
                                                      String op = StringArgumentType.getString(ctx, "operator");
                                                      String plan = StringArgumentType.getString(ctx, "plan");
                                                      String mode = StringArgumentType.getString(ctx, "mode");
                                                      int daily = IntegerArgumentType.getInteger(ctx, "dailyFee");
                                                      int dataFee = IntegerArgumentType.getInteger(ctx, "dataFee");
                                                      boolean likeHome = BoolArgumentType.getBool(ctx, "likeHome");
                                                      if (!st.setPlanRoaming(op, p.getUUID(), plan, mode, daily, dataFee, likeHome)) {
                                                         p.displayClientMessage(
                                                            Component.literal("§cCould not set roaming. Check authorization/operator/plan."), false
                                                         );
                                                         return 0;
                                                      } else {
                                                         p.displayClientMessage(Component.literal("§aRoaming updated for §f" + plan), false);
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
               Commands.literal("list")
                  .executes(
                     ctx -> {
                        st.plans
                           .values()
                           .forEach(
                              pl -> ((CommandSourceStack)ctx.getSource())
                                 .sendSuccess(
                                    () -> Component.literal(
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
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                      "sim"
                                                   )
                                                   .then(
                                                      Commands.literal("issue")
                                                         .then(
                                                            Commands.argument("operator", StringArgumentType.word())
                                                               .suggests(ViceSuggestionApi::mobileOperators)
                                                               .then(
                                                                  Commands.argument("player", EntityArgument.player())
                                                                     .then(
                                                                        Commands.argument("plan", StringArgumentType.word())
                                                                           .suggests(MobileCommands::suggestPlans)
                                                                           .then(
                                                                              Commands.argument("number", StringArgumentType.word())
                                                                                 .suggests(ViceSuggestionApi::sims)
                                                                                 .executes(
                                                                                    ctx -> issueSim(
                                                                                       ((CommandSourceStack)ctx.getSource()).getPlayerOrException(),
                                                                                       EntityArgument.getPlayer(ctx, "player"),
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
                                                   Commands.literal("issueauto")
                                                      .then(
                                                         Commands.argument("operator", StringArgumentType.word())
                                                            .suggests(ViceSuggestionApi::mobileOperators)
                                                            .then(
                                                               Commands.argument("player", EntityArgument.player())
                                                                  .then(
                                                                     Commands.argument("plan", StringArgumentType.word())
                                                                        .suggests(MobileCommands::suggestPlans)
                                                                        .executes(
                                                                           ctx -> issueSim(
                                                                              ((CommandSourceStack)ctx.getSource()).getPlayerOrException(),
                                                                              EntityArgument.getPlayer(ctx, "player"),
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
                                                Commands.literal("reissue")
                                                   .then(
                                                      Commands.argument("operator", StringArgumentType.word())
                                                         .suggests(ViceSuggestionApi::mobileOperators)
                                                         .then(
                                                            Commands.argument("player", EntityArgument.player())
                                                               .then(
                                                                  Commands.argument("number", StringArgumentType.word())
                                                                     .suggests(ViceSuggestionApi::sims)
                                                                     .executes(
                                                                        ctx -> {
                                                                           ServerPlayer issuer = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
                                                                           ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                                                           String op = StringArgumentType.getString(ctx, "operator");
                                                                           String number = StringArgumentType.getString(ctx, "number");
                                                                           MobileState.Sim sim = st.reissueSim(
                                                                              op, issuer.getUUID(), target.getUUID(), number
                                                                           );
                                                                           if (sim == null) {
                                                                              issuer.displayClientMessage(Component.literal("§cCould not reissue SIM."), false);
                                                                              return 0;
                                                                           } else {
                                                                              target.getInventory()
                                                                                 .add(
                                                                                    SimCardItem.create(
                                                                                       sim.number, sim.operator, sim.plan, sim.owner, sim.enabled, null
                                                                                    )
                                                                                 );
                                                                              target.displayClientMessage(
                                                                                 Component.literal(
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
                                             Commands.literal("resetlimits")
                                                .then(
                                                   Commands.argument("operator", StringArgumentType.word())
                                                      .suggests(ViceSuggestionApi::mobileOperators)
                                                      .then(
                                                         Commands.argument("number", StringArgumentType.word())
                                                            .suggests(ViceSuggestionApi::sims)
                                                            .executes(
                                                               ctx -> {
                                                                  ServerPlayer p = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
                                                                  if (!st.resetSimLimits(
                                                                     StringArgumentType.getString(ctx, "operator"),
                                                                     p.getUUID(),
                                                                     StringArgumentType.getString(ctx, "number")
                                                                  )) {
                                                                     p.displayClientMessage(Component.literal("§cCould not reset limits."), false);
                                                                     return 0;
                                                                  } else {
                                                                     p.displayClientMessage(Component.literal("§aReset plan limits."), false);
                                                                     return 1;
                                                                  }
                                                               }
                                                            )
                                                      )
                                                )
                                          ))
                                       .then(
                                          Commands.literal("deactivate")
                                             .then(
                                                Commands.argument("operator", StringArgumentType.word())
                                                   .suggests(ViceSuggestionApi::mobileOperators)
                                                   .then(
                                                      Commands.argument("number", StringArgumentType.word())
                                                         .suggests(ViceSuggestionApi::sims)
                                                         .executes(
                                                            ctx -> {
                                                               ServerPlayer p = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
                                                               if (!st.setSimEnabled(
                                                                  StringArgumentType.getString(ctx, "operator"),
                                                                  p.getUUID(),
                                                                  StringArgumentType.getString(ctx, "number"),
                                                                  false
                                                               )) {
                                                                  p.displayClientMessage(Component.literal("§cCould not deactivate SIM."), false);
                                                                  return 0;
                                                               } else {
                                                                  p.displayClientMessage(Component.literal("§eSIM deactivated."), false);
                                                                  return 1;
                                                               }
                                                            }
                                                         )
                                                   )
                                             )
                                       ))
                                    .then(
                                       Commands.literal("activate")
                                          .then(
                                             Commands.argument("operator", StringArgumentType.word())
                                                .suggests(ViceSuggestionApi::mobileOperators)
                                                .then(
                                                   Commands.argument("number", StringArgumentType.word())
                                                      .suggests(ViceSuggestionApi::sims)
                                                      .executes(
                                                         ctx -> {
                                                            ServerPlayer p = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
                                                            if (!st.setSimEnabled(
                                                               StringArgumentType.getString(ctx, "operator"),
                                                               p.getUUID(),
                                                               StringArgumentType.getString(ctx, "number"),
                                                               true
                                                            )) {
                                                               p.displayClientMessage(Component.literal("§cCould not activate SIM."), false);
                                                               return 0;
                                                            } else {
                                                               p.displayClientMessage(Component.literal("§aSIM activated."), false);
                                                               return 1;
                                                            }
                                                         }
                                                      )
                                                )
                                          )
                                    ))
                                 .then(
                                    Commands.literal("transfer")
                                       .then(
                                          Commands.argument("number", StringArgumentType.word())
                                             .suggests(ViceSuggestionApi::sims)
                                             .then(
                                                Commands.argument("player", EntityArgument.player())
                                                   .executes(
                                                      ctx -> simTransfer(
                                                         ((CommandSourceStack)ctx.getSource()).getPlayerOrException(),
                                                         EntityArgument.getPlayer(ctx, "player"),
                                                         st,
                                                         StringArgumentType.getString(ctx, "number")
                                                      )
                                                   )
                                             )
                                       )
                                 ))
                              .then(
                                 Commands.literal("lock")
                                    .then(
                                       Commands.argument("number", StringArgumentType.word())
                                          .suggests(ViceSuggestionApi::sims)
                                          .executes(
                                             ctx -> simLock(((CommandSourceStack)ctx.getSource()).getPlayerOrException(), st, StringArgumentType.getString(ctx, "number"), true)
                                          )
                                    )
                              ))
                           .then(
                              Commands.literal("unlock")
                                 .then(
                                    Commands.argument("number", StringArgumentType.word())
                                       .suggests(ViceSuggestionApi::sims)
                                       .executes(
                                          ctx -> simLock(((CommandSourceStack)ctx.getSource()).getPlayerOrException(), st, StringArgumentType.getString(ctx, "number"), false)
                                       )
                                 )
                           ))
                        .then(
                           Commands.literal("report-stolen")
                              .then(
                                 Commands.argument("number", StringArgumentType.word())
                                    .suggests(ViceSuggestionApi::sims)
                                    .executes(ctx -> simStolen(((CommandSourceStack)ctx.getSource()).getPlayerOrException(), st, StringArgumentType.getString(ctx, "number")))
                              )
                        ))
                     .then(
                        ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("slot")
                                 .then(
                                    Commands.literal("insert")
                                       .then(Commands.argument("number", StringArgumentType.word()).suggests(ViceSuggestionApi::sims).executes(ctx -> {
                                          ServerPlayer p = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
                                          String number = StringArgumentType.getString(ctx, "number");
                                          if (!st.insertSimFromInventory(p, number)) {
                                             p.displayClientMessage(Component.literal("§cCould not insert SIM."), false);
                                             return 0;
                                          } else {
                                             p.displayClientMessage(Component.literal("§aSIM slot active: §f" + number), false);
                                             return 1;
                                          }
                                       }))
                                 ))
                              .then(Commands.literal("remove").executes(ctx -> {
                                 ServerPlayer p = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
                                 if (!st.removeSimToInventory(p)) {
                                    p.displayClientMessage(Component.literal("§cNo SIM is inserted."), false);
                                    return 0;
                                 } else {
                                    p.displayClientMessage(Component.literal("§eSIM removed from slot."), false);
                                    return 1;
                                 }
                              })))
                           .then(Commands.literal("repair").executes(ctx -> {
                              ServerPlayer p = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
                              if (!st.repairActiveSimFromInventory(p)) {
                                 p.displayClientMessage(Component.literal("§cNo owned SIM card item found in your inventory to insert/repair."), false);
                                 return 0;
                              } else {
                                 p.displayClientMessage(Component.literal("§aSIM slot repaired from inventory item."), false);
                                 return 1;
                              }
                           }))
                     ))
                  .then(
                     Commands.literal("use")
                        .then(
                           Commands.argument("number", StringArgumentType.word())
                              .suggests(ViceSuggestionApi::sims)
                              .executes(
                                 ctx -> {
                                    ((CommandSourceStack)ctx.getSource())
                                       .getPlayerOrException()
                                       .displayClientMessage(Component.literal("§cRight-click the SIM card item in your hand to insert it."), false);
                                    return 0;
                                 }
                              )
                        )
                  ))
               .then(Commands.literal("clear").executes(ctx -> {
                  ServerPlayer p = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
                  st.removeSimToInventory(p);
                  p.displayClientMessage(Component.literal("§eSIM removed from slot."), false);
                  return 1;
               })))
            .then(
               Commands.literal("list")
                  .executes(
                     ctx -> {
                        ServerPlayer p = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
                        st.simsByNumber
                           .values()
                           .stream()
                           .filter(s -> s.owner.equals(p.getUUID()))
                           .forEach(s -> p.displayClientMessage(Component.literal("§b" + s.number + " §7" + st.displayName(s.operator) + " / " + s.plan), false));
                        return 1;
                     }
                  )
            )
      );
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("phone").then(Commands.literal("gui").executes(ctx -> {
               MobileGui.openPhone(((CommandSourceStack)ctx.getSource()).getPlayerOrException());
               return 1;
            })))
            .executes(
               ctx -> {
                  ServerPlayer p = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
                  MobileState.ConnectionInfo info = st.connection(p, ((CommandSourceStack)ctx.getSource()).getLevel());
                  MobileState.Sim sim = st.activeSim(p);
                  p.displayClientMessage(
                     Component.literal(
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
                     p.displayClientMessage(Component.literal("§7Number: §f" + sim.number + " §7Plan: §f" + sim.plan), false);
                  }

                  return 1;
               }
            )
      );
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("contact")
               .then(
                  Commands.literal("add")
                     .then(
                        Commands.argument("name", StringArgumentType.word())
                           .then(Commands.argument("number", StringArgumentType.word()).suggests(ViceSuggestionApi::sims).executes(ctx -> {
                              ServerPlayer p = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
                              MobileState.Sim sim = st.activeSim(p);
                              if (sim == null) {
                                 p.displayClientMessage(Component.literal("§cNo active SIM."), false);
                                 return 0;
                              } else {
                                 sim.contacts.put(StringArgumentType.getString(ctx, "name"), StringArgumentType.getString(ctx, "number"));
                                 st.save();
                                 p.displayClientMessage(Component.literal("§aSaved contact."), false);
                                 return 1;
                              }
                           }))
                     )
               ))
            .then(Commands.literal("list").executes(ctx -> {
               ServerPlayer p = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
               MobileState.Sim sim = st.activeSim(p);
               if (sim == null) {
                  p.displayClientMessage(Component.literal("§cNo active SIM."), false);
                  return 0;
               } else {
                  sim.contacts.forEach((n, num) -> {
                     String resolved = st.resolveDialedNumber(sim, num);
                     p.displayClientMessage(Component.literal("§b" + n + " §7→ §f" + (resolved == null ? num : st.formatNumberForViewer(sim, resolved))), false);
                  });
                  return 1;
               }
            }))
      );
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("antenna")
                     .then(
                        Commands.literal("bind")
                           .then(
                              Commands.argument("operator", StringArgumentType.word())
                                 .suggests(ViceSuggestionApi::mobileOperators)
                                 .then(
                                    Commands.argument("network", StringArgumentType.word())
                                       .suggests(MobileCommands::suggestNetworks)
                                       .executes(
                                          ctx -> antennaSetup(
                                             ((CommandSourceStack)ctx.getSource()).getPlayerOrException(),
                                             st,
                                             ((CommandSourceStack)ctx.getSource()).getLevel(),
                                             StringArgumentType.getString(ctx, "operator"),
                                             StringArgumentType.getString(ctx, "network"),
                                             0
                                          )
                                       )
                                 )
                           )
                     ))
                  .then(
                     Commands.literal("setup")
                        .then(
                           Commands.argument("operator", StringArgumentType.word())
                              .suggests(ViceSuggestionApi::mobileOperators)
                              .then(
                                 Commands.argument("network", StringArgumentType.word())
                                    .suggests(MobileCommands::suggestNetworks)
                                    .then(
                                       Commands.argument("upgrades", IntegerArgumentType.integer(0, 64))
                                          .executes(
                                             ctx -> antennaSetup(
                                                ((CommandSourceStack)ctx.getSource()).getPlayerOrException(),
                                                st,
                                                ((CommandSourceStack)ctx.getSource()).getLevel(),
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
                  Commands.literal("country")
                     .then(Commands.argument("countryCode", StringArgumentType.word()).suggests(MobileCommands::suggestJurisdictions).executes(ctx -> {
                        ServerPlayer p = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
                        String cc = StringArgumentType.getString(ctx, "countryCode");
                        if (ViceJurisdictionService.findStateByCode(cc) == null) {
                           p.displayClientMessage(Component.literal(ViceJurisdictionService.unknownCodeMessage(cc)), false);
                           return 0;
                        } else {
                           BlockPos target = targetedAntennaPos(p);
                           if (target != null && st.setAntennaCountry(((CommandSourceStack)ctx.getSource()).getLevel(), target, p.getUUID(), cc)) {
                              p.displayClientMessage(Component.literal("§aAntenna country set to §f" + cc.toUpperCase()), false);
                              return 1;
                           } else {
                              p.displayClientMessage(Component.literal("§cLook at an antenna controller you are authorized for."), false);
                              return 0;
                           }
                        }
                     }))
               ))
            .then(
               Commands.literal("list")
                  .executes(
                     ctx -> {
                        st.antennas
                           .forEach(
                              a -> ((CommandSourceStack)ctx.getSource())
                                 .sendSuccess(
                                    () -> Component.literal(
                                       st.displayName(a.operator())
                                          + " "
                                          + a.networkType()
                                          + " ["
                                          + a.countryCode()
                                          + "] pos="
                                          + a.pos().toShortString()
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
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                          "internet"
                                       )
                                       .executes(ctx -> internetStatus((CommandSourceStack)ctx.getSource(), st)))
                                    .then(Commands.literal("status").executes(ctx -> internetStatus((CommandSourceStack)ctx.getSource(), st))))
                                 .then(Commands.literal("usage").executes(ctx -> internetUsage((CommandSourceStack)ctx.getSource(), st))))
                              .then(Commands.literal("services").executes(ctx -> internetServices((CommandSourceStack)ctx.getSource()))))
                           .then(Commands.literal("speedtest").executes(ctx -> internetSpeedtest((CommandSourceStack)ctx.getSource(), st))))
                        .then(
                           Commands.literal("ping")
                              .then(
                                 Commands.argument("service", StringArgumentType.word())
                                    .suggests(MobileCommands::suggestInternetServices)
                                    .executes(ctx -> internetPing((CommandSourceStack)ctx.getSource(), st, StringArgumentType.getString(ctx, "service")))
                              )
                        ))
                     .then(
                        Commands.literal("browse")
                           .then(
                              Commands.argument("site", StringArgumentType.word())
                                 .suggests(MobileCommands::suggestSites)
                                 .executes(ctx -> internetBrowse((CommandSourceStack)ctx.getSource(), st, StringArgumentType.getString(ctx, "site")))
                           )
                     ))
                  .then(
                     Commands.literal("download")
                        .then(
                           Commands.argument("mb", IntegerArgumentType.integer(1, 100000))
                              .executes(ctx -> internetTransfer((CommandSourceStack)ctx.getSource(), st, IntegerArgumentType.getInteger(ctx, "mb"), true))
                        )
                  ))
               .then(
                  Commands.literal("upload")
                     .then(
                        Commands.argument("mb", IntegerArgumentType.integer(1, 100000))
                           .executes(ctx -> internetTransfer((CommandSourceStack)ctx.getSource(), st, IntegerArgumentType.getInteger(ctx, "mb"), false))
                     )
               ))
            .then(
               Commands.literal("stream")
                  .then(
                     Commands.argument("quality", StringArgumentType.word())
                        .suggests(MobileCommands::suggestStreamQuality)
                        .executes(ctx -> internetStream((CommandSourceStack)ctx.getSource(), st, StringArgumentType.getString(ctx, "quality")))
                  )
            )
      );
      d.register(
         (LiteralArgumentBuilder)Commands.literal("dm")
            .then(
               Commands.argument("target", StringArgumentType.word())
                  .then(
                     Commands.argument("message", StringArgumentType.greedyString())
                        .executes(
                           ctx -> {
                              ServerPlayer sender = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
                              MobileState.Sim from = st.activeSim(sender);
                              if (from == null) {
                                 sender.displayClientMessage(Component.literal("§cDM failed: no active SIM."), false);
                                 return 0;
                              }

                              MobileState.ConnectionInfo senderInfo = st.connection(sender, ((CommandSourceStack)ctx.getSource()).getLevel());
                              if (senderInfo.reason() == null && senderInfo.dm()) {
                                 String target = StringArgumentType.getString(ctx, "target");
                                 String dialed = from.contacts.getOrDefault(target, target);
                                 String to = st.resolveDialedNumber(from, dialed);
                                 MobileState.Sim targetSim = to == null ? null : st.simsByNumber.get(to);
                                 if (targetSim == null) {
                                    sender.displayClientMessage(
                                       Component.literal("§cDM failed: number does not exist. Use +countrycode or 00countrycode for foreign numbers."),
                                       false
                                    );
                                    return 0;
                                 }

                                 if (!st.consumeDm(from)) {
                                    sender.displayClientMessage(Component.literal("§cDM failed: DM limit reached."), false);
                                    return 0;
                                 }

                                 String msg = StringArgumentType.getString(ctx, "message");
                                 st.rememberReplyTarget(to, from.number);
                                 ServerPlayer rec = st.onlineHolder(((CommandSourceStack)ctx.getSource()).getServer(), to);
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
                                    sender.displayClientMessage(Component.literal("§d[DM to " + shownTarget + "] §f" + msg + " §7(queued)"), false);
                                 } else {
                                    MobileState.ConnectionInfo recInfo = st.connection(rec, ((CommandSourceStack)ctx.getSource()).getLevel());
                                    if (recInfo.reason() == null && recInfo.signal() > 0) {
                                       rec.displayClientMessage(Component.literal(line), false);
                                       sender.displayClientMessage(Component.literal("§d[DM to " + shownTarget + "] §f" + msg), false);
                                    } else {
                                       st.queueUserDm(to, line);
                                       sender.displayClientMessage(
                                          Component.literal("§d[DM to " + shownTarget + "] §f" + msg + " §7(queued until reachable)"), false
                                       );
                                    }
                                 }

                                 if (st.dmLimitJustReached(from)) {
                                    st.operatorNotice(from.number, from.operator, "You have used up your DM limit for this plan.");
                                 }

                                 return 1;
                              } else {
                                 sender.displayClientMessage(
                                    Component.literal("§cDM failed: " + (senderInfo.reason() != null ? senderInfo.reason() : "plan limit/no DM service")),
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
         (LiteralArgumentBuilder)Commands.literal("re")
            .then(
               Commands.argument("message", StringArgumentType.greedyString())
                  .executes(
                     ctx -> {
                        ServerPlayer sender = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
                        MobileState.Sim from = st.activeSim(sender);
                        if (from == null) {
                           sender.displayClientMessage(Component.literal("§cReply failed: no active SIM."), false);
                           return 0;
                        }

                        String to = st.lastReplyTargetFor(sender);
                        if (to != null && st.simsByNumber.containsKey(to)) {
                           MobileState.ConnectionInfo senderInfo = st.connection(sender, ((CommandSourceStack)ctx.getSource()).getLevel());
                           if (senderInfo.reason() == null && senderInfo.dm()) {
                              MobileState.Sim targetSim = st.simsByNumber.get(to);
                              if (!st.consumeDm(from)) {
                                 sender.displayClientMessage(Component.literal("§cReply failed: DM limit reached."), false);
                                 return 0;
                              }

                              String msg = StringArgumentType.getString(ctx, "message");
                              st.rememberReplyTarget(to, from.number);
                              ServerPlayer rec = st.onlineHolder(((CommandSourceStack)ctx.getSource()).getServer(), to);
                              String shownTarget = st.contactLabelFor(from, to);
                              String shownSender = st.contactLabelFor(targetSim, from.number);
                              String line = "§d[DM from " + shownSender + " | " + st.displayName(from.operator) + " " + senderInfo.networkType() + "] §f" + msg;
                              if (rec == null) {
                                 st.queueUserDm(to, line);
                                 sender.displayClientMessage(Component.literal("§d[DM to " + shownTarget + "] §f" + msg + " §7(queued)"), false);
                              } else {
                                 MobileState.ConnectionInfo recInfo = st.connection(rec, ((CommandSourceStack)ctx.getSource()).getLevel());
                                 if (recInfo.reason() == null && recInfo.signal() > 0) {
                                    rec.displayClientMessage(Component.literal(line), false);
                                    sender.displayClientMessage(Component.literal("§d[DM to " + shownTarget + "] §f" + msg), false);
                                 } else {
                                    st.queueUserDm(to, line);
                                    sender.displayClientMessage(Component.literal("§d[DM to " + shownTarget + "] §f" + msg + " §7(queued until reachable)"), false);
                                 }
                              }

                              if (st.dmLimitJustReached(from)) {
                                 st.operatorNotice(from.number, from.operator, "You have used up your DM limit for this plan.");
                              }

                              return 1;
                           } else {
                              sender.displayClientMessage(
                                 Component.literal("§cReply failed: " + (senderInfo.reason() != null ? senderInfo.reason() : "plan limit/no DM service")),
                                 false
                              );
                              return 0;
                           }
                        } else {
                           sender.displayClientMessage(Component.literal("§cReply failed: nobody has messaged your active SIM yet."), false);
                           return 0;
                        }
                     }
                  )
            )
      );
      ViceCommandRoot.aliases(d, "mobile", "mobile", "sim", "sim", "internet", "internet");
   }

   private static int internetStatus(CommandSourceStack s, MobileState st) throws CommandSyntaxException {
      ServerPlayer p = s.getPlayerOrException();
      MobileState.InternetProfile profile = st.internetProfile(p, s.getLevel());
      MobileOperatorsMod.syncMobileStatus(p);
      MobileState.NetworkProfile net = profile.network();
      String operator = profile.connection().operator() == null
         ? "none"
         : st.displayName(profile.connection().roaming() ? profile.connection().servingOperator() : profile.connection().operator());
      String roaming = profile.connection().roaming() ? " §6ROAMING§7 on home SIM via §f" + st.displayName(profile.connection().servingOperator()) : "";
      p.displayClientMessage(
         Component.literal(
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

   private static int internetUsage(CommandSourceStack s, MobileState st) throws CommandSyntaxException {
      ServerPlayer p = s.getPlayerOrException();
      MobileState.InternetProfile profile = st.internetProfile(p, s.getLevel());
      int remaining = profile.remainingMb();
      p.displayClientMessage(
         Component.literal(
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

   private static int internetServices(CommandSourceStack s) {
      s.sendSuccess(
         () -> Component.literal(
            "§bInternet services\n§7/internet status §8- network type, signal, estimated speed, data allowance\n§7/internet speedtest §8- consumes 25 MB and reports live effective speed\n§7/internet browse <site> §8- light usage, works on weak networks\n§7/internet download <mb> §8- requires data, stronger signal for large transfers\n§7/internet upload <mb> §8- upload speed is lower and more signal-sensitive\n§7/internet stream <360p|480p|720p|1080p|4k> §8- requires network/signal/data"
         ),
         false
      );
      return 1;
   }

   private static int internetSpeedtest(CommandSourceStack s, MobileState st) throws CommandSyntaxException {
      ServerPlayer p = s.getPlayerOrException();
      MobileState.InternetUseResult use = st.useInternet(p, s.getLevel(), "speedtest", 25, 5, "2G");
      if (!use.success()) {
         p.displayClientMessage(Component.literal("§cSpeedtest failed: " + use.message()), false);
         return 0;
      } else {
         MobileState.NetworkProfile net = use.profile().network();
         p.displayClientMessage(
            Component.literal(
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

   private static int internetPing(CommandSourceStack s, MobileState st, String service) throws CommandSyntaxException {
      ServerPlayer p = s.getPlayerOrException();
      MobileState.InternetProfile profile = st.internetProfile(p, s.getLevel());
      if (profile.reason() == null && profile.network().signal() > 0) {
         int extra = Math.abs(service.hashCode() % 45);
         p.displayClientMessage(
            Component.literal(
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
         p.displayClientMessage(Component.literal("§cPing failed: " + (profile.reason() == null ? "No signal." : profile.reason())), false);
         return 0;
      }
   }

   private static int internetBrowse(CommandSourceStack s, MobileState st, String site) throws CommandSyntaxException {
      ServerPlayer p = s.getPlayerOrException();

      int mb = switch (site.toLowerCase(Locale.ROOT)) {
         case "bank", "stocks", "shop", "mail" -> 2;
         case "map", "news" -> 4;
         case "video" -> 15;
         default -> 3;
      };
      MobileState.InternetUseResult use = st.useInternet(p, s.getLevel(), "browse " + site, mb, 8, "2G");
      if (!use.success()) {
         p.displayClientMessage(Component.literal("§cBrowse failed: " + use.message()), false);
         return 0;
      } else {
         p.displayClientMessage(
            Component.literal(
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

   private static int internetTransfer(CommandSourceStack s, MobileState st, int mb, boolean download) throws CommandSyntaxException {
      ServerPlayer p = s.getPlayerOrException();
      String service = download ? "download" : "upload";
      int minSignal = mb >= 1024 ? 35 : (mb >= 250 ? 20 : 10);
      String minNetwork = mb >= 2048 ? "4G" : (mb >= 250 ? "3G" : "2G");
      MobileState.InternetUseResult use = st.useInternet(p, s.getLevel(), service, mb, minSignal, minNetwork);
      if (!use.success()) {
         p.displayClientMessage(Component.literal("§c" + cap(service) + " failed: " + use.message()), false);
         return 0;
      } else {
         double speed = download ? use.profile().network().downMbps() : use.profile().network().upMbps();
         double seconds = speed <= 0.01 ? 9999.0 : mb * 8.0 / speed;
         p.displayClientMessage(
            Component.literal(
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

   private static int internetStream(CommandSourceStack s, MobileState st, String quality) throws CommandSyntaxException {
      ServerPlayer p = s.getPlayerOrException();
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
         p.displayClientMessage(Component.literal("§cUnknown stream quality. Use potato, 144p, 240p, 360p, 480p, 720p, 1080p, or 4k."), false);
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
      MobileState.InternetUseResult use = st.useInternet(p, s.getLevel(), "stream " + quality, mb, minSignal, minNetwork);
      if (!use.success()) {
         p.displayClientMessage(Component.literal("§cStream failed: " + use.message()), false);
         return 0;
      } else {
         p.displayClientMessage(
            Component.literal(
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

   private static CompletableFuture<Suggestions> suggestInternetServices(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder) {
      for (String s : new String[]{"bank", "stocks", "shop", "mail", "map", "news", "video"}) {
         builder.suggest(s);
      }

      return builder.buildFuture();
   }

   private static CompletableFuture<Suggestions> suggestSites(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder) {
      for (String s : new String[]{"bank", "stocks", "shop", "mail", "map", "news", "video"}) {
         builder.suggest(s);
      }

      return builder.buildFuture();
   }

   private static CompletableFuture<Suggestions> suggestStreamQuality(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder) {
      for (String s : new String[]{"potato", "144p", "240p", "360p", "480p", "720p", "1080p", "4k"}) {
         builder.suggest(s);
      }

      return builder.buildFuture();
   }

   private static int simTransfer(ServerPlayer actor, ServerPlayer target, MobileState st, String number) {
      if (!st.transferSim(number, actor.getUUID(), target.getUUID())) {
         actor.displayClientMessage(Component.literal("§cSIM transfer failed. You must own the SIM or be authorized by its operator."), false);
         return 0;
      } else {
         target.getInventory()
            .add(SimCardItem.create(number, st.simsByNumber.get(number).operator, st.simsByNumber.get(number).plan, target.getUUID(), true, null));
         actor.displayClientMessage(Component.literal("§aSIM §f" + number + " §atransferred to §f" + target.getName().getString()), false);
         target.displayClientMessage(Component.literal("§aYou received SIM §f" + number + "§a. Insert it with §f/sim slot insert " + number), false);
         return 1;
      }
   }

   private static int simLock(ServerPlayer actor, MobileState st, String number, boolean locked) {
      if (!st.lockSim(number, actor.getUUID(), locked)) {
         actor.displayClientMessage(
            Component.literal("§cSIM " + (locked ? "lock" : "unlock") + " failed. You must own the SIM or be authorized by its operator."), false
         );
         return 0;
      } else {
         actor.displayClientMessage(Component.literal(locked ? "§eSIM locked and disconnected: §f" + number : "§aSIM unlocked: §f" + number), false);
         return 1;
      }
   }

   private static int simStolen(ServerPlayer actor, MobileState st, String number) {
      if (!st.reportSimStolen(number, actor.getUUID())) {
         actor.displayClientMessage(Component.literal("§cCould not report SIM stolen. You must own the SIM or be authorized by its operator."), false);
         return 0;
      } else {
         actor.displayClientMessage(Component.literal("§eSIM reported stolen and locked: §f" + number), false);
         return 1;
      }
   }

   private static int issueSim(ServerPlayer issuer, ServerPlayer target, MobileState st, String op, String plan, String number) {
      MobileState.Sim sim = st.issueSim(op, issuer.getUUID(), target.getUUID(), plan, number);
      if (sim == null) {
         issuer.displayClientMessage(Component.literal("§cCould not issue SIM. Check authorization, plan, or number availability."), false);
         return 0;
      } else {
         target.getInventory().add(SimCardItem.create(sim.number, sim.operator, sim.plan, sim.owner, sim.enabled, null));
         target.displayClientMessage(Component.literal("§aReceived SIM: §f" + sim.number + " §7(" + st.displayName(sim.operator) + " / " + sim.plan + ")"), false);
         issuer.displayClientMessage(Component.literal("§aIssued SIM §f" + sim.number + " §ato §f" + target.getName().getString()), false);
         return 1;
      }
   }

   private static int antennaSetup(ServerPlayer p, MobileState st, ServerLevel world, String op, String net, int upgrades) {
      BlockPos target = targetedAntennaPos(p);
      if (target == null) {
         p.displayClientMessage(Component.literal("§cLook directly at an antenna controller block first."), false);
         return 0;
      } else {
         String network = MobileState.normalizeNetwork(net);
         if (!st.addAntenna(op, p.getUUID(), world, target, network, upgrades)) {
            p.displayClientMessage(Component.literal("§cNot authorized for this operator."), false);
            return 0;
         } else {
            int range = st.calculatedRange(target, network, upgrades);
            p.displayClientMessage(
               Component.literal(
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

   private static BlockPos targetedAntennaPos(ServerPlayer p) {
      return p.pick(8.0, 0.0F, false) instanceof BlockHitResult blockHit ? blockHit.getBlockPos() : null;
   }

   private static CompletableFuture<Suggestions> suggestPlans(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder) {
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

   private static CompletableFuture<Suggestions> suggestNetworks(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder) {
      for (String n : new String[]{"2G", "3G", "4G", "5G"}) {
         builder.suggest(n);
      }

      return builder.buildFuture();
   }

   private static CompletableFuture<Suggestions> suggestJurisdictions(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder) {
      ViceJurisdictionService.codes().forEach(builder::suggest);
      return builder.buildFuture();
   }
}
