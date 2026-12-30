package ivf.forge.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.FloatBuffer;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraftforge.fml.ModList;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL15C;
import org.lwjgl.opengl.GL20C;
import org.lwjgl.opengl.GL30C;
import org.lwjgl.opengl.GL45C;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class VoxyLand {
   private static final Logger LOG = LoggerFactory.getLogger(VoxyLand.class);
   private static boolean tried;
   private static Method renderSystem;
   private static Method viewport;
   private static Method depthTex;
   private static Method zeroToOne;
   private static Method reverseZ;
   private static Field pipeline;
   private static Field frame;
   private static Field textureId;
   private static Field mvp;
   private static Field properties;
   private static Field withIce;
   private static Class<?> kindOfLine;
   private static int program;
   private static int vao;
   private static int framebuffer;
   private static int matrixAt;
   private static int cornersAt;
   private static int turn;
   private static int missed;
   private static long found;
   private static final FloatBuffer MATRIX = BufferUtils.createFloatBuffer(16);
   private static final FloatBuffer CORNERS = BufferUtils.createFloatBuffer(24);
   private static final float[] BOX = new float[24];
   private static final float[] FOOT = new float[24];

   private VoxyLand() {
   }

   static boolean present() {
      return found != 0L && missed < 20;
   }

   private static void find() {
      tried = true;
      if (ModList.get().isLoaded("voxy")) {
         try {
            ClassLoader loader = VoxyLand.class.getClassLoader();
            String core = "me.cortex.voxy.client.core.";
            Method get = Class.forName(core + "IGetVoxyRenderSystem", false, loader).getMethod("getNullable");
            Class<?> system = Class.forName(core + "VoxyRenderSystem", false, loader);
            Class<?> line = Class.forName(core + "AbstractRenderPipeline", false, loader);
            Class<?> view = Class.forName(core + "rendering.Viewport", false, loader);
            viewport = system.getMethod("getViewport");
            pipeline = system.getDeclaredField("pipeline");
            pipeline.setAccessible(true);
            frame = line.getField("fb");
            depthTex = Class.forName(core + "rendering.util.DepthFramebuffer", false, loader).getMethod("getDepthTex");
            textureId = Class.forName(core + "gl.GlTexture", false, loader).getField("id");
            mvp = view.getField("MVP");

            try {
               Class<?> p = Class.forName(core + "RenderProperties", false, loader);
               properties = line.getField("properties");
               zeroToOne = p.getMethod("isZero2One");
               reverseZ = p.getMethod("isReverseZ");
            } catch (ClassNotFoundException var7) {
               properties = null;
            }

            renderSystem = get;
            LOG.info("IVF: distant vehicles stand on Voxy's land (its depth is read)");
         } catch (LinkageError | RuntimeException | ReflectiveOperationException var8) {
            renderSystem = null;
            LOG.warn("IVF: this Voxy is not the one known ({}): no vehicles beyond the loaded chunks", var8.toString());
         }
      }
   }

   static void measure(List<? extends VoxyLand.Subject> subjects) {
      if (!tried) {
         find();
      }

      missed++;
      if (renderSystem != null) {
         try {
            Object system = renderSystem.invoke(null);
            if (system == null) {
               return;
            }

            Object view = viewport.invoke(system);
            Object line = pipeline.get(system);
            if (view == null || line == null) {
               return;
            }

            if (line.getClass() != kindOfLine) {
               kindOfLine = line.getClass();

               try {
                  withIce = kindOfLine.getDeclaredField("fbTranslucent");
                  withIce.setAccessible(true);
               } catch (NoSuchFieldException var11) {
                  withIce = null;
               }
            }

            Object buffer = (withIce != null ? withIce : frame).get(line);
            Object depth = buffer == null ? null : depthTex.invoke(buffer);
            int texture = depth == null ? 0 : textureId.getInt(depth);
            if (texture <= 0) {
               return;
            }

            Object kind = properties == null ? null : properties.get(line);
            boolean unit = kind != null && (Boolean)zeroToOne.invoke(kind);
            boolean reverse = kind != null && (Boolean)reverseZ.invoke(kind);
            Matrix4fc matrix = (Matrix4fc)mvp.get(view);
            if (!new Matrix4f(matrix).isFinite()) {
               return;
            }

            found = System.currentTimeMillis();
            missed = 0;
            if (!subjects.isEmpty()) {
               ask(subjects, texture, matrix, unit, reverse);
            }
         } catch (RuntimeException | ReflectiveOperationException var12) {
            renderSystem = null;
            found = 0L;
            LOG.warn("IVF: Voxy's land cannot be read, no vehicles beyond the loaded chunks", var12);
         }
      }
   }

   private static void ask(List<? extends VoxyLand.Subject> subjects, int texture, Matrix4fc matrix, boolean unit, boolean reverse) {
      boolean open = false;
      turn++;

      try {
         for (int i = 0; i < subjects.size(); i++) {
            VoxyLand.Subject subject = subjects.get(i);
            VoxyLand.Queries q = subject.queries();
            if (q.asked) {
               if (GL15C.glGetQueryObjecti(q.ids[q.column ? 2 : 0], 34919) == 0) {
                  continue;
               }

               boolean seen = GL15C.glGetQueryObjecti(q.ids[0], 34918) > 0;
               q.asked = false;
               if (q.column) {
                  int all = GL15C.glGetQueryObjecti(q.ids[2], 34918);
                  int free = GL15C.glGetQueryObjecti(q.ids[1], 34918);
                  if (all > 0 && free >= all) {
                     seen = false;
                  }
               }

               if (seen) {
                  q.visible = true;
                  q.hidden = 0;
               } else if (++q.hidden >= 3) {
                  q.visible = false;
               }
            }

            if ((i + turn) % 2 == 0 && subject.corners(BOX, FOOT)) {
               if (!open) {
                  open = true;
                  begin(texture, matrix, unit, reverse);
               }

               if (q.ids[0] == 0) {
                  GL15C.glGenQueries(q.ids);
               }

               boxes(q.ids[0], BOX);
               q.column = subject.grounded();
               if (q.column) {
                  boxes(q.ids[1], FOOT);
                  GL11C.glDepthFunc(519);
                  boxes(q.ids[2], FOOT);
                  GL11C.glDepthFunc(reverse ? 518 : 515);
               }

               q.asked = true;
            }
         }
      } finally {
         if (open) {
            end(unit);
         }
      }
   }

   private static void boxes(int query, float[] corners) {
      CORNERS.clear();
      CORNERS.put(corners).flip();
      GL20C.glUniform3fv(cornersAt, CORNERS);
      GL15C.glBeginQuery(35092, query);
      GL11C.glDrawArrays(4, 0, 36);
      GL15C.glEndQuery(35092);
   }

   private static void begin(int texture, Matrix4fc matrix, boolean unit, boolean reverse) {
      if (program == 0) {
         build();
      }

      GL45C.glNamedFramebufferTexture(framebuffer, 36096, texture, 0);
      GL30C.glBindFramebuffer(36160, framebuffer);
      GL11C.glViewport(0, 0, GL45C.glGetTextureLevelParameteri(texture, 0, 4096), GL45C.glGetTextureLevelParameteri(texture, 0, 4097));
      if (unit) {
         GL45C.glClipControl(36001, 37727);
      }

      RenderSystem.enableDepthTest();
      RenderSystem.depthMask(false);
      RenderSystem.disableCull();
      GL11C.glDepthFunc(reverse ? 518 : 515);
      GL30C.glBindVertexArray(vao);
      GL20C.glUseProgram(program);
      MATRIX.clear();
      matrix.get(MATRIX);
      GL20C.glUniformMatrix4fv(matrixAt, false, MATRIX);
   }

   private static void end(boolean unit) {
      GL45C.glNamedFramebufferTexture(framebuffer, 36096, 0, 0);
      if (unit) {
         GL45C.glClipControl(36001, 37726);
      }

      GL11C.glDepthFunc(515);
      RenderSystem.depthFunc(515);
      RenderSystem.depthMask(true);
      RenderSystem.enableCull();
      GL30C.glBindVertexArray(0);
      BufferUploader.reset();
      GL20C.glUseProgram(0);
      ShaderInstance shader = IvfClientEvents.shader();
      if (shader != null) {
         shader.clear();
      }

      Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
   }

   private static void build() {
      int vertex = shader(
         35633,
         "#version 150 core\nuniform mat4 M; uniform vec3 C[8];\nconst int I[36]=int[36](0,1,3,0,3,2, 4,6,7,4,7,5, 0,4,5,0,5,1, 2,3,7,2,7,6, 0,2,6,0,6,4, 1,5,7,1,7,3);\nvoid main() { gl_Position=M*vec4(C[I[gl_VertexID]],1.0); }\n"
      );
      int fragment = shader(35632, "#version 150 core\nvoid main() { }\n");
      int made = GL20C.glCreateProgram();
      GL20C.glAttachShader(made, vertex);
      GL20C.glAttachShader(made, fragment);
      GL20C.glLinkProgram(made);
      if (GL20C.glGetProgrami(made, 35714) == 0) {
         throw new IllegalStateException("IVF box program: " + GL20C.glGetProgramInfoLog(made));
      } else {
         GL20C.glDeleteShader(vertex);
         GL20C.glDeleteShader(fragment);
         matrixAt = GL20C.glGetUniformLocation(made, "M");
         cornersAt = GL20C.glGetUniformLocation(made, "C");
         vao = GL30C.glGenVertexArrays();
         framebuffer = GL45C.glCreateFramebuffers();
         GL45C.glNamedFramebufferDrawBuffer(framebuffer, 0);
         GL45C.glNamedFramebufferReadBuffer(framebuffer, 0);
         program = made;
      }
   }

   private static int shader(int type, String source) {
      int id = GL20C.glCreateShader(type);
      GL20C.glShaderSource(id, source);
      GL20C.glCompileShader(id);
      if (GL20C.glGetShaderi(id, 35713) == 0) {
         throw new IllegalStateException("IVF box shader: " + GL20C.glGetShaderInfoLog(id));
      } else {
         return id;
      }
   }

   static final class Queries {
      private final int[] ids = new int[3];
      private boolean asked;
      private boolean column;
      private int hidden;
      boolean visible;

      void close() {
         if (this.ids[0] != 0) {
            GL15C.glDeleteQueries(this.ids);
            this.ids[0] = this.ids[1] = this.ids[2] = 0;
         }
      }
   }

   interface Subject {
      VoxyLand.Queries queries();

      boolean corners(float[] var1, float[] var2);

      boolean grounded();
   }
}
