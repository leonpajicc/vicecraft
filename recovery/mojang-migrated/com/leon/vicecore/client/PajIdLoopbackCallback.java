package com.leon.vicecore.client;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

final class PajIdLoopbackCallback implements AutoCloseable {
   static final String CALLBACK_PATH = "/vice/oauth/callback";
   static final int CALLBACK_PORT = 53682;
   static final Duration TIMEOUT = Duration.ofMinutes(10L);
   private final String expectedState;
   private final Consumer<PajIdLoopbackCallback.Result> completion;
   private final Consumer<String> failure;
   private final HttpServer server;
   private final ScheduledExecutorService executor;
   private final AtomicBoolean finished = new AtomicBoolean();

   private PajIdLoopbackCallback(String expectedState, Consumer<PajIdLoopbackCallback.Result> completion, Consumer<String> failure) throws IOException {
      this.expectedState = expectedState;
      this.completion = completion;
      this.failure = failure;
      InetAddress loopback = InetAddress.getByName("127.0.0.1");
      this.server = HttpServer.create(new InetSocketAddress(loopback, 53682), 0);
      this.executor = Executors.newSingleThreadScheduledExecutor(r -> {
         Thread thread = new Thread(r, "vice-pajid-loopback");
         thread.setDaemon(true);
         return thread;
      });
      this.server.setExecutor(this.executor);
      this.server.createContext("/vice/oauth/callback", this::handle);
   }

   static PajIdLoopbackCallback start(String expectedState, Consumer<PajIdLoopbackCallback.Result> completion, Consumer<String> failure) throws IOException {
      if (expectedState != null && !expectedState.isBlank()) {
         PajIdLoopbackCallback callback = new PajIdLoopbackCallback(expectedState, completion, failure);
         callback.server.start();
         callback.executor.schedule(callback::expire, TIMEOUT.toMillis(), TimeUnit.MILLISECONDS);
         return callback;
      } else {
         throw new IOException("missing OAuth state");
      }
   }

   static URI callbackUri() {
      return URI.create("http://127.0.0.1:53682/vice/oauth/callback");
   }

   private void handle(HttpExchange exchange) throws IOException {
      if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
         respond(exchange, 405, "Method not allowed", false);
      } else {
         Map<String, String> query;
         try {
            if (exchange.getRequestURI().getRawQuery() != null && exchange.getRequestURI().getRawQuery().length() > 8192) {
               respond(exchange, 414, "The callback query was too large and was rejected.", false);
               return;
            }

            query = parseQuery(exchange.getRequestURI().getRawQuery());
         } catch (IllegalArgumentException e) {
            respond(exchange, 400, "The callback query was malformed. Return to Minecraft and try again.", false);
            return;
         }

         String state = query.getOrDefault("state", "");
         if (!constantTimeEquals(this.expectedState, state)) {
            respond(exchange, 400, "The security state did not match. This sign-in was rejected.", false);
         } else {
            String code = query.getOrDefault("code", "");
            String error = query.getOrDefault("error", "");
            if (code.length() > 2048 || error.length() > 256) {
               respond(exchange, 400, "The callback contained oversized data and was rejected.", false);
            } else if (code.isBlank() && error.isBlank()) {
               respond(exchange, 400, "No authorization result was provided. Return to Minecraft and try again.", false);
            } else if (!this.finished.compareAndSet(false, true)) {
               respond(exchange, 409, "This callback has already been used.", false);
            } else {
               respond(
                  exchange,
                  200,
                  error.isBlank()
                     ? "pajID approved. You can close this tab and return to Minecraft."
                     : "pajID did not approve the request. You can close this tab and return to Minecraft.",
                  true
               );

               try {
                  this.completion.accept(new PajIdLoopbackCallback.Result(code, state, error));
               } finally {
                  this.close();
               }
            }
         }
      }
   }

   private void expire() {
      if (this.finished.compareAndSet(false, true)) {
         try {
            this.failure.accept("PajID sign-in timed out. Run /viceauth pajid link to try again.");
         } finally {
            this.close();
         }
      }
   }

   private static Map<String, String> parseQuery(String rawQuery) {
      Map<String, String> values = new HashMap<>();
      if (rawQuery != null && !rawQuery.isBlank()) {
         for (String part : rawQuery.split("&")) {
            int equals = part.indexOf(61);
            String rawKey = equals < 0 ? part : part.substring(0, equals);
            String rawValue = equals < 0 ? "" : part.substring(equals + 1);
            String key = URLDecoder.decode(rawKey, StandardCharsets.UTF_8);
            String value = URLDecoder.decode(rawValue, StandardCharsets.UTF_8);
            values.putIfAbsent(key, value);
         }

         return values;
      } else {
         return values;
      }
   }

   private static boolean constantTimeEquals(String left, String right) {
      return left != null && right != null && MessageDigest.isEqual(left.getBytes(StandardCharsets.UTF_8), right.getBytes(StandardCharsets.UTF_8));
   }

   private static void respond(HttpExchange exchange, int status, String message, boolean success) throws IOException {
      String color = success ? "#39d98a" : "#ff5c7a";
      String html = "<!doctype html><html><head><meta charset=\"utf-8\"><meta name=\"viewport\" content=\"width=device-width\"><meta http-equiv=\"Content-Security-Policy\" content=\"default-src 'none'; style-src 'unsafe-inline'\"><title>VICE Auth</title><style>body{margin:0;background:#090914;color:#f5f5fa;font:18px system-ui;display:grid;place-items:center;min-height:100vh}main{max-width:600px;padding:42px;border:1px solid #2c2c44;border-radius:18px;background:#141424}h1{color:"
         + color
         + ";margin-top:0}</style></head><body><main><h1>VICE Auth</h1><p>"
         + message
         + "</p></main></body></html>";
      byte[] body = html.getBytes(StandardCharsets.UTF_8);
      exchange.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
      exchange.getResponseHeaders().set("Cache-Control", "no-store");
      exchange.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
      exchange.sendResponseHeaders(status, body.length);
      exchange.getResponseBody().write(body);
      exchange.close();
   }

   @Override
   public void close() {
      this.server.stop(0);
      this.executor.shutdownNow();
   }

   record Result(String code, String state, String error) {
   }
}
