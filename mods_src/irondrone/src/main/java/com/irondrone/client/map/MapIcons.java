package com.irondrone.client.map;

import com.irondrone.IronDrone;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.CompletableFuture;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.MipmapGenerator;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

public final class MapIcons {
    private static final ResourceLocation ATLAS = IronDrone.id("textures/gui/map_icons.png");
    private static final int COLUMNS = 8;
    private static final int ROWS = (MapIcons.Icon.values().length + 8 - 1) / 8;
    private static final int MIP_LEVELS = 4;
    private static boolean registered;
    private static boolean ready;
    public static final float OPERATOR_SCALE = 1.0F;

    private MapIcons() {
    }

    static void warm() {
        if (!registered) {
            registered = true;
            Minecraft.getInstance().getTextureManager().register(ATLAS, new MapIcons.Mipmapped(ATLAS));
        }
    }

    public static void draw(GuiGraphics g, MapIcons.Icon icon, float cx, float cy, float size) {
        draw(g, icon, cx, cy, size, 0.0F, -1);
    }

    public static void draw(GuiGraphics g, MapIcons.Icon icon, float cx, float cy, float size, float degrees, int argb) {
        warm();
        if (ready) {
            g.flush();
            int cell = icon.ordinal();
            float u0 = cell % 8 / 8.0F;
            float v0 = (float)(cell / 8) / ROWS;
            float step = 0.125F;
            float stepV = 1.0F / ROWS;
            float h = size / 2.0F;
            float rad = degrees * (float) (Math.PI / 180.0);
            float cos = Mth.cos(rad) * h;
            float sin = Mth.sin(rad) * h;
            RenderSystem.setShaderTexture(0, ATLAS);
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            Matrix4f m = g.pose().last().pose();
            BufferBuilder b = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            b.addVertex(m, cx - cos + sin, cy - sin - cos, 0.0F).setUv(u0, v0).setColor(argb);
            b.addVertex(m, cx - cos - sin, cy - sin + cos, 0.0F).setUv(u0, v0 + stepV).setColor(argb);
            b.addVertex(m, cx + cos - sin, cy + sin + cos, 0.0F).setUv(u0 + step, v0 + stepV).setColor(argb);
            b.addVertex(m, cx + cos + sin, cy + sin - cos, 0.0F).setUv(u0 + step, v0).setColor(argb);
            BufferUploader.drawWithShader(b.buildOrThrow());
            RenderSystem.disableBlend();
        }
    }

    public static MapIcons.Icon[] operator(int unit) {
        return switch (unit) {
            case 1 -> new MapIcons.Icon[]{MapIcons.Icon.YOLKA_OPERATOR_TOP, MapIcons.Icon.YOLKA_OPERATOR_TOP_GLOW};
            case 2 -> new MapIcons.Icon[]{MapIcons.Icon.IGLA_GUNNER_TOP, MapIcons.Icon.IGLA_GUNNER_TOP_GLOW};
            case 3 -> new MapIcons.Icon[]{MapIcons.Icon.STINGER_GUNNER_TOP, MapIcons.Icon.STINGER_GUNNER_TOP_GLOW};
            case 4 -> new MapIcons.Icon[]{MapIcons.Icon.M2_GUNNER_TOP, MapIcons.Icon.M2_GUNNER_TOP_GLOW};
            case 5 -> new MapIcons.Icon[]{MapIcons.Icon.HILUX_M2_TOP, MapIcons.Icon.HILUX_M2_TOP_GLOW};
            default -> new MapIcons.Icon[]{MapIcons.Icon.OPERATOR_TOP, MapIcons.Icon.OPERATOR_TOP_GLOW};
        };
    }

    public static boolean upright(int unit) {
        return unit != 5;
    }

    public static MapIcons.Icon[] flying(String type) {
        return switch (type) {
            case "banderol" -> new MapIcons.Icon[]{MapIcons.Icon.BANDEROL, MapIcons.Icon.BANDEROL_GLOW};
            case "storm_shadow" -> new MapIcons.Icon[]{MapIcons.Icon.STORM_SHADOW, MapIcons.Icon.STORM_SHADOW_GLOW};
            case "taurus" -> new MapIcons.Icon[]{MapIcons.Icon.TAURUS, MapIcons.Icon.TAURUS_GLOW};
            case "neptune" -> new MapIcons.Icon[]{MapIcons.Icon.NEPTUNE, MapIcons.Icon.NEPTUNE_GLOW};
            case "kh101" -> new MapIcons.Icon[]{MapIcons.Icon.KH101, MapIcons.Icon.KH101_GLOW};
            case "atacms" -> new MapIcons.Icon[]{MapIcons.Icon.ATACMS, MapIcons.Icon.ATACMS_GLOW};
            case "iskander" -> new MapIcons.Icon[]{MapIcons.Icon.ISKANDER_MISSILE, MapIcons.Icon.ISKANDER_MISSILE_GLOW};
            case "fp5" -> new MapIcons.Icon[]{MapIcons.Icon.FP5, MapIcons.Icon.FP5_GLOW};
            case "geran4" -> new MapIcons.Icon[]{MapIcons.Icon.GERAN4, MapIcons.Icon.GERAN4_GLOW};
            case "geran5" -> new MapIcons.Icon[]{MapIcons.Icon.GERAN5, MapIcons.Icon.GERAN5_GLOW};
            case "fp1" -> new MapIcons.Icon[]{MapIcons.Icon.FP1, MapIcons.Icon.FP1_GLOW};
            case "fp2" -> new MapIcons.Icon[]{MapIcons.Icon.FP2, MapIcons.Icon.FP2_GLOW};
            case "hornet" -> new MapIcons.Icon[]{MapIcons.Icon.HORNET, MapIcons.Icon.HORNET_GLOW};
            case "p1_sun" -> new MapIcons.Icon[]{MapIcons.Icon.P1_SUN, MapIcons.Icon.P1_SUN_GLOW};
            case "yolka" -> new MapIcons.Icon[]{MapIcons.Icon.YOLKA, MapIcons.Icon.YOLKA_GLOW};
            case "lancet" -> new MapIcons.Icon[]{MapIcons.Icon.LANCET, MapIcons.Icon.LANCET_GLOW};
            case "orion" -> new MapIcons.Icon[]{MapIcons.Icon.ORION, MapIcons.Icon.ORION_GLOW};
            case "mq9" -> new MapIcons.Icon[]{MapIcons.Icon.MQ9, MapIcons.Icon.MQ9_GLOW};
            case "su24m" -> new MapIcons.Icon[]{MapIcons.Icon.SU24M_TOP, MapIcons.Icon.SU24M_TOP_GLOW};
            case "su25" -> new MapIcons.Icon[]{MapIcons.Icon.SU25_TOP, MapIcons.Icon.SU25_TOP_GLOW};
            case "tu95ms" -> new MapIcons.Icon[]{MapIcons.Icon.TU95MS_TOP, MapIcons.Icon.TU95MS_TOP_GLOW};
            case "mig29" -> new MapIcons.Icon[]{MapIcons.Icon.MIG29_TOP, MapIcons.Icon.MIG29_TOP_GLOW};
            case "f16" -> new MapIcons.Icon[]{MapIcons.Icon.F16_TOP, MapIcons.Icon.F16_TOP_GLOW};
            default -> new MapIcons.Icon[]{MapIcons.Icon.GERAN2, MapIcons.Icon.GERAN2_GLOW};
        };
    }

    public static MapIcons.Icon[] jammer(String kind) {
        return switch (kind) {
            case "repellent" -> new MapIcons.Icon[]{MapIcons.Icon.REPELLENT_TOP, MapIcons.Icon.REPELLENT_TOP_GLOW};
            case "pole21" -> new MapIcons.Icon[]{MapIcons.Icon.POLE21_TOP, MapIcons.Icon.POLE21_TOP_GLOW};
            default -> new MapIcons.Icon[]{MapIcons.Icon.TRENCH_JAMMER_TOP, MapIcons.Icon.TRENCH_JAMMER_TOP_GLOW};
        };
    }

    public static MapIcons.Icon[] radar(byte type) {
        return switch (type) {
            case 1 -> new MapIcons.Icon[]{MapIcons.Icon.KASTA_TOP, MapIcons.Icon.KASTA_TOP_GLOW};
            case 2 -> new MapIcons.Icon[]{MapIcons.Icon.S300_RADAR_TOP, MapIcons.Icon.S300_RADAR_TOP_GLOW};
            case 3 -> new MapIcons.Icon[]{MapIcons.Icon.PATRIOT_RADAR_TOP, MapIcons.Icon.PATRIOT_RADAR_TOP_GLOW};
            default -> new MapIcons.Icon[]{MapIcons.Icon.TRML_TOP, MapIcons.Icon.TRML_TOP_GLOW};
        };
    }

    public static float jammerScale(String kind) {
        return switch (kind) {
            case "repellent" -> 1.0F;
            case "pole21" -> 0.7F;
            default -> 0.5F;
        };
    }

    public static int alpha(int rgb, float a) {
        return Mth.clamp(Math.round(a * 255.0F), 0, 255) << 24 | rgb & 16777215;
    }

    public static enum Icon {
        UNIT_PLATE,
        UNIT_RIM,
        STRELA,
        GEPARD,
        GERAN2,
        GERAN4,
        BANDEROL,
        GERAN2_GLOW,
        GERAN4_GLOW,
        BANDEROL_GLOW,
        DIVE,
        HOSTILE,
        PLAYER,
        LAUNCH_PLATE,
        LAUNCH_RIM,
        LAUNCH,
        WAYPOINT_PLATE,
        WAYPOINT_RIM,
        TARGET,
        HIT,
        RING,
        GLOW,
        GERAN5,
        GERAN5_GLOW,
        ORION,
        ORION_GLOW,
        MQ9,
        MQ9_GLOW,
        STRELA10_TOP,
        STRELA10_TOP_GLOW,
        GEPARD_TOP,
        GEPARD_TOP_GLOW,
        SKYNEX_TOP,
        SKYNEX_TOP_GLOW,
        DERIVATSIYA_TOP,
        DERIVATSIYA_TOP_GLOW,
        KP_TOP,
        KP_TOP_GLOW,
        KASTA_TOP,
        KASTA_TOP_GLOW,
        TRML_TOP,
        TRML_TOP_GLOW,
        CONTAINER_CAMO_TOP,
        CONTAINER_CAMO_TOP_GLOW,
        FP2,
        FP2_GLOW,
        LEAD,
        LEAD_FAR,
        LEAD_HALO,
        LEAD_DOT,
        HORNET,
        HORNET_GLOW,
        LANCET,
        LANCET_GLOW,
        HIMARS_TOP,
        HIMARS_TOP_GLOW,
        TORNADO_TOP,
        TORNADO_TOP_GLOW,
        AKATSIYA_TOP,
        AKATSIYA_TOP_GLOW,
        M109_TOP,
        M109_TOP_GLOW,
        TOR_TOP,
        TOR_TOP_GLOW,
        ROLAND_TOP,
        ROLAND_TOP_GLOW,
        PZH2000_TOP,
        PZH2000_TOP_GLOW,
        PANTSIR_TOP,
        PANTSIR_TOP_GLOW,
        SHILKA_TOP,
        SHILKA_TOP_GLOW,
        TUNGUSKA_TOP,
        TUNGUSKA_TOP_GLOW,
        REPELLENT_TOP,
        REPELLENT_TOP_GLOW,
        POLE21_TOP,
        POLE21_TOP_GLOW,
        TRENCH_JAMMER_TOP,
        TRENCH_JAMMER_TOP_GLOW,
        AVENGER_TOP,
        AVENGER_TOP_GLOW,
        STORM_SHADOW,
        STORM_SHADOW_GLOW,
        SU24M_TOP,
        SU24M_TOP_GLOW,
        FP5,
        FP5_GLOW,
        TAURUS,
        TAURUS_GLOW,
        KH101,
        KH101_GLOW,
        TOS2_TOP,
        TOS2_TOP_GLOW,
        MAN_KP_TOP,
        MAN_KP_TOP_GLOW,
        HEMTT_KP_TOP,
        HEMTT_KP_TOP_GLOW,
        SU25_TOP,
        SU25_TOP_GLOW,
        TU95MS_TOP,
        TU95MS_TOP_GLOW,
        BUK_TOP,
        BUK_TOP_GLOW,
        BUK_M3_TOP,
        BUK_M3_TOP_GLOW,
        IRIS_T_TOP,
        IRIS_T_TOP_GLOW,
        S300_TOP,
        S300_TOP_GLOW,
        S300_RADAR_TOP,
        S300_RADAR_TOP_GLOW,
        ISKANDER_TOP,
        ISKANDER_TOP_GLOW,
        PATRIOT_TOP,
        PATRIOT_TOP_GLOW,
        PATRIOT_RADAR_TOP,
        PATRIOT_RADAR_TOP_GLOW,
        ATACMS,
        ATACMS_GLOW,
        ISKANDER_MISSILE,
        ISKANDER_MISSILE_GLOW,
        NEPTUNE_TOP,
        NEPTUNE_TOP_GLOW,
        NEPTUNE,
        NEPTUNE_GLOW,
        P1_SUN,
        P1_SUN_GLOW,
        OPERATOR_TOP,
        OPERATOR_TOP_GLOW,
        YOLKA,
        YOLKA_GLOW,
        IGLA_GUNNER_TOP,
        IGLA_GUNNER_TOP_GLOW,
        STINGER_GUNNER_TOP,
        STINGER_GUNNER_TOP_GLOW,
        OSA_TOP,
        OSA_TOP_GLOW,
        FP1,
        FP1_GLOW,
        HILUX_M2_TOP,
        HILUX_M2_TOP_GLOW,
        MIG29_TOP,
        MIG29_TOP_GLOW,
        F16_TOP,
        F16_TOP_GLOW,
        YOLKA_OPERATOR_TOP,
        YOLKA_OPERATOR_TOP_GLOW,
        M2_GUNNER_TOP,
        M2_GUNNER_TOP_GLOW;
    }

    private static final class Mipmapped extends AbstractTexture {
        private final ResourceLocation location;
        private int reads;

        Mipmapped(ResourceLocation location) {
            this.location = location;
        }

        public void load(ResourceManager manager) {
            int read = ++this.reads;
            CompletableFuture.<NativeImage[]>supplyAsync(() -> this.read(manager), Util.backgroundExecutor()).thenAcceptAsync(levels -> {
                if (levels != null) {
                    if (read == this.reads) {
                        this.upload(levels);
                        MapIcons.ready = true;
                    } else {
                        for (NativeImage level : levels) {
                            level.close();
                        }
                    }
                }
            }, Minecraft.getInstance());
        }

        @Nullable
        private NativeImage[] read(ResourceManager manager) {
            try {
                NativeImage[] var3;
                try (InputStream in = manager.open(this.location)) {
                    var3 = MipmapGenerator.generateMipLevels(new NativeImage[]{NativeImage.read(in)}, 4);
                }

                return var3;
            } catch (RuntimeException | IOException var7) {
                IronDrone.LOGGER.warn("Could not read the map icons", var7);
                return null;
            }
        }

        private void upload(NativeImage[] levels) {
            TextureUtil.prepareImage(this.getId(), 4, levels[0].getWidth(), levels[0].getHeight());

            for (int i = 0; i < levels.length; i++) {
                levels[i].upload(i, 0, 0, 0, 0, levels[i].getWidth(), levels[i].getHeight(), true, true, true, true);
            }
        }
    }
}
