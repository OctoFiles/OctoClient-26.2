package com.nnpg.glazed;

import com.nnpg.glazed.antivanish.AntiVanish;
import com.nnpg.glazed.antivanish.WatchingEffect;
import com.nnpg.glazed.commands.DeathPosCommand;
import com.nnpg.glazed.modules.esp.AdvancedStashFinder;
import com.nnpg.glazed.modules.esp.AmethystESP;
import com.nnpg.glazed.modules.esp.BedrockVoidESP;
import com.nnpg.glazed.modules.esp.BeehiveESP;
import com.nnpg.glazed.modules.esp.BlockNotifier;
import com.nnpg.glazed.modules.esp.ChunkFinder;
import com.nnpg.glazed.modules.esp.CollectibleESP;
import com.nnpg.glazed.modules.esp.CoveredHole;
import com.nnpg.glazed.modules.esp.DeepslateESP;
import com.nnpg.glazed.modules.esp.DripstoneESP;
import com.nnpg.glazed.modules.esp.DrownedTridentESP;
import com.nnpg.glazed.modules.esp.HoleTunnelStairsESP;
import com.nnpg.glazed.modules.esp.InvisESP;
import com.nnpg.glazed.modules.esp.KelpESP;
import com.nnpg.glazed.modules.esp.LamaESP;
import com.nnpg.glazed.modules.esp.LightESP;
import com.nnpg.glazed.modules.esp.OneByOneHoles;
import com.nnpg.glazed.modules.esp.PillagerESP;
import com.nnpg.glazed.modules.esp.PistonESP;
import com.nnpg.glazed.modules.esp.RegionMap;
import com.nnpg.glazed.modules.esp.RotatedDeepslateESP;
import com.nnpg.glazed.modules.esp.SkeletonESP;
import com.nnpg.glazed.modules.esp.SpawnerNotifier;
import com.nnpg.glazed.modules.esp.SweetBerryESP;
import com.nnpg.glazed.modules.esp.VillagerESP;
import com.nnpg.glazed.modules.esp.VineESP;
import com.nnpg.glazed.modules.esp.WanderingESP;
import com.nnpg.glazed.modules.main.AHSell;
import com.nnpg.glazed.modules.main.AdminHud;
import com.nnpg.glazed.modules.main.AdminList;
import com.nnpg.glazed.modules.main.AutoPearlChain;
import com.nnpg.glazed.modules.main.AutoRelog;
import com.nnpg.glazed.modules.main.AutoSell;
import com.nnpg.glazed.modules.main.AutoSpawnerSell;
import com.nnpg.glazed.modules.main.BackgroundSwitcher;
import com.nnpg.glazed.modules.main.ChestAndShulkerStealer;
import com.nnpg.glazed.modules.main.CoordSnapper;
import com.nnpg.glazed.modules.main.EmergencyOrder;
import com.nnpg.glazed.modules.main.EmergencySeller;
import com.nnpg.glazed.modules.main.FakeBanScreen;
import com.nnpg.glazed.modules.main.FakePay;
import com.nnpg.glazed.modules.main.FakeScoreboard;
import com.nnpg.glazed.modules.main.GlazedFreecam;
import com.nnpg.glazed.modules.main.GlazedFreelook;
import com.nnpg.glazed.modules.main.GodTrident;
import com.nnpg.glazed.modules.main.HideScoreboard;
import com.nnpg.glazed.modules.main.HomeMethod;
import com.nnpg.glazed.modules.main.HomeReset;
import com.nnpg.glazed.modules.main.InvSell;
import com.nnpg.glazed.modules.main.NoBlockInteract;
import com.nnpg.glazed.modules.main.OrderDropper;
import com.nnpg.glazed.modules.main.PearlMethod;
import com.nnpg.glazed.modules.main.PlayerBypass;
import com.nnpg.glazed.modules.main.PlayerDetection;
import com.nnpg.glazed.modules.main.PremiumTunnelBaseFinder;
import com.nnpg.glazed.modules.main.RTPBaseFinder;
import com.nnpg.glazed.modules.main.RTPEndBaseFinder;
import com.nnpg.glazed.modules.main.RTPNetherBaseFinder;
import com.nnpg.glazed.modules.main.RTPer;
import com.nnpg.glazed.modules.main.RainNoti;
import com.nnpg.glazed.modules.main.ShulkerDropper;
import com.nnpg.glazed.modules.main.SpawnerDropper;
import com.nnpg.glazed.modules.main.SpawnerOrder;
import com.nnpg.glazed.modules.main.SpawnerProtect;
import com.nnpg.glazed.modules.main.SpotifyHud;
import com.nnpg.glazed.modules.main.SwingSpeed;
import com.nnpg.glazed.modules.main.TabDetector;
import com.nnpg.glazed.modules.main.TpaMacro;
import com.nnpg.glazed.modules.main.UdRelog;
import com.nnpg.glazed.modules.pvp.AimAssist;
import com.nnpg.glazed.modules.pvp.AnchorMacro;
import com.nnpg.glazed.modules.pvp.AntiTrap;
import com.nnpg.glazed.modules.pvp.AutoDoubleHand;
import com.nnpg.glazed.modules.pvp.AutoInvTotem;
import com.nnpg.glazed.modules.pvp.CrystalMacro;
import com.nnpg.glazed.modules.pvp.HoverTotem;
import com.nnpg.glazed.modules.pvp.KeyPearl;
import com.nnpg.glazed.modules.pvp.LungeMacro;
import com.nnpg.glazed.modules.pvp.ShieldBreaker;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.addons.MeteorAddon;
import meteordevelopment.meteorclient.commands.Commands;
import meteordevelopment.meteorclient.events.game.GameJoinedEvent;
import meteordevelopment.meteorclient.events.game.GameLeftEvent;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.orbit.EventHandler;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class GlazedAddon extends MeteorAddon {
   public static final Category CATEGORY = new Category("Glazed", () -> new ItemStack(Items.CAKE));
   public static final Category esp = new Category("Glazed ESP ", () -> new ItemStack(Items.VINE));
   public static final Category pvp = new Category("Glazed PVP", () -> new ItemStack(Items.DIAMOND_SWORD));
   public static final String VERSION = resolveVersion();
   public static final String VERSION_CHECK_URL = "https://glazedclient.com/versions/normal26.2.txt";

   @Override
   public void onInitialize() {
      MeteorClient.EVENT_BUS.subscribe(WatchingEffect.get());
      Commands.add(new DeathPosCommand());
      Modules.get().add(new AdvancedStashFinder());
      Modules.get().add(new AmethystESP());
      Modules.get().add(new BedrockVoidESP());
      Modules.get().add(new BeehiveESP());
      Modules.get().add(new BlockNotifier());
      Modules.get().add(new ChunkFinder());
      Modules.get().add(new CollectibleESP());
      Modules.get().add(new CoveredHole());
      Modules.get().add(new DeepslateESP());
      Modules.get().add(new DrownedTridentESP());
      Modules.get().add(new DripstoneESP());
      Modules.get().add(new HoleTunnelStairsESP());
      Modules.get().add(new InvisESP());
      Modules.get().add(new KelpESP());
      Modules.get().add(new LamaESP());
      Modules.get().add(new LightESP());
      Modules.get().add(new OneByOneHoles());
      Modules.get().add(new PillagerESP());
      Modules.get().add(new PistonESP());
      Modules.get().add(new RegionMap());
      Modules.get().add(new RotatedDeepslateESP());
      Modules.get().add(new SkeletonESP());
      Modules.get().add(new SweetBerryESP());
      Modules.get().add(new SpawnerNotifier());
      Modules.get().add(new VillagerESP());
      Modules.get().add(new VineESP());
      Modules.get().add(new WanderingESP());
      Modules.get().add(new AHSell());
      Modules.get().add(new AdminHud());
      Modules.get().add(new AntiVanish());
      Modules.get().add(new AdminList());
      Modules.get().add(new PearlMethod());
      Modules.get().add(new HomeMethod());
      Modules.get().add(new SwingSpeed());
      Modules.get().add(new FakeBanScreen());
      Modules.get().add(new BackgroundSwitcher());
      Modules.get().add(new AutoRelog());
      Modules.get().add(new AutoPearlChain());
      Modules.get().add(new AutoSell());
      Modules.get().add(new AutoSpawnerSell());
      Modules.get().add(new ChestAndShulkerStealer());
      Modules.get().add(new CoordSnapper());
      Modules.get().add(new EmergencyOrder());
      Modules.get().add(new EmergencySeller());
      Modules.get().add(new FakePay());
      Modules.get().add(new FakeScoreboard());
      Modules.get().add(new GlazedFreecam());
      Modules.get().add(new GlazedFreelook());
      Modules.get().add(new GodTrident());
      Modules.get().add(new HideScoreboard());
      Modules.get().add(new HomeReset());
      Modules.get().add(new InvSell());
      Modules.get().add(new NoBlockInteract());
      Modules.get().add(new OrderDropper());
      Modules.get().add(new PlayerBypass());
      Modules.get().add(new PlayerDetection());
      Modules.get().add(new PremiumTunnelBaseFinder());
      Modules.get().add(new RTPBaseFinder());
      Modules.get().add(new RTPEndBaseFinder());
      Modules.get().add(new RTPNetherBaseFinder());
      Modules.get().add(new RTPer());
      Modules.get().add(new RainNoti());
      Modules.get().add(new ShulkerDropper());
      Modules.get().add(new SpawnerDropper());
      Modules.get().add(new SpawnerOrder());
      Modules.get().add(new SpawnerProtect());
      Modules.get().add(new SpotifyHud());
      Modules.get().add(new TabDetector());
      Modules.get().add(new TpaMacro());
      Modules.get().add(new UdRelog());
      Modules.get().add(new AimAssist());
      Modules.get().add(new AnchorMacro());
      Modules.get().add(new AntiTrap());
      Modules.get().add(new AutoDoubleHand());
      Modules.get().add(new AutoInvTotem());
      Modules.get().add(new CrystalMacro());
      Modules.get().add(new HoverTotem());
      Modules.get().add(new KeyPearl());
      Modules.get().add(new LungeMacro());
      Modules.get().add(new ShieldBreaker());
   }

   @EventHandler
   private void onGameJoined(GameJoinedEvent event) {
      MyScreen.checkVersionOnServerJoin();
   }

   @EventHandler
   private void onGameLeft(GameLeftEvent event) {
      MyScreen.resetSessionCheck();
   }

   @Override
   public void onRegisterCategories() {
      Modules.registerCategory(CATEGORY);
      Modules.registerCategory(esp);
      Modules.registerCategory(pvp);
   }

   @Override
   public String getPackage() {
      return "com.nnpg.glazed";
   }

   private static String resolveVersion() {
      return FabricLoader.getInstance().getModContainer("octoclient").map(container -> container.getMetadata().getVersion().getFriendlyString()).map(full -> {
         int marker = full.lastIndexOf("-n-");
         return marker >= 0 ? full.substring(marker + 3) : full;
      }).orElse("0");
   }
}
