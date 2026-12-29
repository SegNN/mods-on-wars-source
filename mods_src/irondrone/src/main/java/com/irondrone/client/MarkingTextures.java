package com.irondrone.client;

import com.irondrone.IronDrone;
import com.irondrone.entity.Marking;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderStateShard.TextureStateShard;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

final class MarkingTextures {
    static final ResourceLocation GLYPHS = IronDrone.id("textures/markings/glyphs.png");
    static final ResourceLocation EMBLEMS = IronDrone.id("textures/markings/emblems.png");
    static final int CELL = 32;
    static final int EMBLEM_CELL = 48;
    static final int COLUMNS = 16;
    private static final int CAP_TOP = 4;
    private static final int CAP = 24;
    private static final int GAP = 3;
    private static final int STROKE = 4;
    private static final int CLEAR = 4;
    private static final int EMPTY = 24;
    @Nullable
    private static MarkingTextures.Sheet glyphs;
    @Nullable
    private static MarkingTextures.Sheet emblems;
    private static boolean sheetsTried;
    private static final Map<String, MarkingTextures.Picture> PICTURES = new HashMap<>();
    private static int made;

    private MarkingTextures() {
    }

    static MarkingTextures.Picture picture(String text, int frame, int color) {
        String key = frame + "|" + Integer.toHexString(color & 16777215) + "|" + text;
        MarkingTextures.Picture p = PICTURES.get(key);
        if (p == null) {
            if (PICTURES.size() >= 400) {
                MarkingLayer.forgetLaid();
                clear();
            }

            p = make(text, frame, color);
            PICTURES.put(key, p);
        }

        return p;
    }

    static int[] sheetSizes() {
        loadSheets();
        return new int[]{
            glyphs == null ? 512 : glyphs.image().getWidth(),
            glyphs == null ? 256 : glyphs.image().getHeight(),
            emblems == null ? 768 : emblems.image().getWidth(),
            emblems == null ? 192 : emblems.image().getHeight()
        };
    }

    static void clear() {
        TextureManager textures = Minecraft.getInstance().getTextureManager();

        for (MarkingTextures.Picture p : PICTURES.values()) {
            textures.release(p.texture());
        }

        PICTURES.clear();

        for (MarkingTextures.Sheet sheet : new MarkingTextures.Sheet[]{glyphs, emblems}) {
            if (sheet != null) {
                sheet.image().close();
            }
        }

        emblems = null;
        glyphs = null;
        sheetsTried = false;
    }

    private static void loadSheets() {
        if (!sheetsTried) {
            sheetsTried = true;
            glyphs = load(GLYPHS, 32, Marking.GLYPHS.length());
            emblems = load(EMBLEMS, 48, Marking.COLOURED.length());
        }
    }

    @Nullable
    private static MarkingTextures.Sheet load(ResourceLocation location, int cell, int count) {
        NativeImage image;
        try (InputStream in = Minecraft.getInstance().getResourceManager().open(location)) {
            image = NativeImage.read(in);
        } catch (Exception var13) {
            IronDrone.LOGGER.error("Could not load the marking sheet {}", location, var13);
            return null;
        }

        int[] first = new int[count];
        int[] last = new int[count];

        for (int i = 0; i < count; i++) {
            first[i] = -1;
            last[i] = -1;
            int cx = i % 16 * cell;
            int cy = i / 16 * cell;
            if (cy + cell <= image.getHeight()) {
                for (int x = 0; x < cell; x++) {
                    for (int y = 0; y < cell; y++) {
                        if (alpha(image.getPixelRGBA(cx + x, cy + y)) > 127) {
                            if (first[i] < 0) {
                                first[i] = x;
                            }

                            last[i] = x;
                            break;
                        }
                    }
                }
            }
        }

        return new MarkingTextures.Sheet(image, cell, first, last);
    }

    private static int alpha(int abgr) {
        return abgr >>> 24;
    }

    private static MarkingTextures.Picture make(String text, int frame, int color) {
        loadSheets();
        boolean coloured = false;

        for (int k = 0; k < text.length(); k++) {
            coloured |= Marking.COLOURED.indexOf(text.charAt(k)) >= 0;
        }

        int scale = coloured ? 2 : 1;
        List<MarkingTextures.Piece> pieces = new ArrayList<>();
        int textW = 0;

        for (int k = 0; k < text.length(); k++) {
            char c = text.charAt(k);
            int g = Marking.GLYPHS.indexOf(c);
            int e = Marking.COLOURED.indexOf(c);
            MarkingTextures.Piece piece = null;
            if (g >= 0 && glyphs != null && glyphs.first()[g] >= 0) {
                piece = new MarkingTextures.Piece(glyphs, g, scale, -4 * scale);
            } else if (e >= 0 && emblems != null && emblems.first()[e] >= 0) {
                piece = new MarkingTextures.Piece(emblems, e, 1, 0);
            }

            if (piece != null) {
                textW += (pieces.isEmpty() ? 0 : 3 * scale) + piece.width();
                pieces.add(piece);
            }
        }

        int top = 0;
        int bottom = 24 * scale - 1;

        for (MarkingTextures.Piece p : pieces) {
            MarkingTextures.Sheet sh = p.sheet();

            for (int y = 0; y < sh.cell(); y++) {
                for (int x = sh.first()[p.index()]; x <= sh.last()[p.index()]; x++) {
                    if (sh.at(p.index(), x, y)) {
                        top = Math.min(top, y * p.scale() + p.rowShift());
                        bottom = Math.max(bottom, (y + 1) * p.scale() - 1 + p.rowShift());
                        break;
                    }
                }
            }
        }

        int stroke = 4 * scale;
        int clear = 4 * scale;
        int h = bottom - top + 1;
        int w = Math.max(textW, pieces.isEmpty() ? 0 : 1);
        int inner = Math.max(w, pieces.isEmpty() ? 24 * scale : 0);
        double cy;
        int width;
        int height;
        double cx;
        switch (frame) {
            case 1: {
                int side = Math.max(inner, h) + 2 * (clear + stroke);
                height = side;
                width = side;
                cx = side / 2.0;
                cy = side / 2.0;
                break;
            }
            case 2: {
                int d = (int)Math.ceil(Math.sqrt((double)inner * inner + (double)h * h)) + 2 * (2 * scale + stroke);
                height = d;
                width = d;
                cx = d / 2.0;
                cy = d / 2.0;
                break;
            }
            case 3:
            case 4: {
                double sideIn = inner + 2 * clear + (clear + h) * 2 / Math.sqrt(3.0);
                double side = sideIn + 2 * stroke * Math.sqrt(3.0);
                width = (int)Math.ceil(side);
                height = (int)Math.ceil(side * Math.sqrt(3.0) / 2.0);
                cx = width / 2.0;
                double base = stroke + clear + h / 2.0;
                cy = frame == 3 ? height - base : base;
                break;
            }
            case 5: {
                double aIn = (inner + h) / 2.0 + clear;
                int d = (int)Math.ceil(2.0 * (aIn + stroke * Math.sqrt(2.0)));
                height = d;
                width = d;
                cx = d / 2.0;
                cy = d / 2.0;
                break;
            }
            default:
                width = Math.max(w, 1);
                height = h;
                cx = width / 2.0;
                cy = h / 2.0;
        }

        int paint = 0xFF000000 | (color & 0xFF) << 16 | (color >> 8 & 0xFF) << 8 | color >> 16 & 0xFF;
        int[] sharp = new int[width * height];

        for (int y = 0; y < height; y++) {
            for (int xx = 0; xx < width; xx++) {
                if (inFrame(frame, xx + 0.5, y + 0.5, width, height, stroke)) {
                    sharp[y * width + xx] = paint;
                }
            }
        }

        int x0 = (int)Math.round(cx - w / 2.0);
        int y0 = (int)Math.round(cy - h / 2.0);
        int at = 0;

        for (MarkingTextures.Piece p : pieces) {
            MarkingTextures.Sheet sh = p.sheet();
            int i = p.index();
            int f = sh.first()[i];
            int k = p.scale();

            for (int xxx = f; xxx <= sh.last()[i]; xxx++) {
                for (int y = 0; y < sh.cell(); y++) {
                    int texel = sh.texel(i, xxx, y);
                    if (alpha(texel) > 127) {
                        int value = sh == emblems ? texel | 0xFF000000 : paint;

                        for (int dx = 0; dx < k; dx++) {
                            for (int dy = 0; dy < k; dy++) {
                                int px = x0 + at + (xxx - f) * k + dx;
                                int py = y0 + y * k + dy + p.rowShift() - top;
                                if (px >= 0 && py >= 0 && px < width && py < height) {
                                    sharp[py * width + px] = value;
                                }
                            }
                        }
                    }
                }
            }

            at += p.width() + 3 * scale;
        }

        return texture(sharp, width, height, (frame + "|" + text).hashCode());
    }

    private static MarkingTextures.Picture texture(int[] sharp, int width, int height, int seed) {
        int pad = 1;
        NativeImage image = new NativeImage(width + 2 * pad, height + 2 * pad, true);
        image.fillRect(0, 0, image.getWidth(), image.getHeight(), 0);

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int c = sharp[y * width + x];
                if (c != 0) {
                    double f = grain(x, y, seed);
                    image.setPixelRGBA(x + pad, y + pad, 0xFF000000 | channel(c >> 16 & 0xFF, f) << 16 | channel(c >> 8 & 0xFF, f) << 8 | channel(c & 0xFF, f));
                }
            }
        }

        DynamicTexture texture = new DynamicTexture(image);
        ResourceLocation location = IronDrone.id("dynamic/marking_" + made++);
        Minecraft.getInstance().getTextureManager().register(location, texture);
        return new MarkingTextures.Picture(location, image.getWidth(), image.getHeight(), paint(location), ghost(location));
    }

    private static int channel(int v, double f) {
        return Math.min(255, (int)Math.round(v * f));
    }

    private static double grain(int x, int y, int seed) {
        return 0.94 + 0.06 * mottle(x * 0.35, y * 0.35, seed) + 0.035 * (hash(x, y, seed ^ 1540483477) - 0.5);
    }

    private static double hash(int x, int y, int seed) {
        int h = x * 374761393 + y * 668265263 + seed * -2048144789;
        h = (h ^ h >>> 13) * 1274126177;
        return ((h ^ h >>> 16) & 16777215) / 1.6777215E7;
    }

    private static double mottle(double x, double y, int seed) {
        int xi = (int)Math.floor(x);
        int yi = (int)Math.floor(y);
        double xf = x - xi;
        double yf = y - yi;
        double u = xf * xf * (3.0 - 2.0 * xf);
        double v = yf * yf * (3.0 - 2.0 * yf);
        double a = hash(xi, yi, seed);
        double b = hash(xi + 1, yi, seed);
        double c = hash(xi, yi + 1, seed);
        double d = hash(xi + 1, yi + 1, seed);
        return a + (b - a) * u + (c - a) * v + (a - b - c + d) * u * v;
    }

    private static boolean inFrame(int frame, double x, double y, int w, int h, int stroke) {
        switch (frame) {
            case 1:
                return x < stroke || y < stroke || x > w - stroke || y > h - stroke;
            case 2:
                double r = w / 2.0;
                double d = Math.hypot(x - r, y - r);
                return d <= r && d >= r - stroke;
            case 3:
            case 4:
                double yy = frame == 3 ? y : h - y;
                double half = yy / h * (w / 2.0);
                boolean outer = yy >= 0.0 && yy <= h && Math.abs(x - w / 2.0) <= half;
                double inTop = 2 * stroke;
                double inBase = h - stroke;
                double halfIn = (yy - inTop) / (h - 3 * stroke) * (w / 2.0 - stroke * Math.sqrt(3.0));
                boolean in = yy >= inTop && yy <= inBase && Math.abs(x - w / 2.0) <= halfIn;
                return outer && !in;
            case 5:
                double a = w / 2.0;
                double dx = Math.abs(x - a);
                double dy = Math.abs(y - a);
                double aIn = a - stroke * Math.sqrt(2.0);
                return dx + dy <= a && dx + dy >= aIn;
            default:
                return false;
        }
    }

    private static RenderType ghost(ResourceLocation texture) {
        return RenderType.create(
            "irondrone_marking_ghost",
            DefaultVertexFormat.NEW_ENTITY,
            Mode.QUADS,
            1536,
            true,
            true,
            CompositeState.builder()
                .setShaderState(RenderStateShard.RENDERTYPE_ENTITY_TRANSLUCENT_SHADER)
                .setTextureState(new TextureStateShard(texture, false, false))
                .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                .setCullState(RenderStateShard.NO_CULL)
                .setLightmapState(RenderStateShard.LIGHTMAP)
                .setOverlayState(RenderStateShard.OVERLAY)
                .setLayeringState(RenderStateShard.POLYGON_OFFSET_LAYERING)
                .createCompositeState(false)
        );
    }

    private static RenderType paint(ResourceLocation texture) {
        return RenderType.create(
            "irondrone_marking",
            DefaultVertexFormat.NEW_ENTITY,
            Mode.QUADS,
            1536,
            true,
            false,
            CompositeState.builder()
                .setShaderState(RenderStateShard.RENDERTYPE_ENTITY_CUTOUT_NO_CULL_SHADER)
                .setTextureState(new TextureStateShard(texture, false, false))
                .setTransparencyState(RenderStateShard.NO_TRANSPARENCY)
                .setCullState(RenderStateShard.NO_CULL)
                .setLightmapState(RenderStateShard.LIGHTMAP)
                .setOverlayState(RenderStateShard.OVERLAY)
                .setLayeringState(RenderStateShard.POLYGON_OFFSET_LAYERING)
                .createCompositeState(true)
        );
    }

    record Picture(ResourceLocation texture, int width, int height, RenderType type, RenderType ghost) {
        float aspect() {
            return (float)this.width / this.height;
        }
    }

    private record Piece(MarkingTextures.Sheet sheet, int index, int scale, int rowShift) {
        int width() {
            return (this.sheet.last()[this.index] - this.sheet.first()[this.index] + 1) * this.scale;
        }
    }

    private record Sheet(NativeImage image, int cell, int[] first, int[] last) {
        boolean at(int i, int x, int y) {
            return MarkingTextures.alpha(this.texel(i, x, y)) > 127;
        }

        int texel(int i, int x, int y) {
            return this.image.getPixelRGBA(i % 16 * this.cell + x, i / 16 * this.cell + y);
        }
    }
}
