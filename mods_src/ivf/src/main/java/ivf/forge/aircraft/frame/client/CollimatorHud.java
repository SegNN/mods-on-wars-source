package ivf.forge.aircraft.frame.client;

import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import com.mojang.logging.LogUtils;
import ivf.aircraft.frame.Collimator;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.client.IrisCompat;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.DoubleFunction;
import java.util.function.Predicate;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.slf4j.Logger;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class CollimatorHud {
   private static final Logger LOGGER = LogUtils.getLogger();
   private static final double CAP = 7.0;
   private static final Map<String, CollimatorHud.Registration> TYPES = new ConcurrentHashMap<>();
   private static long frame;
   private static long drawnFrame = -10L;
   private static int drawnFor = -1;
   private static long drawn;
   private static int lastSegments;
   private static int lastClipped;
   private static int lastGlyphs;
   private static int lastGlyphsCut;
   private static final Matrix4f PROJECTION = new Matrix4f();
   private static long matricesFrame = -1L;
   private static boolean failed;
   private static final boolean DEBUG = Boolean.getBoolean("ivf.su25CollimatorSmoke");
   private static String debug = "";
   private static final Matrix4f PREVIOUS = new Matrix4f();
   private static final BufferSource TEXT = MultiBufferSource.immediate(new BufferBuilder(8192));

   private CollimatorHud() {
   }

   public static void register(String type, Predicate<AircraftEntity> sight, List<CollimatorHud.Layer> layers) {
      TYPES.put(type, new CollimatorHud.Registration(sight, List.copyOf(layers)));
      LOGGER.info("IVF collimated HUD for {}: {} layers", type, layers.size());
   }

   public static void layers(String type, List<CollimatorHud.Layer> layers) {
      CollimatorHud.Registration r = TYPES.get(type);
      if (r == null) {
         throw new IllegalStateException("no collimator registered for " + type);
      } else {
         register(type, r.sight(), layers);
      }
   }

   public static List<CollimatorHud.Layer> layers(String type) {
      CollimatorHud.Registration r = TYPES.get(type);
      return r == null ? List.of() : r.layers();
   }

   public static boolean shown(AircraftEntity e) {
      return e != null && drawnFor == e.getId() && frame - drawnFrame <= 2L;
   }

   public static long drawn() {
      return drawn;
   }

   public static int[] lastCounts() {
      return new int[]{lastSegments, lastClipped, lastGlyphs, lastGlyphsCut};
   }

   @SubscribeEvent
   public static void frame(RenderTickEvent event) {
      if (event.phase == Phase.START) {
         frame++;
      }
   }

   public static String debug() {
      return debug;
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void level(RenderLevelStageEvent event) {
      PROJECTION.set(event.getProjectionMatrix());
      matricesFrame = frame;
      if (DEBUG && event.getStage() == Stage.AFTER_LEVEL) {
         debug = "after the level";
      }

      if (event.getStage() == Stage.AFTER_LEVEL && !IrisCompat.shaderPackInUse()) {
         PREVIOUS.set(RenderSystem.getProjectionMatrix());
         RenderSystem.backupProjectionMatrix();
         RenderSystem.setProjectionMatrix(new Matrix4f(PROJECTION), VertexSorting.DISTANCE_TO_ORIGIN);

         try {
            paint(event.getCamera(), event.getPartialTick(), PROJECTION, true);
         } finally {
            RenderSystem.restoreProjectionMatrix();
         }
      }
   }

   private static void paint(Camera camera, float partial, Matrix4f projection, boolean depth) {
      Matrix4f view = new Matrix4f().rotateY((float) Math.PI).rotate(new Quaternionf(camera.rotation()).conjugate());
      Minecraft mc = Minecraft.getInstance();
      if (DEBUG) {
         debug = "not seated";
      }

      if (!failed && mc.player != null && mc.player.getVehicle() instanceof AircraftEntity e && e.crewStation(mc.player) >= 0) {
         Collimator c = e.definition().collimator();
         CollimatorHud.Registration r = TYPES.get(e.definition().id());
         if (DEBUG) {
            debug = String.format(
               "glass %s layers %s detached %s first %s hides %s sight %s",
               c != null,
               r != null,
               camera.isDetached(),
               mc.options.getCameraType().isFirstPerson(),
               AircraftGForce.hidesHud(e),
               r != null && r.sight().test(e)
            );
         }

         if (c != null && r != null && !camera.isDetached() && mc.options.getCameraType().isFirstPerson() && !AircraftGForce.hidesHud(e) && r.sight().test(e)) {
            BodyState root = e.assembly().binding().renderFrame(partial).snapshot().bodies().get(e.physicsId() + c.carrier());
            if (root != null) {
               net.minecraft.world.phys.Vec3 cam = camera.getPosition();
               Vec3 eye = root.rotation().conjugate().rotate(new Vec3(cam.x, cam.y, cam.z).subtract(root.position()));
               double[][] outline = c.outline(eye);
               if (outline != null) {
                  double pxPerMrad = Math.abs(projection.m11()) * mc.getWindow().getHeight() / 2000.0;
                  CollimatorHud.Painter painter = new CollimatorHud.Painter(
                     c, root, eye, outline, new Vec3(cam.x, cam.y, cam.z), pxPerMrad, mc.font
                  );

                  for (CollimatorHud.Layer layer : r.layers()) {
                     painter.intensity(1.0);

                     try {
                        layer.draw(painter, e, partial);
                     } catch (RuntimeException var21) {
                        LOGGER.error("IVF collimator layer {} failed; the picture is drawn without it this frame", layer, var21);
                     }
                  }

                  try {
                     painter.render(view, depth);
                  } catch (Error | RuntimeException var20) {
                     failed = true;
                     LOGGER.error("IVF collimator pass failed; the collimated HUD is off from now on", var20);
                     return;
                  }

                  if (DEBUG) {
                     Matrix4f set = PREVIOUS;
                     float[] bore = painter.world(c.onGlass(eye, c.boresight()));
                     Vector3f look = new Vector3f(0.0F, 0.0F, -1.0F);
                     new Matrix4f(view).invert().transformDirection(look);
                     Vector4f clip = new Vector4f(bore[0], bore[1], bore[2], 1.0F);
                     new Matrix4f(projection).mul(view).transform(clip);
                     debug = String.format(
                        Locale.ROOT,
                        "eye %s cam %.3f %.3f %.3f root %s look(view) %.3f %.3f %.3f look(camera) %.3f %.3f %.3f bore ndc %.3f %.3f w %.3f proj m00 %.3f m11 %.3f (set %.3f %.3f)",
                        eye,
                        cam.x,
                        cam.y,
                        cam.z,
                        root.position(),
                        look.x,
                        look.y,
                        look.z,
                        camera.getLookVector().x,
                        camera.getLookVector().y,
                        camera.getLookVector().z,
                        clip.x / clip.w,
                        clip.y / clip.w,
                        clip.w,
                        projection.m00(),
                        projection.m11(),
                        set.m00(),
                        set.m11()
                     );
                  }

                  drawnFrame = frame;
                  drawnFor = e.getId();
                  drawn++;
                  lastSegments = painter.segments;
                  lastClipped = painter.clipped;
                  lastGlyphs = painter.glyphs.size();
                  lastGlyphsCut = painter.glyphsCut;
               }
            }
         }
      }
   }

   public static enum Align {
      LEFT,
      CENTRE,
      RIGHT;
   }

   private static final class FloatList {
      float[] data = new float[256];
      int size;

      void add(float a, float b, float c, float d) {
         if (this.size + 4 > this.data.length) {
            this.data = Arrays.copyOf(this.data, this.data.length * 2);
         }

         this.data[this.size++] = a;
         this.data[this.size++] = b;
         this.data[this.size++] = c;
         this.data[this.size++] = d;
      }
   }

   @FunctionalInterface
   public interface Layer {
      void draw(CollimatorHud.SymbolSink var1, AircraftEntity var2, float var3);
   }

   private static final class Painter implements CollimatorHud.SymbolSink {
      private static final double STROKE = 0.9;
      private static final double MIN_PIXELS = 1.3;
      private static final double GLOW = 3.2;
      private static final float GLOW_ALPHA = 0.16F;
      private static final float CORE_ALPHA = 0.95F;
      private static final int TINT = 10471604;
      private static final float TINT_ALPHA = 0.07F;
      private static final float EDGE_ALPHA = 0.22F;
      final Collimator c;
      final BodyState root;
      final Vec3 eye;
      final Vec3 cam;
      final double[][] outline;
      final double half;
      final Font font;
      final float r;
      final float g;
      final float b;
      float alpha = 1.0F;
      final CollimatorHud.FloatList core = new CollimatorHud.FloatList();
      final CollimatorHud.FloatList glow = new CollimatorHud.FloatList();
      final CollimatorHud.FloatList tint = new CollimatorHud.FloatList();
      final List<CollimatorHud.Painter.Glyph> glyphs = new ArrayList<>();
      int segments;
      int clipped;
      int glyphsCut;

      Painter(Collimator c, BodyState root, Vec3 eye, double[][] outline, Vec3 cam, double pxPerMrad, Font font) {
         this.c = c;
         this.root = root;
         this.eye = eye;
         this.outline = outline;
         this.cam = cam;
         this.font = font;
         this.half = Math.max(0.9, 1.3 / Math.max(1.0E-6, pxPerMrad)) / 2.0;
         this.r = (c.colour() >> 16 & 0xFF) / 255.0F;
         this.g = (c.colour() >> 8 & 0xFF) / 255.0F;
         this.b = (c.colour() & 0xFF) / 255.0F;
         List<Vec3> corners = c.glass();
         if (corners.size() == 4) {
            for (Vec3 p : corners) {
               this.put(this.tint, p, 0.07F);
            }
         }

         for (int i = 0; i < corners.size(); i++) {
            this.quad(this.tint, corners.get(i), corners.get((i + 1) % corners.size()), 7.0E-4, 0.22F);
         }
      }

      @Override
      public Collimator collimator() {
         return this.c;
      }

      @Override
      public BodyState carrier() {
         return this.root;
      }

      @Override
      public void intensity(double k) {
         this.alpha = (float)Math.max(0.0, Math.min(1.0, k));
      }

      private double[] t(double az, double el) {
         return this.c.tangent(this.c.direction(az, el));
      }

      @Override
      public void line(double az0, double el0, double az1, double el1) {
         this.segment(this.t(az0, el0), this.t(az1, el1));
      }

      private void segment(double[] a, double[] z) {
         if (a != null && z != null) {
            double[] k = Collimator.clip(this.outline, a[0], a[1], z[0], z[1]);
            if (k == null) {
               this.clipped++;
            } else {
               Vec3 p = this.onGlass(a[0] + (z[0] - a[0]) * k[0], a[1] + (z[1] - a[1]) * k[0]);
               Vec3 q = this.onGlass(a[0] + (z[0] - a[0]) * k[1], a[1] + (z[1] - a[1]) * k[1]);
               if (p != null && q != null) {
                  double w = this.half * 0.001 * p.add(q).multiply(0.5).subtract(this.eye).length();
                  this.quad(this.glow, p, q, w * 3.2, 0.16F * this.alpha);
                  this.quad(this.core, p, q, w, 0.95F * this.alpha);
                  this.segments++;
               }
            }
         }
      }

      private Vec3 onGlass(double x, double y) {
         return this.c.onGlass(this.eye, this.c.fromTangent(x, y));
      }

      @Override
      public void arc(double az, double el, double radius, double from, double to) {
         int n = Math.max(6, (int)Math.ceil(Math.abs(to - from) / 360.0 * 2.0 * Math.PI * radius / 2.5));
         double[] last = null;

         for (int i = 0; i <= n; i++) {
            double a = Math.toRadians(from + (to - from) * i / n);
            double[] p = this.t(az + radius * Math.sin(a), el + radius * Math.cos(a));
            if (last != null) {
               this.segment(last, p);
            }

            last = p;
         }
      }

      @Override
      public void dot(double az, double el, double radius) {
         double[] centre = this.t(az, el);
         if (centre != null && Collimator.inside(this.outline, centre[0], centre[1])) {
            Vec3 mid = this.onGlass(centre[0], centre[1]);
            if (mid != null) {
               double rad = Math.max(radius, this.half) * 0.001 * mid.subtract(this.eye).length();
               Vec3 u = this.c.normal().cross(this.c.right()).normalized().multiply(rad);
               Vec3 v = this.c.normal().cross(u).normalized().multiply(rad);

               for (int i = 0; i < 8; i += 2) {
                  this.put(this.core, mid, 0.95F * this.alpha);

                  for (int j = i; j < i + 3; j++) {
                     double a = (Math.PI / 4) * j;
                     this.put(this.core, mid.add(u.multiply(Math.cos(a))).add(v.multiply(Math.sin(a))), 0.95F * this.alpha);
                  }
               }

               this.quad(this.glow, mid.add(u.multiply(-0.5)), mid.add(u.multiply(0.5)), rad * 2.2, 0.16F * this.alpha);
               this.segments++;
            }
         } else {
            this.clipped++;
         }
      }

      @Override
      public double textWidth(double height, String text) {
         return this.font.width(text) * height / 7.0;
      }

      @Override
      public void text(double az, double el, double height, String text, CollimatorHud.Align align) {
         if (text != null && !text.isEmpty()) {
            double s = height / 7.0;
            double x = az
               - (
                  align == CollimatorHud.Align.LEFT
                     ? 0.0
                     : (align == CollimatorHud.Align.CENTRE ? this.textWidth(height, text) / 2.0 : this.textWidth(height, text))
               );
            double top = el + height;
            int argb = Math.round(242.25F * this.alpha) << 24 | this.c.colour();
            if (argb >>> 24 >= 4) {
               int i = 0;

               while (i < text.length()) {
                  int cp = text.codePointAt(i);
                  String ch = new String(Character.toChars(cp));
                  i += Character.charCount(cp);
                  double w = this.font.width(ch) * s;
                  if (cp != 32) {
                     double[] tl = this.t(x, top);
                     double[] tr = this.t(x + w, top);
                     double[] bl = this.t(x, el - s * 1.5);
                     double[] br = this.t(x + w, el - s * 1.5);
                     if (tl != null
                        && tr != null
                        && bl != null
                        && br != null
                        && Collimator.inside(this.outline, tl[0], tl[1])
                        && Collimator.inside(this.outline, tr[0], tr[1])
                        && Collimator.inside(this.outline, bl[0], bl[1])
                        && Collimator.inside(this.outline, br[0], br[1])) {
                        Vec3 o = this.onGlass(tl[0], tl[1]);
                        Vec3 ex = this.onGlass(this.t(x + s, top)[0], this.t(x + s, top)[1]);
                        Vec3 ey = this.onGlass(this.t(x, top - s)[0], this.t(x, top - s)[1]);
                        if (o != null && ex != null && ey != null) {
                           float[] wo = this.world(o);
                           Vec3 wx = this.root.rotation().rotate(ex.subtract(o));
                           Vec3 wy = this.root.rotation().rotate(ey.subtract(o));
                           Vec3 wn = this.root.rotation().rotate(this.c.normal()).multiply(0.001);
                           Matrix4f m = new Matrix4f(
                              (float)wx.x(),
                              (float)wx.y(),
                              (float)wx.z(),
                              0.0F,
                              (float)wy.x(),
                              (float)wy.y(),
                              (float)wy.z(),
                              0.0F,
                              (float)wn.x(),
                              (float)wn.y(),
                              (float)wn.z(),
                              0.0F,
                              wo[0],
                              wo[1],
                              wo[2],
                              1.0F
                           );
                           this.glyphs.add(new CollimatorHud.Painter.Glyph(m, ch, argb));
                        }
                     } else {
                        this.glyphsCut++;
                     }
                  }

                  x += w;
               }
            }
         }
      }

      private float[] world(Vec3 p) {
         Vec3 w = this.root.worldPoint(p);
         return new float[]{(float)(w.x() - this.cam.x()), (float)(w.y() - this.cam.y()), (float)(w.z() - this.cam.z())};
      }

      private void put(CollimatorHud.FloatList list, Vec3 p, float a) {
         float[] w = this.world(p);
         list.add(w[0], w[1], w[2], a);
      }

      private void quad(CollimatorHud.FloatList list, Vec3 p, Vec3 q, double w, float a) {
         Vec3 d = q.subtract(p);
         if (d.length() < 1.0E-7) {
            d = this.c.right().multiply(1.0E-6);
         }

         Vec3 side = this.c.normal().cross(d).normalized().multiply(w);
         this.put(list, p.subtract(side), a);
         this.put(list, q.subtract(side), a);
         this.put(list, q.add(side), a);
         this.put(list, p.add(side), a);
      }

      void render(Matrix4f view, boolean depth) {
         PoseStack stack = RenderSystem.getModelViewStack();
         stack.pushPose();
         stack.setIdentity();
         RenderSystem.applyModelViewMatrix();
         RenderSystem.disableCull();
         RenderSystem.depthMask(false);
         RenderSystem.enableBlend();
         if (depth) {
            RenderSystem.enableDepthTest();
            RenderSystem.depthFunc(515);
         } else {
            RenderSystem.disableDepthTest();
         }

         try {
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            RenderSystem.defaultBlendFunc();
            quads(view, this.tint, 159.0F, 200.0F, 180.0F);
            RenderSystem.blendFunc(SourceFactor.SRC_ALPHA, DestFactor.ONE);
            quads(view, this.glow, this.r * 255.0F, this.g * 255.0F, this.b * 255.0F);
            RenderSystem.defaultBlendFunc();
            quads(view, this.core, this.r * 255.0F, this.g * 255.0F, this.b * 255.0F);
            if (!this.glyphs.isEmpty()) {
               BufferSource buffers = CollimatorHud.TEXT;
               DisplayMode mode = depth ? DisplayMode.NORMAL : DisplayMode.SEE_THROUGH;

               for (CollimatorHud.Painter.Glyph gl : this.glyphs) {
                  this.font.drawInBatch(gl.text(), 0.0F, 0.0F, gl.argb(), false, new Matrix4f(view).mul(gl.at()), buffers, mode, 0, 15728880);
               }

               buffers.endBatch();
            }
         } finally {
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
            RenderSystem.depthFunc(515);
            RenderSystem.enableCull();
            stack.popPose();
            RenderSystem.applyModelViewMatrix();
         }
      }

      private static void quads(Matrix4f view, CollimatorHud.FloatList list, float r, float g, float b) {
         if (list.size != 0) {
            BufferBuilder builder = Tesselator.getInstance().getBuilder();
            builder.begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            float[] v = list.data;

            for (int i = 0; i < list.size; i += 4) {
               builder.vertex(view, v[i], v[i + 1], v[i + 2]).color(r / 255.0F, g / 255.0F, b / 255.0F, v[i + 3]).endVertex();
            }

            BufferUploader.drawWithShader(builder.end());
         }
      }

      record Glyph(Matrix4f at, String text, int argb) {
      }
   }

   private record Registration(Predicate<AircraftEntity> sight, List<CollimatorHud.Layer> layers) {
   }

   @EventBusSubscriber(
      modid = "ivf",
      value = {Dist.CLIENT},
      bus = Bus.MOD
   )
   static final class Setup {
      @SubscribeEvent
      public static void overlays(RegisterGuiOverlaysEvent event) {
         event.registerBelowAll("collimator_hud", (gui, graphics, partial, width, height) -> {
            if (IrisCompat.shaderPackInUse() && CollimatorHud.matricesFrame == CollimatorHud.frame) {
               graphics.flush();
               Minecraft mc = Minecraft.getInstance();
               RenderSystem.backupProjectionMatrix();
               RenderSystem.setProjectionMatrix(new Matrix4f(CollimatorHud.PROJECTION), VertexSorting.DISTANCE_TO_ORIGIN);

               try {
                  CollimatorHud.paint(mc.gameRenderer.getMainCamera(), partial, CollimatorHud.PROJECTION, false);
               } finally {
                  RenderSystem.restoreProjectionMatrix();
               }
            }
         });
      }
   }

   public interface SymbolSink {
      Collimator collimator();

      BodyState carrier();

      default double[] angles(Vec3 direction) {
         return this.collimator().angles(direction);
      }

      default double[] worldAngles(Vec3 direction) {
         return this.angles(this.carrier().rotation().conjugate().rotate(direction));
      }

      void line(double var1, double var3, double var5, double var7);

      void arc(double var1, double var3, double var5, double var7, double var9);

      default void circle(double az, double el, double radius) {
         this.arc(az, el, radius, 0.0, 360.0);
      }

      void dot(double var1, double var3, double var5);

      void text(double var1, double var3, double var5, String var7, CollimatorHud.Align var8);

      default void text(double az, double el, double height, Component text, CollimatorHud.Align align) {
         this.text(az, el, height, text.getString(), align);
      }

      double textWidth(double var1, String var3);

      void intensity(double var1);

      default void dashed(double az0, double el0, double az1, double el1, double dash, double gap) {
         double length = Math.hypot(az1 - az0, el1 - el0);
         if (!(length <= 0.0)) {
            double s = 0.0;

            while (s < length) {
               double a = s / length;
               double b = Math.min(1.0, (s + dash) / length);
               this.line(az0 + (az1 - az0) * a, el0 + (el1 - el0) * a, az0 + (az1 - az0) * b, el0 + (el1 - el0) * b);
               s += dash + gap;
            }
         }
      }

      default void box(double az0, double el0, double az1, double el1) {
         this.line(az0, el0, az1, el0);
         this.line(az1, el0, az1, el1);
         this.line(az1, el1, az0, el1);
         this.line(az0, el1, az0, el0);
      }

      default void tape(
         double az,
         double el,
         boolean horizontal,
         double half,
         double value,
         double scale,
         double minor,
         double major,
         double tick,
         double label,
         DoubleFunction<String> format
      ) {
         double first = Math.ceil((value - half / scale) / minor) * minor;

         for (double v = first; v <= value + half / scale + 1.0E-9; v += minor) {
            double off = (v - value) * scale;
            boolean big = Math.abs(v / major - Math.rint(v / major)) < 1.0E-6;
            double len = big ? tick : tick * 0.55;
            if (horizontal) {
               this.line(az + off, el, az + off, el - Math.abs(len));
               if (big && format != null) {
                  this.text(az + off, el + label * 0.35, label, format.apply(v), CollimatorHud.Align.CENTRE);
               }
            } else {
               this.line(az, el + off, az + len, el + off);
               if (big && format != null) {
                  this.text(
                     az + len + Math.signum(len) * label * 0.4,
                     el + off - label / 2.0,
                     label,
                     format.apply(v),
                     len < 0.0 ? CollimatorHud.Align.RIGHT : CollimatorHud.Align.LEFT
                  );
               }
            }
         }
      }
   }
}
