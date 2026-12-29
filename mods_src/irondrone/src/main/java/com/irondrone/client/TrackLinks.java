package com.irondrone.client;

import com.irondrone.entity.GroundVehicle;
import com.irondrone.entity.Suspension;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;

final class TrackLinks {
    private static final double SLACK = 0.004;
    private static final double MAX_SAG = 2.5;
    private static final double SAG_SHARE = 0.15;
    private static final float NEAR = 48.0F;

    private TrackLinks() {
    }

    static void draw(
        PoseStack pose, VertexConsumer buffer, TrackLinks.Skin skin, List<TrackLinks.Wheel> wheels, float x0, float x1, double run, int light, int overlay
    ) {
        draw(pose, buffer, skin, wheels, List.of(), x0, x1, run, light, overlay);
    }

    static void draw(
        PoseStack pose,
        VertexConsumer buffer,
        TrackLinks.Skin skin,
        List<TrackLinks.Wheel> wheels,
        List<double[]> ground,
        float x0,
        float x1,
        double run,
        int light,
        int overlay
    ) {
        double made = (new TrackLinks.Course(wheels, true)).length;
        int links = Math.max(8, 2 * (int)Math.round(made / (2.0 * skin.pitch())));
        TrackLinks.Course course = new TrackLinks.Course(onGround(wheels, ground, skin.thick() / 2.0), false);
        List<double[]> points = course.points(made * 1.004 - course.length);
        int n = points.size();
        double[] at = new double[n + 1];

        for (int i = 1; i <= n; i++) {
            double[] a = points.get(i - 1);
            double[] b = points.get(i % n);
            at[i] = at[i - 1] + Math.hypot(b[0] - a[0], b[1] - a[1]);
        }

        double pitch = at[n] / links;
        double turns = run / skin.pitch();
        double whole = Math.floor(turns);
        double offset = (turns - whole) * pitch;
        double[] jz = new double[links];
        double[] jy = new double[links];
        int seg = 0;

        for (int k = 0; k < links; k++) {
            double s = offset + k * pitch;

            while (seg < n - 1 && at[seg + 1] < s) {
                seg++;
            }

            double[] a = points.get(seg);
            double[] b = points.get((seg + 1) % n);
            double t = (s - at[seg]) / Math.max(1.0E-6, at[seg + 1] - at[seg]);
            jz[k] = Mth.lerp(t, a[0], b[0]);
            jy[k] = Mth.lerp(t, a[1], b[1]);
        }

        double[] tz = new double[links];
        double[] ty = new double[links];
        double[] oz = new double[links];
        double[] oy = new double[links];

        for (int k = 0; k < links; k++) {
            int next = (k + 1) % links;
            double dz = jz[next] - jz[k];
            double dy = jy[next] - jy[k];
            double len = Math.max(1.0E-6, Math.hypot(dz, dy));
            tz[k] = dz / len;
            ty[k] = dy / len;
        }

        double h = skin.thick() / 2.0;

        for (int k = 0; k < links; k++) {
            int prev = (k + links - 1) % links;
            double mz = ty[prev] + ty[k];
            double my = -tz[prev] - tz[k];
            double len = Math.hypot(mz, my);
            if (len < 1.0E-6) {
                mz = ty[k];
                my = -tz[k];
                len = 1.0;
            }

            mz /= len;
            my /= len;
            double mitre = h / Math.max(0.5, mz * ty[k] - my * tz[k]);
            oz[k] = mz * mitre;
            oy[k] = my * mitre;
        }

        Matrix4f m = pose.last().pose();
        Matrix3f nm = pose.last().normal();
        long first = (long)whole;
        float tw = skin.texWidth();
        float th = skin.texHeight();
        float tu0 = skin.treadU0() / tw;
        float tu1 = skin.treadU1() / tw;
        float tv0 = skin.treadV0() / th;
        float tv1 = skin.treadV1() / th;
        float su0 = skin.sideU0() / tw;
        float su1 = skin.sideU1() / tw;
        float sv0 = skin.sideV0() / th;
        float sv1 = skin.sideV1() / th;
        double thick = skin.thick();

        for (int k = 0; k < links; k++) {
            int next = (k + 1) % links;
            double nz = ty[k];
            double ny = -tz[k];
            int colour = (k - first & 1L) == 0L ? -1 : -3618616;
            double[] bi = new double[]{jz[k] - oz[k], jy[k] - oy[k]};
            double[] bo = new double[]{jz[k] + oz[k], jy[k] + oy[k]};
            double[] fi = new double[]{jz[next] - oz[next], jy[next] - oy[next]};
            double[] fo = new double[]{jz[next] + oz[next], jy[next] + oy[next]};
            face(
                m,
                nm,
                buffer,
                colour,
                light,
                overlay,
                (float)nz,
                (float)ny,
                0.0F,
                new float[]{x0, x1, x1, x0},
                new double[][]{bo, bo, fo, fo},
                tu0,
                tv0,
                tu1,
                tv1
            );
            face(
                m,
                nm,
                buffer,
                colour,
                light,
                overlay,
                (float)(-nz),
                (float)(-ny),
                0.0F,
                new float[]{x0, x0, x1, x1},
                new double[][]{bi, fi, fi, bi},
                tu0,
                tv0,
                tu1,
                tv1
            );
            face(m, nm, buffer, colour, light, overlay, 0.0F, 0.0F, 1.0F, new float[]{x1, x1, x1, x1}, new double[][]{bi, bo, fo, fi}, su0, sv0, su1, sv1);
            face(m, nm, buffer, colour, light, overlay, 0.0F, 0.0F, -1.0F, new float[]{x0, x0, x0, x0}, new double[][]{bi, fi, fo, bo}, su0, sv0, su1, sv1);
            grouser(
                m,
                nm,
                buffer,
                skin,
                x0 + 0.5F,
                x1 - 0.5F,
                (jz[k] + jz[next]) / 2.0 + nz * thick * 0.55,
                (jy[k] + jy[next]) / 2.0 + ny * thick * 0.55,
                tz[k],
                ty[k],
                nz,
                ny,
                pitch * 0.14,
                Math.min(0.45, thick * 0.2),
                -6645094,
                light,
                overlay
            );
        }
    }

    private static void grouser(
        Matrix4f m,
        Matrix3f nm,
        VertexConsumer buffer,
        TrackLinks.Skin skin,
        float x0,
        float x1,
        double z,
        double y,
        double tz,
        double ty,
        double nz,
        double ny,
        double half,
        double h,
        int colour,
        int light,
        int overlay
    ) {
        double[][] c = new double[4][];
        int idx = 0;

        for (int along = -1; along <= 1; along += 2) {
            for (int across = -1; across <= 1; across += 2) {
                c[idx++] = new double[]{z + tz * half * along + nz * h * across, y + ty * half * along + ny * h * across};
            }
        }

        float tw = skin.texWidth();
        float th = skin.texHeight();
        float tu0 = skin.treadU0() / tw;
        float tu1 = skin.treadU1() / tw;
        float tv0 = skin.treadV0() / th;
        float tv1 = skin.treadV1() / th;
        float su0 = skin.sideU0() / tw;
        float su1 = skin.sideU1() / tw;
        float sv0 = skin.sideV0() / th;
        float sv1 = skin.sideV1() / th;
        face(
            m,
            nm,
            buffer,
            colour,
            light,
            overlay,
            (float)nz,
            (float)ny,
            0.0F,
            new float[]{x0, x1, x1, x0},
            new double[][]{c[1], c[1], c[3], c[3]},
            tu0,
            tv0,
            tu1,
            tv1
        );
        face(m, nm, buffer, colour, light, overlay, 0.0F, 0.0F, 1.0F, new float[]{x1, x1, x1, x1}, new double[][]{c[0], c[1], c[3], c[2]}, su0, sv0, su1, sv1);
        face(m, nm, buffer, colour, light, overlay, 0.0F, 0.0F, -1.0F, new float[]{x0, x0, x0, x0}, new double[][]{c[0], c[2], c[3], c[1]}, su0, sv0, su1, sv1);
        face(
            m,
            nm,
            buffer,
            colour,
            light,
            overlay,
            (float)tz,
            (float)ty,
            0.0F,
            new float[]{x0, x1, x1, x0},
            new double[][]{c[2], c[2], c[3], c[3]},
            su0,
            sv0,
            su1,
            sv1
        );
        face(
            m,
            nm,
            buffer,
            colour,
            light,
            overlay,
            (float)(-tz),
            (float)(-ty),
            0.0F,
            new float[]{x0, x0, x1, x1},
            new double[][]{c[0], c[1], c[1], c[0]},
            su0,
            sv0,
            su1,
            sv1
        );
    }

    private static void face(
        Matrix4f m,
        Matrix3f nm,
        VertexConsumer buffer,
        int colour,
        int light,
        int overlay,
        float nz,
        float ny,
        float nx,
        float[] xs,
        double[][] zy,
        float u0,
        float v0,
        float u1,
        float v1
    ) {
        Vector3f n = nm.transform(new Vector3f(nx, ny, nz));
        float[][] uv = new float[][]{{u0, v0}, {u1, v0}, {u1, v1}, {u0, v1}};
        Vector4f p = new Vector4f();

        for (int i = 0; i < 4; i++) {
            m.transform(p.set(xs[i] / 16.0F, (float)zy[i][1] / 16.0F, (float)zy[i][0] / 16.0F, 1.0F));
            buffer.addVertex(p.x(), p.y(), p.z(), colour, uv[i][0], uv[i][1], overlay, light, n.x(), n.y(), n.z());
        }
    }

    private static List<TrackLinks.Wheel> onGround(List<TrackLinks.Wheel> wheels, List<double[]> ground, double half) {
        if (ground.isEmpty()) {
            return wheels;
        } else {
            int n = wheels.size();
            List<TrackLinks.Wheel> out = new ArrayList<>(n + 8);

            for (int i = 0; i < n; i++) {
                TrackLinks.Wheel a = wheels.get(i);
                TrackLinks.Wheel b = wheels.get((i + 1) % n);
                out.add(a);
                if (!(b.z() - a.z() < 0.5)) {
                    List<double[]> points = new ArrayList<>();

                    for (double[] g : ground) {
                        if (g[0] > a.z() + 0.25 && g[0] < b.z() - 0.25) {
                            points.add(new double[]{g[0], g[1] + half});
                        }
                    }

                    if (!points.isEmpty()) {
                        points.sort(Comparator.comparingDouble(px -> px[0]));
                        points.add(0, new double[]{a.z(), a.y() - a.r()});
                        points.add(new double[]{b.z(), b.y() - b.r()});
                        List<double[]> over = new ArrayList<>();

                        for (double[] p : points) {
                            while (over.size() >= 2 && turn(over.get(over.size() - 2), over.get(over.size() - 1), p) >= -0.05) {
                                over.remove(over.size() - 1);
                            }

                            over.add(p);
                        }

                        for (int k = 1; k < over.size() - 1; k++) {
                            out.add(new TrackLinks.Wheel(over.get(k)[0], over.get(k)[1], 0.0));
                        }
                    }
                }
            }

            return out;
        }
    }

    private static double turn(double[] o, double[] a, double[] b) {
        return (a[0] - o[0]) * (b[1] - o[1]) - (a[1] - o[1]) * (b[0] - o[0]);
    }

    static List<double[]> ground(GroundVehicle v, boolean right, float partialTick) {
        Suspension s = v.suspension;
        int side = right ? 1 : 0;
        if (s.trackGround != null && s.trackGroundCount != null && side < s.trackGround.length && s.trackGroundCount[side] != 0) {
            double[] g = s.trackGround[side];
            int n = s.trackGroundCount[side];
            Vec3 o = v.getPosition(partialTick).add(0.0, v.heaveOffset(partialTick), 0.0);
            Quaternionf undo = new Quaternionf()
                .rotationY((180.0F - Mth.rotLerp(partialTick, v.yRotO, v.getYRot())) * (float) (Math.PI / 180.0))
                .rotateX(Mth.lerp(partialTick, v.pitchO, v.pitch) * (float) (Math.PI / 180.0))
                .rotateZ(Mth.lerp(partialTick, v.rollO, v.roll) * (float) (Math.PI / 180.0))
                .conjugate();
            List<double[]> out = new ArrayList<>(n);
            Vector3f m = new Vector3f();

            for (int i = 0; i < n; i++) {
                undo.transform(m.set((float)(g[3 * i] - o.x), (float)(g[3 * i + 1] - o.y), (float)(g[3 * i + 2] - o.z)));
                out.add(new double[]{m.z * 16.0F, m.y * 16.0F});
            }

            return out;
        } else {
            return List.of();
        }
    }

    public static boolean near(PoseStack poseStack) {
        Matrix4f m = poseStack.last().pose();
        return MarkingViewport.drawing() || m.m30() * m.m30() + m.m31() * m.m31() + m.m32() * m.m32() < 2304.0F;
    }

    private static final class Course {
        final int n;
        final double[] wz;
        final double[] wy;
        final double[] wr;
        final double[] nz;
        final double[] ny;
        final double[] az;
        final double[] ay;
        final double[] bz;
        final double[] by;
        final double[] from;
        final double[] sweep;
        final double[] run;
        final double length;

        Course(List<TrackLinks.Wheel> wheels, boolean rest) {
            this.n = wheels.size();
            this.wz = new double[this.n];
            this.wy = new double[this.n];
            this.wr = new double[this.n];
            this.nz = new double[this.n];
            this.ny = new double[this.n];
            this.az = new double[this.n];
            this.ay = new double[this.n];
            this.bz = new double[this.n];
            this.by = new double[this.n];
            this.from = new double[this.n];
            this.sweep = new double[this.n];
            this.run = new double[this.n];

            for (int i = 0; i < this.n; i++) {
                TrackLinks.Wheel w = wheels.get(i);
                this.wz[i] = w.z();
                this.wy[i] = rest ? w.rest() : w.y();
                this.wr[i] = w.r();
            }

            for (int i = 0; i < this.n; i++) {
                int j = (i + 1) % this.n;
                double dz = this.wz[j] - this.wz[i];
                double dy = this.wy[j] - this.wy[i];
                double len = Math.max(1.0E-6, Math.sqrt(dz * dz + dy * dy));
                double ux = dz / len;
                double uy = dy / len;
                double py = -ux;
                double c = Mth.clamp((this.wr[i] - this.wr[j]) / len, -1.0, 1.0);
                double s = Math.sqrt(1.0 - c * c);
                this.nz[i] = c * ux + s * uy;
                this.ny[i] = c * uy + s * py;
            }

            double total = 0.0;

            for (int i = 0; i < this.n; i++) {
                int p = (i + this.n - 1) % this.n;
                double a0 = Math.atan2(this.ny[p], this.nz[p]);
                double a1 = Math.atan2(this.ny[i], this.nz[i]);
                double turn = a1 - a0;
                turn -= (Math.PI * 2) * Math.floor(turn / (Math.PI * 2));
                if (turn > Math.PI * 3.0 / 2.0) {
                    double back = (Math.PI * 2) - turn;
                    double mid = a0 - back / 2.0;
                    double reach = this.wr[i] / Math.cos(back / 2.0);
                    this.az[i] = this.bz[i] = this.wz[i] + Math.cos(mid) * reach;
                    this.ay[i] = this.by[i] = this.wy[i] + Math.sin(mid) * reach;
                } else {
                    this.az[i] = this.wz[i] + this.nz[p] * this.wr[i];
                    this.ay[i] = this.wy[i] + this.ny[p] * this.wr[i];
                    this.bz[i] = this.wz[i] + this.nz[i] * this.wr[i];
                    this.by[i] = this.wy[i] + this.ny[i] * this.wr[i];
                    this.from[i] = a0;
                    this.sweep[i] = turn;
                    total += turn * this.wr[i];
                }
            }

            for (int ix = 0; ix < this.n; ix++) {
                int j = (ix + 1) % this.n;
                this.run[ix] = Math.hypot(this.az[j] - this.bz[ix], this.ay[j] - this.by[ix]);
                total += this.run[ix];
            }

            this.length = total;
        }

        List<double[]> points(double slack) {
            double upper = 0.0;

            for (int i = 0; i < this.n; i++) {
                if (this.ny[i] > 0.6 && this.run[i] > 2.0) {
                    upper += this.run[i];
                }
            }

            List<double[]> points = new ArrayList<>();

            for (int ix = 0; ix < this.n; ix++) {
                if (this.sweep[ix] > 0.0) {
                    int steps = Math.max(1, (int)Math.ceil(this.sweep[ix] * this.wr[ix]));

                    for (int k = 0; k <= steps; k++) {
                        double a = this.from[ix] + this.sweep[ix] * k / steps;
                        points.add(new double[]{this.wz[ix] + Math.cos(a) * this.wr[ix], this.wy[ix] + Math.sin(a) * this.wr[ix]});
                    }
                } else {
                    points.add(new double[]{this.az[ix], this.ay[ix]});
                }

                int j = (ix + 1) % this.n;
                double sag = 0.0;
                if (slack > 0.0 && this.ny[ix] > 0.6 && this.run[ix] > 2.0) {
                    sag = Math.min(Math.sqrt(3.0 * this.run[ix] * slack * this.run[ix] / upper / 8.0), Math.min(2.5, 0.15 * this.run[ix]));
                }

                int runs = (int)Math.ceil(this.run[ix]);

                for (int k = 1; k < runs; k++) {
                    double t = (double)k / runs;
                    double hang = 4.0 * sag * t * (1.0 - t);
                    points.add(
                        new double[]{Mth.lerp(t, this.bz[ix], this.az[j]) - this.nz[ix] * hang, Mth.lerp(t, this.by[ix], this.ay[j]) - this.ny[ix] * hang}
                    );
                }
            }

            return points;
        }
    }

    record Skin(
        double thick,
        double pitch,
        int texWidth,
        int texHeight,
        float treadU0,
        float treadV0,
        float treadU1,
        float treadV1,
        float sideU0,
        float sideV0,
        float sideU1,
        float sideV1
    ) {
    }

    record Wheel(double z, double y, double r, double rest) {
        Wheel(double z, double y, double r) {
            this(z, y, r, y);
        }
    }
}
