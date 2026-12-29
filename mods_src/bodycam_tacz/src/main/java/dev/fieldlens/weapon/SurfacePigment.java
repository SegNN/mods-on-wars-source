package dev.fieldlens.weapon;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class SurfacePigment {
    private static final Map<SpriteContents, SurfacePigment.Pixels> CACHE = new LinkedHashMap<SpriteContents, SurfacePigment.Pixels>(64, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Entry<SpriteContents, SurfacePigment.Pixels> e) {
            return this.size() > 128;
        }
    };
    private final List<SurfacePigment.Layer> layers = new ArrayList<>();
    private final Vec3 u;
    private final Vec3 v;
    private final BlockPos block;
    private final BlockState state;
    private final int fallback;
    public final ImpactAppearance.Material material;

    public static void clearCache() {
        CACHE.clear();
    }

    public Vec3 grain() {
        if (this.state.hasProperty(RotatedPillarBlock.AXIS)) {
            return switch ((Axis)this.state.getValue(RotatedPillarBlock.AXIS)) {
                case X -> new Vec3(1.0, 0.0, 0.0);
                case Y -> new Vec3(0.0, 1.0, 0.0);
                case Z -> new Vec3(0.0, 0.0, 1.0);
                default -> throw new IncompatibleClassChangeError();
            };
        } else {
            return this.state.getBlock() instanceof FenceBlock ? new Vec3(0.0, 1.0, 0.0) : this.u;
        }
    }

    private static SurfacePigment.Pixels pixels(SpriteContents contents) {
        SurfacePigment.Pixels old = CACHE.get(contents);
        if (old != null) {
            return old;
        } else {
            NativeImage image = contents.getOriginalImage();
            int w = Math.min(32, contents.width());
            int h = Math.min(32, contents.height());
            int[] rgba = new int[w * h];

            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    rgba[y * w + x] = image.getPixelRGBA(
                        Math.min(contents.width() - 1, (int)((x + 0.5) * contents.width() / w)),
                        Math.min(contents.height() - 1, (int)((y + 0.5) * contents.height() / h))
                    );
                }
            }

            SurfacePigment.Pixels p = new SurfacePigment.Pixels(rgba, w, h);
            CACHE.put(contents, p);
            return p;
        }
    }

    public SurfacePigment(BlockPos block, BlockState state, Direction face, Vec3 u, Vec3 v, Vec3 n, double plane) {
        this.block = block;
        this.state = state;
        this.u = u;
        this.v = v;
        this.material = ImpactAppearance.material(state);
        Minecraft mc = Minecraft.getInstance();
        int mapped = state.getMapColor(mc.level, block).col;
        this.fallback = mapped != 0
            ? mapped
            : (int)(this.material.red * 255.0F) << 16 | (int)(this.material.green * 255.0F) << 8 | (int)(this.material.blue * 255.0F);
        BakedModel model = mc.getBlockRenderer().getBlockModel(state);
        RandomSource random = RandomSource.create(state.getSeed(block));
        ArrayList<BakedQuad> quads = new ArrayList<>(model.getQuads(state, face, random));
        quads.addAll(model.getQuads(state, null, RandomSource.create(state.getSeed(block))));

        for (BakedQuad quad : quads) {
            if (quad.getDirection() == face && this.layers.size() < 24) {
                int[] data = quad.getVertices();
                int stride = data.length / 4;
                Vec3 p = position(data, 0).add(Vec3.atLowerCornerOf(block));
                Vec3 a = position(data, stride).subtract(position(data, 0));
                Vec3 b = position(data, stride * 3).subtract(position(data, 0));
                if (!(Math.abs(n.dot(p) - plane) > 0.002) && !(Math.abs(n.dot(a)) > 0.002) && !(Math.abs(n.dot(b)) > 0.002)) {
                    TextureAtlasSprite sprite = quad.getSprite();
                    double du = sprite.getU1() - sprite.getU0();
                    double dv = sprite.getV1() - sprite.getV0();
                    double tu = (Float.intBitsToFloat(data[4]) - sprite.getU0()) / du;
                    double tv = (Float.intBitsToFloat(data[5]) - sprite.getV0()) / dv;
                    double au = (Float.intBitsToFloat(data[stride + 4]) - Float.intBitsToFloat(data[4])) / du;
                    double av = (Float.intBitsToFloat(data[stride + 5]) - Float.intBitsToFloat(data[5])) / dv;
                    double bu = (Float.intBitsToFloat(data[stride * 3 + 4]) - Float.intBitsToFloat(data[4])) / du;
                    double bv = (Float.intBitsToFloat(data[stride * 3 + 5]) - Float.intBitsToFloat(data[5])) / dv;
                    int tint = quad.isTinted() ? mc.getBlockColors().getColor(state, mc.level, block, quad.getTintIndex()) : 16777215;
                    this.layers
                        .add(
                            new SurfacePigment.Layer(
                                p.dot(u),
                                p.dot(v),
                                a.dot(u),
                                a.dot(v),
                                b.dot(u),
                                b.dot(v),
                                tu,
                                tv,
                                au,
                                av,
                                bu,
                                bv,
                                pixels(sprite.contents()),
                                tint
                            )
                        );
                }
            }
        }
    }

    public List<DecalGeometry.Rect> bounds() {
        ArrayList<DecalGeometry.Rect> out = new ArrayList<>();

        for (SurfacePigment.Layer l : this.layers) {
            double[] x = new double[]{l.x, l.x + l.ax, l.x + l.bx, l.x + l.ax + l.bx};
            double[] y = new double[]{l.y, l.y + l.ay, l.y + l.by, l.y + l.ay + l.by};
            out.add(
                new DecalGeometry.Rect(
                    Arrays.stream(x).min().orElse(0.0),
                    Arrays.stream(y).min().orElse(0.0),
                    Arrays.stream(x).max().orElse(0.0),
                    Arrays.stream(y).max().orElse(0.0)
                )
            );
        }

        return out;
    }

    private static Vec3 position(int[] a, int i) {
        return new Vec3(Float.intBitsToFloat(a[i]), Float.intBitsToFloat(a[i + 1]), Float.intBitsToFloat(a[i + 2]));
    }

    public float[] sample(Vec3 point) {
        float r = (this.fallback >> 16 & 0xFF) / 255.0F;
        float g = (this.fallback >> 8 & 0xFF) / 255.0F;
        float b = (this.fallback & 0xFF) / 255.0F;
        double x = point.dot(this.u);
        double y = point.dot(this.v);

        for (SurfacePigment.Layer l : this.layers) {
            double det = l.ax * l.by - l.ay * l.bx;
            if (!(Math.abs(det) < 1.0E-10)) {
                double px = x - l.x;
                double py = y - l.y;
                double s = (px * l.by - py * l.bx) / det;
                double t = (l.ax * py - l.ay * px) / det;
                if (!(s < -0.001) && !(s > 1.001) && !(t < -0.001) && !(t > 1.001)) {
                    SurfacePigment.Pixels p = l.pixels;
                    int ix = Math.max(0, Math.min(p.w - 1, (int)((l.tu + l.au * s + l.bu * t) * p.w)));
                    int iy = Math.max(0, Math.min(p.h - 1, (int)((l.tv + l.av * s + l.bv * t) * p.h)));
                    int color = p.rgba[iy * p.w + ix];
                    float alpha = (color >>> 24) / 255.0F;
                    float cr = (color & 0xFF) / 255.0F * (l.tint >> 16 & 0xFF) / 255.0F;
                    float cg = (color >> 8 & 0xFF) / 255.0F * (l.tint >> 8 & 0xFF) / 255.0F;
                    float cb = (color >> 16 & 0xFF) / 255.0F * (l.tint & 0xFF) / 255.0F;
                    r += (cr - r) * alpha;
                    g += (cg - g) * alpha;
                    b += (cb - b) * alpha;
                }
            }
        }

        return new float[]{r, g, b};
    }

    public ImpactAppearance.Material at(Vec3 point, float[] colour) {
        return this.material;
    }

    private record Layer(
        double x,
        double y,
        double ax,
        double ay,
        double bx,
        double by,
        double tu,
        double tv,
        double au,
        double av,
        double bu,
        double bv,
        SurfacePigment.Pixels pixels,
        int tint
    ) {
    }

    private record Pixels(int[] rgba, int w, int h) {
    }
}
