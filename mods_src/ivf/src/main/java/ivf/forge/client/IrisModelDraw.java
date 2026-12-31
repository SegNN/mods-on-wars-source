package ivf.forge.client;

import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.BufferBuilder.RenderedBuffer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.blaze3d.vertex.VertexBuffer.Usage;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import ivf.forge.aircraft.ah1z.client.Ah1zThermal;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.render.model.ObjModel;
import ivf.render.scene.RenderAssembly;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.slf4j.LoggerFactory;

final class IrisModelDraw {
   private static final Map<RenderAssembly.Material, RenderType> TYPES = new HashMap<>();
   private static final Matrix4f VIEW = new Matrix4f();
   private static final Matrix3f NORMAL = new Matrix3f();
   private static final Quaternionf ROTATION = new Quaternionf();
   private static final boolean VBO = !"false".equals(System.getProperty("ivf.packVbo"));
   private static final Map<ObjModel.Mesh, VertexBuffer> STATIC = new IdentityHashMap<>();
   private static final Matrix4f MODEL_VIEW = new Matrix4f();
   private static final Matrix4f INVERSE = new Matrix4f();
   private static final Matrix3f MODEL_NORMAL = new Matrix3f();
   private static long staticBytes;
   private static boolean broken;
   static long staticDraws;
   private static BufferBuilder builder;
   private static final Matrix4f IDENTITY = new Matrix4f();
   private static final Matrix3f UPRIGHT = new Matrix3f();
   private static final boolean TREADS = !"false".equals(System.getProperty("ivf.treadRows"));
   private static final int ROW_LEAST = 24;
   private static final int ROW_STILL = 12;
   private static final long ROW_IDLE = 4000L;
   private static final long ROW_BYTES = 100663296L;
   private static final Map<RenderAssembly.Binding, IrisModelDraw.Row> ROWS = new IdentityHashMap<>();
   private static long rowBytes;
   private static long rowsSwept;
   static long rowDraws;
   static final int LIGHT = 4;

   private IrisModelDraw() {
   }

   static void invalidate() {
      TYPES.clear();
      STATIC.values().forEach(VertexBuffer::close);
      STATIC.clear();
      staticBytes = 0L;
      ROWS.values().forEach(IrisModelDraw.Row::close);
      ROWS.clear();
      rowBytes = 0L;
   }

   private static VertexBuffer buffer(ObjModel.Mesh mesh) {
      VertexBuffer existing = STATIC.get(mesh);
      if (existing != null) {
         return existing;
      } else {
         List<ObjModel.Vertex> vertices = mesh.vertices();
         if (staticBytes > 268435456L) {
            return null;
         } else {
            BufferBuilder builder = builder();
            builder.begin(Mode.QUADS, DefaultVertexFormat.NEW_ENTITY);
            write(builder, mesh, IDENTITY, UPRIGHT);
            RenderedBuffer rendered = builder.end();
            if (rendered.drawState().format() == DefaultVertexFormat.NEW_ENTITY) {
               rendered.release();
               return null;
            } else {
               staticBytes = staticBytes + rendered.vertexBuffer().remaining();
               VertexBuffer buffer = upload(rendered);
               STATIC.put(mesh, buffer);
               return buffer;
            }
         }
      }
   }

   static BufferBuilder builder() {
      if (builder == null) {
         builder = new BufferBuilder(1048576);
      }

      return builder;
   }

   static void write(BufferBuilder builder, ObjModel.Mesh mesh, Matrix4f place, Matrix3f turn) {
      List<ObjModel.Vertex> vertices = mesh.vertices();

      for (int i = 0; i + 2 < vertices.size(); i += 3) {
         for (int k = 0; k < 4; k++) {
            ObjModel.Vertex v = vertices.get(i + Math.min(k, 2));
            Vec3 p = v.position();
            Vec3 n = v.normal();
            builder.vertex(place, (float)p.x(), (float)p.y(), (float)p.z())
               .color(255, 255, 255, 255)
               .uv((float)v.u(), (float)v.v())
               .overlayCoords(OverlayTexture.NO_OVERLAY)
               .uv2(15728880)
               .normal(turn, (float)n.x(), (float)n.y(), (float)n.z())
               .endVertex();
         }
      }
   }

   static VertexBuffer upload(RenderedBuffer rendered) {
      VertexFormat format = rendered.drawState().format();
      VertexBuffer buffer = new VertexBuffer(Usage.STATIC);

      try {
         buffer.bind();
         buffer.upload(rendered);
         int light = format.getElementAttributeNames().indexOf("UV2");
         if (light != 4) {
            throw new IllegalStateException("UV2 at " + light);
         }

         GL20.glDisableVertexAttribArray(4);
         EntityAttributes.disable();
      } catch (Error | RuntimeException var7) {
         buffer.close();
         throw var7;
      } finally {
         VertexBuffer.unbind();
      }

      return buffer;
   }

   private static int alike(List<RenderAssembly.Draw> draws, int index, int end) {
      int stride = end - index;
      int count = 1;

      while (ForgeModelDraw.sameGeometry(draws, index, end, index + count * stride)) {
         count++;
      }

      return count;
   }

   private static VertexBuffer row(List<RenderAssembly.Draw> draws, int index, int stride, int count, Vec3 anchor) {
      long now = System.currentTimeMillis();
      if (now - rowsSwept > 1000L) {
         rowsSwept = now;
         ROWS.values().removeIf(r -> {
            if (now - r.used <= 4000L) {
               return false;
            } else {
               r.close();
               return true;
            }
         });
      }

      IrisModelDraw.Row row = ROWS.computeIfAbsent(draws.get(index).binding(), kx -> new IrisModelDraw.Row());
      row.used = now;
      if (row.buffer != null && row.list == draws && anchor.equals(row.anchor)) {
         return row.buffer;
      } else {
         boolean same = row.poses.length == count * 7;
         if (!same) {
            row.poses = new float[count * 7];
         }

         for (int i = 0; i < count; i++) {
            RenderAssembly.Draw draw = draws.get(index + i * stride);
            Vec3 at = draw.relativePosition(anchor);
            Quat q = draw.rotation();
            int o = i * 7;
            same &= near(row.poses, o, at.x(), 4.0E-4F)
               & near(row.poses, o + 1, at.y(), 4.0E-4F)
               & near(row.poses, o + 2, at.z(), 4.0E-4F)
               & near(row.poses, o + 3, q.x(), 4.0E-4F)
               & near(row.poses, o + 4, q.y(), 4.0E-4F)
               & near(row.poses, o + 5, q.z(), 4.0E-4F)
               & near(row.poses, o + 6, q.w(), 4.0E-4F);
            if (!same) {
               float[] p = row.poses;
               p[o] = (float)at.x();
               p[o + 1] = (float)at.y();
               p[o + 2] = (float)at.z();
               p[o + 3] = (float)q.x();
               p[o + 4] = (float)q.y();
               p[o + 5] = (float)q.z();
               p[o + 6] = (float)q.w();
            }
         }

         if (!same) {
            row.close();
            row.still = 0;
            return null;
         } else {
            row.list = draws;
            row.anchor = anchor;
            if (row.buffer != null) {
               return row.buffer;
            } else if (++row.still >= 12 && rowBytes <= 100663296L) {
               RenderAssembly.Binding binding = draws.get(index).binding();
               float scale = (float)binding.scale();
               BufferBuilder builder = builder();
               builder.begin(Mode.QUADS, DefaultVertexFormat.NEW_ENTITY);

               for (int ix = 0; ix < count; ix++) {
                  float[] p = row.poses;
                  int o = ix * 7;
                  ROTATION.set(p[o + 3], p[o + 4], p[o + 5], p[o + 6]);
                  VIEW.translation(p[o], p[o + 1], p[o + 2]).rotate(ROTATION).scale(scale, scale, scale);
                  NORMAL.identity().rotate(ROTATION);

                  for (int k = 0; k < stride; k++) {
                     RenderAssembly.Binding b = draws.get(index + ix * stride + k).binding();
                     write(builder, b.model().meshes().get(b.mesh()), VIEW, NORMAL);
                  }
               }

               RenderedBuffer rendered = builder.end();
               if (rendered.drawState().format() == DefaultVertexFormat.NEW_ENTITY) {
                  rendered.release();
                  return null;
               } else {
                  long bytes = rendered.vertexBuffer().remaining();
                  row.buffer = upload(rendered);
                  row.bytes = bytes;
                  rowBytes += bytes;
                  return row.buffer;
               }
            } else {
               return null;
            }
         }
      }
   }

   private static boolean near(float[] poses, int at, double value, float room) {
      return Math.abs(poses[at] - value) <= room;
   }

   private static boolean drawStatic(List<RenderAssembly.Draw> draws, PoseStack stack, Vec3 renderAnchor, int packedLight) {
      if (VBO && !broken) {
         ForgeModelResources resources = ForgeModelResources.get();
         Pose pose = stack.last();
         Matrix4f world = RenderSystem.getModelViewMatrix();
         Matrix4f projection = RenderSystem.getProjectionMatrix();
         RenderAssembly.Material active = null;
         RenderType activeType = null;
         ShaderInstance shader = null;
         Uniform inverse = null;
         Uniform normals = null;
         int asked = 0;
         int[] previousLight = new int[4];
         int[] previousEntity = new int[4];
         GL30.glGetVertexAttribIiv(4, GL20.GL_CURRENT_VERTEX_ATTRIB, previousLight);
         EntityAttributes.capture(previousEntity);

         try {
            int index = 0;

            while (index < draws.size()) {
               RenderAssembly.Draw draw = draws.get(index);
               int end = index + 1;
               RenderAssembly.Material material = draw.binding().material();
               if (material.pass() == RenderAssembly.Pass.TRANSLUCENT) {
                  index = end;
               } else {
                  while (end < draws.size() && ForgeModelDraw.sameTransform(draw, draws.get(end))) {
                     end++;
                  }

                  VertexBuffer row = null;
                  if (TREADS && index >= asked) {
                     int count = alike(draws, index, end);
                     asked = index + count * (end - index);
                     if (count >= 24 && (row = row(draws, index, end - index, count, renderAnchor)) != null) {
                        end = asked;
                     }
                  }

                  VertexBuffer buffer = row != null ? row : buffer(resources.mesh(draws, index, end));
                  if (buffer == null) {
                     if (shader == null && index == 0) {
                        return false;
                     }

                     index = end;
                  } else {
                     if (!material.equals(active)) {
                        if (shader != null) {
                           shader.clear();
                        }

                        if (activeType != null) {
                           activeType.clearRenderState();
                        }

                        shader = null;
                        activeType = type(material);
                        active = material;
                        activeType.setupRenderState();
                        ShaderInstance program = RenderSystem.getShader();
                        if (program == null || !program.getClass().getName().startsWith("net.irisshaders.")) {
                           if (index == 0) {
                              return false;
                           }

                           index = end;
                           continue;
                        }

                        shader = program;
                        ForgeModelDraw.beginBatch(program, projection, material, packedLight, false);
                        inverse = program.getUniform("ModelViewMatInverse");
                        normals = program.getUniform("NormalMat");

                     }

                     if (shader == null) {
                        index = end;
                     } else {
                        if (row != null) {
                           VIEW.set(pose.pose());
                           rowDraws++;
                        } else {
                           Vec3 delta = draw.relativePosition(renderAnchor);
                           Quat q = draw.rotation();
                           float scale = (float)draw.binding().scale();
                           ROTATION.set((float)q.x(), (float)q.y(), (float)q.z(), (float)q.w());
                           VIEW.set(pose.pose())
                              .translate((float)delta.x(), (float)delta.y(), (float)delta.z())
                              .rotate(ROTATION)
                              .scale(scale, scale, scale);
                        }

                        MODEL_VIEW.set(world).mul(VIEW);
                        shader.MODEL_VIEW_MATRIX.set(MODEL_VIEW);
                        shader.MODEL_VIEW_MATRIX.upload();
                        if (inverse != null) {
                           inverse.set(INVERSE.set(MODEL_VIEW).invert());
                           inverse.upload();
                        }

                        if (normals != null) {
                           normals.set(MODEL_VIEW.normal(MODEL_NORMAL));
                           normals.upload();
                        }

                        buffer.bind();
                        // Generic attribute values are global GL state, not VAO state.
                        // Refresh them after buffer generation and binding, on every draw.
                        int light = material.emissive() ? 15728880 : packedLight;
                        GL30.glVertexAttribI2i(4, light & 65535, light >>> 16 & 65535);
                        EntityAttributes.apply();
                        buffer.draw();
                        staticDraws++;
                        index = end;
                     }
                  }
               }
            }

            return true;
         } catch (RuntimeException var26) {
            broken = true;
            LoggerFactory.getLogger(IrisModelDraw.class).error("IVF: no static buffers under this shader pack, the vehicles are drawn the slow way", var26);
            return false;
         } finally {
            VertexBuffer.unbind();
            GL30.glVertexAttribI4i(4, previousLight[0], previousLight[1], previousLight[2], previousLight[3]);
            EntityAttributes.restore(previousEntity);
            if (shader != null) {
               shader.clear();
            }

            if (activeType != null) {
               activeType.clearRenderState();
            }
         }
      } else {
         return false;
      }
   }

   static RenderType type(RenderAssembly.Material material) {
      if (TYPES.size() >= 512 && !TYPES.containsKey(material)) {
         throw new IllegalStateException("IVF material budget exceeded");
      } else {
         return TYPES.computeIfAbsent(material, m -> {
            ResourceLocation texture = new ResourceLocation(m.texture());
            if (m.pass() == RenderAssembly.Pass.TRANSLUCENT) {
               return RenderType.entityTranslucent(texture);
            } else {
               return m.doubleSided() ? RenderType.entityCutoutNoCull(texture) : RenderType.entityCutout(texture);
            }
         });
      }
   }

   static void draw(List<RenderAssembly.Draw> draws, PoseStack stack, Vec3 renderAnchor, MultiBufferSource buffers, int packedLight) {
      Pose pose = stack.last();
      boolean still = !draws.isEmpty() && !Ah1zThermal.maskPass() && IrisCompat.shaderPackInUse() && drawStatic(draws, stack, renderAnchor, packedLight);

      for (RenderAssembly.Draw draw : draws) {
         RenderAssembly.Binding binding = draw.binding();
         RenderAssembly.Material material = binding.material();
         if (!still || material.pass() == RenderAssembly.Pass.TRANSLUCENT) {
            ObjModel.Mesh mesh = binding.model().meshes().get(binding.mesh());
            Vec3 delta = draw.relativePosition(renderAnchor);
            Quat q = draw.rotation();
            ROTATION.set((float)q.x(), (float)q.y(), (float)q.z(), (float)q.w());
            float scale = (float)binding.scale();
            VIEW.set(pose.pose()).translate((float)delta.x(), (float)delta.y(), (float)delta.z()).rotate(ROTATION).scale(scale, scale, scale);
            if (RotorDiscs.is(material)) {
               RotorDiscs.add(mesh, VIEW, packedLight);
            } else {
               NORMAL.set(pose.normal()).rotate(ROTATION);
               VertexConsumer out = buffers.getBuffer(type(material));
               int light = material.emissive() ? 15728880 : packedLight;
               List<ObjModel.Vertex> vertices = mesh.vertices();

               for (int i = 0; i + 2 < vertices.size(); i += 3) {
                  for (int k = 0; k < 4; k++) {
                     ObjModel.Vertex v = vertices.get(i + Math.min(k, 2));
                     Vec3 p = v.position();
                     Vec3 n = v.normal();
                     out.vertex(VIEW, (float)p.x(), (float)p.y(), (float)p.z())
                        .color(255, 255, 255, 255)
                        .uv((float)v.u(), (float)v.v())
                        .overlayCoords(OverlayTexture.NO_OVERLAY)
                        .uv2(light)
                        .normal(NORMAL, (float)n.x(), (float)n.y(), (float)n.z())
                        .endVertex();
                  }
               }
            }
         }
      }
   }

   /** Per-instance Iris values must never be frozen into shared static geometry. */
   private static final class EntityAttributes {
      private static final Object state;
      private static final java.lang.reflect.Method entity, block, item;
      private static final int index;
      static {
         Object s = null;
         java.lang.reflect.Method e = null, b = null, i = null;
         int at = -1;
         try {
            Class<?> type = Class.forName("net.irisshaders.iris.uniforms.CapturedRenderingState");
            s = type.getField("INSTANCE").get(null);
            e = type.getMethod("getCurrentRenderedEntity");
            b = type.getMethod("getCurrentRenderedBlockEntity");
            i = type.getMethod("getCurrentRenderedItem");
            Object format = Class.forName("net.irisshaders.iris.vertices.IrisVertexFormats")
               .getField("ENTITY").get(null);
            // The element UV index is not its GL attribute slot. Use the same
            // ordered layout that VertexBuffer.upload uses for the VAO.
            at = ((VertexFormat)format).getElementAttributeNames().indexOf("iris_Entity");
            if (at < 0) throw new IllegalStateException("Iris entity attribute missing");
         } catch (ReflectiveOperationException | LinkageError failure) {
            LoggerFactory.getLogger(IrisModelDraw.class).warn("IVF: Iris per-instance vertex attributes unavailable", failure);
         }
         state = s; entity = e; block = b; item = i; index = at;
      }
      static void disable() {
         if (index < 0 || state == null) throw new IllegalStateException("Iris entity vertex layout unavailable");
         GL20.glDisableVertexAttribArray(index);
      }
      static void capture(int[] previous) {
         if (index >= 0) GL30.glGetVertexAttribIiv(index, GL20.GL_CURRENT_VERTEX_ATTRIB, previous);
      }
      static void apply() {
         try {
            GL30.glVertexAttribI3i(index, (int)entity.invoke(state) & 65535,
               (int)block.invoke(state) & 65535, (int)item.invoke(state) & 65535);
         } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Cannot update Iris entity attributes", failure);
         }
      }
      static void restore(int[] previous) {
         if (index >= 0) GL30.glVertexAttribI4i(index, previous[0], previous[1], previous[2], previous[3]);
      }
   }

   private static final class Row {
      float[] poses = new float[0];
      int still;
      long bytes;
      long used;
      VertexBuffer buffer;
      List<RenderAssembly.Draw> list;
      Vec3 anchor;

      void close() {
         if (this.buffer != null) {
            this.buffer.close();
            this.buffer = null;
            IrisModelDraw.rowBytes = IrisModelDraw.rowBytes - this.bytes;
            this.bytes = 0L;
         }
      }
   }
}
