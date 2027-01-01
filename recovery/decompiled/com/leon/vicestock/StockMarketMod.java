package com.leon.vicestock;

import com.leon.vicecore.command.ViceCommandRoot;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopping;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;

public class StockMarketMod implements ModInitializer {
   public static final String MOD_ID = "vice-stock";
   public static final String MOD_VERSION = "0.7.2-beta";

   public void onInitialize() {
      System.out.println("[VICE Stock Market] Initializing VICE Stock Market v0.7.2-beta");
      ServerLifecycleEvents.SERVER_STARTED.register(StockState.INSTANCE::attachServer);
      ServerTickEvents.END_SERVER_TICK.register((EndTick)server -> StockState.INSTANCE.tick());
      ServerLifecycleEvents.SERVER_STOPPING.register((ServerStopping)server -> StockState.INSTANCE.save());
      CommandRegistrationCallback.EVENT.register((CommandRegistrationCallback)(dispatcher, registryAccess, environment) -> {
         StockCommands.register(dispatcher);
         ViceCommandRoot.aliases(dispatcher, "stock", "stock", "market", "stock");
      });
   }
}
