package com.leon.vicecore.api;

import com.leon.vicecore.ViceCoreState;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class ViceJurisdictionService {
   private ViceJurisdictionService() {
   }

   public static ViceCoreState.Institution createState(String code, String displayName, UUID head, String headName, String actor) {
      return ViceCoreState.INSTANCE.createState(code, displayName, head, headName, actor);
   }

   public static ViceCoreState.Institution findStateByCode(String code) {
      return ViceCoreState.INSTANCE.findStateByCode(code);
   }

   public static ViceCoreState.Institution createSubdivision(String parentRef, String kind, String displayName, UUID owner, String actor) {
      return ViceCoreState.INSTANCE.createSubdivision(parentRef, kind, displayName, owner, actor);
   }

   public static ViceCoreState.Institution createSubdivision(
      String code, String displayName, String parentRef, String kind, UUID head, String headName, String actor
   ) {
      return ViceCoreState.INSTANCE.createSubdivision(code, displayName, parentRef, kind, head, headName, actor);
   }

   public static ViceCoreState.Institution findSubdivisionByCode(String code) {
      return ViceCoreState.INSTANCE.findSubdivisionByCode(code);
   }

   public static ViceCoreState.Institution findMunicipalityByCode(String code) {
      return ViceCoreState.INSTANCE.findMunicipalityByCode(code);
   }

   public static ViceCoreState.Jurisdiction findJurisdiction(String ref) {
      return ViceCoreState.INSTANCE.findJurisdiction(ref);
   }

   public static boolean assignTerritory(String jurisdictionRef, String territoryId, String actor) {
      return ViceCoreState.INSTANCE.assignTerritoryToJurisdiction(jurisdictionRef, territoryId, actor);
   }

   public static ViceCoreState.Institution requireStateByCode(String code) {
      return ViceCoreState.INSTANCE.findStateByCode(code);
   }

   public static ViceCoreState.Jurisdiction jurisdictionByCode(String code) {
      return ViceCoreState.INSTANCE.jurisdictionByAnyCode(code);
   }

   public static List<String> codes() {
      return ViceCoreState.INSTANCE.jurisdictionCodes();
   }

   public static List<String> refs() {
      return ViceCoreState.INSTANCE.jurisdictionRefs();
   }

   public static boolean setVat(String jurisdictionRef, double rate, String actor) {
      return ViceCoreState.INSTANCE.setJurisdictionVat(jurisdictionRef, rate, actor);
   }

   public static double vatRate(String jurisdictionRef) {
      return ViceCoreState.INSTANCE.jurisdictionVatRate(jurisdictionRef);
   }

   public static boolean setTreasury(String jurisdictionRef, String accountNumber, String actor) {
      return ViceCoreState.INSTANCE.setJurisdictionTreasury(jurisdictionRef, accountNumber, actor);
   }

   public static boolean clearTreasury(String jurisdictionRef, String actor) {
      return ViceCoreState.INSTANCE.clearJurisdictionTreasury(jurisdictionRef, actor);
   }

   public static String getTreasuryAccount(String jurisdictionRef) {
      return ViceCoreState.INSTANCE.getTreasuryAccount(jurisdictionRef);
   }

   public static ViceCoreState.ResolveResult resolveTreasuryAccountForJurisdiction(String jurisdictionRef) {
      return ViceCoreState.INSTANCE.resolveTreasuryAccountForJurisdiction(jurisdictionRef);
   }

   public static boolean setAuthority(String jurisdictionRef, String authorityType, String institutionRef, String actor) {
      return ViceCoreState.INSTANCE.setJurisdictionAuthority(jurisdictionRef, authorityType, institutionRef, actor);
   }

   public static boolean clearAuthority(String jurisdictionRef, String authorityType, String actor) {
      return ViceCoreState.INSTANCE.clearJurisdictionAuthority(jurisdictionRef, authorityType, actor);
   }

   public static Map<String, String> getAuthoritiesFor(String jurisdictionRef) {
      return ViceCoreState.INSTANCE.getAuthoritiesFor(jurisdictionRef);
   }

   public static ViceCoreState.ResolveResult resolveAuthorityForJurisdiction(String jurisdictionRef, String authorityType) {
      return ViceCoreState.INSTANCE.resolveAuthorityForJurisdiction(jurisdictionRef, authorityType);
   }

   public static String getHead(String entityId) {
      return ViceCoreState.INSTANCE.getHead(entityId);
   }

   public static List<ViceCoreState.Membership> getAuthorizedPersons(String entityId) {
      return ViceCoreState.INSTANCE.getAuthorizedPersons(entityId);
   }

   public static boolean isAuthorized(String entityId, UUID playerUuid) {
      return ViceCoreState.INSTANCE.isAuthorized(entityId, playerUuid);
   }

   public static boolean requireAuthorized(String entityId, UUID playerUuid) {
      return ViceCoreState.INSTANCE.requireAuthorized(entityId, playerUuid);
   }

   public static String unknownCodeMessage(String code) {
      return ViceCoreState.INSTANCE.unknownJurisdictionMessage(code);
   }
}
