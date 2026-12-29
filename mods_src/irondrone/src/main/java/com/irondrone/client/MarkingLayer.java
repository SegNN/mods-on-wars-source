package com.irondrone.client;

import com.irondrone.entity.GroundVehicle;
import com.irondrone.entity.JetWingEntity;
import com.irondrone.entity.Markable;
import com.irondrone.entity.Marking;
import com.irondrone.entity.Markings;
import com.irondrone.entity.Su24mEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import net.minecraft.Util;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

public class MarkingLayer<T extends Entity & GeoAnimatable> extends GeoRenderLayer<T> {
    private static final Map<ModelSurfaces, Map<Marking, MarkingLayer.Laid>> LAID = new WeakHashMap<>();
    private static final Map<Entity, Markings> PREVIEW = new WeakHashMap<>();
    private static final Map<Entity, Long> SETTLING = new WeakHashMap<>();
    @Nullable
    private static Entity captured;
    static final Map<String, Matrix4f> POSES = new HashMap<>();
    @Nullable
    static BakedGeoModel capturedModel;
    @Nullable
    static ResourceLocation capturedTexture;
    @Nullable
    private static Marking ghost;
    @Nullable
    private static Entity ghostOn;
    @Nullable
    private List<MarkingLayer.Laid> drawing;
    @Nullable
    private MarkingLayer.Laid ghostLaid;
    private final Set<String> paintedBones = new HashSet<>();
    private final List<MarkingLayer.Posed> posed = new ArrayList<>();

    public MarkingLayer(GeoRenderer<T> renderer) {
        super(renderer);
    }

    static void preview(Entity vehicle, @Nullable Markings markings) {
        SETTLING.remove(vehicle);
        if (markings == null) {
            PREVIEW.remove(vehicle);
        } else {
            PREVIEW.put(vehicle, markings);
        }
    }

    static void ghost(@Nullable Entity vehicle, @Nullable Marking sign) {
        ghostOn = sign == null ? null : vehicle;
        ghost = sign;
    }

    public static void capture(@Nullable Entity vehicle) {
        captured = vehicle;
        POSES.clear();
        capturedModel = null;
        capturedTexture = null;
    }

    @Nullable
    public static BakedGeoModel capturedModel() {
        return capturedModel;
    }

    @Nullable
    public static ResourceLocation capturedTexture() {
        return capturedTexture;
    }

    @Nullable
    static ModelSurfaces capturedSurfaces() {
        return capturedModel == null ? null : ModelSurfaces.of(capturedModel, capturedTexture);
    }

    public static Markings laidOut(
        BakedGeoModel model,
        @Nullable ResourceLocation texture,
        @Nullable Marking sides,
        @Nullable Marking front,
        @Nullable Marking rear,
        @Nullable Marking top
    ) {
        ModelSurfaces surfaces = ModelSurfaces.of(model, texture);
        List<Marking> out = new ArrayList<>();
        Marking[] signs = new Marking[]{sides, front, rear, top};
        ModelSurfaces.Side[] where = new ModelSurfaces.Side[]{
            ModelSurfaces.Side.LEFT, ModelSurfaces.Side.FRONT, ModelSurfaces.Side.REAR, ModelSurfaces.Side.TOP
        };

        for (int i = 0; i < signs.length; i++) {
            ModelSurfaces.Spot spot = signs[i] == null ? null : surfaces.spot(where[i]);
            if (spot != null) {
                out.add(
                    signs[i]
                        .at(spot.middle().x, spot.middle().y, spot.middle().z, spot.normal().x, spot.normal().y, spot.normal().z)
                        .withSize(Math.min(signs[i].size(), spot.size()))
                        .withMirrored(i == 0)
                );
            }
        }

        return new Markings(out);
    }

    static void clear() {
        LAID.clear();
        MarkingTextures.clear();
        ModelSurfaces.clear();
    }

    static void forgetLaid() {
        LAID.clear();
    }

    static void settle(Entity vehicle) {
        if (PREVIEW.containsKey(vehicle)) {
            SETTLING.put(vehicle, Util.getMillis() + 3000L);
        }
    }

    static Markings shown(Entity entity) {
        Markings own = entity instanceof Markable m ? m.markings() : Markings.EMPTY;
        Markings preview = PREVIEW.get(entity);
        if (preview == null) {
            return own;
        } else {
            Long until = SETTLING.get(entity);
            if (until == null || !preview.equals(own) && Util.getMillis() <= until) {
                return preview;
            } else {
                PREVIEW.remove(entity);
                SETTLING.remove(entity);
                return own;
            }
        }
    }

    static MarkingLayer.Laid laid(ModelSurfaces surfaces, Marking sign) {
        Map<Marking, MarkingLayer.Laid> bySign = LAID.computeIfAbsent(surfaces, k -> new LinkedHashMap<Marking, MarkingLayer.Laid>(16, 0.75F, true) {
            @Override
            protected boolean removeEldestEntry(Entry<Marking, MarkingLayer.Laid> eldest) {
                return this.size() > 256;
            }
        });
        MarkingLayer.Laid laid = bySign.get(sign);
        if (laid == null) {
            MarkingTextures.Picture picture = MarkingTextures.picture(sign.text(), sign.frame(), sign.color());
            laid = new MarkingLayer.Laid(sign, picture, surfaces.paint(sign, picture.aspect()));
            bySign.put(sign, laid);
        }

        return laid;
    }

    private static boolean painted(Entity entity) {
        if (ThermalSight.on()) {
            return false;
        } else {
            return entity instanceof GroundVehicle v && v.isWreck() ? false : !(entity instanceof Su24mEntity jet && jet.isWreck());
        }
    }

    public void preRender(
        PoseStack poseStack,
        T animatable,
        BakedGeoModel bakedModel,
        @Nullable RenderType renderType,
        MultiBufferSource bufferSource,
        @Nullable VertexConsumer buffer,
        float partialTick,
        int packedLight,
        int packedOverlay
    ) {
        this.drawing = null;
        this.ghostLaid = null;
        this.posed.clear();
        this.paintedBones.clear();
        if (painted(animatable)) {
            ResourceLocation texture = this.getRenderer().getTextureLocation(animatable);
            if (animatable == captured) {
                POSES.clear();
                capturedModel = bakedModel;
                capturedTexture = texture;
            }

            boolean ghosted = animatable == ghostOn && ghost != null;
            Markings markings = shown(animatable);
            if (ghosted || !markings.isEmpty()) {
                ModelSurfaces surfaces = ModelSurfaces.of(bakedModel, texture);
                if (ghosted) {
                    this.ghostLaid = laid(surfaces, ghost);
                    this.paintedBones.addAll(this.ghostLaid.byBone().keySet());
                }

                if (!markings.isEmpty()) {
                    List<MarkingLayer.Laid> list = new ArrayList<>(markings.signs().size());

                    for (Marking sign : markings.signs()) {
                        MarkingLayer.Laid laid = laid(surfaces, sign);
                        list.add(laid);
                        this.paintedBones.addAll(laid.byBone().keySet());
                    }

                    this.drawing = list;
                }
            }
        }
    }

    public void renderForBone(
        PoseStack poseStack,
        T animatable,
        GeoBone bone,
        RenderType renderType,
        MultiBufferSource bufferSource,
        VertexConsumer buffer,
        float partialTick,
        int packedLight,
        int packedOverlay
    ) {
        if (!bone.isHidden()) {
            if (animatable == captured) {
                POSES.put(bone.getName(), new Matrix4f(poseStack.last().pose()));
            }

            if (this.paintedBones.contains(bone.getName())) {
                String jet = animatable instanceof Su24mEntity j && j.lostWing() != 0
                    ? j.airframe().id()
                    : (animatable instanceof JetWingEntity wing ? wing.jet() : null);
                boolean byPlace = jet != null && WingCut.byPlace(jet, bone);
                if (jet != null && !byPlace && WingCut.cut(animatable, WingCut.side(jet, bone))) {
                    return;
                }

                this.posed
                    .add(
                        new MarkingLayer.Posed(
                            bone.getName(), new Matrix4f(poseStack.last().pose()), new Matrix3f(poseStack.last().normal()), byPlace ? animatable : null
                        )
                    );
            }
        }
    }

    public void render(
        PoseStack poseStack,
        T animatable,
        BakedGeoModel bakedModel,
        @Nullable RenderType renderType,
        MultiBufferSource bufferSource,
        @Nullable VertexConsumer buffer,
        float partialTick,
        int packedLight,
        int packedOverlay
    ) {
        if (!this.posed.isEmpty()) {
            for (MarkingLayer.Posed bone : this.posed) {
                if (this.drawing != null) {
                    for (MarkingLayer.Laid laid : this.drawing) {
                        draw(laid, laid.picture().type(), -1, bone, bufferSource, packedLight, packedOverlay);
                    }
                }

                if (this.ghostLaid != null) {
                    draw(this.ghostLaid, this.ghostLaid.picture().ghost(), -1694498817, bone, bufferSource, packedLight, packedOverlay);
                }
            }

            this.posed.clear();
        }
    }

    private static void draw(
        MarkingLayer.Laid laid, RenderType type, int argb, MarkingLayer.Posed bone, MultiBufferSource bufferSource, int packedLight, int packedOverlay
    ) {
        float[] corners = laid.byBone().get(bone.bone());
        if (corners != null) {
            Vector4f p = new Vector4f();
            Vector3f n = new Vector3f();
            VertexConsumer out = bufferSource.getBuffer(type);
            int quad = 32;

            for (int i = 0; i < corners.length; i += 8) {
                if (bone.wings() != null
                    && i % quad == 0
                    && i + quad <= corners.length
                    && WingCut.cut(bone.wings(), WingCut.sideAt((corners[i] + corners[i + 16]) / 2.0F))) {
                    i += quad - 8;
                } else {
                    bone.pose().transform(p.set(corners[i], corners[i + 1], corners[i + 2], 1.0F));
                    bone.normal().transform(n.set(corners[i + 5], corners[i + 6], corners[i + 7]));
                    out.addVertex(p.x(), p.y(), p.z(), argb, corners[i + 3], corners[i + 4], packedOverlay, packedLight, n.x(), n.y(), n.z());
                }
            }
        }
    }

    @Nullable
    static String boneOf(ModelSurfaces surfaces, Marking sign) {
        String best = null;
        int most = 0;

        for (Entry<String, float[]> e : laid(surfaces, sign).byBone().entrySet()) {
            if (e.getValue().length > most) {
                most = e.getValue().length;
                best = e.getKey();
            }
        }

        return best;
    }

    private record Laid(Marking sign, MarkingTextures.Picture picture, Map<String, float[]> byBone) {
    }

    private record Posed(String bone, Matrix4f pose, Matrix3f normal, @Nullable Entity wings) {
    }
}
