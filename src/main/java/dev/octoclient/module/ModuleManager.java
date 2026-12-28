package dev.octoclient.module;

import dev.octoclient.module.cosmetics.Accessory;
import dev.octoclient.module.cosmetics.AccessoryDesigns;
import dev.octoclient.module.cosmetics.Aura;
import dev.octoclient.module.cosmetics.AuraDesigns;
import dev.octoclient.module.cosmetics.Bandana;
import dev.octoclient.module.cosmetics.BandanaDesigns;
import dev.octoclient.module.cosmetics.Cape;
import dev.octoclient.module.cosmetics.CatalogCosmetic;
import dev.octoclient.module.cosmetics.ColoredName;
import dev.octoclient.module.cosmetics.CosmeticCatalog;
import dev.octoclient.module.cosmetics.CosmeticPart;
import dev.octoclient.module.cosmetics.Halo;
import dev.octoclient.module.cosmetics.Hat;
import dev.octoclient.module.cosmetics.HatDesign;
import dev.octoclient.module.cosmetics.HatDesigns;
import dev.octoclient.module.cosmetics.NameText;
import dev.octoclient.module.cosmetics.WingDesigns;
import dev.octoclient.module.cosmetics.Wings;
import dev.octoclient.module.hud.ArmorStatusHud;
import dev.octoclient.module.hud.ArraylistHud;
import dev.octoclient.module.hud.BossBar;
import dev.octoclient.module.hud.ClockHud;
import dev.octoclient.module.hud.ComboCounter;
import dev.octoclient.module.hud.CompassHud;
import dev.octoclient.module.hud.CoordsHud;
import dev.octoclient.module.hud.CpsHud;
import dev.octoclient.module.hud.CreatorCodeDashboard;
import dev.octoclient.module.hud.DayCounter;
import dev.octoclient.module.hud.DirectionHud;
import dev.octoclient.module.hud.FpsHud;
import dev.octoclient.module.hud.Friends;
import dev.octoclient.module.hud.HudModule;
import dev.octoclient.module.hud.ItemCounterHud;
import dev.octoclient.module.hud.JumpResetHud;
import dev.octoclient.module.hud.KeystrokesHud;
import dev.octoclient.module.hud.LightLevelHud;
import dev.octoclient.module.hud.MemoryHud;
import dev.octoclient.module.hud.MouseTracker;
import dev.octoclient.module.hud.MusaArmorHud;
import dev.octoclient.module.hud.PerformanceOverlay;
import dev.octoclient.module.hud.PingHud;
import dev.octoclient.module.hud.PingMarkers;
import dev.octoclient.module.hud.PotionHud;
import dev.octoclient.module.hud.ReachDisplay;
import dev.octoclient.module.hud.ResourcePackDisplay;
import dev.octoclient.module.hud.SaturationHud;
import dev.octoclient.module.hud.ServerInfoHud;
import dev.octoclient.module.hud.SessionHud;
import dev.octoclient.module.hud.ShieldHud;
import dev.octoclient.module.hud.ShieldStatusHud;
import dev.octoclient.module.hud.ShulkerPreview;
import dev.octoclient.module.hud.Skin3DHud;
import dev.octoclient.module.hud.SpeedHud;
import dev.octoclient.module.hud.SpotifyOverlay;
import dev.octoclient.module.hud.StatsHud;
import dev.octoclient.module.hud.TargetHud;
import dev.octoclient.module.hud.TiersHud;
import dev.octoclient.module.hud.TntTimerHud;
import dev.octoclient.module.hud.TpsHud;
import dev.octoclient.module.hud.UptimeHud;
import dev.octoclient.module.hud.Watermark;
import dev.octoclient.module.hud.Waypoints;
import dev.octoclient.module.integration.JoruAdapter;
import dev.octoclient.module.integration.MeteorAdapter;
import dev.octoclient.module.integration.NoRiskModules.NoRiskAdapter;
import dev.octoclient.module.port.PortedModule;
import dev.octoclient.module.port.PortedModules;
import dev.octoclient.module.render.ActionBar;
import dev.octoclient.module.render.ArrowTrail;
import dev.octoclient.module.render.BadOptimization;
import dev.octoclient.module.render.BlockOutlines;
import dev.octoclient.module.render.BorderlessFullscreen;
import dev.octoclient.module.render.ChatAnimations;
import dev.octoclient.module.render.ClearBackground;
import dev.octoclient.module.render.ColorSaturation;
import dev.octoclient.module.render.CustomCrosshair;
import dev.octoclient.module.render.FovChanger;
import dev.octoclient.module.render.FpsBoost;
import dev.octoclient.module.render.GlintColorizer;
import dev.octoclient.module.render.HealthIndicator;
import dev.octoclient.module.render.HideArmor;
import dev.octoclient.module.render.HitColor;
import dev.octoclient.module.render.Hitbox;
import dev.octoclient.module.render.ItemHighlighter;
import dev.octoclient.module.render.ItemModel;
import dev.octoclient.module.render.ItemPhysics;
import dev.octoclient.module.render.LowFire;
import dev.octoclient.module.render.MotionBlur;
import dev.octoclient.module.render.NameProtect;
import dev.octoclient.module.render.Nametags;
import dev.octoclient.module.render.NoAdvancement;
import dev.octoclient.module.render.NoBobbing;
import dev.octoclient.module.render.NoFog;
import dev.octoclient.module.render.NoFov;
import dev.octoclient.module.render.NoHurtCam;
import dev.octoclient.module.render.NoWeather;
import dev.octoclient.module.render.OldAnimations;
import dev.octoclient.module.render.PackTweaks;
import dev.octoclient.module.render.Particles;
import dev.octoclient.module.render.Scoreboard;
import dev.octoclient.module.render.ShinyPots;
import dev.octoclient.module.render.SideShield;
import dev.octoclient.module.render.SwingSpeed;
import dev.octoclient.module.render.TabEditor;
import dev.octoclient.module.render.TeamHighlight;
import dev.octoclient.module.render.TimeChanger;
import dev.octoclient.module.render.Tips;
import dev.octoclient.module.render.Titles;
import dev.octoclient.module.render.ToggleAnimations;
import dev.octoclient.module.render.Zoom;
import dev.octoclient.module.secret.AimAssist;
import dev.octoclient.module.secret.AirJump;
import dev.octoclient.module.secret.AnchorAura;
import dev.octoclient.module.secret.AnchorCharge;
import dev.octoclient.module.secret.AnchorDamage;
import dev.octoclient.module.secret.AnchorExplode;
import dev.octoclient.module.secret.AnchorMacro;
import dev.octoclient.module.secret.AnchorPlace;
import dev.octoclient.module.secret.AnchorPrediction;
import dev.octoclient.module.secret.AnchorSwitch;
import dev.octoclient.module.secret.AnchorTarget;
import dev.octoclient.module.secret.AntiAfk;
import dev.octoclient.module.secret.AntiBlind;
import dev.octoclient.module.secret.AntiCrash;
import dev.octoclient.module.secret.AntiFire;
import dev.octoclient.module.secret.AntiFreeze;
import dev.octoclient.module.secret.AntiHunger;
import dev.octoclient.module.secret.AntiKnockback;
import dev.octoclient.module.secret.AntiLevitation;
import dev.octoclient.module.secret.AntiPotion;
import dev.octoclient.module.secret.AntiSlowness;
import dev.octoclient.module.secret.AntiVoid;
import dev.octoclient.module.secret.AntiWeb;
import dev.octoclient.module.secret.AutoAnchor;
import dev.octoclient.module.secret.AutoArmor;
import dev.octoclient.module.secret.AutoBlock;
import dev.octoclient.module.secret.AutoClicker;
import dev.octoclient.module.secret.AutoCrystal;
import dev.octoclient.module.secret.AutoEat;
import dev.octoclient.module.secret.AutoFarm;
import dev.octoclient.module.secret.AutoFish;
import dev.octoclient.module.secret.AutoJump;
import dev.octoclient.module.secret.AutoMace;
import dev.octoclient.module.secret.AutoMine;
import dev.octoclient.module.secret.AutoTool;
import dev.octoclient.module.secret.AutoTotem;
import dev.octoclient.module.secret.AutoWalk;
import dev.octoclient.module.secret.AutoWeapon;
import dev.octoclient.module.secret.Backtrack;
import dev.octoclient.module.secret.Blink;
import dev.octoclient.module.secret.Breadcrumbs;
import dev.octoclient.module.secret.BuildAssist;
import dev.octoclient.module.secret.Chams;
import dev.octoclient.module.secret.ChestESP;
import dev.octoclient.module.secret.ChestStealer;
import dev.octoclient.module.secret.ChestSwap;
import dev.octoclient.module.secret.ChinaHat;
import dev.octoclient.module.secret.Criticals;
import dev.octoclient.module.secret.CrystalAntiTotem;
import dev.octoclient.module.secret.CrystalAura;
import dev.octoclient.module.secret.CrystalBreak;
import dev.octoclient.module.secret.CrystalDamage;
import dev.octoclient.module.secret.CrystalMacro;
import dev.octoclient.module.secret.CrystalOptimizer;
import dev.octoclient.module.secret.CrystalPlace;
import dev.octoclient.module.secret.CrystalPrediction;
import dev.octoclient.module.secret.CrystalRange;
import dev.octoclient.module.secret.CrystalRotation;
import dev.octoclient.module.secret.CrystalSurround;
import dev.octoclient.module.secret.CrystalSwitch;
import dev.octoclient.module.secret.CrystalTarget;
import dev.octoclient.module.secret.CrystalTrap;
import dev.octoclient.module.secret.EntityESP;
import dev.octoclient.module.secret.FastBow;
import dev.octoclient.module.secret.FastBreak;
import dev.octoclient.module.secret.FastPlace;
import dev.octoclient.module.secret.FastUse;
import dev.octoclient.module.secret.Fly;
import dev.octoclient.module.secret.Freecam;
import dev.octoclient.module.secret.GhostHand;
import dev.octoclient.module.secret.HighJump;
import dev.octoclient.module.secret.HoleESP;
import dev.octoclient.module.secret.InventoryMove;
import dev.octoclient.module.secret.ItemESP;
import dev.octoclient.module.secret.Jesus;
import dev.octoclient.module.secret.KillAura;
import dev.octoclient.module.secret.LongJump;
import dev.octoclient.module.secret.MaceAura;
import dev.octoclient.module.secret.MaceDamage;
import dev.octoclient.module.secret.MaceMacro;
import dev.octoclient.module.secret.MacePrediction;
import dev.octoclient.module.secret.MaceSwap;
import dev.octoclient.module.secret.MaceTarget;
import dev.octoclient.module.secret.MobESP;
import dev.octoclient.module.secret.MultiAura;
import dev.octoclient.module.secret.NoBreakDelay;
import dev.octoclient.module.secret.NoFall;
import dev.octoclient.module.secret.NoSlow;
import dev.octoclient.module.secret.Nuker;
import dev.octoclient.module.secret.PacketMine;
import dev.octoclient.module.secret.Phase;
import dev.octoclient.module.secret.PlayerESP;
import dev.octoclient.module.secret.ProjectileAura;
import dev.octoclient.module.secret.Reach;
import dev.octoclient.module.secret.SafeWalk;
import dev.octoclient.module.secret.Scaffold;
import dev.octoclient.module.secret.Search;
import dev.octoclient.module.secret.SmashAssist;
import dev.octoclient.module.secret.SpearAura;
import dev.octoclient.module.secret.Speed;
import dev.octoclient.module.secret.Spider;
import dev.octoclient.module.secret.Step;
import dev.octoclient.module.secret.StorageESP;
import dev.octoclient.module.secret.Strafe;
import dev.octoclient.module.secret.TargetStrafe;
import dev.octoclient.module.secret.Timer;
import dev.octoclient.module.secret.Tower;
import dev.octoclient.module.secret.Tracers;
import dev.octoclient.module.secret.TriggerBot;
import dev.octoclient.module.secret.Velocity;
import dev.octoclient.module.secret.WindChargeAssist;
import dev.octoclient.module.secret.WindChargeAura;
import dev.octoclient.module.secret.XRay;
import dev.octoclient.module.settings.ClientSettings;
import dev.octoclient.module.utility.AutoGG;
import dev.octoclient.module.utility.AutoReconnect;
import dev.octoclient.module.utility.AutoRespawn;
import dev.octoclient.module.utility.Autotext;
import dev.octoclient.module.utility.ChatSuffix;
import dev.octoclient.module.utility.ConfirmDisconnect;
import dev.octoclient.module.utility.DropStack;
import dev.octoclient.module.utility.Emotes;
import dev.octoclient.module.utility.FreeLook;
import dev.octoclient.module.utility.McReal;
import dev.octoclient.module.utility.Panic;
import dev.octoclient.module.utility.ResourcepackOrganizer;
import dev.octoclient.module.utility.ScreenshotModule;
import dev.octoclient.module.utility.ServerQuickConnect;
import dev.octoclient.module.utility.SkyLyricsModule;
import dev.octoclient.module.utility.Sprint;
import dev.octoclient.module.utility.StreamerMode;
import dev.octoclient.module.utility.WheelModule;
import dev.octoclient.module.visuals.VisualsModules;
import dev.octoclient.module.visuals.VisualsModules.Entry;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public final class ModuleManager {
   private static final ModuleManager INSTANCE = new ModuleManager();
   private final List<Module> modules = new ArrayList<>();
   private List<Module> moduleSnapshot;
   private List<HudModule> hudSnapshot;
   private final Map<ModuleCategory, List<Module>> categorySnapshots = new EnumMap<>(ModuleCategory.class);
   private final Map<Class<?>, Module> typeCache = new IdentityHashMap<>();
   private Map<String, Module> nameIndex;
   private final Map<String, Optional<Module>> lookups = new HashMap<>();

   private ModuleManager() {
      this.register(withIcon(new Watermark(), Items.DIAMOND));
      this.register(withIcon(new PerformanceOverlay(), Items.CLOCK));
      this.register(withIcon(new StatsHud(), Items.EMERALD));
      this.register(withIcon(new KeystrokesHud(), Items.REDSTONE));
      this.register(withIcon(new ArmorStatusHud(), Items.DIAMOND_CHESTPLATE));
      this.register(withIcon(new TargetHud(), Items.DIAMOND_SWORD));
      this.register(withIcon(new ArraylistHud(), Items.PAPER));
      this.register(withIcon(new CompassHud(), Items.COMPASS));
      this.register(withIcon(new PotionHud(), Items.POTION));
      this.register(withIcon(new ResourcePackDisplay(), Items.BOOK));
      this.register(withIcon(new MouseTracker(), Items.SPYGLASS));
      this.register(withIcon(new SpotifyOverlay(), Items.MUSIC_DISC_CAT));
      this.register(withIcon(new CoordsHud(), Items.MAP));
      this.register(withIcon(new ClockHud(), Items.CLOCK));
      this.register(withIcon(new MemoryHud(), Items.BOOKSHELF));
      this.register(withIcon(new SpeedHud(), Items.SUGAR));
      this.register(withIcon(new CpsHud(), Items.FEATHER));
      this.register(withIcon(new PingHud(), Items.ENDER_PEARL));
      this.register(withIcon(new ServerInfoHud(), Items.OAK_SIGN));
      this.register(withIcon(new DirectionHud(), Items.COMPASS));
      this.register(withIcon(new FpsHud(), Items.CLOCK));
      this.register(withIcon(new SaturationHud(), Items.COOKED_BEEF));
      this.register(withIcon(new SessionHud(), Items.CLOCK));
      this.register(withIcon(new UptimeHud(), Items.CLOCK));
      this.register(withIcon(new TpsHud(), Items.CLOCK));
      this.register(withIcon(new JumpResetHud(), Items.RABBIT_FOOT));
      this.register(withIcon(new DayCounter(), Items.BELL));
      this.register(withIcon(new LightLevelHud(), Items.TORCH));
      this.register(withIcon(new ComboCounter(), Items.IRON_SWORD));
      this.register(withIcon(new ReachDisplay(), Items.FISHING_ROD));
      this.register(withIcon(new ShieldHud(), Items.SHIELD));
      this.register(withIcon(new ShieldStatusHud(), Items.SHIELD));
      this.register(withIcon(new TntTimerHud(), Items.TNT));
      this.register(withIcon(new ShulkerPreview(), Items.SHULKER_BOX));
      this.register(withIcon(new Skin3DHud(), Items.PLAYER_HEAD));
      this.register(withIcon(new TiersHud(), Items.NAME_TAG));
      this.register(withIcon(new CreatorCodeDashboard(), Items.EMERALD));
      this.register(withIcon(new Friends(), Items.PLAYER_HEAD));
      this.register(withIcon(new ItemCounterHud(), Items.CHEST));
      this.register(withIcon(new MusaArmorHud(), Items.DIAMOND_CHESTPLATE));
      this.register(withIcon(new BossBar(), Items.DRAGON_HEAD));
      this.register(withIcon(new Waypoints(), Items.COMPASS));
      this.register(withIcon(new PingMarkers(), Items.ENDER_EYE));
      this.register(withIcon(new TeamHighlight(), Items.SHIELD));
      this.register(withIcon(new CustomCrosshair(), Items.TARGET));
      this.register(withIcon(new OldAnimations(), Items.IRON_SWORD));
      this.register(withIcon(new SwingSpeed(), Items.IRON_SWORD));
      this.register(withIcon(new HitColor(), Items.REDSTONE));
      this.register(withIcon(new ClearBackground(), Items.GLASS));
      this.register(withIcon(new NoWeather(), Items.WATER_BUCKET));
      this.register(withIcon(new TimeChanger(), Items.CLOCK));
      this.register(withIcon(new Scoreboard(), Items.PAPER));
      this.register(withIcon(new Titles(), Items.NAME_TAG));
      this.register(withIcon(new ActionBar(), Items.OAK_SIGN));
      this.register(withIcon(new ArrowTrail(), Items.ARROW));
      this.register(withIcon(new BlockOutlines(), Items.STONE));
      this.register(withIcon(new Particles(), Items.GLOWSTONE_DUST));
      this.register(withIcon(new GlintColorizer(), Items.ENCHANTED_BOOK));
      this.register(withIcon(new ItemModel(), Items.DIAMOND_SWORD));
      this.register(withIcon(new ItemPhysics(), Items.ITEM_FRAME));
      this.register(withIcon(new PackTweaks(), Items.PAINTING));
      this.register(withIcon(new LowFire(), Items.FLINT_AND_STEEL));
      this.register(withIcon(new SideShield(), Items.SHIELD));
      this.register(withIcon(new NoAdvancement(), Items.TOTEM_OF_UNDYING));
      this.register(withIcon(new HealthIndicator(), Items.GOLDEN_APPLE));
      this.register(withIcon(new NoHurtCam(), Items.LEATHER_CHESTPLATE));
      this.register(withIcon(new BadOptimization(), Items.REDSTONE));
      this.register(withIcon(new FpsBoost(), Items.REDSTONE_BLOCK));
      this.register(withIcon(new ItemHighlighter(), Items.COMPASS));
      this.register(withIcon(new ShinyPots(), Items.SPLASH_POTION));
      this.register(withIcon(new Tips(), Items.BOOK));
      this.register(withIcon(new NameProtect(), Items.NAME_TAG));
      this.register(withIcon(new ToggleAnimations(), Items.CLOCK));
      this.register(withIcon(new FovChanger(), Items.SPYGLASS));
      this.register(withIcon(new Zoom(), Items.SPYGLASS));
      this.register(withIcon(new NoBobbing(), Items.LEATHER_BOOTS));
      this.register(withIcon(new NoFov(), Items.SUGAR));
      this.register(withIcon(new ChatAnimations(), Items.WRITABLE_BOOK));
      this.register(withIcon(new NoFog(), Items.GLASS));
      this.register(withIcon(new ColorSaturation(), Items.POTION));
      this.register(withIcon(new MotionBlur(), Items.CLOCK));
      this.register(withIcon(new HideArmor(), Items.LEATHER_CHESTPLATE));
      this.register(withIcon(new TabEditor(), Items.NAME_TAG));
      this.register(withIcon(new BorderlessFullscreen(), Items.GLASS_PANE));

      for (Entry entry : VisualsModules.create()) {
         this.register(withIcon(entry.module(), entry.icon()));
      }

      this.register(withIcon(new Sprint(), Items.LEATHER_BOOTS));
      this.register(withIcon(new DropStack(), Items.DIAMOND));
      this.register(withIcon(new Autotext(), Items.OAK_SIGN));
      this.register(withIcon(new ScreenshotModule(), Items.PAINTING));
      this.register(withIcon(new FreeLook(), Items.BOW));
      this.register(withIcon(new ChatSuffix(), Items.OAK_SIGN));
      this.register(withIcon(new AutoGG(), Items.GOLDEN_APPLE));
      this.register(withIcon(new AutoRespawn(), Items.TOTEM_OF_UNDYING));
      this.register(withIcon(new Panic(), Items.ARROW));
      this.register(withIcon(new StreamerMode(), Items.TINTED_GLASS));
      this.register(withIcon(new ConfirmDisconnect(), Items.OAK_DOOR));
      this.register(withIcon(new AutoReconnect(), Items.RECOVERY_COMPASS));
      this.register(withIcon(new ServerQuickConnect(), Items.COMPASS));
      this.register(withIcon(new ResourcepackOrganizer(), Items.BOOKSHELF));
      this.register(withIcon(new Emotes(), Items.NOTE_BLOCK));
      this.register(withIcon(new SkyLyricsModule(), Items.JUKEBOX));
      this.register(withIcon(new McReal(), Items.PAINTING));
      this.register(withIcon(new WheelModule(), Items.COMPASS));
      this.reg(new KillAura(), Items.NETHERITE_SWORD, ModuleSection.COMBAT);
      this.reg(new AimAssist(), Items.SPECTRAL_ARROW, ModuleSection.COMBAT);
      this.reg(new AutoClicker(), Items.LEVER, ModuleSection.COMBAT);
      this.reg(new TriggerBot(), Items.CROSSBOW, ModuleSection.COMBAT);
      this.reg(new Hitbox(), Items.GLASS, ModuleSection.COMBAT);
      this.reg(new Reach(), Items.SPYGLASS, ModuleSection.COMBAT);
      this.reg(new Criticals(), Items.IRON_SWORD, ModuleSection.COMBAT);
      this.reg(new Velocity(), Items.SHIELD, ModuleSection.COMBAT);
      this.reg(new AntiKnockback(), Items.SHIELD, ModuleSection.COMBAT);
      this.reg(new AutoBlock(), Items.SHIELD, ModuleSection.COMBAT);
      this.reg(new TargetStrafe(), Items.FEATHER, ModuleSection.COMBAT);
      this.reg(new Backtrack(), Items.CLOCK, ModuleSection.COMBAT);
      this.reg(new ProjectileAura(), Items.SNOWBALL, ModuleSection.COMBAT);
      this.reg(new AutoWeapon(), Items.NETHERITE_SWORD, ModuleSection.COMBAT);
      this.reg(new FastBow(), Items.BOW, ModuleSection.COMBAT);
      this.reg(new MultiAura(), Items.NETHERITE_SWORD, ModuleSection.COMBAT);
      this.reg(new SpearAura(), Items.TRIDENT, ModuleSection.COMBAT);
      this.reg(new ChestSwap(), Items.ELYTRA, ModuleSection.COMBAT);
      this.reg(new CrystalAura(), Items.END_CRYSTAL, ModuleSection.CRYSTAL);
      this.reg(new AutoCrystal(), Items.END_CRYSTAL, ModuleSection.CRYSTAL);
      this.reg(new CrystalPlace(), Items.END_CRYSTAL, ModuleSection.CRYSTAL);
      this.reg(new CrystalBreak(), Items.IRON_PICKAXE, ModuleSection.CRYSTAL);
      this.reg(new CrystalOptimizer(), Items.ENDER_EYE, ModuleSection.CRYSTAL);
      this.reg(new CrystalPrediction(), Items.ENDER_EYE, ModuleSection.CRYSTAL);
      this.reg(new CrystalDamage(), Items.TNT, ModuleSection.CRYSTAL);
      this.reg(new CrystalTarget(), Items.TARGET, ModuleSection.CRYSTAL);
      this.reg(new CrystalRange(), Items.SPYGLASS, ModuleSection.CRYSTAL);
      this.reg(new CrystalRotation(), Items.COMPASS, ModuleSection.CRYSTAL);
      this.reg(new CrystalSwitch(), Items.END_CRYSTAL, ModuleSection.CRYSTAL);
      this.reg(new CrystalSurround(), Items.OBSIDIAN, ModuleSection.CRYSTAL);
      this.reg(new CrystalAntiTotem(), Items.TOTEM_OF_UNDYING, ModuleSection.CRYSTAL);
      this.reg(new CrystalTrap(), Items.CRYING_OBSIDIAN, ModuleSection.CRYSTAL);
      this.reg(new CrystalMacro(), Items.LEVER, ModuleSection.CRYSTAL);
      this.reg(new AnchorAura(), Items.RESPAWN_ANCHOR, ModuleSection.ANCHOR);
      this.reg(new AutoAnchor(), Items.RESPAWN_ANCHOR, ModuleSection.ANCHOR);
      this.reg(new AnchorPlace(), Items.RESPAWN_ANCHOR, ModuleSection.ANCHOR);
      this.reg(new AnchorCharge(), Items.GLOWSTONE, ModuleSection.ANCHOR);
      this.reg(new AnchorExplode(), Items.FLINT_AND_STEEL, ModuleSection.ANCHOR);
      this.reg(new AnchorPrediction(), Items.COMPASS, ModuleSection.ANCHOR);
      this.reg(new AnchorDamage(), Items.TNT, ModuleSection.ANCHOR);
      this.reg(new AnchorTarget(), Items.TARGET, ModuleSection.ANCHOR);
      this.reg(new AnchorSwitch(), Items.GLOWSTONE_DUST, ModuleSection.ANCHOR);
      this.reg(new AnchorMacro(), Items.LEVER, ModuleSection.ANCHOR);
      this.reg(new MaceAura(), Items.MACE, ModuleSection.MACE);
      this.reg(new AutoMace(), Items.MACE, ModuleSection.MACE);
      this.reg(new MaceTarget(), Items.TARGET, ModuleSection.MACE);
      this.reg(new MaceSwap(), Items.MACE, ModuleSection.MACE);
      this.reg(new MacePrediction(), Items.COMPASS, ModuleSection.MACE);
      this.reg(new MaceDamage(), Items.TNT, ModuleSection.MACE);
      this.reg(new WindChargeAura(), Items.WIND_CHARGE, ModuleSection.MACE);
      this.reg(new WindChargeAssist(), Items.WIND_CHARGE, ModuleSection.MACE);
      this.reg(new SmashAssist(), Items.MACE, ModuleSection.MACE);
      this.reg(new MaceMacro(), Items.LEVER, ModuleSection.MACE);
      this.reg(new Fly(), Items.ELYTRA, ModuleSection.MOVEMENT);
      this.reg(new Speed(), Items.SUGAR, ModuleSection.MOVEMENT);
      this.reg(new LongJump(), Items.RABBIT_HIDE, ModuleSection.MOVEMENT);
      this.reg(new HighJump(), Items.RABBIT_FOOT, ModuleSection.MOVEMENT);
      this.reg(new Step(), Items.LEATHER_BOOTS, ModuleSection.MOVEMENT);
      this.reg(new Spider(), Items.COBWEB, ModuleSection.MOVEMENT);
      this.reg(new Jesus(), Items.WATER_BUCKET, ModuleSection.MOVEMENT);
      this.reg(new Phase(), Items.GLASS, ModuleSection.MOVEMENT);
      this.reg(new NoFall(), Items.FEATHER, ModuleSection.MOVEMENT);
      this.reg(new NoSlow(), Items.SWEET_BERRIES, ModuleSection.MOVEMENT);
      this.reg(new Strafe(), Items.FEATHER, ModuleSection.MOVEMENT);
      this.reg(new InventoryMove(), Items.CHEST, ModuleSection.MOVEMENT);
      this.reg(new Blink(), Items.ENDER_PEARL, ModuleSection.MOVEMENT);
      this.reg(new Timer(), Items.CLOCK, ModuleSection.MOVEMENT);
      this.reg(new Freecam(), Items.SPYGLASS, ModuleSection.MOVEMENT);
      this.reg(new AirJump(), Items.FEATHER, ModuleSection.MOVEMENT);
      this.reg(new SafeWalk(), Items.SCAFFOLDING, ModuleSection.MOVEMENT);
      this.reg(new AntiVoid(), Items.ENDER_PEARL, ModuleSection.MOVEMENT);
      this.reg(new PlayerESP(), Items.PLAYER_HEAD, ModuleSection.RENDER);
      this.reg(new EntityESP(), Items.ZOMBIE_HEAD, ModuleSection.RENDER);
      this.reg(new ItemESP(), Items.ITEM_FRAME, ModuleSection.RENDER);
      this.reg(new ChestESP(), Items.CHEST, ModuleSection.RENDER);
      this.reg(new Tracers(), Items.ARROW, ModuleSection.RENDER);
      this.reg(new Nametags(), Items.NAME_TAG, ModuleSection.RENDER);
      this.reg(new Chams(), Items.LEATHER_CHESTPLATE, ModuleSection.RENDER);
      this.reg(new StorageESP(), Items.BARREL, ModuleSection.RENDER);
      this.reg(new MobESP(), Items.ZOMBIE_HEAD, ModuleSection.RENDER);
      this.reg(new HoleESP(), Items.OBSIDIAN, ModuleSection.RENDER);
      this.reg(new Search(), Items.COMPASS, ModuleSection.RENDER);
      this.reg(new XRay(), Items.SPYGLASS, ModuleSection.RENDER);
      this.reg(new Breadcrumbs(), Items.LEATHER_BOOTS, ModuleSection.RENDER);
      this.reg(new ChinaHat(), Items.GOLD_NUGGET, ModuleSection.RENDER);
      this.reg(new Scaffold(), Items.SCAFFOLDING, ModuleSection.WORLD);
      this.reg(new Tower(), Items.SCAFFOLDING, ModuleSection.WORLD);
      this.reg(new Nuker(), Items.NETHERITE_PICKAXE, ModuleSection.WORLD);
      this.reg(new FastBreak(), Items.DIAMOND_PICKAXE, ModuleSection.WORLD);
      this.reg(new FastPlace(), Items.BRICKS, ModuleSection.WORLD);
      this.reg(new AutoMine(), Items.IRON_PICKAXE, ModuleSection.WORLD);
      this.reg(new ChestStealer(), Items.CHEST_MINECART, ModuleSection.WORLD);
      this.reg(new AutoFarm(), Items.WHEAT, ModuleSection.WORLD);
      this.reg(new AutoFish(), Items.FISHING_ROD, ModuleSection.WORLD);
      this.reg(new BuildAssist(), Items.BRICKS, ModuleSection.WORLD);
      this.reg(new AntiAfk(), Items.CLOCK, ModuleSection.WORLD);
      this.reg(new FastUse(), Items.GOLDEN_APPLE, ModuleSection.WORLD);
      this.reg(new PacketMine(), Items.DIAMOND_PICKAXE, ModuleSection.WORLD);
      this.reg(new GhostHand(), Items.ENDER_PEARL, ModuleSection.WORLD);
      this.reg(new AutoTool(), Items.IRON_PICKAXE, ModuleSection.WORLD);
      this.reg(new NoBreakDelay(), Items.DIAMOND_PICKAXE, ModuleSection.WORLD);
      this.reg(new AutoWalk(), Items.LEATHER_BOOTS, ModuleSection.WORLD);
      this.reg(new AutoJump(), Items.RABBIT_FOOT, ModuleSection.WORLD);
      this.reg(new AntiFire(), Items.MAGMA_CREAM, ModuleSection.DEFENSIVE);
      this.reg(new AntiBlind(), Items.INK_SAC, ModuleSection.DEFENSIVE);
      this.reg(new AntiWeb(), Items.COBWEB, ModuleSection.DEFENSIVE);
      this.reg(new AntiLevitation(), Items.SHULKER_SHELL, ModuleSection.DEFENSIVE);
      this.reg(new AntiSlowness(), Items.SOUL_LANTERN, ModuleSection.DEFENSIVE);
      this.reg(new AntiHunger(), Items.ROTTEN_FLESH, ModuleSection.DEFENSIVE);
      this.reg(new AntiPotion(), Items.BREWING_STAND, ModuleSection.DEFENSIVE);
      this.reg(new AntiCrash(), Items.BARRIER, ModuleSection.DEFENSIVE);
      this.reg(new AntiFreeze(), Items.PACKED_ICE, ModuleSection.DEFENSIVE);
      this.reg(new AutoTotem(), Items.TOTEM_OF_UNDYING, ModuleSection.DEFENSIVE);
      this.reg(new AutoArmor(), Items.DIAMOND_CHESTPLATE, ModuleSection.DEFENSIVE);
      this.reg(new AutoEat(), Items.COOKED_BEEF, ModuleSection.DEFENSIVE);
      this.register(withIcon(new Cape("Cloud", "68f25dab817305fac760fc8e.gif"), Items.ELYTRA));
      this.register(withIcon(new Cape("Galaxy", "68f25e6a817305fac760fed9.gif"), Items.ELYTRA));
      this.register(withIcon(new Cape("Shadow", "68f2800084c544a757d23ea1.gif"), Items.ELYTRA));
      this.register(withIcon(new Cape("Aldi", "68f30a718ac4a645dc51ccaf.png"), Items.ELYTRA));
      this.register(withIcon(new Cape("Lightning", "68fe6fbe8ac4a645dc529ee7.gif"), Items.ELYTRA));
      this.register(withIcon(new Cape("Orbit", "6a236be691b47a1fbef95266.gif"), Items.ELYTRA));
      this.register(withIcon(new Cape("Rainbow", "skinmc-cape.png"), Items.ELYTRA));

      for (String design : BandanaDesigns.names()) {
         this.register(withIcon(new Bandana(design), Items.LEATHER_HELMET));
      }

      for (String design : WingDesigns.names()) {
         this.register(withIcon(new Wings(design), Items.PHANTOM_MEMBRANE));
      }

      for (String design : AccessoryDesigns.names()) {
         this.register(withIcon(new Accessory(design), Items.LEAD));
      }

      this.register(withIcon(new Hat(), Items.LEATHER_HELMET));

      for (String design : HatDesigns.names()) {
         this.register(withIcon(new HatDesign(design), Items.LEATHER_HELMET));
      }

      this.register(withIcon(new ColoredName(), Items.NAME_TAG));
      this.register(withIcon(new NameText(), Items.OAK_SIGN));
      this.register(withIcon(new Halo(), Items.GOLD_NUGGET));

      for (String design : AuraDesigns.OPTIONS) {
         this.register(withIcon(new Aura(design), Items.END_ROD));
      }

      for (dev.octoclient.module.cosmetics.CosmeticCatalog.Entry cosmetic : CosmeticCatalog.entries()) {
         this.register(withIcon(new CatalogCosmetic(cosmetic), CatalogCosmetic.iconFor(cosmetic)));
      }

      this.register(withIcon(new ClientSettings(), Items.AMETHYST_SHARD));
      Set<String> registeredNames = new HashSet<>();

      for (Module module : this.modules) {
         registeredNames.add(module.getName().toLowerCase(Locale.ROOT));
      }

      for (dev.octoclient.module.port.PortedModules.Entry entry : PortedModules.ENTRIES) {
         if (entry.category() != ModuleCategory.RENDER && !registeredNames.contains(entry.name().toLowerCase(Locale.ROOT))) {
            this.register(withIcon(new PortedModule(entry), Items.PAPER));
         }
      }

      for (Module module : this.modules) {
         if (!module.isAvailable()) {
            module.setEnabled(false);
         }
      }

      this.modules.sort(Comparator.comparingInt(m -> m.getCategory().ordinal()));
      this.moduleSnapshot = null;
      this.hudSnapshot = null;
      this.categorySnapshots.clear();
   }

   private static Module withIcon(Module module, Item item) {
      module.withIconItem(item);
      return module;
   }

   private void reg(Module module, Item icon, ModuleSection section) {
      module.withIconItem(icon).withSection(section);
      this.register(module);
   }

   public static ModuleManager get() {
      return INSTANCE;
   }

   public boolean replaceWithExternal(Module replacement, boolean allowNonSecret) {
      if (replacement == null) {
         return false;
      } else {
         Module existing = this.find(replacement.getName());
         if (existing == null) {
            return false;
         } else if (!(existing instanceof MeteorAdapter) && !(existing instanceof JoruAdapter)) {
            boolean placeholder = existing instanceof PortedModule;
            if (existing.getCategory() == ModuleCategory.SECRET || allowNonSecret && placeholder) {
               this.modules.remove(existing);
               this.register(replacement);
               return true;
            } else {
               return false;
            }
         } else {
            return false;
         }
      }
   }

   public boolean dropPlaceholder(String name) {
      Module existing = this.find(name);
      if (!(existing instanceof PortedModule)) {
         return false;
      } else {
         this.modules.remove(existing);
         this.moduleSnapshot = null;
         this.hudSnapshot = null;
         this.categorySnapshots.clear();
         this.typeCache.clear();
         this.nameIndex = null;
         this.lookups.clear();
         return true;
      }
   }

   public boolean replaceOwnRow(Module replacement) {
      if (replacement == null) {
         return false;
      } else {
         Module existing = this.find(replacement.getName());
         if (existing == null) {
            return false;
         } else if (!(existing instanceof MeteorAdapter)
            && !(existing instanceof JoruAdapter)
            && !(existing instanceof NoRiskAdapter)
            && !(existing instanceof CosmeticPart)
            && !(existing instanceof HudModule)) {
            this.modules.remove(existing);
            this.register(replacement);
            return true;
         } else {
            return false;
         }
      }
   }

   public boolean addExternalIfAbsent(Module module) {
      if (module != null && this.find(module.getName()) == null) {
         this.register(module);
         return true;
      } else {
         return false;
      }
   }

   public void register(Module module) {
      this.modules.add(module);
      this.moduleSnapshot = null;
      this.hudSnapshot = null;
      this.categorySnapshots.clear();
      this.typeCache.clear();
      this.nameIndex = null;
      this.lookups.clear();
   }

   private Map<String, Module> nameIndex() {
      Map<String, Module> index = this.nameIndex;
      if (index == null) {
         index = new HashMap<>(this.modules.size() * 2);

         for (Module module : this.modules) {
            index.putIfAbsent(module.getName().toLowerCase(Locale.ROOT), module);
         }

         this.nameIndex = index;
      }

      return index;
   }

   private Module find(String name) {
      if (name == null) {
         return null;
      } else {
         Optional<Module> hit = this.lookups.get(name);
         if (hit == null) {
            hit = Optional.ofNullable(this.resolve(name));
            this.lookups.put(name, hit);
         }

         return hit.orElse(null);
      }
   }

   private Module resolve(String name) {
      Map<String, Module> index = this.nameIndex();
      Module hit = index.get(name.toLowerCase(Locale.ROOT));
      if (hit != null) {
         return hit;
      } else if ("Sprint".equalsIgnoreCase(name)) {
         return index.get("togglesprint");
      } else {
         return "No Weather".equalsIgnoreCase(name) ? index.get("weather changer") : null;
      }
   }

   public <T extends Module> T cached(Class<T> type) {
      Module hit = this.typeCache.get(type);
      if (hit == null) {
         for (Module module : this.modules) {
            if (type.isInstance(module)) {
               hit = module;
               break;
            }
         }

         if (hit == null) {
            return null;
         }

         this.typeCache.put(type, hit);
      }

      return (T)hit;
   }

   public List<Module> getModules() {
      List<Module> snapshot = this.moduleSnapshot;
      if (snapshot == null) {
         snapshot = List.copyOf(this.modules);
         this.moduleSnapshot = snapshot;
      }

      return snapshot;
   }

   public List<Module> getByCategory(ModuleCategory category) {
      List<Module> snapshot = this.categorySnapshots.get(category);
      if (snapshot == null) {
         snapshot = this.modules.stream().filter(m -> m.getCategory() == category).toList();
         this.categorySnapshots.put(category, snapshot);
      }

      return snapshot;
   }

   public List<HudModule> getHudModules() {
      List<HudModule> snapshot = this.hudSnapshot;
      if (snapshot == null) {
         List<HudModule> result = new ArrayList<>();

         for (Module m : this.modules) {
            if (m instanceof HudModule hud) {
               result.add(hud);
            }
         }

         snapshot = List.copyOf(result);
         this.hudSnapshot = snapshot;
      }

      return snapshot;
   }

   public Optional<Module> byName(String name) {
      return Optional.ofNullable(this.find(name));
   }

   public <T extends Module> Optional<T> byName(String name, Class<T> type) {
      Module module = this.find(name);
      return module != null && type.isInstance(module) ? Optional.of(type.cast(module)) : Optional.empty();
   }
}
