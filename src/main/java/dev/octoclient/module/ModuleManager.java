package dev.octoclient.module;

import dev.octoclient.module.hud.ArmorStatusHud;
import dev.octoclient.module.hud.ArraylistHud;
import dev.octoclient.module.hud.ClockHud;
import dev.octoclient.module.hud.ComboCounter;
import dev.octoclient.module.hud.CreatorCodeDashboard;
import dev.octoclient.module.hud.Friends;
import dev.octoclient.module.hud.CompassHud;
import dev.octoclient.module.hud.CoordsHud;
import dev.octoclient.module.hud.CpsHud;
import dev.octoclient.module.hud.DayCounter;
import dev.octoclient.module.hud.JumpResetHud;
import dev.octoclient.module.hud.DirectionHud;
import dev.octoclient.module.hud.FpsHud;
import dev.octoclient.module.hud.HudModule;
import dev.octoclient.module.hud.KeystrokesHud;
import dev.octoclient.module.hud.ItemCounterHud;
import dev.octoclient.module.hud.MusaArmorHud;
import dev.octoclient.module.hud.LightLevelHud;
import dev.octoclient.module.hud.MemoryHud;
import dev.octoclient.module.hud.PerformanceOverlay;
import dev.octoclient.module.hud.PingHud;
import dev.octoclient.module.hud.PingMarkers;
import dev.octoclient.module.hud.PotionHud;
import dev.octoclient.module.hud.ResourcePackDisplay;
import dev.octoclient.module.hud.MouseTracker;
import dev.octoclient.module.hud.SpotifyOverlay;
import dev.octoclient.module.hud.ReachDisplay;
import dev.octoclient.module.hud.ServerInfoHud;
import dev.octoclient.module.hud.SpeedHud;
import dev.octoclient.module.hud.SaturationHud;
import dev.octoclient.module.hud.SessionHud;
import dev.octoclient.module.hud.ShieldStatusHud;
import dev.octoclient.module.hud.ShieldHud;
import dev.octoclient.module.hud.ShulkerPreview;
import dev.octoclient.module.hud.Skin3DHud;
import dev.octoclient.module.hud.StatsHud;
import dev.octoclient.module.hud.TargetHud;
import dev.octoclient.module.hud.TiersHud;
import dev.octoclient.module.hud.TpsHud;
import dev.octoclient.module.hud.TntTimerHud;
import dev.octoclient.module.hud.UptimeHud;
import dev.octoclient.module.hud.Watermark;
import dev.octoclient.module.hud.Waypoints;
import dev.octoclient.module.cosmetics.Aura;
import dev.octoclient.module.cosmetics.AuraDesigns;
import dev.octoclient.module.cosmetics.Accessory;
import dev.octoclient.module.cosmetics.AccessoryDesigns;
import dev.octoclient.module.cosmetics.Bandana;
import dev.octoclient.module.cosmetics.BandanaDesigns;
import dev.octoclient.module.cosmetics.CatalogCosmetic;
import dev.octoclient.module.cosmetics.Cape;
import dev.octoclient.module.cosmetics.ColoredName;
import dev.octoclient.module.cosmetics.CosmeticCatalog;
import dev.octoclient.module.cosmetics.Halo;
import dev.octoclient.module.cosmetics.Hat;
import dev.octoclient.module.cosmetics.HatDesign;
import dev.octoclient.module.cosmetics.HatDesigns;
import dev.octoclient.module.cosmetics.NameText;
import dev.octoclient.module.cosmetics.WingDesigns;
import dev.octoclient.module.cosmetics.Wings;
import dev.octoclient.module.render.FpsBoost;
import dev.octoclient.module.render.Fullbright;
import dev.octoclient.module.render.ColorSaturation;
import dev.octoclient.module.render.FovChanger;
import dev.octoclient.module.render.HealthIndicator;
import dev.octoclient.module.render.Nametags;
import dev.octoclient.module.render.NoFog;
import dev.octoclient.module.render.NoHurtCam;
import dev.octoclient.module.render.BadOptimization;
import dev.octoclient.module.render.GlintColorizer;
import dev.octoclient.module.render.HitColor;
import dev.octoclient.module.render.Hitbox;
import dev.octoclient.module.render.ItemModel;
import dev.octoclient.module.render.ItemHighlighter;
import dev.octoclient.module.render.CustomCrosshair;
import dev.octoclient.module.render.ActionBar;
import dev.octoclient.module.render.ArrowTrail;
import dev.octoclient.module.render.BlockOutlines;
import dev.octoclient.module.render.ChatAnimations;
import dev.octoclient.module.render.ClearBackground;
import dev.octoclient.module.render.MotionBlur;
import dev.octoclient.module.render.NameProtect;
import dev.octoclient.module.render.NoBobbing;
import dev.octoclient.module.render.NoFov;
import dev.octoclient.module.render.OldAnimations;
import dev.octoclient.module.render.Particles;
import dev.octoclient.module.render.NoWeather;
import dev.octoclient.module.render.TimeChanger;
import dev.octoclient.module.render.LowFire;
import dev.octoclient.module.render.NoAdvancement;
import dev.octoclient.module.render.PackTweaks;
import dev.octoclient.module.render.ShinyPots;
import dev.octoclient.module.render.Scoreboard;
import dev.octoclient.module.render.SideShield;
import dev.octoclient.module.render.SwingSpeed;
import dev.octoclient.module.render.Titles;
import dev.octoclient.module.render.TeamHighlight;
import dev.octoclient.module.render.Tips;
import dev.octoclient.module.render.ToggleAnimations;
import dev.octoclient.module.render.Zoom;
import dev.octoclient.module.settings.ClientSettings;
import dev.octoclient.module.utility.AutoGG;
import dev.octoclient.module.utility.DropStack;
import dev.octoclient.module.utility.Emotes;
import dev.octoclient.module.utility.Autotext;
import dev.octoclient.module.utility.McReal;
import dev.octoclient.module.utility.ScreenshotModule;
import dev.octoclient.module.utility.AutoReconnect;
import dev.octoclient.module.utility.AutoRespawn;
import dev.octoclient.module.utility.ChatSuffix;
import dev.octoclient.module.utility.FreeLook;
import dev.octoclient.module.utility.Panic;
import dev.octoclient.module.utility.Sprint;
import dev.octoclient.module.utility.ServerQuickConnect;
import dev.octoclient.module.utility.ResourcepackOrganizer;
import dev.octoclient.module.utility.WheelModule;
import dev.octoclient.module.utility.SkyLyricsModule;
import dev.octoclient.module.utility.StreamerMode;
import dev.octoclient.module.secret.*;
import dev.octoclient.module.secret.AutoEat;
import dev.octoclient.module.secret.AutoTool;
import dev.octoclient.module.secret.FastPlace;
import dev.octoclient.module.secret.NoBreakDelay;
import dev.octoclient.module.secret.AutoWalk;
import dev.octoclient.module.secret.AutoJump;
import dev.octoclient.module.secret.AntiAfk;
import dev.octoclient.module.secret.KillAura;
import dev.octoclient.module.secret.Velocity;
import dev.octoclient.module.secret.Reach;
import dev.octoclient.module.secret.Fly;
import dev.octoclient.module.secret.Speed;
import dev.octoclient.module.secret.Step;
import dev.octoclient.module.secret.NoFall;
import dev.octoclient.module.secret.Scaffold;
import dev.octoclient.module.secret.Tracers;
import dev.octoclient.module.secret.StorageESP;
import dev.octoclient.module.secret.AutoTotem;
import dev.octoclient.module.secret.AutoArmor;
import dev.octoclient.module.secret.AutoClicker;
import dev.octoclient.module.secret.NoSlow;
import dev.octoclient.module.secret.Nuker;
import dev.octoclient.module.secret.HoleESP;
import dev.octoclient.module.secret.AntiVoid;
import dev.octoclient.module.secret.Criticals;
import dev.octoclient.module.secret.AirJump;
import dev.octoclient.module.secret.HighJump;
import dev.octoclient.module.secret.LongJump;
import dev.octoclient.module.secret.Spider;
import dev.octoclient.module.secret.Jesus;
import dev.octoclient.module.secret.SafeWalk;
import dev.octoclient.module.secret.AntiHunger;
import dev.octoclient.module.secret.ChestSwap;
import dev.octoclient.module.secret.MaceAura;
import dev.octoclient.module.secret.PlayerESP;
import dev.octoclient.module.secret.AnchorAura;
import dev.octoclient.module.secret.AutoAnchor;
import dev.octoclient.module.secret.AnchorPlace;
import dev.octoclient.module.secret.AnchorCharge;
import dev.octoclient.module.secret.AnchorExplode;
import dev.octoclient.module.secret.AnchorPrediction;
import dev.octoclient.module.secret.AnchorDamage;
import dev.octoclient.module.secret.AnchorTarget;
import dev.octoclient.module.secret.AnchorSwitch;
import dev.octoclient.module.secret.AnchorMacro;
import dev.octoclient.module.secret.CrystalAura;
import dev.octoclient.module.secret.AutoCrystal;
import dev.octoclient.module.secret.CrystalPlace;
import dev.octoclient.module.secret.CrystalBreak;
import dev.octoclient.module.secret.CrystalOptimizer;
import dev.octoclient.module.secret.CrystalPrediction;
import dev.octoclient.module.secret.CrystalDamage;
import dev.octoclient.module.secret.CrystalTarget;
import dev.octoclient.module.secret.CrystalRange;
import dev.octoclient.module.secret.CrystalRotation;
import dev.octoclient.module.secret.CrystalSwitch;
import dev.octoclient.module.secret.CrystalSurround;
import dev.octoclient.module.secret.CrystalTrap;
import dev.octoclient.module.secret.CrystalAntiTotem;
import dev.octoclient.module.secret.CrystalMacro;
import dev.octoclient.module.secret.AimAssist;
import dev.octoclient.module.secret.TriggerBot;
import dev.octoclient.module.secret.AntiKnockback;
import dev.octoclient.module.secret.AutoBlock;
import dev.octoclient.module.secret.TargetStrafe;
import dev.octoclient.module.secret.Backtrack;
import dev.octoclient.module.secret.ProjectileAura;
import dev.octoclient.module.secret.AutoWeapon;
import dev.octoclient.module.secret.FastBow;
import dev.octoclient.module.secret.MultiAura;
import dev.octoclient.module.secret.SpearAura;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** Holds every registered module, ordered for the dashboard grid. */
public final class ModuleManager {
    private static final ModuleManager INSTANCE = new ModuleManager();

    private final List<Module> modules = new ArrayList<>();

    private ModuleManager() {
        // HUD (icons are the real Minecraft item textures shown on cards)
        register(withIcon(new Watermark(), Items.DIAMOND));
        register(withIcon(new PerformanceOverlay(), Items.CLOCK));
        register(withIcon(new StatsHud(), Items.EMERALD));
        register(withIcon(new KeystrokesHud(), Items.REDSTONE));
        register(withIcon(new ArmorStatusHud(), Items.DIAMOND_CHESTPLATE));
        register(withIcon(new TargetHud(), Items.DIAMOND_SWORD));
        register(withIcon(new ArraylistHud(), Items.PAPER));
        register(withIcon(new CompassHud(), Items.COMPASS));
        register(withIcon(new PotionHud(), Items.POTION));
        register(withIcon(new ResourcePackDisplay(), Items.BOOK));
        register(withIcon(new MouseTracker(), Items.SPYGLASS));
        register(withIcon(new SpotifyOverlay(), Items.MUSIC_DISC_CAT));
        register(withIcon(new CoordsHud(), Items.MAP));
        register(withIcon(new ClockHud(), Items.CLOCK));
        register(withIcon(new MemoryHud(), Items.BOOKSHELF));
        register(withIcon(new SpeedHud(), Items.SUGAR));
        register(withIcon(new CpsHud(), Items.FEATHER));
        register(withIcon(new PingHud(), Items.ENDER_PEARL));
        register(withIcon(new ServerInfoHud(), Items.OAK_SIGN));
        register(withIcon(new DirectionHud(), Items.COMPASS));
        register(withIcon(new FpsHud(), Items.CLOCK));
        register(withIcon(new SaturationHud(), Items.COOKED_BEEF));
        register(withIcon(new SessionHud(), Items.CLOCK));
        register(withIcon(new UptimeHud(), Items.CLOCK));
        register(withIcon(new TpsHud(), Items.CLOCK));
        register(withIcon(new JumpResetHud(), Items.RABBIT_FOOT));
        register(withIcon(new DayCounter(), Items.BELL));
        register(withIcon(new LightLevelHud(), Items.TORCH));
        register(withIcon(new ComboCounter(), Items.IRON_SWORD));
        register(withIcon(new ReachDisplay(), Items.FISHING_ROD));
        register(withIcon(new ShieldHud(), Items.SHIELD));
        register(withIcon(new ShieldStatusHud(), Items.SHIELD));
        register(withIcon(new TntTimerHud(), Items.TNT));
        register(withIcon(new ShulkerPreview(), Items.SHULKER_BOX));
        register(withIcon(new Skin3DHud(), Items.PLAYER_HEAD));
        register(withIcon(new TiersHud(), Items.NAME_TAG));
        register(withIcon(new CreatorCodeDashboard(), Items.EMERALD));
        register(withIcon(new Friends(), Items.PLAYER_HEAD));
        register(withIcon(new ItemCounterHud(), Items.CHEST));
        register(withIcon(new MusaArmorHud(), Items.DIAMOND_CHESTPLATE));
        register(withIcon(new Waypoints(), Items.COMPASS));
        register(withIcon(new PingMarkers(), Items.ENDER_EYE));

        // Render
        register(withIcon(new TeamHighlight(), Items.SHIELD));
        register(withIcon(new CustomCrosshair(), Items.TARGET));
        register(withIcon(new OldAnimations(), Items.IRON_SWORD));
        register(withIcon(new SwingSpeed(), Items.IRON_SWORD));
        register(withIcon(new HitColor(), Items.REDSTONE));
        register(withIcon(new ClearBackground(), Items.GLASS));
        register(withIcon(new NoWeather(), Items.WATER_BUCKET));
        register(withIcon(new TimeChanger(), Items.CLOCK));
        register(withIcon(new Scoreboard(), Items.PAPER));
        register(withIcon(new Titles(), Items.NAME_TAG));
        register(withIcon(new ActionBar(), Items.OAK_SIGN));
        register(withIcon(new ArrowTrail(), Items.ARROW));
        register(withIcon(new BlockOutlines(), Items.STONE));
        register(withIcon(new Particles(), Items.GLOWSTONE_DUST));
        register(withIcon(new GlintColorizer(), Items.ENCHANTED_BOOK));
        register(withIcon(new ItemModel(), Items.DIAMOND_SWORD));
        register(withIcon(new PackTweaks(), Items.PAINTING));
        register(withIcon(new LowFire(), Items.FLINT_AND_STEEL));
        register(withIcon(new SideShield(), Items.SHIELD));
        register(withIcon(new NoAdvancement(), Items.TOTEM_OF_UNDYING));
        register(withIcon(new HealthIndicator(), Items.GOLDEN_APPLE));
        register(withIcon(new NoHurtCam(), Items.LEATHER_CHESTPLATE));
        register(withIcon(new BadOptimization(), Items.REDSTONE));
        register(withIcon(new FpsBoost(), Items.REDSTONE_BLOCK));
        register(withIcon(new ItemHighlighter(), Items.COMPASS));
        register(withIcon(new ShinyPots(), Items.SPLASH_POTION));
        register(withIcon(new Tips(), Items.BOOK));
        register(withIcon(new NameProtect(), Items.NAME_TAG));
        register(withIcon(new ToggleAnimations(), Items.CLOCK));
        register(withIcon(new FovChanger(), Items.SPYGLASS));
        register(withIcon(new Zoom(), Items.SPYGLASS));
        register(withIcon(new NoWeather(), Items.WATER_BUCKET));
        register(withIcon(new NoBobbing(), Items.LEATHER_BOOTS));
        register(withIcon(new NoFov(), Items.SUGAR));
        register(withIcon(new ChatAnimations(), Items.WRITABLE_BOOK));
        register(withIcon(new NoFog(), Items.GLASS));
        register(withIcon(new ColorSaturation(), Items.POTION));
        register(withIcon(new MotionBlur(), Items.CLOCK));
        register(withIcon(new Fullbright(), Items.GLOWSTONE_DUST));

        // Utility
        register(withIcon(new Sprint(), Items.LEATHER_BOOTS));
        register(withIcon(new DropStack(), Items.DIAMOND));
        register(withIcon(new Autotext(), Items.OAK_SIGN));
        register(withIcon(new ScreenshotModule(), Items.PAINTING));
        register(withIcon(new FreeLook(), Items.BOW));
        register(withIcon(new ChatSuffix(), Items.OAK_SIGN));
        register(withIcon(new AutoGG(), Items.GOLDEN_APPLE));
        register(withIcon(new AutoRespawn(), Items.TOTEM_OF_UNDYING));
        register(withIcon(new Panic(), Items.ARROW));
        register(withIcon(new StreamerMode(), Items.TINTED_GLASS));
        register(withIcon(new AutoReconnect(), Items.RECOVERY_COMPASS));
        register(withIcon(new ServerQuickConnect(), Items.COMPASS));
        register(withIcon(new ResourcepackOrganizer(), Items.BOOKSHELF));
        register(withIcon(new Emotes(), Items.NOTE_BLOCK));
        register(withIcon(new McReal(), Items.PAINTING));
        register(withIcon(new WheelModule(), Items.COMPASS));
        register(withIcon(new SkyLyricsModule(), Items.MUSIC_DISC_CAT));

        // ---------------------------------------------------------------- ??? tab
        // Every module below lives in the hidden tab and is grouped by section,
        // in the same order as the feature list.

        // Combat
        reg(new KillAura(), Items.NETHERITE_SWORD, ModuleSection.COMBAT);
        reg(new AimAssist(), Items.SPECTRAL_ARROW, ModuleSection.COMBAT);
        reg(new AutoClicker(), Items.LEVER, ModuleSection.COMBAT);
        reg(new TriggerBot(), Items.CROSSBOW, ModuleSection.COMBAT);
        reg(new Hitbox(), Items.GLASS, ModuleSection.COMBAT);
        reg(new Reach(), Items.SPYGLASS, ModuleSection.COMBAT);
        reg(new Criticals(), Items.IRON_SWORD, ModuleSection.COMBAT);
        reg(new Velocity(), Items.SHIELD, ModuleSection.COMBAT);
        reg(new AntiKnockback(), Items.SHIELD, ModuleSection.COMBAT);
        reg(new AutoBlock(), Items.SHIELD, ModuleSection.COMBAT);
        reg(new TargetStrafe(), Items.FEATHER, ModuleSection.COMBAT);
        reg(new Backtrack(), Items.CLOCK, ModuleSection.COMBAT);
        reg(new ProjectileAura(), Items.SNOWBALL, ModuleSection.COMBAT);
        reg(new AutoWeapon(), Items.NETHERITE_SWORD, ModuleSection.COMBAT);
        reg(new FastBow(), Items.BOW, ModuleSection.COMBAT);
        reg(new MultiAura(), Items.NETHERITE_SWORD, ModuleSection.COMBAT);
        reg(new SpearAura(), Items.TRIDENT, ModuleSection.COMBAT);
        reg(new ChestSwap(), Items.ELYTRA, ModuleSection.COMBAT);

        // Crystal PvP
        reg(new CrystalAura(), Items.END_CRYSTAL, ModuleSection.CRYSTAL);
        reg(new AutoCrystal(), Items.END_CRYSTAL, ModuleSection.CRYSTAL);
        reg(new CrystalPlace(), Items.END_CRYSTAL, ModuleSection.CRYSTAL);
        reg(new CrystalBreak(), Items.IRON_PICKAXE, ModuleSection.CRYSTAL);
        reg(new CrystalOptimizer(), Items.ENDER_EYE, ModuleSection.CRYSTAL);
        reg(new CrystalPrediction(), Items.ENDER_EYE, ModuleSection.CRYSTAL);
        reg(new CrystalDamage(), Items.TNT, ModuleSection.CRYSTAL);
        reg(new CrystalTarget(), Items.TARGET, ModuleSection.CRYSTAL);
        reg(new CrystalRange(), Items.SPYGLASS, ModuleSection.CRYSTAL);
        reg(new CrystalRotation(), Items.COMPASS, ModuleSection.CRYSTAL);
        reg(new CrystalSwitch(), Items.END_CRYSTAL, ModuleSection.CRYSTAL);
        reg(new CrystalSurround(), Items.OBSIDIAN, ModuleSection.CRYSTAL);
        reg(new CrystalAntiTotem(), Items.TOTEM_OF_UNDYING, ModuleSection.CRYSTAL);
        reg(new CrystalTrap(), Items.CRYING_OBSIDIAN, ModuleSection.CRYSTAL);
        reg(new CrystalMacro(), Items.LEVER, ModuleSection.CRYSTAL);

        // Anchor PvP
        reg(new AnchorAura(), Items.RESPAWN_ANCHOR, ModuleSection.ANCHOR);
        reg(new AutoAnchor(), Items.RESPAWN_ANCHOR, ModuleSection.ANCHOR);
        reg(new AnchorPlace(), Items.RESPAWN_ANCHOR, ModuleSection.ANCHOR);
        reg(new AnchorCharge(), Items.GLOWSTONE, ModuleSection.ANCHOR);
        reg(new AnchorExplode(), Items.FLINT_AND_STEEL, ModuleSection.ANCHOR);
        reg(new AnchorPrediction(), Items.COMPASS, ModuleSection.ANCHOR);
        reg(new AnchorDamage(), Items.TNT, ModuleSection.ANCHOR);
        reg(new AnchorTarget(), Items.TARGET, ModuleSection.ANCHOR);
        reg(new AnchorSwitch(), Items.GLOWSTONE_DUST, ModuleSection.ANCHOR);
        reg(new AnchorMacro(), Items.LEVER, ModuleSection.ANCHOR);

        // Mace PvP
        reg(new MaceAura(), Items.MACE, ModuleSection.MACE);
        reg(new AutoMace(), Items.MACE, ModuleSection.MACE);
        reg(new MaceTarget(), Items.TARGET, ModuleSection.MACE);
        reg(new MaceSwap(), Items.MACE, ModuleSection.MACE);
        reg(new MacePrediction(), Items.COMPASS, ModuleSection.MACE);
        reg(new MaceDamage(), Items.TNT, ModuleSection.MACE);
        reg(new WindChargeAura(), Items.WIND_CHARGE, ModuleSection.MACE);
        reg(new WindChargeAssist(), Items.WIND_CHARGE, ModuleSection.MACE);
        reg(new SmashAssist(), Items.MACE, ModuleSection.MACE);
        reg(new MaceMacro(), Items.LEVER, ModuleSection.MACE);

        // Movement
        reg(new Fly(), Items.ELYTRA, ModuleSection.MOVEMENT);
        reg(new Speed(), Items.SUGAR, ModuleSection.MOVEMENT);
        reg(new LongJump(), Items.RABBIT_HIDE, ModuleSection.MOVEMENT);
        reg(new HighJump(), Items.RABBIT_FOOT, ModuleSection.MOVEMENT);
        reg(new Step(), Items.LEATHER_BOOTS, ModuleSection.MOVEMENT);
        reg(new Spider(), Items.COBWEB, ModuleSection.MOVEMENT);
        reg(new Jesus(), Items.WATER_BUCKET, ModuleSection.MOVEMENT);
        reg(new Phase(), Items.GLASS, ModuleSection.MOVEMENT);
        reg(new NoFall(), Items.FEATHER, ModuleSection.MOVEMENT);
        reg(new NoSlow(), Items.SWEET_BERRIES, ModuleSection.MOVEMENT);
        reg(new Strafe(), Items.FEATHER, ModuleSection.MOVEMENT);
        reg(new InventoryMove(), Items.CHEST, ModuleSection.MOVEMENT);
        reg(new Blink(), Items.ENDER_PEARL, ModuleSection.MOVEMENT);
        reg(new Timer(), Items.CLOCK, ModuleSection.MOVEMENT);
        reg(new Freecam(), Items.SPYGLASS, ModuleSection.MOVEMENT);
        reg(new AirJump(), Items.FEATHER, ModuleSection.MOVEMENT);
        reg(new SafeWalk(), Items.SCAFFOLDING, ModuleSection.MOVEMENT);
        reg(new AntiVoid(), Items.ENDER_PEARL, ModuleSection.MOVEMENT);

        // Render
        reg(new PlayerESP(), Items.PLAYER_HEAD, ModuleSection.RENDER);
        reg(new EntityESP(), Items.ZOMBIE_HEAD, ModuleSection.RENDER);
        reg(new ItemESP(), Items.ITEM_FRAME, ModuleSection.RENDER);
        reg(new ChestESP(), Items.CHEST, ModuleSection.RENDER);
        reg(new Tracers(), Items.ARROW, ModuleSection.RENDER);
        reg(new Nametags(), Items.NAME_TAG, ModuleSection.RENDER);
        reg(new Chams(), Items.LEATHER_CHESTPLATE, ModuleSection.RENDER);
        reg(new StorageESP(), Items.BARREL, ModuleSection.RENDER);
        reg(new MobESP(), Items.ZOMBIE_HEAD, ModuleSection.RENDER);
        reg(new HoleESP(), Items.OBSIDIAN, ModuleSection.RENDER);
        reg(new Search(), Items.COMPASS, ModuleSection.RENDER);
        reg(new XRay(), Items.SPYGLASS, ModuleSection.RENDER);
        reg(new Breadcrumbs(), Items.LEATHER_BOOTS, ModuleSection.RENDER);
        reg(new ChinaHat(), Items.GOLD_NUGGET, ModuleSection.RENDER);

        // World & Exploit
        reg(new Scaffold(), Items.SCAFFOLDING, ModuleSection.WORLD);
        reg(new Tower(), Items.SCAFFOLDING, ModuleSection.WORLD);
        reg(new Nuker(), Items.NETHERITE_PICKAXE, ModuleSection.WORLD);
        reg(new FastBreak(), Items.DIAMOND_PICKAXE, ModuleSection.WORLD);
        reg(new FastPlace(), Items.BRICKS, ModuleSection.WORLD);
        reg(new AutoMine(), Items.IRON_PICKAXE, ModuleSection.WORLD);
        reg(new ChestStealer(), Items.CHEST_MINECART, ModuleSection.WORLD);
        reg(new AutoFarm(), Items.WHEAT, ModuleSection.WORLD);
        reg(new AutoFish(), Items.FISHING_ROD, ModuleSection.WORLD);
        reg(new BuildAssist(), Items.BRICKS, ModuleSection.WORLD);
        reg(new AntiAfk(), Items.CLOCK, ModuleSection.WORLD);
        reg(new FastUse(), Items.GOLDEN_APPLE, ModuleSection.WORLD);
        reg(new PacketMine(), Items.DIAMOND_PICKAXE, ModuleSection.WORLD);
        reg(new GhostHand(), Items.ENDER_PEARL, ModuleSection.WORLD);
        reg(new AutoTool(), Items.IRON_PICKAXE, ModuleSection.WORLD);
        reg(new NoBreakDelay(), Items.DIAMOND_PICKAXE, ModuleSection.WORLD);
        reg(new AutoWalk(), Items.LEATHER_BOOTS, ModuleSection.WORLD);
        reg(new AutoJump(), Items.RABBIT_FOOT, ModuleSection.WORLD);

        // Defensive
        reg(new AntiFire(), Items.MAGMA_CREAM, ModuleSection.DEFENSIVE);
        reg(new AntiBlind(), Items.INK_SAC, ModuleSection.DEFENSIVE);
        reg(new AntiWeb(), Items.COBWEB, ModuleSection.DEFENSIVE);
        reg(new AntiLevitation(), Items.SHULKER_SHELL, ModuleSection.DEFENSIVE);
        reg(new AntiSlowness(), Items.SOUL_LANTERN, ModuleSection.DEFENSIVE);
        reg(new AntiHunger(), Items.ROTTEN_FLESH, ModuleSection.DEFENSIVE);
        reg(new AntiPotion(), Items.BREWING_STAND, ModuleSection.DEFENSIVE);
        reg(new AntiCrash(), Items.BARRIER, ModuleSection.DEFENSIVE);
        reg(new AntiFreeze(), Items.PACKED_ICE, ModuleSection.DEFENSIVE);
        reg(new AutoTotem(), Items.TOTEM_OF_UNDYING, ModuleSection.DEFENSIVE);
        reg(new AutoArmor(), Items.DIAMOND_CHESTPLATE, ModuleSection.DEFENSIVE);
        reg(new AutoEat(), Items.COOKED_BEEF, ModuleSection.DEFENSIVE);

        // Existing custom cosmetics and the bundled searchable catalog.
        register(withIcon(new Cape("Cloud", "68f25dab817305fac760fc8e.gif"), Items.ELYTRA));
        register(withIcon(new Cape("Galaxy", "68f25e6a817305fac760fed9.gif"), Items.ELYTRA));
        register(withIcon(new Cape("Shadow", "68f2800084c544a757d23ea1.gif"), Items.ELYTRA));
        register(withIcon(new Cape("Aldi", "68f30a718ac4a645dc51ccaf.png"), Items.ELYTRA));
        register(withIcon(new Cape("Lightning", "68fe6fbe8ac4a645dc529ee7.gif"), Items.ELYTRA));
        register(withIcon(new Cape("Orbit", "6a236be691b47a1fbef95266.gif"), Items.ELYTRA));
        register(withIcon(new Cape("Rainbow", "skinmc-cape.png"), Items.ELYTRA));
        for (String design : BandanaDesigns.names()) {
            register(withIcon(new Bandana(design), Items.LEATHER_HELMET));
        }
        for (String design : WingDesigns.names()) {
            register(withIcon(new Wings(design), Items.PHANTOM_MEMBRANE));
        }
        for (String design : AccessoryDesigns.names()) {
            register(withIcon(new Accessory(design), Items.LEAD));
        }
        register(withIcon(new Hat(), Items.LEATHER_HELMET));
        for (String design : HatDesigns.names()) {
            register(withIcon(new HatDesign(design), Items.LEATHER_HELMET));
        }
        register(withIcon(new ColoredName(), Items.NAME_TAG));
        register(withIcon(new NameText(), Items.OAK_SIGN));
        register(withIcon(new Halo(), Items.GOLD_NUGGET));
        for (String design : AuraDesigns.OPTIONS) {
            register(withIcon(new Aura(design), Items.END_ROD));
        }
        for (CosmeticCatalog.Entry cosmetic : CosmeticCatalog.entries()) {
            register(withIcon(new CatalogCosmetic(cosmetic), CatalogCosmetic.iconFor(cosmetic)));
        }

        // Settings
        register(withIcon(new ClientSettings(), Items.AMETHYST_SHARD));

        // A module whose game data is missing on this Minecraft release is
        // switched off here, so an old config cannot enable it.
        for (Module module : modules) {
            if (!module.isAvailable()) {
                module.setEnabled(false);
            }
        }

        modules.sort(Comparator.comparingInt(m -> m.getCategory().ordinal()));
        // Registration order changed under the sort; drop any snapshot taken
        // before it so the first read sees the catalog order.
        moduleSnapshot = null;
        hudSnapshot = null;
        categorySnapshots.clear();
    }

    private static Module withIcon(Module module, Item item) {
        module.withIconItem(item);
        return module;
    }

    /** Registers a ??? module with its card icon and its section header. */
    private void reg(Module module, Item icon, ModuleSection section) {
        module.withIconItem(icon).withSection(section);
        register(module);
    }

    public static ModuleManager get() {
        return INSTANCE;
    }

    /** Snapshots are rebuilt after a registration, not on every frame. */
    private List<Module> moduleSnapshot;
    private List<HudModule> hudSnapshot;
    private final Map<ModuleCategory, List<Module>> categorySnapshots = new EnumMap<>(ModuleCategory.class);

    public void register(Module module) {
        modules.add(module);
        moduleSnapshot = null;
        hudSnapshot = null;
        categorySnapshots.clear();
        typeCache.clear();
        nameIndex = null;
        lookups.clear();
    }

    /**
     * Type lookup for code that runs every frame.
     *
     * <p>{@link #byName} streams the whole catalog and allocates an Optional; a
     * HUD module doing that per frame was measurable. Modules are registered once
     * at startup, so the first lookup is cached and later calls are a map read.
     * The cache is dropped whenever a module is registered.</p>
     */
    private final Map<Class<?>, Module> typeCache = new IdentityHashMap<>();

    /**
     * Lower-cased module name to module, built once. {@link #byName} is called
     * from the render thread (cosmetic preview, nametags, per-entity checks), so
     * streaming the whole catalog and comparing with {@code equalsIgnoreCase}
     * on every call was measurable: a JFR profile put it at roughly a quarter of
     * the render thread's samples. Names are final, so the index only needs to
     * be rebuilt when a module is registered.
     */
    private Map<String, Module> nameIndex;

    private Map<String, Module> nameIndex() {
        Map<String, Module> index = nameIndex;
        if (index == null) {
            index = new HashMap<>(modules.size() * 2);
            for (Module module : modules) {
                index.putIfAbsent(module.getName().toLowerCase(Locale.ROOT), module);
            }
            nameIndex = index;
        }
        return index;
    }

    /**
     * Exact query string to its resolved module. Callers pass constants, so this
     * keeps the per-frame path to a single hash lookup with no allocation (the
     * name index itself needs a lower-cased copy of the query).
     */
    private final Map<String, Optional<Module>> lookups = new HashMap<>();

    private Module find(String name) {
        if (name == null) {
            return null;
        }
        Optional<Module> hit = lookups.get(name);
        if (hit == null) {
            hit = Optional.ofNullable(resolve(name));
            lookups.put(name, hit);
        }
        return hit.orElse(null);
    }

    private Module resolve(String name) {
        Map<String, Module> index = nameIndex();
        Module hit = index.get(name.toLowerCase(Locale.ROOT));
        if (hit != null) {
            return hit;
        }
        // Names kept from older configs.
        if ("Sprint".equalsIgnoreCase(name)) {
            return index.get("togglesprint");
        }
        if ("No Weather".equalsIgnoreCase(name)) {
            return index.get("weather changer");
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    public <T extends Module> T cached(Class<T> type) {
        Module hit = typeCache.get(type);
        if (hit == null) {
            for (Module module : modules) {
                if (type.isInstance(module)) {
                    hit = module;
                    break;
                }
            }
            if (hit == null) {
                return null;
            }
            typeCache.put(type, hit);
        }
        return (T) hit;
    }

    public List<Module> getModules() {
        List<Module> snapshot = moduleSnapshot;
        if (snapshot == null) {
            snapshot = List.copyOf(modules);
            moduleSnapshot = snapshot;
        }
        return snapshot;
    }

    public List<Module> getByCategory(ModuleCategory category) {
        List<Module> snapshot = categorySnapshots.get(category);
        if (snapshot == null) {
            snapshot = modules.stream().filter(m -> m.getCategory() == category).toList();
            categorySnapshots.put(category, snapshot);
        }
        return snapshot;
    }

    public List<HudModule> getHudModules() {
        List<HudModule> snapshot = hudSnapshot;
        if (snapshot == null) {
            List<HudModule> result = new ArrayList<>();
            for (Module m : modules) {
                if (m instanceof HudModule hud) {
                    result.add(hud);
                }
            }
            snapshot = List.copyOf(result);
            hudSnapshot = snapshot;
        }
        return snapshot;
    }

    public Optional<Module> byName(String name) {
        return Optional.ofNullable(find(name));
    }

    public <T extends Module> Optional<T> byName(String name, Class<T> type) {
        Module module = find(name);
        return module != null && type.isInstance(module)
                ? Optional.of(type.cast(module))
                : Optional.empty();
    }
}
