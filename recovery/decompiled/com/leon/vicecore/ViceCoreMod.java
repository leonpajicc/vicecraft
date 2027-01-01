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
import net.minecraft.class_1747;
import net.minecraft.class_1792;
import net.minecraft.class_2168;
import net.minecraft.class_2170;
import net.minecraft.class_2186;
import net.minecraft.class_2248;
import net.minecraft.class_2378;
import net.minecraft.class_2561;
import net.minecraft.class_2960;
import net.minecraft.class_3222;
import net.minecraft.class_5321;
import net.minecraft.class_7923;
import net.minecraft.class_7924;
import net.minecraft.class_1792.class_1793;
import net.minecraft.class_4970.class_2251;

public class ViceCoreMod implements ModInitializer {
   public static final String MOD_ID = "vice-core";
   public static final String MOD_VERSION = "0.7.2-beta";
   public static final String API_VERSION = "0.7.2-beta";
   public static final class_1792 TERRITORY_WAND = new TerritoryWandItem(
      new class_1793().method_7889(1).method_63686(class_5321.method_29179(class_7924.field_41197, id("territory_wand")))
   );
   public static final class_2248 BORDER_MARKER = new BorderMarkerBlock(
      class_2251.method_9637().method_9632(0.6F).method_9631(state -> 10).method_63500(class_5321.method_29179(class_7924.field_41254, id("border_marker")))
   );

   public void onInitialize() {
      System.out.println("[VICE Core] Initializing VICE Core v0.7.2-beta");
      ViceAuthState.registerNetworking();
      class_2378.method_10230(class_7923.field_41175, id("border_marker"), BORDER_MARKER);
      class_2378.method_10230(
         class_7923.field_41178,
         id("border_marker"),
         new class_1747(BORDER_MARKER, new class_1793().method_63686(class_5321.method_29179(class_7924.field_41197, id("border_marker"))))
      );
      class_2378.method_10230(class_7923.field_41178, id("territory_wand"), TERRITORY_WAND);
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
         if (server.method_3780() % 1200 == 0) {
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
         VicePersonDirectory.INSTANCE.registerRealPlayer(handler.method_32311());
         ViceAuthState.INSTANCE.onJoin(handler.method_32311());
      });
      ServerPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, server) -> ViceAuthState.INSTANCE.onDisconnect(handler.method_32311()));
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

   public static class_2960 id(String path) {
      return class_2960.method_60655("vice-core", path);
   }

   private static void registerCommands(CommandDispatcher<class_2168> d) {
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247(
                                       "institution"
                                    )
                                    .then(
                                       ((LiteralArgumentBuilder)class_2170.method_9247("create").requires(ViceCoreMod::isAdmin))
                                          .then(
                                             class_2170.method_9244("type", StringArgumentType.word())
                                                .then(
                                                   class_2170.method_9244("name", StringArgumentType.greedyString())
                                                      .executes(
                                                         c -> {
                                                            class_3222 p = ((class_2168)c.getSource()).method_9207();
                                                            ViceCoreState.InstitutionType type = ViceCoreState.InstitutionType.valueOf(
                                                               StringArgumentType.getString(c, "type").toUpperCase()
                                                            );
                                                            ViceCoreState.Institution inst = ViceCoreState.INSTANCE
                                                               .createInstitution(type, StringArgumentType.getString(c, "name"), p.method_5667());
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
                                    class_2170.method_9247("info")
                                       .then(
                                          class_2170.method_9244("id", StringArgumentType.word())
                                             .suggests(ViceSuggestionApi::institutions)
                                             .executes(
                                                c -> {
                                                   ViceCoreState.Institution i = ViceCoreState.INSTANCE.institutions.get(StringArgumentType.getString(c, "id"));
                                                   msg(
                                                      (class_2168)c.getSource(),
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
                              .then(class_2170.method_9247("tree").then(class_2170.method_9244("id", StringArgumentType.word()).executes(c -> {
                                 StringBuilder out = new StringBuilder();
                                 ViceCoreState.INSTANCE.appendInstitutionTree(StringArgumentType.getString(c, "id"), out, 0);
                                 msg((class_2168)c.getSource(), out.length() == 0 ? "§cUnknown institution." : out.toString());
                                 return out.length() == 0 ? 0 : 1;
                              }))))
                           .then(
                              ((LiteralArgumentBuilder)class_2170.method_9247("rename").requires(ViceCoreMod::isAdmin))
                                 .then(
                                    class_2170.method_9244("id", StringArgumentType.word())
                                       .then(
                                          class_2170.method_9244("name", StringArgumentType.greedyString())
                                             .executes(
                                                c -> {
                                                   boolean ok = ViceCoreState.INSTANCE
                                                      .renameInstitution(
                                                         StringArgumentType.getString(c, "id"),
                                                         StringArgumentType.getString(c, "name"),
                                                         actor((class_2168)c.getSource())
                                                      );
                                                   msg((class_2168)c.getSource(), ok ? "§aInstitution renamed." : "§cUnknown institution.");
                                                   return ok ? 1 : 0;
                                                }
                                             )
                                       )
                                 )
                           ))
                        .then(
                           ((LiteralArgumentBuilder)class_2170.method_9247("set-parent").requires(ViceCoreMod::isAdmin))
                              .then(
                                 class_2170.method_9244("child", StringArgumentType.word())
                                    .then(
                                       class_2170.method_9244("parent", StringArgumentType.word())
                                          .executes(
                                             c -> {
                                                boolean ok = ViceCoreState.INSTANCE
                                                   .setInstitutionParent(
                                                      StringArgumentType.getString(c, "child"),
                                                      StringArgumentType.getString(c, "parent"),
                                                      actor((class_2168)c.getSource())
                                                   );
                                                msg((class_2168)c.getSource(), ok ? "§aParent set." : "§cUnknown institution or invalid parent.");
                                                return ok ? 1 : 0;
                                             }
                                          )
                                    )
                              )
                        ))
                     .then(class_2170.method_9247("list").executes(c -> {
                        for (ViceCoreState.Institution i : ViceCoreState.INSTANCE.institutions.values()) {
                           msg((class_2168)c.getSource(), "§e" + i.displayName + " §7" + i.type + " §8" + i.id);
                        }

                        return 1;
                     })))
                  .then(
                     ((LiteralArgumentBuilder)class_2170.method_9247("set-status").requires(ViceCoreMod::isAdmin))
                        .then(
                           class_2170.method_9244("id", StringArgumentType.word())
                              .then(
                                 class_2170.method_9244("status", StringArgumentType.word())
                                    .executes(
                                       c -> {
                                          boolean ok = ViceCoreState.INSTANCE
                                             .setInstitutionStatus(
                                                StringArgumentType.getString(c, "id"),
                                                ViceCoreState.InstitutionStatus.valueOf(StringArgumentType.getString(c, "status").toUpperCase()),
                                                actor((class_2168)c.getSource())
                                             );
                                          msg((class_2168)c.getSource(), ok ? "§aStatus set." : "§cUnknown institution.");
                                          return ok ? 1 : 0;
                                       }
                                    )
                              )
                        )
                  ))
               .then(
                  ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247("employee")
                              .then(
                                 ((LiteralArgumentBuilder)class_2170.method_9247("add").requires(ViceCoreMod::isAdmin))
                                    .then(
                                       class_2170.method_9244("institution", StringArgumentType.word())
                                          .suggests(ViceSuggestionApi::institutions)
                                          .then(
                                             class_2170.method_9244("player", StringArgumentType.word())
                                                .then(
                                                   class_2170.method_9244("tier", StringArgumentType.word())
                                                      .executes(
                                                         c -> {
                                                            class_3222 target = ((class_2168)c.getSource())
                                                               .method_9211()
                                                               .method_3760()
                                                               .method_14566(StringArgumentType.getString(c, "player"));
                                                            if (target == null) {
                                                               msg((class_2168)c.getSource(), "§cPlayer must be online for this command.");
                                                               return 0;
                                                            } else {
                                                               ViceCoreState.EmployeeTier tier = ViceCoreState.EmployeeTier.valueOf(
                                                                  StringArgumentType.getString(c, "tier").toUpperCase()
                                                               );
                                                               boolean ok = ViceCoreState.INSTANCE
                                                                  .addEmployee(
                                                                     StringArgumentType.getString(c, "institution"),
                                                                     target.method_5667(),
                                                                     tier,
                                                                     actor((class_2168)c.getSource())
                                                                  );
                                                               msg((class_2168)c.getSource(), ok ? "§aEmployee added." : "§cUnknown institution.");
                                                               return ok ? 1 : 0;
                                                            }
                                                         }
                                                      )
                                                )
                                          )
                                    )
                              ))
                           .then(
                              ((LiteralArgumentBuilder)class_2170.method_9247("remove").requires(ViceCoreMod::isAdmin))
                                 .then(
                                    class_2170.method_9244("institution", StringArgumentType.word())
                                       .suggests(ViceSuggestionApi::institutions)
                                       .then(
                                          class_2170.method_9244("player", StringArgumentType.word())
                                             .executes(
                                                c -> {
                                                   class_3222 target = ((class_2168)c.getSource())
                                                      .method_9211()
                                                      .method_3760()
                                                      .method_14566(StringArgumentType.getString(c, "player"));
                                                   if (target == null) {
                                                      msg((class_2168)c.getSource(), "§cPlayer must be online for this command.");
                                                      return 0;
                                                   } else {
                                                      boolean ok = ViceCoreState.INSTANCE
                                                         .removeEmployee(
                                                            StringArgumentType.getString(c, "institution"),
                                                            target.method_5667(),
                                                            actor((class_2168)c.getSource())
                                                         );
                                                      msg((class_2168)c.getSource(), ok ? "§aEmployee removed." : "§cNo membership found.");
                                                      return ok ? 1 : 0;
                                                   }
                                                }
                                             )
                                       )
                                 )
                           ))
                        .then(
                           ((LiteralArgumentBuilder)class_2170.method_9247("tier").requires(ViceCoreMod::isAdmin))
                              .then(
                                 class_2170.method_9244("institution", StringArgumentType.word())
                                    .suggests(ViceSuggestionApi::institutions)
                                    .then(
                                       class_2170.method_9244("player", StringArgumentType.word())
                                          .then(
                                             class_2170.method_9244("tier", StringArgumentType.word())
                                                .executes(
                                                   c -> {
                                                      class_3222 target = ((class_2168)c.getSource())
                                                         .method_9211()
                                                         .method_3760()
                                                         .method_14566(StringArgumentType.getString(c, "player"));
                                                      if (target == null) {
                                                         msg((class_2168)c.getSource(), "§cPlayer must be online for this command.");
                                                         return 0;
                                                      } else {
                                                         boolean ok = ViceCoreState.INSTANCE
                                                            .setEmployeeTier(
                                                               StringArgumentType.getString(c, "institution"),
                                                               target.method_5667(),
                                                               ViceCoreState.EmployeeTier.valueOf(StringArgumentType.getString(c, "tier").toUpperCase()),
                                                               actor((class_2168)c.getSource())
                                                            );
                                                         msg((class_2168)c.getSource(), ok ? "§aTier set." : "§cNo membership found.");
                                                         return ok ? 1 : 0;
                                                      }
                                                   }
                                                )
                                          )
                                    )
                              )
                        ))
                     .then(
                        class_2170.method_9247("list")
                           .then(
                              class_2170.method_9244("institution", StringArgumentType.word())
                                 .executes(
                                    c -> {
                                       for (ViceCoreState.Membership m : ViceCoreState.INSTANCE.memberships.values()) {
                                          if (m.institutionId.equals(StringArgumentType.getString(c, "institution"))) {
                                             msg(
                                                (class_2168)c.getSource(),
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
               ((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247("permission")
                        .then(
                           ((LiteralArgumentBuilder)class_2170.method_9247("grant").requires(ViceCoreMod::isAdmin))
                              .then(
                                 class_2170.method_9244("institution", StringArgumentType.word())
                                    .then(
                                       class_2170.method_9244("target", StringArgumentType.word())
                                          .then(
                                             class_2170.method_9244("permission", StringArgumentType.word())
                                                .executes(
                                                   c -> {
                                                      boolean ok = ViceCoreState.INSTANCE
                                                         .grantPermission(
                                                            StringArgumentType.getString(c, "institution"),
                                                            StringArgumentType.getString(c, "target"),
                                                            StringArgumentType.getString(c, "permission"),
                                                            actor((class_2168)c.getSource())
                                                         );
                                                      msg((class_2168)c.getSource(), ok ? "§aPermission granted." : "§cUnknown institution.");
                                                      return ok ? 1 : 0;
                                                   }
                                                )
                                          )
                                    )
                              )
                        ))
                     .then(
                        ((LiteralArgumentBuilder)class_2170.method_9247("revoke").requires(ViceCoreMod::isAdmin))
                           .then(
                              class_2170.method_9244("institution", StringArgumentType.word())
                                 .then(
                                    class_2170.method_9244("target", StringArgumentType.word())
                                       .then(
                                          class_2170.method_9244("permission", StringArgumentType.word())
                                             .executes(
                                                c -> {
                                                   boolean ok = ViceCoreState.INSTANCE
                                                      .revokePermission(
                                                         StringArgumentType.getString(c, "institution"),
                                                         StringArgumentType.getString(c, "target"),
                                                         StringArgumentType.getString(c, "permission"),
                                                         actor((class_2168)c.getSource())
                                                      );
                                                   msg((class_2168)c.getSource(), ok ? "§aPermission revoked." : "§cUnknown institution.");
                                                   return ok ? 1 : 0;
                                                }
                                             )
                                       )
                                 )
                           )
                     ))
                  .then(
                     class_2170.method_9247("check")
                        .then(
                           class_2170.method_9244("institution", StringArgumentType.word())
                              .suggests(ViceSuggestionApi::institutions)
                              .then(
                                 class_2170.method_9244("player", StringArgumentType.word())
                                    .then(
                                       class_2170.method_9244("permission", StringArgumentType.word())
                                          .executes(
                                             c -> {
                                                class_3222 target = ((class_2168)c.getSource())
                                                   .method_9211()
                                                   .method_3760()
                                                   .method_14566(StringArgumentType.getString(c, "player"));
                                                boolean ok = target != null
                                                   && ViceCoreState.INSTANCE
                                                      .can(
                                                         target.method_5667(),
                                                         StringArgumentType.getString(c, "permission"),
                                                         StringArgumentType.getString(c, "institution")
                                                      );
                                                msg((class_2168)c.getSource(), ok ? "§aAllowed." : "§cDenied.");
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
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247("jurisdiction")
                     .then(
                        ((LiteralArgumentBuilder)class_2170.method_9247("create").requires(ViceCoreMod::isAdmin))
                           .then(
                              class_2170.method_9244("name", StringArgumentType.word())
                                 .then(
                                    class_2170.method_9244("governingInstitution", StringArgumentType.word())
                                       .executes(
                                          c -> {
                                             ViceCoreState.Jurisdiction j = ViceCoreState.INSTANCE
                                                .createJurisdiction(
                                                   StringArgumentType.getString(c, "name"),
                                                   StringArgumentType.getString(c, "governingInstitution"),
                                                   actor((class_2168)c.getSource())
                                                );
                                             msg((class_2168)c.getSource(), j == null ? "§cUnknown governing institution." : "§aCreated jurisdiction §f" + j.id);
                                             return j == null ? 0 : 1;
                                          }
                                       )
                                 )
                           )
                     ))
                  .then(
                     ((LiteralArgumentBuilder)class_2170.method_9247("set-parent").requires(ViceCoreMod::isAdmin))
                        .then(
                           class_2170.method_9244("child", StringArgumentType.word())
                              .then(
                                 class_2170.method_9244("parent", StringArgumentType.word())
                                    .executes(
                                       c -> {
                                          boolean ok = ViceCoreState.INSTANCE
                                             .setJurisdictionParent(
                                                StringArgumentType.getString(c, "child"),
                                                StringArgumentType.getString(c, "parent"),
                                                actor((class_2168)c.getSource())
                                             );
                                          msg((class_2168)c.getSource(), ok ? "§aParent set." : "§cUnknown jurisdiction.");
                                          return ok ? 1 : 0;
                                       }
                                    )
                              )
                        )
                  ))
               .then(
                  class_2170.method_9247("info")
                     .then(
                        class_2170.method_9244("id", StringArgumentType.word())
                           .executes(
                              c -> {
                                 ViceCoreState.Jurisdiction j = ViceCoreState.INSTANCE.jurisdictions.get(StringArgumentType.getString(c, "id"));
                                 msg(
                                    (class_2168)c.getSource(),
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
            .then(class_2170.method_9247("list").executes(c -> {
               for (ViceCoreState.Jurisdiction j : ViceCoreState.INSTANCE.jurisdictions.values()) {
                  msg((class_2168)c.getSource(), "§e" + j.name + " §8" + j.id);
               }

               return 1;
            }))
      );
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247(
                                                                  "territory"
                                                               )
                                                               .then(
                                                                  class_2170.method_9247("create")
                                                                     .then(
                                                                        class_2170.method_9244("institution", StringArgumentType.word())
                                                                           .then(
                                                                              ((RequiredArgumentBuilder)class_2170.method_9244(
                                                                                       "name", StringArgumentType.string()
                                                                                    )
                                                                                    .executes(
                                                                                       c -> {
                                                                                          class_3222 p = ((class_2168)c.getSource()).method_9207();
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
                                                                                    class_2170.method_9244("purpose", StringArgumentType.word())
                                                                                       .executes(
                                                                                          c -> {
                                                                                             class_3222 p = ((class_2168)c.getSource()).method_9207();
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
                                                               ((LiteralArgumentBuilder)class_2170.method_9247("set-purpose").requires(ViceCoreMod::isAdmin))
                                                                  .then(
                                                                     class_2170.method_9244("territoryId", StringArgumentType.word())
                                                                        .then(
                                                                           class_2170.method_9244("purpose", StringArgumentType.word())
                                                                              .executes(
                                                                                 c -> {
                                                                                    boolean ok = ViceCoreState.INSTANCE
                                                                                       .setTerritoryPurpose(
                                                                                          StringArgumentType.getString(c, "territoryId"),
                                                                                          ViceCoreState.TerritoryPurpose.valueOf(
                                                                                             StringArgumentType.getString(c, "purpose").toUpperCase()
                                                                                          ),
                                                                                          actor((class_2168)c.getSource())
                                                                                       );
                                                                                    msg(
                                                                                       (class_2168)c.getSource(),
                                                                                       ok ? "§aTerritory purpose updated." : "§cUnknown territory."
                                                                                    );
                                                                                    return ok ? 1 : 0;
                                                                                 }
                                                                              )
                                                                        )
                                                                  )
                                                            ))
                                                         .then(
                                                            class_2170.method_9247("wand")
                                                               .then(
                                                                  class_2170.method_9244("territoryId", StringArgumentType.word())
                                                                     .suggests(ViceSuggestionApi::territories)
                                                                     .executes(
                                                                        c -> {
                                                                           boolean ok = ViceTerritoryService.giveMarkers(
                                                                              ((class_2168)c.getSource()).method_9207(),
                                                                              StringArgumentType.getString(c, "territoryId")
                                                                           );
                                                                           msg(
                                                                              (class_2168)c.getSource(),
                                                                              ok ? "§aBorder markers granted." : "§cNo editable draft for you."
                                                                           );
                                                                           return ok ? 1 : 0;
                                                                        }
                                                                     )
                                                               )
                                                         ))
                                                      .then(
                                                         class_2170.method_9247("confirm")
                                                            .then(
                                                               class_2170.method_9244("territoryId", StringArgumentType.word())
                                                                  .suggests(ViceSuggestionApi::territories)
                                                                  .executes(
                                                                     c -> {
                                                                        boolean ok = ViceTerritoryService.confirm(
                                                                           ((class_2168)c.getSource()).method_9207(),
                                                                           StringArgumentType.getString(c, "territoryId")
                                                                        );
                                                                        msg(
                                                                           (class_2168)c.getSource(),
                                                                           ok ? "§aTerritory confirmed." : "§cInvalid polygon or no editable draft."
                                                                        );
                                                                        return ok ? 1 : 0;
                                                                     }
                                                                  )
                                                            )
                                                      ))
                                                   .then(class_2170.method_9247("draft").then(class_2170.method_9247("info").executes(c -> {
                                                      msg((class_2168)c.getSource(), ViceTerritoryService.draftInfo(((class_2168)c.getSource()).method_9207()));
                                                      return 1;
                                                   }))))
                                                .then(class_2170.method_9247("validate").executes(c -> {
                                                   msg((class_2168)c.getSource(), ViceTerritoryService.validateDraft(((class_2168)c.getSource()).method_9207()));
                                                   return 1;
                                                })))
                                             .then(class_2170.method_9247("close").executes(c -> {
                                                boolean ok = ViceTerritoryService.closeDraft(((class_2168)c.getSource()).method_9207());
                                                if (!ok) {
                                                   msg(
                                                      (class_2168)c.getSource(), "§cTerritory draft cannot be closed yet. Use /territory validate for details."
                                                   );
                                                }

                                                return ok ? 1 : 0;
                                             })))
                                          .then(
                                             class_2170.method_9247("cancel")
                                                .then(
                                                   class_2170.method_9244("territoryId", StringArgumentType.word())
                                                      .suggests(ViceSuggestionApi::territories)
                                                      .executes(c -> {
                                                         boolean ok = ViceTerritoryService.cancel(
                                                            ((class_2168)c.getSource()).method_9207(), StringArgumentType.getString(c, "territoryId")
                                                         );
                                                         msg((class_2168)c.getSource(), ok ? "§aTerritory draft cancelled." : "§cNo editable draft.");
                                                         return ok ? 1 : 0;
                                                      })
                                                )
                                          ))
                                       .then(
                                          class_2170.method_9247("info")
                                             .then(
                                                class_2170.method_9244("territoryId", StringArgumentType.word())
                                                   .suggests(ViceSuggestionApi::territories)
                                                   .executes(
                                                      c -> {
                                                         ViceCoreState.Territory t = ViceCoreState.INSTANCE
                                                            .territories
                                                            .get(StringArgumentType.getString(c, "territoryId"));
                                                         msg(
                                                            (class_2168)c.getSource(),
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
                                       class_2170.method_9247("list")
                                          .then(
                                             class_2170.method_9244("institution", StringArgumentType.word())
                                                .suggests(ViceSuggestionApi::institutions)
                                                .executes(c -> {
                                                   for (ViceCoreState.Territory t : ViceCoreState.INSTANCE.territories.values()) {
                                                      if (StringArgumentType.getString(c, "institution").equals(t.ownerInstitutionId)) {
                                                         msg((class_2168)c.getSource(), "§e" + t.name + " §7" + t.status + " §8" + t.id);
                                                      }
                                                   }

                                                   return 1;
                                                })
                                          )
                                    ))
                                 .then(
                                    class_2170.method_9247("contains")
                                       .then(
                                          class_2170.method_9244("x", IntegerArgumentType.integer())
                                             .then(
                                                class_2170.method_9244("z", IntegerArgumentType.integer())
                                                   .executes(
                                                      c -> {
                                                         ViceCoreState.Territory t = ViceCoreState.INSTANCE
                                                            .get2DTerritoryAt(IntegerArgumentType.getInteger(c, "x"), IntegerArgumentType.getInteger(c, "z"));
                                                         msg((class_2168)c.getSource(), t == null ? "§7No territory." : "§aInside §f" + t.name + " §8" + t.id);
                                                         return t == null ? 0 : 1;
                                                      }
                                                   )
                                             )
                                       )
                                 ))
                              .then(
                                 ((LiteralArgumentBuilder)class_2170.method_9247("delete").requires(ViceCoreMod::isAdmin))
                                    .then(
                                       class_2170.method_9244("territoryId", StringArgumentType.word())
                                          .suggests(ViceSuggestionApi::territories)
                                          .executes(c -> {
                                             boolean ok = ViceCoreState.INSTANCE
                                                .deleteTerritory(StringArgumentType.getString(c, "territoryId"), actor((class_2168)c.getSource()));
                                             msg((class_2168)c.getSource(), ok ? "§aTerritory deleted." : "§cUnknown territory.");
                                             return ok ? 1 : 0;
                                          })
                                    )
                              ))
                           .then(
                              class_2170.method_9247("add-area")
                                 .then(
                                    class_2170.method_9244("territoryId", StringArgumentType.word())
                                       .executes(
                                          c -> changeDraft(
                                             ((class_2168)c.getSource()).method_9207(),
                                             StringArgumentType.getString(c, "territoryId"),
                                             ViceCoreState.TerritoryChangeType.ADD_AREA
                                          )
                                       )
                                 )
                           ))
                        .then(
                           class_2170.method_9247("remove-area")
                              .then(
                                 class_2170.method_9244("territoryId", StringArgumentType.word())
                                    .executes(
                                       c -> changeDraft(
                                          ((class_2168)c.getSource()).method_9207(),
                                          StringArgumentType.getString(c, "territoryId"),
                                          ViceCoreState.TerritoryChangeType.REMOVE_AREA
                                       )
                                    )
                              )
                        ))
                     .then(
                        class_2170.method_9247("replace-border")
                           .then(
                              class_2170.method_9244("territoryId", StringArgumentType.word())
                                 .executes(
                                    c -> changeDraft(
                                       ((class_2168)c.getSource()).method_9207(),
                                       StringArgumentType.getString(c, "territoryId"),
                                       ViceCoreState.TerritoryChangeType.REPLACE_BORDER
                                    )
                                 )
                           )
                     ))
                  .then(
                     class_2170.method_9247("confirm-change")
                        .then(class_2170.method_9244("territoryId", StringArgumentType.word()).suggests(ViceSuggestionApi::territories).executes(c -> {
                           boolean ok = ViceTerritoryService.confirmChange(
                              ((class_2168)c.getSource()).method_9207(), StringArgumentType.getString(c, "territoryId")
                           );
                           msg((class_2168)c.getSource(), ok ? "§aTerritory change confirmed." : "§cInvalid change draft.");
                           return ok ? 1 : 0;
                        }))
                  ))
               .then(
                  class_2170.method_9247("cancel-change")
                     .then(class_2170.method_9244("territoryId", StringArgumentType.word()).suggests(ViceSuggestionApi::territories).executes(c -> {
                        boolean ok = ViceTerritoryService.cancel(((class_2168)c.getSource()).method_9207(), StringArgumentType.getString(c, "territoryId"));
                        msg((class_2168)c.getSource(), ok ? "§aTerritory change cancelled." : "§cNo editable change draft.");
                        return ok ? 1 : 0;
                     }))
               ))
            .then(
               class_2170.method_9247("history")
                  .then(class_2170.method_9244("territoryId", StringArgumentType.word()).suggests(ViceSuggestionApi::territories).executes(c -> {
                     ViceCoreState.Territory t = ViceCoreState.INSTANCE.territories.get(StringArgumentType.getString(c, "territoryId"));
                     if (t == null) {
                        msg((class_2168)c.getSource(), "§cUnknown territory.");
                        return 0;
                     }

                     for (ViceCoreState.TerritoryHistory h : t.history) {
                        msg((class_2168)c.getSource(), "§e" + h.timestamp + " §7" + h.changeType + " §f" + h.points.size() + " points");
                     }

                     return 1;
                  }))
            )
      );
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247("document")
                  .then(
                     class_2170.method_9247("info")
                        .then(class_2170.method_9244("id", StringArgumentType.word()).suggests(ViceSuggestionApi::documents).executes(c -> {
                           ViceCoreState.DocumentRecord doc = ViceCoreState.INSTANCE.documents.get(StringArgumentType.getString(c, "id"));
                           msg(
                              (class_2168)c.getSource(),
                              doc == null ? "§cUnknown document." : "§b" + doc.title + " §8(" + doc.id + ") §7" + doc.type + " " + doc.status
                           );
                           return doc == null ? 0 : 1;
                        }))
                  ))
               .then(class_2170.method_9247("list").then(class_2170.method_9244("institution", StringArgumentType.word()).executes(c -> {
                  for (ViceCoreState.DocumentRecord doc : ViceCoreState.INSTANCE.documents.values()) {
                     if (StringArgumentType.getString(c, "institution").equals(doc.issuerInstitutionId)) {
                        msg((class_2168)c.getSource(), "§e" + doc.id + " §f" + doc.title + " §7" + doc.status);
                     }
                  }

                  return 1;
               }))))
            .then(
               ((LiteralArgumentBuilder)class_2170.method_9247("set-status").requires(ViceCoreMod::isAdmin))
                  .then(
                     class_2170.method_9244("id", StringArgumentType.word())
                        .then(
                           class_2170.method_9244("status", StringArgumentType.word())
                              .executes(
                                 c -> {
                                    boolean ok = ViceCoreState.INSTANCE
                                       .setDocumentStatus(
                                          StringArgumentType.getString(c, "id"),
                                          ViceCoreState.DocumentStatus.valueOf(StringArgumentType.getString(c, "status").toUpperCase()),
                                          actor((class_2168)c.getSource())
                                       );
                                    msg((class_2168)c.getSource(), ok ? "§aDocument status set." : "§cUnknown document.");
                                    return ok ? 1 : 0;
                                 }
                              )
                        )
                  )
            )
      );
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247(
                                                         "core"
                                                      )
                                                      .then(
                                                         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247("audit")
                                                                  .then(class_2170.method_9247("recent").executes(c -> {
                                                                     ViceCoreState.INSTANCE
                                                                        .recentAudit()
                                                                        .forEach(a -> msg((class_2168)c.getSource(), a.toLine()));
                                                                     return 1;
                                                                  })))
                                                               .then(
                                                                  class_2170.method_9247("entity")
                                                                     .then(
                                                                        class_2170.method_9244("id", StringArgumentType.word())
                                                                           .executes(
                                                                              c -> {
                                                                                 ViceCoreState.INSTANCE
                                                                                    .auditForEntity(StringArgumentType.getString(c, "id"))
                                                                                    .forEach(a -> msg((class_2168)c.getSource(), a.toLine()));
                                                                                 return 1;
                                                                              }
                                                                           )
                                                                     )
                                                               ))
                                                            .then(
                                                               class_2170.method_9247("player")
                                                                  .then(class_2170.method_9244("player", StringArgumentType.word()).executes(c -> {
                                                                     String name = StringArgumentType.getString(c, "player");
                                                                     class_3222 p = ((class_2168)c.getSource()).method_9211().method_3760().method_14566(name);
                                                                     if (p != null) {
                                                                        ViceCoreState.INSTANCE
                                                                           .auditForActor(p.method_5667().toString())
                                                                           .forEach(a -> msg((class_2168)c.getSource(), a.toLine()));
                                                                     }

                                                                     return 1;
                                                                  }))
                                                            )
                                                      ))
                                                   .then(
                                                      class_2170.method_9247("integrations")
                                                         .executes(
                                                            c -> {
                                                               ViceCoreState.INSTANCE
                                                                  .integrationRegistry
                                                                  .providers
                                                                  .values()
                                                                  .forEach(
                                                                     pr -> msg(
                                                                        (class_2168)c.getSource(), "§e" + pr.kind + " §f" + pr.modId + " §7" + pr.version
                                                                     )
                                                                  );
                                                               return 1;
                                                            }
                                                         )
                                                   ))
                                                .then(class_2170.method_9247("version").executes(c -> {
                                                   msg((class_2168)c.getSource(), "§bVICE Core §f0.7.2-beta §7API §f0.7.2-beta");
                                                   return 1;
                                                })))
                                             .then(
                                                ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247(
                                                                     "resolve"
                                                                  )
                                                                  .then(
                                                                     class_2170.method_9244("query", StringArgumentType.greedyString())
                                                                        .suggests(ViceSuggestionApi::allRefs)
                                                                        .executes(c -> {
                                                                           ViceDisplayApi.DisplayRef ref = ViceDisplayApi.resolveAuto(
                                                                              StringArgumentType.getString(c, "query")
                                                                           );
                                                                           msg((class_2168)c.getSource(), ref.toChatLine(true));
                                                                           return ref.found() ? 1 : 0;
                                                                        })
                                                                  ))
                                                               .then(
                                                                  class_2170.method_9247("institution")
                                                                     .then(
                                                                        class_2170.method_9244("id", StringArgumentType.word())
                                                                           .suggests(ViceSuggestionApi::institutions)
                                                                           .executes(c -> {
                                                                              ViceDisplayApi.DisplayRef r = ViceDisplayApi.resolve(
                                                                                 "institution", StringArgumentType.getString(c, "id")
                                                                              );
                                                                              msg((class_2168)c.getSource(), r.toChatLine(true));
                                                                              return r.found() ? 1 : 0;
                                                                           })
                                                                     )
                                                               ))
                                                            .then(
                                                               class_2170.method_9247("jurisdiction")
                                                                  .then(
                                                                     class_2170.method_9244("ref", StringArgumentType.word())
                                                                        .suggests(ViceSuggestionApi::jurisdictions)
                                                                        .executes(c -> {
                                                                           ViceDisplayApi.DisplayRef r = ViceDisplayApi.resolve(
                                                                              "jurisdiction", StringArgumentType.getString(c, "ref")
                                                                           );
                                                                           msg((class_2168)c.getSource(), r.toChatLine(true));
                                                                           return r.found() ? 1 : 0;
                                                                        })
                                                                  )
                                                            ))
                                                         .then(
                                                            class_2170.method_9247("company")
                                                               .then(
                                                                  class_2170.method_9244("ref", StringArgumentType.word())
                                                                     .suggests(ViceSuggestionApi::companies)
                                                                     .executes(c -> {
                                                                        ViceDisplayApi.DisplayRef r = ViceDisplayApi.resolve(
                                                                           "company", StringArgumentType.getString(c, "ref")
                                                                        );
                                                                        msg((class_2168)c.getSource(), r.toChatLine(true));
                                                                        return r.found() ? 1 : 0;
                                                                     })
                                                               )
                                                         ))
                                                      .then(
                                                         class_2170.method_9247("account")
                                                            .then(
                                                               class_2170.method_9244("number", StringArgumentType.word())
                                                                  .suggests(ViceSuggestionApi::accounts)
                                                                  .executes(c -> {
                                                                     ViceDisplayApi.DisplayRef r = ViceDisplayApi.resolve(
                                                                        "account", StringArgumentType.getString(c, "number")
                                                                     );
                                                                     msg((class_2168)c.getSource(), r.toChatLine(true));
                                                                     return r.found() ? 1 : 0;
                                                                  })
                                                            )
                                                      ))
                                                   .then(
                                                      class_2170.method_9247("stock")
                                                         .then(
                                                            class_2170.method_9244("ticker", StringArgumentType.word())
                                                               .suggests(ViceSuggestionApi::stockTickers)
                                                               .executes(c -> {
                                                                  ViceDisplayApi.DisplayRef r = ViceDisplayApi.resolve(
                                                                     "stock", StringArgumentType.getString(c, "ticker")
                                                                  );
                                                                  msg((class_2168)c.getSource(), r.toChatLine(true));
                                                                  return r.found() ? 1 : 0;
                                                               })
                                                         )
                                                   )
                                             ))
                                          .then(class_2170.method_9247("doctor").then(class_2170.method_9247("ux").executes(c -> {
                                             for (String line : ViceDisplayApi.doctorUx()) {
                                                msg((class_2168)c.getSource(), line);
                                             }

                                             return 1;
                                          }))))
                                       .then(class_2170.method_9247("doctor").executes(c -> {
                                          ViceCoreState.INSTANCE.doctor().forEach(line -> msg((class_2168)c.getSource(), line));
                                          return 1;
                                       })))
                                    .then(((LiteralArgumentBuilder)class_2170.method_9247("migrate").requires(ViceCoreMod::isAdmin)).executes(c -> {
                                       int count = ViceCoreState.INSTANCE.runAdditiveMigration(actor((class_2168)c.getSource()));
                                       msg((class_2168)c.getSource(), "§aMigration completed. Imported/verified §f" + count + " §aentities.");
                                       return 1;
                                    })))
                                 .then(((LiteralArgumentBuilder)class_2170.method_9247("save-now").requires(ViceCoreMod::isAdmin)).executes(c -> {
                                    ViceCoreState.INSTANCE.flushNow();
                                    msg((class_2168)c.getSource(), "§aVICE Core saved.");
                                    return 1;
                                 })))
                              .then(
                                 ((LiteralArgumentBuilder)class_2170.method_9247("migrate-player").requires(ViceCoreMod::isAdmin))
                                    .then(
                                       class_2170.method_9244("oldUuid", StringArgumentType.word())
                                          .then(class_2170.method_9244("newUuid", StringArgumentType.word()).executes(ViceCoreMod::migratePlayerUuidCommand))
                                    )
                              ))
                           .then(
                              class_2170.method_9247("transfer-player-ownership")
                                 .then(
                                    class_2170.method_9244("fromUuid", StringArgumentType.word())
                                       .suggests(ViceSuggestionApi::persons)
                                       .then(
                                          class_2170.method_9244("toUuid", StringArgumentType.word())
                                             .suggests(ViceSuggestionApi::persons)
                                             .executes(ViceCoreMod::transferPlayerOwnershipCommand)
                                       )
                                 )
                           ))
                        .then(
                           class_2170.method_9247("transfer")
                              .then(
                                 class_2170.method_9244("type", StringArgumentType.word())
                                    .suggests(ViceSuggestionApi::ownershipTypes)
                                    .then(
                                       class_2170.method_9244("id", StringArgumentType.word())
                                          .suggests(ViceSuggestionApi::ownershipObjectIds)
                                          .then(
                                             class_2170.method_9244("toPlayer", StringArgumentType.word())
                                                .suggests(ViceSuggestionApi::persons)
                                                .executes(ViceCoreMod::transferSpecificOwnershipCommand)
                                          )
                                    )
                              )
                        ))
                     .then(
                        class_2170.method_9247("ownership")
                           .then(
                              class_2170.method_9247("transfer")
                                 .then(
                                    class_2170.method_9244("type", StringArgumentType.word())
                                       .suggests(ViceSuggestionApi::ownershipTypes)
                                       .then(
                                          class_2170.method_9244("id", StringArgumentType.word())
                                             .suggests(ViceSuggestionApi::ownershipObjectIds)
                                             .then(
                                                class_2170.method_9244("toPlayer", StringArgumentType.word())
                                                   .suggests(ViceSuggestionApi::persons)
                                                   .executes(ViceCoreMod::transferSpecificOwnershipCommand)
                                             )
                                       )
                                 )
                           )
                     ))
                  .then(
                     class_2170.method_9247("ownership")
                        .then(
                           class_2170.method_9247("transfer-all-from-player")
                              .then(
                                 class_2170.method_9244("fromUuid", StringArgumentType.word())
                                    .suggests(ViceSuggestionApi::persons)
                                    .then(
                                       class_2170.method_9244("toUuid", StringArgumentType.word())
                                          .suggests(ViceSuggestionApi::persons)
                                          .executes(ViceCoreMod::transferPlayerOwnershipCommand)
                                    )
                              )
                        )
                  ))
               .then(
                  class_2170.method_9247("player")
                     .then(
                        ((LiteralArgumentBuilder)class_2170.method_9247("migrate").requires(ViceCoreMod::isAdmin))
                           .then(
                              class_2170.method_9244("oldUuid", StringArgumentType.word())
                                 .then(class_2170.method_9244("newUuid", StringArgumentType.word()).executes(ViceCoreMod::migratePlayerUuidCommand))
                           )
                     )
               ))
            .then(
               ((LiteralArgumentBuilder)class_2170.method_9247("permission")
                     .then(
                        class_2170.method_9247("explain")
                           .then(
                              class_2170.method_9244("player", StringArgumentType.word())
                                 .then(
                                    class_2170.method_9244("permission", StringArgumentType.word())
                                       .then(
                                          class_2170.method_9244("scopeType", StringArgumentType.word())
                                             .then(
                                                class_2170.method_9244("scopeId", StringArgumentType.word())
                                                   .executes(
                                                      c -> {
                                                         class_3222 target = ((class_2168)c.getSource())
                                                            .method_9211()
                                                            .method_3760()
                                                            .method_14566(StringArgumentType.getString(c, "player"));
                                                         if (target == null) {
                                                            msg((class_2168)c.getSource(), "§cPlayer must be online.");
                                                            return 0;
                                                         } else {
                                                            ViceCoreState.ScopeType scope = ViceCoreState.ScopeType.valueOf(
                                                               StringArgumentType.getString(c, "scopeType").toUpperCase()
                                                            );
                                                            msg(
                                                               (class_2168)c.getSource(),
                                                               ViceCoreState.INSTANCE
                                                                  .explain(
                                                                     target.method_5667(),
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
                     ((LiteralArgumentBuilder)class_2170.method_9247("debug")
                           .then(class_2170.method_9247("entity").then(class_2170.method_9244("id", StringArgumentType.word()).executes(c -> {
                              msg((class_2168)c.getSource(), ViceCoreState.INSTANCE.debugEntity(StringArgumentType.getString(c, "id")));
                              return 1;
                           }))))
                        .then(class_2170.method_9247("storage").executes(c -> {
                           msg((class_2168)c.getSource(), ViceCoreState.INSTANCE.debugStorage());
                           return 1;
                        }))
                  )
            )
      );
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247(
                                                                                             "vice"
                                                                                          )
                                                                                          .then(class_2170.method_9247("version").executes(c -> {
                                                                                             msg(
                                                                                                (class_2168)c.getSource(),
                                                                                                "§bVICE Core §f0.7.2-beta §7API §f0.7.2-beta"
                                                                                             );
                                                                                             return 1;
                                                                                          })))
                                                                                       .then(
                                                                                          ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247(
                                                                                                               "resolve"
                                                                                                            )
                                                                                                            .then(
                                                                                                               class_2170.method_9244(
                                                                                                                     "query", StringArgumentType.greedyString()
                                                                                                                  )
                                                                                                                  .suggests(ViceSuggestionApi::allRefs)
                                                                                                                  .executes(c -> {
                                                                                                                     ViceDisplayApi.DisplayRef ref = ViceDisplayApi.resolveAuto(
                                                                                                                        StringArgumentType.getString(c, "query")
                                                                                                                     );
                                                                                                                     msg(
                                                                                                                        (class_2168)c.getSource(),
                                                                                                                        ref.toChatLine(true)
                                                                                                                     );
                                                                                                                     return ref.found() ? 1 : 0;
                                                                                                                  })
                                                                                                            ))
                                                                                                         .then(
                                                                                                            class_2170.method_9247("institution")
                                                                                                               .then(
                                                                                                                  class_2170.method_9244(
                                                                                                                        "id", StringArgumentType.word()
                                                                                                                     )
                                                                                                                     .suggests(ViceSuggestionApi::institutions)
                                                                                                                     .executes(c -> {
                                                                                                                        ViceDisplayApi.DisplayRef r = ViceDisplayApi.resolve(
                                                                                                                           "institution",
                                                                                                                           StringArgumentType.getString(c, "id")
                                                                                                                        );
                                                                                                                        msg(
                                                                                                                           (class_2168)c.getSource(),
                                                                                                                           r.toChatLine(true)
                                                                                                                        );
                                                                                                                        return r.found() ? 1 : 0;
                                                                                                                     })
                                                                                                               )
                                                                                                         ))
                                                                                                      .then(
                                                                                                         class_2170.method_9247("jurisdiction")
                                                                                                            .then(
                                                                                                               class_2170.method_9244(
                                                                                                                     "ref", StringArgumentType.word()
                                                                                                                  )
                                                                                                                  .suggests(ViceSuggestionApi::jurisdictions)
                                                                                                                  .executes(c -> {
                                                                                                                     ViceDisplayApi.DisplayRef r = ViceDisplayApi.resolve(
                                                                                                                        "jurisdiction",
                                                                                                                        StringArgumentType.getString(c, "ref")
                                                                                                                     );
                                                                                                                     msg(
                                                                                                                        (class_2168)c.getSource(),
                                                                                                                        r.toChatLine(true)
                                                                                                                     );
                                                                                                                     return r.found() ? 1 : 0;
                                                                                                                  })
                                                                                                            )
                                                                                                      ))
                                                                                                   .then(
                                                                                                      class_2170.method_9247("company")
                                                                                                         .then(
                                                                                                            class_2170.method_9244(
                                                                                                                  "ref", StringArgumentType.word()
                                                                                                               )
                                                                                                               .suggests(ViceSuggestionApi::companies)
                                                                                                               .executes(c -> {
                                                                                                                  ViceDisplayApi.DisplayRef r = ViceDisplayApi.resolve(
                                                                                                                     "company",
                                                                                                                     StringArgumentType.getString(c, "ref")
                                                                                                                  );
                                                                                                                  msg(
                                                                                                                     (class_2168)c.getSource(),
                                                                                                                     r.toChatLine(true)
                                                                                                                  );
                                                                                                                  return r.found() ? 1 : 0;
                                                                                                               })
                                                                                                         )
                                                                                                   ))
                                                                                                .then(
                                                                                                   class_2170.method_9247("account")
                                                                                                      .then(
                                                                                                         class_2170.method_9244(
                                                                                                               "number", StringArgumentType.word()
                                                                                                            )
                                                                                                            .suggests(ViceSuggestionApi::accounts)
                                                                                                            .executes(c -> {
                                                                                                               ViceDisplayApi.DisplayRef r = ViceDisplayApi.resolve(
                                                                                                                  "account",
                                                                                                                  StringArgumentType.getString(c, "number")
                                                                                                               );
                                                                                                               msg(
                                                                                                                  (class_2168)c.getSource(), r.toChatLine(true)
                                                                                                               );
                                                                                                               return r.found() ? 1 : 0;
                                                                                                            })
                                                                                                      )
                                                                                                ))
                                                                                             .then(
                                                                                                class_2170.method_9247("stock")
                                                                                                   .then(
                                                                                                      class_2170.method_9244(
                                                                                                            "ticker", StringArgumentType.word()
                                                                                                         )
                                                                                                         .suggests(ViceSuggestionApi::stockTickers)
                                                                                                         .executes(c -> {
                                                                                                            ViceDisplayApi.DisplayRef r = ViceDisplayApi.resolve(
                                                                                                               "stock",
                                                                                                               StringArgumentType.getString(c, "ticker")
                                                                                                            );
                                                                                                            msg((class_2168)c.getSource(), r.toChatLine(true));
                                                                                                            return r.found() ? 1 : 0;
                                                                                                         })
                                                                                                   )
                                                                                             )
                                                                                       ))
                                                                                    .then(
                                                                                       class_2170.method_9247("doctor")
                                                                                          .then(class_2170.method_9247("ux").executes(c -> {
                                                                                             for (String line : ViceDisplayApi.doctorUx()) {
                                                                                                msg((class_2168)c.getSource(), line);
                                                                                             }

                                                                                             return 1;
                                                                                          }))
                                                                                    ))
                                                                                 .then(
                                                                                    class_2170.method_9247("entity")
                                                                                       .then(
                                                                                          class_2170.method_9247("search")
                                                                                             .then(
                                                                                                class_2170.method_9244(
                                                                                                      "query", StringArgumentType.greedyString()
                                                                                                   )
                                                                                                   .executes(
                                                                                                      c -> {
                                                                                                         ViceCoreState.INSTANCE
                                                                                                            .search(StringArgumentType.getString(c, "query"))
                                                                                                            .forEach(
                                                                                                               line -> msg((class_2168)c.getSource(), line)
                                                                                                            );
                                                                                                         return 1;
                                                                                                      }
                                                                                                   )
                                                                                             )
                                                                                       )
                                                                                 ))
                                                                              .then(
                                                                                 ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247(
                                                                                                               "state"
                                                                                                            )
                                                                                                            .then(
                                                                                                               ((LiteralArgumentBuilder)class_2170.method_9247(
                                                                                                                        "create"
                                                                                                                     )
                                                                                                                     .requires(ViceCoreMod::isAdmin))
                                                                                                                  .then(
                                                                                                                     class_2170.method_9244(
                                                                                                                           "code", StringArgumentType.word()
                                                                                                                        )
                                                                                                                        .then(
                                                                                                                           ((RequiredArgumentBuilder)class_2170.method_9244(
                                                                                                                                    "displayName",
                                                                                                                                    StringArgumentType.string()
                                                                                                                                 )
                                                                                                                                 .executes(
                                                                                                                                    c -> createState(c, null)
                                                                                                                                 ))
                                                                                                                              .then(
                                                                                                                                 class_2170.method_9244(
                                                                                                                                       "head",
                                                                                                                                       class_2186.method_9305()
                                                                                                                                    )
                                                                                                                                    .executes(
                                                                                                                                       c -> createState(
                                                                                                                                          c,
                                                                                                                                          class_2186.method_9315(
                                                                                                                                             c, "head"
                                                                                                                                          )
                                                                                                                                       )
                                                                                                                                    )
                                                                                                                              )
                                                                                                                        )
                                                                                                                  )
                                                                                                            ))
                                                                                                         .then(
                                                                                                            class_2170.method_9247("sub")
                                                                                                               .then(
                                                                                                                  class_2170.method_9244(
                                                                                                                        "kind", StringArgumentType.word()
                                                                                                                     )
                                                                                                                     .suggests(
                                                                                                                        ViceCoreMod::suggestSubdivisionKinds
                                                                                                                     )
                                                                                                                     .then(
                                                                                                                        class_2170.method_9244(
                                                                                                                              "parent",
                                                                                                                              StringArgumentType.word()
                                                                                                                           )
                                                                                                                           .suggests(
                                                                                                                              ViceCoreMod::suggestJurisdictionRefs
                                                                                                                           )
                                                                                                                           .then(
                                                                                                                              class_2170.method_9244(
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
                                                                                                         class_2170.method_9247("region")
                                                                                                            .then(
                                                                                                               class_2170.method_9244(
                                                                                                                     "parent", StringArgumentType.word()
                                                                                                                  )
                                                                                                                  .suggests(
                                                                                                                     ViceCoreMod::suggestJurisdictionRefs
                                                                                                                  )
                                                                                                                  .then(
                                                                                                                     class_2170.method_9244(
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
                                                                                                      class_2170.method_9247("city")
                                                                                                         .then(
                                                                                                            class_2170.method_9244(
                                                                                                                  "parent", StringArgumentType.word()
                                                                                                               )
                                                                                                               .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                                               .then(
                                                                                                                  class_2170.method_9244(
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
                                                                                                   class_2170.method_9247("municipality")
                                                                                                      .then(
                                                                                                         class_2170.method_9244(
                                                                                                               "parent", StringArgumentType.word()
                                                                                                            )
                                                                                                            .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                                            .then(
                                                                                                               class_2170.method_9244(
                                                                                                                     "displayName", StringArgumentType.string()
                                                                                                                  )
                                                                                                                  .executes(
                                                                                                                     c -> createSubdivision(c, "municipality")
                                                                                                                  )
                                                                                                            )
                                                                                                      )
                                                                                                ))
                                                                                             .then(
                                                                                                class_2170.method_9247("territory")
                                                                                                   .then(
                                                                                                      class_2170.method_9247("assign")
                                                                                                         .then(
                                                                                                            class_2170.method_9244(
                                                                                                                  "jurisdiction", StringArgumentType.word()
                                                                                                               )
                                                                                                               .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                                               .then(
                                                                                                                  class_2170.method_9244(
                                                                                                                        "territoryId",
                                                                                                                        StringArgumentType.word()
                                                                                                                     )
                                                                                                                     .executes(c -> assignTerritory(c))
                                                                                                               )
                                                                                                         )
                                                                                                   )
                                                                                             ))
                                                                                          .then(
                                                                                             class_2170.method_9247("vat")
                                                                                                .then(
                                                                                                   ((LiteralArgumentBuilder)class_2170.method_9247("set")
                                                                                                         .requires(ViceCoreMod::isAdmin))
                                                                                                      .then(
                                                                                                         class_2170.method_9244(
                                                                                                               "jurisdiction", StringArgumentType.word()
                                                                                                            )
                                                                                                            .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                                            .then(
                                                                                                               class_2170.method_9244(
                                                                                                                     "rate",
                                                                                                                     DoubleArgumentType.doubleArg(0.0, 100.0)
                                                                                                                  )
                                                                                                                  .executes(c -> setVat(c))
                                                                                                            )
                                                                                                      )
                                                                                                )
                                                                                          ))
                                                                                       .then(
                                                                                          ((LiteralArgumentBuilder)class_2170.method_9247("treasury")
                                                                                                .then(
                                                                                                   ((LiteralArgumentBuilder)class_2170.method_9247("set")
                                                                                                         .requires(ViceCoreMod::isAdmin))
                                                                                                      .then(
                                                                                                         class_2170.method_9244(
                                                                                                               "jurisdiction", StringArgumentType.word()
                                                                                                            )
                                                                                                            .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                                            .then(
                                                                                                               class_2170.method_9244(
                                                                                                                     "account", StringArgumentType.word()
                                                                                                                  )
                                                                                                                  .executes(c -> setTreasury(c))
                                                                                                            )
                                                                                                      )
                                                                                                ))
                                                                                             .then(
                                                                                                class_2170.method_9247("info")
                                                                                                   .then(
                                                                                                      class_2170.method_9244(
                                                                                                            "jurisdiction", StringArgumentType.word()
                                                                                                         )
                                                                                                         .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                                         .executes(c -> showTreasury(c))
                                                                                                   )
                                                                                             )
                                                                                       ))
                                                                                    .then(class_2170.method_9247("list").executes(c -> {
                                                                                       listStates((class_2168)c.getSource());
                                                                                       return 1;
                                                                                    }))
                                                                              ))
                                                                           .then(
                                                                              ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247(
                                                                                                   "country"
                                                                                                )
                                                                                                .then(
                                                                                                   ((LiteralArgumentBuilder)class_2170.method_9247("create")
                                                                                                         .requires(ViceCoreMod::isAdmin))
                                                                                                      .then(
                                                                                                         class_2170.method_9244(
                                                                                                               "code", StringArgumentType.word()
                                                                                                            )
                                                                                                            .then(
                                                                                                               ((RequiredArgumentBuilder)class_2170.method_9244(
                                                                                                                        "displayName",
                                                                                                                        StringArgumentType.string()
                                                                                                                     )
                                                                                                                     .executes(c -> createState(c, null)))
                                                                                                                  .then(
                                                                                                                     class_2170.method_9244(
                                                                                                                           "head", class_2186.method_9305()
                                                                                                                        )
                                                                                                                        .executes(
                                                                                                                           c -> createState(
                                                                                                                              c,
                                                                                                                              class_2186.method_9315(c, "head")
                                                                                                                           )
                                                                                                                        )
                                                                                                                  )
                                                                                                            )
                                                                                                      )
                                                                                                ))
                                                                                             .then(
                                                                                                class_2170.method_9247("sub")
                                                                                                   .then(
                                                                                                      class_2170.method_9244("kind", StringArgumentType.word())
                                                                                                         .suggests(ViceCoreMod::suggestSubdivisionKinds)
                                                                                                         .then(
                                                                                                            class_2170.method_9244(
                                                                                                                  "parent", StringArgumentType.word()
                                                                                                               )
                                                                                                               .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                                               .then(
                                                                                                                  class_2170.method_9244(
                                                                                                                        "displayName",
                                                                                                                        StringArgumentType.string()
                                                                                                                     )
                                                                                                                     .executes(c -> createSubdivision(c))
                                                                                                               )
                                                                                                         )
                                                                                                   )
                                                                                             ))
                                                                                          .then(
                                                                                             class_2170.method_9247("region")
                                                                                                .then(
                                                                                                   class_2170.method_9244("parent", StringArgumentType.word())
                                                                                                      .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                                      .then(
                                                                                                         class_2170.method_9244(
                                                                                                               "displayName", StringArgumentType.string()
                                                                                                            )
                                                                                                            .executes(c -> createSubdivision(c, "region"))
                                                                                                      )
                                                                                                )
                                                                                          ))
                                                                                       .then(
                                                                                          class_2170.method_9247("city")
                                                                                             .then(
                                                                                                class_2170.method_9244("parent", StringArgumentType.word())
                                                                                                   .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                                   .then(
                                                                                                      class_2170.method_9244(
                                                                                                            "displayName", StringArgumentType.string()
                                                                                                         )
                                                                                                         .executes(c -> createSubdivision(c, "city"))
                                                                                                   )
                                                                                             )
                                                                                       ))
                                                                                    .then(
                                                                                       class_2170.method_9247("municipality")
                                                                                          .then(
                                                                                             class_2170.method_9244("parent", StringArgumentType.word())
                                                                                                .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                                .then(
                                                                                                   class_2170.method_9244(
                                                                                                         "displayName", StringArgumentType.string()
                                                                                                      )
                                                                                                      .executes(c -> createSubdivision(c, "municipality"))
                                                                                                )
                                                                                          )
                                                                                    ))
                                                                                 .then(class_2170.method_9247("list").executes(c -> {
                                                                                    listStates((class_2168)c.getSource());
                                                                                    return 1;
                                                                                 }))
                                                                           ))
                                                                        .then(
                                                                           ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247(
                                                                                          "jurisdiction"
                                                                                       )
                                                                                       .then(
                                                                                          ((LiteralArgumentBuilder)class_2170.method_9247("create")
                                                                                                .requires(ViceCoreMod::isAdmin))
                                                                                             .then(
                                                                                                class_2170.method_9244("code", StringArgumentType.word())
                                                                                                   .then(
                                                                                                      ((RequiredArgumentBuilder)class_2170.method_9244(
                                                                                                               "displayName", StringArgumentType.string()
                                                                                                            )
                                                                                                            .executes(c -> createState(c, null)))
                                                                                                         .then(
                                                                                                            class_2170.method_9244(
                                                                                                                  "head", class_2186.method_9305()
                                                                                                               )
                                                                                                               .executes(
                                                                                                                  c -> createState(
                                                                                                                     c, class_2186.method_9315(c, "head")
                                                                                                                  )
                                                                                                               )
                                                                                                         )
                                                                                                   )
                                                                                             )
                                                                                       ))
                                                                                    .then(
                                                                                       class_2170.method_9247("resolve")
                                                                                          .then(
                                                                                             class_2170.method_9244("jurisdiction", StringArgumentType.word())
                                                                                                .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                                .then(
                                                                                                   class_2170.method_9244(
                                                                                                         "authorityType", StringArgumentType.word()
                                                                                                      )
                                                                                                      .suggests(ViceCoreMod::suggestAuthorityTypes)
                                                                                                      .executes(c -> resolveJurisdiction(c))
                                                                                                )
                                                                                          )
                                                                                    ))
                                                                                 .then(
                                                                                    ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247(
                                                                                                   "authority"
                                                                                                )
                                                                                                .then(
                                                                                                   ((LiteralArgumentBuilder)class_2170.method_9247("create")
                                                                                                         .requires(ViceCoreMod::isAdmin))
                                                                                                      .then(
                                                                                                         class_2170.method_9244(
                                                                                                               "type", StringArgumentType.word()
                                                                                                            )
                                                                                                            .suggests(ViceCoreMod::suggestAuthorityTypes)
                                                                                                            .then(
                                                                                                               class_2170.method_9244(
                                                                                                                     "jurisdiction", StringArgumentType.word()
                                                                                                                  )
                                                                                                                  .suggests(
                                                                                                                     ViceCoreMod::suggestJurisdictionRefs
                                                                                                                  )
                                                                                                                  .then(
                                                                                                                     class_2170.method_9244(
                                                                                                                           "displayName",
                                                                                                                           StringArgumentType.string()
                                                                                                                        )
                                                                                                                        .executes(c -> createAuthority(c))
                                                                                                                  )
                                                                                                            )
                                                                                                      )
                                                                                                ))
                                                                                             .then(
                                                                                                ((LiteralArgumentBuilder)class_2170.method_9247("set")
                                                                                                      .requires(ViceCoreMod::isAdmin))
                                                                                                   .then(
                                                                                                      class_2170.method_9244(
                                                                                                            "jurisdiction", StringArgumentType.word()
                                                                                                         )
                                                                                                         .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                                         .then(
                                                                                                            class_2170.method_9244(
                                                                                                                  "authorityType", StringArgumentType.word()
                                                                                                               )
                                                                                                               .suggests(ViceCoreMod::suggestAuthorityTypes)
                                                                                                               .then(
                                                                                                                  class_2170.method_9244(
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
                                                                                             ((LiteralArgumentBuilder)class_2170.method_9247("clear")
                                                                                                   .requires(ViceCoreMod::isAdmin))
                                                                                                .then(
                                                                                                   class_2170.method_9244(
                                                                                                         "jurisdiction", StringArgumentType.word()
                                                                                                      )
                                                                                                      .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                                      .then(
                                                                                                         class_2170.method_9244(
                                                                                                               "authorityType", StringArgumentType.word()
                                                                                                            )
                                                                                                            .suggests(ViceCoreMod::suggestAuthorityTypes)
                                                                                                            .executes(c -> clearJurisdictionAuthorityCommand(c))
                                                                                                      )
                                                                                                )
                                                                                          ))
                                                                                       .then(
                                                                                          class_2170.method_9247("list")
                                                                                             .then(
                                                                                                class_2170.method_9244(
                                                                                                      "jurisdiction", StringArgumentType.word()
                                                                                                   )
                                                                                                   .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                                   .executes(c -> listJurisdictionAuthoritiesCommand(c))
                                                                                             )
                                                                                       )
                                                                                 ))
                                                                              .then(class_2170.method_9247("list").executes(c -> {
                                                                                 listJurisdictions((class_2168)c.getSource());
                                                                                 return 1;
                                                                              }))
                                                                        ))
                                                                     .then(
                                                                        ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247(
                                                                                                      "subdivision"
                                                                                                   )
                                                                                                   .then(
                                                                                                      ((LiteralArgumentBuilder)class_2170.method_9247("create")
                                                                                                            .requires(ViceCoreMod::isAdmin))
                                                                                                         .then(
                                                                                                            class_2170.method_9244(
                                                                                                                  "code", StringArgumentType.word()
                                                                                                               )
                                                                                                               .then(
                                                                                                                  class_2170.method_9244(
                                                                                                                        "displayName",
                                                                                                                        StringArgumentType.string()
                                                                                                                     )
                                                                                                                     .then(
                                                                                                                        ((RequiredArgumentBuilder)class_2170.method_9244(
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
                                                                                                                              class_2170.method_9244(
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
                                                                                                   ((LiteralArgumentBuilder)class_2170.method_9247("set-head")
                                                                                                         .requires(ViceCoreMod::isAdmin))
                                                                                                      .then(
                                                                                                         class_2170.method_9244(
                                                                                                               "subdivisionCode", StringArgumentType.word()
                                                                                                            )
                                                                                                            .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                                            .then(
                                                                                                               class_2170.method_9244(
                                                                                                                     "player", class_2186.method_9305()
                                                                                                                  )
                                                                                                                  .executes(c -> setSubdivisionHead(c))
                                                                                                            )
                                                                                                      )
                                                                                                ))
                                                                                             .then(
                                                                                                ((LiteralArgumentBuilder)class_2170.method_9247(
                                                                                                         "add-authorized"
                                                                                                      )
                                                                                                      .requires(ViceCoreMod::isAdmin))
                                                                                                   .then(
                                                                                                      class_2170.method_9244(
                                                                                                            "subdivisionCode", StringArgumentType.word()
                                                                                                         )
                                                                                                         .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                                         .then(
                                                                                                            class_2170.method_9244(
                                                                                                                  "player", class_2186.method_9305()
                                                                                                               )
                                                                                                               .executes(c -> addSubdivisionAuthorized(c))
                                                                                                         )
                                                                                                   )
                                                                                             ))
                                                                                          .then(
                                                                                             ((LiteralArgumentBuilder)class_2170.method_9247(
                                                                                                      "remove-authorized"
                                                                                                   )
                                                                                                   .requires(ViceCoreMod::isAdmin))
                                                                                                .then(
                                                                                                   class_2170.method_9244(
                                                                                                         "subdivisionCode", StringArgumentType.word()
                                                                                                      )
                                                                                                      .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                                      .then(
                                                                                                         class_2170.method_9244(
                                                                                                               "player", class_2186.method_9305()
                                                                                                            )
                                                                                                            .executes(c -> removeSubdivisionAuthorized(c))
                                                                                                      )
                                                                                                )
                                                                                          ))
                                                                                       .then(
                                                                                          class_2170.method_9247("authorized-list")
                                                                                             .then(
                                                                                                class_2170.method_9244(
                                                                                                      "subdivisionCode", StringArgumentType.word()
                                                                                                   )
                                                                                                   .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                                   .executes(c -> listSubdivisionAuthorized(c))
                                                                                             )
                                                                                       ))
                                                                                    .then(
                                                                                       ((LiteralArgumentBuilder)class_2170.method_9247("set-treasury")
                                                                                             .requires(ViceCoreMod::isAdmin))
                                                                                          .then(
                                                                                             class_2170.method_9244(
                                                                                                   "subdivisionCode", StringArgumentType.word()
                                                                                                )
                                                                                                .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                                .then(
                                                                                                   class_2170.method_9244(
                                                                                                         "accountNumber", StringArgumentType.word()
                                                                                                      )
                                                                                                      .executes(c -> setSubdivisionTreasury(c))
                                                                                                )
                                                                                          )
                                                                                    ))
                                                                                 .then(
                                                                                    class_2170.method_9247("treasury")
                                                                                       .then(
                                                                                          class_2170.method_9244("subdivisionCode", StringArgumentType.word())
                                                                                             .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                             .executes(c -> showSubdivisionTreasury(c))
                                                                                       )
                                                                                 ))
                                                                              .then(
                                                                                 ((LiteralArgumentBuilder)class_2170.method_9247("clear-treasury")
                                                                                       .requires(ViceCoreMod::isAdmin))
                                                                                    .then(
                                                                                       class_2170.method_9244("subdivisionCode", StringArgumentType.word())
                                                                                          .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                          .executes(c -> clearSubdivisionTreasury(c))
                                                                                    )
                                                                              ))
                                                                           .then(
                                                                              ((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247(
                                                                                          "authority"
                                                                                       )
                                                                                       .then(
                                                                                          ((LiteralArgumentBuilder)class_2170.method_9247("set")
                                                                                                .requires(ViceCoreMod::isAdmin))
                                                                                             .then(
                                                                                                class_2170.method_9244(
                                                                                                      "subdivisionCode", StringArgumentType.word()
                                                                                                   )
                                                                                                   .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                                   .then(
                                                                                                      class_2170.method_9244(
                                                                                                            "authorityType", StringArgumentType.word()
                                                                                                         )
                                                                                                         .suggests(ViceCoreMod::suggestAuthorityTypes)
                                                                                                         .then(
                                                                                                            class_2170.method_9244(
                                                                                                                  "institution", StringArgumentType.string()
                                                                                                               )
                                                                                                               .suggests(ViceCoreMod::suggestInstitutionIds)
                                                                                                               .executes(c -> setSubdivisionAuthority(c))
                                                                                                         )
                                                                                                   )
                                                                                             )
                                                                                       ))
                                                                                    .then(
                                                                                       ((LiteralArgumentBuilder)class_2170.method_9247("clear")
                                                                                             .requires(ViceCoreMod::isAdmin))
                                                                                          .then(
                                                                                             class_2170.method_9244(
                                                                                                   "subdivisionCode", StringArgumentType.word()
                                                                                                )
                                                                                                .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                                .then(
                                                                                                   class_2170.method_9244(
                                                                                                         "authorityType", StringArgumentType.word()
                                                                                                      )
                                                                                                      .suggests(ViceCoreMod::suggestAuthorityTypes)
                                                                                                      .executes(c -> clearSubdivisionAuthority(c))
                                                                                                )
                                                                                          )
                                                                                    ))
                                                                                 .then(
                                                                                    class_2170.method_9247("list")
                                                                                       .then(
                                                                                          class_2170.method_9244("subdivisionCode", StringArgumentType.word())
                                                                                             .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                             .executes(c -> listSubdivisionAuthorities(c))
                                                                                       )
                                                                                 )
                                                                           )
                                                                     ))
                                                                  .then(
                                                                     ((LiteralArgumentBuilder)class_2170.method_9247("authority")
                                                                           .then(
                                                                              ((LiteralArgumentBuilder)class_2170.method_9247("create")
                                                                                    .requires(ViceCoreMod::isAdmin))
                                                                                 .then(
                                                                                    class_2170.method_9244("type", StringArgumentType.word())
                                                                                       .then(
                                                                                          class_2170.method_9244("jurisdiction", StringArgumentType.word())
                                                                                             .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                             .then(
                                                                                                class_2170.method_9244(
                                                                                                      "displayName", StringArgumentType.string()
                                                                                                   )
                                                                                                   .executes(c -> createAuthority(c))
                                                                                             )
                                                                                       )
                                                                                 )
                                                                           ))
                                                                        .then(
                                                                           ((LiteralArgumentBuilder)class_2170.method_9247("list").executes(c -> {
                                                                                 listAuthorities((class_2168)c.getSource(), null);
                                                                                 return 1;
                                                                              }))
                                                                              .then(
                                                                                 class_2170.method_9244("jurisdiction", StringArgumentType.word())
                                                                                    .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                    .executes(c -> {
                                                                                       listAuthorities(
                                                                                          (class_2168)c.getSource(),
                                                                                          StringArgumentType.getString(c, "jurisdiction")
                                                                                       );
                                                                                       return 1;
                                                                                    })
                                                                              )
                                                                        )
                                                                  ))
                                                               .then(
                                                                  ((LiteralArgumentBuilder)class_2170.method_9247("help").executes(c -> {
                                                                        coreHelp((class_2168)c.getSource(), "core", 1);
                                                                        return 1;
                                                                     }))
                                                                     .then(
                                                                        ((RequiredArgumentBuilder)class_2170.method_9244("addon", StringArgumentType.word())
                                                                              .suggests(ViceCoreMod::suggestHelpAddons)
                                                                              .executes(c -> {
                                                                                 coreHelp(
                                                                                    (class_2168)c.getSource(), StringArgumentType.getString(c, "addon"), 1
                                                                                 );
                                                                                 return 1;
                                                                              }))
                                                                           .then(class_2170.method_9244("page", IntegerArgumentType.integer(1)).executes(c -> {
                                                                              coreHelp(
                                                                                 (class_2168)c.getSource(),
                                                                                 StringArgumentType.getString(c, "addon"),
                                                                                 IntegerArgumentType.getInteger(c, "page")
                                                                              );
                                                                              return 1;
                                                                           }))
                                                                     )
                                                               ))
                                                            .then(
                                                               ((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247("institution")
                                                                        .then(
                                                                           ((LiteralArgumentBuilder)class_2170.method_9247("create")
                                                                                 .requires(ViceCoreMod::isAdmin))
                                                                              .then(
                                                                                 class_2170.method_9244("type", StringArgumentType.word())
                                                                                    .then(
                                                                                       class_2170.method_9244("name", StringArgumentType.string())
                                                                                          .executes(
                                                                                             c -> {
                                                                                                class_3222 p = ((class_2168)c.getSource()).method_9207();
                                                                                                ViceCoreState.InstitutionType type = ViceCoreState.InstitutionType.valueOf(
                                                                                                   StringArgumentType.getString(c, "type").toUpperCase()
                                                                                                );
                                                                                                ViceCoreState.Institution inst = ViceCoreState.INSTANCE
                                                                                                   .createInstitution(
                                                                                                      type,
                                                                                                      StringArgumentType.getString(c, "name"),
                                                                                                      p.method_5667()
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
                                                                        class_2170.method_9247("capability")
                                                                           .then(
                                                                              ((LiteralArgumentBuilder)class_2170.method_9247("add")
                                                                                    .requires(ViceCoreMod::isAdmin))
                                                                                 .then(
                                                                                    class_2170.method_9244("institution", StringArgumentType.word())
                                                                                       .suggests(ViceCoreMod::suggestInstitutionIds)
                                                                                       .then(
                                                                                          class_2170.method_9244("capability", StringArgumentType.word())
                                                                                             .suggests(ViceCoreMod::suggestCapabilities)
                                                                                             .executes(
                                                                                                c -> {
                                                                                                   boolean ok = ViceCoreState.INSTANCE
                                                                                                      .addCapability(
                                                                                                         StringArgumentType.getString(c, "institution"),
                                                                                                         StringArgumentType.getString(c, "capability"),
                                                                                                         actor((class_2168)c.getSource()),
                                                                                                         "vice-core"
                                                                                                      );
                                                                                                   msg(
                                                                                                      (class_2168)c.getSource(),
                                                                                                      ok ? "§aCapability attached." : "§cUnknown institution."
                                                                                                   );
                                                                                                   return ok ? 1 : 0;
                                                                                                }
                                                                                             )
                                                                                       )
                                                                                 )
                                                                           )
                                                                     ))
                                                                  .then(class_2170.method_9247("list").executes(c -> {
                                                                     for (ViceCoreState.Institution i : ViceCoreState.INSTANCE.institutions.values()) {
                                                                        msg(
                                                                           (class_2168)c.getSource(),
                                                                           "§e" + i.id + " §7" + i.type + " §f" + i.displayName + " §8" + i.capabilities
                                                                        );
                                                                     }

                                                                     return 1;
                                                                  }))
                                                            ))
                                                         .then(class_2170.method_9247("registry").executes(c -> {
                                                            ViceCoreState.INSTANCE.registryLines().forEach(line -> msg((class_2168)c.getSource(), line));
                                                            return 1;
                                                         })))
                                                      .then(
                                                         class_2170.method_9247("search")
                                                            .then(class_2170.method_9244("query", StringArgumentType.greedyString()).executes(c -> {
                                                               ViceCoreState.INSTANCE
                                                                  .search(StringArgumentType.getString(c, "query"))
                                                                  .forEach(line -> msg((class_2168)c.getSource(), line));
                                                               return 1;
                                                            }))
                                                      ))
                                                   .then(
                                                      ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247(
                                                                           "territory"
                                                                        )
                                                                        .then(
                                                                           class_2170.method_9247("create")
                                                                              .then(
                                                                                 class_2170.method_9244("jurisdiction", StringArgumentType.word())
                                                                                    .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                                    .then(
                                                                                       ((RequiredArgumentBuilder)class_2170.method_9244(
                                                                                                "name", StringArgumentType.string()
                                                                                             )
                                                                                             .executes(c -> createTerritoryDraft(c)))
                                                                                          .then(
                                                                                             class_2170.method_9244("purpose", StringArgumentType.word())
                                                                                                .executes(c -> createTerritoryDraftWithPurpose(c))
                                                                                          )
                                                                                    )
                                                                              )
                                                                        ))
                                                                     .then(
                                                                        class_2170.method_9247("confirm")
                                                                           .then(
                                                                              class_2170.method_9244("territoryId", StringArgumentType.word())
                                                                                 .executes(c -> confirmTerritoryDraft(c))
                                                                           )
                                                                     ))
                                                                  .then(
                                                                     class_2170.method_9247("cancel")
                                                                        .then(
                                                                           class_2170.method_9244("territoryId", StringArgumentType.word())
                                                                              .executes(c -> cancelTerritoryDraft(c))
                                                                        )
                                                                  ))
                                                               .then(
                                                                  class_2170.method_9247("assign")
                                                                     .then(
                                                                        class_2170.method_9244("jurisdiction", StringArgumentType.word())
                                                                           .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                           .then(
                                                                              class_2170.method_9244("territoryId", StringArgumentType.word())
                                                                                 .executes(c -> assignTerritory(c))
                                                                           )
                                                                     )
                                                               ))
                                                            .then(
                                                               class_2170.method_9247("debug")
                                                                  .executes(c -> locationDebug(((class_2168)c.getSource()).method_9207()))
                                                            ))
                                                         .then(class_2170.method_9247("validate").executes(c -> {
                                                            msg(
                                                               (class_2168)c.getSource(),
                                                               ViceTerritoryService.validateDraft(((class_2168)c.getSource()).method_9207())
                                                            );
                                                            return 1;
                                                         }))
                                                   ))
                                                .then(
                                                   ((LiteralArgumentBuilder)class_2170.method_9247("treasury")
                                                         .then(
                                                            ((LiteralArgumentBuilder)class_2170.method_9247("set").requires(ViceCoreMod::isAdmin))
                                                               .then(
                                                                  class_2170.method_9244("jurisdiction", StringArgumentType.word())
                                                                     .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                     .then(
                                                                        class_2170.method_9244("account", StringArgumentType.word())
                                                                           .executes(c -> setTreasury(c))
                                                                     )
                                                               )
                                                         ))
                                                      .then(
                                                         class_2170.method_9247("info")
                                                            .then(
                                                               class_2170.method_9244("jurisdiction", StringArgumentType.word())
                                                                  .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                                                  .executes(c -> showTreasury(c))
                                                            )
                                                      )
                                                ))
                                             .then(
                                                class_2170.method_9247("integrations")
                                                   .executes(
                                                      c -> {
                                                         ViceCoreState.INSTANCE
                                                            .integrationRegistry
                                                            .providers
                                                            .values()
                                                            .forEach(
                                                               pr -> msg((class_2168)c.getSource(), "§e" + pr.kind + " §f" + pr.modId + " §7" + pr.version)
                                                            );
                                                         return 1;
                                                      }
                                                   )
                                             ))
                                          .then(class_2170.method_9247("doctor").executes(c -> {
                                             ViceCoreState.INSTANCE.doctor().forEach(line -> msg((class_2168)c.getSource(), line));
                                             return 1;
                                          })))
                                       .then(((LiteralArgumentBuilder)class_2170.method_9247("migrate").requires(ViceCoreMod::isAdmin)).executes(c -> {
                                          int count = ViceCoreState.INSTANCE.runAdditiveMigration(actor((class_2168)c.getSource()));
                                          msg((class_2168)c.getSource(), "§aVICE migration completed. Ran §f" + count + " §amigration(s).");
                                          return 1;
                                       })))
                                    .then(((LiteralArgumentBuilder)class_2170.method_9247("save-now").requires(ViceCoreMod::isAdmin)).executes(c -> {
                                       ViceCoreState.INSTANCE.flushNow();
                                       msg((class_2168)c.getSource(), "§aVICE Core saved.");
                                       return 1;
                                    })))
                                 .then(
                                    ((LiteralArgumentBuilder)class_2170.method_9247("migrate-player").requires(ViceCoreMod::isAdmin))
                                       .then(
                                          class_2170.method_9244("oldUuid", StringArgumentType.word())
                                             .then(class_2170.method_9244("newUuid", StringArgumentType.word()).executes(ViceCoreMod::migratePlayerUuidCommand))
                                       )
                                 ))
                              .then(
                                 class_2170.method_9247("transfer-player-ownership")
                                    .then(
                                       class_2170.method_9244("fromUuid", StringArgumentType.word())
                                          .suggests(ViceSuggestionApi::persons)
                                          .then(
                                             class_2170.method_9244("toUuid", StringArgumentType.word())
                                                .suggests(ViceSuggestionApi::persons)
                                                .executes(ViceCoreMod::transferPlayerOwnershipCommand)
                                          )
                                    )
                              ))
                           .then(
                              class_2170.method_9247("transfer")
                                 .then(
                                    class_2170.method_9244("type", StringArgumentType.word())
                                       .suggests(ViceSuggestionApi::ownershipTypes)
                                       .then(
                                          class_2170.method_9244("id", StringArgumentType.word())
                                             .suggests(ViceSuggestionApi::ownershipObjectIds)
                                             .then(
                                                class_2170.method_9244("toPlayer", StringArgumentType.word())
                                                   .suggests(ViceSuggestionApi::persons)
                                                   .executes(ViceCoreMod::transferSpecificOwnershipCommand)
                                             )
                                       )
                                 )
                           ))
                        .then(
                           class_2170.method_9247("ownership")
                              .then(
                                 class_2170.method_9247("transfer")
                                    .then(
                                       class_2170.method_9244("type", StringArgumentType.word())
                                          .suggests(ViceSuggestionApi::ownershipTypes)
                                          .then(
                                             class_2170.method_9244("id", StringArgumentType.word())
                                                .suggests(ViceSuggestionApi::ownershipObjectIds)
                                                .then(
                                                   class_2170.method_9244("toPlayer", StringArgumentType.word())
                                                      .suggests(ViceSuggestionApi::persons)
                                                      .executes(ViceCoreMod::transferSpecificOwnershipCommand)
                                                )
                                          )
                                    )
                              )
                        ))
                     .then(
                        class_2170.method_9247("ownership")
                           .then(
                              class_2170.method_9247("transfer-all-from-player")
                                 .then(
                                    class_2170.method_9244("fromUuid", StringArgumentType.word())
                                       .suggests(ViceSuggestionApi::persons)
                                       .then(
                                          class_2170.method_9244("toUuid", StringArgumentType.word())
                                             .suggests(ViceSuggestionApi::persons)
                                             .executes(ViceCoreMod::transferPlayerOwnershipCommand)
                                       )
                                 )
                           )
                     ))
                  .then(
                     class_2170.method_9247("player")
                        .then(
                           ((LiteralArgumentBuilder)class_2170.method_9247("migrate").requires(ViceCoreMod::isAdmin))
                              .then(
                                 class_2170.method_9244("oldUuid", StringArgumentType.word())
                                    .then(class_2170.method_9244("newUuid", StringArgumentType.word()).executes(ViceCoreMod::migratePlayerUuidCommand))
                              )
                        )
                  ))
               .then(((LiteralArgumentBuilder)class_2170.method_9247("audit").then(class_2170.method_9247("recent").executes(c -> {
                  ViceCoreState.INSTANCE.recentAudit().forEach(a -> msg((class_2168)c.getSource(), a.toLine()));
                  return 1;
               }))).then(class_2170.method_9247("entity").then(class_2170.method_9244("id", StringArgumentType.word()).executes(c -> {
                  ViceCoreState.INSTANCE.auditForEntity(StringArgumentType.getString(c, "id")).forEach(a -> msg((class_2168)c.getSource(), a.toLine()));
                  return 1;
               })))))
            .then(
               ((LiteralArgumentBuilder)class_2170.method_9247("permission")
                     .then(
                        class_2170.method_9247("explain")
                           .then(
                              class_2170.method_9244("player", StringArgumentType.word())
                                 .then(
                                    class_2170.method_9244("permission", StringArgumentType.word())
                                       .then(
                                          class_2170.method_9244("scopeType", StringArgumentType.word())
                                             .then(
                                                class_2170.method_9244("scopeId", StringArgumentType.word())
                                                   .executes(
                                                      c -> {
                                                         class_3222 target = ((class_2168)c.getSource())
                                                            .method_9211()
                                                            .method_3760()
                                                            .method_14566(StringArgumentType.getString(c, "player"));
                                                         if (target == null) {
                                                            msg((class_2168)c.getSource(), "§cPlayer must be online.");
                                                            return 0;
                                                         } else {
                                                            ViceCoreState.ScopeType scope = ViceCoreState.ScopeType.valueOf(
                                                               StringArgumentType.getString(c, "scopeType").toUpperCase()
                                                            );
                                                            msg(
                                                               (class_2168)c.getSource(),
                                                               ViceCoreState.INSTANCE
                                                                  .explain(
                                                                     target.method_5667(),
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
                  .then(class_2170.method_9247("debug").then(class_2170.method_9247("storage").executes(c -> {
                     msg((class_2168)c.getSource(), ViceCoreState.INSTANCE.debugStorage());
                     return 1;
                  })))
            )
      );
      d.register(
         (LiteralArgumentBuilder)class_2170.method_9247("institution")
            .then(
               ((LiteralArgumentBuilder)class_2170.method_9247("permission")
                     .then(
                        class_2170.method_9247("explain")
                           .then(
                              class_2170.method_9244("institution", StringArgumentType.word())
                                 .suggests(ViceSuggestionApi::institutions)
                                 .then(
                                    class_2170.method_9244("player", StringArgumentType.word())
                                       .then(
                                          class_2170.method_9244("permission", StringArgumentType.word())
                                             .executes(
                                                c -> {
                                                   class_3222 target = ((class_2168)c.getSource())
                                                      .method_9211()
                                                      .method_3760()
                                                      .method_14566(StringArgumentType.getString(c, "player"));
                                                   if (target == null) {
                                                      msg((class_2168)c.getSource(), "§cPlayer must be online.");
                                                      return 0;
                                                   } else {
                                                      msg(
                                                         (class_2168)c.getSource(),
                                                         ViceCoreState.INSTANCE
                                                            .explain(
                                                               target.method_5667(),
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
                     ((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247("delegate")
                              .then(
                                 ((LiteralArgumentBuilder)class_2170.method_9247("grant").requires(ViceCoreMod::isAdmin))
                                    .then(
                                       class_2170.method_9244("fromInstitution", StringArgumentType.word())
                                          .then(
                                             class_2170.method_9244("toInstitution", StringArgumentType.word())
                                                .then(
                                                   class_2170.method_9244("permission", StringArgumentType.word())
                                                      .then(
                                                         class_2170.method_9244("scopeType", StringArgumentType.word())
                                                            .then(
                                                               class_2170.method_9244("scopeId", StringArgumentType.word())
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
                                                                              actor((class_2168)c.getSource())
                                                                           );
                                                                        msg((class_2168)c.getSource(), ok ? "§aDelegation granted." : "§cUnknown institution.");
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
                              ((LiteralArgumentBuilder)class_2170.method_9247("revoke").requires(ViceCoreMod::isAdmin))
                                 .then(class_2170.method_9244("delegationId", StringArgumentType.word()).executes(c -> {
                                    boolean ok = ViceCoreState.INSTANCE
                                       .revokeDelegation(StringArgumentType.getString(c, "delegationId"), actor((class_2168)c.getSource()));
                                    msg((class_2168)c.getSource(), ok ? "§aDelegation revoked." : "§cUnknown delegation.");
                                    return ok ? 1 : 0;
                                 }))
                           ))
                        .then(
                           class_2170.method_9247("list")
                              .then(
                                 class_2170.method_9244("institution", StringArgumentType.word())
                                    .executes(
                                       c -> {
                                          String institution = StringArgumentType.getString(c, "institution");

                                          for (ViceCoreState.Delegation del : ViceCoreState.INSTANCE.delegations.values()) {
                                             if (institution.equals(del.fromInstitutionId) || institution.equals(del.toInstitutionId)) {
                                                msg(
                                                   (class_2168)c.getSource(),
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
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247(
                           "territory"
                        )
                        .then(class_2170.method_9247("current").executes(c -> whereAmI(((class_2168)c.getSource()).method_9207()))))
                     .then(
                        ((LiteralArgumentBuilder)class_2170.method_9247("index")
                              .then(((LiteralArgumentBuilder)class_2170.method_9247("rebuild").requires(ViceCoreMod::isAdmin)).executes(c -> {
                                 TerritorySpatialIndex.INSTANCE.rebuild(ViceCoreState.INSTANCE.territories.values());
                                 msg((class_2168)c.getSource(), "§a" + TerritorySpatialIndex.INSTANCE.info());
                                 return 1;
                              })))
                           .then(class_2170.method_9247("info").executes(c -> {
                              msg((class_2168)c.getSource(), TerritorySpatialIndex.INSTANCE.info());
                              return 1;
                           }))
                     ))
                  .then(((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247("marker").then(class_2170.method_9247("undo").executes(c -> {
                     boolean ok = ViceTerritoryService.undoMarker(((class_2168)c.getSource()).method_9207());
                     msg((class_2168)c.getSource(), ok ? "§aLast marker removed." : "§cNo marker to undo.");
                     return ok ? 1 : 0;
                  }))).then(class_2170.method_9247("remove").then(class_2170.method_9244("index", IntegerArgumentType.integer(1)).executes(c -> {
                     boolean ok = ViceTerritoryService.removeMarker(((class_2168)c.getSource()).method_9207(), IntegerArgumentType.getInteger(c, "index"));
                     msg((class_2168)c.getSource(), ok ? "§aMarker removed." : "§cNo marker at that index.");
                     return ok ? 1 : 0;
                  })))).then(class_2170.method_9247("renumber").executes(c -> {
                     boolean ok = ViceTerritoryService.renumberMarkers(((class_2168)c.getSource()).method_9207());
                     msg((class_2168)c.getSource(), ok ? "§aMarkers renumbered by placement order." : "§cNo active territory draft.");
                     return ok ? 1 : 0;
                  }))))
               .then(
                  class_2170.method_9247("markers")
                     .then(((LiteralArgumentBuilder)class_2170.method_9247("cleanup").requires(ViceCoreMod::isAdmin)).executes(c -> {
                        int removed = ViceTerritoryService.cleanupMarkers(((class_2168)c.getSource()).method_9225());
                        msg((class_2168)c.getSource(), "§aRemoved §f" + removed + " §amarker blocks from active draft sessions.");
                        return 1;
                     }))
               ))
            .then(
               ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247("rights")
                           .then(
                              ((LiteralArgumentBuilder)class_2170.method_9247("grant").requires(ViceCoreMod::isAdmin))
                                 .then(
                                    class_2170.method_9244("territoryId", StringArgumentType.word())
                                       .then(
                                          class_2170.method_9244("target", StringArgumentType.word())
                                             .then(
                                                class_2170.method_9244("right", StringArgumentType.word())
                                                   .executes(
                                                      c -> {
                                                         boolean ok = ViceCoreState.INSTANCE
                                                            .grantTerritoryRight(
                                                               StringArgumentType.getString(c, "territoryId"),
                                                               normalizeRightTarget((class_2168)c.getSource(), StringArgumentType.getString(c, "target")),
                                                               ViceCoreState.TerritoryRight.valueOf(StringArgumentType.getString(c, "right").toUpperCase()),
                                                               actor((class_2168)c.getSource())
                                                            );
                                                         msg((class_2168)c.getSource(), ok ? "§aTerritory right granted." : "§cUnknown territory.");
                                                         return ok ? 1 : 0;
                                                      }
                                                   )
                                             )
                                       )
                                 )
                           ))
                        .then(
                           ((LiteralArgumentBuilder)class_2170.method_9247("revoke").requires(ViceCoreMod::isAdmin))
                              .then(
                                 class_2170.method_9244("territoryId", StringArgumentType.word())
                                    .then(
                                       class_2170.method_9244("target", StringArgumentType.word())
                                          .then(
                                             class_2170.method_9244("right", StringArgumentType.word())
                                                .executes(
                                                   c -> {
                                                      boolean ok = ViceCoreState.INSTANCE
                                                         .revokeTerritoryRight(
                                                            StringArgumentType.getString(c, "territoryId"),
                                                            normalizeRightTarget((class_2168)c.getSource(), StringArgumentType.getString(c, "target")),
                                                            ViceCoreState.TerritoryRight.valueOf(StringArgumentType.getString(c, "right").toUpperCase()),
                                                            actor((class_2168)c.getSource())
                                                         );
                                                      msg((class_2168)c.getSource(), ok ? "§aTerritory right revoked." : "§cUnknown territory.");
                                                      return ok ? 1 : 0;
                                                   }
                                                )
                                          )
                                    )
                              )
                        ))
                     .then(
                        class_2170.method_9247("check")
                           .then(
                              class_2170.method_9244("territoryId", StringArgumentType.word())
                                 .then(
                                    class_2170.method_9244("player", StringArgumentType.word())
                                       .then(
                                          class_2170.method_9244("right", StringArgumentType.word())
                                             .executes(
                                                c -> {
                                                   class_3222 target = ((class_2168)c.getSource())
                                                      .method_9211()
                                                      .method_3760()
                                                      .method_14566(StringArgumentType.getString(c, "player"));
                                                   if (target == null) {
                                                      msg((class_2168)c.getSource(), "§cPlayer must be online.");
                                                      return 0;
                                                   } else {
                                                      boolean ok = ViceTerritoryApi.hasRight(
                                                         target,
                                                         StringArgumentType.getString(c, "territoryId"),
                                                         ViceCoreState.TerritoryRight.valueOf(StringArgumentType.getString(c, "right").toUpperCase())
                                                      );
                                                      msg((class_2168)c.getSource(), ok ? "§aAllowed." : "§cDenied.");
                                                      return ok ? 1 : 0;
                                                   }
                                                }
                                             )
                                       )
                                 )
                           )
                     ))
                  .then(
                     class_2170.method_9247("explain")
                        .then(
                           class_2170.method_9244("territoryId", StringArgumentType.word())
                              .then(
                                 class_2170.method_9244("player", StringArgumentType.word())
                                    .then(
                                       class_2170.method_9244("right", StringArgumentType.word())
                                          .executes(
                                             c -> {
                                                class_3222 target = ((class_2168)c.getSource())
                                                   .method_9211()
                                                   .method_3760()
                                                   .method_14566(StringArgumentType.getString(c, "player"));
                                                if (target == null) {
                                                   msg((class_2168)c.getSource(), "§cPlayer must be online.");
                                                   return 0;
                                                } else {
                                                   msg(
                                                      (class_2168)c.getSource(),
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
      d.register((LiteralArgumentBuilder)class_2170.method_9247("whereami").executes(c -> whereAmI(((class_2168)c.getSource()).method_9207())));
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247(
                           "country"
                        )
                        .then(
                           ((LiteralArgumentBuilder)class_2170.method_9247("create").requires(ViceCoreMod::isAdmin))
                              .then(
                                 class_2170.method_9244("code", StringArgumentType.word())
                                    .then(
                                       ((RequiredArgumentBuilder)class_2170.method_9244("displayName", StringArgumentType.string())
                                             .executes(c -> createState(c, null)))
                                          .then(
                                             class_2170.method_9244("head", class_2186.method_9305())
                                                .executes(c -> createState(c, class_2186.method_9315(c, "head")))
                                          )
                                    )
                              )
                        ))
                     .then(
                        class_2170.method_9247("sub")
                           .then(
                              class_2170.method_9244("kind", StringArgumentType.word())
                                 .suggests(ViceCoreMod::suggestSubdivisionKinds)
                                 .then(
                                    class_2170.method_9244("parent", StringArgumentType.word())
                                       .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                       .then(class_2170.method_9244("displayName", StringArgumentType.string()).executes(c -> createSubdivision(c)))
                                 )
                           )
                     ))
                  .then(
                     class_2170.method_9247("territory")
                        .then(
                           class_2170.method_9247("assign")
                              .then(
                                 class_2170.method_9244("jurisdiction", StringArgumentType.word())
                                    .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                    .then(class_2170.method_9244("territoryId", StringArgumentType.word()).executes(c -> assignTerritory(c)))
                              )
                        )
                  ))
               .then(
                  ((LiteralArgumentBuilder)class_2170.method_9247("treasury")
                        .then(
                           ((LiteralArgumentBuilder)class_2170.method_9247("set").requires(ViceCoreMod::isAdmin))
                              .then(
                                 class_2170.method_9244("jurisdiction", StringArgumentType.word())
                                    .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                    .then(class_2170.method_9244("account", StringArgumentType.word()).executes(c -> setTreasury(c)))
                              )
                        ))
                     .then(
                        class_2170.method_9247("info")
                           .then(
                              class_2170.method_9244("jurisdiction", StringArgumentType.word())
                                 .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                 .executes(c -> showTreasury(c))
                           )
                     )
               ))
            .then(class_2170.method_9247("list").executes(c -> {
               listStates((class_2168)c.getSource());
               return 1;
            }))
      );
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247(
                           "state"
                        )
                        .then(
                           ((LiteralArgumentBuilder)class_2170.method_9247("create").requires(ViceCoreMod::isAdmin))
                              .then(
                                 class_2170.method_9244("code", StringArgumentType.word())
                                    .then(
                                       ((RequiredArgumentBuilder)class_2170.method_9244("displayName", StringArgumentType.string())
                                             .executes(c -> createState(c, null)))
                                          .then(
                                             class_2170.method_9244("head", class_2186.method_9305())
                                                .executes(c -> createState(c, class_2186.method_9315(c, "head")))
                                          )
                                    )
                              )
                        ))
                     .then(
                        class_2170.method_9247("sub")
                           .then(
                              class_2170.method_9244("kind", StringArgumentType.word())
                                 .suggests(ViceCoreMod::suggestSubdivisionKinds)
                                 .then(
                                    class_2170.method_9244("parent", StringArgumentType.word())
                                       .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                       .then(class_2170.method_9244("displayName", StringArgumentType.string()).executes(c -> createSubdivision(c)))
                                 )
                           )
                     ))
                  .then(
                     class_2170.method_9247("territory")
                        .then(
                           class_2170.method_9247("assign")
                              .then(
                                 class_2170.method_9244("jurisdiction", StringArgumentType.word())
                                    .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                    .then(class_2170.method_9244("territoryId", StringArgumentType.word()).executes(c -> assignTerritory(c)))
                              )
                        )
                  ))
               .then(
                  ((LiteralArgumentBuilder)class_2170.method_9247("treasury")
                        .then(
                           ((LiteralArgumentBuilder)class_2170.method_9247("set").requires(ViceCoreMod::isAdmin))
                              .then(
                                 class_2170.method_9244("jurisdiction", StringArgumentType.word())
                                    .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                    .then(class_2170.method_9244("account", StringArgumentType.word()).executes(c -> setTreasury(c)))
                              )
                        ))
                     .then(
                        class_2170.method_9247("info")
                           .then(
                              class_2170.method_9244("jurisdiction", StringArgumentType.word())
                                 .suggests(ViceCoreMod::suggestJurisdictionRefs)
                                 .executes(c -> showTreasury(c))
                           )
                     )
               ))
            .then(class_2170.method_9247("list").executes(c -> {
               listStates((class_2168)c.getSource());
               return 1;
            }))
      );
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247(
                                       "twand"
                                    )
                                    .then(class_2170.method_9247("get").executes(c -> {
                                       ViceTerritoryService.giveWand(((class_2168)c.getSource()).method_9207());
                                       return 1;
                                    })))
                                 .then(((LiteralArgumentBuilder)class_2170.method_9247("mode").then(class_2170.method_9247("2d").executes(c -> {
                                    boolean ok = ViceTerritoryService.setWandMode(((class_2168)c.getSource()).method_9207(), ViceCoreState.TerritoryMode.TWO_D);
                                    msg((class_2168)c.getSource(), ok ? "§aDraft mode is now 2D polygon." : "§cNo active territory draft.");
                                    return ok ? 1 : 0;
                                 }))).then(class_2170.method_9247("3d").executes(c -> {
                                    boolean ok = ViceTerritoryService.setWandMode(
                                       ((class_2168)c.getSource()).method_9207(), ViceCoreState.TerritoryMode.THREE_D
                                    );
                                    msg((class_2168)c.getSource(), ok ? "§aDraft mode is now 3D polygon volume." : "§cNo active territory draft.");
                                    return ok ? 1 : 0;
                                 }))))
                              .then(class_2170.method_9247("pos1").executes(c -> {
                                 class_3222 p = ((class_2168)c.getSource()).method_9207();
                                 boolean ok = ViceTerritoryService.setWandCorner(p, 1, p.method_24515());
                                 return ok ? 1 : 0;
                              })))
                           .then(class_2170.method_9247("pos2").executes(c -> {
                              class_3222 p = ((class_2168)c.getSource()).method_9207();
                              boolean ok = ViceTerritoryService.setWandCorner(p, 2, p.method_24515());
                              return ok ? 1 : 0;
                           })))
                        .then(
                           class_2170.method_9247("y-range")
                              .then(
                                 class_2170.method_9244("minY", IntegerArgumentType.integer())
                                    .then(
                                       class_2170.method_9244("maxY", IntegerArgumentType.integer())
                                          .executes(
                                             c -> {
                                                boolean ok = ViceTerritoryService.setWandYRange(
                                                   ((class_2168)c.getSource()).method_9207(),
                                                   IntegerArgumentType.getInteger(c, "minY"),
                                                   IntegerArgumentType.getInteger(c, "maxY")
                                                );
                                                return ok ? 1 : 0;
                                             }
                                          )
                                    )
                              )
                        ))
                     .then(class_2170.method_9247("undo").executes(c -> {
                        boolean ok = ViceTerritoryService.undoMarker(((class_2168)c.getSource()).method_9207());
                        msg((class_2168)c.getSource(), ok ? "§aLast territory point removed." : "§cNo point to remove.");
                        return ok ? 1 : 0;
                     })))
                  .then(class_2170.method_9247("remove").then(class_2170.method_9244("number", IntegerArgumentType.integer(1)).executes(c -> {
                     boolean ok = ViceTerritoryService.removeMarker(((class_2168)c.getSource()).method_9207(), IntegerArgumentType.getInteger(c, "number"));
                     msg((class_2168)c.getSource(), ok ? "§aTerritory point removed." : "§cNo such point.");
                     return ok ? 1 : 0;
                  }))))
               .then(class_2170.method_9247("info").executes(c -> {
                  msg((class_2168)c.getSource(), ViceTerritoryService.draftInfo(((class_2168)c.getSource()).method_9207()));
                  return 1;
               })))
            .then(class_2170.method_9247("close").executes(c -> {
               boolean ok = ViceTerritoryService.closeDraft(((class_2168)c.getSource()).method_9207());
               if (!ok) {
                  msg((class_2168)c.getSource(), "§cDraft cannot be closed yet.");
               }

               return ok ? 1 : 0;
            }))
      );
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247("territory-mode").requires(ViceCoreMod::isAdmin))
            .then(
               class_2170.method_9244("territoryId", StringArgumentType.word()).then(class_2170.method_9244("mode", StringArgumentType.word()).executes(c -> {
                  ViceCoreState.TerritoryMode mode = ViceCoreState.TerritoryMode.valueOf(StringArgumentType.getString(c, "mode").toUpperCase(Locale.ROOT));
                  boolean ok = ViceCoreState.INSTANCE.setTerritoryMode(StringArgumentType.getString(c, "territoryId"), mode, actor((class_2168)c.getSource()));
                  msg((class_2168)c.getSource(), ok ? "§aTerritory mode updated." : "§cUnknown territory.");
                  return ok ? 1 : 0;
               }))
            )
      );
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247("territory-y-range").requires(ViceCoreMod::isAdmin))
            .then(
               class_2170.method_9244("territoryId", StringArgumentType.word())
                  .then(
                     class_2170.method_9244("minY", IntegerArgumentType.integer())
                        .then(
                           class_2170.method_9244("maxY", IntegerArgumentType.integer())
                              .executes(
                                 c -> {
                                    boolean ok = ViceCoreState.INSTANCE
                                       .setTerritoryYRange(
                                          StringArgumentType.getString(c, "territoryId"),
                                          IntegerArgumentType.getInteger(c, "minY"),
                                          IntegerArgumentType.getInteger(c, "maxY"),
                                          actor((class_2168)c.getSource())
                                       );
                                    msg((class_2168)c.getSource(), ok ? "§aTerritory converted/updated as 3D volume." : "§cUnknown territory.");
                                    return ok ? 1 : 0;
                                 }
                              )
                        )
                  )
            )
      );
      d.register(
         (LiteralArgumentBuilder)class_2170.method_9247("jurisdiction")
            .then(class_2170.method_9247("current").executes(c -> whereAmI(((class_2168)c.getSource()).method_9207())))
      );
      d.register(
         (LiteralArgumentBuilder)class_2170.method_9247("location")
            .then(
               ((LiteralArgumentBuilder)class_2170.method_9247("debug").requires(ViceCoreMod::isAdmin))
                  .executes(c -> locationDebug(((class_2168)c.getSource()).method_9207()))
            )
      );
   }

   private static int changeDraft(class_3222 p, String id, ViceCoreState.TerritoryChangeType type) {
      boolean ok = ViceTerritoryService.startChange(p, id, type);
      msg(p, ok ? "§aChange draft started. Place markers, then /territory confirm-change " + id : "§cNot authorized or unknown active territory.");
      return ok ? 1 : 0;
   }

   private static int createState(CommandContext<class_2168> c, class_3222 explicitHead) throws CommandSyntaxException {
      class_3222 executor = ((class_2168)c.getSource()).method_9207();
      class_3222 head = explicitHead == null ? executor : explicitHead;
      String code = StringArgumentType.getString(c, "code");
      String displayName = StringArgumentType.getString(c, "displayName");
      ViceCoreState.Institution state = ViceCoreState.INSTANCE
         .createState(code, displayName, head.method_5667(), head.method_5477().getString(), actor((class_2168)c.getSource()));
      if (state == null) {
         msg((class_2168)c.getSource(), "§cUsage: /vice state create <code> \"<display name>\" [head]");
         return 0;
      } else {
         msg(
            (class_2168)c.getSource(),
            "§aCanonical state/country created: §f"
               + state.displayName
               + " §7code §f"
               + state.metadata.get("code")
               + " §7id §f"
               + state.id
               + " §7admin §f"
               + head.method_5477().getString()
         );
         return 1;
      }
   }

   private static int createSubdivision(CommandContext<class_2168> c) throws CommandSyntaxException {
      class_3222 p = ((class_2168)c.getSource()).method_9207();
      String kind = StringArgumentType.getString(c, "kind");
      String parent = StringArgumentType.getString(c, "parent");
      String name = StringArgumentType.getString(c, "displayName");
      if (ViceCoreState.normalizeSubdivisionKind(kind).isBlank() && !ViceCoreState.normalizeSubdivisionKind(parent).isBlank()) {
         String swapped = kind;
         kind = parent;
         parent = swapped;
      }

      return createSubdivision(p, parent, kind, name, actor((class_2168)c.getSource()));
   }

   private static int createSubdivision(CommandContext<class_2168> c, String fixedKind) throws CommandSyntaxException {
      class_3222 p = ((class_2168)c.getSource()).method_9207();
      return createSubdivision(
         p, StringArgumentType.getString(c, "parent"), fixedKind, StringArgumentType.getString(c, "displayName"), actor((class_2168)c.getSource())
      );
   }

   private static int createSubdivision(class_3222 p, String parent, String kind, String name, String actor) {
      ViceCoreState.Institution inst = ViceCoreState.INSTANCE.createSubdivision(parent, kind, name, p.method_5667(), actor);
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

   private static int createSubdivisionWithCode(CommandContext<class_2168> c, String kind) throws CommandSyntaxException {
      class_3222 p = ((class_2168)c.getSource()).method_9207();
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
         .createSubdivision(code, name, parent, kind, p.method_5667(), p.method_5477().getString(), actor((class_2168)c.getSource()));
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
               + p.method_5477().getString()
         );
         return 1;
      }
   }

   private static int setSubdivisionHead(CommandContext<class_2168> c) throws CommandSyntaxException {
      class_3222 target = class_2186.method_9315(c, "player");
      boolean ok = ViceCoreState.INSTANCE
         .setHead(StringArgumentType.getString(c, "subdivisionCode"), target.method_5667(), target.method_5477().getString(), actor((class_2168)c.getSource()));
      msg((class_2168)c.getSource(), ok ? "§aSubdivision head set to §f" + target.method_5477().getString() : "§cUnknown subdivision/jurisdiction.");
      return ok ? 1 : 0;
   }

   private static int addSubdivisionAuthorized(CommandContext<class_2168> c) throws CommandSyntaxException {
      class_3222 target = class_2186.method_9315(c, "player");
      boolean ok = ViceCoreState.INSTANCE
         .addAuthorized(StringArgumentType.getString(c, "subdivisionCode"), target.method_5667(), actor((class_2168)c.getSource()));
      msg((class_2168)c.getSource(), ok ? "§aAuthorized person added." : "§cUnknown subdivision/jurisdiction.");
      return ok ? 1 : 0;
   }

   private static int removeSubdivisionAuthorized(CommandContext<class_2168> c) throws CommandSyntaxException {
      class_3222 target = class_2186.method_9315(c, "player");
      boolean ok = ViceCoreState.INSTANCE
         .removeAuthorized(StringArgumentType.getString(c, "subdivisionCode"), target.method_5667(), actor((class_2168)c.getSource()));
      msg((class_2168)c.getSource(), ok ? "§aAuthorized person removed." : "§cNo matching authorization found.");
      return ok ? 1 : 0;
   }

   private static int listSubdivisionAuthorized(CommandContext<class_2168> c) {
      String ref = StringArgumentType.getString(c, "subdivisionCode");
      List<ViceCoreState.Membership> people = ViceCoreState.INSTANCE.getAuthorizedPersons(ref);
      if (people.isEmpty()) {
         msg((class_2168)c.getSource(), "§7No authorized people for §f" + ref);
      } else {
         for (ViceCoreState.Membership m : people) {
            msg(
               (class_2168)c.getSource(),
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

   private static int setSubdivisionTreasury(CommandContext<class_2168> c) {
      String jurisdiction = StringArgumentType.getString(c, "subdivisionCode");
      String account = StringArgumentType.getString(c, "accountNumber");
      ViceCoreState.Jurisdiction j = ViceCoreState.INSTANCE.findJurisdiction(jurisdiction);
      if (j == null) {
         msg((class_2168)c.getSource(), "§cUnknown subdivision/jurisdiction.");
         return 0;
      } else if (!validateTreasuryAccount(account, j.governingInstitutionId)) {
         msg((class_2168)c.getSource(), "§cInvalid treasury account '" + account + "'. Economy could not find it or it is not eligible as a treasury account.");
         return 0;
      } else {
         boolean ok = ViceCoreState.INSTANCE.setJurisdictionTreasury(jurisdiction, account, actor((class_2168)c.getSource()));
         msg((class_2168)c.getSource(), ok ? "§aSubdivision treasury account set." : "§cCould not set treasury account.");
         return ok ? 1 : 0;
      }
   }

   private static int showSubdivisionTreasury(CommandContext<class_2168> c) {
      ViceCoreState.ResolveResult result = ViceCoreState.INSTANCE.resolveTreasuryAccountForJurisdiction(StringArgumentType.getString(c, "subdivisionCode"));
      msg((class_2168)c.getSource(), result.toDebugLines());
      return result.success ? 1 : 0;
   }

   private static int clearSubdivisionTreasury(CommandContext<class_2168> c) {
      boolean ok = ViceCoreState.INSTANCE.clearJurisdictionTreasury(StringArgumentType.getString(c, "subdivisionCode"), actor((class_2168)c.getSource()));
      msg((class_2168)c.getSource(), ok ? "§aSubdivision treasury cleared." : "§cUnknown subdivision/jurisdiction.");
      return ok ? 1 : 0;
   }

   private static int setSubdivisionAuthority(CommandContext<class_2168> c) {
      boolean ok = ViceCoreState.INSTANCE
         .setJurisdictionAuthority(
            StringArgumentType.getString(c, "subdivisionCode"),
            StringArgumentType.getString(c, "authorityType"),
            StringArgumentType.getString(c, "institution"),
            actor((class_2168)c.getSource())
         );
      msg(
         (class_2168)c.getSource(),
         ok
            ? "§aAuthority assigned to this exact jurisdiction. §7It now belongs to that level of the federal hierarchy and is discoverable by parent/child jurisdiction resolution."
            : "§cCould not assign authority. Check that the jurisdiction exists, the institution exists, and the authority type is valid. Tip: use §f/vice authority create <type> <jurisdiction-code-or-id> \"<display name>\" §cto create and assign it in one step."
      );
      return ok ? 1 : 0;
   }

   private static int setJurisdictionAuthorityCommand(CommandContext<class_2168> c) {
      boolean ok = ViceCoreState.INSTANCE
         .setJurisdictionAuthority(
            StringArgumentType.getString(c, "jurisdiction"),
            StringArgumentType.getString(c, "authorityType"),
            StringArgumentType.getString(c, "institution"),
            actor((class_2168)c.getSource())
         );
      msg(
         (class_2168)c.getSource(),
         ok
            ? "§aAuthority assigned to this exact jurisdiction. §7It now participates in the full federal hierarchy."
            : "§cCould not assign authority. Check that the jurisdiction exists, the institution exists, and the authority type is valid."
      );
      return ok ? 1 : 0;
   }

   private static int clearSubdivisionAuthority(CommandContext<class_2168> c) {
      boolean ok = ViceCoreState.INSTANCE
         .clearJurisdictionAuthority(
            StringArgumentType.getString(c, "subdivisionCode"), StringArgumentType.getString(c, "authorityType"), actor((class_2168)c.getSource())
         );
      msg((class_2168)c.getSource(), ok ? "§aSubdivision authority cleared." : "§cUnknown subdivision/jurisdiction or authority type.");
      return ok ? 1 : 0;
   }

   private static int clearJurisdictionAuthorityCommand(CommandContext<class_2168> c) {
      boolean ok = ViceCoreState.INSTANCE
         .clearJurisdictionAuthority(
            StringArgumentType.getString(c, "jurisdiction"), StringArgumentType.getString(c, "authorityType"), actor((class_2168)c.getSource())
         );
      msg((class_2168)c.getSource(), ok ? "§aJurisdiction authority cleared." : "§cUnknown jurisdiction or authority type.");
      return ok ? 1 : 0;
   }

   private static int listSubdivisionAuthorities(CommandContext<class_2168> c) {
      Map<String, String> authorities = ViceCoreState.INSTANCE.getAuthoritiesFor(StringArgumentType.getString(c, "subdivisionCode"));
      if (authorities.isEmpty()) {
         msg((class_2168)c.getSource(), "§7No local authorities assigned.");
      } else {
         authorities.forEach((type, institution) -> msg((class_2168)c.getSource(), "§e" + type + " §f" + institution));
      }

      return 1;
   }

   private static int listJurisdictionAuthoritiesCommand(CommandContext<class_2168> c) {
      String ref = StringArgumentType.getString(c, "jurisdiction");
      Map<String, String> authorities = ViceCoreState.INSTANCE.getAuthoritiesFor(ref);
      if (authorities.isEmpty()) {
         msg(
            (class_2168)c.getSource(),
            "§7No local authorities assigned to this exact jurisdiction. Use §f/vice jurisdiction resolve <jurisdiction> <authorityType> §7to see inherited/delegated resolution."
         );
      } else {
         authorities.forEach((type, institution) -> msg((class_2168)c.getSource(), "§e" + type + " §f" + institution));
      }

      return 1;
   }

   private static int resolveJurisdiction(CommandContext<class_2168> c) {
      ViceCoreState.ResolveResult result = ViceCoreState.INSTANCE
         .resolveAuthorityForJurisdiction(StringArgumentType.getString(c, "jurisdiction"), StringArgumentType.getString(c, "authorityType"));
      msg((class_2168)c.getSource(), result.toDebugLines());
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

   private static int createTerritoryDraft(CommandContext<class_2168> c) throws CommandSyntaxException {
      class_3222 p = ((class_2168)c.getSource()).method_9207();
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

   private static int createTerritoryDraftWithPurpose(CommandContext<class_2168> c) throws CommandSyntaxException {
      class_3222 p = ((class_2168)c.getSource()).method_9207();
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

   private static int confirmTerritoryDraft(CommandContext<class_2168> c) throws CommandSyntaxException {
      boolean ok = ViceTerritoryService.confirm(((class_2168)c.getSource()).method_9207(), StringArgumentType.getString(c, "territoryId"));
      msg((class_2168)c.getSource(), ok ? "§aTerritory confirmed." : "§cTerritory draft cannot be confirmed. Use /vice territory validate for details.");
      return ok ? 1 : 0;
   }

   private static int cancelTerritoryDraft(CommandContext<class_2168> c) throws CommandSyntaxException {
      boolean ok = ViceTerritoryService.cancel(((class_2168)c.getSource()).method_9207(), StringArgumentType.getString(c, "territoryId"));
      msg((class_2168)c.getSource(), ok ? "§aTerritory draft cancelled." : "§cNo editable draft with that id.");
      return ok ? 1 : 0;
   }

   private static int assignTerritory(CommandContext<class_2168> c) {
      boolean ok = ViceCoreState.INSTANCE
         .assignTerritoryToJurisdiction(
            StringArgumentType.getString(c, "jurisdiction"), StringArgumentType.getString(c, "territoryId"), actor((class_2168)c.getSource())
         );
      msg((class_2168)c.getSource(), ok ? "§aTerritory now matches that Core jurisdiction/subdivision." : "§cUnknown jurisdiction or territory.");
      return ok ? 1 : 0;
   }

   private static int createAuthority(CommandContext<class_2168> c) throws CommandSyntaxException {
      class_3222 p = ((class_2168)c.getSource()).method_9207();
      ViceCoreState.Institution authority = ViceCoreState.INSTANCE
         .createAuthority(
            StringArgumentType.getString(c, "jurisdiction"),
            StringArgumentType.getString(c, "type"),
            StringArgumentType.getString(c, "displayName"),
            p.method_5667(),
            actor((class_2168)c.getSource()),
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

   private static int setVat(CommandContext<class_2168> c) {
      boolean ok = ViceCoreState.INSTANCE
         .setJurisdictionVat(StringArgumentType.getString(c, "jurisdiction"), DoubleArgumentType.getDouble(c, "rate"), actor((class_2168)c.getSource()));
      msg((class_2168)c.getSource(), ok ? "§aVAT set for Core jurisdiction." : "§cUnknown jurisdiction or invalid VAT rate.");
      return ok ? 1 : 0;
   }

   private static int setTreasury(CommandContext<class_2168> c) {
      String jurisdiction = StringArgumentType.getString(c, "jurisdiction");
      String account = StringArgumentType.getString(c, "account");
      ViceCoreState.Jurisdiction j = ViceCoreState.INSTANCE.findJurisdiction(jurisdiction);
      if (j == null) {
         msg((class_2168)c.getSource(), "§cUnknown jurisdiction.");
         return 0;
      } else if (!validateTreasuryAccount(account, j.governingInstitutionId)) {
         msg((class_2168)c.getSource(), "§cInvalid treasury account '" + account + "'. Economy could not find it or it is not eligible as a treasury account.");
         return 0;
      } else {
         boolean ok = ViceCoreState.INSTANCE.setJurisdictionTreasury(jurisdiction, account, actor((class_2168)c.getSource()));
         msg((class_2168)c.getSource(), ok ? "§aTreasury account set for Core jurisdiction." : "§cUnknown jurisdiction or invalid account number.");
         return ok ? 1 : 0;
      }
   }

   private static int showTreasury(CommandContext<class_2168> c) {
      ViceCoreState.Jurisdiction j = ViceCoreState.INSTANCE.findJurisdiction(StringArgumentType.getString(c, "jurisdiction"));
      if (j == null) {
         msg((class_2168)c.getSource(), "§cUnknown jurisdiction.");
         return 0;
      } else {
         msg(
            (class_2168)c.getSource(),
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

   private static void listStates(class_2168 source) {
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

   private static void listJurisdictions(class_2168 source) {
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

   private static void listAuthorities(class_2168 source, String jurisdictionRef) {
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

   public static boolean isAdmin(class_2168 source) {
      return class_2170.method_71774(class_2170.field_31839).method_75032(source);
   }

   private static CompletableFuture<Suggestions> suggestInstitutionIds(CommandContext<class_2168> ctx, SuggestionsBuilder builder) {
      ViceCoreState.INSTANCE.institutions.keySet().forEach(builder::suggest);
      return builder.buildFuture();
   }

   private static CompletableFuture<Suggestions> suggestCapabilities(CommandContext<class_2168> ctx, SuggestionsBuilder builder) {
      ViceCoreState.INSTANCE.integrationRegistry.capabilities.keySet().forEach(builder::suggest);
      return builder.buildFuture();
   }

   private static CompletableFuture<Suggestions> suggestJurisdictionCodes(CommandContext<class_2168> ctx, SuggestionsBuilder builder) {
      ViceCoreState.INSTANCE.jurisdictionCodes().forEach(builder::suggest);
      return builder.buildFuture();
   }

   private static CompletableFuture<Suggestions> suggestJurisdictionRefs(CommandContext<class_2168> ctx, SuggestionsBuilder builder) {
      ViceCoreState.INSTANCE.jurisdictionRefs().forEach(builder::suggest);
      return builder.buildFuture();
   }

   private static CompletableFuture<Suggestions> suggestSubdivisionKinds(CommandContext<class_2168> ctx, SuggestionsBuilder builder) {
      for (String kind : List.of("region", "city", "municipality")) {
         builder.suggest(kind);
      }

      return builder.buildFuture();
   }

   private static CompletableFuture<Suggestions> suggestAuthorityTypes(CommandContext<class_2168> ctx, SuggestionsBuilder builder) {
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

   private static CompletableFuture<Suggestions> suggestHelpAddons(CommandContext<class_2168> ctx, SuggestionsBuilder builder) {
      for (String addon : List.of("core", "economy", "mobile", "identity", "tax", "shops")) {
         builder.suggest(addon);
      }

      return builder.buildFuture();
   }

   private static void coreHelp(class_2168 source, String addon, int page) {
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

   private static int whereAmI(class_3222 player) {
      ViceLocationApi.ViceLocationInfo info = ViceLocationApi.getLocationAt(player.method_64396().method_9225(), player.method_24515());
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

   private static int locationDebug(class_3222 player) {
      ViceLocationApi.ViceLocationInfo info = ViceLocationApi.getLocationAt(player.method_64396().method_9225(), player.method_24515());
      StringBuilder out = new StringBuilder("§bVICE Location Debug\n");
      out.append("§7Raw: §f")
         .append(player.method_24515().method_10263())
         .append(" ")
         .append(player.method_24515().method_10264())
         .append(" ")
         .append(player.method_24515().method_10260())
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

   private static String normalizeRightTarget(class_2168 source, String target) {
      if (!target.startsWith("player:") && !target.startsWith("institution:") && !target.startsWith("tier:")) {
         try {
            ViceCoreState.EmployeeTier.valueOf(target.toUpperCase());
            return "tier:" + target.toUpperCase();
         } catch (Exception ignored) {
            class_3222 online = source.method_9211().method_3760().method_14566(target);
            if (online != null) {
               return "player:" + online.method_5667();
            } else {
               return target.contains("-") ? "institution:" + target : "player:" + target;
            }
         }
      } else {
         return target;
      }
   }

   private static int transferSpecificOwnershipCommand(CommandContext<class_2168> c) {
      String type = StringArgumentType.getString(c, "type");
      String id = StringArgumentType.getString(c, "id");
      String toPlayer = StringArgumentType.getString(c, "toPlayer");
      ViceOwnershipTransferService.TransferResult result = ViceOwnershipTransferService.transfer((class_2168)c.getSource(), type, id, toPlayer);
      msg((class_2168)c.getSource(), result.message());
      if (result.success()) {
         msg((class_2168)c.getSource(), "§7Fields changed: §f" + result.fieldsChanged());
      }

      return result.success() ? 1 : 0;
   }

   private static int transferPlayerOwnershipCommand(CommandContext<class_2168> c) {
      String fromUuid = StringArgumentType.getString(c, "fromUuid");
      String toUuid = StringArgumentType.getString(c, "toUuid");

      try {
         UUID from = UUID.fromString(fromUuid.replace("player:", ""));
         UUID to = UUID.fromString(toUuid.replace("player:", ""));
         boolean admin = isAdmin((class_2168)c.getSource());
         boolean currentOwner = false;

         try {
            currentOwner = ((class_2168)c.getSource()).method_9207().method_5667().equals(from);
         } catch (Exception var8) {
         }

         if (!admin && !currentOwner) {
            msg((class_2168)c.getSource(), "§cOnly admins or the current owner UUID can transfer ownership.");
            return 0;
         } else {
            VicePlayerMigrationService.MigrationReport report = VicePlayerMigrationService.migrate(
               ((class_2168)c.getSource()).method_9211(), from.toString(), to.toString()
            );
            msg((class_2168)c.getSource(), "§aVICE ownership transfer complete: §f" + from + " §7→ §f" + to);
            msg((class_2168)c.getSource(), report.toChatLine());
            return 1;
         }
      } catch (Exception e) {
         msg((class_2168)c.getSource(), "§cVICE ownership transfer failed: §f" + e.getMessage());
         return 0;
      }
   }

   private static int migratePlayerUuidCommand(CommandContext<class_2168> c) {
      String oldUuid = StringArgumentType.getString(c, "oldUuid");
      String newUuid = StringArgumentType.getString(c, "newUuid");

      try {
         VicePlayerMigrationService.MigrationReport report = VicePlayerMigrationService.migrate(((class_2168)c.getSource()).method_9211(), oldUuid, newUuid);
         msg((class_2168)c.getSource(), report.toChatLine());
         msg(
            (class_2168)c.getSource(),
            "§eAlso copy/rename vanilla playerdata, stats, and advancements files if you need inventory/XP too. Restart the server after verifying the migration."
         );
         return 1;
      } catch (Exception e) {
         msg((class_2168)c.getSource(), "§cVICE player UUID migration failed: §f" + e.getMessage());
         return 0;
      }
   }

   private static String actor(class_2168 source) {
      try {
         return source.method_9207().method_5667().toString();
      } catch (Exception e) {
         return "system";
      }
   }

   private static String n(String value) {
      return value != null && !value.isBlank() ? value : "-";
   }

   private static void msg(class_2168 source, String message) {
      source.method_9226(() -> class_2561.method_43470(message), false);
   }

   private static void msg(class_3222 player, String message) {
      player.method_7353(class_2561.method_43470(message), false);
   }
}
