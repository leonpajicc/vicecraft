package com.leon.vicemobile.integration;

import com.leon.vicecore.ViceCoreState;
import com.leon.vicecore.api.ViceJurisdictionService;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class CountryCurrencyBridge {
   private static final Map<String, String> CURRENCIES = new HashMap<>();
   private static final Map<String, String> NAMES = new HashMap<>();

   private CountryCurrencyBridge() {
   }

   private static void put(String code, String name, String currency) {
      NAMES.put(code, name);
      CURRENCIES.put(code, currency);
   }

   public static String countryCodeFor(ServerPlayer player) {
      String[] classes = new String[]{
         "com.leon.viceidentity.api.IdentitySystemApi", "com.leon.viceidentity.api.IdentityApi", "com.leon.viceidentity.IdentitySystemApi"
      };
      String[] methods = new String[]{"getCountryCode", "countryCodeFor", "getCitizenshipCountryCode", "getPassportCountryCode"};

      for (String clsName : classes) {
         try {
            Class<?> cls = Class.forName(clsName);

            for (String methodName : methods) {
               try {
                  Method m = cls.getMethod(methodName, ServerPlayer.class);
                  Object v = m.invoke(null, player);
                  if (v != null && !v.toString().isBlank()) {
                     return v.toString().trim().toUpperCase(Locale.ROOT);
                  }
               } catch (NoSuchMethodException var14) {
               }
            }
         } catch (Throwable var15) {
         }
      }

      return null;
   }

   public static String currencyForCountry(String countryCode) {
      String code = normalize(countryCode);
      String[] classes = new String[]{"com.leon.monetary.api.MonetaryApi", "com.leon.monetary.api.CurrencyApi", "com.leon.monetary.MonetaryApi"};
      String[] methods = new String[]{"currencyForCountry", "getCurrencyForCountry", "getCurrencyCode"};

      for (String clsName : classes) {
         try {
            Class<?> cls = Class.forName(clsName);

            for (String methodName : methods) {
               try {
                  Method m = cls.getMethod(methodName, String.class);
                  Object v = m.invoke(null, code);
                  if (v != null && !v.toString().isBlank()) {
                     return v.toString().trim().toUpperCase(Locale.ROOT);
                  }
               } catch (NoSuchMethodException var15) {
               }
            }
         } catch (Throwable var16) {
         }
      }

      return CURRENCIES.getOrDefault(code, "CUR");
   }

   public static String countryName(String countryCode) {
      return countryName(countryCode, null);
   }

   public static String countryName(String countryCode, MinecraftServer server) {
      String code = normalize(countryCode);
      ViceCoreState.Institution coreState = ViceJurisdictionService.findStateByCode(code);
      if (coreState != null && coreState.displayName != null && !coreState.displayName.isBlank()) {
         return coreState.displayName;
      }

      try {
         Class<?> mod = Class.forName("com.leon.viceidentity.IdentitySystemMod");
         if (server != null) {
            try {
               Method ensureLoaded = mod.getDeclaredMethod("ensureLoaded", MinecraftServer.class);
               ensureLoaded.setAccessible(true);
               ensureLoaded.invoke(null, server);
            } catch (Throwable var18) {
            }
         }

         Field stateField = mod.getDeclaredField("STATE");
         stateField.setAccessible(true);
         Object state = stateField.get(null);
         if (state != null) {
            Field statesField = state.getClass().getDeclaredField("states");
            statesField.setAccessible(true);
            if (statesField.get(state) instanceof Map<?, ?> states) {
               Object stateObj = states.get(code);
               if (stateObj == null) {
                  for (Entry<?, ?> e : states.entrySet()) {
                     if (e.getKey() != null && code.equalsIgnoreCase(e.getKey().toString())) {
                        stateObj = e.getValue();
                        break;
                     }
                  }
               }

               if (stateObj != null) {
                  Field nameField = stateObj.getClass().getDeclaredField("name");
                  nameField.setAccessible(true);
                  Object name = nameField.get(stateObj);
                  if (name != null && !name.toString().isBlank()) {
                     return name.toString().trim();
                  }
               }
            }
         }
      } catch (Throwable var20) {
      }

      String[] classes = new String[]{
         "com.leon.viceidentity.api.IdentitySystemApi",
         "com.leon.viceidentity.api.IdentityApi",
         "com.leon.viceidentity.IdentitySystemApi",
         "com.leon.viceidentity.api.CountryApi"
      };
      String[] methods = new String[]{"countryName", "getCountryName", "getFullCountryName", "stateName", "getStateName"};

      for (String clsName : classes) {
         try {
            Class<?> cls = Class.forName(clsName);

            for (String methodName : methods) {
               try {
                  Method m = cls.getMethod(methodName, String.class);
                  Object v = m.invoke(null, code);
                  if (v != null && !v.toString().isBlank()) {
                     return v.toString().trim();
                  }
               } catch (NoSuchMethodException var17) {
               }
            }
         } catch (Throwable var19) {
         }
      }

      return NAMES.getOrDefault(code, code);
   }

   private static String normalize(String c) {
      return c != null && !c.isBlank() ? c.trim().toUpperCase(Locale.ROOT) : "XX";
   }

   static {
      put("DE", "Germany", "EUR");
      put("RS", "Serbia", "RSD");
      put("IT", "Italy", "EUR");
      put("FR", "France", "EUR");
      put("ES", "Spain", "EUR");
      put("NL", "Netherlands", "EUR");
      put("AT", "Austria", "EUR");
      put("HR", "Croatia", "EUR");
      put("ME", "Montenegro", "EUR");
      put("US", "United States", "USD");
      put("GB", "United Kingdom", "GBP");
      put("CH", "Switzerland", "CHF");
      put("SE", "Sweden", "SEK");
      put("NO", "Norway", "NOK");
      put("DK", "Denmark", "DKK");
   }
}
