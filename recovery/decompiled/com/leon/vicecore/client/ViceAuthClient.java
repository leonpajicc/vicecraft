package com.leon.vicecore.client;

import com.leon.vicecore.ViceAuthState;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.class_156;
import net.minecraft.class_2561;

public final class ViceAuthClient implements ClientModInitializer {
   private static final AtomicReference<PajIdLoopbackCallback> ACTIVE_CALLBACK = new AtomicReference<>();

   public void onInitializeClient() {
      ClientPlayNetworking.registerGlobalReceiver(
         ViceAuthState.PajIdOpenUrlPayload.ID,
         (payload, context) -> context.client()
            .execute(
               () -> {
                  if (!trustedPajIdUrl(payload.url(), payload.state())) {
                     if (context.client().field_1724 != null) {
                        context.client().field_1724.method_7353(class_2561.method_43470("§cVICE Auth refused to open an untrusted pajID URL."), false);
                     }
                  } else {
                     PajIdLoopbackCallback previous = ACTIVE_CALLBACK.getAndSet(null);
                     if (previous != null) {
                        previous.close();
                     }

                     try {
                        PajIdLoopbackCallback callback = PajIdLoopbackCallback.start(
                           payload.state(),
                           result -> context.client()
                              .execute(
                                 () -> {
                                    PajIdLoopbackCallback completed = ACTIVE_CALLBACK.getAndSet(null);
                                    if (completed != null) {
                                       completed.close();
                                    }

                                    if (ClientPlayNetworking.canSend(ViceAuthState.PajIdCallbackPayload.ID)) {
                                       ClientPlayNetworking.send(
                                          new ViceAuthState.PajIdCallbackPayload(
                                             result.code(), result.state(), PajIdLoopbackCallback.callbackUri().toString(), result.error()
                                          )
                                       );
                                    } else if (context.client().field_1724 != null) {
                                       context.client()
                                          .field_1724
                                          .method_7353(class_2561.method_43470("§cVICE Auth could not return the pajID callback to the server."), false);
                                    }
                                 }
                              ),
                           message -> context.client().execute(() -> {
                              ACTIVE_CALLBACK.set(null);
                              if (context.client().field_1724 != null) {
                                 context.client().field_1724.method_7353(class_2561.method_43470("§c" + message), false);
                              }
                           })
                        );
                        ACTIVE_CALLBACK.set(callback);
                        class_156.method_668().method_673(URI.create(payload.url()));
                        if (context.client().field_1724 != null) {
                           context.client()
                              .field_1724
                              .method_7353(
                                 class_2561.method_43470("§aOpened pajID in your browser. Complete consent there; VICE will finish sign-in automatically."),
                                 false
                              );
                        }
                     } catch (Exception e) {
                        PajIdLoopbackCallback callback = ACTIVE_CALLBACK.getAndSet(null);
                        if (callback != null) {
                           callback.close();
                        }

                        if (context.client().field_1724 != null) {
                           context.client()
                              .field_1724
                              .method_7353(
                                 class_2561.method_43470(
                                    "§cVICE Auth could not start its private localhost callback on port 53682. Close any app using that port and try again."
                                 ),
                                 false
                              );
                        }
                     }
                  }
               }
            )
      );
   }

   private static boolean trustedPajIdUrl(String url, String expectedState) {
      try {
         URI uri = URI.create(url);
         return "https".equalsIgnoreCase(uri.getScheme())
            && "id.pajic.it".equalsIgnoreCase(uri.getHost())
            && (uri.getPort() == -1 || uri.getPort() == 443)
            && uri.getUserInfo() == null
            && uri.getFragment() == null
            && uri.getPath() != null
            && uri.getPath().equals("/api/id/authorize")
            && queryValue(uri, "client_id").equals("JhNuxA6XkPJdqKqTM2rATPdWeZ9UTdPH")
            && queryValue(uri, "redirect_uri").equals(PajIdLoopbackCallback.callbackUri().toString())
            && queryValue(uri, "state").equals(expectedState)
            && "code".equals(queryValue(uri, "response_type"))
            && "S256".equals(queryValue(uri, "code_challenge_method"))
            && !queryValue(uri, "code_challenge").isBlank();
      } catch (Exception e) {
         return false;
      }
   }

   private static String queryValue(URI uri, String wanted) {
      if (uri.getRawQuery() == null) {
         return "";
      }

      for (String part : uri.getRawQuery().split("&")) {
         int equals = part.indexOf(61);
         String key = URLDecoder.decode(equals < 0 ? part : part.substring(0, equals), StandardCharsets.UTF_8);
         if (wanted.equals(key)) {
            return URLDecoder.decode(equals < 0 ? "" : part.substring(equals + 1), StandardCharsets.UTF_8);
         }
      }

      return "";
   }
}
