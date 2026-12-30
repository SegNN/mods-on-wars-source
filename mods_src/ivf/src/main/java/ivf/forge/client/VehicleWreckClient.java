package ivf.forge.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.blaze3d.platform.NativeImage.Format;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import ivf.forge.aircraft.ah1z.client.Ah1zThermal;
import ivf.forge.client.marking.MarkingRenderer;
import ivf.forge.client.particle.VehicleParticleClient;
import ivf.forge.client.track.FallenTracks;
import ivf.forge.wreck.VehicleWreckEntity;
import ivf.forge.wreck.VehicleWrecks;
import ivf.humvee.GlassVisual;
import ivf.humvee.GradPackage;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeSpec;
import ivf.humvee.HumveeVariant;
import ivf.humvee.HumveeVariantVisual;
import ivf.humvee.HumveeWeaponSystem;
import ivf.humvee.VehicleKit;
import ivf.humvee.VehiclePaints;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.QmpTread;
import ivf.physics.tracks.TosPackage;
import ivf.physics.tracks.TrackedSpec;
import ivf.physics.world.WorldSnapshot;
import ivf.render.model.ObjModel;
import ivf.render.scene.RenderAssembly;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT},
   bus = Bus.MOD
)
public final class VehicleWreckClient {
   private static final Logger LOG = LoggerFactory.getLogger("ivf-wrecks");
   static final long FIRE_TICKS = 400L;
   static final long DARK_TICKS = 1800L;
   static final long SMOKE_TICKS = 3600L;
   static final double SMOKE_RANGE = 128.0;
   private static final double SHADOW_RANGE = 80.0;
   private static final Set<String> BARREL_KIT_MESHES = Set.of("#Mstvol", "#stvolzagl", "#foliage_barrel", "#mangal_barrel");
   private static final ResourceLocation MARKS = new ResourceLocation("ivf", "textures/effect/hit_marks.png");
   private static final Map<VehicleWreckEntity, VehicleWreckClient.Built> BUILT = new WeakHashMap<>();
   private static final Map<VehicleWreckEntity, Long> FAILED = new WeakHashMap<>();
   private static final Map<HumveeVariant, ObjModel> BODY_MODELS = new EnumMap<>(HumveeVariant.class);
   private static long bodyGeneration = Long.MIN_VALUE;
   private static final double FLIGHT_TICKS = 36.0;
   private static final double FLIGHT_HEIGHT = 4.0;

   private VehicleWreckClient() {
   }

   @SubscribeEvent
   public static void renderers(RegisterRenderers e) {
      e.registerEntityRenderer((EntityType)VehicleWrecks.WRECK.get(), VehicleWreckClient.Renderer::new);
      VehicleWrecks.clientTick = VehicleWreckClient::tick;
   }

   private static RenderAssembly.Frame flight(VehicleWreckEntity w, VehicleWreckClient.Built built, float partial) {
      double s = ((float)(w.level().getGameTime() - w.born()) + partial) / 36.0;
      if (!(s < 0.0) && !(s >= 1.0) && w.turretTossed()) {
         WorldSnapshot all = built.frame().snapshot();
         BodyState from = all.bodies().get("w/tossed");
         BodyState rest = all.bodies().get("w/turret");
         if (from != null && rest != null) {
            Vec3 axis = rest.position().subtract(from.position()).cross(Vec3.Y);
            axis = axis.lengthSquared() < 1.0E-6 ? Vec3.X : axis.normalized();
            Vec3 at = from.position().lerp(rest.position(), s).add(Vec3.Y.multiply(16.0 * s * (1.0 - s)));
            Quat turn = Quat.axisAngle(axis, (-Math.PI * 2) * s).multiply(from.rotation().slerp(rest.rotation(), s));
            LinkedHashMap<String, BodyState> states = new LinkedHashMap<>(all.bodies());
            Quat inverse = rest.rotation().conjugate();

            for (String key : List.of("turret", "gun", "barrel")) {
               String id = "w/" + key;
               BodyState part = all.bodies().get(id);
               if (part != null) {
                  Vec3 place = at.add(turn.rotate(inverse.rotate(part.position().subtract(rest.position()))));
                  states.put(id, new BodyState(place, turn.multiply(inverse.multiply(part.rotation())), place, Vec3.ZERO, Vec3.ZERO, false));
               }
            }

            return new RenderAssembly.Frame(new WorldSnapshot(w.getUUID(), 0L, 0L, 0.0, states), built.frame().liveBodies());
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   private static VehicleWreckClient.Built built(VehicleWreckEntity w) {
      ForgeModelResources resources = ForgeModelResources.get();
      long generation = resources.generation();
      if (VehicleWreckClient.Burnt.generation != generation) {
         VehicleWreckClient.Burnt.clear();
         VehicleWreckClient.Burnt.generation = generation;
      }

      VehicleWreckClient.Built b = BUILT.get(w);
      if (b != null && b.generation() == generation && b.burnt() == VehicleWreckClient.Burnt.version) {
         return b;
      } else {
         Long failed = FAILED.get(w);
         if (failed != null && failed == generation) {
            return null;
         } else {
            try {
               VehicleWreckClient.Bodies bodies = new VehicleWreckClient.Bodies(w);
               ArrayList<RenderAssembly.Binding> bindings = new ArrayList<>();
               if (w.tracked()) {
                  tracked(w, bodies, bindings, resources);
               } else {
                  wheeled(w, bodies, bindings, resources);
               }

               if (bindings.isEmpty()) {
                  throw new IllegalStateException("nothing to draw");
               } else {
                  RenderAssembly.Frame frame = bodies.frame();
                  RenderAssembly assembly = new RenderAssembly(bindings);
                  b = new VehicleWreckClient.Built(
                     generation, VehicleWreckClient.Burnt.version, assembly, frame, List.copyOf(assembly.drawsForRendering(frame, Vec3.ZERO))
                  );
                  BUILT.put(w, b);
                  FAILED.remove(w);
                  return b;
               }
            } catch (RuntimeException | IOException var10) {
               FAILED.put(w, generation);
               LOG.warn("IVF cannot draw the wreck {} of {}: {}", new Object[]{w.getUUID(), w.model(), var10.toString()});
               return null;
            }
         }
      }
   }

   private static RenderAssembly.Material material(String texture) {
      return new RenderAssembly.Material(VehicleWreckClient.Burnt.of(texture), RenderAssembly.Pass.CUTOUT, false, false);
   }

   private static void wheeled(VehicleWreckEntity w, VehicleWreckClient.Bodies bodies, List<RenderAssembly.Binding> bindings, ForgeModelResources resources) throws IOException {
      HumveeVariant variant = w.variant();
      if (variant == null) {
         throw new IllegalStateException("no variant");
      } else {
         HumveeLivery livery = w.livery();
         BodyHandle chassis = bodies.handle("chassis");
         if (chassis == null) {
            throw new IllegalStateException("no chassis");
         } else {
            if (bodyGeneration != resources.generation()) {
               BODY_MODELS.clear();
               bodyGeneration = resources.generation();
            }

            ObjModel body = BODY_MODELS.get(variant);
            if (body == null) {
               body = HumveeVariantVisual.model(resources.model(variant.model()), variant);
               BODY_MODELS.put(variant, body);
            }

            RenderAssembly.Material material = material(variant.texture(livery));
            String paintWheel = VehiclePaints.paint(variant.family(), livery).map(VehiclePaints.Paint::wheelTexture).orElse(null);
            RenderAssembly.Material wheelMaterial = paintWheel == null ? material : material(paintWheel);
            LinkedHashMap<String, BodyHandle> wheels = new LinkedHashMap<>();

            for (VehicleWreckEntity.Part p : w.parts()) {
               if (p.key().startsWith("wheel/")) {
                  wheels.put(p.key().substring(6), bodies.handle(p.key()));
               }
            }

            if (variant.bike()) {
               bike(w, bodies, body, material, wheels, bindings);
            } else {
               for (ObjModel.Mesh mesh : body.meshes()) {
                  String name = mesh.name();
                  if (name.startsWith("kit:")) {
                     String on = VehicleKit.batchDoor(name);
                     if (!on.isEmpty()) {
                        BodyHandle door = bodies.handle("panel/" + on);
                        Optional<HumveeSpec.Panel> at = variant.panels().stream().filter(px -> px.mesh().equals(on)).findFirst();
                        if (door != null && at.isPresent() && VehicleKit.ofBatch(name).map(k -> (w.kitMask() & k.bit()) != 0).orElse(false)) {
                           bindings.add(new RenderAssembly.Binding(body, mesh.id(), door, at.get().pivot().multiply(-1.0), Quat.IDENTITY, 1.0, material));
                        }
                     } else if (VehicleKit.ofBatch(name).map(k -> (w.kitMask() & k.bit()) != 0).orElse(false)) {
                        bindings.add(new RenderAssembly.Binding(body, mesh.id(), chassis, Vec3.ZERO, Quat.IDENTITY, 1.0, material));
                     }
                  } else if (!name.startsWith("#") && GlassVisual.pane(name) < 0) {
                     if (variant.custom() && name.startsWith("wheel_") && !HumveeClient.panel(variant, name)) {
                        for (Entry<String, BodyHandle> e : wheels.entrySet()) {
                           if (("wheel_" + e.getKey().replace('-', '_')).equals(name)) {
                              bindings.add(new RenderAssembly.Binding(body, mesh.id(), e.getValue(), Vec3.ZERO, Quat.IDENTITY, 1.0, wheelMaterial));
                           }
                        }
                     } else {
                        Optional<HumveeSpec.Panel> panel = variant.panels().stream().filter(px -> px.mesh().equals(name)).findFirst();
                        if (panel.isPresent()) {
                           BodyHandle door = bodies.handle("panel/" + name);
                           if (door != null) {
                              bindings.add(new RenderAssembly.Binding(body, mesh.id(), door, panel.get().pivot().multiply(-1.0), Quat.IDENTITY, 1.0, material));
                           }
                        } else {
                           bindings.add(new RenderAssembly.Binding(body, mesh.id(), chassis, Vec3.ZERO, Quat.IDENTITY, 1.0, material));
                        }
                     }
                  }
               }

               String wheelName = variant.wheelModel();
               ObjModel wheel = wheelName == null ? null : resources.model(wheelName);
               if (wheel != null) {
                  for (Entry<String, BodyHandle> ex : wheels.entrySet()) {
                     Vec3 at = bodies.at("wheel/" + ex.getKey());
                     Vec3 inChassis = at == null
                        ? Vec3.ZERO
                        : w.rootRotation().conjugate().rotate(at.subtract(new Vec3(w.getX(), w.getY(), w.getZ())));

                     for (ObjModel.Mesh meshx : wheel.meshes()) {
                        if (meshx.name().equals(variant.wheelMesh(ex.getKey()))) {
                           bindings.add(
                              new RenderAssembly.Binding(
                                 wheel,
                                 meshx.id(),
                                 ex.getValue(),
                                 Vec3.ZERO,
                                 inChassis.x() < 0.0 ? Quat.axisAngle(Vec3.Y, Math.PI) : Quat.IDENTITY,
                                 variant.wheelScale(),
                                 wheelMaterial
                              )
                           );
                        }
                     }
                  }
               }

               String extraName = variant.extraModel();
               if (extraName != null) {
                  ObjModel extra = resources.model(extraName);
                  RenderAssembly.Material extraMaterial = material(variant.extraTexture());

                  for (ObjModel.Mesh meshxx : extra.meshes()) {
                     if (!meshxx.name().startsWith("#")) {
                        bindings.add(new RenderAssembly.Binding(extra, meshxx.id(), chassis, Vec3.ZERO, Quat.IDENTITY, 1.0, extraMaterial));
                     }
                  }
               }

               if (variant.armed() && w.weapon() != null) {
                  ObjModel model = resources.model("ivf:objmodels/qmp/weapons/" + variant.armamentModel() + ".obj");
                  RenderAssembly.Material gunMaterial = material(variant.weaponTexture(livery));
                  HumveeWeaponSystem.Spec gun = HumveeWeaponSystem.forVariant(variant).spec(w.weapon());
                  Vec3 mount = variant.weaponMount();
                  Quat yaw = Quat.axisAngle(Vec3.Y, Math.toRadians(w.weaponYaw()));
                  Quat pitched = HumveeWeaponSystem.aimRotation(w.weaponYaw(), gun.minElevation());

                  for (ObjModel.Mesh meshxxx : model.meshes()) {
                     if (!meshxxx.name().startsWith("#") && GradPackage.tube(meshxxx.name()) <= 0) {
                        boolean pitch = variant.armamentPitched(meshxxx.name());
                        if ((w.damage() & (pitch ? 1 : 2)) != 0) {
                           BodyHandle loose = bodies.handle(pitch ? "loose/gun" : "loose/turret");
                           if (loose != null) {
                              bindings.add(new RenderAssembly.Binding(model, meshxxx.id(), loose, Vec3.ZERO, Quat.IDENTITY, 1.0, gunMaterial));
                           }
                        } else {
                           Vec3 offset = pitch ? mount.add(yaw.rotate(gun.pivot())).subtract(pitched.rotate(gun.pivot())) : mount;
                           bindings.add(new RenderAssembly.Binding(model, meshxxx.id(), chassis, offset, pitch ? pitched : yaw, 1.0, gunMaterial));
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static void bike(
      VehicleWreckEntity w,
      VehicleWreckClient.Bodies bodies,
      ObjModel body,
      RenderAssembly.Material material,
      Map<String, BodyHandle> wheels,
      List<RenderAssembly.Binding> bindings
   ) {
      BodyHandle chassis = bodies.handle("chassis");
      BodyHandle front = null;
      BodyHandle rear = null;
      Quat inverse = w.rootRotation().conjugate();
      Vec3 root = new Vec3(w.getX(), w.getY(), w.getZ());

      for (Entry<String, BodyHandle> e : wheels.entrySet()) {
         Vec3 at = bodies.at("wheel/" + e.getKey());
         if (at != null) {
            if (inverse.rotate(at.subtract(root)).z() > 0.0) {
               front = e.getValue();
            } else {
               rear = e.getValue();
            }
         }
      }

      for (ObjModel.Mesh mesh : body.meshes()) {
         String name = mesh.name();
         if (!name.startsWith("#")) {
            switch (name) {
               case "wheel_left_front":
                  if (front != null) {
                     bindings.add(new RenderAssembly.Binding(body, mesh.id(), front, Vec3.ZERO, Quat.IDENTITY, 1.0, material));
                  }
                  break;
               case "wheel_left_rear":
                  if (rear != null) {
                     bindings.add(new RenderAssembly.Binding(body, mesh.id(), rear, Vec3.ZERO, Quat.IDENTITY, 1.0, material));
                  }
                  break;
               case "stand":
                  BodyHandle stand = bodies.handle("panel/stand");
                  Optional<HumveeSpec.Panel> spec = w.variant().panels().stream().filter(p -> p.mesh().equals("stand")).findFirst();
                  if (stand != null && spec.isPresent()) {
                     bindings.add(new RenderAssembly.Binding(body, mesh.id(), stand, spec.get().pivot().multiply(-1.0), Quat.IDENTITY, 1.0, material));
                  }
                  break;
               default:
                  bindings.add(new RenderAssembly.Binding(body, mesh.id(), chassis, Vec3.ZERO, Quat.IDENTITY, 1.0, material));
            }
         }
      }
   }

   private static void tracked(VehicleWreckEntity w, VehicleWreckClient.Bodies bodies, List<RenderAssembly.Binding> bindings, ForgeModelResources resources) throws IOException {
      TrackedSpec spec = w.spec();
      if (spec == null) {
         throw new IllegalStateException("no tracked model");
      } else {
         TrackedSpec.Model model = spec.model();
         TrackedSpec.Turret turretSpec = spec.turret();
         BodyHandle hull = bodies.handle("hull");
         BodyHandle turretBody = bodies.handle("turret");
         BodyHandle gunBody = bodies.handle("gun");
         BodyHandle barrelBody = bodies.handle("barrel");
         if (hull != null && turretBody != null && gunBody != null && barrelBody != null) {
            ObjModel body = resources.model(model.body());
            ObjModel turret = resources.model(model.turret());
            ObjModel qmpLink = resources.model(model.link());
            VehiclePaints.Paint paint = VehiclePaints.paint(spec.paintFamily(), w.livery()).orElse(VehiclePaints.of(spec.paintFamily()).get(0));
            RenderAssembly.Material material = material(paint.texture());
            RenderAssembly.Material trackMaterial = material(model.linkTexture());
            RenderAssembly.Material turretMaterial = spec.turretTexture() == null ? material : material(spec.turretTexture(paint.slot() == HumveeLivery.SNOW));
            HashMap<String, BodyHandle> wheels = new HashMap<>();
            HashMap<String, Vec3> wheelPlaces = new HashMap<>();

            for (int side = 0; side < 2; side++) {
               for (int index = 0; index < spec.gear().wheels(); index++) {
                  String name = spec.wheelMesh(index, side);
                  BodyHandle roller = bodies.handle("roller/" + side + "/" + index);
                  if (name != null && roller != null) {
                     for (String part : name.split("\\|")) {
                        wheels.put(part, roller);
                        wheelPlaces.put(part, spec.visualWheel(index, side));
                     }
                  }
               }
            }

            Set<String> barrels = Set.of(turretSpec.barrelMesh().split("\\|"));
            Set<String> cradles = Set.of(turretSpec.cradleMesh().split("\\|"));
            Vec3 shift = model.bodyOffset();
            HashSet<String> kitMeshes = new HashSet<>();
            List<VehicleKit> kits = VehicleKit.fromMask(w.kitMask());

            for (VehicleKit kit : kits) {
               kit.fit(spec.modelId()).ifPresent(f -> kitMeshes.addAll(f.meshes()));
            }

            for (ObjModel.Mesh mesh : body.meshes()) {
               String name = mesh.name();
               if (!model.hides(name) || kitMeshes.contains(name)) {
                  if (!kitMeshes.contains(name)) {
                     String wheelName = name.endsWith("_1") && wheels.containsKey(name.substring(0, name.length() - 2))
                        ? name.substring(0, name.length() - 2)
                        : name;
                     BodyHandle roller = wheels.get(wheelName);
                     if (roller != null) {
                        bindings.add(
                           new RenderAssembly.Binding(body, mesh.id(), roller, shift.subtract(wheelPlaces.get(wheelName)), Quat.IDENTITY, 1.0, material)
                        );
                        continue;
                     }
                  }

                  bindings.add(new RenderAssembly.Binding(body, mesh.id(), hull, shift, Quat.IDENTITY, 1.0, material));
               }
            }

            for (ObjModel.Mesh meshx : turret.meshes()) {
               String name = meshx.name();
               if (!model.hides(name) || kitMeshes.contains(name)) {
                  boolean barrel = barrels.contains(name) || BARREL_KIT_MESHES.contains(name);
                  boolean cradle = cradles.contains(name);
                  if (!barrel || TosPackage.tube(name) <= 0) {
                     bindings.add(
                        new RenderAssembly.Binding(
                           turret,
                           meshx.id(),
                           barrel ? barrelBody : (cradle ? gunBody : turretBody),
                           !barrel && !cradle ? Vec3.ZERO : turretSpec.pivot().multiply(-1.0),
                           Quat.IDENTITY,
                           1.0,
                           turretMaterial
                        )
                     );
                  }
               }
            }

            for (TrackedSpec.Extra extra : model.extras()) {
               ObjModel part = resources.model(extra.model());
               boolean tow = extra.prefix().equals("tow_");

               for (ObjModel.Mesh meshxx : part.meshes()) {
                  if (!model.hides(meshxx.name()) && (!tow || !meshxx.name().equals("tow") && !meshxx.name().equals("tow2"))) {
                     bindings.add(
                        new RenderAssembly.Binding(part, meshxx.id(), turretBody, extra.offset(), tow ? Quat.IDENTITY : extra.rotation(), 1.0, material)
                     );
                  }
               }
            }

            for (VehicleKit kit : kits) {
               VehicleKit.Part part = kit.fit(spec.modelId()).map(VehicleKit.Fit::part).orElse(null);
               if (part != null) {
                  ObjModel cage = resources.model(part.model());
                  RenderAssembly.Material cageMaterial = material(part.texture(w.livery()));

                  for (ObjModel.Mesh meshxxx : cage.meshes()) {
                     bindings.add(
                        new RenderAssembly.Binding(
                           cage,
                           meshxxx.id(),
                           part.turret() ? turretBody : hull,
                           part.turret() ? part.offset() : shift.add(part.offset()),
                           Quat.IDENTITY,
                           1.0,
                           cageMaterial
                        )
                     );
                  }
               }
            }

            boolean all = true;

            for (int side = 0; side < 2; side++) {
               for (int indexx = 0; indexx < spec.gear().wheels(); indexx++) {
                  all &= bodies.handle("roller/" + side + "/" + indexx) != null;
               }
            }

            if (all) {
               QmpTread tread = new QmpTread("w", spec.gear().tread());
               WorldSnapshot still = bodies.frame().snapshot();
               QmpTread.Pose[][] fallen = new QmpTread.Pose[2][];

               for (int side = 0; side < 2; side++) {
                  if ((w.damage() & (side == 0 ? 1 : 2)) != 0) {
                     fallen[side] = FallenTracks.ofWreck(tread, still, still.bodies().get(hull.id()), side);
                  }
               }

               for (int sidex = 0; sidex < 2; sidex++) {
                  for (int indexx = 0; indexx < tread.links(); indexx++) {
                     int lane = sidex;
                     int pad = indexx;

                     for (ObjModel.Mesh meshxxx : qmpLink.meshes()) {
                        if (!model.hides(meshxxx.name())) {
                           bindings.add(new RenderAssembly.Binding(qmpLink, meshxxx.id(), hull, Vec3.ZERO, Quat.IDENTITY, 1.0, trackMaterial, frame -> {
                              QmpTread.Pose pose = fallen[lane] != null ? fallen[lane][pad] : tread.pose(frame.snapshot(), lane, pad);
                              return new RenderAssembly.LocalPose(pose.position(), pose.rotation());
                           }));
                        }
                     }
                  }
               }
            }
         } else {
            throw new IllegalStateException("no hull or turret");
         }
      }
   }

   static void tick(VehicleWreckEntity w) {
      long age = w.level().getGameTime() - w.born();
      if (age >= 0L && age < 3600L) {
         net.minecraft.world.phys.Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
         if (!(w.distanceToSqr(camera) > 16384.0)) {
            float[] box = w.box();
            if (box != null) {
               int fx = age < 400L ? 6 : (age < 1800L ? 2 : 1);
               Vec3 at = new Vec3(w.getX(), w.getY(), w.getZ());
               BodyState root = new BodyState(at, w.rootRotation(), at, Vec3.ZERO, Vec3.ZERO, false);
               Vec3 deck = new Vec3((box[0] + box[3]) / 2.0F, box[4] - 0.15, (box[2] + box[5]) / 2.0F);
               Vec3 spread = new Vec3((box[3] - box[0]) * 0.3, 0.0, (box[5] - box[2]) * 0.3);
               VehicleParticleClient.wreckFx(fx, root, deck, spread);
            }
         }
      }
   }

   private static final class Bodies {
      final Map<String, BodyHandle> handles = new HashMap<>();
      final LinkedHashMap<String, BodyState> states = new LinkedHashMap<>();
      final UUID world;

      Bodies(VehicleWreckEntity w) {
         this.world = w.getUUID();
         Vec3 root = new Vec3(w.getX(), w.getY(), w.getZ());
         Quat turn = w.rootRotation();

         for (VehicleWreckEntity.Part p : w.parts()) {
            String id = "w/" + p.key();
            if (!this.states.containsKey(id)) {
               Vec3 at = root.add(turn.rotate(p.position()));
               this.states.put(id, new BodyState(at, turn.multiply(p.rotation()), at, Vec3.ZERO, Vec3.ZERO, false));
               this.handles.put(p.key(), new BodyHandle(this.world, id, 0L));
            }
         }
      }

      BodyHandle handle(String key) {
         return this.handles.get(key);
      }

      Vec3 at(String key) {
         BodyState s = this.states.get("w/" + key);
         return s == null ? null : s.position();
      }

      RenderAssembly.Frame frame() {
         return new RenderAssembly.Frame(new WorldSnapshot(this.world, 0L, 0L, 0.0, this.states), Set.copyOf(this.handles.values()));
      }
   }

   private record Built(long generation, int burnt, RenderAssembly assembly, RenderAssembly.Frame frame, List<RenderAssembly.Draw> draws) {
      @Override
      public boolean equals(Object other) {
         return this == other;
      }

      @Override
      public int hashCode() {
         return System.identityHashCode(this);
      }
   }

   static final class Burnt {
      static int version;
      static long generation = Long.MIN_VALUE;
      private static final Map<String, Object> STATE = new HashMap<>();
      private static final String FAILED = "";

      static String of(String texture) {
         if (texture == null) {
            return null;
         } else {
            Object state = STATE.get(texture);
            if (state instanceof String ready) {
               return ready.isEmpty() ? texture : ready;
            } else {
               if (state == null) {
                  STATE.put(texture, CompletableFuture.supplyAsync(() -> darken(texture), Util.backgroundExecutor()));
               }

               return texture;
            }
         }
      }

      static void clear() {
         STATE.clear();
         version++;
      }

      static void poll() {
         for (Entry<String, Object> e : STATE.entrySet()) {
            if (e.getValue() instanceof CompletableFuture<?> pending && pending.isDone()) {
               NativeImage image = null;

               try {
                  image = (NativeImage)pending.join();
               } catch (RuntimeException var6) {
                  VehicleWreckClient.LOG.warn("IVF could not burn {}: {}", e.getKey(), var6.toString());
               }

               if (image != null) {
                  ResourceLocation source = new ResourceLocation(e.getKey());
                  ResourceLocation location = new ResourceLocation("ivf", "wreck_burnt/" + source.getNamespace() + "/" + source.getPath());
                  Minecraft.getInstance().getTextureManager().register(location, new VehicleWreckClient.Uploaded(image));
                  e.setValue(location.toString());
                  version++;
                  return;
               }

               e.setValue("");
            }
         }
      }

      private static NativeImage darken(String texture) {
         Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(new ResourceLocation(texture));
         if (resource.isEmpty()) {
            return null;
         } else {
            NativeImage image;
            try (InputStream in = resource.get().open()) {
               image = NativeImage.read(Format.RGBA, in);
            } catch (IOException var34) {
               throw new UncheckedIOException(var34);
            }

            int width = image.getWidth();
            int height = image.getHeight();
            double cell = Math.max(4.0, width / 24.0);
            double fine = Math.max(2.0, width / 96.0);

            for (int y = 0; y < height; y++) {
               for (int x = 0; x < width; x++) {
                  int p = image.getPixelRGBA(x, y);
                  int a = p >>> 24;
                  if (a != 0) {
                     int r = p & 0xFF;
                     int g = p >> 8 & 0xFF;
                     int b = p >> 16 & 0xFF;
                     double lum = (0.3 * r + 0.59 * g + 0.11 * b) / 255.0;
                     double soot = 0.65 * noise(x / cell, y / cell, 1) + 0.35 * noise(x / fine, y / fine, 2);
                     double v = (0.07 + 0.17 * lum) * (0.5 + 0.6 * soot);
                     double rust = Math.max(0.0, soot - 0.58) * 1.8;
                     double red = v * (1.0 + 0.7 * rust);
                     double green = v * (1.0 + 0.22 * rust);
                     double blue = v * (1.0 - 0.25 * rust);
                     if (hash(x, y, 3) < 0.025) {
                        double ash = 0.22 + 0.12 * hash(x, y, 4);
                        blue = ash;
                        green = ash;
                        red = ash;
                     }

                     image.setPixelRGBA(x, y, a << 24 | channel(blue) << 16 | channel(green) << 8 | channel(red));
                  }
               }
            }

            return image;
         }
      }

      private static int channel(double v) {
         return Math.max(0, Math.min(255, (int)Math.round(v * 255.0)));
      }

      private static double hash(int x, int y, int seed) {
         long h = x * -7046029254386353131L ^ y * -4417276706812531889L ^ seed * 1609587929392839161L;
         h ^= h >>> 31;
         h *= 9202493588570546565L;
         h ^= h >>> 27;
         return (h >>> 11) * 1.110223E-16F;
      }

      private static double noise(double x, double y, int seed) {
         int x0 = (int)Math.floor(x);
         int y0 = (int)Math.floor(y);
         double fx = x - x0;
         double fy = y - y0;
         fx = fx * fx * (3.0 - 2.0 * fx);
         fy = fy * fy * (3.0 - 2.0 * fy);
         double a = hash(x0, y0, seed);
         double b = hash(x0 + 1, y0, seed);
         double c = hash(x0, y0 + 1, seed);
         double d = hash(x0 + 1, y0 + 1, seed);
         return (a + (b - a) * fx) * (1.0 - fy) + (c + (d - c) * fx) * fy;
      }
   }

   static final class Renderer extends EntityRenderer<VehicleWreckEntity> {
      Renderer(Context context) {
         super(context);
      }

      public ResourceLocation getTextureLocation(VehicleWreckEntity entity) {
         return VehicleWreckClient.MARKS;
      }

      public void render(VehicleWreckEntity entity, float yaw, float partial, PoseStack stack, MultiBufferSource buffers, int light) {
         VehicleWreckClient.Burnt.poll();
         if (!(entity.distanceToSqr(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()) > 6400.0) || !IrisCompat.shadowPass()) {
            VehicleWreckClient.Built built = VehicleWreckClient.built(entity);
            if (built != null) {
               Vec3 anchor = new Vec3(entity.getX(), entity.getY(), entity.getZ());
               RenderAssembly.Frame flight = VehicleWreckClient.flight(entity, built, partial);
               RenderAssembly.Frame frame = flight != null ? flight : built.frame();
               List<RenderAssembly.Draw> draws = flight != null ? built.assembly().drawsForRendering(flight, Vec3.ZERO) : built.draws();
               if (!IrisCompat.shaderPackInUse() && !Ah1zThermal.maskPass()) {
                  ForgeModelDraw.draw(draws, stack, anchor, RenderSystem.getProjectionMatrix(), light, false);
               } else {
                  IrisModelDraw.draw(draws, stack, anchor, buffers, light);
               }

               HitMarkRenderer.draw(entity, frame, stack, anchor, buffers, light);
               MarkingRenderer.draw(
                  entity, built, () -> built.draws().stream().map(RenderAssembly.Draw::binding).toList(), frame, stack, anchor, buffers, light
               );
               super.render(entity, yaw, partial, stack, buffers, light);
            }
         }
      }
   }

   private static final class Uploaded extends AbstractTexture {
      private NativeImage image;

      Uploaded(NativeImage image) {
         this.image = image;
      }

      public void load(ResourceManager manager) {
         NativeImage pixels = this.image;
         if (pixels != null) {
            this.image = null;
            TextureUtil.prepareImage(this.getId(), 0, pixels.getWidth(), pixels.getHeight());
            pixels.upload(0, 0, 0, true);
         }
      }
   }
}
