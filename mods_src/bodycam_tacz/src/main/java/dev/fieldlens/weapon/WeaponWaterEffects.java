package dev.fieldlens.weapon;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tacz.guns.api.event.common.GunFireEvent;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.entity.EntityKineticBullet;
import dev.fieldlens.FieldLens;
import dev.fieldlens.LensRenderer;
import java.lang.ref.WeakReference;
import java.util.ArrayDeque;
import java.util.Iterator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;

public final class WeaponWaterEffects {
    private static final ArrayDeque<WaterShotParticle> live = new ArrayDeque<>();
    private static WeakReference<Object> world = new WeakReference<>(null);
    private static long pruned = Long.MIN_VALUE;
    private static final ArrayDeque<WeaponWaterEffects.Shot> shots = new ArrayDeque<>();
    private static final ArrayDeque<WeaponWaterEffects.State> observed = new ArrayDeque<>();
    public static int segments;
    public static int entries;
    public static int bubbles;
    public static int rendered;

    private WeaponWaterEffects() {
    }

    public static void clear() {
        for (WaterShotParticle p : live) {
            p.remove();
        }

        live.clear();
        shots.clear();
        observed.clear();
        world = new WeakReference<>(null);
        pruned = Long.MIN_VALUE;
    }

    public static boolean enabled() {
        return FieldLens.config.enabled && ExperimentalAim.config.waterShotEffects;
    }

    public static boolean replacesTracer(EntityKineticBullet bullet, float partial) {
        if (enabled() && bullet instanceof WaterProjectile tracked) {
            WaterShotParticle wake = tracked.bodycam$waterState().wake;
            return wake != null
                && wake.isAlive()
                && submerged(
                    new Vec3(
                        Mth.lerp(partial, bullet.xOld, bullet.getX()),
                        Mth.lerp(partial, bullet.yOld, bullet.getY()),
                        Mth.lerp(partial, bullet.zOld, bullet.getZ())
                    )
                );
        } else {
            return false;
        }
    }

    public static void shot(GunFireEvent event) {
        if (enabled()) {
            Minecraft mc = Minecraft.getInstance();
            IGun item = IGun.getIGunOrNull(event.getGunItemStack());
            if (mc.level != null && item != null) {
                Vec3 origin = event.getShooter().getEyePosition().add(0.0, -0.1, 0.0);
                if (shots.size() >= 32) {
                    shots.removeFirst();
                }

                shots.addLast(
                    new WeaponWaterEffects.Shot(
                        item.getGunId(event.getGunItemStack()).toString(), origin, event.getShooter().getLookAngle(), mc.level.getGameTime(), !submerged(origin)
                    )
                );
            }
        }
    }

    public static void hit(Vec3 point, String gun) {
        if (enabled()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) {
                for (WeaponWaterEffects.State state : observed) {
                    if (!state.confirmed && state.wake != null && state.contact != null && state.contact.distanceToSqr(point) < 0.04) {
                        state.confirmed = true;
                        return;
                    }
                }

                WeaponWaterEffects.Shot shot = matchingShot(point, gun, mc.level.getGameTime());
                if (shot != null) {
                    segment(shot.origin, point, new WeaponWaterEffects.State(), shot.dry);
                }
            }
        }
    }

    private static WeaponWaterEffects.Shot matchingShot(Vec3 point, String gun, long time) {
        Iterator<WeaponWaterEffects.Shot> it = shots.descendingIterator();

        while (it.hasNext()) {
            WeaponWaterEffects.Shot shot = it.next();
            long age = time - shot.time;
            if (age >= 0L && age <= 40L && shot.gun.equals(gun)) {
                Vec3 travel = point.subtract(shot.origin);
                if (!(travel.lengthSqr() < 0.01) && !(travel.lengthSqr() > 9216.0) && !(travel.normalize().dot(shot.forward) < 0.97)) {
                    return shot;
                }
            }
        }

        return null;
    }

    public static void spawn(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide && event.getEntity() instanceof EntityKineticBullet bullet && event.getEntity() instanceof WaterProjectile tracked) {
            if (ExperimentalAim.config.bulletTracers) {
                TaczMuzzleAlignment.rememberTracerStart(bullet);
            }

            if (enabled()) {
                if (observed.size() >= 128) {
                    observed.removeFirst();
                }

                observed.addLast(tracked.bodycam$waterState());
                Vec3 start = bullet.position();
                Vec3 end = start.add(bullet.getDeltaMovement());
                Entity owner = bullet.getOwner();
                if (owner != null) {
                    ResourceLocation id = bullet.getGunId();
                    WeaponWaterEffects.Shot shot = owner == Minecraft.getInstance().player && id != null
                        ? matchingShot(start, id.toString(), event.getLevel().getGameTime())
                        : null;
                    Vec3 launch = shot == null ? owner.getEyePosition() : shot.origin;
                    Vec3 travel = start.subtract(launch);
                    Vec3 velocity = bullet.getDeltaMovement();
                    if (travel.lengthSqr() > 0.04
                        && travel.lengthSqr() < 2304.0
                        && velocity.lengthSqr() > 1.0E-8
                        && travel.normalize().dot(velocity.normalize()) > 0.9) {
                        segment(launch, start, tracked.bodycam$waterState(), shot != null && shot.dry);
                    }
                }

                BlockHitResult hit = event.getLevel().clip(new ClipContext(start, end, Block.COLLIDER, Fluid.NONE, bullet));
                if (hit.getType() == Type.BLOCK) {
                    tracked.bodycam$waterState().contact = hit.getLocation();
                }

                segment(start, hit.getType() == Type.BLOCK ? hit.getLocation() : end, tracked.bodycam$waterState());
            }
        }
    }

    public static void tick() {
        if (!Minecraft.getInstance().isPaused()) {
            for (WaterShotParticle p : live) {
                p.tick();
            }

            live.removeIf(px -> !px.isAlive());
            observed.removeIf(s -> s.wake != null && !s.wake.isAlive());
            ClientLevel level = Minecraft.getInstance().level;
            if (level != null) {
                shots.removeIf(s -> level.getGameTime() - s.time > 40L);
            }
        }
    }

    public static void render(RenderLevelStageEvent event) {
        boolean surface = event.getStage() == Stage.AFTER_TRANSLUCENT_BLOCKS;
        if ((surface || event.getStage() == Stage.AFTER_CUTOUT_BLOCKS) && !live.isEmpty()) {
            Minecraft mc = Minecraft.getInstance();
            if (enabled()) {
                BufferSource buffers = mc.renderBuffers().bufferSource();
                VertexConsumer buffer = buffers.getBuffer(WaterRenderType.TYPE);

                for (WaterShotParticle p : live) {
                    if (p.isAlive()) {
                        p.renderWorld(buffer, event.getCamera(), mc.getFrameTime(), LensRenderer.worldView, surface);
                    }
                }

                buffers.endBatch(WaterRenderType.TYPE);
                rendered++;
            }
        }
    }

    public static boolean submerged(Vec3 p) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return false;
        } else {
            BlockPos pos = BlockPos.containing(p);
            long heights = surface(level, pos.mutable(), pos.getX(), pos.getY(), pos.getZ());
            return p.y < pos.getY() + WaterPath.surfaceAt(heights, p.x - pos.getX(), p.z - pos.getZ());
        }
    }

    private static long surface(ClientLevel level, MutableBlockPos pos, int x, int y, int z) {
        double center = height(level, pos, x, y, z);
        if (center <= 0.0) {
            return 0L;
        } else if (center >= 1.0) {
            return WaterPath.corners(1.0, 1.0, 1.0, 1.0);
        } else {
            double west = height(level, pos, x - 1, y, z);
            double east = height(level, pos, x + 1, y, z);
            double north = height(level, pos, x, y, z - 1);
            double south = height(level, pos, x, y, z + 1);
            return WaterPath.corners(
                corner(level, pos, x - 1, y, z - 1, center, west, north),
                corner(level, pos, x + 1, y, z - 1, center, east, north),
                corner(level, pos, x - 1, y, z + 1, center, west, south),
                corner(level, pos, x + 1, y, z + 1, center, east, south)
            );
        }
    }

    private static double height(ClientLevel level, MutableBlockPos pos, int x, int y, int z) {
        BlockState state = level.getBlockState(pos.set(x, y, z));
        FluidState fluid = state.getFluidState();
        if (!fluid.is(FluidTags.WATER)) {
            return state.isSolid() ? -1.0 : 0.0;
        } else {
            return fluid.getHeight(level, pos);
        }
    }

    private static double corner(ClientLevel level, MutableBlockPos pos, int x, int y, int z, double center, double sideA, double sideB) {
        if (!(sideA >= 1.0) && !(sideB >= 1.0)) {
            double diagonal = !(sideA > 0.0) && !(sideB > 0.0) ? -1.0 : height(level, pos, x, y, z);
            return diagonal >= 1.0
                ? 1.0
                : (weighted(center) + weighted(sideA) + weighted(sideB) + weighted(diagonal))
                    / (weight(center) + weight(sideA) + weight(sideB) + weight(diagonal));
        } else {
            return 1.0;
        }
    }

    private static int weight(double h) {
        return h >= 0.8 ? 10 : (h >= 0.0 ? 1 : 0);
    }

    private static double weighted(double h) {
        return h * weight(h);
    }

    public static void segment(Vec3 start, Vec3 end, WeaponWaterEffects.State state) {
        segment(start, end, state, true);
    }

    private static void segment(Vec3 start, Vec3 end, WeaponWaterEffects.State state, boolean allowSplash) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.player != null && enabled()) {
            Vec3 originalStart = start;
            if (state.lastEnd != null && state.lastStart.distanceToSqr(start) < 1.0E-10) {
                Vec3 previous = state.lastEnd.subtract(start);
                Vec3 current = end.subtract(start);
                double previousLength = previous.lengthSqr();
                double currentLength = current.lengthSqr();
                if (previousLength > 1.0E-12
                    && previous.dot(current) > 0.0
                    && previous.cross(current).lengthSqr() < 1.0E-10 * previousLength * currentLength) {
                    if (previousLength >= currentLength - 1.0E-10) {
                        return;
                    }

                    start = state.lastEnd;
                }
            }

            if (world.get() != mc.level) {
                for (WaterShotParticle p : live) {
                    p.remove();
                }

                live.clear();
                world = new WeakReference<>(mc.level);
            }

            double length = start.distanceTo(end);
            if (!(mc.player.distanceToSqr(start) > 2304.0) && !(length > 96.0) && !(length < 1.0E-8)) {
                state.lastStart = originalStart;
                state.lastEnd = end;
                segments++;
                if (pruned != mc.level.getGameTime()) {
                    pruned = mc.level.getGameTime();
                    live.removeIf(px -> !px.isAlive());
                }

                Vec3 origin = start;
                Vec3 delta = end.subtract(origin);
                double[] last = new double[]{state.inside ? 0.0 : -1.0};
                double spacing = Math.max(0.18, length / 12.0);
                MutableBlockPos pos = new MutableBlockPos();
                WaterPath.traceSurfaces(
                    origin.x,
                    origin.y,
                    origin.z,
                    delta.x,
                    delta.y,
                    delta.z,
                    (x, y, z) -> surface(mc.level, pos, x, y, z),
                    (a, b, top, enteredTop) -> {
                        if (state.wake == null || !state.wake.isAlive()) {
                            while (live.size() >= 128) {
                                live.removeFirst().remove();
                            }

                            state.wake = new WaterShotParticle(mc.level, origin.x, origin.y, origin.z);
                            live.addLast(state.wake);
                        }

                        if (last[0] < 0.0 || a > last[0] + 1.0E-8) {
                            Vec3 entry = origin.add(delta.scale(a));
                            state.carry = 0.0;
                            if (allowSplash && enteredTop && !submerged(entry.add(0.0, 0.01, 0.0))) {
                                state.wake.entry(entry.x, top + 0.012, entry.z);
                                entries++;
                            }

                            Vec3 firstBubble = origin.add(delta.scale(a + Math.min((b - a) * 0.5, 0.015 / length)));
                            state.wake.bubble(firstBubble.x, firstBubble.y, firstBubble.z);
                            bubbles++;
                        }

                        double distance = (b - a) * length;
                        double first = spacing - state.carry;

                        for (double d = first; d <= distance + 1.0E-9; d += spacing) {
                            Vec3 px = origin.add(delta.scale(a + d / length));
                            state.wake.bubble(px.x, px.y, px.z);
                            bubbles++;
                        }

                        state.carry = (state.carry + distance) % spacing;
                        last[0] = b;
                    }
                );
                state.inside = last[0] >= 0.99999999;
            }
        }
    }

    private record Shot(String gun, Vec3 origin, Vec3 forward, long time, boolean dry) {
    }

    public static final class State {
        boolean inside;
        boolean confirmed;
        double carry;
        WaterShotParticle wake;
        Vec3 lastStart;
        Vec3 lastEnd;
        Vec3 contact;
    }
}
