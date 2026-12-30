package ivf.forge.client;

import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import ivf.forge.IvfClientConfig;
import ivf.forge.api.IvfFleetApi;
import ivf.forge.launcher.DistantTarget;
import ivf.forge.launcher.LockTargets;
import ivf.forge.vehicle.FarVehicles;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.level.LevelEvent.Unload;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL30;
import org.slf4j.LoggerFactory;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class FarVehicleClient {
   private static final int MOST = 48;
   private static final int LIGHT = LightTexture.pack(0, 15);
   private static final Vector3f AT = new Vector3f();
   private static final Int2ObjectOpenHashMap<FarVehicleClient.Far> FARS = new Int2ObjectOpenHashMap();
   private static final List<FarVehicleClient.Far> SHOWN = new ArrayList<>();
   private static final List<FarVehicleClient.Far> ASKED = new ArrayList<>();
   private static final Matrix4f BASE = new Matrix4f();
   private static final Matrix4f VIEW = new Matrix4f();
   private static final Matrix4f MODEL_VIEW = new Matrix4f();
   private static final Matrix4f INVERSE = new Matrix4f();
   private static final Matrix3f NORMAL = new Matrix3f();
   private static final Matrix3f TURNED = new Matrix3f();
   private static final Quaternionf SPIN = new Quaternionf();
   private static double cx;
   private static double cy;
   private static double cz;
   private static boolean broken;
   static int pictures;
   private static final List<DistantTarget> TARGETS = new ArrayList<>();
   private static long targetsAt = Long.MIN_VALUE;
   private static final long SEEN_FOR = 400L;
   private static final int SEEN_FRAMES = 8;
   private static int frames;

   private FarVehicleClient() {
   }

   private static List<DistantTarget> targets() {
      ClientLevel level = Minecraft.getInstance().level;
      if (level == null) {
         TARGETS.clear();
         return TARGETS;
      } else if (level.getGameTime() == targetsAt) {
         return TARGETS;
      } else {
         targetsAt = level.getGameTime();
         TARGETS.clear();
         long time = System.currentTimeMillis();
         ObjectIterator var3 = FARS.values().iterator();

         while (var3.hasNext()) {
            FarVehicleClient.Far far = (FarVehicleClient.Far)var3.next();
            DistantTarget t = far.target;
            Entity real = far.shown == 0L ? null : level.getEntity(far.entity);
            if (far.model != null
               && (time - far.shown <= 400L || frames - far.frame <= 8)
               && (far.flags & 18) == 0
               && (real == null || !IvfFleetApi.isIvfVehicle(real))) {
               boolean first = t == null || !t.isAlive() || t.getId() != far.entity;
               if (t == null || t.getId() != far.entity) {
                  far.target = t = new DistantTarget(level, far.entity, (far.flags & 1) != 0);
               }

               far.sample(time);
               Vec3 min = far.model.min();
               Vec3 max = far.model.max();
               double wide = Math.max(max.x() - min.x(), max.z() - min.z()) * 0.35;
               double step = time - far.since > far.span * 2L ? 0.0 : 50.0 / far.span;
               t.show(
                  new AABB(far.x - wide, far.y + min.y(), far.z - wide, far.x + wide, far.y + max.y(), far.z + wide),
                  new net.minecraft.world.phys.Vec3((far.tx - far.fx) * step, (far.ty - far.fy) * step, (far.tz - far.fz) * step),
                  first
               );
               TARGETS.add(t);
            } else if (t != null) {
               t.hide();
            }
         }

         return TARGETS;
      }
   }

   private static void receive(FarVehicles.Update u) {
      if (u.reset()) {
         clear();
      }

      long time = System.currentTimeMillis();

      for (int key : u.gone()) {
         FarVehicleClient.Far far = (FarVehicleClient.Far)FARS.remove(key);
         if (far != null) {
            far.queries.close();
         }
      }

      for (FarVehicles.Entry e : u.entries()) {
         FarVehicleClient.Far far = (FarVehicleClient.Far)FARS.get(e.key());
         if (far == null) {
            if (e.look() == null) {
               continue;
            }

            FARS.put(e.key(), far = new FarVehicleClient.Far());
         }

         far.told(e, time);
      }
   }

   private static void clear() {
      FARS.values().forEach(f -> f.queries.close());
      FARS.clear();
      SHOWN.clear();
      ASKED.clear();
      TARGETS.clear();
      targetsAt = Long.MIN_VALUE;
   }

   @SubscribeEvent
   public static void unloaded(Unload e) {
      if (e.getLevel().isClientSide()) {
         clear();
      }
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent e) {
      Minecraft mc = Minecraft.getInstance();
      if (e.phase == Phase.END
         && !broken
         && !FARS.isEmpty()
         && mc.level != null
         && mc.player != null
         && mc.level.getGameTime() % 4L == 0L
         && (Boolean)IvfClientConfig.FAR_VEHICLES.get()) {
         FarVehicleClient.Far next = null;
         double nearest = Double.MAX_VALUE;
         ObjectIterator var5 = FARS.values().iterator();

         while (var5.hasNext()) {
            FarVehicleClient.Far far = (FarVehicleClient.Far)var5.next();
            if (far.model == null) {
               far.model = FarModels.known(far.look);
               if (far.model == null && !FarModels.failed(far.look)) {
                  double d = mc.player.distanceToSqr(far.tx, far.ty, far.tz);
                  if (d < nearest) {
                     nearest = d;
                     next = far;
                  }
               }
            }
         }

         if (next != null) {
            FarModels.make(mc.level, next.look, mc.player.getX(), mc.player.getY() + 500.0, mc.player.getZ());
         }
      }
   }

   @SubscribeEvent
   public static void stage(RenderLevelStageEvent event) {
      boolean after = event.getStage() == Stage.AFTER_LEVEL;
      if ((after || event.getStage() == Stage.AFTER_ENTITIES) && !broken && !FARS.isEmpty() && !IrisCompat.shadowPass()) {
         if ((Boolean)IvfClientConfig.FAR_VEHICLES.get()) {
            try {
               if (after) {
                  VoxyLand.measure(ASKED);
               } else {
                  draw(event);
               }
            } catch (RuntimeException var3) {
               broken = true;
               LoggerFactory.getLogger(FarVehicleClient.class).error("IVF: the distant vehicles are off until the restart", var3);
            }
         }
      }
   }

   private static void draw(RenderLevelStageEvent event) {
      Minecraft mc = Minecraft.getInstance();
      ClientLevel level = mc.level;
      if (level != null) {
         pictures = 0;
         frames++;
         FarModels.frame();
         net.minecraft.world.phys.Vec3 eye = event.getCamera().getPosition();
         cx = eye.x;
         cy = eye.y;
         cz = eye.z;
         long time = System.currentTimeMillis();
         SHOWN.clear();
         ASKED.clear();
         double end = mc.gameRenderer.getDepthFar() * 0.95;
         int loaded = mc.options.getEffectiveRenderDistance();
         int px = Mth.floor(cx) >> 4;
         int pz = Mth.floor(cz) >> 4;
         boolean land = VoxyLand.present();
         ObjectIterator pack = FARS.values().iterator();

         while (pack.hasNext()) {
            FarVehicleClient.Far far = (FarVehicleClient.Far)pack.next();
            far.drawn = false;
            if (far.model != null) {
               Entity real = level.getEntity(far.entity);
               if (real == null || !IvfFleetApi.isIvfVehicle(real)) {
                  far.sample(time);
                  double dx = far.x - cx;
                  double dy = far.y - cy;
                  double dz = far.z - cz;
                  far.distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
                  double near = far.distance > end ? end / far.distance : 1.0;
                  double r = far.model.size() * 0.6 * near;
                  double x = cx + dx * near;
                  double y = cy + dy * near;
                  double z = cz + dz * near;
                  if (event.getFrustum().isVisible(new AABB(x - r, y - r, z - r, x + r, y + r, z + r))) {
                     far.drawn = true;
                     int chunkX = Mth.floor(far.x) >> 4;
                     int chunkZ = Mth.floor(far.z) >> 4;
                     if (Math.max(Math.abs(chunkX - px), Math.abs(chunkZ - pz)) < loaded && level.getChunkSource().hasChunk(chunkX, chunkZ)) {
                        SHOWN.add(far);
                     } else {
                        ASKED.add(far);
                        if (land && far.queries.visible) {
                           SHOWN.add(far);
                        }
                     }
                  }
               }
            }
         }

         for (FarVehicleClient.Far far : SHOWN) {
            if (RenderSystem.getShaderFogEnd() > far.distance) {
               far.shown = time;
               far.frame = frames;
            }
         }

         if (!SHOWN.isEmpty()) {
            if (SHOWN.size() > 48) {
               SHOWN.sort(Comparator.comparingDouble(f -> f.distance));
               SHOWN.subList(48, SHOWN.size()).clear();
            }

            boolean packx = IrisCompat.shaderPackInUse();
            PoseStack stack = event.getPoseStack();
            float seconds = (float)(time % 100000L) / 1000.0F;

            try {
               for (FarVehicleClient.Far farx : SHOWN) {
                  if (RenderSystem.getShaderFogEnd() > farx.distance) {
                     picture(farx, stack, packx, end, seconds);
                  }
               }
            } finally {
               VertexBuffer.unbind();
               RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            }
         }
      }
   }

   private static void picture(FarVehicleClient.Far far, PoseStack stack, boolean pack, double end, float seconds) {
      FarModels.Model model = far.model;
      Pose pose = stack.last();
      float near = far.distance > end ? (float)(end / far.distance) : 1.0F;
      BASE.set(pose.pose()).translate((float)(far.x - cx) * near, (float)(far.y - cy) * near, (float)(far.z - cz) * near).scale(near).rotate(far.now);
      NORMAL.set(pose.normal()).rotate(far.now);
      pictures++;
      if ((far.flags & 2) != 0) {
         RenderSystem.setShaderColor(0.2F, 0.18F, 0.17F, 1.0F);
      } else {
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      }

      for (FarModels.Part part : model.parts()) {
         VertexBuffer buffer = part.shape().buffer(pack);
         if (buffer != null) {
            VIEW.set(BASE);
            TURNED.set(NORMAL);
            boolean flies = (far.flags & 6) == 4;
            if (part.group() == 1) {
               turn(model.turret(), SPIN.rotationY(far.bearing - model.bearing()));
            } else if (part.group() == 2 && flies) {
               turn(model.rotor(), SPIN.rotationAxis(-seconds * 20.1F, (float)model.shaft().x(), (float)model.shaft().y(), (float)model.shaft().z()));
            } else if (part.group() == 3 && flies) {
               turn(model.tail(), SPIN.rotationX(seconds * 57.0F));
            }

            if (pack) {
               packed(part, buffer);
            } else {
               plain(part, buffer);
            }
         }
      }
   }

   private static void turn(Vec3 about, Quaternionf q) {
      VIEW.rotateAround(q, (float)about.x(), (float)about.y(), (float)about.z());
      TURNED.rotate(q);
   }

   private static void plain(FarModels.Part part, VertexBuffer buffer) {
      ShaderInstance shader = IvfClientEvents.shader(false);
      if (shader != null) {
         RenderType type = IvfRenderTypes.forMaterial(part.material());
         type.setupRenderState();

         try {
            ForgeModelDraw.beginBatch(shader, RenderSystem.getProjectionMatrix(), part.material(), LIGHT, false);
            shader.MODEL_VIEW_MATRIX.set(VIEW);
            shader.MODEL_VIEW_MATRIX.upload();
            Uniform normals = shader.getUniform("NormalMat");
            if (normals != null) {
               normals.set(TURNED);
               normals.upload();
            }

            buffer.bind();
            buffer.draw();
         } finally {
            shader.clear();
            type.clearRenderState();
         }
      }
   }

   private static void packed(FarModels.Part part, VertexBuffer buffer) {
      RenderType type = IrisModelDraw.type(part.material());
      type.setupRenderState();
      ShaderInstance shader = RenderSystem.getShader();

      try {
         if (shader == null || !shader.getClass().getName().startsWith("net.irisshaders.")) {
            shader = null;
            return;
         }

         ForgeModelDraw.beginBatch(shader, RenderSystem.getProjectionMatrix(), part.material(), LIGHT, false);
         GL30.glVertexAttribI2i(4, LIGHT & 65535, LIGHT >>> 16 & 65535);
         MODEL_VIEW.set(RenderSystem.getModelViewMatrix()).mul(VIEW);
         shader.MODEL_VIEW_MATRIX.set(MODEL_VIEW);
         shader.MODEL_VIEW_MATRIX.upload();
         Uniform inverse = shader.getUniform("ModelViewMatInverse");
         Uniform normals = shader.getUniform("NormalMat");
         if (inverse != null) {
            inverse.set(INVERSE.set(MODEL_VIEW).invert());
            inverse.upload();
         }

         if (normals != null) {
            normals.set(MODEL_VIEW.normal(TURNED));
            normals.upload();
         }

         buffer.bind();
         buffer.draw();
      } finally {
         if (shader != null) {
            shader.clear();
         }

         type.clearRenderState();
      }
   }

   static {
      FarVehicles.receiver = FarVehicleClient::receive;
      LockTargets.distant = FarVehicleClient::targets;
   }

   private static final class Far implements VoxyLand.Subject {
      int entity;
      int flags;
      FarVehicles.Look look;
      long since;
      long span = 250L;
      boolean drawn;
      double fx;
      double fy;
      double fz;
      double tx;
      double ty;
      double tz;
      double x;
      double y;
      double z;
      final Quaternionf from = new Quaternionf();
      final Quaternionf to = new Quaternionf();
      final Quaternionf now = new Quaternionf();
      float fromBearing;
      float toBearing;
      float bearing;
      final VoxyLand.Queries queries = new VoxyLand.Queries();
      FarModels.Model model;
      double distance;
      long shown;
      int frame;
      DistantTarget target;

      void sample(long time) {
         float t = (float)Math.max(0.0, Math.min(1.0, (double)(time - this.since) / this.span));
         this.x = this.fx + (this.tx - this.fx) * t;
         this.y = this.fy + (this.ty - this.fy) * t;
         this.z = this.fz + (this.tz - this.fz) * t;
         this.from.slerp(this.to, t, this.now);
         this.bearing = this.fromBearing + (float)Math.IEEEremainder(this.toBearing - this.fromBearing, Math.PI * 2) * t;
      }

      void told(FarVehicles.Entry e, long time) {
         boolean first = this.since == 0L;
         if (!first) {
            this.sample(time);
         }

         if (!first && !(Math.abs(e.x() - this.x) + Math.abs(e.z() - this.z) > 96.0)) {
            this.fx = this.x;
            this.fy = this.y;
            this.fz = this.z;
            this.from.set(this.now);
            this.fromBearing = this.bearing;
            this.span = Math.max(200L, Math.min(500L, time - this.since));
         } else {
            this.fx = e.x();
            this.fy = e.y();
            this.fz = e.z();
            this.from.set(e.qx(), e.qy(), e.qz(), e.qw());
            this.fromBearing = e.turret();
         }

         this.tx = e.x();
         this.ty = e.y();
         this.tz = e.z();
         this.to.set(e.qx(), e.qy(), e.qz(), e.qw());
         this.toBearing = e.turret();
         this.since = time;
         this.entity = e.entity();
         this.flags = e.flags();
         if (e.look() != null) {
            this.look = e.look();
            this.model = null;
         }
      }

      @Override
      public VoxyLand.Queries queries() {
         return this.queries;
      }

      @Override
      public boolean grounded() {
         return (this.flags & 4) == 0;
      }

      @Override
      public boolean corners(float[] box, float[] foot) {
         FarModels.Model m = this.model;
         if (m != null && this.drawn) {
            double low = m.min().y() + (m.max().y() - m.min().y()) * 0.4;
            double ix = (m.max().x() - m.min().x()) * 0.12;
            double iz = (m.max().z() - m.min().z()) * 0.12;

            for (int i = 0; i < 8; i++) {
               FarVehicleClient.AT
                  .set(
                     (float)((i & 1) == 0 ? m.min().x() + ix : m.max().x() - ix),
                     (float)((i & 2) == 0 ? low : m.max().y()),
                     (float)((i & 4) == 0 ? m.min().z() + iz : m.max().z() - iz)
                  );
               this.now.transform(FarVehicleClient.AT);
               box[i * 3] = (float)(this.x + FarVehicleClient.AT.x - FarVehicleClient.cx);
               box[i * 3 + 1] = (float)(this.y + FarVehicleClient.AT.y - FarVehicleClient.cy);
               box[i * 3 + 2] = (float)(this.z + FarVehicleClient.AT.z - FarVehicleClient.cz);
               foot[i * 3] = (float)(this.x + ((i & 1) == 0 ? -0.4 : 0.4) - FarVehicleClient.cx);
               foot[i * 3 + 1] = (float)(this.y + m.min().y() + ((i & 2) == 0 ? -4.0 : -0.3) - FarVehicleClient.cy);
               foot[i * 3 + 2] = (float)(this.z + ((i & 4) == 0 ? -0.4 : 0.4) - FarVehicleClient.cz);
            }

            return true;
         } else {
            return false;
         }
      }
   }
}
