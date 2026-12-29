package com.irondrone.client;

import com.irondrone.entity.GroundVehicle;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.io.InputStream;
import java.util.Arrays;
import java.util.BitSet;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderStateShard.TextureStateShard;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

public class LampLayers<T extends GroundVehicle & GeoEntity> extends GeoRenderLayer<T> {
    private static final Map<ResourceLocation, Boolean> PRESENT = new HashMap<>();
    private static final Function<ResourceLocation, RenderType> LAMP = Util.memoize(
        mask -> RenderType.create(
            "irondrone_lamp",
            DefaultVertexFormat.NEW_ENTITY,
            Mode.QUADS,
            1536,
            false,
            true,
            CompositeState.builder()
                .setShaderState(RenderStateShard.RENDERTYPE_EYES_SHADER)
                .setTextureState(new TextureStateShard(mask, false, false))
                .setTransparencyState(RenderStateShard.ADDITIVE_TRANSPARENCY)
                .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                .setLayeringState(RenderStateShard.POLYGON_OFFSET_LAYERING)
                .createCompositeState(false)
        )
    );
    private static final Function<ResourceLocation, RenderType> HEAT = Util.memoize(
        texture -> RenderType.create(
            "irondrone_heat",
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
        )
    );
    private final LampLayers.Glow glow;
    @Nullable
    private static ResourceLocation drawing;
    private static final Map<ResourceLocation, LampLayers.Lit> LIT = new HashMap<>();
    private static final String[] LAMP_MASKS = new String[]{"_lamps", "_brake", "_reverse"};
    private static final String[] OTHER_MASKS = new String[]{"_dash", "_searchlight"};

    public LampLayers(GeoRenderer<T> renderer, LampLayers.Glow glow) {
        super(renderer);
        this.glow = glow;
    }

    public void render(
        PoseStack poseStack,
        T animatable,
        BakedGeoModel bakedModel,
        RenderType renderType,
        MultiBufferSource bufferSource,
        VertexConsumer buffer,
        float partialTick,
        int packedLight,
        int packedOverlay
    ) {
        if (!animatable.isWreck()) {
            if (ThermalSight.on()) {
                if (ThermalSight.vehicleRunning(animatable)) {
                    this.heat(poseStack, animatable, bakedModel, bufferSource, partialTick, packedOverlay);
                }
            } else {
                ResourceLocation texture = this.getRenderer().getTextureLocation(animatable);
                if (animatable.lightsOn()) {
                    this.draw(texture, "_lamps", poseStack, animatable, bakedModel, bufferSource, partialTick, packedOverlay);
                }

                if (animatable.braking()) {
                    this.draw(texture, "_brake", poseStack, animatable, bakedModel, bufferSource, partialTick, packedOverlay);
                }

                if (animatable.reversing()) {
                    this.draw(texture, "_reverse", poseStack, animatable, bakedModel, bufferSource, partialTick, packedOverlay);
                }

                if (animatable.dashLit()) {
                    this.draw(texture, "_dash", poseStack, animatable, bakedModel, bufferSource, partialTick, packedOverlay);
                }

                if (animatable.searchlightOn()) {
                    this.draw(texture, "_searchlight", poseStack, animatable, bakedModel, bufferSource, partialTick, packedOverlay);
                }
            }
        }
    }

    private void draw(
        ResourceLocation texture,
        String suffix,
        PoseStack poseStack,
        T animatable,
        BakedGeoModel bakedModel,
        MultiBufferSource bufferSource,
        float partialTick,
        int packedOverlay
    ) {
        ResourceLocation mask = texture.withPath(path -> path.replace(".png", suffix + ".png"));
        if (PRESENT.computeIfAbsent(mask, m -> Minecraft.getInstance().getResourceManager().getResource(m).isPresent())) {
            if (!LIT.computeIfAbsent(mask, LampLayers.Lit::load).dark()) {
                RenderType type = LAMP.apply(mask);
                this.glow.glowing(true);
                drawing = mask;
                this.getRenderer()
                    .reRender(bakedModel, poseStack, bufferSource, animatable, type, bufferSource.getBuffer(type), partialTick, 15728880, packedOverlay, -1);
                this.glow.glowing(false);
                drawing = null;
            }
        }
    }

    static void dash(GeoRenderer<?> renderer, ResourceLocation texture, PoseStack poseStack, GeoBone bone, MultiBufferSource bufferSource, int packedOverlay) {
        ResourceLocation mask = texture.withPath(path -> path.replace(".png", "_dash.png"));
        if (PRESENT.computeIfAbsent(mask, m -> Minecraft.getInstance().getResourceManager().getResource(m).isPresent())
            && !LIT.computeIfAbsent(mask, LampLayers.Lit::load).dark()) {
            drawing = mask;
            renderLit(renderer, poseStack, bone, bufferSource.getBuffer(LAMP.apply(mask)), 15728880, packedOverlay, -1);
            drawing = null;
        }
    }

    private void heat(PoseStack poseStack, T animatable, BakedGeoModel bakedModel, MultiBufferSource bufferSource, float partialTick, int packedOverlay) {
        int marker = ThermalSight.marker(ThermalSight.vehicleHeat(animatable));
        RenderType type = HEAT.apply(ThermalSight.BLANK);
        this.glow.glowing(true);
        drawing = null;
        this.getRenderer()
            .reRender(bakedModel, poseStack, bufferSource, animatable, type, bufferSource.getBuffer(type), partialTick, 15728880, packedOverlay, marker);
        this.glow.glowing(false);
    }

    public static void renderLit(
        GeoRenderer<?> renderer, PoseStack poseStack, GeoBone bone, VertexConsumer buffer, int packedLight, int packedOverlay, int colour
    ) {
        if (!bone.isHidden()) {
            LampLayers.Lit lit = drawing == null ? null : LIT.computeIfAbsent(drawing, LampLayers.Lit::load);

            for (GeoCube cube : bone.getCubes()) {
                if (lit == null || lit.lights(cube)) {
                    poseStack.pushPose();
                    renderer.renderCube(poseStack, cube, buffer, packedLight, packedOverlay, colour);
                    poseStack.popPose();
                }
            }
        }
    }

    public static void clearLit() {
        LIT.clear();
    }

    static CompletableFuture<Runnable> readAhead(ResourceManager manager, Executor background) {
        return ModelPreload.each(manager, "textures/entity", LampLayers::isMask, LampLayers.Lit::read, background)
            .thenApply(read -> () -> LIT.putAll((Map<? extends ResourceLocation, ? extends LampLayers.Lit>)read));
    }

    private static boolean isMask(String path) {
        return Stream.of(LAMP_MASKS, OTHER_MASKS).flatMap(Arrays::stream).anyMatch(suffix -> path.endsWith(suffix + ".png"));
    }

    public static boolean lamp(ResourceLocation texture, GeoCube cube) {
        for (String suffix : LAMP_MASKS) {
            LampLayers.Lit lit = LIT.computeIfAbsent(texture.withPath(path -> path.replace(".png", suffix + ".png")), LampLayers.Lit::load);
            if (lit.on != null && lit.lights(cube)) {
                return true;
            }
        }

        return false;
    }

    public interface Glow {
        void glowing(boolean var1);
    }

    private static final class Lit {
        private final int width;
        private final int height;
        @Nullable
        private final BitSet on;
        private final Map<GeoCube, Boolean> cubes = new IdentityHashMap<>();

        private Lit(int width, int height, @Nullable BitSet on) {
            this.width = width;
            this.height = height;
            this.on = on;
        }

        static LampLayers.Lit load(ResourceLocation mask) {
            Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(mask);
            return resource.isEmpty() ? new LampLayers.Lit(0, 0, null) : read(mask, resource.get());
        }

        static LampLayers.Lit read(ResourceLocation mask, Resource resource) {
            try {
                LampLayers.Lit var12;
                try (InputStream in = resource.open()) {
                    NativeImage image = NativeImage.read(in);

                    try {
                        int[] pixels = image.getPixelsRGBA();
                        BitSet on = new BitSet();

                        for (int i = 0; i < pixels.length; i++) {
                            if (pixels[i] >>> 24 != 0) {
                                on.set(i);
                            }
                        }

                        var12 = new LampLayers.Lit(image.getWidth(), image.getHeight(), on);
                    } catch (Throwable var9) {
                        if (image != null) {
                            try {
                                image.close();
                            } catch (Throwable var8) {
                                var9.addSuppressed(var8);
                            }
                        }

                        throw var9;
                    }

                    if (image != null) {
                        image.close();
                    }
                }

                return var12;
            } catch (Exception var11) {
                return new LampLayers.Lit(0, 0, null);
            }
        }

        boolean dark() {
            return this.on != null && this.on.isEmpty();
        }

        boolean lights(GeoCube cube) {
            return this.on == null || this.cubes.computeIfAbsent(cube, this::scan);
        }

        private boolean scan(GeoCube cube) {
            for (GeoQuad quad : cube.quads()) {
                if (quad != null) {
                    float u0 = 1.0F;
                    float u1 = 0.0F;
                    float v0 = 1.0F;
                    float v1 = 0.0F;

                    for (GeoVertex v : quad.vertices()) {
                        u0 = Math.min(u0, v.texU());
                        u1 = Math.max(u1, v.texU());
                        v0 = Math.min(v0, v.texV());
                        v1 = Math.max(v1, v.texV());
                    }

                    int x0 = Math.max(0, (int)Math.floor(u0 * this.width));
                    int x1 = Math.min(this.width, Math.max(x0 + 1, (int)Math.ceil(u1 * this.width)));
                    int y0 = Math.max(0, (int)Math.floor(v0 * this.height));
                    int y1 = Math.min(this.height, Math.max(y0 + 1, (int)Math.ceil(v1 * this.height)));

                    for (int y = y0; y < y1; y++) {
                        int next = this.on.nextSetBit(y * this.width + x0);
                        if (next >= 0 && next < y * this.width + x1) {
                            return true;
                        }
                    }
                }
            }

            return false;
        }
    }
}
