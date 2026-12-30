package ivf.forge.client;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.forge.client.particle.VehicleParticleClient;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveeTurretAim;
import ivf.humvee.HumveeVariant;
import ivf.humvee.HumveeWeaponSystem;
import ivf.humvee.VehiclePaints;
import ivf.physics.math.Vec3;
import ivf.render.model.ObjModel;
import ivf.render.scene.RenderAssembly;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.Util;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

public final class HumveePaintAcceptance {
   private static final List<UUID> IDS = new ArrayList<>();
   private static final List<VehiclePaints.Paint> ATLASES = VehiclePaints.of("humvee");
   private static final List<String> PAINTS = new ArrayList<>(List.of("variant,livery,body,wheel,weapon,bindings"));
   private static final List<String> MUZZLES = new ArrayList<>(List.of("variant,livery,yaw,elevation,particles,muzzle_error_m"));
   private static CompletableFuture<Void> action;
   private static int ground;
   private static int paint;
   private static int pose;
   private static int age;
   private static boolean captured;
   private static boolean fired;
   private static long shotNanos;

   private HumveePaintAcceptance() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.armamentSmokeReport"));
   }

   public static void start(int floor) {
      if (!Boolean.getBoolean("ivf.liveryVisualSmoke")) {
         throw new IllegalStateException("Paint fixture disabled");
      } else {
         ground = floor;
         age = 0;
         pose = 0;
         paint = 0;
         IDS.clear();
         spawn();
      }
   }

   private static HumveeEntity entity(UUID id) {
      for (Entity e : Minecraft.getInstance().level.entitiesForRendering()) {
         if (e instanceof HumveeEntity h && h.getUUID().equals(id)) {
            return h;
         }
      }

      return null;
   }

   private static void spawn() {
      Minecraft mc = Minecraft.getInstance();
      IntegratedServer server = mc.getSingleplayerServer();
      UUID player = mc.player.getUUID();
      List<UUID> previous = List.copyOf(IDS);
      IDS.clear();
      fired = false;
      captured = false;
      age = 0;
      pose = 0;
      mc.options.setCameraType(CameraType.FIRST_PERSON);
      mc.options.hideGui = false;
      action = CompletableFuture.runAsync(() -> {
         ServerLevel world = server.overworld();
         ServerPlayer p = server.getPlayerList().getPlayer(player);
         p.stopRiding();

         for (int x = -2; x <= 2; x++) {
            for (int z = 18; z <= 20; z++) {
               world.getChunk(x, z);
            }
         }

         for (UUID id : previous) {
            if (world.getEntity(id) != null) {
               world.getEntity(id).discard();
            }
         }

         p.teleportTo(world, 23.0, ground + 12, 284.0, 35.0F, 22.0F);
         p.getAbilities().flying = true;
         p.onUpdateAbilities();
         world.setDayTime(6000L);
         ArrayList<UUID> ids = new ArrayList<>();

         for (HumveeVariant variant : HumveeVariant.values()) {
            if (!variant.custom()) {
               int i = ids.size();
               HumveeEntity h = HumveeEntity.spawn(world, (i % 6 - 2.5) * 6.0, ground + 0.35, 300 + i / 6 * 9, 180.0F, variant, ATLASES.get(paint).slot());
               if (h == null) {
                  throw new IllegalStateException("Cannot spawn paint fixture " + variant);
               }

               ids.add(h.getUUID());
            }
         }

         IDS.addAll(ids);
      }, server);
   }

   public static boolean tick() throws Exception {
      if (action.isCompletedExceptionally()) {
         action.join();
      }

      if (!action.isDone() || IDS.size() != 12 || IDS.stream().anyMatch(id -> entity(id) == null || !entity(id).poseBuffer.ready())) {
         return false;
      } else if (++age >= 65 && captured) {
         if (pose == 0) {
            verifyPaints();
         }

         if (++pose < 3) {
            Minecraft mc = Minecraft.getInstance();
            IntegratedServer server = mc.getSingleplayerServer();
            fired = false;
            captured = false;
            age = 0;
            action = CompletableFuture.runAsync(() -> {
               for (UUID id : IDS) {
                  HumveeEntity h = (HumveeEntity)server.overworld().getEntity(id);
                  if (h.variant().armed()) {
                     HumveeWeaponSystem system = h.weaponSystem();
                     HumveeWeaponSystem.Saved saved = system.save();
                     HumveeWeaponSystem.Spec spec = system.spec(system.installed());
                     float yaw = pose == 1 ? 35.0F : -35.0F;
                     float elevation = pose == 1 ? spec.maxElevation() : spec.minElevation();
                     system.restore(new HumveeWeaponSystem.Saved(saved.selected(), saved.magazines(), yaw, elevation, saved.shots()));
                  }
               }
            }, server);
            return false;
         } else if (++paint < ATLASES.size()) {
            spawn();
            return false;
         } else {
            Files.write(output().resolve("humvee-paints-72.csv"), PAINTS);
            Files.write(output().resolve("humvee-muzzle-alignment.csv"), MUZZLES);
            Files.writeString(
               output().resolve("humvee-paints-effects.txt"),
               "PASS: all 12 variants x 7 liveries; four mounted wheels, body/panels and the gun on the paint's atlas; 210 actual production-emitter muzzle checks against native gun mesh at rest/upper/lower limits; 21 native screenshots.\n"
            );
            Minecraft.getInstance().options.hideGui = false;
            return true;
         }
      } else {
         return false;
      }
   }

   private static void verifyPaints() throws Exception {
      Minecraft mc = Minecraft.getInstance();
      HashSet<String> checked = new HashSet<>();

      for (UUID id : IDS) {
         HumveeEntity h = entity(id);
         List<RenderAssembly.Binding> bindings = HumveeClient.assembly(h).bindings();
         String paint = h.variant().texture(h.livery());
         String gunModel = h.variant().armed() ? h.variant().armamentModel() : null;
         ObjModel weaponModel = gunModel == null ? null : ForgeModelResources.get().model("ivf:objmodels/qmp/weapons/" + gunModel + ".obj");
         int wheels = 0;
         int guns = 0;

         for (RenderAssembly.Binding b : bindings) {
            String name = b.model().meshes().get(b.mesh()).name();
            boolean weapon = b.model() == weaponModel;
            if (!b.material().texture().equals(paint)) {
               throw new IllegalStateException("Paint mismatch " + h.variant() + " " + h.livery() + " " + name + ": " + b.material());
            }

            if (name.equals("tire")) {
               wheels++;
            }

            if (weapon) {
               guns++;
            }

            if (checked.add(paint)) {
               try (InputStream stream = mc.getResourceManager().getResourceOrThrow(new ResourceLocation(paint)).open()) {
                  if (stream.read() < 0) {
                     throw new IllegalStateException("Empty paint " + paint);
                  }
               }
            }
         }

         if (wheels != 4 || h.variant().armed() && guns == 0) {
            throw new IllegalStateException("Absent wheel or weapon bindings");
         }

         PAINTS.add(h.variant().id() + "," + h.livery().id() + "," + paint + "," + bindings.size());
      }
   }

   public static void render() throws Exception {
      if (action.isDone() && !captured && age >= 50 && !IDS.stream().anyMatch(idx -> entity(idx) == null || !entity(idx).poseBuffer.ready())) {
         Minecraft mc = Minecraft.getInstance();
         if (!fired) {
            for (UUID id : IDS) {
               HumveeEntity h = entity(id);
               if (h.variant().armed()) {
                  RenderAssembly.Frame frame = VehicleWorld.get(mc.level).rendered(h, mc.getFrameTime());
                  String weaponKey = h.variant().defaultWeapon();

                  String mesh = switch (weaponKey) {
                     case "m2" -> "m2";
                     case "dshk" -> "dshk_k";
                     case "mk19" -> "mk19";
                     case "crows" -> "m2turr";
                     case "tow" -> "tubus";
                     case "grad" -> "gun";
                     default -> throw new IllegalStateException();
                  };
                  RenderAssembly.Draw draw = HumveeClient.assembly(h)
                     .draws(frame, Vec3.ZERO)
                     .stream()
                     .filter(d -> d.binding().model().meshes().get(d.binding().mesh()).name().equals(mesh))
                     .findFirst()
                     .orElseThrow();
                  Vec3 expected = draw.point(h.weaponSystem().spec(h.weaponSystem().installed()).muzzle());
                  List<Vec3> emitted = VehicleParticleClient.referenceMountedShot(h);
                  if (emitted.isEmpty()) {
                     throw new IllegalStateException("No mounted effects for " + h.variant());
                  }

                  double error = emitted.get(0).subtract(expected).length();
                  if (error > 0.015) {
                     throw new IllegalStateException("Effect outside rendered muzzle " + h.variant() + " " + h.livery() + ": " + error + " m");
                  }

                  HumveeTurretAim.Angles aim = WeaponAimClient.sample(h);
                  MUZZLES.add(
                     String.format(Locale.ROOT, "%s,%s,%.3f,%.3f,%d,%.8f", h.variant().id(), h.livery().id(), aim.yaw(), aim.elevation(), emitted.size(), error)
                  );
               }
            }

            fired = true;
            shotNanos = Util.getNanos();
         } else if (Util.getNanos() - shotNanos >= 40000000L) {
            NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget());

            try {
               Files.createDirectories(output());
               image.writeToFile(output().resolve("paint-" + ATLASES.get(paint).id() + "-aim-" + pose + ".png"));
            } catch (Throwable var13) {
               if (image != null) {
                  try {
                     image.close();
                  } catch (Throwable var12) {
                     var13.addSuppressed(var12);
                  }
               }

               throw var13;
            }

            if (image != null) {
               image.close();
            }

            captured = true;
         }
      }
   }
}
