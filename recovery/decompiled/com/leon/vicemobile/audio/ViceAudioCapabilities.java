package com.leon.vicemobile.audio;

import java.util.Locale;
import java.util.Set;

public final class ViceAudioCapabilities {
   private static final Set<String> JAVA_SOUND = Set.of("wav", "aiff", "aif", "au");
   private static final Set<String> OPTIONAL_CODEC_FORMATS = Set.of("mp3", "aac", "m4a", "flac", "ogg");
   private static volatile Boolean codecPackAvailable;

   private ViceAudioCapabilities() {
   }

   public static boolean isCodecPackAvailable() {
      Boolean cached = codecPackAvailable;
      if (cached != null) {
         return cached;
      }

      boolean available;
      try {
         Class.forName("ws.schild.jave.Encoder", false, ViceAudioCapabilities.class.getClassLoader());
         Class.forName("ws.schild.jave.MultimediaObject", false, ViceAudioCapabilities.class.getClassLoader());
         available = true;
      } catch (Throwable ignored) {
         available = false;
      }

      codecPackAvailable = available;
      return available;
   }

   public static boolean supportsMp3() {
      return isCodecPackAvailable();
   }

   public static boolean supportsAac() {
      return isCodecPackAvailable();
   }

   public static boolean supportsFlac() {
      return isCodecPackAvailable();
   }

   public static boolean supportsOggViaCodecPack() {
      return isCodecPackAvailable();
   }

   public static boolean supportsDirectJavaSound(String extension) {
      return JAVA_SOUND.contains(normalize(extension));
   }

   public static boolean isKnownAudioFormat(String extension) {
      String ext = normalize(extension);
      return JAVA_SOUND.contains(ext) || OPTIONAL_CODEC_FORMATS.contains(ext);
   }

   public static boolean canDecode(String extension) {
      String ext = normalize(extension);
      return JAVA_SOUND.contains(ext) || OPTIONAL_CODEC_FORMATS.contains(ext) && isCodecPackAvailable();
   }

   public static String playerStatusLine() {
      return isCodecPackAvailable()
         ? "§aVICE Audio Codec Pack available: MP3, AAC/M4A, FLAC, and OGG imports can be cached for playback."
         : "§eVICE Audio Codec Pack missing: WAV/AIFF/AU can still play directly; gameplay systems are unaffected.";
   }

   public static String unsupportedMessage(String extension) {
      String ext = normalize(extension);
      if (ext.isBlank()) {
         return "Unsupported file format: the track has no file extension.";
      } else if (!isKnownAudioFormat(ext)) {
         return "Unsupported file format: ." + ext + " is not a VICE music format.";
      } else {
         return supportsDirectJavaSound(ext)
            ? "Direct playback should support ." + ext + "; the local Java Sound device rejected this file."
            : "Codec pack missing for ." + ext + ". Install the optional VICE Audio Codec Pack for MP3/AAC/M4A/FLAC/OGG. VICE gameplay is unaffected.";
      }
   }

   private static String normalize(String extension) {
      if (extension == null) {
         return "";
      }

      String ext = extension.trim().toLowerCase(Locale.ROOT);
      return ext.startsWith(".") ? ext.substring(1) : ext;
   }
}
