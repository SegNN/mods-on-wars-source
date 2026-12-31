package ru.frontpole.salut.client;

import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;
import ru.frontpole.salut.DeviceEntity;
import ru.frontpole.salut.Kind;
import ru.frontpole.salut.Salut;

final class Shows {
   private static final ResourceLocation STAR = tex("star");
   private static final ResourceLocation GLOW = tex("glow");
   private static final ResourceLocation RING = tex("ring");
   private static final int[] RED = new int[]{16730682, 16747098};
   private static final int[] GOLD = new int[]{16761418, 16771496};
   private static final int[] GREEN = new int[]{5828730, 11993008};
   private static final int[] BLUE = new int[]{4886783, 11064575};
   private static final int[] VIOLET = new int[]{12740863, 15773951};
   private static final int[] CYAN = new int[]{4909311, 13171455};
   private static final int[] WHITE = new int[]{16777215, 14477567};
   private static final int[] BROCADE = new int[]{16756810, 16763000, 16752696};
   private static final int[][] PALETTE = new int[][]{RED, GOLD, GREEN, BLUE, VIOLET, CYAN};
   private static final List<Shows.Show> LIVE = new ArrayList<>();
   private static final Map<Integer, Shows.Show> BURN = new HashMap<>();
   private static float shakePower;
   private static long shakeAt;
   private static BooleanSupplier pack;
   private static final boolean PROF = Boolean.getBoolean("fpsalut.prof");
   private static long spent;
   private static long worst;
   private static long frame;
   private static long profAt = System.nanoTime();
   private static int frames;
   private static int quads;

   private static ResourceLocation tex(String n) {
      return new ResourceLocation("fpsalut", "textures/fx/" + n + ".png");
   }

   static void stash(Entity e) {
      Shows.Show s = BURN.computeIfAbsent(e.getId(), i -> new Shows.Show(true, e.position()));
      s.at = s.last = e.position().add(0.0, 0.55, 0.0);
      s.seen = System.nanoTime();
   }

   static void burn(DeviceEntity e) {
      Shows.Show s = BURN.computeIfAbsent(e.getId(), i -> new Shows.Show(e.phase() == 2, e.position()));
      s.last = s.at;
      s.at = e.position().add(0.0, DeviceEntity.tip(e.kind()), 0.0);
      s.seen = System.nanoTime();
   }

   static boolean pack() {
      if (pack == null) {
         pack = () -> false;

         try {
            Class<?> c = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Object api = c.getMethod("getInstance").invoke(null);
            Method m = c.getMethod("isShaderPackInUse");
            pack = () -> {
               try {
                  return (Boolean)m.invoke(api);
               } catch (Throwable var3x) {
                  return false;
               }
            };
         } catch (Throwable var3) {
            Salut.LOG.info("[Salut] Oculus не найден, шейдеров нет");
         }
      }

      return pack.getAsBoolean();
   }

   static void clear() {
      BURN.clear();
      LIVE.clear();
   }

   static float shake() {
      float t = (float)(System.nanoTime() - shakeAt) * 1.0E-9F;
      return !(shakePower <= 0.0F) && !(t > 0.7F) ? shakePower * (1.0F - t / 0.7F) * (1.0F - t / 0.7F) : 0.0F;
   }

   static void start(Kind k, Vec3 at, long seed) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null) {
         if (LIVE.size() > 24) {
            LIVE.remove(0);
         }

         Shows.Show s = new Shows.Show(k, at, seed, mc.gameRenderer.getMainCamera().getPosition());
         LIVE.add(s);
         double d = mc.player.position().distanceTo(at);
         if (k == Kind.TSAR && d < 40.0) {
            shakePower = (float)(2.6 * (1.0 - d / 40.0));
            shakeAt = System.nanoTime();
         } else if (k == Kind.T150 && d < 24.0) {
            shakePower = 0.9F;
            shakeAt = System.nanoTime();
         }
      }
   }

   static void tick() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         LIVE.clear();
      } else {
         LIVE.removeIf(sx -> sx.age() > sx.end);
         BURN.values().removeIf(sx -> System.nanoTime() - sx.seen > 200000000L);

         for (Shows.Show s : LIVE) {
            s.sounds(mc);
         }
      }
   }

   static void draw(RenderLevelStageEvent e, boolean sky, boolean late) {
      if (!PROF) {
         paint(e, sky, late);
      } else {
         long a = System.nanoTime();
         paint(e, sky, late);
         a = System.nanoTime() - a;
         frame += a;
         if (!sky) {
            frames++;
            spent = spent + frame;
            worst = Math.max(worst, frame);
            frame = 0L;
            if (System.nanoTime() - profAt > 5000000000L) {
               Salut.LOG
                  .info(
                     "[Salut] PROF кадров {}, рисование {} мс в среднем, {} мс худшее, четырёхугольников на кадр {}, показов {}",
                     new Object[]{frames, (double)spent / 1000000.0 / (double)frames, (double)worst / 1000000.0, quads / frames, LIVE.size()}
                  );
               quads = 0;
               frames = 0;
               spent = worst = (long)0;
               profAt = System.nanoTime();
            }
         }
      }
   }

   private static void paint(RenderLevelStageEvent e, boolean sky, boolean late) {
      boolean any = !sky && !BURN.isEmpty();

      for (Shows.Show s : LIVE) {
         any |= s.sky == sky;
      }

      if (any) {
         Minecraft mc = Minecraft.getInstance();
         Shows.Pen pen = new Shows.Pen(e, sky, mc);
         RenderSystem.enableBlend();
         RenderSystem.blendFuncSeparate(SourceFactor.ONE, DestFactor.ONE, SourceFactor.ZERO, DestFactor.ONE);
         RenderSystem.depthMask(false);
         RenderSystem.disableCull();
         if (sky && late) {
            RenderSystem.enableDepthTest();
            RenderSystem.depthFunc(515);
            GL11.glDepthRange(1.0, 1.0);
         } else if (sky) {
            RenderSystem.disableDepthTest();
         } else {
            RenderSystem.enableDepthTest();
         }

         RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

         try {
            for (ResourceLocation t : new ResourceLocation[]{GLOW, RING, STAR}) {
               RenderSystem.setShaderTexture(0, t);
               pen.begin();

               for (Shows.Show s : LIVE) {
                  if (s.sky == sky) {
                     pen.show = s;
                     float age = s.age();

                     for (Shows.Fx f : s.fx) {
                        if (age >= f.t0 && age <= f.t1) {
                           if (f.tex == t) {
                              f.draw(pen, age - f.t0);
                           } else if (t == GLOW && f instanceof Shows.Burst b) {
                              b.halo(pen, age - f.t0);
                           }
                        }
                     }
                  }
               }

               if (!sky && t == STAR) {
                  for (Shows.Show sx : BURN.values()) {
                     pen.show = sx;
                     sx.sparks(pen, e.getPartialTick());
                  }
               }

               pen.end();
            }
         } finally {
            if (sky && late) {
               GL11.glDepthRange(0.0, 1.0);
            }

            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            RenderSystem.defaultBlendFunc();
            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
         }
      }
   }

   private static int mix(int a, int b, float t) {
      t = Math.max(0.0F, Math.min(1.0F, t));
      int r = (int)((float)(a >> 16 & 0xFF) * (1.0F - t) + (float)(b >> 16 & 0xFF) * t);
      int g = (int)((float)(a >> 8 & 0xFF) * (1.0F - t) + (float)(b >> 8 & 0xFF) * t);
      int c = (int)((float)(a & 0xFF) * (1.0F - t) + (float)(b & 0xFF) * t);
      return r << 16 | g << 8 | c;
   }

   private static final class Burst extends Shows.Fx {
      final int n;
      final int embers;
      final float x;
      final float y;
      final float z;
      final float drag;
      final float fall;
      final float hang;
      final float size;
      final float[] vx;
      final float[] vy;
      final float[] vz;
      final float[] life;
      final float[] ph;
      final float[] glow;
      final int[] col;
      final int fade;
      final boolean twinkle;

      Burst(
         Random q,
         float at,
         float x,
         float y,
         float z,
         int n,
         float radius,
         float life,
         float drag,
         float fall,
         int embers,
         float hang,
         float size,
         int[] c,
         int fade,
         boolean twinkle,
         float spread
      ) {
         super(Shows.STAR, at, at + life * 1.2F + hang);
         this.n = n;
         this.x = x;
         this.y = y;
         this.z = z;
         this.drag = drag;
         this.fall = fall;
         this.embers = embers;
         this.hang = hang;
         this.size = size;
         this.fade = fade;
         this.twinkle = twinkle;
         this.vx = new float[n];
         this.vy = new float[n];
         this.vz = new float[n];
         this.life = new float[n];
         this.ph = new float[n];
         this.glow = new float[n];
         this.col = new int[n];
         float turn = q.nextFloat() * 6.28F;
         Quaternionf tilt = new Quaternionf().rotationXYZ(q.nextFloat() * 6.28F, q.nextFloat() * 6.28F, q.nextFloat() * 6.28F);
         Vector3f w = new Vector3f();

         for (int i = 0; i < n; i++) {
            double u = 1.0 - 2.0 * ((double)i + 0.5) / (double)n + q.nextGaussian() * 0.05;
            double f = (double)i * 2.399963 + (double)turn + q.nextGaussian() * 0.12;
            double r = Math.sqrt(Math.max(0.0, 1.0 - u * u));
            float s = radius * drag * (spread > 0.0F ? 1.0F + (float)q.nextGaussian() * spread : (float)Math.cbrt(q.nextDouble()));
            w.set((float)(r * Math.cos(f)), (float)u, (float)(r * Math.sin(f))).rotate(tilt);
            this.vx[i] = w.x * s;
            this.vy[i] = w.y * s;
            this.vz[i] = w.z * s;
            this.life[i] = life * (0.72F + q.nextFloat() * 0.45F);
            this.ph[i] = q.nextFloat() * 6.28F;
            this.glow[i] = 0.55F + q.nextFloat() * 0.75F;
            this.col[i] = c[q.nextInt(c.length)];
         }
      }

      private static float noise(int a, int b) {
         int h = a * 374761393 + b * 668265263;
         h = (h ^ h >>> 13) * 1274126177;
         return (float)((h ^ h >>> 16) & 65535) / 65535.0F;
      }

      void halo(Shows.Pen p, float t) {
         if (p.step() <= 1 && !(this.size < 0.3F)) {
            float k = (1.0F - (float)Math.exp((double)(-this.drag * t))) / this.drag;
            float g = this.fall / this.drag * (t - k);

            for (int i = 0; i < this.n; i++) {
               float l = t / this.life[i];
               if (l < 1.0F) {
                  p.star(
                     this.x + this.vx[i] * k,
                     this.y + this.vy[i] * k - g,
                     this.z + this.vz[i] * k,
                     this.size * 2.0F,
                     this.col[i],
                     this.glow[i] * 0.42F * (l < 0.6F ? 1.0F : (1.0F - l) / 0.4F)
                  );
               }
            }
         }
      }

      @Override
      void draw(Shows.Pen p, float t) {
         int st = p.step();
         float grow = st == 1 ? 1.0F : (st == 2 ? 1.3F : 1.6F);
         float k = (1.0F - (float)Math.exp((double)(-this.drag * t))) / this.drag;
         float g = this.fall / this.drag * (t - k);
         float e = (float)Math.exp((double)(-this.drag * t));

         for (int i = 0; i < this.n; i += st) {
            float l = t / this.life[i];
            if (l < 1.0F) {
               float al = this.glow[i] * (l < 0.6F ? 1.0F : (1.0F - l) / 0.4F);
               if (this.twinkle && l > 0.5F) {
                  al *= Math.sin((double)(t * 31.0F + this.ph[i] * 9.0F)) > 0.2 ? 1.5F : 0.1F;
               }

               int c = l < 0.1F ? Shows.mix(16777215, this.col[i], l / 0.1F) : Shows.mix(this.col[i], this.fade, (l - 0.55F) * 2.0F);
               float X = this.x + this.vx[i] * k;
               float Y = this.y + this.vy[i] * k - g;
               float Z = this.z + this.vz[i] * k;
               float b = 0.045F;
               float vyn = this.vy[i] * e - this.fall / this.drag * (1.0F - e);
               p.smear(X, Y, Z, X - this.vx[i] * e * b, Y - vyn * b, Z - this.vz[i] * e * b, this.size * 0.3F * grow, Shows.mix(c, 16777215, 0.1F), al * 1.5F);
            }

            if (this.embers != 0) {
               float reach = (1.0F - (float)Math.exp((double)(-this.drag * this.life[i] * 0.85F))) / this.drag;
               int last = Math.min(this.embers - 1, (int)(Math.min(k, reach) / reach * (float)this.embers));

               for (int j = last; j >= 0; j -= st > 1 ? 2 : 1) {
                  float kj = reach * ((float)j + noise(i, j)) / (float)this.embers;
                  float born = -((float)Math.log((double)Math.max(1.0E-4F, 1.0F - this.drag * kj))) / this.drag;
                  float a = t - born;
                  float die = this.hang * (0.45F + 0.9F * noise(j, i + 7));
                  if (!(a < 0.0F)) {
                     if (a > this.hang * 1.4F) {
                        break;
                     }

                     if (!(a > die)) {
                        float gb = this.fall / this.drag * (born - kj);
                        float drift = 0.55F * a;
                        float q = a / die;
                        float al = this.glow[i] * (1.0F - q) * (1.15F - 0.5F * q) * (noise(i + (int)(t * 24.0F), j) > 0.3F ? 1.1F : 0.4F);
                        p.star(
                           this.x + this.vx[i] * kj + (noise(i, j + 31) - 0.5F) * drift,
                           this.y + this.vy[i] * kj - gb - 0.9F * a * a * this.fall * 0.35F,
                           this.z + this.vz[i] * kj + (noise(i, j + 63) - 0.5F) * drift,
                           this.size * grow * (0.3F - 0.12F * q),
                           Shows.mix(this.col[i], 11550736, q * 1.2F),
                           al
                        );
                     }
                  }
               }
            }
         }
      }
   }

   private static final class Crackle extends Shows.Fx {
      final float[] q;
      final float x;
      final float y;
      final float z;
      final float size;

      Crackle(Random r, float at, float dur, float x, float y, float z, float radius, int n, float size) {
         super(Shows.STAR, at, at + dur + 0.2F);
         this.x = x;
         this.y = y;
         this.z = z;
         this.size = size;
         this.q = new float[n * 4];

         for (int i = 0; i < n; i++) {
            double u = 2.0 * r.nextDouble() - 1.0;
            double f = r.nextDouble() * 6.283;
            double w = Math.sqrt(1.0 - u * u);
            double d = (double)radius * (0.45 + 0.6 * r.nextDouble());
            this.q[i * 4] = (float)(w * Math.cos(f) * d);
            this.q[i * 4 + 1] = (float)(u * d * 0.85 - 0.06 * (double)radius);
            this.q[i * 4 + 2] = (float)(w * Math.sin(f) * d);
            this.q[i * 4 + 3] = r.nextFloat() * dur;
         }
      }

      @Override
      void draw(Shows.Pen p, float t) {
         int i = 0;

         for (int st = p.step(); i < this.q.length / 4; i += st) {
            float a = t - this.q[i * 4 + 3];
            if (a >= 0.0F && a < 0.13F) {
               p.star(
                  this.x + this.q[i * 4],
                  this.y + this.q[i * 4 + 1],
                  this.z + this.q[i * 4 + 2],
                  this.size * 0.32F * (1.0F + a * 4.0F),
                  16774876,
                  1.0F - a / 0.13F
               );
            }
         }
      }
   }

   private static record Cue(float t, String sound, float volume, float pitch, float x, float y, float z) {
   }

   private static final class Flash extends Shows.Fx {
      final float x;
      final float y;
      final float z;
      final float r;
      final float dur;
      final float power;
      final int color;

      Flash(float at, float dur, float x, float y, float z, float r, int color, float power) {
         super(Shows.GLOW, at, at + dur);
         this.x = x;
         this.y = y;
         this.z = z;
         this.r = r;
         this.dur = dur;
         this.color = color;
         this.power = power;
      }

      @Override
      void draw(Shows.Pen p, float t) {
         float k = 1.0F - t / this.dur;
         p.star(this.x, this.y, this.z, this.r * (0.75F + 0.35F * t / this.dur), this.color, this.power * k * k);
      }
   }

   private static final class Fountain extends Shows.Fx {
      final int n = 210;
      final float dur;
      final float y0;
      final long seed;

      Fountain(long seed, float dur, float y0) {
         super(Shows.STAR, 0.0F, dur + 1.2F);
         this.seed = seed;
         this.dur = dur;
         this.y0 = y0;
      }

      @Override
      void draw(Shows.Pen p, float t) {
         int i = 0;

         for (int st = p.step(); i < 210; i += st) {
            float life = 1.05F;
            float s = t + life * (float)i / 210.0F;
            int turn = (int)(s / life);
            float a = s - (float)turn * life;
            if (!(t - a > this.dur) && !(t - a < 0.0F)) {
               long h = (this.seed + (long)i * 7919L + (long)turn * 104729L) * -7046029254386353131L;
               float q1 = (float)(h >>> 40 & 1023L) / 1023.0F - 0.5F;
               float q2 = (float)(h >>> 50 & 1023L) / 1023.0F - 0.5F;
               float q3 = (float)(h >>> 30 & 1023L) / 1023.0F;
               float up = 7.4F + q3 * 2.6F;
               float X = q1 * 2.6F * a;
               float Z = q2 * 2.6F * a;
               float Y = this.y0 + up * a - 4.9F * a * a;
               float b = Math.max(0.0F, a - 0.06F);
               float al = Math.min(1.0F, (life - a) * 2.4F);
               p.tail(X, Y, Z, q1 * 2.6F * b, this.y0 + up * b - 4.9F * b * b, q2 * 2.6F * b, 0.03F, 16769696, al * 0.8F);
               p.star(X, Y, Z, 0.026F, i % 5 == 0 ? 16777215 : 16767120, al);
            }
         }
      }
   }

   private abstract static class Fx {
      final ResourceLocation tex;
      final float t0;
      final float t1;

      Fx(ResourceLocation tex, float t0, float t1) {
         this.tex = tex;
         this.t0 = t0;
         this.t1 = t1;
      }

      abstract void draw(Shows.Pen var1, float var2);
   }

   private static final class Pen {
      final Matrix4f m;
      final Vec3 cam;
      final Vector3f right;
      final Vector3f up;
      final float far;
      final boolean sky;
      final float quality;
      final float[] a = new float[4];
      final float[] b = new float[4];
      BufferBuilder bb;
      Shows.Show show;

      Pen(RenderLevelStageEvent e, boolean sky, Minecraft mc) {
         this.m = e.getPoseStack().last().pose();
         Camera c = e.getCamera();
         this.cam = c.getPosition();
         this.right = new Vector3f(1.0F, 0.0F, 0.0F).rotate(c.rotation());
         this.up = new Vector3f(0.0F, 1.0F, 0.0F).rotate(c.rotation());
         this.far = Math.max(48.0F, (float)(mc.options.getEffectiveRenderDistance() * 16) * 1.6F);
         this.sky = sky;
         ParticleStatus p = (ParticleStatus)mc.options.particles().get();
         this.quality = p == ParticleStatus.ALL ? 1.0F : (p == ParticleStatus.DECREASED ? 0.6F : 0.35F);
      }

      void begin() {
         this.bb = Tesselator.getInstance().getBuilder();
         this.bb.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
      }

      void end() {
         BufferUploader.drawWithShader(this.bb.end());
      }

      int step() {
         double d = this.sky ? 0.0 : this.cam.distanceTo(this.show.at);
         float q = this.quality * (d > 700.0 ? 0.5F : 1.0F);
         return q > 0.85F ? 1 : (q > 0.45F ? 2 : 3);
      }

      void place(float x, float y, float z, float[] o) {
         if (this.sky) {
            Shows.Show s = this.show;
            float h = (x * s.rx + z * s.rz) * 0.0255F;
            float v = (y - 58.0F) * 0.0255F;
            float px = s.cx + s.rx * h + s.ux * v;
            float py = s.cy + s.uy * v;
            float pz = s.cz + s.rz * h + s.uz * v;
            float l = 90.0F / (float)Math.sqrt((double)(px * px + py * py + pz * pz));
            o[0] = px * l;
            o[1] = py * l;
            o[2] = pz * l;
            o[3] = 2.295F;
         } else {
            float px = (float)(this.show.at.x - this.cam.x) + x;
            float py = (float)(this.show.at.y - this.cam.y) + y;
            float pz = (float)(this.show.at.z - this.cam.z) + z;
            float d = (float)Math.sqrt((double)(px * px + py * py + pz * pz));
            float k = d > this.far ? this.far / d : 1.0F;
            o[0] = px * k;
            o[1] = py * k;
            o[2] = pz * k;
            o[3] = k;
         }
      }

      private float size(float s, float[] o) {
         float d = (float)Math.sqrt((double)(o[0] * o[0] + o[1] * o[1] + o[2] * o[2]));
         return Math.max(s * o[3], d * 0.0015F);
      }

      void star(float x, float y, float z, float s, int rgb, float alpha) {
         if (!(alpha <= 0.01F)) {
            this.place(x, y, z, this.a);
            s = this.size(s, this.a);
            int r = rgb >> 16 & 0xFF;
            int g = rgb >> 8 & 0xFF;
            int bl = rgb & 0xFF;
            int al = (int)(Math.min(1.0F, alpha) * 255.0F);
            float rx = this.right.x() * s;
            float ry = this.right.y() * s;
            float rz = this.right.z() * s;
            float ux = this.up.x() * s;
            float uy = this.up.y() * s;
            float uz = this.up.z() * s;
            this.v(this.a[0] - rx - ux, this.a[1] - ry - uy, this.a[2] - rz - uz, 0.0F, 1.0F, r, g, bl, al);
            this.v(this.a[0] + rx - ux, this.a[1] + ry - uy, this.a[2] + rz - uz, 1.0F, 1.0F, r, g, bl, al);
            this.v(this.a[0] + rx + ux, this.a[1] + ry + uy, this.a[2] + rz + uz, 1.0F, 0.0F, r, g, bl, al);
            this.v(this.a[0] - rx + ux, this.a[1] - ry + uy, this.a[2] - rz + uz, 0.0F, 0.0F, r, g, bl, al);
         }
      }

      void smear(float x, float y, float z, float x2, float y2, float z2, float s, int rgb, float alpha) {
         if (!(alpha <= 0.01F)) {
            this.place(x, y, z, this.a);
            this.place(x2, y2, z2, this.b);
            s = this.size(s, this.a);
            float dx = this.a[0] - this.b[0];
            float dy = this.a[1] - this.b[1];
            float dz = this.a[2] - this.b[2];
            float l2 = this.a[0] * this.a[0] + this.a[1] * this.a[1] + this.a[2] * this.a[2];
            float dot = (dx * this.a[0] + dy * this.a[1] + dz * this.a[2]) / l2;
            dx -= this.a[0] * dot;
            dy -= this.a[1] * dot;
            dz -= this.a[2] * dot;
            float l = (float)Math.sqrt((double)(dx * dx + dy * dy + dz * dz));
            if (l < s * 0.5F) {
               this.star(x, y, z, s / Math.max(1.0E-4F, this.a[3]), rgb, alpha);
            } else {
               float nx = dy * this.a[2] - dz * this.a[1];
               float ny = dz * this.a[0] - dx * this.a[2];
               float nz = dx * this.a[1] - dy * this.a[0];
               float nl = (float)Math.sqrt((double)(nx * nx + ny * ny + nz * nz));
               nx *= s / nl;
               ny *= s / nl;
               nz *= s / nl;
               float ex = dx / l * s;
               float ey = dy / l * s;
               float ez = dz / l * s;
               alpha *= Math.max(0.35F, 1.6F * s / (s + l * 0.5F));
               int r = rgb >> 16 & 0xFF;
               int g = rgb >> 8 & 0xFF;
               int bl = rgb & 0xFF;
               int al = (int)(Math.min(1.0F, alpha) * 255.0F);
               this.v(this.a[0] + ex - nx, this.a[1] + ey - ny, this.a[2] + ez - nz, 0.0F, 0.0F, r, g, bl, al);
               this.v(this.a[0] + ex + nx, this.a[1] + ey + ny, this.a[2] + ez + nz, 1.0F, 0.0F, r, g, bl, al);
               this.v(this.b[0] - ex + nx, this.b[1] - ey + ny, this.b[2] - ez + nz, 1.0F, 1.0F, r, g, bl, al);
               this.v(this.b[0] - ex - nx, this.b[1] - ey - ny, this.b[2] - ez - nz, 0.0F, 1.0F, r, g, bl, al);
            }
         }
      }

      void tail(float x, float y, float z, float x2, float y2, float z2, float s, int rgb, float alpha) {
         if (!(alpha <= 0.01F)) {
            this.place(x, y, z, this.a);
            this.place(x2, y2, z2, this.b);
            s = this.size(s, this.a) * 0.55F;
            float dx = this.a[0] - this.b[0];
            float dy = this.a[1] - this.b[1];
            float dz = this.a[2] - this.b[2];
            float nx = dy * this.a[2] - dz * this.a[1];
            float ny = dz * this.a[0] - dx * this.a[2];
            float nz = dx * this.a[1] - dy * this.a[0];
            float l = (float)Math.sqrt((double)(nx * nx + ny * ny + nz * nz));
            if (!(l < 1.0E-5F)) {
               nx *= s / l;
               ny *= s / l;
               nz *= s / l;
               int r = rgb >> 16 & 0xFF;
               int g = rgb >> 8 & 0xFF;
               int bl = rgb & 0xFF;
               int al = (int)(Math.min(1.0F, alpha) * 255.0F);
               this.v(this.a[0] - nx, this.a[1] - ny, this.a[2] - nz, 0.0F, 0.5F, r, g, bl, al);
               this.v(this.a[0] + nx, this.a[1] + ny, this.a[2] + nz, 1.0F, 0.5F, r, g, bl, al);
               this.v(this.b[0] + nx, this.b[1] + ny, this.b[2] + nz, 1.0F, 0.5F, r, g / 2, bl / 3, 0);
               this.v(this.b[0] - nx, this.b[1] - ny, this.b[2] - nz, 0.0F, 0.5F, r, g / 2, bl / 3, 0);
            }
         }
      }

      void flat(float y, float s, int rgb, float alpha) {
         if (!(alpha <= 0.01F)) {
            int r = rgb >> 16 & 0xFF;
            int g = rgb >> 8 & 0xFF;
            int bl = rgb & 0xFF;
            int al = (int)(Math.min(1.0F, alpha) * 255.0F);

            for (int i = 0; i < 4; i++) {
               float sx = i != 0 && i != 3 ? s : -s;
               float sz = i < 2 ? -s : s;
               this.place(sx, y, sz, this.a);
               this.v(this.a[0], this.a[1], this.a[2], sx < 0.0F ? 0.0F : 1.0F, sz < 0.0F ? 0.0F : 1.0F, r, g, bl, al);
            }
         }
      }

      private void v(float x, float y, float z, float u, float w, int r, int g, int bl, int al) {
         if (Shows.PROF && u == 0.0F) {
            Shows.quads++;
         }

         this.bb.vertex(this.m, x, y, z).uv(u, w).color(r * al / 255, g * al / 255, bl * al / 255, 255).endVertex();
      }
   }

   private static final class Ring extends Shows.Fx {
      final float r;
      final float dur;

      Ring(float at, float dur, float r) {
         super(Shows.RING, at, at + dur);
         this.r = r;
         this.dur = dur;
      }

      @Override
      void draw(Shows.Pen p, float t) {
         float u = t / this.dur;
         p.flat(0.12F, this.r * (1.0F - (1.0F - u) * (1.0F - u)) + 0.3F, 16767392, 0.8F * (1.0F - u));
      }
   }

   private static final class Rise extends Shows.Fx {
      final float x;
      final float z;
      final float y0;
      final float y1;
      final float dur;
      final float size;
      final int color;
      final float[] r;

      Rise(Random q, float at, float dur, float y0, float x, float y1, float z, float size, int color, int n) {
         super(Shows.STAR, at, at + dur + 0.9F);
         this.dur = dur;
         this.x = x;
         this.z = z;
         this.y0 = y0;
         this.y1 = y1;
         this.size = size;
         this.color = color;
         this.r = new float[n * 3];

         for (int i = 0; i < this.r.length; i++) {
            this.r[i] = (float)q.nextGaussian();
         }
      }

      float way(float t) {
         float u = Math.max(0.0F, Math.min(1.0F, t / this.dur));
         return 1.0F - (1.0F - u) * (1.0F - u);
      }

      @Override
      void draw(Shows.Pen p, float t) {
         int n = this.r.length / 3;
         int st = p.step();

         for (int i = 0; i < n; i += st) {
            float born = this.dur * (float)i / (float)n;
            float a = t - born;
            if (!(a < 0.0F) && !(a > 0.9F)) {
               float w = this.way(born);
               float s = this.size * 0.16F;
               p.star(
                  this.x * w + this.r[i * 3] * a * s,
                  this.y0 + (this.y1 - this.y0) * w - a * a * 1.6F + this.r[i * 3 + 1] * 0.2F * s,
                  this.z * w + this.r[i * 3 + 2] * a * s,
                  this.size * 0.17F,
                  Shows.mix(16769184, 16738848, a / 0.6F),
                  0.95F * (1.0F - a / 0.9F)
               );
            }
         }

         if (t < this.dur) {
            float w = this.way(t);
            float v = this.way(t - 0.09F);
            p.tail(
               this.x * w,
               this.y0 + (this.y1 - this.y0) * w,
               this.z * w,
               this.x * v,
               this.y0 + (this.y1 - this.y0) * v,
               this.z * v,
               this.size * 0.7F,
               this.color,
               0.9F
            );
            p.star(this.x * w, this.y0 + (this.y1 - this.y0) * w, this.z * w, this.size * 0.45F, 16777215, 1.0F);
         }
      }
   }

   private static final class Show {
      static final float ANGLE = 0.0255F;
      static final float CENTER = 58.0F;
      final Kind kind;
      Vec3 at;
      final boolean sky;
      final long born = System.nanoTime();
      final List<Shows.Fx> fx = new ArrayList<>();
      final List<Shows.Cue> cues = new ArrayList<>();
      final BitSet played = new BitSet();
      float end = 1.0F;
      float cx;
      float cy;
      float cz;
      float rx;
      float rz;
      float ux;
      float uy;
      float uz;
      Vec3 last;
      long seen;
      boolean wild;

      Show(boolean wild, Vec3 at) {
         this.kind = Kind.PETARD;
         this.sky = false;
         this.at = this.last = at;
         this.wild = wild;
      }

      void sparks(Shows.Pen p, float pt) {
         float t = this.age();
         float k = this.wild ? 2.6F : 1.0F;
         Vec3 now = this.at;
         this.at = this.last.lerp(now, (double)pt);
         int n = this.wild ? 60 : 26;

         for (int i = 0; i < n; i++) {
            float life = 0.22F + (float)(i % 5) * 0.035F;
            float s = t + life * (float)i / (float)n * 3.0F;
            int turn = (int)(s / life);
            float a = s - (float)turn * life;
            long h = ((long)i * 7919L + (long)turn * 104729L + 17L) * -7046029254386353131L;
            float vx = ((float)(h >>> 40 & 1023L) / 1023.0F - 0.5F) * 2.4F * k;
            float vz = ((float)(h >>> 50 & 1023L) / 1023.0F - 0.5F) * 2.4F * k;
            float vy = (float)(h >>> 30 & 1023L) / 1023.0F * 2.2F * k;
            float b = Math.max(0.0F, a - 0.03F);
            float al = 1.0F - a / life;
            p.tail(vx * a, vy * a - 3.0F * a * a, vz * a, vx * b, vy * b - 3.0F * b * b, vz * b, 0.022F * k, 16760928, al);
            p.star(vx * a, vy * a - 3.0F * a * a, vz * a, 0.01F * k, 16771248, al);
         }

         p.star(0.0F, 0.0F, 0.0F, (0.028F + 0.008F * (float)Math.sin((double)(t * 70.0F))) * k, 16765056, 1.0F);
         this.at = now;
      }

      Show(Kind k, Vec3 at, long seed, Vec3 eye) {
         this.kind = k;
         this.at = at;
         this.sky = k == Kind.T150;
         Random q = new Random(seed);
         if (this.sky) {
            double dx = at.x - eye.x;
            double dz = at.z - eye.z;
            double d = Math.hypot(dx, dz);
            if (d < 2.0) {
               Vector3f l = Minecraft.getInstance().gameRenderer.getMainCamera().getLookVector();
               dx = (double)l.x();
               dz = (double)l.z();
               d = Math.max(0.01, Math.hypot(dx, dz));
            }

            double el = Math.toRadians(43.0);
            double fx_ = dx / d;
            double fz = dz / d;
            this.cx = (float)(fx_ * Math.cos(el));
            this.cy = (float)Math.sin(el);
            this.cz = (float)(fz * Math.cos(el));
            this.rx = (float)(-fz);
            this.rz = (float)fx_;
            this.ux = (float)(-fx_ * Math.sin(el));
            this.uy = (float)Math.cos(el);
            this.uz = (float)(-fz * Math.sin(el));
         }

         switch (k) {
            case PETARD:
               this.fx.add(new Shows.Flash(0.0F, 0.16F, 0.0F, 0.2F, 0.0F, 2.2F, 16769712, 1.0F));
               this.fx.add(new Shows.Burst(q, 0.0F, 0.0F, 0.2F, 0.0F, 40, 1.9F, 0.42F, 5.0F, 6.0F, 0, 0.0F, 0.05F, Shows.GOLD, 16734752, false, 0.0F));
               this.cue(0.0F, "petard", 1.0F, 1.1F - q.nextFloat() * 0.2F, 0.0F, 0.2F, 0.0F);
               break;
            case GROM:
               this.fx.add(new Shows.Flash(0.0F, 0.22F, 0.0F, 0.3F, 0.0F, 5.0F, 16771272, 1.0F));
               this.fx.add(new Shows.Burst(q, 0.0F, 0.0F, 0.3F, 0.0F, 110, 3.8F, 0.6F, 4.5F, 7.0F, 3, 0.25F, 0.06F, Shows.GOLD, 16730648, false, 0.0F));
               this.fx.add(new Shows.Ring(0.0F, 0.35F, 3.4F));
               this.fx.add(new Shows.Smoke(q, 0.04F, 2.2F, 0.3F, 0.8F, 7, 1.3F, 1578516));
               this.cue(0.0F, "grom", 1.0F, 1.05F - q.nextFloat() * 0.1F, 0.0F, 0.3F, 0.0F);
               break;
            case SHUT:
               this.cue(0.0F, "whistle", 0.8F, 1.05F, 0.0F, 0.2F, 0.0F);
               break;
            case FOUNT:
               this.fx.add(new Shows.Fountain(seed, 20.0F, 0.6F));
               this.fx.add(new Shows.Flash(0.0F, 20.5F, 0.0F, 1.6F, 0.0F, 2.6F, 16760944, 0.5F));

               for (int i = 0; i < 6; i++) {
                  this.cue((float)i * 3.6F, "fountain", 0.8F, 1.0F, 0.0F, 0.8F, 0.0F);
               }
               break;
            case ROMAN:
               int[][] c = new int[][]{Shows.RED, Shows.GOLD, Shows.GREEN, Shows.BLUE, Shows.VIOLET, Shows.CYAN, Shows.RED, Shows.GOLD};

               for (int i = 0; i < 8; i++) {
                  float t = (float)i * 1.5F;
                  float x = (float)q.nextGaussian() * 1.6F;
                  float z = (float)q.nextGaussian() * 1.6F;
                  float y = 14.0F + q.nextFloat() * 4.0F;
                  this.fx.add(new Shows.Rise(q, t, 0.95F, 1.3F, x, y, z, 0.3F, c[i][0], 26));
                  this.fx.add(new Shows.Burst(q, t + 0.95F, x, y, z, 60, 5.0F, 1.2F, 2.6F, 3.0F, 0, 0.0F, 0.2F, c[i], c[i][1], true, 0.08F));
                  this.fx.add(new Shows.Flash(t + 0.95F, 0.25F, x, y, z, 2.4F, c[i][1], 0.8F));
                  this.cue(t, "star", 0.9F, 0.95F + q.nextFloat() * 0.15F, 0.0F, 1.0F, 0.0F);
               }
               break;
            case T30:
               this.shell(q, 0.0F, 0.0F, 32.0F, 0.0F, 15.0F, 260, Shows.PALETTE[q.nextInt(6)], Shows.WHITE, 1.2F, 0.42F, 0.25F, "lift", 1.0F);
               break;
            case T50:
               int a = q.nextInt(6);
               this.shell(q, 0.0F, 0.0F, 46.0F, 0.0F, 22.0F, 360, Shows.PALETTE[a], Shows.PALETTE[(a + 2 + q.nextInt(3)) % 6], 1.5F, 0.52F, 0.55F, "lift", 1.0F);
               this.fx.add(new Shows.Flash(1.5F, 0.4F, 0.0F, 46.0F, 0.0F, 34.0F, Shows.PALETTE[a][0], 0.1F));
               this.fx.add(new Shows.Crackle(q, 2.9F, 1.3F, 0.0F, 43.0F, 0.0F, 20.0F, 130, 0.26F));
               this.cue(2.7F, "crackle", 0.75F, 1.1F, 0.0F, 36.0F, 0.0F);
               break;
            case BAT:
               for (int i = 0; i < 16; i++) {
                  float t = i < 12 ? (float)i * 1.7F : 21.2F + (float)(i - 12) * 0.38F;
                  float w = i < 12 ? ((float)(i % 6) - 2.5F) * 6.5F : ((float)i - 13.5F) * 12.0F;
                  boolean turn = (seed & 1L) == 0L;
                  this.shell(
                     q,
                     t,
                     turn ? w : 0.0F,
                     33.0F + q.nextFloat() * 6.0F,
                     turn ? 0.0F : w,
                     i < 12 ? 10.0F : 14.0F,
                     i < 12 ? 120 : 170,
                     Shows.PALETTE[(i * 5 + 1) % 6],
                     i % 3 == 0 ? Shows.WHITE : null,
                     1.2F,
                     0.38F,
                     i % 2 == 0 ? 0.2F : 0.45F,
                     "lift",
                     0.8F
                  );
               }

               this.fx.add(new Shows.Crackle(q, 24.2F, 1.6F, 0.0F, 36.0F, 0.0F, 24.0F, 170, 0.24F));
               this.cue(24.2F, "crackle", 0.8F, 1.0F, 0.0F, 29.0F, 0.0F);
               break;
            case TSAR:
               this.fx.add(new Shows.Flash(0.0F, 0.2F, 0.0F, 0.8F, 0.0F, 17.0F, 16777215, 1.0F));
               this.fx.add(new Shows.Flash(0.0F, 0.75F, 0.0F, 1.2F, 0.0F, 8.0F, 16747056, 1.0F));
               this.fx.add(new Shows.Smoke(q, 0.0F, 0.85F, 0.3F, 1.9F, 40, 0.85F, 13122056));
               this.fx.add(new Shows.Smoke(q, 0.0F, 0.62F, 0.3F, 1.4F, 34, 0.75F, 16742944));
               this.fx.add(new Shows.Smoke(q, 0.0F, 0.38F, 0.3F, 0.9F, 22, 0.65F, 16767120));
               this.fx.add(new Shows.Burst(q, 0.0F, 0.0F, 0.5F, 0.0F, 170, 4.2F, 0.75F, 4.5F, 3.0F, 4, 0.3F, 0.16F, Shows.GOLD, 16726544, false, 0.0F));
               this.fx.add(new Shows.Burst(q, 0.0F, 0.0F, 0.5F, 0.0F, 240, 11.0F, 1.35F, 3.2F, 9.0F, 7, 0.45F, 0.085F, Shows.GOLD, 16726544, false, 0.3F));
               this.fx.add(new Shows.Ring(0.0F, 0.55F, 11.0F));
               this.fx.add(new Shows.Smoke(q, 0.06F, 1.1F, 0.4F, 2.0F, 12, 2.8F, 5909008));
               this.fx.add(new Shows.Smoke(q, 0.1F, 4.5F, 0.5F, 2.4F, 16, 3.0F, 1446931));
               this.fx.add(new Shows.Crackle(q, 0.3F, 0.9F, 0.0F, 1.6F, 0.0F, 7.0F, 90, 0.16F));
               this.cue(0.0F, "tsar", 1.0F, 1.0F, 0.0F, 0.5F, 0.0F);
               break;
            case T150:
               float up = 2.5F;
               float C = 58.0F;
               this.fx.add(new Shows.Rise(q, 0.0F, up, 0.0F, 0.0F, C, 0.0F, 0.62F, 16773312, 90));
               this.fx.add(new Shows.Flash(up, 0.3F, 0.0F, C, 0.0F, 22.0F, 16771264, 1.0F));
               this.fx.add(new Shows.Flash(up, 0.7F, 0.0F, C, 0.0F, 60.0F, 16756832, 0.16F));
               this.fx.add(new Shows.Burst(q, up, 0.0F, C, 0.0F, 330, 28.0F, 4.6F, 1.25F, 3.4F, 40, 2.1F, 0.38F, Shows.BROCADE, 13660192, false, 0.09F));
               this.fx.add(new Shows.Burst(q, up, 0.0F, C, 0.0F, 230, 12.0F, 2.4F, 2.0F, 1.8F, 0, 0.0F, 0.54F, Shows.RED, 16722512, false, 0.05F));
               this.fx.add(new Shows.Burst(q, up + 0.02F, 0.0F, C, 0.0F, 46, 5.0F, 1.7F, 2.4F, 1.5F, 0, 0.0F, 0.4F, Shows.WHITE, 10537215, true, 0.05F));
               int[][] colors = new int[][]{Shows.BLUE, Shows.VIOLET, Shows.GREEN, Shows.CYAN};

               for (int i = 0; i < 8; i++) {
                  double f = (double)i * Math.PI / 4.0 + 0.2;
                  float w = (float)Math.cos(f) * 19.0F;
                  float x = w * this.rx;
                  float z = w * this.rz;
                  float y = C + (float)Math.sin(f) * 17.0F;
                  float t = up + 1.15F + (float)(i % 4) * 0.13F;
                  this.fx.add(new Shows.Burst(q, t, x, y, z, 104, 8.0F, 1.9F, 2.2F, 2.4F, 0, 0.0F, 0.46F, colors[i % 4], colors[i % 4][1], false, 0.06F));
                  this.fx.add(new Shows.Flash(t, 0.16F, x, y, z, 6.0F, colors[i % 4][1], 0.8F));
               }

               this.fx.add(new Shows.Flash(up + 2.5F, 0.4F, 0.0F, C, 0.0F, 22.0F, 14477567, 1.0F));
               this.fx.add(new Shows.Flash(up + 2.5F, 0.6F, 0.0F, C, 0.0F, 55.0F, 9484543, 0.13F));
               this.fx.add(new Shows.Burst(q, up + 2.5F, 0.0F, C, 0.0F, 360, 25.0F, 3.0F, 1.6F, 3.0F, 5, 0.5F, 0.52F, Shows.BLUE, 15266047, true, 0.08F));
               this.fx.add(new Shows.Burst(q, up + 2.5F, 0.0F, C, 0.0F, 170, 13.0F, 2.6F, 1.9F, 2.4F, 0, 0.0F, 0.5F, Shows.VIOLET, 16740560, true, 0.07F));
               this.fx.add(new Shows.Crackle(q, up + 3.4F, 2.3F, 0.0F, C - 6.0F, 0.0F, 28.0F, 420, 0.5F));
               this.cue(0.0F, "lift_big", 1.0F, 1.0F, 0.0F, 1.0F, 0.0F);
               this.cue(up, "burst_big", 1.0F, 1.0F, 0.0F, C, 0.0F);
               this.cue(up + 1.15F, "burst", 0.8F, 0.9F, 0.0F, C, 0.0F);
               this.cue(up + 1.4F, "burst", 0.7F, 1.1F, 0.0F, C, 0.0F);
               this.cue(up + 2.5F, "burst_big", 1.0F, 1.12F, 0.0F, C, 0.0F);
               this.cue(up + 3.6F, "crackle", 1.0F, 0.85F, 0.0F, C, 0.0F);
               this.cue(up + 4.3F, "crackle", 0.7F, 1.05F, 0.0F, C, 0.0F);
         }

         for (Shows.Fx f : this.fx) {
            this.end = Math.max(this.end, f.t1);
         }

         for (Shows.Cue c : this.cues) {
            this.end = Math.max(this.end, c.t + 6.0F);
         }
      }

      private void shell(
         Random q, float t, float x, float y, float z, float r, int n, int[] c, int[] heart, float up, float size, float tail, String lift, float loud
      ) {
         this.fx.add(new Shows.Rise(q, t, up, 0.9F, x, y, z, size, 16771248, 34));
         this.fx.add(new Shows.Flash(t, 0.16F, 0.0F, 0.7F, 0.0F, 2.6F, 16760944, 0.9F));
         this.fx.add(new Shows.Smoke(q, t, 1.8F, 0.9F, 0.4F, 4, 1.0F, 1446930));
         this.fx.add(new Shows.Flash(t + up, 0.18F, x, y, z, r * 0.8F, 16773336, 0.9F));
         this.fx
            .add(
               new Shows.Burst(
                  q,
                  t + up,
                  x,
                  y,
                  z,
                  tail > 0.3F ? n * 2 / 3 : n,
                  r,
                  tail > 0.3F ? 2.7F : 2.0F,
                  1.9F,
                  3.0F,
                  tail > 0.3F ? 26 : 0,
                  1.5F,
                  size * 0.75F,
                  c,
                  c[1],
                  tail <= 0.3F,
                  0.09F
               )
            );
         if (heart != null) {
            this.fx.add(new Shows.Burst(q, t + up, x, y, z, n / 4, r * 0.42F, 1.6F, 2.4F, 2.0F, 0, 0.0F, size * 0.7F, heart, heart[1], true, 0.06F));
         }

         this.cue(t, lift, 0.8F * loud, 1.05F - q.nextFloat() * 0.1F, 0.0F, 1.0F, 0.0F);
         this.cue(t + up, "burst", loud, 1.08F - q.nextFloat() * 0.18F, x, y, z);
      }

      private void cue(float t, String s, float v, float p, float x, float y, float z) {
         this.cues.add(new Shows.Cue(t, s, v, p, x, y, z));
      }

      float age() {
         return (float)(System.nanoTime() - this.born) * 1.0E-9F;
      }

      void sounds(Minecraft mc) {
         float t = this.age();
         Vec3 eye = mc.gameRenderer.getMainCamera().getPosition();

         for (int i = 0; i < this.cues.size(); i++) {
            Shows.Cue c = this.cues.get(i);
            if (!(t < c.t) && !this.played.get(i)) {
               Vec3 p = this.at.add((double)c.x, (double)c.y, (double)c.z);
               double d = p.distanceTo(eye);
               if (!((double)t < (double)c.t + Math.min(3.0, d / 340.0))) {
                  this.played.set(i);

                  double reach = switch (this.kind) {
                     case PETARD, SHUT, FOUNT -> 90.0;
                     case GROM, ROMAN -> 200.0;
                     default -> 700.0;
                     case TSAR -> 900.0;
                  };
                  double v = (double)c.volume * (this.sky ? Math.max(0.22, 1.0 - d / 900.0) : Math.pow(Math.max(0.0, 1.0 - d / reach), 1.6));
                  if (!(v < 0.015)) {
                     Vec3 e = d > 14.0 ? eye.add(p.subtract(eye).scale(14.0 / d)) : p;
                     float pitch = c.pitch * (float)(1.0 - Math.min(0.16, d / 6000.0));
                     mc.getSoundManager()
                        .play(
                           new SimpleSoundInstance(
                              new ResourceLocation("fpsalut", c.sound),
                              SoundSource.AMBIENT,
                              (float)v,
                              pitch,
                              RandomSource.create(),
                              false,
                              0,
                              Attenuation.NONE,
                              e.x,
                              e.y,
                              e.z,
                              false
                           )
                        );
                  }
               }
            }
         }
      }
   }

   private static final class Smoke extends Shows.Fx {
      final float[] q;
      final float y;
      final float dur;
      final float size;
      final int color;

      Smoke(Random r, float at, float dur, float y, float reach, int n, float size, int color) {
         super(Shows.GLOW, at, at + dur);
         this.y = y;
         this.dur = dur;
         this.size = size;
         this.color = color;
         this.q = new float[n * 4];

         for (int i = 0; i < n; i++) {
            this.q[i * 4] = (float)r.nextGaussian() * reach;
            this.q[i * 4 + 1] = r.nextFloat() * reach * 1.6F;
            this.q[i * 4 + 2] = (float)r.nextGaussian() * reach;
            this.q[i * 4 + 3] = 0.6F + r.nextFloat() * 0.8F;
         }
      }

      @Override
      void draw(Shows.Pen p, float t) {
         float u = t / this.dur;
         float k = 1.0F - (float)Math.exp((double)(-t * 2.4F));
         float al = Math.min(1.0F, t * 7.0F) * (1.0F - u) * (1.0F - u);

         for (int i = 0; i < this.q.length; i += 4) {
            p.star(
               this.q[i] * k,
               this.y + this.q[i + 1] * k + t * 0.7F * this.q[i + 3],
               this.q[i + 2] * k,
               this.size * this.q[i + 3] * (0.5F + 0.9F * k),
               this.color,
               al
            );
         }
      }
   }
}
