package dev.fieldlens;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public final class LensConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    public int schemaVersion = 4;
    public String activeCamera = "fieldtape";
    public boolean enabled = true;
    public boolean interferenceEnabled = false;
    public LensConfig.ProfileSettings fieldtape = defaults(CameraProfile.FIELDTAPE);
    public LensConfig.ProfileSettings trailcam = new LensConfig.ProfileSettings();

    public LensConfig.ProfileSettings settings(CameraProfile profile) {
        return profile == CameraProfile.FIELDTAPE ? this.fieldtape : this.trailcam;
    }

    public static LensConfig.ProfileSettings defaults(CameraProfile profile) {
        LensConfig.ProfileSettings settings = new LensConfig.ProfileSettings();
        if (profile == CameraProfile.FIELDTAPE) {
            settings.renderScale = 1.5;
            settings.waterDrops = false;
        }

        return settings;
    }

    public void sanitize() {
        if (this.fieldtape == null) {
            this.fieldtape = defaults(CameraProfile.FIELDTAPE);
        }

        if (this.trailcam == null) {
            this.trailcam = new LensConfig.ProfileSettings();
        }

        if (this.schemaVersion < 3) {
            this.fieldtape = defaults(CameraProfile.FIELDTAPE);
            this.trailcam = new LensConfig.ProfileSettings();
            this.activeCamera = "fieldtape";
            this.enabled = true;
            this.schemaVersion = 3;
        }

        this.fieldtape.sanitize();
        this.trailcam.sanitize();
        if (this.schemaVersion < 4) {
            if (this.fieldtape.renderScale == 2.0) {
                this.fieldtape.renderScale = 1.5;
            }

            this.schemaVersion = 4;
        }

        if (!"trailcam".equals(this.activeCamera)) {
            this.activeCamera = "fieldtape";
        }
    }

    public static LensConfig load(Path path) {
        if (Files.exists(path)) {
            try {
                LensConfig var9;
                try (BufferedReader reader = Files.newBufferedReader(path)) {
                    LensConfig result = (LensConfig)GSON.fromJson(reader, LensConfig.class);
                    if (result == null) {
                        throw new IOException("Empty configuration");
                    }

                    if (result.schemaVersion < 3) {
                        Path backup = path.resolveSibling(path.getFileName() + ".before-1.2.0.bak");
                        if (!Files.exists(backup)) {
                            Files.copy(path, backup);
                        }
                    }

                    if (result.schemaVersion < 4) {
                        Path backup = path.resolveSibling(path.getFileName() + ".before-1.7.9.bak");
                        if (!Files.exists(backup)) {
                            Files.copy(path, backup);
                        }
                    }

                    result.sanitize();
                    var9 = result;
                }

                return var9;
            } catch (Exception var7) {
                FieldLens.LOG.warn("Invalid Field Lens config; preserving a backup and using defaults", var7);

                try {
                    Files.copy(path, path.resolveSibling(path.getFileName() + ".invalid-" + System.currentTimeMillis()));
                } catch (IOException var4) {
                    FieldLens.LOG.warn("Cannot back up invalid config", var4);
                }
            }
        }

        return new LensConfig();
    }

    public void save(Path path) {
        this.sanitize();

        try {
            Files.createDirectories(path.getParent());
            Path temp = path.resolveSibling(path.getFileName() + ".tmp");
            Files.writeString(temp, GSON.toJson(this) + System.lineSeparator());

            try {
                Files.move(temp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException var4) {
                Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException var5) {
            FieldLens.LOG.error("Cannot save Field Lens settings", var5);
        }
    }

    private static double finite(double value, double fallback, double low, double high) {
        return Double.isFinite(value) ? Compat.clamp(value, low, high) : fallback;
    }

    public static final class ProfileSettings {
        public double motion = 1.0;
        public double inertia = 1.0;
        public double stabilizationSpeed = 1.0;
        public double looseMountReturnSpeed = 1.0;
        public double followDelay = 0.08;
        public boolean antiAliasing = true;
        public double renderScale = 2.0;
        public double breathing = 1.0;
        public double impacts = 1.0;
        public double directionLean = 1.0;
        public double height = 1.0;
        public double wideAngle = 1.0;
        public double optics = 1.0;
        public double frameRoundness = 1.0;
        public double darkening = 1.0;
        public double grain = 0.7;
        public double condensation = 1.0;
        public double interference = 0.65;
        public boolean postProcessing = true;
        public boolean recordingOverlay = true;
        public boolean overlayLeft = false;
        public boolean overlayDate = true;
        public boolean overlayTimer = true;
        public boolean overlayRec = true;
        public boolean showCrosshair = true;
        public boolean signalScreen = true;
        public double signalGlitch = 1.0;
        public boolean looseMount = false;
        public double looseMountStrength = 1.0;
        public boolean colorGrade = true;
        public boolean automaticExposure = false;
        public boolean automaticWhiteBalance = true;
        public boolean lowLightSensor = true;
        public boolean waterDrops = true;
        public boolean stableFov = true;

        public void sanitize() {
            this.motion = LensConfig.finite(this.motion, 1.0, 0.0, 5.0);
            this.directionLean = LensConfig.finite(this.directionLean, 1.0, 0.0, 5.0);
            this.frameRoundness = LensConfig.finite(this.frameRoundness, 1.0, 0.0, 5.0);
            this.looseMountStrength = LensConfig.finite(this.looseMountStrength, 1.0, 0.0, 5.0);
            this.inertia = LensConfig.finite(this.inertia, 1.0, 0.0, 5.0);
            this.stabilizationSpeed = LensConfig.finite(this.stabilizationSpeed, 1.0, 0.1, 5.0);
            this.looseMountReturnSpeed = LensConfig.finite(this.looseMountReturnSpeed, 1.0, 0.1, 5.0);
            this.followDelay = LensConfig.finite(this.followDelay, 0.08, 0.0, 0.5);
            this.breathing = LensConfig.finite(this.breathing, 1.0, 0.0, 5.0);
            this.impacts = LensConfig.finite(this.impacts, 1.0, 0.0, 5.0);
            this.renderScale = !Double.isFinite(this.renderScale)
                ? 2.0
                : (
                    this.renderScale < 1.125
                        ? 1.0
                        : (
                            this.renderScale < 1.375
                                ? 1.25
                                : (
                                    this.renderScale < 1.75
                                        ? 1.5
                                        : (
                                            this.renderScale < 2.25
                                                ? 2.0
                                                : (this.renderScale < 2.75 ? 2.5 : (this.renderScale < 3.25 ? 3.0 : (this.renderScale < 3.75 ? 3.5 : 4.0)))
                                        )
                                )
                        )
                );
            this.height = LensConfig.finite(this.height, 1.0, 0.0, 2.0);
            this.wideAngle = LensConfig.finite(this.wideAngle, 1.0, 0.0, 2.0);
            this.optics = LensConfig.finite(this.optics, 1.0, 0.0, 5.0);
            this.darkening = LensConfig.finite(this.darkening, 1.0, 0.0, 2.0);
            this.grain = LensConfig.finite(this.grain, 0.7, 0.0, 5.0);
            this.condensation = LensConfig.finite(this.condensation, 1.0, 0.0, 5.0);
            this.signalGlitch = LensConfig.finite(this.signalGlitch, 1.0, 0.0, 2.0);
            this.interference = LensConfig.finite(this.interference, 0.65, 0.0, 5.0);
        }
    }
}
