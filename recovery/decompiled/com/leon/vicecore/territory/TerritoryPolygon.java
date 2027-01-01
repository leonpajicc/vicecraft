package com.leon.vicecore.territory;

import com.leon.vicecore.ViceCoreState;
import java.util.ArrayList;
import java.util.List;

public class TerritoryPolygon implements TerritoryShape {
   public final List<ViceCoreState.XZPoint> points;

   public TerritoryPolygon(List<ViceCoreState.XZPoint> points) {
      this.points = points == null ? new ArrayList<>() : new ArrayList<>(points);
   }

   @Override
   public boolean contains(int x, int y, int z) {
      return TerritoryGeometryService.INSTANCE.pointInPolygon(x, z, this.points);
   }

   @Override
   public TerritoryGeometryService.Bounds bounds() {
      return TerritoryGeometryService.INSTANCE.bounds(this.points);
   }
}
