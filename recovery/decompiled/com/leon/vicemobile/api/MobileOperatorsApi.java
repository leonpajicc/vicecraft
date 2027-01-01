package com.leon.vicemobile.api;

import com.leon.vicemobile.data.MobileState;
import net.minecraft.class_3218;
import net.minecraft.class_3222;

public final class MobileOperatorsApi {
   private MobileOperatorsApi() {
   }

   public static MobileState.Sim getActiveSim(class_3222 player) {
      return MobileState.INSTANCE.activeSim(player);
   }

   public static MobileState.ConnectionInfo getConnectionInfo(class_3222 player, class_3218 world) {
      return MobileState.INSTANCE.connection(player, world);
   }

   public static boolean hasInternet(class_3222 player, class_3218 world) {
      MobileState.InternetProfile p = MobileState.INSTANCE.internetProfile(player, world);
      return p.reason() == null && p.network().signal() > 0;
   }

   public static MobileState.InternetProfile getInternetProfile(class_3222 player, class_3218 world) {
      return MobileState.INSTANCE.internetProfile(player, world);
   }

   public static MobileState.InternetUseResult useInternet(class_3222 player, class_3218 world, String service, int megabytes, int minSignal, String minNetwork) {
      return MobileState.INSTANCE.useInternet(player, world, service, megabytes, minSignal, minNetwork);
   }

   public static boolean consumeData(class_3222 player, int megabytes) {
      return MobileState.INSTANCE.consumeData(MobileState.INSTANCE.activeSim(player), megabytes);
   }

   public static void sendSystemSms(String number, String fromOperator, String message) {
      MobileState.INSTANCE.operatorNotice(number, fromOperator, message);
   }

   public static String getOperatorDisplayName(String operatorId) {
      return MobileState.INSTANCE.displayName(operatorId);
   }

   public static String getOperatorCountryCode(String operatorId) {
      return MobileState.INSTANCE.countryForOperator(operatorId);
   }

   public static boolean hasRoamingAgreement(String homeOperator, String foreignOperator) {
      return MobileState.INSTANCE.roamingAgreement(homeOperator, foreignOperator) != null;
   }

   public static boolean servingOperatorAllowsRoaming(String servingOperator, String guestOperator) {
      return MobileState.INSTANCE.roamingAgreement(guestOperator, servingOperator) != null;
   }

   public static String getRoamingAgreementMaxNetwork(String homeOperator, String foreignOperator) {
      MobileState.RoamingAgreement agreement = MobileState.INSTANCE.roamingAgreement(homeOperator, foreignOperator);
      return agreement == null ? null : agreement.maxNetwork;
   }

   public static String resolveDialedNumber(MobileState.Sim caller, String dialed) {
      return MobileState.INSTANCE.resolveDialedNumber(caller, dialed);
   }

   public static String getCallingCodeForCountry(String countryCode) {
      return MobileState.INSTANCE.callingCodeForCountry(countryCode);
   }

   public static int getAntennaMaxRange(String network) {
      return MobileState.INSTANCE.maxRangeForNetwork(network);
   }
}
