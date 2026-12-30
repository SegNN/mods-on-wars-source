package ivf.forge.client.particle;

import ivf.forge.client.TracerClient;
import ivf.forge.client.light.GlowLights;
import ivf.forge.launcher.Zu23Entity;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.MountedWeapons;
import ivf.humvee.HumveeWeaponSystem;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class BlastClient {
   static final double GROWTH = 0.36;
   static final double SHELL_23 = 0.019;
   static final double SHELL_25 = 0.03;
   static final double SHELL_30 = 0.049;
   static final double SHELL_35 = 0.12;
   static final double GRENADE = 0.045;
   static final double SHELL_57 = 0.153;
   static final double SHELL_100 = 1.7;
   static final double SHELL_120 = 3.4;
   static final double HEAT_125 = 1.8;
   static final double GUIDED = 4.5;
   static final double MORTAR_82 = 2.9;
   static final double MORTAR_120 = 18.5;
   static final double TOS_220 = 370.0;
   static final double GRAD_122 = 6.4;
   static final double ANGLE = 0.015;
   static final double ANGLE_AIR = 0.03;
   static final double GROW_MAX = 2.5;
   static final double GROW_MAX_AIR = 5.0;
   static final double SMALL = 0.07;
   static final double SMALL_LEAST = 0.4;
   static final double POP = 3.5;
   static final double POP_MAX = 9.0;
   private static final int RECENT = 32;
   private static final double[] RX = new double[32];
   private static final double[] RY = new double[32];
   private static final double[] RZ = new double[32];
   private static final double[] RR = new double[32];
   private static final long[] RT = new long[32];
   private static int next;
   private static ClientLevel recentLevel;

   static double ball(double kg) {
      return 1.7 * Math.cbrt(kg);
   }

   static double height(double kg) {
      return 11.0 * Math.pow(kg, 0.38);
   }

   private BlastClient() {
   }

   static boolean far(MountedWeapons.Effect e) {
      return e.impact() && e.explosive() && e.hitKind() < 3 && HumveeWeaponSystem.Weapon.byId(e.weapon()) != HumveeWeaponSystem.Weapon.SMOKE;
   }

   static void round(MountedWeapons.Effect e) {
      double speed = e.velocity() == null ? 900.0 : e.velocity().length();
      switch (HumveeWeaponSystem.Weapon.byId(e.weapon())) {
         case TOW:
            round(e, 4.5, BlastClient.Kind.HEAT);
            break;
         case TOS:
            round(e, 370.0, BlastClient.Kind.FUEL);
            break;
         case TURNTABLE:
            round(e, 19.200000000000003, BlastClient.Kind.HE);
            break;
         case GRAD:
            round(e, 6.4, BlastClient.Kind.HE);
            break;
         case S60_HE:
            round(e, 0.153, BlastClient.Kind.HE);
            break;
         case A72_HE:
            round(e, 0.049, BlastClient.Kind.HE);
            break;
         case SPRUT_HEAT:
            round(e, 1.8, BlastClient.Kind.HEAT);
            break;
         case SPRUT_HE:
            round(e, 3.4, BlastClient.Kind.HE);
            break;
         default:
            if (e.heavy()) {
               round(e, speed < 300.0 ? 1.7 : 3.4, BlastClient.Kind.HE);
               return;
            }

            Entity shooter = GunClass.shooter(e.vehicle());
            double var10000;
            if (shooter instanceof HumveeEntity || speed < 300.0) {
               var10000 = 0.045;
            } else if (shooter instanceof Zu23Entity) {
               var10000 = 0.019;
            } else if (shooter instanceof Bmp2Entity b) {
               String var7 = b.spec().family();
               switch (var7) {
                  case "bradley":
                     var10000 = 0.03;
                     break;
                  case "cv90":
                     var10000 = 0.12;
                     break;
                  default:
                     var10000 = 0.049;
               }
            } else {
               var10000 = 0.049;
            }

            double kg = var10000;
            round(e, kg, BlastClient.Kind.HE);
      }
   }

   static void round(MountedWeapons.Effect e, double kg, BlastClient.Kind kind) {
      if (e.hit() != null) {
         boolean struck = e.hitKind() == 2;
         burst(
            kind,
            kg,
            e.hit(),
            e.normal(),
            struck ? BlastClient.Place.VEHICLE : BlastClient.Place.GROUND,
            false,
            VehicleParticleClient.late(),
            struck && HumveeWeaponSystem.Weapon.byId(e.weapon()) != HumveeWeaponSystem.Weapon.TOW
         );
      }
   }

   static void launcher(String profile, Vec3 at, Vec3 normal, int hit, boolean guided) {
      String round = profile.startsWith("launcher_ammo_") ? profile.substring(14) : profile;
      BlastClient.Kind kind = BlastClient.Kind.HEAT;

      burst(kind, switch (round) {
         case "rpg18", "m72" -> 0.35;
         case "rpg26", "at4" -> 0.5;
         case "rpg27", "rpg29_tandem", "mark153_heat" -> 1.4;
         case "rpo_a", "rpg29_he" -> {
            kind = BlastClient.Kind.FUEL;
            yield 4.0;
         }
         case "iglas_rok", "usa_ammo_stinger_post" -> {
            kind = BlastClient.Kind.HE;
            yield 1.2;
         }
         default -> guided ? 4.5 : 0.8;
      }, at, normal, hit == 0 ? BlastClient.Place.GROUND : (hit == 3 ? BlastClient.Place.AIR : BlastClient.Place.VEHICLE), false, 0, false);
   }

   public static int at(BlastClient.Kind kind, double kg, Vec3 at, Vec3 normal, boolean buried, int late) {
      return burst(kind, kg, at, normal, normal == null ? BlastClient.Place.AIR : BlastClient.Place.GROUND, buried, late, false);
   }

   public static boolean api(double x, double y, double z, double kg, String kind, boolean air) {
      if (kg > 0.0 && !(kg > 100000.0) && Minecraft.getInstance().level != null) {
         Vec3 at = new Vec3(x, y, z);
         VehicleParticleClient.landmark(
            () -> burst(
               "fuel".equals(kind) ? BlastClient.Kind.FUEL : ("heat".equals(kind) ? BlastClient.Kind.HEAT : BlastClient.Kind.HE),
               kg,
               at,
               air ? null : Vec3.Y,
               air ? BlastClient.Place.AIR : BlastClient.Place.GROUND,
               false,
               0,
               false
            )
         );
         return true;
      } else {
         return false;
      }
   }

   private static int burst(BlastClient.Kind kind, double kg, Vec3 at, Vec3 normal, BlastClient.Place place, boolean buried, int late, boolean lit) {
      Minecraft mc = Minecraft.getInstance();
      ClientLevel level = mc.level;
      if (level != null && kg > 0.0) {
         remember(level, at, ball(kg));
         double ball = ball(kg);
         Vec3 p = at;
         BlockPos ground = null;
         BlockState state = null;
         BlockState assumed = null;
         boolean water = false;
         boolean wall = normal != null && Math.abs(normal.y()) < 0.5;
         if (place == BlastClient.Place.GROUND) {
            if (wall) {
               p = at.add(normal.multiply(Math.min(0.8, ball * 0.4)));
            }

            int x = (int)Math.floor(p.x());
            int z = (int)Math.floor(p.z());
            if (!level.getChunkSource().hasChunk(x >> 4, z >> 4)) {
               ground = BlockPos.containing(p.x(), p.y() - 0.6, p.z());
               assumed = state = unseen(level);
            } else {
               double reach = wall ? ball * 0.9 : Math.max(1.6, ball * 0.7);
               int top = (int)Math.floor(p.y() + 0.4);
               int low = (int)Math.floor(p.y() - reach);

               for (int y = top; y >= low && ground == null; y--) {
                  BlockPos pos = new BlockPos(x, y, z);
                  BlockState s = level.getBlockState(pos);
                  if (!s.getFluidState().is(FluidTags.WATER)) {
                     if (!s.isAir()) {
                        VoxelShape shape = s.getCollisionShape(level, pos);
                        boolean snow = s.is(Blocks.SNOW);
                        if (!shape.isEmpty() || snow) {
                           ground = pos;
                           state = s;
                           double h = shape.isEmpty() ? 0.1 : shape.max(Axis.Y);
                           if (pos.getY() + h <= p.y() + 0.45) {
                              p = new Vec3(p.x(), pos.getY() + h, p.z());
                           }
                        }
                     }
                  } else {
                     int up = (int)Math.ceil(height(kg) * 0.5);

                     int n;
                     for (n = 0; n <= up && level.getFluidState(pos.above()).is(FluidTags.WATER); n++) {
                        pos = pos.above();
                     }

                     if (n > up) {
                        return 0;
                     }

                     water = true;
                     ground = pos;
                     state = level.getBlockState(pos);
                     p = new Vec3(p.x(), pos.getY() + level.getFluidState(pos).getHeight(level, pos), p.z());
                  }
               }
            }
         }

         BlastClient.Look look = kind.looks[0];

         for (BlastClient.Look l : kind.looks) {
            if (Math.abs(Math.log(kg / l.kg())) < Math.abs(Math.log(kg / look.kg()))) {
               look = l;
            }
         }

         double distance = VehicleParticleClient.cameraDistance(p);
         boolean aircraft = VehicleParticleClient.landmark();
         double scale = Math.pow(kg / look.kg(), 0.36) * Math.min(aircraft ? 5.0 : 2.5, Math.max(1.0, distance * (aircraft ? 0.03 : 0.015) / height(kg)));
         double thin = Math.max(0.4, Math.min(1.0, height(look.kg()) * scale / Math.max(1.0, distance) / 0.07));
         boolean pack = SourceParticle.pack(level);
         HashMap<String, Double> vars = new HashMap<>();
         vars.put("bullet_hit", 1.0);
         vars.put("bullet_hit_block", ground != null ? 1.0 : 0.0);
         vars.put("ivf_buried", buried && !water ? 1.0 : 0.0);
         vars.put("ivf_pack", pack ? 1.0 : 0.0);
         vars.put("ivf_hard_ground", ground != null && !water && hard(state) ? 1.0 : 0.0);
         int made = VehicleParticleClient.made(look.profile(), p, Quat.IDENTITY, Vec3.ZERO, scale, null, ground, vars, late, true, assumed, thin);
         if (place == BlastClient.Place.GROUND && wall) {
            BlockPos block = BlockPos.containing(at.x() - normal.x() * 0.3, at.y() - normal.y() * 0.3, at.z() - normal.z() * 0.3);
            if (!level.getBlockState(block).isAir()) {
               made += VehicleParticleClient.made(
                  "ivf_blast_wall", at, Quat.IDENTITY, Vec3.ZERO, scale * Math.pow(look.kg(), 0.36), normal, block, vars, late, true, null, thin
               );
            }
         }

         if (water && late < 60) {
            for (int i = 0; i < 3; i++) {
               VehicleParticleClient.ripple(p.x(), p.y() + 0.02, p.z(), (0.18 + 0.12 * i) * Math.cbrt(Math.min(kg, 150.0) / 20.0));
            }
         }

         if (late == 0) {
            if (kg < 10.0) {
               GlowLights.smallBlast(p.x(), p.y(), p.z());
            }

            GlowLights.blast(p.x(), p.y(), p.z(), Math.min(1.5, 0.3 + 0.35 * Math.cbrt(kg)));
            if (pack && !lit && !water) {
               TracerClient.cookOffBurst(p.x(), p.y() + ball * 0.35, p.z(), Math.min(9.0, 3.5 * Math.pow(kg / 0.049, 0.17)));
            }
         }

         return made;
      } else {
         return 0;
      }
   }

   private static BlockState unseen(ClientLevel level) {
      BlockPos top = level.getHeightmapPos(Types.MOTION_BLOCKING, Minecraft.getInstance().gameRenderer.getMainCamera().getBlockPosition());
      return (!level.getBlockState(top).is(BlockTags.SNOW) && !level.getBlockState(top.below()).is(BlockTags.SNOW)
            ? Blocks.DIRT
            : Blocks.SNOW_BLOCK)
         .defaultBlockState();
   }

   private static boolean hard(BlockState s) {
      Map<String, Double> m = VehicleParticleClient.materials(s);

      for (String h : List.of("stone", "metal", "gravel", "wood", "glass")) {
         if (m.containsKey("blockmaterial_" + h)) {
            return true;
         }
      }

      return false;
   }

   private static void remember(ClientLevel level, Vec3 p, double ball) {
      if (recentLevel != level) {
         recentLevel = level;
         Arrays.fill(RT, -4611686018427387904L);
      }

      RX[next] = p.x();
      RY[next] = p.y();
      RZ[next] = p.z();
      RR[next] = ball;
      RT[next] = level.getGameTime();
      next = (next + 1) % 32;
   }

   static boolean drawn(ClientLevel level, double x, double y, double z) {
      if (recentLevel != level) {
         return false;
      } else {
         long now = level.getGameTime();

         for (int i = 0; i < 32; i++) {
            double r = 3.0 + RR[i];
            if (now - RT[i] <= 10L && (RX[i] - x) * (RX[i] - x) + (RY[i] - y) * (RY[i] - y) + (RZ[i] - z) * (RZ[i] - z) < r * r) {
               return true;
            }
         }

         return false;
      }
   }

   public static enum Kind {
      HE(
         new BlastClient.Look("ivf_blast_1", 0.05),
         new BlastClient.Look("ivf_blast_2", 0.5),
         new BlastClient.Look("ivf_blast_3", 3.0),
         new BlastClient.Look("ivf_blast_4", 25.0),
         new BlastClient.Look("ivf_blast_5", 150.0)
      ),
      HEAT(new BlastClient.Look("ivf_blast_heat", 1.0)),
      FUEL(new BlastClient.Look("ivf_blast_fuel_1", 4.0), new BlastClient.Look("ivf_blast_fuel_2", 100.0));

      final BlastClient.Look[] looks;

      private Kind(BlastClient.Look... looks) {
         this.looks = looks;
      }
   }

   private record Look(String profile, double kg) {
   }

   private static enum Place {
      GROUND,
      VEHICLE,
      AIR;
   }
}
