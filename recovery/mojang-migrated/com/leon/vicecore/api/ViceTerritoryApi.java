package com.leon.vicecore.api;

import com.leon.vicecore.ViceCoreState;
import com.leon.vicecore.territory.ViceTerritoryService;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class ViceTerritoryApi {
   private ViceTerritoryApi() {
   }

   public static ViceCoreState.Territory getTerritoryAt(ServerLevel world, int x, int z) {
      return get2DTerritoryAt(world, x, z);
   }

   public static ViceCoreState.Territory getTerritoryAt(ServerLevel world, int x, int y, int z) {
      List<ViceCoreState.Territory> volumes = getVolumesAt(world, x, y, z);
      return volumes.isEmpty() ? get2DTerritoryAt(world, x, z) : volumes.get(0);
   }

   public static ViceCoreState.Territory get2DTerritoryAt(ServerLevel world, int x, int z) {
      return ViceCoreState.INSTANCE.get2DTerritoryAt(x, z);
   }

   public static List<ViceCoreState.Territory> getVolumesAt(ServerLevel world, int x, int y, int z) {
      return ViceCoreState.INSTANCE.getVolumesAt(x, y, z);
   }

   public static boolean isInside(String territoryId, int x, int z) {
      return isInside2D(territoryId, x, z);
   }

   public static boolean isInside2D(String territoryId, int x, int z) {
      ViceCoreState.Territory t = ViceCoreState.INSTANCE.territories.get(territoryId);
      return t != null && ViceCoreState.INSTANCE.territoryContains2D(t, x, z);
   }

   public static boolean isInside3D(String territoryId, int x, int y, int z) {
      ViceCoreState.Territory t = ViceCoreState.INSTANCE.territories.get(territoryId);
      return t != null && ViceCoreState.INSTANCE.isInside3D(t, x, y, z);
   }

   public static List<ViceCoreState.Territory> getTerritoriesForInstitution(String institutionId) {
      return ViceCoreState.INSTANCE.territories.values().stream().filter(t -> institutionId.equals(t.ownerInstitutionId)).toList();
   }

   public static ViceCoreState.Jurisdiction getJurisdictionAt(ServerLevel world, int x, int z) {
      ViceCoreState.Territory t = get2DTerritoryAt(world, x, z);
      return t != null && t.jurisdictionId != null ? ViceCoreState.INSTANCE.jurisdictions.get(t.jurisdictionId) : null;
   }

   public static boolean canEditTerritory(ServerPlayer player, String territoryId) {
      return ViceTerritoryService.canEdit(player, territoryId);
   }

   public static boolean addArea(String territoryId, List<ViceCoreState.XZPoint> polygon) {
      return ViceTerritoryService.applyDirectChange(territoryId, polygon, ViceCoreState.TerritoryChangeType.ADD_AREA, "system");
   }

   public static boolean removeArea(String territoryId, List<ViceCoreState.XZPoint> polygon) {
      return ViceTerritoryService.applyDirectChange(territoryId, polygon, ViceCoreState.TerritoryChangeType.REMOVE_AREA, "system");
   }

   public static boolean replaceBorder(String territoryId, List<ViceCoreState.XZPoint> polygon) {
      return ViceTerritoryService.applyDirectChange(territoryId, polygon, ViceCoreState.TerritoryChangeType.REPLACE_BORDER, "system");
   }

   public static List<ViceCoreState.Territory> getChildTerritories(String parentTerritoryId) {
      return ViceCoreState.INSTANCE.territories.values().stream().filter(t -> parentTerritoryId.equals(t.parentTerritoryId)).toList();
   }

   public static ViceTerritoryApi.CurrentLocationInfo getCurrentLocationInfo(ServerPlayer player) {
      int x = player.blockPosition().getX();
      int y = player.blockPosition().getY();
      int z = player.blockPosition().getZ();
      ServerLevel world = player.createCommandSourceStack().getLevel();
      List<ViceCoreState.Territory> territories = new ArrayList<>();
      ViceCoreState.Territory twoD = get2DTerritoryAt(world, x, z);
      if (twoD != null) {
         territories.add(twoD);
      }

      territories.addAll(getVolumesAt(world, x, y, z));
      territories.sort(Comparator.comparingInt(t -> purposeOrder(t.purpose)));
      ViceCoreState.Jurisdiction jurisdiction = getJurisdictionAt(world, x, z);
      return new ViceTerritoryApi.CurrentLocationInfo(x, y, z, territories, jurisdiction);
   }

   public static boolean hasRight(ServerPlayer player, String territoryId, ViceCoreState.TerritoryRight right) {
      return explainRight(player, territoryId, right).allowed();
   }

   public static ViceCoreState.PermissionExplanation explainRight(ServerPlayer player, String territoryId, ViceCoreState.TerritoryRight right) {
      return ViceCoreState.INSTANCE.explainTerritoryRight(player.getUUID(), player.getName().getString(), territoryId, right);
   }

   private static int purposeOrder(ViceCoreState.TerritoryPurpose purpose) {
      return switch (purpose) {
         case STATE_BORDER -> 0;
         case SUBDIVISION_BORDER -> 1;
         case MUNICIPALITY_BORDER -> 2;
         case TAX_ZONE -> 3;
         case PROPERTY_PLOT -> 4;
         case BUILDING -> 5;
         case CONDO_UNIT -> 6;
         case RENTAL_UNIT -> 7;
         case SHOP_UNIT -> 8;
         case STORAGE_UNIT -> 9;
         case DETENTION_CELL -> 10;
         case JAIL, PRISON, DETENTION_CENTER, COURT_HOLDING_CELL -> 11;
         case PROTECTED_ZONE -> 12;
         default -> 99;
      };
   }

   public record CurrentLocationInfo(int x, int y, int z, List<ViceCoreState.Territory> territories, ViceCoreState.Jurisdiction jurisdiction) {
      public boolean unclaimed() {
         return this.territories == null || this.territories.isEmpty();
      }
   }
}
