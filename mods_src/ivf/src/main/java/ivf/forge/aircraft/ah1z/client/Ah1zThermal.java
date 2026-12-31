package ivf.forge.aircraft.ah1z.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.blaze3d.vertex.VertexBuffer.Usage;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import ivf.aircraft.ah1z.Ah1zPoints;
import ivf.aircraft.ah1z.Ah1zTss;
import ivf.aircraft.ah1z.ThermalSignature;
import ivf.forge.aircraft.ah1z.Ah1zEntity;
import ivf.forge.aircraft.f16.F16Entity;
import ivf.forge.aircraft.f16.F16Network;
import ivf.forge.aircraft.f16.client.F16Thermal;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.VehicleKit;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.io.IOException;
import java.nio.file.Path;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.RenderStateShard.ShaderStateShard;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderGuiEvent.Pre;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.slf4j.LoggerFactory;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class Ah1zThermal {
   private static ShaderInstance shader;
   private static ShaderInstance displayShader;
   private static ShaderInstance maskShader;
   private static TextureTarget sensor;
   private static TextureTarget heat;
   private static final int SENSOR_ROWS = 512;
   private static VertexBuffer triangle;
   private static boolean maskPass;
   private static boolean broken;
   private static final Matrix4f inverseProjection = new Matrix4f();
   private static final Quaternionf drawn = new Quaternionf();
   private static final Matrix4f inverseView = new Matrix4f();
   private static int hotEntities;
   private static long passes;
   private static final VertexConsumer DISCARD = new VertexConsumer() {
      public VertexConsumer vertex(double x, double y, double z) {
         return this;
      }

      public VertexConsumer color(int r, int g, int b, int a) {
         return this;
      }

      public VertexConsumer uv(float u, float v) {
         return this;
      }

      public VertexConsumer overlayCoords(int u, int v) {
         return this;
      }

      public VertexConsumer uv2(int u, int v) {
         return this;
      }

      public VertexConsumer normal(float x, float y, float z) {
         return this;
      }

      public void endVertex() {
      }

      public void defaultColor(int r, int g, int b, int a) {
      }

      public void unsetDefaultColor() {
      }
   };
   private static final BufferSource HEAT_BUFFERS = MultiBufferSource.immediate(new BufferBuilder(262144));
   private static float roll;

   private Ah1zThermal() {
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         ThermalTerrain.tick();
      }
   }

   public static boolean maskPass() {
      return maskPass;
   }

   public static long passes() {
      return passes;
   }

   public static int hotEntities() {
      return hotEntities;
   }

   static int heatRange() {
      if (heat == null) {
         return 0;
      } else {
         int min = 255;
         int max = 0;
         NativeImage picture = Screenshot.takeScreenshot(heat);

         try {
            for (int y = 0; y < picture.getHeight(); y++) {
               for (int x = 0; x < picture.getWidth(); x++) {
                  int pixel = picture.getPixelRGBA(x, y);
                  if (pixel >>> 24 != 0) {
                     int value = pixel & 0xFF;
                     min = Math.min(min, value);
                     max = Math.max(max, value);
                  }
               }
            }
         } catch (Throwable var8) {
            if (picture != null) {
               try {
                  picture.close();
               } catch (Throwable var7) {
                  var8.addSuppressed(var7);
               }
            }

            throw var8;
         }

         if (picture != null) {
            picture.close();
         }

         return max - min;
      }
   }

   static double heatMean(Vec3 point, int radius) {
      Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
      Quaternionf q = camera.rotation();
      net.minecraft.world.phys.Vec3 at = camera.getPosition();
      Vec3 p = new Quat(q.x(), q.y(), q.z(), q.w()).conjugate().rotate(point.subtract(new Vec3(at.x, at.y, at.z)));
      if (heat != null && !(p.z() <= 0.0)) {
         double focal = heat.height / (2.0 * Math.tan(Math.toRadians(Ah1zTssClient.fov()) / 2.0));
         int x = (int)Math.round(heat.width / 2.0 - p.x() * focal / p.z());
         int y = (int)Math.round(heat.height / 2.0 - p.y() * focal / p.z());
         NativeImage picture = Screenshot.takeScreenshot(heat);

         double var19;
         try {
            double sum = 0.0;
            int count = 0;

            for (int dx = -radius; dx <= radius; dx++) {
               for (int dy = -radius; dy <= radius; dy++) {
                  if (x + dx >= 0 && x + dx < picture.getWidth() && y + dy >= 0 && y + dy < picture.getHeight()) {
                     int pixel = picture.getPixelRGBA(x + dx, y + dy);
                     if ((pixel & 16777215) != 0) {
                        sum += pixel & 0xFF;
                        count++;
                     }
                  }
               }
            }

            var19 = count == 0 ? -1.0 : sum / count;
         } catch (Throwable var18) {
            if (picture != null) {
               try {
                  picture.close();
               } catch (Throwable var17) {
                  var18.addSuppressed(var17);
               }
            }

            throw var18;
         }

         if (picture != null) {
            picture.close();
         }

         return var19;
      } else {
         return -1.0;
      }
   }

   static double pictureMean(Vec3 point, int radius) {
      Minecraft mc = Minecraft.getInstance();
      Camera camera = mc.gameRenderer.getMainCamera();
      Quaternionf q = camera.rotation();
      net.minecraft.world.phys.Vec3 at = camera.getPosition();
      Vec3 p = new Quat(q.x(), q.y(), q.z(), q.w()).conjugate().rotate(point.subtract(new Vec3(at.x, at.y, at.z)));
      RenderTarget target = mc.getMainRenderTarget();
      double focal = target.height / (2.0 * Math.tan(Math.toRadians(Ah1zTssClient.fov()) / 2.0));
      int x = (int)Math.round(target.width / 2.0 - p.x() * focal / p.z());
      int y = (int)Math.round(target.height / 2.0 - p.y() * focal / p.z());
      NativeImage picture = Screenshot.takeScreenshot(target);

      double var20;
      try {
         double sum = 0.0;
         int count = 0;

         for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
               if (x + dx >= 0 && x + dx < picture.getWidth() && y + dy >= 0 && y + dy < picture.getHeight()) {
                  sum += picture.getPixelRGBA(x + dx, y + dy) & 0xFF;
                  count++;
               }
            }
         }

         var20 = count == 0 ? -1.0 : sum / count;
      } catch (Throwable var19) {
         if (picture != null) {
            try {
               picture.close();
            } catch (Throwable var18) {
               var19.addSuppressed(var18);
            }
         }

         throw var19;
      }

      if (picture != null) {
         picture.close();
      }

      return var20;
   }

   static void capture(Path file) throws IOException {
      if (heat != null) {
         NativeImage image = Screenshot.takeScreenshot(heat);

         try {
            image.writeToFile(file);
         } catch (Throwable var5) {
            if (image != null) {
               try {
                  image.close();
               } catch (Throwable var4) {
                  var5.addSuppressed(var4);
               }
            }

            throw var5;
         }

         if (image != null) {
            image.close();
         }
      }
   }

   static int heatAt(Vec3 point, int radius) {
      Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
      Quaternionf q = camera.rotation();
      net.minecraft.world.phys.Vec3 at = camera.getPosition();
      Vec3 p = new Quat(q.x(), q.y(), q.z(), q.w()).conjugate().rotate(point.subtract(new Vec3(at.x, at.y, at.z)));
      if (heat != null && !(p.z() <= 0.0)) {
         double focal = heat.height / (2.0 * Math.tan(Math.toRadians(Ah1zTssClient.fov()) / 2.0));
         int x = (int)Math.round(heat.width / 2.0 - p.x() * focal / p.z());
         int y = (int)Math.round(heat.height / 2.0 - p.y() * focal / p.z());
         NativeImage image = Screenshot.takeScreenshot(heat);

         int var16;
         try {
            int count = 0;

            for (int dx = -radius; dx <= radius; dx++) {
               for (int dy = -radius; dy <= radius; dy++) {
                  if (x + dx >= 0 && x + dx < image.getWidth() && y + dy >= 0 && y + dy < image.getHeight() && (image.getPixelRGBA(x + dx, y + dy) & 16777215) != 0) {
                     count++;
                  }
               }
            }

            System.out.println("IVF TSS heat probe " + x + "," + y + " = " + count);
            var16 = count;
         } catch (Throwable var15) {
            if (image != null) {
               try {
                  image.close();
               } catch (Throwable var14) {
                  var15.addSuppressed(var14);
               }
            }

            throw var15;
         }

         if (image != null) {
            image.close();
         }

         return var16;
      } else {
         return -1;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST,
      receiveCanceled = true
   )
   public static void angles(ComputeCameraAngles event) {
      roll = event.getRoll();
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void level(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_LEVEL
         && Ah1zTssClient.viewing()
         && !Ah1zTssClient.sensorFailed()
         && Ah1zTssClient.image() != Ah1zTss.Image.TV
         && !broken
         && shader != null
         && maskShader != null) {
         Minecraft mc = Minecraft.getInstance();
         RenderTarget main = mc.getMainRenderTarget();
         Matrix4f projection = new Matrix4f(RenderSystem.getProjectionMatrix());
         VertexSorting sorting = RenderSystem.getVertexSorting();
         PoseStack modelView = RenderSystem.getModelViewStack();
         modelView.pushPose();
         modelView.setIdentity();
         RenderSystem.applyModelViewMatrix();

         try {
            inverseProjection.set(event.getProjectionMatrix()).invert();
            drawn.rotationYXZ((float)(-Math.toRadians(event.getCamera().getYRot())), (float)Math.toRadians(event.getCamera().getXRot()), 0.0F)
               .rotateZ((float)Math.toRadians(roll));
            inverseView.rotation(drawn).rotateY((float) Math.PI);
            ensure(main);
            heat.clear(Minecraft.ON_OSX);
            heat.copyDepthFrom(main);
            heat.bindWrite(true);
            hotEntities = 0;
            maskPass = true;
            RenderSystem.enablePolygonOffset();
            RenderSystem.polygonOffset(-1.0F, -2.0F);
            net.minecraft.world.phys.Vec3 camera = event.getCamera().getPosition();
            PoseStack stack = new PoseStack();
            stack.mulPoseMatrix(new Matrix4f().rotateY((float) Math.PI).rotate(new Quaternionf(drawn).conjugate()));
            RenderSystem.setProjectionMatrix(new Matrix4f(event.getProjectionMatrix()), VertexSorting.DISTANCE_TO_ORIGIN);
            EntityRenderDispatcher dispatcher = mc.getEntityRenderDispatcher();

            for (Entity e : mc.level.entitiesForRendering()) {
               if (hotEntities >= 64) {
                  break;
               }

               if (e != mc.player
                  && e != mc.player.getVehicle()
                  && e.getRootVehicle() != mc.player.getVehicle()
                  && !e.isRemoved()
                  && !e.isInvisible()
                  && !(e.distanceToSqr(camera) > 1048576.0)
                  && event.getFrustum().isVisible(e.getBoundingBox())
                  && (e instanceof LivingEntity || e instanceof HumveeEntity || e instanceof Bmp2Entity || e instanceof AircraftEntity)) {
                  float a = event.getPartialTick();
                  double x = Mth.lerp(a, e.xOld, e.getX()) - camera.x;
                  double y = Mth.lerp(a, e.yOld, e.getY()) - camera.y;
                  double z = Mth.lerp(a, e.zOld, e.getZ()) - camera.z;
                  Ah1zThermal.HeatVertex consumer = new Ah1zThermal.HeatVertex(HEAT_BUFFERS.getBuffer(Ah1zThermal.MaskType.TYPE), e, a, camera, drawn);
                  MultiBufferSource white = type -> (VertexConsumer)(type.format() == DefaultVertexFormat.NEW_ENTITY ? consumer : DISCARD);
                  dispatcher.render(e, x, y, z, Mth.lerp(a, e.yRotO, e.getYRot()), a, stack, white, 15728880);
                  hotEntities++;
               }
            }

            HEAT_BUFFERS.endBatch();
            maskPass = false;
         } catch (RuntimeException var23) {
            broken = true;
            LoggerFactory.getLogger(Ah1zThermal.class).error("AH-1Z thermal capture failed", var23);
         } finally {
            maskPass = false;
            modelView.popPose();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(projection, sorting);
            RenderSystem.disablePolygonOffset();
            RenderSystem.polygonOffset(0.0F, 0.0F);
            main.bindWrite(true);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(true);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void picture(Pre event) {
      if (Ah1zTssClient.viewing()
         && !Ah1zTssClient.sensorFailed()
         && Ah1zTssClient.image() != Ah1zTss.Image.TV
         && shader != null
         && displayShader != null
         && !broken
         && heat != null) {
         Minecraft mc = Minecraft.getInstance();
         RenderTarget main = mc.getMainRenderTarget();

         try {
            ensure(main);
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.disableBlend();
            RenderSystem.disableCull();
            RenderSystem.colorMask(true, true, true, true);
            sense(main);
            show(main, Ah1zTssClient.image() == Ah1zTss.Image.WHITE_HOT ? 0 : 1);
            passes++;
         } finally {
            main.bindWrite(true);
            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         }
      }
   }

   private static void sense(RenderTarget main) {
      sensor.bindWrite(true);
      shader.setSampler("SceneSampler", main.getColorTextureId());
      shader.setSampler("HeatSampler", heat.getColorTextureId());
      shader.setSampler("DepthSampler", heat.getDepthTextureId());
      shader.setSampler("TerrainSampler", ThermalTerrain.texture());
      shader.safeGetUniform("SensorSize").set((float)sensor.width, (float)sensor.height);
      shader.safeGetUniform("InverseProjection").set(inverseProjection);
      shader.safeGetUniform("InverseView").set(inverseView);
      Minecraft mc = Minecraft.getInstance();
      net.minecraft.world.phys.Vec3 camera = mc.gameRenderer.getMainCamera().getPosition();
      shader.safeGetUniform("CameraOrigin").set((float)camera.x, (float)camera.y, (float)camera.z);
      shader.safeGetUniform("TerrainOrigin").set((float)ThermalTerrain.x(), (float)ThermalTerrain.z());
      shader.safeGetUniform("Solar").set((float)Math.max(0.0, Math.sin(mc.level.getDayTime() % 24000L * 2.617993877991494E-4)));
      shader.safeGetUniform("Level").set(Ah1zTssClient.thermalLevel());
      shader.safeGetUniform("Span").set(Ah1zTssClient.thermalSpan());
      shader.safeGetUniform("Time").set((float)(mc.level.getGameTime() % 20000L) / 20.0F);
      shader.apply();
      triangle.bind();
      triangle.draw();
      VertexBuffer.unbind();
      shader.clear();
   }

   private static void show(RenderTarget main, int mode) {
      main.bindWrite(true);
      displayShader.setSampler("SensorSampler", sensor.getColorTextureId());
      displayShader.safeGetUniform("Mode").set((float)mode);
      displayShader.apply();
      triangle.bind();
      triangle.draw();
      VertexBuffer.unbind();
      displayShader.clear();
   }

   private static void ensure(RenderTarget main) {
      int sensorHeight = Math.min(512, main.height);
      int sensorWidth = Math.max(16, Math.round((float)sensorHeight * main.width / Math.max(1, main.height)));
      if (heat == null) {
         heat = new TextureTarget(main.width, main.height, true, Minecraft.ON_OSX);
         heat.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
      } else if (heat.width != main.width || heat.height != main.height) {
         heat.resize(main.width, main.height, Minecraft.ON_OSX);
      }

      if (sensor == null) {
         sensor = new TextureTarget(sensorWidth, sensorHeight, false, Minecraft.ON_OSX);
         sensor.setFilterMode(9729);
      } else if (sensor.width != sensorWidth || sensor.height != sensorHeight) {
         sensor.resize(sensorWidth, sensorHeight, Minecraft.ON_OSX);
         sensor.setFilterMode(9729);
      }

      if (triangle == null) {
         BufferBuilder b = new BufferBuilder(64);
         b.begin(Mode.TRIANGLES, DefaultVertexFormat.POSITION);
         b.vertex(-1.0, -1.0, 0.0).endVertex();
         b.vertex(3.0, -1.0, 0.0).endVertex();
         b.vertex(-1.0, 3.0, 0.0).endVertex();
         triangle = new VertexBuffer(Usage.STATIC);
         triangle.bind();
         triangle.upload(b.end());
         VertexBuffer.unbind();
      }
   }

   private static final class HeatVertex implements VertexConsumer {
      private final VertexConsumer out;
      private final ThermalSignature signature;
      private final Matrix4f local;
      private final int kind;
      private final double left;
      private final double right;
      private final double speed;
      private final double cool;
      private double f16Rpm;
      private double f16Afterburner;
      private double f16Mach;
      private double f16Brakes;

      HeatVertex(VertexConsumer out, Entity e, float partial, net.minecraft.world.phys.Vec3 camera, Quaternionf view) {
         this.out = out;
         Quat rotation = Quat.IDENTITY;
         Vec3 position = new Vec3(
            Mth.lerp(partial, e.xOld, e.getX()), Mth.lerp(partial, e.yOld, e.getY()), Mth.lerp(partial, e.zOld, e.getZ())
         );
         double base = 0.25;
         double engine = 0.0;
         double l = 0.0;
         double r = 0.0;
         double v = 0.0;
         double c = 1.0;
         int type = 0;
         if (e instanceof HumveeEntity h) {
            VehicleWorld world = VehicleWorld.get(e.level());
            BodyState root = world.rendered(h, partial).snapshot().bodies().get(world.ensure(h).rig().car().chassis().id());
            position = root.position();
            rotation = root.rotation();
            VehicleNetwork.State t = h.telemetry;
            v = t == null ? 0.0 : Math.abs(t.speed());
            engine = t != null && t.running() ? 0.45 : 0.0;
            if ((h.kitMask() & (VehicleKit.NET.bit() | VehicleKit.FOLIAGE.bit())) != 0) {
               c = 0.6;
            }
         } else if (e instanceof Bmp2Entity b) {
            BodyState root = b.assembly().binding().renderFrame(partial).snapshot().bodies().get(b.rig().hull().id());
            position = root.position();
            rotation = root.rotation();
            type = 1;
            l = b.running() ? 0.58 : 0.0;
            if ((b.kitMask() & (VehicleKit.NET.bit() | VehicleKit.FOLIAGE.bit())) != 0) {
               c = 0.6;
            }
         } else if (e instanceof AircraftEntity a) {
            BodyState root = a.assembly().binding().renderFrame(partial).snapshot().bodies().get(a.assembly().binding().root().id());
            position = root.position();
            rotation = root.rotation();
            type = 2;
            r = 0.36;
            l = 0.36;
            if (a instanceof Ah1zEntity hx) {
               type = 3;
               l = (hx.damageFlags() & 1048576) != 0 ? 0.8 : (hx.drive().running(0) ? 0.45 : 0.0);
               r = (hx.damageFlags() & 2097152) != 0 ? 0.8 : (hx.drive().running(1) ? 0.45 : 0.0);
            }

            if (a instanceof F16Entity f) {
               type = 4;
               F16Network.State st = f.shown();
               if (st != null) {
                  this.f16Rpm = st.rpm();
                  this.f16Afterburner = st.afterburner();
                  this.f16Mach = st.mach();
               }

               this.f16Brakes = F16Thermal.brakes(f);
            }
         }

         this.signature = new ThermalSignature(e instanceof LivingEntity ? (e.isAlive() ? 0.56 : 0.43) : base, engine, e instanceof LivingEntity, e.isOnFire());
         this.kind = type;
         this.left = l;
         this.right = r;
         this.speed = v;
         this.cool = c;
         Quat q = rotation.conjugate();
         this.local = new Matrix4f()
            .rotation(new Quaternionf((float)q.x(), (float)q.y(), (float)q.z(), (float)q.w()))
            .translate((float)(camera.x - position.x()), (float)(camera.y - position.y()), (float)(camera.z - position.z()))
            .rotate(view)
            .rotateY((float) Math.PI);
      }

      public VertexConsumer vertex(double x, double y, double z) {
         double px = this.local.m00() * x + this.local.m10() * y + this.local.m20() * z + this.local.m30();
         double py = this.local.m01() * x + this.local.m11() * y + this.local.m21() * z + this.local.m31();
         double pz = this.local.m02() * x + this.local.m12() * y + this.local.m22() * z + this.local.m32();
         double heat = this.signature.sample(px, py, pz);
         if (this.kind == 1) {
            heat += ThermalSignature.hotspot(px, py, pz, 0.0, 1.0, -2.0, this.left, 2.0);
         }

         if (this.kind == 2) {
            heat += ThermalSignature.hotspot(px, py, pz, 1.5, 1.8, -5.0, this.left, 2.0)
               + ThermalSignature.hotspot(px, py, pz, -1.5, 1.8, -5.0, this.right, 2.0);
         }

         if (this.kind == 3) {
            Vec3 a = Ah1zPoints.EXHAUST_LEFT;
            Vec3 b = Ah1zPoints.EXHAUST_RIGHT;
            heat += ThermalSignature.hotspot(px, py, pz, a.x(), a.y(), a.z(), this.left, 1.6)
               + ThermalSignature.hotspot(px, py, pz, b.x(), b.y(), b.z(), this.right, 1.6);
         }

         if (this.kind == 0 && py < 0.8 && Math.abs(px) > 0.6) {
            heat += Math.min(0.15, this.speed * 0.006);
         }

         if (this.kind == 4) {
            heat += F16Thermal.heat(px, py, pz, this.f16Rpm, this.f16Afterburner, this.f16Mach, this.f16Brakes);
         }

         heat *= this.cool;
         int value = (int)(Math.max(0.05, Math.min(0.98, heat)) * 255.0);
         this.out.vertex(x, y, z).color(value, value, value, 255);
         return this;
      }

      public VertexConsumer color(int r, int g, int b, int a) {
         return this;
      }

      public VertexConsumer uv(float u, float v) {
         this.out.uv(u, v);
         return this;
      }

      public VertexConsumer overlayCoords(int u, int v) {
         this.out.overlayCoords(u, v);
         return this;
      }

      public VertexConsumer uv2(int u, int v) {
         this.out.uv2(u, v);
         return this;
      }

      public VertexConsumer normal(float x, float y, float z) {
         this.out.normal(x, y, z);
         return this;
      }

      public void endVertex() {
         this.out.endVertex();
      }

      public void defaultColor(int r, int g, int b, int a) {
      }

      public void unsetDefaultColor() {
      }
   }

   private static final class MaskType extends RenderType {
      static final RenderType TYPE = create(
         "ivf_tss_heat_mask",
         DefaultVertexFormat.NEW_ENTITY,
         Mode.QUADS,
         262144,
         false,
         false,
         CompositeState.builder()
            .setShaderState(new ShaderStateShard(() -> Ah1zThermal.maskShader))
            .setDepthTestState(LEQUAL_DEPTH_TEST)
            .setCullState(NO_CULL)
            .setTransparencyState(NO_TRANSPARENCY)
            .setWriteMaskState(COLOR_WRITE)
            .createCompositeState(false)
      );

      private MaskType() {
         super("unused_tss", DefaultVertexFormat.NEW_ENTITY, Mode.QUADS, 256, false, false, () -> {}, () -> {});
      }
   }

   @EventBusSubscriber(
      modid = "ivf",
      value = {Dist.CLIENT},
      bus = Bus.MOD
   )
   public static final class Setup {
      @SubscribeEvent
      public static void shaders(RegisterShadersEvent event) throws IOException {
         event.registerShader(new ShaderInstance(event.getResourceProvider(), new ResourceLocation("ivf:ah1z_thermal"), DefaultVertexFormat.POSITION), s -> {
            Ah1zThermal.shader = s;
            Ah1zThermal.broken = false;
         });
         event.registerShader(
            new ShaderInstance(event.getResourceProvider(), new ResourceLocation("ivf:ah1z_thermal_display"), DefaultVertexFormat.POSITION),
            s -> Ah1zThermal.displayShader = s
         );
         event.registerShader(
            new ShaderInstance(event.getResourceProvider(), new ResourceLocation("ivf:ah1z_heat_mask"), DefaultVertexFormat.NEW_ENTITY),
            s -> Ah1zThermal.maskShader = s
         );
      }
   }
}
