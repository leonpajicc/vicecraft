package com.leon.vicemobile.service;

import com.leon.vicemobile.data.MobileState;
import java.util.Locale;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class ViceInternetAccessService {
   private ViceInternetAccessService() {
   }

   public static ViceInternetAccessService.Decision canUseInternet(ServerPlayer player, ServerLevel world, InternetUseCase useCase) {
      if (player != null && world != null) {
         MobileState.InternetProfile profile = MobileState.INSTANCE.internetProfile(player, world);
         if (profile.simNumber() == null || profile.simNumber().isBlank()) {
            return new ViceInternetAccessService.Decision(false, "No SIM inserted.", profile);
         } else if (profile.connection().reason() != null) {
            return new ViceInternetAccessService.Decision(false, precise(profile.connection().reason()), profile);
         } else if (!profile.connection().internet()) {
            return new ViceInternetAccessService.Decision(false, "Your plan has no internet access or no remaining mobile data.", profile);
         } else {
            int minSignal = useCase != InternetUseCase.MUSIC_STREAMING && useCase != InternetUseCase.STOCK_TRADING ? 1 : 15;
            String minNetwork = useCase != InternetUseCase.MUSIC_STREAMING && useCase != InternetUseCase.STOCK_TRADING ? "2G" : "3G";
            if (profile.connection().signal() < minSignal) {
               return new ViceInternetAccessService.Decision(false, "No mobile coverage here.", profile);
            } else {
               return MobileState.networkRank(profile.connection().networkType()) < MobileState.networkRank(minNetwork)
                  ? new ViceInternetAccessService.Decision(false, useCase + " requires " + minNetwork + " or better.", profile)
                  : new ViceInternetAccessService.Decision(true, "OK", profile);
            }
         }
      } else {
         return new ViceInternetAccessService.Decision(false, "Internet access requires an online player.", null);
      }
   }

   public static ViceInternetAccessService.Decision useInternet(ServerPlayer player, ServerLevel world, InternetUseCase useCase, int dataMb) {
      ViceInternetAccessService.Decision d = canUseInternet(player, world, useCase);
      if (!d.allowed()) {
         return d;
      }

      String service = switch (useCase) {
         case BANKING -> "VICE banking";
         case STOCK_TRADING -> "VICE stock market";
         case MUSIC_STREAMING -> "VICE music streaming";
         case MESSAGING -> "VICE messaging";
         case COMPANY_ADMIN -> "VICE company admin";
         case TAX_PORTAL -> "VICE tax portal";
         case PROPERTY_PORTAL -> "VICE property portal";
         case IDENTITY_PORTAL -> "VICE identity portal";
         default -> "VICE internet";
      };
      MobileState.InternetUseResult r = MobileState.INSTANCE.useInternet(player, world, service, Math.max(0, dataMb), 1, "2G");
      return r.success()
         ? new ViceInternetAccessService.Decision(true, "OK", r.profile())
         : new ViceInternetAccessService.Decision(false, precise(r.message()), r.profile());
   }

   private static String precise(String reason) {
      if (reason != null && !reason.isBlank()) {
         String r = reason.toLowerCase(Locale.ROOT);
         if (r.contains("no active sim")) {
            return "No SIM inserted.";
         } else if (r.contains("deactivated")) {
            return "SIM is inactive.";
         } else if (r.contains("no service")) {
            return "No mobile coverage here.";
         } else if (r.contains("no plan")) {
            return "Your SIM has no active plan.";
         } else if (r.contains("data")) {
            return "You have no remaining mobile data.";
         } else {
            return reason.endsWith(".") ? reason : reason + ".";
         }
      } else {
         return "Server denied internet access.";
      }
   }

   public record Decision(boolean allowed, String message, MobileState.InternetProfile profile) {
   }
}
