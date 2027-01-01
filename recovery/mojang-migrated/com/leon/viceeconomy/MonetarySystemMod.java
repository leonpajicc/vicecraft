package com.leon.viceeconomy;

import com.leon.viceeconomy.block.ModBlocks;
import com.leon.viceeconomy.command.MoneyCommands;
import com.leon.viceeconomy.data.MoneyState;
import com.leon.viceeconomy.item.ModItems;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStarted;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopping;

public class MonetarySystemMod implements ModInitializer {
   public static final String MOD_ID = "vice-economy";
   public static final String MOD_VERSION = "0.7.2-beta";
   public static final String API_VERSION = "0.7.2-beta";
   public static final String REQUIRED_CORE_VERSION = "0.7.2-beta";

   public void onInitialize() {
      System.out.println("[VICE Economy] Connected to VICE Core v0.7.2-beta");
      ModItems.register();
      ModBlocks.register();
      CommandRegistrationCallback.EVENT.register((CommandRegistrationCallback)(dispatcher, registryAccess, env) -> MoneyCommands.register(dispatcher));
      ServerLifecycleEvents.SERVER_STARTED.register((ServerStarted)server -> MoneyState.INSTANCE.attachServer(server));
      ServerLifecycleEvents.SERVER_STOPPING.register((ServerStopping)server -> MoneyState.INSTANCE.save());
   }
}
