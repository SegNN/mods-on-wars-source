package com.raiiiden.taczadditions.config;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.ForgeConfigSpec.BooleanValue;
import net.minecraftforge.common.ForgeConfigSpec.Builder;
import net.minecraftforge.common.ForgeConfigSpec.DoubleValue;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig.Type;
import org.apache.commons.lang3.tuple.Pair;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class TacZAdditionsConfig {
    private static final Logger LOGGER = LogManager.getLogger();
    public static final TacZAdditionsConfig.Server SERVER;
    public static final ForgeConfigSpec SERVER_SPEC;
    public static final TacZAdditionsConfig.Client CLIENT;
    public static final ForgeConfigSpec CLIENT_SPEC;

    public static void registerConfigs() {
        LOGGER.info("Registering TacZ Additions config files");
        ModLoadingContext.get().registerConfig(Type.CLIENT, CLIENT_SPEC);
        ModLoadingContext.get().registerConfig(Type.SERVER, SERVER_SPEC);
    }

    static {
        Pair<TacZAdditionsConfig.Server, ForgeConfigSpec> serverConfig = new Builder().configure(TacZAdditionsConfig.Server::new);
        SERVER_SPEC = (ForgeConfigSpec)serverConfig.getRight();
        SERVER = (TacZAdditionsConfig.Server)serverConfig.getLeft();
        Pair<TacZAdditionsConfig.Client, ForgeConfigSpec> clientConfig = new Builder().configure(TacZAdditionsConfig.Client::new);
        CLIENT_SPEC = (ForgeConfigSpec)clientConfig.getRight();
        CLIENT = (TacZAdditionsConfig.Client)clientConfig.getLeft();
    }

    public static class Client {
        public final BooleanValue enableMuzzleFlash;
        public final BooleanValue enableRecoilRecovery;
        public final BooleanValue enableGunMovement;
        public final BooleanValue enableStrafeMovement;
        public final BooleanValue enableScopeSway;
        public final DoubleValue strafeYawMultiplier;
        public final DoubleValue strafeRollMultiplier;
        public final DoubleValue aimStrafeYawMultiplier;
        public final DoubleValue aimStrafeRollMultiplier;
        public final DoubleValue maxStrafeYaw;
        public final DoubleValue maxStrafeRoll;
        public final DoubleValue strafeSmoothing;
        public final DoubleValue scopeSwayStrength;
        public final DoubleValue scopeSwaySpeed;
        public final DoubleValue scopeSwayMinZoom;
        public final DoubleValue crouchStabilizeTime;
        public final DoubleValue crouchSporadicTime;
        public final DoubleValue crouchCooldownTime;
        public final DoubleValue sporadicSwayStrength;
        public final DoubleValue sporadicSwaySpeed;
        public final DoubleValue hipfireYawMultiplier;
        public final DoubleValue hipfirePitchMultiplier;
        public final DoubleValue hipfireRollFactor;
        public final DoubleValue maxHipPitch;
        public final DoubleValue maxHipYaw;
        public final DoubleValue aimingYawMultiplier;
        public final DoubleValue aimingRollFactor;
        public final DoubleValue maxAimPitch;
        public final DoubleValue maxAimYaw;
        public final DoubleValue recoilVisualX;
        public final DoubleValue recoilVisualY;
        public final DoubleValue recoilVisualZ;
        public final DoubleValue dragSmoothing;
        public final DoubleValue decayFactor;
        public final DoubleValue momentumFactor;
        public final DoubleValue rollSensitivity;
        public final DoubleValue maxTiltAngle;
        public final BooleanValue magazineText;
        public final BooleanValue enableLaserDot;

        public Client(Builder builder) {
            builder.comment("TacZ Additions - Client Config").push("client");
            this.enableMuzzleFlash = builder.comment("If true, enables muzzle flash light rendering.").define("enableMuzzleFlash", true);
            this.enableRecoilRecovery = builder.comment("If true, recoil recovery is enabled (Default in TaCZ), disable to make recoil harder to control.")
                .define("enableRecoilRecovery", true);
            this.enableGunMovement = builder.comment("If false, disables all gun movement (sway, roll, etc).").define("enableGunMovement", true);
            this.enableStrafeMovement = builder.comment("If false, disables sway/roll from strafing movement.").define("enableStrafeMovement", true);
            this.enableScopeSway = builder.comment("Enable subtle camera sway when aiming with high-magnification scopes (4x+)")
                .define("enableScopeSway", true);
            builder.push("hipfire");
            this.hipfireYawMultiplier = builder.comment("Yaw multiplier when hip-firing.").defineInRange("yawMultiplier", 1.25, 0.0, 10.0);
            this.hipfirePitchMultiplier = builder.comment("Pitch multiplier when hip-firing.").defineInRange("pitchMultiplier", 1.2, 0.0, 10.0);
            this.hipfireRollFactor = builder.comment("Roll factor when hip-firing.").defineInRange("rollFactor", 2.75, 0.0, 10.0);
            this.maxHipPitch = builder.comment("Maximum pitch offset when hip-firing (degrees)").defineInRange("maxHipPitch", 6.0, 0.0, 45.0);
            this.maxHipYaw = builder.comment("Maximum yaw offset when hip-firing (degrees)").defineInRange("maxHipYaw", 12.0, 0.0, 45.0);
            builder.pop();
            builder.push("aim");
            this.aimingYawMultiplier = builder.comment("Yaw multiplier when aiming.").defineInRange("yawMultiplier", 0.6, 0.0, 10.0);
            this.aimingRollFactor = builder.comment("Roll factor when aiming.").defineInRange("rollFactor", 2.75, 0.0, 10.0);
            this.maxAimPitch = builder.comment("Maximum pitch offset when aiming (degrees)").defineInRange("maxAimPitch", 2.0, 0.0, 45.0);
            this.maxAimYaw = builder.comment("Maximum yaw offset when aiming (degrees)").defineInRange("maxAimYaw", 10.0, 0.0, 45.0);
            builder.pop();
            builder.push("strafe");
            this.strafeYawMultiplier = builder.comment("Yaw sway from strafing while hip-firing.").defineInRange("hipfireYawMultiplier", 0.0, 0.0, 40.0);
            this.strafeRollMultiplier = builder.comment("Roll tilt from strafing while hip-firing.").defineInRange("hipfireRollMultiplier", 20.0, 0.0, 40.0);
            this.aimStrafeYawMultiplier = builder.comment("Yaw sway from strafing while aiming.").defineInRange("aimingYawMultiplier", 0.0, 0.0, 40.0);
            this.aimStrafeRollMultiplier = builder.comment("Roll tilt from strafing while aiming.").defineInRange("aimingRollMultiplier", 20.0, 0.0, 40.0);
            this.maxStrafeYaw = builder.comment("Maximum yaw offset from strafing (degrees)").defineInRange("maxStrafeYaw", 6.0, 0.0, 20.0);
            this.maxStrafeRoll = builder.comment("Maximum roll angle from strafing (degrees)").defineInRange("maxStrafeRoll", 20.0, 0.0, 40.0);
            this.strafeSmoothing = builder.comment("Smoothing factor for strafe movement (higher = more responsive, lower = smoother)")
                .defineInRange("strafeSmoothing", 0.15, 0.01, 1.0);
            builder.pop();
            builder.push("recoil");
            this.recoilVisualX = builder.comment("Visual recoil X multiplier (left-right shake)").defineInRange("visualX", 0.0, 0.0, 10.0);
            this.recoilVisualY = builder.comment("Visual recoil Y multiplier (vertical bounce)").defineInRange("visualY", 0.0, 0.0, 10.0);
            this.recoilVisualZ = builder.comment("Visual recoil Z multiplier (kickback)").defineInRange("visualZ", 5.0, 0.0, 20.0);
            builder.pop();
            builder.push("scopeSway");
            this.scopeSwayStrength = builder.comment("Maximum sway arc when scoped (degrees)").defineInRange("strength", 0.01, 0.0, 1.0);
            this.scopeSwaySpeed = builder.comment("Seconds per full sway cycle").defineInRange("speed", 40.2, 1.0, 120.0);
            this.scopeSwayMinZoom = builder.comment("Minimum zoom level required before scope sway activates").defineInRange("minZoom", 4.0, 1.0, 100.0);
            this.crouchStabilizeTime = builder.comment("Milliseconds to hold crouch to stabilize sway")
                .defineInRange("crouchStabilizeTime", 3000.0, 0.0, 10000.0);
            this.crouchSporadicTime = builder.comment("Milliseconds of sporadic sway after stabilizing")
                .defineInRange("crouchSporadicTime", 3000.0, 0.0, 10000.0);
            this.crouchCooldownTime = builder.comment("Milliseconds cooldown after sporadic phase before you can stabilize again")
                .defineInRange("crouchCooldownTime", 8000.0, 0.0, 20000.0);
            this.sporadicSwayStrength = builder.comment("Multiplier for sway strength during sporadic phase")
                .defineInRange("sporadicSwayStrength", 7.0, 1.0, 10.0);
            this.sporadicSwaySpeed = builder.comment("Multiplier for sway speed during sporadic phase").defineInRange("sporadicSwaySpeed", 0.3, 0.1, 5.0);
            builder.pop();
            this.dragSmoothing = builder.comment("Drag smoothing factor (lower = more inertia).").defineInRange("dragSmoothing", 0.2, 0.0, 1.0);
            this.decayFactor = builder.comment("Decay factor for motion smoothing.").defineInRange("decayFactor", 0.85, 0.0, 1.0);
            this.momentumFactor = builder.comment("Velocity influence on final position.").defineInRange("momentumFactor", 0.45, 0.0, 1.0);
            this.rollSensitivity = builder.comment("Roll rotation sensitivity.").defineInRange("rollSensitivity", 1.2, 0.0, 10.0);
            this.maxTiltAngle = builder.comment("Maximum roll angle (degrees).").defineInRange("maxTiltAngle", 20.0, 0.0, 180.0);
            builder.pop();
            builder.push("experimental");
            this.magazineText = builder.comment("If true, shows floating magazine ammo text (experimental).").define("magazineText", false);
            this.enableLaserDot = builder.comment("If true, renders laser dot particles when using laser attachments").define("enableLaserDot", true);
            builder.pop();
        }
    }

    public static class Server {
        public final BooleanValue enableMuzzleFlash;
        public final DoubleValue recoilPistolVertical;
        public final DoubleValue recoilRifleVertical;
        public final DoubleValue recoilSniperVertical;
        public final DoubleValue recoilSMGVertical;
        public final DoubleValue recoilShotgunVertical;
        public final DoubleValue recoilRPGVertical;
        public final DoubleValue recoilMGVertical;
        public final DoubleValue recoilPistolHorizontal;
        public final DoubleValue recoilRifleHorizontal;
        public final DoubleValue recoilSniperHorizontal;
        public final DoubleValue recoilSMGHorizontal;
        public final DoubleValue recoilShotgunHorizontal;
        public final DoubleValue recoilRPGHorizontal;
        public final DoubleValue recoilMGHorizontal;

        public Server(Builder builder) {
            builder.comment("TacZ Additions - Server Config").push("server");
            this.enableMuzzleFlash = builder.comment("If false, muzzle flash will not be sent to clients.").define("enableMuzzleFlash", true);
            this.recoilPistolVertical = builder.comment("Vertical recoil multiplier for pistols").defineInRange("recoilPistolVertical", 1.0, 0.0, 10.0);
            this.recoilRifleVertical = builder.comment("Vertical recoil multiplier for rifles").defineInRange("recoilRifleVertical", 1.0, 0.0, 10.0);
            this.recoilSniperVertical = builder.comment("Vertical recoil multiplier for snipers").defineInRange("recoilSniperVertical", 1.0, 0.0, 10.0);
            this.recoilSMGVertical = builder.comment("Vertical recoil multiplier for SMGs").defineInRange("recoilSMGVertical", 1.0, 0.0, 10.0);
            this.recoilShotgunVertical = builder.comment("Vertical recoil multiplier for shotguns").defineInRange("recoilShotgunVertical", 1.0, 0.0, 10.0);
            this.recoilRPGVertical = builder.comment("Vertical recoil multiplier for RPGs").defineInRange("recoilRPGVertical", 1.0, 0.0, 10.0);
            this.recoilMGVertical = builder.comment("Vertical recoil multiplier for MGs").defineInRange("recoilMGVertical", 1.0, 0.0, 10.0);
            this.recoilPistolHorizontal = builder.comment("Horizontal recoil multiplier for pistols").defineInRange("recoilPistolHorizontal", 1.0, 0.0, 10.0);
            this.recoilRifleHorizontal = builder.comment("Horizontal recoil multiplier for rifles").defineInRange("recoilRifleHorizontal", 1.0, 0.0, 10.0);
            this.recoilSniperHorizontal = builder.comment("Horizontal recoil multiplier for snipers").defineInRange("recoilSniperHorizontal", 1.0, 0.0, 10.0);
            this.recoilSMGHorizontal = builder.comment("Horizontal recoil multiplier for SMGs").defineInRange("recoilSMGHorizontal", 1.0, 0.0, 10.0);
            this.recoilShotgunHorizontal = builder.comment("Horizontal recoil multiplier for shotguns")
                .defineInRange("recoilShotgunHorizontal", 1.0, 0.0, 10.0);
            this.recoilRPGHorizontal = builder.comment("Horizontal recoil multiplier for RPGs").defineInRange("recoilRPGHorizontal", 1.0, 0.0, 10.0);
            this.recoilMGHorizontal = builder.comment("Horizontal recoil multiplier for MGs").defineInRange("recoilMGHorizontal", 1.0, 0.0, 10.0);
            builder.pop();
        }
    }
}
