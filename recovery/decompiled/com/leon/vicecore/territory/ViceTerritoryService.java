package com.leon.vicecore.territory;

import com.leon.vicecore.ViceCoreMod;
import com.leon.vicecore.ViceCoreState;
import com.leon.vicecore.api.ViceCoreEvents;
import com.leon.vicecore.api.ViceCorePermissions;
import com.leon.vicecore.transaction.ViceTransaction;
import com.leon.vicecore.transaction.ViceTransactionManager;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.class_1309;
import net.minecraft.class_1657;
import net.minecraft.class_1799;
import net.minecraft.class_1937;
import net.minecraft.class_2170;
import net.minecraft.class_2338;
import net.minecraft.class_2561;
import net.minecraft.class_3218;
import net.minecraft.class_3222;

public final class ViceTerritoryService {
   private static final Map<String, ViceTerritoryService.DraftSession> SESSIONS = new HashMap<>();
   private static final Set<class_2338> SUPPRESSED_MARKER_BREAKS = new HashSet<>();
   private static final Map<UUID, class_2338[]> BUILD_VALUATION_SELECTIONS = new HashMap<>();

   private ViceTerritoryService() {
   }

   public static ViceCoreState.Territory createDraft(class_3222 player, String institutionRef, String name) {
      ViceCoreState.Institution institution = resolveInstitutionOrJurisdictionOwner(institutionRef);
      return createDraft(player, institutionRef, name, inferPurpose(institution));
   }

   public static ViceCoreState.Territory createDraft(class_3222 player, String institutionRef, String name, ViceCoreState.TerritoryPurpose purpose) {
      ViceCoreState.Jurisdiction jurisdiction = ViceCoreState.INSTANCE.findJurisdiction(institutionRef);
      ViceCoreState.Institution institution = jurisdiction == null
         ? resolveInstitutionOrJurisdictionOwner(institutionRef)
         : ViceCoreState.INSTANCE.institutions.get(jurisdiction.governingInstitutionId);
      if (institution != null && authorized(player, institution.id)) {
         String institutionId = institution.id;
         String id = ViceCoreState.stableId("territory", name, ViceCoreState.INSTANCE.territories.keySet());
         ViceCoreState.Territory t = new ViceCoreState.Territory();
         t.id = id;
         t.name = name;
         t.purpose = purpose == null ? ViceCoreState.TerritoryPurpose.OTHER : purpose;
         t.mode = defaultModeForPurpose(t.purpose);
         t.ownerInstitutionId = institutionId;
         t.legalOwnerInstitutionId = institutionId;
         t.controllerInstitutionId = institutionId;
         if (jurisdiction != null) {
            t.jurisdictionId = jurisdiction.id;
         }

         t.status = ViceCoreState.TerritoryStatus.DRAFT;
         ViceCoreState.INSTANCE.territories.put(id, t);
         ViceTerritoryService.DraftSession draft = new ViceTerritoryService.DraftSession(id, player.method_5667(), ViceCoreState.TerritoryChangeType.CREATE);
         draft.mode = t.mode;
         SESSIONS.put(id, draft);
         ViceCoreState.INSTANCE
            .log(player.method_5667().toString(), "vice-core", "territory.draft_create", "territory", id, null, name, Map.of("institution", institutionId));
         ((ViceCoreEvents.TerritoryDraftCreated)ViceCoreEvents.TERRITORY_DRAFT_CREATED.invoker()).onTerritoryDraftCreated(t);
         ViceCoreState.INSTANCE.markTerritoriesDirty();
         giveMarkers(player, id);
         return t;
      } else {
         return null;
      }
   }

   private static ViceCoreState.Institution resolveInstitutionOrJurisdictionOwner(String ref) {
      ViceCoreState.Institution institution = ViceCoreState.INSTANCE.findInstitution(ref);
      if (institution != null) {
         return institution;
      }

      ViceCoreState.Jurisdiction jurisdiction = ViceCoreState.INSTANCE.findJurisdiction(ref);
      return jurisdiction == null ? null : ViceCoreState.INSTANCE.institutions.get(jurisdiction.governingInstitutionId);
   }

   private static ViceCoreState.TerritoryPurpose inferPurpose(ViceCoreState.Institution institution) {
      if (institution != null && institution.type != null) {
         return switch (institution.type) {
            case STATE -> ViceCoreState.TerritoryPurpose.STATE_BORDER;
            case SUBDIVISION, REGION, CITY -> ViceCoreState.TerritoryPurpose.SUBDIVISION_BORDER;
            case MUNICIPALITY -> ViceCoreState.TerritoryPurpose.MUNICIPALITY_BORDER;
            default -> ViceCoreState.TerritoryPurpose.OTHER;
         };
      } else {
         return ViceCoreState.TerritoryPurpose.OTHER;
      }
   }

   public static boolean startChange(class_3222 player, String territoryId, ViceCoreState.TerritoryChangeType type) {
      ViceCoreState.Territory t = ViceCoreState.INSTANCE.territories.get(territoryId);
      if (t != null && t.status == ViceCoreState.TerritoryStatus.ACTIVE && canEdit(player, territoryId)) {
         ViceTerritoryService.DraftSession draft = new ViceTerritoryService.DraftSession(territoryId, player.method_5667(), type);
         draft.mode = t.mode == null ? ViceCoreState.TerritoryMode.TWO_D : t.mode;
         draft.minY = t.minY;
         draft.maxY = t.maxY;
         SESSIONS.put(territoryId, draft);
         ViceCoreState.INSTANCE
            .log(player.method_5667().toString(), "vice-core", "territory.change_draft", "territory", territoryId, null, type.name(), Map.of());
         ((ViceCoreEvents.TerritoryChangeDraftCreated)ViceCoreEvents.TERRITORY_CHANGE_DRAFT_CREATED.invoker()).onTerritoryChangeDraftCreated(t, type);
         ViceCoreState.INSTANCE.markTerritoriesDirty();
         giveMarkers(player, territoryId);
         return true;
      } else {
         return false;
      }
   }

   public static boolean giveWand(class_3222 player) {
      player.method_31548().method_7394(new class_1799(ViceCoreMod.TERRITORY_WAND, 1));
      player.method_7353(
         class_2561.method_43470(
            "§aVICE territory wand granted. 2D: right-click polygon points. 3D: right-click polygon footprint points; the lowest and highest selected Y become the vertical range. /twand pos1 and /twand pos2 still create a quick rectangular volume."
         ),
         false
      );
      return true;
   }

   public static boolean addWandPoint(class_3222 player, class_2338 pos) {
      ViceTerritoryService.DraftSession session = latestSessionFor(player.method_5667());
      if (session == null) {
         player.method_7353(class_2561.method_43470("§cNo active territory draft. Run /territory create first."), false);
         return false;
      }

      String validation = validateNextPoint(session, pos);
      if (validation != null) {
         player.method_7353(class_2561.method_43470("§cPoint #" + (session.points.size() + 1) + " would make this border invalid: " + validation), false);
         return false;
      }

      session.markerBlocks.add(pos.method_10062());
      session.points.add(new ViceCoreState.XZPoint(pos.method_10263(), pos.method_10260()));
      if (session.mode == ViceCoreState.TerritoryMode.THREE_D) {
         updateDraftYRange(session, pos.method_10264());
      }

      ViceCoreState.Territory t = ViceCoreState.INSTANCE.territories.get(session.territoryId);
      if (t != null) {
         ((ViceCoreEvents.TerritoryMarkerPlaced)ViceCoreEvents.TERRITORY_MARKER_PLACED.invoker())
            .onTerritoryMarkerPlaced(t, new ViceCoreState.XZPoint(pos.method_10263(), pos.method_10260()));
      }

      Map<String, String> logMeta = new LinkedHashMap<>();
      logMeta.put("mode", session.mode.name());
      logMeta.put(session.mode == ViceCoreState.TerritoryMode.THREE_D ? "y" : "yIgnored", String.valueOf(pos.method_10264()));
      if (session.mode == ViceCoreState.TerritoryMode.THREE_D) {
         logMeta.put("minY", String.valueOf(session.minY));
         logMeta.put("maxY", String.valueOf(session.maxY));
      }

      ViceCoreState.INSTANCE
         .log(
            player.method_5667().toString(),
            "vice-core",
            "territory.wand_point",
            "territory",
            session.territoryId,
            null,
            pos.method_10263() + "," + pos.method_10260(),
            logMeta
         );
      String status = session.points.size() < 3
         ? "§eAdd at least " + (3 - session.points.size()) + " more point(s)."
         : "§aDraft is valid so far. Use /territory close when finished.";
      String yInfo = session.mode == ViceCoreState.TerritoryMode.THREE_D ? " §7Y range: §f" + session.minY + ".." + session.maxY + "§7." : "";
      player.method_7353(class_2561.method_43470("§aPoint #" + session.points.size() + " added by wand." + yInfo + " " + status), false);
      return true;
   }

   public static boolean giveMarkers(class_3222 player, String territoryId) {
      ViceTerritoryService.DraftSession session = SESSIONS.get(territoryId);
      if (session != null && session.playerUuid.equals(player.method_5667())) {
         player.method_31548().method_7394(new class_1799(ViceCoreMod.BORDER_MARKER.method_8389(), 64));
         return true;
      } else {
         return false;
      }
   }

   public static void markerPlaced(class_1937 world, class_2338 pos, class_1309 placer) {
      if (!world.method_8608() && world instanceof class_3218 && placer instanceof class_3222 player) {
         ViceTerritoryService.DraftSession session = latestSessionFor(player.method_5667());
         if (session == null) {
            ((class_3218)world).method_22352(pos, false);
            player.method_7353(class_2561.method_43470("§cCannot place marker here: no active territory draft. Run /territory create first."), false);
         } else {
            String validation = validateNextPoint(session, pos);
            if (validation != null) {
               ((class_3218)world).method_22352(pos, false);
               player.method_7353(class_2561.method_43470("§cMarker #" + (session.points.size() + 1) + " would make this border invalid: " + validation), false);
            } else {
               session.markerBlocks.add(pos.method_10062());
               session.points.add(new ViceCoreState.XZPoint(pos.method_10263(), pos.method_10260()));
               if (session.mode == ViceCoreState.TerritoryMode.THREE_D) {
                  updateDraftYRange(session, pos.method_10264());
               }

               ViceCoreState.Territory t = ViceCoreState.INSTANCE.territories.get(session.territoryId);
               if (t != null) {
                  ((ViceCoreEvents.TerritoryMarkerPlaced)ViceCoreEvents.TERRITORY_MARKER_PLACED.invoker())
                     .onTerritoryMarkerPlaced(t, new ViceCoreState.XZPoint(pos.method_10263(), pos.method_10260()));
               }

               Map<String, String> logMeta = new LinkedHashMap<>();
               logMeta.put("mode", session.mode.name());
               logMeta.put(session.mode == ViceCoreState.TerritoryMode.THREE_D ? "y" : "yIgnored", String.valueOf(pos.method_10264()));
               if (session.mode == ViceCoreState.TerritoryMode.THREE_D) {
                  logMeta.put("minY", String.valueOf(session.minY));
                  logMeta.put("maxY", String.valueOf(session.maxY));
               }

               ViceCoreState.INSTANCE
                  .log(
                     player.method_5667().toString(),
                     "vice-core",
                     "territory.marker_placed",
                     "territory",
                     session.territoryId,
                     null,
                     pos.method_10263() + "," + pos.method_10260(),
                     logMeta
                  );
               String status = session.points.size() < 3
                  ? "§eWarning: polygon is not closed yet. Place at least " + (3 - session.points.size()) + " more marker(s)."
                  : "§aDraft is valid so far. Use /territory close when finished.";
               String yInfo = session.mode == ViceCoreState.TerritoryMode.THREE_D ? " §7Y range: §f" + session.minY + ".." + session.maxY + "§7." : "";
               player.method_7353(class_2561.method_43470("§aMarker #" + session.points.size() + " placed." + yInfo + " " + status), false);
            }
         }
      }
   }

   public static boolean confirm(class_3222 player, String territoryId) {
      ViceTerritoryService.DraftSession session = SESSIONS.get(territoryId);
      ViceCoreState.Territory t = ViceCoreState.INSTANCE.territories.get(territoryId);
      if (session != null && t != null && session.changeType == ViceCoreState.TerritoryChangeType.CREATE && session.playerUuid.equals(player.method_5667())) {
         if (session.mode == ViceCoreState.TerritoryMode.THREE_D) {
            if (!session.closed || session.points.size() < 3 || session.minY == null || session.maxY == null) {
               player.method_7353(
                  class_2561.method_43470(
                     "§c3D territory draft needs a closed polygon footprint and a Y range. Right-click at least 3 footprint points with /twand mode 3d, or use /twand y-range <minY> <maxY>."
                  ),
                  false
               );
               return false;
            }
         } else if (!session.closed) {
            player.method_7353(
               class_2561.method_43470("§cTerritory draft is not closed yet. Run /territory close first so the final marker-to-first-marker edge is validated."),
               false
            );
            return false;
         }

         GeometryOperationResult validation = TerritoryGeometryService.INSTANCE.validate(session.points);
         if (!validation.ok()) {
            player.method_7353(class_2561.method_43470("§cTerritory cannot be confirmed: " + validation.message()), false);
            return false;
         } else {
            t.mode = session.mode;
            t.minY = session.mode == ViceCoreState.TerritoryMode.THREE_D ? session.minY : null;
            t.maxY = session.mode == ViceCoreState.TerritoryMode.THREE_D ? session.maxY : null;
            t.points = new ArrayList<>(session.points);
            t.status = ViceCoreState.TerritoryStatus.ACTIVE;
            t.updatedTimestamp = ViceCoreState.now();
            TerritorySpatialIndex.INSTANCE.remove(territoryId);
            TerritorySpatialIndex.INSTANCE.index(t);
            removeMarkers(player, session);
            SESSIONS.remove(territoryId);
            ViceCoreState.INSTANCE
               .log(
                  player.method_5667().toString(),
                  "vice-core",
                  "territory.confirm",
                  "territory",
                  territoryId,
                  "DRAFT",
                  "ACTIVE",
                  Map.of("points", String.valueOf(t.points.size()))
               );
            ((ViceCoreEvents.TerritoryConfirmed)ViceCoreEvents.TERRITORY_CONFIRMED.invoker()).onTerritoryConfirmed(t);
            ViceCoreState.INSTANCE.markTerritoriesDirty();
            return true;
         }
      } else {
         return false;
      }
   }

   public static boolean confirmChange(class_3222 player, String territoryId) {
      ViceTerritoryService.DraftSession session = SESSIONS.get(territoryId);
      if (session == null || session.changeType == ViceCoreState.TerritoryChangeType.CREATE || !session.playerUuid.equals(player.method_5667())) {
         return false;
      }

      if (!session.closed) {
         player.method_7353(
            class_2561.method_43470(
               "§cTerritory change draft is not closed yet. Run /territory close first so the final marker-to-first-marker edge is validated."
            ),
            false
         );
         return false;
      }

      if (!applyDirectChange(territoryId, session.points, session.changeType, player.method_5667().toString())) {
         return false;
      }

      removeMarkers(player, session);
      SESSIONS.remove(territoryId);
      return true;
   }

   public static boolean cancel(class_3222 player, String territoryId) {
      ViceTerritoryService.DraftSession session = SESSIONS.get(territoryId);
      if (session != null && session.playerUuid.equals(player.method_5667())) {
         if (session.changeType == ViceCoreState.TerritoryChangeType.CREATE) {
            ViceCoreState.INSTANCE.territories.remove(territoryId);
         }

         removeMarkers(player, session);
         SESSIONS.remove(territoryId);
         ViceCoreState.INSTANCE.log(player.method_5667().toString(), "vice-core", "territory.cancel", "territory", territoryId, null, null, Map.of());
         ViceCoreState.INSTANCE.markTerritoriesDirty();
         return true;
      } else {
         return false;
      }
   }

   public static boolean applyDirectChange(String territoryId, List<ViceCoreState.XZPoint> polygon, ViceCoreState.TerritoryChangeType type, String actor) {
      ViceCoreState.Territory t = ViceCoreState.INSTANCE.territories.get(territoryId);
      if (t == null) {
         return false;
      }

      GeometryOperationResult result = switch (type) {
         case ADD_AREA -> TerritoryGeometryService.INSTANCE.validateAddArea(t, polygon);
         case REMOVE_AREA -> TerritoryGeometryService.INSTANCE.validateRemoveArea(t, polygon);
         case REPLACE_BORDER -> TerritoryGeometryService.INSTANCE.validateReplaceBorder(t, polygon);
         case CREATE -> TerritoryGeometryService.INSTANCE.validate(polygon);
      };
      if (!result.ok()) {
         return false;
      }

      ViceTransaction tx = ViceTransactionManager.begin();
      List<ViceCoreState.XZPoint> oldPoints = new ArrayList<>(t.points);
      List<List<ViceCoreState.XZPoint>> oldAdded = copyAreas(t.addedAreas);
      List<List<ViceCoreState.XZPoint>> oldRemoved = copyAreas(t.removedAreas);
      tx.rollbackWith(() -> {
         t.points = oldPoints;
         t.addedAreas = oldAdded;
         t.removedAreas = oldRemoved;
      });

      try {
         t.history.add(new ViceCoreState.TerritoryHistory(ViceCoreState.now(), type, new ArrayList<>(t.points)));
         if (type == ViceCoreState.TerritoryChangeType.REPLACE_BORDER) {
            t.points = new ArrayList<>(polygon);
            t.addedAreas.clear();
            t.removedAreas.clear();
         }

         if (type == ViceCoreState.TerritoryChangeType.ADD_AREA) {
            t.addedAreas.add(new ArrayList<>(polygon));
         }

         if (type == ViceCoreState.TerritoryChangeType.REMOVE_AREA) {
            t.removedAreas.add(new ArrayList<>(polygon));
         }

         t.updatedTimestamp = ViceCoreState.now();
         TerritorySpatialIndex.INSTANCE.remove(territoryId);
         TerritorySpatialIndex.INSTANCE.index(t);
         tx.commit();
      } catch (Exception e) {
         tx.rollback();
         return false;
      }

      ViceCoreState.INSTANCE
         .log(actor, "vice-core", "territory." + type.name().toLowerCase(Locale.ROOT), "territory", territoryId, null, String.valueOf(polygon.size()), Map.of());
      if (type == ViceCoreState.TerritoryChangeType.ADD_AREA) {
         ((ViceCoreEvents.TerritoryAreaAdded)ViceCoreEvents.TERRITORY_AREA_ADDED.invoker()).onTerritoryAreaAdded(t);
      }

      if (type == ViceCoreState.TerritoryChangeType.REMOVE_AREA) {
         ((ViceCoreEvents.TerritoryAreaRemoved)ViceCoreEvents.TERRITORY_AREA_REMOVED.invoker()).onTerritoryAreaRemoved(t);
      }

      if (type == ViceCoreState.TerritoryChangeType.REPLACE_BORDER) {
         ((ViceCoreEvents.TerritoryBorderReplaced)ViceCoreEvents.TERRITORY_BORDER_REPLACED.invoker()).onTerritoryBorderReplaced(t);
      }

      ViceCoreState.INSTANCE.markTerritoriesDirty();
      return true;
   }

   public static boolean canEdit(class_3222 player, String territoryId) {
      ViceCoreState.Territory t = ViceCoreState.INSTANCE.territories.get(territoryId);
      return t != null && authorized(player, t.ownerInstitutionId);
   }

   private static boolean authorized(class_3222 player, String institutionId) {
      ViceCoreState.Institution institution = ViceCoreState.INSTANCE.institutions.get(institutionId);
      String playerId = player == null ? null : player.method_5667().toString();
      return class_2170.method_71774(class_2170.field_31839).method_75032(player.method_64396())
         || institution != null && playerId != null && playerId.equals(institution.founderOwnerUuid)
         || ViceCorePermissions.can(player, "core.territory.create", institutionId)
         || ViceCorePermissions.can(player, "core.territory.edit", institutionId)
         || ViceCorePermissions.can(player, "state.territory.manage", institutionId)
         || ViceCorePermissions.can(player, "property.registry.edit", institutionId);
   }

   private static ViceTerritoryService.DraftSession latestSessionFor(UUID player) {
      ViceTerritoryService.DraftSession latest = null;

      for (ViceTerritoryService.DraftSession s : SESSIONS.values()) {
         if (s.playerUuid.equals(player)) {
            latest = s;
         }
      }

      return latest;
   }

   public static String draftInfo(class_3222 player) {
      ViceTerritoryService.DraftSession s = latestSessionFor(player.method_5667());
      if (s == null) {
         return "§7No active territory draft.";
      }

      GeometryOperationResult result = s.closed
         ? TerritoryGeometryService.INSTANCE.validate(s.points)
         : TerritoryGeometryService.INSTANCE.validateOpenChain(s.points);
      String status = s.points.size() < 3 ? "INCOMPLETE" : (result.ok() ? (s.closed ? "CLOSED / VALID" : "OPEN / VALID SO FAR") : "INVALID");
      String next = !result.ok()
         ? result.message()
         : (
            s.points.size() < 3
               ? "Place at least " + (3 - s.points.size()) + " more marker(s)."
               : (s.closed ? "Run /territory confirm " + s.territoryId : "Run /territory close when the shape is finished.")
         );
      return "§bDraft §f"
         + s.territoryId
         + "\n§7Markers: §f"
         + s.points.size()
         + "\n§7Closed: §f"
         + s.closed
         + "\n§7Status: §f"
         + status
         + "\n§7Next: §f"
         + next;
   }

   public static String validateDraft(class_3222 player) {
      ViceTerritoryService.DraftSession s = latestSessionFor(player.method_5667());
      if (s == null) {
         return "§cNo active territory draft.";
      }

      if (s.mode == ViceCoreState.TerritoryMode.THREE_D) {
         if (s.points.size() < 3) {
            return "§e3D territory needs at least 3 footprint points.";
         }

         if (s.minY != null && s.maxY != null) {
            GeometryOperationResult result = s.closed
               ? TerritoryGeometryService.INSTANCE.validate(s.points)
               : TerritoryGeometryService.INSTANCE.validateOpenChain(s.points);
            if (!result.ok()) {
               return "§c3D territory footprint is invalid: " + result.message();
            } else {
               return s.closed
                  ? "§a3D territory volume is closed and valid. Footprint points " + s.points.size() + ", Y range " + s.minY + ".." + s.maxY + "."
                  : "§a3D territory footprint is valid so far. Use /twand close when finished. Y range " + s.minY + ".." + s.maxY + ".";
            }
         } else {
            return "§e3D territory needs a Y range. Select points at the lowest/highest Y or use /twand y-range <minY> <maxY>.";
         }
      } else if (s.points.size() < 3) {
         return "§eTerritory cannot be confirmed yet: only " + s.points.size() + " marker(s).";
      } else {
         GeometryOperationResult result = s.closed
            ? TerritoryGeometryService.INSTANCE.validate(s.points)
            : TerritoryGeometryService.INSTANCE.validateOpenChain(s.points);
         if (!result.ok()) {
            return "§cTerritory draft is invalid: " + result.message();
         } else {
            return s.closed
               ? "§aTerritory draft is closed and valid. " + s.points.size() + " markers."
               : "§aTerritory draft is valid so far. The closing edge will only be checked when you run /territory close.";
         }
      }
   }

   public static boolean closeDraft(class_3222 player) {
      ViceTerritoryService.DraftSession s = latestSessionFor(player.method_5667());
      if (s == null) {
         return false;
      }

      if (s.mode == ViceCoreState.TerritoryMode.THREE_D) {
         if (s.points.size() < 3) {
            player.method_7353(class_2561.method_43470("§c3D draft needs at least 3 footprint points."), false);
            return false;
         }

         if (s.minY != null && s.maxY != null) {
            GeometryOperationResult result = TerritoryGeometryService.INSTANCE.validate(s.points);
            if (!result.ok()) {
               player.method_7353(class_2561.method_43470("§cCannot close 3D territory footprint: " + result.message()), false);
               return false;
            } else {
               s.closed = true;
               player.method_7353(
                  class_2561.method_43470(
                     "§a3D territory volume closed. Polygon footprint with Y range "
                        + s.minY
                        + ".."
                        + s.maxY
                        + " ready. Run /territory confirm "
                        + s.territoryId
                        + "."
                  ),
                  false
               );
               return true;
            }
         } else {
            player.method_7353(
               class_2561.method_43470("§c3D draft needs a Y range. Select points at the lowest/highest Y or use /twand y-range <minY> <maxY>."), false
            );
            return false;
         }
      } else if (s.points.size() < 3) {
         return false;
      } else {
         GeometryOperationResult result = TerritoryGeometryService.INSTANCE.validate(s.points);
         if (!result.ok()) {
            player.method_7353(class_2561.method_43470("§cCannot close territory draft: " + result.message()), false);
            return false;
         } else {
            s.closed = true;
            player.method_7353(
               class_2561.method_43470(
                  "§aTerritory draft closed. Final edge marker #"
                     + s.points.size()
                     + " → marker #1 is now valid. You can now run /territory confirm "
                     + s.territoryId
                     + "."
               ),
               false
            );
            return true;
         }
      }
   }

   public static boolean setBuildValuationCorner(class_3222 player, int corner, class_2338 pos) {
      class_2338[] box = BUILD_VALUATION_SELECTIONS.computeIfAbsent(player.method_5667(), k -> new class_2338[2]);
      if (corner <= 1) {
         box[0] = pos.method_10062();
      } else {
         box[1] = pos.method_10062();
      }

      player.method_7353(
         class_2561.method_43470(
            "§aBuild valuation corner "
               + (corner <= 1 ? "1" : "2")
               + " set to §f"
               + pos.method_10263()
               + " "
               + pos.method_10264()
               + " "
               + pos.method_10260()
               + "§a."
               + (box[0] != null && box[1] != null ? " Selection ready for /resource build assess or /resource build bill." : " Set the opposite corner next.")
         ),
         false
      );
      return true;
   }

   public static class_2338[] getBuildValuationSelection(class_3222 player) {
      class_2338[] box = BUILD_VALUATION_SELECTIONS.get(player.method_5667());
      return box != null && box[0] != null && box[1] != null ? new class_2338[]{box[0], box[1]} : null;
   }

   public static boolean setWandMode(class_3222 player, ViceCoreState.TerritoryMode mode) {
      ViceTerritoryService.DraftSession s = latestSessionFor(player.method_5667());
      if (s == null) {
         return false;
      }

      s.mode = mode == null ? ViceCoreState.TerritoryMode.TWO_D : mode;
      s.closed = false;
      s.points.clear();
      s.markerBlocks.clear();
      s.pos1 = null;
      s.pos2 = null;
      s.minY = null;
      s.maxY = null;
      ViceCoreState.Territory t = ViceCoreState.INSTANCE.territories.get(s.territoryId);
      if (t != null) {
         t.mode = s.mode;
         ViceCoreState.INSTANCE.markTerritoriesDirty();
      }

      player.method_7353(
         class_2561.method_43470(
            "§aTerritory draft mode set to §f"
               + s.mode
               + "§a. "
               + (
                  s.mode == ViceCoreState.TerritoryMode.THREE_D
                     ? "Right-click polygon footprint points; lowest/highest selected Y becomes the vertical range. /twand pos1 and /twand pos2 still create a quick rectangle."
                     : "Place polygon points."
               )
         ),
         false
      );
      return true;
   }

   public static boolean setWandCorner(class_3222 player, int corner, class_2338 pos) {
      ViceTerritoryService.DraftSession s = latestSessionFor(player.method_5667());
      if (s == null) {
         return false;
      }

      s.mode = ViceCoreState.TerritoryMode.THREE_D;
      if (corner <= 1) {
         s.pos1 = pos.method_10062();
      } else {
         s.pos2 = pos.method_10062();
      }

      rebuildVolumeFromCorners(s);
      ViceCoreState.Territory t = ViceCoreState.INSTANCE.territories.get(s.territoryId);
      if (t != null) {
         t.mode = ViceCoreState.TerritoryMode.THREE_D;
      }

      ViceCoreState.INSTANCE.markTerritoriesDirty();
      player.method_7353(
         class_2561.method_43470(
            "§a3D quick-rectangle corner "
               + (corner <= 1 ? "1" : "2")
               + " set to §f"
               + pos.method_10263()
               + " "
               + pos.method_10264()
               + " "
               + pos.method_10260()
               + "§a."
               + (s.pos1 != null && s.pos2 != null ? " Rectangular footprint ready; use /twand close." : " Set the opposite corner next.")
         ),
         false
      );
      return true;
   }

   public static boolean setWandYRange(class_3222 player, int minY, int maxY) {
      ViceTerritoryService.DraftSession s = latestSessionFor(player.method_5667());
      if (s == null) {
         return false;
      }

      if (minY > maxY) {
         int tmp = minY;
         minY = maxY;
         maxY = tmp;
      }

      s.mode = ViceCoreState.TerritoryMode.THREE_D;
      s.minY = minY;
      s.maxY = maxY;
      s.closed = s.points.size() >= 3;
      player.method_7353(class_2561.method_43470("§aDraft Y range set to §f" + minY + ".." + maxY + "§a and mode set to THREE_D."), false);
      return true;
   }

   private static void updateDraftYRange(ViceTerritoryService.DraftSession s, int y) {
      if (s.minY == null || y < s.minY) {
         s.minY = y;
      }

      if (s.maxY == null || y > s.maxY) {
         s.maxY = y;
      }
   }

   private static void recomputeDraftYRangeFromMarkers(ViceTerritoryService.DraftSession s) {
      s.minY = null;
      s.maxY = null;

      for (class_2338 pos : s.markerBlocks) {
         updateDraftYRange(s, pos.method_10264());
      }
   }

   private static void rebuildVolumeFromCorners(ViceTerritoryService.DraftSession s) {
      if (s.pos1 != null && s.pos2 != null) {
         int minX = Math.min(s.pos1.method_10263(), s.pos2.method_10263());
         int maxX = Math.max(s.pos1.method_10263(), s.pos2.method_10263()) + 1;
         int minZ = Math.min(s.pos1.method_10260(), s.pos2.method_10260());
         int maxZ = Math.max(s.pos1.method_10260(), s.pos2.method_10260()) + 1;
         int minY = Math.min(s.pos1.method_10264(), s.pos2.method_10264());
         int maxY = Math.max(s.pos1.method_10264(), s.pos2.method_10264());
         s.points.clear();
         s.points.add(new ViceCoreState.XZPoint(minX, minZ));
         s.points.add(new ViceCoreState.XZPoint(maxX, minZ));
         s.points.add(new ViceCoreState.XZPoint(maxX, maxZ));
         s.points.add(new ViceCoreState.XZPoint(minX, maxZ));
         s.minY = minY;
         s.maxY = maxY;
         s.closed = true;
      }
   }

   private static ViceCoreState.TerritoryMode defaultModeForPurpose(ViceCoreState.TerritoryPurpose purpose) {
      if (purpose == null) {
         return ViceCoreState.TerritoryMode.TWO_D;
      }

      return switch (purpose) {
         case BUILDING, CONDO_UNIT, RENTAL_UNIT, SHOP_UNIT, GARAGE, STORAGE_UNIT, JAIL, PRISON, DETENTION_CENTER, COURT_HOLDING_CELL, DETENTION_CELL -> ViceCoreState.TerritoryMode.THREE_D;
         default -> ViceCoreState.TerritoryMode.TWO_D;
      };
   }

   private static String n(Object o) {
      return o == null ? "?" : String.valueOf(o);
   }

   public static boolean undoMarker(class_3222 player) {
      ViceTerritoryService.DraftSession s = latestSessionFor(player.method_5667());
      if (s == null) {
         return false;
      }

      if (s.mode == ViceCoreState.TerritoryMode.THREE_D) {
         if (!s.points.isEmpty()) {
            int last = s.points.size() - 1;
            removeMarkerAt(player, s, last);
            recomputeDraftYRangeFromMarkers(s);
            player.method_7353(class_2561.method_43470("§aRemoved last 3D footprint point. Y range is now " + n(s.minY) + ".." + n(s.maxY) + "."), false);
            return true;
         }

         if (s.pos2 != null) {
            s.pos2 = null;
         } else {
            if (s.pos1 == null) {
               return false;
            }

            s.pos1 = null;
         }

         s.minY = null;
         s.maxY = null;
         s.closed = false;
         player.method_7353(class_2561.method_43470("§aRemoved last 3D quick-rectangle corner."), false);
         return true;
      } else {
         if (s.points.isEmpty()) {
            return false;
         }

         int last = s.points.size() - 1;
         removeMarkerAt(player, s, last);
         return true;
      }
   }

   public static boolean removeMarker(class_3222 player, int indexOneBased) {
      ViceTerritoryService.DraftSession s = latestSessionFor(player.method_5667());
      if (s == null) {
         return false;
      }

      if (indexOneBased >= 1 && indexOneBased <= s.points.size()) {
         removeMarkerAt(player, s, indexOneBased - 1);
         if (s.mode == ViceCoreState.TerritoryMode.THREE_D) {
            recomputeDraftYRangeFromMarkers(s);
         }

         return true;
      } else {
         return false;
      }
   }

   public static boolean renumberMarkers(class_3222 player) {
      ViceTerritoryService.DraftSession s = latestSessionFor(player.method_5667());
      return s != null;
   }

   private static void removeMarkerAt(class_3222 player, ViceTerritoryService.DraftSession s, int index) {
      s.points.remove(index);
      class_2338 pos = s.markerBlocks.remove(index);
      s.closed = false;
      class_3218 world = player.method_64396().method_9225();
      breakMarkerBlock(world, pos);
      player.method_7353(
         class_2561.method_43470(
            "§aRemoved marker #"
               + (index + 1)
               + ". Remaining markers were renumbered by placement order. The removed marker number can now be placed again elsewhere."
         ),
         false
      );
   }

   private static String validateNextPoint(ViceTerritoryService.DraftSession session, class_2338 pos) {
      ViceCoreState.XZPoint next = new ViceCoreState.XZPoint(pos.method_10263(), pos.method_10260());

      for (int i = 0; i < session.points.size(); i++) {
         ViceCoreState.XZPoint p = session.points.get(i);
         if (p.x == next.x && p.z == next.z) {
            return "this point duplicates Marker #" + (i + 1) + ".";
         }
      }

      List<ViceCoreState.XZPoint> test = new ArrayList<>(session.points);
      test.add(next);
      GeometryOperationResult result = TerritoryGeometryService.INSTANCE.validateOpenChain(test);
      return !result.ok() ? result.message() : null;
   }

   public static int cleanupMarkers(class_3218 world) {
      int removed = 0;

      for (ViceTerritoryService.DraftSession session : SESSIONS.values()) {
         for (Iterator<class_2338> it = session.markerBlocks.iterator(); it.hasNext(); it.remove()) {
            class_2338 pos = it.next();
            if (world.method_8320(pos).method_27852(ViceCoreMod.BORDER_MARKER)) {
               breakMarkerBlock(world, pos);
               removed++;
            }
         }
      }

      return removed;
   }

   public static void markerBroken(class_1937 world, class_2338 pos, class_1657 breaker) {
      if (!world.method_8608() && !SUPPRESSED_MARKER_BREAKS.remove(pos)) {
         UUID breakerUuid = breaker == null ? null : breaker.method_5667();

         for (ViceTerritoryService.DraftSession s : SESSIONS.values()) {
            int index = s.markerBlocks.indexOf(pos);
            if (index >= 0) {
               s.markerBlocks.remove(index);
               s.points.remove(index);
               if (s.mode == ViceCoreState.TerritoryMode.THREE_D) {
                  recomputeDraftYRangeFromMarkers(s);
               }

               s.closed = false;
               ViceCoreState.INSTANCE
                  .log(
                     breakerUuid == null ? "system" : breakerUuid.toString(),
                     "vice-core",
                     "territory.marker_broken",
                     "territory",
                     s.territoryId,
                     String.valueOf(index + 1),
                     "REMOVED",
                     Map.of("x", String.valueOf(pos.method_10263()), "z", String.valueOf(pos.method_10260()))
                  );
               ViceCoreState.INSTANCE.markTerritoriesDirty();
               if (breaker instanceof class_3222 sp && s.playerUuid.equals(sp.method_5667())) {
                  sp.method_7353(
                     class_2561.method_43470(
                        "§eMarker #" + (index + 1) + " removed from the active draft. Remaining markers were renumbered; place a new marker to continue."
                     ),
                     false
                  );
               }

               return;
            }
         }
      }
   }

   private static void breakMarkerBlock(class_3218 world, class_2338 pos) {
      SUPPRESSED_MARKER_BREAKS.add(pos);

      try {
         world.method_22352(pos, false);
      } finally {
         SUPPRESSED_MARKER_BREAKS.remove(pos);
      }
   }

   private static List<List<ViceCoreState.XZPoint>> copyAreas(List<List<ViceCoreState.XZPoint>> areas) {
      List<List<ViceCoreState.XZPoint>> copy = new ArrayList<>();
      if (areas != null) {
         for (List<ViceCoreState.XZPoint> area : areas) {
            copy.add(new ArrayList<>(area));
         }
      }

      return copy;
   }

   private static void removeMarkers(class_3222 player, ViceTerritoryService.DraftSession session) {
      class_3218 world = player.method_64396().method_9225();

      for (class_2338 pos : session.markerBlocks) {
         if (world.method_8320(pos).method_27852(ViceCoreMod.BORDER_MARKER)) {
            breakMarkerBlock(world, pos);
         }
      }

      for (int i = 0; i < player.method_31548().method_5439(); i++) {
         class_1799 stack = player.method_31548().method_5438(i);
         if (stack.method_31574(ViceCoreMod.BORDER_MARKER.method_8389())) {
            stack.method_7939(0);
         }
      }
   }

   private static class DraftSession {
      final String territoryId;
      final UUID playerUuid;
      final ViceCoreState.TerritoryChangeType changeType;
      final List<ViceCoreState.XZPoint> points = new ArrayList<>();
      final List<class_2338> markerBlocks = new ArrayList<>();
      ViceCoreState.TerritoryMode mode = ViceCoreState.TerritoryMode.TWO_D;
      class_2338 pos1;
      class_2338 pos2;
      Integer minY;
      Integer maxY;
      boolean closed;

      DraftSession(String territoryId, UUID playerUuid, ViceCoreState.TerritoryChangeType changeType) {
         this.territoryId = territoryId;
         this.playerUuid = playerUuid;
         this.changeType = changeType;
      }
   }
}
