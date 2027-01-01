package com.leon.viceeconomy.block;

import com.leon.viceeconomy.data.MoneyState;
import com.leon.viceeconomy.item.CardItem;
import net.minecraft.class_1269;
import net.minecraft.class_1657;
import net.minecraft.class_1750;
import net.minecraft.class_1937;
import net.minecraft.class_2248;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_2383;
import net.minecraft.class_2415;
import net.minecraft.class_2470;
import net.minecraft.class_2561;
import net.minecraft.class_2680;
import net.minecraft.class_2754;
import net.minecraft.class_2769;
import net.minecraft.class_3222;
import net.minecraft.class_3965;
import net.minecraft.class_2689.class_2690;
import net.minecraft.class_4970.class_2251;

public class AtmBlock extends class_2248 {
   public static final class_2754<class_2350> FACING = class_2383.field_11177;

   public AtmBlock(class_2251 settings) {
      super(settings);
      this.method_9590((class_2680)((class_2680)this.method_9595().method_11664()).method_11657(FACING, class_2350.field_11043));
   }

   protected void method_9515(class_2690<class_2248, class_2680> builder) {
      builder.method_11667(new class_2769[]{FACING});
   }

   public class_2680 method_9605(class_1750 ctx) {
      return (class_2680)this.method_9564().method_11657(FACING, ctx.method_8042().method_10153());
   }

   protected class_2680 method_9598(class_2680 state, class_2470 rotation) {
      return (class_2680)state.method_11657(FACING, rotation.method_10503((class_2350)state.method_11654(FACING)));
   }

   protected class_2680 method_9569(class_2680 state, class_2415 mirror) {
      return state.method_26186(mirror.method_10345((class_2350)state.method_11654(FACING)));
   }

   protected class_1269 method_55766(class_2680 state, class_1937 world, class_2338 pos, class_1657 player, class_3965 hit) {
      if (!world.method_8608() && player instanceof class_3222 sp) {
         MoneyState.Atm atm = MoneyState.INSTANCE.atmAt(world, pos);
         if (atm == null) {
            sp.method_7353(class_2561.method_43470("§eUnbound ATM. Bank staff: §f/atm bind <bank> <currency>"), false);
            return class_1269.field_5812;
         }

         String card = CardItem.cardId(sp.method_6047());
         if (card != null) {
            if (MoneyState.INSTANCE.selectAtmCard(sp.method_5667(), card)) {
               MoneyState.Card cd = MoneyState.INSTANCE.cards.get(card);
               MoneyState.Account acc = cd == null ? null : MoneyState.INSTANCE.accounts.get(cd.account);
               sp.method_7353(
                  class_2561.method_43470(
                     "§aCard accepted. §7Account: §f"
                        + (cd == null ? "?" : cd.account)
                        + " §7Balance: §f"
                        + (acc == null ? "?" : MoneyState.formatAmount(acc.balance, acc.currency))
                        + "§7. Use §f/atm withdraw <amount> §7or hold cash and §f/atm deposit"
                  ),
                  false
               );
            } else {
               sp.method_7353(class_2561.method_43470("§cThat card is not valid or not yours."), false);
            }
         } else {
            sp.method_7353(
               class_2561.method_43470(
                  "§bATM§7 Bank: §f"
                     + atm.bank
                     + " §7Currency: §f"
                     + atm.currency
                     + " §7Fee: §f"
                     + MoneyState.format(atm.fixedFee)
                     + " + "
                     + atm.percentFee
                     + "%. Right-click with your card first."
               ),
               false
            );
         }
      }

      return class_1269.field_5812;
   }
}
