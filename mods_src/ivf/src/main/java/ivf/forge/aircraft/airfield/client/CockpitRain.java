package ivf.forge.aircraft.airfield.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import ivf.aircraft.airfield.GlassRain;
import ivf.forge.aircraft.airfield.AirfieldWeather;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.aircraft.frame.client.AircraftClient;
import ivf.forge.client.IrisCompat;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.render.scene.RenderAssembly;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.RenderStateShard.ShaderStateShard;
import net.minecraft.client.renderer.RenderStateShard.TextureStateShard;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.client.renderer.RenderType.CompositeState.CompositeStateBuilder;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biome.Precipitation;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.slf4j.LoggerFactory;

public final class CockpitRain {
   private static final ResourceLocation RAIN = new ResourceLocation("minecraft", "textures/environment/rain.png");
   private static final ResourceLocation SNOW = new ResourceLocation("minecraft", "textures/environment/snow.png");
   private static final ResourceLocation WHITE = new ResourceLocation("minecraft", "textures/misc/white.png");
   private static final BufferBuilder BUILDER = new BufferBuilder(262144);
   private static final BufferSource BUFFERS = MultiBufferSource.immediate(BUILDER);
   public static final int RAIN_LAYERS = 6;
   public static final int SNOW_LAYERS = 8;
   public static final double RAIN_SPAN = 0.32;
   public static final double SNOW_SPAN = 0.45;
   public static final double TRICKLE = 0.25;
   public static final double SNOW_SLIDE = 0.06;
   public static final double PER_ACCEL = 0.012;
   public static final double FASTEST = 4.0;
   public static final double WET = 2.0;
   public static final double DRY = 25.0;
   public static final double SETTLE = 90.0;
   public static final double SETTLED_MOST = 0.7;
   public static final double BLOWN = 22.0;
   public static final double MELT = 40.0;
   public static final double DROP = 0.0015;
   private static final double FOLLOW = 0.35;
   private static final double GLASS_RANGE = 64.0;
   private static int entity = -1;
   private static boolean broken;
   private static double wetness;
   private static double snowfall;
   private static double settled;
   private static Vec3 air = Vec3.ZERO;
   private static Vec3 pull = new Vec3(0.0, -9.81, 0.0);
   private static Vec3 drawn = pull;
   private static double scroll;
   private static double slide;
   private static long lastNanos;
   public static double forcedRain = Double.NaN;
   public static double forcedSnow = Double.NaN;
   public static double forcedAirspeed = Double.NaN;
   public static double forcedSettled = Double.NaN;
   public static int glassQuads;
   public static int rainQuads;
   public static int snowQuads;
   public static int settledQuads;

   private CockpitRain() {
   }

   public static double wetness() {
      return wetness;
   }

   public static double settled() {
      return settled;
   }

   public static int count() {
      return (int)Math.ceil(6.0 * Math.min(1.5, wetness) - 1.0E-6);
   }

   public static double flowSpeed() {
      return Math.min(4.0, 0.25 + 0.012 * air.length());
   }

   public static void tick() {
      Minecraft mc = Minecraft.getInstance();
      if (!broken && mc.level != null && mc.player != null && !mc.isPaused()) {
         if (mc.player.getVehicle() instanceof AircraftEntity e) {
            if (e.getId() != entity) {
               clear();
               entity = e.getId();
            }

            try {
               step(mc, e, 0.05);
            } catch (RuntimeException var3) {
               fail(var3);
            }
         } else {
            clear();
         }
      }
   }

   private static void fail(RuntimeException failure) {
      broken = true;
      LoggerFactory.getLogger("ivf").error("IVF rain: the canopy's glass and weather failed and are off until the next start", failure);
   }

   private static void step(Minecraft mc, AircraftEntity e, double dt) {
      CockpitGlazing.Spec spec = CockpitGlazing.spec(e);
      if (spec != null) {
         CockpitGlazing.of(e);
         BodyState root = CockpitWeather.root(e, 1.0);
         if (root != null) {
            double k = spec.airspeedScale();
            Vec3 eye = root.worldPoint(spec.eye());
            Vec3 wind = AirfieldWeather.windOn(mc.level) ? AirfieldWeather.windAt(mc.level, eye.x(), eye.y(), eye.z()).vector() : Vec3.ZERO;
            Quat inverse = root.rotation().conjugate();
            Vec3 flight = Double.isNaN(forcedAirspeed)
               ? inverse.rotate(CockpitWeather.velocity(e).multiply(k).subtract(wind))
               : new Vec3(0.0, 0.0, forcedAirspeed);
            double airspeed = flight.length();
            air = airspeed < 0.001 ? Vec3.ZERO : flight.multiply(-GlassRain.air(airspeed, 0.0015) / airspeed);
            pull = inverse.rotate(new Vec3(0.0, -9.81, 0.0)).add(air);
            BlockPos pos = BlockPos.containing(eye.x(), eye.y() + 2.0, eye.z());
            double storm = mc.level.getThunderLevel(1.0F);
            double falling = falling(mc, pos);
            boolean snows = ((Biome)mc.level.getBiome(pos).value()).getPrecipitationAt(pos) == Precipitation.SNOW;
            double rain = Double.isNaN(forcedRain) ? (snows ? 0.0 : falling) : forcedRain;
            double snow = Double.isNaN(forcedSnow) ? (snows ? falling : 0.0) : forcedSnow;
            wetness = toward(wetness, rain < 0.01 ? 0.0 : rain * (1.0 + 0.5 * storm), dt, airspeed);
            snowfall = toward(snowfall, snow < 0.01 ? 0.0 : snow, dt, airspeed * 3.0);
            if (airspeed > 22.0) {
               settled -= dt * 0.25 * (airspeed / 22.0 - 0.6);
            } else if (snow > 0.01 && CockpitWeather.closed(e)) {
               settled += dt * snow * 0.7 / 90.0;
            } else {
               settled = settled - dt * (wetness > 0.1 ? 4 : 1) * 0.7 / 40.0;
            }

            settled = Double.isNaN(forcedSettled) ? Math.max(0.0, Math.min(0.7, settled)) : forcedSettled;
         }
      }
   }

   private static double toward(double now, double want, double dt, double airspeed) {
      now += (want - now) * Math.min(1.0, want > now ? dt / 2.0 : dt * (1.0 + airspeed / 30.0) / 25.0);
      return want == 0.0 && now < 0.02 ? 0.0 : now;
   }

   private static double falling(Minecraft mc, BlockPos pos) {
      if ((mc.level.isRaining() || !(mc.level.getRainLevel(1.0F) <= 0.0F))
         && mc.level.canSeeSky(pos)
         && mc.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) <= pos.getY()) {
         return ((Biome)mc.level.getBiome(pos).value()).getPrecipitationAt(pos) == Precipitation.NONE ? 0.0 : mc.level.getRainLevel(1.0F);
      } else {
         return 0.0;
      }
   }

   public static void stage(RenderLevelStageEvent event) {
      if (!broken) {
         boolean early = IrisCompat.shaderPackInUse() || Minecraft.useShaderTransparency();
         if (event.getStage() == (early ? Stage.AFTER_ENTITIES : Stage.AFTER_WEATHER)) {
            PoseStack view = RenderSystem.getModelViewStack();
            view.pushPose();
            view.setIdentity();
            RenderSystem.applyModelViewMatrix();

            try {
               draw(event);
            } catch (RuntimeException var7) {
               fail(var7);
            } finally {
               BUFFERS.endBatch();
               view.popPose();
               RenderSystem.applyModelViewMatrix();
            }
         }
      }
   }

   private static void draw(RenderLevelStageEvent event) {
      Minecraft mc = Minecraft.getInstance();
      settledQuads = 0;
      snowQuads = 0;
      rainQuads = 0;
      glassQuads = 0;
      if (mc.level != null && mc.player != null) {
         long now = System.nanoTime();
         double dt = lastNanos == 0L ? 0.0 : Math.min(0.1, (now - lastNanos) / 1.0E9);
         lastNanos = now;
         if (!mc.isPaused()) {
            scroll = scroll + flowSpeed() * dt;
            slide = slide + Math.min(4.0, 0.06 + 0.012 * air.length()) * dt;
            drawn = drawn.add(pull.subtract(drawn).multiply(Math.min(1.0, dt / 0.35)));
         }

         net.minecraft.world.phys.Vec3 cam = event.getCamera().getPosition();

         for (Entity other : mc.level.entitiesForRendering()) {
            if (other instanceof AircraftEntity e && e.getId() != entity) {
               CockpitGlazing.Spec spec = CockpitGlazing.spec(e);
               if (spec != null && spec.tinted() && !(e.distanceToSqr(cam) > 4096.0)) {
                  draw(event, mc, e, false);
               }
            }
         }

         if (mc.level.getEntity(entity) instanceof AircraftEntity ex) {
            draw(event, mc, ex, true);
         }
      }
   }

   private static void draw(RenderLevelStageEvent event, Minecraft mc, AircraftEntity e, boolean own) {
      CockpitGlazing.Spec spec = CockpitGlazing.spec(e);
      boolean weather = own && (wetness > 0.0 || snowfall > 0.0 || settled > 0.0);
      if (spec != null && (spec.tinted() || weather)) {
         CockpitGlazing glass = CockpitGlazing.of(e);
         if (glass != null) {
            BodyState root = CockpitWeather.root(e, event.getPartialTick());
            if (root != null) {
               net.minecraft.world.phys.Vec3 cam = event.getCamera().getPosition();
               Vec3 at = root.worldPoint(Vec3.ZERO);
               Quat q = root.rotation();
               Matrix4f fixed = new Matrix4f(event.getPoseStack().last().pose())
                  .translate((float)(at.x() - cam.x), (float)(at.y() - cam.y), (float)(at.z() - cam.z))
                  .rotate(new Quaternionf((float)q.x(), (float)q.y(), (float)q.z(), (float)q.w()));
               Matrix3f normal = new Matrix3f(fixed);
               HashMap<String, Matrix4f> poses = new HashMap<>();
               HashMap<String, Boolean> shut = new HashMap<>();

               for (String object : spec.opening()) {
                  RenderAssembly.LocalPose pose = AircraftClient.pose(e, object);
                  if (!pose.visible()) {
                     poses.put(object, null);
                  } else {
                     Vec3 o = pose.offset();
                     Quat r = pose.rotation();
                     poses.put(
                        object,
                        new Matrix4f(fixed)
                           .translate((float)o.x(), (float)o.y(), (float)o.z())
                           .rotate(new Quaternionf((float)r.x(), (float)r.y(), (float)r.z(), (float)r.w()))
                     );
                     int i = e.animations().index(object);
                     shut.put(object, i < 0 || e.animations().amount(i, event.getPartialTick()) < 0.05);
                  }
               }

               Vec3 eye = root.worldPoint(spec.eye());
               int light = LevelRenderer.getLightColor(mc.level, BlockPos.containing(eye.x(), eye.y(), eye.z()));
               boolean pack = IrisCompat.shaderPackInUse();
               if (spec.tinted() || wetness > 0.7) {
                  CockpitRain.Out out = new CockpitRain.Out(BUFFERS.getBuffer(CockpitRain.Types.get(WHITE, pack)), light, pack, normal);

                  for (CockpitGlazing.Pane pane : glass.panes) {
                     Matrix4f m = pane.object == null ? fixed : poses.get(pane.object);
                     if (m != null) {
                        out.normal(pane.normal);
                        if (own && wetness > 0.7 && !Boolean.FALSE.equals(shut.get(pane.object))) {
                           for (CockpitGlazing.Cell c : pane.runs) {
                              out.quad(m, c, 0.42F, 0.52F, 0.72F, (float)Math.min(0.16, 0.15 * wetness), 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0);
                              glassQuads++;
                           }
                        }

                        if (spec.tinted()) {
                           for (CockpitGlazing.Cell c : pane.cells) {
                              if (c.paint() == 2) {
                                 out.quad(m, c, 0.72F, 0.85F, 0.89F, own ? 0.14F : 0.24F, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0);
                              } else if (c.paint() == 1) {
                                 out.quad(m, c, 0.88F, 0.96F, 1.0F, own ? 0.1F : 0.3F, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0);
                              } else {
                                 out.quad(m, c, 0.58F, 0.74F, 0.8F, 0.13F, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0);
                              }

                              glassQuads++;
                           }
                        }
                     }
                  }

                  BUFFERS.endBatch();
               }

               if (own) {
                  if (settled > 0.0) {
                     CockpitRain.Out out = new CockpitRain.Out(BUFFERS.getBuffer(CockpitRain.Types.get(WHITE, pack)), light, pack, normal);

                     for (CockpitGlazing.Pane panex : glass.panes) {
                        Matrix4f m = panex.object == null ? fixed : poses.get(panex.object);
                        double lies = Math.min(1.0, panex.normal.y() * 1.5);
                        if (m != null && !(lies <= 0.15) && !Boolean.FALSE.equals(shut.get(panex.object))) {
                           out.normal(panex.normal);
                           double tall = Math.max(0.05, panex.high - panex.low);

                           for (CockpitGlazing.Cell c : panex.cells) {
                              double height = (c.a().y() - panex.low) / tall;
                              Vec3 ab = c.b().subtract(c.a());
                              Vec3 ad = c.d().subtract(c.a());

                              for (int i = 0; i < 4; i++) {
                                 int h = (c.seed() * 4 + i) * -1640531535;
                                 h ^= h >>> 15;
                                 h *= -2048144777;
                                 h ^= h >>> 13;
                                 double chance = (h & 65535) / 65536.0;
                                 if (!(settled * lies <= 0.6 * chance + 0.4 * Math.max(0.0, Math.min(1.0, height)))) {
                                    Vec3 a = c.a().add(ab.multiply((i & 1) * 0.5)).add(ad.multiply((i >> 1) * 0.5)).add(panex.normal.multiply(0.004));
                                    Vec3 b = a.add(ab.multiply(0.5));
                                    Vec3 d = a.add(ad.multiply(0.5));
                                    float tone = 0.9F + 0.1F * ((h >>> 16 & 7) / 7.0F);
                                    out.quad(m, a, b, b.add(d).subtract(a), d, tone, tone, 1.0F, 0.93F);
                                    settledQuads++;
                                 }
                              }
                           }
                        }
                     }

                     BUFFERS.endBatch();
                  }

                  if (wetness > 0.0) {
                     rainQuads = sheets(glass, poses, shut, fixed, normal, light, pack, RAIN, Math.min(1.5, wetness) * 6.0, 0.32, scroll);
                  }

                  if (snowfall > 0.0) {
                     snowQuads = sheets(glass, poses, shut, fixed, normal, light, pack, SNOW, Math.min(1.5, snowfall) * 8.0, 0.45, slide);
                  }
               }
            }
         }
      }
   }

   private static int sheets(
      CockpitGlazing glass,
      Map<String, Matrix4f> poses,
      Map<String, Boolean> shut,
      Matrix4f fixed,
      Matrix3f normal,
      int light,
      boolean pack,
      ResourceLocation sheet,
      double layers,
      double span,
      double run
   ) {
      CockpitRain.Out out = new CockpitRain.Out(BUFFERS.getBuffer(CockpitRain.Types.get(sheet, pack)), light, pack, normal);
      int quads = 0;

      for (CockpitGlazing.Pane pane : glass.panes) {
         Matrix4f m = pane.object == null ? fixed : poses.get(pane.object);
         if (m != null && !Boolean.FALSE.equals(shut.get(pane.object))) {
            Vec3 n = pane.normal;
            Vec3 along = drawn.subtract(n.multiply(drawn.dot(n)));
            if (!(along.lengthSquared() < 1.0E-4)) {
               along = along.normalized();
               Vec3 side = n.cross(along);
               out.normal(n);

               for (int layer = 0; layer < layers; layer++) {
                  float alpha = (float)Math.min(1.0, layers - layer);
                  double size = span * (1.0 + 0.17 * (layer % 3));
                  double u0 = layer * 0.37;
                  double v0 = layer * 0.23;
                  double pace = 1.0 + 0.13 * (layer * 2 % 5);

                  for (CockpitGlazing.Cell c : pane.runs) {
                     out.quad(
                        m,
                        c,
                        1.0F,
                        1.0F,
                        1.0F,
                        alpha,
                        u(c.a(), pane, side, size) + u0,
                        v(c.a(), pane, along, size, run * pace) + v0,
                        u(c.b(), pane, side, size) + u0,
                        v(c.b(), pane, along, size, run * pace) + v0,
                        u(c.c(), pane, side, size) + u0,
                        v(c.c(), pane, along, size, run * pace) + v0,
                        u(c.d(), pane, side, size) + u0,
                        v(c.d(), pane, along, size, run * pace) + v0
                     );
                     quads++;
                  }
               }
            }
         }
      }

      BUFFERS.endBatch();
      return quads;
   }

   private static double u(Vec3 p, CockpitGlazing.Pane pane, Vec3 side, double size) {
      return p.subtract(pane.middle).dot(side) / size;
   }

   private static double v(Vec3 p, CockpitGlazing.Pane pane, Vec3 along, double size, double run) {
      return p.subtract(pane.middle).dot(along) / (size * 4.0) - run / (size * 4.0) % 1.0;
   }

   public static void clear() {
      entity = -1;
      settled = 0.0;
      snowfall = 0.0;
      wetness = 0.0;
      slide = 0.0;
      scroll = 0.0;
      lastNanos = 0L;
   }

   private static final class Out {
      private final VertexConsumer out;
      private final int light;
      private final boolean pack;
      private final Matrix3f normals;
      private float nx;
      private float ny;
      private float nz;

      Out(VertexConsumer out, int light, boolean pack, Matrix3f normals) {
         this.out = out;
         this.light = light;
         this.pack = pack;
         this.normals = normals;
      }

      void normal(Vec3 n) {
         this.nx = (float)n.x();
         this.ny = (float)n.y();
         this.nz = (float)n.z();
      }

      void quad(
         Matrix4f m,
         CockpitGlazing.Cell c,
         float r,
         float g,
         float b,
         float a,
         double ua,
         double va,
         double ub,
         double vb,
         double uc,
         double vc,
         double ud,
         double vd
      ) {
         this.vertex(m, c.a(), r, g, b, a, ua, va);
         this.vertex(m, c.b(), r, g, b, a, ub, vb);
         this.vertex(m, c.c(), r, g, b, a, uc, vc);
         this.vertex(m, c.d(), r, g, b, a, ud, vd);
      }

      void quad(Matrix4f m, Vec3 pa, Vec3 pb, Vec3 pc, Vec3 pd, float r, float g, float b, float a) {
         this.vertex(m, pa, r, g, b, a, 0.0, 0.0);
         this.vertex(m, pb, r, g, b, a, 0.0, 0.0);
         this.vertex(m, pc, r, g, b, a, 0.0, 0.0);
         this.vertex(m, pd, r, g, b, a, 0.0, 0.0);
      }

      private void vertex(Matrix4f m, Vec3 p, float r, float g, float b, float a, double u, double v) {
         float x = (float)p.x();
         float y = (float)p.y();
         float z = (float)p.z();
         if (this.pack) {
            this.out
               .vertex(m, x, y, z)
               .color(r, g, b, a)
               .uv((float)u, (float)v)
               .overlayCoords(OverlayTexture.NO_OVERLAY)
               .uv2(this.light)
               .normal(this.normals, this.nx, this.ny, this.nz)
               .endVertex();
         } else {
            this.out.vertex(m, x, y, z).uv((float)u, (float)v).color(r, g, b, a).uv2(this.light).endVertex();
         }
      }
   }

   private static final class Types extends RenderType {
      private static final Map<ResourceLocation, RenderType> PLAIN = new HashMap<>();
      private static final Map<ResourceLocation, RenderType> PACK = new HashMap<>();

      private Types() {
         super("unused", DefaultVertexFormat.PARTICLE, Mode.QUADS, 256, false, false, () -> {}, () -> {});
      }

      static RenderType get(ResourceLocation texture, boolean pack) {
         // Iris recognises the built-in entity translucent RenderType and routes
         // it to the correct framebuffer with the pack's blending rules.
         if (pack) return RenderType.entityTranslucent(texture);

         return (pack ? PACK : PLAIN)
            .computeIfAbsent(
               texture,
               t -> {
                  CompositeStateBuilder state = CompositeState.builder()
                     .setShaderState(new ShaderStateShard(pack ? GameRenderer::getRendertypeEntityTranslucentShader : GameRenderer::getParticleShader))
                     .setTextureState(new TextureStateShard(t, false, false))
                     .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                     .setCullState(NO_CULL)
                     .setLightmapState(LIGHTMAP)
                     .setDepthTestState(LEQUAL_DEPTH_TEST)
                     .setWriteMaskState(COLOR_WRITE);
                  if (pack) {
                     state.setOverlayState(OVERLAY);
                  }

                  return create(
                     pack ? "ivf_cockpit_glass_pack" : "ivf_cockpit_glass",
                     pack ? DefaultVertexFormat.NEW_ENTITY : DefaultVertexFormat.PARTICLE,
                     Mode.QUADS,
                     1024,
                     false,
                     false,
                     state.createCompositeState(false)
                  );
               }
            );
      }
   }
}
