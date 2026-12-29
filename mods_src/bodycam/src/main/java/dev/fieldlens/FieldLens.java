package dev.fieldlens;

import com.mojang.blaze3d.platform.InputConstants.Type;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.loading.FMLPaths;
import org.joml.Vector4f;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class FieldLens {
    public static final Logger LOG = LoggerFactory.getLogger("Bodycam");
    public static LensConfig config = new LensConfig();
    public static final CameraRig RIG = new CameraRig();
    static final RecordingClock RECORDING = new RecordingClock();
    public static final List<CameraProfile> installed = List.of(CameraProfile.FIELDTAPE);
    public static KeyMapping OPEN;
    private static Path configPath;

    public static void initialize() {
        configPath = FMLPaths.CONFIGDIR.get().resolve("bodycam-experimental.json");
        config = LensConfig.load(configPath);
        config.activeCamera = "fieldtape";
        save();
        RecorderOverlay.prepare();
        LOG.info("Bodycam Forge experimental ready");
    }

    public static KeyMapping openKey() {
        if (OPEN == null) {
            OPEN = new KeyMapping("key.fieldlens.tablet", Type.KEYSYM, 344, "key.category.fieldlens.bodycam");
        }

        return OPEN;
    }

    public static CameraProfile profile() {
        return CameraProfile.FIELDTAPE;
    }

    public static LensConfig.ProfileSettings settings() {
        return config.fieldtape;
    }

    public static void save() {
        if (configPath != null) {
            config.save(configPath);
        }
    }

    public static boolean active() {
        Minecraft mc = Minecraft.getInstance();
        return config.enabled
            && mc.level != null
            && mc.player != null
            && mc.getCameraEntity() == mc.player
            && mc.options.getCameraType().isFirstPerson()
            && !mc.player.isSleeping()
            && !mc.player.isDeadOrDying()
            && !mc.player.isSpectator();
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        LensRenderer.idleTick();
        RECORDING.update(mc.level, mc.player, active(), mc.isPaused(), System.nanoTime());
        if (OPEN != null) {
            while (OPEN.consumeClick()) {
                if (mc.screen == null && mc.level != null && mc.player != null && !mc.player.isDeadOrDying()) {
                    mc.setScreen(new ClassicSettingsScreen(null));
                }
            }
        }
    }

    public static Vec3 project(Vec3 point) {
        Vec3 d = point.subtract(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition());
        Vector4f v = new Vector4f((float)d.x, (float)d.y, (float)d.z, 1.0F);
        v.mul(LensRenderer.worldView).mul(LensRenderer.worldProjection);
        return v.w > 0.001 ? new Vec3(v.x / v.w, v.y / v.w, v.z / v.w) : new Vec3(Double.NaN, Double.NaN, Double.NaN);
    }

    public static Vec3 recordedAim() {
        Vec3 point = project(RIG.aimPoint);
        if (Double.isFinite(point.x + point.y) && LensRenderer.canRender() && !LensRenderer.unavailable) {
            Minecraft mc = Minecraft.getInstance();
            LensGeometry.Point result = LensGeometry.displayRecorded(
                point.x,
                point.y,
                profile().distortion * settings().optics,
                (double)mc.getWindow().getWidth() / mc.getWindow().getHeight(),
                RIG.pose,
                settings().optics
            );
            return new Vec3(result.x(), result.y(), point.z);
        } else {
            return point;
        }
    }
}
