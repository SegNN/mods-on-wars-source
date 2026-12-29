package dev.fieldlens;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.Random;

public final class WetLensModel {
    public static final int LIMIT = 96;
    public static final int GRID_X = 16;
    public static final int GRID_Y = 8;
    public static final int SLOTS = 16;
    public static final int BYTES = 14880;
    private final ArrayList<WetLensModel.Drop> drops = new ArrayList<>();
    private final FilmGrid surface = new FilmGrid();
    private final ArrayList<WetLensModel.Drop> residueSeeds = new ArrayList<>();
    public final RainResidue runoff = new RainResidue();
    private double fog;
    private double condensationStrength = 1.0;
    private boolean dropletsEnabled = true;
    public int residualBorn;
    private int separationCursor;
    private int exitSeeds;
    private double exitDelay;
    private double incoming;
    private double evaporated;
    private double drained;
    private double separationClock;
    private double pending;
    public int rainHits;
    private final Random random;
    private final double[] velocity = new double[2];
    private final int[] bins = new int[2048];
    private final int[] binCounts = new int[128];
    private final int[] collisionHeads = new int[128];
    private final int[] collisionNext = new int[96];
    private boolean initialized;
    private boolean under;
    private double immersion;
    private double cooldown;
    private double rainClock;
    private double film;
    private double time;
    private double filmSeed;
    private double filmRoll;
    private double splashCooldown;
    private double drySpell;
    public int spawned;
    public int merged;
    public int splashed;

    public double fog() {
        return Math.min(0.8, this.fog * this.condensationStrength);
    }

    public void effects(boolean drops, double strength) {
        if (this.dropletsEnabled && !drops) {
            this.drained = this.drained + this.waterVolume();
            this.drops.clear();
            this.surface.clear();
            this.runoff.clear();
            this.film = 0.0;
            this.exitSeeds = 0;
            this.exitDelay = 0.0;
        }

        this.dropletsEnabled = drops;
        this.condensationStrength = Double.isFinite(strength) ? Math.max(0.0, Math.min(5.0, strength)) : 1.0;
    }

    public double waterVolume() {
        double total = this.surface.volume();

        for (WetLensModel.Drop d : this.drops) {
            total += DropPhysics.mass(d.r);
        }

        return total;
    }

    public double balanceError() {
        return this.incoming - this.evaporated - this.drained - this.waterVolume();
    }

    public WetLensModel(long seed) {
        this.random = new Random(seed);
    }

    public void reset() {
        this.exitSeeds = 0;
        this.exitDelay = 0.0;
        this.runoff.clear();
        this.fog = 0.0;
        this.drops.clear();
        this.residueSeeds.clear();
        this.residualBorn = 0;
        this.surface.clear();
        this.incoming = this.evaporated = this.drained = this.separationClock = this.pending = 0.0;
        this.separationCursor = 0;
        this.rainHits = 0;
        this.initialized = this.under = false;
        this.immersion = this.cooldown = this.rainClock = this.film = this.time = this.splashCooldown = this.drySpell = 0.0;
        this.spawned = this.merged = this.splashed = 0;
    }

    public int count() {
        return this.drops.size();
    }

    public double film() {
        return this.film;
    }

    public WetLensModel.DropView drop(int i) {
        WetLensModel.Drop d = this.drops.get(i);
        return new WetLensModel.DropView(d.x, d.y, d.r, this.opacity(d));
    }

    public boolean visible() {
        return !this.drops.isEmpty() || this.film > 0.002 || this.runoff.cells() > 0 || this.fog() > 0.001;
    }

    public void update(WetLensModel.Input in, double dt) {
        if (Double.isFinite(dt) && !(dt <= 0.0)) {
            this.pending = this.pending + Math.min(dt, 0.1);
            int steps = (int)Math.min(6.0, Math.floor(this.pending * 60.0 + 1.0E-9));
            if (steps != 0) {
                double h = 0.016666666666666666;
                this.pending = Math.max(0.0, this.pending - steps * h);

                for (int step = 0; step < steps; step++) {
                    this.updateStep(in, h);
                }
            }
        }
    }

    private void updateStep(WetLensModel.Input in, double dt) {
        if (!this.initialized) {
            this.under = in.submerged;
            this.initialized = true;
        }

        this.runoff.update(dt, in.drying);
        this.fog = this.fog * Math.exp(-dt / 5.5);
        this.time += dt;
        this.cooldown = Math.max(0.0, this.cooldown - dt);
        this.splashCooldown = Math.max(0.0, this.splashCooldown - dt);
        if (in.submerged) {
            this.drySpell = 0.0;
            this.fog = 0.0;
            this.runoff.clear();
            this.immersion += dt;
            if (!this.under || !this.drops.isEmpty() || this.surface.volume() > 0.0) {
                this.drained = this.drained + this.waterVolume();
                this.drops.clear();
                this.surface.clear();
            }

            this.under = true;
            this.film = 0.0;
            this.rainClock = 0.0;
            this.exitSeeds = 0;
            this.exitDelay = 0.0;
        } else {
            if (this.under) {
                this.drySpell = 0.0;
                if (this.immersion >= 0.06) {
                    this.fog = 0.12;
                }

                if (this.dropletsEnabled && this.immersion >= 0.06) {
                    this.drained = this.drained + this.surface.volume();
                    this.surface.coat(this.random);
                    this.incoming += 0.0032;
                    this.exitSeeds = 48 + this.random.nextInt(17);
                    this.exitDelay = 0.1;
                    this.film = this.surface.coverage();
                    this.filmSeed = this.random.nextDouble() * 100.0;
                }

                this.under = false;
                this.immersion = 0.0;
            }

            this.exitDelay = Math.max(0.0, this.exitDelay - dt);
            if (this.exitSeeds > 0 && this.exitDelay == 0.0) {
                int batch = Math.min(3, this.exitSeeds);
                this.exitSeeds -= batch;

                for (int i = 0; i < batch; i++) {
                    this.spawn(true, Compat.clamp(in.aspect, 0.4, 5.0));
                }
            }

            int previousHits = this.rainHits;
            double rain = this.dropletsEnabled ? Compat.clamp(in.rain, 0.0, 1.0) : 0.0;
            if (rain > 0.0) {
                for (this.rainClock = this.rainClock + dt * rain * 40.0 * DropPhysics.rainExposure(in.pitch); this.rainClock >= 1.0; this.rainClock--) {
                    this.spawn(false, Compat.clamp(in.aspect, 0.4, 5.0));
                }
            } else {
                this.rainClock = 0.0;
            }

            this.drySpell = this.rainHits > previousHits ? 0.0 : this.drySpell + dt;
            double stage = Compat.clamp((this.drySpell - 12.0) / 20.0, 0.0, 1.0);
            double drying = in.drying * (1.0 + 5.0 * stage * stage * (3.0 - 2.0 * stage));
            if (this.drops.isEmpty() && this.surface.volume() == 0.0) {
                this.film = 0.0;
            } else {
                this.filmRoll = Math.toRadians(in.roll);
                double pitch = Math.toRadians(in.pitch);
                double flow = 0.42 * (1.0 + 0.4 * Compat.clamp(in.shake, 0.0, 1.0)) * Math.cos(pitch);
                this.surface.update(dt, -Math.sin(this.filmRoll) * flow, -Math.cos(this.filmRoll) * flow, drying, in.aspect);
                this.evaporated = this.evaporated + this.surface.evaporated;
                this.drained = this.drained + this.surface.drained;
                if (this.exitDelay == 0.0) {
                    this.separateFilm(dt * 32.0, in.aspect);
                }

                this.film = this.surface.coverage();
                this.residueSeeds.clear();
                int steps = 1;
                double aspect = Compat.clamp(in.aspect, 0.4, 5.0);

                for (int step = 0; step < steps; step++) {
                    double h = dt / steps;
                    double shake = Compat.clamp(in.shake, 0.0, 1.0);
                    double gravity = Math.cos(pitch);
                    double fx = -Math.sin(this.filmRoll) * gravity - Compat.clamp(in.turnRate, -240.0, 240.0) * 0.002;
                    double fy = -Math.cos(this.filmRoll) * gravity * (1.0 + shake * 2.0);
                    double shapeFollow = -Math.expm1(-h * 16.0);
                    double impactDecay = Math.exp(-h * 14.0);
                    double trailFollow = 1.0 - Math.exp(-h * 5.0);

                    for (WetLensModel.Drop d : this.drops) {
                        d.oldX = d.x;
                        d.oldY = d.y;
                        d.oldR = d.r;
                        d.oldStretch = d.stretch;
                        d.impact *= impactDecay;
                        d.age += h;
                        if (this.time >= d.nextPin) {
                            double salt = Math.floor(this.time * 7.0) + d.seed;
                            d.nextPin = this.time + 0.18 + 0.44 * stable(salt + 11.0);
                            d.targetPin = 0.65 + 0.85 * stable(salt + 3.0);
                            d.wandering = (stable(salt + 7.0) - 0.5) * 0.12;
                        }

                        d.pin = d.pin + (d.targetPin - d.pin) * -Math.expm1(-h * 12.0);
                        double pinning = (1.0 + 0.18 * Math.sin(d.x * 74.0 + d.seed) * Math.sin(d.y * 47.0 + d.seed * 0.7)) * d.pin;
                        double wet = Math.max(this.surface.wetness(d.x, d.y), this.runoff.wetness(d.x, d.y));
                        double grip = (1.0 + 0.2 * d.contour) * pinning * (1.0 - 0.55 * wet);
                        double side = Math.hypot(d.vx * aspect, d.vy) * d.wandering;
                        DropPhysics.velocity(d.vx * aspect, d.vy, d.r, fx + side, fy, grip, shake, h, this.velocity);
                        d.vx = this.velocity[0] / aspect;
                        d.vy = this.velocity[1];
                        double beadSpeed = Math.hypot(d.vx * aspect, d.vy);
                        d.stretch = d.stretch + (1.0 + Math.min(0.65, beadSpeed * 5.0) - d.stretch) * shapeFollow;
                        double distance = beadSpeed * h;
                        d.trailTravel += distance;
                        double residue = DropPhysics.mass(d.r) * -Math.expm1(-distance * 1.4);
                        if (residue > 0.0) {
                            this.surface.deposit(d.x, d.y, residue * 0.5);
                            this.surface.deposit(d.x - d.vx * h * 0.5, d.y - d.vy * h * 0.5, residue * 0.5);
                            d.r = Math.cbrt(Math.max(0.0, DropPhysics.mass(d.r) - residue));
                        }

                        double pickup = this.surface
                            .take(this.surface.cell(d.x, d.y), this.surface.available(this.surface.cell(d.x, d.y)) * -Math.expm1(-distance * 9.0));
                        double oldMass = DropPhysics.mass(d.r);
                        d.vx = DropPhysics.velocityAfterPickup(d.vx, oldMass, pickup);
                        d.vy = DropPhysics.velocityAfterPickup(d.vy, oldMass, pickup);
                        d.r = Math.cbrt(oldMass + pickup);
                        double deposited = DropPhysics.mass(d.r) * (1.0 - Math.exp(-distance * 0.6));
                        this.surface.deposit(d.x, d.y, deposited);
                        d.r = Math.cbrt(Math.max(0.0, DropPhysics.mass(d.r) - deposited));
                        d.x = d.x + d.vx * h;
                        d.y = d.y + d.vy * h;
                        this.runoff.stroke(d.oldX, d.oldY, d.x, d.y, d.r, aspect, d.seed, residue + deposited);
                        if (d.r > 0.018) {
                            double excess = DropPhysics.mass(d.r) - DropPhysics.mass(0.018);
                            this.surface.deposit(d.x, d.y, excess);
                            d.r = 0.018;
                        }

                        d.tailX = d.tailX + (d.midX - d.tailX) * trailFollow;
                        d.tailY = d.tailY + (d.midY - d.tailY) * trailFollow;
                        d.midX = d.midX + (d.x - d.midX) * trailFollow;
                        d.midY = d.midY + (d.y - d.midY) * trailFollow;
                        double tx = (d.x - d.tailX) * aspect;
                        double ty = d.y - d.tailY;
                        double seedRadius = 0.0018 + 0.0012 * stable(d.seed + Math.floor(this.time * 3.0));
                        double clearance = (d.r + seedRadius) * 1.4;
                        if (d.trailTravel > 0.04 && tx * tx + ty * ty > clearance * clearance && this.drops.size() + this.residueSeeds.size() < 96) {
                            double taken = this.surface.take(this.surface.cell(d.tailX, d.tailY), DropPhysics.mass(seedRadius));
                            if (taken >= DropPhysics.mass(0.0015)) {
                                WetLensModel.Drop bead = new WetLensModel.Drop();
                                bead.x = d.tailX;
                                bead.y = d.tailY;
                                bead.r = Math.cbrt(taken);
                                bead.seed = d.seed + this.time;
                                bead.age = 0.12;
                                initTrail(bead);
                                bead.impact = 0.0;
                                this.residueSeeds.add(bead);
                                this.residualBorn++;
                                this.spawned++;
                            } else {
                                this.surface.deposit(d.tailX, d.tailY, taken);
                            }

                            d.trailTravel = 0.0;
                        }

                        double old = DropPhysics.mass(d.r);
                        d.r = DropPhysics.evaporatedRadius(d.r, drying, h);
                        this.evaporated = this.evaporated + (old - DropPhysics.mass(d.r));
                    }

                    this.drops.addAll(this.residueSeeds);
                    this.residueSeeds.clear();
                    Iterator<WetLensModel.Drop> it = this.drops.iterator();

                    while (it.hasNext()) {
                        WetLensModel.Drop d = it.next();
                        if (d.y < 0.0 || d.x < 0.0 || d.x > 1.0 || d.y > 1.0) {
                            this.drained = this.drained + DropPhysics.mass(d.r);
                            it.remove();
                        } else if (d.r < 0.0015) {
                            this.surface.deposit(d.x, d.y, DropPhysics.mass(d.r));
                            it.remove();
                        }
                    }

                    Arrays.fill(this.collisionHeads, -1);
                    double maxRadius = 0.0;
                    int i = 0;

                    while (i < this.drops.size()) {
                        WetLensModel.Drop d = this.drops.get(i);
                        maxRadius = Math.max(maxRadius, d.r);
                        int tile = cellY(d.y) * 16 + cellX(d.x);
                        this.collisionNext[i] = this.collisionHeads[tile];
                        this.collisionHeads[tile] = i++;
                    }

                    for (int ix = 0; ix < this.drops.size(); ix++) {
                        WetLensModel.Drop current = this.drops.get(ix);
                        if (!(current.r <= 0.0)) {
                            double search = current.r + maxRadius;
                            int x0 = cellX(current.x - search / aspect);
                            int x1 = cellX(current.x + search / aspect);
                            int y0 = cellY(current.y - search);
                            int y1 = cellY(current.y + search);

                            for (int cy = y0; cy <= y1; cy++) {
                                for (int cx = x0; cx <= x1; cx++) {
                                    for (int j = this.collisionHeads[cy * 16 + cx]; j >= 0; j = this.collisionNext[j]) {
                                        if (j > ix && !(this.drops.get(j).r <= 0.0)) {
                                            WetLensModel.Drop a = this.drops.get(ix);
                                            WetLensModel.Drop b = this.drops.get(j);
                                            double dx = (a.x - b.x) * aspect;
                                            double dy = a.y - b.y;
                                            double reach = a.r + b.r;
                                            if (dx * dx + dy * dy < reach * reach) {
                                                double aa = DropPhysics.mass(a.r);
                                                double bb = DropPhysics.mass(b.r);
                                                double total = aa + bb;
                                                a.x = (a.x * aa + b.x * bb) / total;
                                                a.y = (a.y * aa + b.y * bb) / total;
                                                a.r = Math.cbrt(total);
                                                a.impact = Math.min(1.0, a.impact + 0.45);
                                                a.vx = (a.vx * aa + b.vx * bb) / total;
                                                a.vy = (a.vy * aa + b.vy * bb) / total;
                                                a.midX = (a.midX * aa + b.midX * bb) / total;
                                                a.midY = (a.midY * aa + b.midY * bb) / total;
                                                a.tailX = (a.tailX * aa + b.tailX * bb) / total;
                                                a.tailY = (a.tailY * aa + b.tailY * bb) / total;
                                                a.age = Math.max(a.age, b.age);
                                                if (a.r > 0.018) {
                                                    this.surface.deposit(a.x, a.y, DropPhysics.mass(a.r) - DropPhysics.mass(0.018));
                                                    a.r = 0.018;
                                                }

                                                b.r = 0.0;
                                                maxRadius = Math.max(maxRadius, a.r);
                                                this.merged++;
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    this.drops.removeIf(dxx -> dxx.r <= 0.0);
                }
            }
        }
    }

    private void separateFilm(double dt, double aspect) {
        for (int visit = 0; visit < 16; visit++) {
            int i = this.separationCursor++ % 512;
            double available = this.surface.available(i);
            if (!(available < 2.0E-7)) {
                double jitterX = 0.15 + 0.7 * stable(i * 2 + this.filmSeed);
                double jitterY = 0.15 + 0.7 * stable(i * 2 + 1 + this.filmSeed);
                double x = (i % 32 + jitterX) / 32.0;
                double y = (i / 32 + jitterY) / 16.0;
                WetLensModel.Drop nearest = null;
                double best = 0.003025;

                for (WetLensModel.Drop d : this.drops) {
                    double dx = (d.x - x) * aspect;
                    double dy = d.y - y;
                    double dist = dx * dx + dy * dy;
                    if (dist < best) {
                        best = dist;
                        nearest = d;
                    }
                }

                if (nearest != null || this.drops.size() < 96) {
                    double taken = available * -Math.expm1(-(0.25 + 1.1 * stable(i + this.filmSeed * 3.0)) * dt);
                    if (nearest != null || !(taken < DropPhysics.mass(0.004))) {
                        taken = this.surface.take(i, taken);
                        if (nearest != null) {
                            double old = DropPhysics.mass(nearest.r);
                            nearest.vx = DropPhysics.velocityAfterPickup(nearest.vx, old, taken);
                            nearest.vy = DropPhysics.velocityAfterPickup(nearest.vy, old, taken);
                            nearest.r = Math.cbrt(old + taken);
                        } else {
                            WetLensModel.Drop dx = new WetLensModel.Drop();
                            dx.x = x;
                            dx.y = y;
                            dx.r = Math.cbrt(taken);
                            dx.seed = this.random.nextDouble() * 40.0;
                            initTrail(dx);
                            this.drops.add(dx);
                            this.spawned++;
                        }
                    }
                }
            }
        }
    }

    private static int cellX(double x) {
        return Compat.clamp((int)Math.floor(x * 16.0), 0, 15);
    }

    private static int cellY(double y) {
        return Compat.clamp((int)Math.floor(y * 8.0), 0, 7);
    }

    public void splash(double strength, double aspect) {
        if (this.dropletsEnabled && !this.under && !(this.splashCooldown > 0.0) && !(strength <= 0.0)) {
            strength = Compat.clamp(strength, 0.0, 1.0);
            this.splashCooldown = 0.6;
            this.drySpell = 0.0;
            int i = 0;

            for (int n = 5 + (int)(strength * 15.0); i < n; i++) {
                WetLensModel.Drop d = new WetLensModel.Drop();
                d.x = 0.05 + this.random.nextDouble() * 0.9;
                d.y = 0.05 + this.random.nextDouble() * (0.45 + 0.4 * strength);
                d.r = 0.002 + Math.pow(this.random.nextDouble(), 1.7) * 0.013 * strength;
                d.seed = this.random.nextDouble() * 40.0;
                d.vx = (this.random.nextDouble() - 0.5) * 0.1 / Compat.clamp(aspect, 0.4, 5.0);
                d.vy = 0.04 + this.random.nextDouble() * 0.1;
                this.incoming = this.incoming + DropPhysics.mass(d.r);
                if (this.drops.size() >= 96) {
                    this.surface.deposit(d.x, d.y, DropPhysics.mass(d.r));
                } else {
                    initTrail(d);
                    this.drops.add(d);
                    this.spawned++;
                    this.splashed++;
                }
            }
        }
    }

    private void spawn(boolean splash, double aspect) {
        WetLensModel.Drop d = new WetLensModel.Drop();
        d.x = 0.015 + this.random.nextDouble() * 0.97;
        d.y = 0.025 + this.random.nextDouble() * 0.95;
        double size = this.random.nextDouble();
        d.r = size < 0.72
            ? 0.0018 + Math.pow(this.random.nextDouble(), 1.6) * 0.0045
            : (size < 0.95 ? 0.0063 + this.random.nextDouble() * 0.0047 : 0.011 + this.random.nextDouble() * 0.004);
        d.seed = this.random.nextDouble() * 40.0;
        if (splash) {
            d.r = Math.cbrt(this.surface.take(this.surface.cell(d.x, d.y), DropPhysics.mass(d.r)));
        } else {
            this.rainHits++;
            this.incoming = this.incoming + DropPhysics.mass(d.r);
        }

        if (this.drops.size() >= 96) {
            this.surface.deposit(d.x, d.y, DropPhysics.mass(d.r));
        } else {
            d.vy = splash && d.r > 0.024 ? -0.035 : 0.0;
            initTrail(d);
            this.drops.add(d);
            this.spawned++;
            if (!splash && d.r > 0.0115 && this.random.nextDouble() < 0.55) {
                int i = 0;

                for (int n = 2 + this.random.nextInt(3); i < n && this.drops.size() < 96; i++) {
                    WetLensModel.Drop child = new WetLensModel.Drop();
                    double angle = this.random.nextDouble() * Math.PI * 2.0;
                    child.r = 0.0018 + this.random.nextDouble() * 0.0018;
                    double reach = (d.r + child.r) * 1.4;
                    child.x = d.x + Math.cos(angle) * reach / aspect;
                    child.y = d.y + Math.sin(angle) * reach;
                    child.vx = Math.cos(angle) * 0.05 / aspect;
                    child.vy = Math.sin(angle) * 0.05;
                    child.seed = this.random.nextDouble() * 40.0;
                    d.r = Math.cbrt(Math.max(0.0, DropPhysics.mass(d.r) - DropPhysics.mass(child.r)));
                    initTrail(child);
                    this.drops.add(child);
                    this.spawned++;
                    this.splashed++;
                }
            }
        }
    }

    private static double stable(double seed) {
        double v = Math.sin(seed * 12.9898 + 3.1) * 43758.5453;
        return v - Math.floor(v);
    }

    private static void initTrail(WetLensModel.Drop d) {
        d.stretch = d.oldStretch = 1.0;
        d.impact = 1.0;
        d.contour = Math.sin(d.seed);
        d.oldX = d.tailX = d.midX = d.x;
        d.oldY = d.tailY = d.midY = d.y;
        d.oldR = d.r;
    }

    private double renderX(WetLensModel.Drop d) {
        return d.oldX + (d.x - d.oldX) * Compat.clamp(this.pending * 60.0, 0.0, 1.0);
    }

    private double renderY(WetLensModel.Drop d) {
        return d.oldY + (d.y - d.oldY) * Compat.clamp(this.pending * 60.0, 0.0, 1.0);
    }

    private double renderR(WetLensModel.Drop d) {
        return d.oldR + (d.r - d.oldR) * Compat.clamp(this.pending * 60.0, 0.0, 1.0);
    }

    private double opacity(WetLensModel.Drop d) {
        return Math.min(1.0, d.age / 0.1) * Math.min(1.0, d.r / 0.004);
    }

    public void write(ByteBuffer data, int width, int height) {
        this.write(data, width, height, 90.0);
    }

    public void write(ByteBuffer data, int width, int height, double fov) {
        this.write(data, width, height, fov, false);
    }

    public void write(ByteBuffer data, int width, int height, double fov, boolean shaderPack) {
        data.putFloat(this.count()).putFloat((float)width / height).putFloat((float)this.film).putFloat(shaderPack ? 1.0F : 0.0F);
        data.putFloat(width).putFloat(height).putFloat((float)this.filmSeed).putFloat((float)this.filmRoll);

        for (int i = 0; i < 96; i++) {
            if (i < this.drops.size()) {
                WetLensModel.Drop d = this.drops.get(i);
                data.putFloat((float)this.renderX(d)).putFloat((float)this.renderY(d)).putFloat((float)this.renderR(d)).putFloat((float)this.opacity(d));
            } else {
                data.putFloat(0.0F).putFloat(0.0F).putFloat(0.0F).putFloat(0.0F);
            }
        }

        float tanFov = (float)Math.tan(Math.toRadians(Compat.clamp(fov, 10.0, 150.0)) * 0.5);

        for (int ix = 0; ix < 96; ix++) {
            if (ix < this.drops.size()) {
                WetLensModel.Drop d = this.drops.get(ix);
                data.putFloat((float)(d.oldStretch + (d.stretch - d.oldStretch) * Compat.clamp(this.pending * 60.0, 0.0, 1.0)))
                    .putFloat((float)d.contour)
                    .putFloat(tanFov)
                    .putFloat((float)(d.r > 0.014 ? d.impact : 0.0));
            } else {
                data.putFloat(0.0F).putFloat(0.0F).putFloat(0.0F).putFloat(0.0F);
            }
        }

        for (int ixx = 0; ixx < 96; ixx++) {
            if (ixx < this.drops.size()) {
                WetLensModel.Drop d = this.drops.get(ixx);
                data.putFloat((float)d.midX).putFloat((float)d.midY).putFloat((float)d.tailX).putFloat((float)d.tailY);
            } else {
                data.putFloat(0.0F).putFloat(0.0F).putFloat(0.0F).putFloat(0.0F);
            }
        }

        Arrays.fill(this.bins, -1);
        Arrays.fill(this.binCounts, 0);
        double aspect = (double)width / height;

        for (int ixxx = 0; ixxx < this.drops.size(); ixxx++) {
            WetLensModel.Drop d = this.drops.get(ixxx);
            double spread = 1.0 + 0.25 * (d.r > 0.014 ? d.impact : 0.0);
            double ry = Math.max(d.r, d.oldR) * Math.max(d.oldStretch, d.stretch) * 1.35 * spread;
            double rx = ry / aspect;
            double left = this.renderX(d) - rx;
            double right = this.renderX(d) + rx;
            double bottom = this.renderY(d) - ry;
            double top = this.renderY(d) + ry;
            int x0 = Compat.clamp((int)Math.floor(left * 16.0), 0, 15);
            int x1 = Compat.clamp((int)Math.floor(right * 16.0), 0, 15);
            int y0 = Compat.clamp((int)Math.floor(bottom * 8.0), 0, 7);
            int y1 = Compat.clamp((int)Math.floor(top * 8.0), 0, 7);

            for (int y = y0; y <= y1; y++) {
                for (int x = x0; x <= x1; x++) {
                    int tile = y * 16 + x;
                    int n = this.binCounts[tile]++;
                    if (n < 16) {
                        this.bins[tile * 16 + n] = ixxx;
                    } else {
                        this.bins[tile * 16] = -2;
                    }
                }
            }
        }

        for (int index : this.bins) {
            data.putFloat(index);
        }

        this.surface.write(data);
    }

    private static final class Drop {
        double x;
        double y;
        double r;
        double vx;
        double vy;
        double age;
        double seed;
        double contour;
        double stretch;
        double oldStretch;
        double impact;
        double trailTravel;
        double tailX;
        double tailY;
        double midX;
        double midY;
        double oldX;
        double oldY;
        double oldR;
        double nextPin;
        double pin = 1.0;
        double targetPin = 1.0;
        double wandering;
    }

    public record DropView(double x, double y, double radius, double opacity) {
    }

    public record Input(boolean submerged, double rain, double roll, double pitch, double turnRate, double shake, double drying, double aspect) {
    }
}
