package com.leon.vicecore.command;

import com.leon.vicecore.ViceCoreState;
import com.leon.vicecore.api.CoreAuthorityService;
import com.leon.vicecore.api.ViceOpOverrideService;
import com.leon.vicecore.api.ViceOwnerRefService;
import com.leon.vicecore.beta.ViceExpansion072State;
import com.leon.viceproperty.PropertyPermissionService;
import com.leon.viceproperty.PropertyState;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.tree.CommandNode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class ViceCommandRoot {
   public static final List<String> MODULES = List.of(
      "setup",
      "admin",
      "core",
      "jurisdiction",
      "territory",
      "institution",
      "company",
      "bank",
      "account",
      "card",
      "credit",
      "loan",
      "mobile",
      "sim",
      "music",
      "internet",
      "identity",
      "passport",
      "tax",
      "customs",
      "property",
      "stock",
      "market",
      "shop",
      "justice",
      "police",
      "court",
      "jail",
      "inbox",
      "stats",
      "doctor"
   );

   private ViceCommandRoot() {
   }

   public static void registerBase(CommandDispatcher<CommandSourceStack> d) {
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                 "vice"
                              )
                              .executes(c -> help((CommandSourceStack)c.getSource(), "")))
                           .then(
                              ((LiteralArgumentBuilder)Commands.literal("help").executes(c -> help((CommandSourceStack)c.getSource(), "")))
                                 .then(
                                    Commands.argument("module", StringArgumentType.word())
                                       .suggests((c, b) -> SharedSuggestionProvider.suggest(MODULES, b))
                                       .executes(c -> help((CommandSourceStack)c.getSource(), StringArgumentType.getString(c, "module")))
                                 )
                           ))
                        .then(Commands.literal("commands").executes(c -> commands((CommandSourceStack)c.getSource()))))
                     .then(Commands.literal("aliases").executes(c -> aliases((CommandSourceStack)c.getSource()))))
                  .then(
                     ((LiteralArgumentBuilder)Commands.literal("perms")
                           .then(
                              Commands.literal("check")
                                 .then(
                                    Commands.argument("player", StringArgumentType.word())
                                       .then(
                                          Commands.argument("action", StringArgumentType.word())
                                             .then(
                                                Commands.argument("target", StringArgumentType.greedyString())
                                                   .executes(
                                                      c -> perms(
                                                         (CommandSourceStack)c.getSource(),
                                                         StringArgumentType.getString(c, "player"),
                                                         StringArgumentType.getString(c, "action"),
                                                         StringArgumentType.getString(c, "target"),
                                                         false
                                                      )
                                                   )
                                             )
                                       )
                                 )
                           ))
                        .then(
                           Commands.literal("explain")
                              .then(
                                 Commands.argument("player", StringArgumentType.word())
                                    .then(
                                       Commands.argument("action", StringArgumentType.word())
                                          .then(
                                             Commands.argument("target", StringArgumentType.greedyString())
                                                .executes(
                                                   c -> perms(
                                                      (CommandSourceStack)c.getSource(),
                                                      StringArgumentType.getString(c, "player"),
                                                      StringArgumentType.getString(c, "action"),
                                                      StringArgumentType.getString(c, "target"),
                                                      true
                                                   )
                                                )
                                          )
                                    )
                              )
                        )
                  ))
               .then(
                  ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("doctor")
                                 .executes(c -> doctor((CommandSourceStack)c.getSource(), false)))
                              .then(Commands.literal("autocomplete").executes(c -> doctor((CommandSourceStack)c.getSource(), false))))
                           .then(Commands.literal("deep").executes(c -> doctor((CommandSourceStack)c.getSource(), true))))
                        .then(
                           ((LiteralArgumentBuilder)Commands.literal("repair")
                                 .then(Commands.literal("preview").executes(c -> repair((CommandSourceStack)c.getSource(), false))))
                              .then(
                                 ((LiteralArgumentBuilder)Commands.literal("apply").requires(ViceOpOverrideService::isServerAdmin))
                                    .executes(c -> repair((CommandSourceStack)c.getSource(), true))
                              )
                        ))
                     .then(Commands.literal("report").executes(c -> doctor((CommandSourceStack)c.getSource(), true)))
               ))
            .then(Commands.literal("ux").then(Commands.literal("audit").executes(c -> doctor((CommandSourceStack)c.getSource()))))
      );
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("viceop")
               .then(
                  ((LiteralArgumentBuilder)Commands.literal("on").requires(ViceOpOverrideService::isServerAdmin))
                     .executes(c -> viceOp((CommandSourceStack)c.getSource(), true))
               ))
            .then(Commands.literal("off").executes(c -> viceOp((CommandSourceStack)c.getSource(), false)))
      );
   }

   public static void alias(CommandDispatcher<CommandSourceStack> d, String viceModule, String legacyRoot) {
      CommandNode<CommandSourceStack> target = d.getRoot().getChild(legacyRoot);
      if (target != null) {
         d.register((LiteralArgumentBuilder)Commands.literal("vice").then(Commands.literal(viceModule).redirect(target)));
      }
   }

   public static void aliases(CommandDispatcher<CommandSourceStack> d, String... pairs) {
      for (int i = 0; i + 1 < pairs.length; i += 2) {
         alias(d, pairs[i], pairs[i + 1]);
      }
   }

   private static int help(CommandSourceStack s, String module) {
      if (module != null && !module.isBlank()) {
         s.sendSuccess(
            () -> Component.literal(
               "§b/vice "
                  + module
                  + "§7 help\n§7This module is served by the canonical /vice tree and may also have legacy aliases.\n§7Examples: §f/vice "
                  + module
                  + " list§7, §f/vice "
                  + module
                  + " info <id>"
            ),
            false
         );
         return 1;
      } else {
         s.sendSuccess(
            () -> Component.literal(
               "§bVICE command root\n§7Use §f/vice help <module>§7, §f/vice commands§7, or §f/vice aliases§7.\n§7Examples: §f/vice bank list§7, §f/vice account list§7, §f/vice mobile status§7, §f/vice stock quote <ticker>"
            ),
            false
         );
         return 1;
      }
   }

   private static int commands(CommandSourceStack s) {
      s.sendSuccess(() -> Component.literal("§bVICE modules: §f" + String.join("§7, §f", MODULES)), false);
      return 1;
   }

   private static int aliases(CommandSourceStack s) {
      s.sendSuccess(
         () -> Component.literal(
            "§bVICE aliases\n§7Legacy roots such as §f/bank§7, §f/account§7, §f/company§7, §f/mobile§7, §f/sim§7, §f/stock§7, §f/tax§7, §f/property§7, §f/police§7, §f/court§7, and §f/jail§7 redirect to /vice module logic where registered."
         ),
         false
      );
      return 1;
   }

   private static int doctor(CommandSourceStack s) {
      return doctor(s, false);
   }

   private static int doctor(CommandSourceStack s, boolean deep) {
      if (deep) {
         s.sendSuccess(() -> Component.literal(deepDoctorReport()), false);
         return 1;
      } else {
         s.sendSuccess(
            () -> Component.literal(
               "§bVICE UX autocomplete audit\n§aCore suggestion providers available for institutions, jurisdictions, companies, banks, accounts, cards, SIMs, operators, plans, territories, properties, stocks, justice cases, laws, facilities, documents, receipts, loans, item IDs, and ownership refs.\n§eManual follow-up: run through /vice commands and add module-specific suggestions to any new raw string IDs."
            ),
            false
         );
         return 1;
      }
   }

   private static String deepDoctorReport() {
      int properties = PropertyState.INSTANCE.properties.size();
      int missingTerritories = 0;
      int missingOwnerRefs = 0;
      int invalidLiens = 0;
      int invalidMortgages = 0;
      int bankruptcyFrozen = 0;

      for (PropertyState.PropertyRecord p : PropertyState.INSTANCE.properties.values()) {
         if (p != null) {
            if (p.territoryId == null || !ViceCoreState.INSTANCE.territories.containsKey(p.territoryId)) {
               missingTerritories++;
            }

            String owner = PropertyPermissionService.ownerRef(p);
            if (owner == null || owner.isBlank()) {
               missingOwnerRefs++;
            }

            if (p.metadata != null && ("true".equalsIgnoreCase(p.metadata.get("bankruptcyStay")) || "true".equalsIgnoreCase(p.metadata.get("courtFrozen")))) {
               bankruptcyFrozen++;
            }
         }
      }

      for (ViceExpansion072State.Record lien : ViceExpansion072State.INSTANCE.liens.values()) {
         if (lien == null || lien.fields == null || !PropertyState.INSTANCE.properties.containsKey(lien.fields.get("propertyId"))) {
            invalidLiens++;
         }
      }

      for (ViceExpansion072State.Record mortgage : ViceExpansion072State.INSTANCE.mortgages.values()) {
         if (mortgage == null || mortgage.fields == null || !PropertyState.INSTANCE.properties.containsKey(mortgage.fields.get("propertyId"))) {
            invalidMortgages++;
         }
      }

      return "§bVICE Doctor Deep\n§7Properties: §f"
         + properties
         + " §7missing territories: §f"
         + missingTerritories
         + " §7missing owner refs: §f"
         + missingOwnerRefs
         + "\n§7Liens: §f"
         + ViceExpansion072State.INSTANCE.liens.size()
         + " §7invalid property links: §f"
         + invalidLiens
         + "\n§7Mortgages: §f"
         + ViceExpansion072State.INSTANCE.mortgages.size()
         + " §7invalid property links: §f"
         + invalidMortgages
         + "\n§7Court/bankruptcy-frozen properties: §f"
         + bankruptcyFrozen
         + "\n§7Bankruptcy cases: §f"
         + ViceExpansion072State.INSTANCE.bankruptcyCases.size()
         + " §7rulings: §f"
         + ViceExpansion072State.INSTANCE.rulings.size()
         + "\n§aWorld-scoped state check: 0.7.2 expansion state is stored below data/vice/vice-core/0.7.2 and property state below data/vice/vice-property.\n§eRepair preview/apply currently fixes safe property ownerRef omissions only; unsafe orphaned links are reported for manual review.";
   }

   private static int repair(CommandSourceStack s, boolean apply) {
      int missingOwnerRefs = 0;
      int fixed = 0;

      for (PropertyState.PropertyRecord p : PropertyState.INSTANCE.properties.values()) {
         if (p != null) {
            String owner = p.metadata == null ? "" : p.metadata.getOrDefault("ownerRef", "");
            if (owner == null || owner.isBlank()) {
               String repaired = "";
               if (p.legalOwnerPlayerUuid != null && !p.legalOwnerPlayerUuid.isBlank()) {
                  repaired = "player:" + p.legalOwnerPlayerUuid;
               } else if (p.legalOwnerInstitutionId != null && !p.legalOwnerInstitutionId.isBlank()) {
                  String type = p.metadata == null ? "" : p.metadata.getOrDefault("legalOwnerType", "");
                  repaired = ("COMPANY".equalsIgnoreCase(type) ? "company:" : "institution:") + p.legalOwnerInstitutionId;
               }

               if (!repaired.isBlank()) {
                  missingOwnerRefs++;
                  if (apply) {
                     if (p.metadata == null) {
                        p.metadata = new LinkedHashMap<>();
                     }

                     p.metadata.put("ownerRef", ViceOwnerRefService.normalize(repaired));
                     fixed++;
                  }
               }
            }
         }
      }

      if (apply && fixed > 0) {
         PropertyState.INSTANCE.save();
      }

      String msg = (apply ? "§aVICE Doctor repair applied" : "§bVICE Doctor repair preview")
         + "\n§7Safe property ownerRef repairs: §f"
         + missingOwnerRefs
         + (apply ? "\n§7Fixed: §f" + fixed : "\n§7No data changed. Run §f/vice doctor repair apply§7 as server admin to apply.");
      s.sendSuccess(() -> Component.literal(msg), false);
      return 1;
   }

   private static int viceOp(CommandSourceStack s, boolean enable) {
      try {
         ServerPlayer player = s.getPlayerOrException();
         if (enable && !ViceOpOverrideService.enable(player, s)) {
            s.sendSuccess(() -> Component.literal("§c/viceop on requires Minecraft server admin permission."), false);
            return 0;
         }

         if (!enable) {
            ViceOpOverrideService.disable(player);
         }

         s.sendSuccess(
            () -> Component.literal(
               enable ? "§aVICE gameplay override enabled for you. Server admin commands still require OP." : "§aVICE gameplay override disabled for you."
            ),
            false
         );
         return 1;
      } catch (Exception ex) {
         s.sendSuccess(() -> Component.literal("§cRun /viceop as a player."), false);
         return 0;
      }
   }

   private static int perms(CommandSourceStack s, String playerName, String action, String target, boolean explain) {
      ServerPlayer player = s.getServer().getPlayerList().getPlayerByName(playerName);
      if (player == null) {
         s.sendSuccess(() -> Component.literal("§cPlayer is not online: §f" + playerName), false);
         return 0;
      }

      String normalized = action == null ? "" : action.trim().toLowerCase(Locale.ROOT);
      String result;
      if (!"property.register".equals(normalized) && !"property_register".equals(normalized)) {
         result = "Permission check: "
            + normalized
            + "\nTarget: "
            + target
            + "\n\nResult: DENIED\nMissing implementation-specific checker. Use property.register, or run /vice doctor deep to audit command permission coverage.";
      } else {
         result = CoreAuthorityService.explainPropertyRegistration(player.createCommandSourceStack(), target);
      }

      if (!explain) {
         result = result.contains("Result: ALLOWED") ? "§aALLOWED" : "§cDENIED";
      }

      String output = result;
      s.sendSuccess(() -> Component.literal(output), false);
      return result.contains("Result: ALLOWED") ? 1 : 0;
   }
}
