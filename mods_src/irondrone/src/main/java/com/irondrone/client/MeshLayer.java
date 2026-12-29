package com.irondrone.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.irondrone.IronDrone;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

public class MeshLayer<T extends GeoAnimatable> extends GeoRenderLayer<T> {
    private static final Map<String, List<MeshLayer.Mesh>> CACHE = new HashMap<>();
    private static final Map<String, Map<String, List<MeshLayer.Mesh>>> BY_BONE = new HashMap<>();
    private static int generation;
    private static final Set<String> BAKED = Set.of("strela10", "skynex");
    private final String model;
    private Map<String, List<MeshLayer.Mesh>> bones = Map.of();
    private int seen = -1;

    public MeshLayer(GeoRenderer<T> renderer, String model) {
        super(renderer);
        this.model = model;
    }

    public static <T extends GeoAnimatable> MeshLayer<T> unbaked(GeoRenderer<T> renderer) {
        return new MeshLayer<>(renderer, null);
    }

    private static String geoName(ResourceLocation geo) {
        String path = geo.getPath();
        path = path.substring(path.lastIndexOf(47) + 1);
        return path.endsWith(".geo.json") ? path.substring(0, path.length() - ".geo.json".length()) : path;
    }

    static List<MeshLayer.Mesh> meshes(String model) {
        return CACHE.computeIfAbsent(model, MeshLayer::load);
    }

    static Map<String, List<MeshLayer.Mesh>> byBone(String model) {
        return BY_BONE.computeIfAbsent(model, m -> {
            Map<String, List<MeshLayer.Mesh>> out = new HashMap<>();

            for (MeshLayer.Mesh mesh : meshes(m)) {
                out.computeIfAbsent(mesh.bone, k -> new ArrayList<>()).add(mesh);
            }

            return out;
        });
    }

    static void clear() {
        CACHE.clear();
        BY_BONE.clear();
        generation++;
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
        if (this.model == null) {
            if (!BakedModels.available()) {
                List<MeshLayer.Mesh> meshes = bone.isHidden()
                    ? null
                    : byBone(geoName(this.getRenderer().getGeoModel().getModelResource(animatable))).get(bone.getName());
                if (meshes != null) {
                    this.draw(meshes, poseStack, animatable, buffer, packedLight, packedOverlay);
                }
            }
        } else if (!BakedModels.available() || !BAKED.contains(this.model)) {
            if (this.seen != generation) {
                this.bones = byBone(this.model);
                this.seen = generation;
            }

            List<MeshLayer.Mesh> meshes = bone.isHidden() ? null : this.bones.get(bone.getName());
            if (meshes != null) {
                this.draw(meshes, poseStack, animatable, buffer, packedLight, packedOverlay);
            }
        }
    }

    private void draw(List<MeshLayer.Mesh> meshes, PoseStack poseStack, T animatable, VertexConsumer buffer, int packedLight, int packedOverlay) {
        Matrix4f pose = poseStack.last().pose();
        Matrix3f normalMatrix = poseStack.last().normal();
        int color = animatable instanceof Entity e && ThermalSight.signature(e) ? -65281 : -1;
        draw(meshes, pose, normalMatrix, buffer, color, packedLight, packedOverlay);
    }

    static void draw(List<MeshLayer.Mesh> meshes, Matrix4f pose, Matrix3f normalMatrix, VertexConsumer buffer, int color, int packedLight, int packedOverlay) {
        Vector4f pos = new Vector4f();
        Vector3f normal = new Vector3f();

        for (MeshLayer.Mesh mesh : meshes) {
            for (int index : mesh.quads) {
                pose.transform(pos.set(mesh.positions[index * 3], mesh.positions[index * 3 + 1], mesh.positions[index * 3 + 2], 1.0F));
                normalMatrix.transform(normal.set(mesh.normals[index * 3], mesh.normals[index * 3 + 1], mesh.normals[index * 3 + 2]));
                buffer.addVertex(
                    pos.x(),
                    pos.y(),
                    pos.z(),
                    color,
                    mesh.uvs[index * 2],
                    mesh.uvs[index * 2 + 1],
                    packedOverlay,
                    packedLight,
                    normal.x(),
                    normal.y(),
                    normal.z()
                );
            }
        }
    }

    private static List<MeshLayer.Mesh> load(String model) {
        ResourceLocation location = IronDrone.id("meshes/" + model + ".json");
        Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(location);
        return (List<MeshLayer.Mesh>)(resource.isEmpty() ? new ArrayList<>() : read(location, resource.get()));
    }

    static CompletableFuture<Runnable> readAhead(ResourceManager manager, Executor background) {
        return ModelPreload.<List<MeshLayer.Mesh>>each(manager, "meshes", path -> path.endsWith(".json"), MeshLayer::read, background)
            .thenApply(read -> () -> read.forEach((location, meshes) -> {
                String path = location.getPath();
                CACHE.put(path.substring("meshes/".length(), path.length() - ".json".length()), (List<MeshLayer.Mesh>)meshes);
            }));
    }

    private static List<MeshLayer.Mesh> read(ResourceLocation location, Resource resource) {
        List<MeshLayer.Mesh> out = new ArrayList<>();

        try (Reader reader = resource.openAsReader()) {
            JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
            float texWidth = json.get("texture_width").getAsFloat();
            float texHeight = json.get("texture_height").getAsFloat();

            for (JsonElement mesh : json.getAsJsonArray("meshes")) {
                out.add(MeshLayer.Mesh.parse(mesh.getAsJsonObject(), texWidth, texHeight));
            }
        } catch (Exception var11) {
            IronDrone.LOGGER.error("Could not load meshes {}", location, var11);
        }

        return out;
    }

    record Mesh(String bone, float[] positions, float[] normals, float[] uvs, int[] quads) {
        float size() {
            float[] lo = new float[]{Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE};
            float[] hi = new float[]{-Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};

            for (int i = 0; i < this.positions.length; i++) {
                lo[i % 3] = Math.min(lo[i % 3], this.positions[i]);
                hi[i % 3] = Math.max(hi[i % 3], this.positions[i]);
            }

            return Math.max(hi[0] - lo[0], Math.max(hi[1] - lo[1], hi[2] - lo[2]));
        }

        static MeshLayer.Mesh parse(JsonObject json, float texWidth, float texHeight) {
            float[] uvs = floats(json.getAsJsonArray("uvs"), 1.0F);

            for (int i = 0; i < uvs.length; i += 2) {
                uvs[i] /= texWidth;
                uvs[i + 1] = uvs[i + 1] / texHeight;
            }

            JsonArray quadArray = json.getAsJsonArray("quads");
            int[] quads = new int[quadArray.size()];

            for (int i = 0; i < quads.length; i++) {
                quads[i] = quadArray.get(i).getAsInt();
            }

            return new MeshLayer.Mesh(
                json.get("bone").getAsString(), floats(json.getAsJsonArray("positions"), 0.0625F), floats(json.getAsJsonArray("normals"), 1.0F), uvs, quads
            );
        }

        private static float[] floats(JsonArray array, float scale) {
            float[] out = new float[array.size()];

            for (int i = 0; i < out.length; i++) {
                out[i] = array.get(i).getAsFloat() * scale;
            }

            return out;
        }
    }
}
