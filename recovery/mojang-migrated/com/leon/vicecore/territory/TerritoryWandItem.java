package com.leon.vicecore.territory;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

public class TerritoryWandItem extends Item {
   public TerritoryWandItem(Properties settings) {
      super(settings);
   }

   public InteractionResult useOn(UseOnContext context) {
      if (!context.getLevel().isClientSide() && context.getPlayer() instanceof ServerPlayer player) {
         return (InteractionResult)(ViceTerritoryService.addWandPoint(player, context.getClickedPos()) ? InteractionResult.SUCCESS : InteractionResult.FAIL);
      } else {
         return InteractionResult.SUCCESS;
      }
   }
}
