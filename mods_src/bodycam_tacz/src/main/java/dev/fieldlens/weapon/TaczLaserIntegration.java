package dev.fieldlens.weapon;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.client.model.BedrockGunModel;
import com.tacz.guns.client.model.bedrock.BedrockPart;
import com.tacz.guns.client.resource.pojo.display.LaserConfig;
import com.tacz.guns.util.LaserColorUtil;
import dev.fieldlens.FieldLens;
import dev.fieldlens.GunCompatibility;
import dev.fieldlens.LensRenderer;
import dev.fieldlens.RendererReload;
import it.unimi.dsi.fastutil.objects.ObjectListIterator;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Map.Entry;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.EventPriority;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class TaczLaserIntegration {
    private static TaczLaserIntegration.Sample precise;
    private static TaczLaserIntegration.Sample fallback;
    private static TaczLaserIntegration.Third thirdPrecise;
    private static TaczLaserIntegration.Third thirdFallback;
    private static TaczLaserIntegration.Sample cachedSource;
    private static long cachedFrame = -1L;
    private static long cachedGeneration = -1L;
    private static TaczLaserIntegration.Emitter cachedEmitter;
    private static boolean cachedCameraRotation;
    private static int mountReload = -1;
    private static final Map<BedrockPart, List<BedrockPart>> mountPaths = new LinkedHashMap<BedrockPart, List<BedrockPart>>() {
        @Override
        protected boolean removeEldestEntry(Entry<BedrockPart, List<BedrockPart>> e) {
            return this.size() > 64;
        }
    };
    private static Matrix4f emitter;
    private static Matrix4f emitterRoot;
    private static long captured;
    private static long generation;
    private static Object player;
    private static Object level;
    private static Object heldItem;
    private static int color;
    private static double range;
    private static boolean laserEnabled;
    private static boolean scatterEnabled;
    public static int captures;
    public static int renderedFrames;
    public static int surfaceHits;
    public static Vec3 lastDirection = Vec3.ZERO;
    public static Vec3 lastHit = Vec3.ZERO;
    public static Vec3 lastOrigin = Vec3.ZERO;
    private static final int SEGMENTS = 24;
    private static final double[] COS = new double[25];
    private static final double[] SIN = new double[25];
    private static final double[] RADII = new double[]{0.0, 0.3, 0.65, 1.05, 1.6, 2.2, 2.8};

    public static void resetView() {
        cachedSource = null;
        fallback = null;
        precise = null;
        thirdFallback = null;
        thirdPrecise = null;
        cachedEmitter = null;
        cachedFrame = -1L;
        emitterRoot = null;
        emitter = null;
        captured = 0L;
        scatterEnabled = false;
        laserEnabled = false;
    }

    private static TaczLaserIntegration.Sample sample(Matrix4f pose) {
        Minecraft mc = Minecraft.getInstance();
        return new TaczLaserIntegration.Sample(
            new Matrix4f(pose),
            TaczMuzzleAlignment.captureRoot(),
            mc.player,
            mc.level,
            gunKey(),
            mc.player.getInventory().selected,
            FlashlightControl.module(),
            FieldLens.RIG.generation,
            System.nanoTime(),
            NativeShaderLight.frameIndex()
        );
    }

    private static boolean valid(TaczLaserIntegration.Sample s) {
        return valid(s, false);
    }

    private static boolean valid(TaczLaserIntegration.Sample s, boolean worldLight) {
        Minecraft mc = Minecraft.getInstance();
        return s != null
            && s.player == mc.player
            && s.level == mc.level
            && Objects.equals(s.gun, gunKey())
            && s.slot == mc.player.getInventory().selected
            && Objects.equals(s.module, FlashlightControl.module())
            && s.generation == FieldLens.RIG.generation
            && (worldLight ? LightSampleAge.current(s.displayFrame, NativeShaderLight.frameIndex()) : System.nanoTime() - s.nanos < 250000000L);
    }

    private static Object gunKey() {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) {
            return null;
        } else {
            IGun gun = IGun.getIGunOrNull(p.getMainHandItem());
            return gun == null ? null : gun.getGunId(p.getMainHandItem());
        }
    }

    public static void captureMount(BedrockGunModel model, Matrix4f root, Matrix4f canonicalMuzzle) {
        if (FlashlightControl.hasGun()) {
            if (mountReload != RendererReload.completed) {
                mountPaths.clear();
                fallback = null;
                precise = null;
                mountReload = RendererReload.completed;
            }

            List<BedrockPart> path = find(model.getRootNode(), new ArrayList<>(), 0);
            Matrix4f mount = new Matrix4f(canonicalMuzzle);
            if (path != null) {
                PoseStack pose = new PoseStack();
                pose.mulPoseMatrix(root);

                for (BedrockPart p : path) {
                    p.translateAndRotateAndScale(pose);
                }

                mount.setTranslation(pose.last().pose().getTranslation(new Vector3f()));
            } else {
                mount.translate(0.0F, 0.0F, 0.12F);
            }

            fallback = sample(mount);
        }
    }

    private static List<BedrockPart> find(BedrockPart root, ArrayList<BedrockPart> parents, int depth) {
        if (depth == 0) {
            if (mountPaths.containsKey(root)) {
                return mountPaths.get(root);
            } else {
                List<BedrockPart> result = find(root, parents, 1);
                mountPaths.put(root, result);
                return result;
            }
        } else if (root != null && depth <= 48) {
            parents.add(root);
            if ("laser_pos".equals(root.name)) {
                List<BedrockPart> result = List.copyOf(parents);
                parents.remove(parents.size() - 1);
                return result;
            } else {
                ObjectListIterator result = root.children.iterator();

                while (result.hasNext()) {
                    BedrockPart child = (BedrockPart)result.next();
                    List<BedrockPart> resultx = find(child, parents, depth + 1);
                    if (resultx != null) {
                        parents.remove(parents.size() - 1);
                        return resultx;
                    }
                }

                parents.remove(parents.size() - 1);
                return null;
            }
        } else {
            return null;
        }
    }

    private static TaczLaserIntegration.Third third(Matrix4f pose) {
        Minecraft mc = Minecraft.getInstance();
        TaczLaserIntegration.Emitter ray = WorldEmitter.resolve(pose, LensRenderer.worldView, mc.gameRenderer.getMainCamera().getPosition());
        return ray == null
            ? null
            : new TaczLaserIntegration.Third(
                ray,
                mc.player,
                mc.level,
                gunKey(),
                mc.player.getInventory().selected,
                FlashlightControl.module(),
                System.nanoTime(),
                NativeShaderLight.frameIndex()
            );
    }

    private static boolean valid(TaczLaserIntegration.Third s) {
        return valid(s, false);
    }

    private static boolean valid(TaczLaserIntegration.Third s, boolean worldLight) {
        Minecraft mc = Minecraft.getInstance();
        return s != null
            && mc.player != null
            && s.player == mc.player
            && s.level == mc.level
            && Objects.equals(s.gun, gunKey())
            && s.slot == mc.player.getInventory().selected
            && Objects.equals(s.module, FlashlightControl.module())
            && (worldLight ? LightSampleAge.current(s.displayFrame, NativeShaderLight.frameIndex()) : System.nanoTime() - s.nanos < 150000000L);
    }

    public static void captureThirdMount(BedrockGunModel model, PoseStack pose) {
        if (FlashlightControl.hasGun() && !Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
            List<BedrockPart> barrel = WeaponRestGeometry.barrelPath(model);
            if (barrel != null && !barrel.isEmpty()) {
                PoseStack nativePose = new PoseStack();
                nativePose.mulPoseMatrix(pose.last().pose());

                for (BedrockPart part : barrel) {
                    part.translateAndRotateAndScale(nativePose);
                }

                Matrix4f mount = new Matrix4f(nativePose.last().pose());
                if (WeaponRestGeometry.shape(model).sign() < 0.0F) {
                    mount.rotateY((float) Math.PI);
                }

                List<BedrockPart> path = find(model.getRootNode(), new ArrayList<>(), 0);
                if (path != null) {
                    nativePose.setIdentity();
                    nativePose.mulPoseMatrix(pose.last().pose());

                    for (BedrockPart part : path) {
                        part.translateAndRotateAndScale(nativePose);
                    }

                    mount.setTranslation(nativePose.last().pose().getTranslation(new Vector3f()));
                }

                thirdFallback = third(mount);
            }
        }
    }

    public static boolean captureThird(ItemStack item, PoseStack pose, List<BedrockPart> path, LaserConfig config) {
        if (item != null && config != null && !Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
            pose.pushPose();

            boolean var9;
            try {
                if (path != null) {
                    for (BedrockPart part : path) {
                        part.translateAndRotateAndScale(pose);
                    }
                }

                thirdPrecise = third(pose.last().pose());
                if (thirdPrecise != null) {
                    color = LaserColorUtil.getLaserColor(item, config);
                    range = 96.0;
                    laserEnabled = (color & 16777215) != 0;
                    scatterEnabled = config.getLengthThird() > 0.0F;
                    captures++;
                    return true;
                }

                var9 = false;
            } finally {
                pose.popPose();
            }

            return var9;
        } else {
            return false;
        }
    }

    public static void register() {
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, TaczLaserIntegration::render);
    }

    public static boolean capture(ItemStack item, PoseStack pose, List<BedrockPart> path, LaserConfig config) {
        if (item != null && path != null && !path.isEmpty() && config != null) {
            pose.pushPose();

            boolean var9;
            try {
                for (BedrockPart part : path) {
                    part.translateAndRotateAndScale(pose);
                }

                var9 = captureApplied(item, pose, config);
            } finally {
                pose.popPose();
            }

            return var9;
        } else {
            return false;
        }
    }

    public static boolean captureApplied(ItemStack item, PoseStack pose, LaserConfig config) {
        if (item != null && config != null) {
            emitter = new Matrix4f(pose.last().pose());
            Minecraft mc = Minecraft.getInstance();
            player = mc.player;
            level = mc.level;
            heldItem = mc.player == null ? null : mc.player.getMainHandItem();
            generation = FieldLens.RIG.generation;
            emitterRoot = TaczMuzzleAlignment.captureRoot();
            color = LaserColorUtil.getLaserColor(item, config);
            range = 96.0;
            laserEnabled = (color & 16777215) != 0;
            scatterEnabled = config.getLength() > 0;
            captured = System.nanoTime();
            precise = sample(emitter);
            captures++;
            return true;
        } else {
            return false;
        }
    }

    public static TaczLaserIntegration.Emitter currentEmitter() {
        return currentEmitter(false);
    }

    public static TaczLaserIntegration.Emitter worldLightEmitter() {
        return currentEmitter(true);
    }

    private static TaczLaserIntegration.Emitter currentEmitter(boolean cameraRotation) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || GunViewState.customizing() || !FlashlightControl.hasGun()) {
            return null;
        } else if (!mc.options.getCameraType().isFirstPerson()) {
            TaczLaserIntegration.Third source = !valid(thirdPrecise, cameraRotation) || thirdFallback != null && thirdPrecise.nanos < thirdFallback.nanos
                ? (valid(thirdFallback, cameraRotation) ? thirdFallback : null)
                : thirdPrecise;
            return source == null ? null : source.ray;
        } else if (!TaczMuzzleAlignment.emitterReady()) {
            return null;
        } else {
            TaczLaserIntegration.Sample source = !valid(precise, cameraRotation) || fallback != null && precise.nanos < fallback.nanos
                ? (valid(fallback, cameraRotation) ? fallback : null)
                : precise;
            if (source == null) {
                return null;
            } else if (cachedSource == source
                && cachedFrame == ExperimentalAim.frameId()
                && cachedGeneration == FieldLens.RIG.generation
                && cachedCameraRotation == cameraRotation) {
                return cachedEmitter;
            } else {
                Matrix4f matrix = TaczMuzzleAlignment.emitter(source.pose, source.root);
                Matrix3f view = cameraRotation ? WorldLightBasis.viewToWorld(mc.gameRenderer.getMainCamera().rotation()) : RenderSystem.getInverseViewRotationMatrix();
                Vector3f position = matrix.getTranslation(new Vector3f()).mul(view);
                Vector3f direction = matrix.transformDirection(new Vector3f(0.0F, 0.0F, -1.0F)).normalize().mul(view).normalize();
                if (position.isFinite() && direction.isFinite()) {
                    PhysicalEmitter.Ray physical = PhysicalEmitter.solve(position, direction, (float)TaczMuzzleAlignment.lastConvergence);
                    position = physical.origin();
                    direction = physical.forward();
                    ExperimentalAim.correctedEmitters++;
                    cachedCameraRotation = cameraRotation;
                    cachedSource = source;
                    cachedFrame = ExperimentalAim.frameId();
                    cachedGeneration = FieldLens.RIG.generation;
                    return cachedEmitter = new TaczLaserIntegration.Emitter(
                        mc.gameRenderer.getMainCamera().getPosition().add(position.x, position.y, position.z), new Vec3(direction.x, direction.y, direction.z)
                    );
                } else {
                    return null;
                }
            }
        }
    }

    private static void render(RenderLevelStageEvent event) {
        if (event.getStage() == Stage.AFTER_LEVEL && GunCompatibility.holdingGun() && laserEnabled && FlashlightControl.showLaser()) {
            if (Minecraft.getInstance().options.getCameraType().isFirstPerson() ? valid(precise) : valid(thirdPrecise)) {
                Minecraft mc = Minecraft.getInstance();
                TaczLaserIntegration.Emitter beam = currentEmitter();
                if (beam != null) {
                    Camera camera = event.getCamera();
                    Vec3 origin = beam.origin();
                    Vec3 forward = beam.forward();
                    BlockHitResult obstruction = mc.level
                        .clip(
                            new ClipContext(
                                mc.options.getCameraType().isFirstPerson() ? camera.getPosition() : mc.player.getEyePosition(),
                                origin,
                                Block.COLLIDER,
                                Fluid.NONE,
                                mc.player
                            )
                        );
                    if (obstruction.getType() == Type.MISS) {
                        BlockHitResult hit = mc.level
                            .clip(new ClipContext(origin, origin.add(forward.scale(range)), Block.OUTLINE, Fluid.NONE, mc.player));
                        Vec3 end = hit.getLocation();
                        Vec3 normal = hit.getType() == Type.BLOCK ? Vec3.atLowerCornerOf(hit.getDirection().getNormal()) : null;
                        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
                            mc.player,
                            origin,
                            end,
                            new AABB(origin, end).inflate(0.15),
                            e -> e != mc.player && !e.isSpectator() && e.isPickable(),
                            origin.distanceToSqr(end)
                        );
                        if (entityHit != null) {
                            end = entityHit.getLocation();
                            normal = entityNormal(entityHit.getEntity().getBoundingBox(), end);
                        }

                        lastOrigin = origin;
                        lastDirection = forward;
                        lastHit = end;
                        BufferSource buffers = mc.renderBuffers().bufferSource();
                        VertexConsumer consumer = buffers.getBuffer(LaserRenderType.TYPE);
                        Vec3 cam = camera.getPosition();
                        Matrix4f m = new Matrix4f(LensRenderer.worldView);
                        Vec3 localOrigin = origin.subtract(cam);
                        Vec3 localEnd = end.subtract(cam);
                        Vec3 side = forward.cross(cam.subtract(origin)).normalize().scale(0.0018);
                        if (side.lengthSqr() < 1.0E-10) {
                            side = forward.cross(new Vec3(0.0, 1.0, 0.0)).normalize().scale(0.0018);
                        }

                        float scatter = mc.player.isUnderWater() ? 0.022F : (mc.level.isRainingAt(BlockPos.containing(origin)) ? 0.01F : 0.0025F);
                        if (scatterEnabled) {
                            quad(consumer, m, localOrigin.subtract(side), localOrigin.add(side), localEnd.add(side), localEnd.subtract(side), scatter);
                        }

                        if (normal != null) {
                            Vec3 u = forward.subtract(normal.scale(forward.dot(normal)));
                            if (u.lengthSqr() < 1.0E-8) {
                                u = normal.cross(Math.abs(normal.y) > 0.9 ? new Vec3(0.0, 0.0, 1.0) : new Vec3(0.0, 1.0, 0.0));
                            }

                            u = u.normalize();
                            Vec3 v = normal.cross(u).normalize();
                            double distance = cam.distanceTo(end);
                            Vec3 center = localEnd.add(normal.scale(LaserSpot.surfaceOffset(distance)));
                            double tangent = mc.options.getCameraType().isFirstPerson()
                                ? Math.tan(Math.toRadians(FieldLens.RIG.opticalFov) * 0.5)
                                : 1.0 / Math.max(0.001, (double)Math.abs(LensRenderer.worldProjection.m11()));
                            double pixel = 2.0 * distance * tangent / Math.max(240, mc.getWindow().getHeight());
                            LaserSpot.Footprint spot = LaserSpot.footprint(origin.distanceTo(end), forward.dot(normal), pixel);
                            disk(consumer, m, center, u, v, spot);
                            surfaceHits++;
                        }

                        buffers.endBatch(LaserRenderType.TYPE);
                        renderedFrames++;
                    }
                }
            }
        }
    }

    private static Vec3 entityNormal(AABB box, Vec3 p) {
        double[] d = new double[]{
            Math.abs(p.x - box.minX),
            Math.abs(p.x - box.maxX),
            Math.abs(p.y - box.minY),
            Math.abs(p.y - box.maxY),
            Math.abs(p.z - box.minZ),
            Math.abs(p.z - box.maxZ)
        };
        int face = 0;

        for (int i = 1; i < 6; i++) {
            if (d[i] < d[face]) {
                face = i;
            }
        }
        return switch (face) {
            case 0 -> new Vec3(-1.0, 0.0, 0.0);
            case 1 -> new Vec3(1.0, 0.0, 0.0);
            case 2 -> new Vec3(0.0, -1.0, 0.0);
            case 3 -> new Vec3(0.0, 1.0, 0.0);
            case 4 -> new Vec3(0.0, 0.0, -1.0);
            default -> new Vec3(0.0, 0.0, 1.0);
        };
    }

    private static void disk(VertexConsumer out, Matrix4f matrix, Vec3 center, Vec3 u, Vec3 v, LaserSpot.Footprint spot) {
        for (int ring = 1; ring < RADII.length; ring++) {
            double inner = RADII[ring - 1];
            double outer = RADII[ring];
            float a = LaserSpot.visibleAlpha(inner, spot.energy());
            float b = LaserSpot.visibleAlpha(outer, spot.energy());

            for (int i = 0; i < 24; i++) {
                spotVertex(out, matrix, center, u, v, spot, inner, i, a);
                spotVertex(out, matrix, center, u, v, spot, outer, i, b);
                spotVertex(out, matrix, center, u, v, spot, outer, i + 1, b);
                spotVertex(out, matrix, center, u, v, spot, inner, i + 1, a);
            }
        }
    }

    private static void spotVertex(VertexConsumer out, Matrix4f matrix, Vec3 center, Vec3 u, Vec3 v, LaserSpot.Footprint spot, double r, int i, float alpha) {
        double a = COS[i] * r * spot.major();
        double b = SIN[i] * r * spot.minor();
        vertex(
            out,
            matrix,
            center.x + u.x * a + v.x * b,
            center.y + u.y * a + v.y * b,
            center.z + u.z * a + v.z * b,
            alpha
        );
    }

    private static void quad(VertexConsumer c, Matrix4f m, Vec3 a, Vec3 b, Vec3 d, Vec3 e, float alpha) {
        vertex(c, m, a, alpha);
        vertex(c, m, b, alpha);
        vertex(c, m, d, alpha);
        vertex(c, m, e, alpha);
    }

    private static void vertex(VertexConsumer c, Matrix4f m, Vec3 p, float alpha) {
        vertex(c, m, p.x, p.y, p.z, alpha);
    }

    private static void vertex(VertexConsumer c, Matrix4f m, double x, double y, double z, float alpha) {
        c.vertex(m, (float)x, (float)y, (float)z).color(color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF, Math.round(alpha * 255.0F)).endVertex();
    }

    static {
        for (int i = 0; i <= 24; i++) {
            COS[i] = Math.cos(i * Math.PI * 2.0 / 24.0);
            SIN[i] = Math.sin(i * Math.PI * 2.0 / 24.0);
        }
    }

    public record Emitter(Vec3 origin, Vec3 forward) {
    }

    private record Sample(
        Matrix4f pose, Matrix4f root, Object player, Object level, Object gun, int slot, Object module, long generation, long nanos, long displayFrame
    ) {
    }

    private record Third(TaczLaserIntegration.Emitter ray, Object player, Object level, Object gun, int slot, Object module, long nanos, long displayFrame) {
    }
}
