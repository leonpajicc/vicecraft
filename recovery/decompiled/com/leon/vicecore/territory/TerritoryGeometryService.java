package com.leon.vicecore.territory;

import com.leon.vicecore.ViceCoreState;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class TerritoryGeometryService {
   public static final TerritoryGeometryService INSTANCE = new TerritoryGeometryService();

   public GeometryOperationResult validate(List<ViceCoreState.XZPoint> points) {
      if (points != null && points.size() >= 3) {
         Set<String> seen = new HashSet<>();

         for (ViceCoreState.XZPoint p : points) {
            if (p == null) {
               return GeometryOperationResult.fail("Polygon contains a null point.");
            }

            if (!seen.add(p.x + "," + p.z)) {
               return GeometryOperationResult.fail("Polygon contains duplicate point " + p.x + "," + p.z + ".");
            }
         }

         for (int i = 0; i < points.size(); i++) {
            ViceCoreState.XZPoint a1 = points.get(i);
            ViceCoreState.XZPoint a2 = points.get((i + 1) % points.size());

            for (int j = i + 1; j < points.size(); j++) {
               if (Math.abs(i - j) > 1 && (i != 0 || j != points.size() - 1)) {
                  ViceCoreState.XZPoint b1 = points.get(j);
                  ViceCoreState.XZPoint b2 = points.get((j + 1) % points.size());
                  if (segmentsIntersect(a1, a2, b1, b2)) {
                     return GeometryOperationResult.fail("Polygon edges self-intersect.");
                  }
               }
            }
         }

         return GeometryOperationResult.success();
      } else {
         return GeometryOperationResult.fail("A polygon needs at least 3 unique X/Z points.");
      }
   }

   public GeometryOperationResult validateOpenChain(List<ViceCoreState.XZPoint> points) {
      if (points != null && !points.isEmpty()) {
         Set<String> seen = new HashSet<>();

         for (ViceCoreState.XZPoint p : points) {
            if (p == null) {
               return GeometryOperationResult.fail("Draft contains a null point.");
            }

            if (!seen.add(p.x + "," + p.z)) {
               return GeometryOperationResult.fail("Draft contains duplicate point " + p.x + "," + p.z + ".");
            }
         }

         if (points.size() < 4) {
            return GeometryOperationResult.success();
         }

         for (int i = 0; i < points.size() - 1; i++) {
            ViceCoreState.XZPoint a1 = points.get(i);
            ViceCoreState.XZPoint a2 = points.get(i + 1);

            for (int j = i + 1; j < points.size() - 1; j++) {
               if (Math.abs(i - j) > 1) {
                  ViceCoreState.XZPoint b1 = points.get(j);
                  ViceCoreState.XZPoint b2 = points.get(j + 1);
                  if (segmentsIntersect(a1, a2, b1, b2)) {
                     return GeometryOperationResult.fail(
                        "Draft edges self-intersect between marker " + (i + 1) + "-" + (i + 2) + " and marker " + (j + 1) + "-" + (j + 2) + "."
                     );
                  }
               }
            }
         }

         return GeometryOperationResult.success();
      } else {
         return GeometryOperationResult.success();
      }
   }

   public boolean pointInPolygon(int x, int z, List<ViceCoreState.XZPoint> points) {
      if (!this.validate(points).ok()) {
         return false;
      }

      boolean inside = false;
      int i = 0;

      for (int j = points.size() - 1; i < points.size(); j = i++) {
         ViceCoreState.XZPoint pi = points.get(i);
         ViceCoreState.XZPoint pj = points.get(j);
         if (pi.z > z != pj.z > z && x < (double)((long)(pj.x - pi.x) * (z - pi.z)) / (pj.z - pi.z) + pi.x) {
            inside = !inside;
         }
      }

      return inside;
   }

   public TerritoryGeometryService.Bounds bounds(List<ViceCoreState.XZPoint> points) {
      if (points != null && !points.isEmpty()) {
         int minX = points.stream().mapToInt(p -> p.x).min().orElse(0);
         int maxX = points.stream().mapToInt(p -> p.x).max().orElse(0);
         int minZ = points.stream().mapToInt(p -> p.z).min().orElse(0);
         int maxZ = points.stream().mapToInt(p -> p.z).max().orElse(0);
         return new TerritoryGeometryService.Bounds(minX, maxX, minZ, maxZ);
      } else {
         return new TerritoryGeometryService.Bounds(0, 0, 0, 0);
      }
   }

   public boolean intersects(List<ViceCoreState.XZPoint> a, List<ViceCoreState.XZPoint> b) {
      if (this.validate(a).ok() && this.validate(b).ok()) {
         TerritoryGeometryService.Bounds ba = this.bounds(a);
         TerritoryGeometryService.Bounds bb = this.bounds(b);
         if (!ba.intersects(bb)) {
            return false;
         }

         for (ViceCoreState.XZPoint p : a) {
            if (this.pointInPolygon(p.x, p.z, b)) {
               return true;
            }
         }

         for (ViceCoreState.XZPoint p : b) {
            if (this.pointInPolygon(p.x, p.z, a)) {
               return true;
            }
         }

         for (int i = 0; i < a.size(); i++) {
            ViceCoreState.XZPoint a1 = a.get(i);
            ViceCoreState.XZPoint a2 = a.get((i + 1) % a.size());

            for (int j = 0; j < b.size(); j++) {
               if (segmentsIntersect(a1, a2, b.get(j), b.get((j + 1) % b.size()))) {
                  return true;
               }
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public GeometryOperationResult validateAddArea(ViceCoreState.Territory territory, List<ViceCoreState.XZPoint> polygon) {
      return this.validate(polygon);
   }

   public GeometryOperationResult validateRemoveArea(ViceCoreState.Territory territory, List<ViceCoreState.XZPoint> polygon) {
      GeometryOperationResult result = this.validate(polygon);
      if (!result.ok()) {
         return result;
      }

      TerritoryGeometryService.Bounds target = this.fullBounds(territory);
      return !target.intersects(this.bounds(polygon))
         ? GeometryOperationResult.fail("Removal polygon does not touch this territory.")
         : GeometryOperationResult.success();
   }

   public GeometryOperationResult validateReplaceBorder(ViceCoreState.Territory territory, List<ViceCoreState.XZPoint> polygon) {
      return this.validate(polygon);
   }

   public TerritoryGeometryService.Bounds fullBounds(ViceCoreState.Territory territory) {
      TerritoryGeometryService.Bounds b = this.bounds(territory.points);
      if (territory.addedAreas != null) {
         for (List<ViceCoreState.XZPoint> area : territory.addedAreas) {
            b = b.union(this.bounds(area));
         }
      }

      return b;
   }

   private static boolean segmentsIntersect(ViceCoreState.XZPoint a, ViceCoreState.XZPoint b, ViceCoreState.XZPoint c, ViceCoreState.XZPoint d) {
      int o1 = orient(a, b, c);
      int o2 = orient(a, b, d);
      int o3 = orient(c, d, a);
      int o4 = orient(c, d, b);
      return o1 != o2 && o3 != o4;
   }

   private static int orient(ViceCoreState.XZPoint a, ViceCoreState.XZPoint b, ViceCoreState.XZPoint c) {
      long v = (long)(b.z - a.z) * (c.x - b.x) - (long)(b.x - a.x) * (c.z - b.z);
      return Long.compare(v, 0L);
   }

   public record Bounds(int minX, int maxX, int minZ, int maxZ) {
      public boolean intersects(TerritoryGeometryService.Bounds other) {
         return other.maxX >= this.minX && other.minX <= this.maxX && other.maxZ >= this.minZ && other.minZ <= this.maxZ;
      }

      public TerritoryGeometryService.Bounds union(TerritoryGeometryService.Bounds other) {
         return new TerritoryGeometryService.Bounds(
            Math.min(this.minX, other.minX), Math.max(this.maxX, other.maxX), Math.min(this.minZ, other.minZ), Math.max(this.maxZ, other.maxZ)
         );
      }
   }
}
