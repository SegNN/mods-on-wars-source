package ivf.forge.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.blaze3d.vertex.VertexBuffer.Usage;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.InspectionNetwork;
import ivf.forge.vehicle.TrackedBallistics;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.forge.vehicle.VehicleWorld;
import ivf.forge.vehicle.WeaponPersistence;
import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveeInspectionLayout;
import ivf.humvee.HumveeSpec;
import ivf.humvee.HumveeVariant;
import ivf.humvee.HumveeVariantVisual;
import ivf.humvee.HumveeWeaponSystem;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.TrackLoop;
import ivf.physics.tracks.TrackedSpec;
import ivf.physics.tracks.TrackedStowage;
import ivf.physics.vehicle.WheelMount;
import ivf.physics.vehicle.WheeledVehicleDefinition;
import ivf.render.model.ObjModel;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.nbt.CompoundTag;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;

final class InspectionRenderer implements AutoCloseable {
   private static final Map<HumveeVariant, InspectionRenderer.Geometry> GEOMETRY = new EnumMap<>(HumveeVariant.class);
   private static final Map<ObjModel.Mesh, VertexBuffer> MESHES = new IdentityHashMap<>();
   private static VertexBuffer cube;
   private static VertexBuffer edges;
   private static VertexBuffer wheelEdges;
   private static long generation = -1L;
   private RenderTarget target;
   private VertexBuffer pathBuffer;
   private double[] energies;
   private InspectionNetwork.View ammunitionView;
   private HumveeWeaponSystem ammunitionSystem;
   private float yaw = 32.0F;
   private float pitch = 19.0F;
   private float zoom = 1.0F;
   private final Map<HumveeDamage.Part, float[]> projected = new EnumMap<>(HumveeDamage.Part.class);
   private int left;
   private int top;
   private int width;
   private int height;
   float lineScale = 1.0F;
   float fade = 1.0F;
   static long lastRenderNanos;
   static int lastMeshDraws;
   private int draws;
   private final InspectionCrew crewRenderer = new InspectionCrew();
   private long crewGeneration = -1L;
   private InspectionNetwork.View crewView;
   private Map<Integer, CompoundTag> crewData = Map.of();
   private final List<InspectionRenderer.Draw> scene = new ArrayList<>();

   private void add(VertexBuffer buffer, Matrix4f transform, Vec3 center, int color, float alpha) {
      Vector3f point = new Vector3f((float)center.x(), (float)center.y(), (float)center.z());
      transform.transformPosition(point);
      this.scene.add(new InspectionRenderer.Draw(buffer, transform, color, alpha, point.z, null, alpha == 1.0F));
   }

   private static boolean damaged(InspectionNetwork.View data, HumveeDamage.Part part) {
      return ((data.damage().broken() | data.damage().punctured()) & part.bit()) != 0 || data.damage().energy()[part.ordinal()] > 0.0;
   }

   private static void blend() {
      RenderSystem.enableBlend();
      RenderSystem.blendFuncSeparate(SourceFactor.SRC_ALPHA, DestFactor.ONE_MINUS_SRC_ALPHA, SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA);
   }

   void rotate(double x, double y) {
      this.yaw += (float)x * 0.6F;
      this.pitch = Math.max(-70.0F, Math.min(70.0F, this.pitch + (float)y * 0.6F));
   }

   void zoom(double amount) {
      this.zoom = Math.max(0.65F, Math.min(1.6F, this.zoom + (float)amount * 0.08F));
   }

   HumveeDamage.Part hovered(double x, double y) {
      HumveeDamage.Part result = null;
      double best = 324.0;

      for (Entry<HumveeDamage.Part, float[]> e : this.projected.entrySet()) {
         double dx = x - e.getValue()[0];
         double dy = y - e.getValue()[1];
         double d = dx * dx + dy * dy;
         if (d < best) {
            best = d;
            result = e.getKey();
         }
      }

      return result;
   }

   private static InspectionRenderer.Geometry geometry(HumveeVariant v) {
      ForgeModelResources resources = ForgeModelResources.get();
      if (generation != resources.generation()) {
         clearMeshes();
         generation = resources.generation();
      }

      return GEOMETRY.computeIfAbsent(
         v,
         k -> {
            try {
               ObjModel gun = null;
               if (v.armed()) {
                  String name = v.armamentModel();
                  gun = resources.model("ivf:objmodels/qmp/weapons/" + name + ".obj");
               }

               return new InspectionRenderer.Geometry(
                  HumveeVariantVisual.model(resources.model(v.model()), v),
                  resources.model("ivf:objmodels/humvee/humvee_wheel.obj"),
                  gun,
                  HumveeSpec.definition("inspection", v)
               );
            } catch (IOException var5) {
               throw new IllegalStateException("Inspection geometry", var5);
            }
         }
      );
   }

   static void clearMeshes() {
      for (VertexBuffer b : MESHES.values()) {
         b.close();
      }

      MESHES.clear();
      GEOMETRY.clear();
      if (cube != null) {
         cube.close();
      }

      if (edges != null) {
         edges.close();
      }

      if (wheelEdges != null) {
         wheelEdges.close();
      }

      wheelEdges = null;
      edges = null;
      cube = null;
   }

   private static VertexBuffer wheelOutline() {
      if (wheelEdges != null) {
         return wheelEdges;
      } else {
         BufferBuilder b = Tesselator.getInstance().getBuilder();
         b.begin(Mode.DEBUG_LINES, DefaultVertexFormat.POSITION_COLOR);

         for (double x : new double[]{-1.0, 1.0}) {
            for (int i = 0; i < 32; i += 2) {
               for (int j = 0; j < 2; j++) {
                  double angle = (i + j) * Math.PI / 16.0;
                  b.vertex(x, Math.cos(angle), Math.sin(angle)).color(255, 255, 255, 255).endVertex();
               }
            }
         }

         wheelEdges = upload(b);
         return wheelEdges;
      }
   }

   private static VertexBuffer upload(BufferBuilder b) {
      VertexBuffer buffer = new VertexBuffer(Usage.STATIC);
      buffer.bind();
      buffer.upload(b.end());
      VertexBuffer.unbind();
      return buffer;
   }

   private static VertexBuffer mesh(ObjModel.Mesh m) {
      return MESHES.computeIfAbsent(m, k -> {
         BufferBuilder b = Tesselator.getInstance().getBuilder();
         b.begin(Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);

         for (ObjModel.Vertex v : m.vertices()) {
            double light = 0.48 + 0.52 * Math.max(0.0, v.normal().dot(new Vec3(0.35, 0.8, 0.48).normalized()));
            int c = (int)(255.0 * light);
            b.vertex(v.position().x(), v.position().y(), v.position().z()).color(c, c, c, 255).endVertex();
         }

         return upload(b);
      });
   }

   private static VertexBuffer box(boolean outline) {
      if (outline && edges != null) {
         return edges;
      } else if (!outline && cube != null) {
         return cube;
      } else {
         BufferBuilder b = Tesselator.getInstance().getBuilder();
         b.begin(outline ? Mode.DEBUG_LINES : Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
         float[][] p = new float[][]{
            {-1.0F, -1.0F, -1.0F},
            {1.0F, -1.0F, -1.0F},
            {1.0F, 1.0F, -1.0F},
            {-1.0F, 1.0F, -1.0F},
            {-1.0F, -1.0F, 1.0F},
            {1.0F, -1.0F, 1.0F},
            {1.0F, 1.0F, 1.0F},
            {-1.0F, 1.0F, 1.0F}
         };
         if (outline) {
            int[][] lines = new int[][]{{0, 1}, {1, 2}, {2, 3}, {3, 0}, {4, 5}, {5, 6}, {6, 7}, {7, 4}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};

            for (int[] l : lines) {
               for (int i : l) {
                  b.vertex(p[i][0], p[i][1], p[i][2]).color(255, 255, 255, 255).endVertex();
               }
            }

            edges = upload(b);
            return edges;
         } else {
            int[][] faces = new int[][]{{0, 3, 2, 1}, {4, 5, 6, 7}, {0, 4, 7, 3}, {1, 2, 6, 5}, {3, 7, 6, 2}, {0, 1, 5, 4}};
            int[] c = new int[]{145, 220, 175, 210, 255, 125};

            for (int f = 0; f < 6; f++) {
               for (int i : faces[f]) {
                  b.vertex(p[i][0], p[i][1], p[i][2]).color(c[f], c[f], c[f], 255).endVertex();
               }
            }

            cube = upload(b);
            return cube;
         }
      }
   }

   private void draw(VertexBuffer buffer, Matrix4f transform, Matrix4f projection, int color, float alpha) {
      RenderSystem.setShaderColor((color >> 16 & 0xFF) / 255.0F, (color >> 8 & 0xFF) / 255.0F, (color & 0xFF) / 255.0F, alpha);
      buffer.bind();
      buffer.drawWithShader(transform, projection, GameRenderer.getPositionColorShader());
      this.draws++;
   }

   private static Matrix4f pose(Matrix4f view, Vec3 position, Quat q, double scale) {
      return new Matrix4f(view)
         .translate((float)position.x(), (float)position.y(), (float)position.z())
         .rotate(new Quaternionf((float)q.x(), (float)q.y(), (float)q.z(), (float)q.w()))
         .scale((float)scale);
   }

   private void volume(Matrix4f view, Matrix4f projection, Vec3 center, Vec3 half, int color, boolean outline) {
      this.draw(
         box(outline),
         new Matrix4f(view).translate((float)center.x(), (float)center.y(), (float)center.z()).scale((float)half.x(), (float)half.y(), (float)half.z()),
         projection,
         color,
         1.0F
      );
   }

   private int color(InspectionNetwork.View data, HumveeDamage.Part part, int visible) {
      if (part != null && (visible & part.bit()) != 0) {
         return (data.damage().broken() & part.bit()) != 0 ? -37024 : -1007600;
      } else {
         return -5197648;
      }
   }

   private void project(Matrix4f transform, Matrix4f projection, HumveeDamage.Part part, Vec3 point) {
      if (part != null) {
         Vector4f v = new Vector4f((float)point.x(), (float)point.y(), (float)point.z(), 1.0F);
         transform.transform(v);
         projection.transform(v);
         this.projected.put(part, new float[]{this.left + (v.x / v.w * 0.5F + 0.5F) * this.width, this.top + (1.0F - (v.y / v.w * 0.5F + 0.5F)) * this.height});
      }
   }

   void render(
      GuiGraphics g,
      int x,
      int y,
      int w,
      int h,
      InspectionNetwork.View data,
      HumveeEntity live,
      HumveeDamage.Part selected,
      List<InspectionNetwork.Impact> path,
      double age
   ) {
      long started = System.nanoTime();
      this.draws = 0;
      this.left = x;
      this.top = y;
      this.width = w;
      this.height = h;
      this.projected.clear();
      Minecraft mc = Minecraft.getInstance();
      VehicleNetwork.State state = data.state();
      HumveeVariant variant = state.variant();
      InspectionRenderer.Geometry geometry = geometry(variant);
      this.energies = data.damage().energy();
      Map<String, BodyState> poses = state.bodies();
      if (live != null && live.poseBuffer.ready(live.rig().bodies())) {
         poses = VehicleWorld.get(live.level()).rendered(live, mc.getPartialTick()).snapshot().bodies();
      }

      String prefix = "humvee/" + state.uuid();
      BodyState root = poses.get(prefix + "/chassis");
      if (root != null) {
         Quat inverse = root.rotation().conjugate();
         double gui = mc.getWindow().getGuiScale() * Math.abs(g.pose().last().pose().m00());
         int tw = Math.max(1, (int)Math.ceil(w * gui));
         int th = Math.max(1, (int)Math.ceil(h * gui));
         if (this.target == null) {
            this.target = new TextureTarget(tw, th, true, Minecraft.ON_OSX);
         } else if (this.target.width != tw || this.target.height != th) {
            this.target.resize(tw, th, Minecraft.ON_OSX);
         }

         g.flush();
         Matrix4f oldProjection = new Matrix4f(RenderSystem.getProjectionMatrix());
         VertexSorting sorting = RenderSystem.getVertexSorting();
         PoseStack modelView = RenderSystem.getModelViewStack();
         modelView.pushPose();
         modelView.setIdentity();
         RenderSystem.applyModelViewMatrix();
         float span = 2.6F / this.zoom;
         Matrix4f projection = new Matrix4f().setOrtho(-span * w / h, span * w / h, -span, span, -30.0F, 30.0F);
         Matrix4f view = new Matrix4f().rotateX((float)Math.toRadians(this.pitch)).rotateY((float)Math.toRadians(this.yaw)).translate(0.0F, -1.2F, 0.0F);
         this.scene.clear();
         int visible = 0;
         int allDirect = 0;
         int crewHits = 0;
         double replay = Math.min(1.0, Math.max(0.0, age / 1.1));
         boolean reached = false;
         if (path.isEmpty()) {
            for (HumveeDamage.Part p : HumveeDamage.Part.values()) {
               if (damaged(data, p)) {
                  visible |= p.bit();
               }
            }
         } else {
            for (int i = 0; i < path.size(); i++) {
               InspectionNetwork.Impact node = path.get(i);
               if (node.part() >= 0) {
                  allDirect |= HumveeDamage.Part.values()[node.part()].bit();
               }

               if (replay >= (double)i / Math.max(1, path.size() - 1)) {
                  if (node.outcome() >= 0) {
                     reached = true;
                  }

                  if (node.part() >= 0) {
                     visible |= HumveeDamage.Part.values()[node.part()].bit();
                  }

                  if (node.crew() >= 0) {
                     crewHits |= 1 << node.crew();
                  }
               }
            }
         }

         if (reached) {
            visible |= data.affected() & ~allDirect;
         }

         if (this.crewGeneration != generation) {
            this.crewRenderer.clear();
            this.crewGeneration = generation;
         }

         if (this.crewView != data) {
            this.crewData = data.crew();
            this.crewView = data;
         }

         try {
            this.target.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
            this.target.clear(Minecraft.ON_OSX);
            this.target.bindWrite(true);
            RenderSystem.setProjectionMatrix(projection, VertexSorting.ORTHOGRAPHIC_Z);
            RenderSystem.lineWidth(Math.max(1.0F, this.lineScale));
            HumveeDamage.Snapshot damage = data.damage();

            for (WheelMount wheel : geometry.definition().wheels()) {
               HumveeDamage.Part part = HumveeDamage.Part.named(wheel.id());
               BodyState body = poses.get(prefix + "/wheel/" + wheel.id());
               int c = this.color(data, part, visible);
               float a = part != null && (visible & part.bit()) != 0 ? 1.0F : 0.15F;
               if ((part == null || (damage.broken() & part.bit()) == 0) && body != null) {
                  Vec3 px = inverse.rotate(body.position().subtract(root.position()));
                  Quat q = inverse.multiply(body.rotation());
                  if (wheel.hub().x() < 0.0) {
                     q = q.multiply(Quat.axisAngle(Vec3.Y, Math.PI));
                  }

                  for (ObjModel.Mesh m : geometry.wheel().meshes()) {
                     if (m.name().equals("tire")) {
                        this.add(mesh(m), pose(view, px, q, 0.75), m.bounds().center(), c, a);
                     }
                  }
               } else {
                  this.add(
                     wheelOutline(),
                     new Matrix4f(view)
                        .translate((float)wheel.hub().x(), (float)wheel.hub().y(), (float)wheel.hub().z())
                        .scale((float)variant.profile().wheelWidth() / 2.0F, (float)variant.profile().wheelRadius(), (float)variant.profile().wheelRadius()),
                     Vec3.ZERO,
                     c,
                     a
                  );
               }

               this.project(view, projection, part, wheel.hub());
            }

            for (HumveeInspectionLayout.Module mx : HumveeInspectionLayout.modules(variant)) {
               Matrix4f transform = new Matrix4f(view)
                  .translate((float)mx.center().x(), (float)mx.center().y(), (float)mx.center().z())
                  .scale((float)mx.half().x(), (float)mx.half().y(), (float)mx.half().z());
               this.add(
                  mesh(InspectionComponents.module(mx.part())),
                  transform,
                  Vec3.ZERO,
                  this.color(data, mx.part(), visible),
                  (visible & mx.part().bit()) != 0 ? 1.0F : 0.24F
               );
               this.project(view, projection, mx.part(), mx.center());
            }

            if (this.ammunitionView != data) {
               this.ammunitionSystem = HumveeWeaponSystem.forVariant(variant);
               WeaponPersistence.load(this.ammunitionSystem, data.ammunition());
               this.ammunitionView = data;
            }

            HumveeWeaponSystem system = this.ammunitionSystem;
            Map<HumveeWeaponSystem.Weapon, HumveeWeaponSystem.Magazine> magazines = system.save().magazines();
            EnumMap<HumveeWeaponSystem.Weapon, Integer> used = new EnumMap<>(HumveeWeaponSystem.Weapon.class);

            for (HumveeInspectionLayout.Rack rack : HumveeInspectionLayout.racks(variant)) {
               HumveeWeaponSystem.Magazine mag = magazines.get(rack.weapon());
               int consumed = used.getOrDefault(rack.weapon(), 0);
               if (mag != null && mag.reserve() > consumed) {
                  Vec3 center = rack.center();
                  Vec3 half = rack.half();
                  this.add(
                     mesh(InspectionComponents.ammunition(rack.weapon() == HumveeWeaponSystem.Weapon.TOW)),
                     new Matrix4f(view)
                        .translate((float)center.x(), (float)center.y(), (float)center.z())
                        .scale((float)half.x(), (float)half.y(), (float)half.z()),
                     Vec3.ZERO,
                     -5197648,
                     0.18F
                  );
               }

               used.put(rack.weapon(), consumed + rack.capacity());
            }

            for (Entry<Integer, CompoundTag> entry : this.crewData.entrySet()) {
               int seat = entry.getKey();
               Vec3 anchor = variant.seats().get(seat).add(variant.riderOffset(seat));
               Matrix4f transform = new Matrix4f(view).translate((float)anchor.x(), (float)anchor.y(), (float)anchor.z());
               Vector3f depth = new Vector3f(0.0F, 0.9F, 0.0F);
               transform.transformPosition(depth);
               boolean hit = (crewHits & 1 << seat) != 0;
               this.scene.add(new InspectionRenderer.Draw(null, transform, 0, hit ? 1.0F : 0.28F, depth.z, entry.getValue(), hit));
            }

            if (geometry.gun() != null) {
               float aimYaw = live == null ? system.snapshot().yaw() : WeaponAimClient.sample(live).yaw();
               float aimElevation = live == null ? system.snapshot().elevation() : WeaponAimClient.sample(live).elevation();
               HumveeWeaponSystem.Spec spec = system.spec(system.installed());
               Quat yawQ = Quat.axisAngle(Vec3.Y, Math.toRadians(aimYaw));

               for (ObjModel.Mesh mx : geometry.gun().meshes()) {
                  if (!mx.name().startsWith("#") || mx.name().equals("#ammo")) {
                     boolean pitchMesh = variant.armamentPitched(mx.name());
                     HumveeDamage.Part part = pitchMesh ? HumveeDamage.Part.GUN : HumveeDamage.Part.TURRET;
                     if ((damage.broken() & part.bit()) == 0 && (!mx.name().equals("#ammo") || system.snapshot().installedAmmo() != 0)) {
                        Quat q = pitchMesh ? HumveeWeaponSystem.aimRotation(aimYaw, aimElevation) : yawQ;
                        Vec3 offset = pitchMesh ? variant.weaponMount().add(yawQ.rotate(spec.pivot())).subtract(q.rotate(spec.pivot())) : variant.weaponMount();
                        this.add(
                           mesh(mx),
                           pose(view, offset, q, 1.0),
                           mx.bounds().center(),
                           this.color(data, part, visible),
                           (visible & part.bit()) != 0 ? 1.0F : 0.17F
                        );
                     }
                  }
               }

               for (HumveeDamage.Part px : List.of(HumveeDamage.Part.GUN, HumveeDamage.Part.TURRET)) {
                  Vec3 a = HumveeInspectionLayout.anchor(variant, px);
                  this.project(view, projection, px, a);
                  if ((damage.broken() & px.bit()) != 0) {
                     this.add(
                        box(true),
                        new Matrix4f(view).translate((float)a.x(), (float)a.y(), (float)a.z()).scale(0.25F, 0.18F, 0.28F),
                        Vec3.ZERO,
                        this.color(data, px, visible),
                        (visible & px.bit()) != 0 ? 1.0F : 0.17F
                     );
                  }
               }
            }

            for (ObjModel.Mesh mxx : geometry.body().meshes()) {
               if (!mxx.name().startsWith("#")
                  && !mxx.name().startsWith("kit:")
                  && (!variant.custom() || !mxx.name().startsWith("wheel_") || HumveeClient.panel(variant, mxx.name()))) {
                  HumveeDamage.Part part = HumveeDamage.Part.named(mxx.name());
                  HumveeSpec.Panel panel = variant.panels().stream().filter(pxx -> pxx.mesh().equals(mxx.name())).findFirst().orElse(null);
                  Vec3 offset = Vec3.ZERO;
                  Quat q = Quat.IDENTITY;
                  if (panel != null && part != null) {
                     this.project(view, projection, part, panel.pivot());
                     if ((damage.broken() & part.bit()) != 0) {
                        ObjModel.Bounds bound = mxx.bounds();
                        Vec3 center = bound.center().multiply(1.0);
                        Vec3 half = bound.size().multiply(0.5);
                        this.add(
                           box(true),
                           new Matrix4f(view)
                              .translate((float)center.x(), (float)center.y(), (float)center.z())
                              .scale((float)half.x(), (float)half.y(), (float)half.z()),
                           Vec3.ZERO,
                           this.color(data, part, visible),
                           (visible & part.bit()) != 0 ? 1.0F : 0.1F
                        );
                        continue;
                     }

                     BodyState body = poses.get(prefix + "/panel/" + panel.mesh());
                     if (body != null) {
                        q = inverse.multiply(body.rotation());
                        offset = inverse.rotate(body.position().subtract(root.position())).subtract(q.rotate(panel.pivot()));
                     }
                  }

                  int c = part == null ? -6250336 : this.color(data, part, visible);
                  float a = part != null && (visible & part.bit()) != 0 ? 1.0F : 0.065F;
                  this.add(mesh(mxx), pose(view, offset, q, 1.0), mxx.bounds().center(), c, a);
               }
            }

            this.scene.sort(Comparator.<InspectionRenderer.Draw>comparingInt(dx -> dx.hit() ? 0 : 1).thenComparingDouble(InspectionRenderer.Draw::depth));

            for (InspectionRenderer.Draw d : this.scene) {
               if (d.crew() != null) {
                  this.crewRenderer.draw(d.crew(), d.transform(), projection, this.target, d.alpha(), d.hit());
               } else {
                  RenderSystem.enableDepthTest();
                  RenderSystem.depthMask(d.hit());
                  blend();
                  RenderSystem.enableCull();
                  this.draw(d.buffer(), d.transform(), projection, d.color(), d.alpha());
               }
            }

            RenderSystem.disableCull();
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            blend();
            if (selected != null) {
               Vec3 anchor = HumveeInspectionLayout.anchor(variant, selected);
               if (anchor != null) {
                  this.volume(view, projection, anchor, new Vec3(0.11, 0.11, 0.11), -1776412, true);
               }
            }

            if (!path.isEmpty()) {
               this.trajectory(view, projection, path, replay, age);
            }
         } finally {
            RenderSystem.lineWidth(1.0F);
            VertexBuffer.unbind();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            RenderSystem.depthMask(true);
            RenderSystem.disableBlend();
            RenderSystem.enableCull();
            mc.getMainRenderTarget().bindWrite(true);
            modelView.popPose();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(oldProjection, sorting);
            RenderSystem.enableDepthTest();
         }

         RenderSystem.enableBlend();
         RenderSystem.blendFunc(SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA);
         RenderSystem.setShader(GameRenderer::getPositionTexShader);
         RenderSystem.setShaderTexture(0, this.target.getColorTextureId());
         BufferBuilder b = Tesselator.getInstance().getBuilder();
         b.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
         Matrix4f var62 = g.pose().last().pose();
         b.vertex(var62, x, y + h, 0.0F).uv(0.0F, 0.0F).endVertex();
         b.vertex(var62, x + w, y + h, 0.0F).uv(1.0F, 0.0F).endVertex();
         b.vertex(var62, x + w, y, 0.0F).uv(1.0F, 1.0F).endVertex();
         b.vertex(var62, x, y, 0.0F).uv(0.0F, 1.0F).endVertex();
         RenderSystem.setShaderColor(this.fade, this.fade, this.fade, this.fade);
         BufferUploader.drawWithShader(b.end());
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         RenderSystem.defaultBlendFunc();
         RenderSystem.disableBlend();
         lastRenderNanos = System.nanoTime() - started;
         lastMeshDraws = this.draws;
      }
   }

   void renderTracked(GuiGraphics g, int x, int y, int w, int h, InspectionNetwork.TrackedReplay data, double age) {
      TrackedSpec spec = TrackedSpec.byEntityId(data.model()).orElse(null);
      if (spec != null) {
         long started = System.nanoTime();
         this.draws = 0;
         this.left = x;
         this.top = y;
         this.width = w;
         this.height = h;
         this.projected.clear();
         Minecraft mc = Minecraft.getInstance();
         ForgeModelResources resources = ForgeModelResources.get();
         if (generation != resources.generation()) {
            clearMeshes();
            generation = resources.generation();
         }

         ObjModel body;
         ObjModel turret;
         try {
            body = resources.model(spec.model().body());
            turret = resources.model(spec.model().turret());
         } catch (IOException var56) {
            return;
         }

         double gui = mc.getWindow().getGuiScale() * Math.abs(g.pose().last().pose().m00());
         int tw = Math.max(1, (int)Math.ceil(w * gui));
         int th = Math.max(1, (int)Math.ceil(h * gui));
         if (this.target == null) {
            this.target = new TextureTarget(tw, th, true, Minecraft.ON_OSX);
         } else if (this.target.width != tw || this.target.height != th) {
            this.target.resize(tw, th, Minecraft.ON_OSX);
         }

         g.flush();
         Matrix4f oldProjection = new Matrix4f(RenderSystem.getProjectionMatrix());
         VertexSorting sorting = RenderSystem.getVertexSorting();
         PoseStack modelView = RenderSystem.getModelViewStack();
         modelView.pushPose();
         modelView.setIdentity();
         RenderSystem.applyModelViewMatrix();
         double front = 4.0;
         double rear = -4.0;

         for (TrackLoop.Roller r : spec.gear().rollers()) {
            front = Math.max(front, r.center().z() + r.radius());
            rear = Math.min(rear, r.center().z() - r.radius());
         }

         float span = (float)Math.max(2.6, (front - rear) * 0.36) / this.zoom;
         Matrix4f projection = new Matrix4f().setOrtho(-span * w / h, span * w / h, -span, span, -60.0F, 60.0F);
         Matrix4f view = new Matrix4f()
            .rotateX((float)Math.toRadians(this.pitch))
            .rotateY((float)Math.toRadians(this.yaw))
            .translate(0.0F, -1.4F, (float)(-(front + rear)) / 2.0F);
         this.scene.clear();
         double replay = Math.min(1.0, Math.max(0.0, age / 1.1));
         int visible = 0;
         int crewHits = 0;
         List<InspectionNetwork.Impact> path = data.path();
         boolean reached = false;

         for (int i = 0; i < path.size(); i++) {
            InspectionNetwork.Impact node = path.get(i);
            if (replay >= (double)i / Math.max(1, path.size() - 1)) {
               if (node.outcome() >= 0) {
                  reached = true;
               }

               if (node.part() >= 0) {
                  visible |= 1 << node.part();
               }

               if (node.crew() >= 0 && node.crew() < 31) {
                  crewHits |= 1 << node.crew();
               }
            }
         }

         if (reached) {
            for (TrackedBallistics.Module m : TrackedBallistics.Module.values()) {
               if ((data.affected() & TrackedBallistics.bit(m)) != 0) {
                  visible |= 1 << m.ordinal();
               }
            }
         }

         Vec3 ring = spec.turret().ring();
         Quat yawQ = Quat.axisAngle(Vec3.Y, Math.toRadians(data.turretYaw()));

         try {
            this.target.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
            this.target.clear(Minecraft.ON_OSX);
            this.target.bindWrite(true);
            RenderSystem.setProjectionMatrix(projection, VertexSorting.ORTHOGRAPHIC_Z);
            RenderSystem.lineWidth(Math.max(1.0F, this.lineScale));
            ArrayList<Object[]> modules = new ArrayList<>();
            modules.add(new Object[]{TrackedBallistics.Module.ENGINE, spec.engine(), spec.engineHalf(), InspectionComponents.module(HumveeDamage.Part.ENGINE)});

            for (TrackedStowage.Box box : TrackedStowage.ammunition(spec)) {
               Vec3 c = box.turret() ? ring.add(yawQ.rotate(box.center())) : box.center();
               modules.add(new Object[]{TrackedBallistics.Module.AMMO, c, box.half(), InspectionComponents.module(HumveeDamage.Part.AMMO)});
            }

            double wheelY = spec.gear().rollers().stream().mapToDouble(r -> r.center().y()).average().orElse(0.5);

            for (int side = 0; side < 2; side++) {
               TrackedBallistics.Module module = side == 0 ? TrackedBallistics.Module.LEFT_TRACK : TrackedBallistics.Module.RIGHT_TRACK;
               double sx = (side == 0 ? 1 : -1) * spec.gear().trackX();
               modules.add(
                  new Object[]{module, new Vec3(sx, wheelY, (front + rear) / 2.0), new Vec3(spec.gear().shoeHalfWidth(), 0.32, (front - rear) / 2.0), null}
               );
            }

            for (Object[] mx : modules) {
               TrackedBallistics.Module module = (TrackedBallistics.Module)mx[0];
               Vec3 c = (Vec3)mx[1];
               Vec3 half = (Vec3)mx[2];
               boolean shown = (visible & 1 << module.ordinal()) != 0;
               int colour = !shown ? -5197648 : ((data.damage() & TrackedBallistics.bit(module)) != 0 ? -37024 : -1007600);
               Matrix4f transform = new Matrix4f(view)
                  .translate((float)c.x(), (float)c.y(), (float)c.z())
                  .scale((float)half.x(), (float)half.y(), (float)half.z());
               if (mx[3] instanceof ObjModel.Mesh mesh) {
                  this.add(mesh(mesh), transform, Vec3.ZERO, colour, shown ? 1.0F : 0.24F);
               } else {
                  this.add(box(true), transform, Vec3.ZERO, colour, shown ? 1.0F : 0.3F);
               }
            }

            for (int s = 0; s < spec.seats().size() && s < 31; s++) {
               if ((data.seats() & 1 << s) != 0) {
                  TrackedSpec.Seat seat = spec.seats().get(s);
                  Vec3 at = seat.turret() ? ring.add(yawQ.rotate(seat.position().subtract(ring))) : seat.position();
                  boolean hit = (crewHits & 1 << s) != 0;
                  this.add(
                     box(false),
                     new Matrix4f(view).translate((float)at.x(), (float)(at.y() + 0.25), (float)at.z()).scale(0.22F, 0.45F, 0.2F),
                     Vec3.ZERO,
                     hit ? -37024 : -7697782,
                     hit ? 1.0F : 0.28F
                  );
               }
            }

            Vec3 shift = spec.model().bodyOffset();
            int hullColour = (visible & 1 << TrackedBallistics.Module.STRUCTURE.ordinal()) != 0 ? -2565928 : -6250336;

            for (ObjModel.Mesh mxx : body.meshes()) {
               if (!spec.model().hides(mxx.name())) {
                  this.add(mesh(mxx), pose(view, shift, Quat.IDENTITY, 1.0), mxx.bounds().center(), hullColour, 0.065F);
               }
            }

            Quat pitchQ = Quat.axisAngle(Vec3.X, Math.toRadians(-data.gunPitch()));
            Vec3 pivot = spec.turret().pivot();
            HashSet<String> guns = new HashSet<>();

            for (String n : (spec.turret().barrelMesh() + "|" + spec.turret().cradleMesh()).split("\\|")) {
               guns.add(n);
            }

            boolean turretShown = (visible & (1 << TrackedBallistics.Module.TURRET.ordinal() | 1 << TrackedBallistics.Module.GUN.ordinal())) != 0;
            int turretColour = !turretShown
               ? -6250336
               : (
                  (data.damage() & (TrackedBallistics.bit(TrackedBallistics.Module.TURRET) | TrackedBallistics.bit(TrackedBallistics.Module.GUN))) != 0
                     ? -37024
                     : -1007600
               );

            for (ObjModel.Mesh mxxx : turret.meshes()) {
               if (!spec.model().hides(mxxx.name())) {
                  boolean gun = guns.contains(mxxx.name());
                  Vec3 local = gun ? pivot.subtract(pitchQ.rotate(pivot)) : Vec3.ZERO;
                  Quat q = gun ? yawQ.multiply(pitchQ) : yawQ;
                  this.add(mesh(mxxx), pose(view, ring.add(yawQ.rotate(local)), q, 1.0), mxxx.bounds().center(), turretColour, turretShown ? 0.3F : 0.065F);
               }
            }

            this.scene.sort(Comparator.<InspectionRenderer.Draw>comparingInt(dx -> dx.hit() ? 0 : 1).thenComparingDouble(InspectionRenderer.Draw::depth));

            for (InspectionRenderer.Draw d : this.scene) {
               RenderSystem.enableDepthTest();
               RenderSystem.depthMask(d.hit());
               blend();
               RenderSystem.enableCull();
               this.draw(d.buffer(), d.transform(), projection, d.color(), d.alpha());
            }

            RenderSystem.disableCull();
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            blend();
            if (!path.isEmpty()) {
               this.trajectory(view, projection, path, replay, age);
            }
         } finally {
            RenderSystem.lineWidth(1.0F);
            VertexBuffer.unbind();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            RenderSystem.depthMask(true);
            RenderSystem.disableBlend();
            RenderSystem.enableCull();
            mc.getMainRenderTarget().bindWrite(true);
            modelView.popPose();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(oldProjection, sorting);
            RenderSystem.enableDepthTest();
         }

         RenderSystem.enableBlend();
         RenderSystem.blendFunc(SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA);
         RenderSystem.setShader(GameRenderer::getPositionTexShader);
         RenderSystem.setShaderTexture(0, this.target.getColorTextureId());
         BufferBuilder b = Tesselator.getInstance().getBuilder();
         b.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
         Matrix4f var68 = g.pose().last().pose();
         b.vertex(var68, x, y + h, 0.0F).uv(0.0F, 0.0F).endVertex();
         b.vertex(var68, x + w, y + h, 0.0F).uv(1.0F, 0.0F).endVertex();
         b.vertex(var68, x + w, y, 0.0F).uv(1.0F, 1.0F).endVertex();
         b.vertex(var68, x, y, 0.0F).uv(0.0F, 1.0F).endVertex();
         RenderSystem.setShaderColor(this.fade, this.fade, this.fade, this.fade);
         BufferUploader.drawWithShader(b.end());
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         RenderSystem.defaultBlendFunc();
         RenderSystem.disableBlend();
         lastRenderNanos = System.nanoTime() - started;
         lastMeshDraws = this.draws;
      }
   }

   private void trajectory(Matrix4f view, Matrix4f projection, List<InspectionNetwork.Impact> points, double progress, double age) {
      BufferBuilder b = Tesselator.getInstance().getBuilder();
      b.begin(Mode.DEBUG_LINES, DefaultVertexFormat.POSITION_COLOR);
      double cursor = progress * Math.max(1, points.size() - 1);
      Vec3 tip = points.get(0).point();

      for (int i = 1; i < points.size() && !(cursor < i - 1); i++) {
         Vec3 a = points.get(i - 1).point();
         Vec3 end = points.get(i).point();
         Vec3 z = a.lerp(end, Math.min(1.0, cursor - i + 1.0));
         tip = z;

         for (Vec3 q : List.of(a, z)) {
            b.vertex(q.x(), q.y(), q.z()).color(240, 160, 16, 255).endVertex();
         }
      }

      if (this.pathBuffer == null) {
         this.pathBuffer = new VertexBuffer(Usage.DYNAMIC);
      }

      this.pathBuffer.bind();
      this.pathBuffer.upload(b.end());
      this.draw(this.pathBuffer, view, projection, -1007600, 1.0F);
      this.volume(view, projection, tip, new Vec3(0.035, 0.035, 0.035), -1776412, false);

      for (int i = 0; i < points.size(); i++) {
         if (points.get(i).outcome() >= 0 && cursor >= i && age < 2.5) {
            InspectionNetwork.Impact node = points.get(i);
            int c = node.outcome() == 2 ? -1776412 : (node.outcome() == 0 ? -37024 : -1007600);
            this.volume(view, projection, node.point(), new Vec3(0.06, 0.06, 0.06), c, true);
         }
      }
   }

   @Override
   public void close() {
      if (this.target != null) {
         this.target.destroyBuffers();
         this.target = null;
      }

      if (this.pathBuffer != null) {
         this.pathBuffer.close();
         this.pathBuffer = null;
      }

      this.ammunitionView = null;
      this.ammunitionSystem = null;
      this.crewView = null;
      this.crewData = Map.of();
      this.crewRenderer.clear();
      this.scene.clear();
      this.projected.clear();
   }

   private record Draw(VertexBuffer buffer, Matrix4f transform, int color, float alpha, float depth, CompoundTag crew, boolean hit) {
   }

   private record Geometry(ObjModel body, ObjModel wheel, ObjModel gun, WheeledVehicleDefinition definition) {
   }
}
