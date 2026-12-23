package dev.octoclient.module.integration;

import de.xjoru.crosshair.CrosshairClient;
import de.xjoru.crosshair.config.CrosshairConfig;
import de.xjoru.duraguard.DuraGuardClient;
import de.xjoru.duraguard.DuraGuardConfig;
import de.xjoru.fakecheck.JoruFakeCheckClient;
import de.xjoru.fakecheck.config.FakeCheckConfig;
import de.xjoru.fightkit.FightKitClient;
import de.xjoru.fightkit.FightKitState;
import de.xjoru.fightkit.data.Preset;
import de.xjoru.fightkit.data.PresetRepository;
import de.xjoru.hitcolor.HitColorClient;
import de.xjoru.hitcolor.HitColorSettings;
import de.xjoru.particles.StudioPrefs;
import java.util.ArrayList;
import java.util.List;

final class JoruMirrorCombat {
   private JoruMirrorCombat() {
   }

   static void install() {
      JoruSettingsMirror.register("duraguard", JoruMirrorCombat::duraGuard);
      JoruSettingsMirror.register("crosshair", JoruMirrorCombat::crosshair);
      JoruSettingsMirror.register("hit_color", JoruMirrorCombat::hitColor);
      JoruSettingsMirror.register("fight_preset", JoruMirrorCombat::fightPreset);
      JoruSettingsMirror.register("tooltips", JoruMirrorCombat::tooltips);
      JoruSettingsMirror.register("fake_check", JoruMirrorCombat::fakeCheck);
   }

   private static void duraGuard(JoruAdapter target) {
      DuraGuardClient client = DuraGuardClient.INSTANCE;
      if (client != null && client.config() != null) {
         DuraGuardConfig config = client.config();
         List<String> options = List.of("5 %", "10 %", "20 %");
         target.addMirrored(
            JoruSettingsMirror.mode(
               "Warnen bei",
               "Haltbarkeit, ab der die Warnung erscheint",
               () -> config.threshold() + " %",
               value -> client.setThreshold(parsePercent(value, 10)),
               options,
               () -> {
               }
            )
         );
         target.addMirrored(
            JoruSettingsMirror.bool(
               "Werkzeuge ab Warnschwelle sperren",
               "Sperrt Farming-Werkzeuge ab der Warnschwelle, Schwerter bleiben erlaubt",
               config::blockFarmingTools,
               value -> client.setBlockFarmingTools(value),
               () -> {
               }
            )
         );
      }
   }

   private static int parsePercent(String value, int fallback) {
      if (value == null) {
         return fallback;
      } else {
         try {
            return Integer.parseInt(value.replace("%", "").trim());
         } catch (NumberFormatException var3) {
            return fallback;
         }
      }
   }

   private static void crosshair(JoruAdapter target) {
      CrosshairConfig config = CrosshairClient.config();
      if (config != null) {
         List<String> slots = new ArrayList<>();

         for (int i = 0; i < config.colors.size(); i++) {
            slots.add("Farbe " + (i + 1));
         }

         if (!slots.isEmpty()) {
            target.addMirrored(
               JoruSettingsMirror.mode(
                  "Aktiver Farbplatz",
                  "Welcher Farbplatz des Kreuzes bearbeitet wird",
                  () -> slots.get(Math.max(0, Math.min(slots.size() - 1, config.selectedIndex))),
                  value -> {
                     config.select(Math.max(0, slots.indexOf(value)));
                     CrosshairClient.restartAnimation();
                  },
                  slots,
                  JoruMirrorCombat::saveCrosshair
               )
            );
            target.addMirrored(
               JoruSettingsMirror.color(
                  "Gewählte Grundfarbe",
                  "Farbe des aktiven Farbplatzes",
                  () -> config.colors.get(Math.max(0, Math.min(config.colors.size() - 1, config.selectedIndex))) & 16777215,
                  value -> {
                     int index = Math.max(0, Math.min(config.colors.size() - 1, config.selectedIndex));
                     config.colors.set(index, value & 16777215);
                     CrosshairClient.restartAnimation();
                  },
                  JoruMirrorCombat::saveCrosshair
               )
            );
         }

         target.addMirrored(
            JoruSettingsMirror.mode(
               "Farbmodus", "Farbverlauf über alle Farbplätze oder eine Einzelfarbe", () -> config.animate ? "Farbverlauf" : "Einzelfarbe", value -> {
                  config.animate = "Farbverlauf".equals(value);
                  CrosshairClient.restartAnimation();
               }, List.of("Farbverlauf", "Einzelfarbe"), JoruMirrorCombat::saveCrosshair
            )
         );
         target.addMirrored(
            JoruSettingsMirror.bool(
               "Farbe bei Spieler in Schlagreichweite",
               "Färbt das Kreuz, wenn ein Spieler in Reichweite ist",
               () -> config.onlyWhenTargetingPlayer,
               value -> config.onlyWhenTargetingPlayer = value,
               JoruMirrorCombat::saveCrosshair
            )
         );
         target.addMirrored(
            JoruSettingsMirror.color(
               "Farbe in Schlagreichweite",
               "Kreuzfarbe, wenn ein Spieler in Reichweite ist",
               () -> config.rangeColor & 16777215,
               value -> config.rangeColor = value & 16777215,
               JoruMirrorCombat::saveCrosshair
            )
         );
         target.addMirrored(
            JoruSettingsMirror.bool(
               "Eigene Farbe nach Spielertreffer",
               "Färbt das Kreuz nach einem Treffer auf einen Spieler",
               () -> config.hitColorEnabled,
               value -> config.hitColorEnabled = value,
               JoruMirrorCombat::saveCrosshair
            )
         );
         target.addMirrored(
            JoruSettingsMirror.color(
               "Farbe nach Spielertreffer",
               "Kreuzfarbe nach einem Treffer auf einen Spieler",
               () -> config.hitColor & 16777215,
               value -> config.hitColor = value & 16777215,
               JoruMirrorCombat::saveCrosshair
            )
         );
         target.addMirrored(
            JoruSettingsMirror.num(
               "Farbdurchlauf (Sekunden)",
               "Dauer eines vollen Durchlaufs durch die Farbplätze",
               () -> config.cycleSeconds,
               value -> config.cycleSeconds = value,
               0.5,
               10.0,
               0.5,
               JoruMirrorCombat::saveCrosshair
            )
         );
      }
   }

   private static void saveCrosshair() {
      try {
         CrosshairClient.saveOrThrow();
      } catch (Throwable var1) {
         System.out.println("[OctoClient] could not save the crosshair settings: " + var1);
      }
   }

   private static void hitColor(JoruAdapter target) {
      HitColorSettings settings = HitColorClient.settings();
      if (settings != null) {
         target.addMirrored(
            JoruSettingsMirror.color(
               "Farbe",
               "Trefferfarbe, die auf getroffenen Spielern liegt",
               () -> settings.color & 16777215,
               value -> settings.color = value & 16777215,
               JoruMirrorCombat::saveHitColor
            )
         );
         target.addMirrored(
            JoruSettingsMirror.numInt(
               "Stärke",
               "Deckkraft der Trefferfarbe in Prozent",
               () -> settings.strength,
               value -> settings.strength = value,
               0,
               100,
               1,
               JoruMirrorCombat::saveHitColor
            )
         );
         target.addMirrored(
            JoruSettingsMirror.bool(
               "Rüstung mitfärben",
               "Färbt die Rüstung eines getroffenen Spielers mit",
               () -> settings.tintArmor,
               value -> settings.tintArmor = value,
               JoruMirrorCombat::saveHitColor
            )
         );
      }
   }

   private static void saveHitColor() {
      try {
         HitColorClient.saveOrThrow();
      } catch (Throwable var1) {
         System.out.println("[OctoClient] could not save the hit color settings: " + var1);
      }
   }

   private static void fightPreset(JoruAdapter target) {
      FightKitState state = FightKitClient.STATE;
      if (state != null) {
         PresetRepository repository = state.repository();
         if (repository != null) {
            target.addMirrored(JoruSettingsMirror.mode("Aktives Preset", "Preset, gegen das die Ausrüstung verglichen wird", () -> {
               for (Preset preset : repository.all()) {
                  if (preset.id != null && preset.id.equals(repository.activeId())) {
                     return preset.name;
                  }
               }

               return "Kein Preset";
            }, value -> {
               if ("Kein Preset".equals(value)) {
                  repository.setActive(null);
               } else {
                  for (Preset preset : repository.all()) {
                     if (preset.name != null && preset.name.equals(value)) {
                        repository.setActive(preset.id);
                        return;
                     }
                  }
               }
            }, presetNames(repository), () -> {
            }));
            target.addMirrored(
               JoruSettingsMirror.bool(
                  "Liste fehlender Items anzeigen",
                  "Zeigt an, welche Items des Presets fehlen",
                  repository::showMissingList,
                  value -> repository.setShowMissingList(value),
                  () -> {
                  }
               )
            );
         }
      }
   }

   private static List<String> presetNames(PresetRepository repository) {
      List<String> names = new ArrayList<>();
      names.add("Kein Preset");

      for (Preset preset : repository.all()) {
         if (preset.name != null && !preset.name.isEmpty()) {
            names.add(preset.name);
         }
      }

      return names;
   }

   private static void tooltips(JoruAdapter target) {
      target.addMirrored(
         JoruSettingsMirror.bool(
            "Haltbarkeit",
            "Zeigt die Haltbarkeit von Werkzeugen im Tooltip",
            () -> StudioPrefs.flag("tools.durability", true),
            value -> StudioPrefs.set("tools.durability", value),
            () -> {
            }
         )
      );
      target.addMirrored(
         JoruSettingsMirror.bool(
            "Haltbarkeit in Prozent",
            "Zeigt die Haltbarkeit als Prozentwert statt als Zahl",
            () -> StudioPrefs.flag("tools.percent", true),
            value -> StudioPrefs.set("tools.percent", value),
            () -> {
            }
         )
      );
      target.addMirrored(
         JoruSettingsMirror.bool(
            "Amboss-Vorarbeit",
            "Zeigt die benötigte Amboss-Vorarbeit im Tooltip",
            () -> StudioPrefs.flag("tools.anvil", false),
            value -> StudioPrefs.set("tools.anvil", value),
            () -> {
            }
         )
      );
      target.addMirrored(
         JoruSettingsMirror.bool(
            "Item-ID", "Zeigt die Item-ID im Tooltip", () -> StudioPrefs.flag("tools.id", false), value -> StudioPrefs.set("tools.id", value), () -> {
            }
         )
      );
   }

   private static void fakeCheck(JoruAdapter target) {
      JoruFakeCheckClient client = JoruFakeCheckClient.get();
      if (client != null && client.config() != null) {
         FakeCheckConfig config = client.config();
         target.addMirrored(
            JoruSettingsMirror.bool("Warnungen im Chat", "Meldet bekannte Fake-Namen im Chat", config::chatWarnings, config::setChatWarnings, client::save)
         );
         target.addMirrored(
            JoruSettingsMirror.bool(
               "Hinweise an Namensschildern", "Markiert bekannte Fake-Namen über dem Spieler", config::nameTags, config::setNameTags, client::save
            )
         );
         target.addMirrored(
            JoruSettingsMirror.bool(
               "TPA bei [FAKE] bestätigen",
               "Bestätigt TPA-Anfragen an bekannte Fake-Namen nicht automatisch",
               config::blockTeleport,
               config::setBlockTeleport,
               client::save
            )
         );
         target.addMirrored(
            JoruSettingsMirror.bool(
               "Payments bei [FAKE] bestätigen",
               "Bestätigt Payment-Anfragen an bekannte Fake-Namen nicht automatisch",
               config::blockPayments,
               config::setBlockPayments,
               client::save
            )
         );
      }
   }
}
