package ivf.forge.aircraft.rotorwash;

import ivf.aircraft.rotorwash.RotorWashField;
import ivf.physics.math.Vec3;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraftforge.event.level.LevelEvent.Unload;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf"
)
public final class RotorWash {
   private static final int SLOTS = 24;
   private static final int EXPIRY = 40;
   private static final RotorWash.Source[] SERVER = slots();
   private static final RotorWash.Source[] CLIENT = slots();
   private static final MutableBlockPos SERVER_POS = new MutableBlockPos();
   private static final MutableBlockPos CLIENT_POS = new MutableBlockPos();

   private RotorWash() {
   }

   private static RotorWash.Source[] slots() {
      RotorWash.Source[] a = new RotorWash.Source[24];

      for (int i = 0; i < 24; i++) {
         a[i] = new RotorWash.Source();
      }

      return a;
   }

   static RotorWash.Source[] clientSources() {
      return CLIENT;
   }

   public static double inducedVelocity(double thrust, double density, double radius) {
      return RotorWashField.hoverInduced(thrust, density, radius);
   }

   public static void emit(Level level, Vec3 hub, Vec3 normal, double radius, double thrust, double density) {
      emit(level, hub, normal, radius, thrust, density, null, RotorWash.Mode.BOTH);
   }

   public static void emit(Level level, Vec3 hub, Vec3 normal, double radius, double thrust, double density, Vec3 velocity) {
      emit(level, hub, normal, radius, thrust, density, velocity, RotorWash.Mode.BOTH);
   }

   public static void emit(Level level, Vec3 hub, Vec3 normal, double radius, double thrust, double density, Vec3 velocity, RotorWash.Mode mode) {
      emit(
         level,
         hub.x(),
         hub.y(),
         hub.z(),
         normal.x(),
         normal.y(),
         normal.z(),
         radius,
         thrust,
         density,
         velocity != null,
         velocity == null ? 0.0 : velocity.x(),
         velocity == null ? 0.0 : velocity.y(),
         velocity == null ? 0.0 : velocity.z(),
         mode
      );
   }

   public static void emit(
      Level level,
      double hx,
      double hy,
      double hz,
      double nx,
      double ny,
      double nz,
      double radius,
      double thrust,
      double density,
      boolean known,
      double vx,
      double vy,
      double vz,
      RotorWash.Mode mode
   ) {
      if (level != null && Double.isFinite(hx + hy + hz + nx + ny + nz + vx + vy + vz) && radius > 0.0 && thrust > 0.0 && density > 0.0) {
         boolean client = level.isClientSide;
         if (client || level instanceof ServerLevel) {
            long now = level.getGameTime();
            RotorWash.Source s = track(client ? CLIENT : SERVER, level, now, hx, hy, hz);
            if (s != null) {
               if (s.tick != now || s.count <= 0) {
                  double dt = s.count == 0 ? 0.0 : Math.max(1L, now - s.tick) * 0.05;
                  if (known) {
                     s.vx = vx;
                     s.vy = vy;
                     s.vz = vz;
                  } else if (dt > 0.0) {
                     double ex = (hx - s.x) / dt;
                     double ey = (hy - s.y) / dt;
                     double ez = (hz - s.z) / dt;
                     if (ex * ex + ey * ey + ez * ez < 40000.0) {
                        s.vx = s.vx + (ex - s.vx) * 0.5;
                        s.vy = s.vy + (ey - s.vy) * 0.5;
                        s.vz = s.vz + (ez - s.vz) * 0.5;
                     } else {
                        s.vx = s.vy = s.vz = 0.0;
                     }
                  } else {
                     s.vx = s.vy = s.vz = 0.0;
                  }

                  s.x = hx;
                  s.y = hy;
                  s.z = hz;
                  s.tick = now;
                  s.count++;
                  RotorWashField f = s.field;
                  f.time = now * 0.05;
                  MutableBlockPos pos = client ? CLIENT_POS : SERVER_POS;
                  double depth = 6.5 * radius + 2.0;
                  double g = surface(level, (int)Math.floor(hx), (int)Math.floor(hz), hy, depth, pos);
                  if (Double.isNaN(g)) {
                     f.active = false;
                  } else if (f.set(hx, hy, hz, nx, ny, nz, radius, thrust, density, s.vx, s.vy, s.vz, g)) {
                     double g2 = surface(level, (int)Math.floor(f.footX), (int)Math.floor(f.footZ), hy, depth, pos);
                     if (Double.isNaN(g2) || !(Math.abs(g2 - g) > 0.4) || f.withGround(g2)) {
                        if (client) {
                           if (mode != RotorWash.Mode.PHYSICS) {
                              RotorWashClient.visuals(level, s);
                           }
                        } else {
                           ServerLevel server = (ServerLevel)level;
                           if (mode != RotorWash.Mode.VISUALS) {
                              RotorWashEntities.push(server, f, now);
                           }

                           if (mode != RotorWash.Mode.PHYSICS && (s.count & 1) == 1) {
                              RotorWashNetwork.broadcast(server, f, s.vx, s.vy, s.vz);
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   static void fromNetwork(
      Level level,
      double hx,
      double hy,
      double hz,
      double nx,
      double ny,
      double nz,
      double radius,
      double thrust,
      double density,
      double vx,
      double vy,
      double vz
   ) {
      emit(level, hx, hy, hz, nx, ny, nz, radius, thrust, density, true, vx, vy, vz, RotorWash.Mode.VISUALS);
   }

   private static RotorWash.Source track(RotorWash.Source[] table, Level level, long now, double x, double y, double z) {
      RotorWash.Source best = null;
      RotorWash.Source free = null;
      double bestD = Double.MAX_VALUE;

      for (RotorWash.Source s : table) {
         if (s.level == level && now - s.tick <= 40L && now >= s.tick - 1L) {
            double dx = s.x - x;
            double dy = s.y - y;
            double dz = s.z - z;
            double d = dx * dx + dy * dy + dz * dz;
            double limit = s.tick == now ? 2.5 : 8.0;
            if (d <= limit * limit && d < bestD) {
               best = s;
               bestD = d;
            }
         } else if (free == null || s.tick < free.tick) {
            free = s;
         }
      }

      if (best != null) {
         return best;
      } else if (free == null) {
         return null;
      } else {
         free.level = level;
         free.tick = now;
         free.x = x;
         free.y = y;
         free.z = z;
         free.vx = free.vy = free.vz = 0.0;
         free.count = 0;
         free.visual = Long.MIN_VALUE;
         free.field.active = false;
         return free;
      }
   }

   static double surface(Level level, int bx, int bz, double hubY, double depth, MutableBlockPos pos) {
      if (level.getChunkSource().getChunkNow(bx >> 4, bz >> 4) == null) {
         return Double.NaN;
      } else {
         int top = level.getHeight(Types.MOTION_BLOCKING, bx, bz);
         if (top <= hubY) {
            return top >= hubY - depth ? top : Double.NaN;
         } else {
            int floor = Math.max(level.getMinBuildHeight(), (int)Math.floor(hubY - depth));

            for (int y = (int)Math.floor(hubY); y >= floor; y--) {
               BlockState state = level.getBlockState(pos.set(bx, y, bz));
               if (!state.getCollisionShape(level, pos).isEmpty() || !state.getFluidState().isEmpty()) {
                  return y + 1;
               }
            }

            return Double.NaN;
         }
      }
   }

   @SubscribeEvent
   public static void unload(Unload event) {
      LevelAccessor level = event.getLevel();

      for (RotorWash.Source[] table : new RotorWash.Source[][]{SERVER, CLIENT}) {
         for (RotorWash.Source s : table) {
            if (s.level == level) {
               s.level = null;
               s.field.active = false;
               s.count = 0;
               s.visual = Long.MIN_VALUE;
            }
         }
      }
   }

   public static enum Mode {
      BOTH,
      PHYSICS,
      VISUALS;
   }

   static final class Source {
      Level level;
      long tick = Long.MIN_VALUE;
      long visual = Long.MIN_VALUE;
      double x;
      double y;
      double z;
      double vx;
      double vy;
      double vz;
      int count;
      final RotorWashField field = new RotorWashField();
   }
}
