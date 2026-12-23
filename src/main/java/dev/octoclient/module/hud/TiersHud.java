package dev.octoclient.module.hud;

import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.PlayerTeam;

public class TiersHud extends HudModule {
   private final NumberSetting range = new NumberSetting("Range", "Maximum distance to show players", 32.0, 4.0, 128.0, 1.0);
   private final NumberSetting maxPlayers = new NumberSetting("Maximum Players", "Maximum number of entries", 5.0, 1.0, 12.0, 1.0);
   private final BooleanSetting showUnranked = new BooleanSetting("Show Unranked", "Include players without a scoreboard prefix", false);

   public TiersHud() {
      super("Tiers", "Show nearby players' scoreboard rank or tier prefixes", 'T');
      this.addSetting(this.range);
      this.addSetting(this.maxPlayers);
      this.addSetting(this.showUnranked);
      this.x = 10.0F;
      this.y = 185.0F;
   }

   @Override
   public void render(HudDrawContext ctx, float tickDelta) {
      if (ctx.mc.player != null && ctx.mc.level != null) {
         double limit = this.range.getSnapped();
         List<Player> players = new ArrayList<>();

         for (Entity entity : ctx.mc.level.entitiesForRendering()) {
            if (entity instanceof Player) {
               Player player = (Player)entity;
               if (player != ctx.mc.player && ctx.mc.player.distanceToSqr(player) <= limit * limit) {
                  PlayerTeam team = ctx.mc.level.getScoreboard().getPlayersTeam(player.getScoreboardName());
                  if (this.showUnranked.isEnabled() || team != null && !team.getPlayerPrefix().getString().isBlank()) {
                     players.add(player);
                  }
               }
            }
         }

         players.sort(Comparator.comparingDouble(ctx.mc.player::distanceToSqr));
         if (players.size() > this.maxPlayers.getInt()) {
            players = players.subList(0, this.maxPlayers.getInt());
         }

         List<String> rows = new ArrayList<>();
         rows.add("Nearby Tiers");

         for (Player player : players) {
            PlayerTeam team = ctx.mc.level.getScoreboard().getPlayersTeam(player.getScoreboardName());
            String tier = team != null && !team.getPlayerPrefix().getString().isBlank() ? team.getPlayerPrefix().getString().trim() : "Unranked";
            rows.add(tier + " " + player.getName().getString());
         }

         if (players.isEmpty()) {
            rows.add("No ranked players");
         }

         int pad = 7;
         int rowHeight = 13;
         int textWidth = rows.stream().mapToInt(ctx::textWidth).max().orElse(70);
         int panelWidth = textWidth + pad * 2 + 12;
         int panelHeight = pad * 2 + rows.size() * rowHeight + 2;
         this.width = (float)panelWidth;
         this.height = (float)panelHeight;
         this.pxPanel(ctx, (int)this.x, (int)this.y, panelWidth, panelHeight);
         pxIcon(ctx, "armor", this.x + (float)pad + 4.0F, this.y + (float)pad + 4.0F, 9.0F, this.color());
         pxText(ctx, rows.get(0), this.x + (float)pad + 12.0F, this.y + (float)pad, this.color());
         ctx.fill(this.x + (float)pad, this.y + (float)pad + 11.0F, this.x + (float)panelWidth - (float)pad, this.y + (float)pad + 12.0F, PX_DIVIDER);
         float textY = this.y + (float)pad + 12.0F + 2.0F;

         for (int i = 1; i < rows.size(); i++) {
            pxText(ctx, rows.get(i), this.x + (float)pad + 12.0F, textY + 1.0F, players.isEmpty() ? PX_LABEL : PX_TEXT);
            textY += (float)rowHeight;
         }
      } else {
         this.width = 70.0F;
         this.height = 18.0F;
      }
   }
}
