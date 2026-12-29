package com.irondrone.client.particle;

import com.irondrone.client.Fires;
import com.irondrone.client.Wind;
import com.irondrone.registry.ModParticles;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class PixelParticle extends TextureSheetParticle {
    private static final double WIND = 25.0;
    private static final double[][] EDDIES = new double[][]{
        {-0.363, -0.0973, 0.9267, 0.8612, 0.3447, 0.3736, 26.0, 0.9, 0.22, 5.0385},
        {0.091, -0.9848, 0.1481, -0.8237, 0.0091, 0.567, 15.0, 0.75, 0.37, 4.9571},
        {-0.4507, 0.68, -0.5783, -0.551, -0.7216, -0.4191, 9.0, 0.55, 0.6, 4.4288},
        {-0.8617, 0.4875, -0.1411, -0.2831, -0.231, 0.9308, 5.5, 0.35, 0.95, 6.023}
    };
    private static final SpriteSet[] SETS = new SpriteSet[PixelParticle.Kind.values().length];
    public final PixelParticle.Kind kind;
    public final int variant;
    private final boolean flipped;
    public float size;
    public float grow;
    public float keep = 1.0F;
    public float gravity;
    public float rise;
    public float windTake;
    public boolean bright;
    public float phase;
    public int trail;
    public int sparkle;
    public boolean point;
    public float twinkle;
    public boolean cinder;
    public boolean tailed;
    public float kindle;
    public boolean glints;
    private static final float PIXEL = 0.0625F;
    public float spin;
    public float baseR = 1.0F;
    public float baseG = 1.0F;
    public float baseB = 1.0F;
    public float buoy;
    public float cool = 60.0F;
    public float flow;
    public float swell;
    public float paleR = -1.0F;
    public float paleG;
    public float paleB;
    public float paleTime = 160.0F;
    public float heat;
    public float heatTime = 9.0F;
    public float cools = 1.0F;
    public static final int SOFT = 4;
    private float turn;
    private float angle;
    private float glint;
    public float lit;
    private double litX;
    private double litY;
    private double litZ;
    private float litFull;
    public float thick = 1.0F;
    public float thin;
    public float tail = 0.6F;
    public double floor = Double.NaN;
    public float driftX;
    public float driftZ;
    public float driftHigh;
    public float fadeIn;
    private float showFrom;
    public boolean walls = true;
    private boolean lifelike;
    private float s0;
    private float g0;
    @Nullable
    private Vec3 exit;
    private int exitIn;
    private static final double EXIT_SPEED = 0.15;
    private static final double EXIT_PULL = 0.012;
    private static final MutableBlockPos AT = new MutableBlockPos();
    private boolean landed;
    private static double stirX;
    private static double stirY;
    private static double stirZ;
    private static final float GLINT = 5.2F;
    private static final int LIT_GRID = 4;
    private static final int LIT_GRID_FAR = 2;
    private static final float LIT_NEAR = 160.0F;
    private static final float[] LIT_R = new float[25];
    private static final float[] LIT_G = new float[LIT_R.length];
    private static final float[] LIT_B = new float[LIT_R.length];
    private static final int[] LIT_LIGHT = new int[LIT_R.length];
    private static final float[][] HOT = new float[][]{
        {0.3F, 0.04F, 0.01F}, {0.8F, 0.2F, 0.04F}, {1.0F, 0.52F, 0.12F}, {1.0F, 0.8F, 0.4F}, {1.0F, 0.96F, 0.82F}
    };

    PixelParticle(ClientLevel level, double x, double y, double z, PixelParticle.Kind kind, int variant) {
        super(level, x, y, z);
        this.kind = kind;
        this.variant = Mth.clamp(variant, 0, kind.variants - 1);
        this.flipped = this.random.nextBoolean();
        this.hasPhysics = kind == PixelParticle.Kind.SCRAP || kind == PixelParticle.Kind.EMBER || kind == PixelParticle.Kind.GLASS;
        this.gravity = 0.0F;
        this.friction = 1.0F;
        this.xd = this.yd = this.zd = 0.0;
        this.lifetime = 20;
        this.phase = this.random.nextFloat() * 9.0F;
        this.bright = kind == PixelParticle.Kind.FLASH
            || kind == PixelParticle.Kind.FIRE
            || kind == PixelParticle.Kind.SPARK
            || kind == PixelParticle.Kind.EMBER
            || kind == PixelParticle.Kind.GLOW;
        this.frame();
    }

    static void register(RegisterParticleProvidersEvent event) {
        set(event, (SimpleParticleType)ModParticles.PIXEL_FLASH.get(), PixelParticle.Kind.FLASH);
        set(event, (SimpleParticleType)ModParticles.PIXEL_FIRE.get(), PixelParticle.Kind.FIRE);
        set(event, (SimpleParticleType)ModParticles.PIXEL_SMOKE.get(), PixelParticle.Kind.SMOKE);
        set(event, (SimpleParticleType)ModParticles.PIXEL_SPARK.get(), PixelParticle.Kind.SPARK);
        set(event, (SimpleParticleType)ModParticles.PIXEL_EMBER.get(), PixelParticle.Kind.EMBER);
        set(event, (SimpleParticleType)ModParticles.PIXEL_SCRAP.get(), PixelParticle.Kind.SCRAP);
        set(event, (SimpleParticleType)ModParticles.PIXEL_GLOW.get(), PixelParticle.Kind.GLOW);
        set(event, (SimpleParticleType)ModParticles.PIXEL_GLASS.get(), PixelParticle.Kind.GLASS);
    }

    private static void set(RegisterParticleProvidersEvent event, SimpleParticleType type, PixelParticle.Kind kind) {
        event.registerSpriteSet(type, sprites -> {
            SETS[kind.ordinal()] = sprites;
            return (o, level, x, y, z, dx, dy, dz) -> {
                PixelParticle p = new PixelParticle(level, x, y, z, kind, level.random.nextInt(kind == PixelParticle.Kind.SMOKE ? 4 : kind.variants));
                p.xd = dx;
                p.yd = dy;
                p.zd = dz;
                p.size = 1.0F;
                return p;
            };
        });
    }

    @Nullable
    public static PixelParticle spawn(PixelParticle.Kind kind, int variant, double x, double y, double z, float size, int lifetime) {
        if (SETS[kind.ordinal()] == null) {
            return null;
        } else {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) {
                return null;
            } else {
                PixelParticle p = new PixelParticle(mc.level, x, y, z, kind, variant);
                p.size = size;
                p.lifetime = Math.max(1, lifetime);
                p.quadSize = size / 2.0F;
                p.frame();
                mc.particleEngine.add(p);
                return p;
            }
        }
    }

    public PixelParticle showFrom(float share) {
        this.showFrom = share;
        return this;
    }

    public PixelParticle velocity(double x, double y, double z) {
        this.xd = x;
        this.yd = y;
        this.zd = z;
        return this;
    }

    public PixelParticle collides() {
        this.hasPhysics = true;
        return this;
    }

    public PixelParticle tint(float r, float g, float b) {
        this.baseR = r;
        this.baseG = g;
        this.baseB = b;
        this.setColor(Math.min(1.0F, r), Math.min(1.0F, g), Math.min(1.0F, b));
        return this;
    }

    public PixelParticle lifelike() {
        this.lifelike = true;
        this.s0 = this.size;
        this.g0 = this.grow;
        if (this.paleR < 0.0F) {
            this.paleR = this.baseR;
            this.paleG = this.baseG;
            this.paleB = this.baseB;
        }

        this.alpha = this.thick;
        return this;
    }

    public PixelParticle pale(float r, float g, float b, float ticks) {
        this.paleR = r;
        this.paleG = g;
        this.paleB = b;
        this.paleTime = Math.max(1.0F, ticks);
        return this;
    }

    public PixelParticle see(float thick, float thin, float tail) {
        this.thick = thick;
        this.thin = thin;
        this.tail = tail;
        this.alpha = thick;
        return this;
    }

    public int age() {
        return this.age;
    }

    public Vec3 at() {
        return new Vec3(this.x, this.y, this.z);
    }

    public Vec3 at(float partial) {
        return new Vec3(Mth.lerp(partial, this.xo, this.x), Mth.lerp(partial, this.yo, this.y), Mth.lerp(partial, this.zo, this.z));
    }

    double ahead(Vec3 eye, Vector3f look, float partial) {
        return (Mth.lerp(partial, this.xo, this.x) - eye.x) * look.x
            + (Mth.lerp(partial, this.yo, this.y) - eye.y) * look.y
            + (Mth.lerp(partial, this.zo, this.z) - eye.z) * look.z;
    }

    private float seed() {
        return (this.phase / 9.0F + this.variant * 0.13F) % 1.0F;
    }

    public float halo(float partial) {
        float t = ((float)(this.level.getGameTime() % 24000L) + partial) / 20.0F;
        float s = this.seed();
        float life = Mth.clamp((this.age + partial) / this.lifetime, 0.0F, 1.0F);
        float pulse = 0.5F + 0.5F * Mth.sin(t * (4.0F + 4.0F * s) + s * 36.0F);
        return (0.65F + 0.35F * pulse) * Math.min(1.0F, (this.age + partial) / (this.kindle > 0.0F ? 0.8F : 3.0F)) * Math.min(1.0F, (1.0F - life) / 0.35F);
    }

    public float flare(float partial) {
        return this.kindle > 0.0F ? (float)Math.exp(-(this.age + partial) / 2.8F) : 0.0F;
    }

    public PixelParticle glitter(float turn) {
        this.turn = turn;
        this.angle = this.phase;
        return this;
    }

    private void shine(float life) {
        if (this.landed) {
            this.glint = Mth.sin(this.phase * 7.0F + this.age * 0.115F) > 0.985F ? 1.0F : 0.0F;
        } else {
            this.angle = this.angle + this.turn;
            this.glint = (float)Math.pow(Math.max(0.0F, Mth.cos(this.angle)), 14.0);
        }

        this.setColor(Mth.lerp(this.glint, 0.68F, 1.0F), Mth.lerp(this.glint, 0.77F, 1.0F), Mth.lerp(this.glint, 0.82F, 1.0F));
        this.quadSize = this.quadSize * Mth.clamp((1.0F - life) / 0.15F, 0.0F, 1.0F);
    }

    public float width() {
        return this.quadSize * 2.0F;
    }

    public void light(Vec3 c, float level, double reach) {
        this.litX = c.x;
        this.litY = c.y;
        this.litZ = c.z;
        double d = Math.max(
            0.0, Math.sqrt((this.x - c.x) * (this.x - c.x) + (this.y - c.y) * (this.y - c.y) + (this.z - c.z) * (this.z - c.z)) - 0.6 * this.quadSize
        );
        this.litFull = smooth(0.85F, 1.0F, level);
        this.lit = level * Mth.lerp(this.litFull, (float)Math.exp(-(d / reach) * (d / reach)), 1.0F);
    }

    public float life() {
        return (float)this.age / this.lifetime;
    }

    private void frame() {
        SpriteSet set = SETS[this.kind.ordinal()];
        if (set != null) {
            float life = Mth.clamp((float)this.age / this.lifetime, 0.0F, 0.999F);

            float k = switch (this.kind) {
                case SMOKE -> Math.max(0.0F, (life - 0.72F) / 0.28F);
                default -> life;
            };
            int f = Math.min(this.kind.frames - 1, (int)(k * this.kind.frames));
            int total = this.kind.variants * this.kind.frames;

            try {
                this.setSprite(total == 1 ? set.get(this.random) : set.get(this.variant * this.kind.frames + f, total - 1));
            } catch (ArithmeticException | IndexOutOfBoundsException var7) {
                this.remove();
            }
        }
    }

    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        this.oRoll = this.roll;
        if (this.age++ >= this.lifetime) {
            this.remove();
        } else {
            float life = (float)this.age / this.lifetime;
            if (this.lifelike) {
                this.drift(life);
                this.frame();
            } else {
                this.quadSize = (this.size + this.grow * Mth.sqrt(life)) / 2.0F;
                if (this.kind == PixelParticle.Kind.GLASS) {
                    this.shine(life);
                }

                if (this.kind == PixelParticle.Kind.GLOW) {
                    this.burn(life);
                }

                if (this.landed) {
                    this.frame();
                } else {
                    if (this.kind == PixelParticle.Kind.SMOKE) {
                        float t = this.age + this.phase * 20.0F;
                        this.xd = this.xd + Mth.sin(t * 0.065F + this.phase) * 0.0022F;
                        this.zd = this.zd + Mth.cos(t * 0.055F + this.phase * 1.3F) * 0.0022F;
                        this.yd = this.yd + Mth.sin(t * 0.04F + this.phase * 2.0F) * 3.0E-4F;
                    }

                    this.xd = this.xd + Wind.x * this.windTake;
                    this.zd = this.zd + Wind.z * this.windTake;
                    this.yd = this.yd + (this.rise - this.gravity);
                    this.xd = this.xd * this.keep;
                    this.yd = this.yd * this.keep;
                    this.zd = this.zd * this.keep;
                    if (this.cinder && this.flow > 0.0F) {
                        this.stir(this.flow / 40.0);
                        this.move(this.xd + stirX, this.yd + stirY, this.zd + stirZ);
                    } else {
                        this.move(this.xd, this.yd, this.zd);
                    }

                    this.roll = this.roll + this.spin;
                    if (this.hasPhysics && this.onGround) {
                        if (this.kind == PixelParticle.Kind.SPARK) {
                            this.remove();
                            return;
                        }

                        this.landed = true;
                        this.trail = 0;
                        this.spin = 0.0F;
                        this.xd = this.yd = this.zd = 0.0;
                    }

                    if (this.sparkle > 0 && this.age < this.sparkle) {
                        PixelParticle s = spawn(
                            PixelParticle.Kind.EMBER, 0, this.x, this.y, this.z, 0.1F + this.random.nextFloat() * 0.05F, 6 + this.random.nextInt(6)
                        );
                        if (s != null) {
                            s.velocity(
                                this.xd * 0.08 + this.random.nextGaussian() * 0.02,
                                this.yd * 0.08 + this.random.nextGaussian() * 0.02,
                                this.zd * 0.08 + this.random.nextGaussian() * 0.02
                            );
                            s.keep = 0.905F;
                            s.gravity = 0.0075F;
                            s.point = s.cinder = true;
                            s.kindle = 2.0F;
                            s.size = 0.1875F;
                        }
                    }

                    if (this.trail > 0 && this.age < this.trail) {
                        PixelParticle s = spawn(
                            PixelParticle.Kind.SMOKE,
                            this.random.nextInt(4),
                            this.x,
                            this.y,
                            this.z,
                            0.6F + this.random.nextFloat() * 0.25F,
                            30 + this.random.nextInt(12)
                        );
                        if (s != null) {
                            float g = 0.2F + this.random.nextFloat() * 0.08F;
                            s.tint(g, g, g);
                            s.grow = 1.6F;
                            s.yd = 0.025;
                            s.keep = 0.95F;
                            s.buoy = 0.002F;
                            s.cool = 30.0F;
                            s.flow = 0.6F;
                            s.swell = 25.0F;
                            s.windTake = 1.0F;
                            s.pale(0.38F, 0.38F, 0.38F, 60.0F).see(0.85F, 0.5F, 0.5F).lifelike();
                        }
                    }

                    this.frame();
                }
            }
        }
    }

    private void burn(float life) {
        float h = Mth.clamp(life * this.cools, 0.0F, 1.0F);
        float r;
        float g;
        float b;
        if (h < 0.18F) {
            float u = h / 0.18F;
            r = 1.0F;
            g = Mth.lerp(u, 1.0F, 0.86F);
            b = Mth.lerp(u, 1.0F, 0.55F);
        } else if (h < 0.45F) {
            float u = (h - 0.18F) / 0.27F;
            r = 1.0F;
            g = Mth.lerp(u, 0.86F, 0.58F);
            b = Mth.lerp(u, 0.55F, 0.26F);
        } else if (h < 0.75F) {
            float u = (h - 0.45F) / 0.3F;
            r = Mth.lerp(u, 1.0F, 0.62F);
            g = Mth.lerp(u, 0.58F, 0.27F);
            b = Mth.lerp(u, 0.26F, 0.12F);
        } else {
            float u = (h - 0.75F) / 0.25F;
            r = Mth.lerp(u, 0.62F, 0.3F);
            g = Mth.lerp(u, 0.27F, 0.12F);
            b = Mth.lerp(u, 0.12F, 0.06F);
        }

        this.setColor(Math.min(1.0F, r * this.baseR), Math.min(1.0F, g * this.baseG), Math.min(1.0F, b * this.baseB));
        float fade = Mth.clamp((life - 0.45F) / 0.55F, 0.0F, 1.0F);
        this.alpha = 0.95F * (1.0F - fade * fade * (3.0F - 2.0F * fade));
    }

    private void stir(double k) {
        stirZ = 0.0;
        stirY = 0.0;
        stirX = 0.0;
        double t = ((float)this.level.getGameTime() + this.phase * 7.0F) / 20.0;

        for (double[] e : EDDIES) {
            double s = k * e[7] * Math.sin((e[0] * this.x + e[1] * this.y + e[2] * this.z) * Math.PI * 2.0 / e[6] + e[8] * t + e[9]);
            stirX = stirX + e[3] * s;
            stirY = stirY + e[4] * s;
            stirZ = stirZ + e[5] * s;
        }
    }

    private void drift(float life) {
        this.xd = this.xd * this.keep;
        this.yd = this.yd * this.keep;
        this.zd = this.zd * this.keep;
        this.yd = this.yd + (this.buoy * Math.exp(-this.age / this.cool) - this.gravity);
        if (this.walls && this.y < this.level.getHeight(Types.MOTION_BLOCKING, Mth.floor(this.x), Mth.floor(this.z))) {
            if (--this.exitIn <= 0) {
                this.exitIn = 5;
                this.exit = SmokeExits.toward(this.level, this.x, this.y, this.z, this.exit);
            }

            if (this.exit != null) {
                double ex = this.exit.x - this.x;
                double ey = this.exit.y - this.y;
                double ez = this.exit.z - this.z;
                double d = Math.sqrt(ex * ex + ey * ey + ez * ez);
                if (d > 0.2) {
                    ex /= d;
                    ey /= d;
                    ez /= d;
                    double along = this.xd * ex + this.yd * ey + this.zd * ez;
                    if (along < 0.15) {
                        double push = Math.min(0.012, 0.15 - along);
                        this.xd += ex * push;
                        this.yd += ey * push;
                        this.zd += ez * push;
                    }
                }
            }
        } else {
            this.exit = null;
        }

        double high = Double.isNaN(this.floor) ? 1.0 : Mth.clamp((this.y - this.floor) / 12.0, 0.0, 1.0);
        double wind = 25.0 * this.windTake * (0.35 + 0.65 * high);
        double fx = 0.0;
        double fy = 0.0;
        double fz = 0.0;
        if (this.flow > 0.0F) {
            this.stir(this.flow / 40.0);
            fx = stirX;
            fy = stirY;
            fz = stirZ;
        }

        double mx = this.xd + Wind.x * wind + fx;
        double my = this.yd + fy;
        double mz = this.zd + Wind.z * wind + fz;
        if (this.driftHigh > 0.0F) {
            double up = Math.pow(Mth.clamp((Double.isNaN(this.floor) ? this.driftHigh : this.y - this.floor) / this.driftHigh, 0.0, 1.0), 0.7);
            mx += this.driftX * up;
            mz += this.driftZ * up;
        }

        if (this.walls && this.nearBlocks(mx, my, mz) && !this.solid(this.x, this.y, this.z)) {
            if (this.solid(this.x + mx, this.y, this.z)) {
                mx = 0.0;
                this.xd = 0.0;
            }

            if (this.solid(this.x + mx, this.y + my, this.z)) {
                my = 0.0;
                this.yd = 0.0;
            }

            if (this.solid(this.x + mx, this.y + my, this.z + mz)) {
                mz = 0.0;
                this.zd = 0.0;
            }
        }

        this.move(mx, my, mz);
        float now = this.s0 + this.g0 * (1.0F - (float)Math.exp(-this.age / Math.max(1.0F, this.swell))) * 0.85F + this.g0 * 0.15F * life;
        this.quadSize = now / 2.0F;
        if (!Double.isNaN(this.floor)) {
            double low = this.floor + now * 0.3;
            if (this.y < low && (!this.walls || !this.solid(this.x, low, this.z))) {
                this.setPos(this.x, low, this.z);
                if (this.yd < 0.0) {
                    this.yd = 0.0;
                }
            }
        }

        float f = 1.0F - (float)Math.exp(-this.age / this.paleTime);
        float g = this.heat * (float)Math.exp(-this.age / this.heatTime);
        float r = Mth.lerp(f, this.baseR, this.paleR);
        float gr = Mth.lerp(f, this.baseG, this.paleG);
        float b = Mth.lerp(f, this.baseB, this.paleB);
        this.setColor(Mth.clamp(Mth.lerp(g, r, 1.0F), 0.0F, 1.0F), Mth.clamp(Mth.lerp(g, gr, 0.56F), 0.0F, 1.0F), Mth.clamp(Mth.lerp(g, b, 0.3F), 0.0F, 1.0F));
        float fade = Mth.clamp((life - this.tail) / (1.0F - this.tail), 0.0F, 1.0F);
        this.alpha = this.thick
            * (float)Math.pow(this.s0 / Math.max(now, 0.001F), this.thin)
            * (1.0F - fade * fade * (3.0F - 2.0F * fade))
            * (this.fadeIn > 0.0F ? Math.min(1.0F, this.age / this.fadeIn) : 1.0F);
    }

    private boolean nearBlocks(double mx, double my, double mz) {
        double low = this.y + Math.min(0.0, my) - 0.5;
        Types top = Types.MOTION_BLOCKING;
        return low < this.level.getHeight(top, Mth.floor(this.x), Mth.floor(this.z))
            || low < this.level.getHeight(top, Mth.floor(this.x + mx), Mth.floor(this.z + mz));
    }

    private boolean solid(double px, double py, double pz) {
        AT.set(px, py, pz);
        return this.level.getBlockState(AT).blocksMotion();
    }

    private boolean fiery() {
        return (
                this.kind == PixelParticle.Kind.FIRE
                    || this.kind == PixelParticle.Kind.GLOW
                    || this.kind == PixelParticle.Kind.FLASH
                    || this.kind == PixelParticle.Kind.EMBER
                    || this.kind == PixelParticle.Kind.SPARK
            )
            && Fires.ready();
    }

    private void burnRender(VertexConsumer buffer, Camera camera, float partialTicks) {
        Vec3 cam = camera.getPosition();
        double px = Mth.lerp(partialTicks, this.xo, this.x) - cam.x;
        double py = Mth.lerp(partialTicks, this.yo, this.y) - cam.y;
        double pz = Mth.lerp(partialTicks, this.zo, this.z) - cam.z;
        float t = this.age + partialTicks;
        float life = Mth.clamp(t / Math.max(1, this.lifetime), 0.0F, 1.0F);
        float half = (this.size + this.grow * Mth.sqrt(life)) / 2.0F;
        VertexConsumer out = FireParticles.out(buffer);
        float seed = this.seed();
        Vec3 c = new Vec3(px, py, pz);
        Vec3 left = new Vec3(camera.getLeftVector());
        Vec3 up = new Vec3(camera.getUpVector());
        switch (this.kind) {
            case FLASH: {
                float amount = Math.min(1.0F, (t + 0.3F) / 0.9F) * (1.0F - life * life);
                Fires.draw(out, null, c, left.scale(half), up.scale(half), 2, seed, life, amount, 0.0F);
                break;
            }
            case FIRE: {
                float amount = 1.0F - smooth(0.7F, 1.0F, life);
                Fires.draw(out, null, c, left.scale(half * 1.1), up.scale(half * 1.1), 0, seed, life * 0.95F, amount, 0.55F);
                break;
            }
            case GLOW: {
                float amount = 1.0F - smooth(0.45F, 1.0F, life);
                Fires.draw(out, null, c, left.scale(half * 1.1), up.scale(half * 1.1), 0, seed, Mth.clamp(life * this.cools, 0.0F, 1.0F) * 0.9F, amount, 0.35F);
                break;
            }
            default:
                if (this.cinder) {
                    this.cinderRender(out, c, left, up, seed, life, t);
                    return;
                }

                boolean still = this.landed || this.point;
                FireParticles.ember(
                    out,
                    camera,
                    px,
                    py,
                    pz,
                    still ? 0.0 : this.xd,
                    still ? 0.0 : this.yd,
                    still ? 0.0 : this.zd,
                    Math.max(0.05F, half * (this.kind == PixelParticle.Kind.SPARK ? 0.9F : 1.3F)),
                    seed,
                    Mth.clamp(life * this.cools, 0.0F, 1.0F) * (this.kind == PixelParticle.Kind.SPARK ? 0.8F : 0.7F),
                    (1.0F - smooth(0.8F, 1.0F, life)) * this.glint(t)
                );
        }
    }

    private void cinderRender(VertexConsumer out, Vec3 c, Vec3 left, Vec3 up, float seed, float life, float t) {
        int n = Math.round(this.size * 16.0F);
        float hot = 0.0F;
        if (this.kindle > 0.0F) {
            hot = (float)Math.exp(-t / this.kindle);
            n = t < 3.0F ? Math.min(n, 1 + 2 * (int)t) : (n > 3 && t < 3.0F + 0.9F * this.kindle ? n + 2 : n);
        }

        float soot = 1.0F - 0.45F * hot;
        double half = n * 0.0625F / 2.0F;
        boolean near = c.length() * 0.003 < 0.125;
        Vec3 way = new Vec3(this.x - this.xo, this.y - this.yo, this.z - this.zo);
        double speed;
        if (this.tailed && !this.landed && near && (speed = way.length()) > 0.025) {
            int wide = n;
            double back = half;
            double most = half + Math.min(speed * (1.0 + 1.2 * hot), this.kindle > 0.0F ? 0.7 * speed * t : speed);
            int i = 1;

            for (int pieces = 6 + Math.round(8.0F * hot); i <= pieces; i++) {
                if (i % 2 == 1 || wide > 3) {
                    wide = Math.max(1, wide - 2);
                }

                back += 0.8 * wide * 0.0625;
                if (back > most) {
                    break;
                }

                double w = wide * 0.0625F / 2.0F;
                Fires.draw(
                    out,
                    null,
                    c.subtract(way.scale(back / speed)).scale(1.003),
                    left.scale(w),
                    up.scale(w),
                    3,
                    seed,
                    Math.min(1.0F, 0.2F + 0.13F * i * (1.0F - 0.6F * hot) + 0.4F * life),
                    1.0F,
                    soot
                );
            }
        }

        if (this.glints && near && t < 5.2F) {
            int ray = Math.round((0.45F * Math.round(this.size * 16.0F) + 1.0F) * Mth.sin((float) Math.PI * t / 5.2F));
            if (ray > 0) {
                double reach = (n + 2 * ray) * 0.0625F / 2.0F;
                Vec3 at = c.scale(1.001);
                Fires.draw(out, null, at, left.scale(reach), up.scale(0.03125), 3, seed, life, 1.0F, 1.0F - 0.27F * hot);
                Fires.draw(out, null, at, left.scale(0.03125), up.scale(reach), 3, seed, life, 1.0F, 1.0F - 0.27F * hot);
            }
        }

        Fires.draw(out, null, c, left.scale(half), up.scale(half), 3, seed, life, 1.0F - smooth(0.92F, 1.0F, life), soot);
    }

    private float glint(float t) {
        if (this.twinkle <= 0.0F) {
            return 1.0F;
        } else {
            float n = Mth.frac(Mth.sin((int)t * 12.9898F + this.phase * 78.233F) * 43758.547F);
            float g = n < 0.3F ? 0.1F : 0.55F + 0.45F * n;
            return Mth.lerp(this.twinkle, 1.0F, g);
        }
    }

    private static float smooth(float from, float to, float x) {
        float k = Mth.clamp((x - from) / (to - from), 0.0F, 1.0F);
        return k * k * (3.0F - 2.0F * k);
    }

    public void render(VertexConsumer buffer, Camera camera, float partialTicks) {
        if (this.age != 0 || !(partialTicks < this.showFrom)) {
            if (this.fiery()) {
                this.burnRender(buffer, camera, partialTicks);
            } else if (this.kind == PixelParticle.Kind.SMOKE && this.lit > 0.003F) {
                this.litRender(buffer, camera, partialTicks);
            } else if (this.kind == PixelParticle.Kind.SPARK && !this.point) {
                Vec3 cam = camera.getPosition();
                float px = (float)(Mth.lerp(partialTicks, this.xo, this.x) - cam.x);
                float py = (float)(Mth.lerp(partialTicks, this.yo, this.y) - cam.y);
                float pz = (float)(Mth.lerp(partialTicks, this.zo, this.z) - cam.z);
                Vector3f dir = new Vector3f((float)this.xd, (float)this.yd, (float)this.zd);
                float speed = dir.length();
                if (!(speed < 1.0E-4F)) {
                    dir.div(speed);
                    float length = Math.min(2.2F, speed * 1.0F + 0.15F);
                    Vector3f side = new Vector3f(dir).cross(px, py, pz);
                    if (!(side.lengthSquared() < 1.0E-8F)) {
                        side.normalize().mul(this.size * 0.5F);
                        float tx = px - dir.x * length;
                        float ty = py - dir.y * length;
                        float tz = pz - dir.z * length;
                        float u0 = this.getU0();
                        float u1 = this.getU1();
                        float v0 = this.getV0();
                        float v1 = this.getV1();
                        int light = this.getLightColor(partialTicks);
                        this.vertex(buffer, tx - side.x, ty - side.y, tz - side.z, u0, v1, light);
                        this.vertex(buffer, px - side.x, py - side.y, pz - side.z, u1, v1, light);
                        this.vertex(buffer, px + side.x, py + side.y, pz + side.z, u1, v0, light);
                        this.vertex(buffer, tx + side.x, ty + side.y, tz + side.z, u0, v0, light);
                    }
                }
            } else {
                super.render(buffer, camera, partialTicks);
            }
        }
    }

    private void vertex(VertexConsumer buffer, float x, float y, float z, float u, float v, int light) {
        buffer.addVertex(x, y, z).setUv(u, v).setColor(this.rCol, this.gCol, this.bCol, this.alpha).setLight(light);
    }

    public static float hot(float heat, int channel) {
        float s = Mth.clamp(heat, 0.0F, 1.0F) * 4.0F;
        int i = Math.min(3, (int)s);
        return Mth.lerp(s - i, HOT[i][channel], HOT[i + 1][channel]);
    }

    private void litRender(VertexConsumer buffer, Camera camera, float partialTicks) {
        Vec3 cam = camera.getPosition();
        float px = (float)(Mth.lerp(partialTicks, this.xo, this.x) - cam.x);
        float py = (float)(Mth.lerp(partialTicks, this.yo, this.y) - cam.y);
        float pz = (float)(Mth.lerp(partialTicks, this.zo, this.z) - cam.z);
        Quaternionf rot = new Quaternionf(camera.rotation());
        if (this.roll != 0.0F) {
            rot.rotateZ(Mth.lerp(partialTicks, this.oRoll, this.roll));
        }

        Vector3f right = new Vector3f(1.0F, 0.0F, 0.0F).rotate(rot);
        Vector3f up = new Vector3f(0.0F, 1.0F, 0.0F).rotate(rot);
        float half = this.getQuadSize(partialTicks);
        float lx = (float)(this.litX - cam.x) - px;
        float ly = (float)(this.litY - cam.y) - py;
        float lz = (float)(this.litZ - cam.z) - pz;
        float ld = (float)Math.sqrt(lx * lx + ly * ly + lz * lz);
        float wr = ld > 0.001F ? (lx * right.x + ly * right.y + lz * right.z) / ld : 0.0F;
        float wu = ld > 0.001F ? (lx * up.x + ly * up.y + lz * up.z) / ld : 0.0F;
        int n = px * px + py * py + pz * pz > 25600.0F ? 2 : 4;
        int side = n + 1;
        int world = this.getLightColor(partialTicks);

        for (int i = 0; i <= n; i++) {
            float a = -1.0F + 2.0F * i / n;

            for (int j = 0; j <= n; j++) {
                float b = -1.0F + 2.0F * j / n;
                float heat = this.lit * Mth.lerp(this.litFull, Mth.clamp(0.62F + 0.48F * (a * wr + b * wu), 0.15F, 1.2F), 1.0F);
                float m = Mth.clamp(heat * 2.2F, 0.0F, 1.0F);
                float glow = (0.9F + 0.5F * heat) * m;
                int at = i * side + j;
                LIT_R[at] = Math.min(1.0F, this.rCol * (1.0F - m) + hot(heat, 0) * glow);
                LIT_G[at] = Math.min(1.0F, this.gCol * (1.0F - m) + hot(heat, 1) * glow);
                LIT_B[at] = Math.min(1.0F, this.bCol * (1.0F - m) + hot(heat, 2) * glow);
                LIT_LIGHT[at] = m > 0.02F ? world & -65536 | Math.max(world & 65535, Math.round(240.0F * m)) : world;
            }
        }

        float u0 = this.getU0();
        float u1 = this.getU1();
        float v0 = this.getV0();
        float v1 = this.getV1();

        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                this.corner(buffer, px, py, pz, right, up, half, n, i + 1, j, u0, u1, v0, v1);
                this.corner(buffer, px, py, pz, right, up, half, n, i + 1, j + 1, u0, u1, v0, v1);
                this.corner(buffer, px, py, pz, right, up, half, n, i, j + 1, u0, u1, v0, v1);
                this.corner(buffer, px, py, pz, right, up, half, n, i, j, u0, u1, v0, v1);
            }
        }
    }

    private void corner(
        VertexConsumer buffer,
        float px,
        float py,
        float pz,
        Vector3f right,
        Vector3f up,
        float half,
        int n,
        int i,
        int j,
        float u0,
        float u1,
        float v0,
        float v1
    ) {
        float a = -1.0F + 2.0F * i / n;
        float b = -1.0F + 2.0F * j / n;
        int at = i * (n + 1) + j;
        buffer.addVertex(px + (right.x * a + up.x * b) * half, py + (right.y * a + up.y * b) * half, pz + (right.z * a + up.z * b) * half)
            .setUv(Mth.lerp((a + 1.0F) / 2.0F, u0, u1), Mth.lerp((b + 1.0F) / 2.0F, v1, v0))
            .setColor(LIT_R[at], LIT_G[at], LIT_B[at], this.alpha)
            .setLight(LIT_LIGHT[at]);
    }

    protected float getU0() {
        return this.flipped && this.kind != PixelParticle.Kind.SPARK ? super.getU1() : super.getU0();
    }

    protected float getU1() {
        return this.flipped && this.kind != PixelParticle.Kind.SPARK ? super.getU0() : super.getU1();
    }

    public AABB getRenderBoundingBox(float partialTicks) {
        return this.getBoundingBox().inflate(Math.max(1.0, this.quadSize * 1.5 + (this.kind == PixelParticle.Kind.SPARK ? 2.4 : 0.0)));
    }

    public int getLightColor(float partialTick) {
        if (this.kind == PixelParticle.Kind.GLASS && this.glint > 0.3F) {
            return 15728880;
        } else if (this.bright) {
            return 15728880;
        } else {
            int light = super.getLightColor(partialTick);
            if (this.kind == PixelParticle.Kind.SMOKE && this.heat > 0.0F) {
                float g = this.heat * (float)Math.exp(-this.age / this.heatTime);
                if (g > 0.03F) {
                    light = light & -65536 | Math.max(light & 65535, Math.min(240, Math.round(432.0F * g)));
                }
            }

            return light;
        }
    }

    public ParticleRenderType getRenderType() {
        if (this.fiery()) {
            return FireParticles.FIRE;
        } else {
            return this.kind != PixelParticle.Kind.SMOKE && this.kind != PixelParticle.Kind.GLOW
                ? ParticleRenderType.PARTICLE_SHEET_OPAQUE
                : ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
        }
    }

    public static enum Kind {
        FLASH(1, 4),
        FIRE(4, 16),
        SMOKE(8, 8),
        SPARK(1, 1),
        EMBER(1, 1),
        SCRAP(4, 1),
        GLOW(4, 1),
        GLASS(1, 1);

        final int variants;
        final int frames;

        private Kind(int variants, int frames) {
            this.variants = variants;
            this.frames = frames;
        }
    }
}
