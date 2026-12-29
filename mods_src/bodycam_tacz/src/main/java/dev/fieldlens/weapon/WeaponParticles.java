package dev.fieldlens.weapon;

import com.tacz.guns.api.event.common.GunFireEvent;
import com.tacz.guns.resource.pojo.data.gun.BulletData;
import dev.fieldlens.FieldLens;
import dev.fieldlens.weapon.compat.TaczApiLayout;
import dev.fieldlens.weapon.compat.TaczMuzzleState;
import java.lang.ref.WeakReference;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.TerrainParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.fml.LogicalSide;

public final class WeaponParticles {
    private static final ArrayDeque<Particle> live = new ArrayDeque<>();
    private static final ArrayDeque<WeaponParticles.PendingMark> pendingMarks = new ArrayDeque<>();
    private static final double DECAL_CELL = 0.5;
    private static final int MAX_MARKS_IN_OVERLAP = 40;
    private static final int MAX_LIVE_MARKS = 96;
    private static final int MARKS_PER_TICK = 4;
    private static final int PENDING_LIMIT = 24;
    private static final int MESHES_PER_TICK = 4;
    private static final long MESH_TIME_BUDGET_NS = 2000000L;
    private static final Map<WeaponParticles.Cell, ArrayList<VisualDecal>> decalGrid = new HashMap<>();
    private static final Map<WeaponParticles.SurfaceKey, ArrayList<VisualDecal>> surfaceGrid = new HashMap<>();
    private static double maxSupport;
    private static WeakReference<Object> world = new WeakReference<>(null);
    private static long tick = -1L;
    private static int tokens;
    private static int marks;
    private static int visibilityCursor;
    private static int meshCursor;
    public static int muzzleEvents;
    public static int impacts;
    public static int spawned;

    public static void clear() {
        WeaponWaterEffects.clear();

        for (Particle p : live) {
            p.remove();
        }

        live.clear();
        pendingMarks.clear();
        decalGrid.clear();
        surfaceGrid.clear();
        maxSupport = 0.0;
        marks = 0;
        meshCursor = 0;
        visibilityCursor = 0;
        tick = -1L;
        tokens = 0;
        SurfacePigment.clearCache();
    }

    public static void register() {
        MinecraftForge.EVENT_BUS.addListener(WeaponParticles::fire);
        MinecraftForge.EVENT_BUS.addListener(WeaponParticles::tick);
        MinecraftForge.EVENT_BUS.addListener(WeaponWaterEffects::render);
        MinecraftForge.EVENT_BUS.addListener(WeaponWaterEffects::spawn);
    }

    private static void tick(ClientTickEvent e) {
        if (e.phase == Phase.END) {
            WeaponWaterEffects.tick();
            Minecraft mc = Minecraft.getInstance();
            ClientLevel level = mc.level;
            if (world.get() != level) {
                clear();
                world = new WeakReference<>(level);
            }

            if (!mc.isPaused() && level != null) {
                if (WeaponShaderPolicy.blocked() && (marks > 0 || !pendingMarks.isEmpty())) {
                    live.removeIf(particle -> {
                        if (!(particle instanceof VisualDecal)) {
                            return false;
                        } else {
                            particle.remove();
                            return true;
                        }
                    });
                    pendingMarks.clear();
                    decalGrid.clear();
                    surfaceGrid.clear();
                    maxSupport = 0.0;
                    marks = 0;
                    meshCursor = 0;
                    visibilityCursor = 0;
                }

                Iterator<Particle> it = live.iterator();

                while (it.hasNext()) {
                    Particle particle = it.next();
                    if (!particle.isAlive()) {
                        if (particle instanceof VisualDecal mark) {
                            unindex(mark);
                            marks--;
                        }

                        it.remove();
                    }
                }

                publishPending(level);
                if (marks == 0) {
                    meshCursor = 0;
                    visibilityCursor = 0;
                } else {
                    ArrayList<VisualDecal> decals = new ArrayList<>(marks);

                    for (Particle particle : live) {
                        if (particle instanceof VisualDecal mark) {
                            decals.add(mark);
                        }
                    }

                    if (decals.isEmpty()) {
                        visibilityCursor = 0;
                    } else {
                        for (VisualDecal mark : decals) {
                            if (mark.geometryChanged) {
                                invalidateNeighbours(mark);
                                mark.geometryChanged = false;
                            }
                        }

                        rebuildSome(decals);
                        Vec3 camera = mc.gameRenderer.getMainCamera().getPosition();
                        int queries = 4;

                        for (int i = 0; i < decals.size() && queries > 0 && level != null; i++) {
                            visibilityCursor = visibilityCursor >= decals.size() ? 0 : visibilityCursor;
                            VisualDecal d = decals.get(visibilityCursor++);
                            if (d.visibilityDue(camera, level.getGameTime())) {
                                d.checkVisibility(camera, level.getGameTime());
                                queries--;
                            }
                        }
                    }
                }
            }
        }
    }

    private static void rebuildSome(List<VisualDecal> decals) {
        long start = System.nanoTime();
        int rebuilt = 0;

        for (VisualDecal mark : decals) {
            if (mark.needsFirstMesh()) {
                mark.rebuild(nearby(mark));
                if (++rebuilt >= 2 || System.nanoTime() - start >= 2000000L) {
                    break;
                }
            }
        }

        for (int i = 0; i < decals.size(); i++) {
            if (meshCursor >= decals.size()) {
                meshCursor = 0;
            }

            VisualDecal markx = decals.get(meshCursor++);
            if (markx.dirty) {
                markx.rebuild(nearby(markx));
                if (++rebuilt >= 4 || System.nanoTime() - start >= 2000000L) {
                    return;
                }
            }
        }
    }

    private static int axisCell(double coordinate) {
        return (int)Math.floor(coordinate / 0.5);
    }

    private static WeaponParticles.Cell cell(Vec3 p) {
        return new WeaponParticles.Cell(axisCell(p.x), axisCell(p.y), axisCell(p.z));
    }

    private static void index(VisualDecal d) {
        decalGrid.computeIfAbsent(cell(d.getPos()), k -> new ArrayList<>()).add(d);
        surfaceGrid.computeIfAbsent(new WeaponParticles.SurfaceKey(d.block(), d.face()), k -> new ArrayList<>()).add(d);
        maxSupport = Math.max(maxSupport, d.support);
        List<VisualDecal> neighbours = nearby(d);
        d.overlapCount = neighbours.size();

        for (VisualDecal neighbour : neighbours) {
            neighbour.overlapCount++;
            neighbour.dirty = true;
        }
    }

    private static void unindex(VisualDecal d) {
        for (VisualDecal neighbour : nearby(d)) {
            neighbour.overlapCount--;
            neighbour.dirty = true;
        }

        ArrayList<VisualDecal> cell = decalGrid.get(cell(d.getPos()));
        if (cell != null) {
            cell.remove(d);
            if (cell.isEmpty()) {
                decalGrid.remove(cell(d.getPos()));
            }
        }

        ArrayList<VisualDecal> surface = surfaceGrid.get(new WeaponParticles.SurfaceKey(d.block(), d.face()));
        if (surface != null) {
            surface.remove(d);
            if (surface.isEmpty()) {
                surfaceGrid.remove(new WeaponParticles.SurfaceKey(d.block(), d.face()));
            }
        }
    }

    private static void invalidateNeighbours(VisualDecal mark) {
        for (VisualDecal neighbour : nearby(mark)) {
            neighbour.dirty = true;
        }
    }

    private static List<VisualDecal> nearby(VisualDecal d) {
        return nearby(d.getPos(), d.support, d);
    }

    private static List<VisualDecal> nearby(Vec3 position, double support, VisualDecal excluded) {
        double reach = support + maxSupport;
        WeaponParticles.Cell lower = new WeaponParticles.Cell(
            axisCell(position.x - reach), axisCell(position.y - reach), axisCell(position.z - reach)
        );
        WeaponParticles.Cell upper = new WeaponParticles.Cell(
            axisCell(position.x + reach), axisCell(position.y + reach), axisCell(position.z + reach)
        );
        ArrayList<VisualDecal> found = new ArrayList<>();

        for (int z = lower.z; z <= upper.z; z++) {
            for (int y = lower.y; y <= upper.y; y++) {
                for (int x = lower.x; x <= upper.x; x++) {
                    ArrayList<VisualDecal> bucket = decalGrid.get(new WeaponParticles.Cell(x, y, z));
                    if (bucket != null) {
                        for (VisualDecal other : bucket) {
                            if (other != excluded && other.overlaps(position, support)) {
                                found.add(other);
                            }
                        }
                    }
                }
            }
        }

        return found;
    }

    private static void publishPending(ClientLevel level) {
        ExperimentalConfig config = ExperimentalAim.config;
        if (FieldLens.config.enabled && config.enhancedBulletMarks && !(config.bulletMarks <= 0.0) && !WeaponShaderPolicy.blocked()) {
            for (int i = 0; i < 4 && !pendingMarks.isEmpty(); i++) {
                WeaponParticles.PendingMark request = pendingMarks.removeFirst();
                if (level.hasChunkAt(request.block)
                    && level.getBlockState(request.block) == request.state
                    && existingMark(request.point, request.face, request.block, request.radius) == null
                    && !mergeMark(request)) {
                    if (live.size() >= 192 || tick == level.getGameTime() && tokens <= 0) {
                        pendingMarks.addFirst(request);
                        return;
                    }

                    if (marks < 96 && hasOverlapCapacity(request)) {
                        VisualDecal mark = new VisualDecal(
                            level,
                            request.point,
                            request.face,
                            request.block,
                            request.material,
                            request.ammo,
                            request.projectiles,
                            config.bulletMarks,
                            request.load
                        );
                        if (add(mark)) {
                            marks++;
                        }
                    }
                }
            }
        } else {
            pendingMarks.clear();
        }
    }

    private static boolean mergeMark(WeaponParticles.PendingMark request) {
        ArrayList<VisualDecal> candidates = surfaceGrid.get(new WeaponParticles.SurfaceKey(request.block, request.face));
        if (candidates == null) {
            return false;
        } else {
            boolean pellet = ImpactAppearance.pellets(request.ammo, request.projectiles);

            for (VisualDecal mark : candidates) {
                if (mark.isAlive() && mark.merge(request.point, request.radius, request.state, pellet)) {
                    return true;
                }
            }

            return false;
        }
    }

    private static boolean hasOverlapCapacity(WeaponParticles.PendingMark request) {
        List<VisualDecal> neighbours = nearby(request.point, request.radius * 1.05 * 2.6, null);
        if (neighbours.size() >= 40) {
            return false;
        } else {
            for (VisualDecal neighbour : neighbours) {
                if (neighbour.overlapCount >= 39) {
                    return false;
                }
            }

            return true;
        }
    }

    private static VisualDecal existingMark(Vec3 point, Direction face, BlockPos block, float radius) {
        ArrayList<VisualDecal> sameFace = surfaceGrid.get(new WeaponParticles.SurfaceKey(block, face));
        if (sameFace != null) {
            for (VisualDecal mark : sameFace) {
                if (mark.isAlive() && mark.accepts(point, face, block, radius)) {
                    return mark;
                }
            }
        }

        return null;
    }

    private static void queueMark(WeaponParticles.PendingMark request) {
        for (WeaponParticles.PendingMark queued : pendingMarks) {
            if (queued.face == request.face
                && queued.block.equals(request.block)
                && queued.state == request.state
                && queued.radius >= request.radius * 0.92
                && ImpactAppearance.merges(queued.point.distanceToSqr(request.point), queued.radius, request.radius)) {
                return;
            }
        }

        if (pendingMarks.size() >= 24) {
            pendingMarks.removeFirst();
        }

        pendingMarks.addLast(request);
    }

    static boolean add(Particle particle) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return false;
        } else {
            long now = mc.level.getGameTime();
            if (tick != now) {
                tick = now;
                tokens = 24;
            }

            boolean mark = particle instanceof VisualDecal;
            if (particle.isAlive() && tokens > 0 && (mark || tokens > 12) && live.size() < (mark ? 192 : 176)) {
                tokens--;
                live.add(particle);
                if (particle instanceof VisualDecal decal) {
                    index(decal);
                }

                mc.particleEngine.add(particle);
                spawned++;
                return true;
            } else {
                particle.remove();
                return false;
            }
        }
    }

    static void trackNative(Particle particle) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            particle.remove();
        } else {
            long now = mc.level.getGameTime();
            if (tick != now) {
                tick = now;
                tokens = 24;
            }

            if (tokens > 12 && live.size() < 176) {
                tokens--;
                live.add(particle);
                spawned++;
            } else {
                particle.remove();
            }
        }
    }

    private static void fire(GunFireEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getLogicalSide() == LogicalSide.CLIENT
            && event.getShooter() == mc.player
            && mc.level != null
            && mc.player != null
            && FieldLens.config.enabled
            && !mc.isPaused()) {
            muzzleEvents++;
            WeaponWaterEffects.shot(event);
            if (!TaczMuzzleState.renew(event.getGunItemStack())) {
                if (mc.options.getCameraType().isFirstPerson()) {
                    ExperimentalConfig c = ExperimentalAim.config;
                    boolean flash = c.muzzleFlashEnabled && c.muzzleFlash > 0.0 && !WeaponShaderPolicy.blocked();
                    if (flash || !(c.muzzleSmoke <= 0.0)) {
                        TaczMuzzleAlignment.MuzzleRay muzzle = TaczMuzzleAlignment.muzzleRayWorld();
                        if (muzzle != null && !WeaponWaterEffects.submerged(muzzle.origin())) {
                            Vec3 position = muzzle.origin();
                            Vec3 direction = muzzle.direction();
                            if (flash && !NativeMuzzleTuning.silenced(event.getGunItemStack())) {
                                add(
                                    new SoftPuff(
                                        mc.level,
                                        position.x,
                                        position.y,
                                        position.z,
                                        0.0,
                                        0.0,
                                        0.0,
                                        (float)(0.048 * Math.min(2.0, c.muzzleFlash)),
                                        2,
                                        1.0F,
                                        0.82F,
                                        0.45F,
                                        true
                                    )
                                );
                            }

                            if (c.muzzleSmoke > 0.0) {
                                for (int i = 0; i < Math.min(4.0, Math.ceil(c.muzzleSmoke * 2.0)); i++) {
                                    Vec3 point = position.add(direction.scale(0.03 * i));
                                    add(
                                        new SoftPuff(
                                            mc.level,
                                            point.x,
                                            point.y,
                                            point.z,
                                            direction.x * 0.014,
                                            0.002 + direction.y * 0.014,
                                            direction.z * 0.014,
                                            0.045F,
                                            18 + i * 5,
                                            0.68F,
                                            0.69F,
                                            0.7F,
                                            false
                                        )
                                    );
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    public static boolean impact(Vec3 point, Direction face, BlockPos block) {
        return impact(point, face, block, null, null);
    }

    public static boolean impact(Vec3 point, Direction face, BlockPos block, String ammo) {
        return impact(point, face, block, ammo, null);
    }

    public static boolean impact(Vec3 point, Direction face, BlockPos block, String ammo, String gun) {
        if (!TaczApiLayout.modern()) {
            WeaponWaterEffects.hit(point, gun);
        }

        Minecraft mc = Minecraft.getInstance();
        ExperimentalConfig c = ExperimentalAim.config;
        if (mc.level != null && mc.player != null && FieldLens.config.enabled) {
            double distance = mc.player.distanceToSqr(point);
            boolean replaceMarks = c.enhancedBulletMarks && c.bulletMarks > 0.0 && !WeaponShaderPolicy.blocked();
            boolean markEnabled = replaceMarks && distance <= c.bulletMarkDistance * c.bulletMarkDistance;
            boolean particlesEnabled = c.impactParticles > 0.0 && distance <= 2304.0;
            if (!markEnabled && !particlesEnabled) {
                return replaceMarks;
            } else {
                BlockState state = mc.level.getBlockState(block);
                if (!state.isAir() && !state.is(BlockTags.LEAVES) && !state.getCollisionShape(mc.level, block).isEmpty()) {
                    ImpactAppearance.Material material = ImpactAppearance.material(state);
                    BulletData bullet = TaczImpactLoad.bullet(gun);
                    int projectiles = TaczImpactLoad.projectiles(bullet);
                    boolean pellet = ImpactAppearance.pellets(ammo, projectiles);
                    if (markEnabled) {
                        double load = TaczImpactLoad.footprint(bullet, projectiles, pellet);
                        float radius = (float)(ImpactAppearance.radius(material, ammo, projectiles) * load);
                        VisualDecal existing = existingMark(point, face, block, radius);
                        if (existing != null) {
                            particlesEnabled &= existing.repeat(mc.level.getGameTime());
                        } else {
                            ArrayList<VisualDecal> neighbours = surfaceGrid.get(new WeaponParticles.SurfaceKey(block, face));
                            if (particlesEnabled && neighbours != null) {
                                for (VisualDecal mark : neighbours) {
                                    if (mark.overlapCount >= 4 && mark.overlaps(point, radius)) {
                                        particlesEnabled = mark.repeat(mc.level.getGameTime());
                                        break;
                                    }
                                }
                            }

                            queueMark(new WeaponParticles.PendingMark(point, face, block.immutable(), state, material, ammo, projectiles, load, radius));
                        }
                    }

                    Vec3 n = Vec3.atLowerCornerOf(face.getNormal());
                    Vec3 p = point.add(n.scale(0.025));
                    impacts++;
                    boolean near = distance < 256.0;
                    if (particlesEnabled) {
                        int chips = (int)Math.min(4.0, Math.ceil(c.impactParticles * (near && !pellet ? 2 : 1)));

                        for (int i = 0; i < chips; i++) {
                            double jitter = 0.04;
                            RandomSource random = mc.level.random;
                            TerrainParticle chip = new TerrainParticle(
                                mc.level,
                                p.x,
                                p.y,
                                p.z,
                                n.x * 0.06 + (random.nextDouble() - 0.5) * jitter,
                                n.y * 0.06 + 0.02,
                                n.z * 0.06 + (random.nextDouble() - 0.5) * jitter,
                                state,
                                block
                            );
                            chip.scale(material == ImpactAppearance.Material.WOOD ? 0.22F : (material == ImpactAppearance.Material.SNOW ? 0.26F : 0.18F));
                            chip.setLifetime(10 + random.nextInt(10));
                            add(chip);
                        }

                        if (near && !WeaponWaterEffects.submerged(p)) {
                            double amount = ImpactDust.amount(material, pellet, c.impactParticles);
                            int puffs = (int)amount + (mc.level.random.nextDouble() < amount - (int)amount ? 1 : 0);

                            for (int i = 0; i < puffs; i++) {
                                float tint = 0.92F + mc.level.random.nextFloat() * 0.12F;
                                add(
                                    new SoftPuff(
                                        mc.level,
                                        p.x,
                                        p.y,
                                        p.z,
                                        n.x * 0.008,
                                        n.y * 0.008 + 0.003,
                                        n.z * 0.008,
                                        ImpactDust.size(material)
                                            * (float)Math.min(1.5, Math.sqrt(ImpactAppearance.projectileDiameter(ammo, projectiles) / 7.62)),
                                        10 + mc.level.random.nextInt(5),
                                        material.red * tint,
                                        material.green * tint,
                                        material.blue * tint,
                                        false,
                                        ImpactDust.opacity(material),
                                        "cloud"
                                    )
                                );
                            }
                        }

                        if (material == ImpactAppearance.Material.METAL && near && tokens > 12 && live.size() < 192) {
                            Particle spark = mc.particleEngine.createParticle(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 0.0, 0.0, 0.0);
                            if (spark != null) {
                                spark.setPos(p.x, p.y, p.z);
                                spark.setParticleSpeed(0.0, 0.0, 0.0);
                                spark.setLifetime(3);
                                spark.scale(0.35F);
                                trackNative(spark);
                            }
                        }
                    }

                    return replaceMarks;
                } else {
                    return false;
                }
            }
        } else {
            return false;
        }
    }

    private record Cell(int x, int y, int z) {
    }

    private record PendingMark(
        Vec3 point,
        Direction face,
        BlockPos block,
        BlockState state,
        ImpactAppearance.Material material,
        String ammo,
        int projectiles,
        double load,
        float radius
    ) {
    }

    private record SurfaceKey(BlockPos block, Direction face) {
    }
}
