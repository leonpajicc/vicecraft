package com.leon.vicemobile.block;

import com.leon.vicemobile.data.MobileState;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class AntennaControllerBlock extends Block {
   public AntennaControllerBlock(Properties settings) {
      super(settings);
   }

   protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player, BlockHitResult hit) {
      if (world.isClientSide()) {
         return InteractionResult.SUCCESS;
      }

      if (player instanceof ServerPlayer sp) {
         ItemStack stack = player.getItemInHand(InteractionHand.MAIN_HAND);
         MobileState st = MobileState.INSTANCE;
         MobileState.Antenna ant = st.antennaAt(world, pos);
         if (ant == null) {
            player.displayClientMessage(
               Component.literal("§eUnbound antenna. Look at this controller and use §f/antenna bind <operator> <2G|3G|4G|5G>§e first."), false
            );
            return InteractionResult.SUCCESS;
         }

         Item required = upgradeItem(ant.networkType());
         if (stack.is(required)) {
            int add = player.isShiftKeyDown() ? Math.min(stack.getCount(), 64 - ant.diamonds()) : 1;
            if (add <= 0) {
               player.displayClientMessage(Component.literal("§cThis " + ant.networkType() + " antenna is already fully upgraded (64/64)."), false);
               return InteractionResult.SUCCESS;
            }

            stack.shrink(add);
            MobileState.Antenna updated = st.addAntennaUpgrades(world, pos, add);
            player.displayClientMessage(
               Component.literal(
                  "§aAntenna upgraded: §f"
                     + st.displayName(updated.operator())
                     + " "
                     + updated.networkType()
                     + " §7"
                     + updated.diamonds()
                     + "/64 "
                     + st.upgradeItemNameForNetwork(updated.networkType())
                     + ", range="
                     + updated.range()
                     + "/"
                     + st.maxRangeForNetwork(updated.networkType())
                     + " blocks"
               ),
               false
            );
         } else {
            player.displayClientMessage(
               Component.literal(
                  "§bAntenna: §f"
                     + st.displayName(ant.operator())
                     + " "
                     + ant.networkType()
                     + " §7"
                     + ant.diamonds()
                     + "/64 "
                     + st.upgradeItemNameForNetwork(ant.networkType())
                     + ", range="
                     + ant.range()
                     + "/"
                     + st.maxRangeForNetwork(ant.networkType())
                     + ". Right-click with "
                     + st.upgradeItemNameForNetwork(ant.networkType())
                     + " to upgrade."
               ),
               false
            );
         }

         return InteractionResult.SUCCESS;
      } else {
         return InteractionResult.SUCCESS;
      }
   }

   private static Item upgradeItem(String network) {
      return switch (MobileState.normalizeNetwork(network)) {
         case "5G" -> Items.DIAMOND_BLOCK;
         case "4G" -> Items.GOLD_BLOCK;
         case "3G" -> Items.IRON_BLOCK;
         case "2G" -> Items.COPPER_BLOCK;
         default -> Items.IRON_BLOCK;
      };
   }
}
