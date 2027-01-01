package com.leon.vicejustice;

import com.leon.vicecore.ViceCoreState;
import com.leon.vicecore.api.ViceGameplayAuthorityService;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopping;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.minecraft.class_2168;
import net.minecraft.class_2170;
import net.minecraft.class_2561;
import net.minecraft.class_3222;

public class JusticeAddon implements ModInitializer {
   public static final String MOD_ID = "vice-justice";
   public static final String MOD_VERSION = "0.7.2-beta";
   private int ticks;

   public void onInitialize() {
      System.out.println("[VICE Justice] Registered law enforcement/court provider v0.7.2-beta");
      ViceCoreState.INSTANCE.integrationRegistry.register("justice", "vice-justice", "0.7.2-beta");
      ServerLifecycleEvents.SERVER_STARTED.register(JusticeState.INSTANCE::attachServer);
      ServerLifecycleEvents.SERVER_STOPPING.register((ServerStopping)server -> JusticeState.INSTANCE.save());
      ServerTickEvents.END_SERVER_TICK.register((EndTick)server -> {
         if (++this.ticks >= 100) {
            this.ticks = 0;
            tickIntakeAndRelease(server.method_3760().method_14571());
            JusticeState.INSTANCE.save();
         }
      });
      CommandRegistrationCallback.EVENT.register((CommandRegistrationCallback)(d, r, e) -> register(d));
   }

   private static void register(CommandDispatcher<class_2168> d) {
      LiteralArgumentBuilder<class_2168> police = (LiteralArgumentBuilder<class_2168>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247(
                                 "police"
                              )
                              .then(
                                 ((LiteralArgumentBuilder)class_2170.method_9247("case")
                                       .then(
                                          class_2170.method_9247("open")
                                             .then(
                                                class_2170.method_9244("player", StringArgumentType.word())
                                                   .then(class_2170.method_9244("title", StringArgumentType.greedyString()).executes(JusticeAddon::openCase))
                                             )
                                       ))
                                    .then(
                                       class_2170.method_9247("submit")
                                          .then(class_2170.method_9244("caseId", StringArgumentType.word()).executes(c -> status(c, "REFERRED_TO_PROSECUTOR")))
                                    )
                              ))
                           .then(
                              class_2170.method_9247("fine")
                                 .then(
                                    class_2170.method_9247("issue")
                                       .then(
                                          class_2170.method_9244("player", StringArgumentType.word())
                                             .then(
                                                class_2170.method_9244("amount", LongArgumentType.longArg(0L))
                                                   .then(
                                                      class_2170.method_9244("currency", StringArgumentType.word())
                                                         .then(class_2170.method_9244("reason", StringArgumentType.greedyString()).executes(JusticeAddon::fine))
                                                   )
                                             )
                                       )
                                 )
                           ))
                        .then(
                           class_2170.method_9247("warrant")
                              .then(
                                 class_2170.method_9247("request")
                                    .then(
                                       class_2170.method_9244("type", StringArgumentType.word())
                                          .then(
                                             class_2170.method_9244("caseId", StringArgumentType.word())
                                                .then(
                                                   class_2170.method_9244("target", StringArgumentType.word())
                                                      .then(
                                                         class_2170.method_9244("reason", StringArgumentType.greedyString())
                                                            .executes(JusticeAddon::warrantRequest)
                                                      )
                                                )
                                          )
                                    )
                              )
                        ))
                     .then(
                        class_2170.method_9247("warrant")
                           .then(
                              class_2170.method_9247("execute")
                                 .then(class_2170.method_9244("warrantId", StringArgumentType.word()).executes(JusticeAddon::warrantExecute))
                           )
                     ))
                  .then(
                     class_2170.method_9247("detain")
                        .then(
                           class_2170.method_9244("player", StringArgumentType.word())
                              .then(
                                 class_2170.method_9244("minutes", IntegerArgumentType.integer(1))
                                    .then(
                                       class_2170.method_9244("facilityId", StringArgumentType.word())
                                          .then(class_2170.method_9244("reason", StringArgumentType.greedyString()).executes(JusticeAddon::detain))
                                    )
                              )
                        )
                  ))
               .then(class_2170.method_9247("release").then(class_2170.method_9244("player", StringArgumentType.word()).executes(JusticeAddon::release))))
            .then(
               class_2170.method_9247("wanted")
                  .then(class_2170.method_9247("check").then(class_2170.method_9244("player", StringArgumentType.word()).executes(JusticeAddon::wanted)))
            ))
         .then(class_2170.method_9247("records").then(class_2170.method_9244("player", StringArgumentType.word()).executes(JusticeAddon::records)));
      d.register(police);
      LiteralArgumentBuilder<class_2168> court = class_2170.method_9247("court");
      court.then(
         ((LiteralArgumentBuilder)class_2170.method_9247("case")
               .then(class_2170.method_9247("view").then(class_2170.method_9244("caseId", StringArgumentType.word()).executes(c -> {
                  JusticeState.JusticeCase jc = JusticeState.INSTANCE.cases.get(StringArgumentType.getString(c, "caseId"));
                  msg((class_2168)c.getSource(), jc == null ? "§cUnknown case." : caseLine(jc));
                  return jc == null ? 0 : 1;
               }))))
            .then(class_2170.method_9247("list").executes(c -> {
               JusticeState.INSTANCE.cases.values().forEach(jc -> msg((class_2168)c.getSource(), caseLine(jc)));
               return 1;
            }))
      );
      court.then(
         class_2170.method_9247("warrant")
            .then(class_2170.method_9247("issue").then(class_2170.method_9244("warrantId", StringArgumentType.word()).executes(c -> {
               JusticeState.Warrant w = JusticeState.INSTANCE.warrants.get(StringArgumentType.getString(c, "warrantId"));
               if (w == null) {
                  msg((class_2168)c.getSource(), "§cUnknown warrant.");
                  return 0;
               } else {
                  w.status = JusticeState.WarrantStatus.ACTIVE.name();
                  JusticeState.INSTANCE.save();
                  msg((class_2168)c.getSource(), "§aWarrant issued/active.");
                  return 1;
               }
            })))
      );
      court.then(
         class_2170.method_9247("judgment")
            .then(
               class_2170.method_9247("issue")
                  .then(
                     class_2170.method_9244("caseId", StringArgumentType.word())
                        .then(
                           class_2170.method_9244("verdict", StringArgumentType.word())
                              .then(class_2170.method_9244("reason", StringArgumentType.greedyString()).executes(c -> {
                                 JusticeState.JusticeCase jc = JusticeState.INSTANCE.cases.get(StringArgumentType.getString(c, "caseId"));
                                 if (jc == null) {
                                    msg((class_2168)c.getSource(), "§cUnknown case.");
                                    return 0;
                                 } else {
                                    jc.status = "JUDGMENT_ISSUED";
                                    jc.description = "Verdict: "
                                       + StringArgumentType.getString(c, "verdict")
                                       + "; "
                                       + StringArgumentType.getString(c, "reason");
                                    jc.updatedTimestamp = ViceCoreState.now();
                                    JusticeState.INSTANCE.save();
                                    msg((class_2168)c.getSource(), "§aJudgment recorded.");
                                    return 1;
                                 }
                              }))
                        )
                  )
            )
      );
      d.register(court);
      LiteralArgumentBuilder<class_2168> jail = (LiteralArgumentBuilder<class_2168>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247(
                                 "jail"
                              )
                              .then(
                                 ((LiteralArgumentBuilder)class_2170.method_9247("create").requires(JusticeAddon::admin))
                                    .then(
                                       class_2170.method_9244("jurisdiction", StringArgumentType.word())
                                          .then(
                                             class_2170.method_9244("territoryId", StringArgumentType.word())
                                                .then(class_2170.method_9244("name", StringArgumentType.string()).executes(c -> facility(c, "JAIL")))
                                          )
                                    )
                              ))
                           .then(
                              ((LiteralArgumentBuilder)class_2170.method_9247("prison").requires(JusticeAddon::admin))
                                 .then(
                                    class_2170.method_9244("jurisdiction", StringArgumentType.word())
                                       .then(
                                          class_2170.method_9244("territoryId", StringArgumentType.word())
                                             .then(class_2170.method_9244("name", StringArgumentType.string()).executes(c -> facility(c, "PRISON")))
                                       )
                                 )
                           ))
                        .then(
                           class_2170.method_9247("cell")
                              .then(
                                 ((LiteralArgumentBuilder)class_2170.method_9247("add").requires(JusticeAddon::admin))
                                    .then(
                                       class_2170.method_9244("facilityId", StringArgumentType.word())
                                          .then(class_2170.method_9244("cellTerritoryId", StringArgumentType.word()).executes(JusticeAddon::cellAdd))
                                    )
                              )
                        ))
                     .then(
                        ((LiteralArgumentBuilder)class_2170.method_9247("set-spawn").requires(JusticeAddon::admin))
                           .then(class_2170.method_9244("facilityId", StringArgumentType.word()).executes(c -> setPoint(c, true)))
                     ))
                  .then(
                     ((LiteralArgumentBuilder)class_2170.method_9247("set-release").requires(JusticeAddon::admin))
                        .then(class_2170.method_9244("facilityId", StringArgumentType.word()).executes(c -> setPoint(c, false)))
                  ))
               .then(class_2170.method_9247("status").then(class_2170.method_9244("player", StringArgumentType.word()).executes(JusticeAddon::detentionStatus))))
            .then(class_2170.method_9247("release").then(class_2170.method_9244("player", StringArgumentType.word()).executes(JusticeAddon::release))))
         .then(
            class_2170.method_9247("list")
               .executes(
                  c -> {
                     JusticeState.INSTANCE
                        .facilities
                        .values()
                        .forEach(
                           f -> msg(
                              (class_2168)c.getSource(),
                              "§e" + f.id + " §f" + f.name + " §7cells=" + f.cellTerritoryIds.size() + " occupied=" + f.occupiedCells.size()
                           )
                        );
                     return 1;
                  }
               )
         );
      d.register(jail);
      LiteralArgumentBuilder<class_2168> law = (LiteralArgumentBuilder<class_2168>)((LiteralArgumentBuilder)class_2170.method_9247("law")
            .then(
               ((LiteralArgumentBuilder)class_2170.method_9247("create").requires(JusticeAddon::admin))
                  .then(
                     class_2170.method_9244("jurisdiction", StringArgumentType.word())
                        .then(
                           class_2170.method_9244("code", StringArgumentType.word())
                              .then(class_2170.method_9244("title", StringArgumentType.greedyString()).executes(c -> {
                                 JusticeState.LawRule l = new JusticeState.LawRule();
                                 l.id = "law-" + UUID.randomUUID();
                                 l.jurisdictionId = StringArgumentType.getString(c, "jurisdiction");
                                 l.code = StringArgumentType.getString(c, "code");
                                 l.title = StringArgumentType.getString(c, "title");
                                 JusticeState.INSTANCE.laws.put(l.code, l);
                                 JusticeState.INSTANCE.save();
                                 msg((class_2168)c.getSource(), "§aLaw created: §f" + l.code);
                                 return 1;
                              }))
                        )
                  )
            ))
         .then(class_2170.method_9247("list").executes(c -> {
            JusticeState.INSTANCE.laws.values().forEach(l -> msg((class_2168)c.getSource(), "§e" + l.code + " §f" + l.title));
            return 1;
         }));
      d.register(law);
   }

   private static int openCase(CommandContext<class_2168> c) {
      JusticeAddon.PlayerRef suspect = playerRef((class_2168)c.getSource(), StringArgumentType.getString(c, "player"));
      JusticeState.JusticeCase jc = new JusticeState.JusticeCase();
      jc.id = "case-" + UUID.randomUUID();
      jc.caseNumber = "CASE-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
      jc.suspectPlayerUuid = suspect.id;
      jc.suspectName = suspect.name;
      jc.title = StringArgumentType.getString(c, "title");
      jc.createdTimestamp = jc.updatedTimestamp = ViceCoreState.now();
      JusticeState.INSTANCE.cases.put(jc.id, jc);
      JusticeState.INSTANCE.save();
      msg(
         (class_2168)c.getSource(),
         "§aCase opened: §f" + jc.caseNumber + " §7for " + suspect.name + (suspect.online ? "" : " §8(offline fallback target)") + " §8Command ref: " + jc.id
      );
      return 1;
   }

   private static int status(CommandContext<class_2168> c, String st) {
      JusticeState.JusticeCase jc = JusticeState.INSTANCE.cases.get(StringArgumentType.getString(c, "caseId"));
      if (jc == null) {
         msg((class_2168)c.getSource(), "§cUnknown case.");
         return 0;
      } else {
         jc.status = st;
         jc.updatedTimestamp = ViceCoreState.now();
         JusticeState.INSTANCE.save();
         msg((class_2168)c.getSource(), "§aCase status updated: " + st);
         return 1;
      }
   }

   private static int fine(CommandContext<class_2168> c) {
      JusticeAddon.PlayerRef target = playerRef((class_2168)c.getSource(), StringArgumentType.getString(c, "player"));
      JusticeState.Fine f = new JusticeState.Fine();
      f.id = "fine-" + UUID.randomUUID();
      f.fineNumber = "FINE-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
      f.targetPlayerUuid = target.id;
      f.amount = LongArgumentType.getLong(c, "amount");
      f.currency = StringArgumentType.getString(c, "currency");
      f.reason = StringArgumentType.getString(c, "reason");
      ViceCoreState.DocumentRecord doc = ViceCoreState.INSTANCE
         .createDocument(ViceCoreState.DocumentType.FINE, null, f.targetPlayerUuid, "Fine " + f.fineNumber, f.amount, f.currency, "vice-justice");
      f.linkedDocumentId = doc.id;
      JusticeState.INSTANCE.fines.put(f.id, f);
      JusticeState.INSTANCE.save();
      msg((class_2168)c.getSource(), "§aFine issued: §f" + f.fineNumber + (target.online ? "" : " §8(offline fallback target)"));
      return 1;
   }

   private static int warrantRequest(CommandContext<class_2168> c) {
      JusticeState.Warrant w = new JusticeState.Warrant();
      w.id = "warrant-" + UUID.randomUUID();
      w.warrantNumber = "WAR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
      w.type = StringArgumentType.getString(c, "type").toUpperCase(Locale.ROOT);
      w.caseId = StringArgumentType.getString(c, "caseId");
      String target = StringArgumentType.getString(c, "target");
      if (w.type.contains("PROPERTY")) {
         w.targetTerritoryId = target;
      } else {
         w.targetPlayerUuid = playerRef((class_2168)c.getSource(), target).id;
      }

      w.reason = StringArgumentType.getString(c, "reason");
      w.createdTimestamp = ViceCoreState.now();
      JusticeState.INSTANCE.warrants.put(w.id, w);
      JusticeState.INSTANCE.save();
      msg((class_2168)c.getSource(), "§aWarrant requested: §f" + w.warrantNumber + " §8Command ref: " + w.id);
      return 1;
   }

   private static int warrantExecute(CommandContext<class_2168> c) {
      JusticeState.Warrant w = JusticeState.INSTANCE.warrants.get(StringArgumentType.getString(c, "warrantId"));
      if (w == null) {
         msg((class_2168)c.getSource(), "§cUnknown warrant.");
         return 0;
      } else {
         w.status = JusticeState.WarrantStatus.EXECUTED.name();
         w.executedTimestamp = ViceCoreState.now();
         JusticeState.INSTANCE.save();
         msg((class_2168)c.getSource(), "§aWarrant marked executed.");
         return 1;
      }
   }

   private static int facility(CommandContext<class_2168> c, String type) {
      String tid = StringArgumentType.getString(c, "territoryId");
      ViceCoreState.Territory territory = ViceCoreState.INSTANCE.territories.get(tid);
      if (territory == null) {
         msg((class_2168)c.getSource(), "§cUnknown territory.");
         return 0;
      } else {
         JusticeState.DetentionFacility f = new JusticeState.DetentionFacility();
         f.id = "facility-" + UUID.randomUUID();
         f.jurisdictionId = StringArgumentType.getString(c, "jurisdiction");
         f.territoryId = tid;
         f.name = StringArgumentType.getString(c, "name");
         f.type = type;
         JusticeState.INSTANCE.facilities.put(f.id, f);
         JusticeState.INSTANCE.save();
         msg(
            (class_2168)c.getSource(),
            "§a" + type + " facility created: §f" + f.name + "§7. Add 3D cell territories with /jail cell add. §8Command ref: " + f.id
         );
         return 1;
      }
   }

   private static int cellAdd(CommandContext<class_2168> c) {
      JusticeState.DetentionFacility f = JusticeState.INSTANCE.facilities.get(StringArgumentType.getString(c, "facilityId"));
      String cell = StringArgumentType.getString(c, "cellTerritoryId");
      ViceCoreState.Territory t = ViceCoreState.INSTANCE.territories.get(cell);
      if (f == null || t == null) {
         msg((class_2168)c.getSource(), "§cUnknown facility or cell territory.");
         return 0;
      }

      if (t.mode != ViceCoreState.TerritoryMode.THREE_D) {
         msg((class_2168)c.getSource(), "§cCell territory must be THREE_D. Use /twand mode 3d for cells or /territory-y-range <id> <minY> <maxY>.");
         return 0;
      }

      if (!f.cellTerritoryIds.contains(cell)) {
         f.cellTerritoryIds.add(cell);
      }

      t.purpose = ViceCoreState.TerritoryPurpose.DETENTION_CELL;
      t.parentTerritoryId = f.territoryId;
      ViceCoreState.INSTANCE.markTerritoriesDirty();
      JusticeState.INSTANCE.save();
      msg((class_2168)c.getSource(), "§aCell added: §f" + displayTerritory(cell) + " §8Command ref: " + cell);
      return 1;
   }

   private static int setPoint(CommandContext<class_2168> c, boolean spawn) {
      JusticeState.DetentionFacility f = JusticeState.INSTANCE.facilities.get(StringArgumentType.getString(c, "facilityId"));
      if (f == null) {
         msg((class_2168)c.getSource(), "§cUnknown facility.");
         return 0;
      }

      class_3222 p;
      try {
         p = ((class_2168)c.getSource()).method_9207();
      } catch (Exception ex) {
         msg((class_2168)c.getSource(), "§cThis command must be run by a player.");
         return 0;
      }

      if (spawn) {
         f.spawnX = p.method_31477();
         f.spawnY = p.method_31478();
         f.spawnZ = p.method_31479();
      } else {
         f.releaseX = p.method_31477();
         f.releaseY = p.method_31478();
         f.releaseZ = p.method_31479();
      }

      JusticeState.INSTANCE.save();
      msg((class_2168)c.getSource(), spawn ? "§aSpawn point set." : "§aRelease point set.");
      return 1;
   }

   private static int detain(CommandContext<class_2168> c) {
      JusticeAddon.PlayerRef target = playerRef((class_2168)c.getSource(), StringArgumentType.getString(c, "player"));
      JusticeState.DetentionFacility f = JusticeState.INSTANCE.facilities.get(StringArgumentType.getString(c, "facilityId"));
      if (f == null) {
         msg((class_2168)c.getSource(), "§cUnknown facility.");
         return 0;
      }

      String cell = freeCell(f);
      if (cell == null) {
         msg((class_2168)c.getSource(), "§cNo free cell in this facility. Add more 3D cell territories.");
         return 0;
      }

      JusticeState.DetentionRecord d = new JusticeState.DetentionRecord();
      d.id = "det-" + UUID.randomUUID();
      d.playerUuid = target.id;
      d.playerName = target.name;
      d.facilityId = f.id;
      d.cellTerritoryId = cell;
      d.reason = StringArgumentType.getString(c, "reason");
      d.detainedTimestamp = ViceCoreState.now();
      d.releaseTimestamp = Instant.now().plusSeconds(IntegerArgumentType.getInteger(c, "minutes") * 60L).toString();
      f.occupiedCells.put(cell, d.playerUuid);
      if (target.entity != null) {
         d.originalX = target.entity.method_31477();
         d.originalY = target.entity.method_31478();
         d.originalZ = target.entity.method_31479();
         d.intakePending = false;
         teleportToCellOrSpawn(target.entity, f, cell);
      } else {
         d.intakePending = true;
      }

      JusticeState.INSTANCE.detentions.put(d.id, d);
      JusticeState.INSTANCE.save();
      msg(
         (class_2168)c.getSource(),
         "§aPlayer detained in cell §f"
            + displayTerritory(cell)
            + "§a until §f"
            + d.releaseTimestamp
            + (target.online ? "" : " §8(offline intake pending)")
            + " §8Cell ref: "
            + cell
      );
      return 1;
   }

   private static void teleportToCellOrSpawn(class_3222 p, JusticeState.DetentionFacility f, String cell) {
      ViceCoreState.Territory t = ViceCoreState.INSTANCE.territories.get(cell);
      if (t != null && t.mode == ViceCoreState.TerritoryMode.THREE_D && t.minY != null && !t.points.isEmpty()) {
         int minX = t.points.stream().mapToInt(pt -> pt.x).min().orElse(f.spawnX);
         int maxX = t.points.stream().mapToInt(pt -> pt.x).max().orElse(f.spawnX);
         int minZ = t.points.stream().mapToInt(pt -> pt.z).min().orElse(f.spawnZ);
         int maxZ = t.points.stream().mapToInt(pt -> pt.z).max().orElse(f.spawnZ);
         p.method_5859((minX + maxX) / 2.0, t.minY.intValue() + 1.0, (minZ + maxZ) / 2.0);
      } else {
         p.method_5859(f.spawnX + 0.5, f.spawnY, f.spawnZ + 0.5);
      }
   }

   private static String freeCell(JusticeState.DetentionFacility f) {
      for (String id : f.cellTerritoryIds) {
         if (!f.occupiedCells.containsKey(id)) {
            return id;
         }
      }

      return null;
   }

   private static int release(CommandContext<class_2168> c) {
      String p = StringArgumentType.getString(c, "player");

      for (JusticeState.DetentionRecord d : JusticeState.INSTANCE.detentions.values()) {
         if ("ACTIVE".equals(d.status) && matches(d, p)) {
            doRelease((class_2168)c.getSource(), d);
            return 1;
         }
      }

      msg((class_2168)c.getSource(), "§cNo active detention for player.");
      return 0;
   }

   private static int detentionStatus(CommandContext<class_2168> c) {
      String p = StringArgumentType.getString(c, "player");
      boolean any = false;

      for (JusticeState.DetentionRecord d : JusticeState.INSTANCE.detentions.values()) {
         if (matches(d, p)) {
            msg(
               (class_2168)c.getSource(),
               "§e"
                  + d.id
                  + " §f"
                  + d.status
                  + " §7facility="
                  + d.facilityId
                  + " cell="
                  + d.cellTerritoryId
                  + " pending="
                  + d.intakePending
                  + " release="
                  + d.releaseTimestamp
            );
            any = true;
         }
      }

      if (!any) {
         msg((class_2168)c.getSource(), "§7No detention records for player.");
      }

      return any ? 1 : 0;
   }

   private static void tickIntakeAndRelease(List<class_3222> players) {
      Instant now = Instant.now();

      for (JusticeState.DetentionRecord d : JusticeState.INSTANCE.detentions.values()) {
         if ("ACTIVE".equals(d.status)) {
            for (class_3222 p : players) {
               if (matchesOnline(d, p)) {
                  if (d.intakePending) {
                     JusticeState.DetentionFacility f = JusticeState.INSTANCE.facilities.get(d.facilityId);
                     if (f != null) {
                        d.playerUuid = p.method_5845();
                        d.playerName = p.method_5477().getString();
                        d.originalX = p.method_31477();
                        d.originalY = p.method_31478();
                        d.originalZ = p.method_31479();
                        d.intakePending = false;
                        teleportToCellOrSpawn(p, f, d.cellTerritoryId);
                     }
                  }
                  break;
               }
            }

            if (d.releaseTimestamp != null && Instant.parse(d.releaseTimestamp).isBefore(now)) {
               class_3222 online = null;

               for (class_3222 p : players) {
                  if (matchesOnline(d, p)) {
                     online = p;
                     break;
                  }
               }

               doRelease(online == null ? null : online.method_64396(), d);
            }
         }
      }
   }

   private static void doRelease(class_2168 src, JusticeState.DetentionRecord d) {
      JusticeState.DetentionFacility f = JusticeState.INSTANCE.facilities.get(d.facilityId);
      class_3222 p = src == null ? null : findOnline(src, d.playerUuid, d.playerName);
      if (f != null) {
         f.occupiedCells.remove(d.cellTerritoryId);
         if (p != null) {
            p.method_5859(f.releaseX + 0.5, f.releaseY, f.releaseZ + 0.5);
         }
      }

      d.status = JusticeState.DetentionStatus.RELEASED.name();
      d.intakePending = false;
      JusticeState.INSTANCE.save();
      if (p != null) {
         p.method_7353(class_2561.method_43470("§aYou have been released from detention."), false);
      }

      if (src != null) {
         msg(src, "§aDetention released for §f" + d.playerName);
      }
   }

   private static int wanted(CommandContext<class_2168> c) {
      String p = StringArgumentType.getString(c, "player");
      boolean any = false;

      for (JusticeState.Warrant w : JusticeState.INSTANCE.warrants.values()) {
         if (p.equals(w.targetPlayerUuid) || p.equalsIgnoreCase(w.targetPlayerUuid)) {
            msg((class_2168)c.getSource(), "§e" + w.id + " §f" + w.type + " §7" + w.status + " §f" + w.reason);
            any = true;
         }
      }

      if (!any) {
         msg((class_2168)c.getSource(), "§7No warrants found for target.");
      }

      return any ? 1 : 0;
   }

   private static int records(CommandContext<class_2168> c) {
      String p = StringArgumentType.getString(c, "player");
      int count = 0;

      for (JusticeState.JusticeCase jc : JusticeState.INSTANCE.cases.values()) {
         if (matches(jc.suspectPlayerUuid, jc.suspectName, p)) {
            msg((class_2168)c.getSource(), caseLine(jc));
            count++;
         }
      }

      for (JusticeState.Fine f : JusticeState.INSTANCE.fines.values()) {
         if (matches(f.targetPlayerUuid, null, p)) {
            msg((class_2168)c.getSource(), "§e" + f.fineNumber + " §f" + f.amount + " " + f.currency + " §7" + f.reason);
            count++;
         }
      }

      for (JusticeState.DetentionRecord d : JusticeState.INSTANCE.detentions.values()) {
         if (matches(d, p)) {
            msg((class_2168)c.getSource(), "§e" + d.id + " §f" + d.status + " §7cell=" + d.cellTerritoryId);
            count++;
         }
      }

      if (count == 0) {
         msg((class_2168)c.getSource(), "§7No records found for target.");
      }

      return count > 0 ? 1 : 0;
   }

   private static JusticeAddon.PlayerRef playerRef(class_2168 src, String ref) {
      class_3222 online = src.method_9211().method_3760().method_14566(ref);
      return online != null
         ? new JusticeAddon.PlayerRef(online.method_5845(), online.method_5477().getString(), true, online)
         : new JusticeAddon.PlayerRef(ref, ref, false, null);
   }

   private static class_3222 findOnline(class_2168 src, String id, String name) {
      for (class_3222 p : src.method_9211().method_3760().method_14571()) {
         if (matchesOnline(id, name, p)) {
            return p;
         }
      }

      return null;
   }

   private static boolean matches(JusticeState.DetentionRecord d, String ref) {
      return matches(d.playerUuid, d.playerName, ref);
   }

   private static boolean matches(String id, String name, String ref) {
      return ref != null && (ref.equals(id) || ref.equalsIgnoreCase(String.valueOf(name)));
   }

   private static boolean matchesOnline(JusticeState.DetentionRecord d, class_3222 p) {
      return matchesOnline(d.playerUuid, d.playerName, p);
   }

   private static boolean matchesOnline(String id, String name, class_3222 p) {
      return p.method_5845().equals(id)
         || p.method_5477().getString().equalsIgnoreCase(String.valueOf(name))
         || p.method_5477().getString().equalsIgnoreCase(String.valueOf(id));
   }

   private static String caseLine(JusticeState.JusticeCase jc) {
      return "§e" + jc.id + " §f" + jc.caseNumber + " §7" + jc.status + " §f" + jc.title + " §7suspect=" + jc.suspectName;
   }

   private static String displayTerritory(String id) {
      ViceCoreState.Territory t = ViceCoreState.INSTANCE.territories.get(id);
      return t == null ? id : (t.name != null && !t.name.isBlank() ? t.name : id);
   }

   private static String displayFacility(String id) {
      JusticeState.DetentionFacility f = JusticeState.INSTANCE.facilities.get(id);
      return f == null ? id : (f.name != null && !f.name.isBlank() ? f.name : id);
   }

   private static boolean admin(class_2168 s) {
      return ViceGameplayAuthorityService.canRun(
         s, "justice_authority", "police_authority", "court_authority", "prosecutor_authority", "warrant_issuer", "sentence_executor"
      );
   }

   private static void msg(class_2168 s, String m) {
      if (s != null) {
         s.method_9226(() -> class_2561.method_43470(m), false);
      }
   }

   private record PlayerRef(String id, String name, boolean online, class_3222 entity) {
   }
}
