package dev.mcsrts.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Type;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;

final class CommanderCamera {
    static final float PITCH = 35.264F;
    static final double FOV = 30.0;
    private static final double MIN_ZOOM = 18.0;
    private static final double MAX_ZOOM = 100.0;

    private Marker marker;
    private double focusX;
    private double focusY;
    private double focusZ;
    private float smoothYaw;
    private float targetYaw;
    private double currentZoom = 55.0;
    private double targetZoom = 55.0;
    private long lastFrameNs;
    private final Matrix4f viewProj = new Matrix4f();
    private final Matrix4f invViewProj = new Matrix4f();
    private Vec3 lastCamOrigin = Vec3.ZERO;
    private boolean matricesReady;

    void init(Vec3 pos, float yaw) {
        Minecraft mc = Minecraft.getInstance();
        this.focusX = pos.x;
        this.focusY = pos.y;
        this.focusZ = pos.z;
        this.targetYaw = this.smoothYaw = Math.round((yaw - 45.0F) / 90.0F) * 90.0F + 45.0F;
        this.currentZoom = this.targetZoom;
        this.marker = new Marker(EntityType.MARKER, mc.level);
        this.lastFrameNs = System.nanoTime();
        this.matricesReady = false;
        this.syncMarkerPose();
        mc.setCameraEntity(this.marker);
    }

    Entity marker() {
        return this.marker;
    }

    void rotateSteps(int steps) {
        this.targetYaw += steps * 90.0F;
    }

    void zoom(double scrollDelta) {
        this.targetZoom = Mth.clamp(this.targetZoom * Math.pow(0.86, scrollDelta), MIN_ZOOM, MAX_ZOOM);
    }

    void moveTo(Vec3 pos) {
        this.focusX = pos.x;
        this.focusZ = pos.z;
    }

    Vec3 pos() {
        return new Vec3(this.focusX, this.focusY, this.focusZ);
    }

    float targetYaw() {
        return this.targetYaw;
    }

    float smoothYaw() {
        return this.smoothYaw;
    }

    void update(boolean acceptPanInput) {
        Minecraft mc = Minecraft.getInstance();
        long nowNs = System.nanoTime();
        double dt = Math.min((nowNs - this.lastFrameNs) / 1.0E9, 0.1);
        this.lastFrameNs = nowNs;

        if (acceptPanInput) {
            long windowHandle = mc.getWindow().getWindow();
            boolean ctrlDown = InputConstants.isKeyDown(windowHandle, 341) || InputConstants.isKeyDown(windowHandle, 345);
            if (!ctrlDown) {
                double forwardInput = isKeyDown(windowHandle, mc.options.keyUp) - isKeyDown(windowHandle, mc.options.keyDown);
                double strafeInput = isKeyDown(windowHandle, mc.options.keyRight) - isKeyDown(windowHandle, mc.options.keyLeft);
                boolean boost = InputConstants.isKeyDown(windowHandle, 340);
                double speed = this.currentZoom
                        * (boost ? 1.8 : 0.8)
                        * ClientConfig.get().camera.factor
                        * dt;
                double rad = Math.toRadians(this.targetYaw);
                this.focusX += (-Math.sin(rad) * forwardInput - Math.cos(rad) * strafeInput) * speed;
                this.focusZ += (Math.cos(rad) * forwardInput - Math.sin(rad) * strafeInput) * speed;
            }
        }

        double smoothing = 1.0 - Math.exp(-dt * 18.0);
        this.smoothYaw += (float) ((this.targetYaw - this.smoothYaw) * smoothing);
        this.currentZoom += (this.targetZoom - this.currentZoom) * smoothing;

        double maxRadius = Math.max(48, mc.options.getEffectiveRenderDistance() * 16 - 48);
        double dx = this.focusX - mc.player.getX();
        double dz = this.focusZ - mc.player.getZ();
        double dist = Math.hypot(dx, dz);
        if (dist > maxRadius) {
            this.focusX = mc.player.getX() + dx * maxRadius / dist;
            this.focusZ = mc.player.getZ() + dz * maxRadius / dist;
        }

        if (mc.level.hasChunk(Mth.floor(this.focusX) >> 4, Mth.floor(this.focusZ) >> 4)) {
            int groundY = mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(this.focusX), Mth.floor(this.focusZ));
            this.focusY += (groundY - this.focusY) * (1.0 - Math.exp(-dt * 4.0));
        }

        this.syncMarkerPose();
    }

    private static int isKeyDown(long window, KeyMapping key) {
        InputConstants.Key k = key.getKey();
        return k.getType() == Type.KEYSYM && InputConstants.isKeyDown(window, k.getValue()) ? 1 : 0;
    }

    private void syncMarkerPose() {
        Vec3 forward = Vec3.directionFromRotation(PITCH, this.smoothYaw);
        double cx = this.focusX - forward.x * this.currentZoom;
        double cy = this.focusY - forward.y * this.currentZoom;
        double cz = this.focusZ - forward.z * this.currentZoom;
        this.marker.setPos(cx, cy, cz);
        this.marker.xo = this.marker.xOld = cx;
        this.marker.yo = this.marker.yOld = cy;
        this.marker.zo = this.marker.zOld = cz;
        this.marker.setYRot(this.smoothYaw);
        this.marker.setXRot(PITCH);
        this.marker.yRotO = this.smoothYaw;
        this.marker.xRotO = PITCH;
    }

    void updateMatrices(Matrix4f modelView, Matrix4f projection, Vec3 camOrigin) {
        this.viewProj.set(projection).mul(modelView);
        this.invViewProj.set(this.viewProj).invert();
        this.lastCamOrigin = camOrigin;
        this.matricesReady = true;
    }

    float[] worldToScreen(Vec3 worldPos) {
        if (!this.matricesReady) {
            return null;
        }
        Vector4f clip = this.viewProj.transform(new Vector4f(
                (float) (worldPos.x - this.lastCamOrigin.x),
                (float) (worldPos.y - this.lastCamOrigin.y),
                (float) (worldPos.z - this.lastCamOrigin.z),
                1.0F));
        if (clip.w <= 0.05F) {
            return null;
        }
        Window window = Minecraft.getInstance().getWindow();
        return new float[]{
                (clip.x / clip.w + 1.0F) / 2.0F * window.getGuiScaledWidth(),
                (1.0F - clip.y / clip.w) / 2.0F * window.getGuiScaledHeight()
        };
    }

    Vec3[] screenRay(double guiX, double guiY) {
        if (!this.matricesReady) {
            return null;
        }
        Window window = Minecraft.getInstance().getWindow();
        float ndcX = (float) (guiX / window.getGuiScaledWidth() * 2.0 - 1.0);
        float ndcY = (float) (1.0 - guiY / window.getGuiScaledHeight() * 2.0);
        Vector4f near = this.invViewProj.transform(new Vector4f(ndcX, ndcY, -1.0F, 1.0F));
        Vector4f far = this.invViewProj.transform(new Vector4f(ndcX, ndcY, 1.0F, 1.0F));
        Vec3 nearVec = new Vec3(near.x / near.w, near.y / near.w, near.z / near.w);
        Vec3 farVec = new Vec3(far.x / far.w, far.y / far.w, far.z / far.w);
        return new Vec3[]{this.lastCamOrigin.add(nearVec), farVec.subtract(nearVec).normalize()};
    }

    Vec3 screenToGround(double guiX, double guiY) {
        Window window = Minecraft.getInstance().getWindow();
        double ndcX = guiX / window.getGuiScaledWidth() * 2.0 - 1.0;
        double ndcY = 1.0 - guiY / window.getGuiScaledHeight() * 2.0;
        double tanHalfFov = Math.tan(Math.toRadians(FOV) / 2.0);
        double aspect = (double) window.getWidth() / window.getHeight();
        Vec3 forward = Vec3.directionFromRotation(PITCH, this.smoothYaw);
        double yawRad = Math.toRadians(this.smoothYaw);
        Vec3 right = new Vec3(-Math.cos(yawRad), 0.0, -Math.sin(yawRad));
        Vec3 up = right.cross(forward);
        Vec3 rayDir = forward
                .add(right.scale(ndcX * tanHalfFov * aspect))
                .add(up.scale(ndcY * tanHalfFov));
        Vec3 camPos = this.pos().subtract(forward.scale(this.currentZoom));
        if (rayDir.y > -1.0E-4) {
            return null;
        }
        return camPos.add(rayDir.scale((this.focusY - camPos.y) / rayDir.y));
    }
}
