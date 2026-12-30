package ivf.forge.client.light;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import ivf.forge.aircraft.ah1z.client.Ah1zThermal;
import ivf.forge.client.ForgeModelResources;
import ivf.forge.client.HumveeClient;
import ivf.forge.client.IrisCompat;
import ivf.forge.vehicle.HumveeEntity;
import ivf.humvee.CabinGarland;
import ivf.humvee.HumveeVariant;
import ivf.humvee.VehicleKit;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.render.model.ObjModel;
import ivf.render.scene.RenderAssembly;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.CompletableFuture;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.slf4j.LoggerFactory;

public final class GarlandRenderer {
   private static final ResourceLocation TEXTURE = new ResourceLocation("ivf", "textures/cages/garland.png");
   private static final RenderType SOLID = RenderType.entityCutoutNoCull(TEXTURE);
   static final double NEAR = 14.0;
   static final double CROWD = 6.0;
   static final double FAR = 34.0;
   static final double LOD = 72.0;
   private static final double PEEK = 0.13;
   private static final double WIRE = 0.0034;
   private static final double CAP = 0.0062;
   private static final double GLASS = 0.0088;
   private static final double CAP_END = 0.01;
   private static final double GLASS_END = 0.031;
   private static final float[] WIRE_UV = new float[]{0.0F, 0.0F, 0.25F, 0.25F};
   private static final float[] CAP_UV = new float[]{0.25F, 0.0F, 0.5F, 0.25F};
   private static final float[] GLASS_UV = new float[]{0.0F, 0.5F, 0.25F, 1.0F};
   private static final GarlandRenderer.Shape NONE = new GarlandRenderer.Shape(
      0, new float[0], new float[0], new float[0], new int[0], new float[0], new float[0], new float[0], Vec3.ZERO
   );
   private static final Map<HumveeVariant, CompletableFuture<GarlandRenderer.Shape>> SHAPES = new EnumMap<>(HumveeVariant.class);
   private static long generation = -1L;
   private static final Map<Entity, GarlandRenderer.Swing> SWINGS = new WeakHashMap<>();
   private static final int LEVELS = 256;
   private static final GarlandRenderer.Slot[] SLOTS = new GarlandRenderer.Slot[24];
   private static final GarlandRenderer.Slot ALONE = new GarlandRenderer.Slot();
   private static int slots;
   private static int near;
   private static int nearLast;
   private static boolean world;
   private static boolean broken;
   private static final BufferBuilder BUILDER;
   private static final BufferSource BUFFERS;
   private static final Matrix4f MODEL;
   private static final Quaternionf ROTATION;
   private static final Vector3f[] NORMALS;
   private static boolean packed;
   private static int packLight;
   private static float packAlpha;

   private GarlandRenderer() {
   }

   static void invalidate() {
      SHAPES.clear();
      generation = -1L;
      broken = false;
   }

   static void begin() {
      world = true;
      slots = 0;
      nearLast = near;
      near = 0;
   }

   public static boolean inWorld() {
      return world;
   }

   public static int count() {
      return Math.max(near, nearLast);
   }

   public static void draw(
      Entity entity, float partial, RenderAssembly.Frame frame, PoseStack stack, Vec3 anchor, Vec3 camera, MultiBufferSource buffers, int light
   ) {
      if (!broken && entity instanceof HumveeEntity vehicle && (vehicle.kitMask() & VehicleKit.GARLAND.bit()) != 0) {
         if (!IrisCompat.shadowPass() && !Ah1zThermal.maskPass()) {
            double distance = world ? anchor.subtract(camera).length() : 1.0;
            if (!(distance > 72.0)) {
               try {
                  GarlandRenderer.Shape shape = shape(vehicle.variant());
                  BodyState hull = frame.snapshot().bodies().get(vehicle.rig().car().chassis().id());
                  if (shape.lamps() == 0 || hull == null) {
                     return;
                  }

                  GarlandRenderer.Slot slot = world ? (slots < SLOTS.length ? SLOTS[slots++] : null) : ALONE;
                  if (slot == null) {
                     return;
                  }

                  Vec3 down = hull.rotation().conjugate().rotate(swing(entity, hull));
                  Quat q = hull.rotation();
                  Vec3 p = hull.position().subtract(anchor);
                  ROTATION.set((float)q.x(), (float)q.y(), (float)q.z(), (float)q.w());
                  slot.shape = shape;
                  slot.distance = distance;
                  slot.dx = (float)down.x();
                  slot.dy = (float)down.y();
                  slot.dz = (float)down.z();
                  slot.dark = dark(vehicle, partial, light);
                  slot.hull.set(stack.last().pose()).translate((float)p.x(), (float)p.y(), (float)p.z()).rotate(ROTATION);
                  levels(slot, entity.getId(), ((double)(vehicle.level().getGameTime() % 1728000L) + partial) / 20.0);
                  boolean close = distance < 14.0;
                  if (close && world) {
                     near++;
                  }

                  if (close && (nearLast <= 4 || distance < 6.0)) {
                     solid(slot, stack, buffers.getBuffer(SOLID), light);
                  }

                  if (!world) {
                     shine(slot, buffers.getBuffer(RenderType.eyes(LightTextures.garland())), true);
                  }
               } catch (RuntimeException var18) {
                  failed(var18);
               }
            }
         }
      }
   }

   private static void failed(RuntimeException failure) {
      broken = true;
      LoggerFactory.getLogger(GarlandRenderer.class).error("IVF garland: drawing failed, off until the next reload", failure);
   }

   static void shine(boolean particles) {
      world = false;
      if (slots == 0 || broken) {
         slots = 0;
      } else if (particles != IrisCompat.shaderPackInUse()) {
         if (particles) {
            slots = 0;
         }
      } else {
         try {
            if (particles) {
               pack();
            } else {
               VertexConsumer out = BUFFERS.getBuffer(RenderType.eyes(LightTextures.garland()));

               for (int i = 0; i < slots; i++) {
                  shine(SLOTS[i], out, false);
               }
            }
         } catch (RuntimeException var6) {
            failed(var6);
         } finally {
            slots = 0;
            packed = false;
            if (!particles) {
               BUFFERS.endBatch();
            }
         }
      }
   }

   private static void pack() {
      boolean mark = IrisCompat.additiveMark();
      packed = true;
      packLight = 15728880 | (mark ? 256 : 0);
      packAlpha = mark ? 0.5F : 0.35F;
      Minecraft.getInstance().gameRenderer.lightTexture().turnOnLightLayer();
      RenderSystem.setShader(IrisCompat::particleShader);
      RenderSystem.setShaderTexture(0, LightTextures.garlandPack());
      RenderSystem.enableDepthTest();
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.depthMask(false);

      try {
         BUILDER.begin(Mode.QUADS, DefaultVertexFormat.PARTICLE);

         for (int i = 0; i < slots; i++) {
            shine(SLOTS[i], BUILDER, false);
         }

         BufferUploader.drawWithShader(BUILDER.end());
      } finally {
         if (BUILDER.building()) {
            BUILDER.discard();
         }

         RenderSystem.depthMask(true);
         RenderSystem.disableBlend();
         Minecraft.getInstance().gameRenderer.lightTexture().turnOffLightLayer();
      }
   }

   private static float dark(HumveeEntity vehicle, float partial, int light) {
      float sky = vehicle.level() instanceof ClientLevel level ? Math.max(0.0F, (level.getSkyDarken(partial) - 0.2F) / 0.8F) : 1.0F;
      float ambient = Math.max(LightTexture.block(light) / 15.0F * 0.7F, LightTexture.sky(light) / 15.0F * sky);
      return Math.max(0.0F, Math.min(1.0F, (0.78F - ambient) / 0.6F));
   }

   private static void levels(GarlandRenderer.Slot slot, int seed, double time) {
      double phase = time / 14.0 + seed * 0.37 % 4.0;
      int one = (int)Math.floor(phase);
      double mix = (phase - one - 0.857) / 0.143;
      mix = mix <= 0.0 ? 0.0 : mix * mix * (3.0 - 2.0 * mix);
      int i = 0;

      for (int n = Math.min(256, slot.shape.lamps()); i < n; i++) {
         double a = level(one & 3, time, i, slot.shape.colour()[i]);
         slot.level[i] = (float)(mix == 0.0 ? a : a + (level(one + 1 & 3, time, i, slot.shape.colour()[i]) - a) * mix);
      }
   }

   private static double level(int programme, double time, int lamp, int colour) {
      return switch (programme) {
         case 0 -> 0.95;
         case 1 -> 0.6 + 0.4 * Math.sin((Math.PI * 2) * (time * 0.24 - lamp * 0.045));
         case 2 -> {
            double k = 0.5 + 0.5 * Math.cos((Math.PI * 2) * (time / 7.0 - colour / 5.0));
            yield 0.16 + 0.84 * k * k;
         }
         default -> {
            double h = lamp * 0.6180339 % 1.0;
            yield 0.6 + 0.4 * Math.sin(time * (1.1 + h * 1.4) + h * 40.0);
         }
      };
   }

   private static Vec3 swing(Entity entity, BodyState hull) {
      GarlandRenderer.Swing s = SWINGS.computeIfAbsent(entity, e -> new GarlandRenderer.Swing());
      long now = System.nanoTime();
      double dt = (now - s.nanos) * 1.0E-9;
      Vec3 at = hull.position();
      if (s.at == null || dt > 0.5 || at.subtract(s.at).length() > 4.0) {
         s.at = at;
         s.speed = s.lean = s.rate = Vec3.ZERO;
         s.nanos = now;
      } else if (dt > 0.002) {
         Vec3 speed = at.subtract(s.at).multiply(1.0 / dt);
         double k = 1.0 - Math.exp(-dt / 0.09);
         Vec3 pull = speed.subtract(s.speed).multiply(1.1326311020500621);
         s.speed = s.speed.add(speed.subtract(s.speed).multiply(k));
         double g = pull.length();
         if (g > 0.6) {
            pull = pull.multiply(0.6 / g);
         }

         for (double left = Math.min(dt, 0.1); left > 1.0E-6; left -= 0.02) {
            double h = Math.min(left, 0.02);
            s.rate = s.rate.add(s.lean.add(pull).multiply(-100.0 * h)).multiply(Math.exp(-3.2 * h));
            s.lean = s.lean.add(s.rate.multiply(h));
         }

         s.at = at;
         s.nanos = now;
      }

      return new Vec3(s.lean.x(), -1.0 + s.lean.y() * 0.5, s.lean.z()).normalized();
   }

   private static void solid(GarlandRenderer.Slot slot, PoseStack stack, VertexConsumer out, int light) {
      Matrix4f m = slot.hull;
      float dx = slot.dx;
      float dy = slot.dy;
      float dz = slot.dz;
      Matrix3f normal = stack.last().normal();

      for (int i = 0; i < 6; i++) {
         float s = i % 2 == 0 ? 1.0F : -1.0F;
         NORMALS[i].set(i < 2 ? s : 0.0F, i / 2 == 1 ? s : 0.0F, i > 3 ? s : 0.0F).rotate(ROTATION);
         normal.transform(NORMALS[i]).normalize();
      }

      Vector3f up = normal.transform(NORMALS[6].set(0.0F, 1.0F, 0.0F)).normalize();
      int lit = LightTexture.pack(Math.max(10, LightTexture.block(light)), LightTexture.sky(light));
      float[] v = slot.shape.wire();

      for (int i = 0; i < v.length; i += 7) {
         float w = v[i + 3];
         Vector3f n = NORMALS[(int)v[i + 6]];
         vertex(out, m, v[i] + dx * w, v[i + 1] + dy * w, v[i + 2] + dz * w, 1.0F, 1.0F, 1.0F, v[i + 4], v[i + 5], lit, n);
      }

      v = slot.shape.glass();
      int i = 0;

      for (int j = 0; i < slot.shape.lamps(); i++) {
         float[] c = CabinGarland.COLOURS[slot.shape.colour()[i]];
         float b = slot.level[Math.min(i, 255)];
         float k = 0.22F + 0.6F * b;
         float white = 0.02F + 0.24F * b;

         for (int e = j + 120; j < e; j += 6) {
            float w = v[j + 3];
            vertex(
               out,
               m,
               v[j] + dx * w,
               v[j + 1] + dy * w,
               v[j + 2] + dz * w,
               c[0] * k + white,
               c[1] * k + white,
               c[2] * k + white,
               v[j + 4],
               v[j + 5],
               15728880,
               up
            );
         }
      }
   }

   private static void vertex(VertexConsumer out, Matrix4f m, float x, float y, float z, float r, float g, float b, float u, float v, int light, Vector3f n) {
      out.vertex(
         m.m00() * x + m.m10() * y + m.m20() * z + m.m30(),
         m.m01() * x + m.m11() * y + m.m21() * z + m.m31(),
         m.m02() * x + m.m12() * y + m.m22() * z + m.m32(),
         Math.min(1.0F, r),
         Math.min(1.0F, g),
         Math.min(1.0F, b),
         1.0F,
         u,
         v,
         OverlayTexture.NO_OVERLAY,
         light,
         n.x(),
         n.y(),
         n.z()
      );
   }

   private static void shine(GarlandRenderer.Slot slot, VertexConsumer out, boolean screen) {
      Matrix4f m = slot.hull;
      GarlandRenderer.Shape shape = slot.shape;
      float dx = slot.dx;
      float dy = slot.dy;
      float dz = slot.dz;
      double distance = slot.distance;
      if (distance < 14.0) {
         float gain = 0.05F + 0.62F * slot.dark;
         float[] s = shape.splash();

         for (int i = 0; i < shape.lamps(); i++) {
            float f = shape.force()[i] * slot.level[i] * gain;
            if (!(f < 0.01F)) {
               float[] c = CabinGarland.COLOURS[shape.colour()[i]];

               for (int k = 0; k < 4; k++) {
                  corner(out, m, s, i * 12 + k * 3, k, c[0] * f, c[1] * f, c[2] * f);
               }

               if (screen) {
                  for (int k = 3; k >= 0; k--) {
                     corner(out, m, s, i * 12 + k * 3, k, c[0] * f, c[1] * f, c[2] * f);
                  }
               }
            }
         }
      }

      boolean far = distance > 34.0;
      float scale = (float)Math.sqrt(m.m00() * m.m00() + m.m01() * m.m01() + m.m02() * m.m02());
      Vec3 mid = shape.centre();
      double ex = m.m00() * mid.x() + m.m10() * mid.y() + m.m20() * mid.z() + m.m30();
      double ey = m.m01() * mid.x() + m.m11() * mid.y() + m.m21() * mid.z() + m.m31();
      double ez = m.m02() * mid.x() + m.m12() * mid.y() + m.m22() * mid.z() + m.m32();
      float out1 = screen ? 0.0F : (float)Math.max(0.0, Math.min(1.0, (Math.sqrt(ex * ex + ey * ey + ez * ez) / scale - 1.6) / 1.4));
      float[] peek = shape.peek();
      float half = (float)(far ? Math.max(0.15, distance * 0.0052) : Math.max(0.052 + 0.05 * out1, distance * 0.0046)) * scale;
      float gain = (0.22F + 0.78F * slot.dark) * (far ? 0.75F : 0.62F) * (float)Math.min(1.0, (72.0 - distance) / 12.0);
      float[] l = shape.lamp();

      for (int ix = 0; ix < shape.lamps(); ix += far ? 3 : 1) {
         float x = l[ix * 4] + dx * l[ix * 4 + 3] + peek[ix * 2] * out1;
         float y = l[ix * 4 + 1] + dy * l[ix * 4 + 3] + peek[ix * 2 + 1] * out1;
         float z = l[ix * 4 + 2] + dz * l[ix * 4 + 3];
         float b = slot.level[ix] * gain;
         if (!(b < 0.01F)) {
            float[] c = CabinGarland.COLOURS[shape.colour()[ix]];
            float a = m.m00() * x + m.m10() * y + m.m20() * z + m.m30();
            float h = m.m01() * x + m.m11() * y + m.m21() * z + m.m31();
            float d = m.m02() * x + m.m12() * y + m.m22() * z + m.m32();
            if (!screen) {
               float to = (float)Math.sqrt(a * a + h * h + d * d);
               float near = 1.0F - Math.min(0.5F, 0.014F / Math.max(0.02F, to));
               a *= near;
               h *= near;
               d *= near;
            }

            float r = c[0] * b;
            float g = c[1] * b;
            float e = c[2] * b;
            glow(out, a - half, h - half, d, 0.0F, 1.0F, r, g, e);
            glow(out, a + half, h - half, d, 1.0F, 1.0F, r, g, e);
            glow(out, a + half, h + half, d, 1.0F, 0.0F, r, g, e);
            glow(out, a - half, h + half, d, 0.0F, 0.0F, r, g, e);
            if (screen) {
               glow(out, a - half, h + half, d, 0.0F, 0.0F, r, g, e);
               glow(out, a + half, h + half, d, 1.0F, 0.0F, r, g, e);
               glow(out, a + half, h - half, d, 1.0F, 1.0F, r, g, e);
               glow(out, a - half, h - half, d, 0.0F, 1.0F, r, g, e);
            }
         }
      }
   }

   private static void corner(VertexConsumer out, Matrix4f m, float[] s, int at, int corner, float r, float g, float b) {
      float x = s[at];
      float y = s[at + 1];
      float z = s[at + 2];
      glow(
         out,
         m.m00() * x + m.m10() * y + m.m20() * z + m.m30(),
         m.m01() * x + m.m11() * y + m.m21() * z + m.m31(),
         m.m02() * x + m.m12() * y + m.m22() * z + m.m32(),
         corner != 1 && corner != 2 ? 0.0F : 1.0F,
         corner < 2 ? 1.0F : 0.0F,
         r,
         g,
         b
      );
   }

   private static void glow(VertexConsumer out, float x, float y, float z, float u, float v, float r, float g, float b) {
      if (packed) {
         float a = Math.max(r, Math.max(g, b));
         if (a > 0.0F) {
            r /= a;
            g /= a;
            b /= a;
         }

         out.vertex(x, y, z).uv(u, v).color(r, g, b, Math.min(1.0F, a * packAlpha)).uv2(packLight).endVertex();
      } else {
         out.vertex(x, y, z, r, g, b, 1.0F, u, v, OverlayTexture.NO_OVERLAY, 15728880, 0.0F, 0.0F, 1.0F);
      }
   }

   private static GarlandRenderer.Shape shape(HumveeVariant variant) {
      ForgeModelResources resources = ForgeModelResources.get();
      if (generation != resources.generation()) {
         SHAPES.clear();
         generation = resources.generation();
      }

      CompletableFuture<GarlandRenderer.Shape> found = SHAPES.get(variant);
      if (found == null) {
         ObjModel body = HumveeClient.body(variant);
         if (body == null) {
            return NONE;
         }

         ResourceLocation texture = ResourceLocation.tryParse(variant.texture(variant.liveries().get(0)));
         ResourceManager files = Minecraft.getInstance().getResourceManager();
         found = CompletableFuture.supplyAsync(
            () -> {
               try {
                  GarlandRenderer.Shape var8;
                  try (InputStream in = files.open(texture)) {
                     NativeImage image = NativeImage.read(in);

                     try {
                        int w = image.getWidth();
                        int h = image.getHeight();
                        var8 = build(
                           CabinGarland.layout(
                              variant,
                              body,
                              (u, v) -> image.getPixelRGBA(Math.floorMod((int)Math.floor(u * w), w), Math.floorMod((int)Math.floor(v * h), h)) >>> 24 < 26
                           )
                        );
                     } catch (Throwable var11) {
                        if (image != null) {
                           try {
                              image.close();
                           } catch (Throwable var10) {
                              var11.addSuppressed(var10);
                           }
                        }

                        throw var11;
                     }

                     if (image != null) {
                        image.close();
                     }
                  }

                  return var8;
               } catch (RuntimeException | IOException var13) {
                  LoggerFactory.getLogger(GarlandRenderer.class).warn("IVF garland: no place for it in {}", variant, var13);
                  return NONE;
               }
            },
            Util.backgroundExecutor()
         );
         SHAPES.put(variant, found);
      }

      return found.getNow(NONE);
   }

   private static GarlandRenderer.Shape build(CabinGarland.Layout layout) {
      GarlandRenderer.Out wire = new GarlandRenderer.Out(16384);
      GarlandRenderer.Out glass = new GarlandRenderer.Out(32768);
      int n = Math.min(256, layout.bulbs().size());

      for (CabinGarland.Span s : layout.spans()) {
         Vec3 d = s.b().subtract(s.a());
         double length = d.length();
         if (!(length < 1.0E-4)) {
            d = d.multiply(1.0 / length);
            Vec3 u = (Math.abs(d.y()) > 0.8 ? Vec3.X : Vec3.Y).cross(d).normalized();
            Vec3 w = d.cross(u);
            int parts = s.sag() < 0.006 ? 1 : (length > 0.2 ? 5 : 3);

            for (int side = 0; side < 4; side++) {
               double a = (Math.PI / 2) * side;
               double b = a + (Math.PI / 2);
               Vec3 p = u.multiply(Math.cos(a) * 0.0034).add(w.multiply(Math.sin(a) * 0.0034));
               Vec3 q = u.multiply(Math.cos(b) * 0.0034).add(w.multiply(Math.sin(b) * 0.0034));
               int normal = axis(p.add(q));

               for (int i = 0; i < parts; i++) {
                  double t0 = (double)i / parts;
                  double t1 = (double)(i + 1) / parts;
                  double g0 = s.sag() * 4.0 * t0 * (1.0 - t0);
                  double g1 = s.sag() * 4.0 * t1 * (1.0 - t1);
                  Vec3 p0 = s.a().add(d.multiply(length * t0));
                  Vec3 p1 = s.a().add(d.multiply(length * t1));
                  solid(wire, p0.add(p), g0, WIRE_UV[0], WIRE_UV[1], normal);
                  solid(wire, p0.add(q), g0, WIRE_UV[2], WIRE_UV[1], normal);
                  solid(wire, p1.add(q), g1, WIRE_UV[2], WIRE_UV[3], normal);
                  solid(wire, p1.add(p), g1, WIRE_UV[0], WIRE_UV[3], normal);
               }
            }
         }
      }

      float[] lamp = new float[n * 4];
      float[] peek = new float[n * 2];
      int[] colour = new int[n];
      float[] splash = new float[n * 12];
      float[] force = new float[n];

      for (int i = 0; i < n; i++) {
         CabinGarland.Bulb b = layout.bulbs().get(i);
         CabinGarland.Span sx = layout.spans().get(b.span());
         double t = b.t();
         double sag = sx.sag() * 4.0 * t * (1.0 - t);
         Vec3 p = sx.a().add(sx.b().subtract(sx.a()).multiply(t));
         colour[i] = b.colour();
         box(wire, p, 0.0, 0.01, 0.0062, sag, b.lies(), CAP_UV, true);
         box(glass, p, 0.01, 0.031, 0.0088, sag, b.lies(), GLASS_UV, false);
         double middle = 0.0205;
         lamp[i * 4] = (float)p.x();
         lamp[i * 4 + 1] = (float)(p.y() + (b.lies() ? middle : 0.0));
         lamp[i * 4 + 2] = (float)p.z();
         lamp[i * 4 + 3] = (float)(b.lies() ? 0.0 : sag + middle);
         double px = -p.x();
         double py = layout.centre().y() - p.y();
         double far = Math.max(1.0, Math.sqrt(px * px + py * py) / 0.13);
         peek[i * 2] = (float)(px / far);
         peek[i * 2 + 1] = (float)(py / far);
         if (b.splash() != null && i % 2 != 1) {
            Vec3 normal = b.normal();
            Vec3 u = (Math.abs(normal.y()) > 0.9 ? Vec3.X : Vec3.Y).cross(normal).normalized();
            Vec3 w = normal.cross(u);
            force[i] = (float)(b.strength() * 0.8);

            for (int k = 0; k < 4; k++) {
               Vec3 c = b.splash().add(u.multiply(k != 1 && k != 2 ? -b.radius() : b.radius())).add(w.multiply(k < 2 ? -b.radius() : b.radius()));
               splash[i * 12 + k * 3] = (float)c.x();
               splash[i * 12 + k * 3 + 1] = (float)c.y();
               splash[i * 12 + k * 3 + 2] = (float)c.z();
            }
         }
      }

      return new GarlandRenderer.Shape(n, wire.done(), glass.done(), lamp, colour, splash, force, peek, layout.centre());
   }

   private static int axis(Vec3 v) {
      double x = Math.abs(v.x());
      double y = Math.abs(v.y());
      double z = Math.abs(v.z());
      return x >= y && x >= z ? (v.x() > 0.0 ? 0 : 1) : (y >= z ? (v.y() > 0.0 ? 2 : 3) : (v.z() > 0.0 ? 4 : 5));
   }

   private static void solid(GarlandRenderer.Out out, Vec3 p, double pull, float u, float v, int normal) {
      out.add(p.x(), p.y(), p.z(), pull, u, v, normal);
   }

   private static void box(GarlandRenderer.Out out, Vec3 p, double from, double to, double r, double sag, boolean lies, float[] uv, boolean normal) {
      double[][] at = new double[][]{{-r, -r}, {r, -r}, {r, r}, {-r, r}};

      for (int side = 0; side < 5; side++) {
         for (int k = 0; k < 4; k++) {
            boolean end = side == 4 || k > 1;
            double[] c = side == 4 ? at[k] : at[(side + (k != 1 && k != 2 ? 0 : 1)) % 4];
            double along = end ? to : from;
            float u = k != 1 && k != 2 ? uv[0] : uv[2];
            float v = side == 4 ? uv[3] - (k > 1 ? 0.12F : 0.0F) : (end ? uv[3] : uv[1]);
            out.add(p.x() + c[0], p.y() + (lies ? along : 0.0), p.z() + c[1], lies ? 0.0 : sag + along, u, v);
            if (normal) {
               out.add(side == 4 ? (lies ? 2.0 : 3.0) : new int[]{5, 0, 4, 1}[side]);
            }
         }
      }
   }

   static {
      for (int i = 0; i < SLOTS.length; i++) {
         SLOTS[i] = new GarlandRenderer.Slot();
      }

      BUILDER = new BufferBuilder(65536);
      BUFFERS = MultiBufferSource.immediate(BUILDER);
      MODEL = new Matrix4f();
      ROTATION = new Quaternionf();
      NORMALS = new Vector3f[7];

      for (int i = 0; i < NORMALS.length; i++) {
         NORMALS[i] = new Vector3f();
      }
   }

   private static final class Out {
      float[] data;
      int n;

      Out(int size) {
         this.data = new float[size];
      }

      void add(double... v) {
         if (this.n + v.length > this.data.length) {
            this.data = Arrays.copyOf(this.data, Math.max(this.data.length * 2, this.n + v.length));
         }

         for (double x : v) {
            this.data[this.n++] = (float)x;
         }
      }

      float[] done() {
         return Arrays.copyOf(this.data, this.n);
      }
   }

   private record Shape(int lamps, float[] wire, float[] glass, float[] lamp, int[] colour, float[] splash, float[] force, float[] peek, Vec3 centre) {
   }

   private static final class Slot {
      GarlandRenderer.Shape shape;
      final Matrix4f hull = new Matrix4f();
      final float[] level = new float[256];
      float dx;
      float dy;
      float dz;
      float dark;
      double distance;
   }

   private static final class Swing {
      Vec3 at;
      Vec3 speed = Vec3.ZERO;
      Vec3 lean = Vec3.ZERO;
      Vec3 rate = Vec3.ZERO;
      long nanos;
   }
}
