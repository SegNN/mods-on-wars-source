package com.irondrone.client;

import com.irondrone.entity.Marking;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;
import org.joml.Vector4f;

final class MarkingViewport {
    private static final float DEPTH = 250.0F;
    private static boolean drawing;
    private static final float[] YAW = new float[]{126.0F, 90.0F, -90.0F, 180.0F, 0.0F, 180.0F};
    private static final float[] PITCH = new float[]{16.0F, 9.0F, 9.0F, 9.0F, 9.0F, 89.9F};
    private final Matrix4f projection = new Matrix4f();
    private final List<MarkingViewport.Target> targets = new ArrayList<>();
    private int vw;
    private int vh;
    private float yaw = YAW[0];
    private float pitch = PITCH[0];
    private float zoom = 1.0F;
    private float x;
    private float y;
    private float yawTo = this.yaw;
    private float pitchTo = this.pitch;
    private float panX;
    private float panY;
    private float scale;
    private float intro;
    private float centered;
    private final Vector3f middle = new Vector3f();
    private long lastFrame = -1L;
    int view;
    boolean spinning;
    float zoomTo = 1.0F;

    static boolean drawing() {
        return drawing;
    }

    void view(int index) {
        this.view = index;
        this.spinning = false;
        this.yawTo = this.yaw + Mth.wrapDegrees(YAW[index] - this.yaw);
        this.pitchTo = PITCH[index];
        this.zoomTo = index == 5 ? 0.84F : 1.0F;
        this.panX = this.panY = 0.0F;
    }

    void focus(Marking sign) {
        this.view(0);
        float angle = Math.abs(sign.ny()) > 0.93F ? 180.0F : (float)Math.toDegrees(Math.atan2(-sign.nx(), sign.nz()));
        this.yawTo = this.yaw + Mth.wrapDegrees(angle - this.yaw);
        this.pitchTo = Mth.clamp((float)Math.toDegrees(Math.asin(Mth.clamp(sign.ny(), -1.0F, 1.0F))) + 8.0F, -68.0F, 89.9F);
    }

    void zoom(double steps) {
        this.zoomTo = Mth.clamp(this.zoomTo * (float)Math.pow(1.16, steps), 0.48F, 3.25F);
    }

    void move(float dx, float dy, boolean pan) {
        this.spinning = false;
        this.view = 0;
        if (pan) {
            this.x = this.panX = Mth.clamp(this.panX + dx, -this.vw * 0.45F, this.vw * 0.45F);
            this.y = this.panY = Mth.clamp(this.panY + dy, -this.vh * 0.45F, this.vh * 0.45F);
        } else {
            this.yawTo += dx * 0.37F;
            this.pitchTo = Mth.clamp(this.pitchTo + dy * 0.32F, -70.0F, 89.9F);
        }
    }

    void render(GuiGraphics g, Entity vehicle, float partialTick, int width, int height, int edge, boolean clean, boolean photo, List<Marking> signs) {
        this.vw = width;
        this.vh = height;
        long now = Util.getMillis();
        float dt = this.lastFrame == -1L ? 0.0F : Mth.clamp((float)(now - this.lastFrame) / 1000.0F, 0.0F, 0.1F);
        this.lastFrame = now;
        float k = 1.0F - (float)Math.exp(-dt * 14.0F);
        if (this.spinning) {
            this.yawTo += dt * 12.0F;
        }

        this.yaw = this.yaw + (this.yawTo - this.yaw) * k;
        this.pitch = this.pitch + (this.pitchTo - this.pitch) * k;
        this.zoom = this.zoom + (this.zoomTo - this.zoom) * k;
        this.x = this.x + (this.panX - this.x) * k;
        this.y = this.y + (this.panY - this.y) * k;
        this.centered = this.centered + ((clean ? 1 : 0) - this.centered) * k;
        float focus = photo ? 1.0F : this.centered;
        float space = Mth.lerp(focus, edge, this.vw);
        float cx = Mth.lerp(focus, edge * 0.51F, this.vw * 0.5F) + this.x;
        float cy = Mth.lerp(focus, 0.526F, 0.5F) * this.vh + this.y;
        ModelSurfaces s = MarkingLayer.capturedSurfaces();
        float length = Math.max(vehicle.getBbWidth(), 4.0F);
        float tall = vehicle.getBbHeight();
        if (s != null) {
            tall = s.maxY - s.minY;
            length = Math.max(1.0F, Math.max(s.maxX - s.minX, s.maxZ - s.minZ));
            this.middle.set((s.minX + s.maxX) / 2.0F, s.minY + tall * 0.46F, (s.minZ + s.maxZ) / 2.0F);
            this.intro = Math.min(1.0F, this.intro + dt * 3.0F);
        } else {
            this.middle.set(0.0F, tall * 0.5F, 0.0F);
        }

        this.scale = Math.min(0.816F * space / length, 0.64F * this.vh / (tall + length * 0.1F));
        this.scale = Math.min(this.scale, 0.78F * this.vh / (length * Math.abs(Mth.sin(this.pitch * (float) (Math.PI / 180.0))) + 0.001F));
        this.scale = this.scale * (this.zoom * (0.85F + 0.15F * Anim.out(this.intro)));
        this.projection.setOrtho(-cx / this.scale, (this.vw - cx) / this.scale, (cy - this.vh) / this.scale, cy / this.scale, 0.05F, 600.0F);
        g.fill(0, 0, this.vw + 2, this.vh + 2, -16185079);
        float radius = length * this.scale * 0.625F;
        float floorY = cy + this.scale * this.middle.y * Mth.cos(this.pitch * (float) (Math.PI / 180.0));
        gradient(g, space * 0.53F, this.vh * 0.49F, this.vw * 0.52F, this.vh * 0.62F, 3618615, 255);
        if (this.pitch > 0.0F) {
            this.stage(g, cx, floorY, radius);
        }

        g.flush();
        this.scene(vehicle, partialTick);
        this.targets.clear();

        for (int i = 0; i < signs.size(); i++) {
            this.project(i, signs.get(i));
        }
    }

    private static void gradient(GuiGraphics g, float x, float y, float rx, float ry, int rgb, int opacity) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0.0F);
        g.pose().scale(1.0F, ry / rx, 1.0F);
        TabletSkin.glow(g, -rx * 0.58F, -rx * 0.58F, rx * 1.16F, rx * 1.16F, rx * 0.58F, rx * 0.84F, opacity << 24 | rgb);
        g.pose().popPose();
    }

    private void stage(GuiGraphics g, float x, float y, float r) {
        float q = Math.max(0.14F, Mth.sin(this.pitch * (float) (Math.PI / 180.0)));
        gradient(g, x, y, r * 1.44F, r * q * 1.44F, 16777215, 20);
        g.pose().pushPose();
        g.pose().translate(x, y, 0.0F);
        g.pose().scale(1.0F, q, 1.0F);
        g.pose().mulPose(Axis.ZP.rotationDegrees(this.yaw));
        gradient(g, 0.0F, 0.0F, r * 0.48F, r * 1.1F, 0, 225);
        g.pose().popPose();
        float a = (this.yaw - 36.0F) * (float) (Math.PI / 180.0);

        for (int i = 0; i < 144; i++) {
            float t = a + i * (float) (Math.PI * 2) / 144.0F;
            float end = t + 0.043633234F;
            float u = r * Mth.cos(t);
            float v = q * r * Mth.sin(t);
            TabletSkin.line(g, x + u, y + v, x + r * Mth.cos(end), y + r * q * Mth.sin(end), 1.0F, i >= 2 && i < 142 ? 721420287 : -587202561);
            float l = i % 12 == 0 ? 1.046F : (i % 3 == 0 ? 1.028F : 1.017F);
            TabletSkin.line(g, x + u * 1.007F, y + v * 1.007F, x + u * l, y + v * l, 1.0F, i % 12 == 0 ? -2130706433 : 956301311);
        }

        TabletSkin.disc(g, x + r * Mth.cos(a), y + q * r * Mth.sin(a), 3.5F, -328966);
    }

    private void scene(Entity vehicle, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        RenderSystem.backupProjectionMatrix();
        RenderSystem.setProjectionMatrix(this.projection, VertexSorting.DISTANCE_TO_ORIGIN);
        Matrix4fStack view = RenderSystem.getModelViewStack();
        view.pushMatrix();
        view.identity();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.clear(256, Minecraft.ON_OSX);
        RenderSystem.enableDepthTest();
        PoseStack pose = new PoseStack();
        pose.translate(0.0F, 0.0F, -250.0F);
        pose.mulPose(Axis.XP.rotationDegrees(this.pitch));
        pose.mulPose(Axis.YP.rotationDegrees(this.yaw));
        pose.translate(-this.middle.x, -this.middle.y, -this.middle.z);
        BufferSource buffers = mc.renderBuffers().bufferSource();
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(Mth.rotLerp(partialTick, vehicle.yRotO, vehicle.getYRot()) - 180.0F));
        RenderSystem.setShaderLights(new Vector3f(0.25F, 0.48F, 0.84F).normalize(), new Vector3f(-0.2F, 0.35F, 0.91F).normalize());
        EntityRenderDispatcher dispatcher = mc.getEntityRenderDispatcher();
        boolean boxes = dispatcher.shouldRenderHitBoxes();
        drawing = true;

        try {
            dispatcher.setRenderShadow(false);
            dispatcher.setRenderHitBoxes(false);
            MarkingLayer.capture(vehicle);
            RenderSystem.runAsFancy(() -> dispatcher.render(vehicle, 0.0, 0.0, 0.0, 0.0F, partialTick, pose, buffers, 15728880));
            buffers.endBatch();
        } finally {
            drawing = false;
            dispatcher.setRenderShadow(true);
            dispatcher.setRenderHitBoxes(boxes);
            pose.popPose();
            view.popMatrix();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.restoreProjectionMatrix();
            Lighting.setupFor3DItems();
            RenderSystem.clear(256, Minecraft.ON_OSX);
        }
    }

    @Nullable
    MarkingViewport.Target target(int index) {
        for (MarkingViewport.Target t : this.targets) {
            if (t.index == index) {
                return t;
            }
        }

        return null;
    }

    @Nullable
    MarkingViewport.Target under(double x, double y) {
        for (int i = this.targets.size() - 1; i >= 0; i--) {
            if (this.targets.get(i).contains(x, y)) {
                return this.targets.get(i);
            }
        }

        return null;
    }

    private void project(int index, Marking sign) {
        ModelSurfaces s = MarkingLayer.capturedSurfaces();
        if (s != null && sign.visible()) {
            MarkingTextures.Picture p = MarkingTextures.picture(sign.text(), sign.frame(), sign.color());

            for (Marking one : sign.mirrored() && Math.abs(sign.x()) > 1.5F ? List.of(sign, sign.twin()) : List.of(sign)) {
                String bone = MarkingLayer.boneOf(s, one.withMirrored(false));
                ModelSurfaces.Bone b = bone == null ? null : s.bones.get(bone);
                Matrix4f pose = bone == null ? null : MarkingLayer.POSES.get(bone);
                if (b != null && pose != null) {
                    ModelSurfaces.Frame f = ModelSurfaces.frame(one, p.aspect());
                    float[] q = new float[8];
                    boolean ok = true;

                    for (int i = 0; i < 4; i++) {
                        float su = i != 0 && i != 3 ? 0.5F : -0.5F;
                        float sv = i < 2 ? 0.5F : -0.5F;
                        Vector3f corner = new Vector3f(f.middle())
                            .add(new Vector3f(f.right()).mul(su * f.width()))
                            .add(new Vector3f(f.up()).mul(sv * f.height()));
                        b.back.transformPosition(corner);
                        Vector4f c = pose.transform(new Vector4f(corner, 1.0F));
                        this.projection.transform(c);
                        if (c.w <= 0.0F) {
                            ok = false;
                            break;
                        }

                        q[i * 2] = (c.x / c.w + 1.0F) / 2.0F * this.vw;
                        q[i * 2 + 1] = (1.0F - c.y / c.w) / 2.0F * this.vh;
                    }

                    if (ok && !((q[2] - q[0]) * (q[5] - q[1]) <= (q[3] - q[1]) * (q[4] - q[0]))) {
                        float x = (q[0] + q[4]) * 0.5F;
                        float y = (q[1] + q[5]) * 0.5F;
                        float rx = Math.max(10.0F, Math.max(Math.abs(q[0] - x), Math.abs(q[2] - x))) + 5.0F;
                        float ry = Math.max(10.0F, Math.max(Math.abs(q[1] - y), Math.abs(q[3] - y))) + 5.0F;
                        this.targets.add(new MarkingViewport.Target(index, one != sign, x, y, rx, ry));
                    }
                }
            }
        }
    }

    @Nullable
    ModelSurfaces.Hit pick(double mx, double my) {
        ModelSurfaces s = MarkingLayer.capturedSurfaces();
        if (s != null && !MarkingLayer.POSES.isEmpty()) {
            float nx = (float)(mx / this.vw * 2.0 - 1.0);
            float ny = (float)(1.0 - my / this.vh * 2.0);
            Matrix4f inv = new Matrix4f(this.projection).invert();
            Vector4f near = inv.transform(new Vector4f(nx, ny, -1.0F, 1.0F));
            Vector4f far = inv.transform(new Vector4f(nx, ny, 1.0F, 1.0F));
            near.div(near.w);
            far.div(far.w);
            Vector3f origin = new Vector3f(near.x, near.y, near.z);
            Vector3f dir = new Vector3f(far.x - near.x, far.y - near.y, far.z - near.z).normalize();
            return s.pick(MarkingLayer.POSES, origin, dir);
        } else {
            return null;
        }
    }

    record Target(int index, boolean twin, float x, float y, float rx, float ry) {
        boolean contains(double mx, double my) {
            return Math.abs(mx - this.x) <= this.rx && Math.abs(my - this.y) <= this.ry;
        }
    }
}
