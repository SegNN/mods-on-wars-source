package ru.liko.tacz_mechanics;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.ForgeConfigSpec.BooleanValue;
import net.minecraftforge.common.ForgeConfigSpec.Builder;
import net.minecraftforge.common.ForgeConfigSpec.DoubleValue;
import net.minecraftforge.common.ForgeConfigSpec.IntValue;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.event.config.ModConfigEvent.Unloading;

@EventBusSubscriber(
    modid = "tacz_mechanics",
    bus = Bus.MOD
)
public class Config {
    private static final Builder CLIENT_BUILDER = new Builder();
    private static final Builder SERVER_BUILDER = new Builder();
    private static final BooleanValue DEBUG = SERVER_BUILDER.comment("Enable debug logging for all mechanics (spams logs, use only for testing)")
        .define("debug", false);
    public static boolean debug;
    static final ForgeConfigSpec CLIENT_SPEC = CLIENT_BUILDER.build();
    static final ForgeConfigSpec SERVER_SPEC = SERVER_BUILDER.build();

    @SubscribeEvent
    static void onLoad(ModConfigEvent event) {
        if (!(event instanceof Unloading)) {
            if (event.getConfig().getSpec() == CLIENT_SPEC) {
                Config.Suppression.loadClient();
                Config.FreeAim.loadClient();
            }

            if (event.getConfig().getSpec() == SERVER_SPEC) {
                debug = (Boolean)DEBUG.get();
                Config.Tweaks.load();
                Config.DistantFire.load();
                Config.Whizz.load();
                Config.Ricochet.load();
                Config.Suppression.loadServer();
                Config.FreeAim.loadServer();
                Config.Movement.load();
            }
        }
    }

    static {
        Config.Tweaks.init();
        Config.DistantFire.init();
        Config.Whizz.init();
        Config.Suppression.init();
        Config.Ricochet.init();
        Config.FreeAim.init();
        Config.Movement.init();
    }

    public static final class DistantFire {
        private static final BooleanValue ENABLED = Config.SERVER_BUILDER
            .comment("Enable distant fire sounds (hear gunshots from far away)")
            .define("distantFire.enabled", true);
        private static final IntValue MIN_DISTANCE = Config.SERVER_BUILDER
            .comment("Minimum distance (blocks) for distant fire effect to start")
            .defineInRange("distantFire.minDistance", 64, 16, 500);
        private static final IntValue MAX_DISTANCE = Config.SERVER_BUILDER
            .comment("Maximum distance (blocks) to hear distant fire")
            .defineInRange("distantFire.maxDistance", 300, 100, 1000);
        private static final DoubleValue VOLUME_MULTIPLIER = Config.SERVER_BUILDER
            .comment("Volume multiplier for distant fire sounds")
            .defineInRange("distantFire.volumeMultiplier", 0.7, 0.1, 1.0);
        public static boolean enabled;
        public static int minDistance;
        public static int maxDistance;
        public static double volumeMultiplier;

        private static void load() {
            enabled = (Boolean)ENABLED.get();
            minDistance = (Integer)MIN_DISTANCE.get();
            maxDistance = (Integer)MAX_DISTANCE.get();
            volumeMultiplier = (Double)VOLUME_MULTIPLIER.get();
        }

        static void init() {
        }

        private DistantFire() {
        }
    }

    public static final class FreeAim {
        private static final BooleanValue ENABLED = Config.SERVER_BUILDER
            .comment("Enable free aim - gun direction lags behind camera movement")
            .define("freeAim.enabled", true);
        private static final DoubleValue MAX_ANGLE = Config.SERVER_BUILDER
            .comment("Maximum angle (degrees) the gun can deviate from view direction")
            .defineInRange("freeAim.maxAngle", 2.5, 0.5, 25.0);
        private static final DoubleValue LERP_SPEED = Config.SERVER_BUILDER
            .comment("Speed at which the gun catches up to view direction (0.0-1.0, higher = faster)")
            .defineInRange("freeAim.lerpSpeed", 0.15, 0.01, 1.0);
        private static final BooleanValue DISABLE_WHEN_AIMING = Config.SERVER_BUILDER
            .comment("Disable free aim when aiming down sights")
            .define("freeAim.disableWhenAiming", true);
        private static final DoubleValue CROSSHAIR_SCALE = Config.SERVER_BUILDER
            .comment("Scale factor for converting free aim angle to screen pixels")
            .defineInRange("freeAim.crosshairScale", 10.0, 1.0, 50.0);
        private static final BooleanValue DISABLE_CROSSHAIR_MOVEMENT = Config.SERVER_BUILDER
            .comment("Disable crosshair movement with free aim (crosshair stays centered)")
            .define("freeAim.disableCrosshairMovement", false);
        public static boolean enabled;
        public static double maxAngle;
        public static double lerpSpeed;
        public static boolean disableWhenAiming;
        public static double crosshairScale;
        public static boolean disableCrosshairMovement;

        private static void loadServer() {
            enabled = (Boolean)ENABLED.get();
            maxAngle = (Double)MAX_ANGLE.get();
            lerpSpeed = (Double)LERP_SPEED.get();
            disableWhenAiming = (Boolean)DISABLE_WHEN_AIMING.get();
        }

        private static void loadClient() {
            crosshairScale = (Double)CROSSHAIR_SCALE.get();
            disableCrosshairMovement = (Boolean)DISABLE_CROSSHAIR_MOVEMENT.get();
        }

        static void init() {
        }

        private FreeAim() {
        }
    }

    public static final class Movement {
        private static final BooleanValue ENABLED = Config.SERVER_BUILDER
            .comment("Enable advanced movement mechanics (sitting, crawling, leaning, sliding)")
            .define("movement.enabled", true);
        private static final BooleanValue SIT_ENABLED = Config.SERVER_BUILDER.comment("Enable sitting/crouching pose").define("movement.sitEnabled", true);
        private static final BooleanValue CRAWL_ENABLED = Config.SERVER_BUILDER.comment("Enable crawling/prone pose").define("movement.crawlEnabled", true);
        private static final BooleanValue SLIDE_ENABLED = Config.SERVER_BUILDER
            .comment("Enable sliding when sprinting + sit key")
            .define("movement.slideEnabled", true);
        private static final DoubleValue SLIDE_MAX_FORCE = Config.SERVER_BUILDER
            .comment("Maximum sliding force")
            .defineInRange("movement.slideMaxForce", 1.0, 0.1, 3.0);
        private static final BooleanValue LEAN_AUTO_HOLD = Config.SERVER_BUILDER
            .comment("Auto-hold lean position (toggle mode)")
            .define("movement.leanAutoHold", false);
        private static final BooleanValue LEAN_MOUSE_CORRECTION = Config.SERVER_BUILDER
            .comment("Correct mouse input when leaning")
            .define("movement.leanMouseCorrection", true);
        private static final BooleanValue CRAWL_BLOCK_VIEW = Config.SERVER_BUILDER
            .comment("Limit view angle when crawling")
            .define("movement.crawlBlockView", true);
        private static final DoubleValue CRAWL_BLOCK_ANGLE = Config.SERVER_BUILDER
            .comment("Maximum view angle when crawling (in degrees)")
            .defineInRange("movement.crawlBlockAngle", 90.0, 30.0, 180.0);
        private static final DoubleValue SIT_COOLDOWN = Config.SERVER_BUILDER
            .comment("Cooldown between sit actions (seconds)")
            .defineInRange("movement.sitCooldown", 0.75, 0.0, 5.0);
        private static final DoubleValue CRAWL_COOLDOWN = Config.SERVER_BUILDER
            .comment("Cooldown between crawl actions (seconds)")
            .defineInRange("movement.crawlCooldown", 0.75, 0.0, 5.0);
        private static final DoubleValue LEAN_COOLDOWN = Config.SERVER_BUILDER
            .comment("Cooldown between lean actions (seconds)")
            .defineInRange("movement.leanCooldown", 0.0, 0.0, 5.0);
        private static final BooleanValue SIT_AUTO_HOLD = Config.SERVER_BUILDER
            .comment("Auto-hold sit position (toggle mode)")
            .define("movement.sitAutoHold", true);
        private static final DoubleValue SIT_HEIGHT = Config.SERVER_BUILDER
            .comment("Hitbox height when sitting/crouching")
            .defineInRange("movement.sitHeight", 1.2, 0.2, 3.0);
        private static final DoubleValue SIT_WIDTH = Config.SERVER_BUILDER
            .comment("Hitbox width when sitting/crouching")
            .defineInRange("movement.sitWidth", 0.6, 0.1, 3.0);
        private static final DoubleValue SIT_EYE_HEIGHT = Config.SERVER_BUILDER
            .comment("Eye height when sitting/crouching")
            .defineInRange("movement.sitEyeHeight", 1.0, 0.1, 3.0);
        private static final DoubleValue CRAWL_HEIGHT = Config.SERVER_BUILDER
            .comment("Hitbox height when crawling")
            .defineInRange("movement.crawlHeight", 0.6, 0.1, 3.0);
        private static final DoubleValue CRAWL_WIDTH = Config.SERVER_BUILDER
            .comment("Hitbox width when crawling")
            .defineInRange("movement.crawlWidth", 0.6, 0.1, 3.0);
        private static final DoubleValue CRAWL_EYE_HEIGHT = Config.SERVER_BUILDER
            .comment("Eye height when crawling")
            .defineInRange("movement.crawlEyeHeight", 0.4, 0.1, 3.0);
        private static final DoubleValue SIT_Y_OFFSET = Config.SERVER_BUILDER
            .comment("Vertical offset for sitting hitbox (positive = up, negative = down)")
            .defineInRange("movement.sitYOffset", 0.0, -5.0, 5.0);
        private static final DoubleValue CRAWL_Y_OFFSET = Config.SERVER_BUILDER
            .comment("Vertical offset for crawling hitbox (positive = up, negative = down)")
            .defineInRange("movement.crawlYOffset", 0.0, -5.0, 5.0);
        public static boolean enabled;
        public static boolean sitEnabled;
        public static boolean crawlEnabled;
        public static boolean slideEnabled;
        public static double slideMaxForce;
        public static boolean leanAutoHold;
        public static boolean leanMouseCorrection;
        public static boolean crawlBlockView;
        public static double crawlBlockAngle;
        public static double sitCooldown;
        public static double crawlCooldown;
        public static double leanCooldown;
        public static boolean sitAutoHold;
        public static float sitHeight;
        public static float sitWidth;
        public static float sitEyeHeight;
        public static float crawlHeight;
        public static float crawlWidth;
        public static float crawlEyeHeight;
        public static float sitYOffset;
        public static float crawlYOffset;

        private static void load() {
            enabled = (Boolean)ENABLED.get();
            sitEnabled = (Boolean)SIT_ENABLED.get();
            crawlEnabled = (Boolean)CRAWL_ENABLED.get();
            slideEnabled = (Boolean)SLIDE_ENABLED.get();
            slideMaxForce = (Double)SLIDE_MAX_FORCE.get();
            leanAutoHold = (Boolean)LEAN_AUTO_HOLD.get();
            leanMouseCorrection = (Boolean)LEAN_MOUSE_CORRECTION.get();
            crawlBlockView = (Boolean)CRAWL_BLOCK_VIEW.get();
            crawlBlockAngle = (Double)CRAWL_BLOCK_ANGLE.get();
            sitCooldown = (Double)SIT_COOLDOWN.get();
            crawlCooldown = (Double)CRAWL_COOLDOWN.get();
            leanCooldown = (Double)LEAN_COOLDOWN.get();
            sitAutoHold = (Boolean)SIT_AUTO_HOLD.get();
            sitHeight = ((Double)SIT_HEIGHT.get()).floatValue();
            sitWidth = ((Double)SIT_WIDTH.get()).floatValue();
            sitEyeHeight = ((Double)SIT_EYE_HEIGHT.get()).floatValue();
            crawlHeight = ((Double)CRAWL_HEIGHT.get()).floatValue();
            crawlWidth = ((Double)CRAWL_WIDTH.get()).floatValue();
            crawlEyeHeight = ((Double)CRAWL_EYE_HEIGHT.get()).floatValue();
            sitYOffset = ((Double)SIT_Y_OFFSET.get()).floatValue();
            crawlYOffset = ((Double)CRAWL_Y_OFFSET.get()).floatValue();
        }

        static void init() {
        }

        private Movement() {
        }
    }

    public static final class Ricochet {
        private static final BooleanValue ENABLED = Config.SERVER_BUILDER.comment("Enable bullet ricochet off blocks").define("ricochet.enabled", true);
        private static final BooleanValue DEMO_PRESET = Config.SERVER_BUILDER
            .comment("Enable demo ricochet preset (forces 100% ricochet-friendly values)")
            .define("ricochet.demoPreset", false);
        private static final BooleanValue DEBUG = Config.SERVER_BUILDER.comment("Enable debug logging for ricochet decisions").define("ricochet.debug", false);
        private static final DoubleValue MIN_SPEED = Config.SERVER_BUILDER
            .comment("Minimum bullet speed required to ricochet")
            .defineInRange("ricochet.minSpeed", 1.0, 0.05, 100.0);
        private static final DoubleValue MIN_ANGLE = Config.SERVER_BUILDER
            .comment("Minimum incidence angle (degrees) from surface normal to allow ricochet")
            .defineInRange("ricochet.minAngle", 60.0, 10.0, 89.0);
        private static final IntValue MAX_BOUNCES = Config.SERVER_BUILDER
            .comment("Maximum number of ricochets per bullet")
            .defineInRange("ricochet.maxBounces", 1, 0, 10);
        private static final DoubleValue SPEED_MULTIPLIER = Config.SERVER_BUILDER
            .comment("Speed multiplier applied after ricochet")
            .defineInRange("ricochet.speedMultiplier", 0.6, 0.1, 1.0);
        private static final DoubleValue CHANCE = Config.SERVER_BUILDER
            .comment("Chance of ricochet when conditions are met (0.0-1.0)")
            .defineInRange("ricochet.chance", 0.35, 0.0, 1.0);
        public static boolean enabled;
        public static boolean demoPreset;
        public static boolean debug;
        public static double minSpeed;
        public static double minAngle;
        public static int maxBounces;
        public static double speedMultiplier;
        public static double chance;

        private static void load() {
            enabled = (Boolean)ENABLED.get();
            demoPreset = (Boolean)DEMO_PRESET.get();
            debug = (Boolean)DEBUG.get();
            if (demoPreset) {
                minSpeed = 0.05;
                minAngle = 10.0;
                maxBounces = 3;
                speedMultiplier = 0.8;
                chance = 1.0;
            } else {
                minSpeed = (Double)MIN_SPEED.get();
                minAngle = (Double)MIN_ANGLE.get();
                maxBounces = (Integer)MAX_BOUNCES.get();
                speedMultiplier = (Double)SPEED_MULTIPLIER.get();
                chance = (Double)CHANCE.get();
            }
        }

        static void init() {
        }

        private Ricochet() {
        }
    }

    public static final class Suppression {
        private static final BooleanValue ENABLED = Config.SERVER_BUILDER
            .comment("Enable suppression visual effect when bullets fly near or impact nearby")
            .define("suppression.enabled", true);
        private static final DoubleValue DETECTION_RADIUS = Config.SERVER_BUILDER
            .comment("Maximum distance (blocks) for suppression detection")
            .defineInRange("suppression.detectionRadius", 10.0, 1.0, 50.0);
        private static final DoubleValue FLYBY_INTENSITY = Config.SERVER_BUILDER
            .comment("Base intensity added per bullet fly-by at closest range (0.0-1.0)")
            .defineInRange("suppression.flybyIntensity", 0.25, 0.01, 1.0);
        private static final DoubleValue IMPACT_INTENSITY_MULTIPLIER = Config.SERVER_BUILDER
            .comment("Intensity multiplier for bullet impacts near player (relative to fly-by)")
            .defineInRange("suppression.impactIntensityMultiplier", 0.7, 0.1, 2.0);
        private static final DoubleValue SHAKE_INTENSITY = Config.CLIENT_BUILDER
            .comment("Camera shake intensity multiplier (0.0-3.0)")
            .defineInRange("suppression.shakeIntensity", 1.0, 0.0, 3.0);
        private static final DoubleValue SHAKE_SPEED = Config.CLIENT_BUILDER
            .comment("Camera shake speed (frequency of shakes)")
            .defineInRange("suppression.shakeSpeed", 1.0, 0.0, 3.0);
        private static final DoubleValue DECAY_RATE = Config.CLIENT_BUILDER
            .comment("Suppression decay per tick (how fast the effect fades)")
            .defineInRange("suppression.decayRate", 0.015, 0.001, 0.2);
        private static final DoubleValue MAX_INTENSITY = Config.SERVER_BUILDER
            .comment("Maximum suppression intensity (0.0-1.0)")
            .defineInRange("suppression.maxIntensity", 1.0, 0.1, 1.0);
        private static final DoubleValue BLUR_STRENGTH = Config.SERVER_BUILDER
            .comment("Blur effect strength multiplier")
            .defineInRange("suppression.blurStrength", 1.0, 0.0, 3.0);
        private static final DoubleValue VIGNETTE_STRENGTH = Config.SERVER_BUILDER
            .comment("Vignette darkening strength multiplier")
            .defineInRange("suppression.vignetteStrength", 1.0, 0.0, 3.0);
        private static final DoubleValue DESATURATION_STRENGTH = Config.SERVER_BUILDER
            .comment("Color desaturation strength multiplier")
            .defineInRange("suppression.desaturationStrength", 1.0, 0.0, 3.0);
        public static boolean enabled;
        public static double detectionRadius;
        public static double flybyIntensity;
        public static double impactIntensityMultiplier;
        public static double shakeIntensity;
        public static double shakeSpeed;
        public static double decayRate;
        public static double maxIntensity;
        public static double blurStrength;
        public static double vignetteStrength;
        public static double desaturationStrength;

        private static void loadServer() {
            enabled = (Boolean)ENABLED.get();
            detectionRadius = (Double)DETECTION_RADIUS.get();
            flybyIntensity = (Double)FLYBY_INTENSITY.get();
            impactIntensityMultiplier = (Double)IMPACT_INTENSITY_MULTIPLIER.get();
        }

        private static void loadClient() {
            decayRate = (Double)DECAY_RATE.get();
            shakeIntensity = (Double)SHAKE_INTENSITY.get();
            shakeSpeed = (Double)SHAKE_SPEED.get();
            maxIntensity = (Double)MAX_INTENSITY.get();
            blurStrength = (Double)BLUR_STRENGTH.get();
            vignetteStrength = (Double)VIGNETTE_STRENGTH.get();
            desaturationStrength = (Double)DESATURATION_STRENGTH.get();
        }

        static void init() {
        }

        private Suppression() {
        }
    }

    public static final class Tweaks {
        private static final BooleanValue ALWAYS_FILTER_BY_HAND = Config.SERVER_BUILDER
            .comment("Always enable filter by hand option in the gun smith table")
            .define("tweaks.alwaysFilterByHand", true);
        private static final BooleanValue SUPPRESS_HEAD_HIT_SOUNDS = Config.SERVER_BUILDER
            .comment("Suppresses the sound that plays when you land a headshot")
            .define("tweaks.suppressHeadHitSounds", false);
        private static final BooleanValue SUPPRESS_FLESH_HIT_SOUNDS = Config.SERVER_BUILDER
            .comment("Suppresses the sound that plays when you land a shot that is not a headshot")
            .define("tweaks.suppressFleshHitSounds", false);
        private static final BooleanValue SUPPRESS_KILL_SOUNDS = Config.SERVER_BUILDER
            .comment("Suppresses the sound that plays when you kill an entity with a gun")
            .define("tweaks.suppressKillSounds", false);
        private static final BooleanValue HIDE_HIT_MARKERS = Config.SERVER_BUILDER
            .comment("Hides hit markers when hitting entities")
            .define("tweaks.hideHitMarkers", false);
        private static final BooleanValue HIDE_GUN_CROSSHAIR = Config.SERVER_BUILDER
            .comment("Completely hides the gun crosshair (TACZ crosshair)")
            .define("tweaks.hideGunCrosshair", false);
        public static boolean alwaysFilterByHand;
        public static boolean suppressHeadHitSounds;
        public static boolean suppressFleshHitSounds;
        public static boolean suppressKillSounds;
        public static boolean hideHitMarkers;
        public static boolean hideGunCrosshair;

        private static void load() {
            alwaysFilterByHand = (Boolean)ALWAYS_FILTER_BY_HAND.get();
            suppressHeadHitSounds = (Boolean)SUPPRESS_HEAD_HIT_SOUNDS.get();
            suppressFleshHitSounds = (Boolean)SUPPRESS_FLESH_HIT_SOUNDS.get();
            suppressKillSounds = (Boolean)SUPPRESS_KILL_SOUNDS.get();
            hideHitMarkers = (Boolean)HIDE_HIT_MARKERS.get();
            hideGunCrosshair = (Boolean)HIDE_GUN_CROSSHAIR.get();
        }

        static void init() {
        }

        private Tweaks() {
        }
    }

    public static final class Whizz {
        private static final BooleanValue ENABLED = Config.SERVER_BUILDER
            .comment("Enable bullet whizz sounds (hear bullets passing by)")
            .define("whizz.enabled", true);
        public static boolean enabled;

        private static void load() {
            enabled = (Boolean)ENABLED.get();
        }

        static void init() {
        }

        private Whizz() {
        }
    }
}
