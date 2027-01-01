package com.leon.vicecore.territory;

import com.leon.vicecore.ViceCoreState;
import java.util.List;

public class TerritoryVolume extends TerritoryPolygon {
   public final int minY;
   public final int maxY;

   public TerritoryVolume(List<ViceCoreState.XZPoint> points, int minY, int maxY) {
      super(points);
      this.minY = Math.min(minY, maxY);
      this.maxY = Math.max(minY, maxY);
   }

   @Override
   public boolean contains(int x, int y, int z) {
      return y >= this.minY && y <= this.maxY && super.contains(x, y, z);
   }
}
