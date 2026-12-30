package ivf.forge.client.particle;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.NativeImage;
import ivf.forge.vehicle.MountedWeapons;
import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveeWeaponSystem;
import ivf.physics.math.Vec3;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class SourceParticleReferenceProbe {
   private static final BlockState[] SURFACES = new BlockState[]{
      Blocks.STONE.defaultBlockState(),
      Blocks.IRON_BLOCK.defaultBlockState(),
      Blocks.OAK_PLANKS.defaultBlockState(),
      Blocks.DIRT.defaultBlockState(),
      Blocks.SAND.defaultBlockState(),
      Blocks.SNOW_BLOCK.defaultBlockState(),
      Blocks.GRAVEL.defaultBlockState(),
      Blocks.WATER.defaultBlockState(),
      Blocks.ICE.defaultBlockState()
   };
   private static final String[] GUNS = new String[]{"m2_mrap", "dshk_mrap", "mk19_mrap", "m2humv_turr", "towhamve"};
   private static final UUID FIXTURE = UUID.fromString("d4f7ec46-9d15-45d7-a084-6284da2fcb27");
   private static final Set<String> CAPTURED = new HashSet<>();
   private static int age;
   private static int ground;
   private static int[] baseline;
   private static final List<String> PIXELS = new ArrayList<>();
   private static final List<String> TOW_PROOF = new ArrayList<>();
   private static Map<String, Long> towBefore;

   private SourceParticleReferenceProbe() {
   }

   public static void start(int floor) {
      age = 0;
      ground = floor;
      CAPTURED.clear();
      PIXELS.clear();
      TOW_PROOF.clear();
      NativeImage image = Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget());

      try {
         baseline = new int[image.getWidth() * image.getHeight()];

         for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
               baseline[y * image.getWidth() + x] = image.getPixelRGBA(x, y);
            }
         }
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

   public static boolean tick() {
      Minecraft mc = Minecraft.getInstance();
      if (age < 40) {
         for (int i = 0; i < SURFACES.length; i++) {
            int col = i % 3;
            int row = i / 3;
            Vec3 patch = new Vec3((col - 1) * 6, ground, 155 + row * 5 + age * 0.12);
            VehicleParticleClient.referenceWheel("qmp" + i, patch, SURFACES[i], age, false, i == 1);
            VehicleParticleClient.referenceWheel("ocp" + i, patch.add(new Vec3(2.0, 0.0, 0.0)), SURFACES[i], age, true, i == 1);
         }
      }

      if (age == 48) {
         for (int i = 0; i < GUNS.length; i++) {
            VehicleParticleClient.referenceMuzzle(GUNS[i], new Vec3((i - 2) * 4, ground + 1, 155.0));
         }
      }

      if (age == 68) {
         for (int i = 0; i < SURFACES.length; i++) {
            impact(HumveeWeaponSystem.Weapon.M2, new Vec3((i % 3 - 1) * 6, ground + 0.02, 156 + i / 3 * 5), SURFACES[i], false, 0);
         }
      }

      if (age == 80) {
         impact(HumveeWeaponSystem.Weapon.M2, new Vec3(-5.0, ground + 2, 156.0), Blocks.IRON_BLOCK.defaultBlockState(), false, 2);

         for (int i = 0; i < 2; i++) {
            Vec3 point = new Vec3(i * 5, ground + 2, 156.0);
            HumveeDamage.Part part = i == 0 ? HumveeDamage.Part.HATCH2 : HumveeDamage.Part.LEFT_FRONT;
            VehicleParticleClient.effect(
               new MountedWeapons.Effect(
                  FIXTURE,
                  HumveeWeaponSystem.Weapon.M2.ordinal(),
                  point,
                  Vec3.Y,
                  new Vec3(4.0, 3.0, 2.0),
                  point,
                  true,
                  false,
                  11000 + i,
                  0,
                  Vec3.Y,
                  Block.getId(Blocks.IRON_BLOCK.defaultBlockState()),
                  4,
                  false,
                  0,
                  part.ordinal()
               )
            );
         }
      }

      if (age == 95) {
         impact(HumveeWeaponSystem.Weapon.MK19, new Vec3(-5.0, ground + 0.1, 159.0), Blocks.DIRT.defaultBlockState(), true, 0);
      }

      if (age == 100) {
         towBefore = VehicleParticleClient.diagnostics().emitted();
      }

      if (age >= 100 && age <= 130) {
         int bulletAge = age - 100;
         Vec3 point = new Vec3(8.0, ground + 3, 152.0 + bulletAge * 1.2);
         VehicleParticleClient.effect(
            new MountedWeapons.Effect(
               FIXTURE,
               HumveeWeaponSystem.Weapon.TOW.ordinal(),
               point,
               Vec3.Z,
               new Vec3(0.0, 0.0, 24.0),
               null,
               false,
               true,
               12000L,
               bulletAge,
               null,
               -1,
               0,
               true
            )
         );
      }

      if (age == 131) {
         long count = VehicleParticleClient.diagnostics().emitted().getOrDefault("tow_definition_3", 0L) - towBefore.getOrDefault("tow_definition_3", 0L);
         if (count != 30L) {
            throw new IllegalStateException("TOW 0.9 m trail / ticks 1..24 differs from QMP: " + count);
         }

         TOW_PROOF.add("trail: " + count + " particles at 0.9 m spacing, active ticks 1..24");
      }

      if (age == 132 || age == 145) {
         towBefore = VehicleParticleClient.diagnostics().emitted();
         boolean block = age == 132;
         impact(
            HumveeWeaponSystem.Weapon.TOW,
            new Vec3(block ? 5.0 : -5.0, ground + 0.1, 159.0),
            block ? Blocks.STONE.defaultBlockState() : Blocks.IRON_BLOCK.defaultBlockState(),
            true,
            block ? 0 : 2
         );
         Set<Integer> enabled = block ? Set.of(0, 1, 2, 4, 5, 6, 7, 8, 9, 10, 11, 29) : Set.of(0, 1, 2, 4, 5, 10, 11);
         List<JsonObject> profile = SourceParticleDefinitions.profile("usa_bgm71tow_ammo");
         Map<String, Long> after = VehicleParticleClient.diagnostics().emitted();
         long total = 0L;

         for (int i = 0; i < profile.size(); i++) {
            long emitted = after.getOrDefault("tow_definition_" + i, 0L) - towBefore.getOrDefault("tow_definition_" + i, 0L);
            long expected = enabled.contains(i) ? SourceParticleDefinitions.integer(profile.get(i), "quantity", 0) : 0L;
            if (emitted != expected) {
               throw new IllegalStateException("TOW " + (block ? "block" : "vehicle") + " layer " + i + " differs from QMP: " + emitted + " != " + expected);
            }

            total += emitted;
         }

         TOW_PROOF.add((block ? "stone" : "vehicle") + ": " + total + " particles, all 32 definition gates and quantities verified");
      }

      if (age == 160) {
         impact(HumveeWeaponSystem.Weapon.SMOKE, new Vec3(0.0, ground + 0.05, 160.0), Blocks.DIRT.defaultBlockState(), false, 0);
      }

      if (age == 205) {
         impact(HumveeWeaponSystem.Weapon.M2, new Vec3(0.0, ground, 162.0), Blocks.AIR.defaultBlockState(), true, 3);
      }

      if (++age <= 250) {
         return false;
      } else {
         VehicleParticleClient.Diagnostics d = VehicleParticleClient.diagnostics();

         for (String key : List.of(
            "skid", "splash", "dust", "blast", "screen", "model", "armor", "debris", "spark", "fastener", "sprites_rendered", "models_rendered"
         )) {
            if (d.emitted().getOrDefault(key, 0L) == 0L) {
               throw new IllegalStateException("Original particle fixture missing " + key + ": " + d);
            }
         }

         if (d.emitted().getOrDefault("missing_sprites_rendered", 0L) != 0L) {
            throw new IllegalStateException("Unstitched source sprite rendered");
         } else if (CAPTURED.size() != 10) {
            throw new IllegalStateException("Missing particle fixture screenshots: " + CAPTURED);
         } else {
            try {
               Files.writeString(
                  output().resolve("source-particle-fixtures.txt"),
                  "PASS: QMP/OCP wheel surfaces, skids, rain/water, all five muzzle definitions, material impacts, Mk19/TOW blasts, smoke screen, Humvee fireball subparticles and 3D scrap.\n"
                     + d
                     + "\n"
               );
               Files.writeString(
                  output().resolve("tow-particles.txt"),
                  "PASS: original QMP TOW particle quantities and active definitions.\n" + String.join("\n", TOW_PROOF) + "\n"
               );
               return true;
            } catch (IOException var12) {
               throw new UncheckedIOException(var12);
            }
         }
      }
   }

   private static void impact(HumveeWeaponSystem.Weapon weapon, Vec3 p, BlockState state, boolean explosive, int kind) {
      VehicleParticleClient.effect(
         new MountedWeapons.Effect(
            FIXTURE,
            weapon.ordinal(),
            p,
            Vec3.Z,
            new Vec3(0.0, 0.0, 20.0),
            p,
            true,
            explosive,
            10000 + age,
            1,
            kind == 3 ? null : Vec3.Y,
            Block.getId(state),
            kind,
            false
         )
      );
   }

   public static void render() throws IOException {
      String name = age >= 24 && age <= 30
         ? "source-tyres-skids-water"
         : (
            age >= 49 && age <= 53
               ? "source-five-muzzles"
               : (
                  age >= 69 && age <= 73
                     ? "source-material-impacts"
                     : (
                        age >= 82 && age <= 87
                           ? "source-armor-and-detachment"
                           : (
                              age >= 97 && age <= 99
                                 ? "source-mk19-blast"
                                 : (
                                    age >= 112 && age <= 120
                                       ? "source-tow-trail"
                                       : (
                                          age >= 134 && age <= 139
                                             ? "source-tow-blast"
                                             : (
                                                age >= 147 && age <= 153
                                                   ? "source-tow-vehicle-blast"
                                                   : (
                                                      age >= 180 && age <= 190
                                                         ? "source-smoke-screen"
                                                         : (age >= 207 && age <= 215 ? "source-humvee-destruction" : null)
                                                   )
                                             )
                                       )
                                 )
                           )
                     )
               )
         );
      if (name != null && CAPTURED.add(name)) {
         Files.createDirectories(output());
         NativeImage image = Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget());

         try {
            int changed = 0;

            for (int y = image.getHeight() / 5; y < image.getHeight() * 3 / 4; y++) {
               for (int x = image.getWidth() / 5; x < image.getWidth() * 4 / 5; x++) {
                  int a = baseline[y * image.getWidth() + x];
                  int b = image.getPixelRGBA(x, y);
                  int delta = Math.abs((a & 0xFF) - (b & 0xFF)) + Math.abs((a >> 8 & 0xFF) - (b >> 8 & 0xFF)) + Math.abs((a >> 16 & 0xFF) - (b >> 16 & 0xFF));
                  if (delta > 45) {
                     changed++;
                  }
               }
            }

            PIXELS.add(name + "," + changed);
            Files.write(output().resolve("source-particle-pixels.csv"), PIXELS);
            image.writeToFile(output().resolve(name + ".png"));
            if (changed < 300) {
               throw new IllegalStateException("Source effects reached the renderer but did not change the framebuffer: " + name + " pixels=" + changed);
            }
         } catch (Throwable var9) {
            if (image != null) {
               try {
                  image.close();
               } catch (Throwable var8) {
                  var9.addSuppressed(var8);
               }
            }

            throw var9;
         }

         if (image != null) {
            image.close();
         }
      }
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.armamentSmokeReport"));
   }
}
