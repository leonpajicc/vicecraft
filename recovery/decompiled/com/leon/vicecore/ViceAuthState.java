package com.leon.vicecore;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.leon.vicecore.storage.ViceAtomicStorage;
import com.leon.vicecore.storage.ViceWorldStorage;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.class_2168;
import net.minecraft.class_2170;
import net.minecraft.class_2540;
import net.minecraft.class_2561;
import net.minecraft.class_2960;
import net.minecraft.class_3222;
import net.minecraft.class_8710;
import net.minecraft.class_9139;
import net.minecraft.class_8710.class_9154;
import net.minecraft.server.MinecraftServer;

public final class ViceAuthState {
   public static final ViceAuthState INSTANCE = new ViceAuthState();
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final String PAJID_ISSUER = "https://id.pajic.it";
   private static final String VICE_PAJID_CLIENT_ID = "JhNuxA6XkPJdqKqTM2rATPdWeZ9UTdPH";
   public static final String VICE_PAJID_REDIRECT_URI = "http://127.0.0.1:53682/vice/oauth/callback";
   private static final class_2960 PAJID_OPEN_URL_PACKET_ID = class_2960.method_60655("vice", "pajid_open_url");
   private static final class_2960 PAJID_CALLBACK_PACKET_ID = class_2960.method_60655("vice", "pajid_callback");
   private final Map<UUID, ViceAuthState.AuthRecord> records = new HashMap<>();
   private final Map<UUID, ViceAuthState.PajIdPendingLink> pendingPajIdLinks = new HashMap<>();
   private final Set<UUID> authedThisSession = new HashSet<>();
   private final Map<UUID, ViceAuthState.FrozenPos> frozen = new HashMap<>();
   private final Map<UUID, Long> lastNag = new HashMap<>();
   private final SecureRandom random = new SecureRandom();
   private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5L)).build();
   private MinecraftServer server;
   private boolean enabled;
   private String mode = "LOCAL";

   private ViceAuthState() {
   }

   public static void registerNetworking() {
      PayloadTypeRegistry.playS2C().register(ViceAuthState.PajIdOpenUrlPayload.ID, ViceAuthState.PajIdOpenUrlPayload.CODEC);
      PayloadTypeRegistry.playC2S().register(ViceAuthState.PajIdCallbackPayload.ID, ViceAuthState.PajIdCallbackPayload.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(
         ViceAuthState.PajIdCallbackPayload.ID, (payload, context) -> INSTANCE.pajIdCallback(context.player(), payload)
      );
   }

   public void attachServer(MinecraftServer server) {
      this.server = server;
      this.load();
   }

   public void saveNow() {
      this.save();
   }

   public boolean enabled() {
      return this.enabled;
   }

   public boolean isAuthed(class_3222 p) {
      return !this.enabled || this.authedThisSession.contains(p.method_5667());
   }

   public void onJoin(class_3222 p) {
      if (this.enabled) {
         this.frozen
            .put(p.method_5667(), new ViceAuthState.FrozenPos(p.method_23317(), p.method_23318(), p.method_23321(), p.method_36454(), p.method_36455()));
         p.method_7353(class_2561.method_43470("§dVICE Auth is enabled on this offline server."), false);
         if (this.pajIdMode()) {
            p.method_7353(
               class_2561.method_43470(
                  "§7Login with pajID using §f/viceauth pajid link§7. Your browser will return to Minecraft automatically; no code needs to be copied. VICE stores only this world's Minecraft UUID ↔ UCID link."
               ),
               false
            );
         } else if (this.records.containsKey(p.method_5667())) {
            p.method_7353(class_2561.method_43470("§7Login with §f/viceauth login <password>§7."), false);
         } else {
            p.method_7353(class_2561.method_43470("§7Register with §f/viceauth register <password>§7."), false);
         }
      }
   }

   public void tick(MinecraftServer server) {
      if (this.enabled) {
         long now = System.currentTimeMillis();

         for (class_3222 p : server.method_3760().method_14571()) {
            if (!this.isAuthed(p)) {
               ViceAuthState.FrozenPos fp = this.frozen
                  .computeIfAbsent(
                     p.method_5667(),
                     u -> new ViceAuthState.FrozenPos(p.method_23317(), p.method_23318(), p.method_23321(), p.method_36454(), p.method_36455())
                  );

               try {
                  p.field_13987.method_14363(fp.x, fp.y, fp.z, fp.yaw, fp.pitch);
               } catch (Throwable var8) {
               }

               Long last = this.lastNag.get(p.method_5667());
               if (last == null || now - last > 10000L) {
                  p.method_7353(
                     class_2561.method_43470(
                        this.pajIdMode()
                           ? "§cVerification required: /viceauth pajid link"
                           : (
                              this.records.containsKey(p.method_5667())
                                 ? "§cLogin required: /viceauth login <password>"
                                 : "§cRegister required: /viceauth register <password>"
                           )
                     ),
                     false
                  );
                  this.lastNag.put(p.method_5667(), now);
               }
            }
         }
      }
   }

   public void onDisconnect(class_3222 p) {
      this.authedThisSession.remove(p.method_5667());
      this.pendingPajIdLinks.remove(p.method_5667());
      this.frozen.remove(p.method_5667());
      this.lastNag.remove(p.method_5667());
   }

   public void registerCommands(CommandDispatcher<class_2168> d) {
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247(
                                       "viceauth"
                                    )
                                    .then(
                                       class_2170.method_9247("status")
                                          .executes(
                                             c -> {
                                                msg(
                                                   (class_2168)c.getSource(),
                                                   "§bVICE Auth: §f"
                                                      + (this.enabled ? "enabled" : "disabled")
                                                      + " §7mode=§f"
                                                      + this.mode
                                                      + " §7registered users=§f"
                                                      + this.records.size()
                                                      + "\n§7pajID app: §fJhNuxA6XkPJdqKqTM2rATPdWeZ9UTdPH §7callback=§fhttp://127.0.0.1:53682/vice/oauth/callback\n§7pajID proves the UCID; VICE stores only a world/server-local Minecraft UUID ↔ UCID link."
                                                );
                                                return 1;
                                             }
                                          )
                                    ))
                                 .then(
                                    ((LiteralArgumentBuilder)class_2170.method_9247("enable").requires(ViceAuthState::admin))
                                       .executes(
                                          c -> {
                                             this.enabled = true;
                                             this.save();
                                             msg(
                                                (class_2168)c.getSource(),
                                                this.pajIdMode()
                                                   ? "§aVICE Auth enabled in pajID mode. New/unauthenticated players must /viceauth pajid link."
                                                   : "§aVICE Auth enabled. New/unauthenticated players must /viceauth login or register."
                                             );
                                             return 1;
                                          }
                                       )
                                 ))
                              .then(((LiteralArgumentBuilder)class_2170.method_9247("disable").requires(ViceAuthState::admin)).executes(c -> {
                                 this.enabled = false;
                                 this.authedThisSession.clear();
                                 this.frozen.clear();
                                 this.save();
                                 msg((class_2168)c.getSource(), "§eVICE Auth disabled.");
                                 return 1;
                              })))
                           .then(
                              ((LiteralArgumentBuilder)class_2170.method_9247("mode").requires(ViceAuthState::admin))
                                 .then(class_2170.method_9244("mode", StringArgumentType.word()).suggests((ctx, b) -> {
                                    b.suggest("local");
                                    b.suggest("pajid");
                                    return b.buildFuture();
                                 }).executes(c -> this.mode((class_2168)c.getSource(), StringArgumentType.getString(c, "mode"))))
                           ))
                        .then(
                           class_2170.method_9247("register")
                              .then(
                                 class_2170.method_9244("password", StringArgumentType.word())
                                    .executes(c -> this.register((class_2168)c.getSource(), StringArgumentType.getString(c, "password")))
                              )
                        ))
                     .then(
                        class_2170.method_9247("login")
                           .then(
                              class_2170.method_9244("password", StringArgumentType.word())
                                 .executes(c -> this.login((class_2168)c.getSource(), StringArgumentType.getString(c, "password")))
                           )
                     ))
                  .then(
                     ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247(
                                                "pajid"
                                             )
                                             .then(
                                                ((LiteralArgumentBuilder)class_2170.method_9247("enable").requires(ViceAuthState::admin))
                                                   .executes(c -> this.mode((class_2168)c.getSource(), "pajid"))
                                             ))
                                          .then(
                                             ((LiteralArgumentBuilder)class_2170.method_9247("disable").requires(ViceAuthState::admin))
                                                .executes(c -> this.mode((class_2168)c.getSource(), "local"))
                                          ))
                                       .then(
                                          class_2170.method_9247("app")
                                             .executes(
                                                c -> {
                                                   msg(
                                                      (class_2168)c.getSource(),
                                                      "§bpajID app for VICE: §fJhNuxA6XkPJdqKqTM2rATPdWeZ9UTdPH\n§7Registered callback must be exactly: §fhttp://127.0.0.1:53682/vice/oauth/callback\n§7The callback listener runs only on this player's loopback interface."
                                                   );
                                                   return 1;
                                                }
                                             )
                                       ))
                                    .then(class_2170.method_9247("link").executes(c -> this.pajIdLink((class_2168)c.getSource()))))
                                 .then(
                                    class_2170.method_9247("complete")
                                       .then(
                                          ((RequiredArgumentBuilder)class_2170.method_9244("code", StringArgumentType.string())
                                                .executes(c -> this.pajIdComplete((class_2168)c.getSource(), StringArgumentType.getString(c, "code"), "")))
                                             .then(
                                                class_2170.method_9244("state", StringArgumentType.string())
                                                   .executes(
                                                      c -> this.pajIdComplete(
                                                         (class_2168)c.getSource(),
                                                         StringArgumentType.getString(c, "code"),
                                                         StringArgumentType.getString(c, "state")
                                                      )
                                                   )
                                             )
                                       )
                                 ))
                              .then(
                                 class_2170.method_9247("verify")
                                    .then(
                                       ((RequiredArgumentBuilder)class_2170.method_9244("code", StringArgumentType.string())
                                             .executes(c -> this.pajIdComplete((class_2168)c.getSource(), StringArgumentType.getString(c, "code"), "")))
                                          .then(
                                             class_2170.method_9244("state", StringArgumentType.string())
                                                .executes(
                                                   c -> this.pajIdComplete(
                                                      (class_2168)c.getSource(),
                                                      StringArgumentType.getString(c, "code"),
                                                      StringArgumentType.getString(c, "state")
                                                   )
                                                )
                                          )
                                    )
                              ))
                           .then(
                              ((LiteralArgumentBuilder)class_2170.method_9247("unlink").requires(ViceAuthState::admin))
                                 .then(
                                    class_2170.method_9244("player", StringArgumentType.word())
                                       .executes(c -> this.unlinkPlayer((class_2168)c.getSource(), StringArgumentType.getString(c, "player")))
                                 )
                           ))
                        .then(
                           ((LiteralArgumentBuilder)class_2170.method_9247("unlink-ucid").requires(ViceAuthState::admin))
                              .then(
                                 class_2170.method_9244("ucid", StringArgumentType.string())
                                    .executes(c -> this.unlinkUcid((class_2168)c.getSource(), StringArgumentType.getString(c, "ucid")))
                              )
                        )
                  ))
               .then(
                  class_2170.method_9247("logout")
                     .executes(
                        c -> {
                           class_3222 p = ((class_2168)c.getSource()).method_9207();
                           this.authedThisSession.remove(p.method_5667());
                           this.frozen
                              .put(
                                 p.method_5667(),
                                 new ViceAuthState.FrozenPos(p.method_23317(), p.method_23318(), p.method_23321(), p.method_36454(), p.method_36455())
                              );
                           msg((class_2168)c.getSource(), "§eLogged out of VICE Auth.");
                           return 1;
                        }
                     )
               ))
            .then(
               ((LiteralArgumentBuilder)class_2170.method_9247("reset").requires(ViceAuthState::admin))
                  .then(
                     class_2170.method_9244("player", StringArgumentType.word())
                        .executes(c -> this.reset((class_2168)c.getSource(), StringArgumentType.getString(c, "player")))
                  )
            )
      );
   }

   private int register(class_2168 source, String password) throws CommandSyntaxException {
      class_3222 p = source.method_9207();
      if (!this.enabled) {
         msg(source, "§eVICE Auth is currently disabled.");
         return 0;
      } else if (this.pajIdMode()) {
         msg(source, "§cLocal password registration is disabled because VICE Auth is in pajID mode. Use /viceauth pajid link.");
         return 0;
      } else if (this.records.containsKey(p.method_5667())) {
         msg(source, "§cYou already have a VICE Auth password. Use /viceauth login.");
         return 0;
      } else if (password.length() < 4) {
         msg(source, "§cPassword must be at least 4 characters.");
         return 0;
      } else {
         this.records.put(p.method_5667(), this.createRecord(p.method_5477().getString(), password));
         this.authedThisSession.add(p.method_5667());
         this.frozen.remove(p.method_5667());
         this.save();
         msg(source, "§aRegistered and logged in.");
         return 1;
      }
   }

   private int login(class_2168 source, String password) throws CommandSyntaxException {
      class_3222 p = source.method_9207();
      if (!this.enabled) {
         msg(source, "§eVICE Auth is currently disabled.");
         return 0;
      } else if (this.pajIdMode()) {
         msg(source, "§cLocal password login is disabled because VICE Auth is in pajID mode. Use /viceauth pajid link.");
         return 0;
      } else {
         ViceAuthState.AuthRecord r = this.records.get(p.method_5667());
         if (r == null) {
            msg(source, "§cNo VICE Auth password exists for this UUID. Use /viceauth register <password>.");
            return 0;
         } else if (!hash(password, r.salt).equals(r.hash)) {
            msg(source, "§cWrong VICE Auth password.");
            return 0;
         } else {
            r.lastName = p.method_5477().getString();
            r.lastLogin = System.currentTimeMillis();
            this.authedThisSession.add(p.method_5667());
            this.frozen.remove(p.method_5667());
            this.save();
            msg(source, "§aLogged in.");
            return 1;
         }
      }
   }

   private int reset(class_2168 source, String playerOrUuid) {
      UUID uuid = null;

      try {
         uuid = UUID.fromString(playerOrUuid);
      } catch (Exception var5) {
      }

      if (uuid == null && this.server != null) {
         class_3222 p = this.server.method_3760().method_14566(playerOrUuid);
         if (p != null) {
            uuid = p.method_5667();
         }
      }

      if (uuid == null) {
         msg(source, "§cUnknown player. Use an online name or UUID.");
         return 0;
      } else {
         this.records.remove(uuid);
         this.authedThisSession.remove(uuid);
         this.save();
         msg(source, "§aVICE Auth password reset for §f" + uuid);
         return 1;
      }
   }

   private int unlinkPlayer(class_2168 source, String playerOrUuid) {
      UUID uuid = this.resolveOnlineUuid(playerOrUuid);
      if (uuid == null) {
         msg(source, "§cUnknown player. Use an online name or UUID.");
         return 0;
      } else {
         ViceAuthState.AuthRecord removed = this.records.remove(uuid);
         this.authedThisSession.remove(uuid);
         this.pendingPajIdLinks.remove(uuid);
         this.save();
         if (removed == null) {
            msg(source, "§eNo VICE Auth registration existed for §f" + uuid + "§e.");
            return 0;
         } else {
            msg(source, "§aUnlinked VICE Auth registration for §f" + uuid + "§a. That player must authenticate with pajID again next time.");
            return 1;
         }
      }
   }

   private int unlinkUcid(class_2168 source, String ucid) {
      String normalized = normalizePajId(ucid);
      if (normalized.isBlank()) {
         msg(source, "§cProvide a UCID to unlink.");
         return 0;
      }

      UUID found = null;

      for (Entry<UUID, ViceAuthState.AuthRecord> e : this.records.entrySet()) {
         ViceAuthState.AuthRecord r = e.getValue();
         if ("pajid".equalsIgnoreCase(r.provider) && (normalized.equals(normalizePajId(r.ucid)) || normalized.equals(normalizePajId(r.externalSubject)))) {
            found = e.getKey();
            break;
         }
      }

      if (found == null) {
         msg(source, "§eNo local VICE Auth registration uses UCID §f" + ucid + "§e in this world.");
         return 0;
      } else {
         this.records.remove(found);
         this.authedThisSession.remove(found);
         this.pendingPajIdLinks.remove(found);
         this.save();
         msg(source, "§aUnlinked UCID §f" + ucid + "§a from Minecraft UUID §f" + found + "§a in this world.");
         return 1;
      }
   }

   private int mode(class_2168 source, String requested) {
      String normalized = requested == null ? "" : requested.trim().toUpperCase(Locale.ROOT);
      if (!normalized.equals("LOCAL") && !normalized.equals("PAJID")) {
         msg(source, "§cUnknown VICE Auth mode. Use §flocal §cor §fpajid§c.");
         return 0;
      } else {
         this.mode = normalized;
         this.save();
         msg(
            source,
            "§aVICE Auth mode set to §f"
               + this.mode
               + (this.pajIdMode() ? "§a. Players use §f/viceauth pajid link§a and the browser returns to the client automatically." : "")
         );
         return 1;
      }
   }

   private int pajIdLink(class_2168 source) throws CommandSyntaxException {
      class_3222 p = source.method_9207();
      if (!this.enabled) {
         msg(source, "§eVICE Auth is currently disabled.");
         return 0;
      } else if (!this.pajIdMode()) {
         msg(source, "§eVICE Auth is in local mode. Ask an admin to run /viceauth mode pajid.");
         return 0;
      } else {
         String verifier = this.randomBase64Url(32);
         String state = this.randomBase64Url(24);
         String challenge = sha256Base64Url(verifier);
         this.pendingPajIdLinks.put(p.method_5667(), new ViceAuthState.PajIdPendingLink(verifier, state, System.currentTimeMillis()));
         String url = "https://id.pajic.it/api/id/authorize?client_id="
            + enc("JhNuxA6XkPJdqKqTM2rATPdWeZ9UTdPH")
            + "&redirect_uri="
            + enc("http://127.0.0.1:53682/vice/oauth/callback")
            + "&response_type=code&scope="
            + enc("openid profile")
            + "&state="
            + enc(state)
            + "&code_challenge="
            + enc(challenge)
            + "&code_challenge_method=S256";
         ViceAuthState.AuthRecord existing = this.records.get(p.method_5667());
         String action = existing != null && "pajid".equalsIgnoreCase(existing.provider) ? "login" : "register this player";
         if (!sendPajIdOpenUrl(p, url, state)) {
            this.pendingPajIdLinks.remove(p.method_5667());
            return 0;
         } else {
            msg(
               source,
               "§aOpening pajID in your browser to "
                  + action
                  + ". After consent, the browser will return to Minecraft automatically.\n§7This request expires in 10 minutes. The resulting UCID link is stored only in this VICE world/server."
            );
            return 1;
         }
      }
   }

   private int pajIdComplete(class_2168 source, String code, String state) throws CommandSyntaxException {
      class_3222 p = source.method_9207();
      return this.beginPajIdCompletion(p, code, state, "http://127.0.0.1:53682/vice/oauth/callback", "");
   }

   private void pajIdCallback(class_3222 player, ViceAuthState.PajIdCallbackPayload payload) {
      this.beginPajIdCompletion(player, payload.code(), payload.state(), payload.redirectUri(), payload.error());
   }

   private int beginPajIdCompletion(class_3222 p, String code, String state, String redirectUri, String providerError) {
      if (!this.enabled) {
         p.method_7353(class_2561.method_43470("§eVICE Auth is currently disabled."), false);
         return 0;
      }

      if (!this.pajIdMode()) {
         p.method_7353(class_2561.method_43470("§eVICE Auth is in local mode. Ask an admin to run /viceauth mode pajid."), false);
         return 0;
      }

      if (!tooLong(code, 2048) && !tooLong(state, 256) && !tooLong(redirectUri, 256) && !tooLong(providerError, 256)) {
         ViceAuthState.PajIdPendingLink pending = this.pendingPajIdLinks.get(p.method_5667());
         if (pending == null || System.currentTimeMillis() - pending.createdAt > Duration.ofMinutes(10L).toMillis()) {
            this.pendingPajIdLinks.remove(p.method_5667());
            p.method_7353(class_2561.method_43470("§cNo active pajID link request exists or it expired. Run /viceauth pajid link again."), false);
            return 0;
         } else if (state == null || state.isBlank() || !constantTimeEquals(state, pending.state)) {
            p.method_7353(class_2561.method_43470("§cPajID state mismatch. The callback was rejected; run /viceauth pajid link again."), false);
            return 0;
         } else if (!"http://127.0.0.1:53682/vice/oauth/callback".equals(redirectUri)) {
            p.method_7353(class_2561.method_43470("§cPajID callback used an unexpected redirect URI and was rejected."), false);
            return 0;
         } else {
            this.pendingPajIdLinks.remove(p.method_5667());
            if (providerError != null && !providerError.isBlank()) {
               p.method_7353(
                  class_2561.method_43470(
                     "§cPajID authorization was denied or failed: §f" + safeError(providerError) + "§c. Run /viceauth pajid link to try again."
                  ),
                  false
               );
               return 0;
            } else if (code != null && code.length() >= 4) {
               p.method_7353(class_2561.method_43470("§ePajID approved. Finishing secure sign-in…"), false);
               UUID playerUuid = p.method_5667();
               String playerName = p.method_5477().getString();
               CompletableFuture.runAsync(() -> this.exchangeAndApplyPajId(playerUuid, playerName, code, redirectUri, pending));
               return 1;
            } else {
               p.method_7353(class_2561.method_43470("§cPajID callback did not include a valid authorization code. Run /viceauth pajid link again."), false);
               return 0;
            }
         }
      } else {
         p.method_7353(class_2561.method_43470("§cPajID callback contained oversized data and was rejected."), false);
         return 0;
      }
   }

   private void exchangeAndApplyPajId(UUID playerUuid, String playerName, String code, String redirectUri, ViceAuthState.PajIdPendingLink pending) {
      try {
         String tokenBody = "grant_type=authorization_code&code="
            + enc(code)
            + "&client_id="
            + enc("JhNuxA6XkPJdqKqTM2rATPdWeZ9UTdPH")
            + "&redirect_uri="
            + enc(redirectUri)
            + "&code_verifier="
            + enc(pending.codeVerifier);
         HttpRequest tokenReq = HttpRequest.newBuilder(URI.create("https://id.pajic.it/api/id/token"))
            .timeout(Duration.ofSeconds(10L))
            .header("content-type", "application/x-www-form-urlencoded")
            .header("accept", "application/json")
            .POST(BodyPublishers.ofString(tokenBody, StandardCharsets.UTF_8))
            .build();
         HttpResponse<String> tokenRes = this.http.send(tokenReq, BodyHandlers.ofString(StandardCharsets.UTF_8));
         if (tokenRes.statusCode() < 200 || tokenRes.statusCode() >= 300) {
            this.finishPajIdFailure(playerUuid, "PajID token exchange failed (HTTP " + tokenRes.statusCode() + "). Run /viceauth pajid link to try again.");
            return;
         }

         JsonObject tokenJson = JsonParser.parseString(tokenRes.body()).getAsJsonObject();
         String accessToken = first(tokenJson, "access_token");
         if (accessToken.isBlank()) {
            this.finishPajIdFailure(playerUuid, "PajID returned no access token. Run /viceauth pajid link to try again.");
            return;
         }

         HttpRequest userReq = HttpRequest.newBuilder(URI.create("https://id.pajic.it/api/id/userinfo"))
            .timeout(Duration.ofSeconds(10L))
            .header("accept", "application/json")
            .header("authorization", "Bearer " + accessToken)
            .GET()
            .build();
         HttpResponse<String> userRes = this.http.send(userReq, BodyHandlers.ofString(StandardCharsets.UTF_8));
         if (userRes.statusCode() < 200 || userRes.statusCode() >= 300) {
            this.finishPajIdFailure(playerUuid, "PajID user lookup failed (HTTP " + userRes.statusCode() + "). Run /viceauth pajid link to try again.");
            return;
         }

         JsonObject json = JsonParser.parseString(userRes.body()).getAsJsonObject();
         String subject = first(json, "sub");
         String ucid = first(json, "ucid");
         if (subject.isBlank()) {
            this.finishPajIdFailure(playerUuid, "PajID returned no OIDC subject/UCID; sign-in was refused.");
            return;
         }

         ViceAuthState.PajIdIdentity identity = new ViceAuthState.PajIdIdentity(
            subject, ucid, first(json, "display_name", "legal_name", "name", "email"), first(json, "verification_tier"), first(json, "identity_status")
         );
         if (this.server != null) {
            this.server.execute(() -> this.applyPajIdIdentity(playerUuid, playerName, identity));
         }
      } catch (Exception e) {
         this.finishPajIdFailure(playerUuid, "PajID verification failed: " + e.getClass().getSimpleName() + ". Run /viceauth pajid link to try again.");
      }
   }

   private void applyPajIdIdentity(UUID playerUuid, String playerName, ViceAuthState.PajIdIdentity identity) {
      UUID linked = this.findLinkedUuidByPajId(identity.subject, identity.ucid);
      class_3222 online = this.server == null ? null : this.server.method_3760().method_14602(playerUuid);
      if (linked != null && !linked.equals(playerUuid)) {
         if (online != null) {
            online.method_7353(
               class_2561.method_43470(
                  "§cThat pajID UCID is already linked to another Minecraft UUID in this world. Ask a server admin to reset the old link if it is yours."
               ),
               false
            );
         }
      } else {
         ViceAuthState.AuthRecord r = this.records.computeIfAbsent(playerUuid, u -> new ViceAuthState.AuthRecord());
         if ("pajid".equalsIgnoreCase(r.provider) && hasExistingPajIdLink(r) && !matchesExistingPajIdLink(r, identity.subject, identity.ucid)) {
            if (online != null) {
               online.method_7353(
                  class_2561.method_43470(
                     "§cThis Minecraft UUID is registered to a different pajID UCID. Ask an admin to unlink " + playerName + " before relinking."
                  ),
                  false
               );
            }
         } else {
            r.provider = "pajid";
            r.externalSubject = identity.subject;
            r.ucid = identity.ucid.isBlank() ? identity.subject : identity.ucid;
            r.externalDisplayName = identity.displayName;
            r.verificationTier = identity.verificationTier;
            r.identityStatus = identity.identityStatus;
            r.worldLocal = true;
            r.linkedWorldId = this.worldId();
            r.lastName = playerName;
            r.created = r.created == 0L ? System.currentTimeMillis() : r.created;
            r.lastLogin = System.currentTimeMillis();
            r.verifiedAt = r.lastLogin;
            r.hash = "";
            r.salt = "";
            this.authedThisSession.add(playerUuid);
            this.frozen.remove(playerUuid);
            this.save();
            if (online != null) {
               String display = r.externalDisplayName != null && !r.externalDisplayName.isBlank() ? r.externalDisplayName : r.ucid;
               online.method_7353(
                  class_2561.method_43470("§aVerified with pajID as §f" + display + "§a. UCID §f" + r.ucid + "§a is linked only in this VICE world/server."),
                  false
               );
            }
         }
      }
   }

   private void finishPajIdFailure(UUID playerUuid, String message) {
      if (this.server != null) {
         this.server.execute(() -> {
            class_3222 online = this.server.method_3760().method_14602(playerUuid);
            if (online != null) {
               online.method_7353(class_2561.method_43470("§c" + message), false);
            }
         });
      }
   }

   private ViceAuthState.AuthRecord createRecord(String name, String password) {
      byte[] saltBytes = new byte[16];
      this.random.nextBytes(saltBytes);
      String salt = Base64.getEncoder().encodeToString(saltBytes);
      ViceAuthState.AuthRecord r = new ViceAuthState.AuthRecord();
      r.salt = salt;
      r.hash = hash(password, salt);
      r.lastName = name;
      r.created = System.currentTimeMillis();
      r.lastLogin = r.created;
      return r;
   }

   private static String hash(String password, String salt) {
      try {
         MessageDigest md = MessageDigest.getInstance("SHA-256");
         byte[] bytes = md.digest((salt + ":" + password).getBytes(StandardCharsets.UTF_8));
         return Base64.getEncoder().encodeToString(bytes);
      } catch (Exception e) {
         throw new IllegalStateException(e);
      }
   }

   private void load() {
      this.records.clear();
      this.authedThisSession.clear();
      this.pendingPajIdLinks.clear();
      this.frozen.clear();
      this.enabled = false;
      this.mode = "LOCAL";
      if (this.server != null) {
         ViceAuthState.SaveData data = ViceAtomicStorage.readJson(this.file(), ViceAuthState.SaveData.class, null, "VICE Auth");
         if (data != null) {
            this.enabled = data.enabled;
            this.mode = data.mode != null && !data.mode.isBlank() ? data.mode.toUpperCase(Locale.ROOT) : "LOCAL";
            if (data.records != null) {
               data.records.forEach((k, v) -> {
                  try {
                     if (v.provider == null || v.provider.isBlank()) {
                        v.provider = v.externalSubject != null && !v.externalSubject.isBlank() ? "pajid" : "local";
                     }

                     if ("pajid".equalsIgnoreCase(v.provider)) {
                        if (v.ucid == null || v.ucid.isBlank()) {
                           v.ucid = v.externalSubject == null ? "" : v.externalSubject;
                        }

                        v.worldLocal = true;
                        if (v.linkedWorldId == null || v.linkedWorldId.isBlank()) {
                           v.linkedWorldId = this.worldId();
                        }
                     }

                     this.records.put(UUID.fromString(k), v);
                  } catch (Exception var4) {
                  }
               });
            }
         }
      }
   }

   private void save() {
      if (this.server != null) {
         ViceAuthState.SaveData d = new ViceAuthState.SaveData();
         d.enabled = this.enabled;
         d.mode = this.mode;
         d.schemaVersion = 2;
         this.records.forEach((k, v) -> d.records.put(k.toString(), v));
         ViceAtomicStorage.writeJson(this.file(), d, "VICE Auth");
         this.hardenAuthFilePermissions();
      }
   }

   private Path file() {
      return ViceWorldStorage.file(this.server, "vice-auth", "auth.json");
   }

   private boolean pajIdMode() {
      return "PAJID".equalsIgnoreCase(this.mode);
   }

   private static boolean admin(class_2168 source) {
      return class_2170.method_71774(class_2170.field_31839).method_75032(source);
   }

   private static void msg(class_2168 source, String text) {
      source.method_9226(() -> class_2561.method_43470(text), false);
   }

   private static String first(JsonObject json, String... keys) {
      if (json != null && keys != null) {
         for (String key : keys) {
            try {
               if (json.has(key) && !json.get(key).isJsonNull()) {
                  return json.get(key).getAsString();
               }
            } catch (Exception var7) {
            }
         }

         return "";
      } else {
         return "";
      }
   }

   private UUID findLinkedUuidByPajId(String subject, String ucid) {
      String normalizedSubject = normalizePajId(subject);
      String normalizedUcid = normalizePajId(ucid);

      for (Entry<UUID, ViceAuthState.AuthRecord> e : this.records.entrySet()) {
         ViceAuthState.AuthRecord r = e.getValue();
         if ("pajid".equalsIgnoreCase(r.provider)) {
            if (!normalizedSubject.isBlank() && normalizedSubject.equals(normalizePajId(r.externalSubject))) {
               return e.getKey();
            }

            if (!normalizedUcid.isBlank() && normalizedUcid.equals(normalizePajId(r.ucid))) {
               return e.getKey();
            }
         }
      }

      return null;
   }

   private UUID resolveOnlineUuid(String playerOrUuid) {
      try {
         return UUID.fromString(playerOrUuid);
      } catch (Exception var3) {
         if (this.server == null) {
            return null;
         }

         class_3222 p = this.server.method_3760().method_14566(playerOrUuid);
         return p == null ? null : p.method_5667();
      }
   }

   private static boolean hasExistingPajIdLink(ViceAuthState.AuthRecord r) {
      return r != null && (!normalizePajId(r.ucid).isBlank() || !normalizePajId(r.externalSubject).isBlank());
   }

   private static boolean matchesExistingPajIdLink(ViceAuthState.AuthRecord r, String subject, String ucid) {
      String existingSubject = normalizePajId(r.externalSubject);
      String existingUcid = normalizePajId(r.ucid);
      String newSubject = normalizePajId(subject);
      String newUcid = normalizePajId(ucid);
      return !existingSubject.isBlank() && existingSubject.equals(newSubject) || !existingUcid.isBlank() && existingUcid.equals(newUcid);
   }

   private void hardenAuthFilePermissions() {
      try {
         Files.setPosixFilePermissions(this.file(), EnumSet.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE));
      } catch (Exception var2) {
      }
   }

   private String worldId() {
      try {
         return this.server == null ? "" : this.server.method_27728().method_150();
      } catch (Exception ignored) {
         return "";
      }
   }

   private String randomBase64Url(int bytes) {
      byte[] b = new byte[bytes];
      this.random.nextBytes(b);
      return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
   }

   private static String sha256Base64Url(String value) {
      try {
         MessageDigest md = MessageDigest.getInstance("SHA-256");
         return Base64.getUrlEncoder().withoutPadding().encodeToString(md.digest(value.getBytes(StandardCharsets.UTF_8)));
      } catch (Exception e) {
         throw new IllegalStateException(e);
      }
   }

   private static String enc(String value) {
      return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
   }

   private static String normalizePajId(String value) {
      return value == null ? "" : value.replace(" ", "").trim().toUpperCase(Locale.ROOT);
   }

   private static boolean constantTimeEquals(String left, String right) {
      return left != null && right != null && MessageDigest.isEqual(left.getBytes(StandardCharsets.UTF_8), right.getBytes(StandardCharsets.UTF_8));
   }

   private static String safeError(String value) {
      String cleaned = value == null ? "authorization_error" : value.replaceAll("[^A-Za-z0-9_.-]", "_");
      return cleaned.length() > 80 ? cleaned.substring(0, 80) : cleaned;
   }

   private static boolean tooLong(String value, int maximum) {
      return value != null && value.length() > maximum;
   }

   private static boolean sendPajIdOpenUrl(class_3222 player, String url, String state) {
      try {
         if (!ServerPlayNetworking.canSend(player, ViceAuthState.PajIdOpenUrlPayload.ID)) {
            player.method_7353(
               class_2561.method_43470(
                  "§cThe installed VICE client does not support automatic pajID callbacks. Install this same VICE version on the client and server, then try again."
               ),
               false
            );
            return false;
         } else {
            ServerPlayNetworking.send(player, new ViceAuthState.PajIdOpenUrlPayload(url, state));
            return true;
         }
      } catch (Throwable t) {
         player.method_7353(
            class_2561.method_43470("§eCould not open pajID automatically. Make sure the VICE client mod is installed, then run /viceauth pajid link again."),
            false
         );
         return false;
      }
   }

   private static class AuthRecord {
      String salt;
      String hash;
      String lastName;
      String provider = "local";
      String externalSubject = "";
      String ucid = "";
      String externalDisplayName = "";
      String verificationTier = "";
      String identityStatus = "";
      String linkedWorldId = "";
      boolean worldLocal;
      long created;
      long lastLogin;
      long verifiedAt;
   }

   private record FrozenPos(double x, double y, double z, float yaw, float pitch) {
   }

   public record PajIdCallbackPayload(String code, String state, String redirectUri, String error) implements class_8710 {
      public static final class_9154<ViceAuthState.PajIdCallbackPayload> ID = new class_9154(ViceAuthState.PAJID_CALLBACK_PACKET_ID);
      public static final class_9139<class_2540, ViceAuthState.PajIdCallbackPayload> CODEC = class_8710.method_56484((payload, buf) -> {
         buf.method_10814(payload.code);
         buf.method_10814(payload.state);
         buf.method_10814(payload.redirectUri);
         buf.method_10814(payload.error);
      }, buf -> new ViceAuthState.PajIdCallbackPayload(buf.method_19772(), buf.method_19772(), buf.method_19772(), buf.method_19772()));

      public class_9154<? extends class_8710> method_56479() {
         return ID;
      }
   }

   private record PajIdIdentity(String subject, String ucid, String displayName, String verificationTier, String identityStatus) {
   }

   public record PajIdOpenUrlPayload(String url, String state) implements class_8710 {
      public static final class_9154<ViceAuthState.PajIdOpenUrlPayload> ID = new class_9154(ViceAuthState.PAJID_OPEN_URL_PACKET_ID);
      public static final class_9139<class_2540, ViceAuthState.PajIdOpenUrlPayload> CODEC = class_8710.method_56484((payload, buf) -> {
         buf.method_10814(payload.url);
         buf.method_10814(payload.state);
      }, buf -> new ViceAuthState.PajIdOpenUrlPayload(buf.method_19772(), buf.method_19772()));

      public class_9154<? extends class_8710> method_56479() {
         return ID;
      }
   }

   private record PajIdPendingLink(String codeVerifier, String state, long createdAt) {
   }

   private static class SaveData {
      int schemaVersion = 2;
      boolean enabled;
      String mode = "LOCAL";
      Map<String, ViceAuthState.AuthRecord> records = new HashMap<>();
   }
}
