package dev.octoclient.module.integration;

import de.joru.timer.TimerClient;
import de.joru.timer.core.Countdown;
import de.joru.timer.core.TimerSettings;
import de.totemscope.TotemScopeClient;
import de.totemscope.config.Settings;
import de.xjoru.macro.config.MacroConfig;
import de.xjoru.secondchat.ChatBoxConfig;
import de.xjoru.secondchat.ChatConfig;
import de.xjoru.secondchat.ChatPresets;
import de.xjoru.secondchat.SecondChatClient;

final class JoruMirrorUtility {
   private JoruMirrorUtility() {
   }

   static void install() {
      JoruSettingsMirror.register("totem_counter", JoruMirrorUtility::totemCounter);
      JoruSettingsMirror.register("timer", JoruMirrorUtility::timer);
      JoruSettingsMirror.register("second_chat", JoruMirrorUtility::secondChat);
      JoruSettingsMirror.register("macro", JoruMirrorUtility::macro);
   }

   private static void totemCounter(JoruAdapter target) {
      Settings settings = TotemScopeClient.settings();
      if (settings != null) {
         Runnable save = JoruMirrorUtility::saveTotem;
         target.addMirrored(
            JoruSettingsMirror.bool("Totem-Anzahl anzeigen", "Zeigt die Totem-Anzahl im HUD", () -> settings.enabled, value -> settings.enabled = value, save)
         );
         target.addMirrored(
            JoruSettingsMirror.bool(
               "Am Spielernamen anzeigen",
               "Schreibt die Pop-Zähler an den Spielernamen",
               () -> settings.nametagPops,
               value -> settings.nametagPops = value,
               save
            )
         );
         target.addMirrored(
            JoruSettingsMirror.bool(
               "In der Tab-Liste anzeigen", "Zeigt die Pop-Zähler in der Tab-Liste", () -> settings.tabPops, value -> settings.tabPops = value, save
            )
         );
         target.addMirrored(
            JoruSettingsMirror.bool(
               "Totems im Inventar-HUD", "Zeigt die Totems im Inventar an", () -> settings.inventoryHud, value -> settings.inventoryHud = value, save
            )
         );
         target.addMirrored(
            JoruSettingsMirror.bool("Eigene Pops zählen", "Zählt auch die eigenen Totem-Pops", () -> settings.ownPops, value -> settings.ownPops = value, save)
         );
         target.addMirrored(
            JoruSettingsMirror.bool(
               "Farbige XP-Leiste", "Färbt die XP-Leiste nach der Totem-Anzahl", () -> settings.coloredXpBar, value -> settings.coloredXpBar = value, save
            )
         );
         target.addMirrored(
            JoruSettingsMirror.bool(
               "Offhand mitzählen", "Zählt Totems in der Offhand mit", () -> settings.includeOffhand, value -> settings.includeOffhand = value, save
            )
         );
         target.addMirrored(
            JoruSettingsMirror.bool(
               "Null-Pops anzeigen", "Zeigt Spieler ohne Pop-Zähler", () -> settings.showZeroPops, value -> settings.showZeroPops = value, save
            )
         );
         target.addMirrored(
            JoruSettingsMirror.bool(
               "Leeres Inventar anzeigen",
               "Zeigt Spieler ohne Totems im Inventar",
               () -> settings.showZeroInventory,
               value -> settings.showZeroInventory = value,
               save
            )
         );
         target.addMirrored(
            JoruSettingsMirror.bool(
               "Bei Tod zurücksetzen", "Setzt die Zähler beim eigenen Tod zurück", () -> settings.resetOnDeath, value -> settings.resetOnDeath = value, save
            )
         );
         target.addMirrored(
            JoruSettingsMirror.bool(
               "Bei Rundenende zurücksetzen",
               "Setzt die Zähler am Rundenende zurück",
               () -> settings.resetOnMatchEnd,
               value -> settings.resetOnMatchEnd = value,
               save
            )
         );
         target.addMirrored(
            JoruSettingsMirror.bool(
               "HUD-Hintergrund",
               "Zeichnet einen Hintergrund hinter das Totem-HUD",
               () -> settings.hudBackground,
               value -> settings.hudBackground = value,
               save
            )
         );
         target.addMirrored(
            JoruSettingsMirror.num(
               "HUD-Größe",
               "Größe des Totem-HUDs (1,0 = normal)",
               () -> (double)settings.hudScale,
               value -> settings.hudScale = (float)value.doubleValue(),
               0.5,
               2.0,
               0.05,
               save
            )
         );
         target.addMirrored(
            JoruSettingsMirror.numInt(
               "Warnschwelle",
               "Ab dieser Totem-Anzahl wird gewarnt",
               () -> settings.lowTotemThreshold,
               value -> settings.lowTotemThreshold = value,
               0,
               64,
               1,
               save
            )
         );
         target.addMirrored(
            JoruSettingsMirror.numInt(
               "GUI-Größe",
               "Skalierung der Totem-Anzeige in Prozent",
               () -> settings.guiScalePercent,
               value -> settings.guiScalePercent = value,
               50,
               150,
               5,
               save
            )
         );
      }
   }

   private static void saveTotem() {
      try {
         TotemScopeClient.saveSettings();
      } catch (Throwable var1) {
         System.out.println("[OctoClient] could not save the totem counter settings: " + var1);
      }
   }

   private static void timer(JoruAdapter target) {
      TimerClient timer = TimerClient.get();
      if (timer != null) {
         TimerSettings settings = timer.settings();
         if (settings != null) {
            Runnable save = () -> {
            };
            target.addMirrored(
               JoruSettingsMirror.bool(
                  "Timer-Überschrift anzeigen", "Zeigt die Überschrift über dem Countdown", () -> settings.showHeading, timer::setShowHeading, save
               )
            );
            target.addMirrored(JoruSettingsMirror.text("Timer-Überschrift", "Text über dem Countdown", () -> settings.heading, timer::setHeading, 64, save));
            target.addMirrored(
               JoruSettingsMirror.text(
                  "Dauer", "Sekunden, MM:SS oder HH:MM:SS", () -> Countdown.format(timer.countdown().durationSeconds()), timer::duration, 16, save
               )
            );
         }
      }
   }

   private static void secondChat(JoruAdapter target) {
      ChatConfig config = SecondChatClient.config();
      if (config != null) {
         ChatBoxConfig box = config.primary();
         if (box != null) {
            Runnable save = () -> SecondChatClient.save();
            target.addMirrored(
               JoruSettingsMirror.bool("Chatbox aktiv", "Zeigt die primäre zweite Chatbox", () -> box.enabled, value -> box.enabled = value, save)
            );
            if (box.presets != null) {
               ChatPresets presets = box.presets;
               target.addMirrored(
                  JoruSettingsMirror.bool(
                     "Server-Nachrichten",
                     "Leitet Server-Nachrichten in diese Chatbox",
                     () -> presets.serverMessages,
                     value -> presets.serverMessages = value,
                     save
                  )
               );
               target.addMirrored(
                  JoruSettingsMirror.bool(
                     "TPA-Anfragen", "Leitet TPA-Anfragen in diese Chatbox", () -> presets.tpaRequests, value -> presets.tpaRequests = value, save
                  )
               );
               target.addMirrored(
                  JoruSettingsMirror.bool(
                     "MSG", "Leitet private Nachrichten in diese Chatbox", () -> presets.privateMessages, value -> presets.privateMessages = value, save
                  )
               );
               target.addMirrored(
                  JoruSettingsMirror.bool(
                     "Clan-Nachrichten", "Leitet Clan-Nachrichten in diese Chatbox", () -> presets.clanMessages, value -> presets.clanMessages = value, save
                  )
               );
               target.addMirrored(
                  JoruSettingsMirror.bool(
                     "Enthält eigenen Username",
                     "Leitet Nachrichten mit dem eigenen Namen in diese Chatbox",
                     () -> presets.ownUsername,
                     value -> presets.ownUsername = value,
                     save
                  )
               );
            }

            target.addMirrored(
               JoruSettingsMirror.bool(
                  "Eigene Größe", "Überschreibt die Standardgröße der Chatbox", () -> box.customSize, value -> box.customSize = value, save
               )
            );
            target.addMirrored(
               JoruSettingsMirror.numInt("Breite", "Breite der Chatbox in Pixeln", () -> box.width, value -> box.width = value, 100, 1000, 10, save)
            );
            target.addMirrored(
               JoruSettingsMirror.numInt("Höhe", "Höhe der Chatbox in Pixeln", () -> box.height, value -> box.height = value, 30, 600, 10, save)
            );
         }
      }
   }

   private static void macro(JoruAdapter target) {
      MacroConfig config = MacroConfig.load();
      if (config != null) {
         Runnable save = config::save;
         target.addMirrored(
            JoruSettingsMirror.bool(
               "Eigenes Timing",
               "Nutzt die eingestellten Verkaufs-Verzögerungen",
               () -> config.sellCustomTiming,
               value -> config.sellCustomTiming = value,
               save
            )
         );
         target.addMirrored(
            JoruSettingsMirror.bool("Shift-Klick", "Verkauft mit Shift-Klick", () -> config.sellUseShiftClick, value -> config.sellUseShiftClick = value, save)
         );
         target.addMirrored(
            JoruSettingsMirror.bool(
               "Hotbar ausnehmen", "Lässt die Hotbar beim Verkaufen aus", () -> config.sellExcludeHotbar, value -> config.sellExcludeHotbar = value, save
            )
         );
         target.addMirrored(
            JoruSettingsMirror.bool(
               "Nur volle Stacks", "Verkauft nur volle Stacks", () -> config.sellOnlyFullStacks, value -> config.sellOnlyFullStacks = value, save
            )
         );
         target.addMirrored(
            JoruSettingsMirror.bool(
               "Teilweise bestätigen", "Bestätigt auch teilweise Stacks", () -> config.sellConfirmPartial, value -> config.sellConfirmPartial = value, save
            )
         );
         target.addMirrored(
            JoruSettingsMirror.bool(
               "Shop automatisch öffnen", "Öffnet den Shop vor dem Verkauf selbst", () -> config.sellAutoOpen, value -> config.sellAutoOpen = value, save
            )
         );
         target.addMirrored(
            JoruSettingsMirror.bool(
               "Item-Filter", "Verkauft nur die gefilterten Items", () -> config.sellFilterEnabled, value -> config.sellFilterEnabled = value, save
            )
         );
         target.addMirrored(
            JoruSettingsMirror.bool(
               "Drop-Filter", "Wirft nur die gefilterten Items weg", () -> config.dropFilterEnabled, value -> config.dropFilterEnabled = value, save
            )
         );
         target.addMirrored(
            JoruSettingsMirror.bool("Chat-Feedback", "Meldet den Fortschritt im Chat", () -> config.chatFeedback, value -> config.chatFeedback = value, save)
         );
         target.addMirrored(
            JoruSettingsMirror.numInt(
               "Füll-Verzögerung",
               "Wartezeit pro Stack in Millisekunden",
               () -> config.sellFillDelayMs,
               value -> config.sellFillDelayMs = value,
               0,
               1000,
               5,
               save
            )
         );
         target.addMirrored(
            JoruSettingsMirror.numInt(
               "Stacks pro Burst",
               "Wie viele Stacks pro Durchgang gefüllt werden",
               () -> config.sellBurstStacks,
               value -> config.sellBurstStacks = value,
               1,
               6,
               1,
               save
            )
         );
         target.addMirrored(
            JoruSettingsMirror.numInt(
               "Bestätigungs-Verzögerung",
               "Wartezeit vor dem Bestätigen in Millisekunden",
               () -> config.sellConfirmDelayMs,
               value -> config.sellConfirmDelayMs = value,
               0,
               2000,
               10,
               save
            )
         );
         target.addMirrored(
            JoruSettingsMirror.numInt(
               "Spawner-Klick-Verzögerung",
               "Wartezeit zwischen Spawner-Klicks in Millisekunden",
               () -> config.spawnerClickDelayMs,
               value -> config.spawnerClickDelayMs = value,
               0,
               1000,
               5,
               save
            )
         );
         target.addMirrored(
            JoruSettingsMirror.numInt(
               "Jitter", "Zufällige Streuung der Klick-Zeiten in Prozent", () -> config.jitterPercent, value -> config.jitterPercent = value, 0, 50, 1, save
            )
         );
         target.addMirrored(
            JoruSettingsMirror.numInt(
               "Testdauer", "Länge des Verkaufs-Tests in Sekunden", () -> config.sellTestSeconds, value -> config.sellTestSeconds = value, 0, 60, 1, save
            )
         );
         target.addMirrored(
            JoruSettingsMirror.text(
               "Verkaufs-Befehl", "Befehl, der beim Verkauf ausgeführt wird", () -> config.sellCommand, value -> config.sellCommand = value, 128, save
            )
         );
         target.addMirrored(
            JoruSettingsMirror.text(
               "Spawner-Marker", "Text, an dem Spawner erkannt werden", () -> config.spawnerMarker, value -> config.spawnerMarker = value, 64, save
            )
         );
      }
   }
}
