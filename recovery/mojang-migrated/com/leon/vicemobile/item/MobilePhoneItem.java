package com.leon.vicemobile.item;

import com.leon.vicemobile.gui.MobileGui;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

public class MobilePhoneItem extends Item {
   public MobilePhoneItem(Properties settings) {
      super(settings);
   }

   public InteractionResult use(Level world, Player user, InteractionHand hand) {
      if (!world.isClientSide()) {
         MobileGui.openPhone(user);
      }

      return InteractionResult.SUCCESS;
   }
}
