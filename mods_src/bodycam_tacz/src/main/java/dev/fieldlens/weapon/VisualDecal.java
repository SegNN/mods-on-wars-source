package dev.fieldlens.weapon;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class VisualDecal extends Particle {
    private static long sequence;
    private static final double[] WRAPPED_RINGS = new double[]{0.0, 0.09, 0.17, 0.27, 0.42, 0.65, 1.035, 1.5};
    private static final double[] SINGLE_RINGS = new double[]{0.0, 0.14, 0.28, 0.46, 0.67, 0.9, 1.67, Double.POSITIVE_INFINITY};
    private static final double[] GROUND_RINGS = new double[]{0.0, 0.2, 0.39, 0.55, 0.7, 0.9, 1.65, Double.POSITIVE_INFINITY};
    private static final double[] MERGED_RINGS = new double[]{0.0, 0.24, 0.46, 0.68, 0.91, 1.16, 1.46, 1.8, 2.2, 2.6, Double.POSITIVE_INFINITY};
    private final long id;
    private final BlockPos block;
    private final Direction face;
    private final Vec3 normal;
    public final float radius;
    public final double support;
    private final ImpactAppearance.Pattern pattern;
    private final boolean pellet;
    private final float opacity;
    private final double contrast;
    private final List<DecalSurface> surfaces;
    private List<VisualDecal.Mesh> meshes;
    public boolean dirty;
    public boolean geometryChanged;
    int overlapCount;
    private boolean hasBuiltMesh;
    private DecalUnion union;
    private long nextRepeatParticles;
    private AABB hiddenBy;
    private BlockPos hiddenBlock;
    private BlockState hiddenState;
    private Vec3 checkedCamera;
    private long checkedTick;

    public VisualDecal(ClientLevel level, Vec3 point, Direction face, BlockPos block, ImpactAppearance.Material material, String ammo, double strength) {
        this(level, point, face, block, material, ammo, 1, strength);
    }

    public VisualDecal(
        ClientLevel level, Vec3 point, Direction face, BlockPos block, ImpactAppearance.Material material, String ammo, int projectiles, double strength
    ) {
        this(level, point, face, block, material, ammo, projectiles, strength, 1.0);
    }

    public VisualDecal(
        ClientLevel level,
        Vec3 point,
        Direction face,
        BlockPos block,
        ImpactAppearance.Material material,
        String ammo,
        int projectiles,
        double strength,
        double load
    ) {
        super(level, point.x, point.y, point.z);
        this.id = ++sequence;
        this.meshes = List.of();
        this.dirty = true;
        this.checkedTick = -100L;
        this.block = block.immutable();
        this.face = face;
        this.normal = DecalSurface.normal(face);
        this.pellet = ImpactAppearance.pellets(ammo, projectiles);
        this.radius = (float)(ImpactAppearance.radius(material, ammo, projectiles) * load) * (0.95F + this.random.nextFloat() * 0.1F);
        this.support = this.radius * 2.6;
        this.pattern = new ImpactAppearance.Pattern(this.random.nextDouble() * 65536.0, this.pellet);
        this.surfaces = DecalSurface.collect(level, point, face, block, this.support);
        this.opacity = (float)Math.min(1.0, strength);
        this.contrast = 1.0 / Math.sqrt(Math.max(1.0, strength));
        this.hasPhysics = false;
        this.lifetime = (int)(20.0 * ExperimentalAim.config.bulletMarkLifetime);
        this.setBoundingBox(new AABB(point, point).inflate(this.support + 0.015));
        if (this.surfaces.isEmpty()) {
            this.remove();
        }
    }

    public int fragments() {
        return this.surfaces.size();
    }

    public BlockPos block() {
        return this.block;
    }

    boolean needsFirstMesh() {
        return !this.hasBuiltMesh && this.dirty;
    }

    public Direction face() {
        return this.face;
    }

    public int vertices() {
        return this.meshes.stream().mapToInt(m -> m.vertices.size()).sum();
    }

    public boolean overlaps(Vec3 point, double otherSupport) {
        double reach = this.support + otherSupport;
        return point.distanceToSqr(this.x, this.y, this.z) < reach * reach;
    }

    public boolean accepts(Vec3 point, Direction normal, BlockPos pos, float incoming) {
        if (!(this.radius < incoming * 0.92) && this.face == normal && this.block.equals(pos)) {
            if (ImpactAppearance.merges(point.distanceToSqr(this.x, this.y, this.z), this.radius, incoming)) {
                return true;
            } else if (this.union != null && this.surfaces.size() == 1 && !(incoming < this.radius * 0.8F)) {
                DecalGeometry.Point local = this.surfaces.get(0).unfolded(point);
                return this.union.sample(local.x(), local.y()) < 0.29;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    boolean merge(Vec3 point, float incoming, BlockState state, boolean incomingPellet) {
        if (this.surfaces.size() == 1
            && this.pellet == incomingPellet
            && !(incoming < this.radius * 0.8F)
            && !(incoming > this.radius * 1.25F)
            && !(point.distanceToSqr(this.x, this.y, this.z) > this.radius * this.radius * 1.21)) {
            DecalSurface surface = this.surfaces.get(0);
            if (!surface.wrapped
                && surface.block.equals(this.block)
                && surface.state == state
                && !(Math.abs(surface.n.dot(point) - surface.plane) > 0.025)) {
                ImpactAppearance.Material material = surface.pigment.material;
                DecalGeometry.Point local = surface.unfolded(point);
                DecalSurface.GrainTransform grain = material == ImpactAppearance.Material.WOOD ? surface.grainTransform(surface.pigment.grain()) : null;
                DecalUnion.Profile original = (a, b) -> this.profile(a, b, this.radius, material, grain);
                DecalUnion.Profile next = (a, b) -> this.profile(a - local.x(), b - local.y(), incoming, material, grain);
                if (!DecalUnion.touches(this.union == null ? original : this.union::sample, next, local.x(), local.y(), incoming)) {
                    return false;
                } else {
                    if (this.union == null) {
                        this.union = new DecalUnion(this.support, original);
                    }

                    if (this.union.add(local.x(), local.y(), incoming, next)) {
                        this.dirty = this.geometryChanged = true;
                        this.age = 0;
                    }

                    return true;
                }
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private double profile(double a, double b, float size, ImpactAppearance.Material material, DecalSurface.GrainTransform grain) {
        return grain == null
            ? this.pattern.profile(a, b, size, material)
            : this.pattern.profile(grain.alongFirst(a, b), grain.alongSecond(a, b), size, material);
    }

    public boolean repeat(long tick) {
        if (tick < this.nextRepeatParticles) {
            return false;
        } else {
            this.nextRepeatParticles = tick + 3L;
            return true;
        }
    }

    public void tick() {
        if (++this.age >= this.lifetime) {
            this.remove();
        } else {
            if (this.age % 4 == 0 && this.surfaces.removeIf(s -> this.level.getBlockState(s.block) != s.state)) {
                this.dirty = this.geometryChanged = true;
                if (this.surfaces.isEmpty()) {
                    this.remove();
                }
            }
        }
    }

    public boolean visibilityDue(Vec3 camera, long now) {
        return now - this.checkedTick >= 8L || this.checkedCamera == null || this.checkedCamera.distanceToSqr(camera) > 0.04;
    }

    public void checkVisibility(Vec3 camera, long now) {
        this.checkedCamera = camera;
        this.checkedTick = now;
        this.hiddenBy = null;
        double limit = ExperimentalAim.config.bulletMarkDistance;
        if (!(camera.distanceToSqr(this.x, this.y, this.z) > limit * limit)) {
            Vec3 end = this.getPos().add(this.normal.scale(0.015));
            BlockHitResult hit = this.level.clip(new ClipContext(camera, end, Block.COLLIDER, Fluid.NONE, Minecraft.getInstance().player));
            if (hit.getType() == Type.BLOCK && !(hit.getLocation().distanceToSqr(end) < 0.001)) {
                BlockState state = this.level.getBlockState(hit.getBlockPos());
                if (state.canOcclude() && state.isCollisionShapeFullBlock(this.level, hit.getBlockPos())) {
                    this.hiddenBy = new AABB(hit.getBlockPos());
                    this.hiddenBlock = hit.getBlockPos();
                    this.hiddenState = state;
                }
            }
        }
    }

    public void rebuild(List<VisualDecal> all) {
        if (this.dirty) {
            this.dirty = false;
            this.hasBuiltMesh = true;
            ArrayList<VisualDecal.Mesh> result = new ArrayList<>();
            int remaining = 1536;

            for (DecalSurface surface : this.surfaces) {
                ArrayList<VisualDecal.Field> fields = new ArrayList<>();
                Vec3 grain = surface.pigment.grain();
                VisualDecal.Field ownField = new VisualDecal.Field(this, surface, grain);
                fields.add(ownField);
                DecalGeometry.Site owner = new DecalGeometry.Site(
                    surface.center.dot(surface.u), surface.center.dot(surface.v), ImpactAppearance.ownershipRadius(this.radius), this.id
                );
                ArrayList<VisualDecal.Vertex> vertices = new ArrayList<>();
                double r = this.support * 1.04;
                List<DecalGeometry.Point> footprint = DecalGeometry.clip(
                    List.of(
                        new DecalGeometry.Point(owner.x() - r, owner.y() - r),
                        new DecalGeometry.Point(owner.x() + r, owner.y() - r),
                        new DecalGeometry.Point(owner.x() + r, owner.y() + r),
                        new DecalGeometry.Point(owner.x() - r, owner.y() + r)
                    ),
                    surface.rect
                );
                ArrayList<DecalGeometry.Bid> bids = new ArrayList<>();

                for (VisualDecal other : all) {
                    boolean first = true;

                    for (DecalSurface candidate : other.surfaces) {
                        if (surface.samePlane(candidate)) {
                            if (first) {
                                fields.add(new VisualDecal.Field(other, candidate, grain));
                                first = false;
                            }

                            DecalGeometry.Site site = new DecalGeometry.Site(
                                candidate.center.dot(surface.u),
                                candidate.center.dot(surface.v),
                                ImpactAppearance.ownershipRadius(other.radius),
                                other.id
                            );
                            bids.add(new DecalGeometry.Bid(site, candidate.rect));
                        }
                    }
                }

                List<DecalGeometry.ConvexBoundary> cells = DecalGeometry.limitedCells(footprint, owner, bids)
                    .stream()
                    .map(DecalGeometry.ConvexBoundary::new)
                    .toList();
                if (!cells.isEmpty()) {
                    HashMap<DecalGeometry.Point, VisualDecal.Vertex> cache = new HashMap<>();
                    int sectors = fields.size() >= 9 ? 12 : (this.surfaces.size() <= 1 && fields.size() < 5 ? 24 : 16);
                    float[] centreColour = surface.pigment.sample(surface.center);
                    ImpactAppearance.Material centreMaterial = surface.pigment.at(surface.center, centreColour);
                    double[] rings = this.union != null
                        ? MERGED_RINGS
                        : (surface.wrapped ? WRAPPED_RINGS : (ImpactAppearance.isLooseGround(centreMaterial) ? GROUND_RINGS : SINGLE_RINGS));
                    DecalGeometry.Point[][] grid = new DecalGeometry.Point[rings.length][sectors];

                    for (int i = 0; i < sectors; i++) {
                        double angle = i * Math.PI * 2.0 / sectors;
                        double dx = Math.cos(angle);
                        double dy = Math.sin(angle);
                        double extent = this.support;
                        if (this.union != null) {
                            extent = this.radius;
                        } else if (!surface.wrapped) {
                            Vec3 p = surface.center.add(surface.u.scale(dx * this.radius)).add(surface.v.scale(dy * this.radius));
                            DecalGeometry.Point d = ownField.coordinates(p, centreMaterial);
                            extent = this.radius / Math.max(0.25, this.pattern.profile(d.x(), d.y(), this.radius, centreMaterial));
                        }

                        for (int ring = 0; ring < rings.length; ring++) {
                            double length = ring == rings.length - 1 ? this.support * 1.5 : Math.min(this.support * 1.035, extent * rings[ring]);
                            grid[ring][i] = new DecalGeometry.Point(owner.x() + dx * length, owner.y() + dy * length);
                        }
                    }

                    label102:
                    for (int ring = 0; ring < rings.length - 1; ring++) {
                        for (int i = 0; i < sectors; i++) {
                            int next = (i + 1) % sectors;
                            DecalGeometry.Point p0 = grid[ring][i];
                            DecalGeometry.Point p1 = grid[ring + 1][i];
                            DecalGeometry.Point p2 = grid[ring + 1][next];
                            DecalGeometry.Point p3 = grid[ring][next];

                            for (DecalGeometry.ConvexBoundary cell : cells) {
                                this.polygon(vertices, List.of(p0, p1, p2), surface, cell, fields, cache, remaining);
                                if (ring > 0) {
                                    this.polygon(vertices, List.of(p0, p2, p3), surface, cell, fields, cache, remaining);
                                }

                                if (vertices.size() + 4 > remaining) {
                                    break label102;
                                }
                            }
                        }
                    }

                    if (!vertices.isEmpty()) {
                        result.add(new VisualDecal.Mesh(surface, List.copyOf(vertices)));
                        remaining -= vertices.size();
                    }

                    if (remaining < 12) {
                        break;
                    }
                }
            }

            this.meshes = List.copyOf(result);
        }
    }

    private void polygon(
        List<VisualDecal.Vertex> output,
        List<DecalGeometry.Point> polygon,
        DecalSurface surface,
        DecalGeometry.ConvexBoundary cell,
        List<VisualDecal.Field> fields,
        Map<DecalGeometry.Point, VisualDecal.Vertex> cache,
        int budget
    ) {
        polygon = cell.clip(polygon);
        if (polygon.size() >= 3 && !(DecalGeometry.area(polygon) < 1.0E-13)) {
            VisualDecal.Vertex first = this.cachedShade(surface, polygon.get(0), fields, cache);

            for (int i = 1; i < polygon.size() - 1; i++) {
                if (output.size() + 4 > budget) {
                    return;
                }

                VisualDecal.Vertex b = this.cachedShade(surface, polygon.get(i), fields, cache);
                VisualDecal.Vertex c = this.cachedShade(surface, polygon.get(i + 1), fields, cache);
                if (!(Math.max(first.alpha, Math.max(b.alpha, c.alpha)) < 0.008)) {
                    output.add(first);
                    output.add(b);
                    output.add(c);
                    output.add(c);
                }
            }
        }
    }

    private VisualDecal.Vertex cachedShade(
        DecalSurface surface, DecalGeometry.Point xy, List<VisualDecal.Field> fields, Map<DecalGeometry.Point, VisualDecal.Vertex> cache
    ) {
        VisualDecal.Vertex result = cache.get(xy);
        if (result == null) {
            result = this.shade(surface, xy, fields);
            cache.put(xy, result);
        }

        return result;
    }

    private VisualDecal.Vertex shade(DecalSurface surface, DecalGeometry.Point xy, List<VisualDecal.Field> fields) {
        Vec3 p = surface.point(xy.x(), xy.y());
        float[] colour = surface.pigment.sample(p);
        ImpactAppearance.Material material = surface.pigment.at(p, colour);
        double nearest = Double.POSITIVE_INFINITY;
        VisualDecal winner = this;
        double x = 0.0;
        double y = 0.0;

        for (VisualDecal.Field field : fields) {
            DecalGeometry.Point d = field.coordinates(p, material);
            double q;
            if (field.owner.union != null && material == field.surface.pigment.material) {
                DecalGeometry.Point local = material == ImpactAppearance.Material.WOOD ? field.surface.unfolded(p) : d;
                q = field.owner.union.sample(local.x(), local.y());
            } else {
                q = field.owner.pattern.profile(d.x(), d.y(), field.owner.radius, material);
            }

            if (q < nearest) {
                nearest = q;
                winner = field.owner;
                x = d.x();
                y = d.y();
            }

            if (nearest <= 0.18) {
                break;
            }
        }

        double relief = (y - 0.4 * x) / Math.max(1.0E-6, Math.hypot(x, y) * 1.08);
        double detail = winner.pattern.detail(x, y, winner.radius, material);
        ImpactInk.Ink ink = ImpactInk.shade(colour, material, nearest, this.contrast, winner.pellet, relief);
        return new VisualDecal.Vertex(
            p.x, p.y, p.z, ink.r() * (float)detail, ink.g() * (float)detail, ink.b() * (float)detail, ink.alpha()
        );
    }

    public void render(VertexConsumer buffer, Camera camera, float partial) {
        if (!WeaponShaderPolicy.blocked() && ExperimentalAim.config.enhancedBulletMarks && !(ExperimentalAim.config.bulletMarks <= 0.0)) {
            Vec3 eye = camera.getPosition();
            double distanceSquared = eye.distanceToSqr(this.x, this.y, this.z);
            double limit = ExperimentalAim.config.bulletMarkDistance;
            if (!(distanceSquared > limit * limit) && !this.meshes.isEmpty()) {
                Vector3f view = camera.getLookVector();
                double facing = (this.x - eye.x) * view.x()
                    + (this.y - eye.y) * view.y()
                    + (this.z - eye.z) * view.z();
                if (!(facing < -this.support - 0.015)) {
                    double distance = Math.sqrt(distanceSquared);
                    Matrix4f projection = RenderSystem.getProjectionMatrix();
                    double pixels = this.radius * Minecraft.getInstance().getWindow().getHeight() * Math.abs(projection.m11()) / Math.max(0.1, distance);
                    float fade = (float)(
                        this.opacity
                            * ImpactInk.visibility(pixels)
                            * (1.0 - DecalGeometry.smooth(limit * 0.85, limit, distance))
                            * Math.min(1.0F, Math.max(0.0F, (this.lifetime - this.age - partial) / 70.0F))
                    );
                    if (!(fade < 0.005)) {
                        if (this.hiddenBy == null
                            || this.level.getBlockState(this.hiddenBlock) != this.hiddenState
                            || !DecalOcclusion.hidden(this.hiddenBy, this.getBoundingBox(), eye)) {
                            long lightSample = (this.level.getGameTime() + (this.id & 3L)) / 4L;

                            for (VisualDecal.Mesh mesh : this.meshes) {
                                DecalSurface s = mesh.surface;
                                if (!(s.n.dot(eye) < s.plane)) {
                                    if (mesh.lightSample != lightSample) {
                                        mesh.light = LevelRenderer.getLightColor(this.level, mesh.lightPosition);
                                        mesh.lightSample = lightSample;
                                    }

                                    for (VisualDecal.Vertex p : mesh.vertices) {
                                        buffer.vertex((float)(p.x - eye.x), (float)(p.y - eye.y), (float)(p.z - eye.z))
                                            .uv(DecalBatch.textureU, DecalBatch.textureV)
                                            .color(p.red, p.green, p.blue, p.alpha * fade)
                                            .uv2(mesh.light)
                                            .endVertex();
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    public ParticleRenderType getRenderType() {
        return DecalBatch.TYPE;
    }

    private record Field(VisualDecal owner, DecalSurface surface, DecalSurface.GrainTransform grain) {
        Field(VisualDecal owner, DecalSurface surface, Vec3 grain) {
            this(owner, surface, surface.grainTransform(grain));
        }

        DecalGeometry.Point coordinates(Vec3 position, ImpactAppearance.Material material) {
            DecalGeometry.Point point = this.surface.unfolded(position);
            return material == ImpactAppearance.Material.WOOD && this.grain != null ? this.grain.apply(point) : point;
        }
    }

    private static final class Mesh {
        final DecalSurface surface;
        final List<VisualDecal.Vertex> vertices;
        final BlockPos lightPosition;
        int light;
        long lightSample = Long.MIN_VALUE;

        Mesh(DecalSurface surface, List<VisualDecal.Vertex> vertices) {
            this.surface = surface;
            this.vertices = vertices;
            this.lightPosition = surface.block.relative(surface.face);
        }
    }

    private record Vertex(double x, double y, double z, float red, float green, float blue, float alpha) {
    }
}
