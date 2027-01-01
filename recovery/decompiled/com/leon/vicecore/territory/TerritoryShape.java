package com.leon.vicecore.territory;

public interface TerritoryShape {
   boolean contains(int var1, int var2, int var3);

   TerritoryGeometryService.Bounds bounds();
}
