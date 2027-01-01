package com.leon.vicecore.territory;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class BorderMarkerBlock extends Block {
   public BorderMarkerBlock(Properties settings) {
      super(settings);
   }

   public BlockState playerWillDestroy(Level world, BlockPos pos, BlockState state, Player player) {
      ViceTerritoryService.markerBroken(world, pos, player);
      return super.playerWillDestroy(world, pos, state, player);
   }

   public void setPlacedBy(Level world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack itemStack) {
      super.setPlacedBy(world, pos, state, placer, itemStack);
      ViceTerritoryService.markerPlaced(world, pos, placer);
   }
}
