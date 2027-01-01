package com.leon.vicecore.territory;

import com.leon.vicecore.ViceCoreState;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public class TerritorySpatialIndex {
   public static final TerritorySpatialIndex INSTANCE = new TerritorySpatialIndex();
   private final Map<Long, Set<String>> byChunk = new HashMap<>();
   private int indexedTerritories;

   public void rebuild(Collection<ViceCoreState.Territory> territories) {
      this.byChunk.clear();
      this.indexedTerritories = 0;

      for (ViceCoreState.Territory territory : territories) {
         this.index(territory);
      }
   }

   public void index(ViceCoreState.Territory territory) {
      if (territory != null && territory.status == ViceCoreState.TerritoryStatus.ACTIVE) {
         TerritoryGeometryService.Bounds b = TerritoryGeometryService.INSTANCE.fullBounds(territory);
         int minCx = Math.floorDiv(b.minX(), 16);
         int maxCx = Math.floorDiv(b.maxX(), 16);
         int minCz = Math.floorDiv(b.minZ(), 16);
         int maxCz = Math.floorDiv(b.maxZ(), 16);

         for (int cx = minCx; cx <= maxCx; cx++) {
            for (int cz = minCz; cz <= maxCz; cz++) {
               this.byChunk.computeIfAbsent(key(cx, cz), k -> new LinkedHashSet<>()).add(territory.id);
            }
         }

         this.indexedTerritories++;
      }
   }

   public void remove(String territoryId) {
      for (Set<String> ids : this.byChunk.values()) {
         ids.remove(territoryId);
      }
   }

   public Set<String> query(int x, int z) {
      return this.byChunk.getOrDefault(key(Math.floorDiv(x, 16), Math.floorDiv(z, 16)), Set.of());
   }

   public String info() {
      return "§bTerritory index §f" + this.indexedTerritories + " territories §7across §f" + this.byChunk.size() + " §7chunks.";
   }

   public int indexedTerritories() {
      return this.indexedTerritories;
   }

   public int chunkCount() {
      return this.byChunk.size();
   }

   public void clear() {
      this.byChunk.clear();
      this.indexedTerritories = 0;
   }

   private static long key(int x, int z) {
      return (long)x << 32 ^ z & 4294967295L;
   }
}
