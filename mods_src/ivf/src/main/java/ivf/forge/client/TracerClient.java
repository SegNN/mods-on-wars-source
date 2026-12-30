package ivf.forge.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import ivf.forge.client.particle.GunClass;
import ivf.forge.client.particle.VehicleParticleClient;
import ivf.forge.launcher.Zu23Entity;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.MountedWeapons;
import ivf.forge.vehicle.WeaponNetwork;
import ivf.humvee.HumveeWeaponSystem;
import ivf.physics.math.Quat;
import java.util.Arrays;
import java.util.Map;
import java.util.Random;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class TracerClient {
   static final ResourceLocation TEXTURE = new ResourceLocation("ivf", "textures/effect/tracer_glow.png");
   static final int GLOW = 0;
   static final int BALL = 1;
   static final int SPARK = 2;
   static final int GLOW_ADDED = 3;
   static final int BILLOW = 4;
   static final int CELLS = 5;
   static final int WHEELED = 0;
   static final int TRACKED = 1;
   static final int AIRCRAFT = 2;
   static final byte NONE = -1;
   static final byte NOT_A_GUN = -2;
   static final int HE_EVERY = 3;
   static final int MAX = 256;
   static final double LOD_TAIL = 150.0;
   static final double LOD_CORE = 500.0;
   static final double FAR = 2000.0;
   private static final int GHOSTS = 128;
   private static final int FLASHES = 32;
   private static final int SPARKS = 4096;
   private static final int FIRES = 128;
   private static final int GUNS = 512;
   private static final long[] GUN_ID = new long[512];
   private static final byte[] GUN_KIND = new byte[512];
   private static int gunNext;
   private static final double[] X = new double[256];
   private static final double[] Y = new double[256];
   private static final double[] Z = new double[256];
   private static final double[] DX = new double[256];
   private static final double[] DY = new double[256];
   private static final double[] DZ = new double[256];
   private static final double[] TAIL = new double[256];
   private static final double[] FADE = new double[256];
   private static final double[] DIST = new double[256];
   private static final byte[] KIND = new byte[256];
   private static final int[] SEED = new int[256];
   private static int count;
   private static int farIndex = -1;
   private static boolean pending;
   private static ClientLevel level;
   private static long frame;
   private static final long[] SEEN = new long[TracerClient.Kind.ALL.length];
   private static final double[] GX = new double[128];
   private static final double[] GY = new double[128];
   private static final double[] GZ = new double[128];
   private static final double[] GVX = new double[128];
   private static final double[] GVY = new double[128];
   private static final double[] GVZ = new double[128];
   private static final double[] GT0 = new double[128];
   private static final double[] GSHOWN = new double[128];
   private static final double[] GCLOCK = new double[128];
   private static final double[] GLAUNCH = new double[128];
   private static final double[] GSPEED = new double[128];
   private static final double[] GFLOOR = new double[128];
   private static final long[] GID = new long[128];
   private static final byte[] GKIND = new byte[128];
   private static int ghosts;
   private static final MutableBlockPos POS = new MutableBlockPos();
   private static final double[] FX = new double[32];
   private static final double[] FY = new double[32];
   private static final double[] FZ = new double[32];
   private static final double[] FSIZE = new double[32];
   private static final double[] FCLOCK = new double[32];
   private static final boolean[] FBALL = new boolean[32];
   private static final int[] FSEED = new int[32];
   private static int flashNext;
   static final double FLASH_HOT = 0.12;
   static final double FLASH_GLOW = 0.45;
   static final double BALL_HOT = 0.14;
   static final double BALL_FIRE = 0.32;
   static final double BALL_GLOW = 0.55;
   private static final Random RANDOM = new Random();
   public static boolean bulletPuff = !"false".equals(System.getProperty("ivf.bulletPuff"));
   static final double BULLET_FAR = 160.0;
   private static final boolean ARMOR_FX = !"false".equals(System.getProperty("ivf.armorFx"));
   private static final boolean SOFT = "true".equals(System.getProperty("ivf.tracerSoft"));
   static final boolean RED = !"false".equals(System.getProperty("ivf.tracerRed"));
   private static final double[] SX = new double[4096];
   private static final double[] SY = new double[4096];
   private static final double[] SZ = new double[4096];
   private static final double[] SVX = new double[4096];
   private static final double[] SVY = new double[4096];
   private static final double[] SVZ = new double[4096];
   private static final double[] SCLOCK = new double[4096];
   private static final double[] SLIFE = new double[4096];
   private static final double[] SFLOOR = new double[4096];
   private static final double[] SSIZE = new double[4096];
   private static final double[] SDRAG = new double[4096];
   private static final byte[] SKIND = new byte[4096];
   private static int sparkNext;
   private static double sparksUntil = -1.0E9;
   private static final int[] SACTIVE = new int[4096];
   private static final boolean[] SLISTED = new boolean[4096];
   private static int sparkActive;
   static final double SPARK_DRAG = 2.4;
   static final double HIT_DRAG = 2.0;
   static final double SPARK_SMEAR = 0.03;
   static final double STREAK_SMEAR = 0.05;
   private static final byte SPARK_HIT = 0;
   private static final byte FRAGMENT = 1;
   private static final byte EMBER = 2;
   private static final int BLASTS = 8;
   private static final int PUFFS = 11;
   private static final double[] BX = new double[8];
   private static final double[] BY = new double[8];
   private static final double[] BZ = new double[8];
   private static final double[] BRADIUS = new double[8];
   private static final double[] BCLOCK = new double[8];
   private static final int[] BSEED = new int[8];
   private static int blastNext;
   static final double BLAST_WHITE = 0.12;
   static final double BLAST_FIRE = 1.5;
   static final double BLAST_GLOW = 4.0;
   static final double SCREEN_FLASH = 0.2;
   private static double screenClock = -1.0E9;
   private static double screenPeak;
   private static boolean screenShown;
   private static final Matrix4f SCREEN = new Matrix4f().setOrtho(0.0F, 1.0F, 1.0F, 0.0F, -1.0F, 1.0F);
   private static final double[] RX = new double[128];
   private static final double[] RY = new double[128];
   private static final double[] RZ = new double[128];
   private static final double[] REX = new double[128];
   private static final double[] REY = new double[128];
   private static final double[] REZ = new double[128];
   private static final double[] RCLOCK = new double[128];
   private static final double[] RLIFE = new double[128];
   private static final double[] RSIZE = new double[128];
   private static final double[] RSMOKE = new double[128];
   private static final int[] RENTITY = new int[128];
   private static int fireNext;
   private static int fires;
   private static final boolean[] RGROUND = new boolean[128];
   static final int GROUND_FIRES = 7;
   static final double GROUND_FIRE_SIZE = 2.1;
   static final double GROUND_PUFF = 0.45;
   private static final int DRAWN = 0;
   private static final int QUADS = 1;
   private static final int GHOSTED = 2;
   private static final int DROPPED = 3;
   private static final int FLASHED = 4;
   private static final int FRAMES = 5;
   private static final int NANOS = 6;
   private static final int MOST = 7;
   private static final int MOST_NANOS = 8;
   private static final int ARMOR = 9;
   private static final int GUESSED = 10;
   private static final int SPARKED = 11;
   private static final int FIRED = 12;
   private static final int BLASTED = 13;
   private static final int EMBERS = 14;
   private static final int POPS = 15;
   private static final int SCREENS = 16;
   private static final long[] COUNTS = new long[17];
   private static final int HALO = 0;
   private static final int TAIL_GLOW = 1;
   private static final int STREAK = 2;
   private static final int CORE = 3;
   private static final int HOT = 4;
   private static final int FLASH_WHITE = 5;
   private static final int FLASH_ORANGE = 6;
   private static final int BALL_WHITE = 7;
   private static final int BALL_ORANGE = 8;
   private static final int SPARK_STREAK = 9;
   private static final int FLAME = 10;
   private static final int FIRE_GLOW = 11;
   private static boolean pack;
   private static double cx;
   private static double cy;
   private static double cz;
   private static double pixel;
   private static Matrix4f pose;
   private static Matrix3f normal;
   private static final Matrix4f HOT_POSE = new Matrix4f();
   private static final Matrix4f HOT_VIEW = new Matrix4f();
   private static final Matrix4f SOFT_POSE = new Matrix4f();
   private static final Matrix3f HOT_NORMAL = new Matrix3f();
   private static int skyDarken;
   private static final double[] DARK = new double[256];
   private static final double[] RNX = new double[128];
   private static final double[] RNY = new double[128];
   private static final double[] RNZ = new double[128];
   private static final double[] RDARK = new double[128];
   private static final int JETS = 12;
   private static final int MOTORS = 48;
   private static final double JET_LIFE = 0.8;
   private static final double TUBE = 4.1;
   private static final double[] JX = new double[12];
   private static final double[] JY = new double[12];
   private static final double[] JZ = new double[12];
   private static final double[] JDX = new double[12];
   private static final double[] JDY = new double[12];
   private static final double[] JDZ = new double[12];
   private static final double[] JCLOCK = new double[12];
   private static final double[] JFLOOR = new double[12];
   private static final double[] JSIZE = new double[12];
   private static final double[] JTUBE = new double[12];
   private static int jetNext;
   private static final double[] MX = new double[48];
   private static final double[] MY = new double[48];
   private static final double[] MZ = new double[48];
   private static final double[] MDX = new double[48];
   private static final double[] MDY = new double[48];
   private static final double[] MDZ = new double[48];
   private static final double[] MAGE = new double[48];
   private static final double[] MFLOWN = new double[48];
   private static final double[] MSIZE = new double[48];
   private static int motors;
   private static final double PULL = 0.55;
   private static final double SOFT_GAIN = 1.0;
   private static final double SOFT_SIZE = 2.0;
   private static boolean pulled;
   private static boolean dimByColour;

   private TracerClient() {
   }

   static byte kind(int source, WeaponNetwork.ProjectileFrame frame) {
      HumveeWeaponSystem.Weapon weapon = HumveeWeaponSystem.Weapon.byId(frame.weapon());
      double speed = frame.path().nodes().get(0).velocity().length();
      int every = 1;
      if (weapon == HumveeWeaponSystem.Weapon.TOW
         || weapon == HumveeWeaponSystem.Weapon.SMOKE
         || weapon == HumveeWeaponSystem.Weapon.TOS
         || weapon == HumveeWeaponSystem.Weapon.GRAD
         || weapon == HumveeWeaponSystem.Weapon.TURNTABLE) {
         return -2;
      } else {
         TracerClient.Kind kind;
         if (source == 0) {
            switch (weapon) {
               case M2:
                  kind = TracerClient.Kind.HMG;
                  every = 5;
                  break;
               case DSHK:
               case KPVT:
                  kind = TracerClient.Kind.HMG;
                  every = 4;
                  break;
               case PKT:
                  kind = TracerClient.Kind.RIFLE;
                  every = 4;
                  break;
               case S60_HE:
               case S60_AP:
                  kind = TracerClient.Kind.CANNON57;
                  break;
               case A72_AP:
                  kind = TracerClient.Kind.CANNON;
                  break;
               case A72_HE:
                  kind = TracerClient.Kind.CANNON;
                  every = 3;
                  break;
               case SPRUT_AP:
               case SPRUT_HEAT:
               case SPRUT_HE:
                  kind = TracerClient.Kind.TANK;
                  break;
               default:
                  return -2;
            }
         } else if (source == 1) {
            boolean tank = GunClass.shooter(frame.vehicle()) instanceof Bmp2Entity b && b.spec().role().equals("MBT");
            if (weapon == HumveeWeaponSystem.Weapon.M2) {
               kind = TracerClient.Kind.RIFLE;
               every = 4;
            } else if (weapon == HumveeWeaponSystem.Weapon.DSHK) {
               if (speed < 930.0) {
                  kind = TracerClient.Kind.HMG;
                  every = 4;
               } else {
                  kind = !tank && !(speed > 1450.0) ? TracerClient.Kind.CANNON : TracerClient.Kind.TANK;
               }
            } else {
               if (weapon != HumveeWeaponSystem.Weapon.MK19) {
                  return -2;
               }

               if (speed < 220.0) {
                  return -2;
               }

               if (!tank && !(speed < 400.0)) {
                  kind = TracerClient.Kind.CANNON;
                  if (speed < 1050.0) {
                     every = 3;
                  }
               } else {
                  kind = TracerClient.Kind.TANK;
               }
            }
         } else {
            if (weapon != HumveeWeaponSystem.Weapon.DSHK && weapon != HumveeWeaponSystem.Weapon.MK19) {
               return -2;
            }

            Entity shooter = GunClass.shooter(frame.vehicle());
            kind = shooter instanceof Zu23Entity && weapon == HumveeWeaponSystem.Weapon.MK19 ? TracerClient.Kind.CANNON_DIM : TracerClient.Kind.CANNON;
         }

         GUN_ID[gunNext] = frame.id();
         GUN_KIND[gunNext] = (byte)kind.ordinal();
         gunNext = (gunNext + 1) % 512;
         return Math.floorMod(frame.id(), every) == 0 ? (byte)kind.ordinal() : -1;
      }
   }

   private static int gunOf(long id) {
      for (int i = 0; i < 512; i++) {
         int j = Math.floorMod(gunNext - 1 - i, 512);
         if (GUN_ID[j] == id && id != 0L) {
            return GUN_KIND[j];
         }
      }

      return -1;
   }

   static void add(byte kind, long id, double x, double y, double z, double dx, double dy, double dz, double flown, double speed) {
      if (pending) {
         pending = false;
         count = 0;
         farIndex = -1;
      }

      if (kind >= 0 && flown >= 0.0) {
         TracerClient.Kind k = TracerClient.Kind.ALL[kind];
         if (!(flown > k.burn)) {
            Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            double distance = Math.sqrt(
               (x - camera.x) * (x - camera.x) + (y - camera.y) * (y - camera.y) + (z - camera.z) * (z - camera.z)
            );
            if (!(distance > 2000.0)) {
               int i;
               if (count < 256) {
                  i = count++;
               } else {
                  if (farIndex < 0) {
                     farthest();
                  }

                  if (distance >= DIST[farIndex]) {
                     COUNTS[3]++;
                     return;
                  }

                  i = farIndex;
                  farIndex = -1;
                  COUNTS[3]++;
               }

               SEEN[kind] = frame;
               X[i] = x;
               Y[i] = y;
               Z[i] = z;
               DX[i] = dx;
               DY[i] = dy;
               DZ[i] = dz;
               DIST[i] = distance;
               KIND[i] = kind;
               SEED[i] = (int)(id * 2654435761L >>> 7);
               TAIL[i] = Math.min(Math.min(speed * 0.013, k.tail), speed * flown);
               FADE[i] = Math.max(0.0, Math.min(1.0, (k.burn - flown) / 0.2));
            }
         }
      }
   }

   private static void farthest() {
      farIndex = 0;

      for (int i = 1; i < count; i++) {
         if (DIST[i] > DIST[farIndex]) {
            farIndex = i;
         }
      }
   }

   static void ghost(
      byte kind, long id, double x, double y, double z, double vx, double vy, double vz, double t0, double shown, double clock, double launch, double speed
   ) {
      if (kind >= 0 && level != null && level == Minecraft.getInstance().level) {
         int i;
         if (ghosts < 128) {
            i = ghosts++;
         } else {
            i = 0;
            COUNTS[3]++;
         }

         GID[i] = id;
         GKIND[i] = kind;
         GX[i] = x;
         GY[i] = y;
         GZ[i] = z;
         GVX[i] = vx;
         GVY[i] = vy;
         GVZ[i] = vz;
         GT0[i] = t0;
         GSHOWN[i] = shown;
         GCLOCK[i] = clock;
         GLAUNCH[i] = launch;
         GSPEED[i] = speed;
         GFLOOR[i] = Math.max(level.getHeight(Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z)), level.getSeaLevel());
         COUNTS[2]++;
      }
   }

   static void revived(long id) {
      for (int i = 0; i < ghosts; i++) {
         if (GID[i] == id) {
            removeGhost(i);
            return;
         }
      }
   }

   private static void removeGhost(int i) {
      int last = --ghosts;
      if (i != last) {
         GID[i] = GID[last];
         GKIND[i] = GKIND[last];
         GX[i] = GX[last];
         GY[i] = GY[last];
         GZ[i] = GZ[last];
         GVX[i] = GVX[last];
         GVY[i] = GVY[last];
         GVZ[i] = GVZ[last];
         GT0[i] = GT0[last];
         GSHOWN[i] = GSHOWN[last];
         GCLOCK[i] = GCLOCK[last];
         GLAUNCH[i] = GLAUNCH[last];
         GSPEED[i] = GSPEED[last];
         GFLOOR[i] = GFLOOR[last];
      }
   }

   private static void ghosts(double clock) {
      for (int i = 0; i < ghosts; i++) {
         double t = GSHOWN[i] + (clock - GCLOCK[i]) / 20.0;
         double dt = t - GT0[i];
         double flown = t - GLAUNCH[i];
         TracerClient.Kind k = TracerClient.Kind.ALL[GKIND[i]];
         double x = GX[i] + GVX[i] * dt;
         double y = GY[i] + GVY[i] * dt - 4.905 * dt * dt;
         double z = GZ[i] + GVZ[i] * dt;
         int ground = level.getHeight(Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z));
         if (!(flown > k.burn) && !(dt > 8.0) && !(Math.max((double)ground, ground <= level.getMinBuildHeight() ? GFLOOR[i] : ground) > y)) {
            double vx = GVX[i];
            double vy = GVY[i] - 9.81 * dt;
            double vz = GVZ[i];
            double v = Math.sqrt(vx * vx + vy * vy + vz * vz);
            if (!(v < 1.0)) {
               add(GKIND[i], GID[i], x, y, z, vx / v, vy / v, vz / v, flown, GSPEED[i]);
            }
         } else {
            removeGhost(i--);
         }
      }
   }

   static void hit(byte kind, boolean explosive, double x, double y, double z) {
      if (kind >= 0 && level != null) {
         TracerClient.Kind k = TracerClient.Kind.ALL[kind];
         if (!(k.flash <= 0.0) && (k == TracerClient.Kind.TANK || explosive)) {
            flash(x, y, z, k.flash, false);
         }
      }
   }

   private static int flash(double x, double y, double z, double size, boolean ball) {
      int i = flashNext;
      flashNext = (flashNext + 1) % 32;
      FX[i] = x;
      FY[i] = y;
      FZ[i] = z;
      FSIZE[i] = size;
      FBALL[i] = ball;
      FSEED[i] = RANDOM.nextInt();
      FCLOCK[i] = clock(Minecraft.getInstance().getFrameTime());
      COUNTS[4]++;
      return i;
   }

   public static void armorHit(MountedWeapons.Effect effect) {
      if (ARMOR_FX && checkLevel() && effect.hit() != null) {
         HumveeWeaponSystem.Weapon weapon = HumveeWeaponSystem.Weapon.byId(effect.weapon());
         if (weapon != HumveeWeaponSystem.Weapon.TOW && weapon != HumveeWeaponSystem.Weapon.SMOKE) {
            if (effect.small() && bulletPuff) {
               bulletHit(effect);
            } else {
               int known = gunOf(effect.projectile());
               TracerClient.Kind var10000;
               if (known >= 0) {
                  var10000 = TracerClient.Kind.ALL[known];
               } else if (effect.heavy()) {
                  var10000 = TracerClient.Kind.TANK;
               } else {
                  switch (weapon) {
                     case M2:
                     case DSHK:
                     case KPVT:
                        var10000 = TracerClient.Kind.HMG;
                        break;
                     case PKT:
                        var10000 = TracerClient.Kind.RIFLE;
                        break;
                     case S60_HE:
                     case S60_AP:
                        var10000 = TracerClient.Kind.CANNON57;
                        break;
                     default:
                        var10000 = TracerClient.Kind.CANNON;
                  }
               }

               TracerClient.Kind k = var10000;
               if (known < 0) {
                  COUNTS[10]++;
               }

               if (k.sparks > 0) {
                  COUNTS[9]++;
                  Vec3 n = effect.normal() == null ? Vec3.ZERO : new Vec3(effect.normal().x(), effect.normal().y(), effect.normal().z());
                  double nl = n.length();
                  if (nl > 1.0E-6) {
                     n = n.scale(1.0 / nl);
                  } else {
                     n = new Vec3(0.0, 1.0, 0.0);
                  }

                  double hx = effect.hit().x();
                  double hy = effect.hit().y();
                  double hz = effect.hit().z();
                  Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
                  double d = Math.sqrt(
                     (hx - camera.x) * (hx - camera.x)
                        + (hy - camera.y) * (hy - camera.y)
                        + (hz - camera.z) * (hz - camera.z)
                  );
                  if (!(d > 2000.0)) {
                     boolean explosive = effect.explosive();
                     double size = k.ball > 0.0 ? k.ball * (explosive ? 1.15 : 1.0) : 0.35;
                     double bx = hx + n.x * size * 0.35;
                     double by = hy + n.y * size * 0.35;
                     double bz = hz + n.z * size * 0.35;
                     double now = clock(Minecraft.getInstance().getFrameTime());
                     int same = -1;

                     for (int i = 0; i < 32; i++) {
                        if ((now - FCLOCK[i]) / 20.0 < 0.15 && sq(FX[i] - hx) + sq(FY[i] - hy) + sq(FZ[i] - hz) < 9.0) {
                           same = i;
                           break;
                        }
                     }

                     if (same >= 0) {
                        FX[same] = bx;
                        FY[same] = by;
                        FZ[same] = bz;
                        FSIZE[same] = Math.max(FSIZE[same], size);
                        FBALL[same] = k.ball > 0.0;
                     } else {
                        flash(bx, by, bz, size, k.ball > 0.0);
                     }

                     int sparks = (int)Math.round(k.sparks * (explosive ? 0.8 : 1.0) * particleShare() * Mth.clamp(120.0 / Math.max(d, 1.0), 0.25, 1.0));
                     ivf.physics.math.Vec3 v = effect.velocity();
                     double vx = v == null ? 0.0 : v.x();
                     double vy = v == null ? 0.0 : v.y();
                     double vz = v == null ? 0.0 : v.z();
                     double vl = Math.sqrt(vx * vx + vy * vy + vz * vz);
                     double rx = n.x;
                     double ry = n.y;
                     double rz = n.z;
                     if (vl > 1.0) {
                        vx /= vl;
                        vy /= vl;
                        vz /= vl;
                        double dot = vx * n.x + vy * n.y + vz * n.z;
                        rx = vx - 2.0 * dot * n.x;
                        ry = vy - 2.0 * dot * n.y;
                        rz = vz - 2.0 * dot * n.z;
                     }

                     double fast = k == TracerClient.Kind.TANK ? 34.0 : (k == TracerClient.Kind.HMG ? 16.0 : 30.0);
                     double slow = k == TracerClient.Kind.TANK ? 7.0 : (k == TracerClient.Kind.HMG ? 3.0 : 5.0);
                     double longest = k == TracerClient.Kind.HMG ? 0.7 : (k == TracerClient.Kind.TANK ? 1.5 : 1.3);
                     double shortest = k == TracerClient.Kind.HMG ? 0.25 : 0.45;
                     int ground = level.getHeight(Types.MOTION_BLOCKING, Mth.floor(hx), Mth.floor(hz));
                     double floor = ground > level.getMinBuildHeight() ? ground : hy - 3.0;

                     for (int s = 0; s < sparks; s++) {
                        boolean ricochet = RANDOM.nextDouble() < 0.35;
                        double ux = RANDOM.nextGaussian();
                        double uy = RANDOM.nextGaussian();
                        double uz = RANDOM.nextGaussian();
                        double ul = Math.sqrt(ux * ux + uy * uy + uz * uz) + 1.0E-9;
                        ux /= ul;
                        uy /= ul;
                        uz /= ul;
                        double ax;
                        double ay;
                        double az;
                        if (ricochet) {
                           ax = rx + ux * 0.55;
                           ay = ry + uy * 0.55 + 0.15;
                           az = rz + uz * 0.55;
                        } else {
                           ax = n.x * 0.7 + ux;
                           ay = n.y * 0.7 + uy + 0.3;
                           az = n.z * 0.7 + uz;
                        }

                        double al = Math.sqrt(ax * ax + ay * ay + az * az) + 1.0E-9;
                        double speed = slow + (fast - slow) * Math.pow(RANDOM.nextDouble(), 1.6);
                        throwSpark(
                           (byte)0,
                           hx + n.x * 0.08,
                           hy + n.y * 0.08,
                           hz + n.z * 0.08,
                           ax / al * speed,
                           ay / al * speed,
                           az / al * speed,
                           -RANDOM.nextDouble() * 0.03,
                           shortest + (longest - shortest) * RANDOM.nextDouble(),
                           2.0,
                           k == TracerClient.Kind.TANK ? 1.3 : (k == TracerClient.Kind.HMG ? 0.75 : 1.0),
                           floor,
                           now
                        );
                     }

                     COUNTS[11] = COUNTS[11] + sparks;
                     VehicleParticleClient.weaponFx(
                        "ivf_armor_hit",
                        effect.hit(),
                        Quat.IDENTITY,
                        ivf.physics.math.Vec3.ZERO,
                        k.smoke,
                        new ivf.physics.math.Vec3(n.x, n.y, n.z),
                        null,
                        Map.of(),
                        0,
                        false
                     );
                     if (k.fire > 0.0 && RANDOM.nextDouble() < k.fire * (explosive ? 1.4 : 1.0)) {
                        fire(
                           hx + n.x * 0.12,
                           hy + n.y * 0.12,
                           hz + n.z * 0.12,
                           k == TracerClient.Kind.TANK ? 1.4 : (k == TracerClient.Kind.CANNON57 ? 1.15 : 1.0),
                           now
                        );
                     }
                  }
               }
            }
         }
      }
   }

   private static void bulletHit(MountedWeapons.Effect effect) {
      double hx = effect.hit().x();
      double hy = effect.hit().y();
      double hz = effect.hit().z();
      Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
      if (!(sq(hx - camera.x) + sq(hy - camera.y) + sq(hz - camera.z) > 25600.0)) {
         ivf.physics.math.Vec3 n = effect.normal();
         double nx = 0.0;
         double ny = 1.0;
         double nz = 0.0;
         if (n != null) {
            double l = Math.sqrt(n.x() * n.x() + n.y() * n.y() + n.z() * n.z());
            if (l > 1.0E-6) {
               nx = n.x() / l;
               ny = n.y() / l;
               nz = n.z() / l;
            }
         }

         VehicleParticleClient.weaponFx(
            "ivf_bullet_puff",
            new ivf.physics.math.Vec3(hx + nx * 0.03, hy + ny * 0.03, hz + nz * 0.03),
            Quat.IDENTITY,
            ivf.physics.math.Vec3.ZERO,
            1.0,
            new ivf.physics.math.Vec3(nx, ny, nz),
            null,
            Map.of(),
            0,
            false
         );
         if (effect.stopped()) {
            ivf.physics.math.Vec3 d = effect.direction();
            double dx = d == null ? -nx : d.x();
            double dy = d == null ? -ny : d.y();
            double dz = d == null ? -nz : d.z();
            double dot = dx * nx + dy * ny + dz * nz;
            double rx = dx - 2.0 * dot * nx;
            double ry = dy - 2.0 * dot * ny;
            double rz = dz - 2.0 * dot * nz;
            double now = clock(Minecraft.getInstance().getFrameTime());
            int ground = level.getHeight(Types.MOTION_BLOCKING, Mth.floor(hx), Mth.floor(hz));
            double floor = ground > level.getMinBuildHeight() ? ground : hy - 3.0;
            int sparks = 2 + RANDOM.nextInt(2);

            for (int s = 0; s < sparks; s++) {
               double ax = rx + RANDOM.nextGaussian() * 0.35 + nx * 0.3;
               double ay = ry + RANDOM.nextGaussian() * 0.35 + ny * 0.3 + 0.1;
               double az = rz + RANDOM.nextGaussian() * 0.35 + nz * 0.3;
               double al = Math.sqrt(ax * ax + ay * ay + az * az) + 1.0E-9;
               double speed = 4.0 + RANDOM.nextDouble() * 5.0;
               throwSpark(
                  (byte)0,
                  hx + nx * 0.04,
                  hy + ny * 0.04,
                  hz + nz * 0.04,
                  ax / al * speed,
                  ay / al * speed,
                  az / al * speed,
                  0.0,
                  0.08 + RANDOM.nextDouble() * 0.12,
                  2.0,
                  0.4,
                  floor,
                  now
               );
            }

            COUNTS[11] = COUNTS[11] + sparks;
         }
      }
   }

   private static double sq(double x) {
      return x * x;
   }

   private static void throwSpark(
      byte kind, double x, double y, double z, double vx, double vy, double vz, double delay, double life, double drag, double size, double floor, double now
   ) {
      int i = sparkNext;
      sparkNext = (sparkNext + 1) % 4096;
      SX[i] = x;
      SY[i] = y;
      SZ[i] = z;
      SVX[i] = vx;
      SVY[i] = vy;
      SVZ[i] = vz;
      SCLOCK[i] = now + delay * 20.0;
      SLIFE[i] = life;
      SDRAG[i] = drag;
      SSIZE[i] = size;
      SFLOOR[i] = floor;
      SKIND[i] = kind;
      if (!SLISTED[i]) {
         SLISTED[i] = true;
         SACTIVE[sparkActive++] = i;
      }

      sparksUntil = Math.max(sparksUntil, SCLOCK[i] + life * 20.0);
   }

   private static double particleShare() {
      return switch ((ParticleStatus)Minecraft.getInstance().options.particles().get()) {
         case ALL -> 1.0;
         case DECREASED -> 0.5;
         case MINIMAL -> 0.2;
         default -> throw new IncompatibleClassChangeError();
      };
   }

   private static double cameraDistance(double x, double y, double z) {
      Vec3 c = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
      return Math.sqrt(sq(x - c.x) + sq(y - c.y) + sq(z - c.z));
   }

   private static double floorAt(double x, double z, double fallback) {
      int ground = level.getHeight(Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z));
      return ground > level.getMinBuildHeight() ? ground : fallback;
   }

   public static void detonation(double x, double y, double z, double radius) {
      detonation(x, y, z, radius, 1.0);
   }

   public static void detonation(double x, double y, double z, double radius, double emberShare) {
      detonation(x, y, z, radius, emberShare, true);
   }

   public static void embers(double x, double y, double z, double radius, double emberShare) {
      detonation(x, y, z, radius, emberShare, false);
   }

   private static void detonation(double x, double y, double z, double radius, double emberShare, boolean ball) {
      if (checkLevel()) {
         double d = cameraDistance(x, y, z);
         if (!(d > 4000.0)) {
            double now = clock(Minecraft.getInstance().getFrameTime());
            double floor = floorAt(x, z, y - 2.0);
            double cy = Math.max(y, floor + radius * 0.45);
            if (ball) {
               int b = blastNext;
               blastNext = (blastNext + 1) % 8;
               BX[b] = x;
               BY[b] = cy;
               BZ[b] = z;
               BRADIUS[b] = radius;
               BCLOCK[b] = now;
               BSEED[b] = RANDOM.nextInt();
            }

            COUNTS[13]++;
            screenFlash(x, cy, z, radius, d, now);
            if (!(d > 2000.0)) {
               double share = particleShare() * Mth.clamp(150.0 / Math.max(d, 1.0), 0.3, 1.0);
               int streaks = (int)Math.round(radius * 36.0 * share);
               int embers = (int)Math.round(radius * 80.0 * share * emberShare);

               for (int s = 0; s < streaks; s++) {
                  double ux = RANDOM.nextGaussian();
                  double uy = Math.abs(RANDOM.nextGaussian()) * 0.9 - 0.15;
                  double uz = RANDOM.nextGaussian();
                  double ul = Math.sqrt(ux * ux + uy * uy + uz * uz) + 1.0E-9;
                  ux /= ul;
                  uy /= ul;
                  uz /= ul;
                  double speed = 22.0 + 40.0 * Math.pow(RANDOM.nextDouble(), 1.4);
                  double r0 = radius * 0.25 * RANDOM.nextDouble();
                  throwSpark(
                     (byte)1,
                     x + ux * r0,
                     cy + uy * r0,
                     z + uz * r0,
                     ux * speed,
                     uy * speed,
                     uz * speed,
                     RANDOM.nextDouble() * 0.08,
                     0.5 + 0.8 * RANDOM.nextDouble(),
                     1.3,
                     1.2 + 0.6 * RANDOM.nextDouble(),
                     floor,
                     now
                  );
               }

               for (int s = 0; s < embers; s++) {
                  double ux = RANDOM.nextGaussian();
                  double uy = RANDOM.nextGaussian();
                  double uz = RANDOM.nextGaussian();
                  double ul = Math.sqrt(ux * ux + uy * uy + uz * uz) + 1.0E-9;
                  ux /= ul;
                  uy /= ul;
                  uz /= ul;
                  double r0 = radius * 0.6 * Math.cbrt(RANDOM.nextDouble());
                  double speed = 4.0 + 18.0 * RANDOM.nextDouble();
                  throwSpark(
                     (byte)2,
                     x + ux * r0,
                     cy + uy * r0 * 0.8 + radius * 0.1,
                     z + uz * r0,
                     ux * speed,
                     uy * speed * 0.6 + 3.0 + 5.0 * RANDOM.nextDouble(),
                     uz * speed,
                     RANDOM.nextDouble() * 0.6,
                     2.5 + 2.5 * RANDOM.nextDouble(),
                     1.8 + 0.8 * RANDOM.nextDouble(),
                     0.8 + 0.5 * RANDOM.nextDouble(),
                     floor,
                     now
                  );
               }

               COUNTS[11] = COUNTS[11] + (streaks + embers);
               COUNTS[14] = COUNTS[14] + embers;
               int fires = 2 + (int)Math.round(radius / 3.0);

               for (int f = 0; f < fires; f++) {
                  double fx = x + (RANDOM.nextDouble() - 0.5) * radius * 0.5;
                  double fz = z + (RANDOM.nextDouble() - 0.5) * radius * 0.5;
                  fire(
                     fx,
                     floorAt(fx, fz, floor) + 0.3,
                     fz,
                     Math.min(2.6, 0.9 + radius * 0.17) * (0.8 + 0.4 * RANDOM.nextDouble()),
                     now,
                     14.0 + 10.0 * RANDOM.nextDouble(),
                     false
                  );
               }
            }
         }
      }
   }

   public static void cookOffBurst(double x, double y, double z, double radius) {
      if (checkLevel()) {
         double d = cameraDistance(x, y, z);
         if (!(d > 2000.0)) {
            double now = clock(Minecraft.getInstance().getFrameTime());
            double floor = floorAt(x, z, y - 3.0);
            flash(x, y, z, Math.max(0.7, radius * 0.24), true);
            double share = particleShare() * Mth.clamp(120.0 / Math.max(d, 1.0), 0.25, 1.0);
            int sparks = (int)Math.round(radius * 16.0 * share);
            int streaks = (int)Math.round(radius * 3.0 * share);

            for (int s = 0; s < sparks + streaks; s++) {
               boolean streak = s >= sparks;
               double ux = RANDOM.nextGaussian() * 0.6;
               double uy = Math.abs(RANDOM.nextGaussian()) + 0.4;
               double uz = RANDOM.nextGaussian() * 0.6;
               double ul = Math.sqrt(ux * ux + uy * uy + uz * uz) + 1.0E-9;
               ux /= ul;
               uy /= ul;
               uz /= ul;
               double speed = streak ? 18.0 + 22.0 * RANDOM.nextDouble() : 6.0 + 22.0 * Math.pow(RANDOM.nextDouble(), 1.5);
               throwSpark(
                  (byte)(streak ? 1 : 0),
                  x,
                  y,
                  z,
                  ux * speed,
                  uy * speed,
                  uz * speed,
                  -RANDOM.nextDouble() * 0.03,
                  streak ? 0.4 + 0.5 * RANDOM.nextDouble() : 0.5 + 0.7 * RANDOM.nextDouble(),
                  streak ? 1.5 : 2.0,
                  1.1,
                  floor,
                  now
               );
            }

            COUNTS[11] = COUNTS[11] + (sparks + streaks);
            COUNTS[15]++;
         }
      }
   }

   public static void cookOffBurning(double x, double y, double z, double size) {
      if (checkLevel()) {
         double now = clock(Minecraft.getInstance().getFrameTime());
         keepFire(x, y, z, size, now);
         if (!(RANDOM.nextDouble() > 0.35) && !(cameraDistance(x, y, z) > 250.0)) {
            double floor = floorAt(x, z, y - 3.0);
            int n = 2 + RANDOM.nextInt(4);

            for (int s = 0; s < n; s++) {
               double ux = RANDOM.nextGaussian() * 0.5;
               double uy = Math.abs(RANDOM.nextGaussian()) + 0.5;
               double uz = RANDOM.nextGaussian() * 0.5;
               double ul = Math.sqrt(ux * ux + uy * uy + uz * uz) + 1.0E-9;
               double speed = 3.0 + 9.0 * RANDOM.nextDouble();
               throwSpark(
                  (byte)0,
                  x + (RANDOM.nextDouble() - 0.5) * 0.4,
                  y,
                  z + (RANDOM.nextDouble() - 0.5) * 0.4,
                  ux / ul * speed,
                  uy / ul * speed,
                  uz / ul * speed,
                  0.0,
                  0.3 + 0.5 * RANDOM.nextDouble(),
                  2.4,
                  0.9,
                  floor,
                  now
               );
            }

            COUNTS[11] = COUNTS[11] + n;
         }
      }
   }

   private static void keepFire(double x, double y, double z, double size, double now) {
      for (int i = 0; i < 128; i++) {
         if (!(RLIFE[i] <= 0.0)) {
            double age = (now - RCLOCK[i]) / 20.0;
            if (!(age >= RLIFE[i]) && sq(RNX[i] - x) + sq(RNY[i] - y) + sq(RNZ[i] - z) < 2.25) {
               RLIFE[i] = Math.max(RLIFE[i], age + 1.5);
               RSIZE[i] = Math.max(RSIZE[i], size);
               return;
            }
         }
      }

      fire(x, y, z, size, now, 1.5, true);
   }

   private static void screenFlash(double x, double y, double z, double radius, double d, double now) {
      double strength = Mth.clamp(1.15 - d / (radius * 45.0), 0.0, 1.0);
      if (!(strength <= 0.0)) {
         Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
         Vec3 from = camera.getPosition();
         Vector3f look = camera.getLookVector();
         double facing = d < 1.0 ? 1.0 : (look.x() * (x - from.x) + look.y() * (y - from.y) + look.z() * (z - from.z)) / d;
         strength *= Mth.clamp(0.3 + 0.7 * facing, 0.15, 1.0);
         if (d > 2.0 && level.clip(new ClipContext(from, new Vec3(x, y, z), Block.VISUAL, Fluid.NONE, (Entity)null)).getType() == Type.BLOCK) {
            strength *= 0.35;
         }

         strength *= 0.92;
         if (strength > screenPeak * screenShape((now - screenClock) / 20.0)) {
            screenPeak = strength;
            screenClock = now;
            screenShown = false;
         }
      }
   }

   private static double screenShape(double age) {
      return age < 0.0 || age >= 0.2 ? 0.0 : (age < 0.025 ? age / 0.025 : Math.pow(1.0 - (age - 0.025) / 0.17500000000000002, 1.6));
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void screen(RenderTickEvent event) {
      if (event.phase == Phase.END && !(screenPeak <= 0.0)) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level == null || mc.level != level) {
            screenPeak = 0.0;
         } else if (!mc.isPaused()) {
            double age = (clock(event.renderTickTime) - screenClock) / 20.0;
            if (age >= 0.2) {
               if (screenShown) {
                  screenPeak = 0.0;
                  return;
               }

               age = 0.07;
            }

            int alpha = (int)(255.0 * screenPeak * screenShape(age));
            if (alpha >= 3) {
               screenShown = true;
               mc.getMainRenderTarget().bindWrite(true);
               RenderSystem.backupProjectionMatrix();
               RenderSystem.setProjectionMatrix(SCREEN, VertexSorting.ORTHOGRAPHIC_Z);
               PoseStack view = RenderSystem.getModelViewStack();
               view.pushPose();
               view.setIdentity();
               RenderSystem.applyModelViewMatrix();

               try {
                  RenderSystem.disableDepthTest();
                  RenderSystem.disableCull();
                  RenderSystem.enableBlend();
                  RenderSystem.defaultBlendFunc();
                  RenderSystem.setShader(GameRenderer::getPositionColorShader);
                  Tesselator tesselator = Tesselator.getInstance();
                  BufferBuilder b = tesselator.getBuilder();
                  b.begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
                  b.vertex(0.0, 0.0, 0.0).color(255, 246, 224, alpha).endVertex();
                  b.vertex(0.0, 1.0, 0.0).color(255, 246, 224, alpha).endVertex();
                  b.vertex(1.0, 1.0, 0.0).color(255, 246, 224, alpha).endVertex();
                  b.vertex(1.0, 0.0, 0.0).color(255, 246, 224, alpha).endVertex();
                  tesselator.end();
                  COUNTS[16]++;
               } finally {
                  RenderSystem.disableBlend();
                  RenderSystem.enableCull();
                  RenderSystem.enableDepthTest();
                  view.popPose();
                  RenderSystem.applyModelViewMatrix();
                  RenderSystem.restoreProjectionMatrix();
               }
            }
         }
      }
   }

   private static void fire(double x, double y, double z, double size, double now) {
      for (int i = 0; i < 128; i++) {
         if (RLIFE[i] > 0.0 && sq(RX[i] - x) + sq(RY[i] - y) + sq(RZ[i] - z) < 0.64 && (now - RCLOCK[i]) / 20.0 < RLIFE[i]) {
            RLIFE[i] = Math.max(RLIFE[i], (now - RCLOCK[i]) / 20.0 + 5.0 + 4.0 * RANDOM.nextDouble());
            RSIZE[i] = Math.min(1.6, RSIZE[i] + 0.15);
            return;
         }
      }

      fire(x, y, z, size * (0.8 + 0.4 * RANDOM.nextDouble()), now, 5.0 + 6.0 * RANDOM.nextDouble(), true);
   }

   private static int fire(double x, double y, double z, double size, double now, double life, boolean attach) {
      int i = fireNext;
      fireNext = (fireNext + 1) % 128;
      fires = Math.min(128, fires + 1);
      RX[i] = x;
      RY[i] = y;
      RZ[i] = z;
      RNX[i] = x;
      RNY[i] = y;
      RNZ[i] = z;
      RCLOCK[i] = now;
      RLIFE[i] = life;
      RSIZE[i] = size;
      RSMOKE[i] = now + 10.0 + RANDOM.nextDouble() * 10.0;
      RGROUND[i] = false;
      Entity on = null;
      double best = 36.0;
      if (attach) {
         for (Entity e : level.getEntities(
            (Entity)null, new AABB(x - 6.0, y - 6.0, z - 6.0, x + 6.0, y + 6.0, z + 6.0), ex -> ex instanceof Bmp2Entity || ex instanceof HumveeEntity
         )) {
            double dd = e.distanceToSqr(x, y, z);
            if (dd < best) {
               best = dd;
               on = e;
            }
         }
      }

      RENTITY[i] = on == null ? -1 : on.getId();
      if (on != null) {
         REX[i] = on.getX();
         REY[i] = on.getY();
         REZ[i] = on.getZ();
      }

      COUNTS[12]++;
      return i;
   }

   public static void groundFires(double x, double y, double z, double radius, double seconds) {
      if (checkLevel() && !(seconds <= 1.0) && !(cameraDistance(x, y, z) > 2000.0)) {
         double now = clock(Minecraft.getInstance().getFrameTime());
         double floor = groundUnder(x, y + 0.3, z);
         if (!Double.isNaN(floor)) {
            int renewed = 0;

            for (int i = 0; i < 128; i++) {
               if (!(RLIFE[i] <= 0.0) && RGROUND[i]) {
                  double age = (now - RCLOCK[i]) / 20.0;
                  if (!(age >= RLIFE[i]) && sq(RX[i] - x) + sq(RZ[i] - z) <= radius * radius && Math.abs(RY[i] - floor) < 3.0) {
                     RLIFE[i] = Math.max(RLIFE[i], age + seconds * (0.8 + 0.2 * RANDOM.nextDouble()));
                     renewed++;
                  }
               }
            }

            if (renewed < 3) {
               for (int f = 0; f < 7; f++) {
                  double a = RANDOM.nextDouble() * Math.PI * 2.0;
                  double r = radius * 0.95 * Math.sqrt(RANDOM.nextDouble());
                  double fx = x + Math.cos(a) * r;
                  double fz = z + Math.sin(a) * r;
                  double ground = groundUnder(fx, floor + 1.5, fz);
                  if (!Double.isNaN(ground) && !(Math.abs(ground - floor) > 2.5)) {
                     double delay = RANDOM.nextDouble() * 0.8;
                     int ix = fire(
                        fx,
                        ground + 0.2,
                        fz,
                        2.1 * (0.75 + 0.5 * RANDOM.nextDouble()),
                        now + delay * 20.0,
                        seconds * (0.8 + 0.2 * RANDOM.nextDouble()) - delay,
                        false
                     );
                     RGROUND[ix] = true;
                     RSMOKE[ix] = now + delay * 20.0;
                  }
               }
            }
         }
      }
   }

   private static double groundUnder(double x, double y, double z) {
      POS.set(Mth.floor(x), Mth.floor(y), Mth.floor(z));
      int k = 0;

      while (k <= 3) {
         BlockState state = level.getBlockState(POS);
         if (!state.getFluidState().isEmpty()) {
            return Double.NaN;
         }

         VoxelShape shape = state.getCollisionShape(level, POS);
         if (!shape.isEmpty()) {
            return POS.getY() + shape.max(Axis.Y);
         }

         k++;
         POS.move(0, -1, 0);
      }

      return Double.NaN;
   }

   private static double clock(float partial) {
      return level == null ? 0.0 : (float)level.getGameTime() + partial;
   }

   private static boolean checkLevel() {
      ClientLevel current = Minecraft.getInstance().level;
      if (current != level) {
         level = current;
         count = 0;
         farIndex = -1;
         ghosts = 0;
         pending = false;
         sparksUntil = -1.0E9;
         fires = 0;
         screenPeak = 0.0;

         for (int i = 0; i < 32; i++) {
            FCLOCK[i] = -1.0E9;
         }

         for (int i = 0; i < 8; i++) {
            BCLOCK[i] = -1.0E9;
         }

         for (int i = 0; i < 12; i++) {
            JCLOCK[i] = -1.0E9;
         }

         motors = 0;

         for (int i = 0; i < 4096; i++) {
            SLIFE[i] = 0.0;
            SLISTED[i] = false;
         }

         sparkActive = 0;

         for (int i = 0; i < 128; i++) {
            RLIFE[i] = 0.0;
         }
      }

      return level != null;
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void render(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_WEATHER) {
         soft(event);
      } else if (event.getStage() == Stage.AFTER_ENTITIES) {
         frame++;
         if (!checkLevel()) {
            count = 0;
            pending = false;
         } else {
            long start = System.nanoTime();
            boolean keep = false;
            boolean drew = false;

            try {
               double clock = clock(event.getPartialTick());
               if (ghosts > 0) {
                  ghosts(clock);
               }

               if (count != 0 || effects(clock)) {
                  drew = true;
                  keep = draw(event, clock);
                  return;
               }
            } finally {
               if (drew) {
                  spent(start);
               }

               if (!keep) {
                  count = 0;
                  farIndex = -1;
                  motors = 0;
               }
            }
         }
      }
   }

   private static void spent(long start) {
      COUNTS[5]++;
      long spent = System.nanoTime() - start;
      COUNTS[6] = COUNTS[6] + spent;
      COUNTS[8] = Math.max(COUNTS[8], spent);
      COUNTS[7] = Math.max(COUNTS[7], (long)count);
   }

   private static boolean effects(double clock) {
      if (!(clock < sparksUntil) && fires <= 0 && motors <= 0) {
         for (int i = 0; i < 12; i++) {
            if ((clock - JCLOCK[i]) / 20.0 < 0.8) {
               return true;
            }
         }

         for (int ix = 0; ix < 32; ix++) {
            if ((clock - FCLOCK[ix]) / 20.0 < 0.55) {
               return true;
            }
         }

         for (int ixx = 0; ixx < 8; ixx++) {
            if ((clock - BCLOCK[ixx]) / 20.0 < 4.0) {
               return true;
            }
         }

         return false;
      } else {
         return true;
      }
   }

   private static void soft(RenderLevelStageEvent event) {
      if (pending) {
         pending = false;
         long start = System.nanoTime();

         try {
            if (level != null && level == Minecraft.getInstance().level) {
               Vec3 at = event.getCamera().getPosition();
               cx = at.x;
               cy = at.y;
               cz = at.z;
               SOFT_POSE.set(RenderSystem.getModelViewMatrix()).invert().mul(HOT_VIEW).mul(HOT_POSE);
               pose = SOFT_POSE;
               normal = HOT_NORMAL;
               BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
               emit(buffers.getBuffer(ProjectileRenderTypes.tracerSoft()), 1, 0, clock(event.getPartialTick()));
               buffers.endBatch(ProjectileRenderTypes.tracerSoft());
               return;
            }
         } finally {
            long spent = System.nanoTime() - start;
            COUNTS[6] = COUNTS[6] + spent;
            count = 0;
            farIndex = -1;
            motors = 0;
         }
      }
   }

   private static boolean hot(int layer) {
      return layer != 0 && layer != 1 && layer != 6 && layer != 11;
   }

   private static boolean draw(RenderLevelStageEvent event, double clock) {
      Minecraft mc = Minecraft.getInstance();
      Camera camera = event.getCamera();
      Vec3 at = camera.getPosition();
      cx = at.x;
      cy = at.y;
      cz = at.z;
      pose = event.getPoseStack().last().pose();
      normal = event.getPoseStack().last().normal();
      pixel = AtgmClient.pixel();
      pack = IrisCompat.shaderPackInUse();
      skyDarken = skyDarken(event.getPartialTick());

      for (int i = 0; i < count; i++) {
         DARK[i] = dark(X[i], Y[i], Z[i]);
      }

      firePositions(event.getPartialTick());
      BufferSource buffers = mc.renderBuffers().bufferSource();
      COUNTS[0] = COUNTS[0] + count;
      if (!pack) {
         float fogStart = RenderSystem.getShaderFogStart();
         float fogEnd = RenderSystem.getShaderFogEnd();
         if (fogEnd >= 48.0F && fogEnd < 5000.0F) {
            RenderSystem.setShaderFogEnd(5000.0F);
         }

         try {
            emit(buffers.getBuffer(ProjectileRenderTypes.tracer()), 0, -1, clock);
            buffers.endBatch(ProjectileRenderTypes.tracer());
         } finally {
            RenderSystem.setShaderFogStart(fogStart);
            RenderSystem.setShaderFogEnd(fogEnd);
         }

         return false;
      } else {
         emit(buffers.getBuffer(ProjectileRenderTypes.tracerHot()), 0, 1, clock);
         buffers.endBatch(ProjectileRenderTypes.tracerHot());
         if (!SOFT) {
            return false;
         } else {
            HOT_POSE.set(pose);
            HOT_NORMAL.set(normal);
            HOT_VIEW.set(RenderSystem.getModelViewMatrix());
            pending = true;
            return true;
         }
      }
   }

   private static double dark(double x, double y, double z) {
      POS.set(Mth.floor(x), Mth.floor(y), Mth.floor(z));
      double sky = Math.max(0.0, (level.getBrightness(LightLayer.SKY, POS) - 15 * skyDarken / 11.0) / 15.0);
      double block = level.getBrightness(LightLayer.BLOCK, POS) / 15.0;
      return smooth(1.0 - Math.max(sky, block * 0.7));
   }

   private static void firePositions(float partial) {
      if (fires != 0) {
         double now = clock(partial);
         int alive = 0;

         for (int i = 0; i < 128; i++) {
            if (!(RLIFE[i] <= 0.0)) {
               if ((now - RCLOCK[i]) / 20.0 >= RLIFE[i]) {
                  RLIFE[i] = 0.0;
               } else {
                  alive++;
                  double x = RX[i];
                  double y = RY[i];
                  double z = RZ[i];
                  if (RENTITY[i] >= 0) {
                     Entity e = level.getEntity(RENTITY[i]);
                     if (e != null && !e.isRemoved()) {
                        x += Mth.lerp(partial, e.xOld, e.getX()) - REX[i];
                        y += Mth.lerp(partial, e.yOld, e.getY()) - REY[i];
                        z += Mth.lerp(partial, e.zOld, e.getZ()) - REZ[i];
                     }
                  }

                  RNX[i] = x;
                  RNY[i] = y;
                  RNZ[i] = z;
                  RDARK[i] = dark(x, y, z);
                  if (now >= RSMOKE[i] && RGROUND[i]) {
                     RSMOKE[i] = now + 9.0 * (0.7 + 0.6 * RANDOM.nextDouble());
                     VehicleParticleClient.weaponFx(
                        "ivf_ground_fire",
                        new ivf.physics.math.Vec3(x, y, z),
                        Quat.IDENTITY,
                        ivf.physics.math.Vec3.ZERO,
                        RSIZE[i],
                        ivf.physics.math.Vec3.Y,
                        null,
                        Map.of(),
                        0,
                        false
                     );
                  } else if (now >= RSMOKE[i]) {
                     RSMOKE[i] = now + 12.0 + RANDOM.nextDouble() * 10.0;
                     VehicleParticleClient.weaponFx(
                        "ivf_armor_fire_smoke",
                        new ivf.physics.math.Vec3(x, y + 0.15, z),
                        Quat.IDENTITY,
                        ivf.physics.math.Vec3.ZERO,
                        RSIZE[i],
                        ivf.physics.math.Vec3.Y,
                        null,
                        Map.of(),
                        0,
                        false
                     );
                  }
               }
            }
         }

         fires = alive;
      }
   }

   private static void emit(VertexConsumer b, int format, int group, double clock) {
      double seconds = clock / 20.0;
      pulled = pack && group == 0;
      dimByColour = pack;

      for (int i = 0; i < count; i++) {
         TracerClient.Kind k = TracerClient.Kind.ALL[KIND[i]];
         double d = DIST[i];
         double dark = DARK[i];
         double fade = FADE[i] * k.light;
         double flicker = 0.9 + 0.1 * Math.sin(seconds * 43.0 + SEED[i] % 1000);
         double core = Math.max(k.core, d * pixel * k.pixels);
         double x = X[i] - cx;
         double y = Y[i] - cy;
         double z = Z[i] - cz;
         if (want(0, group)) {
            double halo = Math.max(core * (1.5 + 3.2 * dark), d * pixel * (1.5 + 3.0 * dark) * k.pixels);
            int a = (int)(fade * flicker * (25.0 + 140.0 * dark));
            if (a > 2) {
               sprite(
                  b,
                  format,
                  0,
                  x,
                  y,
                  z,
                  halo,
                  0.0,
                  255,
                  RED ? (int)(78.0 - 30.0 * dark) : (int)(170.0 - 65.0 * dark),
                  RED ? (int)(44.0 - 22.0 * dark) : (int)(90.0 - 55.0 * dark),
                  a
               );
            }
         }

         if (d < 500.0 && TAIL[i] > 0.3) {
            if (d < 150.0 && want(1, group)) {
               ribbon(
                  b,
                  format,
                  0,
                  x,
                  y,
                  z,
                  DX[i],
                  DY[i],
                  DZ[i],
                  TAIL[i] * (0.45 + 0.75 * dark),
                  core * (0.45 + 0.45 * dark),
                  255,
                  RED ? (int)(66.0 - 22.0 * dark) : (int)(150.0 - 40.0 * dark),
                  RED ? (int)(34.0 - 16.0 * dark) : (int)(60.0 - 30.0 * dark),
                  (int)(fade * (90.0 + 130.0 * dark))
               );
            }

            if (want(2, group)) {
               ribbon(
                  b,
                  format,
                  2,
                  x,
                  y,
                  z,
                  DX[i],
                  DY[i],
                  DZ[i],
                  TAIL[i] * (0.75 + 0.25 * dark),
                  Math.max(core * 0.4, d * pixel * (pack ? 1.4 : 0.9)),
                  255,
                  RED ? 112 : 238,
                  RED ? 84 : 190,
                  (int)(fade * 230.0)
               );
            }
         }

         if (want(3, group)) {
            sprite(b, format, 0, x, y, z, core * (RED ? 1.1 : 1.0), 0.0, 255, RED ? 46 : 205, RED ? 28 : 115, (int)(fade * 235.0));
         }

         if (want(4, group)) {
            sprite(b, format, 0, x, y, z, core * 0.5, 0.0, 255, RED ? 178 : 250, RED ? 152 : 232, (int)(fade * 255.0));
         }
      }

      for (int i = 0; i < 32; i++) {
         double age = (clock - FCLOCK[i]) / 20.0;
         if (!(age < 0.0) && !(age >= 0.55)) {
            double xx = FX[i] - cx;
            double yx = FY[i] - cy;
            double zx = FZ[i] - cz;
            double dx = Math.sqrt(xx * xx + yx * yx + zx * zx);
            double size = FSIZE[i];
            if (!FBALL[i]) {
               if (!(age >= 0.45)) {
                  if (want(6, group)) {
                     sprite(
                        b,
                        format,
                        0,
                        xx,
                        yx,
                        zx,
                        Math.max(size * 1.7, dx * pixel * 14.0),
                        0.0,
                        255,
                        140,
                        50,
                        (int)(220.0 * (1.0 - age / 0.45) * (1.0 - age / 0.45))
                     );
                  }

                  if (age < 0.12 && want(5, group)) {
                     hotSprite(
                        b,
                        format,
                        0,
                        xx,
                        yx,
                        zx,
                        Math.max(size * (0.7 + 0.6 * age / 0.12), dx * pixel * 8.0),
                        0.0,
                        255,
                        248,
                        225,
                        (int)(255.0 * (1.0 - age / 0.12))
                     );
                  }
               }
            } else {
               double turn = (FSEED[i] & 1023) / 1023.0 * Math.PI * 2.0;
               if (want(6, group)) {
                  sprite(
                     b,
                     format,
                     0,
                     xx,
                     yx,
                     zx,
                     Math.max(size * 1.9, dx * pixel * 16.0),
                     0.0,
                     255,
                     135,
                     45,
                     (int)(230.0 * (1.0 - age / 0.55) * (1.0 - age / 0.55))
                  );
               }

               double near = Math.max(0.5, (dx - size * 1.3) / Math.max(dx, 0.1));
               xx *= near;
               yx *= near;
               zx *= near;
               size *= near;
               dx *= near;
               if (age < 0.32 && want(8, group)) {
                  hotSprite(
                     b,
                     format,
                     4,
                     xx,
                     yx,
                     zx,
                     Math.max(size * (0.85 - 0.35 * age / 0.32), dx * pixel * 5.0),
                     turn + 1.7,
                     255,
                     (int)(172.0 - 52.0 * age / 0.32),
                     48,
                     (int)(255.0 * (1.0 - age / 0.32))
                  );
               }

               if (age < 0.14 && want(7, group)) {
                  hotSprite(
                     b,
                     format,
                     4,
                     xx,
                     yx,
                     zx,
                     Math.max(size * (0.85 + 0.3 * age / 0.14), dx * pixel * 10.0),
                     turn,
                     255,
                     222,
                     118,
                     (int)(255.0 * Math.sqrt(1.0 - age / 0.14))
                  );
                  double in = Math.max(0.5, (dx - size * 0.35) / Math.max(dx, 0.1));
                  hotSprite(
                     b,
                     format,
                     4,
                     xx * in,
                     yx * in,
                     zx * in,
                     Math.max(size * in * (0.42 + 0.12 * age / 0.14), dx * in * pixel * 5.0),
                     turn + 3.1,
                     255,
                     248,
                     214,
                     (int)(255.0 * (1.0 - age / 0.14))
                  );
               }
            }
         }
      }

      for (int ix = 0; ix < 8; ix++) {
         double age = (clock - BCLOCK[ix]) / 20.0;
         if (age >= 0.0 && age < 4.0) {
            blast(b, format, group, ix, age);
         }
      }

      if (want(8, group) || want(6, group)) {
         rockets(b, format, group, clock);
      }

      if (clock < sparksUntil && want(9, group)) {
         sparks(b, format, clock);
      }

      for (int ixx = 0; ixx < 128 && fires > 0; ixx++) {
         if (!(RLIFE[ixx] <= 0.0)) {
            double age = (clock - RCLOCK[ixx]) / 20.0;
            if (!(age < 0.0) && !(age >= RLIFE[ixx])) {
               double life = Math.min(1.0, Math.min(age / 0.4, (RLIFE[ixx] - age) / 1.5));
               double size = RSIZE[ixx];
               double darkx = RDARK[ixx];
               double xx = RNX[ixx] - cx;
               double yx = RNY[ixx] - cy;
               double zx = RNZ[ixx] - cz;
               double dx = Math.sqrt(xx * xx + yx * yx + zx * zx);
               double nearx = Math.max(0.5, (dx - 0.5 * size) / Math.max(dx, 0.1));
               xx *= nearx;
               yx *= nearx;
               zx *= nearx;
               size *= nearx;
               dx *= nearx;
               double flick = 0.75 + 0.25 * Math.sin(seconds * 31.0 + ixx * 7.3) * Math.sin(seconds * 17.7 + ixx * 3.1);
               if (want(11, group)) {
                  sprite(
                     b,
                     format,
                     0,
                     xx,
                     yx + 0.2 * size,
                     zx,
                     Math.max(size * (0.7 + 0.6 * darkx), dx * pixel * 6.0),
                     0.0,
                     255,
                     120,
                     40,
                     (int)(life * flick * (50.0 + 130.0 * darkx))
                  );
               }

               if (want(10, group)) {
                  hotSprite(
                     b,
                     format,
                     1,
                     xx,
                     yx + 0.12 * size * flick,
                     zx,
                     Math.max(size * 0.26 * flick, dx * pixel * 2.0),
                     seconds * 2.0 + ixx,
                     255,
                     (int)(135.0 + 40.0 * flick),
                     45,
                     (int)(life * 255.0)
                  );
                  hotSprite(b, format, 0, xx, yx + 0.06 * size, zx, Math.max(size * 0.13, dx * pixel * 1.2), 0.0, 255, 225, 150, (int)(life * 240.0));
               }
            }
         }
      }
   }

   public static void launch(double x, double y, double z, double dx, double dy, double dz) {
      launch(x, y, z, dx, dy, dz, 1.0, 4.1);
   }

   public static void launch(double x, double y, double z, double dx, double dy, double dz, double size, double tube) {
      if (checkLevel() && !(cameraDistance(x, y, z) > 2000.0)) {
         double now = clock(Minecraft.getInstance().getFrameTime());
         int i = jetNext;
         jetNext = (jetNext + 1) % 12;
         JX[i] = x;
         JY[i] = y;
         JZ[i] = z;
         JDX[i] = dx;
         JDY[i] = dy;
         JDZ[i] = dz;
         JCLOCK[i] = now;
         JSIZE[i] = size;
         JTUBE[i] = tube;
         double rx = x - dx * (tube + 3.0);
         double rz = z - dz * (tube + 3.0);
         JFLOOR[i] = Math.min(floorAt(rx, rz, y - 3.0), y - dy * tube - 0.4);
         int sparks = (int)Math.round(46.0 * size * particleShare() * Mth.clamp(120.0 / Math.max(cameraDistance(x, y, z), 1.0), 0.2, 1.0));

         for (int s = 0; s < sparks; s++) {
            double v = 9.0 + 24.0 * RANDOM.nextDouble();
            double sx = RANDOM.nextGaussian() * 4.0;
            double sy = Math.abs(RANDOM.nextGaussian()) * 4.0;
            double sz = RANDOM.nextGaussian() * 4.0;
            throwSpark(
               (byte)0,
               x - dx * (tube + 0.5),
               y - dy * (tube + 0.5),
               z - dz * (tube + 0.5),
               -dx * v + sx,
               -dy * v * 0.4 + sy,
               -dz * v + sz,
               RANDOM.nextDouble() * 0.1,
               0.4 + 0.7 * RANDOM.nextDouble(),
               2.0,
               1.2,
               JFLOOR[i],
               now
            );
         }

         COUNTS[11] = COUNTS[11] + sparks;
      }
   }

   static void motor(double x, double y, double z, double dx, double dy, double dz, double age, double flown, double size) {
      if (motors < 48 && !(cameraDistance(x, y, z) > 2000.0)) {
         int i = motors++;
         MX[i] = x - dx * 1.3;
         MY[i] = y - dy * 1.3;
         MZ[i] = z - dz * 1.3;
         MDX[i] = dx;
         MDY[i] = dy;
         MDZ[i] = dz;
         MAGE[i] = age;
         MFLOWN[i] = flown;
         MSIZE[i] = size;
      }
   }

   private static double jetLight(int i, double clock) {
      double age = (clock - JCLOCK[i]) / 20.0;
      return age < 0.0 || age >= 0.8 ? 0.0 : (age < 0.25 ? 1.0 : sq(1.0 - (age - 0.25) / 0.55));
   }

   public static boolean launchLight(float partial, double[] out) {
      if (level != null && level == Minecraft.getInstance().level) {
         double clock = clock(partial);
         double best = 0.01;
         int at = -1;

         for (int i = 0; i < 12; i++) {
            double l = jetLight(i, clock) * JSIZE[i];
            if (l > best) {
               best = l;
               at = i;
            }
         }

         if (at < 0) {
            return false;
         } else {
            double back = JTUBE[at] + 2.0;
            out[0] = JX[at] - JDX[at] * back;
            out[1] = Math.max(JY[at] - JDY[at] * back, JFLOOR[at] + 1.0);
            out[2] = JZ[at] - JDZ[at] * back;
            out[3] = best;
            return true;
         }
      } else {
         return false;
      }
   }

   private static double noise(int a, int b) {
      int h = a * -1640531527 + b * -2048144789;
      h ^= h >>> 15;
      h *= 739982445;
      h ^= h >>> 13;
      return (h & 65535) / 65535.0;
   }

   private static void rockets(VertexConsumer b, int format, int group, double clock) {
      for (int i = 0; i < 12; i++) {
         double age = (clock - JCLOCK[i]) / 20.0;
         if (!(age < 0.0) && !(age >= 0.8)) {
            double dx = JDX[i];
            double dy = JDY[i];
            double dz = JDZ[i];
            double size = JSIZE[i];
            double tube = JTUBE[i];
            double bx = JX[i] - dx * tube - cx;
            double by = JY[i] - dy * tube - cy;
            double bz = JZ[i] - dz * tube - cz;
            double floor = JFLOOR[i] - cy;
            if (want(6, group)) {
               sprite(
                  b,
                  format,
                  0,
                  bx - dx * 3.0,
                  Math.max(by - dy * 3.0, floor + 1.0),
                  bz - dz * 3.0,
                  11.0 * size,
                  0.0,
                  255,
                  125,
                  40,
                  (int)(190.0 * jetLight(i, clock))
               );
            }

            if (age < 0.46) {
               double length = 14.0 * size * Math.min(1.0, age / 0.07);
               double fade = age < 0.2 ? 1.0 : Math.max(0.0, 1.0 - (age - 0.2) / 0.26);
               int boil = (int)(clock * 1.5);

               for (int pass = 0; pass < 4; pass++) {
                  for (int k = 0; k < 16 && want(pass < 2 ? 8 : 6, group); k++) {
                     double u = k / 15.0;
                     double s = 0.3 + u * length * (0.45 + 0.55 * fade);
                     double r = size * (0.6 + 1.9 * Math.sqrt(u)) * (0.55 + 0.45 * fade);
                     double wob = (0.2 + u) * 0.75 * size;
                     int h = i * 64 + k;
                     double ox = (noise(h, boil) - 0.5) * 2.0 * wob;
                     double oy = (noise(h + 7, boil) - 0.25) * 1.6 * wob;
                     double oz = (noise(h + 13, boil) - 0.5) * 2.0 * wob;
                     double x = bx - dx * s + ox;
                     double y = by - dy * s + oy;
                     double z = bz - dz * s + oz;
                     if (y < floor + r * 0.6) {
                        y = floor + r * (0.6 + 0.5 * noise(h + 3, boil / 2));
                     }

                     double turn = noise(h, 5) * 6.283 + age * 6.0;
                     if (pass == 0) {
                        hotSprite(
                           b,
                           format,
                           4,
                           x,
                           y,
                           z,
                           r * 1.35,
                           turn,
                           255,
                           (int)(185.0 + 60.0 * fade),
                           (int)(80.0 + 80.0 * fade),
                           (int)(255.0 * Math.min(1.0, fade * 1.4))
                        );
                     } else if (pass == 2) {
                        if ((k & 1) == 0) {
                           sprite(b, format, 0, x, y, z, r * 2.1, 0.0, 255, 118, 30, (int)(150.0 * fade));
                        }
                     } else if (pass == 3) {
                        if (u < 0.95 * fade + 0.05) {
                           sprite(b, format, 0, x, y, z, r * 1.25, 0.0, 255, (int)(238.0 - 40.0 * u), (int)(185.0 - 95.0 * u), (int)(230.0 * fade));
                        }
                     } else if (u < 0.9 * fade + 0.05) {
                        double d = Math.sqrt(x * x + y * y + z * z);
                        double in = Math.max(0.6, (d - r * 1.1) / Math.max(d, 0.1));
                        hotSprite(
                           b,
                           format,
                           4,
                           x * in,
                           y * in,
                           z * in,
                           r * in * 1.05,
                           turn + 2.0,
                           255,
                           255,
                           (int)(250.0 - 50.0 * u),
                           (int)(255.0 * Math.min(1.0, fade * 1.5))
                        );
                     }
                  }
               }
            }

            if (age > 0.07 && age < 0.42) {
               double t = (age - 0.07) / 0.35;
               double rx = size * (1.0 + 2.0 * Math.min(1.0, t * 3.0)) * (1.0 - 0.45 * t);
               double fx = JX[i] - cx + dx * (0.6 + 1.6 * t);
               double fy = JY[i] - cy + dy * (0.6 + 1.6 * t);
               double fz = JZ[i] - cz + dz * (0.6 + 1.6 * t);
               if (want(8, group)) {
                  for (int k = 0; k < 6; k++) {
                     hotSprite(
                        b,
                        format,
                        4,
                        fx + dx * k * 0.5 * t + (noise(i, k) - 0.5) * rx * 0.9,
                        fy + dy * k * 0.5 * t + (noise(i, k + 9) - 0.4) * rx * 0.9,
                        fz + dz * k * 0.5 * t + (noise(i, k + 17) - 0.5) * rx * 0.9,
                        rx * (0.5 + 0.3 * noise(i, k + 5)),
                        k * 1.7 + age * 5.0,
                        255,
                        (int)(250.0 - 70.0 * t),
                        (int)(185.0 - 110.0 * t),
                        (int)(255.0 * Math.min(1.0, (1.0 - t) * 1.6))
                     );
                  }
               }

               if (want(6, group)) {
                  sprite(b, format, 0, fx, fy, fz, rx * 2.2, 0.0, 255, 120, 32, (int)(230.0 * (1.0 - t)));

                  for (int k = 0; k < 3; k++) {
                     sprite(b, format, 0, fx, fy, fz, rx * (1.5 - 0.3 * k), 0.0, 255, 236, 180, (int)(240.0 * (1.0 - t)));
                  }
               }
            }
         }
      }

      for (int ix = 0; ix < motors; ix++) {
         double age = MAGE[ix];
         double sizex = MSIZE[ix];
         double length = Math.min(sizex * (age < 0.35 ? 9.0 : Math.max(5.0, 9.0 - (age - 0.35) * 9.0)), Math.max(1.2, MFLOWN[ix] + 1.0));
         double xx = MX[ix] - cx;
         double yx = MY[ix] - cy;
         double zx = MZ[ix] - cz;
         double d = Math.sqrt(xx * xx + yx * yx + zx * zx);
         double flick = 0.92 + 0.08 * Math.sin(clock * 4.3 + ix * 2.1);

         for (int pass = 0; pass < 4; pass++) {
            for (int k = 13; k >= 0 && want(pass < 2 ? 8 : 6, group); k--) {
               double ux = k / 13.0;
               double sx = ux * length * flick;
               double w = sizex * (Math.sin(Math.PI * Math.min(1.0, 0.16 + 0.84 * Math.pow(ux, 0.8))) * 0.74 + 0.06);
               double rxx = Math.max(w * (pass == 0 ? 1.25 : (pass == 1 ? 0.8 : (pass == 2 ? 2.6 : 1.35))), d * pixel * (pass == 0 ? 3 : (pass == 2 ? 7 : 2)));
               double px = xx - MDX[ix] * sx;
               double py = yx - MDY[ix] * sx;
               double pz = zx - MDZ[ix] * sx;
               if (pass == 0) {
                  hotSprite(b, format, 4, px, py, pz, rxx, k * 1.9 + clock * 0.7, 255, (int)(225.0 - 70.0 * ux), (int)(130.0 - 70.0 * ux), 255);
               } else if (pass == 1) {
                  hotSprite(b, format, 0, px, py, pz, rxx, 0.0, 255, (int)(255.0 - 25.0 * ux), (int)(240.0 - 70.0 * ux), 255);
               } else if (pass == 2) {
                  if ((k & 1) == 0) {
                     sprite(b, format, 0, px, py, pz, rxx, 0.0, 255, 112, 28, 95);
                  }
               } else {
                  sprite(b, format, 0, px, py, pz, rxx, 0.0, 255, (int)(238.0 - 60.0 * ux), (int)(185.0 - 110.0 * ux), (int)(220.0 - 90.0 * ux));
               }
            }
         }
      }
   }

   private static void sparks(VertexConsumer b, int format, double clock) {
      double seconds = clock / 20.0;

      for (int a = 0; a < sparkActive; a++) {
         int i = SACTIVE[a];
         double life = SLIFE[i];
         double t = (clock - SCLOCK[i]) / 20.0;
         if (life <= 0.0 || t >= life) {
            SLISTED[i] = false;
            SACTIVE[a--] = SACTIVE[--sparkActive];
         } else if (!(t < 0.0)) {
            double drag = SDRAG[i];
            double f = t / life;
            double e = Math.exp(-drag * t);
            double g = 9.81 / drag;
            double w = (1.0 - e) / drag;
            double px = SX[i] + SVX[i] * w;
            double py = SY[i] + (SVY[i] + g) * w - g * t;
            double pz = SZ[i] + SVZ[i] * w;
            double vx = SVX[i] * e;
            double vy = (SVY[i] + g) * e - g;
            double vz = SVZ[i] * e;
            boolean landed = py < SFLOOR[i];
            if (landed) {
               py = SFLOOR[i] + 0.02;
               vx *= 0.15;
               vy = 0.0;
               vz *= 0.15;
            }

            double v = Math.sqrt(vx * vx + vy * vy + vz * vz);
            double x = px - cx;
            double y = py - cy;
            double z = pz - cz;
            double d = Math.sqrt(x * x + y * y + z * z);
            int kind = SKIND[i];
            if (kind == 2) {
               double twinkle = 0.72 + 0.28 * Math.sin(seconds * (19 + (i & 7) * 3) + i);
               int alpha = (int)(255.0 * twinkle * (f < 0.72 ? 1.0 : 1.0 - (f - 0.72) / 0.28));
               if (landed && pack) {
                  alpha /= 2;
               }

               int green = (int)(f < 0.55 ? 218.0 - 38.0 * f / 0.55 : 180.0 - 115.0 * (f - 0.55) / 0.45);
               int blue = (int)(f < 0.55 ? 112.0 - 52.0 * f / 0.55 : Math.max(14.0, 60.0 - 46.0 * (f - 0.55) / 0.45));
               double r = Math.max(0.09 * SSIZE[i], d * pixel * (pack ? (landed ? 2.5 : 5.0) : 4.0));
               if (v > 5.0) {
                  ribbon(b, format, 2, x, y, z, vx / v, vy / v, vz / v, v * 0.025, r * 0.35, 255, green, blue, alpha);
               }

               hotSprite(b, format, 2, x, y, z, r, 0.0, 255, green, blue, alpha);
            } else {
               int alphax = (int)(255.0 * (f < 0.55 ? 1.0 : 1.0 - (f - 0.55) / 0.45));
               int green = (int)(f < 0.3 ? 225.0 - 250.0 * f : 150.0 - 120.0 * (f - 0.3));
               int blue = (int)(f < 0.3 ? 150.0 - 300.0 * f : Math.max(20.0, 60.0 - 60.0 * (f - 0.3)));
               double length = Math.max(0.04, v * (kind == 1 ? 0.05 : 0.03));
               double width = Math.max(0.016 * SSIZE[i], d * pixel * (pack ? 1.3 : 0.8));
               if (kind == 1) {
                  width *= 1.3;
                  green = Math.min(255, green + 25);
                  blue = Math.min(255, blue + 30);
               }

               if (v < 0.5) {
                  sprite(b, format, 2, x, y, z, width * 1.6, 0.0, 255, green, blue, alphax);
               } else {
                  ribbon(b, format, 2, x, y, z, vx / v, vy / v, vz / v, length, width, 255, green, blue, alphax);
               }
            }
         }
      }
   }

   private static void blast(VertexConsumer b, int format, int group, int i, double age) {
      double radius = BRADIUS[i];
      int seed = BSEED[i];
      double rise = Math.min(age, 2.5) * radius * 0.18;
      double x = BX[i] - cx;
      double y = BY[i] + rise - cy;
      double z = BZ[i] - cz;
      double d = Math.sqrt(x * x + y * y + z * z);
      if (want(6, group)) {
         sprite(b, format, 0, x, y, z, Math.max(radius * 2.6, d * pixel * 30.0), 0.0, 255, 140, 50, (int)(210.0 * sq(1.0 - age / 4.0)));
      }

      double near = Math.max(0.5, (d - radius * 1.1) / Math.max(d, 0.1));
      x *= near;
      y *= near;
      z *= near;
      double r = radius * near;
      d *= near;
      if (age < 0.12 && want(7, group)) {
         double in = Math.max(0.5, (d - r * 0.6) / Math.max(d, 0.1));
         hotSprite(
            b,
            format,
            4,
            x * in,
            y * in,
            z * in,
            r * in * (0.8 + 0.5 * age / 0.12),
            (seed & 1023) * 0.006,
            255,
            251,
            238,
            (int)(255.0 * Math.sqrt(1.0 - age / 0.12))
         );
      }

      if (!(age >= 1.5) && want(8, group)) {
         double t = age / 1.5;
         double grow = Math.min(1.0, 0.45 + 0.55 * age / 0.3);
         double shrink = t < 0.4 ? 1.0 : 1.0 - 0.7 * (t - 0.4) / 0.6;
         int red = 255;
         int green;
         int blue;
         if (t < 0.12) {
            green = 240;
            blue = 190;
         } else if (t < 0.35) {
            double k = (t - 0.12) / 0.23;
            green = (int)(240.0 - 45.0 * k);
            blue = (int)(190.0 - 110.0 * k);
         } else {
            double k = (t - 0.35) / 0.65;
            red = (int)(255.0 - 50.0 * k);
            green = (int)(195.0 - 95.0 * k);
            blue = (int)(80.0 - 50.0 * k);
         }

         int alpha = (int)(255.0 * (t < 0.75 ? 1.0 : 1.0 - (t - 0.75) / 0.25));

         for (int k = 10; k >= 0; k--) {
            int h = seed * 31 + k * -1640531527;
            double hx = (h >>> 3 & 0xFF) / 127.5 - 1.0;
            double hy = (h >>> 11 & 0xFF) / 127.5 - 1.0;
            double hz = (h >>> 19 & 0xFF) / 127.5 - 1.0;
            double hs = (h >>> 27 & 31) / 31.0;
            double spread = r * (k < 3 ? 0.18 : 0.4) * (1.0 + age * 0.5);
            double px = x + hx * spread;
            double py = y + (hy * 0.8 + 0.15) * spread;
            double pz = z + hz * spread;
            boolean core = k < 3;
            double in = 1.0;
            if (core) {
               double pd = Math.sqrt(px * px + py * py + pz * pz);
               in = Math.max(0.5, (pd - r * 0.45) / Math.max(pd, 0.1));
               px *= in;
               py *= in;
               pz *= in;
            }

            double pr = r * in * (core ? 0.36 : 0.48 + 0.16 * hs) * grow * shrink;
            hotSprite(
               b,
               format,
               4,
               px,
               py,
               pz,
               Math.max(pr, d * pixel * 4.0),
               hs * 6.283 + age * 0.4,
               red,
               core ? Math.min(255, green + 18) : green,
               core ? Math.min(255, blue + 45) : blue,
               alpha
            );
         }
      }
   }

   private static void hotSprite(
      VertexConsumer b, int format, int cell, double x, double y, double z, double r, double turn, int red, int green, int blue, int alpha
   ) {
      if (dimByColour && alpha > 2 && alpha < 255) {
         r *= Math.sqrt(alpha / 255.0);
         alpha = 255;
      }

      sprite(b, format, cell, x, y, z, r, turn, red, green, blue, alpha);
   }

   private static boolean want(int layer, int group) {
      return group < 0 || hot(layer) == (group == 1);
   }

   private static double smooth(double x) {
      x = Math.max(0.0, Math.min(1.0, x));
      return x * x * (3.0 - 2.0 * x);
   }

   private static int skyDarken(float partialTick) {
      double rain = 1.0 - level.getRainLevel(partialTick) * 5.0 / 16.0;
      double thunder = 1.0 - level.getThunderLevel(partialTick) * 5.0 / 16.0;
      double daylight = 0.5 + 2.0 * Mth.clamp(Mth.cos(level.getTimeOfDay(partialTick) * (float) (Math.PI * 2)), -0.25, 0.25);
      return (int)((1.0 - daylight * rain * thunder) * 11.0);
   }

   private static void sprite(
      VertexConsumer b, int format, int cell, double x, double y, double z, double r, double turn, int red, int green, int blue, int alpha
   ) {
      if (alpha >= 3) {
         if (alpha > 255) {
            alpha = 255;
         }

         double d = Math.sqrt(x * x + y * y + z * z);
         if (!(d < 0.05)) {
            if (pulled) {
               x *= 0.55;
               y *= 0.55;
               z *= 0.55;
               r *= 1.1;
               d *= 0.55;
               if (d < 0.1) {
                  return;
               }

               if (cell == 0) {
                  cell = 3;
               }

               alpha = (int)(alpha * 1.0);
            }

            if (dimByColour) {
               red = red * alpha / 255;
               green = green * alpha / 255;
               blue = blue * alpha / 255;
               alpha = 255;
            }

            double fx = x / d;
            double fy = y / d;
            double fz = z / d;
            double h = Math.hypot(fx, fz);
            double ax;
            double ay;
            double az;
            if (h > 0.001) {
               ax = -fz / h;
               ay = 0.0;
               az = fx / h;
            } else {
               ax = 1.0;
               ay = 0.0;
               az = 0.0;
            }

            double bx = ay * fz - az * fy;
            double by = az * fx - ax * fz;
            double bz = ax * fy - ay * fx;
            if (turn != 0.0) {
               double c = Math.cos(turn);
               double s = Math.sin(turn);
               double tx = ax * c + bx * s;
               double ty = ay * c + by * s;
               double tz = az * c + bz * s;
               bx = bx * c - ax * s;
               by = by * c - ay * s;
               bz = bz * c - az * s;
               ax = tx;
               ay = ty;
               az = tz;
            }

            ax *= r;
            ay *= r;
            az *= r;
            bx *= r;
            by *= r;
            bz *= r;
            float u0 = cell / 5.0F;
            float u1 = (cell + 1) / 5.0F;
            COUNTS[1]++;
            corner(b, format, x - ax - bx, y - ay - by, z - az - bz, u0, 1.0F, red, green, blue, alpha);
            corner(b, format, x - ax + bx, y - ay + by, z - az + bz, u0, 0.0F, red, green, blue, alpha);
            corner(b, format, x + ax + bx, y + ay + by, z + az + bz, u1, 0.0F, red, green, blue, alpha);
            corner(b, format, x + ax - bx, y + ay - by, z + az - bz, u1, 1.0F, red, green, blue, alpha);
         }
      }
   }

   private static void ribbon(
      VertexConsumer b,
      int format,
      int cell,
      double x,
      double y,
      double z,
      double dx,
      double dy,
      double dz,
      double length,
      double w,
      int red,
      int green,
      int blue,
      int alpha
   ) {
      if (alpha >= 3) {
         if (alpha > 255) {
            alpha = 255;
         }

         double tx = x - dx * length;
         double ty = y - dy * length;
         double tz = z - dz * length;
         if (pulled) {
            x *= 0.55;
            y *= 0.55;
            z *= 0.55;
            w *= 0.55;
            tx *= 0.55;
            ty *= 0.55;
            tz *= 0.55;
            if (x * x + y * y + z * z < 0.01 || tx * tx + ty * ty + tz * tz < 0.01) {
               return;
            }

            if (cell == 0) {
               cell = 3;
            }

            alpha = (int)(alpha * 1.0);
            w *= 2.0;
         }

         int tail = 0;
         if (dimByColour) {
            red = red * alpha / 255;
            green = green * alpha / 255;
            blue = blue * alpha / 255;
            alpha = 255;
            tail = 40;
         }

         double sx = dy * z - dz * y;
         double sy = dz * x - dx * z;
         double sz = dx * y - dy * x;
         double sl = Math.sqrt(sx * sx + sy * sy + sz * sz);
         if (!(sl < 1.0E-6)) {
            double dt = Math.sqrt(tx * tx + ty * ty + tz * tz);
            double wt = Math.max(w * 0.35, dt * pixel * 0.5);
            double hx = sx / sl * w;
            double hy = sy / sl * w;
            double hz = sz / sl * w;
            double ex = sx / sl * wt;
            double ey = sy / sl * wt;
            double ez = sz / sl * wt;
            float u = (cell + 0.5F) / 5.0F;
            COUNTS[1]++;
            int er = dimByColour ? red * tail / 255 : red;
            int eg = dimByColour ? green * tail / 255 : green;
            int eb = dimByColour ? blue * tail / 255 : blue;
            corner(b, format, x + hx, y + hy, z + hz, u, 0.0F, red, green, blue, alpha);
            corner(b, format, x - hx, y - hy, z - hz, u, 1.0F, red, green, blue, alpha);
            corner(b, format, tx - ex, ty - ey, tz - ez, u, 1.0F, er, eg, eb, dimByColour ? alpha : 0);
            corner(b, format, tx + ex, ty + ey, tz + ez, u, 0.0F, er, eg, eb, dimByColour ? alpha : 0);
         }
      }
   }

   private static void corner(VertexConsumer b, int format, double x, double y, double z, float u, float v, int red, int green, int blue, int alpha) {
      b.vertex(pose, (float)x, (float)y, (float)z);
      if (format == 0) {
         b.color(red, green, blue, alpha).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(15728880).normal(normal, 0.0F, 1.0F, 0.0F);
      } else {
         b.uv(u, v).color(red, green, blue, alpha).uv2(15728880);
      }

      b.endVertex();
   }

   static String diagnostics() {
      long frames = Math.max(1L, COUNTS[5]);
      return "tracers drawn "
         + COUNTS[0]
         + ", quads "
         + COUNTS[1]
         + ", ghosts "
         + COUNTS[2]
         + " (now "
         + ghosts
         + "), dropped "
         + COUNTS[3]
         + ", flashes "
         + COUNTS[4]
         + ", frames "
         + COUNTS[5]
         + ", most in a frame "
         + COUNTS[7]
         + ", per frame "
         + COUNTS[6] / frames / 1000L
         + " us mean, "
         + COUNTS[8] / 1000L
         + " us most, "
         + COUNTS[1] / frames
         + " quads mean; armour hits "
         + COUNTS[9]
         + " (guessed "
         + COUNTS[10]
         + "), sparks "
         + COUNTS[11]
         + ", fires "
         + COUNTS[12]
         + "; cook-offs "
         + COUNTS[13]
         + " (embers "
         + COUNTS[14]
         + ", screen frames "
         + COUNTS[16]
         + "), stowage bursts "
         + COUNTS[15];
   }

   static long detonations() {
      return COUNTS[13];
   }

   static long stowageBursts() {
      return COUNTS[15];
   }

   static int sparksAlive() {
      double now = clock(Minecraft.getInstance().getFrameTime());
      int alive = 0;

      for (int i = 0; i < 4096; i++) {
         if (SLIFE[i] > 0.0 && now >= SCLOCK[i] && now < SCLOCK[i] + SLIFE[i] * 20.0) {
            alive++;
         }
      }

      return alive;
   }

   static String frameCost() {
      long frames = Math.max(1L, COUNTS[5]);
      return COUNTS[6] / frames / 1000L + " us mean, " + COUNTS[8] / 1000L + " us most, " + COUNTS[1] / frames + " quads mean over " + COUNTS[5] + " frames";
   }

   static void resetCost() {
      COUNTS[5] = 0L;
      COUNTS[6] = 0L;
      COUNTS[8] = 0L;
      COUNTS[1] = 0L;
   }

   static boolean seen(TracerClient.Kind kind) {
      return frame - SEEN[kind.ordinal()] <= 1L && SEEN[kind.ordinal()] > 0L;
   }

   static long flashes() {
      return COUNTS[4];
   }

   static long armorHits() {
      return COUNTS[9];
   }

   static {
      Arrays.fill(JCLOCK, -1.0E9);
   }

   static enum Kind {
      TANK(0.11, 7.0, 16.0, 2.6, 1.0, 2.4, 260, 2.5, 0.8, 1.8),
      CANNON57(0.085, 6.0, 14.0, 3.5, 0.95, 1.1, 180, 1.85, 0.6, 1.3),
      CANNON(0.065, 5.5, 12.0, 3.5, 0.9, 0.75, 150, 1.6, 0.35, 1.0),
      CANNON_DIM(0.05, 4.5, 10.0, 3.0, 0.6, 0.6, 90, 1.2, 0.3, 0.8),
      HMG(0.045, 4.0, 9.0, 2.6, 0.75, 0.0, 30, 0.0, 0.0, 0.45),
      RIFLE(0.03, 3.2, 7.0, 2.5, 0.6, 0.0, 0, 0.0, 0.0, 0.0);

      final double core;
      final double pixels;
      final double tail;
      final double burn;
      final double light;
      final double flash;
      final double ball;
      final double fire;
      final double smoke;
      final int sparks;
      private static final TracerClient.Kind[] ALL = values();

      private Kind(double core, double pixels, double tail, double burn, double light, double flash, int sparks, double ball, double fire, double smoke) {
         this.core = core;
         this.pixels = pixels;
         this.tail = tail;
         this.burn = burn;
         this.light = light;
         this.flash = flash;
         this.sparks = sparks;
         this.ball = ball;
         this.fire = fire;
         this.smoke = smoke;
      }
   }
}
