package com.leon.vicemobile.api.event;

import com.leon.vicemobile.data.MobileState;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.server.level.ServerPlayer;

public final class MobileOperatorEvents {
   public static final Event<MobileOperatorEvents.SimActivated> SIM_ACTIVATED = EventFactory.createArrayBacked(
      MobileOperatorEvents.SimActivated.class, listeners -> (player, sim) -> {
         for (MobileOperatorEvents.SimActivated l : listeners) {
            l.onSimActivated(player, sim);
         }
      }
   );
   public static final Event<MobileOperatorEvents.DataUsed> DATA_USED = EventFactory.createArrayBacked(
      MobileOperatorEvents.DataUsed.class, listeners -> (sim, mb) -> {
         for (MobileOperatorEvents.DataUsed l : listeners) {
            l.onDataUsed(sim, mb);
         }
      }
   );

   private MobileOperatorEvents() {
   }

   public interface DataUsed {
      void onDataUsed(MobileState.Sim var1, int var2);
   }

   public interface SimActivated {
      void onSimActivated(ServerPlayer var1, MobileState.Sim var2);
   }
}
