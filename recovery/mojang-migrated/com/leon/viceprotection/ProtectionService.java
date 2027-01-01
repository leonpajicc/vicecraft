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
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;

public final class ProtectionService {
   public static final ProtectionService INSTANCE = new ProtectionService();
   private final Set<UUID> bypass = new HashSet<>();

   private ProtectionService() {
   }

   public void toggleBypass(ServerPlayer player, boolean enabled) {
      if (enabled) {
         this.bypass.add(player.getUUID());
      } else {
         this.bypass.remove(player.getUUID());
      }

      player.displayClientMessage(Component.literal(enabled ? "§eVICE Protection bypass enabled." : "§aVICE Protection bypass disabled."), false);
   }

   public boolean hasBypass(ServerPlayer p) {
      return this.bypass.contains(p.getUUID());
   }

   public boolean canBuild(ServerPlayer p, ServerLevel w, BlockPos pos) {
      return this.check(p, w, pos, ViceCoreState.TerritoryRight.BUILD, true);
   }

   public boolean canDestroy(ServerPlayer p, ServerLevel w, BlockPos pos) {
      return this.check(p, w, pos, ViceCoreState.TerritoryRight.DESTROY, true);
   }

   public boolean canInteract(ServerPlayer p, ServerLevel w, BlockPos pos) {
      return this.check(p, w, pos, ViceCoreState.TerritoryRight.INTERACT, true);
   }

   public boolean canUseBlock(ServerPlayer p, ServerLevel w, BlockPos pos, BlockState state) {
      if (this.isPublicInteractionBlock(state)) {
         return true;
      }

      ViceCoreState.TerritoryRight right = this.classifyUseRight(state);
      return this.check(p, w, pos, right, true);
   }

   private boolean isPublicInteractionBlock(BlockState state) {
      return state == null
         ? false
         : state.getBlock() instanceof AtmBlock
            || state.getBlock() instanceof PosTerminalBlock
            || state.getBlock() == IdentitySystemMod.BORDER_GATE;
   }

   public ViceCoreState.TerritoryRight classifyUseRight(BlockState state) {
      if (state == null) {
         return ViceCoreState.TerritoryRight.INTERACT;
      } else if (state.getBlock() instanceof DoorBlock || state.getBlock() instanceof TrapDoorBlock || state.getBlock() instanceof FenceGateBlock) {
         return ViceCoreState.TerritoryRight.DOOR_ACCESS;
      } else {
         return state.hasBlockEntity() ? ViceCoreState.TerritoryRight.CONTAINER_ACCESS : ViceCoreState.TerritoryRight.INTERACT;
      }
   }

   public boolean check(ServerPlayer p, ServerLevel w, BlockPos pos, ViceCoreState.TerritoryRight right, boolean notify) {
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

      ViceCoreState.PermissionExplanation ex = ViceCoreState.INSTANCE.explainTerritoryRight(p.getUUID(), p.getName().getString(), t.id, right);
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
            p.getStringUUID(),
            "vice-core",
            "protection.denied",
            "territory",
            t.id,
            null,
            right.name(),
            Map.of("x", String.valueOf(pos.getX()), "y", String.valueOf(pos.getY()), "z", String.valueOf(pos.getZ()))
         );
      ViceCoreState.INSTANCE.markAuditDirty();
      return false;
   }

   private boolean isOwnerLike(ServerPlayer p, ViceCoreState.Territory t) {
      String id = p.getStringUUID();
      String name = p.getName().getString();
      return id.equals(t.ownerPlayerUuid) || id.equals(t.legalOwnerPlayerUuid) || id.equals(t.controllerPlayerUuid) || id.equals(t.leaseHolderPlayerUuid)
         ? true
         : name.equals(t.ownerPlayerUuid) || name.equals(t.legalOwnerPlayerUuid) || name.equals(t.controllerPlayerUuid) || name.equals(t.leaseHolderPlayerUuid);
   }

   public ViceCoreState.Territory mostSpecific(ServerLevel world, BlockPos pos) {
      List<ViceCoreState.Territory> all = new ArrayList<>();
      ViceLocationApi.ViceLocationInfo info = ViceLocationApi.getLocationAt(world, pos);
      if (info.allTerritories() != null) {
         all.addAll(info.allTerritories());
      }

      all.addAll(ViceTerritoryApi.getVolumesAt(world, pos.getX(), pos.getY(), pos.getZ()));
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

   private void deny(ServerPlayer p, ServerLevel w, BlockPos pos, ViceCoreState.Territory t, ViceCoreState.TerritoryRight right, String reason) {
      String loc = ViceLocationApi.getAdministrativeLocationLine(w, pos);
      p.displayClientMessage(
         Component.literal(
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
