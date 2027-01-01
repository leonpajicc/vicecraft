package com.leon.vicecore.api;

import com.leon.vicecore.ViceCoreState;
import com.leon.vicecore.territory.TerritoryGeometryService;
import com.leon.vicecore.territory.TerritorySpatialIndex;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.class_2338;
import net.minecraft.class_3218;

public final class ViceLocationApi {
   private ViceLocationApi() {
   }

   public static ViceLocationApi.ViceLocationInfo getLocationAt(class_3218 world, class_2338 pos) {
      return getLocationAt(world, pos.method_10263(), pos.method_10264(), pos.method_10260());
   }

   public static ViceLocationApi.ViceLocationInfo getLocationAt(class_3218 world, int x, int y, int z) {
      List<ViceCoreState.Territory> all = new ArrayList<>();

      for (String id : TerritorySpatialIndex.INSTANCE.query(x, z)) {
         ViceCoreState.Territory t = ViceCoreState.INSTANCE.territories.get(id);
         if (t != null && t.status == ViceCoreState.TerritoryStatus.ACTIVE) {
            boolean inside = t.mode == ViceCoreState.TerritoryMode.THREE_D
               ? ViceCoreState.INSTANCE.isInside3D(t, x, y, z)
               : ViceCoreState.INSTANCE.territoryContains2D(t, x, z);
            if (inside) {
               all.add(t);
            }
         }
      }

      all.sort(Comparator.comparingLong(ViceLocationApi::area));
      ViceCoreState.Territory state = choose(all, ViceCoreState.TerritoryPurpose.STATE_BORDER);
      ViceCoreState.Territory subdivision = choose(all, ViceCoreState.TerritoryPurpose.SUBDIVISION_BORDER);
      ViceCoreState.Territory municipality = choose(all, ViceCoreState.TerritoryPurpose.MUNICIPALITY_BORDER);
      ViceCoreState.Territory plot = choose(all, ViceCoreState.TerritoryPurpose.PROPERTY_PLOT);
      ViceCoreState.Territory building = choose(all, ViceCoreState.TerritoryPurpose.BUILDING);
      ViceCoreState.Territory unit = firstOf(
         all,
         ViceCoreState.TerritoryPurpose.CONDO_UNIT,
         ViceCoreState.TerritoryPurpose.RENTAL_UNIT,
         ViceCoreState.TerritoryPurpose.SHOP_UNIT,
         ViceCoreState.TerritoryPurpose.STORAGE_UNIT,
         ViceCoreState.TerritoryPurpose.DETENTION_CELL
      );
      List<ViceCoreState.Territory> taxZones = all.stream().filter(t -> t.purpose == ViceCoreState.TerritoryPurpose.TAX_ZONE).toList();
      ViceCoreState.Jurisdiction jurisdiction = firstJurisdiction(all);
      return new ViceLocationApi.ViceLocationInfo(x, y, z, state, subdivision, municipality, plot, building, unit, taxZones, all, jurisdiction);
   }

   public static String getReceiptLocationLine(class_3218 world, class_2338 pos) {
      return getLocationAt(world, pos).getReceiptLocationLine();
   }

   public static String getAdministrativeLocationLine(class_3218 world, class_2338 pos) {
      return getLocationAt(world, pos).getDisplayName();
   }

   public static ViceCoreState.ResolveResult resolveTreasuryAccountForLocation(class_3218 world, class_2338 pos) {
      ViceLocationApi.ViceLocationInfo info = getLocationAt(world, pos);
      return ViceCoreState.INSTANCE.resolveTreasuryAccountForJurisdiction(info.jurisdiction() == null ? "" : info.jurisdiction().id);
   }

   public static ViceCoreState.ResolveResult resolveAuthorityForLocation(class_3218 world, class_2338 pos, String authorityType) {
      ViceLocationApi.ViceLocationInfo info = getLocationAt(world, pos);
      return ViceCoreState.INSTANCE.resolveAuthorityForJurisdiction(info.jurisdiction() == null ? "" : info.jurisdiction().id, authorityType);
   }

   public static ViceCoreState.Territory getState(class_3218 world, class_2338 pos) {
      return getLocationAt(world, pos).state();
   }

   public static ViceCoreState.Territory getSubdivision(class_3218 world, class_2338 pos) {
      return getLocationAt(world, pos).subdivision();
   }

   public static ViceCoreState.Territory getMunicipality(class_3218 world, class_2338 pos) {
      return getLocationAt(world, pos).municipality();
   }

   private static ViceCoreState.Territory choose(List<ViceCoreState.Territory> all, ViceCoreState.TerritoryPurpose purpose) {
      return all.stream().filter(t -> t.purpose == purpose).findFirst().orElse(null);
   }

   private static ViceCoreState.Territory firstOf(List<ViceCoreState.Territory> all, ViceCoreState.TerritoryPurpose... purposes) {
      for (ViceCoreState.TerritoryPurpose purpose : purposes) {
         ViceCoreState.Territory t = choose(all, purpose);
         if (t != null) {
            return t;
         }
      }

      return null;
   }

   private static ViceCoreState.Jurisdiction firstJurisdiction(List<ViceCoreState.Territory> all) {
      for (ViceCoreState.Territory t : all) {
         if (t.jurisdictionId != null) {
            ViceCoreState.Jurisdiction j = ViceCoreState.INSTANCE.jurisdictions.get(t.jurisdictionId);
            if (j != null) {
               return j;
            }
         }
      }

      return null;
   }

   private static long area(ViceCoreState.Territory t) {
      TerritoryGeometryService.Bounds b = TerritoryGeometryService.INSTANCE.fullBounds(t);
      return Math.max(1L, (long)(b.maxX() - b.minX() + 1) * (b.maxZ() - b.minZ() + 1));
   }

   public record ViceLocationInfo(
      int x,
      int y,
      int z,
      ViceCoreState.Territory state,
      ViceCoreState.Territory subdivision,
      ViceCoreState.Territory municipality,
      ViceCoreState.Territory propertyPlot,
      ViceCoreState.Territory building,
      ViceCoreState.Territory unit,
      List<ViceCoreState.Territory> taxZones,
      List<ViceCoreState.Territory> allTerritories,
      ViceCoreState.Jurisdiction jurisdiction
   ) {
      public String getDisplayName() {
         String s = name(this.state);
         String sub = name(this.subdivision);
         String m = name(this.municipality);
         if (!sub.isBlank() && !m.isBlank() && !s.isBlank()) {
            return sub + " - " + m + ", " + s;
         } else if (!m.isBlank() && !s.isBlank()) {
            return m + ", " + s;
         } else if (!sub.isBlank() && !s.isBlank()) {
            return sub + ", " + s;
         } else {
            return !s.isBlank() ? s : "Unclaimed Territory";
         }
      }

      public String getReceiptLocationLine() {
         return this.getDisplayName();
      }

      private static String name(ViceCoreState.Territory t) {
         return t != null && t.name != null ? t.name : "";
      }
   }
}
