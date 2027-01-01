package ivf.forge.client.rope;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import ivf.forge.client.ForgePhysicsModelRenderer;
import ivf.forge.client.IrisCompat;
import ivf.forge.client.marking.MarkingSurfaces;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HitMarks;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.TowNetwork;
import ivf.forge.vehicle.TowRopes;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.forge.vehicle.VehicleWorld;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.render.scene.RenderAssembly;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.slf4j.LoggerFactory;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class TowRopeRenderer {
   public static final ResourceLocation TEXTURE = new ResourceLocation("ivf", "textures/rope/tow_strap.png");
   private static final RenderType TYPE = RenderType.entityCutoutNoCull(TEXTURE);
   static final double LOD = 96.0;
   static final double WIDTH = 0.065;
   static final double THICK = 0.014;
   static final double HOOK = 0.09;
   static final double DROP = 0.55;
   static final int SEGMENTS = 24;
   private static final float[] FACE = new float[]{0.0F, 0.0F, 0.5F, 1.0F};
   private static final float[] STEEL = new float[]{0.5F, 0.0F, 1.0F, 0.5F};
   private static final float[] EDGE = new float[]{0.5F, 0.5F, 1.0F, 1.0F};
   private static final Map<RenderAssembly, Map<TowRopeRenderer.SpotKey, Vec3>> SPOTS = new WeakHashMap<>();
   public static final ResourceLocation MARK = new ResourceLocation("ivf", "textures/rope/tow_mark.png");
   static final double MARK_RANGE = 14.0;
   private static int marked;
   private static long markedAt;
   private static final Map<Long, TowRopeRenderer.Square> SQUARES = new HashMap<>();

   private TowRopeRenderer() {
   }

   public static void draw(
      Entity entity,
      float partial,
      RenderAssembly assembly,
      RenderAssembly.Frame frame,
      PoseStack stack,
      Vec3 anchor,
      Vec3 camera,
      MultiBufferSource buffers,
      int light
   ) {
      if (entity instanceof HitMarks.Carrier || entity instanceof ru.front.field.CometRig) {
         HitMarks.Carrier carrier=entity instanceof HitMarks.Carrier v?v:null;
         marks(entity, carrier, partial, assembly, frame, stack, anchor, camera);
         Collection<TowNetwork.Sync> ropes = TowRopes.clientRopes();
         if (!ropes.isEmpty()) {
            double dx = anchor.x() - camera.x();
            double dy = anchor.y() - camera.y();
            double dz = anchor.z() - camera.z();
            if (!(dx * dx + dy * dy + dz * dz > 9216.0)) {
               int id = entity.getId();

               try {
                  for (TowNetwork.Sync s : ropes) {
                     boolean first = s.a() == id;
                     if (first || s.b() == id) {
                        Entity other = entity.level().getEntity(first ? s.b() : s.a());
                        if (other != null && !other.isRemoved()) {
                           BodyState own = carrier==null?hull(entity,partial):frame.snapshot().bodies().get(carrier.hitMarkBody(0));
                           BodyState far = hull(other, partial);
                           if (own != null && far != null) {
                              Vec3 la = new Vec3(s.ax(), s.ay(), s.az());
                              Vec3 lb = new Vec3(s.bx(), s.by(), s.bz());
                              Vec3 qa = first ? own.worldPoint(la) : far.worldPoint(la);
                              Vec3 qb = first ? far.worldPoint(lb) : own.worldPoint(lb);
                              Vec3 mine = own.worldPoint(carrier==null?(first?la:lb):spot(assembly, carrier.hitMarkBody(0), first ? la : lb));
                              Vec3 his = far.worldPoint(spotOf(other, partial, first ? lb : la));
                              Vec3 pa = first ? mine : his;
                              Vec3 pb = first ? his : mine;
                              Pose pose = stack.last();
                              double length = Math.max(0.1, pb.subtract(pa).length() + s.length() - qb.subtract(qa).length());
                              strap(buffers.getBuffer(TYPE), pose.pose(), pose.normal(), pa, pb, length, first, anchor, light);
                           }
                        }
                     }
                  }
               } catch (RuntimeException var35) {
                  LoggerFactory.getLogger("ivf-tow").debug("IVF tow rope not drawn: {}", var35.toString());
               }
            }
         }
      }
   }

   public static void gun(Entity gun, Entity lead, Vec3 local, float partial, PoseStack stack, MultiBufferSource buffers, int light) {
      try {
         BodyState far = hull(lead, partial);
         if (far == null) {
            return;
         }

         net.minecraft.world.phys.Vec3 at = gun.getPosition(partial);
         Vec3 g = new Vec3(at.x, at.y, at.z);
         Vec3 a = far.worldPoint(spotOf(lead, partial, local));
         Vec3 to = new Vec3(a.x() - g.x(), 0.0, a.z() - g.z());
         double d = to.length();
         if (d < 0.3 || d > 16.0) {
            return;
         }

         boolean hung = d < 2.75;
         Vec3 b = hung ? far.worldPoint(local) : g.add(to.multiply(2.3 / d)).add(new Vec3(0.0, 0.7, 0.0));
         if (hung && b.subtract(a).length() < 0.12) {
            return;
         }

         Pose pose = stack.last();
         VertexConsumer c = buffers.getBuffer(TYPE);
         double length = b.subtract(a).length() * 1.01;
         strap(c, pose.pose(), pose.normal(), a, b, length, true, g, light);
         strap(c, pose.pose(), pose.normal(), a, b, length, false, g, light);
      } catch (RuntimeException var20) {
         LoggerFactory.getLogger("ivf-tow").debug("IVF gun's rope not drawn: {}", var20.toString());
      }
   }

   static Vec3 spot(RenderAssembly assembly, String body, Vec3 local) {
      if(assembly==null)return local;
      int side = local.z() >= 0.0 ? 1 : -1;
      return SPOTS.computeIfAbsent(assembly, k -> new HashMap<>())
         .computeIfAbsent(new TowRopeRenderer.SpotKey(body, side, (int)Math.round(local.y() * 50.0)), k -> find(assembly, body, side, local));
   }

   private static Vec3 find(RenderAssembly assembly, String body, int side, Vec3 local) {
      MarkingSurfaces surfaces = MarkingSurfaces.of(assembly, assembly::bindings);
      float[] b = surfaces.bounds(body);
      if (b == null) {
         return local;
      } else {
         surfaces = surfaces.along(body, -0.31, 0.31, local.y() - 0.25, local.y() + 0.61);
         double from = side > 0 ? b[5] + 1.0F : b[2] - 1.0F;
         double best = -Double.MAX_VALUE;
         Vec3 at = null;

         for (int iy = -4; iy <= 10; iy++) {
            for (int ix = -3; ix <= 3; ix++) {
               double x = ix * 0.1;
               double y = local.y() + iy * 0.06;
               MarkingSurfaces.Hit hit = surfaces.pick(body, x, y, from, 0.0, 0.0, -side);
               if (hit != null && !(hit.z() * side < 0.0F)) {
                  double score = hit.z() * side - Math.abs(y - local.y()) * 0.35 - Math.abs(x) * 0.25;
                  if (score > best) {
                     best = score;
                     at = new Vec3(hit.x(), hit.y(), hit.z());
                  }
               }
            }
         }

         return at == null ? local : at;
      }
   }

   private static Vec3 spotOf(Entity e, float partial, Vec3 local) {
      if (e instanceof HitMarks.Carrier carrier && Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(e) instanceof ForgePhysicsModelRenderer r) {
         ForgePhysicsModelRenderer.View view = r.view(e, partial);
         return view == null ? local : spot(view.assembly(), carrier.hitMarkBody(0), local);
      } else {
         return local;
      }
   }

   public static int marked() {
      return System.currentTimeMillis() - markedAt < 500L ? marked : 0;
   }

   private static void marks(
      Entity entity, HitMarks.Carrier carrier, float partial, RenderAssembly assembly, RenderAssembly.Frame frame, PoseStack stack, Vec3 anchor, Vec3 camera
   ) {
      LocalPlayer me = Minecraft.getInstance().player;
      if (me != null && !IrisCompat.shadowPass() && me.getVehicle() == null && VehicleRegistry.isTowRope(me.getMainHandItem()) && TowRopes.towable(entity)) {
         double dx = anchor.x() - camera.x();
         double dy = anchor.y() - camera.y();
         double dz = anchor.z() - camera.z();
         double reach = entity instanceof ru.front.field.CometRig ? 18.0 : 14.0;
         if (dx * dx + dy * dy + dz * dz <= reach * reach) {
            try {
               String body = carrier==null?null:carrier.hitMarkBody(0);
               BodyState hull = carrier==null?hull(entity,partial):frame.snapshot().bodies().get(body);
               double[] box = TowRopes.box(entity);
               if (hull == null || box == null) {
                  return;
               }

               net.minecraft.world.phys.Vec3 eye = me.getEyePosition(partial);
               Vec3 feet = hull.rotation().conjugate().rotate(new Vec3(eye.x, eye.y, eye.z).subtract(hull.position()));
               int standing = feet.z() >= (box[2] + box[5]) * 0.5 ? 1 : -1;
               TowNetwork.First first = TowRopes.clientFirst();
               int count = 0;

               for (int side = -1; side <= 1; side += 2) {
                  if (!taken(entity.getId(), side)) {
                     Vec3 local = TowRopes.hook(box, side);
                     Vec3 physical = hull.worldPoint(local);
                     Vec3 at = hull.worldPoint(spot(assembly, body, local));
                     int cell = 0;
                     if (first != null) {
                        if (first.vehicle() == entity.getId()) {
                           cell = first.side() == side ? 1 : -1;
                        } else {
                           Entity other = entity.level().getEntity(first.vehicle());
                           double[] otherBox = TowRopes.box(other);
                           BodyState far = other == null ? null : hull(other, partial);
                           if (otherBox != null && far != null && far.worldPoint(TowRopes.hook(otherBox, first.side())).subtract(physical).length() > 5.5) {
                              cell = 2;
                           }
                        }
                     }

                     if (cell >= 0) {
                        boolean active = cell != 1 && side == standing && new Vec3(eye.x, eye.y, eye.z).subtract(physical).length() <= 5.0;
                        square(entity.getId() * 4L + side, stack.last(), at, camera, anchor, cell, active);
                        count++;
                     }
                  }
               }

               long now = System.currentTimeMillis();
               marked = now - markedAt < 50L ? Math.max(marked, count) : count;
               markedAt = now;
            } catch (RuntimeException var31) {
               LoggerFactory.getLogger("ivf-tow").debug("IVF tow marks not drawn: {}", var31.toString());
            }
         }
      }
   }

   private static boolean taken(int id, int side) {
      for (TowNetwork.Sync s : TowRopes.clientRopes()) {
         if (s.a() == id && (s.az() >= 0.0F ? 1 : -1) == side || s.b() == id && (s.bz() >= 0.0F ? 1 : -1) == side) {
            return true;
         }
      }

      return false;
   }

   private static void square(long key, Pose pose, Vec3 at, Vec3 camera, Vec3 anchor, int cell, boolean active) {
      Vec3 to = camera.subtract(at);
      double d = to.length();
      if (!(d < 0.3)) {
         double half = (active ? 0.13 + 0.012 * Math.sin(System.currentTimeMillis() / 160.0) : 0.085) * Math.max(1.0, d / 6.0);
         Vec3 n = to.multiply(1.0 / d);
         Vec3 right = Vec3.Y.cross(n);
         double l = right.length();
         right = l < 1.0E-4 ? Vec3.X : right.multiply(1.0 / l);
         Vec3 up = n.cross(right);
         Vec3 r = right.multiply(half);
         Vec3 u = up.multiply(half);
         Vec3 p = at.subtract(anchor);
         Vector3f[] corners = new Vector3f[4];
         Vec3[] q = new Vec3[]{p.subtract(r).add(u), p.add(r).add(u), p.add(r).subtract(u), p.subtract(r).subtract(u)};

         for (int i = 0; i < 4; i++) {
            corners[i] = pose.pose().transformPosition(new Vector3f((float)q[i].x(), (float)q[i].y(), (float)q[i].z()));
         }

         SQUARES.put(key, new TowRopeRenderer.Square(corners, cell));
      }
   }

   @SubscribeEvent
   public static void squares(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_LEVEL && !SQUARES.isEmpty()) {
         PoseStack view = RenderSystem.getModelViewStack();
         view.pushPose();
         RenderSystem.backupProjectionMatrix();

         try {
            view.setIdentity();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(event.getProjectionMatrix(), VertexSorting.DISTANCE_TO_ORIGIN);
            RenderSystem.disableDepthTest();
            RenderSystem.disableCull();
            RenderSystem.setShader(GameRenderer::getPositionTexShader);
            RenderSystem.setShaderTexture(0, MARK);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            BufferBuilder b = Tesselator.getInstance().getBuilder();
            b.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX);

            for (TowRopeRenderer.Square s : SQUARES.values()) {
               for (int i = 0; i < 4; i++) {
                  Vector3f c = s.corners()[i];
                  b.vertex(c.x, c.y, c.z).uv((s.cell() + (i != 1 && i != 2 ? 0 : 1)) / 3.0F, i < 2 ? 0.0F : 1.0F).endVertex();
               }
            }

            BufferUploader.drawWithShader(b.end());
         } finally {
            RenderSystem.enableCull();
            RenderSystem.enableDepthTest();
            RenderSystem.restoreProjectionMatrix();
            view.popPose();
            RenderSystem.applyModelViewMatrix();
            SQUARES.clear();
         }
      }
   }

   private static BodyState hull(Entity e, float partial) {
      if(e instanceof ru.front.field.CometRig c && c.chassis!=null)return c.chassis.rendered(c.chassis.car.chassis().id(),partial);
      if (!(e instanceof HitMarks.Carrier carrier)) {
         return null;
      } else {
         RenderAssembly.Frame frame = null;
         if (e instanceof HumveeEntity h) {
            VehicleWorld world = VehicleWorld.find(h.level());
            if (world == null || !world.contains(h)) {
               return null;
            }

            frame = world.rendered(h, partial);
         } else if (e instanceof Bmp2Entity b) {
            VehicleWorld world = VehicleWorld.find(b.level());
            if (world == null || !world.hasAuxiliary(b)) {
               return null;
            }

            frame = b.assembly().binding().renderFrame(partial);
         }

         return frame == null ? null : frame.snapshot().bodies().get(carrier.hitMarkBody(0));
      }
   }

   private static void strap(VertexConsumer c, Matrix4f m, Matrix3f n, Vec3 a, Vec3 b, double length, boolean first, Vec3 anchor, int light) {
      double span = b.subtract(a).length();
      double sag = span < length && span > 0.001 ? Math.sqrt(3.0 * span * (length - span) / 8.0) : 0.0;
      double floor = Math.min(a.y(), b.y()) - 0.55;
      sag = Math.min(sag, Math.abs(a.y() - b.y()) * 0.5 + 0.55);
      int from = first ? 0 : 12;
      int to = first ? 12 : 24;
      ArrayList<Vec3> points = new ArrayList<>(to - from + 1);

      for (int i = from; i <= to; i++) {
         double t = i / 24.0;
         Vec3 p = a.add(b.subtract(a).multiply(t));
         points.add(new Vec3(p.x(), Math.max(floor, p.y() - 4.0 * sag * t * (1.0 - t)), p.z()));
      }

      double v = 0.0;

      for (int i = 0; i + 1 < points.size(); i++) {
         Vec3 p0 = points.get(i);
         Vec3 p1 = points.get(i + 1);
         Vec3 t0 = tangent(points, i);
         Vec3 t1 = tangent(points, i + 1);
         double len = p1.subtract(p0).length();
         double v1 = v + len / 0.3;
         section(c, m, n, p0, t0, p1, t1, v, v1, anchor, light);
         v = v1 - Math.floor(v1);
      }

      Vec3 end = first ? points.get(0) : points.get(points.size() - 1);
      Vec3 dir = tangent(points, first ? 0 : points.size() - 1);
      if (!first) {
         dir = dir.multiply(-1.0);
      }

      hook(c, m, n, end, dir, anchor, light);
   }

   private static Vec3 tangent(List<Vec3> points, int i) {
      Vec3 d = points.get(Math.min(points.size() - 1, i + 1)).subtract(points.get(Math.max(0, i - 1)));
      double l = d.length();
      return l < 1.0E-6 ? Vec3.X : d.multiply(1.0 / l);
   }

   private static Vec3[] frame(Vec3 t) {
      Vec3 w = t.cross(Vec3.Y);
      double l = w.length();
      w = l < 1.0E-4 ? Vec3.X : w.multiply(1.0 / l);
      return new Vec3[]{w, w.cross(t)};
   }

   private static void section(VertexConsumer c, Matrix4f m, Matrix3f n, Vec3 p0, Vec3 t0, Vec3 p1, Vec3 t1, double v0, double v1, Vec3 anchor, int light) {
      Vec3[] f0 = frame(t0);
      Vec3[] f1 = frame(t1);
      double hw = 0.0325;
      double ht = 0.007;
      if (v1 > 1.0) {
         double k = (1.0 - v0) / (v1 - v0);
         Vec3 pm = p0.add(p1.subtract(p0).multiply(k));
         Vec3 tm = t0.add(t1.subtract(t0).multiply(k));
         double l = tm.length();
         tm = l < 1.0E-6 ? t0 : tm.multiply(1.0 / l);
         section(c, m, n, p0, t0, pm, tm, v0, 1.0, anchor, light);
         section(c, m, n, pm, tm, p1, t1, 0.0, v1 - 1.0, anchor, light);
      } else {
         float a0 = (float)v0;
         float a1 = (float)v1;

         for (int side = -1; side <= 1; side += 2) {
            Vec3 o0 = f0[1].multiply(side * ht);
            Vec3 o1 = f1[1].multiply(side * ht);
            quad(
               c,
               m,
               n,
               p0.add(o0).add(f0[0].multiply(-hw)),
               p0.add(o0).add(f0[0].multiply(hw)),
               p1.add(o1).add(f1[0].multiply(hw)),
               p1.add(o1).add(f1[0].multiply(-hw)),
               f0[1].multiply(side),
               FACE[0],
               FACE[2],
               a0,
               a1,
               anchor,
               light
            );
            Vec3 e0 = f0[0].multiply(side * hw);
            Vec3 e1 = f1[0].multiply(side * hw);
            quad(
               c,
               m,
               n,
               p0.add(e0).add(f0[1].multiply(-ht)),
               p0.add(e0).add(f0[1].multiply(ht)),
               p1.add(e1).add(f1[1].multiply(ht)),
               p1.add(e1).add(f1[1].multiply(-ht)),
               f0[0].multiply(side),
               EDGE[0],
               EDGE[2],
               EDGE[1] + (EDGE[3] - EDGE[1]) * a0,
               EDGE[1] + (EDGE[3] - EDGE[1]) * a1,
               anchor,
               light
            );
         }
      }
   }

   private static void hook(VertexConsumer c, Matrix4f m, Matrix3f n, Vec3 end, Vec3 toward, Vec3 anchor, int light) {
      Vec3[] f = frame(toward);
      box(c, m, n, end.add(toward.multiply(0.045)), toward, f[0], f[1], 0.0495, 0.019799999999999998, 0.0288, anchor, light);
      box(c, m, n, end.add(toward.multiply(0.08549999999999999)).add(f[1].multiply(-0.027)), toward, f[0], f[1], 0.0144, 0.018, 0.0378, anchor, light);
   }

   private static void box(
      VertexConsumer c, Matrix4f m, Matrix3f n, Vec3 centre, Vec3 x, Vec3 y, Vec3 z, double hx, double hy, double hz, Vec3 anchor, int light
   ) {
      Vec3[] axes = new Vec3[]{x, y, z};
      double[] half = new double[]{hx, hy, hz};

      for (int axis = 0; axis < 3; axis++) {
         for (int sign = -1; sign <= 1; sign += 2) {
            Vec3 normal = axes[axis].multiply(sign);
            Vec3 o = centre.add(normal.multiply(half[axis]));
            Vec3 u = axes[(axis + 1) % 3].multiply(half[(axis + 1) % 3]);
            Vec3 w = axes[(axis + 2) % 3].multiply(half[(axis + 2) % 3]);
            if (sign < 0) {
               Vec3 swap = u;
               u = w;
               w = swap;
            }

            quad(
               c,
               m,
               n,
               o.subtract(u).subtract(w),
               o.add(u).subtract(w),
               o.add(u).add(w),
               o.subtract(u).add(w),
               normal,
               STEEL[0],
               STEEL[2],
               STEEL[1],
               STEEL[3],
               anchor,
               light
            );
         }
      }
   }

   private static void quad(
      VertexConsumer c, Matrix4f m, Matrix3f n, Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, Vec3 normal, float u0, float u1, float v0, float v1, Vec3 anchor, int light
   ) {
      vertex(c, m, n, p0, normal, u0, v0, anchor, light);
      vertex(c, m, n, p1, normal, u1, v0, anchor, light);
      vertex(c, m, n, p2, normal, u1, v1, anchor, light);
      vertex(c, m, n, p3, normal, u0, v1, anchor, light);
   }

   private static void vertex(VertexConsumer c, Matrix4f m, Matrix3f n, Vec3 p, Vec3 normal, float u, float v, Vec3 anchor, int light) {
      c.vertex(m, (float)(p.x() - anchor.x()), (float)(p.y() - anchor.y()), (float)(p.z() - anchor.z()))
         .color(255, 255, 255, 255)
         .uv(u, v)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(light)
         .normal(n, (float)normal.x(), (float)normal.y(), (float)normal.z())
         .endVertex();
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent e) {
      if (e.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null && !mc.isPaused() && mc.level.getGameTime() % 20L == 0L && !TowRopes.clientRopes().isEmpty()) {
            for (TowNetwork.Sync s : List.copyOf(TowRopes.clientRopes())) {
               if (mc.level.getEntity(s.a()) == null || mc.level.getEntity(s.b()) == null) {
                  TowRopes.forgetClient(s);
               }
            }
         }
      }
   }

   public static int count() {
      return TowRopes.clientRopes().size();
   }

   static TowNetwork.Sync any() {
      Collection<TowNetwork.Sync> all = TowRopes.clientRopes();
      return all.isEmpty() ? null : all.iterator().next();
   }

   private record SpotKey(String body, int side, int y) {
   }

   private record Square(Vector3f[] corners, int cell) {
   }
}
