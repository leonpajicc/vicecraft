package com.leon.vicecore;

import com.leon.vicecore.api.ViceDisplayApi;
import com.leon.vicecore.api.ViceLocationApi;
import com.leon.vicecore.api.VicePermissionService;
import com.leon.vicecore.api.VicePersonDirectory;
import com.leon.vicecore.api.ViceSuggestionApi;
import com.leon.vicecore.api.ViceTerritoryApi;
import com.leon.vicecore.beta.ViceBeta07Commands;
import com.leon.vicecore.beta.ViceContractState;
import com.leon.vicecore.beta.ViceDebtState;
import com.leon.vicecore.beta.ViceExpansion072Commands;
import com.leon.vicecore.beta.ViceExpansion072State;
import com.leon.vicecore.beta.ViceInsuranceState;
import com.leon.vicecore.beta.ViceLoanV2State;
import com.leon.vicecore.beta.ViceResourceCommands;
import com.leon.vicecore.command.ViceCommandRoot;
import com.leon.vicecore.migration.ViceOwnerRefMigrator;
import com.leon.vicecore.migration.VicePlayerMigrationService;
import com.leon.vicecore.ownership.ViceOwnershipTransferService;
import com.leon.vicecore.territory.BorderMarkerBlock;
import com.leon.vicecore.territory.TerritorySpatialIndex;
import com.leon.vicecore.territory.TerritoryWandItem;
import com.leon.vicecore.territory.ViceTerritoryService;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStarted;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopping;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Join;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.block.Block;

public class ViceCoreMod implements ModInitializer {
   public static final String MOD_ID = "vice-core";
   public static final String MOD_VERSION = "0.7.2-beta";
   public static final String API_VERSION = "0.7.2-beta";
   public static final Item TERRITORY_WAND = new TerritoryWandItem(
      new Properties().stacksTo(1).setId(ResourceKey.create(Registries.ITEM, id("territory_wand")))
   );
   public static final Block BORDER_MARKER = new BorderMarkerBlock(
      net.minecraft.world.level.block.state.BlockBehaviour.Properties.of().strength(0.6F).lightLevel(state -> 10).setId(ResourceKey.create(Registries.BLOCK, id("border_marker")))
   );

   public void onInitialize() {
      System.out.println("[VICE Core] Initializing VICE Core v0.7.2-beta");
      ViceAuthState.registerNetworking();
      Registry.register(BuiltInRegistries.BLOCK, id("border_marker"), BORDER_MARKER);
      Registry.register(
         BuiltInRegistries.ITEM,
         id("border_marker"),
         new BlockItem(BORDER_MARKER, new Properties().setId(ResourceKey.create(Registries.ITEM, id("border_marker"))))
      );
      Registry.register(BuiltInRegistries.ITEM, id("territory_wand"), TERRITORY_WAND);
      ServerLifecycleEvents.SERVER_STARTED.register((ServerStarted)server -> {
         ViceCoreState.attachServer(server);
         VicePersonDirectory.INSTANCE.attachServer(server);
         ViceContractState.INSTANCE.attachServer(server);
         ViceInsuranceState.INSTANCE.attachServer(server);
         ViceLoanV2State.INSTANCE.attachServer(server);
         ViceDebtState.INSTANCE.attachServer(server);
         ViceExpansion072State.INSTANCE.attachServer(server);
         VicePermissionService.attachServer(server);
         ViceAuthState.INSTANCE.attachServer(server);
         ViceOwnerRefMigrator.migrateWorld(server);
      });
      ServerTickEvents.END_SERVER_TICK.register((EndTick)server -> {
         ViceAuthState.INSTANCE.tick(server);
         ViceCoreState.INSTANCE.tickSave();
         if (server.getTickCount() % 1200 == 0) {
            ViceLoanV2State.INSTANCE.processDue();
            ViceInsuranceState.INSTANCE.processPremiums();
            ViceContractState.INSTANCE.processDue();
            ViceDebtState.INSTANCE.processDue();
         }
      });
      ServerLifecycleEvents.SERVER_STOPPING.register((ServerStopping)server -> {
         ViceCoreState.INSTANCE.flushNow();
         VicePersonDirectory.INSTANCE.save();
         ViceContractState.INSTANCE.save();
         ViceInsuranceState.INSTANCE.save();
         ViceLoanV2State.INSTANCE.save();
         ViceDebtState.INSTANCE.save();
         ViceExpansion072State.INSTANCE.save();
         VicePermissionService.save();
         ViceAuthState.INSTANCE.saveNow();
      });
      ServerPlayConnectionEvents.JOIN.register((Join)(handler, sender, server) -> {
         VicePersonDirectory.INSTANCE.registerRealPlayer(handler.getPlayer());
         ViceAuthState.INSTANCE.onJoin(handler.getPlayer());
      });
      ServerPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, server) -> ViceAuthState.INSTANCE.onDisconnect(handler.getPlayer()));
      CommandRegistrationCallback.EVENT.register((CommandRegistrationCallback)(dispatcher, registryAccess, environment) -> {
         ViceCommandRoot.registerBase(dispatcher);
         registerCommands(dispatcher);
         ViceBeta07Commands.register(dispatcher);
         ViceResourceCommands.register(dispatcher);
         ViceExpansion072Commands.register(dispatcher);
         ViceAuthState.INSTANCE.registerCommands(dispatcher);
         ViceCommandRoot.aliases(dispatcher, "institution", "institution", "jurisdiction", "jurisdiction", "territory", "territory", "core", "institution");
      });
   }

   public static Identifier id(String path) {
      return Identifier.fromNamespaceAndPath("vice-core", path);
   }

   private static void registerCommands(CommandDispatcher<CommandSourceStack> d) {
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                       "institution"
                                    )
                                    .then(
                                       ((LiteralArgumentBuilder)Commands.literal("create").requires(ViceCoreMod::isAdmin))
                                          .then(
                                             Commands.argument("type", StringArgumentType.word())
                                                .then(
                                                   Commands.argument("name", StringArgumentType.greedyString())
                                                      .executes(
                                                         c -> {
                                                            ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                                            ViceCoreState.InstitutionType type = ViceCoreState.InstitutionType.valueOf(
                                                               StringArgumentType.getString(c, "type").toUpperCase()
                                                            );
                                                            ViceCoreState.Institution inst = ViceCoreState.INSTANCE
                                                               .createInstitution(type, StringArgumentType.getString(c, "name"), p.getUUID());
                                                            msg(
                                                               p,
                                                               "§aCreated institution §f"
                                                                  + ViceDisplayApi.label("institution", inst.id)
                                                                  + " §8("
                                                                  + inst.id
                                                                  + ")"
                                                            );
                                                            return 1;
                                                         }
                                                      )
                                                )
                                          )
                                    ))
                                 .then(
                                    Commands.literal("info")
                                       .then(
                                          Commands.argument("id", StringArgumentType.word())
                                             .suggests(ViceSuggestionApi::institutions)
                                             .executes(
                                                c -> {
                                                   ViceCoreState.Institution i = ViceCoreState.INSTANCE.institutions.get(StringArgumentType.getString(c, "id"));
                                                   msg(
                                                      (CommandSourceStack)c.getSource(),
                                                      i == null
                                                         ? "§cUnknown institution."
                                                         : "§b"
                                                            + i.displayName
                                                            + " §8("
                                                            + i.id
                                                            + ") §7"
                                                            + i.type
                                                            + " "
                                                            + i.status
                                                            + "\n§7Parent: §f"
                                                            + ViceDisplayApi.label("institution", i.parentInstitutionId)
                                                            + " §7Jurisdiction: §f"
                                                            + ViceDisplayApi.label("jurisdiction", i.jurisdictionId)
                                                   );
                                                   return i == null ? 0 : 1;
                                                }
                                             )
                                       )
                                 ))
                              .then(Commands.literal("tree").then(Commands.argument("id", StringArgumentType.word()).executes(c -> {
                                 StringBuilder out = new StringBuilder();
                                 ViceCoreState.INSTANCE.appendInstitutionTree(StringArgumentType.getString(c, "id"), out, 0);
                                 msg((CommandSourceStack)c.getSource(), out.length() == 0 ? "§cUnknown institution." : out.toString());
                                 return out.length() == 0 ? 0 : 1;
                              }))))
                           .then(
                              ((LiteralArgumentBuilder)Commands.literal("rename").requires(ViceCoreMod::isAdmin))
                                 .then(
                                    Commands.argument("id", StringArgumentType.word())
                                       .then(
                                          Commands.argument("name", StringArgumentType.greedyString())
                                             .executes(
                                                c -> {
                                                   boolean ok = ViceCoreState.INSTANCE
                                                      .renameInstitution(
                                                         StringArgumentType.getString(c, "id"),
                                                         StringArgumentType.getString(c, "name"),
                                                         actor((CommandSourceStack)c.getSource())
                                                      );
                                                   msg((CommandSourceStack)c.getSource(), ok ? "§aInstitution renamed." : "§cUnknown institution.");
                                                   return ok ? 1 : 0;
                                                }
                                             )
                                       )
                                 )
                           ))
                        .then(
                           ((LiteralArgumentBuilder)Commands.literal("set-parent").requires(ViceCoreMod::isAdmin))
                              .then(
                                 Commands.argument("child", StringArgumentType.word())
                                    .then(
                                       Commands.argument("parent", StringArgumentType.word())
                                          .executes(
                                             c -> {
                                                boolean ok = ViceCoreState.INSTANCE
                                                   .setInstitutionParent(
                                                      StringArgumentType.getString(c, "child"),
                                                      StringArgumentType.getString(c, "parent"),
                                                      actor((CommandSourceStack)c.getSource())
                                                   );
                                                msg((CommandSourceStack)c.getSource(), ok ? "§aParent set." : "§cUnknown institution or invalid parent.");
                                                return ok ? 1 : 0;
                                             }
                                          )
                                    )
                              )
                        ))
                     .then(Commands.literal("list").executes(c -> {
                        for (ViceCoreState.Institution i : ViceCoreState.INSTANCE.institutions.values()) {
                           msg((CommandSourceStack)c.getSource(), "§e" + i.displayName + " §7" + i.type + " §8" + i.id);
                        }

                        return 1;
                     })))
                  .then(
                     ((LiteralArgumentBuilder)Commands.literal("set-status").requires(ViceCoreMod::isAdmin))
                        .then(
                           Commands.argument("id", StringArgumentType.word())
                              .then(
                                 Commands.argument("status", StringArgumentType.word())
                                    .executes(
                                       c -> {
                                          boolean ok = ViceCoreState.INSTANCE
                                             .setInstitutionStatus(
                                                StringArgumentType.getString(c, "id"),
                                                ViceCoreState.InstitutionStatus.valueOf(StringArgumentType.getString(c, "status").toUpperCase()),
                                                actor((CommandSourceStack)c.getSource())
                                             );
                                          msg((CommandSourceStack)c.getSource(), ok ? "§aStatus set." : "§cUnknown institution.");
                                          return ok ? 1 : 0;
                                       }
                                    )
                              )
                        )
                  ))
               .then(
                  ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("employee")
                              .then(
                                 ((LiteralArgumentBuilder)Commands.literal("add").requires(ViceCoreMod::isAdmin))
                                    .then(
                                       Commands.argument("institution", StringArgumentType.word())
                                          .suggests(ViceSuggestionApi::institutions)
                                          .then(
                                             Commands.argument("player", StringArgumentType.word())
                                                .then(
                                                   Commands.argument("tier", StringArgumentType.word())
                                                      .executes(
                                                         c -> {
                                                            ServerPlayer target = ((CommandSourceStack)c.getSource())
                                                               .getServer()
                                                               .getPlayerList()
                                                               .getPlayerByName(StringArgumentType.getString(c, "player"));
                                                            if (target == null) {
                                                               msg((CommandSourceStack)c.getSource(), "§cPlayer must be online for this command.");
                                                               return 0;
                                                            } else {
                                                               ViceCoreState.EmployeeTier tier = ViceCoreState.EmployeeTier.valueOf(
                                                                  StringArgumentType.getString(c, "tier").toUpperCase()
                                                               );
                                                               boolean ok = ViceCoreState.INSTANCE
                                                                  .addEmployee(
                                                                     StringArgumentType.getString(c, "institution"),
                                                                     target.getUUID(),
                                                                     tier,
                                                                     actor((CommandSourceStack)c.getSource())
                                                                  );
                                                               msg((CommandSourceStack)c.getSource(), ok ? "§aEmployee added." : "§cUnknown institution.");
                                                               return ok ? 1 : 0;
                                                            }
                                                         }
                                                      )
                                                )
                                          )
                                    )
                              ))
                           .then(
                              ((LiteralArgumentBuilder)Commands.literal("remove").requires(ViceCoreMod::isAdmin))
                                 .then(
                                    Commands.argument("institution", StringArgumentType.word())
                                       .suggests(ViceSuggestionApi::institutions)
                                       .then(
                                          Commands.argument("player", StringArgumentType.word())
                                             .executes(
                                                c -> {
                                                   ServerPlayer target = ((CommandSourceStack)c.getSource())
                                                      .getServer()
                                                      .getPlayerList()
                                                      .getPlayerByName(StringArgumentType.getString(c, "player"));
                                                   if (target == null) {
                                                      msg((CommandSourceStack)c.getSource(), "§cPlayer must be online for this command.");
                                                      return 0;
                                                   } else {
                                                      boolean ok = ViceCoreState.INSTANCE
                                                         .removeEmployee(
                                                            StringArgumentType.getString(c, "institution"),
                                                            target.getUUID(),
                                                            actor((CommandSourceStack)c.getSource())
                                                         );
                                                      msg((CommandSourceStack)c.getSource(), ok ? "§aEmployee removed." : "§cNo membership found.");
                                                      return ok ? 1 : 0;
                                                   }
                                                }
                                             )
                                       )
                                 )
                           ))
                        .then(
                           ((LiteralArgumentBuilder)Commands.literal("tier").requires(ViceCoreMod::isAdmin))
                              .then(
                                 Commands.argument("institution", StringArgumentType.word())
                                    .suggests(ViceSuggestionApi::institutions)
                                    .then(
                                       Commands.argument("player", StringArgumentType.word())
                                          .then(
                                             Commands.argument("tier", StringArgumentType.word())
                                                .executes(
                                                   c -> {
                                                      ServerPlayer target = ((CommandSourceStack)c.getSource())
                                                         .getServer()
                                                         .getPlayerList()
                                                         .getPlayerByName(StringArgumentType.getString(c, "player"));
                                                      if (target == null) {
                                                         msg((CommandSourceStack)c.getSource(), "§cPlayer must be online for this command.");
                                                         return 0;
                                                      } else {
                                                         boolean ok = ViceCoreState.INSTANCE
                                                            .setEmployeeTier(
                                                               StringArgumentType.getString(c, "institution"),
                                                               target.getUUID(),
                                                               ViceCoreState.EmployeeTier.valueOf(StringArgumentType.getString(c, "tier").toUpperCase()),
                                                               actor((CommandSourceStack)c.getSource())
                                                            );
                                                         msg((CommandSourceStack)c.getSource(), ok ? "§aTier set." : "§cNo membership found.");
                                                         return ok ? 1 : 0;
                                                      }
                                                   }
                                                )
                                          )
                                    )
                              )
                        ))
                     .then(
                        Commands.literal("list")
                           .then(
                              Commands.argument("institution", StringArgumentType.word())
                                 .executes(
                                    c -> {
                                       for (ViceCoreState.Membership m : ViceCoreState.INSTANCE.memberships.values()) {
                                          if (m.institutionId.equals(StringArgumentType.getString(c, "institution"))) {
                                             msg(
                                                (CommandSourceStack)c.getSource(),
                                                "§e"
                                                   + VicePersonDirectory.INSTANCE.displayName(m.playerUuid)
                                                   + " §f"
                                                   + m.tier
                                                   + " §7"
                                                   + m.status
                                                   + " §8("
                                                   + VicePersonDirectory.shortUuid(m.playerUuid)
                                                   + ")"
                                             );
                                          }
                                       }

                                       return 1;
                                    }
                                 )
                           )
                     )
               ))
            .then(
               ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("permission")
                        .then(
                           ((LiteralArgumentBuilder)Commands.literal("grant").requires(ViceCoreMod::isAdmin))
                              .then(
                                 Commands.argument("institution", StringArgumentType.word())
                                    .then(
                                       Commands.argument("target", StringArgumentType.word())
                                          .then(
                                             Commands.argument("permission", StringArgumentType.word())
                                                .executes(
                                                   c -> {
                                                      boolean ok = ViceCoreState.INSTANCE
                                                         .grantPermission(
                                                            StringArgumentType.getString(c, "institution"),
                                                            StringArgumentType.getString(c, "target"),
                                                            StringArgumentType.getString(c, "permission"),
                                                            actor((CommandSourceStack)c.getSource())
                                                         );
                                                      msg((CommandSourceStack)c.getSource(), ok ? "§aPermission granted." : "§cUnknown institution.");
                                                      return ok ? 1 : 0;
                                                   }
                                                )
                                          )
                                    )
                              )
                        ))
                     .then(
                        ((LiteralArgumentBuilder)Commands.literal("revoke").requires(ViceCoreMod::isAdmin))
                           .then(
                              Commands.argument("institution", StringArgumentType.word())
                                 .then(
                                    Commands.argument("target", StringArgumentType.word())
                                       .then(
                                          Commands.argument("permission", StringArgumentType.word())
                                             .executes(
                                                c -> {
                                                   boolean ok = ViceCoreState.INSTANCE
                                                      .revokePermission(
                                                         StringArgumentType.getString(c, "institution"),
                                                         StringArgumentType.getString(c, "target"),
                                                         StringArgumentType.getString(c, "permission"),
                                                         actor((CommandSourceStack)c.getSource())
                                                      );
                                                   msg((CommandSourceStack)c.getSource(), ok ? "§aPermission revoked." : "§cUnknown institution.");
                                                   return ok ? 1 : 0;
                                                }
                                             )
                                       )
                                 )
                           )
                     ))
                  .then(
                     Commands.literal("check")
                        .then(
                           Commands.argument("institution", StringArgumentType.word())
                              .suggests(ViceSuggestionApi::institutions)
                              .then(
                                 Commands.argument("player", StringArgumentType.word())
                                    .then(
                                       Commands.argument("permission", StringArgumentType.word())
                                          .executes(
                                             c -> {
                                                ServerPlayer target = ((CommandSourceStack)c.getSource())
                                                   .getServer()
                                                   .getPlayerList()
                                                   .getPlayerByName(StringArgumentType.getString(c, "player"));
                                                boolean ok = target != null
                                                   && ViceCoreState.INSTANCE
                                                      .can(
                                                         target.getUUID(),
                                                         StringArgumentType.getString(c, "permission"),
                                                         StringArgumentType.getString(c, "institution")
                                                      );
                                                msg((CommandSourceStack)c.getSource(), ok ? "§aAllowed." : "§cDenied.");
                                                return ok ? 1 : 0;
                                             }
                                          )
                                    )
                              )
                        )
                  )
            )
      );
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("jurisdiction")
                     .then(
                        ((LiteralArgumentBuilder)Commands.literal("create").requires(ViceCoreMod::isAdmin))
                           .then(
                              Commands.argument("name", StringArgumentType.word())
                                 .then(
                                    Commands.argument("governingInstitution", StringArgumentType.word())
                                       .executes(
                                          c -> {
                                             ViceCoreState.Jurisdiction j = ViceCoreState.INSTANCE
                                                .createJurisdiction(
                                                   StringArgumentType.getString(c, "name"),
                                                   StringArgumentType.getString(c, "governingInstitution"),
                                                   actor((CommandSourceStack)c.getSource())
                                                );
                                             msg((CommandSourceStack)c.getSource(), j == null ? "§cUnknown governing institution." : "§aCreated jurisdiction §f" + j.id);
                                             return j == null ? 0 : 1;
                                          }
                                       )
                                 )
                           )
                     ))
                  .then(
                     ((LiteralArgumentBuilder)Commands.literal("set-parent").requires(ViceCoreMod::isAdmin))
                        .then(
                           Commands.argument("child", StringArgumentType.word())
                              .then(
                                 Commands.argument("parent", StringArgumentType.word())
                                    .executes(
                                       c -> {
                                          boolean ok = ViceCoreState.INSTANCE
                                             .setJurisdictionParent(
                                                StringArgumentType.getString(c, "child"),
                                                StringArgumentType.getString(c, "parent"),
                                                actor((CommandSourceStack)c.getSource())
                                             );
                                          msg((CommandSourceStack)c.getSource(), ok ? "§aParent set." : "§cUnknown jurisdiction.");
                                          return ok ? 1 : 0;
                                       }
                                    )
                              )
                        )
                  ))
               .then(
                  Commands.literal("info")
                     .then(
                        Commands.argument("id", StringArgumentType.word())
                           .executes(
                              c -> {
                                 ViceCoreState.Jurisdiction j = ViceCoreState.INSTANCE.jurisdictions.get(StringArgumentType.getString(c, "id"));
                                 msg(
                                    (CommandSourceStack)c.getSource(),
                                    j == null
                                       ? "§cUnknown jurisdiction."
                                       : "§b"
                                          + j.name
                                          + " §8("
                                          + j.id
                                          + ") §7Gov: §f"
                                          + ViceDisplayApi.label("institution", j.governingInstitutionId)
                                          + " §7Parent: §f"
                                          + ViceDisplayApi.label("jurisdiction", j.parentJurisdictionId)
                                 );
                                 return j == null ? 0 : 1;
                              }
                           )
                     )
               ))
            .then(Commands.literal("list").executes(c -> {
               for (ViceCoreState.Jurisdiction j : ViceCoreState.INSTANCE.jurisdictions.values()) {
                  msg((CommandSourceStack)c.getSource(), "§e" + j.name + " §8" + j.id);
               }

               return 1;
            }))
      );
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                                  "territory"
                                                               )
                                                               .then(
                                                                  Commands.literal("create")
                                                                     .then(
                                                                        Commands.argument("institution", StringArgumentType.word())
                                                                           .then(
                                                                              ((RequiredArgumentBuilder)Commands.argument(
                                                                                       "name", StringArgumentType.string()
                                                                                    )
                                                                                    .executes(
                                                                                       c -> {
                                                                                          ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                                                                          ViceCoreState.Territory t = ViceTerritoryService.createDraft(
                                                                                             p,
                                                                                             StringArgumentType.getString(c, "institution"),
                                                                                             StringArgumentType.getString(c, "name")
                                                                                          );
                                                                                          msg(
                                                                                             p,
                                                                                             t == null
                                                                                                ? "§cNot authorized or unknown institution."
                                                                                                : "§aDraft territory §f"
                                                                                                   + t.id
                                                                                                   + "§a. Place border markers, then /territory confirm "
                                                                                                   + t.id
                                                                                          );
                                                                                          return t == null ? 0 : 1;
                                                                                       }
                                                                                    ))
                                                                                 .then(
                                                                                    Commands.argument("purpose", StringArgumentType.word())
                                                                                       .executes(
                                                                                          c -> {
                                                                                             ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                                                                             ViceCoreState.Territory t = ViceTerritoryService.createDraft(
                                                                                                p,
                                                                                                StringArgumentType.getString(c, "institution"),
                                                                                                StringArgumentType.getString(c, "name"),
                                                                                                ViceCoreState.TerritoryPurpose.valueOf(
                                                                                                   StringArgumentType.getString(c, "purpose").toUpperCase()
                                                                                                )
                                                                                             );
                                                                                             msg(
                                                                                                p,
                                                                                                t == null
                                                                                                   ? "§cNot authorized or unknown institution."
                                                                                                   : "§aDraft "
                                                                                                      + t.purpose
                                                                                                      + " territory §f"
                                                                                                      + t.id
                                                                                                      + "§a. Place border markers, then /territory confirm "
                                                                                                      + t.id
                                                                                             );
                                                                                             return t == null ? 0 : 1;
                                                                                          }
                                                                                       )
                                                                                 )
                                                                           )
                                                                     )
                                                               ))
                                                            .then(
                                                               ((LiteralArgumentBuilder)Commands.literal("set-purpose").requires(ViceCoreMod::isAdmin))
                                                                  .then(
                                                                     Commands.argument("territoryId", StringArgumentType.word())
                                                                        .then(
                                                                           Commands.argument("purpose", StringArgumentType.word())
                                                                              .executes(
                                                                                 c -> {
                                                                                    boolean ok = ViceCoreState.INSTANCE
                                                                                       .setTerritoryPurpose(
                                                                                          StringArgumentType.getString(c, "territoryId"),
                                                                                          ViceCoreState.TerritoryPurpose.valueOf(
                                                                                             StringArgumentType.getString(c, "purpose").toUpperCase()
                                                                                          ),
                                                                                          actor((CommandSourceStack)c.getSource())
                                                                                       );
                                                                                    msg(
                                                                                       (CommandSourceStack)c.getSource(),
                                                                                       ok ? "§aTerritory purpose updated." : "§cUnknown territory."
                                                                                    );
                                                                                    return ok ? 1 : 0;
                                                                                 }
                                                                              )
                                                                        )
                                                                  )
                                                            ))
                                                         .then(
                                                            Commands.literal("wand")
                                                               .then(
                                                                  Commands.argument("territoryId", StringArgumentType.word())
                                                                     .suggests(ViceSuggestionApi::territories)
                                                                     .executes(
                                                                        c -> {
                                                                           boolean ok = ViceTerritoryService.giveMarkers(
                                                                              ((CommandSourceStack)c.getSource()).getPlayerOrException(),
                                                                              StringArgumentType.getString(c, "territoryId")
                                                                           );
                                                                           msg(
                                                                              (CommandSourceStack)c.getSource(),
                                                                              ok ? "§aBorder markers granted." : "§cNo editable draft for you."
                                                                           );
                                                                           return ok ? 1 : 0;
                                                                        }
                                                                     )
                                                               )
                                                         ))
                                                      .then(
                                                         Commands.literal("confirm")
                                                            .then(
                                                               Commands.argument("territoryId", StringArgumentType.word())
                                                                  .suggests(ViceSuggestionApi::territories)
                                                                  .executes(
                                                                     c -> {
                                                                        boolean ok = ViceTerritoryService.confirm(
                                                                           ((CommandSourceStack)c.getSource()).getPlayerOrException(),
                                                                           StringArgumentType.getString(c, "territoryId")
                                                                        );
                                                                        msg(
                                                                           (CommandSourceStack)c.getSource(),
                                                                           ok ? "§aTerritory confirmed." : "§cInvalid polygon or no editable draft."
                                                                        );
                                                                        return ok ? 1 : 0;
                                                                     }
                                                                  )
                                                            )
                                                      ))
                                                   .then(Commands.literal("draft").then(Commands.literal("info").executes(c -> {
                                                      msg((CommandSourceStack)c.getSource(), ViceTerritoryService.draftInfo(((CommandSourceStack)c.getSource()).getPlayerOrException()));
                                                      return 1;
                                                   }))))
                                                .then(Commands.literal("validate").executes(c -> {
                                                   msg((CommandSourceStack)c.getSource(), ViceTerritoryService.validateDraft(((CommandSourceStack)c.getSource()).getPlayerOrException()));
                                                   return 1;
                                                })))
                                             .then(Commands.literal("close").executes(c -> {
                                                boolean ok = ViceTerritoryService.closeDraft(((CommandSourceStack)c.getSource()).getPlayerOrException());
                                                if (!ok) {
                                                   msg(
                                                      (CommandSourceStack)c.getSource(), "§cTerritory draft cannot be closed yet. Use /territory validate for details."
                                                   );
                                                }

                                                return ok ? 1 : 0;
                                             })))
                                          .then(
                                             Commands.literal("cancel")
                                                .then(
                                                   Commands.argument("territoryId", StringArgumentType.word())
                                                      .suggests(ViceSuggestionApi::territories)
                                                      .executes(c -> {
                                                         boolean ok = ViceTerritoryService.cancel(
                                                            ((CommandSourceStack)c.getSource()).getPlayerOrException(), StringArgumentType.getString(c, "territoryId")
                                                         );
                                                         msg((CommandSourceStack)c.getSource(), ok ? "§aTerritory draft cancelled." : "§cNo editable draft.");
                                                         return ok ? 1 : 0;
                                                      })
                                                )
                                          ))
                                       .then(
                                          Commands.literal("info")
                                             .then(
                                                Commands.argument("territoryId", StringArgumentType.word())
                                                   .suggests(ViceSuggestionApi::territories)
                                                   .executes(
                                                      c -> {
                                                         ViceCoreState.Territory t = ViceCoreState.INSTANCE
                                                            .territories
                                                            .get(StringArgumentType.getString(c, "territoryId"));
                                                         msg(
                                                            (CommandSourceStack)c.getSource(),
                                                            t == null
                                                               ? "§cUnknown territory."
                                                               : "§b"
                                                                  + t.name
                                                                  + " §8("
                                                                  + t.id
                                                                  + ") §7"
                                                                  + t.status
                                                                  + " "
                                                                  + t.mode
                                                                  + " "
                                                                  + t.purpose
                                                                  + " §7points: §f"
                                                                  + t.points.size()
                                                         );
                                                         return t == null ? 0 : 1;
                                                      }
                                                   )
                                             )
                                       ))
                                    .then(
                                       Commands.literal("list")
                                          .then(
                                             Commands.argument("institution", StringArgumentType.word())
                                                .suggests(ViceSuggestionApi::institutions)
                                                .executes(c -> {
                                                   for (ViceCoreState.Territory t : ViceCoreState.INSTANCE.territories.values()) {
                                                      if (StringArgumentType.getString(c, "institution").equals(t.ownerInstitutionId)) {
                                                         msg((CommandSourceStack)c.getSource(), "§e" + t.name + " §7" + t.status + " §8" + t.id);
                                                      }
                                                   }

                                                   return 1;
                                                })
                                          )
                                    ))
                                 .then(
                                    Commands.literal("contains")
                                       .then(
                                          Commands.argument("x", IntegerArgumentType.integer())
                                             .then(
                                                Commands.argument("z", IntegerArgumentType.integer())
                                                   .executes(
                                                      c -> {
                                                         ViceCoreState.Territory t = ViceCoreState.INSTANCE
                                                            .get2DTerritoryAt(IntegerArgumentType.getInteger(c, "x"), IntegerArgumentType.getInteger(c, "z"));
                                                         msg((CommandSourceStack)c.getSource(), t == null ? "§7No territory." : "§aInside §f" + t.name + " §8" + t.id);
                                                         return t == null ? 0 : 1;
                                                      }
                                                   )
                                             )
                                       )
                                 ))
                              .then(
                                 ((LiteralArgumentBuilder)Commands.literal("delete").requires(ViceCoreMod::isAdmin))
                                    .then(
                                       Commands.argument("territoryId", StringArgumentType.word())
                                          .suggests(ViceSuggestionApi::territories)
                                          .executes(c -> {
                                             boolean ok = ViceCoreState.INSTANCE
                                                .deleteTerritory(StringArgumentType.getString(c, "territoryId"), actor((CommandSourceStack)c.getSource()));
                                             msg((CommandSourceStack)c.getSource(), ok ? "§aTerritory deleted." : "§cUnknown territory.");
                                             return ok ? 1 : 0;
                                          })
                                    )
                              ))
                           .then(
                              Commands.literal("add-area")
                                 .then(
                                    Commands.argument("territoryId", StringArgumentType.word())
                                       .executes(
                                          c -> changeDraft(
                                             ((CommandSourceStack)c.getSource()).getPlayerOrException(),
                                             StringArgumentType.getString(c, "territoryId"),
                                             ViceCoreState.TerritoryChangeType.ADD_AREA
                                          )
                                       )
                                 )
                           ))
                        .then(
                           Commands.literal("remove-area")
                              .then(
                                 Commands.argument("territoryId", StringArgumentType.word())
                                    .executes(
                                       c -> changeDraft(
                                          ((CommandSourceStack)c.getSource()).getPlayerOrException(),
                                          StringArgumentType.getString(c, "territoryId"),
                                          ViceCoreState.TerritoryChangeType.REMOVE_AREA
                                       )
                                    )
                              )
                        ))
                     .then(
                        Commands.literal("replace-border")
                           .then(
                              Commands.argument("territoryId", StringArgumentType.word())
                                 .executes(
                                    c -> changeDraft(
                                       ((CommandSourceStack)c.getSource()).getPlayerOrException(),
                                       StringArgumentType.getString(c, "territoryId"),
                                       ViceCoreState.TerritoryChangeType.REPLACE_BORDER
                                    )
                                 )
                           )
                     ))
                  .then(
                     Commands.literal("confirm-change")
                        .then(Commands.argument("territoryId", StringArgumentType.word()).suggests(ViceSuggestionApi::territories).executes(c -> {
                           boolean ok = ViceTerritoryService.confirmChange(
                              ((CommandSourceStack)c.getSource()).getPlayerOrException(), StringArgumentType.getString(c, "territoryId")
                           );
                           msg((CommandSourceStack)c.getSource(), ok ? "§aTerritory change confirmed." : "§cInvalid change draft.");
                           return ok ? 1 : 0;
                        }))
                  ))
               .then(
                  Commands.literal("cancel-change")
                     .then(Commands.argument("territoryId", StringArgumentType.word()).suggests(ViceSuggestionApi::territories).executes(c -> {
                        boolean ok = ViceTerritoryService.cancel(((CommandSourceStack)c.getSource()).getPlayerOrException(), StringArgumentType.getString(c, "territoryId"));
                        msg((CommandSourceStack)c.getSource(), ok ? "§aTerritory change cancelled." : "§cNo editable change draft.");
                        return ok ? 1 : 0;
                     }))
               ))
            .then(
               Commands.literal("history")
                  .then(Commands.argument("territoryId", StringArgumentType.word()).suggests(ViceSuggestionApi::territories).executes(c -> {
                     ViceCoreState.Territory t = ViceCoreState.INSTANCE.territories.get(StringArgumentType.getString(c, "territoryId"));
                     if (t == null) {
                        msg((CommandSourceStack)c.getSource(), "§cUnknown territory.");
                        return 0;
                     }

                     for (ViceCoreState.TerritoryHistory h : t.history) {
                        msg((CommandSourceStack)c.getSource(), "§e" + h.timestamp + " §7" + h.changeType + " §f" + h.points.size() + " points");
                     }

                     return 1;
                  }))
            )
      );
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("document")
                  .then(
                     Commands.literal("info")
                        .then(Commands.argument("id", StringArgumentType.word()).suggests(ViceSuggestionApi::documents).executes(c -> {
                           ViceCoreState.DocumentRecord doc = ViceCoreState.INSTANCE.documents.get(StringArgumentType.getString(c, "id"));
                           msg(
                              (CommandSourceStack)c.getSource(),
                              doc == null ? "§cUnknown document." : "§b" + doc.title + " §8(" + doc.id + ") §7" + doc.type + " " + doc.status
                           );
                           return doc == null ? 0 : 1;
                        }))
                  ))
               .then(Commands.literal("list").then(Commands.argument("institution", StringArgumentType.word()).executes(c -> {
                  for (ViceCoreState.DocumentRecord doc : ViceCoreState.INSTANCE.documents.values()) {
                     if (StringArgumentType.getString(c, "institution").equals(doc.issuerInstitutionId)) {
                        msg((CommandSourceStack)c.getSource(), "§e" + doc.id + " §f" + doc.title + " §7" + doc.status);
                     }
                  }

                  return 1;
               }))))
            .then(
               ((LiteralArgumentBuilder)Commands.literal("set-status").requires(ViceCoreMod::isAdmin))
                  .then(
                     Commands.argument("id", StringArgumentType.word())
                        .then(
                           Commands.argument("status", StringArgumentType.word())
                              .executes(
                                 c -> {
                                    boolean ok = ViceCoreState.INSTANCE
                                       .setDocumentStatus(
                                          StringArgumentType.getString(c, "id"),
                                          ViceCoreState.DocumentStatus.valueOf(StringArgumentType.getString(c, "status").toUpperCase()),
                                          actor((CommandSourceStack)c.getSource())
                                       );
                                    msg((CommandSourceStack)c.getSource(), ok ? "§aDocument status set." : "§cUnknown document.");
                                    return ok ? 1 : 0;
                                 }
                              )
                        )
                  )
            )
      );
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                         "core"
                                                      )
                                                      .then(
                                                         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("audit")
                                                                  .then(Commands.literal("recent").executes(c -> {
                                                                     ViceCoreState.INSTANCE
                                                                        .recentAudit()
                                                                        .forEach(a -> msg((CommandSourceStack)c.getSource(), a.toLine()));
                                                                     return 1;
                                                                  })))
                                                               .then(
                                                                  Commands.literal("entity")
                                                                     .then(
                                                                        Commands.argument("id", StringArgumentType.word())
                                                                           .executes(
                                                                              c -> {
                                                                                 ViceCoreState.INSTANCE
                                                                                    .auditForEntity(StringArgumentType.getString(c, "id"))
                                                                                    .forEach(a -> msg((CommandSourceStack)c.getSource(), a.toLine()));
                                                                                 return 1;
                                                                              }
                                                                           )
                                                                     )
                                                               ))
                                                            .then(
                                                               Commands.literal("player")
                                                                  .then(Commands.argument("player", StringArgumentType.word()).executes(c -> {
                                                                     String name = StringArgumentType.getString(c, "player");
                                                                     ServerPlayer p = ((CommandSourceStack)c.getSource()).getServer().getPlayerList().getPlayerByName(name);
                                                                     if (p != null) {
                                                                        ViceCoreState.INSTANCE
                                                                           .auditForActor(p.getUUID().toString())
                                                                           .forEach(a -> msg((CommandSourceStack)c.getSource(), a.toLine()));
                                                                     }

                                                                     return 1;
                                                                  }))
                                                            )
                                                      ))
                                                   .then(
                                                      Commands.literal("integrations")
                                                         .executes(
                                                            c -> {
                                                               ViceCoreState.INSTANCE
                                                                  .integrationRegistry
                                                                  .providers
                                                                  .values()
                                                                  .forEach(
                                                                     pr -> msg(
                                                                        (CommandSourceStack)c.getSource(), "§e" + pr.kind + " §f" + pr.modId + " §7" + pr.version
                                                                     )
                                                                  );
                                                               return 1;
                                                            }
                                                         )
                                                   ))
                                                .then(Commands.literal("version").executes(c -> {
                                                   msg((CommandSourceStack)c.getSource(), "§bVICE Core §f0.7.2-beta §7API §f0.7.2-beta");
                                                   return 1;
                                                })))
                                             .then(
                                                ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                                     "resolve"
                                                                  )
                                                                  .then(
                                                                     Commands.argument("query", StringArgumentType.greedyString())
                                                                        .suggests(ViceSuggestionApi::allRefs)
                                                                        .executes(c -> {
                                                                           ViceDisplayApi.DisplayRef ref = ViceDisplayApi.resolveAuto(
                                                                              StringArgumentType.getString(c, "query")
                                                                           );
                                                                           msg((CommandSourceStack)c.getSource(), ref.toChatLine(true));
                                                                           return ref.found() ? 1 : 0;
                                                                        })
                                                                  ))
                                                               .then(
                                                                  Commands.literal("institution")
                                                                     .then(
                                                                        Commands.argument("id", StringArgumentType.word())
                                                                           .suggests(ViceSuggestionApi::institutions)
                                                                           .executes(c -> {
                                                                              ViceDisplayApi.DisplayRef r = ViceDisplayApi.resolve(
                                                                                 "institution", StringArgumentType.getString(c, "id")
                                                                              );
                                                                              msg((CommandSourceStack)c.getSource(), r.toChatLine(true));
                                                                              return r.found() ? 1 : 0;
                                                                           })
                                                                     )
                                                               ))
                                                            .then(
                                                               Commands.literal("jurisdiction")
                                                                  .then(
                                                                     Commands.argument("ref", StringArgumentType.word())
                                                                        .suggests(ViceSuggestionApi::jurisdictions)
                                                                        .executes(c -> {
                                                                           ViceDisplayApi.DisplayRef r = ViceDisplayApi.resolve(
                                                                              "jurisdiction", StringArgumentType.getString(c, "ref")
                                                                           );
                                                                           msg((CommandSourceStack)c.getSource(), r.toChatLine(true));
                                                                           return r.found() ? 1 : 0;
                                                                        })
                                                                  )
                                                            ))
                                                         .then(
                                                            Commands.literal("company")
                                                               .then(
                                                                  Commands.argument("ref", StringArgumentType.word())
                                                                     .suggests(ViceSuggestionApi::companies)
                                                                     .executes(c -> {
                                                                        ViceDisplayApi.DisplayRef r = ViceDisplayApi.resolve(
                                                                           "company", StringArgumentType.getString(c, "ref")
                                                                        );
                                                                        msg((CommandSourceStack)c.getSource(), r.toChatLine(true));
                                                                        return r.found() ? 1 : 0;
                                                                     })
                                                               )
                                                         ))
                                                      .then(
                                                         Commands.literal("account")
                                                            .then(
                                                               Commands.argument("number", StringArgumentType.word())
                                                                  .suggests(ViceSuggestionApi::accounts)
                                                                  .executes(c -> {
                                                                     ViceDisplayApi.DisplayRef r = ViceDisplayApi.resolve(
                                                                        "account", StringArgumentType.getString(c, "number")
                                                                     );
                                                                     msg((CommandSourceStack)c.getSource(), r.toChatLine(true));
                                                                     return r.found() ? 1 : 0;
                                                                  })
                                                            )
                                                      ))
                                                   .then(
                                                      Commands.literal("stock")
                                                         .then(
                                                            Commands.argument("ticker", StringArgumentType.word())
                                                               .suggests(ViceSuggestionApi::stockTickers)
                                                               .executes(c -> {
                                                                  ViceDisplayApi.DisplayRef r = ViceDisplayApi.resolve(
                                                                     "stock", StringArgumentType.getString(c, "ticker")
                                                                  );
                                                                  msg((CommandSourceStack)c.getSource(), r.toChatLine(true));
                                                                  return r.found() ? 1 : 0;
                                                               })
                                                         )
                                                   )
                                             ))
                                          .then(Commands.literal("doctor").then(Commands.literal("ux").executes(c -> {
                                             for (String line : ViceDisplayApi.doctorUx()) {
                                                msg((CommandSourceStack)c.getSource(), line);
                                             }

                                             return 1;
                                          }))))
                                       .then(Commands.literal("doctor").executes(c -> {
                                          ViceCoreState.INSTANCE.doctor().forEach(line -> msg((CommandSourceStack)c.getSource(), line));
                                          return 1;
                                       })))
                                    .then(((LiteralArgumentBuilder)Commands.literal("migrate").requires(ViceCoreMod::isAdmin)).executes(c -> {
                                       int count = ViceCoreState.INSTANCE.runAdditiveMigration(actor((CommandSourceStack)c.getSource()));
                                       msg((CommandSourceStack)c.getSource(), "§aMigration completed. Imported/verified §f" + count + " §aentities.");
                                       return 1;
                                    })))
                                 .then(((LiteralArgumentBuilder)Commands.literal("save-now").requires(ViceCoreMod::isAdmin)).executes(c -> {
                                    ViceCoreState.INSTANCE.flushNow();
                                    msg((CommandSourceStack)c.getSource(), "§aVICE Core saved.");
                                    return 1;
                                 })))
                              .then(
                                 ((LiteralArgumentBuilder)Commands.literal("migrate-player").requires(ViceCoreMod::isAdmin))
                                    .then(
                                       Commands.argument("oldUuid", StringArgumentType.word())
                                          .then(Commands.argument("newUuid", StringArgumentType.word()).executes(ViceCoreMod::migratePlayerUuidCommand))
                                    )
                              ))
                           .then(
                              Commands.literal("transfer-player-ownership")
                                 .then(
                                    Commands.argument("fromUuid", StringArgumentType.word())
                                       .suggests(ViceSuggestionApi::persons)
                                       .then(
                                          Commands.argument("toUuid", StringArgumentType.word())
                                             .suggests(ViceSuggestionApi::persons)
                                             .executes(ViceCoreMod::transferPlayerOwnershipCommand)
                                       )
                                 )
                           ))
                        .then(
                           Commands.literal("transfer")
                              .then(
                                 Commands.argument("type", StringArgumentType.word())
                                    .suggests(ViceSuggestionApi::ownershipTypes)
                                    .then(
                                       Commands.argument("id", StringArgumentType.word())
                                          .suggests(ViceSuggestionApi::ownershipObjectIds)
                                          .then(
                                             Commands.argument("toPlayer", StringArgumentType.word())
                                                .suggests(ViceSuggestionApi::persons)
                                                .executes(ViceCoreMod::transferSpecificOwnershipCommand)
                                          )
                                    )
                              )
                        ))
                     .then(
                        Commands.literal("ownership")
                           .then(
                              Commands.literal("transfer")
                                 .then(
                                    Commands.argument("type", StringArgumentType.word())
                                       .suggests(ViceSuggestionApi::ownershipTypes)
                                       .then(
                                          Commands.argument("id", StringArgumentType.word())
                                             .suggests(ViceSuggestionApi::ownershipObjectIds)
                                             .then(
                                                Commands.argument("toPlayer", StringArgumentType.word())
                                                   .suggests(ViceSuggestionApi::persons)
                                                   .executes(ViceCoreMod::transferSpecificOwnershipCommand)
                                             )
                                       )
                                 )
                           )
                     ))
                  .then(
                     Commands.literal("ownership")
                        .then(
                           Commands.literal("transfer-all-from-player")
                              .then(
                                 Commands.argument("fromUuid", StringArgumentType.word())
                                    .suggests(ViceSuggestionApi::persons)
                                    .then(
                                       Commands.argument("toUuid", StringArgumentType.word())
                                          .suggests(ViceSuggestionApi::persons)
                                          .executes(ViceCoreMod::transferPlayerOwnershipCommand)
                                    )
                              )
                        )
                  ))
               .then(
                  Commands.literal("player")
                     .then(
                        ((LiteralArgumentBuilder)Commands.literal("migrate").requires(ViceCoreMod::isAdmin))
                           .then(
                              Commands.argument("oldUuid", StringArgumentType.word())
                                 .then(Commands.argument("newUuid", StringArgumentType.word()).executes(ViceCoreMod::migratePlayerUuidCommand))
                           )
                     )
               ))
            .then(
               ((LiteralArgumentBuilder)Commands.literal("permission")
                     .then(
                        Commands.literal("explain")
                           .then(
                              Commands.argument("player", StringArgumentType.word())
                                 .then(
                                    Commands.argument("permission", StringArgumentType.word())
                                       .then(
                                          Commands.argument("scopeType", StringArgumentType.word())
                                             .then(
                                                Commands.argument("scopeId", StringArgumentType.word())
                                                   .executes(
                                                      c -> {
                                                         ServerPlayer target = ((CommandSourceStack)c.getSource())
                                                            .getServer()
                                                            .getPlayerList()
                                                            .getPlayerByName(StringArgumentType.getString(c, "player"));
                                                         if (target == null) {
                                                            msg((CommandSourceStack)c.getSource(), "§cPlayer must be online.");
                                                            return 0;
                                                         } else {
                                                            ViceCoreState.ScopeType scope = ViceCoreState.ScopeType.valueOf(
                                                               StringArgumentType.getString(c, "scopeType").toUpperCase()
                                                            );
                                                            msg(
                                                               (CommandSourceStack)c.getSource(),
                                                               ViceCoreState.INSTANCE
                                                                  .explain(
                                                                     target.getUUID(),
                                                                     StringArgumentType.getString(c, "permission"),
                                                                     scope,
                                                                     StringArgumentType.getString(c, "scopeId")
                                                                  )
                                                                  .toLine()
                                                            );
                                                            return 1;
                                                         }
                                                      }
                                                   )
                                             )
                                       )
                                 )
                           )
                     ))
                  .then(
                     ((LiteralArgumentBuilder)Commands.literal("debug")
                           .then(Commands.literal("entity").then(Commands.argument("id", StringArgumentType.word()).executes(c -> {
                              msg((CommandSourceStack)c.getSource(), ViceCoreState.INSTANCE.debugEntity(StringArgumentType.getString(c, "id")));
                              return 1;
                           }))))
                        .then(Commands.literal("storage").executes(c -> {
                           msg((CommandSourceStack)c.getSource(), ViceCoreState.INSTANCE.debugStorage());
                           return 1;
                        }))
                  )
            )
      );
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                                                             "vice"
                                                                                          )
                                                                                          .then(Commands.literal("version").executes(c -> {
                                                                                             msg(
                                                                                                (CommandSourceStack)c.getSource(),
                                                                                                "§bVICE Core §f0.7.2-beta §7API §f0.7.2-beta"
                                                                                             );
                                                                                             return 1;
                                                                                          })))
                                                                                       .then(
                                                                                          ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                                                                               "resolve"
                                                                                                            )
                                                                                                            .then(
                                                                                                               Commands.argument(
                                                                                                                     "query", StringArgumentType.greedyString()
                                                                                                                  )
                                                                                                                  .suggests(ViceSuggestionApi::allRefs)
                                                                                                                  .executes(c -> {
                                                                                                                     ViceDisplayApi.DisplayRef ref = ViceDisplayApi.resolveAuto(
                                                                                                                        StringArgumentType.getString(c, "query")
                                                                                                                     );
                                                                                                                     msg(
                                                                                                                        (CommandSourceStack)c.getSource(),
                                                                                                                        ref.toChatLine(true)
                                                                                                                     );
                                                                                                                     return ref.found() ? 1 : 0;
                                                                                                                  })
                                                                                                            ))
                                                                                                         .then(
                                                                                                            Commands.literal("institution")
                                                                                                               .then(
                                                                                                                  Commands.argument(
                                                                                                                        "id", StringArgumentType.word()
                                                                                                                     )
                                                                                                                     .suggests(ViceSuggestionApi::institutions)
                                                                                                                     .executes(c -> {
                                                                                                                        ViceDisplayApi.DisplayRef r = ViceDisplayApi.resolve(
                                                                                                                           "institution",
                                                                                                                           StringArgumentType.getString(c, "id")
                                                                                                                        );
                                                                                                                        msg(
                                                                                                                           (CommandSourceStack)c.getSource(),
                                                                                                                           r.toChatLine(true)
                                                                                                                        );
                                                                                                                        return r.found() ? 1 : 0;
                                                                                                                     })
                                                                                                               )
                                                                                                         ))
                                                                                                      .then(
                                                                                                         Commands.literal("jurisdiction")
                                                                                                            .then(
                                                                                                               Commands.argument(
                                                                                                                     "ref", StringArgumentType.word()
                                                                                                                  )
                                                                                                                  .suggests(ViceSuggestionApi::jurisdictions)
                                                                                                                  .executes(c -> {
                                                                                                                     ViceDisplayApi.DisplayRef r = ViceDisplayApi.resolve(
                                                                                                                        "jurisdiction",
                                                                                                                        StringArgumentType.getString(c, "ref")
                                                                                                                     );
                                                                                                                     msg(
                                                                                                                        (CommandSourceStack)c.getSource(),
                                                                                                                        r.toChatLine(true)
                                                                                                                     );
                                                                                                                     return r.found() ? 1 : 0;
                                                                                                                  })
                                                                                                            )
                                                                                                      ))
                                                                                                   .then(
                                                                                                      Commands.literal("company")
                                                                                                         .then(
                                                                                                            Commands.argument(
                                                                                                                  "ref", StringArgumentType.word()
                                                                                                               )
                                                                                                               .suggests(ViceSuggestionApi::companies)
                                                                                                               .executes(c -> {
                                                                                                                  ViceDisplayApi.DisplayRef r = ViceDisplayApi.resolve(
                                                                                                                     "company",
                                                                                                                     StringArgumentType.getString(c, "ref")
                                                                                                                  );
                                                                                                                  msg(
                                                                                                                     (CommandSourceStack)c.getSource(),
                                                                                                                     r.toChatLine(true)
                                                                                                                  );
                                                                                                                  return r.found() ? 1 : 0;
                                                                                                               })
                                                                                                         )
                                                                                                   ))
                                                                                                .then(
                                                                                                   Commands.literal("account")
                                                                                                      .then(
                                                                                                         Commands.argument(
                                                                                                               "number", StringArgumentType.word()
                                                                                                            )
                                                                                                            .suggests(ViceSuggestionApi::accounts)
                                                                                                            .executes(c -> {
                                                                                                               ViceDisplayApi.DisplayRef r = ViceDisplayApi.resolve(
                                                                                                                  "account",
                                                                                                                  StringArgumentType.getString(c, "number")
                                                                                                               );
                                                                                                               msg(
                                                                                                                  (CommandSourceStack)c.getSource(), r.toChatLine(true)
                                                                                                               );
                                                                                                               return r.found() ? 1 : 0;
                                                                                                            })
                                                                                                      )
                                                                                                ))
                                                                                             .then(
                                                                                                Commands.literal("stock")
                                                                                                   .then(
                                                                                                      Commands.argument(
                                                                                                            "ticker", StringArgumentType.word()
                                                                                                         )
                                                                                                         .suggests(ViceSuggestionApi::stockTickers)
                                                                                                         .executes(c -> {
                                                                                                            ViceDisplayApi.DisplayRef r = ViceDisplayApi.resolve(
                                                                                                               "stock",
                                                                                                               StringArgumentType.getString(c, "ticker")
                                                                                                            );
                                                                                                            msg((CommandSourceStack)c.getSource(), r.toChatLine(true));
                                                                                                            return r.found() ? 1 : 0;
                                                                                                         })
                                                                                                   )
                                                                                             )
                                                                                       ))
                                                                                    .then(
                                                                                       Commands.literal("doctor")
                                                                                          .then(Commands.literal("ux").executes(c -> {
                                                                                             for (String line : ViceDisplayApi.doctorUx()) {
                                                                                                msg((CommandSourceStack)c.getSource(), line);
                                                                                             }

                                                                                             return 1;
                                                                                          }))
                                                                                    ))
                                                                                 .then(
                                                                                    Commands.literal("entity")
                                                                                       .then(
                                                                                          Commands.literal("search")
                                                                                             .then(
                                                                                                Commands.argument(
                                                                                                      "query", StringArgumentType.greedyString()
                                                                                                   )
                                                                                                   .executes(
                                                                                                      c -> {
                                                                                                         ViceCoreState.INSTANCE
                                                                                                            .search(StringArgumentType.getString(c, "query"))
                                                                                                            .forEach(
                                                                                                               line -> msg((CommandSourceStack)c.getSource(), line)
                                                                                                            );
                                                                                                         return 1;
                                                                                                      }
                                                                                                   )
                                                                                             )
                                                                                       )
                                                                                 ))
                                                                              .then(
                                                                                 ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                                                                               "state"
                                                                                                            )
                                                                                                            .then(
                                                                                                               ((LiteralArgumentBuilder)Commands.literal(
                                                                                                                        "create"
                                                                                                                     )
                                                                                                                     .requires(ViceCoreMod::isAdmin))
                                                                                                                  .then(
                                                                                                                     Commands.argument(
                                                                                                                           "code", StringArgumentType.word()
                                                                                                                        )
                                                                                                                        .then(
                                                                                                                           ((RequiredArgumentBuilder)Commands.argument(
                                                                                                                                    "displayName",
                                                                                                                                    StringArgumentType.string()
                                                                                                                                 )
                                                                                                                                 .executes(
                                                                                                                                    c -> createState(c, null)
                                                                                                                                 ))
                                                                                                                              .then(
                                                                                                                                 Commands.argument(
                                                                                                                                       "head",
                                                                                                                                       EntityArgument.player()
                                                                                                                                    )
                                                                                                                                    .executes(
                                                                                                                                       c -> createState(
                                                                                                                                          c,
                                                                                                                                          EntityArgument.getPlayer(
                                                                                                                                             c, "head"
                                                                                                                                          )
                                                                                                                                       )
                                                                                                                                    )
                                                                                                                              )
                                                                                                                        )
                                                                                                                  )
                                                                                                            ))
                                                                                                         .then(
                                                                                                            Commands.literal("sub")
                                                                                                               .then(
                                                                                                                  Commands.argument(
                                                                                                                        "kind", StringArgumentType.word()
                                                                                                                     )
                                                                                                                     .suggests(
                                                                                                                        ViceCoreMod::suggestSubdivisionKinds
                                                                                                                     )
                                                                                                                     .then(
                                                                                                                        Commands.argument(
                                                                                                                              "parent",
                                                                                                                              StringArgumentType.word()
                                                                                                                           )
                                                                                                                           .suggests(
                                                                                                                              ViceCoreMod::suggestJurisdictionRefs
                                                                                                                           )
                                                                                                                           .then(
                                                                                                                              Commands.argument(
                                                                                                                                    "displayName",
                                                                                                                                    StringArgumentType.string()
                                                                                                                                 )
                                                                                                                                 .executes(
                                                                                                                                    c -> createSubdivision(c)
                                                                                                                                 )
                                                                                                                           )
                                                                                                                     )
                                                                                                               )
                                                                                                         ))
                                                                                                      .then(
                                                                                                         Commands.literal("region")
                                                                                                            .then(
                                                                                                               Commands.argument(
                                                                                                                     "parent", StringArgumentType.word()
                                                                                                                  )
                                                                                                                  .suggests(
                                                                                                                     ViceCoreMod::suggestJurisdictionRefs
                                                                                                                  )
                                                                                                                  .then(
                                                                                                                     Commands.argument(
                                                                                                                           "displayName",
                                                                                                                           StringArgumentType.string()
                                                                                                                        )
                                                                                                                        .executes(
                                                                                                                           c -> createSubdivision(c, "region")
                                                                                                                        )
                                                                                                                  )
                                                                                                            )
                                                                                                      ))
                                                                                                   .then(
                                                                                                      Commands.literal("city")
                                                                                                         .then(
                                                                                                            Commands.argument(
                                                                                                                  "parent", StringArgumentType.word()
                                                                                                               )
                                                                                                               .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                                               .then(
                                                                                                                  Commands.argument(
                                                                                                                        "displayName",
                                                                                                                        StringArgumentType.string()
                                                                                                                     )
                                                                                                                     .executes(
                                                                                                                        c -> createSubdivision(c, "city")
                                                                                                                     )
                                                                                                               )
                                                                                                         )
                                                                                                   ))
                                                                                                .then(
                                                                                                   Commands.literal("municipality")
                                                                                                      .then(
                                                                                                         Commands.argument(
                                                                                                               "parent", StringArgumentType.word()
                                                                                                            )
                                                                                                            .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                                            .then(
                                                                                                               Commands.argument(
                                                                                                                     "displayName", StringArgumentType.string()
                                                                                                                  )
                                                                                                                  .executes(
                                                                                                                     c -> createSubdivision(c, "municipality")
                                                                                                                  )
                                                                                                            )
                                                                                                      )
                                                                                                ))
                                                                                             .then(
                                                                                                Commands.literal("territory")
                                                                                                   .then(
                                                                                                      Commands.literal("assign")
                                                                                                         .then(
                                                                                                            Commands.argument(
                                                                                                                  "jurisdiction", StringArgumentType.word()
                                                                                                               )
                                                                                                               .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                                               .then(
                                                                                                                  Commands.argument(
                                                                                                                        "territoryId",
                                                                                                                        StringArgumentType.word()
                                                                                                                     )
                                                                                                                     .executes(c -> assignTerritory(c))
                                                                                                               )
                                                                                                         )
                                                                                                   )
                                                                                             ))
                                                                                          .then(
                                                                                             Commands.literal("vat")
                                                                                                .then(
                                                                                                   ((LiteralArgumentBuilder)Commands.literal("set")
                                                                                                         .requires(ViceCoreMod::isAdmin))
                                                                                                      .then(
                                                                                                         Commands.argument(
                                                                                                               "jurisdiction", StringArgumentType.word()
                                                                                                            )
                                                                                                            .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                                            .then(
                                                                                                               Commands.argument(
                                                                                                                     "rate",
                                                                                                                     DoubleArgumentType.doubleArg(0.0, 100.0)
                                                                                                                  )
                                                                                                                  .executes(c -> setVat(c))
                                                                                                            )
                                                                                                      )
                                                                                                )
                                                                                          ))
                                                                                       .then(
                                                                                          ((LiteralArgumentBuilder)Commands.literal("treasury")
                                                                                                .then(
                                                                                                   ((LiteralArgumentBuilder)Commands.literal("set")
                                                                                                         .requires(ViceCoreMod::isAdmin))
                                                                                                      .then(
                                                                                                         Commands.argument(
                                                                                                               "jurisdiction", StringArgumentType.word()
                                                                                                            )
                                                                                                            .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                                            .then(
                                                                                                               Commands.argument(
                                                                                                                     "account", StringArgumentType.word()
                                                                                                                  )
                                                                                                                  .executes(c -> setTreasury(c))
                                                                                                            )
                                                                                                      )
                                                                                                ))
                                                                                             .then(
                                                                                                Commands.literal("info")
                                                                                                   .then(
                                                                                                      Commands.argument(
                                                                                                            "jurisdiction", StringArgumentType.word()
                                                                                                         )
                                                                                                         .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                                         .executes(c -> showTreasury(c))
                                                                                                   )
                                                                                             )
                                                                                       ))
                                                                                    .then(Commands.literal("list").executes(c -> {
                                                                                       listStates((CommandSourceStack)c.getSource());
                                                                                       return 1;
                                                                                    }))
                                                                              ))
                                                                           .then(
                                                                              ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                                                                   "country"
                                                                                                )
                                                                                                .then(
                                                                                                   ((LiteralArgumentBuilder)Commands.literal("create")
                                                                                                         .requires(ViceCoreMod::isAdmin))
                                                                                                      .then(
                                                                                                         Commands.argument(
                                                                                                               "code", StringArgumentType.word()
                                                                                                            )
                                                                                                            .then(
                                                                                                               ((RequiredArgumentBuilder)Commands.argument(
                                                                                                                        "displayName",
                                                                                                                        StringArgumentType.string()
                                                                                                                     )
                                                                                                                     .executes(c -> createState(c, null)))
                                                                                                                  .then(
                                                                                                                     Commands.argument(
                                                                                                                           "head", EntityArgument.player()
                                                                                                                        )
                                                                                                                        .executes(
                                                                                                                           c -> createState(
                                                                                                                              c,
                                                                                                                              EntityArgument.getPlayer(c, "head")
                                                                                                                           )
                                                                                                                        )
                                                                                                                  )
                                                                                                            )
                                                                                                      )
                                                                                                ))
                                                                                             .then(
                                                                                                Commands.literal("sub")
                                                                                                   .then(
                                                                                                      Commands.argument("kind", StringArgumentType.word())
                                                                                                         .suggests(ViceCoreMod::suggestSubdivisionKinds)
                                                                                                         .then(
                                                                                                            Commands.argument(
                                                                                                                  "parent", StringArgumentType.word()
                                                                                                               )
                                                                                                               .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                                               .then(
                                                                                                                  Commands.argument(
                                                                                                                        "displayName",
                                                                                                                        StringArgumentType.string()
                                                                                                                     )
                                                                                                                     .executes(c -> createSubdivision(c))
                                                                                                               )
                                                                                                         )
                                                                                                   )
                                                                                             ))
                                                                                          .then(
                                                                                             Commands.literal("region")
                                                                                                .then(
                                                                                                   Commands.argument("parent", StringArgumentType.word())
                                                                                                      .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                                      .then(
                                                                                                         Commands.argument(
                                                                                                               "displayName", StringArgumentType.string()
                                                                                                            )
                                                                                                            .executes(c -> createSubdivision(c, "region"))
                                                                                                      )
                                                                                                )
                                                                                          ))
                                                                                       .then(
                                                                                          Commands.literal("city")
                                                                                             .then(
                                                                                                Commands.argument("parent", StringArgumentType.word())
                                                                                                   .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                                   .then(
                                                                                                      Commands.argument(
                                                                                                            "displayName", StringArgumentType.string()
                                                                                                         )
                                                                                                         .executes(c -> createSubdivision(c, "city"))
                                                                                                   )
                                                                                             )
                                                                                       ))
                                                                                    .then(
                                                                                       Commands.literal("municipality")
                                                                                          .then(
                                                                                             Commands.argument("parent", StringArgumentType.word())
                                                                                                .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                                .then(
                                                                                                   Commands.argument(
                                                                                                         "displayName", StringArgumentType.string()
                                                                                                      )
                                                                                                      .executes(c -> createSubdivision(c, "municipality"))
                                                                                                )
                                                                                          )
                                                                                    ))
                                                                                 .then(Commands.literal("list").executes(c -> {
                                                                                    listStates((CommandSourceStack)c.getSource());
                                                                                    return 1;
                                                                                 }))
                                                                           ))
                                                                        .then(
                                                                           ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                                                          "jurisdiction"
                                                                                       )
                                                                                       .then(
                                                                                          ((LiteralArgumentBuilder)Commands.literal("create")
                                                                                                .requires(ViceCoreMod::isAdmin))
                                                                                             .then(
                                                                                                Commands.argument("code", StringArgumentType.word())
                                                                                                   .then(
                                                                                                      ((RequiredArgumentBuilder)Commands.argument(
                                                                                                               "displayName", StringArgumentType.string()
                                                                                                            )
                                                                                                            .executes(c -> createState(c, null)))
                                                                                                         .then(
                                                                                                            Commands.argument(
                                                                                                                  "head", EntityArgument.player()
                                                                                                               )
                                                                                                               .executes(
                                                                                                                  c -> createState(
                                                                                                                     c, EntityArgument.getPlayer(c, "head")
                                                                                                                  )
                                                                                                               )
                                                                                                         )
                                                                                                   )
                                                                                             )
                                                                                       ))
                                                                                    .then(
                                                                                       Commands.literal("resolve")
                                                                                          .then(
                                                                                             Commands.argument("jurisdiction", StringArgumentType.word())
                                                                                                .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                                .then(
                                                                                                   Commands.argument(
                                                                                                         "authorityType", StringArgumentType.word()
                                                                                                      )
                                                                                                      .suggests(ViceCoreMod::suggestAuthorityTypes)
                                                                                                      .executes(c -> resolveJurisdiction(c))
                                                                                                )
                                                                                          )
                                                                                    ))
                                                                                 .then(
                                                                                    ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                                                                   "authority"
                                                                                                )
                                                                                                .then(
                                                                                                   ((LiteralArgumentBuilder)Commands.literal("create")
                                                                                                         .requires(ViceCoreMod::isAdmin))
                                                                                                      .then(
                                                                                                         Commands.argument(
                                                                                                               "type", StringArgumentType.word()
                                                                                                            )
                                                                                                            .suggests(ViceCoreMod::suggestAuthorityTypes)
                                                                                                            .then(
                                                                                                               Commands.argument(
                                                                                                                     "jurisdiction", StringArgumentType.word()
                                                                                                                  )
                                                                                                                  .suggests(
                                                                                                                     ViceCoreMod::suggestJurisdictionRefs
                                                                                                                  )
                                                                                                                  .then(
                                                                                                                     Commands.argument(
                                                                                                                           "displayName",
                                                                                                                           StringArgumentType.string()
                                                                                                                        )
                                                                                                                        .executes(c -> createAuthority(c))
                                                                                                                  )
                                                                                                            )
                                                                                                      )
                                                                                                ))
                                                                                             .then(
                                                                                                ((LiteralArgumentBuilder)Commands.literal("set")
                                                                                                      .requires(ViceCoreMod::isAdmin))
                                                                                                   .then(
                                                                                                      Commands.argument(
                                                                                                            "jurisdiction", StringArgumentType.word()
                                                                                                         )
                                                                                                         .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                                         .then(
                                                                                                            Commands.argument(
                                                                                                                  "authorityType", StringArgumentType.word()
                                                                                                               )
                                                                                                               .suggests(ViceCoreMod::suggestAuthorityTypes)
                                                                                                               .then(
                                                                                                                  Commands.argument(
                                                                                                                        "institution",
                                                                                                                        StringArgumentType.string()
                                                                                                                     )
                                                                                                                     .suggests(
                                                                                                                        ViceCoreMod::suggestInstitutionIds
                                                                                                                     )
                                                                                                                     .executes(
                                                                                                                        c -> setJurisdictionAuthorityCommand(c)
                                                                                                                     )
                                                                                                               )
                                                                                                         )
                                                                                                   )
                                                                                             ))
                                                                                          .then(
                                                                                             ((LiteralArgumentBuilder)Commands.literal("clear")
                                                                                                   .requires(ViceCoreMod::isAdmin))
                                                                                                .then(
                                                                                                   Commands.argument(
                                                                                                         "jurisdiction", StringArgumentType.word()
                                                                                                      )
                                                                                                      .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                                      .then(
                                                                                                         Commands.argument(
                                                                                                               "authorityType", StringArgumentType.word()
                                                                                                            )
                                                                                                            .suggests(ViceCoreMod::suggestAuthorityTypes)
                                                                                                            .executes(c -> clearJurisdictionAuthorityCommand(c))
                                                                                                      )
                                                                                                )
                                                                                          ))
                                                                                       .then(
                                                                                          Commands.literal("list")
                                                                                             .then(
                                                                                                Commands.argument(
                                                                                                      "jurisdiction", StringArgumentType.word()
                                                                                                   )
                                                                                                   .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                                   .executes(c -> listJurisdictionAuthoritiesCommand(c))
                                                                                             )
                                                                                       )
                                                                                 ))
                                                                              .then(Commands.literal("list").executes(c -> {
                                                                                 listJurisdictions((CommandSourceStack)c.getSource());
                                                                                 return 1;
                                                                              }))
                                                                        ))
                                                                     .then(
                                                                        ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                                                                      "subdivision"
                                                                                                   )
                                                                                                   .then(
                                                                                                      ((LiteralArgumentBuilder)Commands.literal("create")
                                                                                                            .requires(ViceCoreMod::isAdmin))
                                                                                                         .then(
                                                                                                            Commands.argument(
                                                                                                                  "code", StringArgumentType.word()
                                                                                                               )
                                                                                                               .then(
                                                                                                                  Commands.argument(
                                                                                                                        "displayName",
                                                                                                                        StringArgumentType.string()
                                                                                                                     )
                                                                                                                     .then(
                                                                                                                        ((RequiredArgumentBuilder)Commands.argument(
                                                                                                                                 "parent",
                                                                                                                                 StringArgumentType.word()
                                                                                                                              )
                                                                                                                              .suggests(
                                                                                                                                 ViceCoreMod::suggestJurisdictionRefs
                                                                                                                              )
                                                                                                                              .executes(
                                                                                                                                 c -> createSubdivisionWithCode(
                                                                                                                                    c, "region"
                                                                                                                                 )
                                                                                                                              ))
                                                                                                                           .then(
                                                                                                                              Commands.argument(
                                                                                                                                    "kind",
                                                                                                                                    StringArgumentType.word()
                                                                                                                                 )
                                                                                                                                 .suggests(
                                                                                                                                    ViceCoreMod::suggestSubdivisionKinds
                                                                                                                                 )
                                                                                                                                 .executes(
                                                                                                                                    c -> createSubdivisionWithCode(
                                                                                                                                       c,
                                                                                                                                       StringArgumentType.getString(
                                                                                                                                          c, "kind"
                                                                                                                                       )
                                                                                                                                    )
                                                                                                                                 )
                                                                                                                           )
                                                                                                                     )
                                                                                                               )
                                                                                                         )
                                                                                                   ))
                                                                                                .then(
                                                                                                   ((LiteralArgumentBuilder)Commands.literal("set-head")
                                                                                                         .requires(ViceCoreMod::isAdmin))
                                                                                                      .then(
                                                                                                         Commands.argument(
                                                                                                               "subdivisionCode", StringArgumentType.word()
                                                                                                            )
                                                                                                            .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                                            .then(
                                                                                                               Commands.argument(
                                                                                                                     "player", EntityArgument.player()
                                                                                                                  )
                                                                                                                  .executes(c -> setSubdivisionHead(c))
                                                                                                            )
                                                                                                      )
                                                                                                ))
                                                                                             .then(
                                                                                                ((LiteralArgumentBuilder)Commands.literal(
                                                                                                         "add-authorized"
                                                                                                      )
                                                                                                      .requires(ViceCoreMod::isAdmin))
                                                                                                   .then(
                                                                                                      Commands.argument(
                                                                                                            "subdivisionCode", StringArgumentType.word()
                                                                                                         )
                                                                                                         .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                                         .then(
                                                                                                            Commands.argument(
                                                                                                                  "player", EntityArgument.player()
                                                                                                               )
                                                                                                               .executes(c -> addSubdivisionAuthorized(c))
                                                                                                         )
                                                                                                   )
                                                                                             ))
                                                                                          .then(
                                                                                             ((LiteralArgumentBuilder)Commands.literal(
                                                                                                      "remove-authorized"
                                                                                                   )
                                                                                                   .requires(ViceCoreMod::isAdmin))
                                                                                                .then(
                                                                                                   Commands.argument(
                                                                                                         "subdivisionCode", StringArgumentType.word()
                                                                                                      )
                                                                                                      .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                                      .then(
                                                                                                         Commands.argument(
                                                                                                               "player", EntityArgument.player()
                                                                                                            )
                                                                                                            .executes(c -> removeSubdivisionAuthorized(c))
                                                                                                      )
                                                                                                )
                                                                                          ))
                                                                                       .then(
                                                                                          Commands.literal("authorized-list")
                                                                                             .then(
                                                                                                Commands.argument(
                                                                                                      "subdivisionCode", StringArgumentType.word()
                                                                                                   )
                                                                                                   .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                                   .executes(c -> listSubdivisionAuthorized(c))
                                                                                             )
                                                                                       ))
                                                                                    .then(
                                                                                       ((LiteralArgumentBuilder)Commands.literal("set-treasury")
                                                                                             .requires(ViceCoreMod::isAdmin))
                                                                                          .then(
                                                                                             Commands.argument(
                                                                                                   "subdivisionCode", StringArgumentType.word()
                                                                                                )
                                                                                                .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                                .then(
                                                                                                   Commands.argument(
                                                                                                         "accountNumber", StringArgumentType.word()
                                                                                                      )
                                                                                                      .executes(c -> setSubdivisionTreasury(c))
                                                                                                )
                                                                                          )
                                                                                    ))
                                                                                 .then(
                                                                                    Commands.literal("treasury")
                                                                                       .then(
                                                                                          Commands.argument("subdivisionCode", StringArgumentType.word())
                                                                                             .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                             .executes(c -> showSubdivisionTreasury(c))
                                                                                       )
                                                                                 ))
                                                                              .then(
                                                                                 ((LiteralArgumentBuilder)Commands.literal("clear-treasury")
                                                                                       .requires(ViceCoreMod::isAdmin))
                                                                                    .then(
                                                                                       Commands.argument("subdivisionCode", StringArgumentType.word())
                                                                                          .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                          .executes(c -> clearSubdivisionTreasury(c))
                                                                                    )
                                                                              ))
                                                                           .then(
                                                                              ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                                                          "authority"
                                                                                       )
                                                                                       .then(
                                                                                          ((LiteralArgumentBuilder)Commands.literal("set")
                                                                                                .requires(ViceCoreMod::isAdmin))
                                                                                             .then(
                                                                                                Commands.argument(
                                                                                                      "subdivisionCode", StringArgumentType.word()
                                                                                                   )
                                                                                                   .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                                   .then(
                                                                                                      Commands.argument(
                                                                                                            "authorityType", StringArgumentType.word()
                                                                                                         )
                                                                                                         .suggests(ViceCoreMod::suggestAuthorityTypes)
                                                                                                         .then(
                                                                                                            Commands.argument(
                                                                                                                  "institution", StringArgumentType.string()
                                                                                                               )
                                                                                                               .suggests(ViceCoreMod::suggestInstitutionIds)
                                                                                                               .executes(c -> setSubdivisionAuthority(c))
                                                                                                         )
                                                                                                   )
                                                                                             )
                                                                                       ))
                                                                                    .then(
                                                                                       ((LiteralArgumentBuilder)Commands.literal("clear")
                                                                                             .requires(ViceCoreMod::isAdmin))
                                                                                          .then(
                                                                                             Commands.argument(
                                                                                                   "subdivisionCode", StringArgumentType.word()
                                                                                                )
                                                                                                .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                                .then(
                                                                                                   Commands.argument(
                                                                                                         "authorityType", StringArgumentType.word()
                                                                                                      )
                                                                                                      .suggests(ViceCoreMod::suggestAuthorityTypes)
                                                                                                      .executes(c -> clearSubdivisionAuthority(c))
                                                                                                )
                                                                                          )
                                                                                    ))
                                                                                 .then(
                                                                                    Commands.literal("list")
                                                                                       .then(
                                                                                          Commands.argument("subdivisionCode", StringArgumentType.word())
                                                                                             .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                             .executes(c -> listSubdivisionAuthorities(c))
                                                                                       )
                                                                                 )
                                                                           )
                                                                     ))
                                                                  .then(
                                                                     ((LiteralArgumentBuilder)Commands.literal("authority")
                                                                           .then(
                                                                              ((LiteralArgumentBuilder)Commands.literal("create")
                                                                                    .requires(ViceCoreMod::isAdmin))
                                                                                 .then(
                                                                                    Commands.argument("type", StringArgumentType.word())
                                                                                       .then(
                                                                                          Commands.argument("jurisdiction", StringArgumentType.word())
                                                                                             .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                             .then(
                                                                                                Commands.argument(
                                                                                                      "displayName", StringArgumentType.string()
                                                                                                   )
                                                                                                   .executes(c -> createAuthority(c))
                                                                                             )
                                                                                       )
                                                                                 )
                                                                           ))
                                                                        .then(
                                                                           ((LiteralArgumentBuilder)Commands.literal("list").executes(c -> {
                                                                                 listAuthorities((CommandSourceStack)c.getSource(), null);
                                                                                 return 1;
                                                                              }))
                                                                              .then(
                                                                                 Commands.argument("jurisdiction", StringArgumentType.word())
                                                                                    .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                    .executes(c -> {
                                                                                       listAuthorities(
                                                                                          (CommandSourceStack)c.getSource(),
                                                                                          StringArgumentType.getString(c, "jurisdiction")
                                                                                       );
                                                                                       return 1;
                                                                                    })
                                                                              )
                                                                        )
                                                                  ))
                                                               .then(
                                                                  ((LiteralArgumentBuilder)Commands.literal("help").executes(c -> {
                                                                        coreHelp((CommandSourceStack)c.getSource(), "core", 1);
                                                                        return 1;
                                                                     }))
                                                                     .then(
                                                                        ((RequiredArgumentBuilder)Commands.argument("addon", StringArgumentType.word())
                                                                              .suggests(ViceCoreMod::suggestHelpAddons)
                                                                              .executes(c -> {
                                                                                 coreHelp(
                                                                                    (CommandSourceStack)c.getSource(), StringArgumentType.getString(c, "addon"), 1
                                                                                 );
                                                                                 return 1;
                                                                              }))
                                                                           .then(Commands.argument("page", IntegerArgumentType.integer(1)).executes(c -> {
                                                                              coreHelp(
                                                                                 (CommandSourceStack)c.getSource(),
                                                                                 StringArgumentType.getString(c, "addon"),
                                                                                 IntegerArgumentType.getInteger(c, "page")
                                                                              );
                                                                              return 1;
                                                                           }))
                                                                     )
                                                               ))
                                                            .then(
                                                               ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("institution")
                                                                        .then(
                                                                           ((LiteralArgumentBuilder)Commands.literal("create")
                                                                                 .requires(ViceCoreMod::isAdmin))
                                                                              .then(
                                                                                 Commands.argument("type", StringArgumentType.word())
                                                                                    .then(
                                                                                       Commands.argument("name", StringArgumentType.string())
                                                                                          .executes(
                                                                                             c -> {
                                                                                                ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                                                                                ViceCoreState.InstitutionType type = ViceCoreState.InstitutionType.valueOf(
                                                                                                   StringArgumentType.getString(c, "type").toUpperCase()
                                                                                                );
                                                                                                ViceCoreState.Institution inst = ViceCoreState.INSTANCE
                                                                                                   .createInstitution(
                                                                                                      type,
                                                                                                      StringArgumentType.getString(c, "name"),
                                                                                                      p.getUUID()
                                                                                                   );
                                                                                                msg(
                                                                                                   p,
                                                                                                   "§aCanonical institution §f"
                                                                                                      + inst.displayName
                                                                                                      + " §7id §f"
                                                                                                      + inst.id
                                                                                                );
                                                                                                return 1;
                                                                                             }
                                                                                          )
                                                                                    )
                                                                              )
                                                                        ))
                                                                     .then(
                                                                        Commands.literal("capability")
                                                                           .then(
                                                                              ((LiteralArgumentBuilder)Commands.literal("add")
                                                                                    .requires(ViceCoreMod::isAdmin))
                                                                                 .then(
                                                                                    Commands.argument("institution", StringArgumentType.word())
                                                                                       .suggests(ViceCoreMod::suggestInstitutionIds)
                                                                                       .then(
                                                                                          Commands.argument("capability", StringArgumentType.word())
                                                                                             .suggests(ViceCoreMod::suggestCapabilities)
                                                                                             .executes(
                                                                                                c -> {
                                                                                                   boolean ok = ViceCoreState.INSTANCE
                                                                                                      .addCapability(
                                                                                                         StringArgumentType.getString(c, "institution"),
                                                                                                         StringArgumentType.getString(c, "capability"),
                                                                                                         actor((CommandSourceStack)c.getSource()),
                                                                                                         "vice-core"
                                                                                                      );
                                                                                                   msg(
                                                                                                      (CommandSourceStack)c.getSource(),
                                                                                                      ok ? "§aCapability attached." : "§cUnknown institution."
                                                                                                   );
                                                                                                   return ok ? 1 : 0;
                                                                                                }
                                                                                             )
                                                                                       )
                                                                                 )
                                                                           )
                                                                     ))
                                                                  .then(Commands.literal("list").executes(c -> {
                                                                     for (ViceCoreState.Institution i : ViceCoreState.INSTANCE.institutions.values()) {
                                                                        msg(
                                                                           (CommandSourceStack)c.getSource(),
                                                                           "§e" + i.id + " §7" + i.type + " §f" + i.displayName + " §8" + i.capabilities
                                                                        );
                                                                     }

                                                                     return 1;
                                                                  }))
                                                            ))
                                                         .then(Commands.literal("registry").executes(c -> {
                                                            ViceCoreState.INSTANCE.registryLines().forEach(line -> msg((CommandSourceStack)c.getSource(), line));
                                                            return 1;
                                                         })))
                                                      .then(
                                                         Commands.literal("search")
                                                            .then(Commands.argument("query", StringArgumentType.greedyString()).executes(c -> {
                                                               ViceCoreState.INSTANCE
                                                                  .search(StringArgumentType.getString(c, "query"))
                                                                  .forEach(line -> msg((CommandSourceStack)c.getSource(), line));
                                                               return 1;
                                                            }))
                                                      ))
                                                   .then(
                                                      ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                                           "territory"
                                                                        )
                                                                        .then(
                                                                           Commands.literal("create")
                                                                              .then(
                                                                                 Commands.argument("jurisdiction", StringArgumentType.word())
                                                                                    .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                    .then(
                                                                                       ((RequiredArgumentBuilder)Commands.argument(
                                                                                                "name", StringArgumentType.string()
                                                                                             )
                                                                                             .executes(c -> createTerritoryDraft(c)))
                                                                                          .then(
                                                                                             Commands.argument("purpose", StringArgumentType.word())
                                                                                                .executes(c -> createTerritoryDraftWithPurpose(c))
                                                                                          )
                                                                                    )
                                                                              )
                                                                        ))
                                                                     .then(
                                                                        Commands.literal("confirm")
                                                                           .then(
                                                                              Commands.argument("territoryId", StringArgumentType.word())
                                                                                 .executes(c -> confirmTerritoryDraft(c))
                                                                           )
                                                                     ))
                                                                  .then(
                                                                     Commands.literal("cancel")
                                                                        .then(
                                                                           Commands.argument("territoryId", StringArgumentType.word())
                                                                              .executes(c -> cancelTerritoryDraft(c))
                                                                        )
                                                                  ))
                                                               .then(
                                                                  Commands.literal("assign")
                                                                     .then(
                                                                        Commands.argument("jurisdiction", StringArgumentType.word())
                                                                           .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                           .then(
                                                                              Commands.argument("territoryId", StringArgumentType.word())
                                                                                 .executes(c -> assignTerritory(c))
                                                                           )
                                                                     )
                                                               ))
                                                            .then(
                                                               Commands.literal("debug")
                                                                  .executes(c -> locationDebug(((CommandSourceStack)c.getSource()).getPlayerOrException()))
                                                            ))
                                                         .then(Commands.literal("validate").executes(c -> {
                                                            msg(
                                                               (CommandSourceStack)c.getSource(),
                                                               ViceTerritoryService.validateDraft(((CommandSourceStack)c.getSource()).getPlayerOrException())
                                                            );
                                                            return 1;
                                                         }))
                                                   ))
                                                .then(
                                                   ((LiteralArgumentBuilder)Commands.literal("treasury")
                                                         .then(
                                                            ((LiteralArgumentBuilder)Commands.literal("set").requires(ViceCoreMod::isAdmin))
                                                               .then(
                                                                  Commands.argument("jurisdiction", StringArgumentType.word())
                                                                     .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                     .then(
                                                                        Commands.argument("account", StringArgumentType.word())
                                                                           .executes(c -> setTreasury(c))
                                                                     )
                                                               )
                                                         ))
                                                      .then(
                                                         Commands.literal("info")
                                                            .then(
                                                               Commands.argument("jurisdiction", StringArgumentType.word())
                                                                  .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                  .executes(c -> showTreasury(c))
                                                            )
                                                      )
                                                ))
                                             .then(
                                                Commands.literal("integrations")
                                                   .executes(
                                                      c -> {
                                                         ViceCoreState.INSTANCE
                                                            .integrationRegistry
                                                            .providers
                                                            .values()
                                                            .forEach(
                                                               pr -> msg((CommandSourceStack)c.getSource(), "§e" + pr.kind + " §f" + pr.modId + " §7" + pr.version)
                                                            );
                                                         return 1;
                                                      }
                                                   )
                                             ))
                                          .then(Commands.literal("doctor").executes(c -> {
                                             ViceCoreState.INSTANCE.doctor().forEach(line -> msg((CommandSourceStack)c.getSource(), line));
                                             return 1;
                                          })))
                                       .then(((LiteralArgumentBuilder)Commands.literal("migrate").requires(ViceCoreMod::isAdmin)).executes(c -> {
                                          int count = ViceCoreState.INSTANCE.runAdditiveMigration(actor((CommandSourceStack)c.getSource()));
                                          msg((CommandSourceStack)c.getSource(), "§aVICE migration completed. Ran §f" + count + " §amigration(s).");
                                          return 1;
                                       })))
                                    .then(((LiteralArgumentBuilder)Commands.literal("save-now").requires(ViceCoreMod::isAdmin)).executes(c -> {
                                       ViceCoreState.INSTANCE.flushNow();
                                       msg((CommandSourceStack)c.getSource(), "§aVICE Core saved.");
                                       return 1;
                                    })))
                                 .then(
                                    ((LiteralArgumentBuilder)Commands.literal("migrate-player").requires(ViceCoreMod::isAdmin))
                                       .then(
                                          Commands.argument("oldUuid", StringArgumentType.word())
                                             .then(Commands.argument("newUuid", StringArgumentType.word()).executes(ViceCoreMod::migratePlayerUuidCommand))
                                       )
                                 ))
                              .then(
                                 Commands.literal("transfer-player-ownership")
                                    .then(
                                       Commands.argument("fromUuid", StringArgumentType.word())
                                          .suggests(ViceSuggestionApi::persons)
                                          .then(
                                             Commands.argument("toUuid", StringArgumentType.word())
                                                .suggests(ViceSuggestionApi::persons)
                                                .executes(ViceCoreMod::transferPlayerOwnershipCommand)
                                          )
                                    )
                              ))
                           .then(
                              Commands.literal("transfer")
                                 .then(
                                    Commands.argument("type", StringArgumentType.word())
                                       .suggests(ViceSuggestionApi::ownershipTypes)
                                       .then(
                                          Commands.argument("id", StringArgumentType.word())
                                             .suggests(ViceSuggestionApi::ownershipObjectIds)
                                             .then(
                                                Commands.argument("toPlayer", StringArgumentType.word())
                                                   .suggests(ViceSuggestionApi::persons)
                                                   .executes(ViceCoreMod::transferSpecificOwnershipCommand)
                                             )
                                       )
                                 )
                           ))
                        .then(
                           Commands.literal("ownership")
                              .then(
                                 Commands.literal("transfer")
                                    .then(
                                       Commands.argument("type", StringArgumentType.word())
                                          .suggests(ViceSuggestionApi::ownershipTypes)
                                          .then(
                                             Commands.argument("id", StringArgumentType.word())
                                                .suggests(ViceSuggestionApi::ownershipObjectIds)
                                                .then(
                                                   Commands.argument("toPlayer", StringArgumentType.word())
                                                      .suggests(ViceSuggestionApi::persons)
                                                      .executes(ViceCoreMod::transferSpecificOwnershipCommand)
                                                )
                                          )
                                    )
                              )
                        ))
                     .then(
                        Commands.literal("ownership")
                           .then(
                              Commands.literal("transfer-all-from-player")
                                 .then(
                                    Commands.argument("fromUuid", StringArgumentType.word())
                                       .suggests(ViceSuggestionApi::persons)
                                       .then(
                                          Commands.argument("toUuid", StringArgumentType.word())
                                             .suggests(ViceSuggestionApi::persons)
                                             .executes(ViceCoreMod::transferPlayerOwnershipCommand)
                                       )
                                 )
                           )
                     ))
                  .then(
                     Commands.literal("player")
                        .then(
                           ((LiteralArgumentBuilder)Commands.literal("migrate").requires(ViceCoreMod::isAdmin))
                              .then(
                                 Commands.argument("oldUuid", StringArgumentType.word())
                                    .then(Commands.argument("newUuid", StringArgumentType.word()).executes(ViceCoreMod::migratePlayerUuidCommand))
                              )
                        )
                  ))
               .then(((LiteralArgumentBuilder)Commands.literal("audit").then(Commands.literal("recent").executes(c -> {
                  ViceCoreState.INSTANCE.recentAudit().forEach(a -> msg((CommandSourceStack)c.getSource(), a.toLine()));
                  return 1;
               }))).then(Commands.literal("entity").then(Commands.argument("id", StringArgumentType.word()).executes(c -> {
                  ViceCoreState.INSTANCE.auditForEntity(StringArgumentType.getString(c, "id")).forEach(a -> msg((CommandSourceStack)c.getSource(), a.toLine()));
                  return 1;
               })))))
            .then(
               ((LiteralArgumentBuilder)Commands.literal("permission")
                     .then(
                        Commands.literal("explain")
                           .then(
                              Commands.argument("player", StringArgumentType.word())
                                 .then(
                                    Commands.argument("permission", StringArgumentType.word())
                                       .then(
                                          Commands.argument("scopeType", StringArgumentType.word())
                                             .then(
                                                Commands.argument("scopeId", StringArgumentType.word())
                                                   .executes(
                                                      c -> {
                                                         ServerPlayer target = ((CommandSourceStack)c.getSource())
                                                            .getServer()
                                                            .getPlayerList()
                                                            .getPlayerByName(StringArgumentType.getString(c, "player"));
                                                         if (target == null) {
                                                            msg((CommandSourceStack)c.getSource(), "§cPlayer must be online.");
                                                            return 0;
                                                         } else {
                                                            ViceCoreState.ScopeType scope = ViceCoreState.ScopeType.valueOf(
                                                               StringArgumentType.getString(c, "scopeType").toUpperCase()
                                                            );
                                                            msg(
                                                               (CommandSourceStack)c.getSource(),
                                                               ViceCoreState.INSTANCE
                                                                  .explain(
                                                                     target.getUUID(),
                                                                     StringArgumentType.getString(c, "permission"),
                                                                     scope,
                                                                     StringArgumentType.getString(c, "scopeId")
                                                                  )
                                                                  .toLine()
                                                            );
                                                            return 1;
                                                         }
                                                      }
                                                   )
                                             )
                                       )
                                 )
                           )
                     ))
                  .then(Commands.literal("debug").then(Commands.literal("storage").executes(c -> {
                     msg((CommandSourceStack)c.getSource(), ViceCoreState.INSTANCE.debugStorage());
                     return 1;
                  })))
            )
      );
      d.register(
         (LiteralArgumentBuilder)Commands.literal("institution")
            .then(
               ((LiteralArgumentBuilder)Commands.literal("permission")
                     .then(
                        Commands.literal("explain")
                           .then(
                              Commands.argument("institution", StringArgumentType.word())
                                 .suggests(ViceSuggestionApi::institutions)
                                 .then(
                                    Commands.argument("player", StringArgumentType.word())
                                       .then(
                                          Commands.argument("permission", StringArgumentType.word())
                                             .executes(
                                                c -> {
                                                   ServerPlayer target = ((CommandSourceStack)c.getSource())
                                                      .getServer()
                                                      .getPlayerList()
                                                      .getPlayerByName(StringArgumentType.getString(c, "player"));
                                                   if (target == null) {
                                                      msg((CommandSourceStack)c.getSource(), "§cPlayer must be online.");
                                                      return 0;
                                                   } else {
                                                      msg(
                                                         (CommandSourceStack)c.getSource(),
                                                         ViceCoreState.INSTANCE
                                                            .explain(
                                                               target.getUUID(),
                                                               StringArgumentType.getString(c, "permission"),
                                                               ViceCoreState.ScopeType.INSTITUTION,
                                                               StringArgumentType.getString(c, "institution")
                                                            )
                                                            .toLine()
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
                     ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("delegate")
                              .then(
                                 ((LiteralArgumentBuilder)Commands.literal("grant").requires(ViceCoreMod::isAdmin))
                                    .then(
                                       Commands.argument("fromInstitution", StringArgumentType.word())
                                          .then(
                                             Commands.argument("toInstitution", StringArgumentType.word())
                                                .then(
                                                   Commands.argument("permission", StringArgumentType.word())
                                                      .then(
                                                         Commands.argument("scopeType", StringArgumentType.word())
                                                            .then(
                                                               Commands.argument("scopeId", StringArgumentType.word())
                                                                  .executes(
                                                                     c -> {
                                                                        boolean ok = ViceCoreState.INSTANCE
                                                                           .grantDelegation(
                                                                              StringArgumentType.getString(c, "fromInstitution"),
                                                                              StringArgumentType.getString(c, "toInstitution"),
                                                                              StringArgumentType.getString(c, "permission"),
                                                                              ViceCoreState.ScopeType.valueOf(
                                                                                 StringArgumentType.getString(c, "scopeType").toUpperCase()
                                                                              ),
                                                                              StringArgumentType.getString(c, "scopeId"),
                                                                              actor((CommandSourceStack)c.getSource())
                                                                           );
                                                                        msg((CommandSourceStack)c.getSource(), ok ? "§aDelegation granted." : "§cUnknown institution.");
                                                                        return ok ? 1 : 0;
                                                                     }
                                                                  )
                                                            )
                                                      )
                                                )
                                          )
                                    )
                              ))
                           .then(
                              ((LiteralArgumentBuilder)Commands.literal("revoke").requires(ViceCoreMod::isAdmin))
                                 .then(Commands.argument("delegationId", StringArgumentType.word()).executes(c -> {
                                    boolean ok = ViceCoreState.INSTANCE
                                       .revokeDelegation(StringArgumentType.getString(c, "delegationId"), actor((CommandSourceStack)c.getSource()));
                                    msg((CommandSourceStack)c.getSource(), ok ? "§aDelegation revoked." : "§cUnknown delegation.");
                                    return ok ? 1 : 0;
                                 }))
                           ))
                        .then(
                           Commands.literal("list")
                              .then(
                                 Commands.argument("institution", StringArgumentType.word())
                                    .executes(
                                       c -> {
                                          String institution = StringArgumentType.getString(c, "institution");

                                          for (ViceCoreState.Delegation del : ViceCoreState.INSTANCE.delegations.values()) {
                                             if (institution.equals(del.fromInstitutionId) || institution.equals(del.toInstitutionId)) {
                                                msg(
                                                   (CommandSourceStack)c.getSource(),
                                                   "§e"
                                                      + del.id
                                                      + " §7"
                                                      + del.fromInstitutionId
                                                      + " -> "
                                                      + del.toInstitutionId
                                                      + " §f"
                                                      + del.permission
                                                      + " §7"
                                                      + del.scopeType
                                                      + ":"
                                                      + del.scopeId
                                                );
                                             }
                                          }

                                          return 1;
                                       }
                                    )
                              )
                        )
                  )
            )
      );
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                           "territory"
                        )
                        .then(Commands.literal("current").executes(c -> whereAmI(((CommandSourceStack)c.getSource()).getPlayerOrException()))))
                     .then(
                        ((LiteralArgumentBuilder)Commands.literal("index")
                              .then(((LiteralArgumentBuilder)Commands.literal("rebuild").requires(ViceCoreMod::isAdmin)).executes(c -> {
                                 TerritorySpatialIndex.INSTANCE.rebuild(ViceCoreState.INSTANCE.territories.values());
                                 msg((CommandSourceStack)c.getSource(), "§a" + TerritorySpatialIndex.INSTANCE.info());
                                 return 1;
                              })))
                           .then(Commands.literal("info").executes(c -> {
                              msg((CommandSourceStack)c.getSource(), TerritorySpatialIndex.INSTANCE.info());
                              return 1;
                           }))
                     ))
                  .then(((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("marker").then(Commands.literal("undo").executes(c -> {
                     boolean ok = ViceTerritoryService.undoMarker(((CommandSourceStack)c.getSource()).getPlayerOrException());
                     msg((CommandSourceStack)c.getSource(), ok ? "§aLast marker removed." : "§cNo marker to undo.");
                     return ok ? 1 : 0;
                  }))).then(Commands.literal("remove").then(Commands.argument("index", IntegerArgumentType.integer(1)).executes(c -> {
                     boolean ok = ViceTerritoryService.removeMarker(((CommandSourceStack)c.getSource()).getPlayerOrException(), IntegerArgumentType.getInteger(c, "index"));
                     msg((CommandSourceStack)c.getSource(), ok ? "§aMarker removed." : "§cNo marker at that index.");
                     return ok ? 1 : 0;
                  })))).then(Commands.literal("renumber").executes(c -> {
                     boolean ok = ViceTerritoryService.renumberMarkers(((CommandSourceStack)c.getSource()).getPlayerOrException());
                     msg((CommandSourceStack)c.getSource(), ok ? "§aMarkers renumbered by placement order." : "§cNo active territory draft.");
                     return ok ? 1 : 0;
                  }))))
               .then(
                  Commands.literal("markers")
                     .then(((LiteralArgumentBuilder)Commands.literal("cleanup").requires(ViceCoreMod::isAdmin)).executes(c -> {
                        int removed = ViceTerritoryService.cleanupMarkers(((CommandSourceStack)c.getSource()).getLevel());
                        msg((CommandSourceStack)c.getSource(), "§aRemoved §f" + removed + " §amarker blocks from active draft sessions.");
                        return 1;
                     }))
               ))
            .then(
               ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("rights")
                           .then(
                              ((LiteralArgumentBuilder)Commands.literal("grant").requires(ViceCoreMod::isAdmin))
                                 .then(
                                    Commands.argument("territoryId", StringArgumentType.word())
                                       .then(
                                          Commands.argument("target", StringArgumentType.word())
                                             .then(
                                                Commands.argument("right", StringArgumentType.word())
                                                   .executes(
                                                      c -> {
                                                         boolean ok = ViceCoreState.INSTANCE
                                                            .grantTerritoryRight(
                                                               StringArgumentType.getString(c, "territoryId"),
                                                               normalizeRightTarget((CommandSourceStack)c.getSource(), StringArgumentType.getString(c, "target")),
                                                               ViceCoreState.TerritoryRight.valueOf(StringArgumentType.getString(c, "right").toUpperCase()),
                                                               actor((CommandSourceStack)c.getSource())
                                                            );
                                                         msg((CommandSourceStack)c.getSource(), ok ? "§aTerritory right granted." : "§cUnknown territory.");
                                                         return ok ? 1 : 0;
                                                      }
                                                   )
                                             )
                                       )
                                 )
                           ))
                        .then(
                           ((LiteralArgumentBuilder)Commands.literal("revoke").requires(ViceCoreMod::isAdmin))
                              .then(
                                 Commands.argument("territoryId", StringArgumentType.word())
                                    .then(
                                       Commands.argument("target", StringArgumentType.word())
                                          .then(
                                             Commands.argument("right", StringArgumentType.word())
                                                .executes(
                                                   c -> {
                                                      boolean ok = ViceCoreState.INSTANCE
                                                         .revokeTerritoryRight(
                                                            StringArgumentType.getString(c, "territoryId"),
                                                            normalizeRightTarget((CommandSourceStack)c.getSource(), StringArgumentType.getString(c, "target")),
                                                            ViceCoreState.TerritoryRight.valueOf(StringArgumentType.getString(c, "right").toUpperCase()),
                                                            actor((CommandSourceStack)c.getSource())
                                                         );
                                                      msg((CommandSourceStack)c.getSource(), ok ? "§aTerritory right revoked." : "§cUnknown territory.");
                                                      return ok ? 1 : 0;
                                                   }
                                                )
                                          )
                                    )
                              )
                        ))
                     .then(
                        Commands.literal("check")
                           .then(
                              Commands.argument("territoryId", StringArgumentType.word())
                                 .then(
                                    Commands.argument("player", StringArgumentType.word())
                                       .then(
                                          Commands.argument("right", StringArgumentType.word())
                                             .executes(
                                                c -> {
                                                   ServerPlayer target = ((CommandSourceStack)c.getSource())
                                                      .getServer()
                                                      .getPlayerList()
                                                      .getPlayerByName(StringArgumentType.getString(c, "player"));
                                                   if (target == null) {
                                                      msg((CommandSourceStack)c.getSource(), "§cPlayer must be online.");
                                                      return 0;
                                                   } else {
                                                      boolean ok = ViceTerritoryApi.hasRight(
                                                         target,
                                                         StringArgumentType.getString(c, "territoryId"),
                                                         ViceCoreState.TerritoryRight.valueOf(StringArgumentType.getString(c, "right").toUpperCase())
                                                      );
                                                      msg((CommandSourceStack)c.getSource(), ok ? "§aAllowed." : "§cDenied.");
                                                      return ok ? 1 : 0;
                                                   }
                                                }
                                             )
                                       )
                                 )
                           )
                     ))
                  .then(
                     Commands.literal("explain")
                        .then(
                           Commands.argument("territoryId", StringArgumentType.word())
                              .then(
                                 Commands.argument("player", StringArgumentType.word())
                                    .then(
                                       Commands.argument("right", StringArgumentType.word())
                                          .executes(
                                             c -> {
                                                ServerPlayer target = ((CommandSourceStack)c.getSource())
                                                   .getServer()
                                                   .getPlayerList()
                                                   .getPlayerByName(StringArgumentType.getString(c, "player"));
                                                if (target == null) {
                                                   msg((CommandSourceStack)c.getSource(), "§cPlayer must be online.");
                                                   return 0;
                                                } else {
                                                   msg(
                                                      (CommandSourceStack)c.getSource(),
                                                      ViceTerritoryApi.explainRight(
                                                            target,
                                                            StringArgumentType.getString(c, "territoryId"),
                                                            ViceCoreState.TerritoryRight.valueOf(StringArgumentType.getString(c, "right").toUpperCase())
                                                         )
                                                         .toLine()
                                                   );
                                                   return 1;
                                                }
                                             }
                                          )
                                    )
                              )
                        )
                  )
            )
      );
      d.register((LiteralArgumentBuilder)Commands.literal("whereami").executes(c -> whereAmI(((CommandSourceStack)c.getSource()).getPlayerOrException())));
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                           "country"
                        )
                        .then(
                           ((LiteralArgumentBuilder)Commands.literal("create").requires(ViceCoreMod::isAdmin))
                              .then(
                                 Commands.argument("code", StringArgumentType.word())
                                    .then(
                                       ((RequiredArgumentBuilder)Commands.argument("displayName", StringArgumentType.string())
                                             .executes(c -> createState(c, null)))
                                          .then(
                                             Commands.argument("head", EntityArgument.player())
                                                .executes(c -> createState(c, EntityArgument.getPlayer(c, "head")))
                                          )
                                    )
                              )
                        ))
                     .then(
                        Commands.literal("sub")
                           .then(
                              Commands.argument("kind", StringArgumentType.word())
                                 .suggests(ViceCoreMod::suggestSubdivisionKinds)
                                 .then(
                                    Commands.argument("parent", StringArgumentType.word())
                                       .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                       .then(Commands.argument("displayName", StringArgumentType.string()).executes(c -> createSubdivision(c)))
                                 )
                           )
                     ))
                  .then(
                     Commands.literal("territory")
                        .then(
                           Commands.literal("assign")
                              .then(
                                 Commands.argument("jurisdiction", StringArgumentType.word())
                                    .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                    .then(Commands.argument("territoryId", StringArgumentType.word()).executes(c -> assignTerritory(c)))
                              )
                        )
                  ))
               .then(
                  ((LiteralArgumentBuilder)Commands.literal("treasury")
                        .then(
                           ((LiteralArgumentBuilder)Commands.literal("set").requires(ViceCoreMod::isAdmin))
                              .then(
                                 Commands.argument("jurisdiction", StringArgumentType.word())
                                    .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                    .then(Commands.argument("account", StringArgumentType.word()).executes(c -> setTreasury(c)))
                              )
                        ))
                     .then(
                        Commands.literal("info")
                           .then(
                              Commands.argument("jurisdiction", StringArgumentType.word())
                                 .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                 .executes(c -> showTreasury(c))
                           )
                     )
               ))
            .then(Commands.literal("list").executes(c -> {
               listStates((CommandSourceStack)c.getSource());
               return 1;
            }))
      );
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                           "state"
                        )
                        .then(
                           ((LiteralArgumentBuilder)Commands.literal("create").requires(ViceCoreMod::isAdmin))
                              .then(
                                 Commands.argument("code", StringArgumentType.word())
                                    .then(
                                       ((RequiredArgumentBuilder)Commands.argument("displayName", StringArgumentType.string())
                                             .executes(c -> createState(c, null)))
                                          .then(
                                             Commands.argument("head", EntityArgument.player())
                                                .executes(c -> createState(c, EntityArgument.getPlayer(c, "head")))
                                          )
                                    )
                              )
                        ))
                     .then(
                        Commands.literal("sub")
                           .then(
                              Commands.argument("kind", StringArgumentType.word())
                                 .suggests(ViceCoreMod::suggestSubdivisionKinds)
                                 .then(
                                    Commands.argument("parent", StringArgumentType.word())
                                       .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                       .then(Commands.argument("displayName", StringArgumentType.string()).executes(c -> createSubdivision(c)))
                                 )
                           )
                     ))
                  .then(
                     Commands.literal("territory")
                        .then(
                           Commands.literal("assign")
                              .then(
                                 Commands.argument("jurisdiction", StringArgumentType.word())
                                    .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                    .then(Commands.argument("territoryId", StringArgumentType.word()).executes(c -> assignTerritory(c)))
                              )
                        )
                  ))
               .then(
                  ((LiteralArgumentBuilder)Commands.literal("treasury")
                        .then(
                           ((LiteralArgumentBuilder)Commands.literal("set").requires(ViceCoreMod::isAdmin))
                              .then(
                                 Commands.argument("jurisdiction", StringArgumentType.word())
                                    .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                    .then(Commands.argument("account", StringArgumentType.word()).executes(c -> setTreasury(c)))
                              )
                        ))
                     .then(
                        Commands.literal("info")
                           .then(
                              Commands.argument("jurisdiction", StringArgumentType.word())
                                 .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                 .executes(c -> showTreasury(c))
                           )
                     )
               ))
            .then(Commands.literal("list").executes(c -> {
               listStates((CommandSourceStack)c.getSource());
               return 1;
            }))
      );
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                       "twand"
                                    )
                                    .then(Commands.literal("get").executes(c -> {
                                       ViceTerritoryService.giveWand(((CommandSourceStack)c.getSource()).getPlayerOrException());
                                       return 1;
                                    })))
                                 .then(((LiteralArgumentBuilder)Commands.literal("mode").then(Commands.literal("2d").executes(c -> {
                                    boolean ok = ViceTerritoryService.setWandMode(((CommandSourceStack)c.getSource()).getPlayerOrException(), ViceCoreState.TerritoryMode.TWO_D);
                                    msg((CommandSourceStack)c.getSource(), ok ? "§aDraft mode is now 2D polygon." : "§cNo active territory draft.");
                                    return ok ? 1 : 0;
                                 }))).then(Commands.literal("3d").executes(c -> {
                                    boolean ok = ViceTerritoryService.setWandMode(
                                       ((CommandSourceStack)c.getSource()).getPlayerOrException(), ViceCoreState.TerritoryMode.THREE_D
                                    );
                                    msg((CommandSourceStack)c.getSource(), ok ? "§aDraft mode is now 3D polygon volume." : "§cNo active territory draft.");
                                    return ok ? 1 : 0;
                                 }))))
                              .then(Commands.literal("pos1").executes(c -> {
                                 ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                                 boolean ok = ViceTerritoryService.setWandCorner(p, 1, p.blockPosition());
                                 return ok ? 1 : 0;
                              })))
                           .then(Commands.literal("pos2").executes(c -> {
                              ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                              boolean ok = ViceTerritoryService.setWandCorner(p, 2, p.blockPosition());
                              return ok ? 1 : 0;
                           })))
                        .then(
                           Commands.literal("y-range")
                              .then(
                                 Commands.argument("minY", IntegerArgumentType.integer())
                                    .then(
                                       Commands.argument("maxY", IntegerArgumentType.integer())
                                          .executes(
                                             c -> {
                                                boolean ok = ViceTerritoryService.setWandYRange(
                                                   ((CommandSourceStack)c.getSource()).getPlayerOrException(),
                                                   IntegerArgumentType.getInteger(c, "minY"),
                                                   IntegerArgumentType.getInteger(c, "maxY")
                                                );
                                                return ok ? 1 : 0;
                                             }
                                          )
                                    )
                              )
                        ))
                     .then(Commands.literal("undo").executes(c -> {
                        boolean ok = ViceTerritoryService.undoMarker(((CommandSourceStack)c.getSource()).getPlayerOrException());
                        msg((CommandSourceStack)c.getSource(), ok ? "§aLast territory point removed." : "§cNo point to remove.");
                        return ok ? 1 : 0;
                     })))
                  .then(Commands.literal("remove").then(Commands.argument("number", IntegerArgumentType.integer(1)).executes(c -> {
                     boolean ok = ViceTerritoryService.removeMarker(((CommandSourceStack)c.getSource()).getPlayerOrException(), IntegerArgumentType.getInteger(c, "number"));
                     msg((CommandSourceStack)c.getSource(), ok ? "§aTerritory point removed." : "§cNo such point.");
                     return ok ? 1 : 0;
                  }))))
               .then(Commands.literal("info").executes(c -> {
                  msg((CommandSourceStack)c.getSource(), ViceTerritoryService.draftInfo(((CommandSourceStack)c.getSource()).getPlayerOrException()));
                  return 1;
               })))
            .then(Commands.literal("close").executes(c -> {
               boolean ok = ViceTerritoryService.closeDraft(((CommandSourceStack)c.getSource()).getPlayerOrException());
               if (!ok) {
                  msg((CommandSourceStack)c.getSource(), "§cDraft cannot be closed yet.");
               }

               return ok ? 1 : 0;
            }))
      );
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("territory-mode").requires(ViceCoreMod::isAdmin))
            .then(
               Commands.argument("territoryId", StringArgumentType.word()).then(Commands.argument("mode", StringArgumentType.word()).executes(c -> {
                  ViceCoreState.TerritoryMode mode = ViceCoreState.TerritoryMode.valueOf(StringArgumentType.getString(c, "mode").toUpperCase(Locale.ROOT));
                  boolean ok = ViceCoreState.INSTANCE.setTerritoryMode(StringArgumentType.getString(c, "territoryId"), mode, actor((CommandSourceStack)c.getSource()));
                  msg((CommandSourceStack)c.getSource(), ok ? "§aTerritory mode updated." : "§cUnknown territory.");
                  return ok ? 1 : 0;
               }))
            )
      );
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("territory-y-range").requires(ViceCoreMod::isAdmin))
            .then(
               Commands.argument("territoryId", StringArgumentType.word())
                  .then(
                     Commands.argument("minY", IntegerArgumentType.integer())
                        .then(
                           Commands.argument("maxY", IntegerArgumentType.integer())
                              .executes(
                                 c -> {
                                    boolean ok = ViceCoreState.INSTANCE
                                       .setTerritoryYRange(
                                          StringArgumentType.getString(c, "territoryId"),
                                          IntegerArgumentType.getInteger(c, "minY"),
                                          IntegerArgumentType.getInteger(c, "maxY"),
                                          actor((CommandSourceStack)c.getSource())
                                       );
                                    msg((CommandSourceStack)c.getSource(), ok ? "§aTerritory converted/updated as 3D volume." : "§cUnknown territory.");
                                    return ok ? 1 : 0;
                                 }
                              )
                        )
                  )
            )
      );
      d.register(
         (LiteralArgumentBuilder)Commands.literal("jurisdiction")
            .then(Commands.literal("current").executes(c -> whereAmI(((CommandSourceStack)c.getSource()).getPlayerOrException())))
      );
      d.register(
         (LiteralArgumentBuilder)Commands.literal("location")
            .then(
               ((LiteralArgumentBuilder)Commands.literal("debug").requires(ViceCoreMod::isAdmin))
                  .executes(c -> locationDebug(((CommandSourceStack)c.getSource()).getPlayerOrException()))
            )
      );
   }

   private static int changeDraft(ServerPlayer p, String id, ViceCoreState.TerritoryChangeType type) {
      boolean ok = ViceTerritoryService.startChange(p, id, type);
      msg(p, ok ? "§aChange draft started. Place markers, then /territory confirm-change " + id : "§cNot authorized or unknown active territory.");
      return ok ? 1 : 0;
   }

   private static int createState(CommandContext<CommandSourceStack> c, ServerPlayer explicitHead) throws CommandSyntaxException {
      ServerPlayer executor = ((CommandSourceStack)c.getSource()).getPlayerOrException();
      ServerPlayer head = explicitHead == null ? executor : explicitHead;
      String code = StringArgumentType.getString(c, "code");
      String displayName = StringArgumentType.getString(c, "displayName");
      ViceCoreState.Institution state = ViceCoreState.INSTANCE
         .createState(code, displayName, head.getUUID(), head.getName().getString(), actor((CommandSourceStack)c.getSource()));
      if (state == null) {
         msg((CommandSourceStack)c.getSource(), "§cUsage: /vice state create <code> \"<display name>\" [head]");
         return 0;
      } else {
         msg(
            (CommandSourceStack)c.getSource(),
            "§aCanonical state/country created: §f"
               + state.displayName
               + " §7code §f"
               + state.metadata.get("code")
               + " §7id §f"
               + state.id
               + " §7admin §f"
               + head.getName().getString()
         );
         return 1;
      }
   }

   private static int createSubdivision(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
      String kind = StringArgumentType.getString(c, "kind");
      String parent = StringArgumentType.getString(c, "parent");
      String name = StringArgumentType.getString(c, "displayName");
      if (ViceCoreState.normalizeSubdivisionKind(kind).isBlank() && !ViceCoreState.normalizeSubdivisionKind(parent).isBlank()) {
         String swapped = kind;
         kind = parent;
         parent = swapped;
      }

      return createSubdivision(p, parent, kind, name, actor((CommandSourceStack)c.getSource()));
   }

   private static int createSubdivision(CommandContext<CommandSourceStack> c, String fixedKind) throws CommandSyntaxException {
      ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
      return createSubdivision(
         p, StringArgumentType.getString(c, "parent"), fixedKind, StringArgumentType.getString(c, "displayName"), actor((CommandSourceStack)c.getSource())
      );
   }

   private static int createSubdivision(ServerPlayer p, String parent, String kind, String name, String actor) {
      ViceCoreState.Institution inst = ViceCoreState.INSTANCE.createSubdivision(parent, kind, name, p.getUUID(), actor);
      if (inst == null) {
         String valid = String.join(", ", ViceCoreState.INSTANCE.jurisdictionRefs());
         msg(
            p,
            "§cCould not create subdivision. Kind must be region, city, or municipality and parent must be an existing Core jurisdiction.\n§7Parent given: §f"
               + parent
               + " §7Kind given: §f"
               + kind
               + "\n§7Existing jurisdictions: §f"
               + (valid.isBlank() ? "(none)" : valid)
         );
         return 0;
      } else {
         msg(
            p,
            "§aCreated Core "
               + inst.metadata.getOrDefault("jurisdictionType", "subdivision").toLowerCase()
               + " §f"
               + inst.displayName
               + " §7jurisdiction §f"
               + inst.jurisdictionId
         );
         return 1;
      }
   }

   private static int createSubdivisionWithCode(CommandContext<CommandSourceStack> c, String kind) throws CommandSyntaxException {
      ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
      String code = StringArgumentType.getString(c, "code");
      String name = StringArgumentType.getString(c, "displayName");
      String parent = StringArgumentType.getString(c, "parent");
      String parentAsKind = ViceCoreState.normalizeSubdivisionKind(parent);
      String kindAsKind = ViceCoreState.normalizeSubdivisionKind(kind);
      if (!parentAsKind.isBlank() && kindAsKind.isBlank()) {
         String swappedParent = kind;
         kind = parent;
         parent = swappedParent;
      }

      ViceCoreState.Institution inst = ViceCoreState.INSTANCE
         .createSubdivision(code, name, parent, kind, p.getUUID(), p.getName().getString(), actor((CommandSourceStack)c.getSource()));
      if (inst == null) {
         String valid = String.join(", ", ViceCoreState.INSTANCE.jurisdictionRefs());
         msg(
            p,
            "§cCould not create subdivision.\n§7Required: §f/vice subdivision create <code> \"<display name>\" <parent-jurisdiction-code> <region|city|municipality>\n§7Also accepted: §f/vice subdivision create <code> \"<display name>\" <region|city|municipality> <parent-jurisdiction-code>\n§7You gave: code=§f"
               + code
               + " §7name=§f"
               + name
               + " §7parent=§f"
               + parent
               + " §7kind=§f"
               + kind
               + "\n§7Known jurisdictions: §f"
               + (valid.isBlank() ? "(none)" : valid)
         );
         return 0;
      } else {
         msg(
            p,
            "§aCreated Core "
               + inst.metadata.getOrDefault("jurisdictionType", "subdivision").toLowerCase()
               + " §f"
               + inst.displayName
               + " §7code §f"
               + inst.metadata.getOrDefault("code", "?")
               + " §7parent §f"
               + parent
               + " §7admin §f"
               + p.getName().getString()
         );
         return 1;
      }
   }

   private static int setSubdivisionHead(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer target = EntityArgument.getPlayer(c, "player");
      boolean ok = ViceCoreState.INSTANCE
         .setHead(StringArgumentType.getString(c, "subdivisionCode"), target.getUUID(), target.getName().getString(), actor((CommandSourceStack)c.getSource()));
      msg((CommandSourceStack)c.getSource(), ok ? "§aSubdivision head set to §f" + target.getName().getString() : "§cUnknown subdivision/jurisdiction.");
      return ok ? 1 : 0;
   }

   private static int addSubdivisionAuthorized(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer target = EntityArgument.getPlayer(c, "player");
      boolean ok = ViceCoreState.INSTANCE
         .addAuthorized(StringArgumentType.getString(c, "subdivisionCode"), target.getUUID(), actor((CommandSourceStack)c.getSource()));
      msg((CommandSourceStack)c.getSource(), ok ? "§aAuthorized person added." : "§cUnknown subdivision/jurisdiction.");
      return ok ? 1 : 0;
   }

   private static int removeSubdivisionAuthorized(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer target = EntityArgument.getPlayer(c, "player");
      boolean ok = ViceCoreState.INSTANCE
         .removeAuthorized(StringArgumentType.getString(c, "subdivisionCode"), target.getUUID(), actor((CommandSourceStack)c.getSource()));
      msg((CommandSourceStack)c.getSource(), ok ? "§aAuthorized person removed." : "§cNo matching authorization found.");
      return ok ? 1 : 0;
   }

   private static int listSubdivisionAuthorized(CommandContext<CommandSourceStack> c) {
      String ref = StringArgumentType.getString(c, "subdivisionCode");
      List<ViceCoreState.Membership> people = ViceCoreState.INSTANCE.getAuthorizedPersons(ref);
      if (people.isEmpty()) {
         msg((CommandSourceStack)c.getSource(), "§7No authorized people for §f" + ref);
      } else {
         for (ViceCoreState.Membership m : people) {
            msg(
               (CommandSourceStack)c.getSource(),
               "§e"
                  + VicePersonDirectory.INSTANCE.displayName(m.playerUuid)
                  + " §f"
                  + m.tier
                  + " §7"
                  + m.status
                  + " §8("
                  + VicePersonDirectory.shortUuid(m.playerUuid)
                  + ")"
            );
         }
      }

      return 1;
   }

   private static int setSubdivisionTreasury(CommandContext<CommandSourceStack> c) {
      String jurisdiction = StringArgumentType.getString(c, "subdivisionCode");
      String account = StringArgumentType.getString(c, "accountNumber");
      ViceCoreState.Jurisdiction j = ViceCoreState.INSTANCE.findJurisdiction(jurisdiction);
      if (j == null) {
         msg((CommandSourceStack)c.getSource(), "§cUnknown subdivision/jurisdiction.");
         return 0;
      } else if (!validateTreasuryAccount(account, j.governingInstitutionId)) {
         msg((CommandSourceStack)c.getSource(), "§cInvalid treasury account '" + account + "'. Economy could not find it or it is not eligible as a treasury account.");
         return 0;
      } else {
         boolean ok = ViceCoreState.INSTANCE.setJurisdictionTreasury(jurisdiction, account, actor((CommandSourceStack)c.getSource()));
         msg((CommandSourceStack)c.getSource(), ok ? "§aSubdivision treasury account set." : "§cCould not set treasury account.");
         return ok ? 1 : 0;
      }
   }

   private static int showSubdivisionTreasury(CommandContext<CommandSourceStack> c) {
      ViceCoreState.ResolveResult result = ViceCoreState.INSTANCE.resolveTreasuryAccountForJurisdiction(StringArgumentType.getString(c, "subdivisionCode"));
      msg((CommandSourceStack)c.getSource(), result.toDebugLines());
      return result.success ? 1 : 0;
   }

   private static int clearSubdivisionTreasury(CommandContext<CommandSourceStack> c) {
      boolean ok = ViceCoreState.INSTANCE.clearJurisdictionTreasury(StringArgumentType.getString(c, "subdivisionCode"), actor((CommandSourceStack)c.getSource()));
      msg((CommandSourceStack)c.getSource(), ok ? "§aSubdivision treasury cleared." : "§cUnknown subdivision/jurisdiction.");
      return ok ? 1 : 0;
   }

   private static int setSubdivisionAuthority(CommandContext<CommandSourceStack> c) {
      boolean ok = ViceCoreState.INSTANCE
         .setJurisdictionAuthority(
            StringArgumentType.getString(c, "subdivisionCode"),
            StringArgumentType.getString(c, "authorityType"),
            StringArgumentType.getString(c, "institution"),
            actor((CommandSourceStack)c.getSource())
         );
      msg(
         (CommandSourceStack)c.getSource(),
         ok
            ? "§aAuthority assigned to this exact jurisdiction. §7It now belongs to that level of the federal hierarchy and is discoverable by parent/child jurisdiction resolution."
            : "§cCould not assign authority. Check that the jurisdiction exists, the institution exists, and the authority type is valid. Tip: use §f/vice authority create <type> <jurisdiction-code-or-id> \"<display name>\" §cto create and assign it in one step."
      );
      return ok ? 1 : 0;
   }

   private static int setJurisdictionAuthorityCommand(CommandContext<CommandSourceStack> c) {
      boolean ok = ViceCoreState.INSTANCE
         .setJurisdictionAuthority(
            StringArgumentType.getString(c, "jurisdiction"),
            StringArgumentType.getString(c, "authorityType"),
            StringArgumentType.getString(c, "institution"),
            actor((CommandSourceStack)c.getSource())
         );
      msg(
         (CommandSourceStack)c.getSource(),
         ok
            ? "§aAuthority assigned to this exact jurisdiction. §7It now participates in the full federal hierarchy."
            : "§cCould not assign authority. Check that the jurisdiction exists, the institution exists, and the authority type is valid."
      );
      return ok ? 1 : 0;
   }

   private static int clearSubdivisionAuthority(CommandContext<CommandSourceStack> c) {
      boolean ok = ViceCoreState.INSTANCE
         .clearJurisdictionAuthority(
            StringArgumentType.getString(c, "subdivisionCode"), StringArgumentType.getString(c, "authorityType"), actor((CommandSourceStack)c.getSource())
         );
      msg((CommandSourceStack)c.getSource(), ok ? "§aSubdivision authority cleared." : "§cUnknown subdivision/jurisdiction or authority type.");
      return ok ? 1 : 0;
   }

   private static int clearJurisdictionAuthorityCommand(CommandContext<CommandSourceStack> c) {
      boolean ok = ViceCoreState.INSTANCE
         .clearJurisdictionAuthority(
            StringArgumentType.getString(c, "jurisdiction"), StringArgumentType.getString(c, "authorityType"), actor((CommandSourceStack)c.getSource())
         );
      msg((CommandSourceStack)c.getSource(), ok ? "§aJurisdiction authority cleared." : "§cUnknown jurisdiction or authority type.");
      return ok ? 1 : 0;
   }

   private static int listSubdivisionAuthorities(CommandContext<CommandSourceStack> c) {
      Map<String, String> authorities = ViceCoreState.INSTANCE.getAuthoritiesFor(StringArgumentType.getString(c, "subdivisionCode"));
      if (authorities.isEmpty()) {
         msg((CommandSourceStack)c.getSource(), "§7No local authorities assigned.");
      } else {
         authorities.forEach((type, institution) -> msg((CommandSourceStack)c.getSource(), "§e" + type + " §f" + institution));
      }

      return 1;
   }

   private static int listJurisdictionAuthoritiesCommand(CommandContext<CommandSourceStack> c) {
      String ref = StringArgumentType.getString(c, "jurisdiction");
      Map<String, String> authorities = ViceCoreState.INSTANCE.getAuthoritiesFor(ref);
      if (authorities.isEmpty()) {
         msg(
            (CommandSourceStack)c.getSource(),
            "§7No local authorities assigned to this exact jurisdiction. Use §f/vice jurisdiction resolve <jurisdiction> <authorityType> §7to see inherited/delegated resolution."
         );
      } else {
         authorities.forEach((type, institution) -> msg((CommandSourceStack)c.getSource(), "§e" + type + " §f" + institution));
      }

      return 1;
   }

   private static int resolveJurisdiction(CommandContext<CommandSourceStack> c) {
      ViceCoreState.ResolveResult result = ViceCoreState.INSTANCE
         .resolveAuthorityForJurisdiction(StringArgumentType.getString(c, "jurisdiction"), StringArgumentType.getString(c, "authorityType"));
      msg((CommandSourceStack)c.getSource(), result.toDebugLines());
      return result.success ? 1 : 0;
   }

   private static boolean validateTreasuryAccount(String accountNumber, String entityId) {
      try {
         Class<?> api = Class.forName("com.leon.viceeconomy.api.ViceEconomyApi");
         Object value = api.getMethod("validateTreasuryAccount", String.class, String.class).invoke(null, accountNumber, entityId);
         return Boolean.TRUE.equals(value);
      } catch (Exception e) {
         return false;
      }
   }

   private static int createTerritoryDraft(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
      String jurisdiction = StringArgumentType.getString(c, "jurisdiction");
      String name = StringArgumentType.getString(c, "name");
      ViceCoreState.Territory t = ViceTerritoryService.createDraft(p, jurisdiction, name);
      if (t == null) {
         msg(
            p,
            "§cCould not start territory draft.\n§7Use an existing jurisdiction/code/id, for example a state, region, city, or municipality code.\n§7Given: §f"
               + jurisdiction
               + "\n§7Known jurisdictions: §f"
               + String.join(", ", ViceCoreState.INSTANCE.jurisdictionRefs())
               + "\n§7If the jurisdiction exists, make sure you are operator/admin or head/owner/authorized for that jurisdiction."
         );
         return 0;
      } else {
         msg(p, "§aDraft territory §f" + t.id + "§a for jurisdiction §f" + jurisdiction + "§a. Place border markers, then /vice territory confirm " + t.id);
         return 1;
      }
   }

   private static int createTerritoryDraftWithPurpose(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
      String jurisdiction = StringArgumentType.getString(c, "jurisdiction");
      String name = StringArgumentType.getString(c, "name");
      String purposeText = StringArgumentType.getString(c, "purpose");

      ViceCoreState.TerritoryPurpose purpose;
      try {
         purpose = ViceCoreState.TerritoryPurpose.valueOf(purposeText.toUpperCase(Locale.ROOT));
      } catch (Exception ex) {
         msg(p, "§cUnknown territory purpose: §f" + purposeText + "§7. Omit it and Core will infer state/subdivision/municipality automatically.");
         return 0;
      }

      ViceCoreState.Territory t = ViceTerritoryService.createDraft(p, jurisdiction, name, purpose);
      if (t == null) {
         msg(p, "§cCould not start territory draft for §f" + jurisdiction + "§c. Unknown jurisdiction/institution or missing permission.");
         return 0;
      } else {
         msg(p, "§aDraft " + t.purpose + " territory §f" + t.id + "§a. Place border markers, then /vice territory confirm " + t.id);
         return 1;
      }
   }

   private static int confirmTerritoryDraft(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      boolean ok = ViceTerritoryService.confirm(((CommandSourceStack)c.getSource()).getPlayerOrException(), StringArgumentType.getString(c, "territoryId"));
      msg((CommandSourceStack)c.getSource(), ok ? "§aTerritory confirmed." : "§cTerritory draft cannot be confirmed. Use /vice territory validate for details.");
      return ok ? 1 : 0;
   }

   private static int cancelTerritoryDraft(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      boolean ok = ViceTerritoryService.cancel(((CommandSourceStack)c.getSource()).getPlayerOrException(), StringArgumentType.getString(c, "territoryId"));
      msg((CommandSourceStack)c.getSource(), ok ? "§aTerritory draft cancelled." : "§cNo editable draft with that id.");
      return ok ? 1 : 0;
   }

   private static int assignTerritory(CommandContext<CommandSourceStack> c) {
      boolean ok = ViceCoreState.INSTANCE
         .assignTerritoryToJurisdiction(
            StringArgumentType.getString(c, "jurisdiction"), StringArgumentType.getString(c, "territoryId"), actor((CommandSourceStack)c.getSource())
         );
      msg((CommandSourceStack)c.getSource(), ok ? "§aTerritory now matches that Core jurisdiction/subdivision." : "§cUnknown jurisdiction or territory.");
      return ok ? 1 : 0;
   }

   private static int createAuthority(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
      ViceCoreState.Institution authority = ViceCoreState.INSTANCE
         .createAuthority(
            StringArgumentType.getString(c, "jurisdiction"),
            StringArgumentType.getString(c, "type"),
            StringArgumentType.getString(c, "displayName"),
            p.getUUID(),
            actor((CommandSourceStack)c.getSource()),
            "vice-core"
         );
      if (authority == null) {
         String ref = StringArgumentType.getString(c, "jurisdiction");
         msg(
            p,
            "§cCould not create authority for jurisdiction '"
               + ref
               + "'. §7Use a state/region/city/municipality code, display name, or jurisdiction id that exists in VICE Core. Create subdivisions first with §f/vice state sub <region|city|municipality> <parent-code> \"<display name>\"§7."
         );
         return 0;
      } else {
         msg(
            p,
            "§aCreated and assigned Core authority §f"
               + authority.displayName
               + " §7type §f"
               + authority.metadata.getOrDefault("authorityType", "GENERAL")
               + " §7local scope §f"
               + authority.jurisdictionId
               + " §7chain §f"
               + authority.metadata.getOrDefault("jurisdictionChain", authority.jurisdictionId)
         );
         return 1;
      }
   }

   private static int setVat(CommandContext<CommandSourceStack> c) {
      boolean ok = ViceCoreState.INSTANCE
         .setJurisdictionVat(StringArgumentType.getString(c, "jurisdiction"), DoubleArgumentType.getDouble(c, "rate"), actor((CommandSourceStack)c.getSource()));
      msg((CommandSourceStack)c.getSource(), ok ? "§aVAT set for Core jurisdiction." : "§cUnknown jurisdiction or invalid VAT rate.");
      return ok ? 1 : 0;
   }

   private static int setTreasury(CommandContext<CommandSourceStack> c) {
      String jurisdiction = StringArgumentType.getString(c, "jurisdiction");
      String account = StringArgumentType.getString(c, "account");
      ViceCoreState.Jurisdiction j = ViceCoreState.INSTANCE.findJurisdiction(jurisdiction);
      if (j == null) {
         msg((CommandSourceStack)c.getSource(), "§cUnknown jurisdiction.");
         return 0;
      } else if (!validateTreasuryAccount(account, j.governingInstitutionId)) {
         msg((CommandSourceStack)c.getSource(), "§cInvalid treasury account '" + account + "'. Economy could not find it or it is not eligible as a treasury account.");
         return 0;
      } else {
         boolean ok = ViceCoreState.INSTANCE.setJurisdictionTreasury(jurisdiction, account, actor((CommandSourceStack)c.getSource()));
         msg((CommandSourceStack)c.getSource(), ok ? "§aTreasury account set for Core jurisdiction." : "§cUnknown jurisdiction or invalid account number.");
         return ok ? 1 : 0;
      }
   }

   private static int showTreasury(CommandContext<CommandSourceStack> c) {
      ViceCoreState.Jurisdiction j = ViceCoreState.INSTANCE.findJurisdiction(StringArgumentType.getString(c, "jurisdiction"));
      if (j == null) {
         msg((CommandSourceStack)c.getSource(), "§cUnknown jurisdiction.");
         return 0;
      } else {
         msg(
            (CommandSourceStack)c.getSource(),
            "§bTreasury for §f"
               + j.name
               + " §7("
               + j.id
               + ")\n§7Account: §f"
               + j.metadata.getOrDefault("treasuryAccount", "not set")
               + "\n§7VAT: §f"
               + j.metadata.getOrDefault("vatRate", "0")
               + "%"
         );
         return 1;
      }
   }

   private static void listStates(CommandSourceStack source) {
      boolean any = false;

      for (ViceCoreState.Institution institution : ViceCoreState.INSTANCE.institutions.values()) {
         if (institution.type == ViceCoreState.InstitutionType.STATE) {
            any = true;
            msg(
               source,
               "§e"
                  + institution.metadata.getOrDefault("code", "?")
                  + " §f"
                  + institution.displayName
                  + " §7id §f"
                  + institution.id
                  + " §8aliases="
                  + institution.aliases
            );
         }
      }

      if (!any) {
         msg(source, "§7No Core states/countries exist. Create one with §f/vice state create <code> \"<display name>\"");
      }
   }

   private static void listJurisdictions(CommandSourceStack source) {
      if (ViceCoreState.INSTANCE.jurisdictions.isEmpty()) {
         msg(source, "§7No Core jurisdictions exist.");
      } else {
         for (ViceCoreState.Jurisdiction j : ViceCoreState.INSTANCE.jurisdictions.values()) {
            msg(
               source,
               "§e"
                  + (j.code != null && !j.code.isBlank() ? j.code : j.id)
                  + " §7"
                  + j.type
                  + " §f"
                  + j.name
                  + " §8id="
                  + j.id
                  + " parent="
                  + n(j.parentJurisdictionId)
                  + " vat="
                  + j.metadata.getOrDefault("vatRate", "0")
            );
         }
      }
   }

   private static void listAuthorities(CommandSourceStack source, String jurisdictionRef) {
      List<ViceCoreState.Institution> authorities = jurisdictionRef == null
         ? ViceCoreState.INSTANCE.institutions.values().stream().filter(i -> i.type == ViceCoreState.InstitutionType.AUTHORITY).toList()
         : ViceCoreState.INSTANCE.authoritiesForJurisdictionTree(jurisdictionRef);
      if (authorities.isEmpty()) {
         msg(source, "§7No Core authorities found.");
      } else {
         for (ViceCoreState.Institution authority : authorities) {
            msg(
               source,
               "§e"
                  + authority.id
                  + " §f"
                  + authority.displayName
                  + " §7type="
                  + authority.metadata.getOrDefault("authorityType", "GENERAL")
                  + " scope="
                  + authority.jurisdictionId
            );
         }
      }
   }

   public static boolean isAdmin(CommandSourceStack source) {
      return Commands.hasPermission(Commands.LEVEL_GAMEMASTERS).test(source);
   }

   private static CompletableFuture<Suggestions> suggestInstitutionIds(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder) {
      ViceCoreState.INSTANCE.institutions.keySet().forEach(builder::suggest);
      return builder.buildFuture();
   }

   private static CompletableFuture<Suggestions> suggestCapabilities(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder) {
      ViceCoreState.INSTANCE.integrationRegistry.capabilities.keySet().forEach(builder::suggest);
      return builder.buildFuture();
   }

   private static CompletableFuture<Suggestions> suggestJurisdictionCodes(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder) {
      ViceCoreState.INSTANCE.jurisdictionCodes().forEach(builder::suggest);
      return builder.buildFuture();
   }

   private static CompletableFuture<Suggestions> suggestJurisdictionRefs(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder) {
      ViceCoreState.INSTANCE.jurisdictionRefs().forEach(builder::suggest);
      return builder.buildFuture();
   }

   private static CompletableFuture<Suggestions> suggestSubdivisionKinds(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder) {
      for (String kind : List.of("region", "city", "municipality")) {
         builder.suggest(kind);
      }

      return builder.buildFuture();
   }

   private static CompletableFuture<Suggestions> suggestAuthorityTypes(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder) {
      for (String type : List.of(
         "tax_authority",
         "tax",
         "document_issuer",
         "business_registry",
         "property_registry",
         "police_authority",
         "police",
         "court",
         "prosecutor",
         "prison",
         "detention"
      )) {
         builder.suggest(type);
      }

      return builder.buildFuture();
   }

   private static CompletableFuture<Suggestions> suggestHelpAddons(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder) {
      for (String addon : List.of("core", "economy", "mobile", "identity", "tax", "shops")) {
         builder.suggest(addon);
      }

      return builder.buildFuture();
   }

   private static void coreHelp(CommandSourceStack source, String addon, int page) {
      String a = addon == null ? "core" : addon.toLowerCase();

      List<String> lines = switch (a) {
         case "economy" -> List.of(
            "/currency create <code> <symbol> <color> <name>",
            "/currency print <code> <amount>",
            "/bank create <name> <jurisdiction> [bankCode]",
            "/bank create legacy <owner> <currency> <jurisdiction> <bankCode> <name>",
            "/bank list",
            "/bank authorize <bank> <player> [role]",
            "/bank info <bank>",
            "/company create <name> <jurisdiction>",
            "/company list",
            "/company authorize <company> <player> [role]",
            "/company account add <company> <account>",
            "/company vat set <rate> <company>",
            "/company receipts printbook <company>",
            "/company receipt print <id>",
            "/account create <bank> <type>",
            "/account history <account>",
            "/pay <target> <amount> [reason]",
            "/transfer <from> <to> <amount> <reason>",
            "/pos create|charge|print",
            "/receipt [id]",
            "/receipt print [id]",
            "/refund <receipt> <amount>"
         );
         case "mobile" -> List.of(
            "/mobile operator create <name> <jurisdiction>",
            "/mobile operator list",
            "/operator create <name> <jurisdiction>",
            "/operator create legacy <id> [displayName]",
            "/operator country <operator> <jurisdiction>",
            "/operator authorize <operator> <player>",
            "/operator roaming allow <serving> <guest> <network>",
            "/operator roaming remove <serving> <guest>",
            "/mobile-country callingcode <jurisdiction> <callingCode>",
            "/plan create <operator> <name> <dmLimit> <dataMb> <internet> <network>",
            "/sim issue <operator> <player> <plan> <number>",
            "/sim issueauto <operator> <player> <plan>",
            "/sim activate|deactivate <operator> <number>",
            "/sim slot insert|remove",
            "/antenna bind <operator> <network>",
            "/antenna setup <operator> <network> <upgrades>",
            "/antenna country <jurisdiction>",
            "/phone",
            "/dm <target> <message>"
         );
         case "identity" -> List.of(
            "/identity-state create <code> <name>",
            "/identity-state vat set|clear|list",
            "/authority create <state> <type> <name>",
            "/authority assign <state> <player> <role> <authority>",
            "/passport issue <state> <player> <dob> <years> <authority>",
            "/nationalid issue <state> <player> <dob> <years> <authority>",
            "/document view <number>",
            "/visa require|clear|list",
            "/border ...",
            "/whereami"
         );
         case "tax" -> List.of(
            "/tax authority create <type> <jurisdiction> <name>",
            "/tax authority list [jurisdiction]",
            "/tax process",
            "/tax queue",
            "/tax notice <id>",
            "/tax notice print <id>",
            "/tax notice check <id>",
            "/tax notices"
         );
         case "shops" -> List.of("/shop create <price> <account>", "/shop remove", "/shop debug", "/shop buy", "/shop confirm", "/shop cancel");
         default -> List.of(
            "/vice version",
            "/vice help [addon] [page]",
            "/vice state create <code> \"<name>\" [head]",
            "/vice state sub <region|city|municipality> <parent> \"<name>\"",
            "/vice state region|city|municipality <parent> \"<name>\"",
            "/vice state territory assign <jurisdiction> <territoryId>",
            "/vice territory assign <jurisdiction> <territoryId>",
            "/vice state vat set <jurisdiction> <rate>",
            "/vice state treasury set <jurisdiction> <account>",
            "/vice state treasury info <jurisdiction>",
            "/vice treasury set|info <jurisdiction> ...",
            "/vice authority create <type> <jurisdiction> \"<name>\"",
            "/vice authority list [jurisdiction]",
            "/vice institution create <type> <name>",
            "/vice institution capability add <institution> <capability>",
            "/vice institution list",
            "/vice territory debug",
            "/vice territory validate",
            "/vice search <query>",
            "/vice registry",
            "/vice audit recent|entity",
            "/vice permission explain ...",
            "/vice doctor",
            "/vice save-now",
            "/vice migrate-player <oldUuid> <newUuid>",
            "/vice transfer-player-ownership <fromUuid> <toUuid>",
            "/vice transfer <type> <id> <toPlayer>",
            "/vice ownership transfer <type> <id> <toPlayer>",
            "/vice ownership transfer-all-from-player <fromUuid> <toUuid>",
            "/vice player migrate <oldUuid> <newUuid>"
         );
      };
      int pageSize = 8;
      int pages = Math.max(1, (int)Math.ceil((double)lines.size() / pageSize));
      int selected = Math.max(1, Math.min(page, pages));
      int from = (selected - 1) * pageSize;
      int to = Math.min(lines.size(), from + pageSize);
      msg(source, "§bVICE " + a + " commands §7page §f" + selected + "§7/§f" + pages + "\n§f" + String.join("\n", lines.subList(from, to)));
   }

   private static int whereAmI(ServerPlayer player) {
      ViceLocationApi.ViceLocationInfo info = ViceLocationApi.getLocationAt(player.createCommandSourceStack().getLevel(), player.blockPosition());
      StringBuilder out = new StringBuilder("§bYou are currently at §f")
         .append(info.x())
         .append(" ")
         .append(info.y())
         .append(" ")
         .append(info.z())
         .append("\n");
      if (info.allTerritories().isEmpty()) {
         out.append("§7You are currently in unclaimed territory.");
      } else {
         if (info.state() != null) {
            out.append("§eState: §f").append(info.state().name).append("\n");
         }

         if (info.subdivision() != null) {
            out.append("§eSubdivision: §f").append(info.subdivision().name).append("\n");
         }

         if (info.municipality() != null) {
            out.append("§eMunicipality: §f").append(info.municipality().name).append("\n");
         }

         if (info.propertyPlot() != null) {
            out.append("§eProperty Plot: §f").append(info.propertyPlot().name).append("\n");
         }

         if (info.building() != null) {
            out.append("§eBuilding: §f").append(info.building().name).append("\n");
         }

         if (info.unit() != null) {
            out.append("§eUnit: §f").append(info.unit().name).append("\n");
         }

         if (info.jurisdiction() != null) {
            out.append("§eJurisdiction: §f").append(info.jurisdiction().name).append(" §7(").append(info.jurisdiction().id).append(")");
         }

         out.append("\n§eLocation: §f").append(info.getDisplayName());
      }

      msg(player, out.toString());
      return 1;
   }

   private static int locationDebug(ServerPlayer player) {
      ViceLocationApi.ViceLocationInfo info = ViceLocationApi.getLocationAt(player.createCommandSourceStack().getLevel(), player.blockPosition());
      StringBuilder out = new StringBuilder("§bVICE Location Debug\n");
      out.append("§7Raw: §f")
         .append(player.blockPosition().getX())
         .append(" ")
         .append(player.blockPosition().getY())
         .append(" ")
         .append(player.blockPosition().getZ())
         .append("\n");

      for (ViceCoreState.Territory t : info.allTerritories()) {
         out.append("§7- §f").append(t.id).append(" §e").append(t.purpose).append(" §7owner ").append(n(t.ownerInstitutionId)).append("\n");
      }

      out.append("§7Selected state: §f").append(info.state() == null ? "-" : info.state().id).append("\n");
      out.append("§7Selected subdivision: §f").append(info.subdivision() == null ? "-" : info.subdivision().id).append("\n");
      out.append("§7Selected municipality: §f").append(info.municipality() == null ? "-" : info.municipality().id).append("\n");
      out.append("§7Selected plot/building/unit: §f")
         .append(info.propertyPlot() == null ? "-" : info.propertyPlot().id)
         .append(" / ")
         .append(info.building() == null ? "-" : info.building().id)
         .append(" / ")
         .append(info.unit() == null ? "-" : info.unit().id)
         .append("\n");
      out.append("§7Final: §f").append(info.getDisplayName());
      msg(player, out.toString());
      return 1;
   }

   private static String labelFor(ViceCoreState.TerritoryPurpose purpose) {
      return switch (purpose) {
         case STATE_BORDER -> "§eState";
         case SUBDIVISION_BORDER -> "§eSubdivision";
         case MUNICIPALITY_BORDER -> "§eMunicipality";
         case PROPERTY_PLOT -> "§eProperty Plot";
         case BUILDING -> "§eBuilding";
         case CONDO_UNIT, RENTAL_UNIT, SHOP_UNIT, STORAGE_UNIT, GARAGE -> "§eUnit";
         default -> "§e" + purpose.name();
      };
   }

   private static String normalizeRightTarget(CommandSourceStack source, String target) {
      if (!target.startsWith("player:") && !target.startsWith("institution:") && !target.startsWith("tier:")) {
         try {
            ViceCoreState.EmployeeTier.valueOf(target.toUpperCase());
            return "tier:" + target.toUpperCase();
         } catch (Exception ignored) {
            ServerPlayer online = source.getServer().getPlayerList().getPlayerByName(target);
            if (online != null) {
               return "player:" + online.getUUID();
            } else {
               return target.contains("-") ? "institution:" + target : "player:" + target;
            }
         }
      } else {
         return target;
      }
   }

   private static int transferSpecificOwnershipCommand(CommandContext<CommandSourceStack> c) {
      String type = StringArgumentType.getString(c, "type");
      String id = StringArgumentType.getString(c, "id");
      String toPlayer = StringArgumentType.getString(c, "toPlayer");
      ViceOwnershipTransferService.TransferResult result = ViceOwnershipTransferService.transfer((CommandSourceStack)c.getSource(), type, id, toPlayer);
      msg((CommandSourceStack)c.getSource(), result.message());
      if (result.success()) {
         msg((CommandSourceStack)c.getSource(), "§7Fields changed: §f" + result.fieldsChanged());
      }

      return result.success() ? 1 : 0;
   }

   private static int transferPlayerOwnershipCommand(CommandContext<CommandSourceStack> c) {
      String fromUuid = StringArgumentType.getString(c, "fromUuid");
      String toUuid = StringArgumentType.getString(c, "toUuid");

      try {
         UUID from = UUID.fromString(fromUuid.replace("player:", ""));
         UUID to = UUID.fromString(toUuid.replace("player:", ""));
         boolean admin = isAdmin((CommandSourceStack)c.getSource());
         boolean currentOwner = false;

         try {
            currentOwner = ((CommandSourceStack)c.getSource()).getPlayerOrException().getUUID().equals(from);
         } catch (Exception var8) {
         }

         if (!admin && !currentOwner) {
            msg((CommandSourceStack)c.getSource(), "§cOnly admins or the current owner UUID can transfer ownership.");
            return 0;
         } else {
            VicePlayerMigrationService.MigrationReport report = VicePlayerMigrationService.migrate(
               ((CommandSourceStack)c.getSource()).getServer(), from.toString(), to.toString()
            );
            msg((CommandSourceStack)c.getSource(), "§aVICE ownership transfer complete: §f" + from + " §7→ §f" + to);
            msg((CommandSourceStack)c.getSource(), report.toChatLine());
            return 1;
         }
      } catch (Exception e) {
         msg((CommandSourceStack)c.getSource(), "§cVICE ownership transfer failed: §f" + e.getMessage());
         return 0;
      }
   }

   private static int migratePlayerUuidCommand(CommandContext<CommandSourceStack> c) {
      String oldUuid = StringArgumentType.getString(c, "oldUuid");
      String newUuid = StringArgumentType.getString(c, "newUuid");

      try {
         VicePlayerMigrationService.MigrationReport report = VicePlayerMigrationService.migrate(((CommandSourceStack)c.getSource()).getServer(), oldUuid, newUuid);
         msg((CommandSourceStack)c.getSource(), report.toChatLine());
         msg(
            (CommandSourceStack)c.getSource(),
            "§eAlso copy/rename vanilla playerdata, stats, and advancements files if you need inventory/XP too. Restart the server after verifying the migration."
         );
         return 1;
      } catch (Exception e) {
         msg((CommandSourceStack)c.getSource(), "§cVICE player UUID migration failed: §f" + e.getMessage());
         return 0;
      }
   }

   private static String actor(CommandSourceStack source) {
      try {
         return source.getPlayerOrException().getUUID().toString();
      } catch (Exception e) {
         return "system";
      }
   }

   private static String n(String value) {
      return value != null && !value.isBlank() ? value : "-";
   }

   private static void msg(CommandSourceStack source, String message) {
      source.sendSuccess(() -> Component.literal(message), false);
   }

   private static void msg(ServerPlayer player, String message) {
      player.displayClientMessage(Component.literal(message), false);
   }
}
