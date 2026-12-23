package com.nnpg.glazed.modules.main;

import com.nnpg.glazed.GlazedAddon;
import com.nnpg.glazed.utils.MoneyFmt;
import java.util.ArrayList;
import java.util.List;
import meteordevelopment.meteorclient.events.game.GameJoinedEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.chat.numbers.BlankFormat;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.ScoreAccess;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;
import net.minecraft.world.scores.criteria.ObjectiveCriteria.RenderType;

public class FakeScoreboard extends Module {
   private static final String OBJECTIVE = "glazed_fakesb";
   private static final String TEAM_PREFIX = "glazed_sb_";
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final SettingGroup sgLines = this.settings.createGroup("Lines");
   private final Setting<String> title = this.sgGeneral
      .add(new StringSetting.Builder().name("title").description("Text at the top of the board.").defaultValue("Glazed").build());
   private final Setting<Boolean> showMoney = this.sgLines.add(new BoolSetting.Builder().name("money").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<String> money = this.sgLines
      .add(new StringSetting.Builder().name("money-amount").defaultValue("discord.gg").visible(this.showMoney::get).build());
   private final Setting<Boolean> showShards = this.sgLines.add(new BoolSetting.Builder().name("shards").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<String> shards = this.sgLines
      .add(new StringSetting.Builder().name("shards-amount").defaultValue("/glazed").visible(this.showShards::get).build());
   private final Setting<Boolean> showKills = this.sgLines.add(new BoolSetting.Builder().name("kills").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<String> kills = this.sgLines
      .add(new StringSetting.Builder().name("kills-amount").defaultValue("nnpg").visible(this.showKills::get).build());
   private final Setting<Boolean> showDeaths = this.sgLines.add(new BoolSetting.Builder().name("deaths").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<String> deaths = this.sgLines
      .add(new StringSetting.Builder().name("deaths-amount").defaultValue("ar3").visible(this.showDeaths::get).build());
   private final Setting<Boolean> showPlaytime = this.sgLines.add(new BoolSetting.Builder().name("playtime").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<String> playtime = this.sgLines
      .add(new StringSetting.Builder().name("playtime-amount").defaultValue("67").visible(this.showPlaytime::get).build());
   private Objective ours;
   private Objective serverBoard;
   private final List<String> teams = new ArrayList<>();
   private long lastRefresh;

   public FakeScoreboard() {
      super(GlazedAddon.CATEGORY, "fake-scoreboard", "Replaces the sidebar with your own numbers.");
   }

   @Override
   public void onActivate() {
      this.lastRefresh = 0L;
      this.rebuild();
   }

   @Override
   public void onDeactivate() {
      this.teardown();
   }

   @EventHandler
   private void onGameJoined(GameJoinedEvent event) {
      this.ours = null;
      this.serverBoard = null;
      this.teams.clear();
      this.lastRefresh = 0L;
   }

   @EventHandler
   private void onTick(TickEvent.Post event) {
      long now = System.currentTimeMillis();
      if (now - this.lastRefresh >= 1000L) {
         this.lastRefresh = now;
         this.rebuild();
      }
   }

   public void refresh() {
      this.lastRefresh = 0L;
   }

   private void rebuild() {
      if (this.mc.level != null && this.mc.player != null) {
         Scoreboard board = this.mc.level.getScoreboard();
         Objective current = board.getDisplayObjective(DisplaySlot.SIDEBAR);
         if (current != null && !"glazed_fakesb".equals(current.getName())) {
            this.serverBoard = current;
         }

         this.dropTeams(board);
         Objective old = board.getObjective("glazed_fakesb");
         if (old != null) {
            try {
               board.removeObjective(old);
            } catch (Exception var11) {
            }
         }

         this.ours = board.addObjective("glazed_fakesb", ObjectiveCriteria.DUMMY, this.white(this.title.get()), RenderType.INTEGER, false, BlankFormat.INSTANCE);
         board.setDisplayObjective(DisplaySlot.SIDEBAR, this.ours);
         List<MutableComponent> lines = this.buildLines();

         for (int i = 0; i < lines.size(); i++) {
            String name = "glazed_sb_" + i;
            this.teams.add(name);
            PlayerTeam team = board.getPlayerTeam(name);
            if (team != null) {
               board.removePlayerTeam(team);
            }

            team = board.addPlayerTeam(name);
            team.setPlayerPrefix(lines.get(i));
            String holder = "§" + Integer.toHexString(i);
            ScoreHolder scoreHolder = ScoreHolder.forNameOnly(holder);
            board.resetSinglePlayerScore(scoreHolder, this.ours);
            ScoreAccess score = board.getOrCreatePlayerScore(scoreHolder, this.ours);
            score.set(lines.size() - i);
            board.addPlayerToTeam(holder, team);
         }
      }
   }

   private List<MutableComponent> buildLines() {
      List<MutableComponent> lines = new ArrayList<>();
      if (this.showMoney.get()) {
         lines.add(this.colored("$ ", 65280).append(this.white(this.displayedMoney())));
      }

      if (this.showShards.get()) {
         lines.add(this.colored("★ ", 10814460).append(this.white(this.shards.get())));
      }

      if (this.showKills.get()) {
         lines.add(this.colored("\ud83d\udde1 ", 16711680).append(this.white(this.kills.get())));
      }

      if (this.showDeaths.get()) {
         lines.add(this.colored("☠ ", 16545539).append(this.white(this.deaths.get())));
      }

      if (this.showPlaytime.get()) {
         lines.add(this.colored("⌚ ", 16770560).append(this.white(this.playtime.get())));
      }

      if (lines.isEmpty()) {
         lines.add(Component.literal(" "));
      }

      return lines;
   }

   private String displayedMoney() {
      Double base = MoneyFmt.parse(this.money.get());
      if (base == null) {
         return this.money.get();
      } else {
         FakePay pay = Modules.get().get(FakePay.class);
         double spent = pay != null && pay.isActive() && pay.removesFromScoreboard() ? pay.spentOffset() : 0.0;
         return MoneyFmt.format(Math.max(0.0, base - spent));
      }
   }

   private void teardown() {
      if (this.mc.level == null) {
         this.ours = null;
         this.teams.clear();
      } else {
         Scoreboard board = this.mc.level.getScoreboard();
         this.dropTeams(board);
         if (this.ours != null) {
            try {
               board.removeObjective(this.ours);
            } catch (Exception var6) {
            }

            this.ours = null;
         }

         Objective restore = null;
         if (this.serverBoard != null) {
            try {
               if (board.getObjective(this.serverBoard.getName()) != null) {
                  restore = this.serverBoard;
               }
            } catch (Exception var5) {
            }
         }

         try {
            board.setDisplayObjective(DisplaySlot.SIDEBAR, restore);
         } catch (Exception var4) {
         }

         this.serverBoard = null;
      }
   }

   private void dropTeams(Scoreboard board) {
      for (String name : this.teams) {
         try {
            PlayerTeam team = board.getPlayerTeam(name);
            if (team != null) {
               board.removePlayerTeam(team);
            }
         } catch (Exception var5) {
         }
      }

      this.teams.clear();
   }

   private MutableComponent colored(String text, int rgb) {
      return Component.literal(text).setStyle(Style.EMPTY.withColor(TextColor.fromRgb(rgb)));
   }

   private MutableComponent white(String text) {
      return this.colored(text, 16777215);
   }
}
