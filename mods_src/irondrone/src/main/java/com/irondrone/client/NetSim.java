package com.irondrone.client;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;

final class NetSim {
    static final int REST = 0;
    static final int COVER = 1;
    static final int REMOVE = 2;
    static final int BODY = 6;
    static final int COVER_TICKS = 26;
    static final int REMOVE_TICKS = 20;
    private static final int SUBSTEPS = 2;
    private static final int ITERATIONS = 3;
    private static final float H = 0.5F;
    private static final float GRAVITY = 0.03F;
    private static final float CLEAR = 0.09F;
    private static final float HOME_TOP = 0.1F;
    private static final float HOME_HEM = 0.03F;
    private static final float DRAG_TOP = 0.84F;
    private static final float DRAG_HEM = 0.945F;
    private static final float LIFT = 0.055F;
    private static final float PUSH = 0.014F;
    private static final float GROUND = 0.02F;
    private static final float HEM_UNDER = 0.75F;
    private static final float HEM_LIES = 0.03F;
    private static final float ROOM = 1.6F;
    private static final float PRESSED = 1.3F;
    private static final float ROLL_OVER = 0.3F;
    final NetSim.Shape shape;
    final float[] p;
    final float[] q;
    final float[] was;
    private final boolean[] held;
    private final float[] along;
    private int mode = 0;
    private int phase;
    private float dirX = 1.0F;
    private float dirZ;
    private float spanLo;
    private float spanLen = 1.0F;
    private float[] pushers = new float[0];
    private int pusherCount;

    NetSim(NetSim.Shape shape) {
        this.shape = shape;
        this.p = (float[])shape.rest.clone();
        this.q = (float[])shape.rest.clone();
        this.was = (float[])shape.rest.clone();
        this.held = new boolean[shape.n];
        this.along = new float[shape.n];
    }

    int mode() {
        return this.mode;
    }

    boolean lies() {
        return this.mode == 0 || this.mode == 1 && this.phase > 26;
    }

    void settle() {
        this.mode = 0;
        this.phase = 0;
        System.arraycopy(this.shape.rest, 0, this.p, 0, this.p.length);
        System.arraycopy(this.shape.rest, 0, this.q, 0, this.p.length);
        System.arraycopy(this.shape.rest, 0, this.was, 0, this.p.length);
        Arrays.fill(this.held, false);
    }

    void start(int mode, float dx, float dz) {
        float len = (float)Math.sqrt(dx * dx + dz * dz);
        this.dirX = len < 1.0E-4F ? 1.0F : dx / len;
        this.dirZ = len < 1.0E-4F ? 0.0F : dz / len;
        float lo = Float.MAX_VALUE;
        float hi = -Float.MAX_VALUE;

        for (int i = 0; i < this.shape.n; i++) {
            float s = this.shape.rest[i * 3] * this.dirX + this.shape.rest[i * 3 + 2] * this.dirZ;
            lo = Math.min(lo, s);
            hi = Math.max(hi, s);
        }

        this.spanLo = lo;
        this.spanLen = Math.max(0.001F, hi - lo);

        for (int i = 0; i < this.shape.n; i++) {
            this.along[i] = (this.shape.rest[i * 3] * this.dirX + this.shape.rest[i * 3 + 2] * this.dirZ - lo) / this.spanLen;
        }

        this.mode = mode;
        this.phase = 0;
        if (mode == 1) {
            for (int i = 0; i < this.shape.n; i++) {
                this.roll(i, 0.0F, 0.0F, this.p);
                this.held[i] = true;
            }

            System.arraycopy(this.p, 0, this.q, 0, this.p.length);
            System.arraycopy(this.p, 0, this.was, 0, this.p.length);
        }
    }

    private void roll(int i, float front, float time, float[] out) {
        float shift = (front - this.along[i]) * this.spanLen;
        float side = this.shape.rest[i * 3] * -this.dirZ + this.shape.rest[i * 3 + 2] * this.dirX;
        out[i * 3] = this.shape.rest[i * 3] + this.dirX * shift;
        out[i * 3 + 1] = this.shape.top + 0.3F + 0.05F * (float)Math.sin(side * 2.3F + time * 0.5F);
        out[i * 3 + 2] = this.shape.rest[i * 3 + 2] + this.dirZ * shift;
    }

    void pushers(float[] bodies, int count) {
        this.pushers = bodies;
        this.pusherCount = count;
    }

    void kick(float x, float y, float z, float speed, float reach) {
        float[] rest = this.shape.rest;
        float[] n = this.shape.normal;

        for (int i = 0; i < this.shape.n; i++) {
            int a = i * 3;
            float dx = rest[a] - x;
            float dy = rest[a + 1] - y;
            float dz = rest[a + 2] - z;
            float d2 = dx * dx + dy * dy + dz * dz;
            float d = (float)Math.sqrt(d2);
            float j = speed / (1.0F + d2 / (reach * reach)) * (0.3F + 0.7F * this.shape.free[i]);
            if (!(d < 0.001F)) {
                float out = 0.45F * this.shape.free[i];
                this.q[a] = this.q[a] - (dx / d + n[a] * out) * j * 0.5F;
                this.q[a + 1] = this.q[a + 1] - (dy / d + n[a + 1] * out) * j * 0.5F;
                this.q[a + 2] = this.q[a + 2] - (dz / d + n[a + 2] * out) * j * 0.5F;
            }
        }
    }

    void tick(float time, float windX, float windZ, float wind) {
        System.arraycopy(this.p, 0, this.was, 0, this.p.length);

        for (int sub = 0; sub < 2; sub++) {
            this.substep(time + sub * 0.5F, windX, windZ, wind, this.phase + (sub + 1) * 0.5F);
        }

        this.phase++;
        if (this.mode == 1 && this.phase > 60) {
            this.mode = 0;
        }
    }

    private void substep(float time, float wx, float wz, float wind, float age) {
        NetSim.Shape s = this.shape;
        float[] rest = s.rest;
        float[] normal = s.normal;
        float front = this.mode == 1 ? age / 26.0F : (this.mode == 2 ? 1.0F - age / 20.0F : Float.MAX_VALUE);
        float loose = this.mode == 2 ? 1.0F : (this.mode == 1 ? Math.max(0.0F, Math.min(1.0F, (56.0F - age) / 20.0F)) : 0.0F);

        for (int i = 0; i < s.n; i++) {
            int a = i * 3;
            if (this.along[i] > front) {
                float ox = this.p[a];
                float oy = this.p[a + 1];
                float oz = this.p[a + 2];
                if (this.mode == 1) {
                    this.roll(i, Math.min(front, 1.0F), time, this.p);
                } else {
                    this.roll(i, Math.max(front, 0.0F), time, this.q);
                    this.p[a] = ox + (this.q[a] - ox) * 0.4F;
                    this.p[a + 1] = oy + (this.q[a + 1] - oy) * 0.4F;
                    this.p[a + 2] = oz + (this.q[a + 2] - oz) * 0.4F;
                }

                this.q[a] = ox;
                this.q[a + 1] = oy;
                this.q[a + 2] = oz;
                this.held[i] = true;
            } else {
                if (this.held[i]) {
                    this.held[i] = false;
                    this.q[a] = this.p[a] - (this.p[a] - this.q[a]) * 0.35F;
                    this.q[a + 1] = this.p[a + 1] - (this.p[a + 1] - this.q[a + 1]) * 0.35F;
                    this.q[a + 2] = this.p[a + 2] - (this.p[a + 2] - this.q[a + 2]) * 0.35F;
                }

                float free = s.free[i];
                float rx = this.p[a] - rest[a];
                float ry = this.p[a + 1] - rest[a + 1];
                float rz = this.p[a + 2] - rest[a + 2];
                float nx = normal[a];
                float ny = normal[a + 1];
                float nz = normal[a + 2];
                float off = rx * nx + ry * ny + rz * nz;
                float home = 0.1F + -0.07F * free;
                float ax = -home * rx;
                float ay = -home * ry;
                float az = -home * rz;
                ay -= 0.03F * Math.max(0.0F, Math.min(1.0F, off / 0.09F));
                if (wind > 0.0F) {
                    float down = rest[a] * wx + rest[a + 2] * wz;
                    float across = rest[a] * -wz + rest[a + 2] * wx;
                    float roll = (float)(Math.sin(down * 1.15F - time * 0.21F + across * 0.3F) * (0.6 + 0.4 * Math.sin(across * 0.8F + time * 0.043F)));
                    float flutter = (float)Math.sin(down * 3.1F - time * 0.52F + across * 1.7F);
                    float gust = 0.6F * roll + 0.3F * flutter + 0.15F;
                    float lift = 0.055F * wind * free * (gust < 0.0F ? 0.5F * gust : gust);
                    float push = 0.014F * wind * free * (0.5F + 0.5F * roll);
                    ax += nx * lift + wx * push;
                    ay += ny * lift;
                    az += nz * lift + wz * push;
                }

                float drag = 0.84F + 0.10500002F * free;
                float x = this.p[a] + (this.p[a] - this.q[a]) * drag + ax * 0.5F * 0.5F;
                float y = this.p[a + 1] + (this.p[a + 1] - this.q[a + 1]) * drag + ay * 0.5F * 0.5F;
                float z = this.p[a + 2] + (this.p[a + 2] - this.q[a + 2]) * drag + az * 0.5F * 0.5F;
                this.q[a] = this.p[a];
                this.q[a + 1] = this.p[a + 1];
                this.q[a + 2] = this.p[a + 2];
                this.p[a] = x;
                this.p[a + 1] = y;
                this.p[a + 2] = z;
            }
        }

        int[] edges = s.edges;

        for (int it = 0; it < 3; it++) {
            for (int e = 0; e < s.lengths.length; e++) {
                int ix = edges[e * 2];
                int j = edges[e * 2 + 1];
                if (!this.held[ix] || !this.held[j]) {
                    int a = ix * 3;
                    int b = j * 3;
                    float dx = this.p[b] - this.p[a];
                    float dy = this.p[b + 1] - this.p[a + 1];
                    float dz = this.p[b + 2] - this.p[a + 2];
                    float d2 = dx * dx + dy * dy + dz * dz;
                    float len = s.lengths[e];
                    if (!(d2 <= len * len)) {
                        float d = (float)Math.sqrt(d2);
                        float over = (d - len) / d;
                        float wi = this.held[ix] ? 0.0F : (this.held[j] ? 1.0F : 0.5F);
                        float wj = this.held[j] ? 0.0F : (this.held[ix] ? 1.0F : 0.5F);
                        this.p[a] = this.p[a] + dx * over * wi;
                        this.p[a + 1] = this.p[a + 1] + dy * over * wi;
                        this.p[a + 2] = this.p[a + 2] + dz * over * wi;
                        this.p[b] = this.p[b] - dx * over * wj;
                        this.p[b + 1] = this.p[b + 1] - dy * over * wj;
                        this.p[b + 2] = this.p[b + 2] - dz * over * wj;
                    }
                }
            }
        }

        for (int ix = 0; ix < s.n; ix++) {
            if (!this.held[ix]) {
                int a = ix * 3;
                float rx = this.p[a] - rest[a];
                float ry = this.p[a + 1] - rest[a + 1];
                float rz = this.p[a + 2] - rest[a + 2];
                float nx = normal[a];
                float ny = normal[a + 1];
                float nz = normal[a + 2];
                float off = rx * nx + ry * ny + rz * nz;
                boolean rubs = false;
                float in = off + s.room[ix];
                if (in < 0.0F) {
                    this.p[a] = this.p[a] - nx * in;
                    this.p[a + 1] = this.p[a + 1] - ny * in;
                    this.p[a + 2] = this.p[a + 2] - nz * in;
                    rx -= nx * in;
                    ry -= ny * in;
                    rz -= nz * in;
                    rubs = true;
                }

                float reach = s.limit[ix] + loose * 12.0F;
                float far2 = rx * rx + ry * ry + rz * rz;
                if (far2 > reach * reach) {
                    float k = reach / (float)Math.sqrt(far2);
                    this.p[a] = rest[a] + rx * k;
                    this.p[a + 1] = rest[a + 1] + ry * k;
                    this.p[a + 2] = rest[a + 2] + rz * k;
                    rubs = true;
                }

                if (this.p[a + 1] < 0.02F && rest[a + 1] >= 0.02F) {
                    this.p[a + 1] = 0.02F;
                    rubs = true;
                }

                if (rubs) {
                    this.q[a] = this.p[a] - (this.p[a] - this.q[a]) * 0.55F;
                    this.q[a + 1] = this.p[a + 1] - (this.p[a + 1] - this.q[a + 1]) * 0.55F;
                    this.q[a + 2] = this.p[a + 2] - (this.p[a + 2] - this.q[a + 2]) * 0.55F;
                }
            }
        }

        for (int k = 0; k < this.pusherCount; k++) {
            int b = k * 6;
            float bx = this.pushers[b];
            float by = this.pushers[b + 1];
            float bz = this.pushers[b + 2];
            float r = this.pushers[b + 3];
            float tall = this.pushers[b + 4];
            float side = this.pushers[b + 5];

            for (int ixx = 0; ixx < s.n; ixx++) {
                int ax = ixx * 3;
                float dy = this.p[ax + 1] - by;
                float over = Math.max(0.0F, dy - tall);
                float reach2 = r * r - over * over;
                float level = (float)Math.sqrt(normal[ax] * normal[ax] + normal[ax + 2] * normal[ax + 2]);
                if (!this.held[ixx] && !(dy < -0.3F) && !(reach2 <= 0.0F) && !(level < 0.35F) && s.limit[ixx] != 0.0F) {
                    float mx = -normal[ax] / level * side;
                    float mz = -normal[ax + 2] / level * side;
                    float dx = this.p[ax] - bx;
                    float dz = this.p[ax + 2] - bz;
                    float way = dx * mx + dz * mz;
                    float across = dx * -mz + dz * mx;
                    if (!(across * across >= reach2)) {
                        float wall = (float)Math.sqrt(reach2 - across * across);
                        float go = wall - way;
                        if (!(go <= 0.0F) && !(go > wall + 1.3F)) {
                            this.p[ax] = this.p[ax] + mx * go;
                            this.p[ax + 2] = this.p[ax + 2] + mz * go;
                            this.q[ax] = this.p[ax] - (this.p[ax] - this.q[ax]) * 0.3F;
                            this.q[ax + 1] = this.p[ax + 1] - (this.p[ax + 1] - this.q[ax + 1]) * 0.3F;
                            this.q[ax + 2] = this.p[ax + 2] - (this.p[ax + 2] - this.q[ax + 2]) * 0.3F;
                        }
                    }
                }
            }
        }
    }

    private static float dist(float[] u, int i, float[] v, int j) {
        float dx = u[i * 3] - v[j * 3];
        float dy = u[i * 3 + 1] - v[j * 3 + 1];
        float dz = u[i * 3 + 2] - v[j * 3 + 2];
        return (float)Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    static final class Shape {
        final int n;
        final float[] rest;
        final float[] normal;
        final float[] free;
        final float[] limit;
        final float[] room;
        private final float[] field;
        private final int fieldWide;
        private final float fieldX;
        private final float fieldZ;
        private final float stepX;
        private final float stepZ;
        final int[] edges;
        final float[] lengths;
        final int[] cells;
        final float[] uvs;
        final float[] plates;
        final float minX;
        final float maxX;
        final float minZ;
        final float maxZ;
        final float top;
        private float[] raw;
        private float widest;
        NetSim.Shape base = this;
        private static final float FALL = 1.6F;
        private static final float GIVES = 7.0F;
        private static final float FINE = 0.15625F;

        private Shape(
            int n,
            float[] rest,
            float[] normal,
            float[] free,
            float[] limit,
            float[] room,
            int[] edges,
            float[] lengths,
            int[] cells,
            float[] uvs,
            float[] plates,
            float[] field,
            int fieldWide,
            float fieldX,
            float fieldZ,
            float stepX,
            float stepZ
        ) {
            this.room = room;
            this.field = field;
            this.fieldWide = fieldWide;
            this.fieldX = fieldX;
            this.fieldZ = fieldZ;
            this.stepX = stepX;
            this.stepZ = stepZ;
            this.n = n;
            this.rest = rest;
            this.normal = normal;
            this.free = free;
            this.limit = limit;
            this.edges = edges;
            this.lengths = lengths;
            this.cells = cells;
            this.uvs = uvs;
            this.plates = plates;
            float x0 = Float.MAX_VALUE;
            float x1 = -Float.MAX_VALUE;
            float z0 = Float.MAX_VALUE;
            float z1 = -Float.MAX_VALUE;
            float y1 = -Float.MAX_VALUE;

            for (int i = 0; i < n; i++) {
                x0 = Math.min(x0, rest[i * 3]);
                x1 = Math.max(x1, rest[i * 3]);
                y1 = Math.max(y1, rest[i * 3 + 1]);
                z0 = Math.min(z0, rest[i * 3 + 2]);
                z1 = Math.max(z1, rest[i * 3 + 2]);
            }

            this.minX = x0;
            this.maxX = x1;
            this.minZ = z0;
            this.maxZ = z1;
            this.top = y1;
        }

        static NetSim.Shape build(float[] quads, float[] uv) {
            int m = quads.length / 12;
            if (m < 4) {
                return null;
            } else {
                float[] cx = new float[m];
                float[] cz = new float[m];

                for (int k = 0; k < m; k++) {
                    int b = k * 12;
                    cx[k] = (quads[b] + quads[b + 3] + quads[b + 6] + quads[b + 9]) / 4.0F;
                    cz[k] = (quads[b + 2] + quads[b + 5] + quads[b + 8] + quads[b + 11]) / 4.0F;
                }

                float[] gridX = pitch(cx);
                float[] gridZ = pitch(cz);
                if (gridX != null && gridZ != null) {
                    float cellX = gridX[0];
                    float cellZ = gridZ[0];
                    float offX = gridX[1] - 0.5F * cellX;
                    float offZ = gridZ[1] - 0.5F * cellZ;
                    int[] kx = new int[m];
                    int[] kz = new int[m];
                    int x0 = Integer.MAX_VALUE;
                    int x1 = Integer.MIN_VALUE;
                    int z0 = Integer.MAX_VALUE;
                    int z1 = Integer.MIN_VALUE;

                    for (int k = 0; k < m; k++) {
                        float fx = (cx[k] - offX) / cellX;
                        float fz = (cz[k] - offZ) / cellZ;
                        kx[k] = (int)Math.floor(fx);
                        kz[k] = (int)Math.floor(fz);
                        if (Math.abs(fx - kx[k] - 0.5F) > 0.25F || Math.abs(fz - kz[k] - 0.5F) > 0.25F) {
                            return null;
                        }

                        x0 = Math.min(x0, kx[k]);
                        x1 = Math.max(x1, kx[k]);
                        z0 = Math.min(z0, kz[k]);
                        z1 = Math.max(z1, kz[k]);
                    }

                    int wide = x1 - x0 + 1;
                    int deep = z1 - z0 + 1;
                    if ((long)wide * deep <= 40000L && !(m < 0.35F * wide * deep)) {
                        int cw = wide + 1;
                        float[] sum = new float[cw * (deep + 1) * 3];
                        int[] met = new int[cw * (deep + 1)];
                        float[] low = new float[met.length];
                        float[] high = new float[met.length];
                        Arrays.fill(low, Float.MAX_VALUE);
                        Arrays.fill(high, -Float.MAX_VALUE);
                        int[] plateAt = new int[wide * deep];
                        Arrays.fill(plateAt, -1);
                        int[] slots = new int[m * 4];
                        int[] ring = new int[]{0, 1, 3, 2};

                        for (int k = 0; k < m; k++) {
                            int i = kx[k] - x0;
                            int j = kz[k] - z0;
                            int b = k * 12;
                            if (plateAt[j * wide + i] >= 0) {
                                return null;
                            }

                            plateAt[j * wide + i] = k;
                            float gx = offX + kx[k] * cellX;
                            float gz = offZ + kz[k] * cellZ;
                            int bestTurn = 0;
                            int bestWay = 1;
                            float best = Float.MAX_VALUE;

                            for (int way = -1; way <= 1; way += 2) {
                                for (int turn = 0; turn < 4; turn++) {
                                    float cost = 0.0F;

                                    for (int t = 0; t < 4; t++) {
                                        int c = Math.floorMod(turn + way * t, 4);
                                        float dx = quads[b + c * 3] - (gx + (ring[t] & 1) * cellX);
                                        float dz = quads[b + c * 3 + 2] - (gz + (ring[t] >> 1) * cellZ);
                                        cost += dx * dx + dz * dz;
                                    }

                                    if (cost < best) {
                                        best = cost;
                                        bestTurn = turn;
                                        bestWay = way;
                                    }
                                }
                            }

                            for (int t = 0; t < 4; t++) {
                                slots[k * 4 + ring[t]] = Math.floorMod(bestTurn + bestWay * t, 4);
                            }

                            float cy = (quads[b + 1] + quads[b + 4] + quads[b + 7] + quads[b + 10]) / 4.0F;
                            float ux = quads[b + 6] - quads[b];
                            float uy = quads[b + 7] - quads[b + 1];
                            float uz = quads[b + 8] - quads[b + 2];
                            float vx = quads[b + 9] - quads[b + 3];
                            float vy = quads[b + 10] - quads[b + 4];
                            float vz = quads[b + 11] - quads[b + 5];
                            float nx = uy * vz - uz * vy;
                            float ny = uz * vx - ux * vz;
                            float nz = ux * vy - uy * vx;
                            if (Math.abs(ny) < 0.15F * (float)Math.sqrt(nx * nx + ny * ny + nz * nz)) {
                                return null;
                            }

                            for (int c = 0; c < 4; c++) {
                                int node = (j + (c >> 1)) * cw + i + (c & 1);
                                float x = gx + (c & 1) * cellX;
                                float z = gz + (c >> 1) * cellZ;
                                float y = cy - (nx * (x - cx[k]) + nz * (z - cz[k])) / ny;
                                sum[node * 3] = x;
                                sum[node * 3 + 1] = sum[node * 3 + 1] + y;
                                sum[node * 3 + 2] = z;
                                low[node] = Math.min(low[node], y);
                                high[node] = Math.max(high[node], y);
                                met[node]++;
                            }
                        }

                        float widest = Math.max(cellX, cellZ);

                        for (int node = 0; node < met.length; node++) {
                            if (met[node] > 0) {
                                if (high[node] - low[node] > 2.5F * widest) {
                                    return null;
                                }

                                sum[node * 3 + 1] = sum[node * 3 + 1] / met[node];
                            }
                        }

                        int fw = 2 * wide + 1;
                        int[] id = new int[fw * (2 * deep + 1)];
                        Arrays.fill(id, -1);
                        float[] rest = new float[m * 9 * 3];
                        int n = 0;
                        int[] cells = new int[m * 16];
                        float[] uvs = new float[m * 32];
                        float[] corner = new float[12];

                        for (int k = 0; k < m; k++) {
                            int ix = kx[k] - x0;
                            int jx = kz[k] - z0;

                            for (int c = 0; c < 4; c++) {
                                int nodex = (jx + (c >> 1)) * cw + ix + (c & 1);
                                System.arraycopy(sum, nodex * 3, corner, c * 3, 3);
                            }

                            for (int bx = 0; bx <= 2; bx++) {
                                for (int a = 0; a <= 2; a++) {
                                    int at = (2 * jx + bx) * fw + 2 * ix + a;
                                    if (id[at] < 0) {
                                        id[at] = n;
                                        float s = a / 2.0F;
                                        float t = bx / 2.0F;

                                        for (int q = 0; q < 3; q++) {
                                            rest[n * 3 + q] = (1.0F - s) * (1.0F - t) * corner[q]
                                                + s * (1.0F - t) * corner[3 + q]
                                                + (1.0F - s) * t * corner[6 + q]
                                                + s * t * corner[9 + q];
                                        }

                                        n++;
                                    }
                                }
                            }

                            for (int bx = 0; bx < 2; bx++) {
                                for (int ax = 0; ax < 2; ax++) {
                                    int cell = k * 4 + bx * 2 + ax;
                                    int[][] round = new int[][]{{ax, bx}, {ax + 1, bx}, {ax + 1, bx + 1}, {ax, bx + 1}};

                                    for (int c = 0; c < 4; c++) {
                                        cells[cell * 4 + c] = id[(2 * jx + round[c][1]) * fw + 2 * ix + round[c][0]];
                                        float s = round[c][0] / 2.0F;
                                        float t = round[c][1] / 2.0F;

                                        for (int q = 0; q < 2; q++) {
                                            uvs[cell * 8 + c * 2 + q] = (1.0F - s) * (1.0F - t) * uv[k * 8 + slots[k * 4] * 2 + q]
                                                + s * (1.0F - t) * uv[k * 8 + slots[k * 4 + 1] * 2 + q]
                                                + (1.0F - s) * t * uv[k * 8 + slots[k * 4 + 2] * 2 + q]
                                                + s * t * uv[k * 8 + slots[k * 4 + 3] * 2 + q];
                                        }
                                    }
                                }
                            }
                        }

                        rest = Arrays.copyOf(rest, n * 3);
                        float[] field = new float[id.length];

                        for (int at = 0; at < id.length; at++) {
                            field[at] = id[at] < 0 ? Float.NaN : rest[id[at] * 3 + 1];
                        }

                        float fieldX = offX + x0 * cellX;
                        float fieldZ = offZ + z0 * cellZ;
                        float[] raw = new float[n * 2];

                        for (int ix = 0; ix < n; ix++) {
                            raw[ix * 2] = rest[ix * 3];
                            raw[ix * 2 + 1] = rest[ix * 3 + 2];
                        }

                        roundHem(rest, n, cells, field, fw, fieldX, fieldZ, cellX / 2.0F, cellZ / 2.0F);
                        return woven(rest, raw, cells, uvs, widest, field, fw, fieldX, fieldZ, cellX / 2.0F, cellZ / 2.0F);
                    } else {
                        return null;
                    }
                } else {
                    return null;
                }
            }
        }

        private static NetSim.Shape woven(
            float[] rest, float[] raw, int[] cells, float[] uvs, float widest, float[] field, int fw, float fieldX, float fieldZ, float stepX, float stepZ
        ) {
            int n = rest.length / 3;
            int m = cells.length / 16;
            Set<Long> pairs = new HashSet<>();
            int[] around = new int[n];
            float[] normal = new float[n * 3];

            for (int cell = 0; cell < cells.length / 4; cell++) {
                int a = cells[cell * 4];
                int b = cells[cell * 4 + 1];
                int c = cells[cell * 4 + 2];
                int d = cells[cell * 4 + 3];
                pair(pairs, a, b);
                pair(pairs, b, c);
                pair(pairs, c, d);
                pair(pairs, d, a);
                pair(pairs, a, c);
                pair(pairs, b, d);
                float ux = rest[b * 3] - rest[a * 3];
                float uy = rest[b * 3 + 1] - rest[a * 3 + 1];
                float uz = rest[b * 3 + 2] - rest[a * 3 + 2];
                float vx = rest[d * 3] - rest[a * 3];
                float vy = rest[d * 3 + 1] - rest[a * 3 + 1];
                float vz = rest[d * 3 + 2] - rest[a * 3 + 2];
                float nx = vy * uz - vz * uy;
                float ny = vz * ux - vx * uz;
                float nz = vx * uy - vy * ux;

                for (int c4 = 0; c4 < 4; c4++) {
                    int node = cells[cell * 4 + c4];
                    around[node]++;
                    normal[node * 3] = normal[node * 3] + nx;
                    normal[node * 3 + 1] = normal[node * 3 + 1] + ny;
                    normal[node * 3 + 2] = normal[node * 3 + 2] + nz;
                }
            }

            for (int i = 0; i < n; i++) {
                float len = (float)Math.sqrt(normal[i * 3] * normal[i * 3] + normal[i * 3 + 1] * normal[i * 3 + 1] + normal[i * 3 + 2] * normal[i * 3 + 2]);
                if (len < 1.0E-6F) {
                    normal[i * 3] = 0.0F;
                    normal[i * 3 + 1] = 1.0F;
                    normal[i * 3 + 2] = 0.0F;
                } else {
                    normal[i * 3] = normal[i * 3] / len;
                    normal[i * 3 + 1] = normal[i * 3 + 1] / len;
                    normal[i * 3 + 2] = normal[i * 3 + 2] / len;
                }
            }

            int[] edges = new int[pairs.size() * 2];
            float[] lengths = new float[pairs.size()];
            int e = 0;

            for (long key : pairs) {
                int a = (int)(key >> 32);
                int b = (int)key;
                edges[e * 2] = a;
                edges[e * 2 + 1] = b;
                lengths[e++] = NetSim.dist(rest, a, rest, b);
            }

            sortEdges(edges, lengths);
            int[] first = new int[n];
            int[] next = new int[edges.length];
            Arrays.fill(first, -1);

            for (int k = 0; k < edges.length; first[edges[k]] = k++) {
                next[k] = first[edges[k]];
            }

            int[] hem = new int[n];
            int[] seam = new int[n];
            Arrays.fill(hem, Integer.MAX_VALUE);
            Arrays.fill(seam, Integer.MAX_VALUE);

            for (int ix = 0; ix < n; ix++) {
                if (around[ix] < 4) {
                    (rest[ix * 3 + 1] < 0.75F ? hem : seam)[ix] = 0;
                }
            }

            spread(hem, edges, first, next);
            spread(seam, edges, first, next);
            int[] crest = new int[n];

            for (int ixx = 0; ixx < n; ixx++) {
                crest[ixx] = normal[ixx * 3 + 1] > 0.8F ? 0 : Integer.MAX_VALUE;
            }

            spread(crest, edges, first, next);
            float[] free = new float[n];
            float[] limit = new float[n];
            float[] room = new float[n];

            for (int ixx = 0; ixx < n; ixx++) {
                float steep = Math.max(0.0F, Math.min(1.0F, (0.9F - normal[ixx * 3 + 1]) / 0.4F));
                float edge = (float)Math.exp(-hem[ixx] / 2.5);
                float held = Math.min(1.0F, seam[ixx] / 4.0F);
                free[ixx] = Math.max(0.12F, Math.min(1.0F, 0.12F + 0.55F * steep + 0.75F * edge)) * held;
                limit[ixx] = (1.5F + 11.0F * free[ixx]) / 16.0F * held;
                float level = (float)Math.sqrt(Math.max(0.0F, 1.0F - normal[ixx * 3 + 1] * normal[ixx * 3 + 1]));
                room[ixx] = Math.min(1.6F, Math.min(crest[ixx], 100) * widest / 2.0F) * level * held;
            }

            float[] plates = new float[m * 12];

            for (int k = 0; k < m; k++) {
                int[] ring4 = new int[]{cells[k * 16], cells[(k * 4 + 1) * 4 + 1], cells[(k * 4 + 3) * 4 + 2], cells[(k * 4 + 2) * 4 + 3]};

                for (int c = 0; c < 4; c++) {
                    System.arraycopy(rest, ring4[c] * 3, plates, k * 12 + c * 3, 3);
                }
            }

            NetSim.Shape woven = new NetSim.Shape(
                n, rest, normal, free, limit, room, edges, lengths, cells, uvs, plates, field, fw, fieldX, fieldZ, stepX, stepZ
            );
            woven.raw = raw;
            woven.widest = widest;
            return woven;
        }

        static NetSim.Shape[] bent(NetSim.Shape front, NetSim.Shape rear, float hitchY, float hitchZ, float over, float turn, float tip) {
            boolean one = front == rear;
            NetSim.Shape[] halves = one ? new NetSim.Shape[]{front} : new NetSim.Shape[]{front, rear};
            NetSim.Shape.Turn t = new NetSim.Shape.Turn(hitchY, hitchZ, turn, tip);
            float reach = 2.0F;

            for (NetSim.Shape s : halves) {
                for (int i = 0; i < s.n; i++) {
                    reach = Math.max(reach, (float)Math.hypot(s.rest[i * 3], s.rest[i * 3 + 2] - hitchZ) + 3.0F);
                }
            }

            NetSim.Shape.Heights straight = new NetSim.Shape.Heights(hitchZ, reach);
            NetSim.Shape.Heights now = new NetSim.Shape.Heights(hitchZ, reach);
            float[] corner = new float[12];

            for (NetSim.Shape s : halves) {
                for (int cell = 0; cell < s.cells.length / 4; cell++) {
                    float middle = 0.0F;

                    for (int c = 0; c < 4; c++) {
                        System.arraycopy(s.rest, s.cells[cell * 4 + c] * 3, corner, c * 3, 3);
                        middle += corner[c * 3 + 2] / 4.0F;
                    }

                    straight.lay(corner);
                    if (middle <= hitchZ) {
                        now.lay(corner);
                    }

                    if (middle >= hitchZ - over) {
                        for (int c = 0; c < 4; c++) {
                            t.there(corner, c * 3);
                        }

                        now.lay(corner);
                    }
                }
            }

            fan(t, halves, now);
            straight.fall();
            now.fall();
            float[][] laid = new float[halves.length][];

            for (int h = 0; h < halves.length; h++) {
                laid[h] = halves[h].laidBent(t, straight, now);
            }

            if (!one) {
                meet(front.raw, laid[0], rear.raw, laid[1]);

                for (int i = 0; i < rear.n; i++) {
                    t.back(laid[1], i * 3);
                }
            }

            NetSim.Shape[] out = new NetSim.Shape[2];

            for (int h = 0; h < halves.length; h++) {
                NetSim.Shape s = halves[h];
                NetSim.Shape.Heights own = new NetSim.Shape.Heights(hitchZ, reach, 0.25F);

                for (int cell = 0; cell < s.cells.length / 4; cell++) {
                    for (int c = 0; c < 4; c++) {
                        System.arraycopy(laid[h], s.cells[cell * 4 + c] * 3, corner, c * 3, 3);
                    }

                    own.lay(corner);
                }

                own.edge();
                out[h] = woven(laid[h], s.raw, s.cells, s.uvs, s.widest, own.at, own.wide, own.x0, own.z0, own.step, own.step);
                out[h].base = s.base;
            }

            if (one) {
                out[1] = out[0];
            }

            return out;
        }

        private static void fan(NetSim.Shape.Turn t, NetSim.Shape[] halves, NetSim.Shape.Heights now) {
            int steps = (int)Math.ceil(Math.abs(t.turn) / 0.06F);
            if (steps != 0) {
                NetSim.Shape.Heights section = new NetSim.Shape.Heights(t.z, now.wide / 2 * now.step);
                float[] c = new float[12];

                for (NetSim.Shape s : halves) {
                    for (int cell = 0; cell < s.cells.length / 4; cell++) {
                        for (int k = 0; k < 4; k++) {
                            System.arraycopy(s.rest, s.cells[cell * 4 + k] * 3, c, k * 3, 3);
                        }

                        if (Math.abs(c[2] + c[5] + c[8] + c[11] - 4.0F * t.z) < 4.0F) {
                            section.lay(c);
                        }
                    }
                }

                int side = t.turn > 0.0F ? -1 : 1;
                int middle = section.wide / 2;

                for (int i = 0; i < middle; i++) {
                    float a = section.at[middle * section.wide + middle + side * i];
                    float b = section.at[middle * section.wide + middle + side * (i + 1)];
                    if (a == -1000000.0F || b == -1000000.0F) {
                        break;
                    }

                    float ra = side * i * section.step;
                    float rb = side * (i + 1) * section.step;

                    for (int k = 0; k < steps; k++) {
                        for (int q = 0; q < 4; q++) {
                            float r = q != 0 && q != 3 ? rb : ra;
                            float angle = t.turn * (q < 2 ? k : k + 1) / steps;
                            c[q * 3] = r * (float)Math.cos(angle);
                            c[q * 3 + 1] = q != 0 && q != 3 ? b : a;
                            c[q * 3 + 2] = t.z - r * (float)Math.sin(angle);
                        }

                        now.lay(c);
                    }
                }
            }
        }

        private float[] laidBent(NetSim.Shape.Turn t, NetSim.Shape.Heights straight, NetSim.Shape.Heights now) {
            float mitre = (float)Math.tan(t.turn / 2.0F);
            float[] to = new float[this.n * 3];
            float[] ground = new float[this.n];
            float[] level = new float[this.n];
            float[] g = new float[3];
            float gives = 1.0F;

            for (int i = 0; i < this.n; i++) {
                gives = Math.max(gives, Math.abs(this.rest[i * 3 + 2] - t.z));
            }

            gives = Math.min(7.0F, gives * 0.8F);
            boolean[] behind = new boolean[this.n];

            for (int i = 0; i < this.n; i++) {
                float x = this.rest[i * 3];
                float off = this.rest[i * 3 + 2] - t.z;
                float shift = x * mitre * Math.max(0.0F, 1.0F - Math.abs(off) / gives);
                behind[i] = off > 0.0F;
                float back = off > 0.0F ? off + shift : off - shift;
                to[i * 3] = off > 0.0F ? x * t.cos + back * t.sin : x;
                to[i * 3 + 2] = t.z + (off > 0.0F ? -x * t.sin + back * t.cos : back);
                level[i] = straight.at(x, this.rest[i * 3 + 2], g);
            }

            NetSim.Shape.Rim rim = new NetSim.Shape.Rim(this.n, this.cells);
            boolean[] hem = rim.hem(this.rest);
            float[] from = (float[])to.clone();
            float[] was = new float[this.n * 3];

            for (int pass = 0; pass <= 16; pass++) {
                if (pass > 0 && pass < 16) {
                    System.arraycopy(to, 0, was, 0, to.length);

                    for (int i = 0; i < this.n; i++) {
                        if (hem[i]) {
                            int a = rim.one[i] * 3;
                            int b = rim.two[i] * 3;

                            for (int q = 0; q < 3; q += 2) {
                                float mean = (was[a + q] - from[a + q] + was[b + q] - from[b + q]) / 2.0F;
                                to[i * 3 + q] = from[i * 3 + q] + (was[i * 3 + q] - from[i * 3 + q] + mean) / 2.0F;
                            }
                        }
                    }
                }

                for (int ix = 0; ix < this.n; ix++) {
                    if (hem[ix]) {
                        float high = now.at(to[ix * 3], to[ix * 3 + 2], g) - t.ground(to[ix * 3], to[ix * 3 + 2], behind[ix]) - level[ix];
                        float steep = (float)Math.hypot(g[1], g[2]);
                        if (steep > 0.3F) {
                            float step = Math.max(-0.4F, Math.min(0.4F, high / steep)) / steep;
                            to[ix * 3] = to[ix * 3] - g[1] * step;
                            to[ix * 3 + 2] = to[ix * 3 + 2] - g[2] * step;
                        }
                    }
                }
            }

            float[] moved = new float[this.n * 3];
            float[] next = new float[this.n * 3];

            for (int ixx = 0; ixx < this.n * 3; ixx++) {
                moved[ixx] = to[ixx] - from[ixx];
            }

            for (int pass = 0; pass < 40; pass++) {
                System.arraycopy(moved, 0, next, 0, moved.length);

                for (int ixx = 0; ixx < this.n; ixx++) {
                    if (!hem[ixx] && rim.met[ixx] != 0) {
                        for (int q = 0; q < 3; q += 2) {
                            float mean = 0.0F;

                            for (int k = 0; k < rim.met[ixx]; k++) {
                                mean += moved[rim.round[ixx][k] * 3 + q] / rim.met[ixx];
                            }

                            next[ixx * 3 + q] = mean * 0.95F;
                        }
                    }
                }

                float[] swap = moved;
                moved = next;
                next = swap;
            }

            for (int ixxx = 0; ixxx < this.n; ixxx++) {
                float x = to[ixxx * 3] = from[ixxx * 3] + moved[ixxx * 3];
                float z = to[ixxx * 3 + 2] = from[ixxx * 3 + 2] + moved[ixxx * 3 + 2];
                float floor = t.ground(x, z, behind[ixxx]) + 0.03F;
                float own = Math.max(-0.4F, Math.min(0.2F, this.rest[ixxx * 3 + 1] - level[ixxx]));
                to[ixxx * 3 + 1] = hem[ixxx] ? floor : Math.max(floor, now.at(x, z, g) + own);
            }

            return to;
        }

        private static void meet(float[] rawA, float[] a, float[] rawB, float[] b) {
            for (int i = 0; i < rawA.length / 2; i++) {
                for (int j = 0; j < rawB.length / 2; j++) {
                    if (Math.abs(rawA[i * 2] - rawB[j * 2]) < 0.02F && Math.abs(rawA[i * 2 + 1] - rawB[j * 2 + 1]) < 0.02F) {
                        for (int q = 0; q < 3; q++) {
                            a[i * 3 + q] = b[j * 3 + q] = (a[i * 3 + q] + b[j * 3 + q]) / 2.0F;
                        }
                    }
                }
            }
        }

        private static void roundHem(float[] rest, int n, int[] cells, float[] field, int fw, float fieldX, float fieldZ, float stepX, float stepZ) {
            NetSim.Shape.Rim rim = new NetSim.Shape.Rim(n, cells);
            int[] one = rim.one;
            int[] two = rim.two;
            int[] count = rim.count;
            int[] met = rim.met;
            int[] ring = new int[n];
            int[][] round = rim.round;
            boolean[] hem = rim.hem(rest);
            Arrays.fill(ring, 99);

            for (int i = 0; i < n; i++) {
                if (hem[i]) {
                    ring[i] = 0;
                }
            }

            for (int pass = 1; pass <= 4; pass++) {
                for (int ix = 0; ix < n; ix++) {
                    for (int k = 0; k < met[ix]; k++) {
                        if (count[ix] == 0 && ring[round[ix][k]] == pass - 1) {
                            ring[ix] = Math.min(ring[ix], pass);
                        }
                    }
                }
            }

            float[] from = new float[rest.length];

            for (int pass = 0; pass < 14; pass++) {
                System.arraycopy(rest, 0, from, 0, rest.length);

                for (int ix = 0; ix < n; ix++) {
                    if (hem[ix]) {
                        for (int q = 0; q < 3; q += 2) {
                            rest[ix * 3 + q] = 0.5F * from[ix * 3 + q] + 0.25F * (from[one[ix] * 3 + q] + from[two[ix] * 3 + q]);
                        }
                    } else if (ring[ix] <= 4) {
                        float pull = 0.6F - 0.12F * ring[ix];

                        for (int q = 0; q < 3; q += 2) {
                            float mean = 0.0F;

                            for (int kx = 0; kx < met[ix]; kx++) {
                                mean += from[round[ix][kx] * 3 + q] / met[ix];
                            }

                            rest[ix * 3 + q] = rest[ix * 3 + q] + (mean - from[ix * 3 + q]) * pull;
                        }
                    }
                }
            }

            float[] on = new float[3];

            for (int ixx = 0; ixx < n; ixx++) {
                if (hem[ixx]) {
                    rest[ixx * 3 + 1] = 0.03F;
                } else if (ring[ixx] <= 4) {
                    rest[ixx * 3 + 1] = sample(field, fw, fieldX, fieldZ, stepX, stepZ, rest[ixx * 3], rest[ixx * 3 + 2], on) ? Math.max(0.03F, on[0]) : 0.03F;
                }
            }
        }

        private static boolean sample(float[] field, int wide, float x0, float z0, float stepX, float stepZ, float x, float z, float[] out) {
            float fx = (x - x0) / stepX;
            float fz = (z - z0) / stepZ;
            int i = (int)Math.floor(fx);
            int j = (int)Math.floor(fz);
            int deep = field.length / wide;
            if (i >= 0 && j >= 0 && i < wide - 1 && j < deep - 1) {
                float a = field[j * wide + i];
                float b = field[j * wide + i + 1];
                float c = field[(j + 1) * wide + i];
                float d = field[(j + 1) * wide + i + 1];
                if (Float.isNaN(a + b + c + d)) {
                    return false;
                } else {
                    float s = fx - i;
                    float t = fz - j;
                    out[0] = (1.0F - s) * (1.0F - t) * a + s * (1.0F - t) * b + (1.0F - s) * t * c + s * t * d;
                    out[1] = ((1.0F - t) * (b - a) + t * (d - c)) / stepX;
                    out[2] = ((1.0F - s) * (c - a) + s * (d - b)) / stepZ;
                    return true;
                }
            } else {
                return false;
            }
        }

        boolean under(float x, float z, float[] out) {
            if (!sample(this.field, this.fieldWide, this.fieldX, this.fieldZ, this.stepX, this.stepZ, x, z, out)) {
                return false;
            } else {
                float height = out[0];
                float sx = 0.0F;
                float sz = 0.0F;
                int met = 0;

                for (int k = 0; k < 9; k++) {
                    if (sample(
                        this.field,
                        this.fieldWide,
                        this.fieldX,
                        this.fieldZ,
                        this.stepX,
                        this.stepZ,
                        x + (k % 3 - 1) * this.stepX,
                        z + (k / 3 - 1) * this.stepZ,
                        out
                    )) {
                        sx += out[1];
                        sz += out[2];
                        met++;
                    }
                }

                out[0] = height;
                out[1] = sx / met;
                out[2] = sz / met;
                return true;
            }
        }

        private static void spread(int[] steps, int[] edges, int[] first, int[] next) {
            int[] queue = new int[steps.length];
            int head = 0;
            int tail = 0;

            for (int i = 0; i < steps.length; i++) {
                if (steps[i] == 0) {
                    queue[tail++] = i;
                }
            }

            while (head < tail) {
                int ix = queue[head++];
                int k = first[ix];

                while (k >= 0) {
                    int other = edges[k ^ 1];
                    if (steps[other] > steps[ix] + 1) {
                        steps[other] = steps[ix] + 1;
                        queue[tail++] = other;
                    }

                    k = next[k];
                }
            }
        }

        static void join(NetSim.Shape a, NetSim.Shape b) {
            meet(a.raw, a.rest, b.raw, b.rest);

            for (NetSim.Shape s : new NetSim.Shape[]{a, b}) {
                for (int e = 0; e < s.lengths.length; e++) {
                    s.lengths[e] = NetSim.dist(s.rest, s.edges[e * 2], s.rest, s.edges[e * 2 + 1]);
                }
            }
        }

        private static void pair(Set<Long> pairs, int a, int b) {
            pairs.add(a < b ? (long)a << 32 | b : (long)b << 32 | a);
        }

        private static void sortEdges(int[] edges, float[] lengths) {
            int m = lengths.length;
            long[] keys = new long[m];

            for (int k = 0; k < m; k++) {
                keys[k] = (long)edges[k * 2] << 32 | edges[k * 2 + 1];
            }

            Long[] order = new Long[m];

            for (int k = 0; k < m; k++) {
                order[k] = (long)k;
            }

            Arrays.sort(order, (a, b) -> Long.compare(keys[(int)a.longValue()], keys[(int)b.longValue()]));
            int[] e = (int[])edges.clone();
            float[] l = (float[])lengths.clone();

            for (int k = 0; k < m; k++) {
                int from = (int)order[k].longValue();
                edges[k * 2] = e[from * 2];
                edges[k * 2 + 1] = e[from * 2 + 1];
                lengths[k] = l[from];
            }
        }

        private static float[] pitch(float[] middles) {
            float[] sorted = (float[])middles.clone();
            Arrays.sort(sorted);
            float widest = 0.0F;

            for (int k = 1; k < sorted.length; k++) {
                widest = Math.max(widest, sorted[k] - sorted[k - 1]);
            }

            if (widest < 0.05F) {
                return null;
            } else {
                float step = widest;

                for (int k = 1; k < sorted.length; k++) {
                    float d = sorted[k] - sorted[k - 1];
                    if (d > widest / 4.0F) {
                        step = Math.min(step, d);
                    }
                }

                float first = 0.0F;
                float last = 0.0F;
                float sum = sorted[0];
                int count = 1;
                int rows = 0;
                int steps = 0;

                for (int kx = 1; kx <= sorted.length; kx++) {
                    if (kx == sorted.length || sorted[kx] - sorted[kx - 1] > 0.4F * step) {
                        float row = sum / count;
                        if (rows++ == 0) {
                            first = row;
                        } else {
                            steps += Math.round((row - last) / step);
                        }

                        last = row;
                        sum = 0.0F;
                        count = 0;
                    }

                    if (kx < sorted.length) {
                        sum += sorted[kx];
                        count++;
                    }
                }

                return steps < 1 ? null : new float[]{(last - first) / steps, first};
            }
        }

        private static final class Heights {
            static final float NONE = -1000000.0F;
            final float x0;
            final float z0;
            final float step;
            final int wide;
            final float[] at;

            Heights(float z, float reach) {
                this(z, reach, 0.15625F);
            }

            Heights(float z, float reach, float step) {
                this.step = step;
                this.wide = 2 * (int)Math.ceil(reach / step) + 1;
                this.x0 = -(this.wide / 2) * step;
                this.z0 = z - this.wide / 2 * step;
                this.at = new float[this.wide * this.wide];
                Arrays.fill(this.at, -1000000.0F);
            }

            void lay(float[] c) {
                this.lay(c, 0, 3, 6);
                this.lay(c, 0, 6, 9);

                for (int k = 0; k < 4; k++) {
                    int a = k * 3;
                    int b = (k + 1) % 4 * 3;
                    this.near(c[a], c[a + 1], c[a + 2]);
                    this.near((c[a] + c[b]) / 2.0F, (c[a + 1] + c[b + 1]) / 2.0F, (c[a + 2] + c[b + 2]) / 2.0F);
                }
            }

            private void near(float x, float y, float z) {
                int i = (int)Math.floor((x - this.x0) / this.step);
                int j = (int)Math.floor((z - this.z0) / this.step);

                for (int k = 0; k < 4; k++) {
                    int a = i + (k & 1);
                    int b = j + (k >> 1);
                    if (a >= 0 && b >= 0 && a < this.wide && b < this.wide) {
                        float dx = this.x0 + a * this.step - x;
                        float dz = this.z0 + b * this.step - z;
                        this.at[b * this.wide + a] = Math.max(this.at[b * this.wide + a], y - 1.6F * (float)Math.sqrt(dx * dx + dz * dz));
                    }
                }
            }

            private void lay(float[] p, int a, int b, int c) {
                float ax = (p[a] - this.x0) / this.step;
                float az = (p[a + 2] - this.z0) / this.step;
                float bx = (p[b] - this.x0) / this.step;
                float bz = (p[b + 2] - this.z0) / this.step;
                float cx = (p[c] - this.x0) / this.step;
                float cz = (p[c + 2] - this.z0) / this.step;
                float area = (bx - ax) * (cz - az) - (cx - ax) * (bz - az);
                if (!(Math.abs(area) < 1.0E-6F)) {
                    int i0 = Math.max(0, (int)Math.ceil(Math.min(ax, Math.min(bx, cx)) - 0.001F));
                    int i1 = Math.min(this.wide - 1, (int)Math.floor(Math.max(ax, Math.max(bx, cx)) + 0.001F));
                    int j0 = Math.max(0, (int)Math.ceil(Math.min(az, Math.min(bz, cz)) - 0.001F));
                    int j1 = Math.min(this.wide - 1, (int)Math.floor(Math.max(az, Math.max(bz, cz)) + 0.001F));

                    for (int j = j0; j <= j1; j++) {
                        for (int i = i0; i <= i1; i++) {
                            float u = ((i - ax) * (cz - az) - (cx - ax) * (j - az)) / area;
                            float v = ((bx - ax) * (j - az) - (i - ax) * (bz - az)) / area;
                            if (u >= -0.001F && v >= -0.001F && u + v <= 1.001F) {
                                float y = p[a + 1] + u * (p[b + 1] - p[a + 1]) + v * (p[c + 1] - p[a + 1]);
                                this.at[j * this.wide + i] = Math.max(this.at[j * this.wide + i], y);
                            }
                        }
                    }
                }
            }

            void edge() {
                float[] laid = (float[])this.at.clone();

                for (int j = 0; j < this.wide; j++) {
                    for (int i = 0; i < this.wide; i++) {
                        if (laid[j * this.wide + i] == -1000000.0F) {
                            float sum = 0.0F;
                            int count = 0;

                            for (int b = Math.max(0, j - 1); b <= Math.min(this.wide - 1, j + 1); b++) {
                                for (int a = Math.max(0, i - 1); a <= Math.min(this.wide - 1, i + 1); a++) {
                                    if (laid[b * this.wide + a] != -1000000.0F) {
                                        sum += laid[b * this.wide + a];
                                        count++;
                                    }
                                }
                            }

                            this.at[j * this.wide + i] = count == 0 ? Float.NaN : sum / count;
                        }
                    }
                }
            }

            void fall() {
                float side = 1.6F * this.step;
                float slant = side * (float)Math.sqrt(2.0);

                for (int sweep = 0; sweep < 2; sweep++) {
                    for (int j = 0; j < this.wide; j++) {
                        for (int i = 0; i < this.wide; i++) {
                            this.from(i, j, i - 1, j, side);
                            this.from(i, j, i, j - 1, side);
                            this.from(i, j, i - 1, j - 1, slant);
                            this.from(i, j, i + 1, j - 1, slant);
                        }
                    }

                    for (int j = this.wide - 1; j >= 0; j--) {
                        for (int i = this.wide - 1; i >= 0; i--) {
                            this.from(i, j, i + 1, j, side);
                            this.from(i, j, i, j + 1, side);
                            this.from(i, j, i + 1, j + 1, slant);
                            this.from(i, j, i - 1, j + 1, slant);
                        }
                    }
                }
            }

            private void from(int i, int j, int i2, int j2, float fall) {
                if (i2 >= 0 && j2 >= 0 && i2 < this.wide && j2 < this.wide) {
                    this.at[j * this.wide + i] = Math.max(this.at[j * this.wide + i], this.at[j2 * this.wide + i2] - fall);
                }
            }

            float at(float x, float z, float[] g) {
                float fx = Math.max(0.0F, Math.min(this.wide - 1.001F, (x - this.x0) / this.step));
                float fz = Math.max(0.0F, Math.min(this.wide - 1.001F, (z - this.z0) / this.step));
                int i = (int)fx;
                int j = (int)fz;
                float a = this.at[j * this.wide + i];
                float b = this.at[j * this.wide + i + 1];
                float c = this.at[(j + 1) * this.wide + i];
                float d = this.at[(j + 1) * this.wide + i + 1];
                float s = fx - i;
                float t = fz - j;
                g[1] = ((1.0F - t) * (b - a) + t * (d - c)) / this.step;
                g[2] = ((1.0F - s) * (c - a) + s * (d - b)) / this.step;
                return (1.0F - s) * (1.0F - t) * a + s * (1.0F - t) * b + (1.0F - s) * t * c + s * t * d;
            }
        }

        private static final class Rim {
            final int[] one;
            final int[] two;
            final int[] count;
            final int[] met;
            final int[][] round;

            Rim(int n, int[] cells) {
                Map<Long, Integer> sides = new HashMap<>();

                for (int cell = 0; cell < cells.length / 4; cell++) {
                    for (int c = 0; c < 4; c++) {
                        int a = cells[cell * 4 + c];
                        int b = cells[cell * 4 + (c + 1) % 4];
                        sides.merge(a < b ? (long)a << 32 | b : (long)b << 32 | a, 1, Integer::sum);
                    }
                }

                this.one = new int[n];
                this.two = new int[n];
                this.count = new int[n];
                this.met = new int[n];
                this.round = new int[n][4];

                for (Entry<Long, Integer> side : sides.entrySet()) {
                    int a = (int)(side.getKey() >> 32);
                    int b = (int)side.getKey().longValue();
                    if (this.met[a] < 4) {
                        this.round[a][this.met[a]++] = b;
                    }

                    if (this.met[b] < 4) {
                        this.round[b][this.met[b]++] = a;
                    }

                    if (side.getValue() == 1) {
                        (this.count[a]++ == 0 ? this.one : this.two)[a] = b;
                        (this.count[b]++ == 0 ? this.one : this.two)[b] = a;
                    }
                }
            }

            boolean[] hem(float[] rest) {
                boolean[] hem = new boolean[this.count.length];

                for (int i = 0; i < hem.length; i++) {
                    hem[i] = this.count[i] == 2 && rest[i * 3 + 1] < 0.75F && rest[this.one[i] * 3 + 1] < 0.75F && rest[this.two[i] * 3 + 1] < 0.75F;
                }

                return hem;
            }
        }

        private static final class Turn {
            final float y;
            final float z;
            final float turn;
            final float sin;
            final float cos;
            final float tipSin;
            final float tipCos;

            Turn(float y, float z, float turn, float tip) {
                this.y = y;
                this.z = z;
                this.turn = turn;
                this.sin = (float)Math.sin(turn);
                this.cos = (float)Math.cos(turn);
                this.tipSin = (float)Math.sin(tip);
                this.tipCos = (float)Math.cos(tip);
            }

            void there(float[] p, int a) {
                float px = p[a];
                float py = p[a + 1] - this.y;
                float pz = p[a + 2] - this.z;
                float up = py * this.tipCos - pz * this.tipSin;
                float back = py * this.tipSin + pz * this.tipCos;
                p[a] = px * this.cos + back * this.sin;
                p[a + 1] = up + this.y;
                p[a + 2] = -px * this.sin + back * this.cos + this.z;
            }

            void back(float[] p, int a) {
                float dx = p[a];
                float dy = p[a + 1] - this.y;
                float dz = p[a + 2] - this.z;
                float px = dx * this.cos - dz * this.sin;
                float back = dx * this.sin + dz * this.cos;
                p[a] = px;
                p[a + 1] = dy * this.tipCos + back * this.tipSin + this.y;
                p[a + 2] = -dy * this.tipSin + back * this.tipCos + this.z;
            }

            float ground(float x, float pz, boolean behind) {
                return behind ? -this.tipSin / this.tipCos * Math.max(0.0F, x * this.sin + (pz - this.z) * this.cos) : 0.0F;
            }
        }
    }
}
