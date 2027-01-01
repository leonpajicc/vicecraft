package com.leon.vicemobile.client;

import com.leon.vicemobile.audio.ViceAudioCapabilities;
import com.leon.vicemobile.data.MobileState;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.stream.Stream;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineEvent.Type;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.class_2561;
import net.minecraft.class_310;

public final class ViceMusicClient implements ClientModInitializer {
   public static final ViceMusicClient.ViceLocalMusicPlayer PLAYER = new ViceMusicClient.ViceLocalMusicPlayer();

   public void onInitializeClient() {
      PLAYER.ensureFolders();
      ClientCommandRegistrationCallback.EVENT.register((ClientCommandRegistrationCallback)(dispatcher, registryAccess) -> register(dispatcher));
   }

   private static void register(CommandDispatcher<FabricClientCommandSource> d) {
      d.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)ClientCommandManager.literal(
                                                         "music"
                                                      )
                                                      .executes(c -> {
                                                         usage((FabricClientCommandSource)c.getSource());
                                                         return 1;
                                                      }))
                                                   .then(ClientCommandManager.literal("folders").executes(c -> {
                                                      PLAYER.ensureFolders();
                                                      msg((FabricClientCommandSource)c.getSource(), PLAYER.folderHelp());
                                                      return 1;
                                                   })))
                                                .then(ClientCommandManager.literal("scan").executes(c -> {
                                                   int n = PLAYER.scan();
                                                   msg(
                                                      (FabricClientCommandSource)c.getSource(),
                                                      "§aVICE Music scanned §f" + n + "§a tracks from §f" + PLAYER.root()
                                                   );
                                                   return 1;
                                                })))
                                             .then(((LiteralArgumentBuilder)((LiteralArgumentBuilder)ClientCommandManager.literal("cache").executes(c -> {
                                                msg((FabricClientCommandSource)c.getSource(), PLAYER.cacheStatus());
                                                return 1;
                                             })).then(ClientCommandManager.literal("status").executes(c -> {
                                                msg((FabricClientCommandSource)c.getSource(), PLAYER.cacheStatus());
                                                return 1;
                                             }))).then(ClientCommandManager.literal("rebuild").executes(c -> {
                                                msg((FabricClientCommandSource)c.getSource(), PLAYER.rebuildCache());
                                                return 1;
                                             }))))
                                          .then(ClientCommandManager.literal("formats").executes(c -> {
                                             msg((FabricClientCommandSource)c.getSource(), PLAYER.formatsText());
                                             return 1;
                                          })))
                                       .then(ClientCommandManager.literal("library").executes(c -> {
                                          PLAYER.scan();
                                          msg((FabricClientCommandSource)c.getSource(), PLAYER.libraryText());
                                          return 1;
                                       })))
                                    .then(
                                       ClientCommandManager.literal("play")
                                          .then(ClientCommandManager.argument("track", StringArgumentType.greedyString()).suggests((ctx, b) -> {
                                             for (String id : PLAYER.trackIds()) {
                                                b.suggest(id);
                                             }

                                             return b.buildFuture();
                                          }).executes(c -> {
                                             msg((FabricClientCommandSource)c.getSource(), PLAYER.play(StringArgumentType.getString(c, "track"), false));
                                             return 1;
                                          }))
                                    ))
                                 .then(ClientCommandManager.literal("shuffle").executes(c -> {
                                    msg((FabricClientCommandSource)c.getSource(), PLAYER.shuffle());
                                    return 1;
                                 })))
                              .then(ClientCommandManager.literal("stop").executes(c -> {
                                 msg((FabricClientCommandSource)c.getSource(), PLAYER.stop());
                                 return 1;
                              })))
                           .then(ClientCommandManager.literal("nowplaying").executes(c -> {
                              msg((FabricClientCommandSource)c.getSource(), PLAYER.nowPlaying());
                              return 1;
                           })))
                        .then(
                           ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)ClientCommandManager.literal(
                                                   "quality"
                                                )
                                                .executes(c -> {
                                                   msg((FabricClientCommandSource)c.getSource(), "§bVICE Music quality: §f" + PLAYER.qualityMode());
                                                   return 1;
                                                }))
                                             .then(ClientCommandManager.literal("auto").executes(c -> {
                                                PLAYER.setQualityMode("auto");
                                                msg((FabricClientCommandSource)c.getSource(), "§aMusic quality set to auto.");
                                                return 1;
                                             })))
                                          .then(ClientCommandManager.literal("low").executes(c -> {
                                             PLAYER.setQualityMode("low");
                                             msg((FabricClientCommandSource)c.getSource(), "§aMusic quality forced to low/potato mode.");
                                             return 1;
                                          })))
                                       .then(ClientCommandManager.literal("potato").executes(c -> {
                                          PLAYER.setQualityMode("potato");
                                          msg((FabricClientCommandSource)c.getSource(), "§aMusic quality forced to meme-worthy potato mode.");
                                          return 1;
                                       })))
                                    .then(ClientCommandManager.literal("normal").executes(c -> {
                                       PLAYER.setQualityMode("normal");
                                       msg((FabricClientCommandSource)c.getSource(), "§aMusic quality forced to normal.");
                                       return 1;
                                    })))
                                 .then(ClientCommandManager.literal("high").executes(c -> {
                                    PLAYER.setQualityMode("high");
                                    msg((FabricClientCommandSource)c.getSource(), "§aMusic quality forced to high.");
                                    return 1;
                                 })))
                              .then(ClientCommandManager.literal("lossless").executes(c -> {
                                 PLAYER.setQualityMode("lossless");
                                 msg((FabricClientCommandSource)c.getSource(), "§aMusic quality forced to lossless when network allows.");
                                 return 1;
                              }))
                        ))
                     .then(ClientCommandManager.literal("status").executes(c -> {
                        msg((FabricClientCommandSource)c.getSource(), PLAYER.statusText());
                        return 1;
                     })))
                  .then(ClientCommandManager.literal("ads").executes(c -> {
                     PLAYER.scan();
                     msg((FabricClientCommandSource)c.getSource(), PLAYER.categoryText("ads"));
                     return 1;
                  })))
               .then(ClientCommandManager.literal("news").executes(c -> {
                  PLAYER.scan();
                  msg((FabricClientCommandSource)c.getSource(), PLAYER.categoryText("news"));
                  return 1;
               })))
            .then(ClientCommandManager.literal("radio").executes(c -> {
               PLAYER.scan();
               msg((FabricClientCommandSource)c.getSource(), PLAYER.radioPreview());
               return 1;
            }))
      );
   }

   private static void usage(FabricClientCommandSource s) {
      msg(
         s,
         "§bVICE Music Streaming§7 (client local)\n§7Folders: §f"
            + PLAYER.root()
            + "\n§7Use: §f/music scan§7, §f/music cache rebuild§7, §f/music library§7, §f/music play <track>§7, §f/music shuffle§7, §f/music stop§7, §f/music formats\n§7Subfolders: §fmusic§7, §fads§7, §fnews§7, §fpodcasts§7, §fjingles§7, §foffline§7, §fcache"
      );
   }

   private static void msg(FabricClientCommandSource s, String text) {
      s.sendFeedback(class_2561.method_43470(text));
   }

   public record NetworkDecision(boolean allowed, String reason, String network, int signal, String networkQuality, String quality, String simNumber) {
   }

   public record Track(String id, String title, String category, Path path, String extension) {
   }

   public static final class ViceLocalMusicPlayer {
      private final Random random = new Random();
      private final Map<String, ViceMusicClient.Track> tracks = new HashMap<>();
      private final List<String> shuffleHistory = new ArrayList<>();
      private Clip clip;
      private ViceMusicClient.Track current;
      private boolean shuffle;
      private String qualityMode = "auto";

      public Path root() {
         return class_310.method_1551().field_1697.toPath().resolve("vice").resolve("streaming");
      }

      public String qualityMode() {
         return this.qualityMode;
      }

      public void setQualityMode(String mode) {
         this.qualityMode = mode == null ? "auto" : mode.toLowerCase(Locale.ROOT);
      }

      public List<String> trackIds() {
         this.scan();
         return this.tracks.keySet().stream().sorted().toList();
      }

      public void ensureFolders() {
         try {
            Files.createDirectories(this.root().resolve("music"));
            Files.createDirectories(this.root().resolve("ads"));
            Files.createDirectories(this.root().resolve("news"));
            Files.createDirectories(this.root().resolve("podcasts"));
            Files.createDirectories(this.root().resolve("jingles"));
            Files.createDirectories(this.root().resolve("radio"));
            Files.createDirectories(this.root().resolve("offline"));
            Files.createDirectories(this.root().resolve("cache"));
         } catch (IOException var2) {
         }
      }

      public int scan() {
         this.ensureFolders();
         this.tracks.clear();
         Set<String> extensions = Set.of("wav", "aiff", "aif", "au", "mp3", "flac", "ogg", "m4a", "aac");

         try (Stream<Path> s = Files.walk(this.root(), 5)) {
            s.filter(x$0 -> Files.isRegularFile(x$0)).forEach(p -> {
               String ext = this.ext(p.getFileName().toString());
               if (extensions.contains(ext)) {
                  String category = this.category(p);
                  if (!"cache".equals(category)) {
                     String base = this.stripExtension(p.getFileName().toString());
                     String id = this.slug(category + "_" + base);
                     String title = this.pretty(base);
                     this.tracks.put(id, new ViceMusicClient.Track(id, title, category, p, ext));
                  }
               }
            });
         } catch (IOException var7) {
         }

         return this.tracks.size();
      }

      public String folderHelp() {
         this.ensureFolders();
         return "§bVICE Streaming folders created:\n§7Music: §f"
            + this.root().resolve("music")
            + "\n§7Ads: §f"
            + this.root().resolve("ads")
            + " §8(optional ad-supported tiers)\n§7News: §f"
            + this.root().resolve("news")
            + " §8(future radio/news feature)\n§7Podcasts: §f"
            + this.root().resolve("podcasts")
            + "\n§7Jingles: §f"
            + this.root().resolve("jingles")
            + " §8(radio station IDs)\n§7Offline: §f"
            + this.root().resolve("offline")
            + " §8(downloaded/cached tracks)\n§7Cache: §f"
            + this.root().resolve("cache")
            + " §8(generated metadata/quality cache later)";
      }

      public String libraryText() {
         if (this.tracks.isEmpty()) {
            this.scan();
         }

         if (this.tracks.isEmpty()) {
            return "§eNo local streaming tracks found. Put audio files in §f" + this.root().resolve("music") + "§e and run §f/music scan§e.";
         }

         StringBuilder sb = new StringBuilder("§bVICE Music Library §7(").append(this.tracks.size()).append(" tracks)\n");
         this.tracks
            .values()
            .stream()
            .sorted(Comparator.comparing(t -> t.category + t.title))
            .limit(60L)
            .forEach(
               t -> sb.append("§8- §f")
                  .append(t.id)
                  .append(" §7— ")
                  .append(t.title)
                  .append(" §8[")
                  .append(t.category)
                  .append(", .")
                  .append(t.extension)
                  .append("]\n")
            );
         if (this.tracks.size() > 60) {
            sb.append("§8... and ").append(this.tracks.size() - 60).append(" more.\n");
         }

         return sb.toString();
      }

      public String categoryText(String category) {
         if (this.tracks.isEmpty()) {
            this.scan();
         }

         List<ViceMusicClient.Track> list = this.tracks
            .values()
            .stream()
            .filter(tx -> tx.category.equals(category))
            .sorted(Comparator.comparing(tx -> tx.title))
            .toList();
         if (list.isEmpty()) {
            return "§eNo " + category + " files found in §f" + this.root().resolve(category);
         }

         StringBuilder sb = new StringBuilder("§bVICE ").append(this.pretty(category)).append(" Library\n");

         for (ViceMusicClient.Track t : list) {
            sb.append("§8- §f").append(t.id).append(" §7— ").append(t.title).append("\n");
         }

         return sb.toString();
      }

      public String play(String query, boolean fromShuffle) {
         if (this.tracks.isEmpty()) {
            this.scan();
         }

         ViceMusicClient.Track t = this.resolve(query);
         if (t == null) {
            return "§cTrack not found. Run §f/music library§c and use the shown track id.";
         }

         ViceMusicClient.NetworkDecision net = this.networkDecision();
         if (!net.allowed) {
            return "§cCannot stream music: §f" + net.reason + "\n§7Use downloaded/offline files later, or move to better coverage.";
         }

         try {
            this.stopClipOnly();
            Path playable = this.playableFile(t, net.quality);
            AudioInputStream input = AudioSystem.getAudioInputStream(playable.toFile());
            this.clip = AudioSystem.getClip();
            this.clip.open(input);
            this.current = t;
            if (this.shuffle || fromShuffle) {
               this.clip.addLineListener(e -> {
                  if (e.getType() == Type.STOP && this.clip != null && this.clip.getFramePosition() >= this.clip.getFrameLength()) {
                     this.playNextShuffleQuietly();
                  }
               });
            }

            this.clip.start();
            int mb = this.estimatedMb(t, net.quality);
            return "§aNow streaming: §f"
               + t.title
               + "\n§7Source: §f"
               + t.category
               + " §8."
               + t.extension
               + " → cached "
               + this.playbackFormatLabel(t, net.quality)
               + "\n§7Network: §f"
               + net.network
               + " §7signal §f"
               + net.signal
               + "% §8("
               + net.networkQuality
               + ")\n§7Selected quality: §f"
               + net.quality
               + " §8(estimated "
               + mb
               + " MB per track; server-side data billing can be integrated next)";
         } catch (Exception ex) {
            this.current = null;
            return "§cCould not play §f"
               + t.title
               + "§c: §7"
               + ex.getClass().getSimpleName()
               + ": "
               + this.nullToEmpty(ex.getMessage())
               + "\n§7"
               + ViceAudioCapabilities.unsupportedMessage(t.extension)
               + "\n§7Run §f/music formats§7 and §f/music cache rebuild§7 for local playback diagnostics.";
         }
      }

      public String shuffle() {
         if (this.tracks.isEmpty()) {
            this.scan();
         }

         if (this.tracks.values().stream().noneMatch(t -> "music".equals(t.category))) {
            return "§eNo music tracks found. Put files in §f" + this.root().resolve("music") + "§e.";
         }

         this.shuffle = true;
         return this.playNextShuffle(false);
      }

      public String stop() {
         this.shuffle = false;
         this.stopClipOnly();
         this.current = null;
         return "§aVICE Music stopped.";
      }

      private void stopClipOnly() {
         try {
            if (this.clip != null) {
               this.clip.stop();
               this.clip.close();
            }
         } catch (Exception var2) {
         }

         this.clip = null;
      }

      public String nowPlaying() {
         if (this.current != null && this.clip != null && this.clip.isOpen()) {
            ViceMusicClient.NetworkDecision net = this.networkDecision();
            return "§bNow playing: §f"
               + this.current.title
               + "\n§7Track id: §f"
               + this.current.id
               + "\n§7Quality: §f"
               + net.quality
               + " §7Network: §f"
               + net.network
               + " "
               + net.signal
               + "%\n§7Shuffle: §f"
               + (this.shuffle ? "on" : "off");
         } else {
            return "§eNo VICE Music track is currently playing.";
         }
      }

      public String statusText() {
         ViceMusicClient.NetworkDecision net = this.networkDecision();
         return "§bVICE Music Streaming Status\n§7Folder: §f"
            + this.root()
            + "\n§7Tracks: §f"
            + this.scan()
            + "\n§7Network: §f"
            + net.network
            + " §7signal §f"
            + net.signal
            + "% §8("
            + net.networkQuality
            + ")\n§7Playback allowed: §f"
            + net.allowed
            + (net.allowed ? "" : " §8" + net.reason)
            + "\n§7Quality mode: §f"
            + this.qualityMode
            + " §7selected: §f"
            + net.quality
            + "\n§7Now playing: §f"
            + (this.current == null ? "nothing" : this.current.title);
      }

      public String radioPreview() {
         return "§bVICE Radio folders are ready.\n§7Use §fvice/streaming/news§7 for future news segments, §fads§7 for ad-supported tiers, and §fjingles§7 for station IDs.\n§7Current commands: §f/music shuffle§7 for music-only shuffle and §f/music ads§7 / §f/music news§7 to inspect those libraries.";
      }

      private String playNextShuffle(boolean quiet) {
         List<ViceMusicClient.Track> music = this.tracks.values().stream().filter(t -> "music".equals(t.category)).toList();
         if (music.isEmpty()) {
            return "§eNo music tracks found.";
         }

         ViceMusicClient.Track pick = music.get(this.random.nextInt(music.size()));
         if (music.size() > 1) {
            int guard = 0;

            while (this.shuffleHistory.contains(pick.id) && guard++ < 12) {
               pick = music.get(this.random.nextInt(music.size()));
            }
         }

         this.shuffleHistory.add(pick.id);
         if (this.shuffleHistory.size() > Math.min(10, music.size())) {
            this.shuffleHistory.remove(0);
         }

         return this.play(pick.id, true);
      }

      private void playNextShuffleQuietly() {
         class_310.method_1551().execute(() -> {
            String result = this.playNextShuffle(true);
            if (class_310.method_1551().field_1724 != null) {
               class_310.method_1551().field_1724.method_7353(class_2561.method_43470(result), false);
            }
         });
      }

      private ViceMusicClient.Track resolve(String query) {
         if (query == null) {
            return null;
         }

         String q = this.unquote(query.trim());
         ViceMusicClient.Track exact = this.tracks.get(q);
         if (exact != null) {
            return exact;
         }

         String slug = this.slug(q);
         exact = this.tracks.get(slug);
         if (exact != null) {
            return exact;
         }

         for (ViceMusicClient.Track t : this.tracks.values()) {
            if (t.title.equalsIgnoreCase(q) || t.path.getFileName().toString().equalsIgnoreCase(q)) {
               return t;
            }
         }

         for (ViceMusicClient.Track t : this.tracks.values()) {
            if (t.title.toLowerCase(Locale.ROOT).contains(q.toLowerCase(Locale.ROOT))) {
               return t;
            }
         }

         return null;
      }

      private ViceMusicClient.NetworkDecision networkDecision() {
         class_310 mc = class_310.method_1551();
         if (mc.field_1724 == null || mc.field_1687 == null) {
            return new ViceMusicClient.NetworkDecision(false, "No client player/world.", "offline", 0, "offline", "offline", "none");
         }

         if (!MobileClientStatus.isFresh()) {
            MobileState.Sim sim = MobileState.INSTANCE.activeSim(mc.field_1724.method_5667());
            MobileState.ConnectionInfo info = MobileState.INSTANCE
               .connection(mc.field_1724.method_5667(), mc.field_1724.method_24515(), mc.field_1687.method_27983().method_29177().toString());
            String network = info.networkType();
            int signal = info.signal();
            MobileState.NetworkProfile profile = MobileState.networkProfile(network, signal);
            if (sim == null) {
               return new ViceMusicClient.NetworkDecision(false, "No active SIM.", network, signal, profile.quality(), "offline", "none");
            } else if (info.reason() != null) {
               return new ViceMusicClient.NetworkDecision(false, info.reason(), network, signal, profile.quality(), "offline", sim.number);
            } else if (!info.internet()) {
               return new ViceMusicClient.NetworkDecision(
                  false, "Current SIM/plan has no usable internet or data is exhausted.", network, signal, profile.quality(), "offline", sim.number
               );
            } else if (signal >= 15 && MobileState.networkRank(network) >= 3) {
               String selected = this.selectedQuality(network, signal);
               return new ViceMusicClient.NetworkDecision(true, "OK", network, signal, profile.quality(), selected, sim.number);
            } else {
               return new ViceMusicClient.NetworkDecision(
                  false, "Music streaming requires at least 3G and 15% signal.", network, signal, profile.quality(), "offline", sim.number
               );
            }
         } else {
            String network = MobileClientStatus.networkType != null && !MobileClientStatus.networkType.isBlank() ? MobileClientStatus.networkType : "NONE";
            int signal = MobileClientStatus.signal;
            MobileState.NetworkProfile profile = MobileState.networkProfile(network, signal);
            if (!MobileClientStatus.hasSim()) {
               return new ViceMusicClient.NetworkDecision(false, "No active SIM.", network, signal, profile.quality(), "offline", "none");
            } else if (MobileClientStatus.reason != null && !MobileClientStatus.reason.isBlank()) {
               return new ViceMusicClient.NetworkDecision(
                  false, MobileClientStatus.reason, network, signal, profile.quality(), "offline", MobileClientStatus.simNumber
               );
            } else if (signal >= 15 && MobileState.networkRank(network) >= 3) {
               String selected = this.selectedQuality(network, signal);
               return new ViceMusicClient.NetworkDecision(true, "OK", network, signal, profile.quality(), selected, MobileClientStatus.simNumber);
            } else {
               return new ViceMusicClient.NetworkDecision(
                  false, "Music streaming requires at least 3G and 15% signal.", network, signal, profile.quality(), "offline", MobileClientStatus.simNumber
               );
            }
         }
      }

      private String selectedQuality(String network, int signal) {
         String forced = this.qualityMode == null ? "auto" : this.qualityMode.toLowerCase(Locale.ROOT);
         String auto = MobileState.networkRank(network) >= 5 && signal >= 75
            ? "lossless"
            : (MobileState.networkRank(network) >= 4 && signal >= 55 ? "high" : (MobileState.networkRank(network) >= 4 && signal >= 30 ? "normal" : "low"));
         if ("auto".equals(forced)) {
            return auto;
         }

         int allowed = this.qualityRank(auto);
         int requested = this.qualityRank(forced);
         return requested <= allowed ? forced : auto;
      }

      private int qualityRank(String q) {
         return switch (q) {
            case "lossless" -> 4;
            case "high" -> 3;
            case "normal" -> 2;
            case "low" -> 1;
            case "potato" -> 0;
            default -> 2;
         };
      }

      private int estimatedMb(ViceMusicClient.Track t, String q) {
         return switch (q) {
            case "lossless" -> 45;
            case "high" -> 18;
            case "normal" -> 8;
            case "low" -> 3;
            default -> 8;
         };
      }

      public String formatsText() {
         StringBuilder sb = new StringBuilder("§bVICE Audio Codec Pack\n");
         sb.append("§7Optional codec pack: ")
            .append(ViceAudioCapabilities.isCodecPackAvailable() ? "§aavailable" : "§emissing")
            .append("§8 (JAVE2/FFmpeg addon)\n");
         sb.append("§7Guaranteed direct playback: §fWAV, AIFF, AU\n");
         sb.append("§7Codec-pack imports: §fMP3, AAC, M4A, FLAC, OGG\n");
         sb.append("§7Gameplay impact: §aCore, Economy, Mobile, Tax, Property, Justice, Shops, Stock, Identity, and Protection continue without codecs.\n");
         sb.append("§7Workflow: drop one high-quality file into §f")
            .append(this.root().resolve("music"))
            .append("§7, run §f/music scan§7, then §f/music cache rebuild§7.\n");
         sb.append("§7Playback uses generated WAV cache tiers selected by network quality.");
         return sb.toString();
      }

      public String cacheStatus() {
         this.ensureFolders();
         this.scan();
         long cached = 0L;

         try (Stream<Path> st = Files.walk(this.root().resolve("cache"), 4)) {
            cached = st.filter(x$0 -> Files.isRegularFile(x$0)).count();
         } catch (IOException var8) {
         }

         return "§bVICE Music Cache\n§7Tracks: §f"
            + this.tracks.size()
            + "\n§7Cached playable files: §f"
            + cached
            + "\n§7Codec pack: "
            + (ViceAudioCapabilities.isCodecPackAvailable() ? "§aavailable" : "§emissing")
            + "\n§7Cache folder: §f"
            + this.root().resolve("cache");
      }

      public String rebuildCache() {
         this.ensureFolders();
         this.scan();
         if (this.tracks.isEmpty()) {
            return "§eNo tracks found to cache. Put MP3/AAC/M4A/FLAC/WAV files in §f" + this.root().resolve("music") + "§e.";
         }

         int ok = 0;
         int fail = 0;
         StringBuilder errors = new StringBuilder();

         for (ViceMusicClient.Track t : this.tracks.values()) {
            for (String q : List.of("low", "normal", "high", "lossless")) {
               try {
                  this.playableFile(t, q);
                  ok++;
               } catch (Exception ex) {
                  fail++;
                  if (errors.length() < 600) {
                     errors.append("\n§8- §f")
                        .append(t.title)
                        .append(" §7")
                        .append(q)
                        .append(": ")
                        .append(ex.getClass().getSimpleName())
                        .append(" ")
                        .append(this.nullToEmpty(ex.getMessage()));
                  }
                  break;
               }
            }
         }

         return "§bVICE Music cache rebuild complete\n§7Successful quality files: §f"
            + ok
            + "\n§7Failures: §f"
            + fail
            + (fail > 0 ? "\n§7First errors:" + errors : "\n§aMP3/AAC/M4A/FLAC/WAV files are ready for network-quality playback.");
      }

      private Path playableFile(ViceMusicClient.Track t, String quality) throws Exception {
         String ext = t.extension.toLowerCase(Locale.ROOT);
         boolean directJavaSound = ViceAudioCapabilities.supportsDirectJavaSound(ext);
         if (!directJavaSound || !"lossless".equalsIgnoreCase(quality) && ViceAudioCapabilities.isCodecPackAvailable()) {
            if (!ViceAudioCapabilities.canDecode(ext)) {
               throw new IllegalStateException(ViceAudioCapabilities.unsupportedMessage(ext));
            }

            Path out = this.cachePath(t, quality);
            if (Files.exists(out) && Files.size(out) > 44L) {
               return out;
            }

            Files.createDirectories(out.getParent());
            this.transcodeToWav(t.path, out, quality);
            return out;
         } else {
            return t.path;
         }
      }

      private String playbackFormatLabel(ViceMusicClient.Track t, String quality) {
         try {
            Path p = this.cachePath(t, quality);
            return Files.exists(p) ? "WAV/PCM " + quality : t.extension.toUpperCase(Locale.ROOT);
         } catch (Exception e) {
            return t.extension.toUpperCase(Locale.ROOT);
         }
      }

      private Path cachePath(ViceMusicClient.Track t, String quality) {
         String safe = this.slug(t.id + "_" + quality);
         return this.root().resolve("cache").resolve(t.category).resolve(safe + ".wav");
      }

      private void transcodeToWav(Path source, Path target, String quality) throws Exception {
         if (!ViceAudioCapabilities.isCodecPackAvailable()) {
            throw new IllegalStateException(
               "VICE Audio Codec Pack is not loaded. Install the optional codec addon for MP3/AAC/M4A/FLAC/OGG imports; gameplay is unaffected."
            );
         }

         Class<?> multimediaClass = Class.forName("ws.schild.jave.MultimediaObject");
         Class<?> encoderClass = Class.forName("ws.schild.jave.Encoder");
         Class<?> audioClass = Class.forName("ws.schild.jave.encode.AudioAttributes");
         Class<?> attrsClass = Class.forName("ws.schild.jave.encode.EncodingAttributes");
         Object media = multimediaClass.getConstructor(File.class).newInstance(source.toFile());
         Object audio = audioClass.getConstructor().newInstance();
         String q = quality == null ? "normal" : quality.toLowerCase(Locale.ROOT);

         int rate = switch (q) {
            case "potato" -> 'ὀ';
            case "low" -> '⬑';
            case "normal" -> '걄';
            case "high", "lossless" -> '뮀';
            default -> '걄';
         };

         int bitRate = switch (q) {
            case "potato" -> 8000;
            case "low" -> 16000;
            case "normal" -> 128000;
            case "high" -> 256000;
            case "lossless" -> 512000;
            default -> 128000;
         };

         int channels = switch (q) {
            case "potato", "low" -> 1;
            default -> 2;
         };
         invokeAny(audioClass, audio, "setCodec", new Class[]{String.class}, "pcm_s16le");
         invokeOptionalAny(audioClass, audio, List.of("setBitRate", "setBitrate", "setAudioBitRate"), bitRate);
         invokeOptionalAny(audioClass, audio, List.of("setChannels"), channels);
         invokeOptionalAny(audioClass, audio, List.of("setSamplingRate", "setSampleRate"), rate);
         Object attrs = attrsClass.getConstructor().newInstance();

         try {
            attrsClass.getMethod("setFormat", String.class).invoke(attrs, "wav");
         } catch (NoSuchMethodException ex) {
            attrsClass.getMethod("setOutputFormat", String.class).invoke(attrs, "wav");
         }

         attrsClass.getMethod("setAudioAttributes", audioClass).invoke(attrs, audio);
         Object encoder = encoderClass.getConstructor().newInstance();
         encoderClass.getMethod("encode", multimediaClass, File.class, attrsClass).invoke(encoder, media, target.toFile(), attrs);
      }

      private static Object invokeAny(Class<?> clazz, Object target, String name, Class<?>[] types, Object... args) throws Exception {
         return clazz.getMethod(name, types).invoke(target, args);
      }

      private static boolean invokeOptionalAny(Class<?> clazz, Object target, List<String> names, Object value) {
         for (String name : names) {
            for (Class<?> type : List.of(int.class, Integer.class, long.class, Long.class, float.class, Float.class, double.class, Double.class)) {
               try {
                  Object arg;
                  if (type == long.class || type == Long.class) {
                     arg = ((Number)value).longValue();
                  } else if (type == float.class || type == Float.class) {
                     arg = ((Number)value).floatValue();
                  } else if (type != double.class && type != Double.class) {
                     arg = ((Number)value).intValue();
                  } else {
                     arg = ((Number)value).doubleValue();
                  }

                  clazz.getMethod(name, type).invoke(target, arg);
                  return true;
               } catch (Throwable var9) {
               }
            }
         }

         return false;
      }

      private String category(Path p) {
         Path rel = this.root().relativize(p);
         return rel.getNameCount() < 2 ? "music" : rel.getName(0).toString().toLowerCase(Locale.ROOT);
      }

      private String ext(String n) {
         int i = n.lastIndexOf(46);
         return i < 0 ? "" : n.substring(i + 1).toLowerCase(Locale.ROOT);
      }

      private String stripExtension(String n) {
         int i = n.lastIndexOf(46);
         return i < 0 ? n : n.substring(0, i);
      }

      private String slug(String s) {
         return s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
      }

      private String pretty(String s) {
         String cleaned = s.replace('_', ' ').replace('-', ' ').trim();
         return cleaned.isBlank() ? s : cleaned;
      }

      private String unquote(String s) {
         return s == null || s.length() < 2 || (!s.startsWith("\"") || !s.endsWith("\"")) && (!s.startsWith("'") || !s.endsWith("'"))
            ? s
            : s.substring(1, s.length() - 1);
      }

      private String nullToEmpty(String s) {
         return s == null ? "" : s;
      }
   }
}
