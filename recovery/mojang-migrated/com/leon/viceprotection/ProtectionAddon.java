package com.leon.viceprotection;

import com.leon.vicecore.ViceCoreState;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.Before;

public class ProtectionAddon implements ModInitializer {
   public static final String MOD_ID = "vice-protection";
   public static final String MOD_VERSION = "0.7.2-beta";

   public void onInitialize() {
      System.out.println("[VICE Protection] Integrated protection provider v0.7.2-beta");
      ViceCoreState.INSTANCE.integrationRegistry.register("protection", "vice-protection", "0.7.2-beta");
      UseBlockCallback.EVENT
         .register(
            (UseBlockCallback)(player, world, hand, hit) -> {
               if (!world.isClientSide() && player instanceof ServerPlayer sp) {
                  ServerLevel serverWorld = sp.createCommandSourceStack().getLevel();
                  BlockPos pos = hit.getBlockPos();
                  boolean placingBlock = sp.getItemInHand(hand).getItem() instanceof BlockItem;
                  boolean ok = placingBlock
                     ? ProtectionService.INSTANCE.canBuild(sp, serverWorld, pos.relative(hit.getDirection()))
                     : ProtectionService.INSTANCE.canUseBlock(sp, serverWorld, pos, world.getBlockState(pos));
                  return (InteractionResult)(ok ? InteractionResult.PASS : InteractionResult.FAIL);
               } else {
                  return InteractionResult.PASS;
               }
            }
         );
      AttackBlockCallback.EVENT
         .register(
            (AttackBlockCallback)(player, world, hand, pos, direction) -> {
               if (!world.isClientSide() && player instanceof ServerPlayer sp) {
                  return (InteractionResult)(ProtectionService.INSTANCE.canDestroy(sp, sp.createCommandSourceStack().getLevel(), pos)
                     ? InteractionResult.PASS
                     : InteractionResult.FAIL);
               } else {
                  return InteractionResult.PASS;
               }
            }
         );
      PlayerBlockBreakEvents.BEFORE
         .register(
            (Before)(world, player, pos, state, blockEntity) -> !world.isClientSide() && player instanceof ServerPlayer sp
               ? ProtectionService.INSTANCE.canDestroy(sp, sp.createCommandSourceStack().getLevel(), pos)
               : true
         );
      CommandRegistrationCallback.EVENT
         .register(
            (CommandRegistrationCallback)(d, r, e) -> d.register(
               (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("protection")
                     .then(
                        ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("bypass")
                                    .requires(src -> Commands.hasPermission(Commands.LEVEL_GAMEMASTERS).test(src)))
                                 .then(Commands.literal("on").executes(c -> {
                                    ProtectionService.INSTANCE.toggleBypass(((CommandSourceStack)c.getSource()).getPlayerOrException(), true);
                                    return 1;
                                 })))
                              .then(Commands.literal("off").executes(c -> {
                                 ProtectionService.INSTANCE.toggleBypass(((CommandSourceStack)c.getSource()).getPlayerOrException(), false);
                                 return 1;
                              })))
                           .then(Commands.literal("status").executes(c -> {
                              ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                              p.displayClientMessage(Component.literal(ProtectionService.INSTANCE.hasBypass(p) ? "§eBypass ON" : "§aBypass OFF"), false);
                              return 1;
                           }))
                     ))
                  .then(Commands.literal("check").then(Commands.argument("right", StringArgumentType.word()).executes(c -> {
                     ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
                     ViceCoreState.TerritoryRight right = ViceCoreState.TerritoryRight.valueOf(StringArgumentType.getString(c, "right").toUpperCase());
                     boolean ok = ProtectionService.INSTANCE.check(p, p.createCommandSourceStack().getLevel(), p.blockPosition(), right, true);
                     p.displayClientMessage(Component.literal(ok ? "§aAllowed here." : "§cDenied here."), false);
                     return ok ? 1 : 0;
                  })))
            )
         );
   }
}
