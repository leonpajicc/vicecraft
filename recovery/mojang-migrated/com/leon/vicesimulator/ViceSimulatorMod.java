package com.leon.vicesimulator;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

public final class ViceSimulatorMod implements ModInitializer {
   @Override
   public void onInitialize() {
      ServerLifecycleEvents.SERVER_STARTED.register(ViceSimulatorState.INSTANCE::attachServer);
      ServerTickEvents.END_SERVER_TICK.register(ViceSimulatorState.INSTANCE::tick);
      ServerLifecycleEvents.SERVER_STOPPING.register(server -> ViceSimulatorState.INSTANCE.save());
      CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
         dispatcher.register(
            Commands.literal("vicesim")
               .then(Commands.literal("status").executes(context -> status(context.getSource())))
               .then(Commands.literal("list").executes(context -> list(context.getSource())))
               .then(
                  Commands.literal("populate")
                     .requires(ViceSimulatorMod::isAdmin)
                     .then(
                        Commands.argument("count", IntegerArgumentType.integer(1, ViceSimulatorState.MAX_POPULATION))
                           .executes(context -> populate(
                              context.getSource(),
                              IntegerArgumentType.getInteger(context, "count")
                           ))
                     )
               )
               .then(Commands.literal("pause").requires(ViceSimulatorMod::isAdmin)
                  .executes(context -> toggle(context.getSource(), false)))
               .then(Commands.literal("resume").requires(ViceSimulatorMod::isAdmin)
                  .executes(context -> toggle(context.getSource(), true)))
         );
      });
      System.out.println("[Vice Simulator] Runtime registered.");
   }

   private static int status(CommandSourceStack source) {
      ViceSimulatorState state = ViceSimulatorState.INSTANCE;
      String mode = state.enabled ? "running" : "paused";
      source.sendSuccess(
         () -> Component.literal(
            "Vice Simulator: " + mode + " | virtual players: " + state.population()
               + " | activity: " + state.activitySummary()
         ),
         false
      );
      return 1;
   }

   private static int list(CommandSourceStack source) {
      var agents = ViceSimulatorState.INSTANCE.agents();
      if (agents.isEmpty()) {
         source.sendSuccess(() -> Component.literal("Vice Simulator has no virtual players yet."), false);
         return 0;
      }

      int shown = Math.min(agents.size(), 32);
      for (int i = 0; i < shown; i++) {
         ViceSimulatorAgent agent = agents.get(i);
         source.sendSuccess(
            () -> Component.literal(
               agent.displayName + " · " + agent.occupation + " · "
                  + agent.currentActivity.toLowerCase().replace('_', ' ')
                  + " · mood " + agent.mood
            ),
            false
         );
      }
      if (agents.size() > shown) {
         source.sendSuccess(() -> Component.literal("Showing " + shown + " of " + agents.size() + " virtual players."), false);
      }
      return shown;
   }

   private static int populate(CommandSourceStack source, int count) {
      int created = ViceSimulatorState.INSTANCE.populate(count, null);
      source.sendSuccess(
         () -> Component.literal("Vice Simulator added " + created + " virtual players. Population: "
            + ViceSimulatorState.INSTANCE.population() + "."),
         true
      );
      return created;
   }

   private static int toggle(CommandSourceStack source, boolean enabled) {
      ViceSimulatorState.INSTANCE.setEnabled(enabled);
      source.sendSuccess(
         () -> Component.literal("Vice Simulator " + (enabled ? "resumed." : "paused") ),
         true
      );
      return 1;
   }

   private static boolean isAdmin(CommandSourceStack source) {
      return Commands.hasPermission(Commands.LEVEL_GAMEMASTERS).test(source);
   }
}
