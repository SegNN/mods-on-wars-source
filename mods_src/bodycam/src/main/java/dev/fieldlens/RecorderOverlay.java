package dev.fieldlens;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.opengl.GL11;

public final class RecorderOverlay {
    private static final ResourceLocation ID = new ResourceLocation("fieldlens", "dynamic/recorder");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss 'UTC'", Locale.ROOT).withZone(ZoneOffset.UTC);
    private static DynamicTexture texture;
    private static volatile Font face;
    private static boolean prepared;
    private static long lastWall = -1L;
    private static long lastElapsed = -1L;
    private static int lastSize;
    private static int lastStyle = -1;
    private static int width;
    private static int height;
    private static CompletableFuture<RecorderOverlay.Raster> pending;
    private static volatile boolean failed;
    public static int rasterizations;

    private RecorderOverlay() {
    }

    public static void prepare() {
        if (!prepared) {
            prepared = true;
            CompletableFuture.runAsync(() -> {
                try (InputStream input = RecorderOverlay.class.getResourceAsStream("/assets/fieldlens/font/jetbrains_mono_regular.ttf")) {
                    if (input == null) {
                        throw new IOException("Bundled recorder font missing");
                    }

                    Font loaded = Font.createFont(0, input);
                    Graphics2D warm = new BufferedImage(8, 8, 2).createGraphics();

                    try {
                        warm.setFont(loaded.deriveFont(17.0F));
                        warm.getFontMetrics().stringWidth("REC 00:00:00");
                    } finally {
                        warm.dispose();
                    }

                    face = loaded;
                } catch (Exception var11) {
                    face = new Font("SansSerif", 0, 17);
                    FieldLens.LOG.warn("Using system recorder font", var11);
                }
            });
        }
    }

    public static void draw(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        prepare();
        if (!failed && face != null) {
            long wall = System.currentTimeMillis() / 1000L;
            long elapsed = FieldLens.RECORDING.seconds();
            int size = Compat.clamp(Math.round(mc.getWindow().getHeight() * 17.0F / 1080.0F), 10, 40);
            LensConfig.ProfileSettings settings = FieldLens.settings();
            int style = (settings.overlayDate ? 1 : 0) | (settings.overlayTimer ? 2 : 0) | (settings.overlayRec ? 4 : 0) | (settings.overlayLeft ? 8 : 0);
            if ((style & 7) != 0) {
                try {
                    if (pending != null && pending.isDone()) {
                        RecorderOverlay.Raster raster = pending.join();
                        pending = null;
                        if (raster.size() == size && raster.style() == style) {
                            upload(raster);
                            lastWall = raster.wall();
                            lastElapsed = raster.elapsed();
                            lastSize = raster.size();
                            lastStyle = raster.style();
                        }
                    }

                    if (pending == null && (texture == null || wall != lastWall || elapsed != lastElapsed || size != lastSize || style != lastStyle)) {
                        pending = CompletableFuture.supplyAsync(() -> rasterize(wall, elapsed, size, style));
                    }

                    if (texture == null || lastStyle != style || lastSize != size) {
                        return;
                    }

                    float sx = (float)g.guiWidth() / mc.getWindow().getWidth();
                    float sy = (float)g.guiHeight() / mc.getWindow().getHeight();
                    int margin = Math.max(12, size * 2);
                    g.flush();
                    boolean previousBlend = GL11.glIsEnabled(3042);
                    int srcRgb = GL11.glGetInteger(32969);
                    int dstRgb = GL11.glGetInteger(32968);
                    int srcAlpha = GL11.glGetInteger(32971);
                    int dstAlpha = GL11.glGetInteger(32970);
                    float[] previousColor = (float[])RenderSystem.getShaderColor().clone();
                    RenderSystem.enableBlend();
                    RenderSystem.defaultBlendFunc();
                    RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
                    g.pose().pushPose();

                    try {
                        g.pose().scale(sx, sy, 1.0F);
                        g.blit(
                            ID, settings.overlayLeft ? margin : mc.getWindow().getWidth() - width - margin, margin, 0.0F, 0.0F, width, height, width, height
                        );
                    } finally {
                        g.pose().popPose();
                        g.flush();
                        RenderSystem.blendFuncSeparate(srcRgb, dstRgb, srcAlpha, dstAlpha);
                        if (!previousBlend) {
                            RenderSystem.disableBlend();
                        }

                        RenderSystem.setShaderColor(previousColor[0], previousColor[1], previousColor[2], previousColor[3]);
                    }
                } catch (Exception var22) {
                    failed = true;
                    FieldLens.LOG.warn("Recorder text unavailable", var22);
                }
            }
        }
    }

    private static RecorderOverlay.Raster rasterize(long wall, long elapsed, int size, int style) {
        Font font = face.deriveFont((float)size);
        String date = (style & 1) != 0 ? DATE.format(Instant.ofEpochSecond(wall)) : "";
        String rec = ((style & 4) != 0 ? "REC" : "")
            + ((style & 2) != 0 ? String.format(Locale.ROOT, "  %02d:%02d:%02d", elapsed / 3600L, elapsed / 60L % 60L, elapsed % 60L) : "");
        int w = size * 20;
        int h = size * 3 + 8;
        BufferedImage bitmap = new BufferedImage(w, h, 2);
        Graphics2D ink = bitmap.createGraphics();

        try {
            ink.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            ink.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            ink.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            ink.setFont(font);
            FontMetrics metrics = ink.getFontMetrics();
            String[] lines = date.isEmpty() ? new String[]{rec} : (rec.isEmpty() ? new String[]{date} : new String[]{date, rec});
            int lineHeight = size + 6;
            int baseline = size + 2;

            for (int i = 0; i < lines.length; i++) {
                int x = (style & 8) != 0 ? size + 4 : w - 4 - metrics.stringWidth(lines[i]);
                int y = baseline + i * lineHeight;
                ink.setColor(new Color(0, 0, 0, 100));
                ink.drawString(lines[i], x, y + 1);
                ink.setColor(new Color(240, 243, 238, 238));
                ink.drawString(lines[i], x, y);
                if (lines[i].startsWith("REC") && (style & 4) != 0 && elapsed % 2L == 0L) {
                    int dot = Math.max(6, Math.round(size * 0.37F));
                    ink.setColor(new Color(230, 61, 52, 240));
                    ink.fillOval(x - dot - size / 2, y - size / 2 - dot / 2, dot, dot);
                }
            }
        } finally {
            ink.dispose();
        }

        return new RecorderOverlay.Raster(wall, elapsed, size, style, w, h, bitmap.getRGB(0, 0, w, h, null, 0, w));
    }

    private static void upload(RecorderOverlay.Raster raster) {
        int w = raster.w();
        int h = raster.h();
        int[] argb = raster.argb();
        if (texture == null || width != w || height != h) {
            close();
            width = w;
            height = h;
            texture = new DynamicTexture(w, h, true);
            Minecraft.getInstance().getTextureManager().register(ID, texture);
            texture.setFilter(true, false);
        }

        NativeImage pixels = texture.getPixels();

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                pixels.setPixelRGBA(x, y, argb[y * w + x] & -16711936 | argb[y * w + x] >> 16 & 0xFF | (argb[y * w + x] & 0xFF) << 16);
            }
        }

        texture.upload();
        texture.setFilter(true, false);
        rasterizations++;
    }

    public static void close() {
        if (texture != null) {
            Minecraft.getInstance().getTextureManager().release(ID);
            texture = null;
        }
    }

    private record Raster(long wall, long elapsed, int size, int style, int w, int h, int[] argb) {
    }
}
