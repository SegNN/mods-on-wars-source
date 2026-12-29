package dev.fieldlens.weapon;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.fieldlens.FieldLens;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraftforge.fml.loading.FMLPaths;

public class ExperimentalConfig {
    public boolean freeAim = true;
    public boolean recenter = true;
    public boolean flashlightFringe = true;
    public boolean vanillaFreeAim = false;
    public boolean showAimDot = true;
    public boolean showFollowZones = false;
    public boolean flashlightWithLaser = false;
    public boolean muzzleLight = true;
    public boolean muzzleFlashEnabled = true;
    public boolean bulletTracers = true;
    public boolean waterShotEffects = true;
    public boolean builtInWeaponLight = false;
    public FlashlightMode lightMode = FlashlightMode.AUTO;
    public double weaponReturnSpeed = 1.0;
    public double adsReturnSpeed = 1.0;
    public double cameraFollowSpeed = 1.0;
    public double cameraReturnSpeed = 1.0;
    public double weaponPositionX = 1.0;
    public double weaponPositionY = 1.0;
    public double weaponPositionZ = 1.0;
    public TrueCamSettings trueCam = new TrueCamSettings();
    public double adsBreathing = 1.0;
    public double adsSway = 1.0;
    public double adsRecoil = 0.0;
    public boolean enhancedBulletMarks = true;
    public double settling = 1.0;
    public double gripAdjust = 1.0;
    public double beamAdaptation = 1.0;
    public double muzzleFlash = 1.0;
    public double muzzleSmoke = 1.0;
    public double impactParticles = 1.0;
    public double bulletMarks = 1.0;
    public double bulletMarkDistance = 64.0;
    public double bulletMarkLifetime = 40.0;
    public double screenReach = 0.86;
    public double fringeStrength = 0.35;

    public void sanitizeHandling() {
        if (this.trueCam == null) {
            this.trueCam = new TrueCamSettings();
        }

        this.trueCam.sanitize();
        this.cameraFollowSpeed = finite(this.cameraFollowSpeed, 0.1, 5.0);
        this.cameraReturnSpeed = finite(this.cameraReturnSpeed, 0.1, 5.0);
        this.weaponPositionX = finite(this.weaponPositionX, 0.0, 2.0);
        this.weaponPositionY = finite(this.weaponPositionY, 0.0, 2.0);
        this.weaponPositionZ = finite(this.weaponPositionZ, 0.0, 2.0);
    }

    private static double finite(double value, double min, double max) {
        return Double.isFinite(value) ? Math.max(min, Math.min(max, value)) : 1.0;
    }

    public void sanitizeSight() {
        this.weaponReturnSpeed = SightMotion.responseSpeed(this.weaponReturnSpeed);
        this.adsReturnSpeed = SightMotion.responseSpeed(this.adsReturnSpeed);
        this.bulletMarkDistance = Double.isFinite(this.bulletMarkDistance) ? Math.max(8.0, Math.min(128.0, this.bulletMarkDistance)) : 64.0;
        this.bulletMarkLifetime = Double.isFinite(this.bulletMarkLifetime) ? Math.max(10.0, Math.min(180.0, this.bulletMarkLifetime)) : 40.0;
        this.settling = SightMotion.strength(this.settling);
        this.gripAdjust = SightMotion.strength(this.gripAdjust);
        this.beamAdaptation = SightMotion.strength(this.beamAdaptation);
        this.muzzleFlash = SightMotion.strength(this.muzzleFlash);
        this.muzzleSmoke = SightMotion.strength(this.muzzleSmoke);
        this.impactParticles = SightMotion.strength(this.impactParticles);
        this.bulletMarks = SightMotion.strength(this.bulletMarks);
        this.adsBreathing = SightMotion.strength(this.adsBreathing);
        this.adsSway = SightMotion.strength(this.adsSway);
        this.adsRecoil = SightMotion.strength(this.adsRecoil);
    }

    private static Path path() {
        return FMLPaths.CONFIGDIR.get().resolve("bodycam-independent-aim.json");
    }

    public static ExperimentalConfig load() {
        try {
            Path target = path();
            Path source = Files.exists(target) ? target : FMLPaths.CONFIGDIR.get().resolve("bodycam-experimental-aim.json");
            ExperimentalConfig c = load(source);
            if (!Files.exists(target)) {
                c.save(target);
            }

            return c;
        } catch (Exception var3) {
            FieldLens.LOG.warn("Cannot load experimental settings", var3);
            return new ExperimentalConfig();
        }
    }

    static ExperimentalConfig load(Path file) throws IOException {
        if (!Files.exists(file)) {
            return new ExperimentalConfig();
        } else {
            String json = Files.readString(file);
            JsonObject document = JsonParser.parseString(json).getAsJsonObject();
            ExperimentalConfig c = (ExperimentalConfig)new GsonBuilder().create().fromJson(document, ExperimentalConfig.class);
            if (c == null) {
                return new ExperimentalConfig();
            } else {
                if (!document.has("trueCam")) {
                    c.adsRecoil = 0.0;
                }

                if (!document.has("muzzleFlashEnabled")) {
                    c.muzzleFlashEnabled = c.muzzleFlash > 0.0;
                }

                c.sanitizeSight();
                c.sanitizeHandling();
                c.sanitizeFileValues();
                return c;
            }
        }
    }

    private void sanitizeFileValues() {
        if (this.lightMode == null) {
            this.lightMode = FlashlightMode.AUTO;
        }

        this.screenReach = Double.isFinite(this.screenReach) ? Math.max(0.15, Math.min(0.95, this.screenReach)) : 0.86;
        this.fringeStrength = Double.isFinite(this.fringeStrength) ? Math.max(0.0, Math.min(1.0, this.fringeStrength)) : 0.35;
    }

    void save(Path file) throws IOException {
        this.sanitizeHandling();
        this.sanitizeSight();
        this.sanitizeFileValues();
        AtomicConfigFile.write(file, new GsonBuilder().setPrettyPrinting().create().toJson(this));
    }

    public void save() {
        try {
            this.save(path());
        } catch (Exception var2) {
            FieldLens.LOG.warn("Cannot save experimental settings", var2);
        }
    }
}
