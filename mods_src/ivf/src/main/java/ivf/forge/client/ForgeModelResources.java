package ivf.forge.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexBuffer.Usage;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import ivf.render.model.ModelAssetCache;
import ivf.render.model.ObjModel;
import ivf.render.scene.RenderAssembly;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

public final class ForgeModelResources {
   private static ForgeModelResources instance;
   private final ModelAssetCache assets = new ModelAssetCache(512);
   private final Map<ObjModel.Mesh, VertexBuffer> buffers = new IdentityHashMap<>();
   private final Map<ForgeModelResources.GroupKey, ObjModel.Mesh> groups = new HashMap<>();
   private long uploadedBytes;
   private long uploads;

   private ForgeModelResources() {
   }

   public static ForgeModelResources get() {
      RenderSystem.assertOnRenderThread();
      if (instance == null) {
         instance = new ForgeModelResources();
      }

      return instance;
   }

   public ObjModel model(String resource) throws IOException {
      RenderSystem.assertOnRenderThread();
      return this.assets
         .get(
            resource,
            name -> new InputStreamReader(Minecraft.getInstance().getResourceManager().getResourceOrThrow(new ResourceLocation(name)).open(), StandardCharsets.UTF_8)
         );
   }

   public VertexBuffer buffer(ObjModel.Mesh mesh) {
      RenderSystem.assertOnRenderThread();
      VertexBuffer existing = this.buffers.get(mesh);
      if (existing != null) {
         return existing;
      } else {
         long bytes = (long)mesh.vertices().size() * DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL.getVertexSize();
         if (this.buffers.size() < 4096 && this.uploadedBytes + bytes <= 134217728L) {
            BufferBuilder builder = new BufferBuilder((int)bytes + DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL.getVertexSize());
            builder.begin(Mode.TRIANGLES, DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL);

            for (ObjModel.Vertex v : mesh.vertices()) {
               builder.vertex(v.position().x(), v.position().y(), v.position().z())
                  .uv((float)v.u(), (float)v.v())
                  .color(255, 255, 255, 255)
                  .normal((float)v.normal().x(), (float)v.normal().y(), (float)v.normal().z())
                  .endVertex();
            }

            VertexBuffer buffer = new VertexBuffer(Usage.STATIC);

            try {
               buffer.bind();
               buffer.upload(builder.end());
            } catch (Error | RuntimeException var11) {
               buffer.close();
               throw var11;
            } finally {
               VertexBuffer.unbind();
            }

            this.buffers.put(mesh, buffer);
            this.uploadedBytes += bytes;
            this.uploads++;
            return buffer;
         } else {
            throw new IllegalStateException("IVF GPU geometry budget exceeded");
         }
      }
   }

   VertexBuffer buffer(List<RenderAssembly.Draw> draws, int from, int to) {
      return this.buffer(this.mesh(draws, from, to));
   }

   ObjModel.Mesh mesh(List<RenderAssembly.Draw> draws, int from, int to) {
      RenderAssembly.Binding first = draws.get(from).binding();
      if (to == from + 1) {
         return first.model().meshes().get(first.mesh());
      } else {
         int[] ids = new int[to - from];

         for (int i = from; i < to; i++) {
            ids[i - from] = draws.get(i).binding().mesh();
         }

         ForgeModelResources.GroupKey key = new ForgeModelResources.GroupKey(first.model(), ids);
         ObjModel.Mesh mesh = this.groups.get(key);
         if (mesh == null) {
            ArrayList<ObjModel.Vertex> vertices = new ArrayList<>();

            for (int id : ids) {
               vertices.addAll(first.model().meshes().get(id).vertices());
            }

            mesh = new ObjModel.Mesh(0, "ivf_batch", "", vertices, ObjModel.boundsOf(vertices.stream().map(ObjModel.Vertex::position).toList()));
            this.groups.put(key, mesh);
         }

         return mesh;
      }
   }

   public long uploads() {
      return this.uploads;
   }

   public long generation() {
      return this.assets.generation();
   }

   public static void reload() {
      RenderSystem.assertOnRenderThread();
      if (instance != null) {
         instance.buffers.values().forEach(VertexBuffer::close);
         instance.buffers.clear();
         instance.uploadedBytes = 0L;
         instance.groups.clear();
         instance.assets.invalidate();
         IvfRenderTypes.invalidate();
         IrisModelDraw.invalidate();
      }
   }

   private static final class GroupKey {
      final ObjModel model;
      final int[] meshes;
      final int hash;

      GroupKey(ObjModel model, int[] meshes) {
         this.model = model;
         this.meshes = meshes;
         this.hash = 31 * System.identityHashCode(model) + Arrays.hashCode(meshes);
      }

      @Override
      public int hashCode() {
         return this.hash;
      }

      @Override
      public boolean equals(Object other) {
         return other instanceof ForgeModelResources.GroupKey g && this.model == g.model && Arrays.equals(this.meshes, g.meshes);
      }
   }
}
