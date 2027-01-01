package com.leon.viceidentity;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.leon.vicecore.ViceCoreState;
import com.leon.vicecore.api.ViceAuthorityService;
import com.leon.vicecore.api.ViceGameplayAuthorityService;
import com.leon.vicecore.api.ViceInstitutionApi;
import com.leon.vicecore.api.ViceIntegrationApi;
import com.leon.vicecore.api.ViceJurisdictionService;
import com.leon.vicecore.api.ViceLocationApi;
import com.leon.vicecore.api.ViceNotificationService;
import com.leon.vicecore.api.ViceNumberRegistry;
import com.leon.vicecore.beta.ViceExpansion072State;
import com.leon.vicecore.storage.ViceAtomicStorage;
import com.leon.vicecore.storage.ViceWorldStorage;
import com.leon.viceproperty.AddressState;
import com.leon.viceproperty.api.ViceAddressApi;
import com.leon.vicetax.TaxAuthorityAddon;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.class_1268;
import net.minecraft.class_1269;
import net.minecraft.class_1657;
import net.minecraft.class_1747;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1922;
import net.minecraft.class_1937;
import net.minecraft.class_2168;
import net.minecraft.class_2170;
import net.minecraft.class_2248;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_2378;
import net.minecraft.class_2487;
import net.minecraft.class_2540;
import net.minecraft.class_2561;
import net.minecraft.class_2680;
import net.minecraft.class_2741;
import net.minecraft.class_2746;
import net.minecraft.class_2769;
import net.minecraft.class_2960;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_3965;
import net.minecraft.class_5218;
import net.minecraft.class_5321;
import net.minecraft.class_5819;
import net.minecraft.class_7923;
import net.minecraft.class_7924;
import net.minecraft.class_8710;
import net.minecraft.class_9139;
import net.minecraft.class_9262;
import net.minecraft.class_9279;
import net.minecraft.class_9302;
import net.minecraft.class_9334;
import net.minecraft.class_1792.class_1793;
import net.minecraft.class_2689.class_2690;
import net.minecraft.class_4970.class_2251;
import net.minecraft.class_8710.class_9154;
import net.minecraft.server.MinecraftServer;

public class IdentitySystemMod implements ModInitializer {
   public static final String MOD_ID = "vice-identity";
   public static final String MOD_VERSION = "0.7.2-beta";
   public static final String API_VERSION = "0.7.2-beta";
   public static final String REQUIRED_CORE_VERSION = "0.7.2-beta";
   public static final class_2960 DOCUMENT_VIEW_PACKET_ID = id("document_view");
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   public static final class_1792 PASSPORT = new IdentitySystemMod.DocumentItem(
      new class_1793().method_63686(class_5321.method_29179(class_7924.field_41197, id("passport")))
   );
   public static final class_1792 NATIONAL_ID = new IdentitySystemMod.DocumentItem(
      new class_1793().method_63686(class_5321.method_29179(class_7924.field_41197, id("national_id")))
   );
   public static final Map<String, class_1792> PASSPORT_ITEMS = new HashMap<>();
   public static final Map<String, class_1792> ID_ITEMS = new HashMap<>();
   public static final class_2248 IDENTITY_VERIFIER = new class_2248(
      class_2251.method_9637().method_9632(2.0F).method_63500(class_5321.method_29179(class_7924.field_41254, id("identity_verifier")))
   );
   public static final IdentitySystemMod.BorderGateBlock BORDER_GATE = new IdentitySystemMod.BorderGateBlock(
      class_2251.method_9637().method_9632(2.0F).method_9640().method_63500(class_5321.method_29179(class_7924.field_41254, id("border_gate")))
   );
   public static IdentitySystemMod.IdentityState STATE = new IdentitySystemMod.IdentityState();
   public static IdentitySystemMod.EntryExitState ENTRY_EXIT = new IdentitySystemMod.EntryExitState();
   private static MinecraftServer SERVER;

   public void onInitialize() {
      System.out.println("[VICE Identity] Registered identity provider");
      ViceIntegrationApi.registerProvider("identity", "vice-identity", "0.7.2-beta");
      ViceIntegrationApi.registerCapability("document_issuer", "vice-identity", "Can issue identity documents");
      ViceIntegrationApi.registerCapability("border_authority", "vice-identity", "Can manage border controls");
      ViceIntegrationApi.registerNumberProvider("identity.document_number", "vice-identity", "Gameplay-facing passport and national ID numbers", false);
      ViceIntegrationApi.registerCommandSubtree("/vice identity /vice passport /vice document /vice border", "vice-identity");
      PayloadTypeRegistry.playS2C().register(IdentitySystemMod.DocumentViewPayload.ID, IdentitySystemMod.DocumentViewPayload.CODEC);
      class_2378.method_10230(class_7923.field_41178, id("passport"), PASSPORT);
      class_2378.method_10230(class_7923.field_41178, id("national_id"), NATIONAL_ID);
      registerDocumentTextureItems();
      class_2378.method_10230(class_7923.field_41175, id("identity_verifier"), IDENTITY_VERIFIER);
      class_2378.method_10230(
         class_7923.field_41178,
         id("identity_verifier"),
         new class_1747(IDENTITY_VERIFIER, new class_1793().method_63686(class_5321.method_29179(class_7924.field_41197, id("identity_verifier"))))
      );
      class_2378.method_10230(class_7923.field_41175, id("border_gate"), BORDER_GATE);
      class_2378.method_10230(
         class_7923.field_41178,
         id("border_gate"),
         new class_1747(BORDER_GATE, new class_1793().method_63686(class_5321.method_29179(class_7924.field_41197, id("border_gate"))))
      );
      CommandRegistrationCallback.EVENT.register((CommandRegistrationCallback)(dispatcher, registryAccess, environment) -> registerCommands(dispatcher));
      UseBlockCallback.EVENT.register((UseBlockCallback)(player, world, hand, hit) -> {
         if (world.method_8608()) {
            return class_1269.field_5811;
         }

         if (hand != class_1268.field_5808) {
            return class_1269.field_5811;
         }

         class_2248 block = world.method_8320(hit.method_17777()).method_26204();
         if (block != IDENTITY_VERIFIER && block != BORDER_GATE) {
            return class_1269.field_5811;
         }

         if (player instanceof class_3222 sp) {
            ensureLoaded(((class_3218)world).method_8503());
            rememberPlayer(sp);
            class_1799 stack = player.method_5998(hand);
            IdentitySystemMod.Doc doc = docFromStack(stack);
            if (doc == null) {
               sp.method_7353(class_2561.method_43470("§cHold a passport or national ID."), false);
               return class_1269.field_5812;
            }

            IdentitySystemMod.VerifyResult r = block == BORDER_GATE ? verifyForBorder(doc, sp, hit.method_17777()) : verify(doc, sp.method_5667(), false);
            printVerification(sp, r, block == BORDER_GATE);
            if (block == BORDER_GATE && r.allowed) {
               IdentitySystemMod.BorderGateBlock.pulse((class_3218)world, hit.method_17777());
            }

            return class_1269.field_5812;
         } else {
            return class_1269.field_5812;
         }
      });
   }

   private static class_2960 id(String path) {
      return class_2960.method_60655("vice-identity", path);
   }

   private static void registerDocumentTextureItems() {
      PASSPORT_ITEMS.put("DEFAULT", PASSPORT);
      ID_ITEMS.put("DEFAULT", NATIONAL_ID);

      for (String code : List.of("DE", "HR", "PL", "SR")) {
         class_1792 p = new IdentitySystemMod.DocumentItem(
            new class_1793().method_63686(class_5321.method_29179(class_7924.field_41197, id("passport_" + code.toLowerCase(Locale.ROOT))))
         );
         class_2378.method_10230(class_7923.field_41178, id("passport_" + code.toLowerCase(Locale.ROOT)), p);
         PASSPORT_ITEMS.put(code, p);
         class_1792 i = new IdentitySystemMod.DocumentItem(
            new class_1793().method_63686(class_5321.method_29179(class_7924.field_41197, id("idcard_" + code.toLowerCase(Locale.ROOT))))
         );
         class_2378.method_10230(class_7923.field_41178, id("idcard_" + code.toLowerCase(Locale.ROOT)), i);
         ID_ITEMS.put(code, i);
      }
   }

   private static void registerCommands(CommandDispatcher<class_2168> d) {
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247("identity-state")
                  .then(
                     ((LiteralArgumentBuilder)class_2170.method_9247("create").requires(IdentitySystemMod::isAdmin))
                        .then(
                           class_2170.method_9244("code", StringArgumentType.word())
                              .then(
                                 class_2170.method_9244("headPlayer", StringArgumentType.word())
                                    .then(class_2170.method_9244("name", StringArgumentType.greedyString()).executes(c -> {
                                       class_3222 p = ((class_2168)c.getSource()).method_9207();
                                       ensureLoaded(((class_2168)c.getSource()).method_9211());
                                       String code = StringArgumentType.getString(c, "code").toUpperCase(Locale.ROOT);
                                       String name = StringArgumentType.getString(c, "name");
                                       IdentitySystemMod.PlayerRef head = resolvePlayer(
                                          ((class_2168)c.getSource()).method_9211(), StringArgumentType.getString(c, "headPlayer")
                                       );
                                       if (head == null) {
                                          msg(p, "§cUnknown player. They must have joined this world at least once.");
                                          return 0;
                                       } else if (STATE.states.containsKey(code)) {
                                          msg(p, "§cState exists.");
                                          return 0;
                                       } else {
                                          IdentitySystemMod.State s = new IdentitySystemMod.State();
                                          s.code = code;
                                          s.name = name;
                                          s.headUuid = head.uuid.toString();
                                          s.headName = head.name;
                                          STATE.states.put(code, s);
                                          ViceCoreState.Institution inst = ViceJurisdictionService.createState(
                                             code, name, head.uuid, head.name, p.method_5845()
                                          );
                                          s.coreEntityId = inst.id;
                                          save();
                                          msg(p, "§aCreated state §f" + name + " §7(" + code + ") §awith head §f" + s.headName);
                                          return 1;
                                       }
                                    }))
                              )
                        )
                  ))
               .then(
                  class_2170.method_9247("official")
                     .then(
                        class_2170.method_9247("add")
                           .then(
                              class_2170.method_9244("code", StringArgumentType.word())
                                 .then(
                                    class_2170.method_9244("player", StringArgumentType.word())
                                       .then(class_2170.method_9244("role", StringArgumentType.word()).executes(c -> {
                                          class_3222 p = ((class_2168)c.getSource()).method_9207();
                                          ensureLoaded(((class_2168)c.getSource()).method_9211());
                                          String code = StringArgumentType.getString(c, "code").toUpperCase(Locale.ROOT);
                                          IdentitySystemMod.State s = STATE.states.get(code);
                                          if (s == null) {
                                             msg(p, "§cUnknown state.");
                                             return 0;
                                          } else if (!canAdminState(p, s)) {
                                             msg(p, "§cNot authorized for this state.");
                                             return 0;
                                          } else {
                                             IdentitySystemMod.PlayerRef target = resolvePlayer(
                                                ((class_2168)c.getSource()).method_9211(), StringArgumentType.getString(c, "player")
                                             );
                                             if (target == null) {
                                                msg(p, "§cUnknown player. They must have joined this world at least once.");
                                                return 0;
                                             } else {
                                                s.roles.put(target.uuid.toString(), StringArgumentType.getString(c, "role").toUpperCase(Locale.ROOT));
                                                save();
                                                msg(p, "§aAuthorized §f" + target.name + " §aas §f" + StringArgumentType.getString(c, "role"));
                                                return 1;
                                             }
                                          }
                                       }))
                                 )
                           )
                     )
               ))
            .then(
               ((LiteralArgumentBuilder)class_2170.method_9247("blacklist")
                     .then(
                        class_2170.method_9247("add")
                           .then(
                              class_2170.method_9244("code", StringArgumentType.word())
                                 .then(
                                    class_2170.method_9244("player", StringArgumentType.word())
                                       .then(class_2170.method_9244("reason", StringArgumentType.greedyString()).executes(c -> {
                                          class_3222 p = ((class_2168)c.getSource()).method_9207();
                                          ensureLoaded(((class_2168)c.getSource()).method_9211());
                                          IdentitySystemMod.State s = STATE.states.get(StringArgumentType.getString(c, "code").toUpperCase(Locale.ROOT));
                                          if (s == null) {
                                             msg(p, "§cUnknown state.");
                                             return 0;
                                          } else if (!canPoliceState(p, s)) {
                                             msg(p, "§cNot authorized.");
                                             return 0;
                                          } else {
                                             IdentitySystemMod.PlayerRef target = resolvePlayer(
                                                ((class_2168)c.getSource()).method_9211(), StringArgumentType.getString(c, "player")
                                             );
                                             if (target == null) {
                                                msg(p, "§cUnknown player. They must have joined this world at least once.");
                                                return 0;
                                             } else {
                                                s.blacklist.put(target.uuid.toString(), StringArgumentType.getString(c, "reason"));
                                                save();
                                                msg(p, "§aBlacklisted §f" + target.name + " §ain §f" + s.code);
                                                return 1;
                                             }
                                          }
                                       }))
                                 )
                           )
                     ))
                  .then(
                     class_2170.method_9247("remove")
                        .then(
                           class_2170.method_9244("code", StringArgumentType.word())
                              .then(class_2170.method_9244("player", StringArgumentType.word()).executes(c -> {
                                 class_3222 p = ((class_2168)c.getSource()).method_9207();
                                 ensureLoaded(((class_2168)c.getSource()).method_9211());
                                 IdentitySystemMod.State s = STATE.states.get(StringArgumentType.getString(c, "code").toUpperCase(Locale.ROOT));
                                 if (s == null) {
                                    msg(p, "§cUnknown state.");
                                    return 0;
                                 } else if (!canPoliceState(p, s)) {
                                    msg(p, "§cNot authorized.");
                                    return 0;
                                 } else {
                                    IdentitySystemMod.PlayerRef target = resolvePlayer(
                                       ((class_2168)c.getSource()).method_9211(), StringArgumentType.getString(c, "player")
                                    );
                                    if (target == null) {
                                       msg(p, "§cUnknown player. They must have joined this world at least once.");
                                       return 0;
                                    } else {
                                       s.blacklist.remove(target.uuid.toString());
                                       save();
                                       msg(p, "§aRemoved blacklist entry.");
                                       return 1;
                                    }
                                 }
                              }))
                        )
                  )
            )
      );
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247("identity-state")
               .then(
                  ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247("treasury")
                              .requires(IdentitySystemMod::isAdmin))
                           .then(
                              class_2170.method_9247("set")
                                 .then(
                                    class_2170.method_9244("state", StringArgumentType.string())
                                       .then(class_2170.method_9244("account", StringArgumentType.word()).executes(c -> {
                                          class_3222 p = ((class_2168)c.getSource()).method_9207();
                                          ensureLoaded(((class_2168)c.getSource()).method_9211());
                                          String stateKey = normalizeStateKey(StringArgumentType.getString(c, "state"));
                                          IdentitySystemMod.State s = STATE.states.get(stateKey);
                                          if (s == null) {
                                             msg(p, "§cUnknown state.");
                                             return 0;
                                          } else if (!canAdminState(p, s)) {
                                             msg(p, "§cNot authorized for this state.");
                                             return 0;
                                          } else {
                                             s.treasuryAccount = StringArgumentType.getString(c, "account");
                                             save();
                                             msg(p, "§aTreasury account for §f" + s.name + " §aset to §f" + s.treasuryAccount);
                                             return 1;
                                          }
                                       }))
                                 )
                           ))
                        .then(class_2170.method_9247("clear").then(class_2170.method_9244("state", StringArgumentType.string()).executes(c -> {
                           class_3222 p = ((class_2168)c.getSource()).method_9207();
                           ensureLoaded(((class_2168)c.getSource()).method_9211());
                           String stateKey = normalizeStateKey(StringArgumentType.getString(c, "state"));
                           IdentitySystemMod.State s = STATE.states.get(stateKey);
                           if (s == null) {
                              msg(p, "§cUnknown state.");
                              return 0;
                           } else if (!canAdminState(p, s)) {
                              msg(p, "§cNot authorized for this state.");
                              return 0;
                           } else {
                              s.treasuryAccount = "";
                              save();
                              msg(p, "§aTreasury account cleared for §f" + s.name);
                              return 1;
                           }
                        }))))
                     .then(
                        class_2170.method_9247("list")
                           .executes(
                              c -> {
                                 class_3222 p = ((class_2168)c.getSource()).method_9207();
                                 ensureLoaded(((class_2168)c.getSource()).method_9211());

                                 for (IdentitySystemMod.State s : STATE.states.values()) {
                                    msg(
                                       p,
                                       "§e"
                                          + s.code
                                          + " §7"
                                          + s.name
                                          + " §fTreasury: §b"
                                          + (s.treasuryAccount != null && !s.treasuryAccount.isBlank() ? s.treasuryAccount : "not set")
                                    );
                                 }

                                 return 1;
                              }
                           )
                     )
               ))
            .then(
               ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247("vat").requires(IdentitySystemMod::isAdmin))
                        .then(
                           class_2170.method_9247("set")
                              .then(
                                 class_2170.method_9244("state", StringArgumentType.string())
                                    .then(class_2170.method_9244("rate", DoubleArgumentType.doubleArg(0.0, 100.0)).executes(c -> {
                                       class_3222 p = ((class_2168)c.getSource()).method_9207();
                                       ensureLoaded(((class_2168)c.getSource()).method_9211());
                                       String stateKey = normalizeStateKey(StringArgumentType.getString(c, "state"));
                                       IdentitySystemMod.State s = STATE.states.get(stateKey);
                                       if (s == null) {
                                          msg(p, "§cUnknown state.");
                                          return 0;
                                       } else if (!canAdminState(p, s)) {
                                          msg(p, "§cNot authorized for this state.");
                                          return 0;
                                       } else {
                                          double rate = DoubleArgumentType.getDouble(c, "rate");
                                          s.vatRate = rate;
                                          save();
                                          msg(p, "§aVAT for §f" + s.name + " §aset to §f" + rate + "%");
                                          return 1;
                                       }
                                    }))
                              )
                        ))
                     .then(class_2170.method_9247("clear").then(class_2170.method_9244("state", StringArgumentType.string()).executes(c -> {
                        class_3222 p = ((class_2168)c.getSource()).method_9207();
                        ensureLoaded(((class_2168)c.getSource()).method_9211());
                        String stateKey = normalizeStateKey(StringArgumentType.getString(c, "state"));
                        IdentitySystemMod.State s = STATE.states.get(stateKey);
                        if (s == null) {
                           msg(p, "§cUnknown state.");
                           return 0;
                        } else if (!canAdminState(p, s)) {
                           msg(p, "§cNot authorized for this state.");
                           return 0;
                        } else {
                           s.vatRate = 0.0;
                           save();
                           msg(p, "§aVAT cleared for §f" + s.name);
                           return 1;
                        }
                     }))))
                  .then(
                     class_2170.method_9247("list")
                        .executes(
                           c -> {
                              class_3222 p = ((class_2168)c.getSource()).method_9207();
                              ensureLoaded(((class_2168)c.getSource()).method_9211());

                              for (IdentitySystemMod.State s : STATE.states.values()) {
                                 msg(
                                    p,
                                    "§e"
                                       + s.code
                                       + " §7"
                                       + s.name
                                       + " §fVAT: §b"
                                       + s.vatRate
                                       + "% §7Treasury: "
                                       + (s.treasuryAccount != null && !s.treasuryAccount.isBlank() ? s.treasuryAccount : "not set")
                                 );
                              }

                              return 1;
                           }
                        )
                  )
            )
      );
      d.register(
         (LiteralArgumentBuilder)class_2170.method_9247("passport")
            .then(
               class_2170.method_9247("issue")
                  .then(
                     class_2170.method_9244("state", StringArgumentType.word())
                        .then(
                           class_2170.method_9244("player", StringArgumentType.word())
                              .then(
                                 class_2170.method_9244("dob", StringArgumentType.word())
                                    .then(
                                       class_2170.method_9244("years", IntegerArgumentType.integer(1, 50))
                                          .then(class_2170.method_9244("authority", StringArgumentType.greedyString()).executes(c -> {
                                             try {
                                                return issueDoc(c, "PASSPORT");
                                             } catch (Exception e) {
                                                ((class_2168)c.getSource()).method_9213(class_2561.method_43470("Failed to issue passport: " + e.getMessage()));
                                                return 0;
                                             }
                                          }))
                                    )
                              )
                        )
                  )
            )
      );
      d.register(
         (LiteralArgumentBuilder)class_2170.method_9247("nationalid")
            .then(
               class_2170.method_9247("issue")
                  .then(
                     class_2170.method_9244("state", StringArgumentType.word())
                        .then(
                           class_2170.method_9244("player", StringArgumentType.word())
                              .then(
                                 class_2170.method_9244("dob", StringArgumentType.word())
                                    .then(
                                       class_2170.method_9244("years", IntegerArgumentType.integer(1, 50))
                                          .then(class_2170.method_9244("authority", StringArgumentType.greedyString()).executes(c -> {
                                             try {
                                                return issueDoc(c, "ID");
                                             } catch (Exception e) {
                                                ((class_2168)c.getSource()).method_9213(class_2561.method_43470("Failed to issue ID: " + e.getMessage()));
                                                return 0;
                                             }
                                          }))
                                    )
                              )
                        )
                  )
            )
      );
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247("authority")
               .then(
                  class_2170.method_9247("create")
                     .then(
                        class_2170.method_9244("state", StringArgumentType.word())
                           .then(
                              class_2170.method_9244("type", StringArgumentType.word())
                                 .then(
                                    class_2170.method_9244("name", StringArgumentType.greedyString())
                                       .executes(
                                          c -> {
                                             class_3222 p = ((class_2168)c.getSource()).method_9207();
                                             ensureLoaded(((class_2168)c.getSource()).method_9211());
                                             IdentitySystemMod.State s = STATE.states.get(StringArgumentType.getString(c, "state").toUpperCase(Locale.ROOT));
                                             if (s == null) {
                                                msg(p, "§cUnknown state.");
                                                return 0;
                                             } else if (!canAdminState(p, s)) {
                                                msg(p, "§cOnly the head of state or admins can create authorities.");
                                                return 0;
                                             } else {
                                                String name = StringArgumentType.getString(c, "name");
                                                String key = name.toUpperCase(Locale.ROOT);
                                                if (s.authorities.containsKey(key)) {
                                                   msg(p, "§cAuthority already exists.");
                                                   return 0;
                                                } else {
                                                   IdentitySystemMod.Authority a = new IdentitySystemMod.Authority();
                                                   a.name = name;
                                                   a.type = StringArgumentType.getString(c, "type").toUpperCase(Locale.ROOT);
                                                   ViceCoreState.Institution coreAuthority = ViceAuthorityService.createAuthority(
                                                      s.code, a.type, name, p.method_5667(), p.method_5845(), "vice-identity"
                                                   );
                                                   if (coreAuthority == null) {
                                                      msg(p, "§cCould not create Core authority.");
                                                      return 0;
                                                   } else {
                                                      a.coreEntityId = coreAuthority.id;
                                                      s.authorities.put(key, a);
                                                      save();
                                                      msg(
                                                         p,
                                                         "§aCreated Core authority §f"
                                                            + name
                                                            + " §7("
                                                            + coreAuthority.metadata.getOrDefault("authorityType", a.type)
                                                            + ") §afor §f"
                                                            + s.code
                                                      );
                                                      return 1;
                                                   }
                                                }
                                             }
                                          }
                                       )
                                 )
                           )
                     )
               ))
            .then(
               class_2170.method_9247("assign")
                  .then(
                     class_2170.method_9244("state", StringArgumentType.word())
                        .then(
                           class_2170.method_9244("player", StringArgumentType.word())
                              .then(
                                 class_2170.method_9244("role", StringArgumentType.word())
                                    .then(class_2170.method_9244("authority", StringArgumentType.greedyString()).executes(c -> {
                                       class_3222 p = ((class_2168)c.getSource()).method_9207();
                                       ensureLoaded(((class_2168)c.getSource()).method_9211());
                                       IdentitySystemMod.State s = STATE.states.get(StringArgumentType.getString(c, "state").toUpperCase(Locale.ROOT));
                                       if (s == null) {
                                          msg(p, "§cUnknown state.");
                                          return 0;
                                       }

                                       if (!canAdminState(p, s)) {
                                          msg(p, "§cOnly the head of state or admins can assign authority members.");
                                          return 0;
                                       }

                                       IdentitySystemMod.Authority a = findAuthority(s, StringArgumentType.getString(c, "authority"));
                                       if (a == null) {
                                          msg(p, "§cUnknown authority.");
                                          return 0;
                                       }

                                       IdentitySystemMod.PlayerRef target = resolvePlayer(
                                          ((class_2168)c.getSource()).method_9211(), StringArgumentType.getString(c, "player")
                                       );
                                       if (target == null) {
                                          msg(p, "§cUnknown player. They must have joined this world at least once.");
                                          return 0;
                                       }

                                       a.members.put(target.uuid.toString(), StringArgumentType.getString(c, "role").toUpperCase(Locale.ROOT));
                                       if (a.coreEntityId != null && !a.coreEntityId.isBlank()) {
                                          ViceInstitutionApi.addEmployee(a.coreEntityId, target.uuid, ViceCoreState.EmployeeTier.OFFICER, p.method_5845());
                                       }

                                       save();
                                       msg(p, "§aAssigned §f" + target.name + " §ato §f" + a.name + " §aas §f" + StringArgumentType.getString(c, "role"));
                                       return 1;
                                    }))
                              )
                        )
                  )
            )
      );
      d.register((LiteralArgumentBuilder)class_2170.method_9247("idverify").then(class_2170.method_9244("document", StringArgumentType.word()).executes(c -> {
         class_3222 p = ((class_2168)c.getSource()).method_9207();
         ensureLoaded(((class_2168)c.getSource()).method_9211());
         if (!hasInternet(p)) {
            msg(p, "§cInternet required for database verification.");
            return 0;
         } else {
            String no = StringArgumentType.getString(c, "document").toUpperCase(Locale.ROOT);
            IdentitySystemMod.Doc doc = STATE.documents.get(no);
            if (doc == null) {
               msg(p, "§cINVALID");
               return 0;
            } else {
               boolean passport = doc.type.equals("PASSPORT");
               boolean domestic = doc.uuid.equals(p.method_5667().toString()) || sameStateCitizen(p, doc.state);
               if (!passport && !domestic) {
                  msg(p, "§cForeign national IDs cannot be verified by citizens of another state.");
                  return 0;
               } else {
                  IdentitySystemMod.VerifyResult r = verify(doc, p.method_5667(), false);
                  msg(p, r.publicStatus());
                  return r.valid ? 1 : 0;
               }
            }
         }
      })));
      d.register((LiteralArgumentBuilder)class_2170.method_9247("document").then(class_2170.method_9247("view").executes(c -> {
         class_3222 p = ((class_2168)c.getSource()).method_9207();
         ensureLoaded(((class_2168)c.getSource()).method_9211());
         IdentitySystemMod.Doc doc = docFromStack(p.method_6047());
         if (doc == null) {
            doc = docFromStack(p.method_6079());
         }

         if (doc == null) {
            msg(p, "§cHold a passport or national ID.");
            return 0;
         } else {
            p.method_31548().method_7394(bookFor(doc, "Document View"));
            msg(p, "§aCreated readable document book copy.");
            return 1;
         }
      })));
      d.register(
         (LiteralArgumentBuilder)class_2170.method_9247("document")
            .then(class_2170.method_9247("give").then(class_2170.method_9244("document", StringArgumentType.word()).executes(c -> {
               class_3222 p = ((class_2168)c.getSource()).method_9207();
               ensureLoaded(((class_2168)c.getSource()).method_9211());
               rememberPlayer(p);
               String no = StringArgumentType.getString(c, "document").toUpperCase(Locale.ROOT);
               IdentitySystemMod.Doc doc = STATE.documents.get(no);
               if (doc == null) {
                  msg(p, "§cUnknown document.");
                  return 0;
               } else if (!doc.uuid.equals(p.method_5667().toString()) && !isAdmin((class_2168)c.getSource())) {
                  msg(p, "§cThis document does not belong to you.");
                  return 0;
               } else {
                  p.method_31548().method_7394(stackFor(doc));
                  msg(p, "§aIssued physical copy of §f" + doc.number);
                  return 1;
               }
            })))
      );
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247("border")
                  .then(class_2170.method_9247("bind").then(class_2170.method_9244("state", StringArgumentType.word()).executes(c -> {
                     class_3222 p = ((class_2168)c.getSource()).method_9207();
                     ensureLoaded(((class_2168)c.getSource()).method_9211());
                     IdentitySystemMod.State s = STATE.states.get(StringArgumentType.getString(c, "state").toUpperCase(Locale.ROOT));
                     if (s == null) {
                        msg(p, "§cUnknown state.");
                        return 0;
                     } else if (!canPoliceState(p, s)) {
                        msg(p, "§cNot authorized to manage border gates for this state.");
                        return 0;
                     } else {
                        class_3965 hit = (class_3965)p.method_5745(6.0, 0.0F, false);
                        if (((class_2168)c.getSource()).method_9225().method_8320(hit.method_17777()).method_26204() != BORDER_GATE) {
                           msg(p, "§cLook at a border gate.");
                           return 0;
                        } else {
                           STATE.gates.put(posKey(((class_2168)c.getSource()).method_9225(), hit.method_17777()), s.code);
                           save();
                           msg(p, "§aBorder gate bound to §f" + s.name + " §7(" + s.code + ")");
                           return 1;
                        }
                     }
                  }))))
               .then(
                  class_2170.method_9247("requirevisa")
                     .then(
                        class_2170.method_9244("state", StringArgumentType.word())
                           .then(
                              class_2170.method_9244("foreignState", StringArgumentType.word())
                                 .then(class_2170.method_9244("required", StringArgumentType.word()).executes(c -> {
                                    class_3222 p = ((class_2168)c.getSource()).method_9207();
                                    ensureLoaded(((class_2168)c.getSource()).method_9211());
                                    IdentitySystemMod.State s = STATE.states.get(StringArgumentType.getString(c, "state").toUpperCase(Locale.ROOT));
                                    if (s == null) {
                                       msg(p, "§cUnknown state.");
                                       return 0;
                                    }

                                    if (!canPoliceState(p, s)) {
                                       msg(p, "§cNot authorized.");
                                       return 0;
                                    }

                                    String foreign = StringArgumentType.getString(c, "foreignState").toUpperCase(Locale.ROOT);
                                    boolean required = Boolean.parseBoolean(StringArgumentType.getString(c, "required"));
                                    if (required) {
                                       s.visaRequired.add(foreign);
                                    } else {
                                       s.visaRequired.remove(foreign);
                                    }

                                    save();
                                    msg(p, "§aVisa requirement for §f" + foreign + " §ain §f" + s.code + "§a: §f" + required);
                                    return 1;
                                 }))
                           )
                     )
               ))
            .then(
               class_2170.method_9247("acceptid")
                  .then(
                     class_2170.method_9244("state", StringArgumentType.word())
                        .then(
                           class_2170.method_9244("foreignState", StringArgumentType.word())
                              .then(class_2170.method_9244("accepted", StringArgumentType.word()).executes(c -> {
                                 class_3222 p = ((class_2168)c.getSource()).method_9207();
                                 ensureLoaded(((class_2168)c.getSource()).method_9211());
                                 IdentitySystemMod.State s = STATE.states.get(StringArgumentType.getString(c, "state").toUpperCase(Locale.ROOT));
                                 if (s == null) {
                                    msg(p, "§cUnknown state.");
                                    return 0;
                                 }

                                 if (!canPoliceState(p, s)) {
                                    msg(p, "§cNot authorized.");
                                    return 0;
                                 }

                                 String foreign = StringArgumentType.getString(c, "foreignState").toUpperCase(Locale.ROOT);
                                 boolean accepted = Boolean.parseBoolean(StringArgumentType.getString(c, "accepted"));
                                 if (accepted) {
                                    s.acceptedIdStates.add(foreign);
                                 } else {
                                    s.acceptedIdStates.remove(foreign);
                                 }

                                 save();
                                 msg(p, "§aID acceptance for §f" + foreign + " §ain §f" + s.code + "§a: §f" + accepted);
                                 return 1;
                              }))
                        )
                  )
            )
      );
      d.register(
         (LiteralArgumentBuilder)class_2170.method_9247("visa")
            .then(
               class_2170.method_9247("issue")
                  .then(
                     class_2170.method_9244("state", StringArgumentType.word())
                        .then(
                           class_2170.method_9244("passportNumber", StringArgumentType.word())
                              .then(
                                 class_2170.method_9244("years", IntegerArgumentType.integer(1, 50))
                                    .then(class_2170.method_9244("authority", StringArgumentType.greedyString()).executes(c -> {
                                       class_3222 p = ((class_2168)c.getSource()).method_9207();
                                       ensureLoaded(((class_2168)c.getSource()).method_9211());
                                       String state = StringArgumentType.getString(c, "state").toUpperCase(Locale.ROOT);
                                       IdentitySystemMod.State s = STATE.states.get(state);
                                       if (s == null) {
                                          msg(p, "§cUnknown state.");
                                          return 0;
                                       } else if (!canPoliceState(p, s)) {
                                          msg(p, "§cNot authorized to issue visas for this state.");
                                          return 0;
                                       } else {
                                          String passNo = StringArgumentType.getString(c, "passportNumber").toUpperCase(Locale.ROOT);
                                          IdentitySystemMod.Doc pass = STATE.documents.get(passNo);
                                          if (pass != null && pass.type.equals("PASSPORT")) {
                                             IdentitySystemMod.Visa v = new IdentitySystemMod.Visa();
                                             v.state = state;
                                             v.passportNumber = passNo;
                                             v.holderUuid = pass.uuid;
                                             v.holderName = pass.name;
                                             v.issuer = StringArgumentType.getString(c, "authority");
                                             v.issueDate = LocalDate.now().toString();
                                             v.expiryDate = LocalDate.now().plusYears(IntegerArgumentType.getInteger(c, "years")).toString();
                                             v.number = "V-" + state + "-" + randomCode();
                                             STATE.visas.put(state + ":" + passNo, v);
                                             save();
                                             msg(p, "§aIssued electronic visa §f" + v.number + " §afor §f" + pass.name + " §ato §f" + state);
                                             return 1;
                                          } else {
                                             msg(p, "§cUnknown passport.");
                                             return 0;
                                          }
                                       }
                                    }))
                              )
                        )
                  )
            )
      );
      d.register(
         (LiteralArgumentBuilder)class_2170.method_9247("entryexit")
            .then(
               class_2170.method_9247("status")
                  .then(
                     class_2170.method_9244("state", StringArgumentType.word())
                        .then(class_2170.method_9244("player", StringArgumentType.word()).executes(c -> {
                           class_3222 p = ((class_2168)c.getSource()).method_9207();
                           ensureLoaded(((class_2168)c.getSource()).method_9211());
                           String state = StringArgumentType.getString(c, "state").toUpperCase(Locale.ROOT);
                           IdentitySystemMod.State s = STATE.states.get(state);
                           if (s == null) {
                              msg(p, "§cUnknown state.");
                              return 0;
                           }

                           if (!canPoliceState(p, s)) {
                              msg(p, "§cNot authorized.");
                              return 0;
                           }

                           IdentitySystemMod.PlayerRef target = resolvePlayer(
                              ((class_2168)c.getSource()).method_9211(), StringArgumentType.getString(c, "player")
                           );
                           if (target == null) {
                              msg(p, "§cUnknown player.");
                              return 0;
                           }

                           boolean any = false;

                           for (IdentitySystemMod.StayRecord r : ENTRY_EXIT.activeStays.values()) {
                              if (r.state.equals(state) && r.holderUuid.equals(target.uuid.toString())) {
                                 long minutes = (System.currentTimeMillis() - r.entryMillis) / 60000L;
                                 msg(p, "§bACTIVE STAY §7" + r.holderName + " in " + state + " since " + r.entryTime + " §f(" + minutes + " min)");
                                 any = true;
                              }
                           }

                           if (!any) {
                              msg(p, "§7No active stay for " + target.name + " in " + state + ".");
                           }

                           return any ? 1 : 0;
                        }))
                  )
            )
      );
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247("border")
               .then(
                  ((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247("entryban")
                           .then(
                              class_2170.method_9247("add")
                                 .then(
                                    class_2170.method_9244("state", StringArgumentType.word())
                                       .then(
                                          class_2170.method_9244("traveller", StringArgumentType.word())
                                             .then(
                                                class_2170.method_9244("reason", StringArgumentType.greedyString())
                                                   .executes(
                                                      c -> {
                                                         class_3222 p = ((class_2168)c.getSource()).method_9207();
                                                         ensureLoaded(((class_2168)c.getSource()).method_9211());
                                                         IdentitySystemMod.State s = STATE.states
                                                            .get(StringArgumentType.getString(c, "state").toUpperCase(Locale.ROOT));
                                                         if (s == null) {
                                                            msg(
                                                               p,
                                                               "§cUnknown state/jurisdiction. Create it in Core first; entry bans cannot create fake states."
                                                            );
                                                            return 0;
                                                         } else {
                                                            ensureStateCollections(s);
                                                            if (!canPoliceState(p, s)) {
                                                               msg(p, "§cNot authorized to manage entry bans for this state.");
                                                               return 0;
                                                            } else {
                                                               IdentitySystemMod.DocOrPlayer target = resolveDocOrPlayer(
                                                                  ((class_2168)c.getSource()).method_9211(), StringArgumentType.getString(c, "traveller")
                                                               );
                                                               if (target == null) {
                                                                  msg(
                                                                     p,
                                                                     "§cUnknown traveller. Use an online/known player name or an existing passport/national ID number."
                                                                  );
                                                                  return 0;
                                                               } else if (target.state != null && target.state.equalsIgnoreCase(s.code)) {
                                                                  msg(
                                                                     p,
                                                                     "§cEntry bans are for foreign citizens only. This traveller is a citizen of "
                                                                        + s.code
                                                                        + "."
                                                                  );
                                                                  return 0;
                                                               } else {
                                                                  IdentitySystemMod.EntryBan ban = new IdentitySystemMod.EntryBan();
                                                                  ban.uuid = target.uuid;
                                                                  ban.name = target.name;
                                                                  ban.citizenshipState = target.state;
                                                                  ban.reason = StringArgumentType.getString(c, "reason");
                                                                  ban.createdBy = p.method_5845();
                                                                  ban.createdAt = Instant.now().toString();
                                                                  s.entryBans.put(target.uuid, ban);
                                                                  save();
                                                                  msg(
                                                                     p,
                                                                     "§aForeign entry ban added for §f"
                                                                        + target.name
                                                                        + " §7("
                                                                        + target.state
                                                                        + ") §ain §f"
                                                                        + s.code
                                                                  );
                                                                  return 1;
                                                               }
                                                            }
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
                                 class_2170.method_9244("state", StringArgumentType.word())
                                    .then(
                                       class_2170.method_9244("traveller", StringArgumentType.word())
                                          .executes(
                                             c -> {
                                                class_3222 p = ((class_2168)c.getSource()).method_9207();
                                                ensureLoaded(((class_2168)c.getSource()).method_9211());
                                                IdentitySystemMod.State s = STATE.states.get(StringArgumentType.getString(c, "state").toUpperCase(Locale.ROOT));
                                                if (s == null) {
                                                   msg(p, "§cUnknown state/jurisdiction.");
                                                   return 0;
                                                } else {
                                                   ensureStateCollections(s);
                                                   if (!canPoliceState(p, s)) {
                                                      msg(p, "§cNot authorized to manage entry bans for this state.");
                                                      return 0;
                                                   } else {
                                                      IdentitySystemMod.DocOrPlayer target = resolveDocOrPlayer(
                                                         ((class_2168)c.getSource()).method_9211(), StringArgumentType.getString(c, "traveller")
                                                      );
                                                      String key = target == null ? StringArgumentType.getString(c, "traveller") : target.uuid;
                                                      IdentitySystemMod.EntryBan removed = s.entryBans.remove(key);
                                                      if (removed == null) {
                                                         msg(p, "§cNo entry ban found for that traveller in " + s.code + ".");
                                                         return 0;
                                                      } else {
                                                         save();
                                                         msg(p, "§aForeign entry ban removed for §f" + removed.name + " §7in §f" + s.code);
                                                         return 1;
                                                      }
                                                   }
                                                }
                                             }
                                          )
                                    )
                              )
                        ))
                     .then(class_2170.method_9247("list").then(class_2170.method_9244("state", StringArgumentType.word()).executes(c -> {
                        class_3222 p = ((class_2168)c.getSource()).method_9207();
                        ensureLoaded(((class_2168)c.getSource()).method_9211());
                        IdentitySystemMod.State s = STATE.states.get(StringArgumentType.getString(c, "state").toUpperCase(Locale.ROOT));
                        if (s == null) {
                           msg(p, "§cUnknown state/jurisdiction.");
                           return 0;
                        }

                        ensureStateCollections(s);
                        if (!canPoliceState(p, s)) {
                           msg(p, "§cNot authorized.");
                           return 0;
                        }

                        if (s.entryBans.isEmpty()) {
                           msg(p, "§7No foreign entry bans for " + s.code + ".");
                           return 1;
                        }

                        msg(p, "§8----- §cForeign Entry Bans §7" + s.code + "§8 -----");

                        for (IdentitySystemMod.EntryBan b : s.entryBans.values()) {
                           msg(p, "§c" + b.name + " §7(" + b.citizenshipState + ") §f" + b.reason);
                        }

                        return 1;
                     })))
               ))
            .then(
               class_2170.method_9247("rejecttaxdue")
                  .then(
                     class_2170.method_9244("state", StringArgumentType.word())
                        .then(class_2170.method_9244("enabled", StringArgumentType.word()).executes(c -> {
                           class_3222 p = ((class_2168)c.getSource()).method_9207();
                           ensureLoaded(((class_2168)c.getSource()).method_9211());
                           IdentitySystemMod.State s = STATE.states.get(StringArgumentType.getString(c, "state").toUpperCase(Locale.ROOT));
                           if (s == null) {
                              msg(p, "§cUnknown state/jurisdiction.");
                              return 0;
                           } else {
                              ensureStateCollections(s);
                              if (!canPoliceState(p, s)) {
                                 msg(p, "§cNot authorized to change border tax-debt policy for this state.");
                                 return 0;
                              } else {
                                 boolean enabled = Boolean.parseBoolean(StringArgumentType.getString(c, "enabled"));
                                 s.rejectForeignersWithDueTax = enabled;
                                 save();
                                 msg(p, "§aReject foreign entries with unsettled tax notices in §f" + s.code + "§a: §f" + enabled);
                                 return 1;
                              }
                           }
                        }))
                  )
            )
      );
   }

   private static int issueDoc(CommandContext<class_2168> c, String type) throws Exception {
      class_3222 issuer = ((class_2168)c.getSource()).method_9207();
      ensureLoaded(((class_2168)c.getSource()).method_9211());
      String code = StringArgumentType.getString(c, "state").toUpperCase(Locale.ROOT);
      IdentitySystemMod.State s = STATE.states.get(code);
      if (s == null) {
         msg(issuer, "§cUnknown state.");
         return 0;
      }

      String authorityName = StringArgumentType.getString(c, "authority");
      IdentitySystemMod.Authority authority = findAuthority(s, authorityName);
      if (authority == null) {
         msg(issuer, "§cUnknown issuing authority.");
         return 0;
      }

      if (!canIssueFromAuthority(issuer, s, authority)) {
         msg(issuer, "§cNot authorized to issue documents from this authority.");
         return 0;
      }

      IdentitySystemMod.PlayerRef target = resolvePlayer(((class_2168)c.getSource()).method_9211(), StringArgumentType.getString(c, "player"));
      if (target == null) {
         msg(issuer, "§cUnknown player. They must have joined this world at least once.");
         return 0;
      }

      String dob = StringArgumentType.getString(c, "dob");
      int years = IntegerArgumentType.getInteger(c, "years");
      IdentitySystemMod.Doc doc = new IdentitySystemMod.Doc();
      doc.type = type;
      doc.state = code;
      doc.stateName = s.name;
      doc.uuid = target.uuid.toString();
      doc.name = target.name;
      doc.dob = dob;
      doc.number = (type.equals("PASSPORT") ? "P-" : "ID-") + code + "-" + randomCode();
      doc.issuer = authority.name;
      doc.issuerType = authority.type;
      doc.issueDate = LocalDate.now().toString();
      doc.expiryDate = LocalDate.now().plusYears(years).toString();
      doc.revoked = false;
      STATE.documents.put(doc.number, doc);
      ViceNumberRegistry.registerDomainNumber(
         "identity.document_number",
         doc.number,
         target.uuid.toString(),
         doc.number,
         "vice-identity",
         Map.of("state", code, "type", type, "issuer", authority.name)
      );
      save();
      class_3222 onlineTarget = ((class_2168)c.getSource()).method_9211().method_3760().method_14566(target.name);
      if (onlineTarget != null) {
         class_1799 stack = stackFor(doc);
         onlineTarget.method_31548().method_7394(stack);
         msg(onlineTarget, "§aYou received document §f" + doc.number);
      }

      msg(issuer, "§aIssued §f" + doc.number + " §ato §f" + doc.name + (onlineTarget == null ? " §7(offline, use /document give when online)" : ""));
      return 1;
   }

   private static class_1799 stackFor(IdentitySystemMod.Doc doc) {
      class_1792 docItem = doc.type.equals("PASSPORT")
         ? PASSPORT_ITEMS.getOrDefault(doc.state.toUpperCase(Locale.ROOT), PASSPORT)
         : ID_ITEMS.getOrDefault(doc.state.toUpperCase(Locale.ROOT), NATIONAL_ID);
      class_1799 stack = new class_1799(docItem);
      stack.method_57379(class_9334.field_49631, class_2561.method_43470((doc.type.equals("PASSPORT") ? "Passport " : "National ID ") + doc.number));
      class_2487 nbt = new class_2487();
      nbt.method_10582("document", doc.number);
      stack.method_57379(class_9334.field_49628, class_9279.method_57456(nbt));
      return stack;
   }

   public static IdentitySystemMod.Doc docFromStack(class_1799 stack) {
      if (stack != null && !stack.method_7960()) {
         String no = null;

         try {
            class_9279 c = (class_9279)stack.method_58694(class_9334.field_49628);
            if (c != null) {
               no = c.method_57461().method_10558("document").orElse("");
            }
         } catch (Throwable var4) {
         }

         if (no == null || no.isBlank()) {
            String name = stack.method_7964().getString().toUpperCase(Locale.ROOT);
            int idx = name.indexOf("P-");
            if (idx < 0) {
               idx = name.indexOf("ID-");
            }

            if (idx >= 0) {
               no = name.substring(idx).replace(" ", "");
            }
         }

         return no == null ? null : STATE.documents.get(no.toUpperCase(Locale.ROOT));
      } else {
         return null;
      }
   }

   public static class_1799 bookFor(IdentitySystemMod.Doc d, String label) {
      class_1799 book = new class_1799(class_1802.field_8360);
      class_2561 p1 = class_2561.method_43470(label + "\n" + d.type + "\nNo: " + d.number + "\nState: " + d.stateName + " (" + d.state + ")");
      class_2561 p2 = class_2561.method_43470("Holder\nName: " + d.name + "\nDOB: " + d.dob + "\nUUID:\n" + d.uuid);
      class_2561 p3 = class_2561.method_43470(
         "Issue Data\nIssuing Authority: "
            + d.issuer
            + "\nAuthority Type: "
            + (d.issuerType == null ? "" : d.issuerType)
            + "\nIssued: "
            + d.issueDate
            + "\nExpires: "
            + d.expiryDate
      );
      class_2561 p4 = class_2561.method_43470("Status\nRevoked: " + d.revoked + "\nDatabase No: " + d.number);
      book.method_57379(
         class_9334.field_49606,
         new class_9302(
            class_9262.method_57137(label + " " + d.number),
            "VICE Identity",
            0,
            List.of(class_9262.method_57137(p1), class_9262.method_57137(p2), class_9262.method_57137(p3), class_9262.method_57137(p4)),
            true
         )
      );
      return book;
   }

   private static IdentitySystemMod.VerifyResult verify(IdentitySystemMod.Doc doc, UUID checker, boolean border) {
      IdentitySystemMod.VerifyResult r = new IdentitySystemMod.VerifyResult();
      r.doc = doc;
      r.valid = true;
      r.allowed = true;
      r.status = "VALID";
      IdentitySystemMod.State s = STATE.states.get(doc.state);
      if (s == null) {
         r.valid = false;
         r.allowed = false;
         r.status = "INVALID ISSUER";
         return r;
      }

      if (doc.revoked) {
         r.valid = false;
         r.allowed = false;
         r.status = "REVOKED";
         return r;
      }

      try {
         if (LocalDate.parse(doc.expiryDate).isBefore(LocalDate.now())) {
            r.valid = false;
            r.allowed = false;
            r.status = "EXPIRED";
            return r;
         }
      } catch (Exception e) {
         r.valid = false;
         r.allowed = false;
         r.status = "BAD DATE";
         return r;
      }

      String reason = s.blacklist.get(doc.uuid);
      if (reason != null) {
         r.blacklisted = true;
         r.allowed = false;
         r.status = "BLACKLISTED";
         r.reason = reason;
      }

      return r;
   }

   private static IdentitySystemMod.VerifyResult verifyForBorder(IdentitySystemMod.Doc doc, class_3222 checker, class_2338 gatePos) {
      IdentitySystemMod.VerifyResult r = verify(doc, checker.method_5667(), true);
      if (!r.allowed) {
         return r;
      }

      String gateKey = posKey(checker.method_64396().method_9225(), gatePos);
      String borderStateCode = STATE.gates.get(gateKey);
      if (borderStateCode == null) {
         r.allowed = false;
         r.status = "BORDER GATE UNBOUND";
         r.reason = "No state assigned to this border gate.";
         return r;
      }

      IdentitySystemMod.State borderState = STATE.states.get(borderStateCode);
      if (borderState == null) {
         r.allowed = false;
         r.status = "BORDER STATE INVALID";
         return r;
      }

      class_3222 documentHolder = onlineDocumentHolder(checker.method_64396().method_9211(), doc);
      if (documentHolder == null) {
         r.allowed = false;
         r.status = "DOCUMENT HOLDER OFFLINE";
         r.reason = "Customs cannot charge or scan the border officer. The document holder must be online so customs tax/violations are assigned to the actual traveller.";
         return r;
      }

      IdentitySystemMod.BorderMovement movement = determineBorderMovement(borderState, doc, checker, documentHolder);
      boolean foreignTraveller = !doc.state.equals(borderState.code);
      if (foreignTraveller) {
         IdentitySystemMod.EntryDecision entryDecision = checkForeignEntryEligibility(
            checker.method_64396().method_9211(), borderState, doc, documentHolder, movement
         );
         if (!entryDecision.allowed) {
            r.allowed = false;
            r.status = entryDecision.status;
            r.reason = entryDecision.reason;
            documentHolder.method_7353(class_2561.method_43470("§cEntry into " + borderState.code + " denied: " + entryDecision.reason), false);
            return r;
         }

         if (entryDecision.warning != null && !entryDecision.warning.isBlank()) {
            r.reason = appendReason(r.reason, entryDecision.warning);
            documentHolder.method_7353(class_2561.method_43470("§e" + entryDecision.warning), false);
         }
      }

      ViceExpansion072State.BorderDecision justiceDecision = ViceExpansion072State.INSTANCE.borderDecisionFor(documentHolder.method_5667(), borderState.code);
      if (justiceDecision.alertAuthorities) {
         String body = doc.name
            + " matched "
            + (justiceDecision.recordId != null && !justiceDecision.recordId.isBlank() ? justiceDecision.recordId : "a Justice border record")
            + " at border gate "
            + gatePos.method_10263()
            + ","
            + gatePos.method_10264()
            + ","
            + gatePos.method_10260()
            + ": "
            + justiceDecision.reason;
         ViceNotificationService.notify("justice.border_hit", "jurisdiction:" + borderState.code, "Border wanted hit", body, "vice-identity");
         r.reason = appendReason(r.reason, "Justice border scan: " + justiceDecision.reason);
      }

      if (!justiceDecision.allowed) {
         r.allowed = false;
         r.status = justiceDecision.detain ? "JUSTICE DETAIN" : "JUSTICE ENTRY REFUSED";
         r.reason = "Justice border scan matched " + justiceDecision.recordId + ": " + justiceDecision.reason;
         documentHolder.method_7353(class_2561.method_43470("§cBorder crossing stopped: " + r.reason), false);
         return r;
      }

      if (movement == IdentitySystemMod.BorderMovement.ENTRY) {
         if (!TaxAuthorityAddon.scanBorderGate(documentHolder, checker, borderState.code, gatePos)) {
            r.allowed = false;
            r.status = "CUSTOMS DENIED";
            r.reason = "Customs detected banned import items or denied border crossing for document holder " + documentHolder.method_5477().getString() + ".";
            return r;
         }

         r.reason = appendReason(r.reason, "Customs import scan applied: ENTRY into " + borderState.code + " for " + documentHolder.method_5477().getString());
      } else if (movement == IdentitySystemMod.BorderMovement.EXIT) {
         r.reason = appendReason(r.reason, "Customs import scan skipped: EXIT from " + borderState.code);
      } else {
         r.reason = appendReason(r.reason, "Customs import scan skipped: border direction could not be resolved as ENTRY.");
      }

      if (doc.state.equals(borderState.code)) {
         r.status = "VALID - CITIZEN";
         return r;
      }

      if (doc.type.equals("ID")) {
         if (borderState.acceptedIdStates.contains(doc.state)) {
            r.status = "VALID - FOREIGN ID ACCEPTED";
            return r;
         } else {
            r.allowed = false;
            r.status = "ID NOT ACCEPTED";
            r.reason = borderState.name + " does not accept national IDs from " + doc.state;
            return r;
         }
      } else if (borderState.visaRequired.contains(doc.state)) {
         IdentitySystemMod.Visa visa = STATE.visas.get(borderState.code + ":" + doc.number);
         if (visa == null) {
            r.allowed = false;
            r.status = "VISA REQUIRED";
            r.reason = "Proceed to border guard / visa approval required.";
            return r;
         }

         try {
            if (LocalDate.parse(visa.expiryDate).isBefore(LocalDate.now())) {
               r.allowed = false;
               r.status = "VISA EXPIRED";
               r.reason = "Electronic visa " + visa.number + " expired.";
               return r;
            }
         } catch (Exception e) {
            r.allowed = false;
            r.status = "VISA DATE ERROR";
            return r;
         }

         r.visa = visa;
         r.status = "VALID - E-VISA " + visa.number;
         handleEntryExit(borderState, doc, checker, gatePos, r);
         return r;
      } else {
         r.status = "VALID - PASSPORT";
         handleEntryExit(borderState, doc, checker, gatePos, r);
         return r;
      }
   }

   private static class_3222 onlineDocumentHolder(MinecraftServer server, IdentitySystemMod.Doc doc) {
      if (server != null && doc != null && doc.uuid != null && !doc.uuid.isBlank()) {
         try {
            return server.method_3760().method_14602(UUID.fromString(doc.uuid));
         } catch (Exception ignored) {
            return null;
         }
      } else {
         return null;
      }
   }

   private static IdentitySystemMod.BorderMovement determineBorderMovement(
      IdentitySystemMod.State borderState, IdentitySystemMod.Doc doc, class_3222 checker, class_3222 documentHolder
   ) {
      if (borderState == null || doc == null || checker == null || documentHolder == null) {
         return IdentitySystemMod.BorderMovement.UNKNOWN;
      }

      if (doc.type != null && doc.type.equals("PASSPORT") && !doc.state.equals(borderState.code)) {
         String key = borderState.code + ":" + doc.number;
         return ENTRY_EXIT.activeStays.containsKey(key) ? IdentitySystemMod.BorderMovement.EXIT : IdentitySystemMod.BorderMovement.ENTRY;
      }

      try {
         ViceLocationApi.ViceLocationInfo info = ViceLocationApi.getLocationAt(documentHolder.method_64396().method_9225(), documentHolder.method_24515());
         ViceCoreState.Jurisdiction current = info == null ? null : info.jurisdiction();
         if (current == null) {
            return IdentitySystemMod.BorderMovement.UNKNOWN;
         } else {
            return jurisdictionBelongsToState(current, borderState.code) ? IdentitySystemMod.BorderMovement.EXIT : IdentitySystemMod.BorderMovement.ENTRY;
         }
      } catch (Throwable ignored) {
         return IdentitySystemMod.BorderMovement.UNKNOWN;
      }
   }

   private static boolean jurisdictionBelongsToState(ViceCoreState.Jurisdiction jurisdiction, String stateCode) {
      if (jurisdiction != null && stateCode != null && !stateCode.isBlank()) {
         for (ViceCoreState.Jurisdiction current = jurisdiction;
            current != null;
            current = current.parentJurisdictionId == null ? null : ViceCoreState.INSTANCE.jurisdictions.get(current.parentJurisdictionId)
         ) {
            if (stateCode.equalsIgnoreCase(current.code) && "STATE".equalsIgnoreCase(current.type)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private static void handleEntryExit(
      IdentitySystemMod.State borderState, IdentitySystemMod.Doc doc, class_3222 checker, class_2338 gatePos, IdentitySystemMod.VerifyResult r
   ) {
      if (borderState != null && doc != null && doc.type.equals("PASSPORT")) {
         if (!doc.state.equals(borderState.code)) {
            String key = borderState.code + ":" + doc.number;
            IdentitySystemMod.StayRecord active = ENTRY_EXIT.activeStays.get(key);
            String now = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z")
               .format(Instant.ofEpochMilli(System.currentTimeMillis()).atZone(ZoneId.systemDefault()));
            if (active == null) {
               IdentitySystemMod.StayRecord sr = new IdentitySystemMod.StayRecord();
               sr.state = borderState.code;
               sr.passportNumber = doc.number;
               sr.holderUuid = doc.uuid;
               sr.holderName = doc.name;
               sr.nationality = doc.state;
               sr.entryMillis = System.currentTimeMillis();
               sr.entryTime = now;
               sr.gate = posKey(checker.method_64396().method_9225(), gatePos);
               ENTRY_EXIT.activeStays.put(key, sr);
               r.reason = appendReason(r.reason, "Entry recorded for " + borderState.code + " at " + now);
            } else {
               active.exitMillis = System.currentTimeMillis();
               active.exitTime = now;
               ENTRY_EXIT.activeStays.remove(key);
               ENTRY_EXIT.history.add(active);
               long minutes = Math.max(0L, (active.exitMillis - active.entryMillis) / 60000L);
               r.reason = appendReason(r.reason, "Exit recorded from " + borderState.code + ". Stay: " + minutes + " min");
            }

            save();
         }
      }
   }

   private static String appendReason(String old, String add) {
      return old != null && !old.isBlank() ? old + " | " + add : add;
   }

   private static IdentitySystemMod.EntryDecision checkForeignEntryEligibility(
      MinecraftServer server,
      IdentitySystemMod.State borderState,
      IdentitySystemMod.Doc doc,
      class_3222 documentHolder,
      IdentitySystemMod.BorderMovement movement
   ) {
      IdentitySystemMod.EntryDecision decision = new IdentitySystemMod.EntryDecision();
      decision.allowed = true;
      decision.status = "ENTRY ALLOWED";
      if (borderState != null && doc != null && documentHolder != null) {
         ensureStateCollections(borderState);
         if (doc.state != null && doc.state.equalsIgnoreCase(borderState.code)) {
            return decision;
         }

         IdentitySystemMod.EntryBan ban = borderState.entryBans.get(doc.uuid);
         if (movement == IdentitySystemMod.BorderMovement.ENTRY && ban != null) {
            decision.allowed = false;
            decision.status = "ENTRY BAN";
            decision.reason = "Foreign citizen " + doc.name + " (" + doc.state + ") is banned from entering " + borderState.code + ": " + safeText(ban.reason);
            return decision;
         }

         TaxAuthorityAddon.TaxDebtSummary debt = TaxAuthorityAddon.openTaxDebtForJurisdiction(server, doc.uuid, borderState.code);
         if (debt != null && debt.hasDebt()) {
            String debtText = "unsettled tax notices in "
               + borderState.code
               + ": "
               + debt.noticeCount()
               + " notice(s), due "
               + String.format(Locale.ROOT, "%.2f", debt.totalDue() / 100.0)
               + " "
               + debt.currency()
               + (debt.references() != null && !debt.references().isBlank() ? " refs " + debt.references() : "");
            if (movement == IdentitySystemMod.BorderMovement.ENTRY && borderState.rejectForeignersWithDueTax) {
               decision.allowed = false;
               decision.status = "TAX DEBT - ENTRY REFUSED";
               decision.reason = "Foreign entry refused because the traveller has " + debtText + ". Pay the notice(s) before entry.";
               return decision;
            }

            if (movement == IdentitySystemMod.BorderMovement.EXIT) {
               decision.warning = "Exit warning: traveller has " + debtText + ".";
            }
         }

         return decision;
      } else {
         return decision;
      }
   }

   private static String safeText(String value) {
      return value != null && !value.isBlank() ? value : "no reason specified";
   }

   private static void ensureStateCollections(IdentitySystemMod.State s) {
      if (s != null) {
         if (s.roles == null) {
            s.roles = new HashMap<>();
         }

         if (s.authorities == null) {
            s.authorities = new HashMap<>();
         }

         if (s.blacklist == null) {
            s.blacklist = new HashMap<>();
         }

         if (s.entryBans == null) {
            s.entryBans = new HashMap<>();
         }

         if (s.visaRequired == null) {
            s.visaRequired = new HashSet<>();
         }

         if (s.acceptedIdStates == null) {
            s.acceptedIdStates = new HashSet<>();
         }

         if (s.companyVatRates == null) {
            s.companyVatRates = new HashMap<>();
         }
      }
   }

   private static void printVerification(class_3222 p, IdentitySystemMod.VerifyResult r, boolean border) {
      IdentitySystemMod.Doc d = r.doc;
      msg(p, "§8----- §bIdentity Verification§8 -----");
      msg(p, "§7Status: " + (r.allowed ? "§a" : "§c") + r.status);
      msg(p, "§7Type: §f" + d.type + " §7No: §f" + d.number);
      msg(p, "§7Name: §f" + d.name + " §7DOB: §f" + d.dob);
      msg(p, "§7Nationality: §f" + d.stateName + " (" + d.state + ")");
      msg(p, "§7UUID: §f" + d.uuid);
      msg(p, "§7Issued by: §f" + d.issuer + " §7on §f" + d.issueDate);
      msg(p, "§7Expires: §f" + d.expiryDate);
      if (r.blacklisted) {
         msg(p, "§cBLACKLISTED: " + r.reason);
      }

      if (r.reason != null && !r.reason.isBlank()) {
         msg(p, "§7Reason: §f" + r.reason);
      }

      if (r.visa != null) {
         msg(p, "§aElectronic Visa: §f" + r.visa.number);
         msg(p, "§7Visa issued by: §f" + r.visa.issuer + " §7valid until §f" + r.visa.expiryDate);
      }

      if (border) {
         msg(p, r.allowed ? "§aBorder gate signal activated." : "§cBorder gate denied / proceed to border guard.");
      }
   }

   private static IdentitySystemMod.Authority findAuthority(IdentitySystemMod.State s, String name) {
      if (s != null && name != null) {
         String search = name.trim();
         if (search.isBlank()) {
            return null;
         }

         IdentitySystemMod.Authority exact = s.authorities.get(search.toUpperCase(Locale.ROOT));
         if (exact != null) {
            return exact;
         }

         for (IdentitySystemMod.Authority a : s.authorities.values()) {
            if (a != null) {
               if (a.name != null && a.name.equalsIgnoreCase(search)) {
                  return a;
               }

               if (a.coreEntityId != null && a.coreEntityId.equalsIgnoreCase(search)) {
                  return a;
               }
            }
         }

         for (ViceCoreState.Institution core : ViceAuthorityService.listForJurisdictionTree(s.code)) {
            if (core != null && isDocumentIssuingCoreAuthority(core) && matchesCoreAuthority(core, search)) {
               return authorityFromCore(core);
            }
         }

         for (ViceCoreState.Institution core : ViceAuthorityService.listAll()) {
            if (core != null && isDocumentIssuingCoreAuthority(core) && coreBelongsToState(core, s.code) && matchesCoreAuthority(core, search)) {
               return authorityFromCore(core);
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private static boolean matchesCoreAuthority(ViceCoreState.Institution core, String search) {
      if (core != null && search != null) {
         String token = search.trim();
         if (token.isBlank()) {
            return false;
         }

         if (core.id != null && core.id.equalsIgnoreCase(token)) {
            return true;
         }

         if (core.displayName != null && core.displayName.equalsIgnoreCase(token)) {
            return true;
         }

         if (core.normalizedSearchName != null && core.normalizedSearchName.equalsIgnoreCase(token)) {
            return true;
         }

         if (core.aliases != null) {
            for (String alias : core.aliases) {
               if (alias != null && alias.equalsIgnoreCase(token)) {
                  return true;
               }
            }
         }

         String authorityType = core.metadata == null ? "" : core.metadata.getOrDefault("authorityType", "");
         return authorityType.equalsIgnoreCase(token);
      } else {
         return false;
      }
   }

   private static boolean isDocumentIssuingCoreAuthority(ViceCoreState.Institution core) {
      if (core == null) {
         return false;
      }

      String type = core.metadata == null ? "" : core.metadata.getOrDefault("authorityType", "");
      return hasCapability(core, "document_issuer")
         || hasCapability(core, "document_authority")
         || hasCapability(core, "police_authority")
         || "DOCUMENT_ISSUER".equalsIgnoreCase(type)
         || "DOCUMENT".equalsIgnoreCase(type)
         || "POLICE".equalsIgnoreCase(type);
   }

   private static boolean hasCapability(ViceCoreState.Institution core, String capability) {
      return core != null && core.capabilities != null && core.capabilities.stream().anyMatch(c -> c != null && c.equalsIgnoreCase(capability));
   }

   private static boolean coreBelongsToState(ViceCoreState.Institution core, String stateCode) {
      if (core != null && stateCode != null) {
         String want = stateCode.trim();
         if (want.isBlank()) {
            return false;
         }

         if (core.metadata != null) {
            if (want.equalsIgnoreCase(core.metadata.getOrDefault("stateCode", ""))) {
               return true;
            }

            if (want.equalsIgnoreCase(core.metadata.getOrDefault("jurisdictionCode", ""))) {
               return true;
            }
         }

         for (ViceCoreState.Jurisdiction jurisdiction = core.jurisdictionId == null ? null : ViceCoreState.INSTANCE.jurisdictions.get(core.jurisdictionId);
            jurisdiction != null;
            jurisdiction = jurisdiction.parentJurisdictionId == null ? null : ViceCoreState.INSTANCE.jurisdictions.get(jurisdiction.parentJurisdictionId)
         ) {
            if (want.equalsIgnoreCase(jurisdiction.code) && "STATE".equalsIgnoreCase(jurisdiction.type)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private static IdentitySystemMod.Authority authorityFromCore(ViceCoreState.Institution core) {
      IdentitySystemMod.Authority a = new IdentitySystemMod.Authority();
      a.name = core.displayName != null && !core.displayName.isBlank() ? core.displayName : core.id;
      a.type = core.metadata == null ? "DOCUMENT_ISSUER" : core.metadata.getOrDefault("authorityType", "DOCUMENT_ISSUER");
      if (a.type == null || a.type.isBlank()) {
         a.type = hasCapability(core, "police_authority") ? "POLICE" : "DOCUMENT_ISSUER";
      }

      a.coreEntityId = core.id;
      return a;
   }

   private static void rememberPlayer(class_3222 p) {
      if (p != null) {
         IdentitySystemMod.KnownPlayer kp = new IdentitySystemMod.KnownPlayer();
         kp.uuid = p.method_5667().toString();
         kp.name = p.method_5477().getString();
         kp.lastSeen = System.currentTimeMillis();
         STATE.knownPlayers.put(kp.name.toLowerCase(Locale.ROOT), kp);
         STATE.knownPlayers.put(kp.uuid, kp);
         save();
      }
   }

   private static IdentitySystemMod.PlayerRef resolvePlayer(MinecraftServer server, String nameOrUuid) {
      if (nameOrUuid != null && !nameOrUuid.isBlank()) {
         class_3222 online = server.method_3760().method_14566(nameOrUuid);
         if (online != null) {
            rememberPlayer(online);
            return new IdentitySystemMod.PlayerRef(online.method_5667(), online.method_5477().getString());
         }

         IdentitySystemMod.KnownPlayer kp = STATE.knownPlayers.get(nameOrUuid.toLowerCase(Locale.ROOT));
         if (kp == null) {
            kp = STATE.knownPlayers.get(nameOrUuid);
         }

         if (kp != null) {
            try {
               return new IdentitySystemMod.PlayerRef(UUID.fromString(kp.uuid), kp.name);
            } catch (Exception var8) {
            }
         }

         try {
            UUID u = UUID.fromString(nameOrUuid);
            Path playerdata = server.method_27050(class_5218.field_24188).resolve("playerdata").resolve(u.toString() + ".dat");
            if (Files.exists(playerdata)) {
               return new IdentitySystemMod.PlayerRef(u, u.toString());
            }
         } catch (Exception var7) {
         }

         try {
            UUID offline = UUID.nameUUIDFromBytes(("OfflinePlayer:" + nameOrUuid).getBytes(StandardCharsets.UTF_8));
            return new IdentitySystemMod.PlayerRef(offline, nameOrUuid);
         } catch (Exception var6) {
            return null;
         }
      } else {
         return null;
      }
   }

   private static IdentitySystemMod.DocOrPlayer resolveDocOrPlayer(MinecraftServer server, String ref) {
      if (ref != null && !ref.isBlank()) {
         String key = ref.trim();
         IdentitySystemMod.Doc directDoc = STATE.documents.get(key.toUpperCase(Locale.ROOT));
         if (directDoc != null) {
            IdentitySystemMod.DocOrPlayer out = new IdentitySystemMod.DocOrPlayer();
            out.uuid = directDoc.uuid;
            out.name = directDoc.name;
            out.state = directDoc.state;
            return out;
         }

         IdentitySystemMod.PlayerRef player = resolvePlayer(server, key);
         if (player == null) {
            return null;
         }

         IdentitySystemMod.DocOrPlayer out = new IdentitySystemMod.DocOrPlayer();
         out.uuid = player.uuid.toString();
         out.name = player.name;
         out.state = firstDocumentStateFor(player.uuid.toString());
         return out;
      } else {
         return null;
      }
   }

   private static String firstDocumentStateFor(String uuid) {
      if (uuid != null && !uuid.isBlank()) {
         for (IdentitySystemMod.Doc d : STATE.documents.values()) {
            if (d != null && !d.revoked && uuid.equals(d.uuid) && d.state != null && !d.state.isBlank()) {
               return d.state.toUpperCase(Locale.ROOT);
            }
         }

         return "";
      } else {
         return "";
      }
   }

   private static boolean isHead(class_3222 p, IdentitySystemMod.State s) {
      return s != null && p != null && p.method_5667().toString().equals(s.headUuid);
   }

   private static boolean canIssueFromAuthority(class_3222 p, IdentitySystemMod.State s, IdentitySystemMod.Authority a) {
      if (p == null) {
         return false;
      }

      if (!isAdmin(p.method_64396()) && !isHead(p, s)) {
         if (a != null && a.members != null && a.members.containsKey(p.method_5667().toString())) {
            return true;
         }

         if (a != null && a.coreEntityId != null && !a.coreEntityId.isBlank()) {
            ViceCoreState.Institution core = ViceInstitutionApi.get(a.coreEntityId);
            if (core != null && p.method_5845().equals(core.founderOwnerUuid)) {
               return true;
            }

            String membershipKey = ViceCoreState.Membership.key(p.method_5845(), a.coreEntityId);
            return ViceCoreState.INSTANCE.memberships.containsKey(membershipKey);
         } else {
            return false;
         }
      } else {
         return true;
      }
   }

   private static boolean isAdmin(class_2168 source) {
      return ViceGameplayAuthorityService.canRun(source, "identity_authority", "identity_officer", "document_issuer", "document_authority");
   }

   private static boolean canIssue(class_3222 p, IdentitySystemMod.State s) {
      return isAdmin(p.method_64396()) || isHead(p, s) || s.roles.containsKey(p.method_5667().toString());
   }

   private static boolean canAdminState(class_3222 p, IdentitySystemMod.State s) {
      return isAdmin(p.method_64396()) || isHead(p, s) || "OFFICIAL".equals(s.roles.get(p.method_5667().toString()));
   }

   private static boolean canPoliceState(class_3222 p, IdentitySystemMod.State s) {
      if (!isAdmin(p.method_64396()) && !isHead(p, s) && !Set.of("POLICE", "BORDER", "OFFICIAL").contains(s.roles.get(p.method_5667().toString()))) {
         for (IdentitySystemMod.Authority a : s.authorities.values()) {
            String role = a.members.get(p.method_5667().toString());
            if (role != null && (a.type.equals("POLICE") || a.type.equals("BORDER") || role.equals("POLICE") || role.equals("BORDER"))) {
               return true;
            }
         }

         return false;
      } else {
         return true;
      }
   }

   private static boolean sameStateCitizen(class_3222 p, String state) {
      for (IdentitySystemMod.Doc d : STATE.documents.values()) {
         if (d.uuid.equals(p.method_5667().toString()) && d.state.equals(state)) {
            return true;
         }
      }

      return false;
   }

   private static boolean hasInternet(class_3222 p) {
      try {
         Class<?> c = Class.forName("com.leon.vicemobile.api.MobileInternetApi");

         for (String m : List.of("hasInternet", "canUseInternet")) {
            try {
               if (c.getMethod(m, class_3222.class).invoke(null, p) instanceof Boolean b) {
                  return b;
               }
            } catch (Throwable var6) {
            }
         }
      } catch (Throwable var7) {
      }

      return true;
   }

   private static String posKey(class_3218 world, class_2338 pos) {
      return world.method_27983().method_29177() + ":" + pos.method_10263() + "," + pos.method_10264() + "," + pos.method_10260();
   }

   private static String randomCode() {
      String chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
      Random r = new Random();
      StringBuilder sb = new StringBuilder();

      for (int i = 0; i < 6; i++) {
         sb.append(chars.charAt(r.nextInt(chars.length())));
      }

      return sb.toString();
   }

   public static void msg(class_3222 p, String s) {
      p.method_7353(class_2561.method_43470(s), false);
   }

   public static void ensureLoaded(MinecraftServer server) {
      if (SERVER != server) {
         STATE = new IdentitySystemMod.IdentityState();
         ENTRY_EXIT = new IdentitySystemMod.EntryExitState();
      }

      SERVER = server;
      if (!STATE.loaded) {
         Path p = statePath(server);
         if (Files.exists(p)) {
            try {
               STATE = ViceAtomicStorage.readJson(p, IdentitySystemMod.IdentityState.class, new IdentitySystemMod.IdentityState(), "VICE Identity");
               if (STATE == null) {
                  STATE = new IdentitySystemMod.IdentityState();
               }
            } catch (Exception e) {
               STATE = new IdentitySystemMod.IdentityState();
            }
         }

         STATE.loaded = true;
      }

      if (!ENTRY_EXIT.loaded) {
         Path p = entryExitPath(server);
         if (Files.exists(p)) {
            try {
               ENTRY_EXIT = ViceAtomicStorage.readJson(p, IdentitySystemMod.EntryExitState.class, new IdentitySystemMod.EntryExitState(), "VICE Identity");
               if (ENTRY_EXIT == null) {
                  ENTRY_EXIT = new IdentitySystemMod.EntryExitState();
               }
            } catch (Exception e) {
               ENTRY_EXIT = new IdentitySystemMod.EntryExitState();
            }
         }

         ENTRY_EXIT.loaded = true;
      }

      syncCoreStatesIntoIdentityProfiles();
      migrateViceInstitutions();
   }

   private static void syncCoreStatesIntoIdentityProfiles() {
      for (ViceCoreState.Institution institution : ViceCoreState.INSTANCE.institutions.values()) {
         if (institution.type == ViceCoreState.InstitutionType.STATE && institution.metadata != null) {
            String code = institution.metadata.get("code");
            if (code != null && !code.isBlank()) {
               IdentitySystemMod.State state = STATE.states.computeIfAbsent(code, k -> new IdentitySystemMod.State());
               ensureStateCollections(state);
               state.code = code;
               state.name = institution.displayName;
               state.coreEntityId = institution.id;
               if (state.headUuid == null || state.headUuid.isBlank()) {
                  state.headUuid = institution.founderOwnerUuid;
               }

               if ((state.headName == null || state.headName.isBlank()) && institution.metadata != null) {
                  state.headName = institution.metadata.getOrDefault("headName", "");
               }
            }
         }
      }
   }

   private static void migrateViceInstitutions() {
      for (IdentitySystemMod.State state : STATE.states.values()) {
         ensureStateCollections(state);
         UUID head = parseUuid(state.headUuid);
         ViceCoreState.Institution stateInstitution = ViceJurisdictionService.createState(state.code, state.name, head, state.headName, "system");
         state.coreEntityId = stateInstitution.id;
         ViceInstitutionApi.addCapability(stateInstitution.id, "document_issuer", "system", "vice-identity");
         if (state.roles != null) {
            for (String uuid : state.roles.keySet()) {
               UUID official = parseUuid(uuid);
               if (official != null) {
                  ViceInstitutionApi.addEmployee(stateInstitution.id, official, ViceCoreState.EmployeeTier.OFFICER, "system");
               }
            }
         }

         if (state.authorities != null) {
            for (IdentitySystemMod.Authority authority : state.authorities.values()) {
               ViceCoreState.Institution authorityInstitution = ViceAuthorityService.createAuthority(
                  state.code, authority.type, authority.name, head, "system", "vice-identity"
               );
               if (authorityInstitution != null) {
                  authority.coreEntityId = authorityInstitution.id;
               }
            }
         }
      }
   }

   private static UUID parseUuid(String uuid) {
      try {
         return uuid != null && !uuid.isBlank() ? UUID.fromString(uuid) : null;
      } catch (Exception e) {
         return null;
      }
   }

   private static String normalizeStateKey(String state) {
      if (state == null) {
         return "";
      }

      String s = state.trim();
      if (STATE.states.containsKey(s.toUpperCase(Locale.ROOT))) {
         return s.toUpperCase(Locale.ROOT);
      }

      for (IdentitySystemMod.State st : STATE.states.values()) {
         if (st != null && st.name != null && st.name.equalsIgnoreCase(s)) {
            return st.code;
         }
      }

      return s.toUpperCase(Locale.ROOT);
   }

   private static void save() {
      if (SERVER != null) {
         ViceAtomicStorage.writeJson(statePath(SERVER), STATE, "VICE Identity");
         ViceAtomicStorage.writeJson(entryExitPath(SERVER), ENTRY_EXIT, "VICE Identity");
      }
   }

   private static Path statePath(MinecraftServer s) {
      return ViceWorldStorage.file(s, "vice-identity", "state.json");
   }

   private static Path entryExitPath(MinecraftServer s) {
      return ViceWorldStorage.file(s, "vice-identity", "entry_exit.json");
   }

   public static boolean lookingAtIdentityMachine(class_1937 world, class_1657 user) {
      try {
         class_3965 bhr = (class_3965)user.method_5745(6.0, 0.0F, false);
         class_2338 pos = bhr.method_17777();
         if (isIdentityMachine(world.method_8320(pos).method_26204())) {
            return true;
         }

         for (class_2350 d : class_2350.values()) {
            if (isIdentityMachine(world.method_8320(pos.method_10093(d)).method_26204())) {
               return true;
            }
         }
      } catch (Throwable var8) {
      }

      return false;
   }

   private static boolean isIdentityMachine(class_2248 block) {
      return block == IDENTITY_VERIFIER || block == BORDER_GATE;
   }

   public static void openDocumentViewer(class_3222 player, IdentitySystemMod.Doc d) {
      String title = (d.type.equals("PASSPORT") ? "Passport " : "National ID ") + d.number;
      String p1 = (d.type.equals("PASSPORT") ? "PASSPORT" : "NATIONAL ID") + "\nDocument No: " + d.number + "\nState: " + d.stateName + " (" + d.state + ")";
      AddressState.AddressRecord currentAddress = ViceAddressApi.getCurrentPlayerAddress(d.uuid);
      String addressLine = currentAddress == null ? "No registered residential address" : ViceAddressApi.format(currentAddress, false);
      String p2 = "Holder\nName: " + d.name + "\nDOB: " + d.dob + "\nAddress:\n" + addressLine + "\nUUID:\n" + d.uuid;
      String p3 = "Issue Data\nIssuing Authority:\n" + d.issuer + "\nAuthority Type: " + (d.issuerType == null ? "" : d.issuerType);
      String p4 = "Validity\nIssued: " + d.issueDate + "\nExpires: " + d.expiryDate + "\nRevoked: " + d.revoked;

      try {
         ServerPlayNetworking.send(player, new IdentitySystemMod.DocumentViewPayload(title, p1, p2, p3, p4));
      } catch (Throwable t) {
         msg(player, "§8----- §b" + title + "§8 -----");

         for (String line : (p1 + "\n" + p2 + "\n" + p3 + "\n" + p4).split("\\\\n")) {
            msg(player, "§7" + line);
         }
      }
   }

   public static class Authority {
      String name;
      String type;
      String coreEntityId;
      Map<String, String> members = new HashMap<>();
   }

   public static class BorderGateBlock extends class_2248 {
      public static final class_2746 POWERED = class_2741.field_12484;

      public BorderGateBlock(class_2251 settings) {
         super(settings);
         this.method_9590((class_2680)this.method_9564().method_11657(POWERED, false));
      }

      protected void method_9515(class_2690<class_2248, class_2680> b) {
         b.method_11667(new class_2769[]{POWERED});
      }

      public boolean method_9506(class_2680 state) {
         return true;
      }

      public int method_9524(class_2680 state, class_1922 world, class_2338 pos, class_2350 direction) {
         return state.method_11654(POWERED) ? 15 : 0;
      }

      public void method_9588(class_2680 state, class_3218 world, class_2338 pos, class_5819 random) {
         world.method_8652(pos, (class_2680)state.method_11657(POWERED, false), 3);
         world.method_8408(pos, this);
      }

      public static void pulse(class_3218 world, class_2338 pos) {
         class_2680 s = world.method_8320(pos);
         if (s.method_26204() instanceof IdentitySystemMod.BorderGateBlock) {
            world.method_8652(pos, (class_2680)s.method_11657(POWERED, true), 3);
            world.method_8408(pos, s.method_26204());
            world.method_64310(pos, s.method_26204(), 20);
         }
      }
   }

   private enum BorderMovement {
      ENTRY,
      EXIT,
      UNKNOWN;
   }

   public static class Doc {
      String type;
      String state;
      String stateName;
      String uuid;
      String name;
      String dob;
      String number;
      String issuer;
      String issuerType;
      String issueDate;
      String expiryDate;
      boolean revoked;
   }

   private static class DocOrPlayer {
      String uuid;
      String name;
      String state;
   }

   public static class DocumentItem extends class_1792 {
      public DocumentItem(class_1793 settings) {
         super(settings);
      }

      public class_1269 method_7836(class_1937 world, class_1657 user, class_1268 hand) {
         if (!world.method_8608() && user instanceof class_3222 sp) {
            IdentitySystemMod.ensureLoaded(((class_3218)world).method_8503());
            if (IdentitySystemMod.lookingAtIdentityMachine(world, user)) {
               return class_1269.field_5811;
            }

            IdentitySystemMod.Doc doc = IdentitySystemMod.docFromStack(user.method_5998(hand));
            if (doc != null) {
               IdentitySystemMod.openDocumentViewer(sp, doc);
               return class_1269.field_5812;
            }
         }

         return class_1269.field_5811;
      }
   }

   public record DocumentViewPayload(String title, String page1, String page2, String page3, String page4) implements class_8710 {
      public static final class_9154<IdentitySystemMod.DocumentViewPayload> ID = new class_9154(IdentitySystemMod.DOCUMENT_VIEW_PACKET_ID);
      public static final class_9139<class_2540, IdentitySystemMod.DocumentViewPayload> CODEC = class_8710.method_56484((payload, buf) -> {
         buf.method_10814(payload.title);
         buf.method_10814(payload.page1);
         buf.method_10814(payload.page2);
         buf.method_10814(payload.page3);
         buf.method_10814(payload.page4);
      }, buf -> new IdentitySystemMod.DocumentViewPayload(buf.method_19772(), buf.method_19772(), buf.method_19772(), buf.method_19772(), buf.method_19772()));

      public class_9154<? extends class_8710> method_56479() {
         return ID;
      }
   }

   public static class EntryBan {
      String uuid;
      String name;
      String citizenshipState;
      String reason;
      String createdBy;
      String createdAt;
   }

   private static class EntryDecision {
      boolean allowed;
      String status;
      String reason;
      String warning;
   }

   public static class EntryExitState {
      boolean loaded = false;
      Map<String, IdentitySystemMod.StayRecord> activeStays = new HashMap<>();
      List<IdentitySystemMod.StayRecord> history = new ArrayList<>();
   }

   public static class IdentityState {
      boolean loaded = false;
      Map<String, IdentitySystemMod.State> states = new HashMap<>();
      Map<String, IdentitySystemMod.Doc> documents = new HashMap<>();
      Map<String, String> gates = new HashMap<>();
      Map<String, IdentitySystemMod.Visa> visas = new HashMap<>();
      Map<String, IdentitySystemMod.KnownPlayer> knownPlayers = new HashMap<>();
   }

   public static class KnownPlayer {
      String uuid;
      String name;
      long lastSeen;
   }

   record PlayerRef(UUID uuid, String name) {
   }

   public static class State {
      String code;
      String name;
      String headUuid;
      String headName;
      String coreEntityId;
      Map<String, String> roles = new HashMap<>();
      Map<String, IdentitySystemMod.Authority> authorities = new HashMap<>();
      Map<String, String> blacklist = new HashMap<>();
      Map<String, IdentitySystemMod.EntryBan> entryBans = new HashMap<>();
      boolean rejectForeignersWithDueTax = false;
      Set<String> visaRequired = new HashSet<>();
      Set<String> acceptedIdStates = new HashSet<>();
      String treasuryAccount = "";
      double vatRate = 0.0;
      Map<String, Double> companyVatRates = new HashMap<>();
   }

   public static class StayRecord {
      String state;
      String passportNumber;
      String holderUuid;
      String holderName;
      String nationality;
      String entryTime;
      String exitTime;
      String gate;
      long entryMillis;
      long exitMillis;
   }

   public static class VerifyResult {
      IdentitySystemMod.Doc doc;
      boolean valid;
      boolean allowed;
      boolean blacklisted;
      String status;
      String reason;
      IdentitySystemMod.Visa visa;

      String publicStatus() {
         return (this.valid ? "§a" : "§c") + this.status;
      }
   }

   public static class Visa {
      String number;
      String state;
      String passportNumber;
      String holderUuid;
      String holderName;
      String issuer;
      String issueDate;
      String expiryDate;
   }
}
