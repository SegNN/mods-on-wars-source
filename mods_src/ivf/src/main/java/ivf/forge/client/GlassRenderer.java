package ivf.forge.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.NativeImage.Format;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.WeaponNetwork;
import ivf.humvee.GlassCracks;
import ivf.humvee.GlassState;
import ivf.humvee.GlassWindows;
import ivf.humvee.HumveeRig;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.render.scene.RenderAssembly;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.level.LevelEvent.Unload;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class GlassRenderer {
   private static final int WIDTH = 320;
   private static final double LIFT = 0.004;
   private static final double FAR = 110.0;
   private static final long KEEP_MS = 20000L;
   private static final Map<Integer, GlassRenderer.Sheet> SHEETS = new HashMap<>();
   private static int number;

   private GlassRenderer() {
   }

   private static int texels(double half) {
      return Math.min(320, Math.max(2, (int)Math.ceil(2.0 * half / 0.010416666666666666)));
   }

   static void receive(WeaponNetwork.Glass news) {
      ClientLevel level = Minecraft.getInstance().level;
      if (level != null && level.getEntity(news.entity()) instanceof HumveeEntity v) {
         v.damageState().glass().read(news.state());
      }
   }

   static void draw(Entity entity, RenderAssembly.Frame frame, PoseStack stack, Vec3 anchor, Vec3 camera, MultiBufferSource buffers, int light) {
      if (entity instanceof HumveeEntity v) {
         GlassState state = v.damageState().glass();
         if (!state.whole() && !GlassWindows.of(v.variant()).isEmpty()) {
            Map<String, BodyState> bodies = frame.snapshot().bodies();
            BodyState hull = bodies.get(v.rig().car().chassis().id());
            if (hull != null && !(hull.position().subtract(camera).length() > 110.0)) {
               GlassRenderer.Sheet sheet = SHEETS.get(v.getId());
               if (sheet == null || sheet.entity != v) {
                  if (sheet != null) {
                     sheet.close();
                  }

                  SHEETS.put(v.getId(), sheet = new GlassRenderer.Sheet(v));
               }

               sheet.used = System.currentTimeMillis();
               sheet.bodies();
               sheet.paint();
               VertexConsumer consumer = buffers.getBuffer(sheet.type);
               Pose pose = stack.last();

               for (int i = 0; i < sheet.windows.size(); i++) {
                  if (state.version(i) != 0) {
                     BodyState body = bodies.get(sheet.body[i]);
                     if (body != null) {
                        boolean out = state.out(i);
                        GlassWindows.Window w = out ? sheet.framed[i] : sheet.windows.get(i);
                        int wide = texels(w.halfWidth());
                        int high = texels(w.halfHeight());
                        double a = wide * 0.010416666666666666;
                        double b = high * 0.010416666666666666;

                        for (int face = 0; face < (out ? 2 : 1); face++) {
                           Vec3 middle = w.centre().add(w.normal().multiply(face == 0 ? 0.004 : -w.depth() - 0.004)).subtract(sheet.pivot[i]);
                           Vec3 corner = middle.add(w.right().multiply(-w.halfWidth())).add(w.up().multiply(w.halfHeight()));
                           Vec3 across = w.right().multiply(a);
                           Vec3 down = w.up().multiply(-b);
                           Vec3 n = body.rotation().rotate(w.normal());
                           float u0 = sheet.x[i] / 320.0F;
                           float u1 = (sheet.x[i] + wide) / 320.0F;
                           float v0 = (float)sheet.y[i] / sheet.height;
                           float v1 = (float)(sheet.y[i] + high) / sheet.height;
                           vertex(consumer, pose.pose(), pose.normal(), body, anchor, corner.add(down), u0, v1, light, n);
                           vertex(consumer, pose.pose(), pose.normal(), body, anchor, corner.add(down).add(across), u1, v1, light, n);
                           vertex(consumer, pose.pose(), pose.normal(), body, anchor, corner.add(across), u1, v0, light, n);
                           vertex(consumer, pose.pose(), pose.normal(), body, anchor, corner, u0, v0, light, n);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static void vertex(VertexConsumer c, Matrix4f matrix, Matrix3f normals, BodyState body, Vec3 anchor, Vec3 local, float u, float v, int light, Vec3 n) {
      Vec3 p = body.worldPoint(local).subtract(anchor);
      c.vertex(matrix, (float)p.x(), (float)p.y(), (float)p.z())
         .color(255, 255, 255, 255)
         .uv(u, v)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(light)
         .normal(normals, (float)n.x(), (float)n.y(), (float)n.z())
         .endVertex();
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (event.phase == Phase.END && !SHEETS.isEmpty()) {
         long now = System.currentTimeMillis();
         SHEETS.values().removeIf(s -> {
            boolean old = s.entity.isRemoved() || s.entity.damageState().glass().whole() || now - s.used > 20000L;
            if (old) {
               s.close();
            }

            return old;
         });
      }
   }

   @SubscribeEvent
   public static void unload(Unload event) {
      if (event.getLevel().isClientSide()) {
         SHEETS.values().forEach(GlassRenderer.Sheet::close);
         SHEETS.clear();
      }
   }

   private static final class Sheet {
      final HumveeEntity entity;
      final List<GlassWindows.Window> windows;
      final GlassWindows.Window[] framed;
      final int[] x;
      final int[] y;
      final int[] w;
      final int[] h;
      final int[] seen;
      final int height;
      final DynamicTexture texture;
      final ResourceLocation id;
      final RenderType type;
      int version = -1;
      long used;
      Object rig;
      String[] body;
      Vec3[] pivot;

      Sheet(HumveeEntity entity) {
         this.entity = entity;
         this.windows = GlassWindows.of(entity.variant());
         int n = this.windows.size();
         this.framed = new GlassWindows.Window[n];
         this.x = new int[n];
         this.y = new int[n];
         this.w = new int[n];
         this.h = new int[n];
         this.seen = new int[n];
         int cx = 0;
         int cy = 0;
         int row = 0;

         for (int i = 0; i < n; i++) {
            GlassWindows.Window g = this.framed[i] = this.windows.get(i).framed();
            this.w[i] = GlassRenderer.texels(g.halfWidth());
            this.h[i] = GlassRenderer.texels(g.halfHeight());
            if (cx + this.w[i] > 320) {
               cx = 0;
               cy += row;
               row = 0;
            }

            this.x[i] = cx;
            this.y[i] = cy;
            cx += this.w[i];
            row = Math.max(row, this.h[i]);
         }

         this.height = Math.max(1, cy + row);
         this.texture = new DynamicTexture(new NativeImage(Format.RGBA, 320, this.height, true));
         this.id = new ResourceLocation("ivf", "glass/" + GlassRenderer.number++);
         Minecraft.getInstance().getTextureManager().register(this.id, this.texture);
         this.type = RenderType.entityCutoutNoCull(this.id);
      }

      void close() {
         Minecraft.getInstance().getTextureManager().release(this.id);
      }

      void paint() {
         GlassState state = this.entity.damageState().glass();
         if (this.version != state.version()) {
            this.version = state.version();
            boolean changed = false;
            boolean armoured = GlassWindows.armoured(this.entity.variant());
            NativeImage image = this.texture.getPixels();
            if (image != null) {
               for (int i = 0; i < this.windows.size(); i++) {
                  int v = state.version(i);
                  if (this.seen[i] != v) {
                     this.seen[i] = v;
                     changed = true;
                     if (v == 0) {
                        for (int b = 0; b < this.h[i]; b++) {
                           for (int a = 0; a < this.w[i]; a++) {
                              image.setPixelRGBA(this.x[i] + a, this.y[i] + b, 0);
                           }
                        }
                     } else {
                        GlassCracks.Picture p = GlassCracks.paint(this.windows.get(i), state.impacts(i), state.out(i), armoured);

                        for (int b = 0; b < this.h[i]; b++) {
                           for (int a = 0; a < this.w[i]; a++) {
                              int c = a < p.width() && b < p.height() ? p.pixels()[b * p.width() + a] : 0;
                              image.setPixelRGBA(this.x[i] + a, this.y[i] + b, c & -16711936 | (c & 0xFF) << 16 | c >> 16 & 0xFF);
                           }
                        }
                     }
                  }
               }

               if (changed) {
                  this.texture.upload();
               }
            }
         }
      }

      void bodies() {
         HumveeRig r = this.entity.rig();
         if (this.rig != r) {
            this.rig = r;
            this.body = new String[this.windows.size()];
            this.pivot = new Vec3[this.windows.size()];

            for (int i = 0; i < this.windows.size(); i++) {
               this.body[i] = r.car().chassis().id();
               this.pivot[i] = Vec3.ZERO;

               for (HumveeRig.Door d : r.doors()) {
                  if (d.spec().mesh().equals(this.windows.get(i).part())) {
                     this.body[i] = d.body().id();
                     this.pivot[i] = d.spec().pivot();
                  }
               }
            }
         }
      }
   }
}
