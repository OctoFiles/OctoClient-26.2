package dev.octoclient.module.render;

import dev.octoclient.util.KeyState;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import dev.octoclient.mixin.KeyMappingAccessor;
import dev.octoclient.module.Module;
import dev.octoclient.module.hud.Friends;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.network.PartyRoster;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;

public class TabEditor extends Module implements Module.Tickable {
   private static final int SELF_BACKGROUND = 1448498774;
   private static final int FRIENDS_BACKGROUND = 1140850688;
   private static final int PARTY_BACKGROUND = -1600106374;
   private static final int MAX_TAB_ENTRIES = 80;
   private static TabEditor instance;
   private final BooleanSetting toggleTab = new BooleanSetting("Toggle Tab", "Press TAB to keep the player list open instead of holding it", false);
   private final BooleanSetting disableHeader = new BooleanSetting("Disable Header", "Hide the server's header line above the player list", false);
   private final BooleanSetting disableFooter = new BooleanSetting("Disable Footer", "Hide the server's footer line below the player list", false);
   private final BooleanSetting disablePlayerHead = new BooleanSetting("Disable Player Head", "Hide the player faces in the list", false);
   private final BooleanSetting nameShadow = new BooleanSetting("Name Shadow", "Draw a drop shadow behind the names", true);
   private final BooleanSetting moveSelfToTop = new BooleanSetting("Move Self To Top", "Put your own row first", false);
   private final BooleanSetting highlightSelf = new BooleanSetting("Highlight Self", "Tint your own row", false);
   private final ColorSetting selfBackgroundColor = new ColorSetting("Self Background Color", "Row color for your own entry", 1448498774);
   private final BooleanSetting highlightFriends = new BooleanSetting("Highlight Friends", "Tint the rows of players on your friend list", true);
   private final ColorSetting friendsBackgroundColor = new ColorSetting("Friends Background Color", "Row color for friends", 1140850688);
   private final BooleanSetting highlightPartyMembers = new BooleanSetting("Highlight Party Members", "Tint the rows of launcher party members", true);
   private final ColorSetting partyBackgroundColor = new ColorSetting("Party Background Color", "Row color for party members", -1600106374);
   private final BooleanSetting hidePing = new BooleanSetting("Hide Ping", "Hide the ping bars in the player list", false);
   private final BooleanSetting showPingAsNumber = new BooleanSetting("Show Ping As Number", "Draw the latency in ms instead of the ping bars", false);
   private boolean tabToggled;
   private boolean keyWasHeld;
   private List<PlayerInfo> shownEntries = List.of();
   private int slotIndex;

   public TabEditor() {
      super("Tab Editor", "Hide, reorder and tint rows in the player list", 'T');
      this.addSetting(this.toggleTab);
      this.addSetting(this.disableHeader);
      this.addSetting(this.disableFooter);
      this.addSetting(this.disablePlayerHead);
      this.addSetting(this.nameShadow);
      this.addSetting(this.moveSelfToTop);
      this.addSetting(this.highlightSelf);
      this.addSetting(this.selfBackgroundColor);
      this.addSetting(this.highlightFriends);
      this.addSetting(this.friendsBackgroundColor);
      this.addSetting(this.highlightPartyMembers);
      this.addSetting(this.partyBackgroundColor);
      this.addSetting(this.hidePing);
      this.addSetting(this.showPingAsNumber);
      instance = this;
   }

   private static boolean active() {
      return instance != null && instance.isEnabled();
   }

   public static boolean hidesHeader() {
      return active() && instance.disableHeader.isEnabled();
   }

   public static boolean hidesFooter() {
      return active() && instance.disableFooter.isEnabled();
   }

   public static boolean showsPlayerHeads(boolean vanilla) {
      return vanilla && (!active() || !instance.disablePlayerHead.isEnabled());
   }

   public static boolean drawsNameShadow() {
      return !active() || instance.nameShadow.isEnabled();
   }

   public static boolean hidesPing() {
      return active() && instance.hidePing.isEnabled();
   }

   public static boolean showsPingAsNumber() {
      return active() && instance.showPingAsNumber.isEnabled();
   }

   public static List<PlayerInfo> arrangeEntries(List<PlayerInfo> entries) {
      if (instance == null) {
         return entries;
      } else {
         List<PlayerInfo> arranged = active() && instance.moveSelfToTop.isEnabled() ? withSelfFirst(entries) : entries;
         instance.shownEntries = arranged;
         instance.slotIndex = 0;
         return arranged;
      }
   }

   public static int slotBackground(int vanilla) {
      if (instance != null && active()) {
         List<PlayerInfo> entries = instance.shownEntries;
         int index = instance.slotIndex++;
         if (index >= entries.size()) {
            return vanilla;
         } else {
            int color = instance.highlightColor(entries.get(index));
            return color == 0 ? vanilla : color;
         }
      } else {
         return vanilla;
      }
   }

   public static boolean isPlayerListKeyDown(KeyMapping key, boolean held) {
      Minecraft minecraft = Minecraft.getInstance();
      if (instance == null || minecraft == null || minecraft.options == null || key != minecraft.options.keyPlayerList) {
         return held;
      } else if (active() && instance.toggleTab.isEnabled()) {
         return instance.tabToggled;
      } else {
         instance.tabToggled = false;
         return held;
      }
   }

   @Override
   public void onTick(Minecraft client) {
      if (!this.toggleTab.isEnabled() || client.options == null || client.player == null) {
         this.keyWasHeld = false;
         this.tabToggled = false;
      } else if (client.gui.screen() != null) {
         this.keyWasHeld = false;
         this.tabToggled = false;
      } else {
         Key bound = ((KeyMappingAccessor)client.options.keyPlayerList).octoclient$getKey();
         boolean down = bound != null && !bound.equals(InputConstants.UNKNOWN) && KeyState.isDown(bound.getValue());
         if (down && !this.keyWasHeld) {
            this.tabToggled = !this.tabToggled;
         }

         this.keyWasHeld = down;
      }
   }

   @Override
   protected void onDisable() {
      this.tabToggled = false;
      this.keyWasHeld = false;
      this.shownEntries = List.of();
      this.slotIndex = 0;
   }

   private int highlightColor(PlayerInfo info) {
      UUID id = info.getProfile().id();
      String name = info.getProfile().name();
      Minecraft minecraft = Minecraft.getInstance();
      if (this.highlightSelf.isEnabled() && minecraft.player != null && id.equals(minecraft.player.getUUID())) {
         return this.selfBackgroundColor.getValue();
      } else if (this.highlightPartyMembers.isEnabled() && PartyRoster.contains(name, id)) {
         return this.partyBackgroundColor.getValue();
      } else {
         return this.highlightFriends.isEnabled() && Friends.isFriend(name) ? this.friendsBackgroundColor.getValue() : 0;
      }
   }

   private static List<PlayerInfo> withSelfFirst(List<PlayerInfo> entries) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.player == null) {
         return entries;
      } else {
         UUID self = minecraft.player.getUUID();

         for (int i = 0; i < entries.size(); i++) {
            if (self.equals(entries.get(i).getProfile().id())) {
               if (i == 0) {
                  return entries;
               }

               List<PlayerInfo> arranged = new ArrayList<>(entries.size());
               arranged.add(entries.get(i));

               for (int j = 0; j < entries.size(); j++) {
                  if (j != i) {
                     arranged.add(entries.get(j));
                  }
               }

               return arranged.size() > 80 ? arranged.subList(0, 80) : arranged;
            }
         }

         return entries;
      }
   }
}
