package com.leon.viceprotection;

import com.leon.vicecore.ViceCoreState;
import com.leon.vicecore.api.ViceLocationApi;
import com.leon.vicecore.api.ViceTerritoryApi;
import com.leon.viceeconomy.block.AtmBlock;
import com.leon.viceeconomy.block.PosTerminalBlock;
import com.leon.viceidentity.IdentitySystemMod;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.class_2323;
import net.minecraft.class_2338;
import net.minecraft.class_2349;
import net.minecraft.class_2533;
import net.minecraft.class_2561;
import net.minecraft.class_2680;
import net.minecraft.class_3218;
import net.minecraft.class_3222;

public final class ProtectionService {
   public static final ProtectionService INSTANCE = new ProtectionService();
   private final Set<UUID> bypass = new HashSet<>();

   private ProtectionService() {
   }

   public void toggleBypass(class_3222 player, boolean enabled) {
      if (enabled) {
         this.bypass.add(player.method_5667());
      } else {
         this.bypass.remove(player.method_5667());
      }

      player.method_7353(class_2561.method_43470(enabled ? "§eVICE Protection bypass enabled." : "§aVICE Protection bypass disabled."), false);
   }

   public boolean hasBypass(class_3222 p) {
      return this.bypass.contains(p.method_5667());
   }

   public boolean canBuild(class_3222 p, class_3218 w, class_2338 pos) {
      return this.check(p, w, pos, ViceCoreState.TerritoryRight.BUILD, true);
   }

   public boolean canDestroy(class_3222 p, class_3218 w, class_2338 pos) {
      return this.check(p, w, pos, ViceCoreState.TerritoryRight.DESTROY, true);
   }

   public boolean canInteract(class_3222 p, class_3218 w, class_2338 pos) {
      return this.check(p, w, pos, ViceCoreState.TerritoryRight.INTERACT, true);
   }

   public boolean canUseBlock(class_3222 p, class_3218 w, class_2338 pos, class_2680 state) {
      if (this.isPublicInteractionBlock(state)) {
         return true;
      }

      ViceCoreState.TerritoryRight right = this.classifyUseRight(state);
      return this.check(p, w, pos, right, true);
   }

   private boolean isPublicInteractionBlock(class_2680 state) {
      return state == null
         ? false
         : state.method_26204() instanceof AtmBlock
            || state.method_26204() instanceof PosTerminalBlock
            || state.method_26204() == IdentitySystemMod.BORDER_GATE;
   }

   public ViceCoreState.TerritoryRight classifyUseRight(class_2680 state) {
      if (state == null) {
         return ViceCoreState.TerritoryRight.INTERACT;
      } else if (state.method_26204() instanceof class_2323 || state.method_26204() instanceof class_2533 || state.method_26204() instanceof class_2349) {
         return ViceCoreState.TerritoryRight.DOOR_ACCESS;
      } else {
         return state.method_31709() ? ViceCoreState.TerritoryRight.CONTAINER_ACCESS : ViceCoreState.TerritoryRight.INTERACT;
      }
   }

   public boolean check(class_3222 p, class_3218 w, class_2338 pos, ViceCoreState.TerritoryRight right, boolean notify) {
      if (p == null || w == null || pos == null || right == null) {
         return true;
      }

      if (this.hasBypass(p)) {
         return true;
      }

      ViceCoreState.Territory t = this.mostSpecific(w, pos);
      if (t == null) {
         return true;
      }

      boolean protectedPurpose = switch (t.purpose) {
         case PROPERTY_PLOT, BUILDING, CONDO_UNIT, RENTAL_UNIT, SHOP_UNIT, GARAGE, STORAGE_UNIT, JAIL, PRISON, DETENTION_CENTER, COURT_HOLDING_CELL, DETENTION_CELL, PROTECTED_ZONE, UTILITY_ZONE -> true;
         default -> false;
      };
      if (!protectedPurpose) {
         return true;
      }

      ViceCoreState.PermissionExplanation ex = ViceCoreState.INSTANCE.explainTerritoryRight(p.method_5667(), p.method_5477().getString(), t.id, right);
      if (ex.allowed()) {
         return true;
      }

      if (this.isOwnerLike(p, t)) {
         return true;
      }

      if (notify) {
         this.deny(p, w, pos, t, right, ex.reason());
      }

      ViceCoreState.INSTANCE
         .log(
            p.method_5845(),
            "vice-core",
            "protection.denied",
            "territory",
            t.id,
            null,
            right.name(),
            Map.of("x", String.valueOf(pos.method_10263()), "y", String.valueOf(pos.method_10264()), "z", String.valueOf(pos.method_10260()))
         );
      ViceCoreState.INSTANCE.markAuditDirty();
      return false;
   }

   private boolean isOwnerLike(class_3222 p, ViceCoreState.Territory t) {
      String id = p.method_5845();
      String name = p.method_5477().getString();
      return id.equals(t.ownerPlayerUuid) || id.equals(t.legalOwnerPlayerUuid) || id.equals(t.controllerPlayerUuid) || id.equals(t.leaseHolderPlayerUuid)
         ? true
         : name.equals(t.ownerPlayerUuid) || name.equals(t.legalOwnerPlayerUuid) || name.equals(t.controllerPlayerUuid) || name.equals(t.leaseHolderPlayerUuid);
   }

   public ViceCoreState.Territory mostSpecific(class_3218 world, class_2338 pos) {
      List<ViceCoreState.Territory> all = new ArrayList<>();
      ViceLocationApi.ViceLocationInfo info = ViceLocationApi.getLocationAt(world, pos);
      if (info.allTerritories() != null) {
         all.addAll(info.allTerritories());
      }

      all.addAll(ViceTerritoryApi.getVolumesAt(world, pos.method_10263(), pos.method_10264(), pos.method_10260()));
      return all.stream().filter(t -> t != null && t.status == ViceCoreState.TerritoryStatus.ACTIVE).max(Comparator.comparingInt(this::priority)).orElse(null);
   }

   private int priority(ViceCoreState.Territory t) {
      return switch (t.purpose) {
         case PROPERTY_PLOT -> 70;
         case BUILDING, JAIL, PRISON, DETENTION_CENTER, COURT_HOLDING_CELL -> 80;
         case CONDO_UNIT, RENTAL_UNIT, SHOP_UNIT, GARAGE, STORAGE_UNIT -> 90;
         case DETENTION_CELL -> 95;
         case PROTECTED_ZONE, UTILITY_ZONE -> 60;
         case MUNICIPALITY_BORDER -> 40;
         case SUBDIVISION_BORDER -> 30;
         case STATE_BORDER -> 20;
         default -> 0;
      };
   }

   private void deny(class_3222 p, class_3218 w, class_2338 pos, ViceCoreState.Territory t, ViceCoreState.TerritoryRight right, String reason) {
      String loc = ViceLocationApi.getAdministrativeLocationLine(w, pos);
      p.method_7353(
         class_2561.method_43470(
            "§cProtected territory.\n§7Location: §f"
               + loc
               + "\n§7Territory: §f"
               + t.name
               + " §8("
               + t.id
               + ")\n§7Required right: §f"
               + right
               + "\n§7Reason: §f"
               + reason
         ),
         false
      );
   }
}
