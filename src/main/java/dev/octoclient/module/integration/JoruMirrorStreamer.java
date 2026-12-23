package dev.octoclient.module.integration;

import de.xjoru.adblocker.AdblockerClient;
import de.xjoru.adblocker.AdblockerConfig;
import de.xjoru.jorumod.JoruModClient;
import de.xjoru.jorumod.config.JoruConfig;
import de.xjoru.killeffects.KillEffect;
import de.xjoru.streameffects.EffectSettings;
import de.xjoru.streameffects.StreamEffects;
import de.xjoru.streamer.StreamerConfig;
import de.xjoru.streamer.StreamerState;
import de.xjoru.twitchchat.ChatHudSettings;
import de.xjoru.twitchchat.TwitchChatHud;
import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

final class JoruMirrorStreamer {
   private static final Runnable NO_SAVE = () -> {
   };
   private static final String EFFECT_OFF = "Aus";

   private JoruMirrorStreamer() {
   }

   static void install() {
      JoruSettingsMirror.register("streamer_mode", JoruMirrorStreamer::streamer);
      JoruSettingsMirror.register("adblocker", JoruMirrorStreamer::adblocker);
      JoruSettingsMirror.register("stream_effects", JoruMirrorStreamer::streamEffects);
      JoruSettingsMirror.register("kill_effects", JoruMirrorStreamer::killEffects);
      JoruSettingsMirror.register("twitch_chat", JoruMirrorStreamer::twitchChat);
   }

   private static void streamer(JoruAdapter target) {
      target.addMirrored(JoruSettingsMirror.bool("Koordinaten blockieren", "Versteckt Koordinaten in Text, F3 und Karten-Screens", () -> {
         StreamerConfig.Settings settings = StreamerState.settings();
         return settings != null && (settings.hideCoordinateText() || settings.hideDebugHud() || settings.blockMapScreens());
      }, value -> updateStreamer(settings -> settings.withCoordinateProtection(value)), NO_SAVE));
      target.addMirrored(JoruSettingsMirror.bool("Höhe in F3 anzeigen", "Zeigt die eigene Höhe im Debug-Screen, auch wenn Koordinaten blockiert sind", () -> {
         StreamerConfig.Settings settings = StreamerState.settings();
         return settings != null && settings.showDebugHeight();
      }, value -> updateStreamer(settings -> settings.withDebugHeight(value)), NO_SAVE));
      target.addMirrored(JoruSettingsMirror.bool("Anti-Leak", "Blockiert Koordinaten in Resource-Packs und in der Handrotation", () -> {
         StreamerConfig.Settings settings = StreamerState.settings();
         return settings != null && (settings.antiLeakPack() || settings.antiRotationPack());
      }, value -> updateStreamer(settings -> settings.withAntiLeakProtection(value)), NO_SAVE));
      target.addMirrored(JoruSettingsMirror.bool("Streamer-Hinweis im HUD", "Zeigt im HUD, dass der Streamer-Modus aktiv ist", () -> {
         StreamerConfig.Settings settings = StreamerState.settings();
         return settings != null && settings.showStatusText();
      }, value -> updateStreamer(settings -> settings.withShowStatusText(value)), NO_SAVE));
   }

   private static void updateStreamer(UnaryOperator<StreamerConfig.Settings> change) {
      try {
         StreamerConfig.Settings current = StreamerState.settings();
         if (current == null) {
            return;
         }

         StreamerConfig.Settings next = change.apply(current);
         StreamerState.update(next);
         if (!StreamerConfig.save(next)) {
            System.out.println("[OctoClient] Joru could not save the streamer settings");
         }
      } catch (Throwable var3) {
         System.out.println("[OctoClient] could not change the streamer settings: " + var3);
      }
   }

   private static void adblocker(JoruAdapter target) {
      if (adSettings() != null) {
         target.addMirrored(JoruSettingsMirror.bool("Livestream-Werbung", "Blendet Werbung für Livestreams aus", () -> {
            AdblockerConfig.Settings settings = adSettings();
            return settings != null && settings.livestream();
         }, value -> {
            AdblockerConfig.Settings settings = adSettings();
            if (settings != null) {
               saveAdblocker(settings.withCategories(value, settings.trade(), settings.tpa()));
            }
         }, NO_SAVE));
         target.addMirrored(JoruSettingsMirror.bool("Trade-Kauf/Verkauf-Werbung", "Blendet Werbung für Trade-Kauf und -Verkauf aus", () -> {
            AdblockerConfig.Settings settings = adSettings();
            return settings != null && settings.trade();
         }, value -> {
            AdblockerConfig.Settings settings = adSettings();
            if (settings != null) {
               saveAdblocker(settings.withCategories(settings.livestream(), value, settings.tpa()));
            }
         }, NO_SAVE));
         target.addMirrored(JoruSettingsMirror.bool("TPA-Werbung", "Blendet Werbung für Teleport-Anfragen aus", () -> {
            AdblockerConfig.Settings settings = adSettings();
            return settings != null && settings.tpa();
         }, value -> {
            AdblockerConfig.Settings settings = adSettings();
            if (settings != null) {
               saveAdblocker(settings.withCategories(settings.livestream(), settings.trade(), value));
            }
         }, NO_SAVE));
         target.addMirrored(JoruSettingsMirror.bool("Links und Server-Domains", "Blendet Nachrichten mit Links und fremden Server-Domains aus", () -> {
            AdblockerConfig.Settings settings = adSettings();
            return settings != null && settings.links();
         }, value -> {
            AdblockerConfig.Settings settings = adSettings();
            if (settings != null) {
               saveAdblocker(settings.withLinks(value));
            }
         }, NO_SAVE));
         target.addMirrored(JoruSettingsMirror.bool("Media", "Nachrichten von Media-Rang empfangen", () -> {
            AdblockerConfig.Settings settings = adSettings();
            return settings != null && settings.allowMedia();
         }, value -> {
            AdblockerConfig.Settings settings = adSettings();
            if (settings != null) {
               saveAdblocker(settings.withExceptions(value, settings.allowFamous(), settings.allowTeam()));
            }
         }, NO_SAVE));
         target.addMirrored(JoruSettingsMirror.bool("Famous", "Nachrichten von Famous-Rang empfangen", () -> {
            AdblockerConfig.Settings settings = adSettings();
            return settings != null && settings.allowFamous();
         }, value -> {
            AdblockerConfig.Settings settings = adSettings();
            if (settings != null) {
               saveAdblocker(settings.withExceptions(settings.allowMedia(), value, settings.allowTeam()));
            }
         }, NO_SAVE));
         target.addMirrored(JoruSettingsMirror.bool("Hugo-Team", "Nachrichten vom Hugo-Team empfangen", () -> {
            AdblockerConfig.Settings settings = adSettings();
            return settings != null && settings.allowTeam();
         }, value -> {
            AdblockerConfig.Settings settings = adSettings();
            if (settings != null) {
               saveAdblocker(settings.withExceptions(settings.allowMedia(), settings.allowFamous(), value));
            }
         }, NO_SAVE));
      }
   }

   private static AdblockerConfig.Settings adSettings() {
      try {
         AdblockerClient client = AdblockerClient.INSTANCE;
         return client != null && client.config != null ? client.config.settings() : null;
      } catch (Throwable var1) {
         return null;
      }
   }

   private static void saveAdblocker(AdblockerConfig.Settings settings) {
      try {
         AdblockerClient.INSTANCE.save(settings);
      } catch (Throwable var2) {
         System.out.println("[OctoClient] could not save the adblocker settings: " + var2);
      }
   }

   private static void streamEffects(JoruAdapter target) {
      if (StreamEffects.settings() != null) {
         for (EffectSettings.Trigger trigger : EffectSettings.Trigger.values()) {
            List<String> options = effectOptions();
            target.addMirrored(
               JoruSettingsMirror.mode(
                  trigger.label,
                  "Effekt, der bei " + trigger.label + " ausgelöst wird",
                  () -> activeEffect(trigger),
                  value -> applyEffect(trigger, value),
                  options,
                  NO_SAVE
               )
            );
         }

         target.addMirrored(JoruSettingsMirror.numInt("Effektdauer", "Sekunden, die ein ausgelöster Effekt läuft", () -> {
            EffectSettings settings = StreamEffects.settings();
            return settings == null ? 0 : settings.seconds();
         }, value -> {
            EffectSettings settings = StreamEffects.settings();
            if (settings != null) {
               settings.duration(value);
               StreamEffects.save();
            }
         }, 1, 120, 1, NO_SAVE));
         target.addMirrored(JoruSettingsMirror.text("Belohnungsname oder ID", "Belohnung, die den Belohnungs-Effekt auslöst", () -> {
            EffectSettings settings = StreamEffects.settings();
            return settings == null ? "" : settings.reward();
         }, value -> {
            EffectSettings settings = StreamEffects.settings();
            if (settings != null) {
               settings.reward(value);
               StreamEffects.save();
            }
         }, 64, NO_SAVE));
      }
   }

   private static List<String> effectOptions() {
      List<String> options = new ArrayList<>();
      options.add("Aus");

      for (EffectSettings.Effect effect : EffectSettings.Effect.CHOICES) {
         if (effect != EffectSettings.Effect.OFF) {
            options.add(effect.label);
         }
      }

      return options;
   }

   private static String activeEffect(EffectSettings.Trigger trigger) {
      EffectSettings settings = StreamEffects.settings();
      if (settings == null) {
         return "Aus";
      } else {
         for (EffectSettings.Effect effect : EffectSettings.Effect.CHOICES) {
            if (effect != EffectSettings.Effect.OFF && settings.effects(trigger).contains(effect)) {
               return effect.label;
            }
         }

         return "Aus";
      }
   }

   private static void applyEffect(EffectSettings.Trigger trigger, String label) {
      EffectSettings settings = StreamEffects.settings();
      if (settings != null) {
         for (EffectSettings.Effect effect : EffectSettings.Effect.CHOICES) {
            if (effect != EffectSettings.Effect.OFF && settings.effects(trigger).contains(effect)) {
               settings.toggle(trigger, effect);
            }
         }

         if (!"Aus".equals(label)) {
            for (EffectSettings.Effect effectx : EffectSettings.Effect.CHOICES) {
               if (effectx != EffectSettings.Effect.OFF && effectx.label.equals(label)) {
                  settings.toggle(trigger, effectx);
               }
            }
         }

         StreamEffects.save();
      }
   }

   private static void killEffects(JoruAdapter target) {
      List<String> options = new ArrayList<>();
      options.add("Aus");

      for (KillEffect effect : KillEffect.values()) {
         options.add(effect.label());
      }

      target.addMirrored(JoruSettingsMirror.mode("Effekt", "Todes-Effekt, der beim Kill abgespielt wird", () -> {
         JoruConfig config = JoruModClient.config();
         KillEffect effectx = config == null ? null : config.killEffect();
         return effectx == null ? "Aus" : effectx.label();
      }, value -> {
         JoruConfig config = JoruModClient.config();
         if (config != null) {
            if ("Aus".equals(value)) {
               config.clearKillEffect();
            } else {
               for (KillEffect effectx : KillEffect.values()) {
                  if (effectx.label().equals(value)) {
                     config.setKillEffect(effectx);
                  }
               }
            }

            config.save();
         }
      }, options, NO_SAVE));
   }

   private static void twitchChat(JoruAdapter target) {
      ChatHudSettings settings = TwitchChatHud.settings;
      if (settings != null) {
         target.addMirrored(
            JoruSettingsMirror.bool("Nachrichten ausblenden", "Blendet Twitch-Nachrichten nach der Anzeigedauer aus", () -> settings.fade, value -> {
               settings.fade = value;
               TwitchChatHud.saveSettings();
            }, NO_SAVE)
         );
         target.addMirrored(
            JoruSettingsMirror.numInt("Anzeigedauer (Sekunden)", "Wie lange eine Twitch-Nachricht sichtbar bleibt", () -> settings.delay, value -> {
               settings.delay = value;
               TwitchChatHud.saveSettings();
            }, 1, 60, 1, NO_SAVE)
         );
         target.addMirrored(JoruSettingsMirror.numInt("Sichtbare Zeilen", "Anzahl der gleichzeitig sichtbaren Twitch-Zeilen", () -> settings.rows, value -> {
            settings.rows = value;
            TwitchChatHud.saveSettings();
         }, 1, 16, 1, NO_SAVE));
      }
   }
}
